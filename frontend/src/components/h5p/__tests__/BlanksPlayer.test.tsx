import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { vi, describe, it, expect } from "vitest";
import BlanksPlayer from "../players/BlanksPlayer";
import type { BlanksContent, H5PAttemptResponse } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string, o?: Record<string, unknown>) => (o?.solution ? `${key}:${o.solution}` : key) }),
}));

const getRetroBtn = (label: string): HTMLButtonElement =>
  screen.getByText(label).closest(".button-group")!.querySelector("button")!;

const content: BlanksContent = {
  text: "<p>Töltsd ki!</p>",
  segments: [
    [
      { type: "text", html: "<p>Az ég " },
      { type: "blank", index: 0, tip: "nézz fel" },
      { type: "text", html: ", a fű " },
      { type: "blank", index: 1 },
      { type: "text", html: ".</p>" },
    ],
  ],
  behaviour: { enableRetry: true },
};

const result = (passed: boolean, blanks: { index: number; correct: boolean; solution?: string }[]): H5PAttemptResponse => ({
  score: blanks.filter((b) => b.correct).length, maxScore: blanks.length, percentage: 0, passed, submittedAt: null,
  feedback: { blanks, showSolutions: blanks.some((b) => b.solution) },
});

describe("BlanksPlayer", () => {
  it("renders inputs inside the paragraph and submits answers in blank order", async () => {
    const onSubmit = vi.fn().mockResolvedValue(result(true, [{ index: 0, correct: true }, { index: 1, correct: true }]));
    const onComplete = vi.fn();
    render(<BlanksPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={onSubmit} onComplete={onComplete} />);

    const first = screen.getByTestId("h5p-blank-0");
    // a mező a <p>-n belül van, nem tördeli szét a mondatot
    expect(first.closest("p")).toHaveTextContent("Az ég");
    expect(first).toHaveAttribute("autocapitalize", "off");

    fireEvent.change(screen.getByTestId("h5p-blank-1"), { target: { value: "zöld" } });
    fireEvent.change(first, { target: { value: "kék" } });
    fireEvent.click(getRetroBtn("h5p.player.check"));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ answers: ["kék", "zöld"] }));
    await waitFor(() => expect(first).toHaveAttribute("data-state", "correct"));
    expect(first).toBeDisabled();
    fireEvent.click(getRetroBtn("h5p.player.next"));
    expect(onComplete).toHaveBeenCalled();
  });

  it("shows the tip on demand", () => {
    render(<BlanksPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={vi.fn()} />);
    const tipButtons = screen.getAllByLabelText("h5p.player.tip");
    expect(tipButtons).toHaveLength(1);
    fireEvent.click(tipButtons[0]);
    expect(tipButtons[0]).toHaveAttribute("aria-expanded", "true");
  });

  it("marks wrong blanks, shows a sent solution and resets on retry", async () => {
    const onSubmit = vi.fn().mockResolvedValue(result(false, [{ index: 0, correct: false, solution: "kék" }, { index: 1, correct: true }]));
    render(<BlanksPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={onSubmit} />);

    fireEvent.change(screen.getByTestId("h5p-blank-0"), { target: { value: "piros" } });
    fireEvent.click(getRetroBtn("h5p.player.check"));
    await waitFor(() => expect(screen.getByTestId("h5p-blank-0")).toHaveAttribute("data-state", "incorrect"));
    expect(screen.getByTestId("h5p-solution-0")).toHaveTextContent("kék");
    expect(screen.queryByText("h5p.player.next")).not.toBeInTheDocument();

    fireEvent.click(getRetroBtn("h5p.player.retry"));
    expect(screen.getByTestId("h5p-blank-0")).toHaveValue("");
    expect(screen.getByTestId("h5p-blank-0")).toHaveAttribute("data-state", "idle");
  });

  it("offers Next without a new attempt when already passed", () => {
    const onComplete = vi.fn();
    render(<BlanksPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={vi.fn()} onComplete={onComplete} alreadyPassed />);
    fireEvent.click(getRetroBtn("h5p.player.next"));
    expect(onComplete).toHaveBeenCalled();
  });
});
