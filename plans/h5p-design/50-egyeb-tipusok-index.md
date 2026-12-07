# 50 — Egyéb H5P-típusok: index

> Dátum: 2026-12-01 · Hivatkozás: `00-alapok.md` · Referencia-fájlok: `docs/reference/h5p/content-types/<repo>/`
> (`library.json`, `semantics.json`, `README.md`, `language-en.json`)

## Forrás és hatókör

- **Hub-lista:** a hivatalos Hub content-type cache (`POST https://api.h5p.org/v1/content-types/`, 2026-12-01-i lekérés) 53 típust ad vissza. Ezt összevetettük a `h5p.org/content-types-and-applications` listájával (helyi másolat: `docs/reference/h5p/h5p-org/content-types-and-applications.md`).
- **Kívül esik ezen az indexen:** a más tervekben lefedett típusok (10–4x fájlok: MC, T/F, Single Choice Set, Question Set, Summary, Essay, Arithmetic Quiz, Guess the Answer, Fill in the Blanks, Drag the Words, Mark the Words, Sort the Paragraphs, Crossword, Dialog Cards, Flashcards, Memory Game, Drag and Drop, Image Hotspots, Find the Hotspot, Interactive Video, Branching Scenario, Course Presentation, Interactive Book, Column/Page, Accordion, Timeline, valamint a Text/Advanced Text/Image/Video/Audio).
- **Csak a h5p.org listán szerepel, a Hub API nem kínálja:** Complex Fill the Blanks (`H5P.AdvancedBlanks`) és Impressive Presentation (`H5P.ImpressPresentation`). Ezeket exportkor library-val együtt kell csomagolni.
- **Nincs a Hubon (ellenőrizve), ezért nincs róluk terv:** Bingo, Interactive Board, Ordering/Sequencing (a sorba rendezést az Image Sequencing és a Sort the Paragraphs fedi le), Thinking Machine, Mind map. Ezek legfeljebb közösségi, nem Hub-os library-k.

## Típusok

