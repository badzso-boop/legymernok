# 55 — Find Multiple Hotspots (`H5P.ImageMultipleHotspotQuestion` 1.0)

> Repo: `h5p/h5p-image-multiple-hotspot-question` (eredetileg Luke Muller, **nem karbantartott**)
> Forrás: `docs/reference/h5p/content-types/h5p-image-multiple-hotspot-question/semantics.json`
> Hivatkozás: `00-alapok.md`, a **Find the Hotspot** terv (`H5P.ImageHotspotQuestion`, párhuzamosan készülő
> `32-find-the-hotspot.md`) · Méret: **M** (a Find the Hotspot után **S**) · Prioritás: **P2**

---

## 1. Összefoglaló

A Find the Hotspot többes változata: egy képen **több helyes területet** kell megtalálni (pl. „Találd meg
mind a 4 hibát”). Minden kattintásra azonnali visszajelzés; a feladat akkor kész, ha megvan a szükséges
számú helyes terület. Lejátszó és szerkesztő **a Find the Hotspot komponenseire épül** — itt csak az eltérés.

**LégyMérnök példa (Elektronika / Biztonságtechnika):** *Találd meg a 3 hibát a kapcsolási rajzon!*
(fordított polaritású dióda, hiányzó földelés, rövidzár). Űr-téma: *Jelöld meg a hővédő pajzs összes
sérült csempéjét a fotón.*

## 2. Adatmodell (kulcsmezők) — eltérés a Find the Hotspothoz képest

| Mező | Megjegyzés |
|---|---|
| `imageMultipleHotspotQuestion.backgroundImageSettings.{questionTitle, backgroundImage}` | kép + összegző cím |
| `….hotspotSettings.taskDescription` | utasítás |
| `….hotspotSettings.hotspotName` | mit keres („hiba”, „kockázat”) → visszajelzésben: „2 / 3 hiba” |
| `….hotspotSettings.numberHotspots` | hány helyes kell a befejezéshez; üres → az összes helyes terület |
| `….hotspot[].userSettings.{correct, feedbackText}` | **több** `correct: true` lehet; helytelen területek is definiálhatók saját feedbackkel |
| `….hotspot[].computedSettings.{x, y, width, height, figure}` | %-os pozíció, `figure`: téglalap / ellipszis |
| `….noneSelectedFeedback` / `alreadySelectedFeedback` | üres területre / már megtalált területre kattintás |

Nincs `behaviour` csoport (Retry mindig van, Megoldás gomb nincs).

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ Találd meg a 3 hibát!        │
│ ◉ ◉ ○   2 / 3 hiba           │ ← számláló-pöttyök (új, a hivatalosban szöveg)
├──────────────────────────────┤
│ ┌──────────────────────────┐ │
│ │   ┌──┐                   │ │
│ │   │✓ │      ─┤├─         │ │  megtalált: success ellipszis/téglalap
│ │   └──┘   ✕               │ │  hibás tap: rövid ✕ jel a tap helyén
│ │        ┌───┐             │ │
│ │        │ ✓ │             │ │
│ └──────────────────────────┘ │
│ ┌──────────────────────────┐ │
│ │ ✓ Fordított dióda. 2 / 3 │ │ FeedbackBanner (a hivatalos
│ └──────────────────────────┘ │ „feedbackText + N of M” minta)
├──────────────────────────────┤
│   🔍 Nagyítás        [ Újra ] │
└──────────────────────────────┘
```
- Ugyanaz a nagyítás/pan, mint a Find the Hotspotnál: kis területek miatt mobilon „nagyító mód” kapcsoló
  (két ujj zoom, egy ujj tap = jelölés; pan módban a tap nem jelöl). Touch-tolerancia: a terület 8 px-es
  láthatatlan ráhagyással érzékel.

## 4. Lejátszó — desktop

- Kép max. 1100 px; a megtalált tételek listája jobb oldali sávban („1. Fordított dióda ✓”) — az
  összes `feedbackText` visszanézhető. Kurzor célkereszt a képen.

## 5. Típus-specifikus animációk

- Megtalált terület: a forma körvonala kirajzolódik (`pathLength`, `base`) + csillagpor; a számláló-pötty megtelik.
- Már megtalált területre kattintás: a meglévő keret egyszer pulzál (nem rázás — nem „hiba”).
- Utolsó helyes megtalálása → `ScoreBurst`, a többi (meg nem talált, de helyes) nem jelenik meg — nincs
  Megoldás funkció a hivatalos típusban.

## 6. Pontozás (hivatalos kód alapján)

- `maxScore = numberHotspots`, ha meg van adva és ≤ a területek száma, egyébként az összes terület száma
  (a kód a **teljes** hotspot-listát számolja — a szerkesztőnek figyelmeztetnie kell, ha helytelen területek
  is vannak és `numberHotspots` üres).
- Minden **új** helyes terület +1; hibás / üres / ismételt kattintás nem von le pontot.
- `score === maxScore` → kész, további kattintás tiltva; xAPI `answered` minden kattintás után.

## 7. Szerkesztő

- A Find the Hotspot vászon-szerkesztője (forma rajzolása + méretezés a képen, mobilon „terület hozzáadása”
  gomb + két sarok-fogantyú) változatlanul; különbség: a terület-panelen „Helyes” kapcsoló **bárhány**
  területen bekapcsolható, és felül `hotspotName` + `numberHotspots` mező („Ebből ennyit kell megtalálni:
  [3] / 3 helyes”).
- Automatikus javítás javaslat: ha `numberHotspots` üres és vannak helytelen területek → kitölti a helyesek számával.

## 8. Akadálymentesség

- A hivatalos típus csak egérrel/érintéssel kezelhető. Billentyűzetes alternatíva: a képen fókuszálható
  rács-kurzor (nyilakkal 5%-os lépés, Enter = jelölés); képernyőolvasónak a feladat **nem** teljesíthető
  vakon — publikáláskor jelezzük, és a feladat opcionálisan átugorható a küldetésben.

## 9. Megvalósítás

- `players/ImageMultipleHotspotPlayer.tsx` = a `HotspotCanvas` (Find the Hotspot) + számláló + többes állapot.
- `editors/ImageMultipleHotspotEditor.tsx` a Find the Hotspot szerkesztő paraméterezésével. Méret **M**
  (a Find the Hotspot után **S**). **P2.**

## 10. Nyitott kérdések / edge case-ek

- Büntetés nélküli „vaktában kattintgatás” — kompatibilitás miatt nem pontozunk le, de a kattintásszámot
  az `answers`-ben rögzítjük, és a backend XP-számításnál figyelembe veheti (nem `content.json` mező).
- A library nem karbantartott; a fallback iframe miatt a csomagolt verziót rögzíteni kell.
