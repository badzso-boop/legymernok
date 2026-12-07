# 31 — Image Hotspots (`H5P.ImageHotspots` 1.11)

> Forrás: `docs/reference/h5p/content-types/h5p-image-hotspots/semantics.json` · Közös szabályok:
> `00-alapok.md` · Vászon-alapkészlet: `30-drag-and-drop.md` 7.1 · Vászon-widget:
> `imageCoordinateSelector` (`h5p_support.md` 9.).

---

## 1. Összefoglaló

Egy kép, rajta **pontszerű hotspotok** (ikon / saját kép / sorszám); a hotspotra koppintva egy
**felugró panel** nyílik szöveggel, képpel, videóval vagy hanggal. Nem kérdés-típus — felfedező,
magyarázó tartalom (CONTENT-misszió jellegű). Pedagógiai cél: egy összetett ábra részeinek
önálló, saját tempójú felfedezése, mielőtt a kadét egy Drag and Drop (30) vagy Find the Hotspot (32)
feladattal visszakérdezve gyakorol.

**LégyMérnök példa — „Ismerd meg a Saturn V első fokozatát”:** a hajtóműblokk fotóján 7 hotspot
(F-1 hajtómű, turbószivattyú, gázgenerátor kipufogó, LOX-vezeték, kardáncsukló, hőpajzs, hajtóanyag-
szelep); mindegyik panelben 2–3 mondat + egy rövid videó a gyújtásról. Áramköri változat: egy
NYÁK-fotón az alkatrészek (feszültségszabályzó, kvarc, MCU, szűrőkondenzátor) magyarázata.

---

## 2. Adatmodell

| Mező | Típus | Jelentés |
|---|---|---|
| `image` | image | háttérkép (kötelező); `width`/`height` a fájl-metaadatból → képarány |
| `backgroundImageAltText` | text | alt-szöveg |
| `globalIconType` | `icon` / `image` / `numbers` | minden hotspot alapértelmezett megjelenése |
| `globalIcon` | `plus`, `minus`, `times`, `check`, `question`, `info`, `exclamation` | előre definiált ikon |
| `globalIconImage` | image | saját ikon (75×75 ajánlott) |
| `globalColor` | text (`#981d99`) | hotspot-szín |
| `hotspots[]` (min 1) | group | |
| `…position.{x, y}` | number | **% a kép szélességéből / magasságából** |
| `…position.legacyPositioning` | boolean | `true`: a régi formátum, x/y az ikon **bal-felső sarka**; hiányzik/`false`: az ikon **középpontja** |
| `…hotspotIconType` | `default` / `icon` / `image` | felülírja a globálisat |
| `…hotspotIcon`, `…hotspotIconImage`, `…hotspotColor` | | hotspot-szintű felülírás |
| `…alwaysFullscreen` | boolean | a panel a teljes képet takarja (nagy tartalomhoz) |
| `…header` | text | panel címe (a11y-hoz is) |
| `…content[]` | library | `H5P.Text 1.1`, `H5P.Video 1.6`, `H5P.Image 1.1`, `H5P.Audio 1.5` — rekurzív `H5PNativePlayer` |

Belső modell: minden hotspot `{ xPct, yPct }` **középpontra normalizálva** (legacy esetén
betöltéskor átszámolva a névleges ikonmérettel; mentéskor `legacyPositioning: false`-ként írjuk vissza
— a hivatalos lejátszó ezt is helyesen kezeli).

---

## 3. Lejátszó — mobil (xs, álló)

A kép a `CanvasStage`-ben (30/7.1), teljes szélességben, `max-height: 50vh` korlát nélkül (a hotspotok
miatt a teljes kép kell; ha nagyon álló kép, `max-height: 70vh` és középre igazítva).
Hotspot-ikon **fix 44 px** érintési mérettel (vizuálisan 32 px kör + 6 px láthatatlan padding) — nem
skálázódik a képpel, így kis képen is koppintható.