| # | Hub név | machineName (Hub-verzió) | Repo | Fájl | Méret | Prio | Javaslat |
|---|---|---|---|---|---|---|---|
| 51 | Multimedia Choice | `H5P.MultiMediaChoice` 0.3 | `h5p/h5p-multi-media-choice` | `51-multimedia-choice.md` | M | **P1** | Megvalósítandó: kép/videó/hang válaszos MC (rajzjel, Bode-diagram, alkatrész). A pontozás a MultiChoice-éval azonos. |
| 52 | Complex Fill the Blanks | `H5P.AdvancedBlanks` 1.1 (csak h5p.org) | `sr258/h5p-advanced-blanks` | `52-complex-fill-the-blanks.md` | M | **P1** | Megvalósítandó: tipikus hibás válaszokhoz kötött visszajelzés és elgépelés-tűrés, a tévképzetek kezelésére ez a legjobb típus. |
| 53 | Image Sequencing | `H5P.ImageSequencing` 1.1 | `jithin-space/h5p-ImageSequencing` | `53-image-sequencing.md` | M | P2 | Megvalósítandó: folyamatlépések képes sorba rendezése. A `SortableList` közös a Sort the Paragraphs-szal. |
| 54 | Image Pairing | `H5P.ImagePair` 1.4 | `jithin-space/h5p-image-pair` | `54-image-pairing.md` | M | P2 | Megvalósítandó: kép–kép párosítás (rajzjel ↔ fotó), mobilon tap-to-place. |
| 55 | Find Multiple Hotspots | `H5P.ImageMultipleHotspotQuestion` 1.0 | `h5p/h5p-image-multiple-hotspot-question` | `55-find-multiple-hotspots.md` | M (a 32 után S) | P2 | Megvalósítandó a Find the Hotspot (`32-find-the-hotspot.md`) vásznára építve („találd meg mind a 3 hibát”). A library nem karbantartott. |
| 56 | Game Map | `H5P.GameMap` 1.5 (repo: 1.9) | `otacke/h5p-game-map` | `56-game-map.md` | XL | P3 | Egyelőre fallback iframe. Natívan „mini csillagrendszerként” jelenne meg a saját StarMap vizuális nyelvén. A zárolási, élet- és időkezelési állapotgép később a Star Mapben is újrahasznosítható. |
| 57 | Agamotto (Image Blender) | `H5P.Agamotto` 1.6 | `otacke/h5p-agamotto` | `57-agamotto.md` | S | P2 | Megvalósítandó: rétegek, robbantott ábra, szimulációs lépések; olcsó. |
| 58 | Image Juxtaposition | `H5P.ImageJuxtaposition` 1.5 | `otacke/h5p-image-juxtaposition` | `58-image-juxtaposition.md` | S | P2 | Megvalósítandó: előtte/utána összevetés (hőkamera, röntgen, szimuláció előtt/után); olcsó. |
| 59 | Image Slider | `H5P.ImageSlider` 1.1 | `h5p/h5p-image-slider` (+`h5p-image-slide`) | `59-image-slider.md` | S | P3 | Főleg importált tartalomhoz: vékony réteg a `CardDeck` fölött. |
| 60 | Chart | `H5P.Chart` 1.2 | `h5p/h5p-chart` | `60-chart.md` | S | P2 | Megvalósítandó saját SVG-vel (nincs chart-könyvtár a függőségek között). Csak kör- és oszlopdiagramot tud; mérnöki grafikonhoz külön típus kellene. |
| 61 | Iframe Embedder | `H5P.IFrameEmbed` 1.0 | `h5p/h5p-iframe-embed` | `61-iframe-embedder.md` | S | P2 | Megvalósítandó, ez a kapu a szimulációkhoz (PhET, Falstad, Desmos, Wokwi). Feltétel: domain-allowlist, `sandbox`, CSP `frame-src` (infra-változás). |
| 62 | Documentation Tool | `H5P.DocumentationTool` 1.8 | `h5p/h5p-documentation-tool` (+4 al-library) | `62-documentation-tool.md` | L | P2 | Megvalósítandó laborjegyzőkönyv- és projektdoku-sablonnak. Backend-piszkozat és .docx/.pdf export kell hozzá. |
| 63 | Structure Strip | `H5P.StructureStrip` 1.0 | `otacke/h5p-structure-strip` | `63-structure-strip.md` | M | P3 | Írássegítő váz (jegyzőkönyv, tervezési indoklás) szakaszonkénti hossz-visszajelzéssel. Nem pontoz. |
| 64 | Cornell Notes | `H5P.Cornell` 0.3 | `otacke/h5p-cornell` | `64-cornell-notes.md` | M | P3 | Jegyzetelés videó vagy szöveg mellett, felhasználónként mentve. Nem pontoz. |
| 65 | Information Wall | `H5P.InfoWall` 0.4 | `otacke/h5p-info-wall` | `65-information-wall.md` | M | P3 | Kereshető referencia-panelek (alkatrész-katalógus, anyagjellemzők); táblázatnézet + CSV-import. |
| 66 | Questionnaire | `H5P.Questionnaire` 1.3 | `h5p/h5p-questionnaire` | `66-questionnaire.md` | M | P2 | Pont nélküli visszajelző vagy előzetes tudást felmérő kérdőív, a válaszok a tanári összesítőbe kerülnek. Ajánlott. |
| 67 | Find the Words | `H5P.FindTheWords` 1.4 | `jithin-space/h5p-find-the-words` | `67-find-the-words.md` | M | P3 | **Javaslat: kihagyható.** Csak szófelismerés; a Crossword jobb. |
| 68 | Virtual Tour (360) | `H5P.ThreeImage` 0.5 | `h5p/h5p-three-image` | `68-virtual-tour-360.md` | XL | P3 | Látványos (űrhajó-kabin, labor), de drága; eleinte fallback iframe. |
| 69 | Collage | `H5P.Collage` 0.3 | `h5p/h5p-collage` | `69-collage.md` | S | P3 | **Javaslat: kihagyható.** Statikus képelrendezés; a Column és az Image lefedi. |
| 70 | Audio Recorder | `H5P.AudioRecorder` 1.0 | `h5p/h5p-audio-recorder` | `70-audio-recorder.md` | S | P3 | **Javaslat: kihagyható.** Csak helyi felvétel, nincs pontozás; nyelvtanulásra készült. |
| 71 | Dictation | `H5P.Dictation` 1.3 | `otacke/h5p-dictation` | `71-dictation.md` | M | P3 | **Javaslat: kihagyható.** Hallás utáni nyelvi készség; a szó-szintű diff a 52-be átvehető. |
| 72 | Speak the Words | `H5P.SpeakTheWords` 1.5 | `h5p/h5p-speak-the-words` | `72-speak-the-words.md` | M | P3 | **Javaslat: kihagyható.** Csak Chromium alatt működik, a hang külső szerverre megy. |
| 73 | Speak the Words Set | `H5P.SpeakTheWordsSet` 1.3 | `h5p/h5p-speak-the-words-set` | `73-speak-the-words-set.md` | S | P3 | **Javaslat: kihagyható.** A 72 sorozata, ugyanazokkal a korlátokkal. |
| 74 | Personality Quiz | `H5P.PersonalityQuiz` 1.0 | `LumeniaAS/h5p-personality-quiz` | `74-personality-quiz.md` | M | P3 | **Javaslat: kihagyható.** Nem mér tudást; onboardingra („melyik irány illik hozzád”) inkább saját funkció. |
| 75 | KewAr Code | `H5P.KewArCode` 1.2 | `otacke/h5p-kewar-code` | `75-kewar-code.md` | S | P3 | **Javaslat: kihagyható.** QR-kód tanulási tartalom nélkül; a platform maga is tud ilyet generálni. |
| 76 | AR Scavenger | `H5P.ARScavenger` 1.4 | `otacke/h5p-ar-scavenger` | `76-ar-scavenger.md` | XL | P3 | **Javaslat: kihagyható.** Nyomtatott markerek és fizikai jelenlét kell hozzá; a 3D-néző ötlet külön tervet érdemel. |
| 77 | Advent Calendar (beta) | `H5P.AdventCalendar` 0.3 | `otacke/h5p-advent-calendar` | `77-advent-calendar.md` | M | P3 | **Javaslat: kihagyható.** Szezonális, béta; a saját gamifikáció (napi küldetés, streak) jobb. |
| 78 | Impressive Presentation (ALPHA) | `H5P.ImpressPresentation` 1.3 (csak h5p.org) | `h5p/h5p-impressive-presentation` | `78-impressive-presentation.md` | L | P3 | **Javaslat: kihagyható.** Alfa, nincs a Hubon; a Course Presentation lefedi. |

