# 30 — Drag and Drop (`H5P.DragQuestion` 1.15)

> Forrás: `docs/reference/h5p/content-types/h5p-drag-question/semantics.json` · Közös szabályok:
> `00-alapok.md` · Vászon-widget a `h5p_support.md` 9. pontja szerint (`dragQuestion`).
> **Ez a fájl definiálja a közös vászon-alapkészletet (`components/h5p/canvas/`)**, amelyet a
> 31/32/33 is használ — ld. 7.1 és 9.

---

## 1. Összefoglaló

Egy háttér (kép vagy üres felület) fölött szabadon elhelyezett **húzható elemek** (szöveg vagy kép)
és **célzónák** (drop zone). A kadét az elemeket a helyes zónába húzza. Pedagógiai cél: térbeli
megfeleltetés, címkézés, kategorizálás — ahol a *hely* is jelentést hordoz (ellentétben a Drag the
Words-szel, ami szövegbe húz).

**LégyMérnök példa — „Rakétahajtómű címkézése”:** háttér egy folyékony hajtóanyagú rakétahajtómű
metszete; 6 címke-chip (*égéskamra, fúvóka torok, turbószivattyú, injektorlap, LOX-tartály,
regeneratív hűtőcsatorna*), 6 célzóna a rajz megfelelő részein. Változat: „Áramkör-kategorizálás” —
3 nagy zóna (*soros / párhuzamos / vegyes*) és 8 kis kapcsolási rajz mint kép-elem, `multiple`
nélkül, egy zónába több elem is mehet.

---

## 2. Adatmodell

`content.json` gyökér (csak a típus-specifikus kulcsok):

| Mező | Típus | Jelentés / megjegyzés |
|---|---|---|
| `question.settings.background` | image | opcionális háttérkép |
| `question.settings.size` | `{width, height}` | **névleges vászonméret px-ben** (default 620×310) — ez adja a képarányt és az em-skála alapját |
| `question.task.elements[]` | group | húzható / statikus elemek |
| `…elements[].type` | library | `H5P.AdvancedText 1.1` vagy `H5P.Image 1.1` (rekurzív `H5PNativePlayer` rendereli) |
| `…elements[].x`, `.y` | number | bal-felső sarok, **% a vászon szélességéből / magasságából** |
| `…elements[].width`, `.height` | number | **em**-ben, ahol 1 em = 16 px a névleges `size.width` mellett (a hivatalos lejátszó a font-size-t a tényleges szélességgel arányosan skálázza) |
| `…elements[].dropZones` | string[] | mely zóna-indexekbe **ejthető** egyáltalán; üres → statikus (nem húzható, dekoráció) |
| `…elements[].multiple` | boolean | végtelen példány (forrás helyben marad, másolat húzható) |
| `…elements[].backgroundOpacity` | 0–100 | elem-háttér átlátszósága |
| `question.task.dropZones[]` | group | célzónák |
| `…dropZones[].label` (html), `.showLabel` | | felirat, megjelenítése |
| `…dropZones[].x/.y/.width/.height` | number | mint az elemeknél (% és em) |
| `…dropZones[].correctElements` | string[] | **helyes** elem-indexek ebben a zónában |
| `…dropZones[].single` | boolean | max. 1 elem fér bele |
| `…dropZones[].autoAlign` | boolean | a beejtett elemek automatikus sorba rendezése (`behaviour.autoAlignSpacing` px) |
| `…dropZones[].tipsAndFeedback` | `{tip, feedbackOnCorrect, feedbackOnIncorrect}` | zóna-szintű tipp és visszajelzés |
| `behaviour` | | `enableRetry`, `enableCheckButton`, `singlePoint`, `applyPenalties` (default **true**), `enableScoreExplanation`, `dropZoneHighlighting` (`dragging`/`always`/`never`), `autoAlignSpacing`, `enableFullScreen`, `showScorePoints`, `showTitle`, `dragHandleVisibility` |
| `overallFeedback[]` | `{from,to,feedback}` | → `ScoreBurst` szövege (alapok 5.) |

