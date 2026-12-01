# H5P támogatás — terv (lejátszás + interaktív létrehozás)

> Dátum: 2026-12-01 · Státusz: **tervezet, megvitatásra** · Előzmény: `plans/moodle_research.md` 3. és 5. pont

## 0. Cél és hatókör

1. A kadétok **H5P tartalmat játszhassanak le** missionként (pl. Interactive Video, Course
   Presentation, Branching Scenario, Drag the Words), és az eredményük **pontként/teljesítésként**
   kerüljön be a rendszerbe (MissionStatus, streak, XP).
2. A tartalomkészítők (admin + jogosult kadét) **a Mission Forge-on belül, böngészőben,
   interaktívan hozhassanak létre és szerkeszthessenek** H5P feladatot — ne kelljen külső
   eszköz.

Nem cél (most): LTI-szolgáltatóvá válás, H5P Hub-fiók/h5p.com integráció, offline mód.

---

## 1. Építőkövek (külső komponensek)

| Komponens | Mire | Licenc | Megjegyzés |
|---|---|---|---|
| **`h5p-standalone`** (tunapanda, npm, 3.8.x) | Lejátszó szerver nélkül: kicsomagolt `h5p.json` + `content/` + libraries mappából renderel | MIT | xAPI események: `H5P.externalDispatcher.on('xAPI', …)` |
| **Lumi `@lumieducation/h5p-server` + `h5p-express` + `h5p-webcomponents`/`h5p-react`** | Teljes H5P szerver Node.js-ben: **hivatalos H5P editor**, library-kezelés, Hub-ról content type telepítés, `.h5p` import/export | GPL-3.0-or-later | A Joubel H5P core+editor kliens JS-t külön kell letölteni és kiszolgálni |
| **Lumi Desktop** (opcionális) | Offline szerkesztő `.h5p` exporttal | GPL-3 | 1. fázisban a feltöltés forrása lehet |

**Miért nem saját Java implementáció?** A H5P szerver-oldal (library-függőségfeloldás, editor AJAX
API, content upgrade, Hub-kliens) nagy és csak PHP-ban (hivatalos) és Node-ban (Lumi) létezik
érett formában. Java portot írni hónapok munkája lenne.

**Licenc:** a Lumi sidecar **külön szolgáltatás**, HTTP-n keresztül beszélünk vele, a mi kódunkat
nem linkeljük hozzá; a GPL-3 terjesztéskor érvényesül, SaaS-futtatás nem az. Ennek ellenére
élesítés előtt **jogi ellenőrzés javasolt** (nyitott kérdés, 8. pont).

---

## 2. Architektúra

```
          Mission Forge (React)                    Play (React)
   ┌───────────────────────────────┐   ┌──────────────────────────────┐
   │ <h5p-editor> web component    │   │ <iframe sandbox> h5p-standalone│
   │  (Lumi h5p-webcomponents)     │   │   → postMessage(xAPI) → parent │
   └──────────────┬────────────────┘   └──────────────┬───────────────┘
                  │ /h5p-api/* (frontend nginx proxy)  │ /h5p-static/* (csak olvasás)
        ┌─────────▼───────────┐               ┌────────▼─────────┐
        │  h5p-service (Node, │  közös volume │ frontend nginx   │
        │  Lumi, belső háló)  ├──────────────►│ static kiszolg.  │
        └─────────┬───────────┘  h5p-data     └──────────────────┘
                  │ JWT-ellenőrzés (JWT_SECRET) + owner-check hívás
        ┌─────────▼───────────┐
        │ backend (Spring)    │  Mission(H5P) ↔ h5p_content, h5p_attempt, XP/streak
        └─────────────────────┘
```

- **Új docker service: `h5p-service`** (Node 20 + Express + Lumi). Csak a `legymernok-net`-en,
  **port nincs publikálva**; a frontend nginx proxyzza `/h5p-api/`-ra. Saját volume:
  `h5p-data` (`libraries/`, `content/`, `temporary-files/`, `user-data/`).
- **Lejátszás nem igényli a Node szolgáltatást**: a kicsomagolt content + libraries mappát a
  frontend nginx statikusan szolgálja ki (`h5p-data` read-only mount), a `h5p-standalone` ebből
  renderel. Ha a sidecar leáll, a lejátszás akkor is megy — csak a szerkesztés nem.
- **A backend marad az igazság forrása** a missionökről, jogosultságról és eredményekről; a
  sidecar csak fájl-/library-/editor-motor.

