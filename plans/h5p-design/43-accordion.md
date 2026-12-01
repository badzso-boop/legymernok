# 43 — Accordion (`H5P.Accordion 1.0`)

> Közös szabályok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-accordion/semantics.json`.
> Nem pontozott, tartalom-típus. Leggyakrabban Column / Interactive Book elemeként fut.

---

## 1. Összefoglaló

Címsorokból álló, egyenként kinyitható panelek, mindegyik mögött formázott szöveg
(`H5P.AdvancedText`). Hosszú tartalom tömörítésére: GYIK, képletgyűjtemény, „mélyebben” részek.

**Pedagógiai cél:** a fő gondolatmenet látható marad, a részletek igény szerint nyílnak —
csökkenti a kognitív terhelést; a tanuló maga dönti el, mibe ás bele.

**LégyMérnök példa — „Hibaelhárítás: a próbapadi hajtómű nem gyullad be”:**
panelek: „1. Gyújtóáramkör ellenőrzése” · „2. Üzemanyag-nyomás” · „3. Oxidálószer-szelep” ·
„4. Telemetria-naplók olvasása” — mindegyikben lépéslista és kódrészlet (`pre/code`).

---

## 2. Adatmodell

```
panels[]                     # list (min 1)
  title       text           # panel-címsor
  content     library        # kizárólag H5P.AdvancedText 1.1
hTag          select h2|h3|h4 (default h2)   # a címsorok HTML-szintje (vizuálisan nem változtat)
```

Ennyi — nincs `behaviour`, nincs pontozás. Az `hTag` csak szemantika: Book-fejezetben (`h2` a
fejezetcím) a szerkesztő `h3`-at javasol.

---

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ╭──────────────────────────╮ │
│ │ 1. Gyújtóáramkör       ⌄ │ │  csukott panel: 56 px magas sor, teljes szélesség
│ ╰──────────────────────────╯ │
│ ╭──────────────────────────╮ │
│ │ 2. Üzemanyag-nyomás    ⌃ │ │  nyitott panel — a címsor sticky (top: Shell fejléc alatt),
│ ├──────────────────────────┤ │  amíg a panel tartalma görög, így bármikor becsukható
│ │ Ellenőrizd a nyomás-     │ │
│ │ távadó értékét:          │ │
│ │ ┌──────────────────────┐ │ │
│ │ │ $ telemetry --psi    │ │ │  pre/code: vízszintesen görgethető (egyetlen kivétel
│ │ └──────────────────────┘ │ │  a „nincs vízszintes scroll” szabály alól, a blokkon belül)
│ │ • 250 psi alatt …        │ │
│ ╰──────────────────────────╯ │
│ ╭──────────────────────────╮ │
│ │ 3. Oxidálószer-szelep  ⌄ │ │
│ ╰──────────────────────────╯ │
└──────────────────────────────┘
```

- Panelek között 8 px, radius `md`, háttér `--color-bg-elevated` (Space: glass). Nyitott panel
  bal szélén 3 px-es `--color-accent-primary` csík.
- **Több panel lehet nyitva egyszerre** (ld. 10. — a hivatalos viselkedéssel egyeztetendő).
- Kinyitáskor, ha a panel címsora a képernyő alsó harmadában van, finoman úgy görgetünk, hogy a
  címsor a képernyő felső negyedébe kerüljön (különben a kinyílt tartalom „láthatatlanul” nyílik).

---

## 4. Lejátszó — desktop

- Ugyanaz, max. 760 px szélesség; hover: címsor háttér +4% világosság (`duration.fast`).
- Ha ≥ 4 panel van: a lista fölött jobbra igazítva **„Mind kinyit / Mind becsuk”** szöveggomb.
- A sticky címsor desktopon is működik.

```
                     ┌─────────────────────────────────────────────┐
                     │                    [Mind kinyit] [Mind becsuk]
                     │ ╭ 1. Gyújtóáramkör ellenőrzése          ⌄ ╮ │
                     │ ╭ 2. Üzemanyag-nyomás                   ⌃ ╮ │
                     │ ┃ Ellenőrizd a nyomástávadó értékét: …     │ │
                     │ ╰─────────────────────────────────────────╯ │
                     │ ╭ 3. Oxidálószer-szelep                 ⌄ ╮ │
                     └─────────────────────────────────────────────┘
```

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Kinyitás | magasság `0 → auto` (framer-motion `animate={{ height: "auto" }}`), `duration.slow`, `ease.inOut`; a tartalom opacity 0 → 1 80 ms késleltetéssel |
| Becsukás | fordított, de opacity előbb (`duration.fast`), utána magasság |
| Chevron | `rotate: 0 → 180`, `spring.soft` |
| Bal oldali accent-csík | `scaleY: 0 → 1` (origin top), `duration.base` |
| „Mind kinyit” | panelek stagger 40 ms |
| Első megtekintés (completion-hez) | a címsor mellett apró „olvasva” pötty (●, `--color-text-secondary`) fade-in — nem gamifikált, csak tájékoztató |

