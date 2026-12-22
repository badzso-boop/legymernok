# H5P — megvalósítási terv, 1. kör

> Dátum: 2026-12-04 · Státusz: terv, jóváhagyásra · Döntések: D-23 (típuslista), D-24 (QUIZ-dizájn),
> D-25 (H5P-kompatibilitás) · Típus-tervek: `plans/h5p-design/` · Háttér: `plans/h5p_support.md`

## 0. Mit szállít az 1. kör

| Rész | Tartalom |
|---|---|
| **Natív típusok** (saját lejátszó + saját szerkesztő, QUIZ-dizájn) | 10 Feleletválasztós · 11 Igaz/hamis · 12 Villámkvíz (Single Choice Set) · 20 Hézagkitöltés · 21 Szavak behúzása · 13 Kérdéssor (a fenti 5 típust ágyazza be) |
| **Alapelemek** (a 45-ből annyi, amennyi a fentiekhez kell) | szöveg (biztonságos rich text), kép a kérdés mellett |
| **Hivatalos H5P-modul** (fallback) | `.h5p` feltöltés → bármely más típus lejátszása a hivatalos lejátszóval, retro stíluslappal, a mi keretünkben (fejléc, haladás, gombok) |
| **Import / export** | `.h5p` be (a natív típusok szerkeszthetők lesznek), `.h5p` ki (Moodle-be feltölthető) |

**Nincs benne:** a többi kiválasztott típus natív változata (2. kör), a meglévő `QUIZ`/`FILL_IN_BLANK`
missziók átállítása (külön döntés, 8. pont), AI-generálás.

---

## 1. Architektúra áttekintés

```
 Szerkesztő (MissionEditorPage, H5P panel)        Lejátszó (/play/h5p/:id, MissionPlayerShell)
 ┌──────────────────────────────────────┐        ┌─────────────────────────────────────────┐
 │ natív típus → saját okos szerkesztő   │        │ natív típus → saját React lejátszó       │
 │ más típus  → csak .h5p feltöltés      │        │ más típus  → hivatalos lejátszó, iframe  │
 └──────────────┬───────────────────────┘        └──────────────┬──────────────────────────┘
                │ /api/h5p/...                                    │ /api/h5p/...  + /h5p-files/ (statikus)
        ┌───────▼──────────────────────────────────────────────────▼──────┐
        │ backend: h5p_content (content.json jsonb) · natív pontozók (Java) │
        │ .h5p import/export · library-kezelés · h5p_attempt · XP/streak    │
        └───────┬──────────────────────────────────────────────────────────┘
                │ volume: h5p_data (/data/h5p/{content,libraries,tmp})
                └── frontend nginx: /h5p-files/ csak olvasás (fallback lejátszóhoz és médiához)
```

**Melyik lejátszó fut?** A `mainLibrary` (pl. `H5P.MultiChoice 1.16`) alapján egy **natív-típus regiszter**
dönt (frontend és backend ugyanazt a listát használja: gépnév + támogatott fő verzió). Ha nincs találat →
fallback. Ugyanaz a mission később átállhat natívra, a tartalom változatlan.

---

## 2. Backend

### 2.1 Adatmodell (új Flyway-migráció, a következő szabad szám: V12)
- `MissionType.H5P` + a `mission_type` CHECK constraint bővítése (ld. V5-minta).
- `h5p_content`: `id`, `mission_id` (UNIQUE, FK), `main_library`, `main_library_version`,
  `content_json jsonb`, `h5p_json jsonb` (meta, függőségek), `storage_dir` (média helye a volume-on),
  `native boolean` (a regiszter szerint, mentéskor számolva), `created_at`, `updated_at`.
- `h5p_library`: `machine_name`, `major`, `minor`, `patch`, `installed_at`, `enabled` — csak a fallbackhez.
- `h5p_attempt`: `cadet_id`, `mission_id`, `score`, `max_score`, `percentage`, `passed`,
  `scoring_source` (`SERVER` = natív, szerver oldalon pontozva | `CLIENT_XAPI` = fallback, a lejátszó jelentette),
  `answers jsonb`, `submitted_at`.

A `content.json` DB-ben van (nem Giteában): kicsi, verziózást nem igényel, és a pontozónak gyorsan kell.

### 2.2 Pontozás — itt a natív út nagy előnye
- **Natív típusok: szerver oldali pontozás**, mint a mostani QUIZ-nál. A lejátszó a tartalmat **helyes
  válaszok nélkül** kapja (a backend kivágja: `correct`, a hézagok helyes szavai, a feedbackek), a kadét
  válaszait a backend pontozza. Így nem lehet csalni.
