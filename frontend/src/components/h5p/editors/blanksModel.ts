import { htmlToPlainText } from "../shared/html";
import { parseBlanks, splitBlanks } from "../shared/starMarkup";
import type { BlankFeedback, BlanksContent, BlanksSegment, H5PAttemptResponse } from "../../../types/h5p";

/** A lejátszó tényleges alapértékei (blanks.js defaults) — importált, hiányos tartalomnál is ezt látja a tanár. */
export const BLANKS_BEHAVIOUR_DEFAULTS = {
  enableRetry: true,
  enableSolutionsButton: true,
  caseSensitive: true,
  acceptSpellingErrors: false,
  showSolutionsRequiresInput: true,
} as const;

/** Új hézagkitöltés a hivatalos semantics.json alapértékeivel. */
export function newBlanksContent(): BlanksContent {
  return {
    text: "",
    questions: [""],
    overallFeedback: [{ from: 0, to: 100 }],
    behaviour: {
      enableRetry: true,
      enableSolutionsButton: true,
      enableCheckButton: true,
      autoCheck: false,
      caseSensitive: true,
      showSolutionsRequiresInput: true,
      separateLines: false,
      confirmCheckDialog: false,
      confirmRetryDialog: false,
      acceptSpellingErrors: false,
    },
  };
}

/** Mentés előtti ellenőrzés (a szerver `BlanksScorer.validateContent` párja); i18n kulcs vagy null. */
export function validateBlanks(content: BlanksContent): string | null {
  const blanks = (content.questions ?? []).flatMap((q) => splitBlanks(q ?? "").filter((p) => p.blank));
  if (blanks.length === 0) return "h5p.editor.errors.noBlanks";
  const solutions = blanks.map((b) => parseBlanks(b.text).solutions);
  if (solutions.some((alts) => alts.every((s) => !s.trim()))) return "h5p.editor.errors.emptyBlank";
  // Egy üres változat az üresen hagyott hézagot helyesnek fogadná el.
  if (solutions.some((alts) => alts.some((s) => !s.trim()))) return "h5p.editor.errors.emptyAnswer";
  if (!(content.questions ?? []).some((q) => htmlToPlainText(q ?? "").trim())) return "h5p.editor.errors.textRequired";
  return null;
}

/** Előnézethez: a lejátszónak szánt (megoldás nélküli) alak, ahogy a szerver `sanitizeForPlayer`-e adná. */
export function blanksPreview(content: BlanksContent): { content: BlanksContent; meta: { blankCount: number } } {
  let index = 0;
  const segments: BlanksSegment[][] = (content.questions ?? []).filter(Boolean).map((q) =>
    splitBlanks(q).map((p): BlanksSegment => {
      if (!p.blank) return { type: "text", html: p.text };
      const tip = parseBlanks(p.text).tip;
      return tip ? { type: "blank", index: index++, tip } : { type: "blank", index: index++ };
    }),
  );
  const { questions: _questions, ...rest } = content;
  void _questions;
  return { content: { ...rest, segments }, meta: { blankCount: index } };
}

/**
 * Előnézeti ellenőrzés a böngészőben — csak a tanárnak, egyszerűsítve (pontos egyezés, elgépelés-tűrés
 * nélkül). A kadétnak mindig a szerver pontoz.
 */
export function previewScoreBlanks(content: BlanksContent, answers: string[]): H5PAttemptResponse {
  const caseSensitive = content.behaviour?.caseSensitive !== false;
  const norm = (s: string) => (caseSensitive ? s.trim() : s.trim().toLowerCase());
  const blanks = (content.questions ?? []).filter(Boolean).flatMap((q) => splitBlanks(q).filter((p) => p.blank).map((p) => parseBlanks(p.text)));
  const items: BlankFeedback["blanks"] = blanks.map((b, i) => {
    const correct = b.solutions.some((s) => norm(s) === norm(answers[i] ?? ""));
    return correct ? { index: i, correct } : { index: i, correct, solution: b.solutions.join("/") };
  });
  const score = items.filter((b) => b.correct).length;
  return {
    score, maxScore: items.length, percentage: items.length ? Math.round((100 * score) / items.length) : 100,
    passed: score === items.length, submittedAt: null, feedback: { blanks: items, showSolutions: true },
  };
}
