# Agent-feladat: H5P 4. lépés — hézagkitöltés (`H5P.Blanks`) + szóbehúzás (`H5P.DragText`)

> Megrendelő: Norbi. Írta: legymernok-claude2 (2026-12-08). Ez a fájl a teljes feladatleírás — olvasd végig, mielőtt
> bármit csinálsz. Ha valami nem egyértelmű, kérdezz, ne találgass.

## 0. Kontextus röviden

- A LégyMérnök H5P-támogatása **egymásra épülő PR-okban** készül, merge nélkül:
  `#74` backend alap → `#75` feleletválasztós + igaz/hamis → `#76` villámkvíz → **a te PR-od (4. lépés)**.
- A H5P-feladatokat a **saját React-lejátszónk** jeleníti meg a QUIZ-küldetés dizájnjában, és **a szerver pontoz**:
  a kliens soha nem kapja meg a helyes válaszokat. A tartalom a hivatalos H5P `content.json` formátum (D-25).
- Tervek: `plans/h5p_fejlesztesi_terv.md` (PR 4), `plans/h5p-design/20-fill-in-the-blanks.md`,
  `plans/h5p-design/21-drag-the-words.md`, dizájn: `plans/h5p-design/00-alapok.md` 1.5 pont (QUIZ-dizájn).
  (A `plans/h5p-design/` a `docs/moodle-research` ágon van: `git show docs/moodle-research:plans/h5p-design/20-fill-in-the-blanks.md`.)

## 1. Munkamód — kötelező

- Ág: **`feat/h5p-04-blanks-dragtext`** (már létezik, a `feat/h5p-03-single-choice-set`-ből). Ezen dolgozz.
- **PR a `feat/h5p-03-single-choice-set` ágba** (`gh pr create --base feat/h5p-03-single-choice-set`), NEM `main`-be.
  Ne mergelj semmit.
- Kis, logikai commitok. Commit üzenet magyarul, a meglévő stílusban (`feat(h5p): …`, `test(h5p): …`).
- Olvasd el előbb: `CLAUDE.md`, `backend/CLAUDE.md` (H5P szekció!), `frontend/CLAUDE.md` — különösen a biztonsági
  ellenőrzőlistákat.
- Tesztet és buildet futtathatsz: `cd backend && mvn -q -B test`, `cd frontend && npx tsc --noEmit -p tsconfig.app.json`,
  `npx vitest run`, `npx eslint src/components/h5p`. A végén **minden tesztnek zöldnek kell lennie**.

## 2. Minta, amit kövess (ne találj ki új architektúrát)

A 2–3. lépés pontosan ugyanezt csinálta MC/TF/villámkvíz típusokra. Másold a mintát:

| Mit | Hol a minta |
|---|---|
| Szerver oldali pontozó | `backend/.../service/h5p/scoring/MultiChoiceScorer.java`, `TrueFalseScorer.java` (`H5PScorer` interfész) |
| Pontozó-tesztek | `backend/src/test/.../service/h5p/scoring/MultiChoiceScorerTest.java` |
| Lejátszás/beküldés | `H5PPlayService` (`getPlay` / `submit`) — **nem kell módosítani**, csak új `@Component` pontozót írni |
| Natív típus lista | `H5PNativeTypeRegistry` — a `H5P.Blanks 1.14` és `H5P.DragText 1.10` **már benne van** |
| Frontend lejátszó | `frontend/src/components/h5p/players/MultiChoicePlayer.tsx` + regisztráció a `players/index.ts`-ben |
| Közös elemek | `components/h5p/shared/` (`TaskCard`, `ChoiceTile`, `ResultBanner`, `html.tsx`), `theme/retroQuiz.ts` |
| Szerkesztő | `components/h5p/editors/MultiChoiceEditor.tsx` + `multiChoiceModel.ts` + `H5PEditorPanel.tsx` (`EDITABLE_TYPES`) |
| i18n | `frontend/src/i18n/config.ts` → `h5p.*` kulcsok, **hu és en** egyszerre |

## 3. Backend feladatok

### 3.1 `BlanksScorer` (`H5P.Blanks`)

Hivatalos forrás (töltsd le és olvasd el!):
`https://raw.githubusercontent.com/h5p/h5p-blanks/master/js/blanks.js` és `.../js/cloze.js`.

- **Tartalom:** `questions: string[]` — HTML szövegek, bennük a hézagok `*megoldás*` jelöléssel.
  Egy hézagon belül: `*a/b/c*` = elfogadott alternatívák, `*válasz:tipp*` = tipp (a `:` utáni rész).
  A hézag szövegéből a HTML-tageket ki kell szedni (`blanks.js` 277. sor környéke), az entitásokat dekódolni.
