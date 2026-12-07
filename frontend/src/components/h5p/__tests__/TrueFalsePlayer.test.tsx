import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { vi, describe, it, expect } from "vitest";
import TrueFalsePlayer from "../players/TrueFalsePlayer";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string) => key }),
}));
vi.mock("../../../api/client", () => ({ h5pApi: { getMedia: vi.fn() } }));

const getRetroBtn = (label: string): HTMLButtonElement =>
  screen.getByText(label).closest(".button-group")!.querySelector("button")!;

describe("TrueFalsePlayer", () => {
  it("disables check until an answer is chosen, then shows the result and correct answer", async () => {
    const onSubmit = vi.fn().mockResolvedValue({
      score: 0, maxScore: 1, percentage: 0, passed: false, submittedAt: null,
      feedback: { correct: false, correctAnswer: false, showSolutions: true, message: "Nézz utána!" },
    });
    render(<TrueFalsePlayer missionId="m1" content={{ question: "<p>A Föld lapos.</p>" }} meta={{}} onSubmit={onSubmit} />);

    expect(getRetroBtn("h5p.player.check")).toBeDisabled();
    fireEvent.click(screen.getByText("h5p.player.true").closest("button")!);
    fireEvent.click(getRetroBtn("h5p.player.check"));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ answer: true }));
    await waitFor(() =>
      expect(screen.getByText("h5p.player.true").closest("button")).toHaveAttribute("data-state", "incorrect"),
    );
    expect(screen.getByText("h5p.player.false").closest("button")).toHaveAttribute("data-state", "missed");
    expect(screen.getByText("Nézz utána!")).toBeInTheDocument();
  });
});
