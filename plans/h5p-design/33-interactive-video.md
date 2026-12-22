# 33 — Interactive Video (`H5P.InteractiveVideo` 1.28)

> Forrás: `docs/reference/h5p/content-types/h5p-interactive-video/semantics.json` · Közös szabályok:
> `00-alapok.md` (konténer-pontozás: 6.) · Vászon-alapkészlet: `30-drag-and-drop.md` 7.1 ·
> Vászon-widget: `interactiveVideo` (`h5p_support.md` 9.).

---

## 1. Összefoglaló

Videó, amelynek **adott időpontjaiban** interakciók jelennek meg a videó fölött: szöveg/kép/link/
táblázat („poszter” vagy „gomb”), beágyazott kérdések (Multiple Choice, True/False, Fill in the Blanks,
Drag and Drop, Mark the Words, Drag the Words, Single Choice Set…), ugrópontok (könyvjelzők,
`GoToQuestion`, `IVHotspot`), beküldő képernyők és a videó végén egy összefoglaló feladat. Pedagógiai
cél: a passzív videónézés aktív tanulássá alakítása — a kadétnak időközben válaszolnia kell, és
rossz válasz esetén a videó **visszaugorhat** a magyarázathoz (adaptivitás).

**LégyMérnök példa — „Statikus tűzpróba elemzése”:** 6 perces videó egy hajtómű-tesztről.
0:45 — szöveg-poszter: „Figyeld a kipufogó színét!”; 1:30 — megállás + Single Choice: „Mi okozza a
gyémánt-mintázatot (shock diamonds)?” — rossz válasznál vissza 1:05-re; 3:10 — `IVHotspot` a
turbószivattyúra, linkkel a 31-es Image Hotspots misszióra; 4:40 — Drag and Drop (30) a fázisok
sorrendjéről; vége előtt 3 mp — Summary. Áramköri változat: oszcilloszkóp-mérés videó, megállásokkal
„Mekkora a periódusidő?” (Fill in the Blanks).

---

## 2. Adatmodell

| Mező | Típus | Jelentés |
|---|---|---|
| `interactiveVideo.video.files[]` | video | források; `mime`: `video/mp4`, `video/webm` (feltöltött, több minőség) vagy `video/YouTube` (link) — a H5P.Video Vimeo/Panopto linket is ismer |
| `…video.startScreenOptions` | `{hideStartTitle, shortStartDescription, poster}` | kezdőképernyő (**YouTube-nál nem támogatott** a hivatalosban) |
| `…video.textTracks.videoTrack[]` | `{kind, label, srcLang, track(WebVTT)}` | felirat — **YouTube-nál nem** |
| `…assets.interactions[]` | group | az interakciók |
| `…interactions[].duration.{from, to}` | number (s) | láthatósági ablak |
| `…interactions[].pause` | boolean | `from`-nál a videó megáll |
| `…interactions[].displayType` | `button` / `poster` | gombként (tap → megnyílik) vagy rögtön kibontva |
| `…interactions[].buttonOnMobile` | boolean | kis képernyőn poszter helyett gomb |
| `…interactions[].label` | html | gomb-felirat / tooltip |
| `…interactions[].x, .y` | number | **% a videó-terület szélességéből/magasságából** (bal-felső sarok) |
| `…interactions[].width, .height` | number | **em**-ben (a lejátszó a videó szélességével arányosan skálázott font-size-hoz viszonyít — ld. 10.) |
| `…interactions[].action` | library | `H5P.Nil, Text, Table, Link, Image, Summary, SingleChoiceSet, MultiChoice, TrueFalse, Blanks, DragQuestion, MarkTheWords, DragText, GoToQuestion, IVHotspot, Questionnaire, FreeTextQuestion, MultiMediaChoice` |
| `…interactions[].adaptivity` | `{correct:{seekTo, allowOptOut, message, seekLabel}, wrong:{…}, requireCompletion}` | ugrás válasz alapján; `requireCompletion` = teljes pontszám nélkül nem lehet továbblépni |
| `…interactions[].visuals` | `{backgroundColor, boxShadow}` | poszter háttér |
| `…interactions[].goto` | `{type: timecode/url, time, url, visualize}` | kattintásra ugrás (Image/Text/Nil/IVHotspot esetén) |
| `…assets.bookmarks[]` | `{time, label}` | fejezetjelzők |
| `…assets.endscreens[]` | `{time, label}` | beküldő képernyők („Submit screen”) |
| `…summary.{task, displayAt}` | Summary, s | összefoglaló a vége előtt `displayAt` másodperccel |
| `override` | | `startVideoAt`, `autoplay`, `loop`, `hasNoAutoPause`, `showSolutionButton`, `retryButton`, `showBookmarksmenuOnLoad`, `showRewind10`, `preventSkippingMode` (`none`/`forward`/`both`), `deactivateSound` |

