# H5P — fejlesztési terv (hogyan és milyen sorrendben)

> Dátum: 2026-12-06 · Mit építünk: `plans/h5p_megvalositas_1kor.md` · Dizájn: `plans/h5p-design/` (00-alapok
> 1.5 = QUIZ-dizájn) · Döntések: D-23, D-24, D-25, D-28
>
> **Döntések (2026-12-07, @norbi):** kis PR-ok egy gyűjtőágon; **a kvíz-típusokkal kezdünk** (a hivatalos
> lejátszó a natív kvízek után jön); H5P-tartalmat eleinte csak admin hoz létre, de **saját, finom
> jogosultságokkal** (ld. 1.1), hogy később moderátor szerepkör is kaphassa; **egyszerre egy agent** dolgozik,
> sorban. Nyitott: világos témán is fekete retro nézet (addig: igen).

---

## 1. Munkamód

- **Ágak:** `feat/h5p` gyűjtőág a `main`-ből. Minden lépés külön ág (`feat/h5p-01-…`), PR a `feat/h5p`-be.
  A `feat/h5p` hetente `main`-ről frissül (merge), a végén egy PR megy `main`-be.
- **Feature flag:** `h5p_missions` (alapból KI, a V10 `navigator_academy` mintájára). Kikapcsolva a H5P végpontok
  404-et adnak, és a felületen nem jelenik meg a típus. Így a részeredmény élesbe is kerülhet kockázat nélkül, és
  bekapcsolás előtt a teljes kör élőben tesztelhető.
- **Flyway-szám:** a migráció számát a PR nyitásakor foglaljuk le (a `main` legutóbbi `V*` +1; jelenleg V12), mert
  más PR-ok is hoznak migrációt (ld. V10 ütközés).
- **Minden PR-ban:** kis commitok; backend unit + controller security teszt; frontend Vitest; `tsc --noEmit`;
  3+ fájlnál `code-quality-reviewer`; a CLAUDE.md biztonsági ellenőrzőlistája (owner-check, `@Valid`,
  nincs nyers `ex.getMessage()`, nincs publikált port).
- **Kész egy PR, ha:** a PR leírásában szereplő elfogadási feltételek teljesülnek, a tesztek zöldek, és a
  felületi PR-oknál mobil (360 px) és desktop képernyőkép van csatolva.

### 1.1 Jogosultságok (új permissionök)

| Permission | Mire jogosít | ADMIN | CONTENT_CREATOR | CADET |
|---|---|---|---|---|
| `h5p:create` | H5P-misszió létrehozása (új vagy `.h5p`-ből) | ✓ | – | – |
| `h5p:edit` | saját H5P-tartalom szerkesztése | ✓ | – | – |
| `h5p:edit_any` | bárki H5P-tartalmának szerkesztése | ✓ | – | – |
| `h5p:delete` / `h5p:delete_any` | saját / bármely H5P-misszió törlése | ✓ | – | – |
| `h5p:import` | `.h5p` fájl feltöltése | ✓ | – | – |
| `h5p:export` | `.h5p` letöltése (saját; `edit_any`-vel bármelyik) | ✓ | – | – |
| `h5p:view_results` | a saját H5P-missziók kadét-eredményeinek megtekintése (`edit_any`-vel bármelyiké) | ✓ | – | – |
| `h5p:manage_libraries` | új H5P-típus (library) telepítése, engedélyezése — futtatható kódot hoz be | ✓ | – | – |

- Felvétel a `DataInitializer`-be, mindegyik az ADMIN-hoz. **Moderátor:** a szerepkör-kezelő felületen új,
  saját szerepkörként hozható létre (pl. `h5p:create`, `h5p:edit`, `h5p:edit_any`, `h5p:import`,
  `h5p:export`, `h5p:view_results`; `manage_libraries` nélkül). Figyelem: a `DataInitializer` minden indításkor
  **felülírja** a beépített szerepkörök (ADMIN, CADET, CONTENT_CREATOR) jogait, ezért a moderátor mindig külön,
  új szerepkör legyen, ne egy beépített módosítása.
- **A H5P-jogok a meglévő mission-végpontokon is érvényesek:** ha egy misszió típusa `H5P`, akkor a sima
  `mission:create`/`mission:edit`/`mission:delete` mellett a megfelelő `h5p:*` jog is kell (a `MissionService`
  ellenőrzi). Enélkül egy kadét a `mission:create` jogával a sima misszió-végponton keresztül H5P-missziót hozhatna létre.
- A felületen a H5P-típus és az import gomb csak a joggal rendelkezőknek jelenik meg.

---

## 2. PR-lista (sorban, egy agent)

Jelölés: **[B]** backend, **[F]** frontend, **[I]** infra. A becslés egy fejlesztőre vonatkozik. Minden PR a
`feat/h5p` gyűjtőágba megy, a következő csak az előző merge-e után indul.

