import { describe, it, expect } from "vitest";
import { blankInners, replaceBlank, unwrapBlank, wrapSelection } from "../editors/starTextModel";
import { blanksPreview, newBlanksContent, previewScoreBlanks, validateBlanks } from "../editors/blanksModel";
import { dragTextPreview, formatDistractors, newDragTextContent, parseDistractors, previewScoreDragText, validateDragText } from "../editors/dragTextModel";

describe("starTextModel", () => {
  it("wraps the selection, trimming surrounding spaces", () => {
    const text = "The sky is blue.";
    expect(wrapSelection(text, 3, 8)).toBe("The *sky* is blue.");
    expect(wrapSelection(text, 8, 3)).toBe("The *sky* is blue.");
  });

  it("refuses empty selections, stars, and nesting into an existing blank", () => {
    expect(wrapSelection("abc", 1, 1)).toBeNull();
    expect(wrapSelection("a   b", 1, 4)).toBeNull();
    expect(wrapSelection("a *b* c", 0, 5)).toBeNull();
    expect(wrapSelection("a *bcd* e", 4, 5)).toBeNull();
    expect(wrapSelection("a *b* c d", 8, 9)).toBe("a *b* c *d*");
  });

  it("replaces, unwraps and lists blanks by position", () => {
    const text = "*a* and *b:tip* end";
    expect(blankInners(text)).toEqual(["a", "b:tip"]);
    expect(replaceBlank(text, 1, "c/d")).toBe("*a* and *c/d* end");
    expect(unwrapBlank(text, 0, "a")).toBe("a and *b:tip* end");
  });
});

describe("blanksModel", () => {
  const withQuestions = (...questions: string[]) => ({ ...newBlanksContent(), questions });

  it("validates blanks", () => {
    expect(validateBlanks(withQuestions("<p>no blanks</p>"))).toBe("h5p.editor.errors.noBlanks");
    expect(validateBlanks(withQuestions("<p>a * :tip*</p>"))).toBe("h5p.editor.errors.emptyBlank");
    expect(validateBlanks(withQuestions("<p>a *x/* b</p>"))).toBe("h5p.editor.errors.emptyAnswer");
    expect(validateBlanks(withQuestions("<p>a *x/y:t* b</p>"))).toBeNull();
  });

  it("preview has no solutions and numbers blanks across questions", () => {
    const { content, meta } = blanksPreview(withQuestions("<p>*a:tip* x</p>", "", "<p>*b*</p>"));
    expect(meta.blankCount).toBe(2);
    expect(JSON.stringify(content)).not.toContain("questions");
    expect(content.segments?.[0][1]).toEqual({ type: "blank", index: 0, tip: "tip" });
    expect(content.segments?.[1][1]).toEqual({ type: "blank", index: 1 });
  });

  it("preview scoring respects case sensitivity", () => {
    const c = withQuestions("<p>*Paris/Párizs*</p>");
    expect(previewScoreBlanks(c, ["paris"]).passed).toBe(false);
    expect(previewScoreBlanks({ ...c, behaviour: { caseSensitive: false } }, ["paris"]).passed).toBe(true);
    expect(previewScoreBlanks(c, ["x"]).feedback).toEqual({ blanks: [{ index: 0, correct: false, solution: "Paris/Párizs" }], showSolutions: true });
  });
});

describe("dragTextModel", () => {
  const withText = (textField: string, distractors = "") => ({ ...newDragTextContent(), textField, distractors });

  it("validates text and words", () => {
    expect(validateDragText(withText(""))).toBe("h5p.editor.errors.textRequired");
    expect(validateDragText(withText("no words"))).toBe("h5p.editor.errors.noBlanks");
    expect(validateDragText(withText("a * * b"))).toBe("h5p.editor.errors.emptyBlank");
    expect(validateDragText(withText("a *cat* b"))).toBeNull();
  });

  it("round-trips distractors", () => {
    expect(parseDistractors("*dog* *mouse:hint* junk")).toEqual(["dog", "mouse"]);
    expect(formatDistractors(["dog", "mouse"])).toBe("*dog* *mouse*");
  });

  it("preview hides the mapping and includes distractors in the word pool", () => {
    const { content, meta } = dragTextPreview(withText("A *cat:pet\\+Yes* sat.", "*dog*"));
    expect(meta.blankCount).toBe(1);
    expect(content.textField).toBeUndefined();
    expect(content.segments?.[1]).toEqual({ type: "blank", index: 0, tip: "pet" });
    expect(content.words).toEqual(["cat", "dog"]);
    expect(JSON.stringify(content)).not.toContain("Yes");
  });

  it("preview scoring gives per-zone feedback", () => {
    const c = withText("*cat\\+Yes\\-No* *mat*");
    const r = previewScoreDragText(c, ["mat", null]);
    expect(r.score).toBe(0);
    expect(r.feedback).toEqual({
      blanks: [{ index: 0, correct: false, solution: "cat", feedback: "No" }, { index: 1, correct: false, solution: "mat" }],
      showSolutions: true,
    });
    expect(previewScoreDragText(c, ["cat", "mat"]).passed).toBe(true);
  });
});
