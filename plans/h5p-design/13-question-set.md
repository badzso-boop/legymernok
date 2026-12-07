# 13 — Question Set (`H5P.QuestionSet 1.21`) — konténer

> Forrás: `docs/reference/h5p/content-types/h5p-question-set/semantics.json` · Közös szabályok: `00-alapok.md` (különösen 6.)
> Lejátszó: `players/QuestionSetPlayer.tsx` · Szerkesztő: `editors/QuestionSetEditor.tsx`

---

## 1. Összefoglaló

Kvíz-konténer: bevezető oldal → egymás utáni kérdés-diák (mindegyik egy önálló H5P feladat) →
eredményoldal. A gyermek-típusok: `MultiChoice`, `DragQuestion`, `Blanks`, `MarkTheWords`, `DragText`,
`TrueFalse`, `Essay`, `MultiMediaChoice`. A konténer csak navigál, összesít és felülírja a gyermekek
gombjait — **a kérdést mindig a gyermek natív lejátszója rendereli** (rekurzív `H5PNativePlayer`).

**Pedagógiai cél:** vegyes típusú, összesített pontszámú felmérő / küldetés-záró vizsga.

**LégyMérnök példa („Pályamérnöki vizsga” — a Mechanika rendszer záró küldetése):**
bevezető (borítókép: rakéta a kilövőálláson) · 1. MC: Newton III. törvénye · 2. True/False: tolóerő vákuumban ·
3. Blanks: „F = m · ___” · 4. DragText: mértékegységek párosítása · 5. Essay: „Indokold, miért többlépcsős
egy hordozórakéta!” · eredmény: 70% felett siker-videó (rakétaindítás).

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `introPage.showIntroPage` | bool | bevezető oldal |
| `introPage.title` / `introduction` / `startButtonText` / `backgroundImage` (+ alt) | | |
| `questions[]` | list of library, min 1 | lásd fenti 8 típus; `subContentId`-vel |
| `progressType` | `dots` \| `textual` | |
| `passPercentage` | 0–100 (**50**) | |
| `disableBackwardsNavigation` | bool | |
| `randomQuestions` / `poolSize` | bool / number | véletlen sorrend; `poolSize` darab kérdés a teljes listából |
| `endGame.showResultPage` / `showSolutionButton` / `showRetryButton` | bool | |
| `endGame.overallFeedback[]` | range-lista | (`oldFeedback.*` csak régi tartalom → konverzió importkor) |
| `endGame.showAnimations` / `skippable` / `successVideo` / `failVideo` | | eredmény előtti videó |
| `endGame.noResultMessage`, `message`, `amountCorrect`, … | szöveg | i18n |
| `override.checkButton` / `showSolutionButton` / `retryButton` | bool / `on`\|`off` | gyermek-gombok felülírása |
| `override.backgroundImage` | image | a teljes set háttere |
| `texts.*` | szöveg | i18n |

---

## 3. Lejátszó — mobil

```
 Bevezető                       Kérdés-dia                       Eredmény
┌───────────────────────┐   ┌───────────────────────┐   ┌───────────────────────┐
│ ←                     │   │ ← PÁLYAMÉRNÖKI  ●●◉○○ │   │ ← PÁLYAMÉRNÖKI        │
├───────────────────────┤   ├───────────────────────┤   ├───────────────────────┤
│ ┌───────────────────┐ │   │ 3 / 5 · Kitöltés      │   │        ◯ 78%          │
│ │ [borítókép,       │ │   │                       │   │     7 / 9 pont        │
│ │  16:9, gradiens   │ │   │  ┌ gyermek-lejátszó ┐ │   │  ✓ SIKERES  +120 XP   │
│ │  alul]            │ │   │  │ (pl. Blanks)     │ │   │  „Indulásra kész!”    │
│ └───────────────────┘ │   │  │ F = m · [____]   │ │   │ ┌───────────────────┐ │
│ PÁLYAMÉRNÖKI VIZSGA   │   │  │                  │ │   │ │1 MC        2/2  ✓│ │
│ 5 feladat · ~8 perc   │   │  └──────────────────┘ │   │ │2 Igaz/Hamis 1/1 ✓│ │
│ Teljesítés: 50%       │   │                       │   │ │3 Kitöltés   0/1  ✕│ │
│ <bevezető szöveg>     │   │                       │   │ │4 Húzás      3/3 ✓│ │
│                       │   │                       │   │ │5 Esszé      1/2  !│ │
├───────────────────────┤   ├───────────────────────┤   │ └───────────────────┘ │
│ [   INDÍTÁS  🚀   ]   │   │ [‹] [ELLENŐRZÉS]  [›] │   │ [MEGOLDÁS] [ÚJRA]     │
└───────────────────────┘   └───────────────────────┘   └───────────────────────┘
```

**Navigáció és gyermek-delegálás**
- A gyermek gombjai (Ellenőrzés / Újra / Megoldás) **ugyanabba az akció-sávba** kerülnek, mint a set
  ‹ › gombjai (a `MissionPlayerActions` portálon keresztül) — nincs „gomb a gombban” H5P-érzés.
