import { htmlToPlainText } from "../shared/html";
import type { SingleChoiceSetContent } from "../../../types/h5p";

export const SCS_MIN_ANSWERS = 2;
export const SCS_MAX_ANSWERS = 4;
export const SCS_MAX_QUESTIONS = 30;

/** Új kérdés: két üres válasszal (az első a helyes — a H5P formátum szerint). */
export function newSingleChoiceQuestion(): SingleChoiceSetContent["choices"][number] {
  return { question: "", answers: ["", ""] };
}

/** Új villámkvíz a hivatalos semantics.json alapértékeivel. */
export function newSingleChoiceSetContent(): SingleChoiceSetContent {
  return {
    choices: [newSingleChoiceQuestion()],
    overallFeedback: [{ from: 0, to: 100 }],
    behaviour: {
      autoContinue: true,
      timeoutCorrect: 2000,
      timeoutWrong: 3000,
      soundEffectsEnabled: true,
      enableRetry: true,
      enableSolutionsButton: true,
      passPercentage: 100,
    },
  };
}

export function validateSingleChoiceSet(content: SingleChoiceSetContent): string | null {
  const choices = content.choices ?? [];
  if (choices.length === 0) return "h5p.editor.errors.noQuestions";
  for (const choice of choices) {
    if (!htmlToPlainText(choice.question ?? "").trim()) return "h5p.editor.errors.questionRequired";
    if ((choice.answers ?? []).length < SCS_MIN_ANSWERS) return "h5p.editor.errors.minAnswers";
    if (choice.answers.some((a) => !htmlToPlainText(a ?? "").trim())) return "h5p.editor.errors.emptyAnswer";
  }
  return null;
}
