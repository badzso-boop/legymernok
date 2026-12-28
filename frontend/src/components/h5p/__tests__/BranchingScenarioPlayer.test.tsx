import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { StrictMode } from "react";
import { vi, describe, it, expect, beforeEach } from "vitest";
import BranchingScenarioPlayer from "../players/BranchingScenarioPlayer";
import { h5pApi } from "../../../api/client";
import type { BranchingContent, BranchingView, H5PAttemptResponse } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string) => key }),
}));
vi.mock("../../../api/client", () => ({ h5pApi: { getMedia: vi.fn() } }));

const btn = (cy: string) => document.querySelector<HTMLButtonElement>(`[data-cy="${cy}"]`);
const click = (cy: string) => fireEvent.click(btn(cy)!);
const choice = (name: string) => screen.getByText(name).closest("button")!;

const content: BranchingContent = {
  title: "Történet",
  startScreen: { title: "Kezdőcím", subtitle: "<p>Bevezető</p>" },
  stepCount: 0,
  scene: { node: 0, type: "text", canGoBack: false, title: "Hajnal", text: "<p>Banánszag <strong>van</strong>.</p>" },
};
const question: BranchingView = {
  stepCount: 1,
  scene: { node: 1, type: "question", canGoBack: true, question: "<p>Mit teszel?</p>", alternatives: ["Mérek", "Alszom"] },
};
const ending = (score: number): BranchingView => ({
  stepCount: 2,
  ending: { title: `Vége ${score}`, subtitle: "<p>Zárszó</p>", score, maxScore: 3, canReturnToDecision: true },
});
const attempt = (score: number, maxScore = 3): H5PAttemptResponse => ({
  score, maxScore, percentage: 0, passed: score === maxScore, submittedAt: null, feedback: null,
});

const setup = (props: Partial<React.ComponentProps<typeof BranchingScenarioPlayer>> = {}) => {
  const handlers = { onStep: vi.fn(), onSubmit: vi.fn().mockResolvedValue(attempt(3)), onRestart: vi.fn(), onComplete: vi.fn() };
  render(
    <StrictMode>
      <BranchingScenarioPlayer missionId="m" content={content} meta={{ scored: true }} session={{ started: false }} {...handlers} {...props} />
    </StrictMode>,
  );
  return handlers;
};

