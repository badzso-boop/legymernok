# 70 — Audio Recorder (`H5P.AudioRecorder` 1.0)

> Repo: `h5p/h5p-audio-recorder` (`docs/reference/h5p/content-types/h5p-audio-recorder/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** · Prioritás: **P3**

> **Javaslat: kihagyható.** Mikrofonos felvétel, amely csak a tanuló gépére menthető le (a szerverre nem kerül fel), és nincs pontozása. Nyelvtanuláshoz készült, mérnöki tanulásban kevés a haszna.

## Adatmodell (röviden)
Egyetlen mező: `title` (textarea). A többi csak felület-szöveg (`l10n`).

## Ha mégis kell
- `MediaRecorder` API, három állapot: felvétel / szünet / kész. A kész felvételt meg lehet hallgatni és le lehet tölteni (`.wav`).
- Mobil: nagy, kör alakú felvétel-gomb a hüvelykujj-zónában. Felvétel közben a hangerőt valós idejű hullámforma mutatja, az `AnalyserNode` adatával kirajzolva canvasra.
- Ha valaha szóbeli beszámoló (pl. „mondd el 60 mp-ben, hogyan működik a PID-szabályzó”) lenne belőle, a felvételt fel kellene tölteni a backendre. Ez adatkezelési (GDPR) és tárhely-kérdés, ezért külön döntést igényel. Akkor már inkább egy saját „szóbeli válasz” misszió-típust érdemes készíteni, nem a H5P-kompatibilitásra építeni.
