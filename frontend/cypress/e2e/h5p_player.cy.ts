/// <reference types="cypress" />
import { createMockJwt } from "../support/utils";

/**
 * H5P-missziók teljes köre (plans/h5p_fejlesztesi_terv.md PR 7), mockolt API-val (CI-ben fut): a natív lejátszók
 * (feleletválasztós, hézagkitöltés, szóbehúzás), a kérdéssor szerver oldali lépésekkel, a hivatalos lejátszó
 * sandboxolt iframe-je, és mobil (360 px) nézet. A szerver oldali pontozást a backend tesztek fedik — itt a
 * kliens küldi-e a helyes payloadot és jeleníti-e meg a szerver válaszát.
 *
 * Képernyőképek: `cypress/screenshots/h5p_player.cy.ts/` (desktop + mobil, típusonként).
 */

const token = createMockJwt(["ROLE_CADET", "mission:read", "mission:start"]);
const missionId = "h5p-m1";

const attempt = (score: number, maxScore: number, feedback: unknown = null) => ({
  score,
  maxScore,
  percentage: maxScore ? Math.round((100 * score) / maxScore) : 100,
  passed: score === maxScore,
  submittedAt: new Date().toISOString(),
  feedback,
});

const play = (mainLibrary: string, content: unknown, meta: unknown = {}, session: unknown = null) => ({
  missionId,
  title: `Teszt — ${mainLibrary}`,
  mainLibrary,
  content,
  meta,
  lastAttempt: null,
  session,
});

const visitPlay = () =>
  cy.visit(`/#/play/h5p/${missionId}`, {
    onBeforeLoad(win) {
      win.localStorage.setItem("token", token);
    },
  });

const assertNoHorizontalScroll = () => {
  cy.document().then((doc) => {
    expect(doc.documentElement.scrollWidth, "no horizontal overflow").to.be.at.most(doc.documentElement.clientWidth + 1);
  });
};

