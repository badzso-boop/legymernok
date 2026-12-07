# 58 — Image Juxtaposition (`H5P.ImageJuxtaposition` 1.6)

> Repo: `otacke/h5p-image-juxtaposition` (`docs/reference/h5p/content-types/h5p-image-juxtaposition/`) ·
> Hivatkozás: `00-alapok.md` · Méret: **S** · Prioritás: **P2**

## 1. Összefoglaló

Két kép egymásra helyezve, egy elválasztó vonallal („előtte / utána”), amelyet húzva a felső kép
egy része felfedődik. Pedagógiai cél: **két állapot közvetlen összevetése** azonos nézőpontból.

LégyMérnök példák:
- Hegesztési varrat **ép vs. repedt** röntgenképe.
- Hővezető paszta nélküli / pasztás CPU hőkamera-képe.
- Hubble vs. James Webb felvétel ugyanarról a ködről (infravörös vs. látható tartomány).

## 2. Adatmodell (`semantics.json`)

| Mező | Jelentés |
|---|---|
| `taskDescription` | HTML feladatleírás (opcionális) |
| `imageBefore.imageBefore` / `labelBefore` | `H5P.Image` 1.1 + felirat |
| `imageAfter.imageAfter` / `labelAfter` | `H5P.Image` 1.1 + felirat |
| `behavior.startingPosition` | elválasztó kezdő helyzete % (alap 50) |
| `behavior.sliderOrientation` | `horizontal` / `vertical` |
| `behavior.sliderColor` | elválasztó színe — **figyelmen kívül hagyjuk**, mindig `--color-accent-primary` (a design-tokenek szerint); exportkor változatlanul visszaírjuk |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ←  Varrat-vizsgálat          │
├──────────────────────────────┤
│ Hol látod a repedést?        │  ← taskDescription
│ ┌────────────┃─────────────┐ │
│ │ ÉP         ┃      REPEDT │ │  ← címke-chipek a sarkokban
│ │  [kép A]  ◀●▶  [kép B]   │ │  ← fogantyú 44px, függőleges vonal
│ │            ┃             │ │
│ └────────────┃─────────────┘ │
│   ⤢ teljes képernyő           │
└──────────────────────────────┘
```

- Fogantyú vagy bárhol a képen **húzás** mozgatja a vonalat; **tap** egy pontra → oda animál.
- Mobilon a függőleges görgetés megmarad: a vízszintes húzást csak a vízszintes irányú
  gesztus indítja (`touch-action: pan-y` a képen horizontal módban, `pan-x` vertical módban).
- Fekvő mobil / ⤢: teljes képernyő, pinch-zoom NINCS (ütközne a húzással) — helyette dupla tap 2× nagyítás.

## 4. Lejátszó — desktop

Ugyanaz, max. 1100 px szélesen; a címkék hover nélkül is láthatók. Az egér mozgatása **nem**
mozgatja a vonalat (csak drag/klikk) — a hivatalos viselkedés is így működik, és így nem „ugrál”.

## 5. Állapotok, animációk

- Tap-to-position: `spring.soft` a vonal x-értékén (`clip-path: inset()` a felső képen — nincs reflow).
- Első megjelenéskor egyszeri „súgó” animáció: a vonal 50% → 40% → 60% → `startingPosition`
  (900 ms), jelezve, hogy húzható; reduced motion esetén kimarad, helyette a fogantyún „⇆ húzd” chip.
- Címke-chipek elhalványulnak (opacity 0.3), ha az adott kép < 10%-ban látszik.

## 6. Pontozás

Nincs pontozás (`completed` = a kadét legalább egyszer mindkét szélső 20%-ig elhúzta a vonalat).

## 7. Szerkesztő

- **Okos szerkesztő:** két egymás melletti feltöltő-mező („Előtte” / „Utána”) címkével; alattuk élő
  előnézet, ahol a kezdő pozíciót közvetlenül a vonal húzásával lehet beállítani (`startingPosition`).
- Tájolás: kétgombos kapcsoló (⇆ / ⇅).
- Figyelmeztetés eltérő oldalarány esetén; a lejátszó az első kép arányát használja, a másodikat `object-fit: cover`.
- Generikus `SemanticsForm` elég; az előnézeti pozíció-beállítás az egyetlen extra.

## 8. Akadálymentesség

- A fogantyú `role="slider"`, `aria-valuenow` %, `aria-valuetext` pl. „Ép 60%, Repedt 40%”; nyilak 5%-os lépés.
- A két kép alt-szövege a `figure` leírásában együtt is elhangzik.

## 9. Megvalósítás

- `players/ImageJuxtapositionPlayer.tsx` (~150 sor), új függőség nincs.
- Méret **S**, prioritás **P2** — olcsó, és vizsgálati/diagnosztikai képeknél valódi tanulási értéke van.

## 10. Nyitott kérdések

- Kvíz-változat (pl. „kattints oda, ahol a különbség van”) nem része a típusnak — erre a Find the Hotspot való.