- **Pontozás (cloze.js `correct()`, blanks.js `getScore/getMaxScore`):**
  - max = hézagok száma (az összes kérdésben együtt), pont = helyes hézagok száma;
  - `behaviour.caseSensitive` (**alap: true**) — ha false, kisbetűsítve hasonlít;
  - a válasz és a megoldás trimmelve hasonlítva;
  - `behaviour.acceptSpellingErrors` (alap: false): Damerau–Levenshtein távolság — ha a megoldás hossza > 9, akkor
    ≤ 2 eltérés elfogadott; ha > 3, akkor ≤ 1; különben pontos egyezés kell;
  - siker: pont == max.
- **`sanitizeForPlayer`:** a lejátszónak a szöveg **hézagok nélkül** menjen: minden kérdést darabolj
  `[{type:"text", html:"…"}, {type:"blank", index:n, tip?:"…"}]` szerkezetre (a megoldás NEM mehet ki, a tipp igen).
  Ezt tedd egy új mezőbe (pl. `segments`), az eredeti `questions` mezőt töröld a kimenetből.
- **Válasz formátuma:** `{"answers": ["…", "…"]}` — hézagonként egy string (sorrend = a hézagok sorrendje).
  Validáld: tömb, pontosan max elem, string elemek, ésszerű hosszkorlát (pl. 200 karakter / hézag).
- **Visszajelzés:** hézagonként `{index, correct}`, és a helyes megoldás (`solutions`) **csak** akkor, ha
  `revealSolutions || passed` és `enableSolutionsButton` (ugyanaz a szabály, mint az MC-nél).
- `normalizedAnswers`: `{"answers":[…]}` trimmelve.
- `validateContent`: legalább 1 kérdés és legalább 1 hézag összesen; minden hézagban legalább 1 nem üres megoldás.

### 3.2 `DragTextScorer` (`H5P.DragText`)

Hivatalos forrás: `https://raw.githubusercontent.com/h5p/h5p-drag-text/master/src/scripts/drag-text.js`,
`.../src/scripts/parse-text.js`.

- **Tartalom:** `textField` (sima szöveg, sortörésekkel), benne `*szó*` = húzható szó a helyén.
  A csillagon belül: `*szó:tipp*`, `*szó\+helyes visszajelzés*`, `*szó\-hibás visszajelzés*` (ld. `parse-text.js` `lex`).
  `distractors`: plusz hibás szavak, ugyanilyen `*szó*` jelöléssel. `taskDescription`: HTML feladatleírás.
- **Pontozás:** max = hézagok (dropzone-ok) száma, pont = ahol a jó szó van (`calculateScore`), siker: pont == max.
- **`sanitizeForPlayer`:** `segments` a szövegből (szöveg + üres dropzone, tipp mehet, visszajelzés NEM), és egy
  **szerver által kevert** `words` lista (a helyes szavak + a distractorok, duplikátumokkal együtt). A szavak maguk
  láthatók (ez a feladat lényege), csak az nem, melyik hova való. `textField`, `distractors` törlendő a kimenetből.
- **Válasz:** `{"placements": ["szó vagy null", …]}` dropzone-onként — a **szó szövegét** küldd, ne indexet
  (így a keverés nem számít). Validáld: tömb, pontos hossz, minden szó szerepeljen a pool-ban (multiset!).
- **Visszajelzés:** dropzone-onként `{index, correct, feedback?}` (`\+`/`\-` visszajelzés a hivatalos szerint),
  helyes szó csak `revealSolutions || passed` mellett.
- `validateContent`: legalább 1 `*szó*` a `textField`-ben.

### 3.3 Közös szövegelemző

A két típus jelölése hasonló, de **nem ugyanaz** (Blanks: `/` alternatívák + `:` tipp; DragText: `:` tipp, `\+`, `\-`).
Írj egy kis, jól tesztelt elemzőt (pl. `service/h5p/scoring/StarMarkupParser.java`), és **ugyanazokat a teszteseteket**
használd a frontend-elemzőhöz is (a szerkesztő előnézetéhez kell).

### 3.4 Tesztek (backend)

`BlanksScorerTest`, `DragTextScorerTest`, elemző-teszt. Kötelező esetek: alternatívák, tipp, kis/nagybetű be/ki,
elgépelés-tűrés (hossz-határok: 3, 4, 9, 10 karakter), HTML a hézagban, entitások (`&amp;`), sanitize-ban **nincs
megoldás** (szerializáld és keresd meg!), rossz válaszformátum → `InvalidRequestException`, distractor kezelés,
ismétlődő szó a pool-ban, `revealSolutions` false mellett nincs megoldás a visszajelzésben.

