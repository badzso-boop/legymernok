# 10 — Multiple Choice (`H5P.MultiChoice 1.16`)

> Forrás: `docs/reference/h5p/content-types/h5p-multi-choice/semantics.json` · Közös szabályok: `00-alapok.md`
> Lejátszó: `players/MultiChoicePlayer.tsx` · Szerkesztő: `editors/MultiChoiceEditor.tsx`

---

## 1. Összefoglaló

Egy kérdés, opcionális média (kép/videó/hang), N válaszlehetőség, ebből 0..N helyes. A `behaviour.type`
alapján rádiógombos (egy helyes) vagy jelölőnégyzetes (több helyes) viselkedés. A leggyakoribb építőkocka:
önállóan és a Question Set (13), Course Presentation, Interactive Video gyermekeként is ez fut.

**Pedagógiai cél:** gyors tudásellenőrzés; válaszonkénti `chosenFeedback` / `notChosenFeedback` révén
tipikus tévképzetek célzott javítása.

**LégyMérnök példa (Elektronika rendszer, „Ohm-törvény” küldetés):**
> *Melyik állítás igaz egy soros RC-körre egyenáramú állandósult állapotban?* (több helyes)
> ✓ A kondenzátoron nem folyik áram · ✓ A teljes feszültség a kondenzátoron esik · ✕ Az ellenálláson
> esik a teljes feszültség (`chosenFeedback`: „Gondold végig: I = 0 ⇒ U_R = I·R = 0.”) · ✕ Az áram I = U/R.

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `question` | html | kérdés (RichText) |
| `media.type` | library (`H5P.Image`/`Video`/`Audio`) | opcionális, `media.disableImageZooming` |
| `answers[]` | list, min 1 | `text` (html), `correct` (bool), `tipsAndFeedback.{tip, chosenFeedback, notChosenFeedback}` |
| `overallFeedback[]` | range-lista | `{from, to, feedback}` → `ScoreBurst` szöveg |
| `behaviour.type` | `auto` \| `multi` \| `single` | `auto`: pontosan 1 helyes → single, különben multi |
| `behaviour.singlePoint` | bool (false) | az egész feladat 1 pont |
| `behaviour.randomAnswers` | bool (true) | válaszok keverése (betöltéskor + Újra-kor) |
| `behaviour.enableRetry` / `enableSolutionsButton` / `enableCheckButton` | bool | akció-sáv gombjai |
| `behaviour.showSolutionsRequiresInput` | bool (true) | Megoldás csak válasz után |
| `behaviour.confirmCheckDialog` / `confirmRetryDialog` | bool | megerősítő dialógus |
| `behaviour.autoCheck` | bool | minden kattintás azonnal ellenőriz (nincs Ellenőrzés gomb) |
| `behaviour.passPercentage` | 0–100 (100) | singlePoint küszöb + `success` |
| `behaviour.showScorePoints` | bool (true) | válaszonkénti „+1 / −1” címke |
| `UI.*`, `confirmCheck.*`, `confirmRetry.*` | szöveg | i18n-ből felülírva (alapok 8.) |

---

## 3. Lejátszó — mobil (360–430 px)

```
┌──────────────────────────────────┐
│ ←  OHM-TÖRVÉNY          ▓▓▓░ 3/5 │  MissionPlayerShell fejléc
├──────────────────────────────────┤
│ ┌──────────────────────────────┐ │
│ │      [ RC-kör kapcsolási     │ │  MediaFrame (max 50vh,
│ │        rajz, tap = zoom ]    │ │  tap → teljes képernyő)
│ └──────────────────────────────┘ │
│ Melyik állítás igaz egy soros    │  h6
│ RC-körre DC állandósult állapot- │
│ ban?                             │
│ Több helyes válasz is lehet  ⓘ   │  chip: „Több válasz” / „Egy válasz”
│ ┌──────────────────────────────┐ │
│ │ ☐  A kondenzátoron nem folyik│ │  ChoiceTile (checkbox szerep)
│ │    áram                   💡 │ │  💡 = TipButton (ha van tip)
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │ ☑  A teljes feszültség a     │ │  selected: accent keret + glow
│ │    kondenzátoron esik        │ │
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │ ☐  Az ellenálláson esik a    │ │
│ │    teljes feszültség         │ │
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │ ☐  Az áram I = U/R           │ │
│ └──────────────────────────────┘ │
├──────────────────────────────────┤
│ [        ELLENŐRZÉS        ]     │  MissionPlayerActions (sticky, safe-area)
└──────────────────────────────────┘
```

