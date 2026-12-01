# 14 — Summary (`H5P.Summary 1.10`)

> Forrás: `docs/reference/h5p/content-types/h5p-summary/semantics.json` · Közös szabályok: `00-alapok.md`
> Lejátszó: `players/SummaryPlayer.tsx` · Szerkesztő: `editors/SummaryEditor.tsx`

---

## 1. Összefoglaló

„Építsd fel az összefoglalót”: állítás-csoportok sorozata; minden csoportban egy igaz és néhány hamis
állítás. A kadét kiválasztja az igazat → az a lap tetején gyűlő **összefoglalóba** kerül, és jön a
következő csoport. A végén egy kerek, helyes összefoglaló szöveg áll előtte. Hibás választás után
ugyanabban a csoportban próbálkozhat tovább.

**Pedagógiai cél:** egy anyagrész (videó, olvasmány) lényegének aktív rekonstruálása; tipikusan egy
tartalom-misszió után.

**LégyMérnök példa (Termodinamika rendszer, „Hőerőgép” olvasmány után — 4 csoport):**
1. ✓ *A Carnot-hatásfok csak a két hőtartály hőmérsékletétől függ.* · ✕ …a munkaközeg anyagától függ.
2. ✓ *A valós gépek hatásfoka mindig kisebb a Carnot-hatásfoknál.* · ✕ …elérheti a 100%-ot. · ✕ …nagyobb is lehet.
3. … 4. … → a végén 4 mondatos összefoglaló a hőerőgépekről.

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `intro` | html (default „Choose the correct statement.”) | utasítás |
| `summaries[]` | list, 1–100 | állítás-csoportok |
| `summaries[].summary[]` | list of html, min 2 | **az első a helyes**; lejátszáskor keverve |
| `summaries[].tip` | html, opcionális | csoportonkénti tipp |
| `overallFeedback[]` | range-lista | |
| `solvedLabel`, `scoreLabel`, `resultLabel`, `labelCorrect`, `labelIncorrect`, `alternativeIncorrectLabel`, `labelCorrectAnswers`, `tipButtonLabel`, `scoreBarLabel`, `progressText` | szöveg | i18n |

Nincs `behaviour` csoport: nincs Retry/Solution-kapcsoló — a típus mindig a végéig visz.

