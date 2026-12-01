# 34 — Branching Scenario (`H5P.BranchingScenario` 1.11)

> Forrás: `docs/reference/h5p/content-types/h5p-branching-scenario/semantics.json` · Közös szabályok:
> `00-alapok.md` (konténer-pontozás: 6.) · Gyermek-típusok: `31-image-hotspots.md`,
> `33-interactive-video.md` · Vászon-widget: `branchingScenario` (döntési fa, `h5p_support.md` 9.).

---

## 1. Összefoglaló

Elágazó forgatókönyv: tartalom-csomópontok (szöveg, kép, videó, Image Hotspots, Interactive Video,
Course Presentation) és **elágazó kérdések** (`H5P.BranchingQuestion`) irányított gráfja. A kadét
döntései határozzák meg, melyik csomópont jön, és melyik **befejezés** (end scenario) érhető el.
Pedagógiai cél: döntéshozatal következményekkel, hibaelhárítási gondolkodás, szimuláció — a
„mi történik, ha…” mérnöki kérdésekre.

**LégyMérnök példa — „Vészhelyzet a startállásban”:** visszaszámlálás T−30 s-nál nyomásesés a
LOX-tartályban. Csomópontok: videó a telemetriáról → kérdés: „Mit teszel?” (*Start leállítása* /
*Szelep-újraindítás* / *Folytatás*) → mindegyik ágon újabb kép/szöveg + kérdés → befejezések:
„Biztonságos abort (+10)”, „Sikeres start késéssel (+8)”, „Tartályszakadás (0)”. Áramköri változat:
„Hibakeresés egy tápegységen” — mérési lépések választása, rossz mérési sorrend kerülőúthoz vezet
(hurok vissza egy korábbi csomópontra).

---

## 2. Adatmodell

| Mező | Típus | Jelentés |
|---|---|---|
| `branchingScenario.title` | text | cím |
| `…startScreen.{startScreenTitle, startScreenSubtitle, startScreenImage, startScreenAltText}` | | kezdőképernyő |
| `…endScreens[]` | `{endScreenTitle, endScreenSubtitle, endScreenImage, endScreenScore, contentId}` | **alapértelmezett** befejezés (`contentId` max 0 → gyakorlatilag `-1`); `endScreenScore` statikus pontnál |
| `…content[]` (min 1) | group | a gráf csomópontjai; **csomópont-azonosító = tömb-index** (0 = kezdő) |
| `…content[].type` | library | `H5P.BranchingQuestion 1.0`, `CoursePresentation 1.27`, `AdvancedText 1.1`, `Image 1.1`, `ImageHotspots 1.11`, `InteractiveVideo 1.28`, `Video 1.6` |
| `…content[].nextContentId` | number | következő csomópont indexe; **`-1` = befejezés**; kérdés-csomópontnál nem használt |
| BranchingQuestion `params.branchingQuestion` | `{question, alternatives[]}` | minden `alternatives[i]` = `{text, nextContentId, feedback{title, subtitle, image, endScreenScore}}` (a `H5P.BranchingQuestion` library semantics-a nincs a letöltött referenciában — ld. 10.) |
| `…content[].feedback` | `{title, subtitle, image, endScreenScore}` | ha `nextContentId = -1`: ez lesz az **egyedi befejező képernyő**; különben köztes visszajelzés |
| `…content[].showContentTitle` | boolean | cím a felső sávban |
| `…content[].forceContentFinished` | `useBehavioural`/`enabled`/`disabled` | „csak befejezés után tovább” felülírás |
| `…content[].contentBehaviour` | ugyanaz | „vissza” navigáció felülírás |
| `…scoringOptionGroup.scoringOption` | `static-end-score` / `dynamic-score` / `no-score` (default) | ld. 6. |
| `…scoringOptionGroup.includeInteractionsScores` | boolean (default true) | gyermek-feladatok pontjai is számítanak |
| `…behaviour` | `enableBackwardsNavigation`, `forceContentFinished`, `randomizeBranchingQuestions` | |

**Gráf-modell (belső):** `nodes = content.map((c, i) => ({ id: i, kind: question|content }))`,
`edges` = `nextContentId` ill. `alternatives[].nextContentId`; `-1` → virtuális `END(i[,alt])` csomópont
(egyedi befejezés, ha van `feedback`, különben az `endScreens[0]`). **Hurkok megengedettek**
(`nextContentId` mutathat korábbi indexre). Csomópont-pozíció a `content.json`-ban **nincs** → ld. 7.1.

---

## 3. Lejátszó — mobil (xs, álló)

