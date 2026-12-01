# H5P-típusok saját megvalósítása — közös tervezési alapok

> Dátum: 2026-12-01 · Státusz: tervezet · Kapcsolódik: `plans/h5p_support.md` (9. pont),
> `plans/frontend_redesign_2026.md` (2. alapelvek, 6. `MissionPlayerShell`),
> `docs/reference/h5p/` (spec, `semantics.json`-ok)
>
> Ez a dokumentum minden típus-terv (`plans/h5p-design/NN-*.md`) **közös szabálykönyve**.
> A típus-tervek csak az ettől való eltérést / a típus-specifikus részt írják le.

---

## 1. Architektúra-döntés: natív lejátszó + natív szerkesztő, H5P-kompatibilis adat

A felhasználói visszajelzés (Moodle/H5P: nem reszponzív, idegen dizájn, eldugott funkciók) miatt
a terv **túllép** a `h5p_support.md` 9. pontján: nemcsak a szerkesztő, hanem **a lejátszó is
saját React-komponens** lesz, a mi design systemünkben.

| Réteg | Megoldás |
|---|---|
| **Adatformátum** | Az adott H5P típus `content.json`-ja (a `semantics.json` szerint) — 1:1, saját mezők nélkül. Saját kiegészítő adat (XP-szorzó, téma-illusztráció) külön `legymernok` kulcs alatt a mission-rekordban, NEM a `content.json`-ban. |
| **Lejátszó** | `H5PNativePlayer` → `mainLibrary` alapján a típus saját React lejátszója (`players/<Type>Player.tsx`). |
| **Fallback** | Ha egy típusnak még nincs natív lejátszója: `h5p-standalone` sandboxolt iframe-ben, téma-CSS-sel (ld. `h5p_support.md` 5.2/5.3). Így bármely `.h5p` azonnal futtatható. |
| **Szerkesztő** | Generikus `SemanticsForm` (a `semantics.json`-ból) + típusonként opcionális „okos” szerkesztő + 6 vászon-widget (ld. `h5p_support.md` 9.). |
| **Import/Export** | `.h5p` zip be/ki: a `content.json` + média; exportkor a hivatalos library-kat csatoljuk → Moodle-be is feltölthető, és ott a hivatalos lejátszóval fut. |

**Következmény:** a natív lejátszónak a hivatalos H5P viselkedését *funkcionálisan* kell követnie
(ugyanaz a `content.json` ugyanazt a feladatot jelentse, ugyanaz a pontozás), de a megjelenés és az
animáció teljesen a miénk.

---

## 1.5 Vizuális referencia: a meglévő QUIZ lejátszó (döntés, 2026-12-01)

**Minden H5P típus lejátszója és szerkesztője a mostani QUIZ misszió dizájnját követi.** Forrás:
`frontend/src/components/forge/quiz/` (`QuizPlayer.tsx`, `QuestionCardView.tsx`, `QuizSidebar.tsx`,
`QuestionCard.tsx`, `OptionRow.tsx`) + `components/RetroButton.tsx` + `styles/RetroUI.css`. Ez a szakasz
**felülírja** a 2. pontot és a típus-tervek ettől eltérő vizuális részleteit (glassmorphism, lekerekített
csempék, csillagpor). A layout, az interakció, a pontozás és a szerkesztő-logika a típus-tervek szerint marad.

| Elem | QUIZ-minta (ezt kell követni) |
|---|---|
| Háttér | fekete (`#000`), a kártya `#0a0a0a`, `2px solid #333` keret, `box-shadow: 0 0 20px rgba(0,0,0,.5)` |
| Forma | **szögletes** kártyák és csempék (nincs radius), retro-terminál hatás |
| Betű | `monospace` mindenhol (kérdés `h5`, válasz `body1`, meta `caption`) |
| Kérdés / feladat-szöveg | bal oldali `4px solid #ffb000` (amber) sáv, `pl: 2` |
| Kiválasztott állapot | amber `#ffb000` (szöveg + kontroll), alap szöveg `#aaa`, inaktív kontroll `#444` |
| Hover | `rgba(255,255,255,0.05)` háttér |
| Helyes / haladás | zöld `#32cd32` (progress-bar, „multi” jelzés, helyes válasz keret) |
| Hibás / sürgős | piros `#ff4444` + `text-shadow: 0 0 10px #f00` (pl. timer < 60 s) |
| Fejléc | `[PROGRESS: 3 / 10]` monospace caption, jobbra óra-ikon + `MM:SS` (amber, < 60 s piros), alatta 4 px-es `LinearProgress` (`#222` sín, zöld sáv) |
| Kártya-címkék | a kártya felső szélére „ráültetett” kis címkék: balra a típus/mód (pl. `SINGLE` / `MULTI`), jobbra `VALUE: 10 PTS`; `#222` háttér, `1px` keret, `0.7rem` monospace |
| Gombok | `RetroButton` (kerek arcade-gomb, lenyomáskor 4 px süllyedés + glow): **kék** = vissza, **sárga** = tovább, **zöld** = befejezés/ellenőrzés, **piros** = bezárás/újra. Mindig a `MissionPlayerActions` sávban. |
| Szerkesztő | `QuizSidebar`/`QuestionCard` mintája: `#0a0a0a` panel, `2px #333` elválasztó, input keret `#333` → hover/fókusz amber, label `#888` monospace, helyes opció zöld keret |

