# Crossword (`H5P.Crossword` 0.7) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-crossword/semantics.json`, `README.md`.

## 1. Összefoglaló

Klasszikus keresztrejtvény: meghatározás (clue) → válasz a rácsba. A rácsot a tartalom **nem tárolja**
— a lejátszó generálja a szavakból (kivéve a `fixWord`-del rögzítetteket). Opcionális megfejtés-szó
(`solutionWord`) a rács betűiből. Szakszókincs ismétlésére, fejezetzáró „játékos” feladatnak.

**LégyMérnök példa** — „Pályamechanika szótár”:
| Meghatározás | Válasz |
|---|---|
| A pálya Naphoz legközelebbi pontja | PERIHÉLIUM |
| Pálya-elem, a pálya „lapultsága” | EXCENTRICITÁS |
| Holdpálya-manőver neve gravitációs gyorsítással | HINTAMANŐVER |
| Kepler törvényeinek száma | HÁROM |
Megfejtés: **ORBIT**.

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `taskDescription` | html, opcionális | |
| `words[]` (min 2) | group | `clue` (text), `answer` (text), `extraClue` (library: Text/Image/Video…, opc.), `fixWord` (bool), `row`/`column` (1–100, showWhen), `orientation` (`across`/`down`) |
| `solutionWord` | text, opc. | csak akkor látszik, ha minden betűje megtalálható a rácsban |
| `overallFeedback[]` | `{from,to,feedback}` | |
| `theme.backgroundImage` / `backgroundColor` | image / color | nálunk: kép = halvány háttér a rács mögött; szín **figyelmen kívül** (a tokenek színeznek), exportkor érintetlen marad |
| `behaviour.poolSize` | number | véletlen részhalmaz a szavakból (fix szavak mindig benne) |
| `behaviour.enableInstantFeedback`, `scoreWords`, `applyPenalties`, `enableRetry`, `enableSolutionsButton`, `keepCorrectAnswers`, `addExtraMarkerForEmptyCells` | bool | |
| `l10n` (11), `a11y` (19) | text | i18n felülírja |

**Rács-stabilitás:** a generált elrendezést a szerkesztő elmenti a mission-rekord
`legymernok.crosswordLayout` kulcsa alá (alapok 1: saját adat nem a `content.json`-ban) → minden
kadét ugyanazt a rácsot kapja, az előnézet = éles. Ha hiányzik (pl. friss `.h5p` import), a lejátszó
generál (seed = content id). `poolSize` esetén a részhalmaz-választás **próbálkozásonként** új (a H5P
is így), az elrendezés ilyenkor futásidőben generálódik.

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  Pályamechanika szótár  ●●○    │
├──────────────────────────────────┤
│   ┌─┬─┬─┬─┬─┬─┬─┬─┬─┬─┐          │  rács: a szélességhez skálázva,
│   │1│ │ │ │ │ │ │ │ │ │          │  cella ≥ 28 px; ha nem fér,
│   ├─┼─┼─┼─┼─┼─┼─┼─┼─┼─┤          │  pinch/pan-zoom a rácson belül
│   │P│E│R│I│H│▓│L│I│U│M│          │  ▓ = aktív cella (accent)
│   ├─┼─┼─┼─┼─┼─┼─┼─┼─┼─┤          │  ░ = aktív szó cellái (accent 15%)
│   │ │X│ │ │ │ │ │ │ │ │          │  ◎ = megfejtés-cella (secondary kör)
│   └─┴─┴─┴─┴─┴─┴─┴─┴─┴─┘          │
│  Megfejtés: [O][R][_][_][_]       │
├──────────────────────────────────┤
│ ◀  1 VÍZSZ. A pálya Naphoz    ▶  │  clue-sáv (sticky, a billentyűzet fölött)
│    legközelebbi pontja (10) ⓘ    │  ⓘ = extraClue
├──────────────────────────────────┤
│ [ q w e r t z u i o p ő ú ]      │  natív billentyűzet
└──────────────────────────────────┘
│ [Meghatározások ☰]  [Ellenőrzés] │  (billentyűzet zárva: akció-sáv)
```

- **Bevitel:** egyetlen rejtett `<input>` (a rács fölött, átlátszó, `font-size:16px` — iOS zoom ellen),
  `autoCapitalize="characters"`, `autoCorrect="off"`, `autoComplete="off"`, `spellCheck=false`,
  `enterKeyHint="next"`. `beforeinput`/`input` esemény → betű a cellába, kurzor a szóban előre;
  Backspace üres cellán → vissza és törlés. Ez Android GBoard-on is megbízható (keydown nem az).
- **Ékezetek:** a magyar billentyűzet adja (Á, É, Ő, Ű); a válasz-normalizálás (ld. 6) dönti el az egyezést.
- Cella tap → kijelöli a cellát és a szót; **ugyanarra újra tap → irány váltás** (vízsz. ↔ függ.).
- **Clue-sáv** a `visualViewport` alapján a billentyűzet fölé tapad (ld. `20` 3. pont hook);
  ◀ ▶ = előző/következő meghatározás; swipe a sávon ugyanez.
- **Meghatározások lista** (billentyűzet zárva): alsó lap `Vízszintes | Függőleges` fülekkel; tap egy
  meghatározásra → a rács odagörget, a szó első üres cellája aktív, billentyűzet nyílik.
- Rács-pan/zoom: `useGesture` (pinch); aktív cella mindig látható tartományba görget.

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────────────┐
│ ←  Pályamechanika szótár                              Feladat 3/3 ━━ │
├────────────────────────────────────────┬─────────────────────────────┤
│      ┌─┬─┬─┬─┬─┬─┬─┬─┬─┬─┐             │ VÍZSZINTES                  │
│      │1│ │ │ │ │ │ │ │ │ │             │ ▶1 A pálya Naphoz leg… (10) │
│      │P│E│R│I│H│É│L│I│U│M│  cella 40px │  3 Holdpálya-manőver… (12)  │
│      │ │X│ │ │ │ │ │ │ │ │             │ FÜGGŐLEGES                  │
│      │ │C│ │ │ │ │ │ │ │ │             │  2 Pálya „lapultsága” (13) ✓│
│      └─┴─┴─┴─┴─┴─┴─┴─┴─┴─┘             │  4 Kepler törvényei… (5)    │
│  Megfejtés: [O][R][B][_][_]             │ (görgethető, aktív kiemelve)│
├────────────────────────────────────────┴─────────────────────────────┤
│                               [ Újra ] [ Megoldás ] [ Ellenőrzés ]    │
└──────────────────────────────────────────────────────────────────────┘
```

