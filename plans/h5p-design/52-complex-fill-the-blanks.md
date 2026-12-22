# 52 — Complex Fill the Blanks (`H5P.AdvancedBlanks` 1.1)

> Repo: `sr258/h5p-advanced-blanks` · Forrás: `docs/reference/h5p/content-types/h5p-advanced-blanks/semantics.json`, `README.md`
> Hivatkozás: `00-alapok.md`, `20-fill-in-the-blanks.md` · Méret: **M** · Prioritás: **P1**
>
> **Megjegyzés:** a típus a h5p.org „Examples and Downloads” listáján szerepel („Complex fill the blanks”),
> de a **Hub API (api.h5p.org content-type cache) nem kínálja** — Moodle-ben csak kézi library-feltöltéssel
> érhető el. Exportnál ezért a library-t mindig csatolni kell a `.h5p`-hez.

---

## 1. Összefoglaló

A sima Fill in the Blanks (`20`) bővítése: **résenként előre megadott tipikus hibás válaszok egyedi
visszajelzéssel**, a szövegben kiemelhető „jelzőszavak”, újrahasznosítható visszajelzés-snippetek,
elgépelés-tűrés (accept / warn / mistake), és **legördülős (selection) mód**. Mérnöki feladatoknál ez a
legjobb eszköz a tévképzetek célzott javítására.

**LégyMérnök példa (Elektronika):** *„Két 10 kΩ-os ellenállás !!párhuzamosan!! kötve ______ eredő
ellenállást ad.”* Helyes: `5 kΩ/5kΩ/5000 Ω`. Tipikus hibás: `20 kΩ` → „Ez a soros eredő. Párhuzamos
kötésnél a reciprokok összeadódnak.” + a „párhuzamosan” szó kiemelése (`highlight = -1`).

## 2. Adatmodell (kulcsmezők)

| Mező | Megjegyzés |
|---|---|
| `media.type` | opcionális kép/videó a szöveg felett |
| `content.task` | html, feladatleírás |
| `content.blanksText` | html; rés = **≥ 3 aláhúzásjel** (`___`); kiemelés: `!!szöveg!!` |
| `content.blanksList[].blankGroup.correctAnswerText` | helyes válasz(ok), alternatívák `/`-rel |
| `…blankGroup.hint` | opcionális tipp → `TipButton` |
| `…blankGroup.incorrectAnswersList[]` | `incorrectAnswerText`, `incorrectAnswerFeedback` (html, `@snippet` hivatkozással), `showHighlight`, `highlight` (−3…−1, +1…+3: hányadik kiemelés a réshez képest) |
| `snippets.list[]` | `snippetName` (alfanumerikus) + `snippetText` (html) |
| `behaviour.mode` | `typing` \| `selection` |
| `behaviour.selectAlternatives` | `alternatives` (csak a rés saját hibás válaszai) \| `all` (más rések válaszai is), `selectAlternativeRestriction` (5) |
| `behaviour.spellingErrorBehaviour` | `accept` \| `warn` \| `mistake`; `caseSensitive` |
| `behaviour.autoCheck` | résenkénti azonnali ellenőrzés (a szerző ezt ajánlja) |
| `enableSolutionsButton`, `showSolutionsRequiresInput`, `enableRetry`, `confirm*Dialog`, `overallFeedback` | szokásos |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ Töltsd ki a hiányzó értékeket│
│ Két 10 kΩ-os ellenállás      │
│ ░párhuzamosan░ kötve         │ ← kiemelés (warning háttér), csak hibás válasz után
│ ┌──────────┐ eredő           │
│ │ 20 kΩ  ✕ │ ellenállást ad. │ ← inline input, error keret
│ └──────────┘                 │
│ ┌──────────────────────────┐ │
│ │ ✕ Ez a soros eredő.      │ │ FeedbackBubble a rés alatt
│ │ Párhuzamosnál 1/R = Σ1/Ri│ │ (nem a lap alján!)
│ └──────────────────────────┘ │
├──────────────────────────────┤
│ 3/5 rés kész      [ 💡 Tipp ]│ ← autoCheck: nincs Ellenőrzés gomb
└──────────────────────────────┘
```
- Typing mód: inline `input` a szövegfolyamban, `inputMode` heurisztika (ha minden helyes válasz számmal
  kezdődik → `decimal`). Selection mód: inline chip → tap → **bottom sheet** a lehetőségekkel (nem natív
  `<select>`, mert mobilon az a szöveget eltakarja).
- autoCheck: blur / Enter után ellenőriz; a fókusz automatikusan a következő résre ugrik helyes válasznál.
- Elgépelés `warn` módban: sárga keret + „Elgépelted? Ellenőrizd a betűket” — a kadét javíthat, nem büntet.

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────┬───────────────────┐
│ Két 10 kΩ-os ellenállás ░párhuzamosan░    │ Visszajelzés      │
│ kötve [ 20 kΩ ✕ ] eredő ellenállást ad.   │ ✕ Rés 1: Ez a     │
│ A soros eredő [ 20 kΩ ✓ ].                │ soros eredő…      │
│                                           │ ✓ Rés 2           │
└──────────────────────────────────────────┴───────────────────┘
```
- ≥ 1100 px-en a résenkénti visszajelzések jobb oldali sávban (rés-hover összeköti a kettőt vonallal);
  alatta a buborék a résnél, mint mobilon. Tab / Shift+Tab a rések között.

