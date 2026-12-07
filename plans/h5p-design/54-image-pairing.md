# 54 — Image Pairing (`H5P.ImagePair` 1.4)

> Repo: `jithin-space/h5p-image-pair` · Forrás: `docs/reference/h5p/content-types/h5p-image-pair/semantics.json`
> Hivatkozás: `00-alapok.md` · Méret: **M** · Prioritás: **P2**

---

## 1. Összefoglaló

Kép–kép párosítás: bal oldali kártyákat kell a jobb oldali „cél” kártyákra húzni. Ha a kártyának nincs
`match` képe, a párja ugyanaz a kép (memória-szerű egyeztetés); ha van, a két kép különböző (pl. jelkép ↔ fotó).

**LégyMérnök példa (Elektronika):** kapcsolási rajzjel ↔ alkatrész fotó (dióda, MOSFET, elektrolit
kondenzátor, relé). Űr-téma: bolygó-fotó ↔ pálya-diagram; műszaki rajz nézet ↔ 3D render.

## 2. Adatmodell (kulcsmezők)

| Mező | Megjegyzés |
|---|---|
| `taskDescription` | feladat szöveg |
| `cards[].card.image` + `imageAlt` | forrás-kártya (kötelező alt) |
| `cards[].card.match` + `matchAlt` | opcionális eltérő cél-kép; üres → `image` a cél is |
| `behaviour.allowRetry` | Újra gomb |
| `l10n.checkAnswer` / `tryAgain` / `showSolution` / `score` | gombfeliratok (saját i18n felülírja, 00-alapok §8) |

A cél-oszlop keverve, a forrás-oszlop is keverve jelenik meg.

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ Párosítsd a rajzjelet a      │
│ fotóval                      │
├──────────────────────────────┤
│ Forrás (görgethető sor):     │
│ ┌────┐┌────┐┌────┐┌────┐ ›   │ ← vízszintes chip-sor (explicit karusszel)
│ │ ▷| ││ ⊣⊢ ││ ┤├ ││ ⎍  │     │   kijelölt: pulzál (tap-to-place)
│ └────┘└────┘└────┘└────┘     │
├──────────────────────────────┤
│ ┌────────────┐┌────────────┐ │
│ │ [fotó 1]   ││ [fotó 2]   │ │ ← cél-rács 2 oszlop
│ │ ┌──┐ ▷|    ││  (üres)    │ │   bal felső sarokban a
│ │ └──┘       ││            │ │   ráhelyezett forrás miniatűr
│ └────────────┘└────────────┘ │
│ ┌────────────┐┌────────────┐ │
│ │ [fotó 3]   ││ [fotó 4]   │ │
│ └────────────┘└────────────┘ │
├──────────────────────────────┤
│     [ Ellenőrzés ]  2/4      │
└──────────────────────────────┘
```
- **Tap-to-place alapértelmezett**: forrás tap → kijelölve → cél tap → a miniatűr a cél sarkába ugrik.
  Drag is működik (@dnd-kit, `DragChip` + `DropZone`). Elhelyezett párra tap → visszakerül a forrás-sorba.
- Egy célra egy forrás; foglalt célra dobás → csere (a régi visszaugrik).

## 4. Lejátszó — desktop

```
┌─────────────────────┬────────────────────────────────────────┐
│ Forrás              │ Célok                                   │
│ ┌────┐ ┌────┐       │ ┌────────┐ ┌────────┐ ┌────────┐ ┌──────┐│
│ │ ▷| │ │ ⊣⊢ │       │ │fotó 1  │ │fotó 2  │ │fotó 3  │ │fotó 4││
│ └────┘ └────┘       │ │  ▷| ✓  │ │        │ │        │ │      ││
│ ┌────┐ ┌────┐       │ └────────┘ └────────┘ └────────┘ └──────┘│
│ │ ┤├ │ │ ⎍  │       │                                          │
└─────────────────────┴────────────────────────────────────────┘
```
- Kétoszlopos (a hivatalos bal→jobb logika), max. 1100 px; hover a célon: accent keret + „ide dobd”.

## 5. Típus-specifikus animációk

- Elhelyezés: a forrás-kártya `layoutId`-vel a cél sarkába zsugorodik (`spring.snap`), a cél „összekattan”
  (scale 1.03 → 1).
- Ellenőrzés: helyes pár — a miniatűr és a cél egybeolvad egy közös success keretbe; hibás — a miniatűr
  rázkódik és visszarepül a forrás-sorba (ha az Újra nem kell; különben marad ✕-szel a megoldásig).
- Megoldás: a helyes forrás a célra úszik, szaggatott „missed” kerettel.

## 6. Pontozás

- Pont = helyes párok száma; max = kártyák száma (`cards.length`). `success`: teljes pont.
- Nincs büntetés, nincs `passPercentage` — a `00-alapok` §6 eredmény-objektumába `success = score === max`.

## 7. Szerkesztő

- **Okos szerkesztő:** páronként egy sor: `[forrás kép + alt] ⇄ [cél kép + alt]`; a cél üresen hagyható
  („ugyanaz a kép” jelvény). ↑/↓ sorrend (nincs jelentősége, csak átláthatóság), „+ Pár”.
- Tömeges feltöltés: két mappa/kijelölés fájlnév-egyezés alapján párosít (`dioda.png` ↔ `dioda_foto.jpg`) — javaslat, megerősítéssel.
- Alt-szöveg mindkét oldalon kötelező publikáláshoz. A generikus `SemanticsForm` elég, az okos réteg kényelmi.

## 8. Akadálymentesség

- Teljes billentyűzetes tap-to-place (Space kijelöl, Tab a célokhoz, Space lerak); `aria-live`: „Dióda rajzjel a 2. fotóhoz rendelve”.

## 9. Megvalósítás

- `players/ImagePairPlayer.tsx` — `DragChip`/`DropZone` újrahasznosítás (közös a Drag and Drop / Drag the
  Words tervekkel), `MediaFrame`. `editors/ImagePairEditor.tsx`. Méret **M**. **P2.**

## 10. Nyitott kérdések / edge case-ek

- Ha két kártya `image`-e azonos (duplikált párok), a cél-ekvivalenciát a hivatalos kód kártya-index
  szerint kezeli — mi is index-alapúan pontozunk.
- Szöveg–kép párosításhoz ez nem jó (nincs szöveg mező) → Drag and Drop vagy Memory Game.