- Max 1100 px (vizuális típus, alapok 3). Fizikai billentyűzet: betű = beír, nyilak = mozgás a rácsban
  (irányt is vált), Tab/Shift+Tab = következő/előző szó, Space = irányváltás, Delete/Backspace.
- A meghatározás-listára kattintás = szó kiválasztása; a kitöltött szavaké halvány.

## 5. Állapotok, animációk, visszajelzés

| Esemény | Mozgás |
|---|---|
| szó-kijelölés | az aktív szó cellái balról jobbra / fentről le sorban felvillannak (stagger 20 ms, opacity) |
| betű beírása | betű `scale 0.6→1` (`fast`), kurzor-cella keret `layout` csúszás a következőre |
| szó kitöltve (`enableInstantFeedback`) | a szó cellái hullámban success/error (stagger 30 ms) + ✓/✕ a clue-n |
| megfejtés-betű kitöltve | a megfejtés-sor cellája `pop` + secondary glow |
| megfejtés kész | a megfejtés-sor betűi egyenként „kigyulladnak”, majd `ScoreBurst` (alapok 4.2) |
| megoldás | a hiányzó/hibás betűk warning színnel, cellánként stagger 15 ms beíródnak |

- Hibás betű: **nincs rázás cellánként** (túl sok mozgás) — csak a teljes szóra egyszer, ±4 px.

## 6. Pontozás (hivatalos)

- `scoreWords=true` (default): `maxScore` = szavak száma; 1 pont / teljesen helyes szó.
  `scoreWords=false`: `maxScore` = kitöltendő **cellák** száma (keresztezés egyszer számít); 1 pont / helyes karakter.
- `applyPenalties`: −1 minden hibás szóért (ill. karakter-módban hibás karakterért); üres nem büntet;
  `score = max(0, …)`.
- Egyezés: kis/nagybetű-független; a szóközök a válaszból törlődnek (a rácsba nem kerülnek). Ékezet
  **számít** (H5P is karakterre egyeztet) — `PERIHÉLIUM` ≠ `PERIHELIUM`.
- `keepCorrectAnswers`: `Újra`-nál a helyes szavak megmaradnak (kivéve teljes pontszámnál).
- `answers`: szavanként a beírt string (xAPI `fill-in`).

## 7. Szerkesztő