**Koordináta-normalizálás (belső modell):** betöltéskor minden doboz `{xPct, yPct, wPct, hPct}`-re
konvertálódik: `wPct = width·16 / size.width · 100`, `hPct = height·16 / size.height · 100`;
mentéskor vissza em-re. A `content.json` így bitre kompatibilis marad, a React-kód viszont csak
százalékkal dolgozik.

---

## 3. Lejátszó — mobil (xs, álló)

A vászon `aspect-ratio: size.width / size.height` dobozban, teljes szélességben. Szöveg-skála:
`container-type: inline-size` + `font-size: calc(100cqw * 16 / size.width)` — így az em-ben megadott
méretek pontosan a hivatalos arányokat adják bármely szélességen.

**Kis vászon probléma:** 360 px szélességnél egy 620 px-re tervezett feladat 0,58×-os — a chipek
olvashatatlanok lennének. Ezért, ha a skála < 0,75 **és** van legalább 1 húzható szöveg-elem:
**„Tálca-mód”** — a húzható elemek kikerülnek a vászonról egy alsó, görgethető chip-tálcába
(`DragChip`, `body1`, ≥ 44 px), a vásznon csak a zónák maradnak, sorszám-jelvénnyel (①②③).
Statikus elemek a vásznon maradnak. Kép-elemek a tálcán bélyegképként (56×56).

```
┌──────────────────────────────┐
│ ←  Rakétahajtómű   ▓▓▓░░ 3/6 │  MissionPlayerShell fejléc
├──────────────────────────────┤
│ Húzd a címkéket a helyükre!  │  h6
│ ┌──────────────────────────┐ │
│ │      ╱▔▔▔╲  ┌①──┐        │ │  vászon (aspect-ratio)
│ │     │LOX │  └───┘   ⤢    │ │  ⤢ = teljes képernyő / nagyítás
│ │  ┌②──┐ ╲▁▁╱    ┌③──────┐ │ │
│ │  │turbó│       │       │ │ │  ② már kitöltve (chip a zónában)
│ │  └────┘  ▼▼▼   └───────┘ │ │
│ │   ┌④──┐ ╲fúvóka╱ ┌⑤──┐   │ │
│ └──────────────────────────┘ │
│ Tálca (vízszintes, 2 sor wrap):│
│ [égéskamra] [fúvóka torok]   │  DragChip, tap → kijelölve (pulzál)
│ [injektorlap] [hűtőcsatorna] │
├──────────────────────────────┤
│        [ Ellenőrzés ]        │  MissionPlayerActions
└──────────────────────────────┘
```

Interakciók:
- **Tap-to-place az alapértelmezett súgott mód** (alapok 5.): chip tap → kijelölve, a *beejthető*
  zónák (`elements[i].dropZones`) halvány accent keretet kapnak, a többi elhalványul (opacity 0.4);
  zóna tap → a chip `spring.snap`-pel odarepül (shared layout animation `layoutId`).
- Drag is működik (`@dnd-kit` pointer+touch szenzor, `delay: 120ms, tolerance: 6px` touchon, hogy
  a görgetés ne induljon drag-ként). Húzás közben a chip 1.08× skála + `--glow-md`.
- Zónában lévő chip tap → vissza a tálcába (vagy kijelölés másik zónába vitelhez).
- `single` zóna foglalt → új chip bedobásakor a régi visszaúszik a tálcába (csere).
- `multiple` elem: a tálcán `×∞` jelvény, húzáskor másolat jön létre.
- ⤢ gomb → **teljes képernyős vászon** (Fullscreen API a vászon-wrapperen; iOS Safari-n CSS
  `position:fixed; inset:0` pszeudo-fullscreen). Itt pinch-zoom (1–3×) + kétujjas pan engedélyezett;
  egyujjas mozdulat zoomolt állapotban is drag/tap marad. Tálca-mód itt is aktív.