---

## 3. Lejátszó — mobil (xs, álló)

**Alapelv:** álló mobilon a videó 16:9-ben csak ~200 px magas — ráhelyezett poszterek/kérdések
olvashatatlanok. Ezért **álló módban az interakciók a videó ALATTI „interakció-sávba” kerülnek**, a
videón csak a pozíciójuknak megfelelő **kis marker-gomb** (32 px vizuális / 44 px touch) jelzi őket.
Kérdések bottom sheetben nyílnak, a videó közben látható marad (szüneteltetve).

```
┌──────────────────────────────┐
│ ←  Statikus tűzpróba  ▓▓░ 2/5│  progress = megválaszolt / pontozható
├──────────────────────────────┤
│ ┌──────────────────────────┐ │
│ │   🔥🔥   (?)          ⛶   │ │  videó 16:9; (?) = marker a x/y helyén
│ │  ▶︎ ║                    │ │  ⛶ = fullscreen
│ │ ━━━●━━━◆━━━━◆━━━★━━━━━━━ │ │  seek-bar: ◆ kérdés, ● lejátszófej,
│ │ 1:31 / 6:02    ⟲10  🔖 CC│ │  ★ beküldő képernyő; 🔖 könyvjelzők
│ └──────────────────────────┘ │
│ ┌ Most ────────────────────┐ │  INTERAKCIÓ-SÁV (aktuális ablakú elemek)
│ │ ℹ Figyeld a kipufogó     │ │  poszter → kártya; gomb → kártya-gomb
│ │   színét!                │ │
│ └──────────────────────────┘ │
│ ┌──────────────────────────┐ │
│ │ ◆ Kérdés: shock diamonds │ │
│ │   [Válaszolok →]         │ │
│ └──────────────────────────┘ │
└──────────────────────────────┘
```

Megálló (`pause: true`) kérdésnél:

```
│ ┌──────────────────────────┐ │
│ │  ▐▐ szünet (elhalványítva│ │  videó-kép 60%-ra halványul
│ └──────────────────────────┘ │
│ ╭──────────────────────────╮ │  bottom sheet (92%-ig felhúzható)
│ │ ━━   1:30 · Kérdés       │ │
│ │ Mi okozza a gyémánt-     │ │  ← a gyermek natív lejátszója
│ │ mintázatot?              │ │    (rekurzív H5PNativePlayer)
│ │ ( ) Hangrobbanás         │ │
│ │ (•) Lökéshullámok ...    │ │
│ │ [Ellenőrzés]  [Folytatás▶]│ │  Folytatás: sheet zár + play
│ ╰──────────────────────────╯ │
```

- **Fekvő mobil = automatikus fullscreen** (alapok 3.): ekkor a hivatalos elrendezés — interakciók a
  videón, a `x/y/width/height` szerint skálázva; `buttonOnMobile: true` poszterek gombként. A kérdés
  ilyenkor **jobb oldali panelben** (45 % szélesség, glass háttér) nyílik a szüneteltetett videó fölött.
- **Fullscreen technika:** Fullscreen API a *wrapper* elemen (nem a `<video>`-n, különben eltűnnének
  az overlay-ek); Androidon utána `screen.orientation.lock('landscape')`. **iPhone Safari** nem támogat
  elem-fullscreent → CSS pszeudo-fullscreen (`position: fixed; inset: 0; 100dvh`) + „Fordítsd el a
  telefont” tipp; a natív iOS videó-fullscreen **tiltva** (`playsinline`, YouTube-nál `playsinline=1`),
  mert az overlay-eket elrejtené.
- Gesztusok a videón: tap = vezérlők mutatása/elrejtése (3 s), dupla tap bal/jobb harmad = ∓10 s
  (csak ha `preventSkippingMode` engedi), marker tap = interakció megnyitása.
