# Memory Game (`H5P.MemoryGame` 1.3) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-memory-game/semantics.json`,
> `docs/reference/h5p/h5p-org/…tutorials-for-authors_memory-game.md`. Közös: `FlipCard` (25).

## 1. Összefoglaló

Klasszikus párkereső: lefordított kártyák, egyszerre kettő fordítható; egyező pár esetén nyitva maradnak
(opcionális magyarázó szöveggel). Párosítás lehet **azonos kép–azonos kép**, vagy **kép–hozzá tartozó
másik kép** (`match`). Pedagógiailag gyenge mérőeszköz, de jó **ráhangoló / jutalom-játék** egy
csillagrendszer elején vagy végén, és a képi asszociációt (alkatrész ↔ kapcsolási jel) erősíti.

**LégyMérnök példa** — „Alkatrész ↔ kapcsolási jel” (`match` párok):
| `image` | `match` | `description` (pár megtalálásakor) |
|---|---|---|
| ellenállás fotó | ellenállás jel | „Az ellenállás az áramot korlátozza; színkódos gyűrűk jelzik az értékét.” |
| elektrolit kondenzátor fotó | polarizált kondenzátor jel | „Polaritásra érzékeny — fordítva bekötve tönkremehet.” |
| LED fotó | LED jel | „A hosszabb láb az anód.” |

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `cards[]` (2–100) | group | `image` (**kötelező**), `imageAlt` (kötelező), `audio` (opc.), `match` (opc. kép), `matchAlt`, `matchAudio`, `description` (opc., pár-találatkor) |
| `behaviour.useGrid` | bool, default true | négyzetes elrendezésre törekszik |
| `behaviour.numCardsToUse` | number, opc. | véletlen részhalmaz a párokból |
| `behaviour.allowRetry` | bool, default true | |
| `lookNFeel.themeColor` | color | nálunk **figyelmen kívül** (tokenek), exportban érintetlen |
| `lookNFeel.cardBack` | image, opc. | egyedi kártya-hátlap; nincs megadva → a mi Space-témájú hátlapunk |
| `l10n` (`cardTurns`, `timeSpent`, `feedback`, `tryAgain`, `done`, `cardPrefix`, `cardUnturned`, `cardTurned`, `cardMatched`, …) | text | i18n felülírja |

Egy `cards[]` elem = **egy pár** (két kártya a pályán): `match` nélkül az `image` kétszer, `match`-csel
`image` + `match`.

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  Alkatrész-memória             │
│  ⏱ 0:42      ⟲ 14 fordítás  3/8 │  státusz-sor: idő, fordítások, párok
├──────────────────────────────────┤
│ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐
│ │ ✦✦✦  │ │[fotó]│ │ ✦✦✦  │ │ ✓pár │  4 oszlop (≤ 16 kártya)
│ │ ✦✦✦  │ │ R    │ │ ✦✦✦  │ │ halv.│  ✦ = hátlap (Space minta)
│ └──────┘ └──────┘ └──────┘ └──────┘
│ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐
│ │ ✦✦✦  │ │ ✦✦✦  │ │[jel] │ │ ✦✦✦  │
│ └──────┘ └──────┘ └──────┘ └──────┘
│   ...  (négyzetes cellák)          │
├──────────────────────────────────┤
│ ┌ pár-leírás (bottom sheet) ─────┐ │  pár találatkor, ha van description
│ │ LED — A hosszabb láb az anód.  │ │  tap/swipe le = bezár, auto 4 s
│ └────────────────────────────────┘ │
└──────────────────────────────────┘
```

- **Rács-számítás:** `useGrid=true` → oszlopszám = a kártyaszámhoz legközelebbi négyzetes elrendezés,
  de mobil **portrén max 4 oszlop** (≤ 16 kártya), 5 oszlop 17–30 kártyánál; a cellák négyzetesek, a
  rács a képernyő-magasságba **görgetés nélkül** igyekszik férni (cella = min(szélesség/oszlop,
  (elérhető magasság)/sor)); ha így < 56 px lenne, görgethető marad. `useGrid=false` → flex-wrap,
  fix 88 px cella.
- **Tap = fordítás.** Két felfordított kártya után a pálya 800 ms-ig (nem egyező pár) **input-zárolt**;
  harmadik tap a zárolás alatt azonnal visszafordítja az előző kettőt és az újat fordítja (gyorsabb
  ritmus, a H5P is engedi).
- Hang: ha a kártyának van `audio`-ja, fordításkor lejátszik (első interakció után — mobil autoplay szabály);
  némítás a fejlécben.
- Fekvő mobil: a rács a teljes szélességet kihasználja, a státusz-sor oldalra kerül.

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────────┐
│ ←  Alkatrész-memória          ⏱ 0:42   ⟲ 14   Párok 3/8   [🔊]   │
├──────────────────────────────────────────────────────────────────┤
│      ┌────┐ ┌────┐ ┌────┐ ┌────┐ ┌────┐ ┌────┐    ┌─ Talált ──┐ │
│      │ ✦  │ │fotó│ │ ✦  │ │ ✓  │ │ ✦  │ │ ✦  │    │ R  ↔ ─▭─  │ │
│      └────┘ └────┘ └────┘ └────┘ └────┘ └────┘    │ C  ↔ ─||─ │ │
│      ┌────┐ ┌────┐ ┌────┐ ┌────┐ ┌────┐ ┌────┐    │ LED ↔ ─▷|─│ │
│      │ ✦  │ │ ✦  │ │jel │ │ ✦  │ │ ✦  │ │ ✦  │    │ (leírások)│ │
│      └────┘ └────┘ └────┘ └────┘ └────┘ └────┘    └───────────┘ │
└──────────────────────────────────────────────────────────────────┘
```