- ‹ / › mindig látszik (‹ rejtve, ha `disableBackwardsNavigation`); az utolsó dián › helyett **Befejezés**
  (`finishButton`). Swipe vízszintesen lapoz — **kivéve**, ha a gyermek drag-típus (DragQuestion,
  DragText): ott a swipe ki van kapcsolva, ütközés elkerülésére.
- Ellenőrizetlen kérdésről tovább lehet lépni (H5P is engedi); a pontsorban üres karika marad.
  Befejezéskor, ha van megválaszolatlan: bottom-sheet „2 kérdés válasz nélkül — mégis befejezed?”.
- `progressType = dots`: pontsor (tap → ugrás, ha a hátra-navigáció engedélyezett), színe a gyermek
  állapota szerint (üres / megválaszolt accent / ellenőrzött success-error); `textual`: „3 / 5” chip.
- Eredményoldal sorára tap → a kérdés megoldás-nézetben nyílik (ha `showSolutionButton`).
- `showAnimations` + videó: az eredmény előtt teljes képernyős videó, `skippable` esetén „Kihagyás”.

---

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────────────┐
│ ←  PÁLYAMÉRNÖKI VIZSGA                                    3 / 5      │
├──────────────┬───────────────────────────────────────────────────────┤
│ Kérdések     │                                                       │
│ ✓ 1 Feleletv.│      ┌──── gyermek-lejátszó (max 760 / 1100 px) ───┐ │
│ ✓ 2 Igaz/Ham.│      │                                              │ │
│ ◉ 3 Kitöltés │      │  F = m · [______]                            │ │
│ ○ 4 Húzás    │      │                                              │ │
│ ○ 5 Esszé    │      └──────────────────────────────────────────────┘ │
│ ──────────── │                                                       │
│ 3 / 9 pont   │   [‹ Előző]          [ Ellenőrzés ]        [Következő ›]│
└──────────────┴───────────────────────────────────────────────────────┘
```

- Oldalpanel (`md`+, 220 px): kérdéslista típusikonnal és állapottal (a pontsor bővített változata);
  `disableBackwardsNavigation` mellett a korábbi elemek nem kattinthatók.
- Billentyűk: `Alt+←/→` lapoz (a sima nyilakat a gyermek használhatja), `Alt+Enter` = Befejezés.
- A gyermek szélessége a saját típusától függ (szöveges 760, vizuális 1100 px — alapok 3.).

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Indítás | borítókép scale 1 → 1.06 + fade, a bevezető kártya felfelé „kilövődik” (y → −40, `slow`), Space-en rövid `WarpTransition` |
| Diaváltás | közös `SlideTransition` (12. pont): irányfüggő x-eltolás, `slow`, `ease.inOut`; a pontsor indikátor `layoutId`-vel csúszik az új pontra |
| Gyermek ellenőrzése | a gyermek saját koreográfiája; a set csak a pontsor-pontot színezi (`base`) |
| Eredmény | `ScoreBurst` + a táblázat sorai stagger; siker esetén konfetti-csillagok, bukásnál nincs, csak a ring |
| Újra | az eredményoldal le, az első dia vissza (fordított `SlideTransition`), minden gyermek `reset()` |

---

## 6. Pontozás

- `maxScore = Σ gyermek.maxScore`; `score = Σ gyermek.score` (a gyermek a saját hivatalos logikája szerint —
  10/11/15 stb. fájlok). Nincs külön súlyozás.
- `poolSize` esetén csak a kiválasztott kérdések számítanak.
- `success = score / maxScore × 100 ≥ passPercentage` (alap 50).
- Befejezéskor a még nem ellenőrzött gyermekeken a set meghívja a `check()`-et (H5P is így tesz: a
  „Befejezés” minden választ kiértékel), majd összesít.
- Esszé gyermek `ignoreScoring` mellett a `pointsHost` értékkel számít (ld. 15).
- Eredményobjektum: `{ score, maxScore, …, children: [{subContentId, library, score, maxScore, answers}] }` —
  a backend a gyermekenkénti bontást is tárolja (analitikához).

**Gyermek-szerződés (közös `H5PChildHandle` ref-API):** `check()`, `showSolutions()`, `reset()`,
`getResult()`, `getCurrentState()`, `isAnswered()`, + `buttons` override prop
(`{check?: boolean, retry?: 'on'|'off', solution?: 'on'|'off'}`), + `onAnswered`/`onChecked` callback.
Ezt a 10–17 típusok mind implementálják; a Course Presentation / Interactive Book / Column is ezt használja.

---

## 7. Szerkesztő

```
Desktop                                                  Mobil
┌───────────────────────────┬──────────────────────┐    ┌──────────────────────────┐
│ ▸ Bevezető oldal  [ki/be] │                      │    │ Kvíz: Pályamérnöki vizsga│
│ Kérdések                  │   élő előnézet       │    │ Kérdések (5)             │
│ ┌───────────────────────┐ │   (a kijelölt        │    │ ┌──────────────────────┐ │
│ │≡ 1 ◉ Feleletválasztós │ │    kérdés, vagy      │    │ │1 ◉ Newton III.     › │ │
│ │≡ 2 ⇄ Igaz/Hamis       │ │    a teljes set      │    │ │2 ⇄ Tolóerő vákuu…  › │ │
│ │≡ 3 ▭ Kitöltés     ◀── │ │    „Lejátszás”       │    │ │3 ▭ F = m · ___     › │ │
│ │≡ 4 ⇆ Szavak húzása    │ │    gombbal)          │    │ └──────────────────────┘ │
│ │≡ 5 ✎ Esszé            │ │                      │    │ [+ Kérdés]               │
│ └───────────────────────┘ │                      │    │ ▸ Eredményoldal          │
│ [+ Kérdés ▾] [⇪ Szövegből]│                      │    │ ▸ További beállítások    │
│ ▸ Eredményoldal           │                      │    └──────────────────────────┘
│ ▸ További beállítások     │                      │    tap egy sorra → teljes
└───────────────────────────┴──────────────────────┘    képernyős gyermek-szerkesztő
```

- A kijelölt kérdés **a gyermek saját okos szerkesztőjével** nyílik (10, 11, 15 …) — inline desktopon
  (a lista alatt / helyett „‹ Vissza a kvízhez” morzsával), mobilon teljes képernyős lapon.
- `+ Kérdés ▾`: típusválasztó rács ikonokkal és egy-mondatos leírással (nem a H5P legördülő listája).
- **Típusváltás** egy kérdésen belül (MC ↔ True/False ↔ SingleChoice-ra nem, mert az nem gyermek):
  ahol a tartalom átvihető (kérdésszöveg), felajánljuk.
- **Szövegből** import (MC + True/False formátum, a H5P textual editor megfelelője):
  `Kérdés?` / `*helyes` / `rossz` / üres sor → MC; `Állítás (I)` → True/False.
- Sablonok: „5 kérdéses feleletválasztós”, „Igaz/Hamis villámkör”, „Vegyes záróvizsga”.
- **Elöl:** `introPage` (összecsukva, egy kapcsolóval), `questions`, `passPercentage`, `endGame.overallFeedback`.
- **„További beállítások”:** `progressType`, `disableBackwardsNavigation`, `randomQuestions` + `poolSize`
  (együtt, „Kérdésbank: N-ből véletlenszerűen M”), `endGame.showResultPage`/`showSolutionButton`/
  `showRetryButton`, `override.*` (érthető címkével: „Ellenőrzés gomb a kérdéseken”, „Megoldás gomb:
  kérdésenként / mindenhol / sehol”), `override.backgroundImage`, `endGame.showAnimations` + videók.
- Haladó: `texts.*`, `endGame` szöveg-mezői, `oldFeedback.*`.

---

## 8. Akadálymentesség

- Diaváltáskor fókusz a gyermek kérdés-címére; `aria-live`: „3. kérdés az 5-ből, Kitöltés”.
- A pontsor `role="tablist"`-ként (H5P is így), `aria-label`: „3. kérdés, megválaszolva”.
- Az eredménytábla valódi `<table>`, fejléccel; a gyermek-típus neve szöveggel, nem csak ikonnal.
- A siker/bukás videónál felirat (ha van) és mindig elérhető „Kihagyás” — `skippable`-től függetlenül,
  ha a felhasználó reduced motion-t kér.

---

## 9. Megvalósítás

- Komponensek: `QuestionSetPlayer`, `QuestionSetIntro`, `QuestionSetResult` (közös `ResultTable`),
  `QuestionNavigator` (pontsor + oldalpanel), `H5PChildHost` (ref-API, gomb-override, portál az
  akció-sávba), `QuestionSetEditor`, `ChildTypePicker`, `TextImportDialog` (közös, 12-ből).
- Függés: a gyermek-típusok lejátszói; amelyik még nincs natív (pl. DragQuestion), az a set-en belül is a
  fallback iframe-ben fut (alapok 1.) — a `H5PChildHost` ugyanazt a ref-API-t adja az iframe xAPI-jából.
- **Méret: L** (navigáció, gyermek-szerződés, fallback-integráció, eredményoldal, szerkesztő listakezelés).
- **Prioritás: P1** — ez a legtöbbet használt H5P típus, és itt dől el a gyermek-szerződés, amire
  minden későbbi konténer épül.

---

## 10. Nyitott kérdések / edge case-ek

- Fallback-iframe gyermek a natív set-ben: a gomb-override nem érvényesíthető (a H5P saját gombjai
  látszanak) — elfogadható átmenetileg.
- `poolSize` + Újra: új véletlen kiválasztás (H5P így teszi) vagy ugyanaz? Követjük a H5P-t (új).
- Állapotmentés: aktuális dia indexe + minden gyermek `getCurrentState()`-je + pool-kiválasztás.
- Esszé gyermeknél a mobil virtuális billentyűzet eltakarja az akció-sávot — a sáv `visualViewport`
  alapján a billentyűzet fölé ugrik.
- Nagyon hosszú set (30+): pontsor helyett automatikusan `textual` progress mobilon.
