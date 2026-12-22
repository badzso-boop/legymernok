import { render, screen, fireEvent, waitFor, within } from "@testing-library/react";
import { vi, describe, it, expect } from "vitest";
import DragTextPlayer from "../players/DragTextPlayer";
import type { DragTextContent } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string, o?: Record<string, unknown>) => (o?.solution ? `${key}:${o.solution}` : key) }),
}));

const getRetroBtn = (label: string): HTMLButtonElement =>
  screen.getByText(label).closest(".button-group")!.querySelector("button")!;

const content: DragTextContent = {
  taskDescription: "<p>Húzd a helyére!</p>",
  segments: [
    { type: "text", text: "A " },
    { type: "blank", index: 0 },
    { type: "text", text: " ül a\n" },
    { type: "blank", index: 1, tip: "puha" },
    { type: "text", text: "-n." },
  ],
  words: ["szőnyeg", "macska", "kutya"],
  behaviour: { enableRetry: true },
};

const pool = () => screen.getByRole("group", { name: "h5p.player.wordPool" });
const word = (text: string) => within(pool()).getByText(text);

describe("DragTextPlayer", () => {
  it("tap mode: word then gap places it; occupied gap swaps back; submits word texts", async () => {
    const onSubmit = vi.fn().mockResolvedValue({
      score: 2, maxScore: 2, percentage: 100, passed: true, submittedAt: null,
      feedback: { blanks: [{ index: 0, correct: true }, { index: 1, correct: true }], showSolutions: true },
    });
    render(<DragTextPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={onSubmit} onComplete={vi.fn()} />);

    fireEvent.click(word("kutya"));
    expect(word("kutya")).toHaveAttribute("aria-pressed", "true");
    fireEvent.click(screen.getByTestId("h5p-zone-0"));
    expect(screen.getByTestId("h5p-zone-0")).toHaveTextContent("kutya");
    expect(within(pool()).queryByText("kutya")).not.toBeInTheDocument();

    // foglalt helyre új szó: a régi visszakerül a pool-ba
    fireEvent.click(word("macska"));
    fireEvent.click(screen.getByTestId("h5p-zone-0"));
    expect(screen.getByTestId("h5p-zone-0")).toHaveTextContent("macska");
    expect(word("kutya")).toBeInTheDocument();

    fireEvent.click(word("szőnyeg"));
    fireEvent.click(screen.getByTestId("h5p-zone-1"));
    fireEvent.click(getRetroBtn("h5p.player.check"));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ placements: ["macska", "szőnyeg"] }));
    await waitFor(() => expect(screen.getByTestId("h5p-zone-0")).toHaveAttribute("data-state", "correct"));
    expect(screen.getByTestId("h5p-zone-0")).toBeDisabled();
  });

  it("tapping a filled gap without a selection returns the word; empty gaps submit null", async () => {
    const onSubmit = vi.fn().mockResolvedValue({
      score: 0, maxScore: 2, percentage: 0, passed: false, submittedAt: null,
      feedback: { blanks: [{ index: 0, correct: false, solution: "macska" }, { index: 1, correct: false, solution: "szőnyeg" }], showSolutions: true },
    });
    render(<DragTextPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={onSubmit} />);

    fireEvent.click(word("kutya"));
    fireEvent.click(screen.getByTestId("h5p-zone-1"));
    fireEvent.click(screen.getByTestId("h5p-zone-1"));
    expect(screen.getByTestId("h5p-zone-1")).toHaveAttribute("data-state", "empty");

    fireEvent.click(word("kutya"));
    fireEvent.click(screen.getByTestId("h5p-zone-0"));
    fireEvent.click(getRetroBtn("h5p.player.check"));
    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ placements: ["kutya", null] }));
    await waitFor(() => expect(screen.getByTestId("h5p-solution-0")).toHaveTextContent("macska"));

    fireEvent.click(getRetroBtn("h5p.player.retry"));
    expect(screen.getByTestId("h5p-zone-0")).toHaveAttribute("data-state", "empty");
    expect(word("kutya")).toBeInTheDocument();
  });

  it("renders the text as plain text with line breaks preserved", () => {
    render(<DragTextPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={vi.fn()} />);
    expect(screen.getByTestId("h5p-dragtext-text").textContent).toContain(" ül a\n");
  });

  it("offers Next without a new attempt when already passed", () => {
    const onComplete = vi.fn();
    render(<DragTextPlayer missionId="m1" content={content} meta={{ blankCount: 2 }} onSubmit={vi.fn()} onComplete={onComplete} alreadyPassed />);
    fireEvent.click(getRetroBtn("h5p.player.next"));
    expect(onComplete).toHaveBeenCalled();
  });
});
