# 56 — Game Map (`H5P.GameMap` 1.9)

> Repo: `otacke/h5p-game-map` (szerződéses fejlesztés, a szerző nem vállal supportot — README)
> Forrás: `docs/reference/h5p/content-types/h5p-game-map/semantics.json` (41 KB; a repóban `semantics_src.json`-ból minifikálva)
> Hivatkozás: `00-alapok.md` · Méret: **XL** · Prioritás: **P3** (a meglévő csillagtérkép miatt; ld. 1. és 10.)

---

## 1. Összefoglaló

Konténer-típus: egy háttérképen (térkép) **állomások (stages)** vannak, köztük **útvonalak**; minden
állomás mögött 1..N H5P-feladat. A kadét maga választja az utat; az állomások zárolhatók (szomszédság,
pontszám, idő), van **élet**-rendszer, állomásonkénti és globális **időkorlát**, és **speciális állomások**
(cél, extra élet, extra idő, külső link, teleport). Ez a H5P-világ legjátékosabb tanulási-útvonal típusa.

**Viszony a LégyMérnökhöz:** a platformnak már van saját „térképe” — `StarMapGraph` / `SectorMapGraph`
(`frontend/src/components/domain/starmap|sectormap`, `@xyflow/react`), ahol a csillagrendszer = kurzus,
a misszió = állomás. A Game Map tehát **koncepcionálisan a mi navigációnk egy mini-változata egyetlen
misszión belül**. Javaslat: nem önálló vizuális világként, hanem **„mini csillagrendszer” megjelenéssel**
játsszuk le — az állomás csillag/bolygó-node, az útvonal hipertér-sáv, a háttér a rendszer égboltja.

**Példa (Űrhajózás alapjai, „Kalibrációs küldetés”):** 6 állomás egy bolygórendszerben — Pályamechanika
kvíz → (2 ág) Hajtómű-számítás / Navigációs drag-and-drop → Teleport-féreglyuk → Extra üzemanyag (extra
idő) → Dokkolás (cél). 3 élet = 3 „pajzs”.

## 2. Adatmodell (kulcsmezők)

