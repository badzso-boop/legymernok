# 51 — Multimedia Choice (`H5P.MultiMediaChoice` 0.3)

> Repo: `h5p/h5p-multi-media-choice` · Forrás: `docs/reference/h5p/content-types/h5p-multi-media-choice/semantics.json`
> Hivatkozás: `00-alapok.md`, `10-multiple-choice.md` · Méret: **M** · Prioritás: **P1**

---

## 1. Összefoglaló

Feleletválasztós kérdés, ahol a **válaszlehetőségek maguk a médiák** (kép, videó vagy hang), nem szöveg.
Egy vagy több helyes. Mérnöki tárgyaknál nagyon erős: kapcsolási rajzot, grafikont, alkatrészfotót,
hullámformát kell felismerni — ezt szöveges MC-vel nem lehet jól kérdezni.

**LégyMérnök példa (Elektronika, „Szűrők” küldetés):** *Melyik Bode-diagram tartozik egy
elsőrendű aluláteresztő szűrőhöz?* — 4 grafikon-kép, 1 helyes. Vagy (Mechanika): *Melyik
rácsos tartó stabil?* — 6 vázlat, több helyes.

## 2. Adatmodell (kulcsmezők)

| Mező | Megjegyzés |
|---|---|
| `media.type` | opcionális kérdés-média (`H5P.Image`/`Video`/`Audio`), `media.disableImageZooming` |
| `question` | html, a kérdés szövege |
| `options[].option.media` | `H5P.Image` / `H5P.Video` / `H5P.Audio` — a válasz maga (alt-szöveg az Image-ben kötelező) |
| `options[].option.poster` | kép hang-opcióhoz (`showWhen` Audio) |
| `options[].option.correct` | bool |
| `behaviour.questionType` | `auto` \| `multi` \| `single` (auto: 1 helyes → rádió) |
| `behaviour.aspectRatio` | `auto` \| `16to9` \| `4to3` \| `3to2` \| `1to1` — csempék képaránya |
| `behaviour.maxAlternativesPerRow` | 1–4 (default 4) — desktop felső korlát |
| `behaviour.singlePoint`, `passPercentage`, `enableRetry`, `enableSolutionsButton`, `showSolutionsRequiresInput`, `confirmCheckDialog`, `confirmRetryDialog` | a szokásos (00-alapok §6) |
| `overallFeedback[]` | sávok → `ScoreBurst` |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ←  Szűrők            ●●●○○  │  MissionPlayerShell
├──────────────────────────────┤
│ Melyik Bode-diagram tartozik │
│ az aluláteresztő szűrőhöz?   │
│ (Több helyes is lehet)       │  ← multi esetén segédszöveg
│ ┌────────────┐┌────────────┐ │
│ │  ╲___      ││   ___╱     │ │  2 oszlop, aspectRatio szerint
│ │ [img A]  ☐ ││ [img B]  ☐ │ │  jobb felső sarok: jelölő
│ └────────────┘└────────────┘ │
│ ┌────────────┐┌────────────┐ │
│ │ [img C] ✓☑ ││ [img D]  ☐ │ │  kiválasztva: accent keret+glow
│ └────────────┘└────────────┘ │
│        🔍 hosszú nyomás: nagyít│
├──────────────────────────────┤
│        [ Ellenőrzés ]        │
└──────────────────────────────┘
```

- **Tap** = kiválasztás (a csempe egésze a `ChoiceTile` „média” variánsa). **Hosszú nyomás / 🔍 ikon** =
  `MediaFrame` teljes képernyős nézet pinch-zoommal — a grafikonok részletei miatt kötelező.
- Mobilon a `maxAlternativesPerRow` figyelmen kívül: xs-en mindig 2 oszlop (1 oszlop, ha
  `maxAlternativesPerRow = 1` vagy videó-opció).
- Videó-opció: poszter + ▶ overlay; a lejátszás a csempén belül, a kiválasztás külön „Ezt választom” chip.
- Hang-opció: `poster` kép + kerek ▶ gomb; egyszerre csak egy hang szól (a többit megállítja).

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────┐
│ Melyik Bode-diagram tartozik az aluláteresztő szűrőhöz?      │
│ ┌─────────┐ ┌─────────┐ ┌─────────┐ ┌─────────┐               │
│ │ [img A] │ │ [img B] │ │ [img C] │ │ [img D] │  ≤ maxAlternativesPerRow
│ │    ☐  A │ │    ☐  B │ │    ☑  C │ │    ☐  D │  betűjel + billentyű (A–D / 1–4)
│ └─────────┘ └─────────┘ └─────────┘ └─────────┘               │
└──────────────────────────────────────────────────────────────┘
```
- Max. szélesség 1100 px (vizuális típus). Hover: enyhe emelés (`translateY(-2px)`) + nagyító ikon.

