# 67 — Find the Words / szókereső (`H5P.FindTheWords` 1.4)

> Repo: `jithin-space/h5p-find-the-words` (`docs/reference/h5p/content-types/h5p-find-the-words/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **M** · Prioritás: **P3**

> **Javaslat: kihagyható.** Betűrácsban szavakat keresni csak szófelismerést gyakoroltat, mérnöki fogalmi tudást nem mér; a szókincs gyakorlására a Crossword (`24-crossword.md`) jobb.

## Adatmodell (röviden)
`taskDescription`, `wordList` (vesszővel elválasztott szöveg), `behaviour.orientations.*` (8 irány, boolean),
`behaviour.fillPool` (kitöltő betűk), `preferOverlap`, `showVocabulary`, `enableShowSolution`, `enableRetry`.
A rácsot a lejátszó **véletlenszerűen generálja**, ezért ugyanaz a `content.json` minden futáskor más rácsot ad.

## Ha mégis kell (importált tartalom)
- Elsőre a fallback iframe elég (00-alapok §1).
- Natív változat: rács `<svg>`-ben, kijelölés húzással vagy két koppintással (kezdő és záró betű), mert mobilon a húzás pontatlan. A megtalált szó kiemelése `--color-accent-secondary` kapszula, a szólistában pedig áthúzás és ✓.
- Pontozás: megtalált szavak / összes szó. Ékezetes `fillPool` kell (`áéíóöőúüű`), különben a magyar szavak kilógnak a rácsból.
- Szerkesztő: chip-input a szavakhoz, irány-kapcsolók 3×3-as rácsikonon, „Rács újragenerálása” előnézet.
