# Sort the Paragraphs (`H5P.SortParagraphs` 0.12) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-sort-paragraphs/semantics.json`
> és `README.md` (pontozási módok, duplikátumok).

## 1. Összefoglaló

Bekezdések / lépések kevert sorrendben; a kadét helyes sorrendbe rendezi őket. Folyamatok, algoritmus-
lépések, eseménysorok, bizonyítás-lépések, kód-sorok rendezésére. A `transitions` pontozási mód a
„logikai lánc” megértését jutalmazza akkor is, ha a lánc el van csúszva.

**LégyMérnök példa** — „Indítási protokoll” küldetés: *Rendezd az indítás előtti lépéseket!*
1. Üzemanyag-töltés befejezése · 2. Kiszolgálótorony karjainak visszahúzása · 3. Belső áramellátásra
váltás · 4. Fedélzeti számítógép átveszi a visszaszámlálást · 5. Hajtómű-gyújtás · 6. Leoldás (liftoff)

Másik: „Kód-rendezés” — egy Python függvény sorai (`<pre>` bekezdésekként).

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `media.type` (+ `disableImageZooming`) | library | opcionális |
| `taskDescription` | html | |
| `paragraphs[]` | list (**min 3**) of html | **a tárolt sorrend = a helyes sorrend**; a lejátszó keveri |
| `overallFeedback[]` | `{from,to,feedback}` | |
| `behaviour.scoringMode` | `positions` \| `transitions` | default `positions` |
| `behaviour.applyPenalties` | bool (showWhen) | default true |
| `behaviour.duplicatesInterchangeable` | bool | default true — azonos plain-text bekezdések felcserélhetők |
| `behaviour.addButtonsForMovement` | bool | default true — fel/le gombok |
| `behaviour.enableRetry` / `enableSolutionsButton` | bool | |
| `l10n` (7), `a11y` (22) | text | i18n felülírja |

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  Indítási protokoll    ●●○ 2/3 │
├──────────────────────────────────┤
│ Rendezd az indítás előtti         │
│ lépéseket!                        │
│ ┌──────────────────────────────┐ │
│ │⠿ 1  Belső áramellátásra    ▲│ │  ⠿ = fogantyú (drag)
│ │      váltás                 ▼│ │  ▲▼ = mozgató gombok (44×44)
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │⠿ 2  Hajtómű-gyújtás         ▲│ │  ← felvett elem: emelt, glow
│ │                             ▼│ │
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │⠿ 3  Üzemanyag-töltés        ▲│ │
│ │      befejezése             ▼│ │
│ └──────────────────────────────┘ │
│            ⋮                      │
├──────────────────────────────────┤
│                   [ Ellenőrzés ] │
└──────────────────────────────────┘
```

- Függőleges `sortable` lista (`@dnd-kit/sortable`, `verticalListSortingStrategy`).
- **Drag csak a fogantyúról** (`⠿`, bal oldali 44 px sáv) — a kártya többi része görgethet; így a
  hosszú lista görgetése és a drag nem ütközik. Autoscroll a lista szélein.
- **Mozgató gombok** (`addButtonsForMovement=true`): ▲/▼ a kártya jobb szélén; az első elem ▲-ja és az
  utolsó ▼-ja `disabled`. Ez a mobil fő, megbízható útja (alapok 5 tap-alternatíva helyett itt ez az).
- **Tap-to-swap** (kiegészítő): kártya tap → kijelöl (pulzál), másik kártya tap → **áthelyezés** a
  célpozícióra (nem csere — a köztes elemek csúsznak, mint drag-nél).
- Sorszám-badge a bal oldalon (aktuális pozíció, nem a helyes!).
- Hosszú bekezdés: max 4 sor, utána „…több” — tap a szövegre kibontja (nem indít kijelölést).

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────┐
│ ←  Indítási protokoll                          Feladat 2/3 ━━○ │
├───────────────────────────────────────────────────────────────┤
│  Rendezd az indítás előtti lépéseket!                          │
│  ┌──────────────────────────────────────────────────┐          │
│  │ ⠿ 1 │ Üzemanyag-töltés befejezése            ✓  │ ▲ ▼      │
│  ├──────────────────────────────────────────────────┤          │
│  │ ⠿ 2 │ Belső áramellátásra váltás              ✕ │ ▲ ▼      │
│  ├──────────────────────────────────────────────────┤          │
│  │ ⠿ 3 │ Kiszolgálótorony karjainak visszahúzása ✕ │ ▲ ▼      │
│  └──────────────────────────────────────────────────┘          │
│  FeedbackBanner: 4/6 pont                                      │
│                              [ Újra ] [ Megoldás ] [ Tovább ]  │
└───────────────────────────────────────────────────────────────┘
```

- Max 760 px; az egész kártya húzható (egérrel nincs görgetés-ütközés), a fogantyú jelzi.
- Billentyűzet: Tab a kártyára, Space felvesz, ↑/↓ mozgat (a többi élőben csúszik), Space letesz, Esc
  visszaállít; Alt+↑/↓ = azonnali egy lépés felvétel nélkül.

## 5. Állapotok, animációk, visszajelzés

| Esemény | Mozgás |
|---|---|
| felvétel | scale 1.03, `--glow-md`, z-emelés; a többi kártya opacity 0.85 |
| mozgatás | szomszédok `layout` csúszás (`spring.soft`), a sorszám-badge-ek számlálva frissülnek |
| ▲/▼ gomb | a két érintett kártya helyet cserél `layout` animációval (`base`), haptika `vibrate(8)` |
| letétel | `spring.snap` a slotba |
| ellenőrzés (`positions`) | kártyánként ✓/✕ (alapok 4.2), stagger 60 ms fentről lefelé |
| ellenőrzés (`transitions`) | a kártyák **közötti** illesztésen kis összekötő-ikon: zöld lánc-szem (helyes átmenet) / piros szakadt lánc |
| megoldás | a lista `layout` animációval a helyes sorrendbe rendeződik (`slow`), majd a korábban rossz helyen lévők 1 s-ig warning kerettel villannak |

