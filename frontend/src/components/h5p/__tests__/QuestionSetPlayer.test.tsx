import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { vi, describe, it, expect, beforeEach } from "vitest";
import QuestionSetPlayer from "../players/QuestionSetPlayer";
import type { QuestionSetContent } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string) => key }),
}));
vi.mock("../../../api/client", () => ({ h5pApi: { getMedia: vi.fn() } }));

const btn = (label: string): HTMLButtonElement =>
  screen.getByText(label).closest(".button-group")!.querySelector("button")!;

const content = (extra: Partial<QuestionSetContent> = {}): QuestionSetContent => ({
  introPage: { showIntroPage: true, title: "Pályamérnöki vizsga", introduction: "<p>Hajrá!</p>" },
  questions: [
    { library: "H5P.MultiChoice 1.16", params: { question: "<p>Melyik?</p>", answers: [{ text: "<div>Mars</div>" }, { text: "<div>Hold</div>" }], behaviour: { randomAnswers: false } }, meta: { singleAnswer: true } },
    { library: "H5P.TrueFalse 1.8", params: { question: "<p>Vákuumban van tolóerő.</p>" }, meta: {} },
  ],
  passPercentage: 50,
  ...extra,
});

const stepResult = (question: number, score: number) => ({ question, score, maxScore: 1, passed: score === 1, locked: false, feedback: null });

describe("QuestionSetPlayer", () => {
  beforeEach(() => {
    vi.spyOn(window, "confirm").mockReturnValue(true);
  });

  it("intro → questions → checks a child via onStep → finish evaluates unchecked answers → result table", async () => {
    const onStep = vi.fn((s: Record<string, unknown>) => Promise.resolve(stepResult(s.question as number, 1) as unknown as Record<string, unknown>));
    const onSubmit = vi.fn().mockResolvedValue({
      score: 2, maxScore: 2, percentage: 100, passed: true, submittedAt: null,
      feedback: { questions: [
        { question: 0, library: "H5P.MultiChoice", score: 1, maxScore: 1, answered: true },
        { question: 1, library: "H5P.TrueFalse", score: 1, maxScore: 1, answered: true },
      ] },
    });
    const onComplete = vi.fn();
    render(<QuestionSetPlayer missionId="m1" content={content()} meta={{ questionCount: 2 }} session={{ results: [null, null] }}
      onSubmit={onSubmit} onStep={onStep} onComplete={onComplete} />);

    expect(screen.getByText("Pályamérnöki vizsga")).toBeInTheDocument();
    fireEvent.click(btn("h5p.player.qsStart"));

    // 1. kérdés: válasz, de nincs ellenőrzés
    fireEvent.click(screen.getByText("Mars").closest("button")!);
    expect(screen.getByTestId("h5p-qs-dot-0")).toHaveAttribute("data-state", "answered");
    fireEvent.click(btn("h5p.player.qsNext"));

    // 2. kérdés: ellenőrzés a gyermek saját gombjával → szerver oldali lépés
    fireEvent.click(screen.getByText("h5p.player.true").closest("button")!);
    fireEvent.click(btn("h5p.player.check"));
    await waitFor(() => expect(onStep).toHaveBeenCalledWith({ question: 1, answers: { answer: true } }));
    await waitFor(() => expect(screen.getByTestId("h5p-qs-dot-1")).toHaveAttribute("data-state", "correct"));
    // kérdéssoron belül a gyermek eredménysávja kérdés-szintű feliratot ír, nem „küldetés teljesítve”-t
    expect(screen.getByTestId("h5p-result")).toHaveTextContent("h5p.player.questionCorrect");

    fireEvent.click(btn("h5p.player.finish"));
    await waitFor(() => expect(onStep).toHaveBeenCalledWith({ question: 0, answers: { selected: [0] } }));
    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({}));
    expect(window.confirm).not.toHaveBeenCalled();
    await waitFor(() => expect(screen.getByTestId("h5p-qs-results")).toBeInTheDocument());
    fireEvent.click(btn("h5p.player.next"));
    expect(onComplete).toHaveBeenCalled();
  });

  it("asks before finishing with unanswered questions", async () => {
    vi.mocked(window.confirm).mockReturnValue(false);
    const onSubmit = vi.fn();
    render(<QuestionSetPlayer missionId="m1" content={content({ introPage: { showIntroPage: false } })} meta={{}} session={{ results: [] }}
      onSubmit={onSubmit} onStep={vi.fn()} />);
    fireEvent.click(btn("h5p.player.qsNext"));
    fireEvent.click(btn("h5p.player.finish"));
    expect(window.confirm).toHaveBeenCalled();
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it("hides backwards navigation when disabled, and shows a locked restored question without its player", () => {
    render(<QuestionSetPlayer missionId="m1" content={content({ introPage: { showIntroPage: false }, disableBackwardsNavigation: true })} meta={{}}
      session={{ results: [{ score: 0, maxScore: 1, passed: false, locked: true }, null] }} onSubmit={vi.fn()} onStep={vi.fn()} />);
    expect(screen.getByText("h5p.player.qsPreviouslyChecked")).toBeInTheDocument();
    expect(screen.queryByText("Mars")).not.toBeInTheDocument();
    expect(screen.getByTestId("h5p-qs-dot-0")).toHaveAttribute("data-state", "incorrect");
    fireEvent.click(btn("h5p.player.qsNext"));
    expect(screen.queryByText("h5p.player.qsPrevious")).not.toBeInTheDocument();
    expect(screen.getByTestId("h5p-qs-dot-0")).toBeDisabled();
  });

  it("only the active question puts its buttons into the action bar", () => {
    render(<QuestionSetPlayer missionId="m1" content={content({ introPage: { showIntroPage: false } })} meta={{}} session={{ results: [] }}
      onSubmit={vi.fn()} onStep={vi.fn()} />);
    expect(screen.getAllByText("h5p.player.check")).toHaveLength(1);
  });
});
