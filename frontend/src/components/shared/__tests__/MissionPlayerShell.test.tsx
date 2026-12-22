import React, { Profiler } from "react";
import { act, render, screen } from "@testing-library/react";
import { createMemoryRouter, RouterProvider } from "react-router-dom";
import { describe, it, expect } from "vitest";
import {
  MissionPlayerShell,
  MissionPlayerHeaderPortal,
} from "../MissionPlayerShell";
import { ThemeModeProvider } from "../../../theme/ThemeModeProvider";

const wrapper = ThemeModeProvider;

/**
 * Profiler-alapú render-őr: dob, ha a Shell részfája túl sokszor commitol —
 * így egy render-ciklus tiszta tesztbukást ad ahelyett, hogy az act()
 * végtelenül pörögne (javítás nélkül a teszt-worker lefagyott).
 */
const RENDER_LIMIT = 50;
const LoopGuard: React.FC<{ children: React.ReactNode }> = ({ children }) => {
  const [onRender] = React.useState(() => {
    let commits = 0;
    return () => {
      commits += 1;
      if (commits > RENDER_LIMIT) {
        throw new Error("MissionPlayerShell render-ciklus");
      }
    };
  });
  return (
    <Profiler id="loop-guard" onRender={onRender}>
      {children}
    </Profiler>
  );
};

describe("MissionPlayerShell + MissionPlayerHeaderPortal", () => {
  it("a Portal mountolása után a Shell renderelése véges, és a cím megjelenik", async () => {
    let commits = 0;
    const onRender = () => {
      commits += 1;
    };

    render(
      <Profiler id="shell" onRender={onRender}>
        <LoopGuard>
          <MissionPlayerShell title="Alap cím">
            <MissionPlayerHeaderPortal
              title="Misszió címe"
              subtitle={<span>Alcím node</span>}
            />
          </MissionPlayerShell>
        </LoopGuard>
      </Profiler>,
      { wrapper },
    );

    expect(await screen.findByText("MISSZIÓ CÍME")).toBeInTheDocument();
    expect(screen.getByText("Alcím node")).toBeInTheDocument();

    // Stabil context mellett néhány commit után megáll, és nem is nő tovább.
    const settled = commits;
    await new Promise((r) => setTimeout(r, 50));
    expect(commits).toBe(settled);
    expect(commits).toBeLessThan(10);
  });

  it("router.navigate() két Shell+Portal-os route között lecseréli a komponenst", async () => {
    const Page = ({ name }: { name: string }) => (
      <LoopGuard>
        <MissionPlayerShell title="Alap">
          <MissionPlayerHeaderPortal title={name} />
          <p>{`oldal-${name}`}</p>
        </MissionPlayerShell>
      </LoopGuard>
    );
    const router = createMemoryRouter(
      [
        { path: "/play/content/:id", element: <Page name="content" /> },
        { path: "/play/quiz/:id", element: <Page name="quiz" /> },
      ],
      { initialEntries: ["/play/content/1"] },
    );

    render(<RouterProvider router={router} />, { wrapper });
    expect(await screen.findByText("oldal-content")).toBeInTheDocument();

    await act(async () => {
      await router.navigate("/play/quiz/2");
    });

    expect(router.state.location.pathname).toBe("/play/quiz/2");
    expect(await screen.findByText("oldal-quiz")).toBeInTheDocument();
    expect(screen.queryByText("oldal-content")).not.toBeInTheDocument();
  });

  it("a Portal unmountolása után visszaáll az alapértelmezett cím", async () => {
    const { rerender } = render(
      <LoopGuard>
        <MissionPlayerShell title="Alap cím">
          <MissionPlayerHeaderPortal title="Misszió címe" />
        </MissionPlayerShell>
      </LoopGuard>,
      { wrapper },
    );
    expect(await screen.findByText("MISSZIÓ CÍME")).toBeInTheDocument();

    rerender(
      <LoopGuard>
        <MissionPlayerShell title="Alap cím">
          <div />
        </MissionPlayerShell>
      </LoopGuard>,
    );
    expect(await screen.findByText("ALAP CÍM")).toBeInTheDocument();
  });
});
