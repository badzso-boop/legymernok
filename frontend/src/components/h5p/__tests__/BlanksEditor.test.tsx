import { render, screen, fireEvent } from "@testing-library/react";
import { vi, describe, it, expect } from "vitest";
import BlanksEditor from "../editors/BlanksEditor";
import { newBlanksContent } from "../editors/blanksModel";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string, o?: Record<string, unknown>) => (o?.n ? `${key}#${o.n}` : key) }),
}));

describe("BlanksEditor", () => {
  it("keeps the HTML of questions that were not edited, and shows list items on separate lines", () => {
    const onChange = vi.fn();
    const content = { ...newBlanksContent(), questions: ["<ul><li>A *x*</li><li><strong>B</strong> *y*</li></ul>", "<p>C *z*</p>"] };
    render(<BlanksEditor value={content} onChange={onChange} />);

    const first = screen.getByLabelText("h5p.editor.blanksText#1") as HTMLTextAreaElement;
    expect(first.value).toBe("A *x*\nB *y*");

    fireEvent.change(screen.getByLabelText("h5p.editor.blanksText#2"), { target: { value: "C *zz*" } });
    const next = onChange.mock.calls[0][0];
    expect(next.questions[0]).toBe("<ul><li>A *x*</li><li><strong>B</strong> *y*</li></ul>");
    expect(next.questions[1]).toBe("<p>C *zz*</p>");
  });

  it("lists blanks with their alternatives, also for HTML-like answers", () => {
    const content = { ...newBlanksContent(), questions: ["<p>Tag: *&lt;p&gt;/p:a paragraph*</p>"] };
    render(<BlanksEditor value={content} onChange={vi.fn()} />);
    expect(screen.getByLabelText("h5p.editor.alternativePlaceholder#1")).toHaveValue("<p>");
    expect(screen.getByLabelText("h5p.editor.alternativePlaceholder#2")).toHaveValue("p");
  });
});
