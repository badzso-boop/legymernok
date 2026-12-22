# 44 — Timeline (`H5P.Timeline 1.1`)

> Közös szabályok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-timeline/semantics.json`,
> szerzői útmutató: `docs/reference/h5p/h5p-org/documentation_content-author-guide_tutorials-for-authors_timeline.md`.
> A hivatalos típus a (régi) **TimelineJS** könyvtárat csomagolja be; mi ezt natívan, TimelineJS
> nélkül valósítjuk meg — csak az adatformátumot követjük. Nem pontozott.

---

## 1. Összefoglaló

Időrendbe rendezett események (dátum vagy időszak, cím, szöveg, média), korszakokkal (era) és
címkékkel (tag), egy nyitó „címlappal”.

**Pedagógiai cél:** történeti/folyamat-összefüggések vizuális megértése: mi minek az előzménye,
mi zajlott párhuzamosan, mekkorák a távolságok az időben.

**LégyMérnök példa — „Az űrverseny és ami utána jött”:** címlap (háttér: Föld-felkelte) →
1957,10,04 Szputnyik–1 · 1961,04,12 Gagarin · 1969,07,20 Apollo–11 · 1981,04,12 első Space Shuttle ·
1998,11,20 ISS első modul · 2022,11,16 Artemis I. Korszakok: „Hidegháborús űrverseny”
(1957–1975), „Űrsikló-korszak” (1981–2011). Címkék: `USA`, `SZU/Oroszország`, `Nemzetközi`.
Mérnöki változat: „Egy műhold életciklusa” (tervezés → integráció → teszt → indítás → üzem → deorbit).

---

## 2. Adatmodell

```
timeline
  headline             text             # címlap címe
  text                 html             # címlap szövege
  defaultZoomLevel     text („0”)       # zoom-lépések száma (negatív = kicsinyít)
  backgroundImage      image            # címlap háttere
  height               number (600)     # px — csak desktop (ld. 4.)
  asset { media (URL), credit, caption } # címlap-média
  date[]                                 # események
    startDate          text  „YYYY,MM,DD” (min. YYYY)
    endDate            text  (opcionális → időszak)
    headline, text(html), tag
    asset { media (URL: YouTube, Vimeo, Wikipedia, Google Maps, SoundCloud, Twitter, Flickr…),
            thumbnail (image, 32×32), credit, caption }
  era[] { startDate, endDate, headline, text(html), tag }
  language             select (…, hu, …)