Egy csomópont = egy teljes képernyős „jelenet”; a gyermek a rekurzív `H5PNativePlayer`-rel fut.

```
┌──────────────────────────────┐      ┌──────────────────────────────┐
│ ←  Vészhelyzet   ●●●○ út: 3  │      │ ←  Vészhelyzet   ●●●● út: 4  │
├──────────────────────────────┤      ├──────────────────────────────┤
│ T−30 s · Telemetria          │      │ ⚠ Mit teszel?                │
│ ┌──────────────────────────┐ │      │ A LOX-nyomás 3 bar alá esett.│
│ │ ▶ videó (H5P.Video / IV) │ │      │ ┌──────────────────────────┐ │
│ └──────────────────────────┘ │      │ │ 🛑 Start leállítása       │ │  ChoiceTile,
│ A LOX-nyomás esik...         │      │ └──────────────────────────┘ │  teljes szél.,
│                              │      │ ┌──────────────────────────┐ │  ≥ 56 px
│                              │      │ │ 🔧 Szelep-újraindítás     │ │
│                              │      │ └──────────────────────────┘ │
│                              │      │ ┌──────────────────────────┐ │
│                              │      │ │ 🚀 Folytatás              │ │
├──────────────────────────────┤      ├──────────────────────────────┤
│ [‹ Vissza]        [Tovább ›] │      │ [‹ Vissza]                   │
└──────────────────────────────┘      └──────────────────────────────┘
      tartalom-csomópont                     elágazó kérdés
```

- **Fejléc-progress:** gráfnál nincs fix „x/N” → **útvonal-pöttyök** (megtett lépések; az aktuális
  pulzál) + „út: N” számláló; tap → „Megtett út” lap (breadcrumb lista: csomópont-címek és a választott
  válaszok), ahonnan — ha `enableBackwardsNavigation` / `contentBehaviour` engedi — vissza lehet lépni.
- **„Tovább ›”** tartalom-csomópontnál; `forceContentFinished` (effektív értéke) esetén tiltott, amíg
  a gyermek `completed` jelet nem küld (videó végig, IV beküldve, CP utolsó dia) — tiltva tooltip:
  „Előbb nézd végig”.
- Kérdés-csomópont: a választás **azonnal** továbblép (nincs „Ellenőrzés”); ha az alternatívának van
  `feedback`-je (és nem befejezés), köztes **visszajelzés-képernyő** jön (cím, szöveg, kép), „Tovább”.
- `randomizeBranchingQuestions` → a válaszlehetőségek sorrendje keverve (a hivatalos leírás szerint).
- **Fekvő mobil:** videó/IV gyermeknél a 33-as fullscreen-szabály érvényes; kérdés-csomópontnál 2
  oszlopos `ChoiceTile` rács.
- Befejezés: teljes képernyős `ScoreBurst` (alapok 4.2) a befejezés címével/képével, pontszámmal (ha
  van pontozás), „Megtett út” összefoglalóval és `Újrakezdés` gombbal.

---

## 4. Lejátszó — desktop (md+)

```
┌──────────────────────────────────────────────────────────────────────┐
│ ←  Vészhelyzet a startállásban                         út: 4 lépés   │
├───────────────────┬──────────────────────────────────────────────────┤
│ MEGTETT ÚT        │  ⚠ Mit teszel?                                   │
│ ● Telemetria      │  A LOX-nyomás 3 bar alá esett T−30 s-nál.        │
│ │                 │  ┌───────────────────┐ ┌───────────────────┐     │
│ ● Riasztás        │  │ 🛑 Start leállítás │ │ 🔧 Szelep-újraind. │     │
│ │  ↳ „Ellenőrzés” │  └───────────────────┘ └───────────────────┘     │
│ ● Nyomásmérő      │  ┌───────────────────┐                           │
│ │                 │  │ 🚀 Folytatás       │                           │
│ ◉ Mit teszel?     │  └───────────────────┘                           │
│ ┆ ?               │                                                  │
├───────────────────┴──────────────────────────────────────────────────┤
│ [‹ Vissza]                                                           │
└──────────────────────────────────────────────────────────────────────┘
```

- Tartalom max. 760 px (szöveges/kérdés) vagy 1100 px (videó/IV/CP gyermek) (alapok 3.); bal oldalon
  „Megtett út” idővonal-panel (md+), kattintható visszalépéshez (ha engedett).