### PR 1 — Backend alap + jogosultságok [B][I] · ~1,5 hét
- `MissionType.H5P` + migráció (`V12__h5p_support.sql`, a szám PR-nyitáskor ellenőrizve): CHECK constraint,
  `h5p_content`, `h5p_attempt`, `h5p_missions` feature flag.
- Az 1.1 pont összes `h5p:*` permissionje a `DataInitializer`-ben (ADMIN), és ezek ellenőrzése a
  `MissionService` létrehozás/szerkesztés/törlés útjain is, ha a típus `H5P`.
- Csomagok: `model/h5p`, `repository/h5p`, `service/h5p` (`H5PContentService`, `H5PPackageService`),
  `web/h5p/H5PController`, `dto/h5p`, `H5PFeatureGateFilter`; natív-típus regiszter (gépnév + fő verzió).
- `.h5p` import (`h5p:import`): méretkorlát, zip-slip, kiterjesztés-whitelist, `h5p.json` validálás; ebben a
  körben **csak a natív regiszterben lévő típus** fogadható el (a többi a PR 6-tól). A csomag library-jait nem
  telepítjük, csak a `content.json`-t és a médiát tároljuk (`/data/h5p/content/{contentId}/`).
- Export (`h5p:export`): `h5p.json` + `content/`; a library-k nélküli csomagot a Moodle és a h5p.org is
  befogadja, ha ott a típus telepítve van.
- Végpontok: import, export, editor-GET, content-PUT (`@Valid`). Owner-check a `requireMissionEditAccess`
  mintájára (`h5p:edit` saját, `h5p:edit_any` bármely). Mission törlésekor a tárolt fájlok is törlődnek.
- [I] `docker-compose.yml`: `h5p_data` volume (backend, írható); nginx `client_max_body_size` az import útvonalra.
- **Tesztek:** controller security tesztek minden végpontra és permissionre (admin ✓, kadét ✗, saját vs. más
  tartalma), zip-slip, túl nagy fájl, tiltott kiterjesztés, nem támogatott típus; import→export oda-vissza.
- **Elfogadás:** flag kikapcsolva 404; kadét `mission:create`-tel sem tud H5P-missziót létrehozni; egy
  h5p.org MC `.h5p` importálható és exportálható.

### PR 2 — Közös natív alap + feleletválasztós és igaz/hamis [B][F] · ~2 hét · függ: PR 1
- [B] `H5PScorer` interfész + regiszter; `MultiChoiceScorer`, `TrueFalseScorer`. `GET /play`: tartalom
  **helyes válaszok nélkül**; `POST /attempts`: szerver oldali pontozás (`SERVER`), részletes visszajelzés,
  teljesítéskor `CadetMission` COMPLETED + `streakService.recordActivity`; `GET /attempts/last`.
- [F] `types/h5p.ts`, API-függvények a `client.ts`-ben; `pages/play/H5PMissionPage.tsx` + `play/h5p/:missionId`
  útvonal a `MissionPlayerShell`-ben; `H5PPlayer` belépési pont.
- [F] `theme/retroQuiz.ts` (a QUIZ színei közös konstansként, a QUIZ maga nem változik); `components/h5p/shared/`:
  `TaskCard`, `ChoiceTile`, `FeedbackBanner`, `ScoreCounter`, `RichText` (DOMPurify), `MediaImage`; `theme/motion.ts`.
- [F] `MultiChoicePlayer`, `TrueFalsePlayer` + okos szerkesztők (`editors/`, a `QuizBuilder`/`OptionRow`
  mintájára); `MissionEditorPage`: H5P típus-panel (új feladat típusválasztóval vagy `.h5p` import), csak a
  joggal rendelkezőknek látszik.
- **Előtte:** a pontozási szabályok egyeztetése a hivatalos JS-forrással (`h5p-multi-choice`, `h5p-true-false`).
- **Tesztek:** Java pontozó-tesztek (levonás, `singlePoint`, üres válasz); a `/play` válasz nem tartalmaz helyes
  választ; Vitest a lejátszókra és szerkesztőkre; Cypress: létrehozás → kitöltés → pont.
- **Elfogadás:** admin létrehoz és kitöltet egy MC és egy igaz/hamis feladatot; egy h5p.org MC `.h5p` importálva
  natívan fut, szerkeszthető, exportálva visszatölthető; mobil és desktop képernyőkép a QUIZ-dizájnban.

### PR 3 — Villámkvíz [B][F] · ~1 hét · függ: PR 2
- `SingleChoiceSetScorer`, `SingleChoiceSetPlayer` (gyors, automatikusan továbblépő kártyák, sorozat-számláló),
  szerkesztő. Tesztek és elfogadás: mint a PR 2-ben.