## Javasolt sorrend

1. **P1:** 51 Multimedia Choice, 52 Complex Fill the Blanks. Mindkettő a meglévő MC / Blanks pontozóra és komponensekre épül.
2. **P2, olcsó (S):** 57 Agamotto, 58 Image Juxtaposition, 60 Chart, 61 Iframe Embedder (az utóbbinál előbb a CSP és az allowlist).
3. **P2, közepes:** 53 Image Sequencing, 54 Image Pairing, 55 Find Multiple Hotspots, 66 Questionnaire, 62 Documentation Tool (L).
4. **P3:** a többi; a „kihagyható” jelölésűek csak a fallback iframe-en keresztül futnak (importált `.h5p`-hez).

## Letöltött referencia-könyvtárak (`docs/reference/h5p/content-types/`)

A fenti repók mappái, valamint az al-library-k: `h5p-standard-page`, `h5p-goals-page`, `h5p-goals-assessment-page`,
`h5p-document-export-page` (Documentation Tool), `h5p-image-slide` (Image Slider). A repók `master` ágáról származnak,
ezért a verziójuk eltérhet a Hub-verziótól (pl. Game Map: Hub 1.5, repo 1.9). Ahol eltérés van, a Hub-verzióval
kompatibilis `content.json` az irányadó; ezt az importálónak verziószám alapján kell kezelnie (`upgrades.js`).
