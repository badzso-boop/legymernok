# Moodle funkció-kutatás — feladatkészítés, vizsga, H5P, oldalépítő

> Dátum: 2026-12-01 · Forrás: nyilvános webes dokumentáció (docs.moodle.org, egyetemi
> útmutatók, plugin-oldalak) · Cél: ötletgyűjtés a LégyMérnök mission-típusaihoz
> (jelenleg: `CODING`, `QUIZ`, `CONTENT`, `FILL_IN_BLANK`).
>
> Megjegyzés: a Moodle dokumentáció verziónként eltér (3.11 → 5.x); az alábbi a 4.x/5.x
> állapotot tükrözi. Az 5.3-as oldalak még „work in progress” jelölésűek.

---

## 1. Egyszerű feladatok létrehozása — beépített tevékenységek (Activities)

| Tevékenység | Mire való | Értékelés |
|---|---|---|
| **Assignment (Feladat)** | Online szöveg vagy fájlfeltöltés beadása, határidővel | Tanári pontozás + visszajelzés; értékelési módszerek: egyszerű pontszám, **Rubric** (kritériumok × szintek), **Marking guide** (kritériumonként leírás + max pont + szöveges komment) |
| **Quiz (Teszt)** | Kérdésbank-alapú, automatikusan javított teszt | Automatikus, visszajelzéssel / helyes válasz megmutatásával (ld. 2. pont) |
| **Lesson (Lecke)** | Tartalom „flexibilis” átadása: oldalak + közbeékelt kérdések, a válasz alapján **elágazó** útvonal | Opcionálisan pontozott |
| **Workshop (Műhely)** | **Társértékelés** (peer assessment): beadás → véletlen/ütemezett kiosztás → diákok értékelik egymást | Két jegy: saját munka + az adott értékelések minősége; stratégiák: accumulative, number of errors (igen/nem állítások), rubric, comments |
| **H5P** | Interaktív H5P tartalom beágyazva, jegykönyvbe pontoz | Automatikus (ld. 3. pont) |
| **Forum, Glossary, Database, Wiki** | Közösségi / közös tudásépítés | Opcionális értékelés |
| **Feedback / Choice** | Kérdőív, szavazás | Nem pontoz |

Kiegészítők: a Moodle plugin-könyvtárból továbbiak telepíthetők (pl. extra kérdéstípusok).