Ellenőrzés után:

```
│ ┌──────────────────────────────┐ │
│ │ ✓  A kondenzátoron nem …  +1 │ │  correct (success)
│ ├──────────────────────────────┤ │
│ │ ✓  A teljes feszültség …  +1 │ │
│ ├──────────────────────────────┤ │
│ │ ✕  Az ellenálláson …      −1 │ │  incorrect + inline chosenFeedback:
│ │  └ Gondold végig: I = 0 ⇒ …  │ │  a csempe alá lenyíló sáv
│ └──────────────────────────────┘ │
│ ╭─ FeedbackBanner ─────────────╮ │
│ │ 1 / 2 pont · „Majdnem!”      │ │  overallFeedback sáv szerint
│ ╰──────────────────────────────╯ │
│ [ ÚJRA ]  [ MEGOLDÁS ]  [TOVÁBB]│
```

**Interakciók**
- Teljes csempe a tap-célpont (min. 56 px magas). Single módban újabb tap a másik csempén átrakja a jelölést
  (rádió); multi módban toggle.
- `autoCheck`: single módban az első tap azonnal ellenőriz és zárol; multi módban minden toggle után
  újraszámolja a pontot, a csempe azonnal színeződik (H5P-viselkedés) — nincs Ellenőrzés gomb.
- `confirmCheckDialog`: MUI `Dialog` bottom-sheet stílusban mobilon (alulról csúszik be).
- `TipButton` a csempe jobb szélén; tap → popover a csempe fölött, a csempe kijelölését NEM váltja
  (`stopPropagation`).
- Média nélküli feladat esetén a kérdés közvetlenül a fejléc alatt, nincs üres keret.

---

## 4. Lejátszó — desktop (≥ 900)

```
┌───────────────────────────────────────────────────────────────┐
│ ←  OHM-TÖRVÉNY                                   ▓▓▓▓░ 3 / 5  │
├───────────────────────────────────────────────────────────────┤
│        ┌────────────────────────────────────────────┐         │  max 760 px
│        │        [ RC-kör kapcsolási rajz ]          │         │
│        └────────────────────────────────────────────┘         │
│        Melyik állítás igaz egy soros RC-körre …?  (h5)        │
│        ┌────────────────────┐  ┌────────────────────┐         │  sm+: 2 oszlop, ha
│        │ ☐ A kondenzátoron… │  │ ☑ A teljes feszült…│         │  ≥ 4 válasz ÉS mind
│        └────────────────────┘  └────────────────────┘         │  rövid (< 60 karakter);
│        ┌────────────────────┐  ┌────────────────────┐         │  különben 1 oszlop
│        │ ☐ Az ellenálláson… │  │ ☐ Az áram I = U/R  │         │
│        └────────────────────┘  └────────────────────┘         │
│                                     [ Ellenőrzés ]  (jobbra)  │
└───────────────────────────────────────────────────────────────┘
```