```
┌──────────────────────────────┐
│ ←  Saturn V – 1. fokozat 3/7 │  progress = megnyitott / összes
├──────────────────────────────┤
│ ┌──────────────────────────┐ │
│ │   ▲      (+)             │ │  (+) = hotspot, pulzáló gyűrű
│ │  ╱ ╲          (✓)        │ │  (✓) = már megnyitott (halványabb)
│ │ │   │  (+)               │ │
│ │ │F-1│         (+)    ⤢   │ │
│ │  ╲▁╱    (✓)              │ │
│ └──────────────────────────┘ │
│ Koppints a pontokra! ◉◉◉○○○○ │  mini-pontsor: mely hotspotok láttad
├──────────────────────────────┤
│ ╭──────────────────────────╮ │  ← BOTTOM SHEET (mobil panel)
│ │ ━━  F-1 hajtómű      ✕   │ │    húzható fogantyú, swipe-down zár
│ │ 6,7 MN tolóerő, RP-1/LOX │ │
│ │ ┌──────────────────────┐ │ │
│ │ │ ▶ videó (16:9)       │ │ │
│ │ └──────────────────────┘ │ │
│ │  ‹ Előző     Következő › │ │  lapozás a hotspotok között
│ ╰──────────────────────────╯ │
└──────────────────────────────┘
```

- **Panel mobilon = bottom sheet** (nem a hotspot mellé nyíló buborék, mint a hivatalosban — az
  360 px-en mindig kilógna). Két magasság: 50 % (alap) és 92 % (felhúzva / `alwaysFullscreen` = rögtön 92 %).
  A kép a sheet fölött marad, a nyitott hotspot accent gyűrűvel kiemelve, a kép automatikusan úgy
  görget, hogy a hotspot látszódjon.
- **‹ Előző / Következő ›** a sheetben: a hotspotok olvasási sorrendben (fentről le, balról jobbra;
  a `numbers` ikontípusnál a sorszám szerint) — így a kadét „végigvezetett túrát” is tehet.
- **Pinch-zoom** a képen közvetlenül is (`react-zoom-pan-pinch`, 1–4×); zoomolt állapotban az ikonok
  mérete állandó marad (inverz skála), a hotspot-pozíciók a képpel együtt mozognak.
- ⤢ → teljes képernyő (fekvő tájolás javasolt; iOS-en CSS pszeudo-fullscreen). **Fekvő mobil:**
  a panel bal/jobb oldali **oldalsáv** lesz (40 % szélesség), a kép a maradék területen.
- Ha a hotspot-tartalom videó: a sheet felhúzódik 92 %-ra, a videó inline (`playsinline`) játszik;
  a sheet zárásakor a videó/hang megáll.

---

## 4. Lejátszó — desktop (md+)

```
┌────────────────────────────────────────────────────────────────────┐
│ ←  Saturn V – 1. fokozat                               ▓▓▓░░░░ 3/7 │
├────────────────────────────────────────────────────────────────────┤
│ ┌──────────────────────────────────────┐ ╭──────────────────────╮  │
│ │      ▲         (+)                   │ │ F-1 hajtómű       ✕  │  │
│ │     ╱ ╲              (✓)             │ │ 6,7 MN tolóerő ...   │  │
│ │    │   │ ◉──────────────────────────▶│ │ ┌──────────────────┐ │  │
│ │    │F-1│              (+)            │ │ │ ▶ videó          │ │  │
│ │     ╲▁╱      (✓)                     │ │ └──────────────────┘ │  │
│ └──────────────────────────────────────┘ │ ‹ Előző  Következő › │  │
│                                          ╰──────────────────────╯  │
└────────────────────────────────────────────────────────────────────┘
```

- Kép max. 1100 px (alapok 3.). Panel **popover a hotspot mellett** (hivatalos viselkedés), a kép
  azon oldalán, ahol több hely van; ha a kép < 700 px széles, **jobb oldali dokkolt panel** (ld.
  wireframe), vékony összekötő vonallal (SVG, accent, 1 px) a hotspothoz.
- `alwaysFullscreen` → a panel a teljes kép-területet fedi (blur(12px) hátterű glass panel).
- Hover a hotspoton: tooltip a `header`-rel (vagy `untitledHotspotLabel`), scale 1.1 (`fast`).

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Betöltés | hotspotok stagger 40 ms-mal pop-in (scale 0 → 1, `spring.snap`) |
| Meg nem nyitott hotspot | lassú pulzáló gyűrű (2,4 s periódus, opacity 0.6 → 0, scale 1 → 1.8); Space témán halvány csillag-csillogás; reduced-motion: statikus kettős gyűrű |
| Megnyitás | ikon `+` → `×` forgás 45° (`fast`); bottom sheet `spring.soft` alulról; desktop popover scale 0.92 → 1 + fade (`base`), transform-origin a hotspot felé |
| Megnyitott (látott) | ikon kitöltése halványul (opacity 0.7), kis ✓ jelvény a jobb felső sarkon |
| Minden hotspot megnyitva | `ScoreBurst` **light** változata: nincs pontszám, csak „Felfedezve! +XP” felirat és `ProgressRing` kitöltés (alapok 4.2 „Feladat kész”) |