- A sávban az elemek `from` szerint rendezve; a már lejárt (`to` < t) kérdések egy összecsukott
  „Korábbi (2)” csoportba kerülnek, onnan visszanyithatók (a hivatalosban a lejárt interakció eltűnik —
  ez nálunk csak *könnyítés*, a pontozást nem változtatja).

---

## 4. Lejátszó — desktop (md+)

```
┌──────────────────────────────────────────────────────────────────────┐
│ ←  Statikus tűzpróba elemzése                          ▓▓▓░░░ 2/5    │
├──────────────────────────────────────────────────────────────────────┤
│ ┌──────────────────────────────────────────────────┐ ┌─ Fejezetek ──┐│
│ │                                                  │ │ 🔖 0:00 Intro ││
│ │   ┌──────────────────┐        🔥🔥                │ │ 🔖 1:05 Gyúj.││
│ │   │ ℹ Figyeld a      │                           │ │ 🔖 3:00 Mély.││
│ │   │ kipufogó színét! │            ( ? )          │ ├─ Interakciók ┤│
│ │   └──────────────────┘                           │ │ ◆ 1:30 ✓     ││
│ │ ━━━━━━━━●━━━━━◆━━━━━━━◆━━━━━━━━★━━━━━━━━━━━━━━━━ │ │ ◆ 4:40 ·     ││
│ │ ▶ ⟲10  1:31 / 6:02           🔖  CC  ⚙ 1x  🔊  ⛶ │ │ ★ 5:50 Bekül.││
│ └──────────────────────────────────────────────────┘ └──────────────┘│
└──────────────────────────────────────────────────────────────────────┘
```

- Videó max. 1100 px (az oldalpanellel együtt); az interakciók a videón (hivatalos elrendezés).
  Kérdés nyitásakor a hivatalos „dialógus a videó fölött” helyett: **videó-terület közepén, max. 80 %
  szélességű glass panel**; ha a kérdés magasabb, belső görgetés.
- Oldalpanel (`md`+): **Fejezetek** (bookmarks) és **Interakciók** listája állapottal (✓/✕/·) — ez
  a „rejtett funkciók” problémát oldja: a kadét látja, mi vár rá (alapok 1.).
- Billentyűk: Space/K play-pause, ←/→ ∓5 s (ha engedett), F fullscreen, M némítás, C felirat, B könyvjelző-menü.

### Videó-forrás kezelés (közös `VideoAdapter` interfész)

| | Feltöltött (`mp4`/`webm`) | YouTube |
|---|---|---|
| Lejátszó | natív `<video playsinline preload="metadata">`, több minőség → `⚙` választó | YouTube IFrame Player API, `controls=0, playsinline=1, rel=0`; a saját vezérlősáv vezérli |
| Időzítés | `requestAnimationFrame`-ben `currentTime` olvasás (a `timeupdate` ~250 ms pontatlan a megállásokhoz) | 100 ms-os `getCurrentTime()` poll |
| Megállítás `from`-nál | ha `t ≥ from` és előző tick `< from` → `pause()` + `currentTime = from` | ugyanaz, `seekTo(from, true)` |
| Felirat, poster, kezdőképernyő | igen (WebVTT `<track>`) | nem (hivatalos korlát; a szerkesztő elrejti ezeket a mezőket) |
| Minőség/sebesség | saját választó | `setPlaybackRate`; minőséget a YouTube dönt |

A Vimeo/Panopto forrásokat első körben a fallback iframe-lejátszó (`h5p-standalone`) kezeli (alapok 1.).

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Interakció megjelenik (`from`) | marker/poszter scale 0.8 → 1 + fade (`base`, `ease.out`); sávban a kártya felülről csúszik be (`layout`) |
| Megálló interakció | videó-kép opacity 1 → 0.6 + blur(2px) (`slow`); panel/sheet `spring.soft`; a seek-bar markere pulzál |
| Interakció eltűnik (`to`) | fade 120 ms; ha megválaszolatlan kérdés volt, a marker a seek-baron „·” állapotban marad |
| Seek-bar marker állapot | `·` szürke → `◆` accent (aktív) → ✓ success / ✕ error / ! warning (részben) |
| Adaptív ugrás | üzenet a panelben (`adaptivity.*.message`) + `seekLabel` gomb; ugráskor a lejátszófej `spring.soft`-tal csúszik a célra, a videó-kép rövid (200 ms) „rewind” elmosódást kap |
| `preventSkippingMode` blokkolt seek | a lejátszófej visszarugózik (`spring.snap`) + tooltip „Még nem nézted meg ezt a részt” |
| Beküldő képernyő (`endscreens`) | `ScoreBurst` panel a videó fölött: interakciónkénti lista (cím, pont), „Eredmény beküldése” |