- Hover: csempe emelkedés (`translateY(-2px)`, `fast`), Space-en `--glow-sm`.
- Billentyűk: `1`–`9` közvetlenül jelöl/toggle, `Enter` = Ellenőrzés, `R` = Újra, `S` = Megoldás.
- Hosszú válaszszöveg (> 60 karakter) vagy képet tartalmazó html esetén mindig 1 oszlop.

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Betöltés | csempék stagger fade-up (y 8 → 0, 40 ms lépés, `base`, `ease.out`) |
| Ellenőrzés | a csempék **sorban** kapják az eredményt (stagger 60 ms), mindegyik az alapok 4.2 helyes/hibás koreográfiájával; a pontcímke (`+1`/`−1`) a csempe jobb széléről úszik be (`showScorePoints`) |
| Válaszonkénti feedback | a csempe alatt `AnimatePresence` height-auto lenyílás (`slow`, `spring.soft`) |
| `missed` állapot (megoldás mutatásakor) | szaggatott success keret + „Ezt is jelölni kellett” mikrocímke (`UI.shouldCheck`), pulzálás 1× |
| Újra | a kijelölések fade-out, majd `randomAnswers` esetén `layout` shuffle (`spring.soft`) |
| singlePoint mód | nincs elemenkénti pontcímke, csak a banner (`0 / 1` vagy `1 / 1`) |

---

## 6. Pontozás (hivatalos logika)

- `maxScore`: `singlePoint` → 1; ha egyetlen válasz sincs helyesnek jelölve (*blankIsCorrect*) → 1;
  különben a helyes válaszok száma.
- Nyers pont: minden **jelölt helyes** +1, minden **jelölt hibás** −1; alsó korlát 0, felső `maxScore`.
- `singlePoint`: `score = (nyers / helyesek száma × 100 ≥ passPercentage) ? 1 : 0` — 100% alapértéken
  ez csak a hibátlan megoldásra ad pontot.
- *blankIsCorrect* eset: üresen hagyás = 1 pont, bármely jelölés = 0.
- `success = score / maxScore × 100 ≥ passPercentage`.
- Single módban (rádió) a pont 0 vagy 1 (a helyes választásért).
- `showSolutionsRequiresInput`: válasz nélküli „Megoldás” → `UI.noInput` üzenet a bannerben.
- Visszaadott `answers`: a jelölt válaszok eredeti (keverés előtti) indexei — xAPI `choice` kompatibilis.

---

## 7. Szerkesztő

**Okos szerkesztő** (élő előnézettel, alapok 7.):

```
Mobil — Szerkesztés fül                 Desktop — bal panel
┌──────────────────────────────┐        ┌──────────────────────────────┐
│ Kérdés                       │        │ Kérdés   [B I x² 𝑓] (RichText)│
│ [Melyik állítás igaz …     ] │        │ [ Média hozzáadása  🖼 🎬 🔊 ] │
│ [+ Kép / videó]              │        │ Válaszok        ◉ egy  ◎ több │ ← automatikus felismerés
│ Válaszok                     │        │ ┌─┬───────────────────────┬──┐│
│ ┌────────────────────────┐   │        │ │✓│ A kondenzátoron nem…  │⋮ ││ ← ✓ = helyes kapcsoló
│ │ ✓ │ A kondenzátoron…  ▾ │  │        │ │✓│ A teljes feszültség…  │⋮ ││   ⋮ = tipp, visszajelzés,
│ │ ✓ │ A teljes fesz…    ▾ │  │        │ │ │ Az ellenálláson…   💬 │⋮ ││   fel/le, törlés
│ │   │ Az ellenálláson…  ▾ │  │        │ │ │ Az áram I = U/R       │⋮ ││   💬 = van visszajelzés
│ └────────────────────────┘   │        │ └─┴───────────────────────┴──┘│
│ [+ Válasz]   Enter = új sor  │        │ [+ Válasz]                    │
│ ▸ További beállítások        │        │ ▸ További beállítások         │
└──────────────────────────────┘        └──────────────────────────────┘
```

- **Gyorsbevitel:** Enter a válasz mezőben új választ nyit; több soros beillesztés (paste) → soronként
  külön válasz; `*` előtag a sor elején → helyesnek jelöli („*A kondenzátoron…”).