- Java pontozók típusonként (`H5PScorer` interfész): MultiChoice (`singlePoint`, levonás, `blankIsCorrect`),
  TrueFalse, SingleChoiceSet, Blanks (`caseSensitive`, `/`-rel elválasztott alternatívák,
  `acceptSpellingErrors`), DragText; QuestionSet = a gyermekek összege, `passPercentage`.
- A pontozás pontos szabályait a **hivatalos JS-forrással** kell egyeztetni (ld. `plans/h5p-design/README.md`
  „Ellenőrizendő”), és mindegyikhez unit teszt a hivatalos példatartalmakkal.
- **Fallback típusok:** a pontszámot a hivatalos lejátszó küldi (xAPI) → `CLIENT_XAPI`, `score ≤ max_score`
  ellenőrzéssel. Ez hamisítható, ezért vizsgára csak natív típus vagy a QUIZ használható.

### 2.3 Végpontok (`/api/h5p`)
| Metódus | Path | Jog | Leírás |
|---|---|---|---|
| POST | `/missions/{id}/import` | `mission:edit` + owner | `.h5p` feltöltés → kicsomagolás, validálás, tárolás |
| GET | `/missions/{id}/export` | `mission:edit` + owner | `.h5p` letöltés |
| GET | `/missions/{id}/editor` | `mission:edit` + owner | teljes `content.json` (helyes válaszokkal) |
| PUT | `/missions/{id}/content` | `mission:edit` + owner | `@Valid` mentés (natív típus a szerkesztőből) |
| GET | `/missions/{id}/play` | `mission:read` | natív: tartalom helyes válaszok nélkül; fallback: lejátszó-konfig |
| POST | `/missions/{id}/attempts` | `mission:start` | natív: válaszok → szerver pontoz, részletes visszajelzés; fallback: xAPI eredmény |
| GET | `/missions/{id}/attempts/last` | `mission:start` | utolsó saját eredmény |
| GET/PUT | `/admin/libraries` | `h5p:manage_libraries` (új, csak ADMIN, `DataInitializer`!) | telepített típusok listája, engedélyezés |

Az owner-ellenőrzés a `MissionService.requireMissionEditAccess` mintáját követi. Sikeres teljesítéskor a
mostani minta szerint `streakService.recordActivity` + `CadetMission` → COMPLETED.

### 2.4 `.h5p` import — biztonság
- Méretkorlát (pl. 50 MB; nginx `client_max_body_size` is), zip-slip védelem, a H5P spec szerinti
  fájlkiterjesztés-whitelist (`docs/reference/h5p/h5p-org/allowed-file-extensions.md`).
- **A csomagban lévő library-k = futtatható JS.** Új library-t csak `h5p:manage_libraries` joggal lehet
  telepíteni; más feltöltőnél az ismeretlen library-t tartalmazó csomag elutasítva („kérd meg az admint”).
