# 41 — Interactive Book (`H5P.InteractiveBook 1.15`)

> Közös szabályok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-interactive-book/semantics.json`.
> Minden fejezet egy **`H5P.Column`** (ld. `42-column.md`) — a könyv = fejezet-navigáció +
> haladáskövetés + összesítés a Column-lejátszó köré. Konténer-típus (00-alapok 6.).

---

## 1. Összefoglaló

Többfejezetes „interaktív tankönyv”: borító, tartalomjegyzék, fejezetenként tetszőleges
szöveg/média/feladat (a Column engedélyezett típusai), fejezet- és könyvszintű haladás, a végén
összesítő oldal pontszámmal és beküldéssel.

**Pedagógiai cél:** hosszabb, összefüggő tananyag *egy egységként*, saját tempóban, közbeékelt
ellenőrzéssel — a tanuló látja, mennyi van hátra.

**LégyMérnök példa — „Az elektromos áramkör kézikönyve”** (egy mission):
borító (illusztráció + leírás) → 1. Feszültség és áram (szöveg, kép, TrueFalse) → 2. Ohm-törvény
(szöveg, Accordion „Gyakori hibák”, Blanks) → 3. Soros/párhuzamos kapcsolás (kép, DragText,
videó) → 4. Kirchhoff-törvények (szöveg, MultiChoice ×2) → Összesítés.

### Viszony a CONTENT missionökhöz és a Star System struktúrához

| Szint | Mi | Mikor használd |
|---|---|---|
| **Star System** | kurzus: missionök + Mission Groupok sorrendje a térképen | tematikus egység, napokon/heteken át |
| **Mission Group** | több önálló mission egy lépéssorban (`GroupPlayer`), lépésenként XP és haladás | ha a lépések különböző *mission-típusok* (pl. CODING + QUIZ), külön értékeléssel |
| **Interactive Book** | **egy** mission, belül fejezetek, egyetlen összesített pontszám | egy tananyag-blokk (20–60 perc) olvasás + beágyazott gyakorlás |
| **CONTENT mission** | egyetlen markdown oldal (`ContentMissionView`) | rövid elméleti oldal, feladat nélkül |

- A könyv **nem helyettesíti** a Star Systemet: XP, streak, térkép-haladás mission-szintű marad.
  Szabály a szerzőknek: egy könyv ≤ 12 fejezet; ha több, bontsd több missionre.
- A térképen a könyv-mission bolygó-csomópontja **fejezet-gyűrűt** kap (a `ProgressRing`
  szegmensei = fejezetek; kész fejezet kitöltött) — a resume-állapotból számolva.
- **Konverzió CONTENT → Book** (szerkesztő-funkció, 7.): a markdown `## ` címsorainál fejezetekre
  bontva, fejezetenként egy `AdvancedText` (markdown → HTML, a `tags` whitelistre szűrve).
  Visszafelé nem (feladatok elvesznének).
- A lejátszó `ContentMissionView`-hoz hasonlóan a Shell-ben fut, a „Következő mission”
  logika (`findNextPlayableMission`, hard-reload workaround) az összesítő oldal „Tovább” gombján.

---

## 2. Adatmodell

```
showCoverPage            boolean (low)
bookCover                group, showWhen(showCoverPage)
  coverDescription       html (font: igen, bő tag-lista)
  coverMedium            library: H5P.Image 1.1 | H5P.Video 1.6
chapters[] (min 1, max 50)
  item.chapter           library: H5P.Column 1.22     # fejezet címe = a Column `metadata.title`-je
behaviour
  baseColor              colorSelector (#1768c4)      # NEM használjuk megjelenítésre (ld. 10.)
  defaultTableOfContents boolean (true)               # TOC nyitva induláskor
  progressIndicators     boolean (true)
  progressAuto           boolean (true), showWhen(progressIndicators)
  displaySummary         boolean (true)
  enableRetry            boolean (true)
l10n: bookProgressSubtext „@count of @total pages”, interactionsProgressSubtext, scoreText,
      leftOutOfTotalCompleted, summaryHeader, totalScoreLabel … ; a11y{…}
```