---

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  HŐERŐGÉP          Haladás 2/4 │  fejléc: solvedLabel; jobbra
│                      Hibák: 1    │  scoreLabel chip (warning, ha > 0)
├──────────────────────────────────┤
│ Válaszd ki az igaz állítást!     │  intro
│ ┌ ÖSSZEFOGLALÓ ────────────────┐ │  összefoglaló-panel (glass, lg radius)
│ │ 1. A Carnot-hatásfok csak a  │ │  a már kiválasztott helyes állítások
│ │    két hőtartály hőmérsékle- │ │  számozott listaként
│ │    tétől függ.               │ │
│ │ 2. ▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁  │ │  helyőrző: a következő mondat helye
│ └──────────────────────────────┘ │
│                                  │
│ ┌──────────────────────────────┐ │
│ │ ✕ A valós gépek hatásfoka    │ │  már próbált hibás: error, áthúzva,
│ │   elérheti a 100%-ot.        │ │  disabled
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │ A valós gépek hatásfoka min- │ │  ChoiceTile (button szerep)
│ │ dig kisebb a Carnot-hatásf.  │ │
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │ A valós gépek hatásfoka      │ │
│ │ nagyobb is lehet.            │ │
│ └──────────────────────────────┘ │
├──────────────────────────────────┤
│ 💡 Tipp                           │  akció-sáv: csak TipButton (ha van);
└──────────────────────────────────┘  nincs Ellenőrzés — a tap maga a válasz
```

**Interakciók**
- Tap egy állításra = azonnali kiértékelés (nincs külön ellenőrzés).
  - **Hibás:** rázás + error, az állítás áthúzva, disabled marad; a Hibák számláló nő; a csoport marad.
  - **Helyes:** az állítás „felrepül” az összefoglalóba (ld. 5.), a csoport többi eleme kifade-el, a
    következő csoport beúszik.
- Mobilon az összefoglaló-panel 3 sornál hosszabb tartalomnál összecsukódik („+2 korábbi mondat ▾”),
  hogy az aktuális választás a képernyőn maradjon; tap → kinyílik.
- Az utolsó csoport után: eredmény-blokk (ld. lent) az összefoglaló alatt.

```
│ ┌ TE ÖSSZEFOGLALÓD ────────────┐ │
│ │ 1. … 2. … 3. … 4. …          │ │  teljes, összefüggő szöveg
│ └──────────────────────────────┘ │
│      ◯ 75%   3 / 4  ·  Hibák: 2   │  ScoreBurst + overallFeedback
│  [ ÚJRA ]                         │  Újra: mindig elérhető
```

---

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────────┐
│ ←  HŐERŐGÉP                                Haladás 2/4 · Hibák: 1 │
├──────────────────────────────┬────────────────────────────────────┤
│ Válaszd ki az igaz állítást! │ ÖSSZEFOGLALÓ                       │
│ ┌──────────────────────────┐ │ 1. A Carnot-hatásfok csak a két    │
│ │ ✕ …elérheti a 100%-ot.   │ │    hőtartály hőmérsékletétől függ. │
│ └──────────────────────────┘ │ 2. ▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁       │
│ ┌──────────────────────────┐ │ 3. ▁▁▁▁▁▁▁▁                        │
│ │ …mindig kisebb a Carnot… │ │ 4. ▁▁▁▁▁▁▁▁                        │
│ └──────────────────────────┘ │                                    │
│ ┌──────────────────────────┐ │  (sticky jobb panel, 40%)          │
│ │ …nagyobb is lehet.       │ │                                    │
│ └──────────────────────────┘ │                                    │
│ 💡 Tipp                      │                                    │
└──────────────────────────────┴────────────────────────────────────┘
```

- Két oszlop (`md`+, összesen max 1100 px): bal a választás, jobb a sticky összefoglaló; helyőrzők mutatják,
  hány mondat van még hátra.
- Billentyűk: `1`–`9` választ, `T` tipp.

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Helyes választás | **„beépülés”**: a csempe szövege framer-motion `layoutId`-vel átrepül az összefoglaló következő helyőrzőjébe (`slow`, `spring.soft`), közben a csempe-keret success-re vált és eltűnik; a helyőrző vonal „feltöltődik” (scaleX 0 → 1); Space-en a sor elején kis csillag gyúl ki |
| Csoportváltás | a maradék (hibás/nem választott) csempék fade-out + y 0 → 8 (`base`), az új csoport stagger fade-up (40 ms) |
| Hibás | alapok 4.2 + áthúzás vonala balról jobbra rajzolódik (`base`); Hibák chip `scale` pop + warning szín |
| Befejezés | az összefoglaló panel sorai egyszerre egy „fénycsíkot” kapnak (gradient sweep, `celebrate`), majd `ScoreBurst` |

Reduced motion: a mondat repülés helyett egyszerűen megjelenik a helyén (opacity, 120 ms).

---

## 6. Pontozás

- `maxScore` = csoportok száma (`summaries.length`).
- Csoportonként 1 pont, ha a kadét **elsőre** a helyes állítást választotta; ha előtte hibázott, az a
  csoport 0 pont (H5P „correct on first try” logika). A `Hibák` számláló a hibás kattintások össz-száma,
  kijelzésre.
- `success = score === maxScore` (nincs `passPercentage` mező; az alapok 6. XP-képlete arányosan ad XP-t).
- `answers`: csoportonként a kattintások sorrendje eredeti indexekkel (`userResponses`), így a
  folytatás és az xAPI is visszaállítható.

