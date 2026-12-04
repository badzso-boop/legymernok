# Külső referencia-dokumentáció (helyi másolat)

Letöltve: 2026-12-01. Csak olvasásra/kutatásra; a források és licencek fájlonként/mappánként jelölve.

| Mappa | Tartalom | Forrás · licenc |
|---|---|---|
| `h5p/h5p-org/` | h5p.org dokumentáció (spec, `semantics.json`, `library.json`, `h5p.json`, xAPI, vizuális testreszabás, szerzői útmutatók) Markdownra konvertálva — `INDEX.md` | https://h5p.org/documentation |
| `h5p/content-types/` | 31 H5P content type `library.json` + `semantics.json` + README — **ebből generálható a saját szerkesztő** | github.com/h5p/*, github.com/otacke/* · MIT |
| `h5p/core/` | `h5p-theme-variables.css` (téma CSS-változók) + licenc | github.com/h5p/h5p-php-library |
| `h5p/lumi/` | Lumi H5P-Nodejs-library dokumentáció (szerver, editor, customization, auth) | github.com/Lumieducation/H5P-Nodejs-library · GPL-3.0 |
| `h5p/standalone/` | `h5p-standalone` lejátszó README (xAPI, beállítások) | github.com/tunapanda/h5p-standalone · MIT |
| `moodle/*.md` | Moodle 5.1 felhasználói dokumentáció oldalai (tevékenységek, Quiz, kérdéstípusok, H5P, content bank…) — **strukturált összefoglalók**, nem szó szerinti másolatok (a docs.moodle.org bot-védelem miatt csak így volt letölthető) | https://docs.moodle.org/501/en/ · GPL |
| `moodle/devdocs/` | Moodle fejlesztői doksi: question API, qtype és quizaccess plugin-típus | github.com/moodle/devdocs · GPL-3.0 |

Frissítés: a `h5p-org` crawler egyszeri script volt (nincs a repóban); a content type-ok
`https://raw.githubusercontent.com/h5p/<repo>/master/{library,semantics}.json`-ból tölthetők újra.
