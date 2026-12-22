# 42 — Column (`H5P.Column 1.22`)

> Közös szabályok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-column/semantics.json`.
> Konténer-típus: minden elem a rekurzív `H5PNativePlayer`-rel fut (00-alapok 6.). Az Interactive
> Book (`41`) minden fejezete egy Column — ez a típus tehát a könyv „motorja” is.

---

## 1. Összefoglaló

Tetszőleges H5P tartalmak **függőleges egymásutánja** egy görgethető oldalon: szöveg, kép,
videó, harmonika, feladatok, sőt teljes Course Presentation vagy Interactive Video is.

**Pedagógiai cél:** „interaktív lecke-oldal” — a magyarázat és a gyakorlás egy oldalon,
lapozás nélkül. Ez a mi markdown CONTENT missionünk természetes, feladatokkal bővített utódja.

**LégyMérnök példa — „Hőtágulás a műholdakon”:** AdvancedText (bevezető) → Image (napelem-panel
hőkamera-képe) → TrueFalse („Az alumínium jobban tágul, mint az acél.”) → Accordion („Képletek”,
„Anyagtáblázat”) → Video (hőciklus-teszt) → Blanks (ΔL = α · L₀ · ΔT kitöltése).

---

## 2. Adatmodell

```
content[]                       # list
  content                       # library — 35 engedélyezett típus, többek között:
                                #   AdvancedText, Image, Video, Audio, Link, Table, IFrameEmbed,
                                #   Accordion, Timeline, Dialogcards, ImageHotspots, ImageSlider,
                                #   Blanks, DragText, MarkTheWords, MultiChoice, TrueFalse,
                                #   SingleChoiceSet, QuestionSet, DragQuestion, Essay, Summary,
                                #   CoursePresentation, InteractiveVideo, MemoryGame, Row …
  useSeparator  auto|disabled|enabled   (default: auto)
```

Nincs `behaviour` csoport, nincs saját pontozási beállítás és saját gomb — a Column csak
összefogja a gyermekeket. A gyermek címe (`metadata.title`) a Book TOC szakasz-címe.

**`useSeparator: auto`:** a hivatalos lejátszó elválasztó vonalat csak a „keretes” (feladat /
interaktív) elemek határán tesz ki, a folyó szöveg és kép között nem. A pontos szabályt
(típuslista) implementáláskor a `h5p-column` forrásából kell átvenni, hogy az importált tartalom
ugyanúgy nézzen ki; `enabled` = mindig, `disabled` = soha (az adott elem előtt).

---

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ←  HŐTÁGULÁS          3/6 ⚑  │  fejléc: kész feladatok / összes (csak ha van feladat)
├──────────────────────────────┤
│ A műholdak napos és árnyékos │  AdvancedText — „folyó” blokk, keret nélkül
│ oldala között 200 °C …       │
│ ┌──────────────────────────┐ │  Image — MediaFrame
│ │     [hőkamera.jpg]       │ │
│ └──────────────────────────┘ │
│ ──────────────────────────── │  separator (auto: feladat előtt)
│ ╭ ⚑ IGAZ VAGY HAMIS · 1 pt ╮ │  feladat-kártya (TaskCard): típus-ikon, pont-chip
│ │ Az alumínium jobban tágul│ │
│ │ [ Igaz ]  [ Hamis ]      │ │
│ │ ─────────────────────────│ │
│ │ [Ellenőrzés]             │ │  ← a gyermek SAJÁT akció-sora, a kártyán belül
│ ╰──────────────────────────╯ │
│ ──────────────────────────── │
│ ▸ Képletek                   │  Accordion
│ ▸ Anyagtáblázat              │
│ …                            │
├──────────────────────────────┤
│ ▓▓▓▓▓▓░░░░ 1/2 feladat [Kész]│  Shell akció-sáv: oldal-szintű haladás + befejezés
└──────────────────────────────┘
```

- **Akció-sávok szabálya (konténer-szabály, minden konténerre érvényes):** a Shell rögzített
  akció-sávja a **konténeré** (haladás + „Kész/Tovább”). A gyermek-feladatok `MissionPlayerActions`
  hívásai egy `H5PActionScope` provideren keresztül **inline**, a saját kártyájuk aljára kerülnek
  (a meglévő `MissionPlayerActions` Shell-nélküli inline fallbackjét használva). Így egy oldalon
  több „Ellenőrzés” gomb sem ütközik.
- Feladat-kártya (`TaskCard`): `--color-bg-elevated` (Space: glass), radius `lg`, fejléc a típus
  nevével/ikonjával és pont-chippel (`0/1` → eredmény után színezve). Nem-feladat elemek kártya
  nélkül, a folyó szövegbe simulva (kivéve beágyazott konténerek: CP, IV → saját keret).
