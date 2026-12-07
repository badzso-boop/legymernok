# 73 — Speak the Words Set (`H5P.SpeakTheWordsSet` 1.3)

> Repo: `h5p/h5p-speak-the-words-set` (`docs/reference/h5p/content-types/h5p-speak-the-words-set/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** (a 72 után) · Prioritás: **P3**

> **Javaslat: kihagyható.** Ez a Speak the Words (`72-speak-the-words.md`) sorozata, ugyanazokkal a böngésző- és adatvédelmi korlátokkal.

## Adatmodell (röviden)
`introduction.*` (opcionális nyitóoldal: kép, cím, szöveg), `questions[]` (mindegyik egy `H5P.SpeakTheWords` példány), `overallFeedback`.

## Ha mégis kell
A `StepNavigator` kezelné a kérdések közti lapozást, ugyanúgy, mint a Question Set lejátszója (`13-question-set.md`). A pontszám a gyermekek összege (00-alapok §6, konténer-szabály).