Visszajelzés helyes/hibás nincs (nem kérdés-típus).

---

## 6. Pontozás

A hivatalos `H5P.ImageHotspots` **nem pontoz** (nincs `getScore`/`getMaxScore`). Egységes eredmény
(alapok 6.): `{ score: 0, maxScore: 0, completed, success: completed }`.

- **LégyMérnök kiegészítés** (a mission-rekord `legymernok` kulcsa alatt, NEM a `content.json`-ban):
  `completionRule: "all-opened" | "any" | "manual"` — default `all-opened` (minden hotspot panelje
  legalább egyszer megnyitva), `manual` esetén „Kész” gomb az akció-sávban. XP = teljes baseXP
  teljesítéskor (nincs arányosítás).
- Konténerben (pl. Branching Scenario, 34) a `completed` jel számít a „továbblépés” engedélyezéséhez.

---

## 7. Szerkesztő

A `CanvasStage` + `CanvasItem` **pont-módban** (nincs resize, csak pozíció) — a
`imageCoordinateSelector` widget saját megvalósítása.

### 7.1 Desktop

```
┌───────────────────────────────────────────────────────────────────────┐
│ Image Hotspots           [Szerkesztés][Előnézet ▢📱][Haladó]     💾 ✓   │
├────────────┬──────────────────────────────────────┬───────────────────┤
│ HOTSPOTOK  │ [+ Hotspot] │ Ikon: (+)▾ │ Szín ■ │ ↶↷ │ HOTSPOT #3       │
│ ① F-1    ↑↓│ ┌──────────────────────────────────┐ │ Cím: [F-1 hajt.] │
│ ② Turbó  ↑↓│ │   ▲      (2)                     │ │ Ikon: ○alap ●egyéni│
│ ③ Gázgen ◀ │ │  ╱ ╲          (5)                │ │  (+)(-)(×)(✓)(?)(i)│
│ ④ LOX    ↑↓│ │ │   │  ⟨3⟩ ← kijelölve, húzható  │ │ Szín: ■ #22d3ee   │
│ ⑤ Kardán ↑↓│ │ │F-1│         (4)                │ │ ☐ teljes képes    │
│ ⑥ Hőpajzs  │ │  ╲▁╱    (1)                      │ │ Tartalom:         │
│            │ └──────────────────────────────────┘ │ [Szöveg ✎][Videó ✎]│
│ [+ Új]     │ x: 34,2 %  y: 61,0 %   rács: ki ▾    │ [+ Szöveg|Kép|Videó|Hang]│
└────────────┴──────────────────────────────────────┴───────────────────┘
```

- **Hozzáadás:** toolbar gomb → „célzó” kurzor, kattintás a képre = új hotspot ott; vagy dupla
  kattintás bárhol a képen. Az új hotspot rögtön kijelölt, az inspektor a `header` mezőn fókuszál.
- **Mozgatás:** drag (30/7.1 snap: alapból kikapcsolt rács, de segédvonal más hotspotok x/y-jához).
  Nyilak 0,5 %, Shift 5 %. Pozíció számmezőben is szerkeszthető.
- **Lista ↔ vászon szinkron:** hover a listában = pulzál a vásznon és fordítva. A lista sorrendje =
  `hotspots[]` sorrend (fel/le gombok); `numbers` ikontípusnál ez a látható sorszám is.
- Tartalom-szerkesztés: az inspektorban a `content[]` lista, minden elem a saját (rekurzív)
  `SemanticsForm`-jával; a videó/kép feltöltés a közös médiamezővel.
- Ütközés-figyelmeztetés: ha két hotspot középpontja mobil-előnézetben < 44 px-re esik → narancs
  jelvény mindkettőn („mobilon nehezen koppintható”).

### 7.2 Mobil — itt **teljes értékű** a szerkesztés

A pont-elhelyezés tap-pel természetes, ezért ez a típus mobilon is teljes értékű (nincs „desktopon
ajánlott” sáv).

