# 75 — KewAr Code / QR-kód (`H5P.KewArCode` 1.7)

> Repo: `otacke/h5p-kewar-code` (`docs/reference/h5p/content-types/h5p-kewar-code/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** · Prioritás: **P3**

> **Javaslat: kihagyható.** QR-kódot jelenít meg URL-hez, névjegyhez, eseményhez stb., de tanulási tartalom nincs benne. Ha egy misszióhoz QR-kód kell (pl. labor-állomás), azt a platform maga is generálhatja a misszió linkjéből.

## Adatmodell (röviden)
`introduction`, `codeType` (`contact` / `event` / `email` / `h5p` / `location` / `phone` / `sms` / `text` / `url`), mindegyikhez egy `showWhen` csoport,
`behaviour.codeColor` / `backgroundColor` / `maxSize` / `alignment`. A `h5p` típus beágyazott H5P-tartalmat nyit meg a kód beolvasásakor.

## Ha mégis kell
A natív lejátszó egy QR-generátorból (pl. `qrcode` npm csomag, új függőség) és az alatta lévő bevezető szövegből áll. Világos háttér kell rá a témától függetlenül, mert sötét háttéren sok olvasó nem ismeri fel a kódot.