## 6. Pontozás (hivatalos, README szerint)

- **`positions`**: `maxScore = n`; 1 pont minden helyes pozíciójú bekezdésért.
  `applyPenalties` → −1 minden rossz pozíciójúért; `score = max(0, …)`.
- **`transitions`**: `maxScore = n − 1`; 1 pont minden olyan szomszédos párért (A→B), amely a helyes
  sorrendben is közvetlenül egymás után áll (pozíciótól függetlenül). Példa: helyes 1-2-3-4-5, adott
  2-3-4-5-1 → 3/4. `applyPenalties` → −1 minden hibás átmenetért, min 0.
- `duplicatesInterchangeable`: azonos plain-text bekezdések egymással felcserélhetők (pl. ismétlődő
  kód-sor); a pozíció-/átmenet-egyezés a szövegre, nem az indexre vonatkozik.
- `answers`: a kadét sorrendje az eredeti indexekkel (xAPI `sequencing`; a hivatalos extension-öket
  `sequencing-type`, `duplicates-interchangeable` mi is küldjük, ld. README).
- Keverés: a kezdő sorrend sosem lehet a helyes (újrakeverés, ha mégis).

## 7. Szerkesztő

A `SemanticsForm` lista-widgete **majdnem elég**; okos szerkesztő minimális:

```
 Mobil                                  Desktop (bal) | élő előnézet (jobb)
┌──────────────────────────────┐       ┌──────────────────────────────┬──────────┐
│ Feladat: [Rendezd a lépése…] │       │ Helyes sorrend (felülről le) │ előnézet │
│ Helyes sorrend ↓              │       │ ⠿ 1 [Üzemanyag-töltés…] ▲▼🗑 │ (kevert) │
│ 1 [Üzemanyag-töltés…]  ▲▼🗑  │       │ ⠿ 2 [Torony karjai…]    ▲▼🗑 │          │
│ 2 [Torony karjai…]     ▲▼🗑  │       │ ⠿ 3 [Belső áram…]       ▲▼🗑 │          │
│ [+ Lépés]  [📋 Beillesztés]  │       │ [+ Lépés] [📋 Beillesztés]    │          │
│ Pontozás: (•) Pozíció        │       │ Pontozás: (•) Pozíció          │          │
│           ( ) Láncolat       │       │           ( ) Láncolat         │          │
└──────────────────────────────┘       └──────────────────────────────┴──────────┘
```

- A lista **a helyes sorrendet** szerkeszti — ezt nagy felirat jelzi („felülről lefelé = helyes”).
- **Tömeges beillesztés**: többsoros szöveg → soronként egy bekezdés (kód-rendezéshez: „sorok kódként”
  opció → `<pre><code>` csomagolás).
- Elem-szerkesztés: egysoros mező alapból, „Formázás” gombra bővül rich-textté (TipTap).
- A **pontozási mód** elöl van (pedagógiailag lényeges döntés), magyarázó mini-ábrával.
- Validáció: ≥ 3 bekezdés (semantics `min`), figyelmeztetés azonos szövegű bekezdéseknél
  (→ `duplicatesInterchangeable` jelentése).
- **„További beállítások”:** `applyPenalties`, `duplicatesInterchangeable`, `addButtonsForMovement`,
  `enableRetry`, `enableSolutionsButton`, `overallFeedback`, `media.disableImageZooming`.

## 8. Akadálymentesség

- `role="list"`, kártya `role="listitem"` + `aria-roledescription="rendezhető elem"`,
  `aria-label` = „3. hely: Üzemanyag-töltés befejezése”.
- Mozgatáskor `aria-live`: „Üzemanyag-töltés befejezése áthelyezve a 1. helyre a 6-ból” (a12y l10n
  kulcsokra képezve).
- ▲/▼ gombok `aria-label`-lel („Feljebb: …”), fókusz a gombon marad mozgatás után, így ismételhető.

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `players/SortParagraphsPlayer.tsx` | `SortableCard` + `useSortScore(order, mode, penalties, dupes)` |
| `shared/sortScoring.ts` | positions/transitions + duplikátum-kezelés, unit tesztekkel (README példái) |
| `editors/SortParagraphsEditor.tsx` | lista + tömeges beillesztés + pontozás-választó |

- **Méret: M** (sortable + két pontozási mód + duplikátum-logika tesztekkel).
- Függőség: `@dnd-kit/sortable` (a `@dnd-kit/core` mellé).
- **Prioritás: P2** — mérnöki folyamatokhoz nagyon jó, de a 20/21 után.

## 10. Nyitott kérdések / edge case-ek

- Nagyon hosszú bekezdések (képpel): mobilon a drag közben a kártya összecsukott (1 sor) változata
  mozogjon, hogy a célpozíció látsszon.
- `n = 3` és `transitions`: max 2 pont — a szerkesztő jelezze, hogy kevés elemnél a mód durva.
- Duplikátum-egyezés plain-text alapon: html-formázás eltérése (bold) ne számítson — `stripHtml` + trim.
- Kód-sorok behúzása: `<pre>` megőrzi; a lejátszó monospace + vízszintes görgetés **a kártyán belül** engedett.
