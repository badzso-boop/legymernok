# 62 — Documentation Tool (`H5P.DocumentationTool` 1.8)

> Repo: `h5p/h5p-documentation-tool` + al-library-k `h5p/h5p-standard-page`, `h5p/h5p-goals-page`,
> `h5p/h5p-goals-assessment-page`, `h5p/h5p-document-export-page` (mind `docs/reference/h5p/content-types/` alatt) ·
> Hivatkozás: `00-alapok.md` · Méret: **L** · Prioritás: **P2**

## 1. Összefoglaló

Többoldalas, vezetett **dokumentum-űrlap**: a kadét oldalanként szöveges mezőket tölt ki, célokat
tűz ki és értékel, a végén az egészet egy dokumentumba exportálja (eredetileg `.docx`). Nincs „helyes
válasz” — ez **struktúrált reflexió / jegyzőkönyv-sablon**.

LégyMérnök példák: **laborjegyzőkönyv** (Cél → Eszközök → Mérési elrendezés → Mérési adatok →
Kiértékelés → Hibaforrások), **projektdokumentáció** egy CubeSat-misszióhoz (követelmények → koncepció →
kockázatok), hibajegy-elemzés (5 Why). Mérnökhallgatóknak a dokumentálás tanítása kifejezetten hasznos.

## 2. Adatmodell (`semantics.json`)

| Mező | Jelentés |
|---|---|
| `taskDescription` | a teljes eszköz címe |
| `pagesList[].page` | oldal, a következők egyike: |
| ↳ `H5P.StandardPage` 1.5 | `elementList[]`: `H5P.Text`, `H5P.TextInputField` (feladatleírás + kitöltendő mező, „kötelező” jelző), `H5P.Image`, `H5P.Accordion`; `helpText` |
| ↳ `H5P.GoalsPage` 1.5 | `description`, a kadét saját célokat vesz fel (`defineGoalText`, `specifyGoalText` …) |
| ↳ `H5P.GoalsAssessmentPage` 1.4 | a korábbi célok értékelése 3 fokon (`lowRating` / `midRating` / `highRating`) |
| ↳ `H5P.DocumentExportPage` 1.5 | összesítés + `createDocumentLabel` / `exportTextLabel` / `submitTextLabel`; `requiresInputErrorMessage` hiányzó kötelező mezőknél |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ←  Laborjegyzőkönyv    2/6   │
│ ●──●──○──○──○──○             │  ← StepNavigator, oldalnevek: tap → lap-lista sheet
├──────────────────────────────┤
│ Mérési elrendezés         ⓘ  │  ← ⓘ = helpText (TipButton)
│ Írd le a kapcsolást!  *      │
│ ┌──────────────────────────┐ │
│ │ A tápot 12 V-ra …        │ │  ← auto-növő textarea
│ └──────────────────────────┘ │
│ [ábra: kapcsolási rajz]      │
│ Használt műszerek  *         │
│ ┌──────────────────────────┐ │
│ └──────────────────────────┘ │
│            ✓ mentve 14:32    │
├──────────────────────────────┤
│  ◀ Vissza          Tovább ▶  │
└──────────────────────────────┘

Célok oldal:                    Értékelés oldal:
┌────────────────────────┐      ┌────────────────────────┐
│ + Új cél               │      │ Ohm-törvény igazolása  │
│ ▸ Ohm-törvény igazol.  │      │ [Kicsit][Valamit][Sokat]│ ← szegmentált gomb
│ ▸ Hibaszámítás      ✕  │      │ Hibaszámítás           │
└────────────────────────┘      │ [Kicsit][Valamit][Sokat]│
                                └────────────────────────┘
```

Export oldal: oldalankénti összesítő kártyák (hiányzó kötelező mező piros jelzéssel + „Ugrás”),
alul `Dokumentum létrehozása` → előnézet → `Letöltés (.docx / .pdf)` és `Beküldés`.

## 4. Lejátszó — desktop

Kétoszlopos: bal oldalon fix **tartalomjegyzék** (oldalak, kitöltöttség-pöttyel: ○ üres / ◐ részben /
● kész), jobbra az oldal (max 760 px). Az export oldalon a dokumentum-előnézet A4-arányú lapként.

## 5. Állapotok, animációk

- Oldalváltás: `StepNavigator` alap slide.
- Kötelező mező hiánya „Tovább”-nál: **nem blokkol** (hivatalos viselkedés: csak exportkor szól), de a
  mező mellett `--color-warning` „!” jelenik meg; az export oldalon a hiányzó tételek stagger-rel beúsznak.
- Cél hozzáadása/törlése: lista-elem `layout` animáció (`spring.soft`).
- Sikeres beküldés: rövidített `ScoreBurst` pontszám nélkül („Jegyzőkönyv beküldve” + `+XP`).

## 6. Pontozás

Nincs pontozás (a hivatalos típus sem pontoz). `completed` = beküldve; `answers` = az összes mező
tartalma (xAPI `response`), így az oktató a beküldést megtekintheti. Opcionálisan (saját `legymernok`
kulcs) az oktató kézzel pontozhat — ugyanaz a folyamat, mint az Essay kézi értékelésénél.

## 7. Szerkesztő

- **Okos szerkesztő:** bal oldalon oldallista (fel/le, típus-ikon), „+ Oldal” menü a 4 oldaltípussal;
  StandardPage-en belül elem-lista (Szöveg / Kitöltendő mező / Kép / Accordion), mezőnként „Kötelező” kapcsoló.
- **Gyors-sablonok:** „Laborjegyzőkönyv (6 oldal)”, „Projekt-terv (célokkal)”, „Hibaelemzés (5 Why)”.
- Szabály: legfeljebb 1 GoalsPage + 1 GoalsAssessmentPage, az értékelés a célok után, az Export mindig
  utolsó — a szerkesztő ezt kikényszeríti (a hivatalos editor nem).
- Generikus `SemanticsForm` az al-library-k mezőihez elég; egyedi widget csak az oldallista.

## 8. Akadálymentesség

- Minden mező `<label>`-lel, kötelező: `aria-required`; a mentés-állapot `aria-live`.
- Értékelő szegmentált gomb: `role="radiogroup"`.

## 9. Megvalósítás

- `players/DocumentationToolPlayer.tsx` + 4 al-komponens (`StandardPage`, `GoalsPage`,
  `GoalsAssessmentPage`, `DocumentExportPage`); a `TextInputField` auto-növő textarea-ja közös
  komponens lehet az Essay lejátszóéval.
- **Mentés:** a félkész állapot backend-oldalon (`attempt` piszkozat, debounce 1 s), hogy eszközt váltva
  folytatható legyen — a hivatalos típus csak a böngészőben tartja.
- **Export:** `.docx` kliens-oldalon `docx` npm csomaggal (új függőség), `.pdf` a böngésző nyomtatási
  nézetével (`@media print` stílus) — nehéz PDF-könyvtár nem kell.
- Méret **L** (4 oldaltípus + export + piszkozat-mentés). Prioritás **P2**.

## 10. Nyitott kérdések

- Mérési adatokhoz táblázat-mező kellene (a `TextInputField` csak szöveg) — saját bővítés a H5P-n kívül
  esne; addig a táblázatot csatolmányként/szövegként kérjük.
- Beküldés után szerkeszthető-e még? Javaslat: oktatói „visszaküldés javításra” állapottal.
