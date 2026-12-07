import { render, screen, fireEvent, waitFor, act } from "@testing-library/react";
import { vi, describe, it, expect, afterEach } from "vitest";
import SingleChoiceSetPlayer from "../players/SingleChoiceSetPlayer";
import type { SingleChoiceSetContent } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string) => key }),
}));

const getRetroBtn = (label: string): HTMLButtonElement =>
  screen.getByText(label).closest(".button-group")!.querySelector("button")!;
const tile = (name: string) => screen.getByText(name).closest("button")!;

const content = (autoContinue: boolean): SingleChoiceSetContent => ({
  choices: [
    { question: "<p>Q1</p>", answers: ["<p>B1</p>", "<p>A1</p>"] },
    { question: "<p>Q2</p>", answers: ["<p>A2</p>", "<p>B2</p>"] },
  ],
  behaviour: { autoContinue, timeoutCorrect: 1000, timeoutWrong: 1000, enableRetry: true },
});

afterEach(() => vi.useRealTimers());

describe("SingleChoiceSetPlayer", () => {
  it("sends each answer as a step, shows the server verdict, then submits at the end", async () => {
    const onStep = vi
      .fn()
      .mockResolvedValueOnce({ question: 0, answer: 0, correct: false, correctAnswer: 1, done: false, total: 2 })
      .mockResolvedValueOnce({ question: 1, answer: 0, correct: true, correctAnswer: 0, done: true, total: 2 });
    const onSubmit = vi.fn().mockResolvedValue({ score: 1, maxScore: 2, percentage: 50, passed: false, submittedAt: null, feedback: null });
    const onRestart = vi.fn();
    render(<SingleChoiceSetPlayer missionId="m" content={content(false)} meta={{}} onStep={onStep} onSubmit={onSubmit} onRestart={onRestart} />);

    fireEvent.click(tile("B1"));
    await waitFor(() => expect(onStep).toHaveBeenCalledWith({ question: 0, answer: 0 }));
    await waitFor(() => expect(tile("B1")).toHaveAttribute("data-state", "incorrect"));
    expect(tile("A1")).toHaveAttribute("data-state", "missed");
    // a zárolt kérdésre nem lehet újra válaszolni
    fireEvent.click(tile("A1"));
    expect(onStep).toHaveBeenCalledTimes(1);

    fireEvent.click(getRetroBtn("h5p.player.next"));
    fireEvent.click(tile("A2"));
    await waitFor(() => expect(tile("A2")).toHaveAttribute("data-state", "correct"));
    fireEvent.click(getRetroBtn("h5p.player.finish"));

    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({}));
    expect(await screen.findByTestId("h5p-result")).toBeInTheDocument();
    fireEvent.click(getRetroBtn("h5p.player.retry"));
    expect(onRestart).toHaveBeenCalled();
  });

  it("continues automatically after the timeout when autoContinue is on", async () => {
    vi.useFakeTimers({ shouldAdvanceTime: true });
    const onStep = vi.fn().mockResolvedValue({ question: 0, answer: 1, correct: true, correctAnswer: 1, done: false, total: 2 });
    render(<SingleChoiceSetPlayer missionId="m" content={content(true)} meta={{}} onStep={onStep} onSubmit={vi.fn()} />);

    fireEvent.click(tile("A1"));
    await waitFor(() => expect(tile("A1")).toHaveAttribute("data-state", "correct"));
    await act(async () => {
      vi.advanceTimersByTime(1100);
    });
    expect(screen.getByText("Q2")).toBeInTheDocument();
  });

  it("resumes a server session at the next open question", () => {
    render(
      <SingleChoiceSetPlayer
        missionId="m"
        content={content(false)}
        meta={{}}
        session={{ nextQuestion: 1, answered: [{ question: 0, answer: 1, correct: true, correctAnswer: 1, done: false, total: 2 }] }}
        onStep={vi.fn()}
        onSubmit={vi.fn()}
      />,
    );
    expect(screen.getByText("Q2")).toBeInTheDocument();
  });

  it("restarts when the server rejects a stale session with 400", async () => {
    const onRestart = vi.fn();
    const onStep = vi.fn().mockRejectedValue({ response: { status: 400 } });
    render(<SingleChoiceSetPlayer missionId="m" content={content(false)} meta={{}} onStep={onStep} onSubmit={vi.fn()} onRestart={onRestart} />);
    fireEvent.click(tile("A1"));
    await waitFor(() => expect(onRestart).toHaveBeenCalled());
  });

  it("is read-only when the attempt is locked", () => {
    const onStep = vi.fn();
    render(<SingleChoiceSetPlayer missionId="m" content={content(false)} meta={{}} session={{ locked: true }} onStep={onStep} onSubmit={vi.fn()} />);
    fireEvent.click(tile("A1"));
    expect(onStep).not.toHaveBeenCalled();
    expect(screen.getByText("h5p.player.locked")).toBeInTheDocument();
  });
});