- **Fekvő mobil:** automatikusan a fullscreen elrendezés: vászon bal oldalon max. magasságban,
  tálca jobb oldalon függőleges oszlopként, akció-sáv átlátszó overlay (alapok 3.).

---

## 4. Lejátszó — desktop (md+)

Vászon max. 1100 px széles (alapok 3.), a chipek **a vásznon, eredeti pozíciójukban** (hivatalos
viselkedés), nincs tálca, hacsak a skála < 0,75 (pl. keskeny ablak). `dropZoneHighlighting` szerint
a zónák: `always` → mindig szaggatott keret; `dragging` → csak húzás közben; `never` → soha.

```
┌──────────────────────────────────────────────────────────────┐
│ ←  Rakétahajtómű címkézése                    ▓▓▓▓▓░░░ 3/6   │
├──────────────────────────────────────────────────────────────┤
│  Húzd a címkéket a hajtómű megfelelő részeihez!         ⤢    │
│  ┌────────────────────────────────────────────────────────┐  │
│  │ [égéskamra]       ╱▔▔▔▔╲          ┌ ─ ─ ─ ─ ┐           │  │
│  │ [fúvóka torok]   │ LOX  │         ╎  zóna 1 ╎           │  │
│  │ [injektorlap]     ╲▁▁▁▁╱          └ ─ ─ ─ ─ ┘           │  │
│  │ [hűtőcsatorna]  ┌──────────┐        ┌ ─ ─ ─ ┐           │  │
│  │                 │[turbó-   │        ╎       ╎           │  │
│  │                 │ szivattyú]✓       └ ─ ─ ─ ┘           │  │
│  │                  ╲  fúvóka  ╱                           │  │
│  └────────────────────────────────────────────────────────┘  │
├──────────────────────────────────────────────────────────────┤
│                    [ Ellenőrzés ]  [ Újra ]                   │
└──────────────────────────────────────────────────────────────┘
```

- Egér: drag + hover (chip `fast` emelkedés, `cursor: grab`). Billentyűzet: ld. 8.
- `autoAlign` zóna: beejtett elemek a zóna bal-felső sarkától sorba rendeződnek
  (`autoAlignSpacing` px, skálázva), `layout` animációval.
- `enableFullScreen` → ⤢ a feladat jobb felső sarkában; mobilon ettől függetlenül mindig elérhető
  (nagyítási célból).

---

## 5. Állapotok, animációk, visszajelzés

Csak az alapok 4.2-n túli részek:

| Esemény | Animáció |
|---|---|
| Chip felvétele | scale 1 → 1.08, árnyék `--glow-md`, `duration.fast`; a forrás-helyen 30%-os „szellem” marad |
| Érvényes zóna fölé ér | zóna keret accent, háttér 8% accent, enyhe „mágnes”: a chip középpontja 12 px-en belül a zóna közepe felé húzódik (`spring.soft`) |
| Érvénytelen zónába ejtés (nincs a `dropZones` listában) | chip visszarepül a forráshoz `spring.snap`, zóna 1× rázás (120 ms, ±4 px) — ez **nem** hibás válasz, csak „nem ide ejthető” |
| Ellenőrzés | zónánként stagger 60 ms: a zónában lévő chipek egyenként ✓/✕ (alapok 4.2); ha van `feedbackOnCorrect/Incorrect`, a zóna alatt kis buborék (`FeedbackBanner` mini-változat, tap → kinyílik) |
| Megoldás mutatása | a hibás chipek áthúzódnak és visszaúsznak a tálcába; a helyes chipek „szellem”-másolata (60% opacitás, szaggatott keret) beúszik a helyes zónákba stagger 60 ms |
| Pontszám-jelvény (`showScorePoints`) | zónánként `+1` / `−1` kis jelvény a zóna jobb felső sarkán, felúszik 8 px |

---

## 6. Pontozás (hivatalos `H5P.DragQuestion` logika)

- **maxScore**: minden húzható elemre: ha `multiple = false` → 1 pont, ha legalább egy zónának helyes
  eleme; ha `multiple = true` → annyi pont, ahány zónának helyes eleme (minden példány külön számít).
