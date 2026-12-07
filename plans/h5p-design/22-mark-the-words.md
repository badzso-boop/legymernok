# Mark the Words (`H5P.MarkTheWords` 1.11) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-mark-the-words/semantics.json`,
> `docs/reference/h5p/h5p-org/…tutorials-for-authors_mark-the-words.md`.
> Közös kód a 20/21-gyel: `clozeParser` (`mode:'mark'`), `ClozeEditor`.

## 1. Összefoglaló

Folyó szöveg, amelyben a kadét **megjelöli** a feladatleírásnak megfelelő szavakat (pl. „jelöld az
összes igét”). Kategorizálást, szövegértést, hibakeresést mér; a rossz jelölés pontlevonással jár,
így a találgatás nem éri meg.

**LégyMérnök példa** — „Elektronika alapjai”:
> *Jelöld meg a szövegben az összes passzív alkatrészt!*
> A tápegységben egy *ellenállás* korlátozza az áramot, a *kondenzátor* simítja a feszültséget,
> a tranzisztor kapcsol, a dióda egyenirányít, a *tekercs* pedig a zavarokat szűri.

Változat: „Hibavadászat” — egy hibás műszaki leírásban a téves szavak megjelölése.

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `media.type` (+ `disableImageZooming`) | library | opcionális |
| `taskDescription` | html | **ez a feladat lényege** — a szerkesztő kötelezőnek kezeli |
| `textField` | html | a szöveg, helyes szavak `*szó*` jelöléssel |
| `overallFeedback[]` | `{from,to,feedback}` | |
| `behaviour.enableRetry` / `enableSolutionsButton` / `enableCheckButton` (none) / `showScorePoints` | bool | |
| `correctAnswer` / `incorrectAnswer` / `missedAnswer` / `displaySolutionDescription` / a11y… | text | i18n felülírja |

**Markup:** `*szó*` = helyes; csak **egy szó** jelölhető, kifejezés nem; csillag a szóban:
`*szó***` → `szó*`. Tokenizálás: a html szövegcsomópontjaiban szóközök mentén; a szó eleji/végi
írásjel (`.,;:!?()„”`) **nem** része a jelölhető tokennek (a hivatalos is így kezeli) — a parser
`{word, leadingPunct, trailingPunct, isCorrect}` tokeneket ad, a html-struktúra (bekezdés, lista)
megmarad.

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  Elektronika alapjai   ●○○ 1/3 │
├──────────────────────────────────┤
│ Jelöld meg az összes passzív      │
│ alkatrészt!                       │
│ ┌──────────────────────────────┐ │
│ │ A tápegységben egy           │ │
│ │ ⟪ellenállás⟫ korlátozza az   │ │  ⟪ ⟫ = megjelölt: accent háttér-pill
│ │ áramot, a kondenzátor simítja│ │
│ │ a feszültséget, a ⟪tranzisz- │ │
│ │ tor⟫ kapcsol, ...            │ │
│ └──────────────────────────────┘ │
│  Megjelölve: 2                    │  aria-live
├──────────────────────────────────┤
│                   [ Ellenőrzés ] │
└──────────────────────────────────┘
```

- Minden szó egy inline `button`; **tap = jelöl / újra tap = jelölés törlése**. A sorköz 2.0, a
  szavak `padding: 4px 2px` + negatív margó → a vizuális szöveg nem tágul, de a touch-célterület
  ≥ 44 px magas (alapok 3) — függőlegesen egymásba lógó célpontoknál a közelebbi nyer.
- **Nincs drag-szelekció** (görgetéssel ütközne); hosszú nyomás = semmi (a natív szöveg-kijelölés
  `user-select: none`-nal tiltva a feladat-területen).
- A darabszám („Megjelölve: 2”) nem árulja el, hány helyes van összesen (H5P sem).

## 4. Lejátszó — desktop

```
┌────────────────────────────────────────────────────────────────┐
│ ←  Elektronika alapjai                         Feladat 1/3 ━○○ │
├────────────────────────────────────────────────────────────────┤
│  Jelöld meg az összes passzív alkatrészt!                       │
│  A tápegységben egy ⟪ellenállás ✓ +1⟫ korlátozza az áramot, a   │
│  ┆kondenzátor ! ┆ simítja a feszültséget, a ⟪tranzisztor ✕ −1⟫  │
│  kapcsol, a dióda egyenirányít, a ⟪tekercs ✓ +1⟫ pedig a        │
│  zavarokat szűri.                                               │
│  ┌ FeedbackBanner: 1/3 pont — 1 kimaradt, 1 téves ───────────┐ │
│                               [ Újra ] [ Megoldás ] [ Tovább ]  │
└────────────────────────────────────────────────────────────────┘
```

- Max 760 px; hover: halvány alsó aláhúzás (`--color-border-glow`), kurzor pointer.
- Billentyűzet: a szöveg **egyetlen tab-stop** (`role="listbox"`, `aria-multiselectable`), benne
  ←/→ szóról szóra, ↑/↓ soronként, Space/Enter jelöl — nem kell 200× Tab-ot nyomni.

## 5. Állapotok, animációk, visszajelzés

| Állapot | Megjelenés | Mozgás |
|---|---|---|
| jelölt | accent háttér 18% + accent alsó keret | pill „kitölt” balról jobbra (scaleX 0→1, `base`, origin left) |
| jelölés törlése | vissza | fordított kitöltés (`fast`) |
| ellenőrzés: helyes | success pill + ✓; `showScorePoints` → `+1` badge | ✓ pop, badge felúszik `y:4→0` |
| ellenőrzés: téves | error pill + ✕ + `−1` | rázás **csak a szón** (±3 px, kisebb amplitúdó, mert inline) |
| ellenőrzés: kimaradt (`missedAnswer`) | warning szaggatott keret + ! | – (csak megoldás-módban jelenik meg, mint a H5P-ban) |
| megoldás | összes helyes szó success keretet kap, stagger 40 ms a szöveg sorrendjében | |

- Ellenőrzés után a szöveg **zárolva** (nem jelölhető), amíg `Újra` nincs.

## 6. Pontozás (hivatalos)

- `maxScore` = helyes (`*…*`) szavak száma.
- `score = max(0, helyesen jelölt − tévesen jelölt)`; kimaradt helyes szó 0 (nem von le).
- `showScorePoints`: szavanként `+1`/`−1` megjelenítés (csak megjelenítés, a képletet nem változtatja).
- `answers`: a jelölt tokenek indexei (xAPI `choice`, a hivatalos a szó-indexeket küldi).

## 7. Szerkesztő

**Okos szerkesztő — „koppints a szavakra”:** a `ClozeEditor` `mode="mark"` két nézettel:

```
 Mobil                                   Desktop (bal) | élő előnézet (jobb)