---

## 7. Szerkesztő

**Okos szerkesztő — „mondatlánc” nézet** (a H5P `SummaryTextualEditor` widget megfelelője, de vizuálisan):

```
Mobil / desktop bal panel
┌──────────────────────────────────────────┐
│ Utasítás  [Válaszd ki az igaz állítást!] │
│ ┌ 1. csoport ───────────────── ↑ ↓ ⋮ ┐   │
│ │ ✓ [A Carnot-hatásfok csak a két … ] │   │  zöld „Igaz (ez kerül az
│ │ ✕ [… a munkaközeg anyagától függ. ] │   │   összefoglalóba)” sáv
│ │ [+ hamis állítás]     💡 tipp        │   │
│ └──────────────────────────────────────┘   │
│ ┌ 2. csoport … ┐                          │
│ [+ Csoport]   [⇪ Szövegből]               │
│ ── Így fog kinézni az összefoglaló: ──    │  élő „olvasási próba”: az összes
│ A Carnot-hatásfok csak … A valós gépek …  │  igaz mondat egymás után
│ ▸ További beállítások                     │
└──────────────────────────────────────────┘
```

- Az **„olvasási próba”** blokk a lényeg: a szerző azonnal látja, összefüggő szöveget ad-e a sok igaz
  mondat — a H5P-ban ezt csak lejátszva lehet ellenőrizni.
- Első = igaz szabály vizuálisan rögzítve (mint 12-ben), „Ez legyen az igaz” csere a sor-menüben.
- **Szövegből import** (H5P textual formátum): csoportok üres sorral elválasztva, első sor az igaz.
- Validáció: csoportonként min. 2 állítás.
- **Elöl:** `intro`, `summaries` (állítások + tipp).
- **„További beállítások”:** `overallFeedback`.
- Haladó: az összes címke-szöveg (`solvedLabel` … `progressText`).

---

## 8. Akadálymentesség

- A csoport `role="list"` gombokkal (H5P is listát használ); minden hibás kattintás után `aria-live`:
  „Hibás, próbáld újra” (`labelIncorrect`), helyesnél „Helyes” + a mondat felolvasása, majd fókusz a
  következő csoport első állítására.
- Az összefoglaló-panel `aria-live="polite"` régió, a helyőrzők `aria-hidden`.
- Haladás: „Haladás 2 / 4” szövegként is (`progressText`).

---

## 9. Megvalósítás

- Komponensek: `SummaryPlayer`, `SummaryPanel` (összefoglaló + helyőrzők, `layoutId` cél),
  `StatementGroup` (`ChoiceTile` „button” variánssal), `SummaryEditor`, közös `TextImportDialog`.
- Nincs új függőség (shared-layout animáció framer-motion `LayoutGroup`-pal).
- **Méret: M** (a „beépülés” layout-animáció és a mobil összecsukás a nem-triviális rész).
- **Prioritás: P2** — jó tartalom-misszió-záró, de ritkábban használt, mint az MC/SCS/Question Set.

---

## 10. Nyitott kérdések / edge case-ek

- Pontozási részlet (elsőre helyes = 1, egyébként 0; vagy max − hibák?) — implementáció előtt a
  hivatalos `summary.js` `getScore`-ral egyeztetni, unit-tesztben rögzíteni.
- A Summary nem lehet Question Set gyermeke (nincs az opciók között), de Course Presentation / Column
  igen — a `H5PChildHandle` ref-API-t ugyanúgy implementálja (`showSolutions` = minden csoport
  automatikusan kitöltve a helyes állítással).
- 2 állításos csoport: hibás kattintás után a maradék egy automatikusan helyesnek számít, de pont nem jár
  — automatikusan kijelöljük és továbblépünk (`base` késleltetéssel)? Javaslat: igen.
- Hosszú html-állítások (képpel): a `layoutId` repülés helyett fade (teljesítmény).