- **score**: minden *elhelyezett* elem-példányra: helyes zónában **+1**; rossz zónában
  **−1, ha `applyPenalties`** (különben 0); tálcán hagyott elem: 0. Végeredmény `max(0, összeg)`.
- `singlePoint = true` → `maxScore = 1`, `score = (összeg == eredeti max) ? 1 : 0`.
- `enableScoreExplanation` (csak ha `applyPenalties`): a `scoreExplanation` szövege a
  `FeedbackBanner`-ben („Helyes +1, hibás −1, minimum 0”).
- `answers` (xAPI): `{ elementIndex → dropZoneIndex[] }` — a hivatalos `response` formátumban
  (`"0[.]1[,]2[.]0"`) is előállítva a backend számára.

---

## 7. Szerkesztő

### 7.1 Közös vászon-alapkészlet (`components/h5p/canvas/`) — itt definiálva, 31/32/33 is használja

| Komponens / hook | Felelősség |
|---|---|
| `CanvasStage` | aspect-ratio doboz, háttér (kép / szín), `cqw` alapú skála, belső koordináta-rendszer 0–100 % |
| `useCanvasCoords` | pointer px ↔ % átváltás, clamp a vásznon belülre, em ↔ % konverzió (2. pont) |
| `CanvasItem` | kijelölhető, mozgatható doboz: 8 resize-fogantyú (sarkok + élek), Shift = arány tartása, Alt = középről méretez |
| `SnapEngine` | rács-illesztés (alap 1 %, beállítható 0/1/2/5 %), **intelligens segédvonalak** (más elemek élei/közepe, vászon közepe; magenta `--color-accent-secondary` 1 px vonal), Ctrl/⌘ nyomva tartva = snap ki |
| `LayerPanel` | rétegsorrend (tömb-index = z-index), fel/le gombok + drag handle, láthatóság-szem (csak szerkesztőben), zár |
| `CanvasToolbar` | Elem hozzáadása, igazítás (bal/közép/jobb/fel/le, elosztás), duplikálás, törlés, zoom (50–200 %), visszavonás/újra (`useUndoable`, 50 lépés) |
| `InspectorPanel` | kijelölt elem tulajdonságai: a `SemanticsForm` adott al-csoportja (pl. egy `elements[i]`) |

Billentyűk (desktop): nyilak = 0,5 % mozgatás (Shift: 5 %), Del, Ctrl+D duplikál, Ctrl+Z/Y, Tab =
következő elem, Esc = kijelölés megszüntetése.

### 7.2 Desktop (≥ 900) — közvetlen manipuláció

```
┌───────────────────────────────────────────────────────────────────────────┐
│ Drag & Drop szerkesztő          [Szerkesztés][Előnézet ▢📱][Haladó]   💾 ✓  │
├──────────┬───────────────────────────────────────────────┬────────────────┤
│ RÉTEGEK  │ [+Szöveg][+Kép][+Zóna] │⇤⇹⇥│ ▦ rács 1% │ 100% │ ↶ ↷ │ INSPEKTOR   │
│ ▤ Zónák  │ ┌───────────────────────────────────────────┐ │ Zóna #2        │
│  ① LOX ↑↓│ │ ┌─────────┐        ╱▔▔▔╲                  │ │ Felirat: [___] │
│  ② turbó │ │ │égéskamra│◉      │LOX │   ┏━━━━━━━┓ ◀ kij.│ │ ☑ felirat lát. │
│ ▤ Elemek │ │ └─────────┘        ╲▁▁╱    ┃ zóna 2┃       │ │ Helyes elemek: │
│  ▭ égés. │ │       ┆ segédvonal          ┗━━━━━━━■      │ │ ☑ turbószivat. │
│  ▭ fúvóka│ │ ┌───────┐   ▼▼▼                            │ │ ☐ égéskamra    │
│ ▤ Háttér │ │ │fúvóka │  ╲fúvóka╱                        │ │ ☐ egyetlen elem│
│  🖼 hajtó │ │ └───────┘                                  │ │ ☐ auto-igazítás│
│          │ └───────────────────────────────────────────┘ │ ▸ Tipp/visszaj.│
│          │ Kapcsolatok: égéskamra → [zóna 1 ✓][zóna 3]    │ ▸ További …    │
└──────────┴───────────────────────────────────────────────┴────────────────┘
```

