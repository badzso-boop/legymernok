# H5P-típusok natív megvalósítása: tervek indexe

> Dátum: 2026-12-01 · Kezdd itt: [`00-alapok.md`](00-alapok.md). Ez a közös szabálykönyv: architektúra,
> tokenek, mozgás, közös komponensek, pontozás és szerkesztő. Minden típus-terv ugyanazt a 10 pontos sablont
> követi: mobil- és desktop-wireframe, animáció, pontozás, szerkesztő, akadálymentesség, méret és prioritás.
> **Vizuális irány:** minden típus a mostani QUIZ misszió dizájnját követi (retro-terminál: fekete, monospace,
> amber/zöld/piros, szögletes kártyák, RetroButton). Ld. [`00-alapok.md` 1.5](00-alapok.md). Ez felülírja a
> típus-tervek eltérő vizuális részleteit.
> Háttér: [`../h5p_support.md`](../h5p_support.md) (9. pont), referencia: `docs/reference/h5p/`.

## Típusok

| # | Típus | Fájl | Méret | Prio |
|---|---|---|---|---|
| | **Kvíz** | | | |
| 10 | Multiple Choice | [10](10-multiple-choice.md) | M | P1 |
| 11 | True/False | [11](11-true-false.md) | S | P1 |
| 12 | Single Choice Set | [12](12-single-choice-set.md) | M | P1 |
| 13 | Question Set (konténer) | [13](13-question-set.md) | L | P1 |
| 14 | Summary | [14](14-summary.md) | M | P2 |
| 15 | Essay | [15](15-essay.md) | L | P2 |
| 16 | Arithmetic Quiz | [16](16-arithmetic-quiz.md) | M | P3 |
| 17 | Guess the Answer | [17](17-guess-the-answer.md) | S | P3 |
| | **Szöveg és kártya** | | | |
| 20 | Fill in the Blanks | [20](20-fill-in-the-blanks.md) | M | P1 |
| 21 | Drag the Words | [21](21-drag-the-words.md) | M | P1 |
| 22 | Mark the Words | [22](22-mark-the-words.md) | S | P2 |
| 23 | Sort the Paragraphs | [23](23-sort-paragraphs.md) | M | P2 |
| 24 | Crossword | [24](24-crossword.md) | L | P2 |
| 25 | Dialog Cards | [25](25-dialog-cards.md) | M | P2 |
| 26 | Flashcards | [26](26-flashcards.md) | M | P2 |
| 27 | Memory Game | [27](27-memory-game.md) | M | P3 |
| | **Vizuális (vászon)** | | | |
| 30 | Drag and Drop | [30](30-drag-and-drop.md) | L | P1 |
| 31 | Image Hotspots | [31](31-image-hotspots.md) | M | P1 |
| 32 | Find the Hotspot | [32](32-find-the-hotspot.md) | S | P2 |
| 33 | Interactive Video | [33](33-interactive-video.md) | XL | P2 |
| 34 | Branching Scenario | [34](34-branching-scenario.md) | XL | P3 |
| | **Tartalom és keret** | | | |
| 40 | Course Presentation | [40](40-course-presentation.md) | XL | P2 |
| 41 | Interactive Book | [41](41-interactive-book.md) | L | P2 |
| 42 | Column | [42](42-column.md) | M | P1 |
| 43 | Accordion | [43](43-accordion.md) | S | P2 |
| 44 | Timeline | [44](44-timeline.md) | M | P3 |
| 45 | Text, Advanced Text, Image, Video, Audio | [45](45-alap-media-szoveg.md) | M | P1 |
| | **Egyéb Hub-típusok (51–78)** | [50 – index](50-egyeb-tipusok-index.md) | | |

## Javasolt ütemezés

1. **Alapok (P1 előfeltétel):** a `components/h5p/shared` komponensei (00/5) és a `motion.ts` presetek; a
   `SemanticsForm` mezőwidgetekkel (45); a `.h5p` import/export; az `h5p-standalone` fallback.
2. **P1 kvíz- és szövegtípusok:** 10, 11, 12, 20, 21, majd a 13 és 42 konténerek. Ezzel már teljes, vegyes
   feladatsor rakható össze.
3. **P1 vizuális típusok:** 30 és 31 (ezekben készül el a közös vászon-alapkészlet), plus 51 és 52 a 50-es listából.
4. **P2:** kártyák (25, 26), 14, 15, 22, 23, 24, 32, a tartalom-konténerek (41, 43, 40 lejátszó) és 33.
5. **P3 és a vászon-szerkesztők maradéka:** 34, 40 szerkesztő, 16, 17, 27, 44, majd igény szerint a többi.
   Amíg egy típus natívan nincs kész, a fallback lejátszóval futtatható.

## Ellenőrizendő a megvalósítás előtt