- Max 1100 px; ≥ 900 px-en jobb oldali **„Talált párok” panel**: a megtalált pár mini-képe + leírása
  (a mobil bottom-sheet itt nem kell, a leírás nem takar). Cella max 140 px.
- Billentyű: nyilak a rácsban (roving tabindex), Enter/Space fordít; `M` némít.

## 5. Állapotok, animációk, visszajelzés

| Esemény | Mozgás |
|---|---|
| fordítás | `FlipCard` (25) gyorsított: `rotateY` 2 × `base` (200 ms) — játéknál a `slow` túl lassú |
| egyező pár | mindkét kártya scale 1→1.08→1 (`spring.snap`), success keret + ✓, csillagpor a kettő között húzott ívben (Space témán); 600 ms után halványul (opacity 0.55) és „zárolt” |
| nem egyező | 800 ms várakozás, enyhe rázás (±4 px, mindkét kártyán), majd visszafordul |
| `match`-pár (két különböző kép) | találatkor egy rövid fénycsík köti össze a két kártyát (SVG path `pathLength 0→1`, `base`) — vizuálisan mutatja az összetartozást |
| játék vége | `ScoreBurst` + statisztika (idő, fordítások, „tökéletes játék”-szint: fordítás = 2×pár) |
| újrakezdés | kártyák összeúsznak középre, keverés, visszaosztás (`layout`, stagger 30 ms) |

## 6. Pontozás

- A hivatalos típus **nem ad tényleges pontszámot**: a játék végén `cardTurns` és `timeSpent`
  látszik, xAPI `completed` statement megy (a pontos `score`-mezőt a hivatalos forrásban ellenőrizni kell
  — ha `score = maxScore` teljesítéskor, igazodunk).
- Nálunk: `completed = success = true` minden pár megtalálásakor; `score = maxScore = 1` (teljesítés).
- A hatékonyság (fordítások / ideális fordítások, idő) a `answers`-ben + a mission-rekord
  `legymernok` kulcsa szerinti **bónusz-XP**-ként értelmezhető (backend dönti el; nem módosítja a
  H5P-kompatibilis pontot). Pl. ≤ 1.5× ideális fordítás → „Fotografikus memória” jelvény.
- `numCardsToUse` → a részhalmaz minden próbálkozásnál újra sorsolódik.

## 7. Szerkesztő