---

## 6. Pontozás (hivatalos konténer-logika, alapok 6.)

- **maxScore** = Σ minden pontozható interakció `getMaxScore()`-ja (+ a Summary feladaté, ha van).
  Nem pontozható (`Text`, `Image`, `Link`, `Table`, `Nil`, `IVHotspot`, `GoToQuestion`, `Questionnaire`) → 0.
- **score** = Σ a gyermekek aktuális `getScore()`-ja; meg nem válaszolt = 0. Ugyanaz a gyermek
  többször nyitva: az utolsó állapot számít.
- **Beküldés:** a hivatalos az `endscreens` időpontban / a videó végén küldi az eredményt; nálunk is
  ekkor megy a `POST /api/h5p/{missionId}/attempts` (alapok 6.), `completed = true`.
- `requireCompletion`: amíg a gyermek nem teljes pontos, a „Folytatás” tiltott, csak `Újra` van
  (+ `wrong.seekTo`, ha van).
- `override.showSolutionButton` / `retryButton` felülírja a gyermekek beállítását.
- `answers`: `{ interactionIndex → gyermek answers }` + `watchedRanges` (a backend a `forward`
  tiltás ellenőrzésére / analitikára használhatja).

---

## 7. Szerkesztő

### 7.1 Desktop — videó-vászon + idővonal (NLE-szerű)

```
┌───────────────────────────────────────────────────────────────────────────┐
│ Interactive Video    [1 Videó][2 Interakciók][3 Összefoglaló][Haladó]  💾 ✓ │
├───────────────────────────────────────────────────────┬───────────────────┤
│ [+ℹ Szöveg][+🖼 Kép][+◆ Kérdés ▾][+⤳ Ugrás][+🔖][+★]  │ INSPEKTOR         │
│ ┌───────────────────────────────────────────────────┐ │ ◆ Single Choice   │
│ │  ┏━━━━━━━━━━━━━━━┓                                 │ │ Idő: [1:30]-[1:45]│
│ │  ┃ℹ Figyeld a    ┃■         ( ? )◀ kijelölve       │ │ ☑ Megállítás      │
│ │  ┗━━━━━━━━━━━━━━━┛                                 │ │ Megj.: ●gomb ○posz│
│ │            🔥🔥       (csak a 1:31-kor látható     │ │ ☐ gomb mobilon    │
│ │                        elemek látszanak)          │ │ ▸ Adaptivitás     │
│ └───────────────────────────────────────────────────┘ │   Helyes → [—]    │
│ ▶ 1:31.2 ◂▸ 0.1s                               zoom ─●─│   Rossz → [1:05]  │
│ ├0:00─────1:00──────2:00──────3:00──────4:00─────5:00┤│ ▸ Kérdés szerk.   │
│ 🔖 │ ▲intro    ▲gyújtás          ▲mélyfúrás          ││  (MultiChoice     │
│ ◆  │        ▐█▌ SC   ▐██▌DnD                         ││   okos szerk.)    │
│ ℹ  │  ▐████▌ szöveg            ▐██▌ hotspot          ││                   │
│ ★  │                                       ★          ││                   │
│    │            ┃ lejátszófej                         ││                   │
└────┴──────────────────────────────────────────────────┴───────────────────┘
```

- **Felső vászon** = 30/7.1 `CanvasStage` a videó képarányával; csak a lejátszófej idejében
  látható interakciók jelennek meg, mozgathatók/méretezhetők (8 fogantyú, snap, segédvonal).
  Gomb-típusú (`displayType: button`) interakció csak mozgatható.
