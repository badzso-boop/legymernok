# 40 — Course Presentation (`H5P.CoursePresentation 1.27`)

> Közös szabályok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-course-presentation/semantics.json`.
> Konténer-típus: a dia-elemek a rekurzív `H5PNativePlayer`-rel futnak (00-alapok 6.).
> Vászon-widget: `coursepresentation` (`h5p_support.md` 9. — a 6 vászon egyike).

---

## 1. Összefoglaló

Diasor, amelynek minden diáján **szabadon pozicionált** elemek vannak: szöveg, kép, videó, hang,
link, alakzat és beágyazott feladatok (Blanks, MultiChoice, SingleChoiceSet, TrueFalse,
DragQuestion, Summary). A végén összesítő dia a feladatok eredményével.

**Pedagógiai cél:** előadás-szerű, kis lépésekben haladó magyarázat, közé ékelt ellenőrző
kérdésekkel — a Moodle-ből importált tananyagok leggyakoribb formája.

**LégyMérnök példa — „Rakétahajtóművek alapjai” (8 dia):**
1. Címdia: háttérkép (Saturn V indítás), cím-szöveg. 2. Tsiolkovsky-egyenlet (szöveg + képlet-kép).
3. Fajlagos impulzus (szöveg + diagram). 4. *TrueFalse*: „Nagyobb Isp = több üzemanyag kell.”
5. Folyékony vs. szilárd (két oszlopos szöveg + két kép). 6. *DragQuestion*: hajtómű részeinek
felcímkézése. 7. Videó: statikus tesztpad. 8. *SingleChoiceSet* (3 kérdés) → összesítő dia.

---

## 2. Adatmodell

```
presentation
  slides[]                               # list
    elements[]
      x, y, width, height                # number, %-ban a dia-vászonhoz képest (widget: none)
      action                             # library: AdvancedText, Link, Image, Shape, Video, Audio,
                                         #   Blanks, SingleChoiceSet, MultiChoice, TrueFalse,
                                         #   DragQuestion, Summary
      solution (html)                    # „Megjegyzés” — megoldás-magyarázat ikon mögött
      alwaysDisplayComments, backgroundOpacity (0–100)
      displayAsButton, buttonLabel, buttonSize (small|big)   # elem gombként, felugróban nyílik
      title
      goToSlideType (specified|next|previous), goToSlide     # elem mint navigációs link
      invisible                          # láthatatlan kattintható terület (gyakran goToSlide-dal)
    keywords[] { main, subs[] }          # dia-kulcsszavak (oldalsó navigáció)
    slideBackgroundSelector { imageSlideBackground | fillSlideBackground }
  keywordListEnabled / AlwaysShow / AutoHide / Opacity
  globalBackgroundSelector { image | color }
  (~50 l10n szöveg)
override
  activeSurface                          # nincs navigációs sáv, csak goToSlide-elemekkel lehet lapozni
  hideSummarySlide, showSolutionButton (on|off), retryButton (on|off)
  summarySlideSolutionButton, summarySlideRetryButton (showWhen: !hideSummarySlide)
  enablePrintButton, social{…}          # a közösségi megosztást NEM valósítjuk meg (ld. 10.)
