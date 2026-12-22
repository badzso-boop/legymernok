/**
 * A H5P.Blanks és a H5P.DragText csillagos jelölése (`*válasz*`) — a backend `StarMarkupParser.java` párja,
 * ugyanazokkal a tesztesetekkel (`__tests__/starMarkup.test.ts`). A szerkesztő élő előnézetéhez és a
 * „Hézag lesz” átalakításhoz kell; a pontozás a szerveren történik.
 */

export interface StarPart {
  blank: boolean;
  /** Sima szöveg, vagy a hézag nyers belseje (csillagok nélkül). */
  text: string;
}

export interface BlanksSolution {
  solutions: string[];
  tip: string | null;
}

export interface DragTextSolution {
  text: string;
  tip: string | null;
  correctFeedback: string | null;
  incorrectFeedback: string | null;
}

// blanks.js 277: .replaceAll(/<\/?[a-z]*\d?>/ig, '')
const BLANKS_TAG = /<\/?[a-z]*\d?>/gi;

/** Csillagpárok mentén darabol; az üres pár (Blanksnél tagek nélkül üres) szöveg marad. */
export function splitStars(text: string, stripTagsForEmptyCheck: boolean): StarPart[] {
  const parts: StarPart[] = [];
  let plain = "";
  let pos = 0;
  for (;;) {
    const start = text.indexOf("*", pos);
    const end = start === -1 ? -1 : text.indexOf("*", start + 1);
    if (start === -1 || end === -1) {
      plain += text.slice(pos);
      break;
    }
    const inner = text.slice(start + 1, end);
    const check = stripTagsForEmptyCheck ? inner.replace(BLANKS_TAG, "") : inner;
    if (check.length === 0) {
      plain += text.slice(pos, end + 1);
      pos = end + 1;
      continue;
    }
    plain += text.slice(pos, start);
    if (plain) {
      parts.push({ blank: false, text: plain });
      plain = "";
    }
    parts.push({ blank: true, text: inner });
    pos = end + 1;
  }
  if (plain) parts.push({ blank: false, text: plain });
  return parts;
}

export const splitBlanks = (html: string) => splitStars(html, true);
export const splitDragText = (text: string) => splitStars(text, false);

/** H5P.trim (a JS `\s` a nem törő szóközt is tartalmazza). */
export const jsTrim = (s: string) => s.replace(/^\s+|\s+$/g, "");

export function decodeEntities(s: string): string {
  if (!s.includes("&")) return s;
  const textarea = document.createElement("textarea");
  textarea.innerHTML = s;
  return textarea.value;
}

/**
 * blanks.js parseSolution. Eltérés: minden tag kimarad (az attribútumos is), hogy pl. egy `style="color:red"`
 * kettőspontja ne vigye a megoldást a tippbe — ld. a backend `StarMarkupParser.parseBlanks`-et.
 */
export function parseBlanks(raw: string): BlanksSolution {
  const content = raw.replace(BLANKS_TAG, "").replace(/<[^>]*>/g, "");
  let tip: string | null = null;
  let solution = content;
  const tipStart = content.indexOf(":");
  if (tipStart !== -1) {
    tip = jsTrim(decodeEntities(content.slice(tipStart + 1)));
    solution = content.slice(0, tipStart);
  }
  return {
    solutions: solution.split("/").map((alternative) => decodeEntities(jsTrim(alternative))),
    tip: tip || null,
  };
}

const rtrim = (s: string) => s.replace(/\s+$/, "");

/**
 * parse-text.js lex. `decode`: a mezők HTML-entitásainak dekódolása (a H5P a `textField`-et htmlspecialchars-szal
 * tárolja, a hivatalos lejátszó HTML-ként szúrja be) — a szerkesztő a már dekódolt szövegen hívja `false`-szal.
 */
export function parseDragText(raw: string, decode = true): DragTextSolution {
  let text = raw;
  const take = (re: RegExp): string | null => {
    const m = raw.match(re);
    if (!m) return null;
    text = text.replace(m[0], "");
    return rtrim(m[1]) || null;
  };
  const tip = take(/:([^\\*]+)/);
  const correctFeedback = take(/\\\+([^\\*:]+)/);
  const incorrectFeedback = take(/\\-([^\\*:]+)/);
  const d = (v: string | null) => (v !== null && decode ? decodeEntities(v) : v);
  return { text: d(rtrim(text)) ?? "", tip: d(tip), correctFeedback: d(correctFeedback), incorrectFeedback: d(incorrectFeedback) };
}

/**
 * Egy Blanks-hézag jelölése a szerkesztő mezőiből: `*a/b:tipp*`. Az üres változatok megmaradnak (szerkesztés
 * közben kellenek; mentéskor a validálás tiltja őket). Teljesen üres hézag `* *` lesz, hogy ne tűnjön el
 * (a `**` nem hézag).
 */
export function formatBlanks(solutions: string[], tip: string): string {
  const body = solutions.map((s) => s.trim()).join("/");
  const inner = `${body}${tip.trim() ? `:${tip.trim()}` : ""}`;
  return `*${inner || " "}*`;
}

/** Egy DragText-szó jelölése: `*szó:tipp\+jó\-rossz*` (üres szó: `* *`, ld. {@link formatBlanks}). */
export function formatDragText(s: { text: string; tip?: string | null; correctFeedback?: string | null; incorrectFeedback?: string | null }): string {
  let out = s.text.trim();
  if (s.tip?.trim()) out += `:${s.tip.trim()}`;
  if (s.correctFeedback?.trim()) out += `\\+${s.correctFeedback.trim()}`;
  if (s.incorrectFeedback?.trim()) out += `\\-${s.incorrectFeedback.trim()}`;
  return `*${out || " "}*`;
}