A letöltött referencia csak a `semantics.json`/`library.json`/README fájlokat tartalmazza, a típusok JS-forrását
nem. Ezért néhány terv a hivatalos pontozási részleteket emlékezetből írja le, és ott „ellenőrizendő” jelölés
van. Érintett: Multiple Choice (levonás, `singlePoint`), Summary, Essay (mastering-plafon), Arithmetic Quiz
(rossz válaszok generálása), Column (`useSeparator: auto`), Accordion (egy vagy több nyitott panel) és
H5P.Audio (a semantics még nincs letöltve). Implementálás előtt mindegyiket össze kell vetni a hivatalos
forráskóddal (github.com/h5p/<repo>/src).

## Döntés (2026-12-01): kiválasztott típusok

Natívan megvalósítandó: **10, 11, 12, 13, 14, 16, 17, 20, 21, 22, 23, 25, 26, 27, 42, 43, 44, 45, 51, 52, 53,
54, 55, 59, 60, 61, 63, 65, 66, 75** (30 típus). A többi csak fallback lejátszóval fut (`h5p-standalone`), ha
valaki `.h5p`-t importál.

Már részben meglévő funkciók, amelyekre építeni lehet:
- **10 Multiple Choice** és **13 Question Set (csak MC)**: a meglévő `QUIZ` mission (`components/forge/quiz/`) egy
  és több helyes válaszos kérdéseket, időkorlátot és szerver oldali pontozást tud. Ezt kell H5P-formátumra
  és az új dizájnra átemelni.
- **21 Drag the Words**: a meglévő `FILL_IN_BLANK` (`FillInBlankView.tsx`) valójában szó-csempék résekbe
  helyezése tap-to-place módon. Ez a 21-es típus; a 20-as (gépelős) új.
- **42 Column** (részben): a `MissionGroup` és a `GroupPlayerPage` már egymás utáni lépéseket játszik le.
- **45 Text/Image** (részben): a `CONTENT` mission markdown-szöveget és képet tud; videó, hang és rich text nincs.

## Bonyolultsági sorrend (a kiválasztott 30 típus, könnyűtől a nehézig)

A méret a típus-tervekből jön, a szinteken belüli sorrend becslés (függőségek, újrahasznosítás, meglévő kód).

**1. szint — könnyű (S, ~pár nap):**
1. 11 Igaz/hamis · 2. 17 Találd ki · 3. 75 QR-kód · 4. 43 Lenyitható panelek · 5. 59 Kép-diavetítés ·
6. 60 Diagram (saját SVG) · 7. 61 Külső beágyazás (+ infra: CSP/allowlist) · 8. 22 Szavak megjelölése (a 20 parserére épül)

**2. szint — közepes (M, ~1 hét):**
9. 10 Feleletválasztós (a meglévő QUIZ-ra épül) · 10. 12 Villámkvíz · 11. 51 Médiás feleletválasztós ·
12. 45 Alapelemek: szöveg/kép/videó/hang (előfeltétel) · 13. 21 Szavak behúzása (meglévő FILL_IN_BLANK) ·
14. 20 Hézagkitöltés gépeléssel · 15. 25 Párbeszéd-kártyák · 16. 26 Tanulókártyák · 17. 14 Összefoglaló ·
18. 23 Bekezdések sorba rendezése · 19. 53 Képek sorba rendezése (közös a 23-mal) · 20. 54 Kép–kép párosítás ·
21. 27 Memóriajáték · 22. 44 Idővonal · 23. 42 Oszlop (konténer-szerződés) · 24. 16 Fejszámolós kvíz (generátor + időzítő)

**3. szint — nehezebb (M+ / L):**
25. 66 Kérdőív (backend összesítő) · 26. 63 Írássegítő váz · 27. 65 Információs fal (keresés, CSV-import) ·
28. 55 Több hely keresése képen (vászon-alap is kell, mert a 30/31 nincs kiválasztva) ·
29. 52 Hézagkitöltés célzott visszajelzéssel (elgépelés-tűrés, hibaminták) · 30. 13 Kérdéssor (minden típust beágyaz)

**Megvalósítási sorrend ≠ bonyolultsági sorrend:** a közös alapok (00/5, `SemanticsForm`) és a 45 előbb kell,
mint bármelyik típus; a 13 Kérdéssor pedig a végén, amikor már van mit beágyazni.

## Döntés (2026-12-02): H5P-kompatibilitás marad

A natív típusok a hivatalos `content.json` formátumot használják (1:1), a `.h5p` import és export kötelező,
a pontozás a hivatalos logikát követi, a régebbi verziók `upgrades.js` szerint konvertálódnak. A nem natív
típusok a `h5p-standalone` fallback lejátszóval futnak. Library-telepítés csak adminnak engedett.
