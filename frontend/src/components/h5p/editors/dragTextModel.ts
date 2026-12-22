import { decodeEntities, parseDragText, splitDragText } from "../shared/starMarkup";
import { escapeHtml } from "../shared/html";
import type { BlankFeedback, DragTextContent, DragTextSegment, H5PAttemptResponse } from "../../../types/h5p";

export const DRAGTEXT_BEHAVIOUR_DEFAULTS = {
  enableRetry: true,
  enableSolutionsButton: true,
} as const;

/** Új szóbehúzás a hivatalos semantics.json alapértékeivel. */
export function newDragTextContent(): DragTextContent {
  return {
    taskDescription: "",
    textField: "",
    distractors: "",
    overallFeedback: [{ from: 0, to: 100 }],
    behaviour: {
      enableRetry: true,
      enableSolutionsButton: true,
      enableCheckButton: true,
      instantFeedback: false,
    },
  };
}

/** A zavaró szavak listája a `distractors` mezőből (`*a* *b*`). */
export function parseDistractors(distractors: string | undefined): string[] {
  return splitDragText(distractors ?? "").filter((p) => p.blank && p.text.trim()).map((p) => parseDragText(p.text).text);
}

/** A szavak escape-elve kerülnek a tartalomba (a H5P htmlspecialchars-szal tárolja a mezőt). */
export const formatDistractors = (words: string[]) => words.map((w) => `*${escapeHtml(w)}*`).join(" ");

/** Mentés előtti ellenőrzés (a szerver `DragTextScorer.validateContent` párja). */
export function validateDragText(content: DragTextContent): string | null {
  const text = content.textField ?? "";
  if (!text.trim()) return "h5p.editor.errors.textRequired";
  const zones = splitDragText(text).filter((p) => p.blank);
  if (zones.length === 0) return "h5p.editor.errors.noBlanks";
  if (zones.some((z) => !parseDragText(z.text).text.trim())) return "h5p.editor.errors.emptyBlank";
  return null;
}

/** Előnézethez: a szerver `sanitizeForPlayer` alakja (a szavak itt nincsenek keverve). */
export function dragTextPreview(content: DragTextContent): { content: DragTextContent; meta: { blankCount: number } } {
  let index = 0;
  const words: string[] = [];
  const segments = splitDragText(content.textField ?? "").map((p): DragTextSegment => {
    if (!p.blank) return { type: "text", text: decodeEntities(p.text) };
    const solution = parseDragText(p.text);
    words.push(solution.text);
    return solution.tip ? { type: "blank", index: index++, tip: solution.tip } : { type: "blank", index: index++ };
  });
  words.push(...parseDistractors(content.distractors));
  const { textField: _t, distractors: _d, ...rest } = content;
  void _t;
  void _d;
  return { content: { ...rest, segments, words: [...words].sort((a, b) => a.localeCompare(b)) }, meta: { blankCount: index } };
}

/** Előnézeti ellenőrzés a böngészőben — csak a tanárnak; a kadétnak a szerver pontoz. */
export function previewScoreDragText(content: DragTextContent, placements: (string | null)[]): H5PAttemptResponse {
  const zones = splitDragText(content.textField ?? "").filter((p) => p.blank).map((p) => parseDragText(p.text));
  const items: BlankFeedback["blanks"] = zones.map((z, i) => {
    const correct = placements[i] === z.text;
    const feedback = correct ? z.correctFeedback : placements[i] != null ? z.incorrectFeedback : null;
    return { index: i, correct, ...(correct ? {} : { solution: z.text }), ...(feedback ? { feedback } : {}) };
  });
  const score = items.filter((b) => b.correct).length;
  return {
    score, maxScore: items.length, percentage: items.length ? Math.round((100 * score) / items.length) : 100,
    passed: score === items.length, submittedAt: null, feedback: { blanks: items, showSolutions: true },
  };
}
