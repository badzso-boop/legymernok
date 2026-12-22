import { render, screen, fireEvent, within } from "@testing-library/react";
import { vi, describe, it, expect } from "vitest";
import { useState } from "react";
import QuestionSetEditor from "../editors/QuestionSetEditor";
import { childSummary, newQuestionSetChild, newQuestionSetContent, validateQuestionSet, validateQuestionSetDetailed } from "../editors/questionSetModel";
import type { QuestionSetContent } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string) => key }),
}));

describe("questionSetModel", () => {
  it("creates children with the native library version and a subContentId", () => {
    const child = newQuestionSetChild("H5P.Blanks");
    expect(child.library).toBe("H5P.Blanks 1.14");
    expect(child.subContentId).toBeTruthy();
    expect(newQuestionSetChild("H5P.MultiChoice").subContentId).not.toBe(child.subContentId);
  });

  it("validates questions and points at the failing one", () => {
    const empty = newQuestionSetContent();
    expect(validateQuestionSet(empty)).toBe("h5p.editor.errors.noQuestions");

    const tf = newQuestionSetChild("H5P.TrueFalse");
    tf.params = { ...tf.params, question: "<p>Állítás</p>" };
    const blanks = newQuestionSetChild("H5P.Blanks");
    expect(validateQuestionSetDetailed({ ...empty, questions: [tf, blanks] })).toEqual({ key: "h5p.editor.errors.noBlanks", question: 1 });

    const drag = { library: "H5P.DragQuestion 1.14", params: {} };
    expect(validateQuestionSetDetailed({ ...empty, questions: [drag] })).toEqual({ key: "h5p.editor.errors.unsupportedChild", question: 0 });

    blanks.params = { ...blanks.params, questions: ["<p>F = m · *a*</p>"] };
    expect(validateQuestionSet({ ...empty, questions: [tf, blanks] })).toBeNull();
  });

  it("summarises a child by its question text", () => {
    const mc = newQuestionSetChild("H5P.MultiChoice");
    mc.params = { ...mc.params, question: "<p>Newton <strong>III.</strong> törvénye?</p>" };
    expect(childSummary(mc)).toBe("Newton III. törvénye?");
  });
});

const Harness = ({ initial, onChange }: { initial: QuestionSetContent; onChange?: (c: QuestionSetContent) => void }) => {
  const [value, setValue] = useState(initial);
  return <QuestionSetEditor value={value} onChange={(c) => { setValue(c); onChange?.(c); }} />;
};

describe("QuestionSetEditor", () => {
  it("adds, reorders and removes questions, and opens the child's own editor", () => {
    let latest: QuestionSetContent = newQuestionSetContent();
    render(<Harness initial={latest} onChange={(c) => (latest = c)} />);

    fireEvent.click(screen.getByText("+ h5p.types.trueFalse"));
    fireEvent.click(screen.getByText("+ h5p.types.blanks"));
    expect(latest.questions.map((q) => q.library)).toEqual(["H5P.TrueFalse 1.8", "H5P.Blanks 1.14"]);
    // az új kérdés szerkesztője nyitva (a hézagkitöltés „Hézag lesz” gombjával)
    expect(screen.getByText("[*] h5p.editor.makeBlank")).toBeInTheDocument();

    const rows = () => screen.getAllByTestId("h5p-qs-row");
    fireEvent.click(within(rows()[1]).getAllByRole("button", { name: "h5p.editor.moveUp" })[0]); // a sorfejléc gombja; a nyitott gyermek-szerkesztőnek is van
    expect(latest.questions.map((q) => q.library)).toEqual(["H5P.Blanks 1.14", "H5P.TrueFalse 1.8"]);

    fireEvent.click(within(rows()[0]).getAllByRole("button", { name: "h5p.editor.removeQuestion" })[0]);
    expect(latest.questions.map((q) => q.library)).toEqual(["H5P.TrueFalse 1.8"]);
  });

  it("edits a child through its own editor, keeping its subContentId", () => {
    const tf = newQuestionSetChild("H5P.TrueFalse");
    let latest: QuestionSetContent = { ...newQuestionSetContent(), questions: [tf] };
    render(<Harness initial={latest} onChange={(c) => (latest = c)} />);

    fireEvent.click(screen.getByLabelText("h5p.editor.qsEdit"));
    fireEvent.change(screen.getByLabelText("h5p.editor.statement"), { target: { value: "Vákuumban van tolóerő" } });
    expect(latest.questions[0].params.question).toBe("<p>Vákuumban van tolóerő</p>");
    expect(latest.questions[0].subContentId).toBe(tf.subContentId);
  });
});
