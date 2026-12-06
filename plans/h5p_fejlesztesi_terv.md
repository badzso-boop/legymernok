# H5P — fejlesztési terv (hogyan és milyen sorrendben)

> Dátum: 2026-12-06 · Mit építünk: `plans/h5p_megvalositas_1kor.md` · Dizájn: `plans/h5p-design/` (00-alapok
> 1.5 = QUIZ-dizájn) · Döntések: D-23, D-24, D-25, D-28
>
> **Feltételezések** (a 2026-12-04-i nyitott kérdésekre, amíg nincs más döntés): gyűjtőág + kis PR-ok;
> a meglévő QUIZ/FILL_IN_BLANK változatlan; H5P-missziót eleinte csak admin hoz létre; világos témán is
> fekete retro nézet. Ha ezek közül bármelyik változik, csak az érintett PR-t kell módosítani.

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

---

## 2. PR-lista

Jelölés: **[B]** backend, **[F]** frontend, **[I]** infra. A becslés egy fejlesztőre vonatkozik.

### PR 0 — Próba (PoC), nem merge-elődik · 1–2 nap
- `h5p-standalone` + 3 hivatalos példa-`.h5p` (h5p.org: Multiple Choice, Memory Game, Image Hotspots) egy
  ideiglenes oldalon, sandboxolt iframe-ben, retro stíluslappal.
- **Kérdések, amire választ ad:** mennyire hozható a QUIZ-kinézetre? Elrejthetők-e a H5P gombjai, és vezérelhető-e
  `RetroButton`-ról (`instance.showSolutions()`, `resetTask()`, „check”)? Működik-e az xAPI `postMessage` sandboxban?
- **Kimenet:** képernyőképek (mobil/desktop) + rövid jelentés a PR-ban → döntés a 3. PR részleteiről.

### PR 1 — Backend alap [B][I] · ~1,5 hét
- `MissionType.H5P` + `V12__h5p_support.sql`: CHECK constraint, `h5p_content`, `h5p_library`, `h5p_attempt`,
  `h5p_missions` feature flag, `h5p:manage_libraries` permission (+ `DataInitializer`, ADMIN-hoz rendelve).
- Csomagok: `model/h5p`, `repository/h5p`, `service/h5p` (`H5PContentService`, `H5PPackageService`,
  `H5PLibraryService`), `web/h5p/H5PController`, `dto/h5p`, `H5PFeatureGateFilter`.
- `.h5p` import: méretkorlát, zip-slip, kiterjesztés-whitelist, `h5p.json` validálás, ismeretlen library csak
  adminnak; tárolás `/data/h5p/content/{contentId}/`. Export: zip a `h5p.json`, `content/` és a library-k alapján.
- Végpontok: import, export, editor-GET, content-PUT (`@Valid`), admin library-lista. Owner-check a
  `requireMissionEditAccess` mintájára. Mission törlésekor a tárolt fájlok is törlődnek.
- [I] `docker-compose.yml`: `h5p_data` volume (backend: írható). nginx: `client_max_body_size` az import útvonalra.
- **Tesztek:** zip-slip, túl nagy fájl, tiltott kiterjesztés, idegen user importja (403), ismeretlen library
  nem-adminnal; import→export oda-vissza a hivatalos példafájlokkal.
- **Elfogadás:** egy h5p.org-ról letöltött `.h5p` importálható és exportálható; a flag kikapcsolva 404-et ad.

### PR 2 — Hivatalos lejátszó (fallback) [B][F][I] · ~1 hét · függ: PR 1 (+ PR 0 eredménye)
- [I] frontend nginx `location /h5p-files/` a `h5p_data` volume-ról, csak olvasható mount, `nosniff`, CSP.
- [B] `GET /play` (fallback esetén lejátszó-konfig), `POST /attempts` `CLIENT_XAPI` forrással, `score ≤ max_score`;
  teljesítéskor `CadetMission` COMPLETED + `streakService.recordActivity`.
- [F] `types/h5p.ts`, API-függvények a `client.ts`-ben; `pages/play/H5PMissionPage.tsx` +
  `play/h5p/:missionId` útvonal; `components/h5p/players/FallbackH5PPlayer.tsx` (iframe, `postMessage`
  ellenőrzés, retro CSS); `H5PPlayer` belépési pont a natív-típus regiszterrel (még üres).
- [F] `MissionEditorPage`: H5P típus → „.h5p feltöltése” panel (admin).
- **Tesztek:** Vitest a `postMessage` szűrésre (rossz origin/forrás eldobva); Cypress: feltöltés → lejátszás →
  teljesítés.
- **Elfogadás:** egy Memory Game `.h5p` a Shellben fut, a teljesítés pontot ad.

### PR 3 — Közös natív alap + feleletválasztós és igaz/hamis [B][F] · ~1,5 hét · függ: PR 2
- [F] `theme/retroQuiz.ts` (a QUIZ színei közös konstansként, a QUIZ maga nem változik);
  `components/h5p/shared/`: `TaskCard`, `ChoiceTile`, `FeedbackBanner`, `ScoreCounter`, `RichText` (DOMPurify),
  `MediaImage`; motion presetek (`theme/motion.ts`).
