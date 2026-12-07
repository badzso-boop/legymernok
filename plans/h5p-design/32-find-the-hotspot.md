# 32 — Find the Hotspot (`H5P.ImageHotspotQuestion` 1.8)

> Forrás: `docs/reference/h5p/content-types/h5p-image-hotspot-question/semantics.json` · Közös
> szabályok: `00-alapok.md` · Vászon-alapkészlet: `30-drag-and-drop.md` 7.1 · Marker/zoom:
> `31-image-hotspots.md` · Vászon-widget: `imageHotspotQuestion` (`h5p_support.md` 9.).

---

## 1. Összefoglaló

Kérdés + kép; a kadét **egyszer kattint a képre** oda, ahol szerinte a válasz van. A kép
láthatatlan (vagy a megoldásnál látható) **téglalap / ellipszis alakú területeket** tartalmaz, amelyek
helyesnek vagy helytelennek vannak jelölve, saját visszajelzéssel. Pedagógiai cél: vizuális
felismerés, hiba-keresés, „mutasd meg” típusú ellenőrzés — gyors, egy-koppintásos mikro-feladat,
ideális a mobilos „doomscroll-helyettesítő” ritmushoz.

**LégyMérnök példa — „Hol a hiba?”:** egy LED-es kapcsolási rajzon a LED fordított polaritással van
bekötve; a kérdés: „Melyik alkatrész miatt nem világít a LED?”. Helyes terület: a LED; helytelen
területek saját magyarázattal (ellenállás: „Az értéke rendben, 220 Ω”; telep: „A feszültség elég”).
Változat: „Jelöld meg a rakéta tömegközéppontját!” egy rakéta-sziluetten.

---

## 2. Adatmodell

| Mező | Típus | Jelentés |
|---|---|---|
| `imageHotspotQuestion.backgroundImageSettings.backgroundImage` | image | háttérkép (kötelező) |
| `…hotspotSettings.taskDescription` | text | a kérdés |
| `…hotspotSettings.hotspot[]` | group | területek |
| `…hotspot[].userSettings.correct` | boolean | helyes terület-e (több helyes is lehet) |
| `…hotspot[].userSettings.feedbackText` | text | visszajelzés erre a területre |
| `…hotspot[].computedSettings.{x, y, width, height}` | number | **% a kép szélességéből/magasságából**, bal-felső sarok + méret |
| `…hotspot[].computedSettings.figure` | text | `"rectangle"` vagy `"circle"` (a `circle` a dobozba írt ellipszis) |
| `…hotspotSettings.noneSelectedFeedback` | text | visszajelzés, ha egyik területet sem találta el |
| `…hotspotSettings.showFeedbackAsPopup` | boolean (default true) | visszajelzés a kattintás helyén buborékban (vs. a kép alatt) |
| `…hotspotSettings.l10n.{retryText, closeText}` | text | felülírjuk az i18n-nel (alapok 8.) |
| `scoreBarLabel`, `a11yRetry` | text | a11y szövegek |

Belső modell közvetlenül a `{x, y, width, height}` % — nincs konverzió (a 30 em-problémája itt nincs).

---

## 3. Lejátszó — mobil (xs, álló)

```
┌──────────────────────────────┐
│ ←  Hol a hiba?        ▓░ 1/1 │
├──────────────────────────────┤
│ Melyik alkatrész miatt nem   │  h6, taskDescription
│ világít a LED?               │
│ ┌──────────────────────────┐ │
│ │  ┌─[220Ω]─┐              │ │
│ │ ═╧═       ▽ LED      ⤢   │ │  kép a CanvasStage-ben
│ │  │        │              │ │
│ │  └──[ 9V ]┘              │ │
│ └──────────────────────────┘ │
│ ⓘ Koppints a képre a válasz- │
│   hoz. Csípéssel nagyíthatsz.│
├──────────────────────────────┤
│  [ Kijelölés ✓ ] (inaktív)   │  ← LégyMérnök mobil-mód, ld. lent
└──────────────────────────────┘
```

