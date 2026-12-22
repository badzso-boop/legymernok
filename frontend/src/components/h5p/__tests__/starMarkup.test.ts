import { describe, it, expect } from "vitest";
import { formatBlanks, formatDragText, jsTrim, parseBlanks, parseDragText, splitBlanks, splitDragText } from "../shared/starMarkup";

/** Ugyanazok az esetek, mint a backend StarMarkupParserTest-ben. */
describe("starMarkup", () => {
  it("separates text and blanks", () => {
    expect(splitBlanks("<p>The *sky* is *blue*.</p>")).toEqual([
      { blank: false, text: "<p>The " }, { blank: true, text: "sky" }, { blank: false, text: " is " },
      { blank: true, text: "blue" }, { blank: false, text: ".</p>" },
    ]);
  });

  it("keeps an empty pair as text and continues after it", () => {
    expect(splitBlanks("a ** *x*")).toEqual([{ blank: false, text: "a ** " }, { blank: true, text: "x" }]);
    expect(splitBlanks("a *<b></b>* b")).toEqual([{ blank: false, text: "a *<b></b>* b" }]);
  });

  it("treats an unpaired star as text", () => {
    expect(splitDragText("2 * 3 = *6*. And *")).toEqual([
      { blank: false, text: "2 " }, { blank: true, text: " 3 = " }, { blank: false, text: "6" }, { blank: true, text: ". And " },
    ]);
    expect(splitDragText("only *one")).toEqual([{ blank: false, text: "only *one" }]);
  });

  it("parses Blanks alternatives, tip, tags and entities", () => {
    expect(parseBlanks("dog / hound :an animal")).toEqual({ solutions: ["dog", "hound"], tip: "an animal" });
    expect(parseBlanks("<strong>Tom</strong> &amp; Jerry")).toEqual({ solutions: ["Tom & Jerry"], tip: null });
    expect(parseBlanks("x:")).toEqual({ solutions: ["x"], tip: null });
  });

  it("parses DragText tip and feedbacks", () => {
    expect(parseDragText("word:hint\\+Yes!\\-No...")).toEqual({ text: "word", tip: "hint", correctFeedback: "Yes!", incorrectFeedback: "No..." });
    expect(parseDragText("word ")).toEqual({ text: "word", tip: null, correctFeedback: null, incorrectFeedback: null });
    expect(parseDragText("two words\\-wrong")).toEqual({ text: "two words", tip: null, correctFeedback: null, incorrectFeedback: "wrong" });
  });

  it("strips attribute tags so no solution leaks into the tip", () => {
    expect(parseBlanks('<span style="color:red">Paris</span>')).toEqual({ solutions: ["Paris"], tip: null });
  });

  it("decodes DragText entities like the official HTML insertion", () => {
    expect(parseDragText("don&#039;t:it&apos;s\\+a &amp; b")).toEqual({ text: "don't", tip: "it's", correctFeedback: "a & b", incorrectFeedback: null });
    expect(parseDragText("a &amp; b", false).text).toBe("a &amp; b");
  });

  it("jsTrim removes nbsp too", () => {
    expect(jsTrim("\u00A0 x \t")).toBe("x");
  });

  it("formats markup that parses back to the same values", () => {
    const blanks = formatBlanks([" dog ", "hound"], " animal ");
    expect(blanks).toBe("*dog/hound:animal*");
    // üres hézag nem tűnhet el (a ** nem hézag)
    expect(formatBlanks([""], "")).toBe("* *");
    expect(splitBlanks(formatBlanks([""], ""))).toEqual([{ blank: true, text: " " }]);
    expect(formatDragText({ text: "" })).toBe("* *");
    expect(parseBlanks(blanks.slice(1, -1))).toEqual({ solutions: ["dog", "hound"], tip: "animal" });
    const drag = formatDragText({ text: "cat", tip: "pet", correctFeedback: "Yes", incorrectFeedback: "No" });
    expect(drag).toBe("*cat:pet\\+Yes\\-No*");
    expect(parseDragText(drag.slice(1, -1))).toEqual({ text: "cat", tip: "pet", correctFeedback: "Yes", incorrectFeedback: "No" });
  });
});