| Mező | Megjegyzés |
|---|---|
| `showTitleScreen`, `titleScreen.{titleScreenIntroduction, titleScreenMedium}` | nyitó képernyő |
| `headline` | cím |
| `gamemaps[].gamemap.mapOptions.backgroundSettings.{backgroundImage, backgroundColor, backgroundDescription}` | térkép-háttér |
| `gamemaps[].gamemap.elements[].elements` | **állomás**: `id`, `label`, `telemetry` (x/y/méret % a háttéren), `neighbors` (szomszéd-id-k), `contentsList[].contentsGroup.{contentType, livesSettings.{livesMode, passPercentage}}` |
| `…elements.time.{timeLimit, timeoutWarning}` | állomás-időkorlát (s) — lejártakor a feladat bezár, resetel, életet von |
| `…elements.accessRestrictions` | `allOrAnyRestrictionSet` + `restrictionSetList[].{allOrAnyRestriction, restrictionList[].restrictionType}`: `totalScore` / `stageScore` / `stageScorePercentage` / `stageProgress` (`unstarted/opened/completed/cleared`) / `time` (dátum előtt/után) |
| `…elements.specialStageType` | `finish` / `extra-life` (`specialStageExtraLives`) / `extra-time` (`specialStageExtraTime`) / `link` (`specialStageLinkURL`) / `teleport` (`specialStageTeleportTarget`) |
| `…elements.stageBehaviour.{canBeStartStage, randomExercises, randomExerciseCount, randomExerciseTotalScore}` | kezdőállomás; véletlen feladat-válogatás |
| `…elements.scoreScaling.{scalingMode, scoreScalingList[], totalScore, weightIsPercentage}` | állomás-pontszám skálázása |
| `…elements.{alwaysVisible, overrideSymbol}` | köd alóli kivétel |
| `gamemaps[].gamemap.paths[].pathsGroup.{from, to, visualsType, customVisuals}` | útvonalak |
| `behaviour.{lives, livesDetails.{livesMode, passPercentage}, timeLimitGlobal, timeoutWarningGlobal, finishScore, enableRetry, enableSolutionsButton}` | játékszabályok |
| `behaviour.map.{showLabels, roaming (free/complete/success), fog (all/1/0)}` | bejárás + látótávolság |
| `visual.stages.*`, `visual.paths.*`, `visual.misc.useAnimation`, `audio.*` | színek, hangok — **natív lejátszóban a saját tokenjeink felülírják**; a hangeffektek (`audio.ambient.*`) a mi hang-beállításunkat követik |
| `endScreen.{success, noSuccess, overallFeedback}` | záró képernyők |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ← Kalibráció   🛡🛡🛡  ⏱ 4:12 │ ← életek = pajzsok, globális idő
├──────────────────────────────┤
│   ✦        ·  ·  ·  ◌         │  ◌ = ködben (fog), nem látható tartalom
│   ✓────────●                  │  ✓ = cleared (success szín)
│  Pálya-     ╲   🔒            │  ● = nyitott (accent glow, pulzál)
│  mech.       ●────🔒          │  🔒 = zárolt (tap → feltétel tooltip)
│           Hajtómű   ╲         │
│                     🌀 ─ ─ 🏁 │  🌀 teleport, 🏁 cél
│  [pinch-zoom / pan térkép]    │
├──────────────────────────────┤
│ ● Hajtómű-számítás  0/10 pt  │ ← kiválasztott állomás lap
│ 2 feladat · ⏱ 3:00   [Indul] │   (bottom sheet, félmagas)
└──────────────────────────────┘
```
- Térkép: `@xyflow/react` (mint a `StarMapGraph`), pan/zoom, kezdéskor a kezdőállomásra fókuszál.
- Állomás tap → **bottom sheet** (címke, feladatszám, pont, időkorlát, zár-feltételek szövegesen:
  „Nyílik, ha a Pályamechanika ≥ 80%”). „Indul” → a feladat(ok) teljes képernyős modalban, a gyermek
  natív lejátszóval (rekurzív `H5PNativePlayer`, 00-alapok §6); több feladat esetén `StepNavigator`.
- Állomás-időkorlátnál a modal fejlécében visszaszámláló; `timeoutWarning` másodpercnél warning szín.

## 4. Lejátszó — desktop

```
┌────────────────────────────────────────────┬───────────────────┐
│ [térkép, teljes háttérkép, max 1100 px]     │ Állomások         │
│   ✓────●────🔒                              │ ✓ Pályamech. 10/10│
│        ╲                                    │ ● Hajtómű    0/10 │
│         ●──🌀─ ─🏁                           │ 🔒 Navigáció      │
│                                            │ ── Összesen 10/40 │
│                                            │ 🛡🛡🛡   ⏱ 4:12    │
└────────────────────────────────────────────┴───────────────────┘
```
- Jobb oldalsáv: állomáslista (billentyűzettel is bejárható alternatíva a térképhez), összpontszám,
  életek, idő. Feladat: középre nyíló nagy dialógus (térkép halványítva mögötte).

## 5. Típus-specifikus animációk

- **Feloldás:** új szomszéd megnyílásakor az útvonal „befénylik” a forrástól a célig (stroke-dashoffset,
  `slow`), a 🔒 ikon lepattan, a node felizzik; köd-módban a node a ködből fade-in.
- **Életvesztés:** egy pajzs megreped és elhalványul + képernyőszél-villanás error színnel; „Game over” →
  `WarpTransition` fordítva (lassuló csillagok) a noSuccess képernyőre.
- **Teleport:** a kamera `fitView` animációval a cél állomásra ugrik, rövid warp-csík.
- **Extra élet / idő:** +🛡 vagy +⏱ felúszó ikon a HUD-ba.
- Feladat bezárása: modal zsugorodik vissza az állomás-node-ba (`layoutId`), a node pontcsillagai feltöltődnek
  (`visual.stages.showScoreStars`).

## 6. Pontozás (hivatalos logika)

- Állomás pontja = a feladatai pontja a `scoreScaling` szerint (`weightedExercises`: súlyozás;
  `maxScore`: feladatonként megadott max; `totalScore`: az állomás összpontja); `randomExercises` esetén
  csak a kisorsolt feladatok (`randomExerciseTotalScore`).
- Össz-max = állomások max összege, **vagy** `behaviour.finishScore`, ha meg van adva (kevesebb is lehet →
  nem kell minden állomás a teljes ponthoz). Pont nem haladhatja meg a max-ot.
- Élet: `livesMode` (`fullScore` / `custom` + `passPercentage` / `never`) szerint vész el; állomás-szinten
  felülírható. 0 élet → játék vége, a megszerzett pont marad.
- Állomás „completed” = minden feladat kész; „cleared” = `roaming` szerint (complete / success).
- `finish` állomás → megerősítő dialógus („Befejezed a térképet?”), utána végleges eredmény.

## 7. Szerkesztő

- **Okos szerkesztő = mini csillagtérkép-szerkesztő** (a hivatalos `gamemap` widget megfelelője):
  háttér feltöltés (vagy választás a mi űr-hátterekből), **„+ Állomás”** → node a vászonra, húzható; két
  node összekötése a fogantyúval → `paths` + `neighbors` automatikusan (kétirányú). Node-ra kattintva
  oldalpanel: címke, feladatok (beágyazott al-szerkesztő bármely támogatott típusra), idő, élet-mód,
  speciális típus, zár-feltételek **mondat-építővel** („Nyílik, ha [Pályamech.] [pontszáma] [≥] [8]”).
- Mobilon a vászon-szerkesztés korlátozott: lista-nézet (állomások + szomszédsági checkboxok), a pozíció
  automatikus elrendezés (dagre) — a finomhangolás desktopra marad.
- Globális szabályok (életek, idő, roaming, köd, finishScore) egy „Játékszabályok” kártyán; a vizuális
  színmezők rejtve (tokenek döntenek), csak „Haladó”-ban.
- Validáció: legalább egy elérhető `finish` vagy minden állomás bejárható; teleport célja létezik; elérhetetlen
  (soha fel nem oldható) állomás figyelmeztetés — gráf-bejárással.

## 8. Akadálymentesség

- A térkép mellett mindig van **lista-alternatíva** (desktop oldalsáv, mobilon „Lista” kapcsoló) — a térkép
  maga `role="application"` nélkül, a node-ok fókuszálható gombok (`aria-label`: „Hajtómű, nyitott, 0 / 10 pont”).
- Időkorlát: 00-alapok §8 szerint „több idő” opció (a backend jelzi, a lejátszó szorzót alkalmaz).

## 9. Megvalósítás

- `players/GameMapPlayer.tsx` (+ `gameMap/stateMachine.ts`: állomás-állapotok, életek, idők, feloldási
  szabályok tiszta függvényként, unit-tesztelve), `gameMap/StageNode.tsx` a `StarSystemNode` vizuális
  nyelvével, `gameMap/HUD.tsx`.
- `editors/GameMapEditor.tsx` + `editors/widgets/RestrictionBuilder.tsx`.
- Függőség: `@xyflow/react` (már megvan), opcionálisan `dagre` az auto-layouthoz.
- Méret **XL**. Prioritás **P3**: értékes, de a mi saját Star Map / Sector Map navigációnk ugyanezt a
  játékmechanikát adja kurzus-szinten. Addig a fallback iframe fut. Ha a backend-oldali előfeltétel-gráf
  (Star Map „élek”) elkészül, a `stateMachine` újrahasznosítható ott is — ez emelheti P2-re.

## 10. Nyitott kérdések / edge case-ek

- Állapot-mentés (resume): a hivatalos típus `getCurrentState`-et ad; nálunk a misszió-kísérlet piszkozat-
  állapotában tároljuk (időkorlát futása szüneteljen-e kilépéskor? — hivatalosan nem; mi: igen, opcióval).
- `time` típusú zár (dátum) a kurzus-ütemezéssel ütközhet — a mi `StarSystem` ütemezésünk az elsődleges.
- Beágyazható típusok listája (`contentType` options) bővebb, mint a natívan támogatottak → vegyes mód:
  natív gyermek, ahol van; iframe-fallback gyermek, ahol nincs.
- Több térkép (`gamemaps[]` lista) — a jelenlegi verzió egy térképet használ; a lista jövőbiztos, első körben csak `[0]`.
