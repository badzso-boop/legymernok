import React from "react";

/**
 * A H5P tartalom `html` mezőinek (kérdés, válasz, visszajelzés) biztonságos megjelenítése.
 *
 * NEM használ `dangerouslySetInnerHTML`-t (a JWT localStorage-ban van, ld. frontend/CLAUDE.md):
 * a HTML-t DOMParser-rel értelmezi (nem futtat szkriptet), és csak egy szűk tag-listát alakít React
 * elemmé, attribútumok NÉLKÜL. Minden más tag helyett csak a gyerekei (szövege) jelennek meg; a
 * veszélyes tagek (script, style, iframe, …) teljesen kimaradnak.
 */
const ALLOWED_TAGS = new Set([
  "p", "div", "br", "strong", "b", "em", "i", "u", "s", "sub", "sup",
  "ul", "ol", "li", "code", "pre", "span", "h2", "h3", "h4", "blockquote",
]);
const DROPPED_TAGS = new Set(["script", "style", "iframe", "object", "embed", "noscript", "template", "svg", "math"]);

/**
 * Hézag-jelölő a szövegben: `\uE000<index>\uE001` (Unicode magánhasználati karakterek). A szerver ezeket a
 * karaktereket kiszedi a tartalomból, így csak a lejátszó által beillesztett jelölők maradnak.
 */
export const slotMarker = (index: number) => `\uE000${index}\uE001`;
const SLOT_RE = /\uE000(\d+)\uE001/;

type SlotRenderer = (index: number) => React.ReactNode;

function textToReact(text: string, key: string, renderSlot?: SlotRenderer): React.ReactNode {
  if (!renderSlot || !SLOT_RE.test(text)) {
    return text;
  }
  // split a csoporttal: [szöveg, index, szöveg, index, …]
  return text.split(new RegExp(SLOT_RE.source, "g")).map((piece, i) =>
    i % 2 === 1
      ? <React.Fragment key={`${key}.s${i}`}>{renderSlot(Number(piece))}</React.Fragment>
      : piece,
  );
}

function toReact(node: Node, key: string, renderSlot?: SlotRenderer): React.ReactNode {
  if (node.nodeType === Node.TEXT_NODE) {
    return textToReact(node.textContent ?? "", key, renderSlot);
  }
  if (node.nodeType !== Node.ELEMENT_NODE) {
    return null;
  }
  const tag = (node as Element).tagName.toLowerCase();
  if (DROPPED_TAGS.has(tag)) {
    return null;
  }
  const children = Array.from(node.childNodes).map((child, i) => toReact(child, `${key}.${i}`, renderSlot));
  if (!ALLOWED_TAGS.has(tag)) {
    return <React.Fragment key={key}>{children}</React.Fragment>;
  }
  if (tag === "br") {
    return <br key={key} />;
  }
  return React.createElement(tag, { key }, children);
}

/**
 * @param renderSlot ha meg van adva, a szövegben lévő {@link slotMarker} jelölők helyére ennek az eredménye
 *                   kerül (pl. a hézagkitöltés beviteli mezői) — így a mező a HTML-en belül, a szövegfolyamban
 *                   marad akkor is, ha egy bekezdés közepén van.
 */
export function renderSafeHtml(html: string, renderSlot?: SlotRenderer): React.ReactNode {
  const doc = new DOMParser().parseFromString(html, "text/html");
  return Array.from(doc.body.childNodes).map((child, i) => toReact(child, String(i), renderSlot));
}

/** HTML → sima szöveg (szerkesztőhöz): bekezdések/sortörések sorvégekké. */
export function htmlToPlainText(html: string): string {
  // a listaelemek és belső blokkok is külön sorba kerüljenek (különben a <li>-k egybefolynak)
  const withBreaks = html.replace(/<br\s*\/?>/gi, "\n").replace(/<\/(li|p|div|h[2-4]|blockquote)>/gi, "$&\n");
  const doc = new DOMParser().parseFromString(withBreaks, "text/html");
  const blocks = Array.from(doc.body.childNodes).map((n) => (n.textContent ?? "").trim()).filter(Boolean);
  return blocks.join("\n").split("\n").map((line) => line.trim()).filter(Boolean).join("\n");
}

/** Sima szöveg HTML-escape-elése (a H5P egyes mezői — pl. igaz/hamis visszajelzés — sima szövegek). */
export function escapeHtml(s: string): string {
  return s.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");
}

/** Sima szöveg → H5P-kompatibilis HTML (escape-elve, soronként `<p>`). */
export function plainTextToHtml(text: string): string {
  return text
    .split("\n")
    .map((line) => line.trim())
    .filter(Boolean)
    .map((line) => `<p>${escapeHtml(line)}</p>`)
    .join("\n");
}