**Animáció a retro stílushoz igazítva** (a 4. pont tokenjei maradnak, csak a „kinézet” változik):
helyes → zöld keret villan (2× 80 ms) + `✓`; hibás → piros keret + rázás (240 ms); kiválasztás → amber
szín 120 ms alatt; befejezés → pontszám „terminál-számláló” (számok pörögnek, monospace), `+XP` amber
felirat; a csillagpor/konfetti és a glassmorphism **nem** használandó. `prefers-reduced-motion` szabályai
változatlanok.

**Megvalósítási megjegyzés:** a QUIZ jelenleg nyers hex színeket használ. A H5P-komponensek ezeket közös
konstansokból (`theme/retroQuiz.ts`: `amber`, `green`, `red`, `panel`, `border`…) vegyék, ne másolják. Így
a QUIZ maga is átállítható rájuk, és ha később Light témára is kell változat, egy helyen módosítható.
Nyitott: Light témán is a fekete retro-nézet maradjon-e (jelenleg a QUIZ témától független)?

---

## 2. Design-tokenek és témák

> **Megjegyzés:** a színek, formák és animációk tekintetében az **1.5 pont az irányadó**. Az alábbi
> téma-token leírás csak a QUIZ-on kívüli elemekre (a Shell keret, a háttér) érvényes.

Minden lejátszó és szerkesztő **kizárólag** a meglévő tokenekből színez (`frontend/src/theme/tokens.ts`,
CSS változók `--color-*`, `--glow-*`), a három témán (`space` / `dark` / `light`) egyaránt.

| Szerep | Token |
|---|---|
| Kártya/csempe háttér | `--color-bg-elevated`, Space-en `--color-bg-glass` + blur(12px) |
| Kiválasztott / fókusz | `--color-accent-primary` keret + `--glow-accent` |
| Másodlagos kiemelés (pl. párosítás 2. oldala) | `--color-accent-secondary` |
| Helyes | `--color-success` (keret + 12% opacitású háttér) |
| Hibás | `--color-error` |
| Részben helyes / tipp | `--color-warning` |
| Szöveg | `--color-text-primary` / `--color-text-secondary` |

- Radius: csempe `md (12px)`, panel `lg (20px)`, chip `full`.
- Spacing: 8px alap; csempék között mobilon 8px, desktopon 12px.
- Tipográfia: a meglévő `typography.ts`; feladat-kérdés `h6` mobilon / `h5` desktopon, válasz-csempe `body1`.
- Csak színnel sosem jelzünk helyes/hibás állapotot: mindig ikon is (✓ / ✕ / ! — `lucide-react`: `Check`, `X`, `AlertTriangle`).

---

## 3. Layout és reszponzivitás

**Mobile-first** (360–430 px a referencia), a `frontend_redesign_2026.md` 2. pontja szerint.

| Breakpoint (MUI) | Szélesség | Viselkedés |
|---|---|---|
| `xs` | < 600 | 1 oszlop, teljes szélességű csempék, rögzített alsó akció-sáv, swipe-navigáció kártyás típusoknál |
| `sm` | 600–899 | 2 oszlopos csempék, ahol értelmes (válaszlehetőségek ≥ 4) |
| `md`+ | ≥ 900 | max. tartalom-szélesség 760 px (szöveges feladat) / 1100 px (vizuális: kép, videó, vászon); oldalpanel (pl. feladatlista, könyv-tartalomjegyzék) |

- **Mindig a `MissionPlayerShell`-en belül**: fejléc (vissza, cím, progress), középen a típus-tartalom,
  alul a rögzített **akció-sáv** (`MissionPlayerActions`): `Ellenőrzés` → `Újra` / `Megoldás` /
  `Tovább`. Mobilon a hüvelykujj-zónában, `env(safe-area-inset-bottom)` figyelembevételével.
