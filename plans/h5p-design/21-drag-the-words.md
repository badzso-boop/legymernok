# Drag the Words (`H5P.DragText` 1.10) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-drag-text/semantics.json`,
> `docs/reference/h5p/h5p-org/…tutorials-for-authors_drag-the-words.md`.
> Testvér: `20-fill-in-the-blanks.md` (közös parser + szerkesztő). Meglévő megfelelő: `FILL_IN_BLANK` mission (ld. 10.).

## 1. Összefoglaló

Szöveg hiányokkal; a hiányzó szavak **chipként** adottak (opcionálisan distraktorokkal), a kadét a
helyükre húzza/koppintja. Felismerést mér (könnyebb, mint a 20), jó bevezető gyakorlat egy új
fogalomkörhöz, illetve folyamatleírások összerakásához.

**LégyMérnök példa** — „Áramkörök” rendszer:
> Az Ohm-törvény szerint a *feszültség* egyenlő az *áramerősség* és az *ellenállás* szorzatával.
> Soros kapcsolásnál az *áram* minden elemen azonos. — distraktorok: `*teljesítmény* *kapacitás*`

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `media.type` (+ `disableImageZooming`) | library | opcionális |
| `taskDescription` | html | „Húzd a szavakat a helyükre” |
| `textField` | **textarea** (plain, sortörésekkel) | a markup itt |
| `distractors` | text | ugyanaz a `*…*` séma: `*teljesítmény* *kapacitás*` |
| `overallFeedback[]` | `{from,to,feedback}` | |
| `behaviour.enableRetry` / `enableSolutionsButton` / `enableCheckButton` (widget none) / `instantFeedback` | bool | |
| l10n + a11y (`dropZoneIndex`, `empty`, `contains`, `grabbed`, …) | text | i18n felülírja |

**Markup:** `*helyes*`, `*helyes:tipp*`, `*helyes\+helyes-visszajelzés\-hibás-visszajelzés*`
(kombinálható: `*ellenállás:Ω-ban mérjük\+Pontosan!\-Gondolj az R-re*`). **Zónánként egy helyes
szó** (nincs `/` alternatíva — eltér a 20-tól). Parser: a 20 `clozeParser`-e `mode:'drag'`-gal
(`+`/`-` feedback mezőket is kinyeri, `/`-t nem értelmezi).

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  Áramkörök             ●●○ 2/3 │
├──────────────────────────────────┤
│ Húzd a szavakat a helyükre!       │
│ Az Ohm-törvény szerint a          │
│ ┌────────────┐ egyenlő az         │
│ │ feszültség │                    │  kitöltött zóna = chip a szövegben
│ └────────────┘                    │
│ ┌╌╌╌╌╌╌╌╌╌╌╌╌┐ és az ┌╌╌╌╌╌╌╌╌┐   │  üres zóna (szaggatott)
│ └╌╌╌╌╌╌╌╌╌╌╌╌┘       └╌╌╌╌╌╌╌╌┘   │  ← kijelölt chip esetén pulzál
│ szorzatával. ...                  │
├──────────────────────────────────┤
│ ▔▔▔▔  Szóbank (3)            ⌃    │  sticky alsó lap, összecsukható
│ (áramerősség) (ellenállás)       │
│ (teljesítmény)                   │  kijelölt chip: accent + emelés
├──────────────────────────────────┤
│                   [ Ellenőrzés ] │
└──────────────────────────────────┘
```

- **Szóbank** a hüvelykujj-zónában: sticky lap az akció-sáv fölött, max 35vh, belül görgethető;
  fejlécére tap → összecsuk (csak a darabszám marad). A szöveg-terület külön görgethető, így
  hosszú szövegnél is egyszerre látszik a cél és a forrás.
- **Tap-to-place az alapértelmezett** (alapok 5): chip tap → kijelölve; zóna tap → odaugrik.
  Kitöltött zónára tap → a chip visszamegy a bankba (és kijelölt lesz — azonnal áthelyezhető).
  Kijelölt chip + kitöltött zóna tap → **csere** (a régi chip a bankba).
- **Drag** is működik (`@dnd-kit`, `TouchSensor` 150 ms delay + 5 px tolerancia, hogy a görgetés
  ne induljon drag-ként); autoscroll a szöveg-területen.
- Zóna szélessége: a leghosszabb chip szélessége (minden zóna egyforma — ne áruljon el hosszt).

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────────┐
│ ←  Áramkörök                                       Feladat 2/3 ━○ │
├──────────────────────────────────────────────────┬───────────────┤
│ Húzd a szavakat a helyükre!                       │  Szóbank      │
│ Az Ohm-törvény szerint a [ feszültség ] egyenlő   │ (áramerősség) │
│ az [╌╌╌╌╌╌╌╌╌] és az [╌╌╌╌╌╌╌╌╌] szorzatával.     │ (ellenállás)  │
│ Soros kapcsolásnál az [╌╌╌╌╌╌╌] minden elemen     │ (teljesítm.)  │
│ azonos.                                           │ (kapacitás)   │
│                                                   │  sticky top   │
├──────────────────────────────────────────────────┴───────────────┤
│                                        [ Ellenőrzés ]             │
└──────────────────────────────────────────────────────────────────┘
```