```

- **Dátum-pontosság** abból következik, hány részt adtak meg: `1969` (év), `1969,07` (hónap),
  `1969,07,20` (nap). Megjelenítés `Intl.DateTimeFormat('hu')`-val ugyanilyen pontossággal
  („1969. július 20.”). Negatív év → „Kr. e. 240” (ld. 10.).
- A sorrend a listában **nem számít** — a lejátszó dátum szerint rendez (mint a TimelineJS).
- Korszakoknak nincs szín-mezője: a token-palettáról automatikusan, ciklikusan kapnak
  (`accent-primary`, `accent-secondary`, `warning` 15%-os tintával).
- `language`-t figyelmen kívül hagyjuk (saját i18n), de exportkor megőrizzük.

---

## 3. Lejátszó — mobil: **függőleges idővonal**

```
┌──────────────────────────────┐
│ ←  AZ ŰRVERSENY          4/6 │
├──────────────────────────────┤
│ ╭──────────────────────────╮ │  címlap (hero): backgroundImage + gradient,
│ │░ Az űrverseny és ami ░░░░│ │  headline, text; az asset alatta MediaFrame-ben
│ │░ utána jött          ░░░░│ │
│ ╰──────────────────────────╯ │
│ [Mind] [USA] [SZU] [Nemz.]   │  címke-szűrő chipek (vízszintesen görgethető chip-sor)
│ ┃ HIDEGHÁBORÚS ŰRVERSENY     │  ← korszak: sticky szekció-fejléc + színes bal sáv
│ ┃ 1957–1975                  │
│ ┃ ●─ 1957. okt. 4.           │  esemény-pont a bal oldali sínen
│ ┃ │ ╭──────────────────────╮ │
│ ┃ │ │ Szputnyik–1     [SZU]│ │  esemény-kártya: cím, címke-chip
│ ┃ │ │ Az első mesterséges… │ │  szöveg 3 sorra vágva, „Tovább” → kinyílik
│ ┃ │ │ [▶ videó-előnézet]   │ │  média: kattintásra töltődik (ld. 10.)
│ ┃ │ ╰──────────────────────╯ │
│ ┃ ●─ 1961. ápr. 12.          │
│ ┃ ┆   (8 év)                 │  ← időköz-jelző, ha a hézag > 3 év: szaggatott sín + felirat
│   ●═ 1981–2011               │  időszak (endDate): vastag sín-szakasz, „30 év” chip
├──────────────────────────────┤
│ 4/6 felfedezve      [Kész]   │
└──────────────────────────────┘
```

- Sín: 2 px `--color-border`, a már látott esemény-pontoknál `--color-accent-primary`
  (a görgetéssel „feltöltődik” — scroll-linked).
- A sticky fejléc mindig az aktuális korszak / évtized („1960-as évek”, ha nincs korszak).
- Tap egy kártyán → kinyílik (teljes szöveg, média, credit, caption); egyszerre egy nyitva.

---

## 4. Lejátszó — desktop: **vízszintes idővonal**

```
┌────────────────────────────────────────────────────────────────────────────────┐
│ ←  AZ ŰRVERSENY ÉS AMI UTÁNA JÖTT                         4/6 felfedezve   ⛶    │
├────────────────────────────────────────────────────────────────────────────────┤
│  ◀  ┌───────────────────────────────┬──────────────────────────────────┐  ▶   │
│     │  1969. július 20.             │                                  │      │
│     │  APOLLO–11                    │       [ videó / kép / térkép ]    │      │  esemény-
│     │  Armstrong és Aldrin elsőként │                                  │      │  panel
│     │  lépnek a Holdra …            │  credit · caption                │      │  (height)
│     └───────────────────────────────┴──────────────────────────────────┘      │
├────────────────────────────────────────────────────────────────────────────────┤
│ [Mind][USA][SZU][Nemz.]                                          [－] [＋] [⤢] │
│ ░░░░░ Hidegháborús űrverseny ░░░░░░░░░░░░░       ▒▒▒▒▒ Űrsikló-korszak ▒▒▒▒▒▒   │  korszak-sávok
│ USA      ▪Apollo-11        ▪────Shuttle program──────────▪                      │  sávonként egy
│ SZU  ▪Szputnyik ▪Gagarin                                                        │  címke (lane)
│ Nemz.                                      ▪ISS                    ▪Artemis     │
│ ├────┼────┼────┼────┼────┼────┼────┼────┼────┼────┼────┼────┼────┼────┤        │
│ 1955     1965      1975      1985      1995      2005      2015      2025       │
└────────────────────────────────────────────────────────────────────────────────┘
```

- Felül **esemény-panel** (a TimelineJS „slide”-ja): kétoszlopos (szöveg | média), min. magasság
  = `height` − idősáv magassága; ◀ ▶ az előző/következő eseményre lép (időrendben).
- Alul **idősáv:** sávok (lane) címkénként — ha nincs címke, automatikus sávkiosztás ütközés
  szerint; időszakok vízszintes sávként; korszakok a sáv mögötti színes háttérként.
- **Zoom:** ＋/－, Ctrl+görgő, trackpad-pinch; skála-szintek: évszázad → évtized → év → hónap → nap;
  `defaultZoomLevel` = kezdeti lépés a „mindent mutat” szinthez képest. ⤢ = mindent mutat.
- **Pásztázás:** drag az idősávon, görgő vízszintesen; aktív esemény mindig látható (auto-pan).
- 600–899 px (tablet): a desktop-nézet, de az esemény-panel egyoszlopos (média a szöveg alatt).

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Eseményváltás (desktop) | panel tartalom crossfade + `x: ±16px`, `duration.slow`, `ease.inOut`; az idősáv auto-pan `spring.soft`; aktív marker `scale 1 → 1.4` + glow |
| Zoom | skála és markerek pozíció-interpolációja `duration.slow` (`layout` animáció), tick-feliratok fade |
| Sín feltöltődése (mobil) | scroll-linked `scaleY` (`useScroll`), nem időzített |
| Esemény először látva | pont ○ → ● pop (`spring.snap`); a „4/6 felfedezve” számláló felpörög |
| Címke-szűrés | ki-/beszűrt kártyák `AnimatePresence` + `layout` (`duration.base`) |
| Mind felfedezve | `ScoreBurst` kis változata (pont nélkül, „Idővonal felfedezve” + XP) |

---

## 6. Pontozás

- Nincs pontszám (`maxScore = 0`); a hivatalos típus sem pontoz.
- **Completion (mi szabályunk):** minden esemény „látva” — desktopon az esemény-panelen
  megjelent, mobilon a kártyája ≥ 60%-ban ≥ 800 ms-ig látszott. Önálló missionként a „Kész”
  gomb ettől függetlenül aktív, de a „felfedezve” arány analitikába megy.
- Pontozott „rakd sorrendbe” kihívás NEM része a típusnak — ha kell, a szerző tegyen egy
  Sort Paragraphs feladatot az idővonal után a Column-ban (ld. 10.).

---

## 7. Szerkesztő

A generikus `SemanticsForm` működne, de a dátum-szöveg (`YYYY,MM,DD`) hibalehetőség és az
időrend-érzet hiánya miatt **okos szerkesztő**:

```
 Desktop                                                    Mobil
