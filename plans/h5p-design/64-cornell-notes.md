# 64 — Cornell Notes (`H5P.Cornell` 0.5)

> Repo: `otacke/h5p-cornell` · Hivatkozás: `00-alapok.md` · Méret: **M** · Prioritás: **P3**
> Forrás: `docs/reference/h5p/content-types/h5p-cornell/semantics.json`

## 1. Összefoglaló

Strukturált jegyzetelés egy forrás-anyag (szöveg, videó, hang, kép, 3D modell) mellett a Cornell-módszer
szerint: **Kulcsszavak/kérdések** (cue) · **Jegyzetek** · **Összefoglalás**. Nincs helyes válasz; a
cél az aktív feldolgozás és a később visszanézhető saját jegyzet.

**LégyMérnök példa:** előadásvideó „Kepler-pályák és a Hohmann-átmenet” mellé jegyzet; a kadét a
cue-oszlopba kérdéseket ír („Miért két égetés?”), a végén 3 mondatos összefoglalót.

## 2. Adatmodell (kulcsmezők)

| Mező | Jelentés |
|---|---|
| `headline`, `instructions` (html) | cím + utasítás |
| `exerciseContent` | gyermek-tartalom: `H5P.AdvancedText` / `Video` / `Audio` / `Image` / `ThreeDModel` → rekurzív `H5PNativePlayer` |
| `notesFields.recallTitle` / `recallPlaceholder` | cue oszlop felirata + placeholder |
| `notesFields.notesTitle` / `notesPlaceholder` | jegyzet mező |
| `notesFields.summaryTitle` / `summaryPlaceholder` | összefoglaló mező |

A jegyzet szövege nem a `content.json` része, hanem felhasználói állapot (H5P `previousState` megfelelője).

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ← Hohmann-átmenet            │
├──────────────────────────────┤
│ ┌──────────────────────────┐ │
│ │      ▶ videó (16:9)      │ │ ← sticky mini-lejátszó görgetéskor
│ └──────────────────────────┘ │
├──────────────────────────────┤
│ [ Anyag ] [ Jegyzet ✎ ]      │ ← szegmens-váltó (ha nincs hely)
├──────────────────────────────┤
│ Kulcsszavak   │ Jegyzetek    │
│ ┌──────────┐  │ ┌──────────┐ │
│ │ Δv?      │  │ │ 2 égetés:│ │
│ │ miért 2? │  │ │ perigeum…│ │
│ └──────────┘  │ └──────────┘ │
│ Összefoglalás                │
│ ┌──────────────────────────┐ │
│ │                          │ │
│ └──────────────────────────┘ │
│  ✓ mentve 12:04               │
├──────────────────────────────┤
│ [ ⏱ Időbélyeg ]   [ Kész ]   │
└──────────────────────────────┘
```

- Videó/hang forrásnál a lejátszó **sticky mini** módba megy, így jegyzetelés közben is látszik.
- Mobilon a cue | jegyzet 35/65 arányú két oszlop; < 380 px-en egymás alá kerül.
- Saját kiegészítés (nem H5P-mező): „⏱ Időbélyeg” gomb — beszúrja a videó aktuális idejét
  (`[03:12]`) a jegyzetbe; kattintható, oda teker. Csak a jegyzet szövegébe kerül, adat-kompatibilis.

## 4. Lejátszó — desktop

```
┌─────────────────────────────┬─────────────────────────────────┐
│ Forrás-anyag (videó/szöveg)  │ Kulcsszavak │ Jegyzetek          │
│                              │             │                    │
│                              │             │                    │
│                              ├─────────────┴────────────────────┤
│                              │ Összefoglalás                    │
└─────────────────────────────┴─────────────────────────────────┘
```
Kétpaneles (anyag 55% / jegyzet 45%), a jegyzetpanel összecsukható („Fókusz mód”); max 1100 px.

## 5. Típus-specifikus animációk

- „mentve” jelzés: halvány pulzus + időpont (autosave 1 s debounce), hiba esetén warning-ikon.
- Panel ki/becsukás `spring.soft` szélesség-animáció; mini-lejátszó dokkolása `layout` animációval.

## 6. Pontozás

Nincs pontozás. „Kész” → `completed: true`, `answers: { recall, notes, summary }`. XP csak teljesítésért
(pl. nem üres összefoglaló esetén) — a backend dönti el.

## 7. Szerkesztő

- Okos szerkesztő: 1) forrás típusának kiválasztása (szöveg / videó / hang / kép) és a gyermek-szerkesztő
  beágyazva (ugyanaz, mint a Text/Video típus terve); 2) a három mező felirata + placeholder magyar
  alapértékekkel előtöltve („Kérdések, kulcsszavak” / „Jegyzetek” / „Foglald össze 3 mondatban”).
- Generikus `SemanticsForm` elég; egyedi widget nem kell.

## 8. Akadálymentesség

- Három `textarea` saját `<label>`-lel; a régiók `role="region"` + `aria-label`.
- Időbélyeg-link billentyűvel aktiválható; mini-lejátszó vezérlői fókuszálhatók.

## 9. Megvalósítás

`CornellPlayer.tsx`, `NotesPanel`, `StickyMediaDock`; jegyzet-tárolás a közös attempt-state végponton
(felhasználónként, missziónként). **M**, **P3** — jó kiegészítés a videós/olvasós „content” missziókhoz;
a jegyzetek később a kadét profiljában „Jegyzetfüzet”-ként gyűjthetők (külön feature).

## 10. Nyitott kérdések

- `H5P.ThreeDModel` forrást csak fallback-iframe-mel tudjuk eleinte (nincs natív 3D lejátszónk).
- Jegyzet exportja (Markdown/PDF) — hasznos, de külön döntés.
- Ha a misszió tartalma módosul, a jegyzet megmarad (nem a `content.json`-hoz kötött).