```
┌──────────────────────────────┐
│ [Szerkesztés] [Előnézet]     │
│ ┌──────────────────────────┐ │  tap üres helyre: „Új hotspot ide?”
│ │  ▲    (2)       (5)      │ │  mini-gomb (nem rögtön, hogy a véletlen
│ │ │F│  ⟨3⟩      (4)        │ │  tap ne hozzon létre)
│ └──────────────────────────┘ │
│ ⟨3⟩ Gázgenerátor  [Mozgat ✥] │  „Mozgat”: a hotspot a képpel együtt
│ ┌ Tulajdonságok ──────────┐  │  pinch-zoomolható, drag pontos helyre,
│ │ Cím [___________]       │  │  nagyító-lupe az ujj fölött (2×)
│ │ Ikon (+)▾  Szín ■       │  │
│ │ Tartalom: Szöveg ✎ +    │  │
│ └─────────────────────────┘  │
│ ① ② ③ ④ ⑤ ⑥   [↑][↓][🗑]     │
└──────────────────────────────┘
```

- **Nagyító-lupe** (64 px kör, 2×) az ujj fölött 72 px-rel húzás közben — az ujj takarása ellen.

### 7.3 Generikus rész

A globális ikon/szín beállítások, l10n és `alwaysFullscreen` a `SemanticsForm`-ból; egyedi widget
csak a `position` (`imageCoordinateSelector`) és a hotspot-lista vászon-nézete.

---

## 8. Akadálymentesség

- Hotspot = `<button aria-label="{header || untitledHotspotLabel}{, containsAudioVideoLabel}">`,
  Tab-sorrend az olvasási sorrend (ld. 3.). Enter/Space nyit, Esc zár és a fókusz visszatér a hotspotra.
- Panel: `role="dialog" aria-modal` (mobil sheet és desktop popover is), fókusz-csapda,
  `closeButtonLabel` a ✕ gombon.
- **Lista-alternatíva:** a kép alatt összecsukható „Összes pont listában” — minden hotspot cím +
  tartalom akkordeonként (képernyőolvasónak és kis képernyőn is hasznos).
- Ikon-színek: a szerkesztő ellenőrzi a hotspot-szín és a kép átlagszíne közti kontrasztot a pont
  környezetében (≥ 3:1), ha nem éri el, fehér/sötét körvonalat kap.

---

## 9. Megvalósítás

| Komponens | Megjegyzés |
|---|---|
| `ImageHotspotsPlayer.tsx` | `CanvasStage` + `HotspotMarker` + `HotspotPanel` (sheet / popover / docked) |
| `HotspotMarker` | `components/h5p/canvas/` — közös a 32-vel és a 33 `IVHotspot`-jával |
| `ImageHotspotsEditor.tsx` | pont-mód `CanvasItem`, `MagnifierLoupe` (mobil) |
| `legacyPositioning` konverter + teszt | `components/h5p/canvas/coords.ts` |

- **Függőségek:** `react-zoom-pan-pinch` (30-cal közös), MUI `SwipeableDrawer` a bottom sheethez.
- **Méret: M** (a vászon-alapkészlet a 30-ban számolva; ha ez épül elsőként, az alapkészlet egy
  része — `CanvasStage`, `useCanvasCoords`, pont-mód — ide kerül, így **M→L**).
- **Prioritás: P1** — a `h5p_support.md` 9. pont sorrendjében az **első** vászon-widget: a legkisebb
  kockázatú, és a CONTENT-missziók gazdagításával azonnal érték.

---

## 10. Nyitott kérdések / edge case-ek

- **`legacyPositioning` pontos átszámítása** (ikonméret a régi verzióban) — import-teszt régi
  `.h5p`-vel; ha bizonytalan, a legacy adatot változatlanul hagyjuk és a lejátszó kezeli mindkét módot.
- Nagyon nagy kép (pl. 6000 px NYÁK-fotó): a backend thumbnail/`srcset` generálása kell, különben
  mobilon lassú. Zoomnál a nagy felbontású forrás lazy betöltése.
- Sok (> 15) hotspot mobilon: zsúfolt — a lejátszó 360 px alatt automatikusan sorszám-ikonokra
  vált és felajánlja a lista-nézetet.
- Panelben lévő videó + `alwaysFullscreen` + fekvő tájolás → a videó saját fullscreenje vs. a mi
  pszeudo-fullscreenünk ütközése iOS-en (tesztelendő).
- A `completionRule` mező szerkesztése a misszió-alapadatoknál (nem a H5P szerkesztőben).
