# 76 — AR Scavenger (`H5P.ARScavenger` 1.6)

> Repo: `otacke/h5p-ar-scavenger` (`docs/reference/h5p/content-types/h5p-ar-scavenger/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **XL** · Prioritás: **P3**

> **Javaslat: kihagyható.** Kamerával felismert, nyomtatott AR-markerekre vetít H5P-feladatot vagy 3D-modellt. Ehhez fizikai jelenlét és kinyomtatott markerek kellenek, ami egy online platformon ritka eset; ráadásul az AR.js és a three.js nehéz függőség.

## Adatmodell (röviden)
`titleScreen`, `markers.markers[]` (`markerImage`, `markerPattern`, `actionType`: `h5p` vagy `model`; `interaction`: beágyazott H5P; `model.file` + `geometry.scale/position/rotation`),
`endScreen` + `overallFeedback`, `behaviour.enableRetry`, `fallbackHeight`.

## Megjegyzés
A „3D-modell megtekintése” ötlet (pl. egy CubeSat modell körbeforgatása) mérnöki szempontból értékes, de az AR-marker nélkül is megoldható egy saját 3D-néző típussal (`<model-viewer>` vagy three.js). Ha erre igény lesz, külön terv készüljön, ne az AR Scavenger natív változata.