**Kétlépcsős koppintás mobilon (eltérés a hivatalostól, csak UX, adat/pontozás azonos):** a hivatalos
lejátszó az **első kattintásra** azonnal értékel. Mobilon a pontatlan ujj és a pinch-zoom közbeni
véletlen tap miatt: tap → **célkereszt-jelölő** (32 px, accent, pulzál) kerül oda, mozgatható
(drag / újabb tap), majd az akció-sáv `Kijelölés ✓` gombja véglegesít. Desktopon (egér) a hivatalos
egy-kattintásos viselkedés marad. A szerkesztő `legymernok.confirmTap` kapcsolóval felülírhatja
(default: mobil = be, desktop = ki).

- Pinch-zoom (1–4×, `react-zoom-pan-pinch`) — zoom közbeni kétujjas mozdulat soha nem értékel.
- ⤢ teljes képernyő; **fekvő mobil**: kép a teljes magasságban, kérdés-szöveg felül átlátszó
  overlay-sávban (összecsukható), akció-sáv overlay (alapok 3.).
- A kattintás koordinátája a **kép-koordinátarendszerben** (%) számolódik a zoom/pan transzformáció
  visszaszámításával (`useCanvasCoords`, 30/7.1).

Értékelés után:

```
│ ┌──────────────────────────┐ │
│ │  ┌─[220Ω]─┐              │ │
│ │ ═╧═      ⬭✓ LED          │ │  eltalált terület kirajzolódik (success)
│ │  │    ╭──────────────╮   │ │  ← popup a pont mellett
│ │  └──[ │ Igen! A LED  │   │ │    (showFeedbackAsPopup)
│ └───────│ fordítva van.│───┘ │
│         ╰──────────────╯     │
├──────────────────────────────┤
│ ✓ 1/1 pont      [ Újra ]     │  FeedbackBanner + akció-sáv
└──────────────────────────────┘
```

Mobilon a popup max. szélesség 80 %, ha a kép alján lenne és nem fér ki, a `FeedbackBanner`-be kerül.

---

## 4. Lejátszó — desktop (md+)

```
┌──────────────────────────────────────────────────────────────┐
│ ←  Hol a hiba?                                      ▓░ 1/1   │
├──────────────────────────────────────────────────────────────┤
│   Melyik alkatrész miatt nem világít a LED?                  │
│   ┌──────────────────────────────────────────────────────┐   │
│   │     ┌───[220Ω]───┐                    ⌖ ← kurzor:    │   │
│   │    ═╧═           ▽ LED                  célkereszt    │   │
│   │     │            │                                    │   │
│   │     └────[ 9V ]──┘                                    │   │
│   └──────────────────────────────────────────────────────┘   │
├──────────────────────────────────────────────────────────────┤
│                         [ Újra ]                             │
└──────────────────────────────────────────────────────────────┘
```

- Kép max. 1100 px; kurzor `crosshair`. Egy kattintás = válasz (hivatalos). A területek **soha nem
  látszanak** hoverre (különben a feladat triviális) — csak értékelés után.
- `Újra` (ha engedélyezett) → állapot reset (alapok 4.2 „Újrapróbálás”).

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Tap (mobil, jelölő elhelyezése) | célkereszt: scale 0 → 1 (`spring.snap`), utána finom pulzálás; mozgatáskor `layout` követés |
| Értékelés — helyes terület | a kattintás pontjából „radar-hullám” (kör, scale 0 → 3, opacity 0.6 → 0, `duration.slow`), majd a terület alakja (téglalap/ellipszis) kirajzolódik: SVG `stroke-dashoffset` animáció 320 ms, success szín + ✓ (alapok 4.2) |
| Értékelés — helytelen terület | ugyanaz error színnel + ✕ + a jelölő rázása (alapok 4.2) |
| Értékelés — üres hely | csak a jelölő ✕ + rázás, a `noneSelectedFeedback` popupban |
| Popup | scale 0.9 → 1 + fade, transform-origin a pont felé (`base`) |
| Megoldás mutatása (LégyMérnök kiegészítés, a hivatalosban nincs külön gomb) | rossz válasz után: minden **helyes** terület szaggatott success körvonallal kirajzolódik (stagger 60 ms) |