Reduced-motion: magasság-animáció nélkül, azonnali nyit/zár.

---

## 6. Pontozás

- Nincs pontszám (`maxScore = 0`). A hivatalos típus nem küld `completed`-et.
- **Mi completion-szabálya** (Column/Book haladáshoz): `completed`, ha minden panel legalább
  egyszer nyitva volt *vagy* a szülő-konténer más módon (pl. fejezet-sentinel) késznek tekinti.
  Önálló missionként: mint egy CONTENT mission — „Befejezés” gomb mindig aktív, a panel-megnyitások
  csak analitikára (melyik panelt nyitják a legtöbben → szerzői visszajelzés).

---

## 7. Szerkesztő

A generikus `SemanticsForm` **majdnem elég** (lista + szöveg + rich text); egy vékony okos nézet
teszi kényelmessé:

```
 Desktop (bal: szerkesztő, jobb: élő előnézet)       Mobil
┌──────────────────────────────────────┐         ┌──────────────────────────┐
│ PANELEK                    4 panel   │         │ Szerkesztés │ Előnézet    │
│ ┌ ≡ 1 [Gyújtóáramkör ellenőrz.] ↑↓🗑 ┐│         │ ┌ 1 Gyújtóáramkör   ↑↓ ⋯┐│
│ │  [RichText szerkesztő …        ]  ││         │ └───────────────────────┘│
│ └───────────────────────────────────┘│         │ ┌ 2 Üzemanyag-nyomás ↑↓⋯┐│
│ ┌ ≡ 2 [Üzemanyag-nyomás     ] ▸ ↑↓🗑 ┐│         │ └───────────────────────┘│
│ └───────────────────────────────────┘│         │ [+ Panel]  [⇪ Markdown]  │
│ [+ Panel]   [⇪ Markdown-ból]         │         │ (tap → teljes képernyős  │
│ ▸ További: címsor-szint [h3 ▾]       │         │  szerkesztő sheet)       │
└──────────────────────────────────────┘         └──────────────────────────┘
```

- Panel-kártya: cím inline szerkeszthető, a tartalom (AdvancedText) a közös RichText-szerkesztővel
  (ld. `45-alap-media-szoveg.md`), egyszerre csak egy kártya nyitva szerkesztésre.
- **Markdown-ból:** `## Cím` / `### Cím` sorok → panelek, a köztük lévő szöveg a tartalom.
- `hTag` „További beállítások” alatt; Column/Book-on belül automatikus javaslat (h3).
- Validáció: üres cím nem engedett; üres tartalom figyelmeztetés (nem hiba).

---

## 8. Akadálymentesség

- WAI-ARIA Accordion minta: címsor `<hTag><button aria-expanded aria-controls>`; panel
  `role="region" aria-labelledby`.
- Billentyűzet: Enter/Space nyit-zár; ↑/↓ a címsorok között; Home/End első/utolsó.
- **Böngészős keresés (Ctrl+F):** a csukott tartalom `hidden="until-found"` attribútummal —
  a böngésző megtalálja és a `beforematch` eseményre automatikusan kinyitjuk a panelt
  (nem támogató böngészőn: csukott tartalom DOM-ban marad `display:none` helyett
  `height:0; overflow:hidden` + `inert`).
- Fókusz-gyűrű a címsor-gombon (`--glow-accent`).

---

## 9. Megvalósítás

| Komponens | Feladat |
|---|---|
| `players/AccordionPlayer.tsx` | panel-állapotok, completion, „mind kinyit” |
| `players/accordion/AccordionPanel.tsx` | animált panel, sticky címsor, `until-found` |
| `editors/AccordionEditor.tsx` | panel-lista + markdown import |

- **Méret: S.** Függőség: `RichText` (megjelenítés), közös RichText-szerkesztő (45.).
- **Prioritás: P2** — egyszerű, gyakran használt a Book/Column tartalmakban; a Column (P1) után
  azonnal érdemes.

---

## 10. Nyitott kérdések / edge case-ek

- A hivatalos H5P Accordion egyszerre egy vagy több nyitott panelt enged? Importált tartalomnál
  a viselkedést a forrásból ellenőrizni; a mi alapértelmezésünk a több-nyitott (olvasásnál jobb).
- Mélylink egy panelre (`?panel=2`) Book-on belül — hasznos lenne GYIK-hivatkozáshoz; a Book
  `sec` paraméterével kombinálva.
- Nagyon hosszú panel (> 2 képernyő): sticky címsor + a panel alján „Becsukás ⌃” gomb.
- Panelen belüli kép (AdvancedText `img`?) — a `tags` lista nem engedi; marad szöveg.
