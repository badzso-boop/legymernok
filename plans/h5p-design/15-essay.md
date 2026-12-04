# 15 — Essay (`H5P.Essay 1.6`) — kulcsszó-alapú pontozás

> Forrás: `docs/reference/h5p/content-types/h5p-essay/semantics.json`, `README.md` · Közös szabályok: `00-alapok.md`
> Lejátszó: `players/EssayPlayer.tsx` · Szerkesztő: `editors/EssayEditor.tsx`

---

## 1. Összefoglaló

Szabad szöveges válasz (rövid indoklástól esszéig), automatikus visszajelzéssel: a szerző kulcsszavakat
(+ variációkat, wildcardot, regexet) ad meg pontértékkel; a lejátszó megkeresi őket a szövegben, pontoz,
és kulcsszavanként „benne van / hiányzik” visszajelzést ad. Ellenőrzés után **mintamegoldás** is látható.
A README maga is figyelmeztet: ez nem valódi esszé-értékelés — a felületnek ezt őszintén kell kezelnie.

**Pedagógiai cél:** saját szavas megfogalmazás, fogalomhasználat gyakorlása; a kulcsszó-visszajelzés
„ellenőrzőlistaként” működik, a mintamegoldás az összevetéshez.

**LégyMérnök példa (Rakétatechnika rendszer):**
> *„Magyarázd el 3–6 mondatban, miért többlépcsős egy orbitális hordozórakéta!”*
> Kulcsszavak: `tömegarány` (alt.: `tömeg arány`, `/tömeg.?arány/`) 2 p · `Ciolkovszkij*` 2 p ·
> `leválaszt*` (alt.: `ledob*`) 1 p · `delta-v` (alt.: `sebességváltozás`) 2 p · `üres tömeg` 1 p.
> `feedbackMissed` a `Ciolkovszkij`-nál: „Hivatkozz a rakétaegyenletre — abból látszik, miért nő
> exponenciálisan a szükséges üzemanyag.”

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `taskDescription` | html | feladat |
| `media.type` | library (`Image`/`Video`/`Audio`) | opcionális |
| `placeholderText` | text | szövegmező helyőrző |
| `solution.introduction` / `solution.sample` | html | mintamegoldás (+ bevezető), ellenőrzés után |
| `keywords[]` | list, min 1 | `keyword` (`*` wildcard, `/regex/`), `alternatives[]` |
| `keywords[].options.points` | number (1) | pont / előfordulás |
| `keywords[].options.occurrences` | number (1) | max. ennyi előfordulásért jár pont |
| `keywords[].options.caseSensitive` | bool (**true**) | |
| `keywords[].options.forgiveMistakes` | bool | 3–9 karakter: 1 hiba, > 9: 2 hiba |
| `keywords[].options.feedbackIncluded` / `feedbackMissed` | text ≤ 1000 | |
| `keywords[].options.feedbackIncludedWord` | `keyword`\|`alternative`\|`answer`\|`none` | mi álljon a feedback előtt |
| `keywords[].options.feedbackMissedWord` | `keyword`\|`none` | |
| `behaviour.minimumLength` / `maximumLength` | number | karakterkorlát |
| `behaviour.inputFieldSize` | `1`\|`3`\|`10` sor | |
| `behaviour.enableRetry` | bool | |
| `behaviour.ignoreScoring` | bool | csak visszajelzés, pont nélkül |
| `behaviour.pointsHost` | number (1) | `ignoreScoring` mellett ennyit kap a beküldésért |
| `behaviour.percentagePassing` / `percentageMastering` | 0–100 | sikeresség / „mester” küszöb |
| `behaviour.overrideCaseSensitive` / `overrideForgiveMistakes` | `on`\|`off` | globális felülírás |
| `behaviour.linebreakReplacement` | `" "` \| `"\n"` | sortörés-kezelés kereséskor |
| `overallFeedback[]`, gomb- és aria-szövegek | | i18n |