---

## 6. Pontozás (hivatalos `H5P.ImageHotspotQuestion` logika)

- **maxScore = 1.**
- **score = 1**, ha az (első, véglegesített) kattintás egy `correct: true` területen belül van;
  egyébként 0. Több helyes terület esetén bármelyik elég.
- Találat-teszt: `rectangle` → pont a dobozban; `circle` → `((px−cx)/rx)² + ((py−cy)/ry)² ≤ 1`
  (ellipszis a dobozba írva). **Átfedésnél** a lista későbbi eleme (felül renderelt) nyer — mint a
  hivatalos DOM-alapú kattintásnál.
- A kattintás után a feladat lezárt (újabb kattintás nem módosít), `Újra` engedélyezi az újrapróbát.
- `answers`: `{ xPct, yPct, hotspotIndex | null }`.

---

## 7. Szerkesztő

A 30/7.1 `CanvasStage` + `CanvasItem` **alakzat-módban** (téglalap/ellipszis, 8 fogantyú).

### 7.1 Desktop

```
┌───────────────────────────────────────────────────────────────────────┐
│ Find the Hotspot          [Szerkesztés][Előnézet ▢📱][Haladó]    💾 ✓   │
├───────────────────────────────────────────────────────────────────────┤
│ Kérdés: [Melyik alkatrész miatt nem világít a LED?               ]    │
├───────────────────────────────────────────────┬───────────────────────┤
│ [▭ Téglalap][◯ Ellipszis] │ 👁 Kadét-nézet │ ↶↷│ TERÜLET #1            │
│ ┌───────────────────────────────────────────┐ │ ● Helyes  ○ Helytelen │
│ │   ┌─[220Ω]─┐                               │ │ Visszajelzés:         │
│ │  ═╧═    ┏━━━━━┓                            │ │ [Igen! A LED fordítva]│
│ │   │     ┃ LED ┃✓ ← zöld = helyes            │ │ Alak: ▭ / ◯           │
│ │   │     ┗━━━━━■                            │ │ x 41% y 22% w 12% h 9%│
│ │   └──┏━━━━━━┓┘                             │ ├───────────────────────┤
│ │      ┃ 9V  ✕┃ ← piros = helytelen          │ │ Üres helyre kattintás │
│ │      ┗━━━━━━┛                              │ │ visszajelzése: [____] │
│ └───────────────────────────────────────────┘ │ ☑ Popupként           │
│ Tesztkattintás: 👆 (próbáld ki a találatot)   │                       │
└───────────────────────────────────────────────┴───────────────────────┘
```

- **Rajzolás:** alakzat-gomb → húzás a képen = új terület (bal-felső → jobb-alsó); vagy toolbar-ból a
  képre húzás (hivatalos minta). Dupla kattintás = inspektor fókusz. 8 fogantyú, Shift = arányos
  (ellipszisnél kör).
- Szín-kód a szerkesztőben: helyes = success 30 % kitöltés + ✓, helytelen = error 20 % + ✕.
- **„Kadét-nézet”** (👁) kapcsoló: elrejti a területeket — a szerző látja, mennyire „megtalálható”.
- **Tesztkattintás mód:** a vásznon kattintva megmutatja, melyik terület (vagy üres) találna, és a
  visszajelzést — gyors ellenőrzés előnézet-váltás nélkül.
- Validáció: legalább 1 `correct: true` terület (különben nem teljesíthető, piros hiba); figyelmeztetés,
  ha egy helyes terület mobil-előnézetben < 44×44 px (túl nehéz eltalálni ujjal).