- Billentyűk: 1–9 = válasz kiválasztása kérdés-csomópontnál, Enter = Tovább, Backspace = Vissza (ha engedett).
- A gráf **nem** látható a kadétnak (spoiler lenne) — csak a megtett út. Újrajátszáskor a már
  bejárt befejezések „Felfedezett befejezések: 2/3” jelvényként megjelennek (LégyMérnök gamifikáció,
  a mission-rekord `legymernok` kulcsában tárolva, nem a `content.json`-ban).

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Csomópont-váltás előre | kimenő jelenet: opacity 1 → 0 + x 0 → −24 px; bejövő: x 24 → 0 (`slow`, `ease.inOut`); Space témán a `WarpTransition` rövid (400 ms) változata |
| Visszalépés | ugyanaz tükrözve (x +24 → 0) |
| Válasz kiválasztása | a választott csempe accent + scale 0.97 → 1 (alapok 4.2), a többi fade-out 120 ms, majd jelenetváltás — helyes/hibás jelölés **nincs** (a döntésnek nincs „helyes” színe, csak következménye) |
| Útvonal-pötty hozzáadása | új pötty scale 0 → 1 `spring.snap`, összekötő vonal kirajzolódik (`base`) |
| Köztes visszajelzés | kártya `spring.soft`-tal felúszik, kép fade-in |
| Befejezés | `ScoreBurst`; `endScreenScore` = max → konfetti-csillagok; 0 pont → tompított változat (nincs konfetti), a szöveg a befejezés saját `subtitle`-je |

---

## 6. Pontozás (hivatalos `H5P.BranchingScenario` logika)

| `scoringOption` | score | maxScore |
|---|---|---|
| `no-score` (default) | 0 | 0 → csak `completed` (befejezés elérve); XP teljesítésért |
| `static-end-score` | az elért befejezés `endScreenScore`-ja (egyedi `feedback.endScreenScore` vagy az `endScreens[0]`-é) | az összes befejezés közül a legnagyobb `endScreenScore` |
| `dynamic-score` | Σ a bejárt út során választott alternatívák / bejárt csomópontok `feedback.endScreenScore`-ja **+**, ha `includeInteractionsScores`, Σ a gyermek-feladatok `getScore()`-ja | a legnagyobb pontú út összege (gyermek-maxokkal együtt, ha `includeInteractionsScores`) |

- `includeInteractionsScores` a `static-end-score`-nál is hozzáadja a gyermek-pontokat (a hivatalos
  leírás szerint „scores from interactive videos will be added to the total”).
- **Hurok kezelése dinamikus max-nál:** a max-út számítás egyszerű utakon (csomópont-ismétlés nélkül)
  történik — DFS `visited` halmazzal; ha a hivatalos lejátszó ettől eltér, az import-teszt dönt (ld. 10.).
- Visszalépés után új választásnál a korábbi ág pontjai **törlődnek** (a pontszám mindig az aktuális
  út függvénye).
- `answers`: `{ path: [nodeIndex, altIndex?][], endNode }` — analitikához (melyik befejezés hányszor).

---

## 7. Szerkesztő

### 7.1 Desktop — csomópont-gráf

```
┌───────────────────────────────────────────────────────────────────────────┐
│ Branching Scenario   [Gráf][Kezdő/Befejező][Pontozás][Haladó]   ⚠ 1   💾 ✓ │
├─────────┬───────────────────────────────────────────────┬─────────────────┤
│ PALETTA │  ⊕ ⊖ ⤢ │ Auto-elrendezés │ Minitérkép ▣        │ INSPEKTOR       │
│ ▭ Szöveg│        ┌──────────────┐                        │ ⑤ Mit teszel?   │
│ 🖼 Kép   │        │⓪ ▶ Telemetria│                        │ Kérdés: [____]  │
│ ▶ Videó │        └──────┬───────┘                        │ Válaszok:       │
│ 🎯 IV    │        ┌──────▼───────┐                        │ 1 Leállítás →⑥  │
│ ◎ Hotsp.│        │① ▭ Riasztás  │                        │ 2 Szelep   →⑦  │
│ ▦ CP    │        └──────┬───────┘                        │ 3 Folytat. →🏁  │
│ ◆ Kérdés│        ┌──────▼───────┐                        │  ▸ visszajelzés │
│ 🏁 Befej.│        │⑤ ◆ Mit teszel│                        │    pont: [0]    │
│         │        └─┬────┬────┬──┘                        │ [+ Válasz]      │
│         │   ┌──────▼┐ ┌─▼─────┐ ┌▼──────────┐            │ ▸ Vissza-nav.   │
│         │   │⑥ ▭Abort│ │⑦ ◆Szel│ │🏁 Szakadás│            │ ▸ Befejezés     │
│         │   └───┬───┘ └┬──┬───┘ │   0 pont  │            │   kötelező      │
│         │      🏁+10   │  ╰┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄┄╮ (hurok ③) │                 │
│         │              🏁+8                  ┆            │                 │
└─────────┴───────────────────────────────────────────────┴─────────────────┘
```

