import { renderHook, waitFor } from "@testing-library/react";
import type { ReactNode } from "react";
import { vi, describe, it, expect, beforeEach, afterEach } from "vitest";
import { AuthProvider, useAuth } from "../AuthContext";

const mockGet = vi.fn();

vi.mock("axios", () => ({
  default: { get: (...args: unknown[]) => mockGet(...args) },
}));

// Aláírás nélküli, de a jwt-decode számára érvényes token (a frontend nem ellenőriz aláírást)
const makeToken = (payload: object) => {
  const b64 = (o: object) =>
    btoa(JSON.stringify(o)).replace(/=+$/, "").replace(/\+/g, "-").replace(/\//g, "_");
  return `${b64({ alg: "HS256", typ: "JWT" })}.${b64(payload)}.signature`;
};

const wrapper = ({ children }: { children: ReactNode }) => (
  <AuthProvider>{children}</AuthProvider>
);

// Memóriabeli localStorage: a Node 22+ saját (fájl nélkül használhatatlan) globális localStorage-a
// eltakarhatja a jsdom-ét, így a teszt futtatókörnyezettől függetlenül determinisztikus.
const createStorage = (): Storage => {
  const store = new Map<string, string>();
  return {
    get length() {
      return store.size;
    },
    clear: () => store.clear(),
    getItem: (key) => store.get(key) ?? null,
    key: (index) => Array.from(store.keys())[index] ?? null,
    removeItem: (key) => {
      store.delete(key);
    },
    setItem: (key, value) => {
      store.set(key, String(value));
    },
  };
};

describe("AuthContext — oldal-újratöltés", () => {
  beforeEach(() => {
    vi.clearAllMocks();
    vi.stubGlobal("localStorage", createStorage());
    localStorage.setItem(
      "token",
      makeToken({
        sub: "han",
        roles: ["ROLE_ADMIN", "mission:create"],
        exp: Math.floor(Date.now() / 1000) + 3600,
      }),
    );
  });

  afterEach(() => {
    vi.unstubAllGlobals();
  });

  it("a /auth/me után is megmaradnak a jogosultságok és a szerepkörök", async () => {
    mockGet.mockResolvedValue({
      data: {
        username: "han",
        roles: ["ROLE_ADMIN"],
        permissions: ["mission:create", "h5p:edit"],
      },
    });

    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => expect(result.current.isLoading).toBe(false));
    expect(result.current.isAuthenticated).toBe(true);
    expect(result.current.hasRole("ROLE_ADMIN")).toBe(true);
    expect(result.current.hasRole("mission:create")).toBe(true);
    expect(result.current.hasRole("h5p:edit")).toBe(true);
  });

  it("a /auth/me friss állapota felülírja a tokenben lévő, időközben elvett jogosultságot", async () => {
    mockGet.mockResolvedValue({
      data: { username: "han", roles: ["ROLE_CADET"], permissions: [] },
    });

    const { result } = renderHook(() => useAuth(), { wrapper });

    await waitFor(() => expect(result.current.isLoading).toBe(false));
    expect(result.current.hasRole("ROLE_CADET")).toBe(true);
    expect(result.current.hasRole("mission:create")).toBe(false);
  });
});