### 7.2 Mobil — „desktopon ajánlott” a pontos rajzolás

| Mobilon teljes értékű | Desktopon ajánlott |
|---|---|
| kérdés, visszajelzések, helyes/helytelen jelölés | pixel-pontos méretezés több fogantyúval |
| új terület: tap → alapméretű (15 %×15 %) terület a tap helyén, utána 1 sarok-fogantyú + drag | átfedő területek finom rendezése |
| területek listája, rétegsorrend fel/le, törlés | |

Mobil-vásznon a 31/7.2 nagyító-lupe működik mozgatás/méretezés közben.

### 7.3 Generikus rész

A `wizard` widget két lépését (Háttérkép → Területek) **nem** követjük külön lépésként: egy oldalon a
képfeltöltés (üres állapot: nagy „Kép feltöltése” drop-terület) és utána ugyanott a vászon. A
`SemanticsForm`-ból csak a l10n / a11y mezők jönnek a „Haladó” fülön.

---

## 8. Akadálymentesség

Ez a típus **eredendően vizuális**; a nem-vizuális alternatíva kötelező:
- **Billentyűzet-mód:** Tab a képre → a célkereszt a kép közepén jelenik meg, nyilakkal mozgatható
  (2 % lépés, Shift 10 %), Enter = véglegesítés. `aria-live` minden lépésnél: „Kép, vízszintesen
  40 %, függőlegesen 22 %”.
- **Képernyőolvasó-alternatíva (LégyMérnök kiegészítés):** ha a szerző minden területhez ad rövid
  nevet (`legymernok.areaLabels[]`, a mission-rekordban), a lejátszó felajánlja: „Válassz listából”
  → `ChoiceTile` lista a területnevekkel (+ „Egyik sem”); pontozás változatlan (a kiválasztott terület
  középpontja számít kattintásnak).
- Háttérkép alt-szöveg kötelező a szerkesztőben ehhez a típushoz.

---

## 9. Megvalósítás

| Komponens | Megjegyzés |
|---|---|
| `ImageHotspotQuestionPlayer.tsx` | `CanvasStage`, `TapMarker` (célkereszt), `AreaShape` (SVG rect/ellipse, rajzoló animáció), `FeedbackPopup` |
| `hitTest.ts` + unit tesztek | rect/ellipse, átfedés, zoom-transzformáció visszaszámítás |
| `ImageHotspotQuestionEditor.tsx` | `CanvasItem` alakzat-mód, `TestClickOverlay`, `StudentViewToggle` |

- **Függőségek:** nincs új (a 30/31 `react-zoom-pan-pinch` + canvas alapkészlet).
- **Méret: S** (ha a 30/31 vászon-alapkészlete kész; önállóan M).
- **Prioritás: P2** — a 31 és 30 után; gyors értéket ad a mobil mikro-feladatokhoz.

---

## 10. Nyitott kérdések / edge case-ek

- A mobil **kétlépcsős megerősítés** eltér a hivatalostól — UX-teszt kell, hogy nem lassítja-e túl a
  ritmust; alternatíva: azonnali értékelés, de 300 ms-os „visszavonás” ablakkal (rossz ötlet
  pontozott feladatnál, ezért nem default).
- Mennyire legyen „megbocsátó” a találat-teszt mobilon (pl. +2 % tolerancia-sáv)? A hivatalos nem
  ad toleranciát; mi sem adunk alapból, hogy az import ugyanazt az eredményt adja.
- `figure` egyéb értékei a régi tartalmakban (ha vannak) → ismeretlen alak = `rectangle` fallback + log.
- Nagyon kicsi helyes terület (< 2 % × 2 %) desktopon is frusztráló — szerkesztő-figyelmeztetés.
- Konténerben: a hivatalos library-listák közül a **Column** engedi gyermekként (a Question Set és az
  Interactive Video (33) nem) — a gyermek-player változatlanul működik, a `CanvasStage` a Column
  szélességéhez igazodik.