- `FeedbackBanner` a kártyán belül, nem a képernyő alján.
- Médiák (videó) auto-pause, ha kigörgetnek a képből (ld. 45.).

---

## 4. Lejátszó — desktop

- Egyoszlopos marad (ez a típus lényege), tartalom-szélesség **760 px** szöveges/feladat
  elemeknél; vizuális elemek (Image, Video, CP, IV, ImageHotspots, Timeline) **„kitörnek”
  1100 px-ig** (`grid` két oszlop-vonallal: `[full-start] … [content-start] 760 [content-end] … [full-end]`).
- Jobb oldalon (≥ 1200 px, csak ha ≥ 3 feladat van) sticky **mini-térkép**: pöttysor az elemekről
  (⚑ feladat, ¶ szöveg, ▶ média), kattintásra oda görget; kész feladat ✓.
- A Shell-akció-sávban: „1/2 feladat kész” + „Befejezés” (vagy Book-on belül: a könyv navigációja).

```
┌──────────────────────────────────────────────────────────────────────┐
│ ←  HŐTÁGULÁS A MŰHOLDAKON                                1/2 ⚑       │
├──────────────────────────────────────────────────────────────────────┤
│            A műholdak napos és árnyékos oldala…    (760)      ¶      │
│   ┌──────────────────────────────────────────────────────┐   ▶ ←mini │
│   │                  [hőkamera.jpg]  (1100)              │   ⚑✓ térkép│
│   └──────────────────────────────────────────────────────┘   ▤       │
│            ╭ ⚑ IGAZ VAGY HAMIS ─────────── 1/1 ✓ ╮            ▶       │
│            ╰──────────────────────────────────────╯           ⚑       │
├──────────────────────────────────────────────────────────────────────┤
│                                         1/2 feladat     [Befejezés]  │
└──────────────────────────────────────────────────────────────────────┘
```

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Elem a képbe ér | `whileInView` (egyszer): `y: 12px → 0` + opacity, `duration.base`, `ease.out`; az első képernyőnyi elem stagger 50 ms-mal, a többi egyenként |
| Feladat kész | a kártya fejléc pont-chipje átszíneződik + `spring.snap` pop; a Shell haladás-csík nő (`duration.slow`); a mini-térkép pöttye ✓-re vált |
| Minden feladat kész | a „Befejezés” gomb egyszeri glow-pulzus, majd kattintásra `ScoreBurst` |
| Elválasztó | nincs animáció (statikus 1 px `--color-border`) |

Reduced-motion: a scroll-reveal kikapcsol, minden elem azonnal látszik.

---

## 6. Pontozás

- `maxScore = Σ gyermek.maxScore`, `score = Σ gyermek.score` (a hivatalos Column is így összegez).
- `completed`: ha van pontozható gyermek → mindegyik `completed`; ha nincs → az oldal alja
  (sentinel) legalább 1 s-ig látszott.
- Önálló missionként a „Befejezés” gomb küldi a backendnek; Book-ban/CP-ben a szülő kérdezi le.
- Nincs saját retry: a gyermekek saját „Újra” gombjai működnek; a Shell-szinten opcionális
  „Mindent újrakezd” (megerősítéssel) a ⋯ menüben.

---

## 7. Szerkesztő — blokk-szerkesztő

**Okos szerkesztő** (Notion-szerű blokklista); a `SemanticsForm` a blokkok belsejében (ha a
gyermek típusnak nincs okos szerkesztője) és a „Haladó” fülön jelenik meg.

**Desktop:**
```
┌──────────────────────────────────────┬───────────────────────────────────┐
│ BLOKKOK                    6 blokk   │  ELŐNÉZET   [📱 mobil | 🖥 desktop]│
│ ┌ ¶ Szöveg ────────────── ↑ ↓ ⋯ ┐    │                                   │
│ │ A műholdak napos és…          │    │  (natív lejátszó; a kijelölt blokk│
│ └───────────────────────────────┘    │   körül accent-keret, és az       │
│            ⊕  ← blokk beszúrása      │   előnézet oda görget)            │
│ ┌ 🖼 Kép ──── hőkamera.jpg ↑ ↓ ⋯ ┐    │                                   │
│ └───────────────────────────────┘    │                                   │
│ ┌ ⚑ Igaz/Hamis ◀ kijelölve ─────┐    │                                   │
│ │ Kérdés [Az alumínium …      ] │    │                                   │
│ │ Helyes: (•) Igaz ( ) Hamis    │    │                                   │
│ │ Elválasztó: [Auto|Be|Ki]      │    │                                   │
│ └───────────────────────────────┘    │                                   │
│ [ ⊕ Blokk hozzáadása ]  [⇪ Markdown] │                                   │
└──────────────────────────────────────┴───────────────────────────────────┘
```
- **Blokk-beszúró (⊕)** két blokk között hoverre, a lista végén mindig: típusválasztó popover
  csoportosítva — *Szöveg és média* (Szöveg, Kép, Videó, Hang, Link, Táblázat) · *Feladatok*
  (a natív lejátszóval rendelkezők elöl, „natív” jelvénnyel) · *Interaktív* (Harmonika,
  Idővonal, Prezentáció, Interaktív videó …); keresőmező; `/` gyorsbillentyű egy szöveg-blokkban.
