# 69 — Collage (`H5P.Collage` 0.3)

> Repo: `h5p/h5p-collage` (`docs/reference/h5p/content-types/h5p-collage/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** · Prioritás: **P3**

> **Javaslat: kihagyható.** Ez egy statikus képelrendezés interakció és pontozás nélkül; a Column (`42-column.md`) és az Image típus ugyanezt lefedi, mobilon a többoszlopos kollázs úgyis egymás alá törne.

## Adatmodell (röviden)
`collage.template` (`1`, `1-1`, `2-1`, … `3-3`: oszlopokba és sorokba osztó elrendezések), `options.heightRatio`, `options.spacing`,
`options.frame`, `clips[]` (`image`, `alt`, `title`, `scale`, `offset.top/left`, vagyis a képen belüli kivágás és nagyítás).

## Ha mégis kell (importált tartalom)
- Natív lejátszó CSS-griddel kb. 1 nap munka: a `template` sztringből grid-sablon lesz, a kivágást `object-fit: cover` + `object-position` + `transform: scale()` adja.
- Mobilon (`xs`) minden sablon 1 oszlopra vált; minden csempe érintésre a `MediaFrame` teljes képernyős nézetét nyitja.
- Nincs pontozás: `completed` = megtekintve.
- Szerkesztő: sablonválasztó ikonrács, csempénként képfeltöltés, a kivágás húzással és csúszkás nagyítással állítható.