- **Új elem**: toolbar gomb → a vászon közepén jelenik meg, azonnal kijelölve, inspektor fókuszban
  a szövegmezőn. Kép-elemnél fájlválasztó, majd a kép natív arányával jön létre.
- **„Kapcsoló mód”** (a `dropZones`/`correctElements` két dinamikus checkbox-lista vizuális
  megfelelője): elemet kijelölve a zónák sarkán ☐/☑ jelölő jelenik meg — egy kattintás = „ide
  helyes” (beállítja mindkét irányt: `elements[i].dropZones` ⊇ zóna és `dropZones[z].correctElements`
  ∋ elem). Alt+kattintás = „ide ejthető, de nem helyes” (csak `dropZones`). Vonalak (SVG, 1 px
  accent, szaggatott) mutatják az elem → helyes zóna kapcsolatot.
- Validáció a vásznon: piros sarok-jelvény, ha (a) húzható elemnek nincs helyes zónája (pontot
  nem ér), (b) zóna kilóg a vászonról, (c) két zóna > 50 %-ban átfed (figyelmeztetés).
- **Előnézet** jobb panelben vagy fülön; a „📱” kapcsoló 375 px keretben mutatja, **itt látszik,
  ha a feladat mobilon tálca-módba vált** — a szerkesztő figyelmeztet, ha egy chip-felirat
  tálca-mód nélkül < 12 px-es lenne.
- Méret (`settings.size`): a vászon jobb alsó sarkán fogantyú + inspektorban szám; **gyors
  képarányok**: 2:1 (default), 16:9, 4:3, 1:1, „háttérkép aránya”.

### 7.3 Mobil (< 900) — „desktopon ajánlott” réteg

A `frontend_redesign_2026.md` 2. pontja szerint: a mobil szerkesztés **nem törik el**, de a pixel-
pontos elrendezés desktopon ajánlott (sárga info-sáv a vászon fölött: „A pontos elhelyezés
desktopon kényelmesebb”).

```
┌──────────────────────────────┐
│ [Szerkesztés] [Előnézet]     │
│ ⓘ Pontos elhelyezés: desktop │
│ ┌──────────────────────────┐ │
│ │  ┌──┐   ╱▔╲   ┏━━┓       │ │  vászon: tap = kijelöl,
│ │  └──┘  │  │  ┃2 ┃■      │ │  1 ujjas drag = mozgat,
│ │        ╲▁▁╱  ┗━━┛       │ │  jobb-alsó ■ fogantyú = méret
│ └──────────────────────────┘ │
│ ◀ Zóna 2 ▶   [↑][↓][⧉][🗑]   │  léptető + réteg + dupl. + törlés
│ ┌ Zónák ──────────────────┐  │
│ │ ① LOX-tartály   [✎][↑↓]│  │  lista-nézet = teljes értékű
│ │ ② Turbószivattyú [✎][↑↓]│  │
│ └─────────────────────────┘  │
│ ┌ Elemek ─────────────────┐  │
│ │ égéskamra → ③ ✓  [✎]    │  │  „Helyes zóna” választó (select)
│ └─────────────────────────┘  │
└──────────────────────────────┘
```

| Mobilon teljes értékű | Mobilon szűkebb (desktopon ajánlott) |
|---|---|
| elemek/zónák hozzáadása, szövegük, képük | pixel-pontos mozgatás, több-kijelölés, igazítás/elosztás |
| helyes zóna(k) kiválasztása listából | segédvonalak (csak rács-snap 2 % van) |
| rétegsorrend fel/le gombbal | élenkénti resize (csak 1 sarok-fogantyú) |
| durva mozgatás/méretezés a vásznon (tap + drag) | kapcsolat-vonalak megjelenítése |