**Szakaszok (sections):** egy fejezeten belül minden Column-elem egy szakasz; a TOC-ban a
szakasz címe a gyermek `metadata.title`-je (ha üres: típusnév, pl. „Kép”).

---

## 3. Lejátszó — mobil

```
 Olvasás                                 TOC-fiók (bal oldali drawer, 85% széles)
┌──────────────────────────────┐        ┌───────────────────────┬──────┐
│ ←  ÁRAMKÖR KÉZIKÖNYV    ☰ 2/4│        │ TARTALOM          ✕   │░░░░░░│
│ ▓▓▓▓▓▓▓▓▓▓▓▓▓░░░░░░░░░░░░░░░ │        │ ▓▓▓▓▓▓░░░░ 38%        │░░░░░░│
├──────────────────────────────┤        │ 2/4 oldal · 3/7 feladat│░░░░░░│
│ 2 · Ohm-törvény              │        │ ✓ 1 Feszültség és áram│░░░░░░│
│ ─────────────────────────────│        │ ◐ 2 Ohm-törvény    1/2│░░░░░░│
│ Az áramerősség egyenesen     │        │    · Bevezetés        │░░░░░░│
│ arányos a feszültséggel…     │        │    · Gyakori hibák    │░░░░░░│
│ ┌──────────────────────────┐ │        │    · Feladat ⚑        │░░░░░░│
│ │ Gyakori hibák          ▾ │ │        │ ○ 3 Soros/párhuzamos  │░░░░░░│
│ └──────────────────────────┘ │        │ ○ 4 Kirchhoff         │░░░░░░│
│ ┌ ⚑ Feladat ───────── 0/3 ─┐ │        │ ★ Összesítés          │░░░░░░│
│ │ U = R · [   ]            │ │        └───────────────────────┴──────┘
│ │ [Ellenőrzés]             │ │         (TOC fejezet tap → oda ugrik + fiók zár;
│ └──────────────────────────┘ │          szakasz tap → görgetés a szakaszra)
├──────────────────────────────┤
│ [◀ Előző]  2/4  [Következő ▶]│  akció-sáv (könyv-navigáció)
└──────────────────────────────┘
```

- Egy fejezet = egy görgethető oldal (a Column-lejátszó). Fejezetváltás: alsó gombok, vagy
  **vízszintes swipe csak a fejezet-cím sávon** (a tartalmon nem — ott feladat-gesztusok lehetnek).
- A ☰ gomb a fejlécben nyitja a TOC-fiókot (`defaultTableOfContents` mobilon **nem** nyitja
  automatikusan — csak első megnyitáskor egy 2 s-os „☰ Tartalom” tooltip; ld. 10.).
- **Borító** (`showCoverPage`): teljes képernyős kezdőlap — coverMedium (MediaFrame), cím,
  leírás, „Olvasás megkezdése” / ha van resume-állapot: „Folytatás: 2. Ohm-törvény”.
- Fejezet aljára érve: „Fejezet kész ✓” kártya + „Következő: Soros/párhuzamos →”.

