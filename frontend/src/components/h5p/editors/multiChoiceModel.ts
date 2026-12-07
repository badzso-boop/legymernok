import { htmlToPlainText } from "../shared/html";
import type { MultiChoiceContent } from "../../../types/h5p";

export const MAX_ANSWERS = 10;

/**
 * Amit a lejátszó/pontozó hiányzó kulcsnál ténylegesen használ (a hivatalos lejátszó `defaults`-a —
 * NEM a semantics.json szerkesztő-alapértéke): így egy importált, hiányos tartalomnál is azt látja a
 * tanár, ami a kadétra vonatkozik.
 */
export const MC_BEHAVIOUR_DEFAULTS = {
  randomAnswers: false,
  singlePoint: true,
  enableRetry: true,
  enableSolutionsButton: true,
} as const;

/** Új feladat alapértelmezései a hivatalos semantics.json szerint (Moodle-be exportálva is érvényes). */
export function newMultiChoiceContent(): MultiChoiceContent {
  return {
    question: "",
    answers: [
      { text: "", correct: true, tipsAndFeedback: { tip: "", chosenFeedback: "", notChosenFeedback: "" } },
      { text: "", correct: false, tipsAndFeedback: { tip: "", chosenFeedback: "", notChosenFeedback: "" } },
    ],
    overallFeedback: [{ from: 0, to: 100 }],
    behaviour: {
      enableRetry: true,
      enableSolutionsButton: true,
      enableCheckButton: true,
      type: "auto",
      singlePoint: false,
      randomAnswers: true,
      showSolutionsRequiresInput: true,
      confirmCheckDialog: false,
      confirmRetryDialog: false,
      autoCheck: false,
      passPercentage: 100,
      showScorePoints: true,
    },
  };
}

/** Mentés előtti ellenőrzés; i18n kulcsot ad vissza, vagy null-t, ha rendben. */
export function validateMultiChoice(content: MultiChoiceContent): string | null {
  if (!htmlToPlainText(content.question ?? "").trim()) return "h5p.editor.errors.questionRequired";
  const answers = content.answers ?? [];
  if (answers.length < 2) return "h5p.editor.errors.minAnswers";
  if (answers.some((a) => !htmlToPlainText(a.text ?? "").trim())) return "h5p.editor.errors.emptyAnswer";
  if (!answers.some((a) => a.correct)) return "h5p.editor.errors.noCorrect";
  return null;
}