### Auth a sidecarban
- A sidecar ugyanazzal a `JWT_SECRET`-tel ellenőrzi a Bearer tokent (csak verify, nem ad ki).
- Mentés/szerkesztés előtt a sidecar meghívja a backend belső végpontját:
  `GET /api/internal/h5p/{missionId}/can-edit` (a kadét JWT-jével) → a backend a
  `MissionService.requireMissionEditAccess()` mintával dönt (owner VAGY `mission:edit_any`).
  Így az owner-logika nem duplikálódik Node-ban.

---

## 3. Adatmodell (backend, Flyway `V10__h5p_support.sql`)

- `MissionType.H5P` + a `mission_type` CHECK constraint bővítése (ld. V5 minta — ezt a lépést
  korábban már 3× elfelejtettük, ne maradjon ki).
- `h5p_content`
  - `id UUID PK`, `mission_id UUID UNIQUE FK → mission`
  - `h5p_content_id VARCHAR` (a sidecar content-azonosítója = mappanév)
  - `main_library VARCHAR` (pl. `H5P.InteractiveVideo 1.27`), `title`
  - `max_score INT NULL`, `pass_threshold INT NULL` (százalék, default 60)
  - `created_at`, `updated_at`
- `h5p_attempt`
  - `id`, `cadet_id`, `mission_id`, `score`, `max_score`, `percentage`, `passed`,
    `duration_seconds NULL`, `xapi_statement JSONB` (a root `completed`/`answered` statement,
    auditra), `submitted_at`
- `h5p_library_policy` (engedélyezett content type-ok, admin kezeli)
  - `machine_name PK`, `enabled BOOL`, `allowed_for_cadets BOOL`

Mission `content` mezője nem kap H5P adatot — a `content.json` a sidecar volume-ján él
(ugyanúgy, ahogy a CODING missionök tartalma Giteában).

---

## 4. API

**Backend (`/api/h5p`)**
| Metódus | Path | Jog | Leírás |
|---|---|---|---|
| GET | `/api/h5p/{missionId}/player-config` | `mission:read` | `h5pJsonPath`, `contentJsonPath`, `librariesPath` a lejátszónak (csak PUBLISHED/APPROVED vagy owner) |
| POST | `/api/h5p/{missionId}/attempts` | `mission:start` | xAPI eredmény beküldése (`@Valid`: score ≥ 0, score ≤ maxScore) → passed esetén CadetMission COMPLETED + `streakService.recordActivity` |
| GET | `/api/h5p/{missionId}/attempts/last` | `mission:start` | Utolsó saját eredmény |
| GET | `/api/h5p/{missionId}/attempts` | `quiz:view_results` + owner | Eredmények a készítőnek |
| PUT | `/api/h5p/{missionId}/settings` | `mission:edit` + owner | `pass_threshold` stb. |
| GET | `/api/internal/h5p/{missionId}/can-edit` | auth | Sidecar hívja (ld. fent) |
| GET/PUT | `/api/admin/h5p/libraries` | `h5p:manage_libraries` | Content type whitelist |

**Sidecar (`/h5p-api`, Lumi `h5p-express` routerek)** — editor AJAX, library-k, `.h5p`
import/export, content mentés. A mentés után a sidecar visszahív a backendre
(`PUT /api/internal/h5p/{missionId}/content-meta`: main_library, title, max_score).

**Új permission-ök** (`DataInitializer`!): `h5p:manage_libraries` (csak ADMIN). A szerkesztés a
meglévő `mission:create`/`mission:edit` + owner-checkre épül.

---

## 5. Folyamatok

### 5.1 Létrehozás (Mission Forge)
1. Forge → új mission → típus: **H5P** → backend létrehozza a `Mission`-t (DRAFT).
2. A Forge szerkesztő nézete H5P esetén a Lumi **`<h5p-editor content-id="new">`** web
   komponenst jeleníti meg: a kadét a **whitelistelt content type-ok** közül választ (pl.
   Interactive Video), és a hivatalos H5P editorral, élő előnézettel rakja össze.
3. Mentés → sidecar eltárolja (`content/{id}/`), visszahív a backendre (meta), `h5p_content`
   létrejön/frissül.
4. Alternatíva ugyanitt: **„.h5p fájl feltöltése”** (Lumi Desktopból / h5p.org-ról exportált
   csomag) → sidecar import → ugyanaz a szerkesztő nyílik meg.
5. Publikálás a meglévő `VerificationStatus` folyamattal (DRAFT → PENDING → APPROVED).

