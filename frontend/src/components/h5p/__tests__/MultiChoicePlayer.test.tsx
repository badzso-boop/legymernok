import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { vi, describe, it, expect } from "vitest";
import MultiChoicePlayer from "../players/MultiChoicePlayer";
import type { H5PAttemptResponse, MultiChoiceContent } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string) => key }),
}));
vi.mock("../../../api/client", () => ({ h5pApi: { getMedia: vi.fn() } }));

const getRetroBtn = (label: string): HTMLButtonElement =>
  screen.getByText(label).closest(".button-group")!.querySelector("button")!;

const content: MultiChoiceContent = {
  question: "<p>Melyik bolygó?</p>",
  answers: [{ text: "<div>Mars</div>" }, { text: "<div>Hold</div>" }, { text: "<div>Vénusz</div>" }],
  behaviour: { randomAnswers: false, enableRetry: true },
};

const tile = (name: string) => screen.getByText(name).closest("button")!;

describe("MultiChoicePlayer", () => {
  it("single answer mode replaces the selection and submits the original index", async () => {
    const onSubmit = vi.fn<(a: Record<string, unknown>) => Promise<H5PAttemptResponse>>().mockResolvedValue({
      score: 1, maxScore: 1, percentage: 100, passed: true, submittedAt: null,
      feedback: { answers: [{ index: 0, selected: false }, { index: 1, selected: false }, { index: 2, selected: true, correct: true }], showSolutions: true },
    });
    const onComplete = vi.fn();
    render(<MultiChoicePlayer missionId="m1" content={content} meta={{ singleAnswer: true }} onSubmit={onSubmit} onComplete={onComplete} />);

    fireEvent.click(tile("Mars"));
    fireEvent.click(tile("Vénusz"));
    expect(tile("Mars")).toHaveAttribute("aria-checked", "false");
    expect(tile("Vénusz")).toHaveAttribute("aria-checked", "true");

    fireEvent.click(getRetroBtn("h5p.player.check"));
    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ selected: [2] }));
    await waitFor(() => expect(tile("Vénusz")).toHaveAttribute("data-state", "correct"));

    fireEvent.click(getRetroBtn("h5p.player.next"));
    expect(onComplete).toHaveBeenCalled();
  });

  it("multi mode toggles, shows wrong/missed states and allows retry", async () => {
    const onSubmit = vi.fn().mockResolvedValue({
      score: 0, maxScore: 2, percentage: 0, passed: false, submittedAt: null,
      feedback: {
        answers: [
          { index: 0, selected: true, correct: true },
          { index: 1, selected: true, correct: false, feedback: "<p>A Hold nem bolygó.</p>" },
          { index: 2, selected: false, correct: true },
        ],
        showSolutions: true,
      },
    });
    render(<MultiChoicePlayer missionId="m1" content={content} meta={{ singleAnswer: false }} onSubmit={onSubmit} />);

    fireEvent.click(tile("Hold"));
    fireEvent.click(tile("Mars"));
    fireEvent.click(getRetroBtn("h5p.player.check"));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ selected: [0, 1] }));
    await waitFor(() => expect(tile("Hold")).toHaveAttribute("data-state", "incorrect"));
    expect(tile("Mars")).toHaveAttribute("data-state", "correct");
    expect(tile("Vénusz")).toHaveAttribute("data-state", "missed");
    expect(screen.getByText("A Hold nem bolygó.")).toBeInTheDocument();
    expect(screen.queryByText("h5p.player.next")).toBeNull();

    fireEvent.click(getRetroBtn("h5p.player.retry"));
    expect(tile("Hold")).toHaveAttribute("data-state", "idle");
    expect(screen.getByText("h5p.player.check")).toBeInTheDocument();
  });

  it("shows an error when submission fails and keeps the selection", async () => {
    const onSubmit = vi.fn().mockRejectedValue(new Error("network"));
    render(<MultiChoicePlayer missionId="m1" content={content} meta={{ singleAnswer: true }} onSubmit={onSubmit} />);
    fireEvent.click(tile("Mars"));
    fireEvent.click(getRetroBtn("h5p.player.check"));
    expect(await screen.findByText("h5p.player.submitError")).toBeInTheDocument();
    expect(tile("Mars")).toHaveAttribute("aria-checked", "true");
  });

  it("offers Next without a new attempt when the mission was already passed", () => {
    const onComplete = vi.fn();
    render(<MultiChoicePlayer missionId="m1" content={content} meta={{ singleAnswer: true }} onSubmit={vi.fn()} onComplete={onComplete} alreadyPassed />);
    fireEvent.click(getRetroBtn("h5p.player.next"));
    expect(onComplete).toHaveBeenCalled();
  });
});