```

- A dia **címe** = az első szöveges elem / `keywords[0].main` (a hivatalos lejátszó is így számol).
- Az `x/y/width/height` a hivatalos fix arányú vászonhoz (kb. 16:10) viszonyított százalék —
  a lejátszó ezt a vászon szélességéhez skálázza (betűméret is a vászonszélességgel arányos).

---

## 3. Lejátszó — mobil (álló, < 600 px): **olvasó-mód (reflow)**

Egy 16:10-es vászon 360 px szélességen ~225 px magas lenne, ~9 px-es betűkkel — használhatatlan.
Ezért mobil álló nézetben a dia **függőleges kártyaverembe rendeződik át**:

```
┌──────────────────────────────┐
│ ←  RAKÉTAHAJTÓMŰVEK     3/8  │  Shell fejléc + progress-csík
│ ▓▓▓▓▓▓▓▓░░░░░░░░░░░░░░░░░░░░ │
├──────────────────────────────┤
│ ╭──────────────────────────╮ │  dia-háttérkép → fejléc-sáv (max 120px,
│ │░░░ Fajlagos impulzus ░░░░│ │  gradient overlay a szöveg alá)
│ ╰──────────────────────────╯ │
│ Az Isp megmutatja, hány      │  1. elem: AdvancedText (sorrend: y, majd x)
│ másodpercig ad 1 N tolóerőt  │
│ 1 N súlyú hajtóanyag…        │
│ ┌──────────────────────────┐ │  2. elem: Image → MediaFrame (arány marad)
│ │      [diagram.png]       │ │
│ └──────────────────────────┘ │
│ ┌──────────── 💬 ──────────┐ │  `solution` → „Magyarázat” összecsukott sáv
│ │ Magyarázat               ▾│ │
│ └──────────────────────────┘ │
│ [ ▶ Videó megnyitása ]       │  displayAsButton → teljes szélességű gomb → bottom sheet
├──────────────────────────────┤
│ ◀  ● ● ◉ ○ ○ ○ ○ ○  ▶        │  StepNavigator (tap a pontsorra → dia-lista sheet)
└──────────────────────────────┘
```

**Reflow-algoritmus (`layoutSlideForStack`)**, determinisztikus, a `content.json` módosítása nélkül:
1. Kiszűrjük: `H5P.Shape` (dekoratív vonal/téglalap), `invisible` elemek **goToSlide nélkül**.
   `invisible` + goToSlide → „Ugrás: <dia címe>” link-chip lesz a dia végén.
2. **Sorokba csoportosítás:** két elem egy sorba kerül, ha függőleges kiterjedésük átfedése
   ≥ 50% (a kisebbikhez mérve). Sorok `y` szerint, soron belül `x` szerint rendezve.
3. Egy soron belüli elemek mobilon egymás alá kerülnek (balról jobbra = fentről le);
   `sm` (600–899) szélességen a ≥ 2 elemes sor 2 oszlopos grid marad, ha mindkét elem
   szöveg/kép (feladat mindig teljes szélességű).
4. Méretezés típus szerint, a százalékos méret **elhagyásával**: szöveg → természetes magasság;
   kép/videó → saját képarány, `max-height: 50vh`; feladat → teljes szélesség, saját magasság.
5. `backgroundOpacity` > 0 → az elem `--color-bg-elevated` kártyát kap (Space-en glass).
6. Dia-háttér (kép) → a dia tetején fejléc-sáv; színes háttér → a dia-kártya 8%-os tintája
   (a token-kontraszt megőrzéséért nem teljes kitöltés).
7. **Szerzői felülírás:** a mission-rekord `legymernok.cpMobileOrder[slideIndex] = [elemIndexek]`
   (NEM a `content.json`-ban) — a szerkesztő 7. pontbeli „Mobil sorrend” panelje írja.

Lapozás: vízszintes swipe a dia-területen (a feladat-elemen belüli drag-et nem nyeli el: swipe
csak, ha a gesztus nem DnD-zónán indul), alsó ◀ ▶, pontsor-tap → **dia-lista bottom sheet**
(a `keywords` szerinti címekkel, kész/hibás jelölőkkel). Fekvő mobilon és ≥ 600 px tableten:
**dia-mód** (ld. 4.) teljes képernyőn; egy kapcsoló („Dia / Olvasó nézet”) a fejlécben.

---

## 4. Lejátszó — desktop (≥ 900 px): **dia-mód**

```
┌──────────────────────────────────────────────────────────────────────────┐
│ ←  RAKÉTAHAJTÓMŰVEK ALAPJAI                       3 / 8   ⛶   ☰ Olvasó   │
├───────────────┬──────────────────────────────────────────────────────────┤
│ DIÁK        ⟨ │ ┌──────────────────────────────────────────────────────┐ │
│ ✓ 1 Cím       │ │ Fajlagos impulzus            ┌──────────────────┐    │ │
│ ✓ 2 Tsiolk.   │ │                              │                  │    │ │
│ ◉ 3 Isp       │ │ Az Isp megmutatja, hány      │   [diagram.png]  │    │ │
│ ○ 4 Kérdés ⚑  │ │ másodpercig ad 1 N …         │                  │    │ │
│ ○ 5 Foly/szil │ │                              └──────────────────┘    │ │
│ ○ 6 Címkézés⚑ │ │  [▶ Videó]                                        💬 │ │
│ ○ 7 Tesztpad  │ │                                    16:10 vászon       │ │
│ ○ 8 Kvíz ⚑    │ └──────────────────────────────────────────────────────┘ │
│ ★ Összesítés  │   ◀   ● ● ◉ ○ ○ ○ ○ ○ ★   ▶                             │
└───────────────┴──────────────────────────────────────────────────────────┘
```

- **Vászon:** `aspect-ratio: 16/10`, `width: min(100%, 1100px)`, `container-type: inline-size`;
  elemek `position:absolute; left/top/width/height: %`. Betűméret `font-size: calc(16px * 100cqw / 640)`
  — a hivatalos lejátszó arányos skálázását követi CSS-ben, JS-mérés nélkül.
- Ha egy elem tartalma kilógna a dobozából (pl. hosszú feladat): az elem belül görgethető
  (`overflow:auto`, halvány alsó fade jelzi), a dia nem nő.
- **Oldalsáv** (`keywordListEnabled`): 240 px, összecsukható (⟨); `keywordListAlwaysShow=false`
  → alapból csukva; ⚑ = a dián feladat van; ✓/✕ ikon a dia eredménye szerint.
- `displayAsButton` elem → kerek/pill gomb a pozícióján (`buttonSize`), kattintásra **modális
  panel** (desktopon középen, mobilon bottom sheet) a gyermek-lejátszóval.
- `activeSurface=true`: nincs pontsor/nyíl/oldalsáv, csak a goToSlide-elemek navigálnak
  (kalandjáték-szerű diák); billentyűzet-nyilak ekkor is működnek (a11y).
- Teljes képernyő (⛶): Fullscreen API, a Starfield 0.4 opacitással a vászon mögött.

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Diaváltás (dia-mód) | `x: ±24px` + opacity, `duration.slow`, `ease.inOut`; irány a lapozás szerint |
| Diaváltás (olvasó-mód) | ugyanaz, de a tartalom tetejére görgetés `smooth` (reduced-motion: azonnali) |
| Elemek belépése új dián | stagger 40 ms, `y: 8px → 0`, `duration.base`, `ease.out`; max. 6 elemig, a többi egyszerre |
| Gombként megjelenő elem | idle pulzálás (glow 0 → `--glow-accent` → 0, 2.4 s, 2× majd megáll) |
| Pontsor | aktív pont `layoutId` „gömb” csúszik át (`spring.soft`); feladatos dia pont-színe eredmény szerint |
| Összesítő dia | soronként beúszó táblázat (stagger 60 ms) → `ScoreBurst` |
| Megoldás mód | minden feladatos dián `Megoldás` állapot, fejlécben „Megoldás mód — Kilépés” chip |

---

## 6. Pontozás

- `maxScore = Σ gyermek.maxScore` (csak a pontozható `action`-ök); `score = Σ gyermek.score`.
- A dia állapota: `notAnswered` / `onlyCorrect` / `hasIncorrect` (a hivatalos `containsOnlyCorrect`/
  `containsIncorrectAnswers` szövegek mintájára) — ez színezi a pontsort és az oldalsávot.
- **Beküldés:** az összesítő dián „Eredmény beküldése” → megerősítő dialógus (`confirmDialog*`
  szövegek) → `completed` + eredmény a backendnek. `hideSummarySlide=true` esetén az utolsó dia
  után megjelenő `ScoreBurst` küldi be.
- Feladat nélküli prezentáció: `completed` = minden dia meg lett nyitva; `score/maxScore = 0/0`,
  az XP a misszió fix „olvasási” XP-je.
- `override.retryButton/showSolutionButton = off` → a gyermekek gombjait is felülírja
  (a hivatalos viselkedés szerint lefelé öröklődik).

---

## 7. Szerkesztő

**Okos szerkesztő kötelező** (ez az egyik vászon-widget); a `SemanticsForm` csak az elem
tulajdonság-paneljén és a „Haladó” fülön (override, l10n) jelenik meg.

**Desktop (≥ 1200 px ideális, ≥ 900 px működik):**
```
┌──────────────────────────────────────────────────────────────────────────────┐
│ [T Szöveg][🖼 Kép][▶ Videó][♪ Hang][🔗 Link][▭ Alakzat][✓ Feladat ▾]  ↶ ↷  👁 │
├──────────┬─────────────────────────────────────────────┬─────────────────────┤
│ DIÁK     │  ┌───────────────────────────────────────┐  │ ELEM: Kép           │
│ ┌──────┐ │  │ ┌─────────────┐    ┌╌╌╌╌╌╌╌╌╌╌╌╌╌┐    │  │ Fájl [diagram.png]  │
│ │ 1    │ │  │ │ Fajlagos    │    ╎ [diagram]   ╎◢   │  │ Alt  [Isp görbe…]   │
│ └──────┘ │  │ │ impulzus…   │    └╌╌╌╌╌╌╌╌╌╌╌╌╌┘    │  │ ─ Megjelenés ─      │
│ ┌══════┐ │  │ └─────────────┘   ┊ igazítás-vonal    │  │ ☐ Gombként          │
│ ║ 3    ║ │  │                                       │  │ Háttér-átl. [0  ]   │
│ └══════┘ │  └───────────────────────────────────────┘  │ ─ Navigáció ─       │
│ [+ Dia]  │  Háttér: [● Globális ○ Kép ○ Szín]           │ Ugrás: [nincs ▾]    │
│ ↑ ↓ ⧉ 🗑 │  Kulcsszavak: [Isp] [+]                      │ Megjegyzés [html]   │
└──────────┴─────────────────────────────────────────────┴─────────────────────┘
```
- **Vászon-interakció** (saját pointer-kezelés, nem dnd-kit — szabad pozíció, nem zónák):
  mozgatás drag-gel, 8 fogantyús átméretezés, **igazító vonalak** (vászon-közép, más elemek
  élei/közepe, 1% snap), Shift = arányos méretezés / tengelyre zárt mozgatás.
  Billentyűzet: nyilak 1%, Shift+nyíl 5%, Del törlés, Ctrl+D duplikálás, Ctrl+Z/Y.
- Z-sorrend = `elements[]` sorrend: „Előre / Hátra hoz” gombok.
- Elem dupla kattintás → a gyermek típus **saját okos szerkesztője** jobb oldali panelben
  (vagy `SemanticsForm`), a vászon élő előnézetet mutat.
- Bal oldali dia-lista: mini-renderelt bélyegképek (ugyanaz a lejátszó, `scale` transzformmal),
  fel/le + drag a sorrendhez, duplikálás, törlés (megerősítéssel, ha van rajta feladat).
- **„Mobil sorrend” panel** (👁 előnézet mellett): a 3. pont reflow-eredménye listaként, drag/fel-le
  gombokkal felülírható → `legymernok.cpMobileOrder`. Az előnézet mobil keretre vált.
- Új elem alapértelmezett helye: az utolsó elem alá (`y = max(y+height) + 2%`), ha nem fér,
  a vászon közepére — így a reflow-sorrend magától is logikus marad.

**Mobil szerkesztő (< 900 px):** szabad vászon-szerkesztés NINCS (pontatlan, frusztráló). Helyette
**lista-szerkesztő**: dia-kártyák → egy dián belül az elemek a reflow-sorrendben, fel/le gombokkal;
új elem „+ Elem” sheetből. A pozíciót automatikusan számoljuk (egymás alá, teljes szélesség,
egyenlő térköz) — a desktop-elrendezés így nem sérül, csak egyszerű. Egy már desktopon
elrendezett diánál a mobil szerkesztő a pozíciókhoz nem nyúl, csak tartalmat/sorrendet ír
(sorrend → `cpMobileOrder`), és jelzi: „Elrendezés desktopon szerkeszthető”.

Gyors-sablonok: „Előadás 5 diával + záró kvíz”, „Képes lépésről lépésre (kép bal, szöveg jobb)”.

---

## 8. Akadálymentesség

- A dia `role="group"`, `aria-roledescription="dia"`, `aria-label="3. dia / 8: Fajlagos impulzus"`;
  diaváltáskor `aria-live` bejelentés. Billentyűzet: ←/→ lapoz (ha a fókusz nem beviteli mezőn).
- **DOM-sorrend = olvasó-mód sorrendje** dia-módban is (vizuálisan abszolút pozíció, de a
  fókusz- és felolvasási sorrend a reflow-algoritmus szerinti, nem az `elements[]` z-sorrendje).
- `invisible` goToSlide-területek: látható fókusz-keret és `aria-label` = `title` vagy „Ugrás a
  N. diára”. Gombként megjelenő elemeknél a modális panel fókuszcsapdás, Esc zár.

---

## 9. Megvalósítás

| Komponens | Feladat |
|---|---|
| `players/CoursePresentationPlayer.tsx` | állapot (aktív dia, gyermek-eredmények), mód-váltás, összesítés |
| `players/cp/SlideCanvas.tsx` / `SlideStack.tsx` | dia-mód (abszolút) / olvasó-mód (reflow) |
| `players/cp/layoutSlideForStack.ts` | reflow-algoritmus — tiszta függvény, unit-tesztelve |
| `players/cp/SlideNavigator.tsx`, `SlideListSheet.tsx`, `SummarySlide.tsx` | navigáció, összesítő |
| `editors/cp/CoursePresentationEditor.tsx`, `CanvasEditor.tsx`, `ElementInspector.tsx`, `MobileOrderPanel.tsx` | szerkesztő |

- **Méret: XL** (lejátszó L, vászon-szerkesztő L). Függőség: a beágyazott feladat-lejátszók
  (MultiChoice, TrueFalse, Blanks, SingleChoiceSet, DragQuestion, Summary) + 45-ös média-típusok;
  amíg egy gyermek nincs kész, az az elem fallback-iframe-ben fut.
- **Prioritás: P2** — lejátszó a P1-es kérdéstípusok után (Moodle-importhoz fontos),
  vászon-szerkesztő utolsó a vásznak közül (`h5p_support.md` 9/3.).

---

## 10. Nyitott kérdések / edge case-ek

- Szándékos átfedések (szöveg egy kép *fölött*, mint felirat): a reflow ezt szétszedi. Heurisztika:
  ha egy szöveg-elem ≥ 80%-ban egy kép területén belül van → a kép **feliratává** válik (overlay
  marad mobilon is). Tesztelni valós Moodle-exportokon.
- Social share és print: nem implementáljuk (a mezőket megőrizzük exporthoz).
- Nagyon sok elemes dia (> 15) mobilon hosszú — szerkesztőben figyelmeztetés.
- Videó elem auto-pause diaváltáskor; hang-elem folytatódjon-e (hivatalos: megáll) → megáll.
- A `cpMobileOrder` elavul, ha desktopon elemet törölnek/adnak hozzá → index helyett az elemek
  `action.subContentId`-jára hivatkozzunk.