- Touch target ≥ 44×44 px; csempék közötti távolság ≥ 8 px.
- Médiák (kép/videó): `aspect-ratio` megőrzése, `max-height: 50vh` mobilon, tap → teljes képernyős nézet (pinch-zoom).
- Fekvő mobil: a vizuális típusok (videó, vászon) teljes képernyőre váltanak, az akció-sáv átlátszó overlay-re.
- Vízszintes scroll tilos, kivéve explicit karusszel (dialog cards, flashcards, timeline).

---

## 4. Mozgás (motion) rendszer

Könyvtár: **`framer-motion`** (már függőség). Minden animáció a közös `src/theme/motion.ts`
presetekből jön — típusonként ad-hoc animáció nem írható.

### 4.1 Tokenek

| Token | Érték | Használat |
|---|---|---|
| `duration.fast` | 120 ms | hover, press, toggle |
| `duration.base` | 200 ms | kiválasztás, chip mozgatás, fade |
| `duration.slow` | 320 ms | panelváltás, kártyafordítás fele |
| `duration.celebrate` | 600–900 ms | befejezés, pontszám-számláló |
| `ease.out` | `[0.16, 1, 0.3, 1]` | belépés |
| `ease.inOut` | `[0.65, 0, 0.35, 1]` | oldalváltás |
| `spring.snap` | `{ stiffness: 500, damping: 32 }` | drag-elem helyre ugrás |
| `spring.soft` | `{ stiffness: 220, damping: 24 }` | kártya, panel |

### 4.2 Közös visszajelzés-koreográfia (minden típusban ugyanaz)

| Esemény | Animáció | Haptika (mobil) | Hang (opcionális, alapból ki) |
|---|---|---|---|
| Kiválasztás | scale 1 → 0.97 → 1 (`fast`), keret accent + glow fade-in | — | — |
| Helyes (elemre) | keret → success, ✓ ikon pop (scale 0 → 1.2 → 1, `spring.snap`), 6–10 részecskés „csillagpor” burst (Space témán) | `vibrate(15)` | rövid „ping” |
| Hibás (elemre) | vízszintes rázás 3× ±6 px (240 ms), keret → error, ✕ ikon | `vibrate([30, 40, 30])` | tompa „bump” |
| Részben helyes | keret → warning, ! ikon | — | — |
| Feladat kész | `ScoreBurst`: pontszám-számláló felpörög (`celebrate`), `ProgressRing` kitöltődik, `+XP` felúszó felirat, Space-en `WarpTransition` rövid változata; ≥ 100% → konfetti-csillagok | `vibrate(25)` | „level-up” |
| Megoldás mutatása | a helyes válaszok sorban (stagger 60 ms) beúsznak/kiemelődnek, a hibás választás áthúzódik | — | — |
| Újrapróbálás | állapot visszaáll fade-del (200 ms), elemek újrakeverése shuffle-animációval (`layout` prop) | — | — |

- **`prefers-reduced-motion: reduce`** (és a beállításokban külön kapcsoló): minden mozgás/rázás/
  részecske kikapcsol, csak szín + ikon + szöveges visszajelzés marad; átmenetek max. 120 ms opacity.
- Hang és haptika felhasználói beállítás (`settings`), alapból: haptika be, hang ki.
- A háttér-animációk (Starfield) a feladat közben halványodnak (opacity 0.4), hogy ne vonják el a figyelmet.

---

## 5. Interakciós minták (közös komponensek)

Új mappa: `frontend/src/components/h5p/` — `shared/`, `players/`, `editors/`.

| Komponens | Leírás |
|---|---|
| `ChoiceTile` | Válasz-csempe (radio/checkbox szerep), állapotok: idle / selected / correct / incorrect / missed (helyes volt, de nem jelölte) / disabled |
| `DragChip` + `DropZone` | Húzható szó/kép és célterület; **@dnd-kit** (új függőség: pointer + touch + keyboard szenzor, autoscroll) |
| **Tap-to-place** | Minden drag-feladat alternatívája: chip megérintése → kijelölve (pulzál), majd célzóna megérintése → odaugrik. Mobilon ez az **alapértelmezett súgott mód**, a drag is működik. Billentyűzeten: Space felvesz, nyilak, Space letesz. |
| `FeedbackBanner` | Az akció-sáv fölött becsúszó sáv: eredmény szöveg + pont + opcionális magyarázat (a `content.json` feedback mezőiből) |
| `ScoreBurst` | Befejezési képernyő/overlay (ld. 4.2), a `overallFeedback` sávok szerinti szöveggel |
| `MediaFrame` | Kép/videó/hang egységes kerete, nagyítás, alt-szöveg, betöltés-skeleton |
| `RichText` | A `html` widget mezők megjelenítése: sanitize (DOMPurify), engedélyezett tagek a semantics `tags` listája szerint |
| `CardDeck` | Swipe-olható kártyasor (dialog cards, flashcards, summary), mobilon swipe, desktopon nyilak + billentyű |
| `StepNavigator` | Többlépéses konténerekhez (question set, book, presentation): pontsor / számláló, előre-hátra |
| `TipButton` | „Tipp” — popover, ha a mezőnek van `tip` értéke |