describe("BranchingScenarioPlayer", () => {
  beforeEach(() => vi.mocked(h5pApi.getMedia).mockReset());

  it("plays from the start screen to the best ending and submits it once", async () => {
    const { onStep, onSubmit, onComplete } = setup();
    onStep.mockResolvedValueOnce(question).mockResolvedValueOnce(ending(3));

    expect(screen.getByText("Kezdőcím")).toBeInTheDocument();
    click("h5p-story-start-btn");
    expect(screen.getByText("van").tagName).toBe("STRONG");
    click("h5p-story-next-btn");
    await screen.findByText("Mit teszel?");
    expect(onStep).toHaveBeenLastCalledWith({ action: "proceed", node: 0 });
    expect(screen.getByTestId("h5p-story-scene")).toHaveFocus();

    fireEvent.click(choice("Alszom"));
    await screen.findByTestId("h5p-result");
    expect(onStep).toHaveBeenLastCalledWith({ action: "choose", node: 1, alternative: 1 });
    expect(onSubmit).toHaveBeenCalledTimes(1);
    expect(btn("h5p-story-decision-btn")).toBeNull();
    click("h5p-next-btn");
    expect(onComplete).toHaveBeenCalled();
  });

  it("offers the last decision before submitting a weaker ending", async () => {
    const { onStep, onSubmit, onRestart } = setup({ content: { ...content, ...ending(1), scene: undefined }, session: { started: true } });
    onSubmit.mockResolvedValue(attempt(1));
    onStep.mockResolvedValueOnce(question).mockResolvedValueOnce(ending(1));

    expect(onSubmit).not.toHaveBeenCalled();
    click("h5p-story-decision-btn");
    await screen.findByText("Mit teszel?");
    expect(onStep).toHaveBeenLastCalledWith({ action: "lastDecision" });

    fireEvent.click(choice("Mérek"));
    await screen.findByText("Vége 1");
    click("h5p-story-finish-btn");
    await screen.findByTestId("h5p-result");
    expect(onSubmit).toHaveBeenCalledTimes(1);
    expect(btn("h5p-story-decision-btn")).toBeNull();
    click("h5p-retry-btn");
    expect(onRestart).toHaveBeenCalled();
  });

  it("shows the feedback of a choice before the next scene", async () => {
    const { onStep } = setup({ content: { ...content, ...question }, session: { started: true } });
    onStep.mockResolvedValueOnce({ ...question, stepCount: 2, feedback: { title: "Jó ötlet" } });

    fireEvent.click(choice("Mérek"));
    await screen.findByText("Jó ötlet");
    expect(screen.queryByText("Mit teszel?")).toBeNull();
    click("h5p-story-next-btn");
    expect(screen.getByText("Mit teszel?")).toBeInTheDocument();
  });

  it("supports number keys and going back, and ignores keys without a matching choice", async () => {
    const { onStep } = setup({ content: { ...content, ...question }, session: { started: true } });
    onStep.mockResolvedValue({ ...question, stepCount: 2 });

    fireEvent.keyDown(window, { key: "3" });
    fireEvent.keyDown(window, { key: "2", ctrlKey: true });
    expect(onStep).not.toHaveBeenCalled();
    fireEvent.keyDown(window, { key: "2" });
    await waitFor(() => expect(onStep).toHaveBeenCalledWith({ action: "choose", node: 1, alternative: 1 }));
    await waitFor(() => expect(btn("h5p-story-back-btn")).not.toBeDisabled());
    click("h5p-story-back-btn");
    await waitFor(() => expect(onStep).toHaveBeenLastCalledWith({ action: "back", node: 1 }));
  });

  it("reloads on a stale step (400) and keeps the scene on other errors", async () => {
    const { onStep, onRestart } = setup({ content: { ...content, ...question }, session: { started: true } });
    onStep.mockRejectedValueOnce({ response: { status: 500 } }).mockRejectedValueOnce({ response: { status: 400 } });

    fireEvent.click(choice("Mérek"));
    await screen.findByText("h5p.player.submitError");
    expect(onRestart).not.toHaveBeenCalled();
    fireEvent.click(choice("Mérek"));
    await waitFor(() => expect(onRestart).toHaveBeenCalled());
  });

  it("lets the cadet retry when the automatic submit fails", async () => {
    const onSubmit = vi.fn().mockRejectedValueOnce(new Error("net")).mockResolvedValueOnce(attempt(3));
    setup({ onSubmit, content: { ...content, ...ending(3), scene: undefined }, session: { started: true } });

    await waitFor(() => expect(btn("h5p-story-finish-btn")).not.toBeNull());
    click("h5p-story-finish-btn");
    expect(await screen.findByTestId("h5p-result")).toBeInTheDocument();
    expect(onSubmit).toHaveBeenCalledTimes(2);
  });

  it("reloads when the submit is rejected because the session is already closed (400)", async () => {
    const onSubmit = vi.fn().mockRejectedValue({ response: { status: 400 } });
    const { onRestart } = setup({ onSubmit, content: { ...content, ...ending(3), scene: undefined }, session: { started: true } });
    await waitFor(() => expect(onRestart).toHaveBeenCalledTimes(1));
    expect(screen.queryByText("h5p.player.submitError")).toBeNull();
  });

  it("completes an unscored story at any ending without showing points", async () => {
    const onSubmit = vi.fn().mockResolvedValue(attempt(0, 0));
    const end = ending(0);
    setup({ onSubmit, meta: { scored: false }, content: { ...content, scene: undefined, stepCount: 2, ending: { ...end.ending!, maxScore: 0 } }, session: { started: true } });

    expect(await screen.findByTestId("h5p-result")).toHaveTextContent("h5p.player.passed");
    expect(screen.queryByText(/h5p\.player\.score/)).toBeNull();
  });

  it("preview shows only the first scene", () => {
    const { onStep } = setup({ session: { preview: true } });
    click("h5p-story-start-btn");
    expect(screen.getByText("Hajnal")).toBeInTheDocument();
    expect(screen.getByText("h5p.player.storyPreview")).toBeInTheDocument();
    expect(btn("h5p-story-next-btn")).toBeNull();
    expect(onStep).not.toHaveBeenCalled();
  });

  it("loads the start screen image through the authenticated media endpoint", async () => {
    vi.mocked(h5pApi.getMedia).mockResolvedValue(new Blob(["x"]));
    URL.createObjectURL = vi.fn(() => "blob:kep");
    URL.revokeObjectURL = vi.fn();
    setup({ content: { ...content, startScreen: { title: "K", image: { path: "images/a.png" }, imageAlt: "Kabin" } } });

    expect(await screen.findByAltText("Kabin")).toHaveAttribute("src", "blob:kep");
    expect(h5pApi.getMedia).toHaveBeenCalledWith("m", "images/a.png");
  });
});