### 5.2 Lejátszás + pontozás
1. `/play/h5p/:id` → `player-config` → **sandboxolt iframe** (`sandbox="allow-scripts"`, NINCS
   `allow-same-origin`) tölti a `h5p-standalone`-t → az iframe nem fér hozzá a
   localStorage-ben/cookie-ban lévő JWT-hez.
2. Az iframe-en belüli kód az xAPI eseményeket figyeli, és csak a **root content**
   (nincs `context.contextActivities.parent`) `completed` vagy `answered` statementjét küldi
   `postMessage`-dzsel a szülőnek (`result.score.raw/max`, `duration`).
3. A szülő (React) ellenőrzi az `origin`-t és a forrás iframe-et, majd `POST …/attempts`.
4. Backend: `percentage ≥ pass_threshold` → teljesítve; nem pontozható típusnál (pl. Accordion,
   Course Presentation kérdés nélkül) a `completed`/„végére ért” esemény = teljesítés.

**Csalás:** a pontszám kliensoldalon keletkezik, tehát hamisítható (ugyanígy a Moodle-ben is).
Gyakorló/tanuló missionökhöz elfogadható; **vizsgához továbbra is a saját, szerveroldalon
pontozott `QUIZ` típus** a javasolt. Védőkorlátok: `score ≤ max_score` (a mentett meta alapján),
rate limit, attempt-előzmény megőrzése.

### 5.3 A szerkesztő megjelenése — beilleszthető-e a mi dizájnunkba?
- **Milyen:** a hivatalos H5P editor űrlap-alapú; a mezőket (szöveg, kép, lista, kérdés-blokk,
  idővonal Interactive Videónál) a content type `semantics.json`-ja generálja. Alapból világos,
  kék-fehér „H5P-s” kinézet, **iframe-ben** fut, tehát a mi oldalunk CSS-e nem hat rá.
- **Amit testre tudunk szabni:**
  - Lumi `customization.global.styles` (H5PEditor és H5PPlayer konstruktor): saját CSS-fájl
    injektálása az editorba és a lejátszóba → **színek, betűk, gombok, sötét űrhajós téma**.
  - `alterLibraryFiles` hook: content type-onként extra CSS/JS.
  - Az újabb content type-ok **CSS theme-változókra** épülnek (`h5p-theme-variables.css`:
    fő szín, háttér, szöveg, feedback színek) → a mi design tokenjeinkre átírhatók.
  - A **keret a miénk**: típusválasztó, fejléc, mentés/előnézet gombok, lépésjelző React-ben,
    a mi komponenseinkkel; a H5P editor csak a „vászon” középen.
- **Amit nem:** a belső szerkezet/elrendezés (mezősorrend, widgetek) csak a H5P editor
  forkolásával változtatható — ezt nem javasoljuk (frissítések elvesznének).
- **Alternatíva teljes dizájn-kontrollhoz:** néhány egyszerű típushoz (Question Set, Drag the
  Words, Fill in the Blanks, Dialog Cards) **saját React-szerkesztő**, ami H5P-kompatibilis
  `content.json`-t generál; a komplex típusok (Interactive Video, Branching Scenario) maradnak a
  téma-zott hivatalos editorban. → **Javaslat: ez a hibrid.** A PoC-fázisban (7. pont)
  képernyőképpel ellenőrizzük, mennyire közelíthető a téma.

---

## 6. Biztonság (a CLAUDE.md checklista szerint)

- **Library = tetszőleges JavaScript.** Új content type (library) telepítése/frissítése **csak
  `h5p:manage_libraries` jogú adminnak**; kadét `.h5p` feltöltésénél a csomagban lévő library-k
  közül csak a már telepített és whitelistelt verziók fogadhatók el, ismeretlen library →
  elutasítás (a Lumi `H5PEditor` `onlyInstallLibraries`/permission-hook-jai ezt támogatják —
  implementáláskor ellenőrizni).
- **Zip-validáció:** méretkorlát (pl. 100 MB, nginx `client_max_body_size` is), zip-slip védelem,
  a H5P spec szerinti fájlkiterjesztés-whitelist (a Lumi alapból ellenőrzi).
- **Izoláció:** a lejátszó sandboxolt iframe-ben fut (ld. 5.2); a statikus `/h5p-static/`
  kiszolgálás `Content-Security-Policy`-vel, `X-Content-Type-Options: nosniff`.