- **Idővonal** (`TimelineEditor`): sávok típus szerint (🔖 könyvjelző, ◆ kérdés, ℹ tartalom, ★
  beküldő). Egy interakció = sáv-blokk `from`–`to`; **blokk húzása** = időben mozgat, **élek** =
  `from`/`to` igazítás; snap: lejátszófej, más blokkok élei, egész másodperc (Alt = snap ki).
  Megálló interakció blokkja bal szélén ▐ „stop” jel. Zoom: Ctrl+görgő / csúszka (5 s – teljes hossz).
- **Hozzáadás:** toolbar gomb → az interakció a *lejátszófej idejében* jön létre, default 10 s
  ablakkal, kérdésnél `pause: true`; a vászon közepén, kijelölve. Kérdés-menü: a 18 engedélyezett
  library közül a natívan támogatottak (ld. 9.) elöl, a többi „(iframe-előnézet)” címkével.
- **Gyermek-szerkesztés:** az inspektor alsó része a gyermek típus *okos szerkesztőjét* (ha van)
  vagy `SemanticsForm`-ját ágyazza be; „Megnyitás teljes nézetben” → modális, nagyobb szerkesztő.
- Billentyűk: Space play/pause, ←/→ 0,1 s (Shift 1 s), `I`/`O` = kijelölt blokk `from`/`to` a
  lejátszófejhez, Del, Ctrl+D (duplikálás a lejátszófejhez), Ctrl+Z/Y (30/7.1 `useUndoable`).
- **Validáció:** `to` > videó-hossz; `adaptivity.seekTo` a videón kívül; megálló interakciók 1 s-on
  belül egymás után (zavaró); Summary `displayAt` ütközik egy beküldő képernyővel.
- **Videó-lépés (1):** YouTube-link mező (azonnali előnézet, hossz lekérése az IFrame API-ból) vagy
  feltöltés (progress, több minőség); YouTube esetén a felirat/poster/kezdőképernyő mezők elrejtve
  magyarázattal.

### 7.2 Mobil — lista-alapú, a pontos időzítés/elhelyezés „desktopon ajánlott”

```
┌──────────────────────────────┐
│ [Szerkesztés] [Előnézet]     │
│ ⓘ Idővonal és elhelyezés:    │
│   desktopon kényelmesebb     │
│ ┌──────────────────────────┐ │
│ │ videó        ( ? )       │ │  tap egy markerre = kijelöl,
│ └──────────────────────────┘ │  drag = durva mozgatás
│ ━━━━━●━━━◆━━━━◆━━━★━━━━━━━━  │  seek-bar markerekkel (tap = ugrás)
│ ◂0.1 ◂1s  1:31.2  1s▸ 0.1▸   │  pontos léptetés
│ [ + Interakció itt (1:31) ]  │
│ ┌ Interakciók (idő szerint)┐ │
│ │ ℹ 0:45–0:55 Kipufogó [✎] │ │
│ │ ◆ 1:30–1:45 ⏸ SC    [✎] │ │  ✎ → teljes képernyős űrlap:
│ │ ◆ 4:40–5:00 ⏸ DnD   [✎] │ │  idő: [⇤ lejátszófejből] gombok,
│ │ ★ 5:50 Beküldés     [✎] │ │  típus-szerkesztő, pozíció-tap
│ └──────────────────────────┘ │
└──────────────────────────────┘
```

| Mobilon teljes értékű | Desktopon ajánlott |
|---|---|
| videó megadása (YouTube-link / feltöltés), interakció hozzáadása a lejátszófejhez | idővonal-blokkok húzása, élek finomhangolása, zoom |
| `from`/`to` beállítása „lejátszófejből” gombokkal + léptetőkkel | interakció méretezése a videón |
| kérdés tartalmának szerkesztése (gyermek okos szerkesztő / űrlap) | több interakció egyidejű igazítása |
| könyvjelzők, beküldő képernyők, megállítás, adaptivitás | DnD-gyermek (30) vászon-szerkesztése (ott is desktop-ajánlott) |

### 7.3 Generikus rész

`override`, `l10n`, `textTracks`, `startScreenOptions`, `summary` a `SemanticsForm`-ból. Egyedi widget:
`assets` (`widget: "interactiveVideo"`) → `InteractiveVideoEditor`; `duration` és `timecode`
widgetek → `TimecodeField` (`M:SS.s` maszk + „lejátszófejből” gomb) — ezek a generikus rendererben is
újrahasznosíthatók.

