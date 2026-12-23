import { render, screen, fireEvent, waitFor } from "@testing-library/react";
import { vi, describe, it, expect, beforeEach } from "vitest";
import H5PLibraryList from "../h5p-libraries/H5PLibraryList";
import { h5pApi } from "../../../api/client";
import type { H5PLibrary } from "../../../types/h5p";

// stabil t (mint a valódi i18next-ben) — különben a betöltő effect minden renderelésnél újrafutna
const t = (key: string) => key;
vi.mock("react-i18next", () => ({
  useTranslation: () => ({ t }),
}));
vi.mock("../../../api/client", () => ({
  h5pApi: { listLibraries: vi.fn(), installLibraries: vi.fn(), setLibraryEnabled: vi.fn() },
}));

const lib = (over: Partial<H5PLibrary>): H5PLibrary => ({
  id: "1", machineName: "H5P.MemoryGame", majorVersion: 1, minorVersion: 3, patchVersion: 5, title: "Memory Game",
  runnable: true, enabled: false, updatedAt: null, ...over,
});

describe("H5PLibraryList", () => {
  beforeEach(() => vi.clearAllMocks());

  it("lists libraries; only content types can be enabled", async () => {
    vi.mocked(h5pApi.listLibraries).mockResolvedValue([lib({}), lib({ id: "2", machineName: "H5P.Timer", title: "Timer", runnable: false })]);
    vi.mocked(h5pApi.setLibraryEnabled).mockResolvedValue(lib({ enabled: true }));
    render(<H5PLibraryList />);

    await waitFor(() => expect(screen.getAllByTestId("h5p-library-row")).toHaveLength(2));
    const toggles = screen.getAllByRole("switch");
    expect(toggles[0]).toHaveAccessibleName("h5pLibraries.toggle"); // a kapcsolónak neve is van
    expect(toggles).toHaveLength(1);
    fireEvent.click(toggles[0]);
    await waitFor(() => expect(h5pApi.setLibraryEnabled).toHaveBeenCalledWith("1", true));
    await waitFor(() => expect(screen.getByRole("switch")).toBeChecked());
  });

  it("installs an uploaded package and reports what changed", async () => {
    vi.mocked(h5pApi.listLibraries).mockResolvedValue([]);
    vi.mocked(h5pApi.installLibraries).mockResolvedValue([lib({ action: "INSTALLED" })]);
    const { container } = render(<H5PLibraryList />);
    await waitFor(() => expect(screen.getByText("h5pLibraries.empty")).toBeInTheDocument());

    const file = new File([new Uint8Array([1])], "memory.h5p");
    fireEvent.change(container.querySelector("input[type=file]")!, { target: { files: [file] } });
    await waitFor(() => expect(h5pApi.installLibraries).toHaveBeenCalledWith(file));
    expect(await screen.findByText(/h5pLibraries.installed/)).toHaveTextContent("H5P.MemoryGame 1.3");
  });

  it("explains a turned-off feature flag (404)", async () => {
    vi.mocked(h5pApi.listLibraries).mockRejectedValue({ response: { status: 404 } });
    render(<H5PLibraryList />);
    expect(await screen.findByText("h5pLibraries.flagOff")).toBeInTheDocument();
  });
});
