import { join } from "node:path";
import type { Page } from "@playwright/test";
import { createH5PMission, expect, openAsCadet, retro, test } from "./fixtures";
import { samplesDir } from "./env";

/**
 * Hivatalos lejátszós (nem natív) típusok: az admin az admin felületen telepíti a library-t egy h5p.org-csomagból,
 * engedélyezi, a misszió-szerkesztőben importálja a csomagot; a kadét a sandboxolt iframe-ben kijátssza.
 */

async function installAndEnable(admin: Page, packageFile: string, title: string) {
  await admin.goto("/#/admin/h5p-libraries");
  await admin.locator("[data-cy=h5p-library-input]").setInputFiles(join(samplesDir, packageFile));
  await expect(admin.getByText("Telepítve:")).toBeVisible();
  const toggle = admin.getByTestId("h5p-library-row").filter({ hasText: title }).getByRole("switch");
  if (!(await toggle.isChecked())) await toggle.click();
  await expect(toggle).toBeChecked();
}

async function importPackage(admin: Page, missionId: string, packageFile: string) {
  await admin.goto(`/#/admin/missions/${missionId}`);
  await admin.locator("[data-cy=h5p-import-input]").setInputFiles(join(samplesDir, packageFile));
  await expect(admin.getByText("Mentve.")).toBeVisible();
}

const playerFrame = (cadet: Page) => cadet.frameLocator("[data-testid=h5p-fallback-iframe]");

test.describe("H5P hivatalos lejátszó — library-telepítés, import, kijátszás", () => {
  test("Memory Game: teljesítéskor pontot kap", async ({ admin, cadet }) => {
    await installAndEnable(admin, "memory-game-5-708.h5p", "Memory Game");
    const id = await createH5PMission(admin, "PW Memory Game");
    await importPackage(admin, id, "memory-game-5-708.h5p");

    await openAsCadet(cadet, id);
    const frame = playerFrame(cadet);
    const cards = frame.locator(".h5p-memory-card");
    await expect(cards.first()).toBeVisible();
    // a párokat a képük alapján keressük (a sorrend kevert)
    const images = await cards.evaluateAll((els) => els.map((c) => (c.querySelector("img") as HTMLImageElement | null)?.src ?? ""));
    const pairs = new Map<string, number[]>();
    images.forEach((src, i) => pairs.set(src, [...(pairs.get(src) ?? []), i]));
    // találatkor a hivatalos játék felugró ablakot nyit, ami a kattintásokat eltakarja — mindig bezárjuk
    const closePopup = async () => {
      const close = frame.locator(".h5p-memory-close");
      if (await close.first().isVisible().catch(() => false)) {
        await close.first().click();
        await cadet.waitForTimeout(300);
      }
    };
    // A hivatalos játék az animáció alatt elnyelheti a kattintást: addig kattintunk, amíg a kártya fel nem fordul.
    const flip = async (i: number) => {
      await expect(async () => {
        await cards.nth(i).click();
        await expect(cards.nth(i)).toHaveClass(/h5p-flipped/, { timeout: 1500 });
      }).toPass({ timeout: 10_000 });
    };
    for (const [a, b] of pairs.values()) {
      await closePopup();
      await flip(a);
      await flip(b);
      await cadet.waitForTimeout(1500);
      await closePopup();
    }
    await expect(cadet.getByTestId("h5p-result")).toContainText("1 / 1");
    await expect(retro(cadet, "h5p-next-btn")).toBeVisible();
  });

  test("Accordion (pont nélküli): a „Megnéztem” teljesít", async ({ admin, cadet }) => {
    await installAndEnable(admin, "accordion-6-7138.h5p", "Accordion");
    const id = await createH5PMission(admin, "PW Accordion");
    await importPackage(admin, id, "accordion-6-7138.h5p");

    await openAsCadet(cadet, id);
    await playerFrame(cadet).locator(".h5p-panel-title").first().click();
    await retro(cadet, "h5p-mark-done-btn").click();
    await expect(cadet.getByTestId("h5p-result")).toContainText("0 / 0");
  });

  test("Mark the Words: a hivatalos Check után a pont beérkezik", async ({ admin, cadet }) => {
    await installAndEnable(admin, "mark-the-words-2-1408.h5p", "Mark the Words");
    const id = await createH5PMission(admin, "PW Mark the Words");
    await importPackage(admin, id, "mark-the-words-2-1408.h5p");

    await openAsCadet(cadet, id);
    const frame = playerFrame(cadet);
    for (const word of ["Bilberries", "Cloudberries", "Redcurrants"]) {
      await frame.getByRole("option", { name: word, exact: true }).first().click();
    }
    await frame.locator(".h5p-question-check-answer").click();
    await expect(cadet.getByTestId("h5p-result")).toContainText("/ 7");
  });
});
