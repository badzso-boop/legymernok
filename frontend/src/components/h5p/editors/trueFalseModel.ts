import { htmlToPlainText } from "../shared/html";
import type { TrueFalseContent } from "../../../types/h5p";

export function newTrueFalseContent(): TrueFalseContent {
  return {
    question: "",
    correct: "true",
    behaviour: {
      enableRetry: true,
      enableSolutionsButton: true,
      enableCheckButton: true,
      confirmCheckDialog: false,
      confirmRetryDialog: false,
      autoCheck: false,
      feedbackOnCorrect: "",
      feedbackOnWrong: "",
    },
  };
}

export function validateTrueFalse(content: TrueFalseContent): string | null {
  return htmlToPlainText(content.question ?? "").trim() ? null : "h5p.editor.errors.questionRequired";
}
