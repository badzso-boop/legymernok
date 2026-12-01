# 59 — Image Slider (`H5P.ImageSlider` 1.1)

> Repo: `h5p/h5p-image-slider` (+ `h5p/h5p-image-slide` gyermek-library,
> `docs/reference/h5p/content-types/h5p-image-slider/`, `…/h5p-image-slide/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** · Prioritás: **P3**

## 1. Összefoglaló

Egyszerű képkarusszel: képek egymás után, előre-hátra lapozással. Nincs szöveg (csak alt / felirat
a `H5P.Image` metaadatból), nincs feladat. A funkció nagyrészt **átfed a közös `CardDeck`
komponenssel** és a Course Presentationnel, ezért alacsony prioritás — viszont mivel a natív
megvalósítás szinte ingyen van (`CardDeck` + `MediaFrame`), importált tartalomhoz érdemes megcsinálni.

LégyMérnök példa: a Mars-rover műszereinek fotósorozata; egy 3D-nyomtatott alkatrész fázisképei.

## 2. Adatmodell (`semantics.json`)

| Mező | Jelentés |
|---|---|
| `imageSlides[].imageSlide` | `H5P.ImageSlide` 1.1 → egyetlen `image` mező (`H5P.Image` 1.1: kép + alt + hover-szöveg) |
| `aspectRatioMode` | `auto` (első kép aránya) / `custom` / `notFixed` |
| `aspectRatio.aspectWidth` / `aspectHeight` | egyedi arány (alap 4:3), csak `custom` módban |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ←  Rover műszerek     3 / 8  │
├──────────────────────────────┤
│ ┌──────────────────────────┐ │
│ │                          │ │
│ │       [kép 4:3]          │ │  ← swipe balra/jobbra
│ │                          │ │
│ └──────────────────────────┘ │
│  ChemCam lézerspektrométer   │  ← alt/hover-szöveg feliratként
│        ○ ○ ● ○ ○ ○ ○ ○       │  ← pontsor (StepNavigator), tap = ugrás
├──────────────────────────────┤
│  ◀                        ▶  │
└──────────────────────────────┘
```

## 4. Lejátszó — desktop

Max. 1100 px; a nyilak a kép két szélén lebegnek (hover-re erősödnek), alatta a pontsor helyett
**miniatűr-sáv** (≥ 900 px), billentyűzet ← →. `notFixed` módban a konténer magassága képenként
animálva változik (`layout` prop).

## 5. Állapotok, animációk

- Lapozás: a `CardDeck` alap slide-animációja (`ease.inOut`, `slow`), irányhelyes.
- A következő/előző kép előtöltése (preload ±1) — nincs „villanás”.
- Az utolsó után nincs körbe-forgás (hivatalos viselkedés), a ▶ letiltva.

## 6. Pontozás

Nincs pontozás; `completed` = minden kép megtekintve.

## 7. Szerkesztő

- Többfájlos feltöltő (drop-zóna) → miniatűr-rács, fel/le gombok + drag handle, képenként alt kötelező.
- Oldalarány: háromgombos választó (Auto / Egyedi / Szabad), Egyedinél két szám-mező.
- A generikus `SemanticsForm` önmagában is elég; az okos réteg csak a tömeges feltöltés.
- Szerkesztői javaslat-banner: „Ha szöveget is írnál a képekhez, használd az Agamotto-t (57) vagy a
  Course Presentationt.”

## 8. Akadálymentesség

`aria-roledescription="carousel"`, minden dia `role="group"` + „3 / 8” címke; auto-play nincs.

## 9. Megvalósítás

`players/ImageSliderPlayer.tsx` — vékony réteg a `CardDeck` fölött (~80 sor). Méret **S** (< 1 nap),
prioritás **P3**: saját tartalomhoz nem ajánljuk elsődlegesen, de importált `.h5p` fájloknál a fallback
iframe helyett szebb.

## 10. Nyitott kérdések

- Saját tartalom létrehozásánál érdemes-e egyáltalán felkínálni a típusválasztóban, vagy csak importból
  létezzen? Javaslat: „Egyéb” kategóriában, lent.