## 5. Típus-specifikus animációk

- **Kiemelés-felvillanás:** hibás válasznál a hivatkozott `!!jelzőszó!!` háttere warning színre fade-el
  (`base`), majd egyszer pulzál — a szem a rés felől a jelzőszóra vezetődik (opcionális SVG ív, Space témán).
- Feedback-buborék a rés alól nyílik (`spring.soft`, height auto); helyes válasznál összecsukódik.
- Elgépelés-jelzés: a hibás betűk aláhúzása (diff-nézet a megoldásnál: `5 kΩ` vs `5 kΩm` — a hiányzó/
  felesleges karakter kiemelve).

## 6. Pontozás

- Résenként 1 pont, max = rések száma. Helyes = a `/`-rel elválasztott alternatívák bármelyike
  (`caseSensitive` szerint, whitespace-normalizálva).
- Elgépelés (kis Levenshtein-távolság egy helyes alternatívától): `accept` → helyes; `warn` → nem pontoz,
  figyelmeztet, javítható; `mistake` → hibás.
- Előre definiált hibás válasz → hibás + annak egyedi feedbackje; egyéb hibás → általános „Helytelen”.
- `success`: `score === maxScore` (nincs `passPercentage` mező).

## 7. Szerkesztő

- **Okos szerkesztő:** a `20-fill-in-the-blanks.md` szöveg-alapú szerkesztőjére épül, de a rés nem
  `*válasz*` szintaxis, hanem `___`: a szerző kijelöl egy szót → „Réssé alakít” → a szó a
  `correctAnswerText`-be kerül, a szövegben `___` marad. Kijelölés → „Jelzőszó” → `!!…!!`.
- Résenként **kártya** a szöveg alatt (vagy desktopon jobb panelen, a résre kattintva odaugrik): helyes
  alternatívák chip-input (Enter → új alternatíva, a háttérben `/`-rel fűzve), tipp, **„Tipikus hibák”**
  lista: hibás válasz + feedback (RichText, `@` gépelésre snippet-autocomplete) + kiemelés-választó, ami a
  szöveg tényleges jelzőszavait listázza (−1 = „párhuzamosan”), nem számot kér.
- Snippet-kezelő külön fül; átnevezéskor a hivatkozások frissülnek.
- Validáció: rések száma (`___` darab) = `blanksList` hossza — eltérésnél figyelmeztetés + „Szinkronizál”.
- Gyors-sablon: „Mértékegység-átváltás 5 réssel”; AI-javaslat a tipikus hibás válaszokra (4. fázis).

## 8. Akadálymentesség

- Minden rés `aria-label="N. rés"` + `aria-describedby` a feedback-buborékra; `aria-live="polite"`.
- A kiemelés nem csak szín: `<mark>` + aláhúzás.

## 9. Megvalósítás

- `players/AdvancedBlanksPlayer.tsx`, `shared/BlankInput.tsx` (közös a `20`-szal), `shared/levenshtein.ts`,
  `editors/AdvancedBlanksEditor.tsx`, `editors/widgets/HighlightPicker.tsx`. Méret **M**. **P1** — a
  numerikus/mértékegységes mérnöki válaszokra és tévképzet-javításra ez a legjobb típus.

## 10. Nyitott kérdések / edge case-ek

- Számértékek tűrése (5 vs 5,0 vs 5.00) a hivatalos típusban nincs — saját kiegészítést NE tegyünk a
  `content.json`-ba; legfeljebb a szerkesztő generáljon alternatívákat (`5/5,0/5.0`).
- A pontos elgépelés-küszöb (Levenshtein-arány) a hivatalos kódból átveendő az azonos eredményhez.
- Library maintenance gyenge (utolsó kiadás régi) — fallback iframe-hez a csomagolt verziót rögzíteni.