- **Owner-check** minden mutáló úton (backend és sidecar → backend `can-edit`).
- Minden DTO `@Valid` + annotációk; `GlobalExceptionHandler` ne adjon ki nyers üzenetet.
- Sidecar port nincs publikálva; a `legymernok-runner-net`-re **nem** kerül.
- A `content/` mappák mission-törléskor törlődjenek (különben „árva tartalom”, mint a Gitea-repóknál volt, #48).

---

## 7. Ütemezés (javasolt fázisok, mindegyik külön PR-sorozat)

| Fázis | Tartalom | Eredmény |
|---|---|---|
| **0 — PoC (1–2 nap)** | Sidecar Lumi example-szerverből, 2–3 content type kézi telepítése, iframe + xAPI postMessage próbája | Bizonyíték, hogy a lánc működik a mi nginx/JWT környezetünkben |
| **1 — Lejátszás + `.h5p` feltöltés** | `MissionType.H5P`, Flyway, `h5p_content`/`h5p_attempt`, feltöltés → import, `/play/h5p/:id`, pontozás, XP/streak, törlés-takarítás | Kész H5P csomagok már missionként használhatók |
| **2 — Interaktív szerkesztő a Forge-ban** | `<h5p-editor>` beágyazása, mentés-callback, auth/owner-check a sidecarban, előnézet | Böngészőben létrehozható H5P feladat |
| **3 — Admin & minőség** | Content type whitelist UI, eredmény-statisztika a készítőnek, Cypress E2E (létrehozás → lejátszás → teljesítés), backup a `h5p-data` volume-ra | Üzemeltethető, mérhető |
| **4 — Opcionális** | AI-asszisztens: leírásból `content.json` generálás (pl. Question Set, Drag the Words) a meglévő AI service-szel; H5P beágyazása `CONTENT` mission markdownjába | Gyorsabb tartalomgyártás |

Javasolt kezdő content type whitelist: Interactive Video, Course Presentation, Branching
Scenario, Interactive Book, Question Set, Drag and Drop, Drag the Words, Fill in the Blanks,
Mark the Words, Image Hotspots, Find the Hotspot, Dialog Cards, Memory Game, Accordion.

---

## 8. Nyitott kérdések (döntés kell)

1. **Ki hozhat létre H5P missiont?** Csak admin, vagy minden kadét (`mission:create`)?
   Javaslat: 1. fázisban csak admin, később kadétoknak is a whitelist szűkebb részével.
2. **GPL-3 sidecar** rendben van-e üzletileg? (Alternatíva: csak `.h5p` feltöltés + MIT
   lejátszó, szerkesztő nélkül — ez a 2. fázis elhagyását jelenti.)
3. **Content type-ok forrása:** a sidecar a hivatalos H5P Hub-ról töltse le őket (kimenő
   kapcsolat h5p.org felé), vagy kézzel, admin által feltöltött csomagból telepítsünk?
   Javaslat: Hub, admin jóváhagyással.
4. **Tárolás:** helyi docker volume (egyszerű, a meglévő backup-mintába illeszthető) vs.
   Gitea-repó missionönként (verziózás, de a bináris médiák nagyok). Javaslat: volume.
5. **Videók:** Interactive Videónál feltöltött videó vagy csak YouTube-link? (Tárhely!)
   Javaslat: kezdetben csak YouTube/külső URL, feltöltés max. 100 MB.
6. Pontozás: legyen-e próbálkozás-limit és melyik eredmény számít (legjobb/utolsó)?
   Javaslat: korlátlan, a legjobb számít (Moodle default-hoz hasonlóan).

---

Források: [h5p-standalone](https://github.com/tunapanda/h5p-standalone) ·
[npm h5p-standalone](https://www.npmjs.com/package/h5p-standalone) ·
[Lumi H5P-Nodejs-library áttekintés](https://lumieducation.github.io/H5P-Nodejs-library/documents/Overview.html) ·
[Integrating the core library](https://lumieducation.github.io/H5P-Nodejs-library/documents/Basic_usage.Integrating_the_core_library.html) ·
[@lumieducation/h5p-server](https://www.npmjs.com/package/@lumieducation/h5p-server) ·
[@lumieducation/h5p-express](https://www.npmjs.com/package/@lumieducation/h5p-express) ·
[Lumi docs](https://docs.lumi.education/) ·
[H5P és xAPI](https://h5p.org/node/2397)

---

## 9. Frissítés (2026-12-01): saját szerkesztő a `semantics.json` alapján — a dilemma feloldása

**A dilemma:** a külső (hivatalos H5P / Lumi) szerkesztő beemelése nem egységes a dizájnunkkal és
nem elég intuitív, a teljes kézi újraírás típusonként viszont túl sok idő.

**A kulcs:** a hivatalos H5P editor maga sem kézzel írt típusonként — egy **generikus
űrlap-renderer**, ami minden content type `semantics.json`-jából generálja az űrlapot (ld.
`docs/reference/h5p/h5p-org/semantics.md`: *„The semantics are used to generate the generic editor
for H5P libraries”*). A `.h5p` fájl egy zip: `h5p.json` (meta + függőségek) +
`content/content.json` (a semantics szerinti adat) + médiafájlok + (opcionálisan) a library-k.
→ **Ugyanezt a generikus renderert megírhatjuk a saját React-komponenseinkkel**, a saját
dizájnunkban; egyszer kell megírni, és utána *minden* típushoz működik.

**Mérés a letöltött 31 content type `semantics.json`-ján** (`docs/reference/h5p/content-types/`):

| Mit kell megírni | Darab | Lefedi |
|---|---|---|
| 11 alap mezőtípus: `text`, `number`, `boolean`, `select`, `group`, `list`, `library`, `image`, `video`, `audio`, `file` | egyszer | minden típus alapja |
| Egyszerű widgetek: `html` (rich text), `textarea`, `showWhen` (feltételes mező), `colorSelector`, `radioGroup`, `none`, `selectToggleFields`, `timecode`, `duration`, `linkWidget` | ~10 kicsi | — |
| **→ ezzel kész, saját dizájnban:** Question Set, Multiple Choice, Single Choice Set, True/False, Fill in the Blanks, Drag the Words, Mark the Words, Dialog Cards, Flashcards, Memory Game, Accordion, Summary, Essay, Timeline, Column, Interactive Book (keret), Arithmetic Quiz, Guess the Answer, Sort Paragraphs, Crossword, Image, Text, Advanced Text | **~23 típus** | |
| **Vizuális „vászon” widgetek** (csak ezekhez kell egyedi UI): `interactiveVideo` (idővonal), `coursepresentation` (dia-szerkesztő), `branchingScenario` (döntési fa), `dragQuestion` (drag&drop vászon), `imageCoordinateSelector`/`imageHotspotQuestion` (pont a képen) | 6 | Interactive Video, Course Presentation, Branching Scenario, Drag and Drop, Image Hotspots, Find the Hotspot |

**Javasolt (módosított) irány — „generikus saját editor + fokozatos vásznak”:**
1. **Saját `SemanticsForm` React-komponens** (~11 mezőtípus + ~10 widget) → ~23 típus azonnal
   szerkeszthető, teljesen a mi dizájnunkban, reszponzívan.
2. **Típusonként opcionális „okos” nézet**: a gyakori típusokhoz (pl. Question Set, Drag the
   Words) a generikus űrlap helyett/mellett barátságosabb, gamifikált szerkesztő — ugyanazt a
   `content.json`-t állítja elő, tehát nincs kockázat.
3. **A 6 vászon-widget** prioritás szerint, egyenként (javaslat: Image Hotspots → Drag and Drop →
   Interactive Video → Branching Scenario → Course Presentation). Amíg egy nincs kész, az a típus
   `.h5p` feltöltéssel (Lumi Desktopból) használható.
4. **Csomagolás**: a backend állítja össze a `h5p.json`-t (mainLibrary + preloadedDependencies a
   `library.json`-okból) és zipeli → szabványos `.h5p`, bármely H5P-rendszerbe (Moodle is)
   exportálható. Lejátszás továbbra is `h5p-standalone`-nal (MIT).
5. **Library-k** (a lejátszáshoz szükséges JS/CSS) admin által telepítve, verzió-pinnelve; a
   szerkesztőnk a telepített verzió `semantics.json`-ját olvassa → content type frissítéskor
   automatikusan követi az új mezőket.

**Mi esik ki ezzel?** A Lumi/GPL sidecar és az iframe-es hivatalos editor (2. fázis eredeti
terve) — ez a GPL-kérdést (8/2. pont) is megszünteti. Ami marad külső: csak a lejátszó (MIT) és
a content type library-k (MIT).

**Becslés (nagyságrend):** generikus renderer + csomagolás ~2–3 hét; vásznak darabonként
~1–2 hét. Összevetésül: 31 típus egyenkénti kézi szerkesztője több hónap lenne.
