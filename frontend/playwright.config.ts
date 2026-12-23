import { defineConfig } from "@playwright/test";

/**
 * Playwright E2E a VALÓDI helyi stack ellen (Docker: backend + frontend + Gitea), nem mockolva: a H5P-feladatok
 * létrehozása a felületen (admin), majd kijátszása (kadét). Futtatás: `npm run e2e:pw` (látható Chrome-ablakkal),
 * előfeltétel: `docker compose --profile standalone up -d` és a gyökér `.env`-ben `SEED_ADMIN_*` + `PW_CADET_*`.
 *
 * A mockolt Cypress-tesztek (cypress/e2e) a CI-ben futnak; ezek csak helyben.
 */
export default defineConfig({
  testDir: "./e2e-playwright",
  testMatch: /.*\.pw\.ts$/, // NEM *.spec.ts: azt a Vitest is felszedné
  globalSetup: "./e2e-playwright/global-setup.ts",
  fullyParallel: false,
  workers: 1,
  timeout: 120_000,
  expect: { timeout: 15_000 },
  reporter: [["list"], ["html", { open: "never" }]],
  use: {
    baseURL: process.env.PW_BASE_URL ?? "http://localhost:5173",
    // a gépen lévő Chrome (Chromium-alapú) — nem kell külön böngészőt letölteni
    channel: "chrome",
    headless: process.env.PW_HEADLESS === "1",
    launchOptions: { slowMo: Number(process.env.PW_SLOWMO ?? 150) },
    viewport: { width: 1280, height: 900 },
    video: "on",
    screenshot: "only-on-failure",
    trace: "retain-on-failure",
  },
});
