# 77 — Advent Calendar (`H5P.AdventCalendar` 0.4, beta)

> Repo: `otacke/h5p-advent-calendar` (`docs/reference/h5p/content-types/h5p-advent-calendar/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **M** · Prioritás: **P3**

> **Javaslat: kihagyható.** Szezonális, béta állapotú, dátumhoz kötött „ajtónyitogató” típus pontozás nélkül. Ha a platformon lesz szezonális esemény (pl. „24 napos űrkihívás”), azt a saját gamifikációs rendszerben (napi küldetés, XP, streak) jobb megoldani.

## Adatmodell (röviden)
`doors[]` (`contentGroup.type`: `audio` / `image` / `link` / `text` / `video` és a hozzá tartozó tartalom; `doorCover`, `previewImage`), `modeDoorImage`,
`visuals.*` (háttér, ajtósablon, számok, kilincsek, keret és hóesés ki/be), `audio.backgroundMusic`, `behaviour.modeDoorPlacement` (`6x4` / `4x6`), `randomize`, `designMode`.
Az ajtók december 1–24. között, a kliens órája szerint nyílnak (a `designMode` ezt teszteléshez kikapcsolja).

## Ha mégis kell
Fallback iframe. Egy natív változatnál a dátum-zárat a szerver órájához kellene kötni, hogy a kliens órájának átállításával ne lehessen előre kinyitni az ajtókat.