- [B] `H5PScorer` interfész + regiszter; `MultiChoiceScorer`, `TrueFalseScorer`; a `/play` natív típusnál
  **helyes válaszok nélkül** adja a tartalmat; `/attempts` natívnál szerver oldalon pontoz (`SERVER`) és részletes
  visszajelzést ad.
- [F] `MultiChoicePlayer`, `TrueFalsePlayer` + okos szerkesztők (`editors/`, a `QuizBuilder`/`OptionRow` mintájára).
- **Előtte:** a pontozási szabályok egyeztetése a hivatalos JS-forrással (`h5p-multi-choice`, `h5p-true-false`).
- **Tesztek:** Java pontozó-tesztek a hivatalos viselkedés eseteire (levonás, `singlePoint`, üres válasz);
  ellenőrzés, hogy a `/play` válasz nem tartalmaz `correct` mezőt; Vitest a lejátszókra és szerkesztőkre.
- **Elfogadás:** egy h5p.org MC `.h5p` importálva natívan fut, szerkeszthető, exportálva visszatölthető.

### PR 4 — Villámkvíz [B][F] · ~1 hét · függ: PR 3
- `SingleChoiceSetScorer`, `SingleChoiceSetPlayer` (gyors, automatikusan továbblépő kártyák, sorozat-számláló),
  szerkesztő. Tesztek és elfogadás: mint a PR 3-ban.

### PR 5 — Hézagkitöltés + szóbehúzás [B][F] · ~2 hét · függ: PR 3
- Közös szöveg-parser (`*szó*`, `*szó/alternatíva*`, `*szó:tipp*`) a backendben és a frontenden, közös tesztesetekkel.
- `BlanksScorer` (`caseSensitive`, alternatívák, `acceptSpellingErrors`), `DragTextScorer`.
- `BlanksPlayer` (gépelés, mobil billentyűzet kezelése), `DragTextPlayer` (tap-to-place, mint a mostani
  `FillInBlankView`, + húzás `@dnd-kit`-tel, billentyűzettel is).
- Szerkesztő: szó kijelölése a szövegben → „hézag lesz” gomb, nincs csillag-gépelés.
- **Elfogadás:** hivatalos Blanks és Drag Text példák natívan, mobilon kényelmesen kitölthetők.

### PR 6 — Kérdéssor [B][F] · ~1,5 hét · függ: PR 3–5
- `QuestionSetScorer` (gyermekek összege, `passPercentage`); gyermek-szerződés (`H5PChildHandle`, ld.
  `plans/h5p-design/13-question-set.md` 6. pont); bevezető oldal, haladás, eredményoldal a QUIZ-stílusban.
- Szerkesztő: kérdések listája fel/le gombokkal, új kérdésnél típusválasztó (a natív típusok közül).
- Ha a sorban nem natív típus is van: az a gyermek a fallback lejátszóval fut a soron belül.

### PR 7 — Befejezés és élesítés [I][F] · ~3–4 nap · függ: mind
- Cypress E2E a teljes körre; mobil és desktop képernyőképek; `h5p_data` volume felvétele a szerver mentésébe
  (`~/homelab` minta); `feat/h5p` → `main` PR; élesítés után **élő funkcionális teszt** (import, lejátszás,
  pontozás, export → Moodle-be visszatöltés), utána a flag bekapcsolása.

---

## 3. Ütemezés

```
hét:      1    2    3    4    5    6    7    8    9   10
PR 0     ██
PR 1     ░███████
PR 2              █████
PR 3                   ████████
PR 4                           █████
PR 5                           ██████████        (a PR 4-gyel párhuzamosan mehet)
PR 6                                     ████████
PR 7                                             ███
```

**Összesen kb. 9–10 hét** egy fejlesztővel. A PR 4 és a PR 5 párhuzamosítható (pl. két agent külön worktree-ben),
ezzel kb. 1,5 hét nyerhető. A PR 2 után minden H5P-tartalom már lejátszható a fallback lejátszóval.

---

## 4. Kockázatok

| Kockázat | Hatás | Kezelés |
|---|---|---|
| A hivatalos lejátszó gombjai nem vezérelhetők kívülről | a fallback típusok kinézete eltér | PR 0 méri fel; ha nem megy, a H5P gombjai látszanak, retro stílussal |
| A pontozás eltér a hivatalostól | importált tartalom más pontot ad | hivatalos JS-forrás egyeztetése minden pontozó előtt + tesztek a hivatalos példákkal |
| Flyway-szám ütközés más PR-ral | induláskor hiba | a szám a PR nyitásakor foglalva, merge előtt ellenőrizve |
| Library = futtatható JS | XSS / adatlopás | csak admin telepít, sandbox iframe `allow-same-origin` nélkül, CSP |
| Nagy médiafájlok | tárhely, mentés | 50 MB korlát, videó eleinte csak külső link |

---

## 5. Döntést kér (az 1. PR előtt)

1. Rendben vannak-e a fenti feltételezések (gyűjtőág + 7 PR, QUIZ marad, csak admin, fekete retro)?
2. Ki fejleszt: egy agent sorban, vagy két agent párhuzamosan (PR 4 ‖ PR 5)?
3. Indulhat-e a PR 0 (próba)?