## 5. Típus-specifikus animációk

- Kiválasztásnál a jelölő (☐→☑) rajzolódik (SVG `pathLength` 0→1, `fast`), a média nem mozog — ne
  „ugráljon” a grafikon, amit éppen elemez.
- Megoldás mutatásakor a nem választott helyes csempék „missed” állapotban: szaggatott success keret,
  pulzáló ✓ (stagger 60 ms, 00-alapok §4.2).
- Nagyítás: shared-layout animáció (`layoutId`) a csempéből a teljes képernyős nézetbe.

## 6. Pontozás

A hivatalos logika a `H5P.MultiChoice`-éval egyező (ld. `10-multiple-choice.md` §6):
- `single`: helyes = 1, egyébként 0.
- `multi`: max = helyes opciók száma; pont = helyes jelölések − hibás jelölések, alsó korlát 0.
- `singlePoint`: 1 pont, ha `score/max ≥ passPercentage`; `success` ugyanígy.

## 7. Szerkesztő

- **Okos szerkesztő:** kérdés-mező felül, alatta **csempe-rács pontosan úgy, ahogy a kadét látja**; minden
  csempén: média feltöltés (drag&drop fájl / kamera mobilon), alt-szöveg mező (kötelező — enélkül nem
  publikálható), „Helyes” kapcsoló (zöld ✓), ↑/↓ sorrend, törlés. „+ Opció” csempe a rács végén.
- **Tömeges feltöltés:** több kép egyszerre → mindegyikből opció; az első alapból helyesnek jelölve nem.
- Képarány és soronkénti darabszám vizuális választóval (ikonos `ToggleButtonGroup`), élő előnézettel.
- `questionType` csak a „További beállításokban”; auto mód kijelzi: „1 helyes → egyválasztós”.
- A generikus `SemanticsForm` önmagában használható, a fenti csak kényelmi réteg.

## 8. Akadálymentesség

- Kép-alt kötelező (ez a válasz szövege a képernyőolvasónak); `role="radiogroup"`/`group` + `aria-checked`.
- Videó/hang opciók: a médiavezérlés és a kiválasztás külön fókuszálható elem.

## 9. Megvalósítás

- `players/MultiMediaChoicePlayer.tsx` — `ChoiceTile` új `variant="media"`-val, `MediaFrame`, a
  MultiChoice pontozó-függvény (`scoreMultiChoice`) újrahasznosítva.
- `editors/MultiMediaChoiceEditor.tsx`. Méret **M** (MultiChoice után ~60% újrahasznosítás). **P1.**

## 10. Nyitott kérdések / edge case-ek

- A library 0.3.x (Hub-on „beta” verziószám) — a pontozás részleteit a hivatalos kódból ellenőrizni.
- Nagyon nagy képek: feltöltéskor szerveroldali átméretezés (max. 1600 px), különben mobilon lassú.
- Vegyes média (kép + videó egy kérdésben) megengedett — a rács egységes képaránya `aspectRatio` szerint vág.
