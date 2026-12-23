import { test as base, expect, type Page } from "@playwright/test";
import { credentials, loadState } from "./env";

type Role = "admin" | "cadet";

/** Belépés a felületen (a bejelentkezési űrlapon), ahogy a felhasználó teszi. */
export async function loginAs(page: Page, role: Role) {
  const { username, password } = credentials[role];
  await page.goto("/#/login");
  const consent = page.getByRole("button", { name: "Rendben" });
  if (await consent.isVisible().catch(() => false)) await consent.click();
  await page.getByLabel("Felhasználónév").fill(username);
  await page.getByLabel("Jelszó").fill(password);
  await page.locator("form").getByRole("button", { name: "Bejelentkezés" }).click();
  await page.waitForURL((url) => !url.hash.startsWith("#/login"));
}

/**
 * Új H5P-misszió az admin misszió-szerkesztőjében (név, típus = H5P, mentés), a futás csillagrendszerében.
 * @returns a misszió azonosítója (a mentés után a szerkesztő URL-jéből)
 */
export async function createH5PMission(page: Page, name: string): Promise<string> {
  const { starSystemId } = loadState();
  await page.goto(`/#/admin/missions/new?starSystemId=${starSystemId}`);
  await page.getByLabel("Küldetés neve").fill(name);
  // A MUI Select címkéje nincs a mezőhöz kötve (labelId) — a címkét tartalmazó mezőcsoportban keressük.
  await page.locator(".MuiFormControl-root", { has: page.locator("label", { hasText: /^Típus$/ }) }).getByRole("combobox").click();
  await page.getByRole("option", { name: "H5P", exact: true }).click();
  await page.locator("[data-cy=forge-submit-btn]").click();
  await page.waitForURL(/#\/admin\/missions\/[0-9a-f-]{36}$/);
  const id = page.url().match(/missions\/([0-9a-f-]{36})$/)![1];
  await expect(page.getByText("VÁLASSZ FELADATTÍPUST")).toBeVisible();
  return id;
}

/** H5P-tartalom típusának kiválasztása, cím megadása. */
export async function startH5PContent(page: Page, library: string, title: string) {
  await page.locator(`[data-cy="h5p-new-${library}"]`).click();
  await page.locator("[data-cy=h5p-title]").fill(title);
}

export async function saveH5PContent(page: Page) {
  await page.locator("[data-cy=h5p-save-btn]").click();
  await expect(page.getByText("Mentve.")).toBeVisible();
}

/** A kijelölt szóból hézag lesz („Hézag lesz” gomb) — a szövegmezőben kijelöljük, ahogy egérrel tenné. */
export async function makeBlank(page: Page, fieldCy: string, word: string) {
  const field = page.locator(`[data-cy="${fieldCy}"]`);
  await field.evaluate((el, w) => {
    const ta = el as HTMLTextAreaElement;
    const i = ta.value.indexOf(w as string);
    ta.focus();
    ta.setSelectionRange(i, i + (w as string).length);
  }, word);
  await page.locator(`[data-cy="${fieldCy}-make-blank"]`).click();
}

/** Egy RetroButton (a data-cy maga a gomb). */
export const retro = (page: Page, cy: string) => page.locator(`[data-cy="${cy}"]`);

export async function openAsCadet(page: Page, missionId: string) {
  await page.goto(`/#/play/h5p/${missionId}`);
}

/** Két külön böngészőkontextus: admin (létrehozás) és kadét (kijátszás), mindkettő belépve. */
export const test = base.extend<{ admin: Page; cadet: Page }>({
  admin: async ({ browser }, provide) => {
    const context = await browser.newContext({ recordVideo: { dir: "test-results/videos/admin" } });
    const page = await context.newPage();
    await loginAs(page, "admin");
    await provide(page);
    await context.close();
  },
  cadet: async ({ browser }, provide) => {
    const context = await browser.newContext({ recordVideo: { dir: "test-results/videos/cadet" } });
    const page = await context.newPage();
    await loginAs(page, "cadet");
    await provide(page);
    await context.close();
  },
});

export { expect };