┌──────────────────────────────┐        ┌───────────────────────────────┬─────────┐
│ Feladat: [Jelöld a passzív…] │        │ Feladat: [Jelöld a passzív…]   │         │
│ [ Szöveg ✎ | Jelölés ◉ ]     │        │ [ Szöveg ✎ | Jelölés ◉ ]       │ előnézet│
│ A tápegységben egy           │        │ A tápegységben egy ⟪ellenállás⟫│         │
│ ⟪ellenállás⟫ korlátozza az   │        │ korlátozza az áramot, a        │         │
│ áramot, a ⟪kondenzátor⟫ ...  │        │ ⟪kondenzátor⟫ simítja ...      │         │
│ Helyes szavak: 3 / 31 szó    │        │ Helyes: 3 / 31 szó · Arány 10% │         │
└──────────────────────────────┘        └───────────────────────────────┴─────────┘
```

- **Szöveg mód:** normál rich-text (TipTap, a `RichText` tag-készletével).
- **Jelölés mód:** a szöveg zárolva, minden szó koppintható → helyesnek jelöl (success pill). Ez
  pontosan az, amit a kadét is csinál — nincs csillag-gépelés. Szöveg módba visszaváltva a jelölések
  megmaradnak (TipTap mark), ha a szót átírják, a jelölés vele marad; ha kettévágják, elvész (toast).
- Számláló + arány-figyelmeztetés: ha a helyes szavak aránya > 50%, „a találgatás túl kifizetődő”.
- Validáció: legalább 1 helyes szó; `taskDescription` kötelező (H5P-nál nem, nálunk igen).
- Szerializálás: `*szó*`, a szóban lévő `*` → `**` escape.
- **„További beállítások”:** `behaviour.showScorePoints`, `enableRetry`, `enableSolutionsButton`,
  `overallFeedback`, `media.disableImageZooming`. l10n/a11y csak a „Haladó” fülön.
- Gyors-sablon: „Hibavadászat (hibás leírás)”, „Kategória-jelölés”.

## 8. Akadálymentesség

- A H5P két szöveget ad a képernyőolvasónak (`a11yFullTextLabel` = folyó szöveg, `a11yClickableTextLabel`
  = jelölhető lista); mi az egy-`listbox` megoldással ezt egyben adjuk: `role="option"` + `aria-selected`.
- Ellenőrzés után az `aria-label` kiegészül: „ellenállás, helyes” / „tranzisztor, téves” / „kondenzátor, kimaradt”.
- Fókusz-gyűrű szóról szóra jól látható (`--glow-accent`), a jelölés nem csak szín (alsó keret + ikon ellenőrzés után).

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `shared/clozeParser.ts` | `mode:'mark'` tokenizálás + escape (20-ból) |
| `players/MarkTheWordsPlayer.tsx` | `WordToken` + roving-tabindex `listbox` hook |
| `editors/ClozeEditor.tsx` | `mode="mark"`: Szöveg/Jelölés kapcsoló, `CorrectWordMark` TipTap mark |

- **Méret: S** (a parser és a szerkesztő-váz a 20-ból jön; a lejátszó egyszerű toggle-lista).
- Függőség: nincs új (TipTap már tervezett).
- **Prioritás: P2** — hasznos és olcsó, de ritkábban használt, mint a 20/21.

## 10. Nyitott kérdések / edge case-ek

- Kötőjeles/összetett szavak (`5-ös`, `RC-tag`): egy token (csak szóköz tagol) — egyezik a hivatalossal.
- Szám + mértékegység (`5 V`): két token; a szerkesztő súgóban jelezze.
- Szó html-formázással részben (`<b>ellen</b>állás`): a hivatalos szétvághatja — nálunk a tokenizálás
  a szöveg-csomópontokon átívelően is egy szóként kezelje (teszteset kell az importhoz).
- Nagyon hosszú szöveg mobilon: egyetlen görgethető terület, az akció-sáv fix — rendben.
- A kadét mindent bejelöl: `score = helyes − téves` → 0 közeli; a `FeedbackBanner` jelezze a sok téves jelölést.