---

## 6. Pontozás és eredmény

- Minden natív lejátszó egységes eredményt ad vissza: `{ score, maxScore, completed, success, durationMs, answers }` —
  ez megfelel a H5P xAPI `result` mezőinek, így ugyanaz a backend-végpont (`POST /api/h5p/{missionId}/attempts`) fogadja,
  mint a fallback iframe-et.
- Pontozás a hivatalos H5P logikát követi (pl. Multiple Choice `singlePoint`, `penalty`), hogy az importált
  tartalom ugyanazt az eredményt adja.
- Beállítás-mezők tiszteletben tartása: `enableRetry`, `enableSolutionsButton`, `enableCheckButton`,
  `randomization`, `passPercentage` stb. — ezek a `behaviour` csoportban vannak.
- XP: `round(baseXP(difficulty) × score/maxScore)`, első sikeres teljesítéskor teljes, ismétlésre csökkentett (backend dönti el).
- Konténer-típusok (Question Set, Course Presentation, Interactive Book, Interactive Video, Column, Branching Scenario)
  a gyermek-feladatok eredményét összegzik; a gyermek ugyanazt a natív lejátszót használja (rekurzív `H5PNativePlayer`).

---

## 7. Szerkesztő-felület közös szabályai

- A `MissionEditorPage` egyetlen oldalán, típusfüggő panelként (`frontend_redesign_2026.md` 2/2. alapelv).
- **Desktop (≥ 900):** kétpaneles — bal: szerkesztő űrlap; jobb: **élő előnézet** a natív lejátszóval
  (mobil-keretben / desktop-keretben váltható). **Mobil:** fülek `Szerkesztés | Előnézet`.
- Rétegek: (1) **Okos szerkesztő** (ha van az adott típushoz) → (2) **Generikus `SemanticsForm`**
  „Haladó” fülön minden mezővel → (3) nyers JSON csak adminnak.
- Lista-elemek sorrendezése **fel/le gombokkal** (mobilon is), desktopon drag handle is.
- `importance: low` mezők alapból összecsukva („További beállítások”) — ez a Moodle „mindent elrejt”
  problémájának ellenszere: a fontos mezők elöl, a többi egy kattintásra.
- Autosave (debounce 1 s) piszkozatba; „Közzététel” a meglévő `VerificationStatus` folyamattal.
- Validáció a semantics alapján (`optional`, `min`/`max`, `maxLength`, `regexp`) — `zod` séma generálva.
- Gyors-sablonok minden típushoz (pl. „5 kérdéses feleletválasztós kvíz”), és opcionálisan AI-generálás (4. fázis).

---

## 8. Akadálymentesség és i18n

- WCAG 2.1 AA: kontraszt mindhárom témán, látható fókusz (`--glow-accent`), teljes billentyűzetes
  kezelhetőség, ARIA szerepek (`radiogroup`, `listbox`, `aria-live="polite"` a visszajelzésekhez).
- Minden drag-feladatnak van nem-drag alternatívája (tap-to-place / billentyűzet).
- Időkorlátos feladatoknál (arithmetic quiz, video) szüneteltetés / több idő opció.
- Felület-szövegek: i18n kulcsok (`hu` + `en`) — a `content.json` saját `l10n` mezőit (gomb-feliratok)
  felülírjuk a mi i18n szövegeinkkel, kivéve ha a készítő kifejezetten módosította őket.

---

## 9. Típus-terv sablon (minden `NN-*.md` ezt követi)

1. **Összefoglaló** — mi ez, pedagógiai cél, LégyMérnök példa (mérnöki/űr-témában)
2. **Adatmodell** — a `semantics.json` kulcsmezői (`docs/reference/h5p/content-types/<repo>/semantics.json`)
3. **Lejátszó — mobil** — ASCII wireframe + interakciók
4. **Lejátszó — desktop** — eltérések, wireframe
5. **Állapotok, animációk, visszajelzés** — csak az alapokon (4.2) túli, típus-specifikus mozgás
6. **Pontozás** — a hivatalos logika szerint
7. **Szerkesztő** — okos szerkesztő UX (mobil + desktop), generikus `SemanticsForm` elég-e, kell-e egyedi widget
8. **Akadálymentesség** — típus-specifikus
9. **Megvalósítás** — komponensek, méret (S/M/L/XL), függőségek, prioritás (P1–P3)
10. **Nyitott kérdések / edge case-ek**