### PR 4 — Hézagkitöltés + szóbehúzás [B][F] · ~2 hét · függ: PR 2
- Közös szöveg-parser (`*szó*`, `*szó/alternatíva*`, `*szó:tipp*`) a backendben és a frontenden, közös tesztesetekkel.
- `BlanksScorer` (`caseSensitive`, alternatívák, `acceptSpellingErrors`), `DragTextScorer`.
- `BlanksPlayer` (gépelés, mobil billentyűzet kezelése), `DragTextPlayer` (tap-to-place, mint a mostani
  `FillInBlankView`, + húzás `@dnd-kit`-tel, billentyűzettel is).
- Szerkesztő: szó kijelölése a szövegben → „hézag lesz” gomb, nincs csillag-gépelés.
- **Elfogadás:** hivatalos Blanks és Drag Text példák natívan, mobilon kényelmesen kitölthetők.

### PR 5 — Kérdéssor [B][F] · ~1,5 hét · függ: PR 2–4
- `QuestionSetScorer` (gyermekek összege, `passPercentage`); gyermek-szerződés (`H5PChildHandle`, ld.
  `plans/h5p-design/13-question-set.md` 6. pont); bevezető oldal, haladás, eredményoldal a QUIZ-stílusban.
- Szerkesztő: kérdések listája fel/le gombokkal, új kérdésnél típusválasztó (a natív típusok közül).
- **Elfogadás:** egy 5 kérdéses, vegyes típusú kérdéssor létrehozható, kitölthető, összpontszámot ad.

### PR 6 — Hivatalos lejátszó a ritkább típusokhoz [B][F][I] · ~1,5 hét · függ: PR 2
- **Első 1–2 nap: próba** — `h5p-standalone` + 3 hivatalos példa (Memory Game, Image Hotspots, Accordion)
  sandboxolt iframe-ben, retro stíluslappal; képernyőképek a PR-ban. Kérdések: mennyire hozható a QUIZ-kinézetre,
  elrejthetők-e a H5P gombjai és vezérelhetők-e `RetroButton`-ról, működik-e az xAPI `postMessage` sandboxban.
- [B] `h5p_library` tábla (új migráció), library-telepítés `h5p:manage_libraries`-szel; az import ettől kezdve
  nem natív típust is elfogad, ha a library telepített és engedélyezett. `POST /attempts` `CLIENT_XAPI` forrással
  (`score ≤ max_score`). A kérdéssorban nem natív gyermek is futhat.
- [I] frontend nginx `location /h5p-files/` a volume-ról, csak olvasható mount, `nosniff`, CSP.
- [F] `FallbackH5PPlayer` (iframe `allow-same-origin` nélkül, `postMessage` ellenőrzés, retro CSS); admin
  felület a telepített típusokhoz.
- **Elfogadás:** egy Memory Game `.h5p` a Shellben fut, a teljesítés pontot ad; nem-admin nem tud új típust telepíteni.

### PR 7 — Befejezés és élesítés [I][F] · ~3–4 nap · függ: mind
- Cypress E2E a teljes körre; mobil és desktop képernyőképek; `h5p_data` volume felvétele a szerver mentésébe
  (`~/homelab` minta); `feat/h5p` → `main` PR; élesítés után **élő funkcionális teszt** (import, lejátszás,
  pontozás, export → Moodle-be visszatöltés), utána a flag bekapcsolása.

---

## 3. Ütemezés (egy agent, sorban)

```
hét:      1    2    3    4    5    6    7    8    9   10   11
PR 1     ███████
PR 2            ██████████
PR 3                      █████
PR 4                           ██████████
PR 5                                     ███████
PR 6                                            ███████
PR 7                                                   ███
```

**Összesen kb. 10–11 hét.** A PR 2 után az admin már használható feleletválasztós és igaz/hamis feladatokat hoz
létre (a flag bekapcsolható tesztcsoportra), a PR 6 után bármely `.h5p` lejátszható.

---

## 4. Kockázatok

| Kockázat | Hatás | Kezelés |
|---|---|---|
| A hivatalos lejátszó gombjai nem vezérelhetők kívülről | a ritkább típusok kinézete eltér | a PR 6 eleji próba méri fel; ha nem megy, a H5P gombjai látszanak, retro stílussal |
| A pontozás eltér a hivatalostól | importált tartalom más pontot ad | hivatalos JS-forrás egyeztetése minden pontozó előtt + tesztek a hivatalos példákkal |
| Flyway-szám ütközés más PR-ral | induláskor hiba | a szám a PR nyitásakor foglalva, merge előtt ellenőrizve |
| Library = futtatható JS | XSS / adatlopás | csak `h5p:manage_libraries` telepít, sandbox iframe `allow-same-origin` nélkül, CSP |
| H5P-jog megkerülése a sima mission-végponton | jogosulatlan H5P-misszió | `MissionService` típusfüggő `h5p:*` ellenőrzés + security teszt (PR 1) |
| Nagy médiafájlok | tárhely, mentés | 50 MB korlát, videó eleinte csak külső link |

---

## 5. Indulás

A PR 1 a jóváhagyás után indulhat: `feat/h5p` gyűjtőág a `main`-ből, majd `feat/h5p-01-backend-alap`.
