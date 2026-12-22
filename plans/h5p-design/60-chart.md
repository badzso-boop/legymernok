# 60 — Chart (`H5P.Chart` 1.2)

> Repo: `h5p/h5p-chart` (`docs/reference/h5p/content-types/h5p-chart/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** · Prioritás: **P2**

## 1. Összefoglaló

Statikus **kör- vagy oszlopdiagram** néhány adatpontból (név + érték + szín). Nincs interakció, nincs
feladat — szemléltető elem, főleg konténerekbe (Column, Course Presentation, Interactive Book) ágyazva.

**Örökölt korlátok (hivatalos típus):** csak `pieChart` és `barChart`; egy adatsor; nincs tengelyfelirat,
mértékegység, vonal-/szórásdiagram, nincs CSV-import. Ezeket a natív lejátszó NEM bővíti a
`content.json`-ban (1:1 kompatibilitás) — ha mérnöki grafikon kell (pl. U–I karakterisztika), az
külön saját típus lenne (nyitott kérdés, 10.).

LégyMérnök példák: egy műhold tömegmérlege alrendszerenként (kör); hajtóanyagok fajlagos impulzusa (oszlop).

## 2. Adatmodell (`semantics.json`)

| Mező | Jelentés |
|---|---|
| `graphMode` | `pieChart` / `barChart` |
| `listOfTypes[].type.text` | adatpont neve |
| `listOfTypes[].type.value` | szám (alap 1) |
| `listOfTypes[].type.color` / `fontColor` | szín / feliratszín — lásd 5. (téma-paletta) |
| `figureDefinition` | képernyőolvasónak szóló leírás |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│  Műhold tömegmérlege          │
│        ╭───────╮              │
│     ╭──┤ 34%   ├──╮           │  ← kördiagram, max 280px
│     │  ╰───────╯  │           │
│     ╰─────────────╯           │
│  ■ Szerkezet   34%  120 kg    │  ← jelmagyarázat-lista (mindig, mobilon a
│  ■ Hajtómű     25%   88 kg    │     szeletfeliratok helyett)
│  ■ Napelemek   21%   74 kg    │
│  ■ Egyéb       20%   70 kg    │
└──────────────────────────────┘

Oszlop módban:  ▇▇▇▇▇▇▇▇ Szerkezet 120
                ▇▇▇▇▇▇   Hajtómű   88      ← mobilon VÍZSZINTES oszlopok
```

- Tap egy szeletre / sorra → kiemelés (a többi 40% opacitás) + érték tooltip.

## 4. Lejátszó — desktop

Kördiagram + jelmagyarázat egymás mellett; oszlopdiagram függőleges oszlopokkal, értékcímke az
oszlop tetején. Max. szélesség 760 px. Hover = ugyanaz, mint mobilon a tap.

## 5. Állapotok, animációk, színek

- Belépés (viewportba érve egyszer): szeletek az óramutató irányában rajzolódnak ki / oszlopok alulról
  nőnek, stagger 60 ms, `ease.out`, összesen ≤ `celebrate`. Reduced motion: azonnal kész állapot.
- **Színek:** a készítő `color`-ját csak akkor használjuk, ha a téma háttérén ≥ 3:1 kontrasztú;
  különben (és ha a készítő az alap `#000`-t hagyta) a téma kategóriás palettájából (`--color-chart-1..8`,
  új token-sor a `tokens.ts`-ben) választunk. A `fontColor`-t mindig felülírjuk automatikus kontraszttal.
- Szín mellett mindig felirat/érték is látszik (00-alapok 2.: csak színnel nem jelzünk).

## 6. Pontozás

Nincs pontozás; `completed` azonnal megjelenéskor (konténerben nem blokkolja a haladást).

## 7. Szerkesztő

- **Okos szerkesztő:** típusválasztó (kör / oszlop ikon-kapcsoló) + **táblázat-szerű sorlista**
  (Név | Érték | Szín pötty) — Enter új sort nyit, fel/le gombok; mobilon soronként kártya.
- „Beillesztés táblázatból”: két oszlopos szöveg (Excel/CSV vágólap) → sorok (csak szerkesztői kényelem,
  a `content.json` szerkezete változatlan).
- A `figureDefinition` automatikus javaslata a sorokból („Kördiagram: Szerkezet 34%, …”), szerkeszthető.
- Élő előnézet a jobb panelen; generikus `SemanticsForm` önmagában is elég.

## 8. Akadálymentesség

- Az SVG `role="img"` + `aria-label` = `figureDefinition`; mellette vizuálisan rejtett `<table>` az adatokkal.
- A jelmagyarázat-sorok fókuszálhatók (Tab), fókuszra kiemelik a szeletet.

## 9. Megvalósítás

- `frontend/package.json`-ban **nincs** grafikon-könyvtár → saját, kis **SVG**-implementáció
  (`shared/SimplePieChart.tsx`, `shared/SimpleBarChart.tsx`, ~200 sor összesen, framer-motion `pathLength`).
  Új függőség (recharts/visx) ehhez a két esethez nem indokolt.
- `players/ChartPlayer.tsx`. Méret **S**, prioritás **P2** (konténerekben gyakori, importnál előfordul).

## 10. Nyitott kérdések

- Kell-e saját „mérnöki grafikon” típus (vonal/szórás, tengelyek, mértékegység, akár interaktív
  „olvasd le az értéket” feladat)? Az a H5P-n kívül esik → külön `legymernok`-típus, Moodle-exportja nem lenne.
- Negatív értékek: a hivatalos kör módban hibás; mi oszlop módra váltást javaslunk a szerkesztőben.