---

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  TÖBBLÉPCSŐS RAKÉTA            │
├──────────────────────────────────┤
│ Magyarázd el 3–6 mondatban, miért│  taskDescription (RichText)
│ többlépcsős egy orbitális hordo- │
│ zórakéta!                        │
│ ┌──────────────────────────────┐ │
│ │ A rakéta minden fokozata     │ │  textarea, inputFieldSize sor
│ │ leválik, miután kiégett, így │ │  (10 → min-height 10 sor, auto-grow)
│ │ az üres tömeg nem utazik     │ │
│ │ tovább…|                     │ │
│ └──────────────────────────────┘ │
│ 214 / min. 300 karakter ▓▓▓▓▓░░  │  hossz-csík: warning a minimum
│                    ✓ mentve 12:04│  alatt, success felett; maximum-
├──────────────────────────────────┤  nál error + „@chars maradt”
│ [         BEKÜLDÉS         ]     │  disabled, amíg < minimumLength
└──────────────────────────────────┘
```

Ellenőrzés után (a szövegmező csak olvasható, a talált kulcsszavak kiemelve):

```
│ ┌──────────────────────────────┐ │
│ │ A rakéta minden fokozata     │ │  talált kulcsszavak: success
│ │ ⟦leválik⟧, miután kiégett, így│ │  aláhúzás + halvány háttér
│ │ az ⟦üres tömeg⟧ nem utazik … │ │
│ └──────────────────────────────┘ │
│ ╭─ Visszajelzés ──── 5 / 8 p ──╮ │  FeedbackBanner kibővítve
│ │ ✓ leválaszt* — Jó, a fokoza- │ │  kulcsszó-lista:
│ │   tok leválasztása a lényeg. │ │  ✓ talált (feedbackIncluded)
│ │ ✓ üres tömeg                 │ │  ✕ hiányzó (feedbackMissed)
│ │ ✕ Ciolkovszkij — Hivatkozz a │ │
│ │   rakétaegyenletre …         │ │
│ ╰──────────────────────────────╯ │
│ ▸ Mintamegoldás                  │  összecsukható, solution.*
│ [ ÚJRA ]                          │
```

**Interakciók**
- Írás közben **nincs** élő kulcsszó-kiemelés (csalás-gyanús és zavaró lenne); csak beküldés után.
- Automatikus piszkozatmentés (debounce 1 s, `getCurrentState`) — „✓ mentve” jelzés; visszatéréskor
  a szöveg visszaáll.
- `maximumLength` elérésekor a beírás megáll (`maxLength` attribútum), a csík error-ra vált.
- Mobilon a billentyűzet nyitásakor a feladatleírás összecsukódik egy sorra („Feladat ▾”), az
  akció-sáv a `visualViewport` alapján a billentyűzet fölött marad.
- Újra: a szöveg megmarad és újra szerkeszthető (H5P-viselkedés), nem törlődik.

---

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────────┐
│ ←  TÖBBLÉPCSŐS RAKÉTA                                              │
├───────────────────────────────────────────────────────────────────┤
│  Magyarázd el 3–6 mondatban, …                     (max 760 px)    │
│  ┌──────────────────────────────────────────────────────────────┐ │
│  │ szövegmező                                                    │ │
│  └──────────────────────────────────────────────────────────────┘ │
│  214 / min. 300 ▓▓▓▓░░                          ✓ mentve 12:04    │
│                                                    [ Beküldés ]   │
└───────────────────────────────────────────────────────────────────┘
```

- Ellenőrzés után ≥ 1100 px-en kétoszlopos: bal a kiemelt saját szöveg, jobb a kulcsszó-visszajelzés
  és alatta a mintamegoldás — egymás mellett összevethetők. Kulcsszó-sorra hover → a szövegben a
  hozzá tartozó találatok felvillannak.