- **Könyvtár:** `@xyflow/react` (React Flow, MIT) — pan/zoom, minitérkép, csomópont-húzás, él-húzás
  fogantyúkból; **auto-layout** `elkjs` (EPL-2.0) vagy `dagre` (MIT) fentről lefelé.
- **Csomópont-típusok:** tartalom (1 kimenő fogantyú), kérdés (**alternatívánként 1 kimenő
  fogantyú**, a válasz rövid szövegével), befejezés 🏁 (virtuális: a `-1` + az ág `feedback`-je,
  pontszám-jelvénnyel).
- **Élek létrehozása:** fogantyúból húzás egy csomópontra = `nextContentId` beállítása; **üres
  területre ejtés** → gyors-menü „Új … ide” (a paletta típusai + 🏁) → létrejön és összekötődik.
  Visszamutató él (hurok) szaggatott, ívelt, `--color-accent-secondary`.
- **Paletta-húzás** a vászonra = új, még nem bekötött csomópont (narancs „nem elérhető” jelvény).
- **Index-kezelés:** a `content[]` sorrendje = csomópont-ID; **törléskor / átrendezéskor minden
  `nextContentId` hivatkozás átszámolódik** (`reindexGraph()` — a legkényesebb, unit-tesztelt rész).
  A 0. csomópont a kezdő — „Legyen ez a kezdő” művelet a két elemet cseréli és átszámol.
- **Elrendezés tárolása:** a `content.json` nem tárol pozíciót → a kézi pozíciók a mission-rekord
  `legymernok.graphLayout[nodeIndex] = {x, y}` alá mennek; hiányzó pozíciónál auto-layout. Import után
  mindig auto-layout.
- **Gyermek-szerkesztés:** dupla kattintás a csomóponton → jobb oldali inspektorban a gyermek okos
  szerkesztője / `SemanticsForm`-ja; IV-nél (33) és CP-nél „Megnyitás teljes nézetben” (modális).
- **Validáció (⚠ számláló a fejlécben, kattintásra a csomópontra ugrik):** elérhetetlen csomópont
  (nincs út a 0-ból); be nem kötött kimenet (`nextContentId` hiányzik/érvénytelen index); kérdés < 2
  válasszal; hurok **kijárat nélkül** (erősen összefüggő komponens, amiből nem érhető el befejezés);
  `static-end-score` mellett pontszám nélküli befejezés.
- **Próbajáték:** „▶ Innen játszd” bármely csomóponton → előnézet abból az állapotból.
- Billentyűk: Del, Ctrl+D, Ctrl+Z/Y (`useUndoable`, 30/7.1), F = kijelölt csomópontra zoom, L = auto-layout.

### 7.2 Mobil — lista/fa nézet (a gráf-vászon „desktopon ajánlott”)

```
┌──────────────────────────────┐
│ [Szerkesztés] [Előnézet]     │
│ ⓘ Grafikus nézet: desktopon  │
│ ⚠ 1 probléma        [Mutasd] │
│ ⓪ ▶ Telemetria          [✎]  │
│ ↓                            │
│ ① ▭ Riasztás            [✎]  │
│ ↓                            │
│ ⑤ ◆ Mit teszel?         [✎]  │
│ ├─ „Leállítás” → ⑥ ▭ Abort   │
│ │    └→ 🏁 Biztonságos +10    │
│ ├─ „Szelep” → ⑦ ◆ Szelep?    │
│ │    ├─ „Igen” → 🏁 Késés +8  │
│ │    └─ „Nem” ↪ ① (hurok)    │  ↪ = hivatkozás meglévőre
│ └─ „Folytatás” → 🏁 Szakadás │
│ [+ Csomópont]  [Gráf ⤢]      │  Gráf ⤢ = csak olvasható,
└──────────────────────────────┘    pan/zoom előnézet
```

- **Fa-nézet** a 0. csomópontból mélységi bejárással; minden csomópont **egyszer** jelenik meg
  teljes alakban (első előfordulásnál), később `↪ #ID` hivatkozásként (hurok és összefutó ágak).
  Elérhetetlen csomópontok külön „Nincs bekötve” csoportban alul.
- Kimenet szerkesztése: a nyíl-sorra tap → választó: „Meglévő csomópont” (kereshető lista) /
  „Új csomópont” (típus) / „Befejezés”.