- A helyes-kapcsoló nagy, zöld pipás toggle a sor elején (H5P-ban ez egy eldugott checkbox).
- A sor `▾`/`⋮` menüjében: Tipp, „Ha kiválasztja” / „Ha nem választja ki” visszajelzés (sima szövegmező,
  RichText csak „Formázás” kapcsolóval).
- Validáció: legalább 1 válasz; figyelmeztetés (nem hiba), ha nincs helyes válasz („Üresen hagyás lesz a
  helyes megoldás — biztos?”); figyelmeztetés `single` típusnál több helyesnél.
- **Elöl (fontos):** `question`, `media`, `answers`, kérdéstípus-kapcsoló (`behaviour.type`), `singlePoint`
  („Csak hibátlan megoldás ér pontot”).
- **„További beállítások”:** `randomAnswers`, `enableRetry`, `enableSolutionsButton`,
  `showSolutionsRequiresInput`, `autoCheck`, `confirmCheckDialog`, `confirmRetryDialog`, `passPercentage`,
  `showScorePoints`, `overallFeedback` (közös `RangeFeedbackEditor`), `media.disableImageZooming`.
- `UI.*`/`confirm*` szövegek csak a Haladó (SemanticsForm) fülön. A generikus SemanticsForm önmagában is
  működőképes; az okos szerkesztő tisztán kényelmi réteg.

---

## 8. Akadálymentesség

- Single: `role="radiogroup"` + `role="radio"`, roving tabindex, nyilakkal léptetés; multi: `role="group"`
  + `role="checkbox"`, Tab sorrend.
- Ellenőrzés után a csempe `aria-label`-je kiegészül: „helyes, 1 pont” / „hibás, mínusz 1 pont” / „ezt
  is jelölni kellett”. Az összpont `aria-live="polite"`.
- A válaszonkénti feedback `aria-describedby`-val a csempéhez kötve.
- `autoCheck` módban (H5P figyelmeztet: akadálymentességet ront) a képernyőolvasó-felhasználónak minden
  jelölés után külön bemondjuk az eredményt.

---

## 9. Megvalósítás

- Komponensek: `MultiChoicePlayer`, `ChoiceTile` (közös), `AnswerFeedbackReveal`, `MultiChoiceEditor`,
  `AnswerListEditor` (újrahasználva: True/False nem, Single Choice Set igen), `RangeFeedbackEditor` (közös).
- Pure függvény: `scoreMultiChoice(content, selected) → {score, maxScore, perAnswer[]}` — unit-tesztelve a
  hivatalos esetekre (singlePoint, blankIsCorrect, negatív levágás).
- Függőségek: nincs új (framer-motion, DOMPurify a közös RichText-ből).
- **Méret: M** (lejátszó S+, szerkesztő S+, közös `ChoiceTile` ennek a típusnak a része).
- **Prioritás: P1** — a Question Set és a legtöbb konténer gyermek-típusa; elsőként építendő, ez
  validálja a közös komponenseket.

---

## 10. Nyitott kérdések / edge case-ek

- Html a válaszokban (képek, képletek): KaTeX támogatás kell-e a RichText-be (mérnöki tartalom!) —
  közös döntés, de itt jelentkezik először.
- `behaviour.type = single` több helyes válasszal: H5P bármelyik helyest elfogadja — mi is így teszünk,
  a szerkesztő figyelmeztet.
- Keverés + `getCurrentState`: a keverési sorrendet is el kell menteni, hogy folytatáskor ne ugráljon.
- Konténerben (Question Set) az `enableCheckButton=false` (override) esetén a pontot a szülő kéri le;
  a lejátszó `ref` API-ja: `check()`, `showSolutions()`, `reset()`, `getResult()`.
- 10+ válasz mobilon: nincs külön kezelés, görgetés; szerkesztő 12 felett figyelmeztet.