```
 Mobil                                   Desktop
┌──────────────────────────────┐        ┌───────────────────────────────┬──────────────────┐
│ Szavak (4)                    │        │ Meghatározás        Válasz  📌 │  RÁCS-ELŐNÉZET    │
│ ┌ 1 ────────────── ▲▼🗑 ┐    │        │ [Naphoz legköz…] [PERIHÉLIUM]📌│  ┌─┬─┬─┬─┬─┐      │
│ │ Meghat. [Naphoz leg…] │    │        │ [Lapultság…   ] [EXCENTRICIT…] │  │P│E│R│I│H│…     │
│ │ Válasz  [PERIHÉLIUM ] │    │        │ [Holdpálya…   ] [HINTAMANŐVER] │  └─┴─┴─┴─┴─┘      │
│ │ [+ Extra tipp] [📌 Fix]│    │        │ [+ Szó] [📋 Beillesztés]       │ [🎲 Újragenerál]  │
│ └───────────────────────┘    │        │ Megfejtés: [ORBIT] ✓ kirakható │ ⚠ 1 szó nem fért  │
│ [+ Szó]  [🎲 Rács előnézet]   │        └───────────────────────────────┴──────────────────┘
└──────────────────────────────┘
```

- **Táblázatos szólista** (desktopon soronként meghatározás + válasz; mobilon kártyák); tömeges
  beillesztés `meghatározás ; válasz` soronként.
- **Élő rács-előnézet** a generátorral; `🎲 Újragenerál` új elrendezést próbál; a kiválasztott
  elrendezés kerül a `legymernok.crosswordLayout`-ba.
- **Fixálás vizuálisan:** a `📌` a szót a jelenlegi helyén rögzíti → a szerkesztő kitölti `fixWord`,
  `row`, `column`, `orientation` mezőket (nem kell számokat gépelni). Haladó: szó húzása a rácson.
- Hibák élőben: „nem helyezhető el” szavak listája (H5P `probematicWords`), megfejtés kirakhatósága.
- Validáció: válasz ≥ 2 betű, csak betű/szóköz; ≥ 2 szó.
- **„További beállítások”:** teljes `behaviour` (`poolSize`, `enableInstantFeedback`, `scoreWords`,
  `applyPenalties`, `keepCorrectAnswers`, `enableRetry`, `enableSolutionsButton`,
  `addExtraMarkerForEmptyCells`), `theme.backgroundImage`, `overallFeedback`. A `theme.backgroundColor`
  csak a „Haladó” fülön (nálunk hatástalan).

## 8. Akadálymentesség

- Rács: `role="grid"`, cella `role="gridcell"`, `aria-label` = „3. sor, 5. oszlop, 1 vízszintes és
  2 függőleges része, betű: H” (a11y l10n kulcsok); a clue-sáv `aria-live="polite"`.
- **Alternatív nézet** (gombbal, és képernyőolvasónál alapból): szavanként egy-egy mező (meghatározás +
  input + betűszám), a rács csak vizuális visszacsatolás — a hivatalos is ezt a mintát követi.
- `addExtraMarkerForEmptyCells`: üres (nem kitöltendő) cellák mintázattal, nem csak színnel.

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `shared/crosswordGenerator.ts` | seedelhető generátor: fix szavak előre, majd leghosszabb-először, keresztezés-maximalizálás, több próbálkozás → legkompaktabb rács; Web Worker-ben (> 30 szónál) |
| `players/CrosswordPlayer.tsx` | `CrosswordGrid` (CSS grid), `HiddenInput`, `ClueBar`, `ClueList`, `SolutionWordRow` |
| `editors/CrosswordEditor.tsx` | szólista + élő előnézet + fixálás |

- **Méret: L** (generátor + mobil bevitel + két nézet + szerkesztő-előnézet).
- Függőség: `@use-gesture/react` (pinch/pan; a 27/képes típusok is használhatják), seedelt RNG (pár sor).
- **Prioritás: P2** — népszerű, gamifikációhoz illő; a szövegtípusok (20–22) után.

## 10. Nyitott kérdések / edge case-ek

- Ékezet-tolerancia: opcionális „ékezet nélkül is elfogad” mód **nem** H5P-mező → csak `legymernok`
  kulcs alatt, és az export a hivatalos (szigorú) viselkedést adja. Döntés kell, kell-e egyáltalán.
- Magyar kettős betűk (CS, SZ, GY): egy cella = egy karakter (H5P-vel azonos); súgó a szerkesztőben.
- Generálás sikertelen (szavak nem keresztezhetők): a hivatalos hibát ír; mi a szerkesztőben már
  mentés előtt jelezzük, a lejátszóban a nem elhelyezett szavak külön listában maradnak (nem pontozzuk).
- Nagy rács (> 15×15) mobilon: alapból „szó-lista nézet”, a rács zoom-olható mini-térkép.
- `extraClue` library-tartalom (pl. Image) a rekurzív `H5PNativePlayer`-rel modalban.
