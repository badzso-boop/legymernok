# 71 — Dictation / diktálás (`H5P.Dictation` 1.4)

> Repo: `otacke/h5p-dictation` (`docs/reference/h5p/content-types/h5p-dictation/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **M** · Prioritás: **P3**

> **Javaslat: kihagyható.** A típus hangfelvételről leírt mondatokkal hallás utáni nyelvi készséget gyakoroltat, ami egy mérnöki platformnál nem cél; tartalomkészítés szempontjából is drága, mert minden mondathoz külön hangfájl kell.

## Adatmodell (röviden)
`taskDescription`, `media.type`, `sentences[]` (`description`, `sample` audio, `sampleAlternative` lassított audio, `text` a helyes szöveg),
`behaviour.tries` / `triesAlternative` (hányszor lehet lejátszani a normál és a lassított hangot), `shuffleSentences`, `scoring.ignorePunctuation`,
`scoring.zeroMistakeMode`, `scoring.typoFactor` (100/50/0 %: mennyit ér egy elgépelés), `textual.wordSeparator`, `autosplit`.

## Ha mégis kell (importált tartalom)
- Fallback iframe elég.
- A szó-szintű diff pontozó (hiányzó, fölösleges, elgépelt szavak) viszont újrahasznosítható. Ha a Complex Fill the Blanks (`52-complex-fill-the-blanks.md`) elgépelés-tűrő összehasonlítója elkészül, azt érdemes közös `shared/textDiff.ts` modulba tenni.
