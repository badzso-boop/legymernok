import { render, screen, fireEvent, waitFor, act } from "@testing-library/react";
import { vi, describe, it, expect } from "vitest";
import FallbackH5PPlayer from "../players/FallbackH5PPlayer";
import type { H5PAttemptResponse } from "../../../types/h5p";

vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t: (key: string) => key }),
}));

const getRetroBtn = (label: string): HTMLButtonElement =>
  screen.getByText(label).closest(".button-group")!.querySelector("button")!;

const meta = { fallback: true, h5pJson: { mainLibrary: "H5P.MemoryGame" }, contentPath: "/h5p-files/content/k1", librariesPath: "/h5p-files/libraries" };
const content = { cards: [] };

const passed: H5PAttemptResponse = { score: 1, maxScore: 1, percentage: 100, passed: true, submittedAt: null, feedback: null };

function setup(mainLibrary = "H5P.MemoryGame", onSubmit = vi.fn().mockResolvedValue(passed)) {
  const onComplete = vi.fn();
  render(<FallbackH5PPlayer missionId="m1" mainLibrary={mainLibrary} content={content} meta={meta} onSubmit={onSubmit} onComplete={onComplete} />);
  const iframe = screen.getByTestId("h5p-fallback-iframe") as HTMLIFrameElement;
  const frameWindow = iframe.contentWindow!;
  const post = vi.spyOn(frameWindow, "postMessage");
  const send = (data: unknown, source: Window | null = frameWindow) =>
    act(() => {
      window.dispatchEvent(new MessageEvent("message", { data, source }));
    });
  return { iframe, post, send, onSubmit, onComplete };
}

describe("FallbackH5PPlayer", () => {
  it("is sandboxed without allow-same-origin", () => {
    const { iframe } = setup();
    expect(iframe.getAttribute("sandbox")).toBe("allow-scripts");
    expect(iframe.getAttribute("src")).toBe("/h5p-player/player.html");
  });

  it("sends the content when the player is ready, only to its own frame", () => {
    const { post, send } = setup();
    send({ type: "h5p-ready" }, window); // idegen forrás: figyelmen kívül
    expect(post).not.toHaveBeenCalled();
    send({ type: "h5p-ready" });
    expect(post).toHaveBeenCalledWith(
      { type: "h5p-init", h5pJson: meta.h5pJson, contentJson: content, contentPath: meta.contentPath, librariesPath: meta.librariesPath },
      "*",
    );
  });

  it("submits a root scored xAPI result once and offers Next when passed", async () => {
    const { send, onSubmit, onComplete } = setup();
    send({ type: "h5p-loaded" });
    send({ type: "h5p-xapi", verb: "interacted", score: null, root: true });
    send({ type: "h5p-xapi", verb: "answered", score: { raw: 1, max: 1 }, root: false }); // al-tartalom
    expect(onSubmit).not.toHaveBeenCalled();

    send({ type: "h5p-xapi", verb: "completed", score: { raw: 1, max: 1 }, success: true, root: true });
    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ score: 1, maxScore: 1, success: true }));
    send({ type: "h5p-xapi", verb: "completed", score: { raw: 1, max: 1 }, success: true, root: true });
    expect(onSubmit).toHaveBeenCalledTimes(1);

    await waitFor(() => expect(screen.getByTestId("h5p-result")).toBeInTheDocument());
    fireEvent.click(getRetroBtn("h5p.player.next"));
    expect(onComplete).toHaveBeenCalled();
  });

  it("ignores impossible scores", () => {
    const { send, onSubmit } = setup();
    send({ type: "h5p-xapi", verb: "answered", score: { raw: 5, max: 3 }, root: true });
    send({ type: "h5p-xapi", verb: "answered", score: { raw: -1, max: 3 }, root: true });
    expect(onSubmit).not.toHaveBeenCalled();
  });

  it("offers 'done' only for non-scored content types, after loading", async () => {
    const scored = setup("H5P.MemoryGame");
    scored.send({ type: "h5p-loaded" });
    expect(screen.queryByText("h5p.player.markDone")).not.toBeInTheDocument();
  });

  it("non-scored content (accordion) is completed with the done button", async () => {
    const onSubmit = vi.fn().mockResolvedValue({ ...passed, score: 0, maxScore: 0 });
    const { send } = setup("H5P.Accordion", onSubmit);
    expect(screen.queryByText("h5p.player.markDone")).not.toBeInTheDocument();
    send({ type: "h5p-loaded" });
    fireEvent.click(getRetroBtn("h5p.player.markDone"));
    await waitFor(() => expect(onSubmit).toHaveBeenCalledWith({ score: 0, maxScore: 0 }));
  });

  it("follows the reported height within limits", () => {
    const { iframe, send } = setup();
    send({ type: "h5p-resize", height: 640 });
    expect(iframe.style.height).toBe("648px");
    send({ type: "h5p-resize", height: 999999 });
    expect(iframe.style.height).toBe("4000px");
  });
});