```
 Mobil                                  Desktop
┌──────────────────────────────┐       ┌────────────────────────────┬──────────────────────┐
│ Párok (8)   [🖼⇪ Képek tömegesen]│     │ Párosítás: (•) Azonos kép   │  előnézet (rács,     │
│ Párosítás: ( ) Azonos kép     │       │            ( ) Kép ↔ másik   │  felfordítva/lefordít│
│            (•) Kép ↔ másik kép│       │ ┌───────┐   ┌───────┐  ▲▼🗑 │  va kapcsolóval)     │
│ ┌ Pár 3 ────────── ▲▼🗑 ──┐   │       │ │ fotó  │ ↔ │  jel  │      │                      │
│ │ [fotó] ↔ [jel]            │ │       │ └───────┘   └───────┘      │                      │
│ │ Alt: [LED fotó] [LED jel] │ │       │ Alt: [___]   Alt: [___]    │                      │
│ │ Leírás: [A hosszabb láb…] │ │       │ Leírás: [_____________] 🔊 │                      │
│ └───────────────────────────┘ │       │ [+ Pár]  [Aa Szövegkártya] │                      │
└──────────────────────────────┘       └────────────────────────────┴──────────────────────┘
```

- **Pár-központú UI:** egy sor = két kártya-hely egymás mellett (a „Kép ↔ másik kép” módban a második
  hely aktív; „Azonos kép” módban a második a tükörkép, szürkén). A mód csak UI-kapcsoló: a `match`
  mező kitöltöttségéből adódik.
- **Tömeges kép-feltöltés**: azonos-kép módban N kép → N pár; kép↔kép módban fájlnév-párosítás
  (`led.jpg` + `led-jel.png`) vagy két lépcsős feltöltés (bal oszlop, majd jobb oszlop).
- **„Szövegkártya”** (`Aa`): a `image` kötelező, ezért szöveges kártyához a szerkesztő a megadott
  szöveget a mi kártya-stílusunkban **képpé rendereli** (SVG → PNG, a téma semleges változatában) —
  így a `content.json` szabványos marad, Moodle-ben is működik. (Pl. „Ohm” ↔ Ω-jel képe.)
- Alt-szöveg kötelező (semantics is az); javaslat: a fájlnévből/szövegkártya szövegéből előtöltve.
- Validáció: ≥ 2 pár; páratlan / azonos képek figyelmeztetés (két pár ugyanazzal a képpel = kétértelmű).
- **„További beállítások”:** `behaviour.useGrid`, `numCardsToUse`, `allowRetry`, `lookNFeel.cardBack`;
  páronként `audio`/`matchAudio` a pár „⋯” menüjében. `lookNFeel.themeColor` és l10n csak a „Haladó” fülön.

## 8. Akadálymentesség

- Rács `role="grid"`; kártya `button`, `aria-label` = `cardPrefix` + állapot (`cardUnturned` /
  `cardTurned` + alt-szöveg / `cardMatched`); egyezés/nem egyezés `aria-live` (`cardMatchedA11y`,
  `cardNotMatchedA11y`).
- Időzítő csak kijelzés, nem korlát (alapok 8); a státusz-sor elrejthető („Időmérés ki”), ha a stressz zavar.
- Hang nélküli kártyákon a hangikon nem jelenik meg; a hang sosem az egyetlen információ.

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `players/MemoryGamePlayer.tsx` | `useMemoryGame` reducer (deck, flipped, matched, lock, turns, timer), `MemoryCard` (`FlipCard`-ra épül), `MatchedPanel` / `PairSheet` |
| `editors/MemoryGameEditor.tsx` | pár-sorok, tömeges feltöltés, `TextCardRenderer` (szöveg → PNG) |

- **Méret: M** (játékmenet-reducer + rács-méretezés + szövegkártya-renderer).
- Függőség: nincs új (`FlipCard` a 25-ből; PNG-renderelés `canvas`-szal).
- **Prioritás: P3** — motiváló, de a tanulási érték kisebb; a pontozott és tanulókártya-típusok után.

## 10. Nyitott kérdések / edge case-ek

- Nagyon sok pár (50 pár = 100 kártya) mobilon: a szerkesztő ajánlja `numCardsToUse` beállítását (≤ 10 pár).
- Félbehagyott játék: állapot mentése (kártya-sorrend, nyitott párok, idő) — kell-e? Javaslat: nem,
  újrakezdés (rövid játék).
- Szövegkártya-képek téma-függése: a renderelt PNG fix színű → semleges (téma-független) stílus kell,
  különben light témán kirí.
- Két különböző pár azonos képpel (`image` egyezik): a játék nem tudja eldönteni → szerkesztő-validáció tiltja.