## 4. Frontend feladatok

### 4.1 Lejátszók (QUIZ-dizájn: fekete, monospace, amber/zöld/piros, szögletes, `RetroButton`)

- `BlanksPlayer.tsx`: a `segments`-ből szöveg + beviteli mezők (inline `input`, monospace, amber keret fókuszban).
  Mobilon: a mező ne zoomoljon (font-size ≥ 16px), `autoCapitalize="off"`, `autoCorrect="off"`, `spellCheck={false}`.
  Tipp: kis `?` gomb → popover. Ellenőrzés után hézagonként zöld/piros keret + ✓/✕, megoldás ha a szerver küldi.
- `DragTextPlayer.tsx`: szó-csempék pool-ja + dropzone-ok a szövegben. **Kötelező a koppintásos mód** (koppints
  egy szóra → kijelölve, koppints egy helyre → odakerül; foglalt helyre → a régi visszamegy a pool-ba) — mint a
  meglévő `components/play/FillInBlankView.tsx`. Húzás opcionális (ha `@dnd-kit`-et hozol be, indokold a PR-ban).
  Billentyűzetről is kezelhető legyen.
- Mindkettő: Ellenőrzés → `onSubmit`, Újra / Tovább gombok ugyanúgy, mint a `MultiChoicePlayer`-ben
  (`alreadyPassed` prop is!). Regisztráld őket a `players/index.ts`-ben (+ `h5pTypeLabelKeys`).
- **TILOS** `dangerouslySetInnerHTML` — a HTML-t a `shared/H5PRichText` / `renderSafeHtml` jeleníti meg.
  A DragText `textField` sima szöveg → sima szövegként (sortörés: `white-space: pre-wrap`).

### 4.2 Szerkesztők

- `BlanksEditor.tsx` + `blanksModel.ts`: kérdések listája (fel/le/törlés). Kérdésenként szöveg; **jelöld ki a szót a
  mezőben → „Hézag lesz” gomb** körbeteszi `*…*`-gal. Egy hézag szerkesztése: alternatívák (`/`) és tipp (`:`) külön
  mezőkben, ne kelljen a jelölést kézzel írni. Élő előnézet a lejátszóval. Beállítások: kis/nagybetű, elgépelés-tűrés,
  újrapróbálás, megoldás mutatása.
- `DragTextEditor.tsx` + `dragTextModel.ts`: feladatleírás, szöveg ugyanilyen „Hézag lesz” gombbal, distractor-szavak
  chip-listaként.
- Regisztráld az `H5PEditorPanel.tsx` `EDITABLE_TYPES`-ába (create + validate), új i18n kulcsok hu+en.

### 4.3 Tesztek (frontend, Vitest)

Lejátszónként: bevitel/koppintás → `onSubmit` a helyes payloaddal, eredmény-állapotok, Újra, `alreadyPassed`.
Elemző: ugyanazok az esetek, mint a backendben. Szerkesztő-modell: validálás, „Hézag lesz” átalakítás.

## 5. Kész, ha

- [ ] Egy h5p.org-ról letöltött **Fill in the Blanks** és **Drag the Words** `.h5p` importálható, natívan lejátszható,
      szerkeszthető, exportálható (a backend import már elfogadja ezeket a típusokat).
- [ ] A `GET /api/h5p/missions/{id}/play` válaszában **sehol** nincs megoldás (teszt bizonyítja).
- [ ] A pontozás egyezik a hivatalos JS-sel (a tesztekben hivatkozz a forrás sorra/függvényre).
- [ ] Mobilon (360 px) kényelmesen kitölthető — csatolj képernyőképet a PR-hoz, ha tudsz.
- [ ] `mvn test`, `vitest`, `tsc`, az új fájlok ESLint-je mind zöld; a PR leírásában a számok.

## 6. Amit NE csinálj

- Ne módosítsd a meglévő `FILL_IN_BLANK` misszió-típust (`FillInBlankView`, `FillInBlankService`) — az marad.
- Ne nyúlj a `H5PPlayService`/`H5PContentService` logikájához, hacsak nem muszáj (ha igen, írd le miért).
- Ne adj hozzá új Flyway-migrációt (nem kell hozzá).
- Ne pusholj `main`-re, ne mergelj, ne írj titkot (token, jelszó) semmilyen fájlba.