- Blokk-kártya: összecsukott állapotban egysoros összefoglaló (szöveg eleje / fájlnév / kérdés);
  kinyitva a gyermek okos szerkesztője vagy `SemanticsForm`. ⋯ menü: duplikálás, típus-csere
  (csak szöveg ↔ szöveg), törlés (visszavonható toast-tal), elválasztó beállítása.
- Fel/le gombok + drag handle (dnd-kit sortable, `layout` animációval).
- **Markdown beillesztés / import:** bekezdések → egy AdvancedText; `![alt](url)` → Image blokk;
  YouTube-link külön sorban → Video blokk.
- Beágyazott konténer (CP, QuestionSet) blokkja „Megnyitás szerkesztőben” gombbal a saját
  teljes szerkesztőjébe fúr le (morzsamenü vissza).

**Mobil:** egy oszlop, blokk-kártyák fel/le gombokkal; blokk-tap → teljes képernyős szerkesztő
sheet; ⊕ a kártyák között fix 32 px-es sávként (nincs hover). `Szerkesztés | Előnézet` fülek;
az Előnézet a legutóbb szerkesztett blokkhoz görget.

Gyors-sablonok: „Elmélet + 2 ellenőrző kérdés”, „Kép-elemzés” (kép + MarkTheWords + Essay),
„Videós lecke” (videó + összefoglaló Summary).

---

## 8. Akadálymentesség

- Minden feladat-kártya `<section aria-labelledby>` a fejlécére; a fejléc a dokumentum-hierarchiában
  `h3` (Book-ban a fejezet `h2` alatt).
- Feladat-visszajelzés `aria-live` a kártyán belül — több feladat esetén se olvassa fel a
  felolvasó a többi kártya állapotát.
- Mini-térkép: `<nav aria-label="Oldaltérkép">`, linkek az elemekre.

---

## 9. Megvalósítás

| Komponens | Feladat |
|---|---|
| `players/ColumnPlayer.tsx` | gyermekek renderelése, eredmény-aggregálás, sentinel |
| `shared/H5PActionScope.tsx` | gyermek-akciók inline-ra terelése (minden konténer használja) |
| `shared/TaskCard.tsx` | feladat-keret fejléccel, pont-chippel |
| `players/column/separatorRule.ts` | `useSeparator` + auto-szabály (tiszta függvény, tesztelve) |
| `players/column/ColumnMiniMap.tsx` | desktop mini-térkép |
| `editors/column/ColumnEditor.tsx`, `BlockInserter.tsx`, `BlockCard.tsx`, `markdownToBlocks.ts` | blokk-szerkesztő |

- **Méret: M** (maga a típus egyszerű; az `H5PActionScope`/`TaskCard` minta a nagyobb tét,
  mert minden konténer erre épül). Függőség: `H5PNativePlayer` rekurzió, dnd-kit (sortable),
  45-ös alap-típusok.
- **Prioritás: P1** — a Book alapja, és a CONTENT missionök feladatos utódja.

---

## 10. Nyitott kérdések / edge case-ek

- Fallback-iframe gyermek (nem natív típus) egy natív Column-ban: a `h5p-standalone` egész
  tartalmat vár, nem sub-contentet → a gyermeket ideiglenes önálló tartalomként kell becsomagolni
  (backend: `h5p.json` generálása a gyermek library-jához). Megvalósíthatóság ellenőrizendő.
- Mély egymásba ágyazás (Column → CP → Column?): a semantics engedi (CP nem tartalmaz Columnt,
  de Column tartalmazhat CP-t és QuestionSetet) — a szerkesztőben max. 3 szintű lefúrás.
- Sok (20+) nehéz elem (videók, IV) → lusta mount `IntersectionObserver`-rel, placeholder
  magassággal (a scroll-ugrás elkerülésére).
- `H5P.Row` (vízszintes elrendezés) Column-ban: desktopon sor, mobilon szintén egymás alá —
  külön terv nincs, a Column-lejátszó egyszerű bővítése.
