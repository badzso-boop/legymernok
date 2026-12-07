# 66 — Questionnaire (`H5P.Questionnaire` 1.3)

> Repo: `h5p/h5p-questionnaire` · Hivatkozás: `00-alapok.md` · Méret: **M** · Prioritás: **P2**
> Forrás: `docs/reference/h5p/content-types/h5p-questionnaire/semantics.json`
> Al-library-k: `H5P.OpenEndedQuestion` 1.0, `H5P.SimpleMultiChoice` 1.1

## 1. Összefoglaló

Pontozás nélküli **kérdőív**: nyitott kérdések és egyszerű (radio/checkbox) választások, lépésenként,
kötelező mezőkkel, a végén beküldés + köszönő képernyő. Nem tudásmérés, hanem véleménygyűjtés.

**LégyMérnök példa:** csillagrendszer végén „Küldetés-visszajelzés” (Mennyire volt nehéz? Mi volt
érthetetlen? Javasolnál-e új missziót?); kurzus eleji „előzetes tudás” felmérés; labor-előkészítő
önbevallás („Használtál már oszcilloszkópot?”).

## 2. Adatmodell (kulcsmezők)

| Mező | Jelentés |
|---|---|
| `questionnaireElements[].libraryGroup.library` | `OpenEndedQuestion` (question, placeholder, sorok) vagy `SimpleMultiChoice` (question, radio/checkbox, alternatives) |
| `questionnaireElements[].libraryGroup.requiredField` | kötelező-e |
| `successScreenOptions.enableSuccessScreen` / `successScreenImage` / `successMessage` | záróképernyő |
| `uiElements.buttonLabels.*`, `requiredMessage`, `requiredText`, `submitScreenTitle/Subtitle` | felület-szövegek → i18n kulcsainkra cserélve (00-alapok §8) |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ← Küldetés-visszajelzés      │
│ ●●●○○  3 / 5                 │ ← StepNavigator
├──────────────────────────────┤
│ Mennyire volt nehéz a        │
│ „Szűrőtervezés” misszió? *   │
│ ┌──────────────────────────┐ │
│ │ ○ Túl könnyű             │ │ ← ChoiceTile (radio)
│ │ ● Épp jó                 │ │
│ │ ○ Nehéz                  │ │
│ │ ○ Túl nehéz              │ │
│ └──────────────────────────┘ │
├──────────────────────────────┤
│ [ ← Vissza ]     [ Tovább → ]│
└──────────────────────────────┘
        … utolsó lépés után:
┌──────────────────────────────┐
│ Átnézés: 5/5 megválaszolva   │
│ [ Beküldés ]                 │
└──────────────────────────────┘
```

- Egy kérdés / képernyő; swipe nincs (véletlen lapozás ellen), csak gombok.
- Kötelező kérdés üresen → `FeedbackBanner` warning („Ez a kérdés kötelező”), a Tovább letiltva marad.
- Nyitott kérdés: autosize textarea, karakter-számláló ha a placeholder hosszú választ sugall.

## 4. Lejátszó — desktop

```
┌──────────────────────────────┬──────────────────────┐
│ 3. Mennyire volt nehéz…? *   │ Kérdések             │
│ ○ Túl könnyű  ● Épp jó       │ ✓ 1. Összbenyomás    │
│ ○ Nehéz       ○ Túl nehéz    │ ✓ 2. Érthetőség      │
│                              │ ● 3. Nehézség        │
│ [← Vissza]        [Tovább →] │ ○ 4. Javaslat        │
└──────────────────────────────┴──────────────────────┘
```
Oldalpanel kérdéslistával (ugrás bármelyikre); max 760 px tartalom + 260 px panel.

## 5. Típus-specifikus animációk

- Lépésváltás vízszintes slide (`ease.inOut`, `duration.slow`), irány a navigáció szerint.
- **Nincs helyes/hibás koreográfia** (ez nem teszt): kiválasztás csak az alap „selected” állapot.
- Beküldés → rövid „transmission” animáció (Space témán: jel-hullámok egy antennából), majd
  `successMessage` + kép; `ScoreBurst` pontszám nélkül, csak `+XP` (ha a misszió ad).

## 6. Pontozás

Nincs pontozás (az eredeti is `score`-mentes; xAPI `answered`/`completed` kérdésenként, `response`
mezővel). Eredmény: `{ score: 0, maxScore: 0, completed: true, answers: [{ index, value }] }`.
A backend külön tárolja tanári összesítéshez: választós kérdésekre eloszlás-diagram, nyitottakra lista.
Anonimitás: a misszió-szintű `legymernok.anonymous` kapcsolóval (nem `content.json` mező).

## 7. Szerkesztő

- Okos szerkesztő: kérdés-kártyák listája, kártyánként típusváltó („Szöveges válasz” / „Egy választás” /
  „Több választás”), „Kötelező” kapcsoló, fel/le gombok; az alternatívák soronként, Enterrel új sor.
- Gyors-sablonok: „Misszió-visszajelzés (5 kérdés)”, „Előzetes tudás felmérés”, „Likert 1–5 skála”
  (SimpleMultiChoice radio 5 alternatívával).
- Záróképernyő szekció összecsukva. Egyedi widget nem kell.

## 8. Akadálymentesség

- Radio/checkbox csoport `fieldset` + `legend`; kötelező jelölés szövegesen is („kötelező”), nem csak `*`.
- Hibaüzenet `aria-live="assertive"`, fókusz az első kitöltetlen kötelező kérdésre.

## 9. Megvalósítás

`QuestionnairePlayer.tsx`, `OpenEndedQuestion`, `SimpleMultiChoice` (a `ChoiceTile`-ra építve),
`StepNavigator`. Backend: válaszok tárolása az attempts végponton + tanári összesítő nézet (külön feladat).
**M**, **P2** — a kurzus-minőség javításához közvetlenül hasznos, kis kockázatú.

## 10. Nyitott kérdések

- Ismételt kitöltés: felülírja vagy új verzió? (javaslat: utolsó számít, előzmény megmarad).
- Tanári összesítő nézet helye (`StarSystem` statisztika oldal?) — külön terv.