- `Ctrl/Cmd+Enter` = Beküldés.

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Hossz-csík | szélesség `base` tween; a minimum átlépésekor egyszeri success pulzus |
| Beküldés | a szövegmező kerete „szkennelés”: felülről lefelé futó accent fénycsík (`celebrate`, 700 ms), majd a talált kulcsszavak stagger 60 ms-mal kiemelődnek (háttér 0 → 12% success) |
| Kulcsszó-lista | sorok stagger fade-up; ✓/✕ ikon pop alapok 4.2 szerint; hibás soroknál **nincs** rázás (nem a kadét „hibája”, hogy kimaradt) |
| Mintamegoldás nyitás | height-auto lenyílás (`slow`) |
| `ignoreScoring` | nincs pontszám-számláló és `ScoreBurst`, csak „Beküldve ✓” pecsét + kulcsszó-visszajelzés |

---

## 6. Pontozás (hivatalos Essay-logika)

1. Előfeldolgozás: sortörés → `linebreakReplacement`; kis/nagybetű a `caseSensitive` (vagy globális
   `overrideCaseSensitive`) szerint.
2. Kulcsszavanként a `keyword` + `alternatives` mindegyikét keresi: sima szó, `*` wildcard (≥ 1 karakter),
   vagy `/regex/`; `forgiveMistakes` (vagy `overrideForgiveMistakes`) esetén fuzzy egyezés
   (Levenshtein: 3–9 karakter ≤ 1, > 9 karakter ≤ 2 eltérés; rövidebbnél pontos).
3. Kulcsszó-pont = `points × min(találatok száma, occurrences)`.
4. Nyers pont = Σ kulcsszó-pont; `maxRaw = Σ points × occurrences`.
5. `percentageMastering` (ha megadva): a pont felső korlátja `maxRaw × mastering/100` — a kadétnak nem
   kell minden kulcsszót megtalálnia a 100%-hoz; `maxScore` = ez a korlát (kerekítve).
6. `success = score / maxScore × 100 ≥ percentagePassing` (ha nincs megadva: bármely beküldés sikeres).
7. `ignoreScoring`: a kadét nem lát pontot; a host felé `score = maxScore = pointsHost` beküldéskor.
8. `minimumLength` alatt nem küldhető be (`notEnoughChars` üzenet).

`answers`: a beküldött teljes szöveg (xAPI `long-fill-in`). A backend tárolja → **oktatói kézi
felülbírálás** lehetősége (ld. 10.).

---

## 7. Szerkesztő

**Okos szerkesztő — „kulcsszó-chipek + élő tesztmező”:**

```
Desktop (bal: űrlap · jobb: „Próbáld ki” panel)
┌──────────────────────────────────────┬────────────────────────────────┐
│ Feladat  [Magyarázd el …           ] │ PRÓBASZÖVEG                    │
│ Kulcsszavak                          │ [A fokozatok leválnak, így az  │
│ ┌──────────────────────────────────┐ │  üres tömeg nem …           ]  │
│ │ [tömegarány +2] [Ciolkovszkij* +2]│ │                                │
│ │ [leválaszt* +1] [delta-v +2]     │ │ Eredmény: 3 / 8 p   38%        │
│ │ [üres tömeg +1]  [+ kulcsszó]    │ │ ✓ leválaszt*  (leválnak)       │
│ └──────────────────────────────────┘ │ ✓ üres tömeg                   │
│ ▾ Ciolkovszkij*  (kijelölt chip)     │ ✕ tömegarány                   │
│   Variációk: [rakétaegyenlet] [+]    │ ✕ Ciolkovszkij*                │
│   Pont: [2]  Max. előfordulás: [1]   │ ✕ delta-v                      │
│   ☐ Kis/nagybetű számít  ☑ Elírás OK │                                │
│   Ha benne van: [………]                │ Max. elérhető: 8 p             │
│   Ha hiányzik:  [Hivatkozz a …]      │ Mester-küszöb (80%): 6.4 → 6 p │
│ Mintamegoldás [………]                  │                                │
│ ▸ További beállítások                │                                │
└──────────────────────────────────────┴────────────────────────────────┘
```