describe("H5P-missziók", () => {
  beforeEach(() => {
    cy.intercept("GET", "**/api/auth/me", {
      statusCode: 200,
      body: { id: "cadet-1", username: "cypress_cadet", roles: ["ROLE_CADET"], permissions: ["mission:read", "mission:start"] },
    }).as("getMe");
    cy.intercept("GET", "**/api/feature-flags/**", { statusCode: 200, body: { enabled: false } });
  });

  it("feleletválasztós: kiválasztás → ellenőrzés → a szerver eredménye → Tovább", () => {
    cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
      body: play("H5P.MultiChoice", {
        question: "<p>Melyik bolygó a legnagyobb?</p>",
        answers: [{ text: "<div>Jupiter</div>" }, { text: "<div>Mars</div>" }],
        behaviour: { randomAnswers: false },
      }, { singleAnswer: true }),
    }).as("play");
    cy.intercept("POST", `**/api/h5p/missions/${missionId}/attempts`, {
      body: attempt(1, 1, { answers: [{ index: 0, selected: true, correct: true }, { index: 1, selected: false }], showSolutions: true }),
    }).as("submit");

    visitPlay();
    cy.wait("@play");
    cy.contains("Jupiter").click();
    cy.screenshot("multichoice-desktop");
    cy.get("[data-cy=h5p-check-btn]").click();
    cy.wait("@submit").its("request.body").should("deep.equal", { answers: { selected: [0] } });
    cy.get("[data-testid=h5p-result]").should("contain", "1 / 1");
    cy.get("[data-cy=h5p-next-btn]").should("exist");
  });

  it("hézagkitöltés: a mezők a mondaton belül, a válaszok sorrendben mennek", () => {
    cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
      body: play("H5P.Blanks", {
        text: "<p>Töltsd ki!</p>",
        segments: [[
          { type: "text", html: "<p>Newton II. törvénye: F = m · " },
          { type: "blank", index: 0, tip: "gyorsulás" },
          { type: "text", html: ", a mértékegység " },
          { type: "blank", index: 1 },
          { type: "text", html: ".</p>" },
        ]],
      }, { blankCount: 2 }),
    }).as("play");
    cy.intercept("POST", `**/api/h5p/missions/${missionId}/attempts`, {
      body: attempt(1, 2, { blanks: [{ index: 0, correct: true }, { index: 1, correct: false }], showSolutions: false }),
    }).as("submit");

    visitPlay();
    cy.wait("@play");
    cy.get("[data-testid=h5p-blank-0]").closest("p").should("contain", "F = m");
    cy.get("[data-testid=h5p-blank-0]").type("a");
    cy.get("[data-testid=h5p-blank-1]").type("joule");
    cy.screenshot("blanks-desktop");
    cy.get("[data-cy=h5p-check-btn]").click();
    cy.wait("@submit").its("request.body").should("deep.equal", { answers: { answers: ["a", "joule"] } });
    cy.get("[data-testid=h5p-blank-0]").should("have.attr", "data-state", "correct");
    cy.get("[data-testid=h5p-blank-1]").should("have.attr", "data-state", "incorrect");
    cy.get("[data-cy=h5p-retry-btn]").should("exist");
  });

  it("szóbehúzás: koppintásos mód (szó → hely), a szavak szövege megy", () => {
    cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
      body: play("H5P.DragText", {
        taskDescription: "<p>Húzd a helyére!</p>",
        segments: [
          { type: "text", text: "A CRISPR-ben a " },
          { type: "blank", index: 0 },
          { type: "text", text: " vágja el a " },
          { type: "blank", index: 1, tip: "örökítőanyag" },
          { type: "text", text: "-t." },
        ],
        words: ["DNS", "riboszóma", "Cas9"],
      }, { blankCount: 2 }),
    }).as("play");
    cy.intercept("POST", `**/api/h5p/missions/${missionId}/attempts`, {
      body: attempt(2, 2, { blanks: [{ index: 0, correct: true }, { index: 1, correct: true }], showSolutions: true }),
    }).as("submit");

    visitPlay();
    cy.wait("@play");
    cy.contains("[data-testid=h5p-word]", "Cas9").click();
    cy.get("[data-testid=h5p-zone-0]").click().should("contain", "Cas9");
    cy.contains("[data-testid=h5p-word]", "DNS").click();
    cy.get("[data-testid=h5p-zone-1]").click();
    cy.screenshot("dragtext-desktop");
    cy.get("[data-cy=h5p-check-btn]").click();
    cy.wait("@submit").its("request.body").should("deep.equal", { answers: { placements: ["Cas9", "DNS"] } });
    cy.get("[data-testid=h5p-zone-0]").should("have.attr", "data-state", "correct");
  });

  it("kérdéssor: bevezető → kérdésenkénti szerver-lépés → befejezés → eredménytábla", () => {
    cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
      body: play("H5P.QuestionSet", {
        introPage: { showIntroPage: true, title: "Pályamérnöki vizsga", introduction: "<p>Sok sikert!</p>" },
        passPercentage: 50,
        questions: [
          { library: "H5P.MultiChoice 1.16", params: { question: "<p>Newton III.?</p>", answers: [{ text: "<div>Hatás–ellenhatás</div>" }, { text: "<div>Tehetetlenség</div>" }], behaviour: { randomAnswers: false } }, meta: { singleAnswer: true } },
          { library: "H5P.TrueFalse 1.8", params: { question: "<p>Vákuumban van tolóerő.</p>" }, meta: {} },
        ],
      }, { questionCount: 2 }, { results: [null, null] }),
    }).as("play");
    cy.intercept("POST", `**/api/h5p/missions/${missionId}/steps`, (req) => {
      const question = req.body.step.question;
      req.reply({ question, score: 1, maxScore: 1, passed: true, locked: false, feedback: null });
    }).as("step");
    cy.intercept("POST", `**/api/h5p/missions/${missionId}/attempts`, {
      body: attempt(2, 2, { questions: [
        { question: 0, library: "H5P.MultiChoice", score: 1, maxScore: 1, answered: true },
        { question: 1, library: "H5P.TrueFalse", score: 1, maxScore: 1, answered: true },
      ] }),
    }).as("submit");

    visitPlay();
    cy.wait("@play");
    cy.contains("Pályamérnöki vizsga").should("be.visible");
    cy.screenshot("questionset-intro-desktop");
    cy.get("[data-cy=h5p-qs-start]").click();

    // 1. kérdés: ellenőrzés a gyermek saját gombjával → szerver-lépés
    cy.contains("Hatás–ellenhatás").click();
    cy.get("[data-cy=h5p-check-btn]").click();
    cy.wait("@step").its("request.body").should("deep.equal", { step: { question: 0, answers: { selected: [0] } } });
    cy.get("[data-testid=h5p-qs-dot-0]").should("have.attr", "data-state", "correct");

    // 2. kérdés: válasz ellenőrzés nélkül — a Befejezés értékeli ki
    cy.get("[data-cy=h5p-qs-next]").click();
    // a gombcsoporton belül: a kártya „IGAZ / HAMIS” típuscímkéje is tartalmazza a szót
    cy.get("[role=tabpanel]:visible [role=radiogroup]").contains("IGAZ").click();
    cy.get("[data-cy=h5p-qs-finish]").click();
    cy.wait("@step").its("request.body.step.question").should("equal", 1);
    cy.wait("@submit");
    cy.get("[data-testid=h5p-qs-results] tbody tr").should("have.length", 2);
    cy.screenshot("questionset-result-desktop");
  });

  it("hivatalos lejátszó: sandboxolt iframe allow-same-origin nélkül", () => {
    cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
      body: play("H5P.MemoryGame", { cards: [] }, {
        fallback: true,
        h5pJson: { title: "Memory", mainLibrary: "H5P.MemoryGame" },
        contentPath: "/h5p-files/content/k1",
        librariesPath: "/h5p-files/libraries",
        nonScored: false,
      }),
    }).as("play");

    visitPlay();
    cy.wait("@play");
    cy.get("[data-testid=h5p-fallback-iframe]")
      .should("have.attr", "sandbox", "allow-scripts")
      .and("have.attr", "src", "/h5p-player/player.html");
    // pontozott típusnál nincs „Megnéztem” gomb (a 0/0 teljesítést a szerver is elutasítja)
    cy.get("[data-cy=h5p-mark-done-btn]").should("not.exist");
  });

  describe("mobil (360 px)", () => {
    beforeEach(() => cy.viewport(360, 800));

    it("hézagkitöltés és szóbehúzás vízszintes scroll nélkül", () => {
      cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
        body: play("H5P.Blanks", {
          text: "<p>Töltsd ki!</p>",
          segments: [[
            { type: "text", html: "<p>A szagmolekulák az orrüreg " },
            { type: "blank", index: 0, tip: "az orrüreg teteje" },
            { type: "text", html: " lévő receptorokhoz kötődnek.</p>" },
          ]],
        }, { blankCount: 1 }),
      }).as("blanks");
      visitPlay();
      cy.wait("@blanks");
      cy.get("[data-testid=h5p-blank-0]").should("be.visible").and("have.css", "font-size", "16px");
      assertNoHorizontalScroll();
      cy.screenshot("blanks-mobile");

      cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
        body: play("H5P.DragText", {
          taskDescription: "<p>Húzd a helyére!</p>",
          segments: [{ type: "text", text: "A CRISPR-ben a " }, { type: "blank", index: 0 }, { type: "text", text: " vág." }],
          words: ["Cas9", "riboszóma"],
        }, { blankCount: 1 }),
      }).as("drag");
      visitPlay();
      cy.reload();
      cy.wait("@drag");
      cy.contains("[data-testid=h5p-word]", "Cas9").click();
      cy.get("[data-testid=h5p-zone-0]").click().should("contain", "Cas9");
      assertNoHorizontalScroll();
      cy.screenshot("dragtext-mobile");
    });
  });

  it("elágazó történet: kezdés → döntés → befejezés → vissza a döntéshez, mobilon is", () => {
    cy.viewport(360, 740);
    const question = {
      stepCount: 1,
      scene: { node: 1, type: "question", canGoBack: false, question: "<p>Mit teszel először?</p>", alternatives: ["Megkérem Bitet, hogy mérje meg a levegőt", "Visszafekszem"] },
    };
    const ending = (score: number) => ({
      stepCount: 2,
      ending: { title: score === 3 ? "Rejtély megoldva!" : "Szerencséd volt", subtitle: "<p>Zárszó.</p>", score, maxScore: 3, canReturnToDecision: true },
    });
    cy.intercept("GET", `**/api/h5p/missions/${missionId}/play`, {
      body: play("H5P.BranchingScenario", {
        title: "A szag nyomában",
        startScreen: { title: "A szag nyomában", subtitle: "<p>Banánszag egy űrhajón.</p>" },
        stepCount: 0,
        scene: { node: 0, type: "text", canGoBack: false, title: "Banánszag hajnalban", text: "<p>Arra ébredsz, hogy <strong>banánszag</strong> van.</p>" },
      }, { scored: true }, { started: false }),
    });
    cy.intercept("POST", `**/api/h5p/missions/${missionId}/steps`, (req) => {
      const { action, alternative } = req.body.step ?? req.body;
      req.reply(action === "choose" ? ending(alternative === 0 ? 3 : 1) : question);
    }).as("step");
    cy.intercept("POST", `**/api/h5p/missions/${missionId}/attempts`, { body: attempt(3, 3) }).as("submit");

    visitPlay();
    cy.get("[data-cy=h5p-story-start-btn]").click();
    cy.contains("Banánszag hajnalban");
    assertNoHorizontalScroll();
    cy.get("[data-cy=h5p-story-next-btn]").click();
    cy.contains("Visszafekszem").click();
    cy.contains("Szerencséd volt");
    cy.get("[data-cy=h5p-story-decision-btn]").click();
    cy.contains("Megkérem Bitet");
    assertNoHorizontalScroll();
    cy.screenshot("branching-mobile");
    cy.contains("Megkérem Bitet").click();
    cy.wait("@submit");
    cy.get("[data-testid=h5p-result]").should("contain", "3 / 3");
  });
});