- Natív típusnál a library-t nem is használjuk, csak a `content.json`-t és a médiát.
- Árva fájlok: mission törlésekor a `storage_dir` is törlődik (ld. #48 tanulsága).

---

## 3. Fallback: hivatalos H5P-lejátszó

- **`h5p-standalone`** (MIT) a frontend buildben; a library-k és a tartalom a `h5p_data` volume-ról a
  frontend nginx `/h5p-files/` útvonalán, csak olvasható mountból.
- **Sandboxolt iframe** (`sandbox="allow-scripts"`, *nincs* `allow-same-origin`) → a H5P kód nem éri el a
  kadét tokenjét. Az xAPI eredmény `postMessage`-dzsel jön ki; a szülő az origint és a forrás-iframe-et ellenőrzi.
- **Retro stíluslap** az iframe-be: `h5p-theme-variables.css` felülírása (amber/zöld/piros, fekete háttér) +
  monospace betű, szögletes elemek (`docs/reference/h5p/core/`, `.../visual-changes.md`).
- A keret a miénk: `MissionPlayerShell` fejléc, haladás, időzítő, alul `RetroButton`-ok. A H5P saját
  gombjainak elrejtése és kívülről vezérlése **kísérleti**: a 6. pont 1. lépése ezt méri fel képernyőképekkel.

---

## 4. Frontend

- `src/components/h5p/`
  - `shared/`: `retroQuiz.ts` (a QUIZ színei közös konstansként, ld. `00-alapok.md` 1.5), `TaskCard` (a
    `QuestionCardView` kinézete: szögletes kártya, amber sáv, felső címkék), `ChoiceTile`, `WordChip`,
    `BlankSlot`, `FeedbackBanner`, `ScoreCounter`, `RichText` (DOMPurify).
  - `players/`: `MultiChoicePlayer`, `TrueFalsePlayer`, `SingleChoiceSetPlayer`, `BlanksPlayer`,
    `DragTextPlayer`, `QuestionSetPlayer`, `FallbackH5PPlayer`; belépési pont: `H5PPlayer` (regiszter alapján választ).
  - `editors/`: okos szerkesztő típusonként, a `QuizBuilder`/`QuestionCard`/`OptionRow` mintájára; a ritkán
    használt mezők „További beállítások” alatt. Hézag-típusoknál: szó kijelölése a szövegben → „hézag lesz” gomb.
- Útvonal: `/play/h5p/:id` a `MissionPlayerShell`-ben; a Router a meglévő `play/*` mintát követi (ld. a
  CLAUDE.md „navigate() nem cserél komponenst” ismert hibáját).
- A `MissionEditorPage` kap egy `H5P` típus-panelt: „Új feladat: [típusválasztó: 6 natív]” vagy „.h5p feltöltése”.
- Mozgás: framer-motion, a QUIZ-stílusú visszajelzés (zöld villanás / piros rázás), `prefers-reduced-motion`.
- i18n: minden új szöveg `hu` + `en` kulccsal.

---

## 5. Infrastruktúra

- `docker-compose.yml`: új `h5p_data` volume → backend (`/data/h5p`, írható), frontend (`/usr/share/nginx/h5p`,
  `:ro`). Port nem kell.
- `frontend/nginx.conf`: `location /h5p-files/` (statikus, `X-Content-Type-Options: nosniff`, CSP),
  a `/api/h5p/.../import`-ra nagyobb `client_max_body_size`.
- A közös szerver backup-mintájába a `h5p_data` volume felvétele (ld. `~/homelab` dokumentáció).

---

## 6. Lépések és becslés (1 fejlesztő)

| # | Lépés | Becslés |
|---|---|---|
| 1 | **Próba (PoC):** fallback lejátszó retro stíluslappal 3 típuson, mobil- és desktop-képernyőképek | 1–2 nap |
| 2 | Backend alap: migráció, entitások, import/export, library-kezelés, végpontok, biztonság | 1,5–2 hét |
| 3 | Fallback lejátszó a Shellben + xAPI eredmény | 1 hét |
| 4 | Közös frontend elemek + MC, Igaz/hamis, Villámkvíz (lejátszó + szerkesztő + szerver pontozó) | 2 hét |
| 5 | Hézagkitöltés + Szavak behúzása (szöveg-parser, hézag-szerkesztő) | 2 hét |
| 6 | Kérdéssor (konténer) + eredményoldal | 1,5 hét |
| 7 | Tesztek: Java pontozók a hivatalos példatartalmakkal, import/export oda-vissza, Vitest, Cypress E2E, élő funkcionális teszt | folyamatosan + 3–4 nap |

**Összesen kb. 9–11 hét.** A 2–3. lépés után a fallback miatt bármely H5P-tartalom már használható.

**PR-bontás:** a repó szabálya (CLAUDE.md) kis PR-okat kér. Javaslat: egy `feat/h5p` gyűjtőág, rá 5 kisebb
PR (2, 3, 4, 5, 6 lépés), és a végén egy merge a `main`-be. Ha mégis egyetlen PR kell, akkor egy PR, de
lépésenként külön commitokkal.

---

## 7. Kész, ha…
- egy h5p.org-ról letöltött MC / True-False / Blanks / Drag Text / Question Set `.h5p` importálva a natív
  lejátszóban fut, szerkeszthető, és exportálva Moodle-ben is működik;
- egy tetszőleges más típusú `.h5p` (pl. Memory Game) a fallback lejátszóban fut, és a teljesítés pontot/XP-t ad;
- mobilon (360 px) és desktopon a natív típusok a QUIZ-dizájnt követik;
- a natív típusok helyes válaszai nem jutnak ki a kliensre teljesítés előtt.

## 8. Nyitott kérdések
1. **PR-bontás:** gyűjtőág + 5 PR (javasolt) vagy egy nagy PR?
2. **Meglévő QUIZ / FILL_IN_BLANK:** maradnak, ahogy vannak (javasolt az 1. körben), vagy később átalakítjuk
   őket H5P-típussá (MC/Question Set, illetve Drag the Words)?
3. **Ki hozhat létre H5P-missziót?** Javaslat: 1. körben csak admin; kadétoknak később.
4. **Világos téma:** ott is a fekete retro nézet maradjon?
