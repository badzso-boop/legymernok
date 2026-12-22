import { splitStars, type StarPart } from "../shared/starMarkup";

/**
 * Csillagos jelölésű szöveg közös szerkesztő-műveletei (Blanks és DragText). A szöveg a szerkesztőben
 * mindig SIMA szöveg; a hézag a `*…*` pár.
 */

/** A kijelölt rész hézaggá alakítása. A kijelölés széleiről a szóközök kimaradnak; csillagot nem tartalmazhat. */
export function wrapSelection(text: string, start: number, end: number): string | null {
  let s = Math.min(start, end);
  let e = Math.max(start, end);
  while (s < e && /\s/.test(text[s])) s++;
  while (e > s && /\s/.test(text[e - 1])) e--;
  if (s === e) return null;
  const selected = text.slice(s, e);
  if (selected.includes("*")) return null;
  // Már meglévő hézagba nem lehet újat tenni: a kijelölés előtt páros számú csillag kell.
  if ((text.slice(0, s).match(/\*/g)?.length ?? 0) % 2 === 1) return null;
  return `${text.slice(0, s)}*${selected}*${text.slice(e)}`;
}

function rebuild(parts: StarPart[]): string {
  return parts.map((p) => (p.blank ? `*${p.text}*` : p.text)).join("");
}

/** Az n-edik hézag belsejének cseréje (`inner` csillagok nélkül). */
export function replaceBlank(text: string, n: number, inner: string, stripTags = false): string {
  let i = -1;
  return rebuild(splitStars(text, stripTags).map((p) => (p.blank && ++i === n ? { blank: true, text: inner } : p)));
}

/** Az n-edik hézag megszüntetése: a helyére sima szövegként a `plain` kerül. */
export function unwrapBlank(text: string, n: number, plain: string, stripTags = false): string {
  let i = -1;
  return rebuild(splitStars(text, stripTags).map((p) => (p.blank && ++i === n ? { blank: false, text: plain } : p)));
}

/** A hézagok nyers belseje sorrendben. */
export function blankInners(text: string, stripTags = false): string[] {
  return splitStars(text, stripTags).filter((p) => p.blank).map((p) => p.text);
}

