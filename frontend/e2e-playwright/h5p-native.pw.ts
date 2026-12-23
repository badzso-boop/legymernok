import { createH5PMission, expect, makeBlank, openAsCadet, retro, saveH5PContent, startH5PContent, test } from "./fixtures";

/**
 * A natív H5P-típusok: az admin a felületen létrehozza (misszió + saját szerkesztő), a kadét kijátssza, a szerver
 * pontoz. Valódi helyi stack, valódi backend — semmi mock.
 */

test.describe("H5P natív típusok — létrehozás (admin) és kijátszás (kadét)", () => {
  test("feleletválasztós", async ({ admin, cadet }) => {
    const id = await createH5PMission(admin, "PW feleletválasztós");
    await startH5PContent(admin, "H5P.MultiChoice", "Bolygók");
    await admin.locator("[data-cy=h5p-mc-question]").fill("Melyik bolygó a legnagyobb?");
    await admin.getByPlaceholder("1. válasz").fill("Jupiter"); // az első válasz alapból helyes
    await admin.getByPlaceholder("2. válasz").fill("Mars");
    await saveH5PContent(admin);

    await openAsCadet(cadet, id);
    await cadet.getByText("Jupiter").click();
    await retro(cadet, "h5p-check-btn").click();
    await expect(cadet.getByTestId("h5p-result")).toContainText("1 / 1");
    await expect(retro(cadet, "h5p-next-btn")).toBeVisible();
  });

  test("igaz/hamis", async ({ admin, cadet }) => {
    const id = await createH5PMission(admin, "PW igaz-hamis");
    await startH5PContent(admin, "H5P.TrueFalse", "Rakéták");
    await admin.locator("[data-cy=h5p-tf-question]").fill("Egy rakétahajtómű vákuumban is ad tolóerőt."); // alap: IGAZ
    await saveH5PContent(admin);

    await openAsCadet(cadet, id);
    await cadet.getByRole("radiogroup").getByText("IGAZ").click();
    await retro(cadet, "h5p-check-btn").click();
    await expect(cadet.getByTestId("h5p-result")).toContainText("1 / 1");
  });

  test("villámkvíz", async ({ admin, cadet }) => {
    const id = await createH5PMission(admin, "PW villámkvíz");
    await startH5PContent(admin, "H5P.SingleChoiceSet", "Gyors kör");
    await admin.getByLabel("Kérdés", { exact: true }).first().fill("Mennyi 2 + 2?");
    await admin.getByPlaceholder("1. válasz").fill("4"); // a H5P-ben az első válasz a helyes
    await admin.getByPlaceholder("2. válasz").fill("5");
    await saveH5PContent(admin);

    await openAsCadet(cadet, id);
    await cadet.getByRole("radio", { name: "4", exact: true }).click();
    await retro(cadet, "h5p-scs-next-btn").click(); // utolsó kérdés: Befejezés
    await expect(cadet.getByTestId("h5p-result")).toContainText("1 / 1");
  });

  test("hézagkitöltés", async ({ admin, cadet }) => {
    const id = await createH5PMission(admin, "PW hézagkitöltés");
    await startH5PContent(admin, "H5P.Blanks", "Szaglás");
    await admin.getByLabel("Feladatleírás").fill("Töltsd ki a hiányzó szavakat!");
    await admin.locator("[data-cy=h5p-blanks-question-0]").fill(
      "A szagmolekulák az orrüreg szaglóhámjában lévő receptorokhoz kötődnek, amiket kb. 400 gén kódol.",
    );
    await makeBlank(admin, "h5p-blanks-question-0", "szaglóhámjában");
    await makeBlank(admin, "h5p-blanks-question-0", "400");
    await expect(admin.getByTestId("h5p-blank-row")).toHaveCount(2);
    await saveH5PContent(admin);

    await openAsCadet(cadet, id);
    await cadet.getByTestId("h5p-blank-0").fill("szaglóhámjában");
    await cadet.getByTestId("h5p-blank-1").fill("401");
    await retro(cadet, "h5p-check-btn").click();
    await expect(cadet.getByTestId("h5p-result")).toContainText("1 / 2");
    await expect(cadet.getByTestId("h5p-blank-1")).toHaveAttribute("data-state", "incorrect");

    await retro(cadet, "h5p-retry-btn").click();
    await cadet.getByTestId("h5p-blank-0").fill("szaglóhámjában");
    await cadet.getByTestId("h5p-blank-1").fill("400");
    await retro(cadet, "h5p-check-btn").click();
    await expect(cadet.getByTestId("h5p-result")).toContainText("2 / 2");
  });

  test("szóbehúzás", async ({ admin, cadet }) => {
    const id = await createH5PMission(admin, "PW szóbehúzás");
    await startH5PContent(admin, "H5P.DragText", "CRISPR");
    await admin.getByLabel("Feladatleírás").fill("Húzd a szavakat a helyükre!");
    await admin.locator("[data-cy=h5p-dragtext-text]").fill("A génollóban a Cas9 fehérje vágja el a DNS-t.");
    await makeBlank(admin, "h5p-dragtext-text", "Cas9");
    await makeBlank(admin, "h5p-dragtext-text", "DNS");
    await expect(admin.getByTestId("h5p-word-row")).toHaveCount(2);
    await admin.locator("[data-cy=h5p-dragtext-distractor]").fill("riboszóma");
    await admin.locator("[data-cy=h5p-dragtext-distractor]").press("Enter");
    await saveH5PContent(admin);

    await openAsCadet(cadet, id);
    await cadet.getByTestId("h5p-word").filter({ hasText: "Cas9" }).click();
    await cadet.getByTestId("h5p-zone-0").click();
    await cadet.getByTestId("h5p-word").filter({ hasText: "DNS" }).click();
    await cadet.getByTestId("h5p-zone-1").click();
    await retro(cadet, "h5p-check-btn").click();
    await expect(cadet.getByTestId("h5p-result")).toContainText("2 / 2");
  });

  test("kérdéssor (feleletválasztós + igaz/hamis)", async ({ admin, cadet }) => {
    const id = await createH5PMission(admin, "PW kérdéssor");
    await startH5PContent(admin, "H5P.QuestionSet", "Pályamérnöki vizsga");
    await admin.locator('[data-cy="h5p-qs-add-H5P.MultiChoice"]').click();
    await admin.locator("[data-cy=h5p-mc-question]").fill("Mit mond ki Newton III. törvénye?");
    await admin.getByPlaceholder("1. válasz").fill("Hatás–ellenhatás");
    await admin.getByPlaceholder("2. válasz").fill("Tehetetlenség");
    await admin.locator('[data-cy="h5p-qs-add-H5P.TrueFalse"]').click();
    await admin.locator("[data-cy=h5p-tf-question]").fill("A tolóerő vákuumban is hat.");
    await expect(admin.getByTestId("h5p-qs-row")).toHaveCount(2);
    await saveH5PContent(admin);

    await openAsCadet(cadet, id);
    await cadet.getByText("Hatás–ellenhatás").click();
    await retro(cadet, "h5p-check-btn").click();
    await expect(cadet.getByTestId("h5p-qs-dot-0")).toHaveAttribute("data-state", "correct");
    await retro(cadet, "h5p-qs-next").click();
    await cadet.locator("[role=tabpanel]:visible [role=radiogroup]").getByText("IGAZ").click();
    await retro(cadet, "h5p-qs-finish").click(); // az ellenőrizetlen igaz/hamist is kiértékeli
    await expect(cadet.getByTestId("h5p-qs-results").locator("tbody tr")).toHaveCount(2);
    await expect(cadet.getByTestId("h5p-result")).toContainText("2 / 2");
  });
});