- **Chip-bevitel:** vesszővel/Enterrel több kulcsszó egyszerre; chipen a pont látszik; tap → részletek
  lenyílnak. A `*` és `/regex/` szintaxist egy kis „?” súgó magyarázza, a regex-et validáljuk
  (hibás regex → piros chip).
- **„Próbáld ki” panel** (mobilon külön fül): a szerző beír egy példaválaszt, és élőben látja a
  pontozást — ez a H5P Essay legnagyobb hiányossága (ott csak mentés + lejátszás után derül ki).
  Opcionálisan „Mintamegoldás tesztelése” gomb: a `solution.sample` szövegét futtatja → ha az nem ér
  ~100%-ot, figyelmeztet.
- **Alapértelmezés eltérés a H5P-tól az új tartalomnál:** `caseSensitive = false`,
  `forgiveMistakes = true` (magyar ragozás miatt a wildcard-ot is ajánljuk: „leválaszt*”). Importált
  tartalomnál a meglévő értékek maradnak.
- **Elöl:** `taskDescription`, `media`, `keywords` (chip + pont + variációk + két feedback), `solution.sample`,
  `behaviour.minimumLength`/`maximumLength` („Hossz: min–max karakter” dupla csúszka).
- **„További beállítások”:** `placeholderText`, `solution.introduction`, `inputFieldSize`, `enableRetry`,
  `ignoreScoring` + `pointsHost`, `percentagePassing`, `percentageMastering`, `overrideCaseSensitive`,
  `overrideForgiveMistakes`, `linebreakReplacement`, kulcsszavanként `occurrences`,
  `feedbackIncludedWord`/`feedbackMissedWord`, `overallFeedback`.

---

## 8. Akadálymentesség

- Textarea `aria-describedby` → feladatleírás + hossz-számláló; a számláló csak küszöbátlépéskor
  szól (`aria-live="polite"`), nem minden billentyűnél.
- A szövegbeli kiemelés `<mark>` elem + az ikon nélküli színt a kulcsszó-lista egészíti ki (szövegesen).
- „Mentve” állapot `role="status"`.

---

## 9. Megvalósítás

- Komponensek: `EssayPlayer`, `LengthMeter`, `HighlightedText` (találat-tartományokból), `KeywordFeedbackList`,
  `EssayEditor`, `KeywordChipInput`, `EssayTryPanel`.
- Pure modul: `essayScoring.ts` (wildcard → regex fordítás, fuzzy egyezés, mastering) — erős unit-teszt
  készlet a hivatalos példákra; a szerkesztő „Próbáld ki” panelje és a lejátszó ugyanazt hívja.
- Fuzzy: saját kis Levenshtein (nincs új függőség).
- **Méret: L** (pontozó motor + szerkesztő tesztpanel).
- **Prioritás: P2** — mérnöki indoklásokhoz értékes, de a kulcsszavas pontozás magyar nyelven
  (ragozás!) korlátozott; a Question Set-ben P1 típusok után.

---

## 10. Nyitott kérdések / edge case-ek

- **Magyar ragozás:** „tömegarány” vs. „tömegaránya”, „tömegarányt” — wildcard-javaslat a szerkesztőben
  automatikusan (`tömegarány*`)? Javaslat: „Ragozott alakok is” kapcsoló kulcsszavanként, ami `*`-ot fűz.
- **Kézi oktatói felülbírálás** (Moodle-szerű): a backend tárolja a szöveget — később egy
  „Esszék értékelése” nézetben az oktató módosíthatja a pontot. Ez nem része a H5P-nek; külön döntés.
- **AI-alapú értékelés** (4. fázis): a kulcsszó-pontozás mellett opcionális AI-visszajelzés az
  `ai-service`-ből — csak kiegészítésként, a hivatalos pont változatlan marad (kompatibilitás).
- Bemásolás (paste) tiltása? Nem tiltjuk (akadálymentesség), legfeljebb naplózzuk.
- Átfedő találatok (két kulcsszó ugyanarra a szóra illeszkedik): mindkettő pontot kap (H5P-viselkedés),
  kiemelésben a hosszabb nyer.