- ≥ 900 px: szóbank jobb oldali sticky oszlop (240 px); 600–899: a bank a szöveg **fölött**, wrap-elve.
- Egér: drag + hover-emelés; billentyűzet: Tab chipre, Space felvesz, Tab/nyíl zónára, Space letesz,
  Esc mégse (alapok 5); a bankban `1–9` gyorsbillentyű a chip kijelöléséhez (power user).

## 5. Állapotok, animációk, visszajelzés

| Esemény | Mozgás |
|---|---|
| chip felvétel (drag) | scale 1.06, `--glow-md` árnyék, enyhe dőlés (rotate 2°), `spring.snap` |
| letétel zónába | `layoutId`-alapú repülés bank → zóna (`spring.snap`), a zóna szaggatott kerete folytonosra vált |
| csere | a kiszorított chip `layout` animációval vissza a bankba (`base`) |
| bank átrendeződés | a maradék chipek `layout` szerint összecsúsznak |
| `instantFeedback` | letételkor azonnal helyes/hibás (alapok 4.2); hibás chip 600 ms után **nem** ugrik vissza (H5P is benn hagyja) |
| megoldás | üres/hibás zónák mellett a helyes szó halvány „szellem” chipként beúszik, stagger 60 ms |

- Zónánkénti `\+`/`\-` visszajelzés: ellenőrzés után a zóna alatt kis buborék ikon; tap → szöveg.
  Mobilon összesítve a `FeedbackBanner`-ben is listázva („Visszajelzések (2)”).

## 6. Pontozás (hivatalos)

- `maxScore` = drop-zónák száma; 1 pont / helyes chip a zónában; distraktor nem ad és nem von le pontot.
- Üres zóna = 0 pont (nem büntet). Nincs negatív pontozás.
- Egyezés: a chip **identitása** számít (a zóna saját helyes szava), nem a szöveg — két azonos szövegű
  chip esetén (pl. kétszer „áram”) bármelyik elfogadott (szöveg-egyezés, ahogy a H5P is).
- `instantFeedback=true` → a pontszám folyamatosan frissül, `Ellenőrzés` gomb helyett a teljes kitöltés
  után automatikusan `ScoreBurst`.
- `answers`: zónánként a chip szövege (xAPI `fill-in`).

## 7. Szerkesztő

Ugyanaz a `ClozeEditor`, mint a 20-ban, `mode="drag"`:

```
 Mobil                                   Desktop (bal) | élő előnézet (jobb)
┌──────────────────────────────┐        ┌──────────────────────────────┬──────────┐
│ Feladatleírás [__________]   │        │ Szöveg                        │          │
│ Szöveg:                       │        │ Az Ohm-törvény szerint a      │ előnézet │
│ Az Ohm-törvény szerint a      │        │ ⟦feszültség⟧ egyenlő az ...   │          │
│ ⟦feszültség⟧ egyenlő ...      │        │ [⬚ Húzható szóvá] [💡] [💬]    │          │
│ [⬚ Húzható szóvá] [💡] [💬]    │        │ ─────────────────────────────│          │
│ Csalisszavak:                 │        │ Csalisszavak: (teljesítmény ×)│          │
│ (teljesítmény ×)(kapacitás ×) │        │ (kapacitás ×) [+ új______]    │          │
│ [+ új csaliszó______]         │        │                              │          │
└──────────────────────────────┘        └──────────────────────────────┴──────────┘
```