---

## 8. Akadálymentesség

- A saját vezérlősáv teljes billentyűzetes kezelése (ld. 4.), `aria-valuetext` a seek-baron
  („1 perc 31 másodperc / 6 perc 2 másodperc”), markerek fókuszálhatók („Kérdés, 1:30”).
- Megálló interakció nyitásakor a fókusz a panel első elemére ugrik, `aria-live`: „A videó megállt:
  kérdés”. Zárás után a fókusz vissza a lejátszó gombra.
- Felirat (WebVTT) feltöltött videónál; YouTube-nál a YouTube saját feliratai (`cc_load_policy`)
  — a szerkesztő jelzi, hogy saját felirat nem adható.
- **Hosszabb gondolkodási idő:** megálló interakciónál a videó sosem indul magától; `hasNoAutoPause`
  ellenére a kadét bármikor megállíthatja. `deactivateSound` mellett is látható felirat-ajánlás.
- Az interakció-lista (oldalpanel / „Korábbi”) teljes alternatív navigációt ad a videó-időzítés nélkül.

---

## 9. Megvalósítás

| Komponens | Megjegyzés |
|---|---|
| `InteractiveVideoPlayer.tsx` | állapotgép (`playing / paused-by-interaction / seeking / ended / submit-screen`) |
| `VideoAdapter` (`Html5VideoAdapter`, `YouTubeAdapter`) | `components/h5p/video/` — a `H5P.Video` (és a 34 Branching) natív lejátszója is ezt használja |
| `VideoControls`, `SeekBarWithMarkers`, `InteractionLane` (mobil sáv), `InteractionOverlay` | |
| `useInteractionScheduler` | aktív interakciók számítása, megállás, `preventSkippingMode`, watched ranges — unit tesztelve |
| `InteractiveVideoEditor.tsx`, `TimelineEditor`, `TimecodeField` | a 30/7.1 vászon-alapkészletre épül |

- **Függőségek:** YouTube IFrame API (script-betöltés, nincs npm-csomag szükséglet); a `react-player`
  (MIT) alternatíva, de a pontos megállás/rAF-poll miatt saját adapter javasolt. Gyermek-típusok:
  natív lejátszó, ha van, különben fallback iframe (alapok 1.) — az IV-t ezért érdemes a 30-as DnD és
  a gyakori kérdés-típusok natív lejátszói *után* elkezdeni.
- **Méret: XL** (lejátszó L: két videó-adapter, állapotgép, mobil sáv-elrendezés, fullscreen-kezelés;
  szerkesztő L: idővonal + vászon + beágyazott gyermek-szerkesztők).
- **Prioritás: P2** — a `h5p_support.md` 9. sorrendben a 3.; előfeltétel: 30 (vászon-alapkészlet) és
  legalább MultiChoice / TrueFalse / Blanks natív lejátszója.

---

## 10. Nyitott kérdések / edge case-ek

- **em-alap ellenőrzése:** az IV a font-size-t a videó szélességéhez skálázza — a pontos referencia-
  szélességet (és hogy azonos-e a DragQuestion-éval, 30/10.) a hivatalos `interactive-video.js`
  forrásán kell validálni; import-teszt pixel-összevetéssel.
- YouTube `controls=0` + saját vezérlők: a YouTube ÁSZF-nek való megfelelés (logó, „Watch on YouTube”)
  ellenőrzendő; ha kell, `controls=1` és a mi markereink csak az alsó sávban jelennek meg.
- Feltöltött videók mérete/tárolása: backend méretkorlát, transzkódolás (`ffmpeg` → 720p mp4 + webm,
  poster-kép generálás) — szerver-erőforrás kérdés, a homelab szerveren óvatosan (külön feladat).
- iOS alacsony energia mód / autoplay-tiltás: `autoplay` csak némítva működik → a lejátszó „Koppints a
  lejátszáshoz” overlay-t mutat.
- Gyors seek egy megálló interakción át: a hivatalos *nem* áll meg átugrott interakción — mi sem, de a
  kihagyott kérdés a „Korábbi” listában ott marad (pontozás változatlan).
- Interakció `to` után a sheet nyitva van (kadét éppen válaszol): nem zárjuk be automatikusan.
- `loop` + beküldő képernyő: a beküldés csak egyszer történik meg körönként.