┌─────────────────────────────────────────┬────────────┐   ┌──────────────────────────┐
│ CÍMLAP ▸                                │ ELŐNÉZET   │   │ Szerk. │ Előnézet         │
│ ESEMÉNYEK (időrendben)          [+ Esem]│ (vízszintes│   │ ▸ Címlap                 │
│ ┌ 1957.10.04 · Szputnyik–1  [SZU] ⋯ ┐   │  v. mobil  │   │ ● 1957.10.04 Szputnyik ⋯ │
│ │ Kezdet [1957][10][04]  ☐ Időszak  │   │  nézet)    │   │ ● 1961.04.12 Gagarin   ⋯ │
│ │ Cím  [Szputnyik–1              ]  │   │            │   │ ═ 1981–2011 Shuttle    ⋯ │
│ │ Szöveg [RichText …             ]  │   │            │   │ [+ Esemény] [+ Korszak]  │
│ │ Címke [SZU ▾]  Média [URL…] ✓YT   │   │            │   │ (tap → szerkesztő sheet) │
│ └───────────────────────────────────┘   │            │   └──────────────────────────┘
│ ┌ 1961.04.12 · Gagarin       [SZU] ⋯ ┐ │            │
│ KORSZAKOK                     [+ Korsz]│            │
│ ┌ 1957–1975 · Hidegháborús…        ⋯ ┐ │            │
└─────────────────────────────────────────┴────────────┘
```

- **Dátum-mező:** három kis numerikus input (év kötelező, hó/nap opcionális) + „Kr. e.” kapcsoló;
  mentéskor `YYYY,MM,DD` formára alakítva; validáció: létező dátum, `endDate ≥ startDate`.
  Rossz formátumú importált dátum → piros jelölés, javítási javaslattal.
- A lista **mindig időrendben** jelenik meg (a `date[]` sorrendjét is így mentjük) — fel/le gombok
  itt nincsenek, a dátum határozza meg a helyet; új esemény beszúrása után oda görget.
- **Címke:** combobox a már használt címkékből (elírás ellen).
- **Média URL:** provider-felismerés (YouTube, Vimeo, Wikipedia, Maps, SoundCloud) jelvénnyel és
  előnézettel; nem támogatott URL → figyelmeztetés. `thumbnail` feltöltés vagy „automatikus
  (videó-borítóból)”.
- Gyors-sablon: „Tantárgytörténeti idővonal (5 esemény, 2 korszak)”, „Projekt-életciklus”.

---

## 8. Akadálymentesség

- Mobil-nézet a szemantikus alap: `<ol>` időrendi lista, `<time datetime="1969-07-20">`; a desktop
  vízszintes nézet **ugyanezt a listát** jeleníti meg más elrendezéssel, a markerek gombok
  (`aria-label="1969. július 20.: Apollo–11"`), roving tabindex, ←/→ lépés, +/− zoom.
- Bármikor átváltható „Lista nézet”-re desktopon is (fejléc-kapcsoló) — képernyőolvasónak és
  zoom-nehézségnél.
- A korszakok színe mellett mindig szöveges felirat; címke-chipek nem csak színnel különböznek.

---

## 9. Megvalósítás

| Komponens | Feladat |
|---|---|
| `players/TimelinePlayer.tsx` | adat-normalizálás (dátum-parser, rendezés), nézetváltás, completion |
| `players/timeline/parseH5PDate.ts` | `"YYYY,MM,DD"` → `{ year, month?, day?, precision }` + formázás (tesztelve) |
| `players/timeline/VerticalTimeline.tsx` | mobil nézet, sticky korszak-fejlécek |
| `players/timeline/HorizontalTimeline.tsx`, `TimeAxis.tsx`, `useTimeScale.ts` | desktop: skála, zoom, lane-kiosztás |
| `players/timeline/EmbedMedia.tsx` | provider-embedek click-to-load módon |
| `editors/TimelineEditor.tsx`, `H5PDateInput.tsx` | szerkesztő |

- **Méret: M** (a vízszintes skála + zoom a nagyobb rész; diagram-könyvtár nélkül, saját SVG/CSS).
- Függőség: `MediaFrame`, `RichText`; új függőség nincs.
- **Prioritás: P3** — ritkábban használt; addig fallback-iframe-ben fut (a TimelineJS mobilon is
  elfogadható).

---

## 10. Nyitott kérdések / edge case-ek

- **Külső média-embedek (Twitter, Google Maps, Flickr…)**: adatvédelem + CSP. Javaslat: csak
  allowlistes providerek, **click-to-load** („Videó betöltése a YouTube-ról”); a többi URL
  egyszerű link-kártyaként jelenik meg.
- Kr. e. / geológiai időskálák (millió év): a `YYYY` formátum ezt nem kezeli jól; csak
  `-9999`-ig támogatjuk, azon túl figyelmeztetés a szerkesztőben.
- Nagyon sűrű események (100+ egy évtizedben) a vízszintes nézetben: marker-csoportosítás
  („+12”) az adott zoom-szinten.
- `height` mobilon értelmetlen → ignoráljuk; desktopon min. magasságként.
- A „rakd sorrendbe” kiegészítő kihívás valójában a Sort Paragraphs típus — inkább a szerző
  tegyen egy ilyet a Column-ban az idővonal után, mint saját kiterjesztés.
