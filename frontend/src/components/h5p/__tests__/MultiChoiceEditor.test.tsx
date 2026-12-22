import { describe, it, expect } from "vitest";
import { newMultiChoiceContent, validateMultiChoice } from "../editors/multiChoiceModel";
import { newTrueFalseContent, validateTrueFalse } from "../editors/trueFalseModel";
import { newSingleChoiceSetContent, validateSingleChoiceSet } from "../editors/singleChoiceSetModel";

describe("H5P editor validation", () => {
  it("requires question, non-empty answers and a correct answer", () => {
    const c = newMultiChoiceContent();
    expect(validateMultiChoice(c)).toBe("h5p.editor.errors.questionRequired");
    c.question = "<p>Kérdés</p>";
    expect(validateMultiChoice(c)).toBe("h5p.editor.errors.emptyAnswer");
    c.answers = [{ text: "<p>A</p>", correct: false }, { text: "<p>B</p>", correct: false }];
    expect(validateMultiChoice(c)).toBe("h5p.editor.errors.noCorrect");
    c.answers[1].correct = true;
    expect(validateMultiChoice(c)).toBeNull();
  });

  it("new content uses the official semantics defaults", () => {
    expect(newMultiChoiceContent().behaviour).toMatchObject({ type: "auto", singlePoint: false, passPercentage: 100, enableRetry: true });
    const tf = newTrueFalseContent();
    expect(tf.correct).toBe("true");
    expect(validateTrueFalse(tf)).toBe("h5p.editor.errors.questionRequired");
  });

  it("single choice set requires filled questions and answers", () => {
    const c = newSingleChoiceSetContent();
    expect(validateSingleChoiceSet(c)).toBe("h5p.editor.errors.questionRequired");
    c.choices[0] = { question: "<p>Q</p>", answers: ["<p>A</p>", ""] };
    expect(validateSingleChoiceSet(c)).toBe("h5p.editor.errors.emptyAnswer");
    c.choices[0].answers[1] = "<p>B</p>";
    expect(validateSingleChoiceSet(c)).toBeNull();
    expect(validateSingleChoiceSet({ ...c, choices: [] })).toBe("h5p.editor.errors.noQuestions");
  });
});
