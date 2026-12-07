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

function toReact(node: Node, key: string): React.ReactNode {
  if (node.nodeType === Node.TEXT_NODE) {
    return node.textContent;
  }
  if (node.nodeType !== Node.ELEMENT_NODE) {
    return null;
  }
  const tag = (node as Element).tagName.toLowerCase();
  if (DROPPED_TAGS.has(tag)) {
    return null;
  }
  const children = Array.from(node.childNodes).map((child, i) => toReact(child, `${key}.${i}`));
  if (!ALLOWED_TAGS.has(tag)) {
    return <React.Fragment key={key}>{children}</React.Fragment>;
  }
  if (tag === "br") {
    return <br key={key} />;
  }
  return React.createElement(tag, { key }, children);
}

export function renderSafeHtml(html: string): React.ReactNode {
  const doc = new DOMParser().parseFromString(html, "text/html");
  return Array.from(doc.body.childNodes).map((child, i) => toReact(child, String(i)));
}

/** HTML → sima szöveg (szerkesztőhöz): bekezdések/sortörések sorvégekké. */
export function htmlToPlainText(html: string): string {
  const doc = new DOMParser().parseFromString(html.replace(/<br\s*\/?>/gi, "\n"), "text/html");
  const blocks = Array.from(doc.body.childNodes).map((n) => (n.textContent ?? "").trim()).filter(Boolean);
  return blocks.join("\n");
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
