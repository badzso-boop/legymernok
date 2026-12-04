# 57 — Agamotto / Image Blender (`H5P.Agamotto` 1.7)

> Repo: `otacke/h5p-agamotto` (`docs/reference/h5p/content-types/h5p-agamotto/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** · Prioritás: **P2**

## 1. Összefoglaló

Képsorozat, amelyen egy csúszkával lehet „átúsztatni” (cross-fade) az egyik képből a következőbe,
minden képhez rövid magyarázó szöveggel. Pedagógiai cél: **folyamat / rétegek / állapotváltozás**
szemléltetése, ahol a két állapot közti átmenet maga a tanulság.

LégyMérnök példák:
- Rakétahajtómű **robbantott ábrája** rétegenként (burkolat → turbószivattyú → égéstér → fúvóka).
- **NYÁK rétegei**: felső réz → szigetelő → belső táp-sík → alsó réz.
- **Hőszimuláció lépései** egy műholdpanelen t = 0 / 10 / 60 / 300 s pillanatképekkel.

## 2. Adatmodell (`semantics.json`)

| Mező | Jelentés |
|---|---|
| `title` | opcionális cím |
| `items[].item.image` | `H5P.Image` 1.1 (kép + alt) — min. 2 elem |
| `items[].item.labelText` | rövid címke a csúszka-jelöléshez |
| `items[].item.description` | HTML magyarázat (`RichText`) |
| `items[].item.audio` | opcionális hang az elemhez |
| `behaviour.startImage` | kezdő kép indexe (1-től) |
| `behaviour.snap` | elengedéskor a legközelebbi képre ugrik |
| `behaviour.ticks` / `labels` | jelölések / címkék a csúszkán |
| `behaviour.transparencyReplacementColor` | átlátszó PNG-k háttérszíne |
| `behaviour.imagesDescriptionsRatio` | kép : szöveg arány desktopon (%) |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ←  Hajtómű rétegei     ▓▓░░  │
├──────────────────────────────┤
│ ┌──────────────────────────┐ │
│ │                          │ │
│ │   [kép A ⇄ kép B blend]  │ │  ← MediaFrame, tap = teljes képernyő
│ │                          │ │
│ └──────────────────────────┘ │
│  ●────●────◉────●────●       │  ← csúszka, 44px fogantyú
│ burk. szivatty. égéstér fúv. │  ← labels (ha bekapcsolva; mobilon rövidítve)
│ ──────────────────────────── │
│ Égéstér: itt keveredik a …   │  ← description, cross-fade-del vált
│                              │
├──────────────────────────────┤
│  ◀ Előző        Következő ▶  │  ← akció-sáv
└──────────────────────────────┘
```

- Csúszka húzása = folyamatos keverés; a képre vízszintes **swipe** egy egész lépést léptet.
- Az alsó `◀ ▶` gombok lépésenként navigálnak (snap-pel).

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────┐
│ Hajtómű rétegei                                              │
│ ┌──────────────────────────────────┐ ┌─────────────────────┐ │
│ │                                  │ │ Égéstér             │ │
│ │        [blend kép, 70%]          │ │ Itt keveredik az    │ │
│ │                                  │ │ oxidálószer és …    │ │
│ └──────────────────────────────────┘ │ 🔊 hang             │ │
│ ●───────●───────◉───────●───────●    └─────────────────────┘ │
└──────────────────────────────────────────────────────────────┘
```
A kép:szöveg arányt az `imagesDescriptionsRatio` adja (alap 70/30); < 900 px alatt egymás alá kerülnek.

## 5. Állapotok, animációk

- **Blend:** két egymásra helyezett `<img>`, a felső opacity-je = a csúszka törtrésze (nincs canvas,
  GPU-barát). `snap` esetén elengedéskor `spring.soft`-tal áll be a legközelebbi egész értékre.
- **Szövegváltás:** a leírás akkor vált, ha a keverés > 50%-ban az új képé; 120 ms cross-fade.
- Tick-ek: az aktív tick `--color-accent-primary` + kis glow; a fogantyú megfogáskor 1.15× nagyul.
- Reduced motion: a csúszka lépésenként vált (nincs folyamatos keverés), szöveg csere azonnal.

## 6. Pontozás

Nincs pontozás. `completed` akkor, ha a kadét minden képet legalább egyszer > 90%-os keveréssel
megtekintett (ez a hivatalos xAPI „completed” logikával egyezik: összes kép meglátogatva).
`score = maxScore = 0` → XP csak „megtekintési” alap-XP.

## 7. Szerkesztő

- **Okos szerkesztő:** képlista-kártyák (`MediaFrame` miniatűr + címke + leírás), fel/le gombok
  (desktopon drag handle), alul „+ Kép hozzáadása” — több fájl egyszerre feltölthető, ilyenkor
  fájlnév-sorrendben jönnek létre az elemek (rétegfotóknál ez a gyakori eset).
- Jobb oldali élő előnézet csúszkával; a „Kezdő kép” a listában csillaggal jelölhető (`startImage`).
- Figyelmeztetés, ha a képek oldalaránya eltér (a blend csak azonos méretnél értelmes) — opcionális
  „Igazítás kitöltésre” vágás.
- `transparencyReplacementColor` és `imagesDescriptionsRatio` → „További beállítások”.
- Generikus `SemanticsForm` elég, egyedi widget nem kell.

## 8. Akadálymentesség

- Csúszka: `role="slider"`, `aria-valuetext` = aktuális `labelText`; nyilak lépésenként, Home/End.
- A leírás-panel `aria-live="polite"`.
- Minden képnek kötelező alt-szöveg (szerkesztő validál).

## 9. Megvalósítás

- `players/AgamottoPlayer.tsx` + kis `BlendSlider` komponens (újrahasznosítható a 58-as típusnál nem,
  ott más a mechanika).
- Függőség: nincs új. Méret: **S** (1–2 nap). Prioritás: **P2** — mérnöki szemléltetésre kiváló,
  alacsony költség.

## 10. Nyitott kérdések

- Hang (`audio`) automatikus lejátszása lépésváltáskor? Javaslat: nem, csak gombra.
- Nagyon sok kép (> 15) esetén a tick-címkék mobilon elrejtve, csak a számláló „3 / 18”.