### 7.4 Generikus `SemanticsForm` szerepe

A `behaviour`, `overallFeedback`, l10n és `tipsAndFeedback` mezők a generikus űrlapból jönnek
(„Haladó” fül, ill. az inspektor összecsukott „További …” része). Egyedi widget: a teljes
`question.task` (`widget: "dragQuestion"`) → `DragQuestionCanvasEditor`; a `dimensions` widget →
méret-fogantyú + számmezők.

---

## 8. Akadálymentesség

- Minden húzható elem `role="button"`, `aria-describedby` a `grabbablePrefix/Suffix` mintája szerint
  (i18n: „Húzható 2 / 6. Elhelyezve: 3. zóna”). Zóna: `dropzonePrefix` („3. célzóna / 5”).
- Billentyűzet (alapok 5.): Space felvesz → nyilak a *beejthető zónák között* lépnek (nem pixelesen),
  Space letesz, Esc visszavon. `aria-live` bemondja a zóna feliratát.
- A háttérkép alt-szövege a `background` mező `alt`-jából; ha hiányzik, a szerkesztő figyelmeztet.
- A tálca-mód képernyőolvasóval is előnyösebb: a lejátszó `prefers-reduced-motion` vagy képernyő-
  olvasó heurisztika nélkül is felajánlja kapcsolóként („Lista-nézet”).

---

## 9. Megvalósítás

| Komponens | Hely |
|---|---|
| `DragQuestionPlayer.tsx` | `components/h5p/players/` |
| `DragQuestionCanvasEditor.tsx` | `components/h5p/editors/` |
| `CanvasStage`, `CanvasItem`, `SnapEngine`, `LayerPanel`, `CanvasToolbar`, `InspectorPanel`, `useCanvasCoords`, `useUndoable` | `components/h5p/canvas/` (közös, 31/32/33 is) |
| `ChipTray` (tálca-mód) | `components/h5p/shared/` |
| `scoreDragQuestion()` + unit tesztek a hivatalos példákra | `components/h5p/scoring/` |

- **Függőségek:** `@dnd-kit/core` (alapok 5.), `react-zoom-pan-pinch` (MIT, fullscreen zoom —
  31/32 is használja). Resize/mozgatás: saját pointer-event kód a `CanvasItem`-ben (a
  `react-moveable` alternatíva, de a snap-motort úgyis magunk írjuk).
- **Méret: L** (lejátszó M, vászon-alapkészlet + szerkesztő L; az alapkészlet költsége itt jelentkezik).
- **Prioritás: P1** — a `h5p_support.md` 9. sorrendjében a 2.; a vászon-alapkészletet a 31 (Image
  Hotspots) előtt/vele együtt kell elkészíteni.

---

## 10. Nyitott kérdések / edge case-ek

- **em-skála ellenőrzése:** a `width·16/size.width` képletet a hivatalos `DragQuestion.js`
  forrásán kell validálni (a letöltött referencia csak a `semantics.json`); import-teszt 3 valódi
  `.h5p`-vel, pixel-összevetés a hivatalos lejátszóval.
- Tálca-mód küszöbe (0,75) — usability teszt 360 px-en; kép-elemeknél lehet, hogy elég a fullscreen.
- Átfedő zónák: ejtéskor a pointer alatti **legfelső** (legnagyobb index) zóna nyer — mint a hivatalos.
- `multiple` elem + `single` zóna + `applyPenalties`: a sok másolat büntetése kiszámíthatatlan érzés
  lehet; a szerkesztő ilyenkor info-tippet ad.
- Statikus (nem húzható) szöveg-elem tálca-módban a vásznon marad — kis képernyőn olvashatatlan
  lehet → tap = popover nagyítás.
- Háttérkép nélküli feladat: `CanvasStage` a `--color-bg-elevated` + finom pont-rács (Space témán
  csillag-rács) háttérrel.