- Kijelölés → „Húzható szóvá”; chip-re tap → lap: tipp (`:`), helyes-visszajelzés (`\+`), hibás-
  visszajelzés (`\-`). A `textField` **plain textarea** → a szerkesztő is csak sortörést enged
  (nincs B/I eszköztár, eltérően a 20-tól).
- **Distraktorok**: chip-lista input (Enter = új), szerializálás `*a* *b*`. Figyelmeztetés, ha egy
  csaliszó megegyezik egy helyes szóval.
- Validáció: ≥ 1 húzható szó; a szóban `*` / `:` escape-elve.
- **„További beállítások”:** `behaviour.instantFeedback`, `enableRetry`, `enableSolutionsButton`,
  `overallFeedback`, `media.disableImageZooming`. l10n/a11y csak a „Haladó” fülön.
- Gyors-sablon: „Folyamat lépései (4 szó + 2 csali)”; **„Konvertálás Fill in the Blanks-re”** gomb
  (ugyanaz a szöveg, a markup kompatibilis — a `\+`/`\-` feedback elveszik, erre figyelmeztet).

## 8. Akadálymentesség

- Zóna: `role="button"`, `aria-label` = `dropZoneIndex` + `empty`/`contains` („3. hely, tartalma:
  ellenállás”); chip: `aria-label` = `ariaDraggableIndex`, `aria-pressed` a kijelöléshez.
- Felvétel/letétel/megszakítás `aria-live` bejelentéssel (`grabbed`, `cancelledDragging`).
- A @dnd-kit `KeyboardSensor` + saját `announcements` a fenti l10n kulcsokkal.

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `players/DragTextPlayer.tsx` | `clozeParser` (20) + `shared/DragChip`/`DropZone` + `WordBankSheet` |
| `shared/WordBankSheet.tsx` | sticky alsó lap mobilon / oldalsáv desktopon (a 23/22 is használhatja) |
| `editors/ClozeEditor.tsx` | közös a 20-szal, `mode="drag"` + `DistractorInput` |
| `tools/migrateFillInBlank.ts` | `FILL_IN_BLANK` → `H5P.DragText` konverter (admin) |

- **Méret: M** (a 20 parserére és a közös DnD-komponensekre épül; önmagában a szóbank + csere-logika).
- Függőség: `@dnd-kit/core` (+ `sortable` a 23-hoz), TipTap.
- **Prioritás: P1** — a meglévő `FILL_IN_BLANK` élmény H5P-kompatibilis utódja.

## 10. Nyitott kérdések / edge case-ek

- **`FILL_IN_BLANK` migráció részletei:** `[[key]]` → `*helyes opció*`; a blank-enkénti rossz opciók
  összevonva a `distractors`-ba (a mi UI-nk eddig is közös poolt mutatott, tehát a kadét-élmény nem
  változik). `passThreshold` → a mission-rekord `legymernok.passPercentage`-ébe. **Különbség:**
  a `FILL_IN_BLANK` szerveroldali, titkos megoldású — migráció előtt döntés kell (20, 10. pont).
- Azonos szövegű helyes szavak (két „áram”): két külön chip, bármelyik bármelyik „áram” zónába jó.
- Nagyon sok zóna (> 15) mobilon: a szóbank lap max 35vh + görgetés; javaslat a szerkesztőben: > 15-nél figyelmeztetés.
- Chip elejtése a szöveg-terület és a bank között (sehova): visszaugrik a forrásába (`spring.snap`).
- A `textField` sortörései megőrzendők (`white-space: pre-wrap` a szöveg-szegmenseken).
