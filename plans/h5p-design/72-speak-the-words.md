# 72 — Speak the Words (`H5P.SpeakTheWords` 1.5)

> Repo: `h5p/h5p-speak-the-words` (`docs/reference/h5p/content-types/h5p-speak-the-words/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **M** · Prioritás: **P3**

> **Javaslat: kihagyható.** A diák kimondja a választ, a böngésző beszédfelismerője (Web Speech API) értelmezi. Ez csak Chromium-alapú böngészőkben működik, Firefoxban nem, és a hangot külső (Google) szerverre küldi. Mérnöki feladatnál a gépelt válasz pontosabb és megbízhatóbb.

## Adatmodell (röviden)
`media.type`, `question`, `acceptedAnswers[]` (szöveg), `incorrectAnswerText`, `correctAnswerText`, `inputLanguage` (BCP-47, pl. `hu-HU`).

## Ha mégis kell
- Natív változat: `webkitSpeechRecognition`, ha elérhető. Ha nem érhető el, a gomb helyén szövegmező jelenjen meg, hogy a feladat minden böngészőben megoldható legyen.
- Pontozás: 1 pont, ha a felismert alternatívák bármelyike (normalizálva) egyezik egy `acceptedAnswers` elemmel.
- Adatvédelem: használat előtt tájékoztatni kell, hogy a hang harmadik félhez kerül. Ez a fő ok a kihagyásra.