Forrás: [Activities (5.x)](https://docs.moodle.org/en/Activities), [Marking guide](https://city-uk-ett.libguides.com/staff/moodle/assignment/marking-guide), [Workshop grading strategies](https://workspace-rc.nottingham.ac.uk/display/Moodlehelp/How+to+set+up+grading+strategies+in+Workshop), [Workshop settings](https://docs.moodle.org/4x/sv/Workshop_settings)

---

## 2. Vizsga-szerű funkciók — Quiz modul

### 2.1 Kérdéstípusok (core)
- **Multiple choice** (egy/több helyes), **True/False**
- **Short answer** (szöveges, mintaillesztéssel), **Numerical** (tűréshatárral)
- **Calculated** — wildcardok (`{x}`, `{y}`) véletlen értékekkel, minden diák más számokat kap
  (mérnöki számolós feladatokhoz ideális)
- **Matching**, **Random short-answer matching**
- **Embedded answers (Cloze)** — hézagkitöltés több beágyazott alkérdéssel
- **Select missing words**, **Drag and drop into text**
- **Drag and drop onto image**, **Drag and drop markers** (kép adott pontjára jelölő)
- **Ordering** — elemek sorba rendezése
- **Essay** — szabad szöveg, kézi javítás
- **Description** — csak szöveg, nem kérdés

Az admin átrendezheti/letilthatja a típusokat.

### 2.2 Vizsga-beállítások
- **Nyitás/zárás időpont**, **időkorlát** visszaszámlálóval → lejáratkor automatikus beadás
- **Felülírások (overrides)** csoportra/felhasználóra (pl. extra idő SNI-s diáknak)
- **Próbálkozások száma** + osztályzási mód (legjobb / átlag / első / utolsó)
- **Review options** — mikor mit láthat a diák (helyes válasz, visszajelzés, pontszám) a
  kitöltés alatt / közvetlenül utána / zárás után
- **Kérdés- és válaszsorrend keverése**, oldalakra bontás, szekvenciális navigáció
- **Random kérdések** kérdésbank-kategóriából → mindenki más feladatsort kap
- **Question bank** (5.0-tól): quiz-saját és kurzus-szinten megosztott bankok; csak „Ready”
  státuszú kérdés kerülhet tesztbe (verziózás, draft/ready)
- **5.0 újdonság:** előre legenerált próbálkozások (pre-created attempts) nagy létszámú vizsgához
- **5.3 (fejlesztés alatt):** quiz due date
- Ismert gond: 5.0-ra frissítés után random kérdéseknél hibák (MDL-85210)

### 2.3 Vizsga-biztonság
- **Safe Exam Browser (SEB)** integráció: a teszt csak SEB-ből indítható; beállítás kézzel,
  sablonból vagy feltöltött config-fájllal; **Config Key** — a kliens a kérés-URL + config
  SHA256 hash-ét küldi fejlécben, a Moodle ellenőrzi
- Jelszóval védett teszt, IP-cím korlátozás
- Proktorálás: core-ban nincs, külső pluginokkal (nem kutattam részletesen)

Forrás: [Question types](https://docs.moodle.org/en/Question_types), [Quiz settings (5.0)](https://docs.moodle.org/500/en/Quiz_settings), [Question banks](https://docs.moodle.org/en/Question_bank), [Safe Exam Browser](https://docs.moodle.org/en/Safe_exam_browser), [MDL-85210](https://tracker-old.moodle.org/browse/MDL-85210)

---

## 3. H5P

**Mi ez:** nyílt forráskódú, HTML5-alapú interaktív tartalom-formátum (`.h5p` csomag),
Moodle 3.9 óta core része.

### 3.1 Integráció a Moodle-ben
- **Content bank** (tartalomtár): kurzus-/kategória-szintű tár, itt lehet H5P-t **közvetlenül
  böngészőben szerkeszteni** vagy `.h5p` fájlt feltölteni
- **H5P activity**: a tartalomtárból tesz be egy elemet a kurzusba, pontszám a jegykönyvbe megy
- **Szövegszerkesztő H5P gombja**: bármely oldalba/leírásba beágyazható; **shortcut**-tal
  linkelve a tárban szerkesztés mindenhol frissül
- Régi, alternatív út: „Interactive Content” (mod_hvp) plugin
- Ütemezett feladat tölti le a tartalomtípusokat h5p.org-ról; admin letilthat típusokat
  (pl. a Quiz-zel duplikáló kérdéstípusokat)
- 5.0: a H5P activity választója más kurzusok tartalomtárában is keres (jogosultságtól függően)

### 3.2 Fontosabb tartalomtípusok (~50+ van)
| Típus | Leírás | Relevancia nálunk |
|---|---|---|
| **Course Presentation** | Diasor, diákon szöveg/kép/videó + beágyazott kvízek | `CONTENT` mission gazdagítása |
| **Interactive Video** | Videó adott pontjain felugró kérdések, képek, linkek | Új „videós” mission típus |
| **Branching Scenario** | Döntési fa: a választ követően más tartalom jön | Történet-alapú, űrtémás küldetés („mit tesz a kapitány?”) |
| **Interactive Book** | Több oldalas „könyv”, benne videók, kérdések, prezentációk | Csillagrendszer-szintű tananyag |
| **Drag and Drop**, **Drag the Words**, **Fill in the Blanks**, **Mark the Words** | Egyszerű interaktív gyakorlók | `FILL_IN_BLANK` bővítése |
| **Image Hotspots**, **Find the Hotspot** | Kép részeire kattintás | Áramkör/alkatrész-azonosítás |
| **Dialog Cards**, **Flashcards**, **Memory Game** | Ismétlés, szókincs | Gamifikált ismétlő mini-játék |
| **Accordion**, **Column**, **Collage**, **Timeline** | Tartalom-elrendezés | Tananyag-tördelés |
| **Question Set**, **Single Choice Set**, **Summary** | Mini-kvíz | Gyors „checkpoint” |

Forrás: [Moodle H5P (5.3)](https://docs.moodle.org/503/en/h5p), [Content bank (5.0)](https://docs.moodle.org/500/en/Content_bank), [Warwick H5P guide](https://warwick.ac.uk/services/digitallearning/support/guides/moodle-guides/h5p/), [Monash: H5P a content bankban](https://www.monash.edu/learning-teaching/teachhq/moodle/h5p/how-to/create-h5p-activities-in-the-content-bank), [eCampusOntario: H5P típusok](https://ecampusontario.pressbooks.pub/oerdevelopmentguide/chapter/h5p-content-types-examples/), [CUNY H5P content type list](https://openlab.citytech.cuny.edu/oer-h5p-hub/content-type-list/)

---

## 4. „WordPress-szerű” oldalépítők Moodle-höz

A Moodle core-ban **nincs** Elementor-szerű drag&drop oldalépítő. Ami van:

**Core megoldások**
- **Page / Book resource** — WYSIWYG (TinyMCE) oldal, ill. fejezetekre bontott könyv
- **Text and media area** (régi nevén Label) — tartalom közvetlenül a kurzusoldalon
- **Blokkok** — oldalsó/oldal-blokkok, szerkesztő módban áthúzhatók
- **Kurzusformátumok** (Topics, Weekly, Single activity; 5.0-tól **subsections**)

**Harmadik fél (fizetős) pluginok/témák**
- **Edwiser Page Builder** — egyedi blokk-készlet (hero, features, pricing, grid, media-text,
  contact) + HTML blokk, landing oldalak összerakásához
- **Edwiser RemUI** — Moodle téma beépített **homepage builderrel**
- **Edwiser Forms** — drag&drop űrlapépítő
- **Edwiser Bridge** — WordPress ↔ Moodle összekötés (kurzusértékesítés WP/WooCommerce-ből)
- **Magnibuilder** (Magnitown) — prémium drag&drop oldalépítő (elemek hozzáadása, mozgatása,
  duplikálása)

**H5P mint „tartalomépítő”**: a Course Presentation / Interactive Book gyakorlatilag
oldalépítőként is használható tananyaghoz.

Megjegyzés: az Edwiser-információk részben régebbi forrásokból származnak — aktuális ár és
Moodle-verzió kompatibilitás az edwiser.org-on ellenőrizendő.

Forrás: [Moodle forum: About Page Builder](https://moodle.org/mod/forum/discuss.php?d=416053), [G2: Edwiser](https://www.g2.com/products/edwiser/reviews), [Edwiser Bridge (GitHub)](https://github.com/wisdmlabs/edwiser-bridge), [eLearn Magazine: Magnibuilder](https://www.elearnmagazine.com/?p=6098), [Bath: Moodle blocks](https://teachinghub.bath.ac.uk/guide/moodle-blocks-overview/)

---

## 5. Javaslatok a LégyMérnökhöz (ötletlista, nem döntés)

1. **H5P lejátszó beágyazása** — a nyílt `h5p-standalone` JS lejátszóval egy új `H5P` mission
   típus: a tanár feltölt egy `.h5p` csomagot, a frontend lejátssza, az xAPI esemény
   (`completed`/`score`) a backendnek megy → pont/XP. Így a ~50 tartalomtípust nem kell
   újraírni. (Licenc: MIT; ellenőrizendő.)
2. **Quiz bővítése Moodle-mintára**: kérdésbank + random kérdés kategóriából, `Calculated`
   (paraméterezett számolós) kérdés, időkorlát + review options, próbálkozás-szám és osztályzási
   mód.
3. **Lesson-szerű elágazás** → „Branching mission”: döntésfüggő következő lépés (űrtémába jól illik).
4. **Workshop / peer review** a CODING missionökhöz: kadétok egymás Gitea-PR-jét értékelik rubric alapján.
5. **Assignment rubric/marking guide** — kézzel javított beadandóhoz (pl. áramkör-terv).
6. **Oldalépítő**: a Mission Forge-ban blokk-alapú tartalomszerkesztő (szöveg, kép, videó,
   beágyazott H5P) — Moodle-ben ez is csak pluginként létezik, így piaci előny lehet.