---

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ ←  AZ ELEKTROMOS ÁRAMKÖR KÉZIKÖNYVE                        38% ◔    ⛶       │
├───────────────────────────┬──────────────────────────────────────────────────┤
│ TARTALOM               ⟨  │  2 · Ohm-törvény                                 │
│ ▓▓▓▓▓▓░░░░░  2/4 oldal    │  ───────────────────────────────────────────     │
│ ✓ 1 Feszültség és áram    │  Az áramerősség egyenesen arányos …  (≤ 760px)   │
│ ◐ 2 Ohm-törvény      1/2  │                                                  │
│   ▸ Bevezetés   ← aktív   │  ┌ Gyakori hibák ─────────────────────── ▾ ┐     │
│   · Gyakori hibák         │  └─────────────────────────────────────────┘     │
│   · Feladat ⚑             │  ┌ ⚑ Feladat ───────────────────────── 0/3 ┐     │
│ ○ 3 Soros/párhuzamos      │  │ …                                       │     │
│ ○ 4 Kirchhoff             │  └─────────────────────────────────────────┘     │
│ ★ Összesítés              │        [◀ Előző fejezet]   [Következő fejezet ▶] │
└───────────────────────────┴──────────────────────────────────────────────────┘
```

- Oldalsáv 300 px, **sticky**, összecsukható (⟨) — `defaultTableOfContents=false` → csukva indul.
- **Scroll-spy:** az aktív szakasz kiemelve az oldalsávban (IntersectionObserver).
- A fejezet- és szakasz-hely URL-ben: `?ch=2&sec=1` (`setSearchParams(…, { replace: true })` —
  ugyanazon a route-on belül marad, így a `play/*` navigációs hiba nem érinti; mélylinkelhető).

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Fejezetváltás | kimenő: opacity → 0 + `x: -16px` (`duration.base`); bejövő: `x: 16px → 0`, `duration.slow`, `ease.inOut`; utána scroll-top |
| TOC-fiók | `x: -100% → 0`, `spring.soft`, háttér-scrim fade `duration.base`; swipe-to-close |
| Fejezet kész | TOC-ikon ○ → ✓ morph (`spring.snap`), a fejléc `ProgressRing` szegmense kitöltődik (`duration.celebrate`), apró „+1 fejezet” chip a ☰ gombon |
| Aktív szakasz (desktop) | kiemelő sáv `layoutId`-vel csúszik a TOC-ban (`spring.soft`) |
| Borító → első fejezet | Space témán `WarpTransition` rövid változat (400 ms), egyébként fade |
| Összesítő oldal | fejezet-sorok stagger 60 ms → `ScoreBurst` |

Fejezet-állapot ikonok: ○ nem kezdett · ◐ elkezdett (van megválaszolt feladat vagy megnyitva,
de nincs kész) · ✓ kész. Csak `progressIndicators=true` esetén.

---

## 6. Pontozás és haladás

- `maxScore = Σ fejezetek(Column).maxScore`; `score = Σ …score` (rekurzívan a gyermekekből).
- **Fejezet kész** (`progressAuto=true`, a hivatalos leírás szerint): feladat nélküli fejezet
  megtekintéskor kész (mi: a fejezet alja ≥ 1 s-ig látható volt — scroll-sentinel); feladatos
  fejezet, ha minden feladata megválaszolt (`completed`). `progressAuto=false`: a fejezet alján
  „Késznek jelölöm” gomb.
- **Összesítő oldal** (`displaySummary`): könyv-haladás (kész oldalak), feladat-haladás,
  összpontszám, fejezetenkénti lista („@left of @max interactions completed”), és
  **„Beküldés”** → backend (`completed: true`). Ha nincs összesítő, a könyv akkor `completed`,
  amikor minden fejezet kész.
- `enableRetry` → „Könyv újrakezdése” az összesítőn (megerősítés: minden válasz törlődik).
- **Resume:** az aktuális fejezet/szakasz + gyermekek `getCurrentState` megfelelője
  draft-attemptként mentve (debounce 2 s), így a könyv bármikor folytatható.

---

## 7. Szerkesztő

**Okos szerkesztő** (a hivatalos `VerticalTabs` helyett), a fejezet-tartalmat a `42-column.md`
blokk-szerkesztője szerkeszti — a könyv-szerkesztő csak keret.

**Desktop:**
```
┌──────────────────────────────────────────────────────────────────────────┐
│ Könyv: [Az elektromos áramkör kézikönyve      ]   Szerkesztés │Előnézet  │
├──────────────────────┬─────────────────────────────┬─────────────────────┤
│ ☐ Borító      [szerk]│ 2 · [Ohm-törvény         ]  │  (élő előnézet,     │
│ FEJEZETEK            │ ┌ ¶ Szöveg: Az áram… ↑↓⋯ ┐  │   mobil/desktop     │
│ ≡ 1 Feszültség  3 bl │ └─────────────────────────┘ │   keret váltható,   │
│ ≡ 2 Ohm-törv. ◀ 3 bl │        [ + blokk ]          │   a kijelölt        │
│ ≡ 3 Soros/pár.  4 bl │ ┌ ▤ Accordion: Gyak. hib. ┐ │   fejezetre ugrik)  │
│ ≡ 4 Kirchhoff   2 bl │ └─────────────────────────┘ │                     │
│ [+ Fejezet]          │ ┌ ⚑ Blanks: U = R·… ──────┐ │                     │
│ [⇪ Markdown import]  │ └─────────────────────────┘ │                     │
│ ⚙ Beállítások        │                             │                     │
└──────────────────────┴─────────────────────────────┴─────────────────────┘
```
- Fejezet-lista: átnevezés helyben (a Column `metadata.title`-jét írja), fel/le + drag,
  duplikálás, törlés (megerősítés, ha van benne feladat); jelzi a blokkok és feladatok számát.
- **Markdown import:** CONTENT mission kiválasztása vagy beillesztett szöveg → `##` szerinti
  fejezetek előnézete → „Létrehozás”.
- ⚙ Beállítások: a `behaviour` mezők érthető magyar címkékkel, `importance: low` összecsukva.

**Mobil:** lefúró navigáció — (1) könyv-képernyő: borító-kártya + fejezet-kártyák listája,
fel/le gombok → (2) fejezet-tap → teljes képernyős Column-szerkesztő, fejlécben
„‹ Könyv / 2. Ohm-törvény” morzsamenü → (3) blokk-tap → blokk szerkesztő sheet.
`Szerkesztés | Előnézet` fül minden szinten; az előnézet a szerkesztett fejezetnél nyílik.

Gyors-sablonok: „4 fejezetes könyv: elmélet + 1 feladat fejezetenként”, „Laborjegyzet” (fejezet:
Cél / Eszközök / Mérés / Kiértékelés + Essay).

---

## 8. Akadálymentesség

- TOC: `<nav aria-label="Tartalomjegyzék">`, aktív fejezet `aria-current="page"`, állapot-ikonok
  mellett rejtett szöveg („kész”, „elkezdve”). Mobil-fiók fókuszcsapdás, Esc zár, fókusz vissza ☰-re.
- Fejezetváltáskor a fókusz a fejezet `h2` címére kerül (`tabIndex=-1`) + `aria-live` bejelentés.
- Szakasz-ugró linkek: „Ugrás a tartalomra” skip-link a TOC elején desktopon.

---

## 9. Megvalósítás

| Komponens | Feladat |
|---|---|
| `players/InteractiveBookPlayer.tsx` | állapot (aktív fejezet, fejezet-állapotok, resume), URL-szinkron |
| `players/book/BookToc.tsx` | közös TOC: `variant="drawer" | "sidebar"` |
| `players/book/BookCover.tsx`, `BookSummary.tsx`, `ChapterEndCard.tsx` | borító, összesítő |
| `players/book/useChapterProgress.ts` | progressAuto-logika, scroll-sentinel |
| `editors/book/InteractiveBookEditor.tsx`, `ChapterList.tsx`, `MarkdownImportDialog.tsx` | szerkesztő-keret |

- **Méret: L** (a nehéz rész — Column, gyermek-lejátszók — máshol van; itt navigáció, haladás,
  resume, import). Függőség: `42-column.md`, MUI `Drawer`, a backend draft-attempt mentése.
- **Prioritás: P2** — a Column (P1) és a P1-es feladattípusok után; a CONTENT missionök
  „interaktív” utódjaként stratégiailag fontos.

---

## 10. Nyitott kérdések / edge case-ek

- `baseColor`: a megjelenés a mi tokenjeinkből jön; a mezőt megőrizzük exporthoz. Esetleg
  Light témán halvány fejezet-fejléc tintaként használható — ha a kontraszt-ellenőrzés átengedi.
- `defaultTableOfContents=true` mobilon: a hivatalos lejátszó nyitja, de mobilon eltakarná a
  tartalmat → csak desktopon tiszteljük. Elfogadható eltérés?
- 50 fejezet / nagyon hosszú fejezet: fejezetek lusta betöltése (csak az aktív ± 1 renderel),
  de a scroll-spy-hoz a szakasz-címek előre ismertek (a `content.json`-ból).
- Videó lejátszás közben fejezetváltás → auto-pause.
- Ha egy fejezetben fallback-iframe-es (nem natív) gyermek van, annak eredménye xAPI-ból jön —
  a fejezet-készség számításánál ugyanúgy `completed`-et várunk tőle.
