import { htmlToPlainText } from "../shared/html";
import { machineName } from "../players/typeLabels";
import { newMultiChoiceContent, validateMultiChoice } from "./multiChoiceModel";
import { newTrueFalseContent, validateTrueFalse } from "./trueFalseModel";
import { newBlanksContent, validateBlanks } from "./blanksModel";
import { newDragTextContent, validateDragText } from "./dragTextModel";
import type {
  BlanksContent,
  DragTextContent,
  H5PJson,
  MultiChoiceContent,
  QuestionSetChild,
  QuestionSetContent,
  TrueFalseContent,
} from "../../../types/h5p";

export const QS_MAX_QUESTIONS = 50;

/** A kérdéssor gyermek-típusai (a backend `QuestionSetScorer` párja) a natív regiszter verziójával. */
export const QS_CHILD_TYPES = {
  "H5P.MultiChoice": { version: "1.16", create: newMultiChoiceContent, validate: (c: H5PJson) => validateMultiChoice(c as MultiChoiceContent) },
  "H5P.TrueFalse": { version: "1.8", create: newTrueFalseContent, validate: (c: H5PJson) => validateTrueFalse(c as TrueFalseContent) },
  "H5P.Blanks": { version: "1.14", create: newBlanksContent, validate: (c: H5PJson) => validateBlanks(c as BlanksContent) },
  "H5P.DragText": { version: "1.10", create: newDragTextContent, validate: (c: H5PJson) => validateDragText(c as DragTextContent) },
} as const;
export type QsChildType = keyof typeof QS_CHILD_TYPES;

export const isQsChildType = (lib: string): lib is QsChildType => lib in QS_CHILD_TYPES;

/** Az `override.*` értékei a szerkesztőben: „kérdésenként” (nincs felülírás), mindenhol be, mindenhol ki. */
export type OverrideChoice = "" | "on" | "off";

/** Új kérdéssor a hivatalos semantics.json / questionset.js alapértékeivel. */
export function newQuestionSetContent(): QuestionSetContent {
  return {
    introPage: { showIntroPage: false, title: "", introduction: "" },
    progressType: "dots",
    passPercentage: 50,
    questions: [],
    disableBackwardsNavigation: false,
    randomQuestions: false,
    endGame: {
      showResultPage: true,
      showSolutionButton: true,
      showRetryButton: true,
      overallFeedback: [{ from: 0, to: 100 }],
    },
    override: { checkButton: true },
  };
}

function newSubContentId(): string {
  return typeof crypto !== "undefined" && "randomUUID" in crypto
    ? crypto.randomUUID()
    : `${Date.now().toString(16)}-${Math.random().toString(16).slice(2)}`;
}

/** Új gyermek a kiválasztott típusból (`library` = „gépnév fő.mellék”, ahogy a H5P tárolja). */
export function newQuestionSetChild(type: QsChildType): QuestionSetChild {
  return {
    library: `${type} ${QS_CHILD_TYPES[type].version}`,
    params: QS_CHILD_TYPES[type].create(),
    subContentId: newSubContentId(),
    metadata: { contentType: type, license: "U", title: "Untitled" },
  };
}

/** Egy kérdés rövid szövege a listához. */
export function childSummary(child: QuestionSetChild): string {
  const p = child.params as Record<string, unknown>;
  const pick = (v: unknown) => (typeof v === "string" ? v : "");
  const raw =
    pick(p.question) ||
    pick(p.text) ||
    (Array.isArray(p.questions) ? pick(p.questions[0]) : "") ||
    pick(p.taskDescription) ||
    pick(p.textField);
  const plain = htmlToPlainText(raw).replace(/\s+/g, " ").trim();
  return plain.length > 70 ? `${plain.slice(0, 70)}…` : plain;
}

/** Mentés előtti ellenőrzés (a szerver `QuestionSetScorer.validateContent` párja): i18n kulcs és a kérdés sorszáma. */
export function validateQuestionSetDetailed(content: QuestionSetContent): { key: string; question?: number } | null {
  const questions = content.questions ?? [];
  if (questions.length === 0) return { key: "h5p.editor.errors.noQuestions" };
  for (let i = 0; i < questions.length; i++) {
    const lib = machineName(questions[i].library ?? "");
    if (!isQsChildType(lib)) return { key: "h5p.editor.errors.unsupportedChild", question: i };
    const error = QS_CHILD_TYPES[lib].validate(questions[i].params ?? {});
    if (error) return { key: error, question: i };
  }
  if ((content.poolSize ?? 0) < 0) return { key: "h5p.editor.errors.poolSize" };
  return null;
}

export function validateQuestionSet(content: QuestionSetContent): string | null {
  return validateQuestionSetDetailed(content)?.key ?? null;
}