- Csomópont-szerkesztés: ✎ → teljes képernyős űrlap (gyermek okos szerkesztő / `SemanticsForm`).

| Mobilon teljes értékű | Desktopon ajánlott |
|---|---|
| csomópontok létrehozása, tartalom szerkesztése, kérdés-válaszok és célpontjaik | a gráf vizuális átrendezése, kézi elrendezés |
| befejezések és pontszámok, validáció-lista | nagy (> 20 csomópontos) forgatókönyvek áttekintése |
| gráf **megtekintése** (csak olvasható, pan/zoom) | élek húzással való átkötése |

### 7.3 Generikus rész

`startScreen`, `endScreens`, `scoringOptionGroup`, `behaviour`, `l10n` a `SemanticsForm`-ból (külön
fülek a fejlécben). Egyedi widget: `branchingScenario` → `BranchingGraphEditor` + `BranchingTreeList`.

---

## 8. Akadálymentesség

- Jelenetváltáskor a fókusz az új csomópont címére ugrik, `aria-live`: „3. lépés: Mit teszel?”.
- Kérdés-csomópont: `role="radiogroup"`-szerű lista, de **azonnali** aktiválás Enterrel / Space-szel
  (nincs külön ellenőrzés) — a gomb-szöveg egyértelműen jelzi, hogy továbblép („… és tovább”).
- A szerkesztő gráf-nézete billentyűzettel kezelhető (React Flow fókusz + nyilak a csomópontok között),
  de a **teljes értékű akadálymentes szerkesztés a fa/lista nézet** — desktopon is elérhető kapcsolóval
  („Lista nézet”).
- Képernyőolvasónak a „Megtett út” lista ad kontextust a gráf láthatósága nélkül.

---

## 9. Megvalósítás

| Komponens | Megjegyzés |
|---|---|
| `BranchingScenarioPlayer.tsx` | állapotgép: `start → node(i) → [feedback] → … → end`; history stack a visszalépéshez |
| `BranchingQuestionPlayer.tsx` | a `H5P.BranchingQuestion` natív lejátszója (csak a konténeren belül) |
| `branchingGraph.ts` | gráf-építés, `reindexGraph`, elérhetőség, kijárat nélküli hurok (Tarjan SCC), max-út pontszám — **unit tesztekkel** |
| `BranchingGraphEditor.tsx` (desktop), `BranchingTreeList.tsx` (mobil + a11y) | |
| `PathTrail` | útvonal-pöttyök + „Megtett út” lap/panel |

- **Függőségek:** `@xyflow/react` (új, MIT), `dagre` (MIT) vagy `elkjs` (EPL-2.0 — licenc-egyeztetés
  az export miatt nem kell, csak a szerkesztőben fut). Gyermekek: 31, 33 natív; CP-hez a fallback iframe
  (alapok 1.), amíg nincs natív Course Presentation.
- **Méret: XL** (lejátszó M; gráf-szerkesztő + reindexelés + validáció + fa-nézet L–XL).
- **Prioritás: P3** — a `h5p_support.md` 9. sorrendben a 4.; a 31/33 natív gyermekek és a
  `BranchingQuestion` nélkül kevés értéket ad. Átmenetileg Lumi-ból feltöltött `.h5p` + fallback lejátszó.

---

## 10. Nyitott kérdések / edge case-ek

- A **`H5P.BranchingQuestion`** library semantics-a nincs a letöltött referenciában
  (`docs/reference/h5p/content-types/`) — a 2. pontbeli mezőnevek (`alternatives[].nextContentId`,
  `feedback`) a hivatalos editor ismert szerkezetéből jönnek; implementálás előtt le kell tölteni és
  ellenőrizni.
- Dinamikus max-pontszám hurkokkal és a hivatalos lejátszó pontos számítása — import-teszt egy hurkos
  valódi `.h5p`-vel.
- Visszalépés után a gyermek-feladat állapota: megmarad (a hivatalos `contentBehaviour` szerint) vagy
  reset? Javaslat: megmarad, de a pontszám az aktuális útból számolódik.
- Nagyon nagy gráf (50+ csomópont): React Flow teljesítmény rendben, de a mobil fa-nézet hosszú →
  összecsukható ágak + keresés.
- Befejezés `feedback` nélkül több ágon: mind ugyanazt az `endScreens[0]`-t mutatja — a szerkesztő
  javasolja egyedi befejezés megadását (jobb analitika).
- Gyermek IV + `forceContentFinished`: a „befejezett” jel az IV beküldő képernyőjénél vagy a videó
  végén jön (33/6.) — ha a szerző nem tett be beküldő képernyőt, a videó vége számít.
