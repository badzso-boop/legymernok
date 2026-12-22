# 68 — Virtual Tour (360) (`H5P.ThreeImage` 0.5)

> Repo: `h5p/h5p-three-image` · Hivatkozás: `00-alapok.md` · Méret: **XL** · Prioritás: **P3**
> Forrás: `docs/reference/h5p/content-types/h5p-three-image/semantics.json`

## 1. Összefoglaló

360°-os (equirectangular) vagy statikus képekből álló **jelenetek**, bennük **hotspotok**: másik
jelenetre lépés vagy beágyazott tartalom (szöveg, kép, hang, videó, Summary, Single Choice Set).
Felfedező, „bejárós” élmény.

**LégyMérnök példa:** „Űrállomás-modul bejárása” — kabin → életfenntartó rack → napelem-vezérlő;
hotspotonként rövid magyarázat vagy egy Single Choice Set („Melyik a CO₂-elnyelő egység?”). Valós
változat: egyetemi labor/üzemcsarnok 360°-os fotói.

## 2. Adatmodell (kulcsmezők)

| Mező | Jelentés |
|---|---|
| `threeImage.scenes[].scene.sceneType` | `360` / `static` |
| `….sceneId`, `scenename`, `scenesrc` (kép), `scenedescription` (html) | jelenet azonosító, név, kép, leírás |
| `….cameraStartPosition` | kezdő nézőirány (string: `"yaw,pitch"`) |
| `….interactions[].interaction.action` | `H5P.GoToScene` 0.1 / `AdvancedText` / `Image` / `Audio` / `Video` / `Summary` / `SingleChoiceSet` |
| `….interactions[].interaction.interactionpos` | hotspot pozíció (360: gömbi szögek; static: %) |
| `….labelText`, `label.labelPosition`, `label.showLabel` | hotspot-címke |
| `….iconType` (`arrow`/`plus`), `showBackButton`, `audio` | jelenet-ikon, vissza gomb, jelenet-hang |
| `threeImage.startSceneId`, `threeImage.audio`, `behaviour.audio` | kezdő jelenet, globális hang |
| `behaviour.sceneRenderingQuality` | `high`/`medium`/`low` gömb-szegmensek |
| `behaviour.label.*` | alapértelmezett címke-elhelyezés |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ← Űrállomás · Kabin    ☰ 🧭  │ ← ☰ jelenetlista, 🧭 giroszkóp ki/be
│                              │
│        ( 360° nézet )        │
│    ◉ CO₂ szűrő               │ ← hotspot (plus) + címke
│                    ➜ Rack    │ ← GoToScene (arrow)
│                              │
│                              │
├──────────────────────────────┤
│ ↺ nézet   ◀ vissza   2/4 ✓   │ ← felfedezett hotspotok számlálója
└──────────────────────────────┘
   hotspot tap → alsó sheet:
┌──────────────────────────────┐
│ ━━━━                          │
│ CO₂-elnyelő egység           │
│ (beágyazott tartalom /       │
│  Single Choice Set)          │
│                 [ Bezár ]    │
└──────────────────────────────┘
```

- Húzás = forgatás, pinch = FOV zoom; **giroszkóp** (DeviceOrientation, iOS-en engedélykérés gombra) opcionális.
- Hotspot tartalom mobilon **bottom sheet** (70vh), a gyermek a rekurzív `H5PNativePlayer`-rel fut.
- Fekvő mód: teljes képernyő, sávok overlay-ként (00-alapok §3).

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────┬───────────────┐
│                                              │ Jelenetek      │
│             360° nézet (16:9, max 1100)       │ ● Kabin        │
│     ◉ CO₂ szűrő            ➜ Rack            │ ○ Rack         │
│                                              │ ○ Napelem      │
│  ↺  ⛶  🔊                                    │ Felfedezve 2/4 │
└──────────────────────────────────────────────┴───────────────┘
```
Hotspot-tartalom jobb oldali panelben vagy modálban (videónál modál). Nyilak/WASD forgat, +/− zoom.

## 5. Típus-specifikus animációk

- Jelenetváltás: rövid „zoom-through” a GoToScene hotspot irányába (FOV 75→40, 320 ms) + crossfade;
  Space témán `WarpTransition` rövid változata. Reduced-motion: csak crossfade.
- Hotspot idle: lassú pulzáló gyűrű (2 s), felfedezés után halvány ✓ jelvény és megszűnik a pulzus.
- Kezdéskor 1× „körbenézés-tipp” animáció (kéz-ikon húzás), localStorage-ben megjegyezve.

## 6. Pontozás

Az eredeti `ThreeImage` 0.5 maga nem ad össz-pontot (verifikálandó a forrásban). Nálunk: ha van pontozott
gyermek (`Summary`, `SingleChoiceSet`), az eredmény a gyermekek összege (00-alapok §6 konténer-szabály);
ha nincs, `completed` = minden jelenet meglátogatva (vagy a készítő által megadott arány).

## 7. Szerkesztő

- **Egyedi vászon-widget** (az eredeti `threeImage` widget megfelelője): jelenetlista balra, középen a
  360°-nézet szerkesztő módban; „Hotspot hozzáadása” → kattintás a nézetben rögzíti az `interactionpos`-t;
  „Kezdőnézet beállítása” → aktuális kamera → `cameraStartPosition`. GoToScene-nél cél-jelenet legördülő.
- Mobilon a szerkesztés korlátozott (jelenet-/hotspot-lista + előnézet); a pontos elhelyezés desktopon.
- Feltöltéskor ellenőrzés: 2:1 képarány (equirectangular), max. méret / automatikus átméretezés 4096×2048-ra.

## 8. Akadálymentesség

- Minden hotspot DOM-gomb a vászon fölött (nem csak WebGL-ben rajzolva) → Tab-bal bejárható, `aria-label` = `labelText`.
- Alternatív „lista-nézet”: jelenetek és hotspotok szöveges listája ugyanazzal a tartalommal (360 nélkül).
- Giroszkóp alapból ki; mozgásérzékenyeknek reduced-motion alatt nincs automatikus kameramozgás.

## 9. Megvalósítás

Viewer: **könnyű equirectangular viewer** (pl. `@photo-sphere-viewer/core` vagy saját three.js gömb —
three.js ~150 kB gz, lazy-load csak ennél a típusnál). `VirtualTourPlayer.tsx`, `PanoramaCanvas`,
`HotspotLayer`, `SceneDrawer`; szerkesztő: `PanoramaHotspotEditor`. **XL**, **P3** — látványos, de
tartalom-előállítása (360° fotók) drága; addig a fallback-iframe elég.

## 10. Nyitott kérdések

- `interactionpos`/`cameraStartPosition` pontos formátuma (szög vs. radián, sorrend) a forrásból
  ellenőrizendő, mielőtt az import kompatibilis lesz.
- Static jelenetek (`sceneType: static`) = sima kép hotspotokkal — az Image Hotspots komponensét újrahasznosítjuk.
- Gyenge mobil GPU: `sceneRenderingQuality` + textúraméret automatikus csökkentése.
