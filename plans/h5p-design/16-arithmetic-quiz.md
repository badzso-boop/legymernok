# 16 — Arithmetic Quiz (`H5P.ArithmeticQuiz 1.1`)

> Forrás: `docs/reference/h5p/content-types/h5p-arithmetic-quiz/semantics.json`, `README.md` · Közös szabályok: `00-alapok.md`
> Lejátszó: `players/ArithmeticQuizPlayer.tsx` · Szerkesztő: `editors/ArithmeticQuizEditor.tsx`

---

## 1. Összefoglaló

**Generált**, időmért gyakorló-kvíz: a szerző csak a típust adja meg (alapművelet vagy lineáris egyenlet,
nehézség, kérdésszám), a feladatokat a lejátszó véletlenszerűen állítja elő. Kérdésenként néhány
válaszlehetőség (gomb), a kadét a lehető leggyorsabban válaszol; a végén pont + idő. Két mód:
- `arithmetic`: összeadás / kivonás / szorzás / osztás, az eredmény 0–100 között;
- `linearEquation`: `basic` (3x = 12), `intermediate` (4x − 3 = 13), `advanced` (5x + 3 = 3x + 15),
  opcionálisan törtekkel (`useFractions`).

**Pedagógiai cél:** fejszámolási / egyenletrendezési rutin, „drill”; a mérnökhallgatónak inkább
bemelegítő mini-játék (pl. küszöb előtti „kalibráció”), illetve időre menő ranglista-alap.

**LégyMérnök példa („Navigációs számítógép kalibrálása” — mini-küldetés a Matek-alapok rendszerben):**
`linearEquation`, `intermediate`, `useFractions = true`, 10 kérdés — narratíva: „A fedélzeti számítógép
újraindult, kézzel kell megoldanod a pálya-korrekciós egyenleteket!”

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `intro` | text, max 100 | rövid bevezető a start-képernyőn |
| `quizType` | `arithmetic` \| `linearEquation` | |
| `arithmeticType` | `addition`\|`subtraction`\|`multiplication`\|`division` | showWhen: `arithmetic` |
| `equationType` | `basic`\|`intermediate`\|`advanced` | showWhen: `linearEquation` |
| `useFractions` | bool | showWhen: `linearEquation` |
| `maxQuestions` | 2–100 (20) | |
| `UI.*` | szöveg | `score`, `time`, `go`, `startButton`, `retryButton`, `durationLabel`, `humanizedQuestion` („What does :arithmetic equal?”), `humanizedEquation`, `humanizedVariable`, operátor-nevek, `slideOfTotal` — i18n-ből |

Nincs `behaviour`, nincs `passPercentage`, nincs feedback-mező — a tartalom szinte csak konfiguráció.

---

## 3. Lejátszó — mobil

```
 Start                          Kérdés                          Eredmény
┌───────────────────────┐   ┌───────────────────────┐   ┌───────────────────────┐
│ ←  KALIBRÁCIÓ         │   │ ← KALIBRÁCIÓ    4/10  │   │ ← KALIBRÁCIÓ          │
├───────────────────────┤   │ ⏱ 00:37    ★ 3        │   ├───────────────────────┤
│                       │   ├───────────────────────┤   │      KÉSZ!            │
│   ◎ (radar-ikon)      │   │                       │   │     ◯ 8 / 10          │
│                       │   │   4x − 3 = 13         │   │   ⏱ 01:42             │
│ A fedélzeti számító-  │   │                       │   │   ⌀ 10,2 s / kérdés   │
│ gép újraindult …      │   │     x = ?             │   │   Új rekord! 🏆       │
│                       │   │                       │   │   +60 XP              │
│ 10 lineáris egyenlet  │   │ ┌──────┐┌──────┐┌────┐│   │                       │
│ · közepes · törtekkel │   │ │  4   ││  ⁵⁄₂ ││ 16 ││   │ ┌ Hibák ────────────┐ │
│                       │   │ └──────┘└──────┘└────┘│   │ │ 2x+1=⁷⁄₂  x=⁵⁄₄ ✕ │ │
│ Legjobb: 8/10, 1:55   │   │                       │   │ │ …                 │ │
├───────────────────────┤   ├───────────────────────┤   │ └───────────────────┘ │
│ [    INDÍTÁS    ]     │   │ (nincs akció-gomb:    │   ├───────────────────────┤
└───────────────────────┘   │  a tap a válasz)      │   │ [     ÚJRA      ]     │
                            └───────────────────────┘   └───────────────────────┘
```

**Folyamat és interakciók**
1. Start → teljes képernyős **3-2-1-„GO!”** visszaszámlálás (`UI.go`), az óra csak utána indul.
2. Kérdés: nagy, középre zárt kifejezés (monospace számjegyek, a törtek KaTeX-szel vagy saját
   `Fraction` komponenssel); alatta válasz-gombok egy sorban (mobilon 3 gomb ≈ 108 px széles, 64 px magas,
   a hüvelykujj-zónában).
3. Tap = végleges válasz → rövid visszajelzés (helyes: 400 ms; hibás: 900 ms, a helyes gomb is
   kiemelve) → automatikusan a következő kérdés. Visszalépés nincs.
4. Fejléc-sáv: eltelt idő (`UI.time`), pont (`UI.score`), „4 / 10” (`slideOfTotal`).
5. Az eredményoldal a hibás feladatokat listázza a helyes megoldással (a H5P-ban ez nincs — tanulási
   többlet, a pontozást nem érinti).
- **Szünet:** a fejléc ⏸ gombja (és a lap elhagyása / `visibilitychange`) megállítja az órát és
  elhomályosítja a kérdést (hogy szünetben ne lehessen gondolkodni) — alapok 8. időkorlát-szabály.

---

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────┐
│ ←  KALIBRÁCIÓ                   ⏱ 00:37    ★ 3    4 / 10   ⏸ │
├───────────────────────────────────────────────────────────────┤
│                                                               │
│                       4x − 3 = 13                  (h3)        │  max 760 px
│                          x = ?                                │
│                                                               │
│            ┌─────────┐   ┌─────────┐   ┌─────────┐            │
│            │  [1] 4  │   │ [2] ⁵⁄₂ │   │ [3] 16  │            │
│            └─────────┘   └─────────┘   └─────────┘            │
└───────────────────────────────────────────────────────────────┘
```

- Billentyűk: `1`/`2`/`3` (a gombokon kis jelölés), `Space` = szünet/folytatás. A gyors billentyűs
  válasz a „speedrun” élmény lényege.

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Visszaszámlálás | „3”, „2”, „1” számok scale 1.6 → 1 + fade (egyenként 600 ms), „GO!” accent glow-val, Space-en a háttér csillagai rövid warp-csíkot húznak |
| Kérdésváltás | gyors: a kifejezés felfelé ki, az új alulról be (y ±24, `base`) — itt **nem** a `slow` diaváltás, a tempó a lényeg |
| Helyes | alapok 4.2 (rövidített, 400 ms); a ★ pontszámláló `+1` felúszik |
| Hibás | alapok 4.2 rázás; a helyes gomb success keretet kap |
| Sorozat | 5 helyes egymás után: a fejléc-sáv rövid „combo” fénycsíkot kap (`fast`) — csak vizuális |
| Óra | másodpercenként tick; utolsó 10% kérdésnél nincs extra nyomás-animáció (tudatosan) |
| Eredmény | `ScoreBurst`; új egyéni rekord esetén 🏆 chip `spring.snap` |

---

## 6. Pontozás

- `maxScore = maxQuestions`; kérdésenként 1 pont a helyes válaszért, hibásért 0 (nincs büntetés).
- Az idő **nem** módosítja a H5P-pontot; `durationMs` az eredményobjektumban megy (alapok 6.), így a
  backend ranglistát / „legjobb idő” rekordot vezethet belőle.
- `success`: nincs hivatalos küszöb → `completed = true` a végén; `success = score === maxScore`
  (javaslat; az XP úgyis arányos).
- Generálás: a hivatalos generátor szabályait követjük (alapművelet: operandusok úgy, hogy az eredmény
  0–100 közötti egész, osztásnál maradék nélkül; egyenlet: egész vagy — `useFractions` — tört megoldás),
  a rossz alternatívák a helyes közelében (±1..±10, ill. tört variánsok), duplikáció nélkül.
- Seedelt PRNG (`seed` az állapotban) → folytatáskor és az xAPI-ban reprodukálható feladatsor.

---

## 7. Szerkesztő

Itt a generikus `SemanticsForm` is majdnem elég (6 mező, `showWhen`-nel) — az okos szerkesztő vékony:

```
┌──────────────────────────────────────┬──────────────────────────┐
│ Bevezető (max 100) [A fedélzeti …  ] │  ÉLŐ MINTA               │
│ Típus      ( Alapművelet | Egyenlet )│  Így fognak kinézni:     │
│ Nehézség   ( Alap | Közép | Haladó ) │   4x − 3 = 13            │
│            3x=12  4x−3=13  5x+3=3x+15│   7x + 2 = 30            │
│ ☑ Törtek                             │   2x − 5 = ⁷⁄₂           │
│ Kérdések száma   [====●====] 10      │  [↻ Új minta]            │
│ ▸ További beállítások                │                          │
└──────────────────────────────────────┴──────────────────────────┘
```

- Szegmentált kapcsolók (nem legördülők); a nehézségi szinteknél a README példái látszanak címkeként.
- **Élő minta-panel:** 3 generált feladat a beállításokkal, „Új minta” gombbal — a szerző azonnal
  látja, mit kap a kadét.
- Mobilon egyetlen lap, a minta a beállítások alatt.
- **Elöl:** `intro`, `quizType`, `arithmeticType`/`equationType`, `useFractions`, `maxQuestions`.
- **„További beállítások”:** nincs tartalmi mező; csak a Haladó fülön az `UI.*` szövegek.

---

## 8. Akadálymentesség

- Időmérés mindig szüneteltethető; a beállításokban „időmérés elrejtése” (az óra fut, de nem látszik
  — szorongás csökkentése).
- A kifejezés képernyőolvasónak szövegesen (`humanizedQuestion` / `humanizedEquation`, i18n-ből: „Mennyi
  négy x mínusz három egyenlő tizenhárom esetén x?”); a törtek „öt per kettő” felolvasással.
- Válasz-gombok `role="radiogroup"`-ban, az eredmény `aria-live`; a visszaszámlálás `aria-live` „3, 2, 1, Rajt”.
- Reduced motion: visszaszámlálás számai csak cserélődnek; a hibás válasz utáni várakozás 900 → 1500 ms.

---

## 9. Megvalósítás

- Komponensek: `ArithmeticQuizPlayer`, `CountdownOverlay`, `QuizTimer` (szüneteltethető, `visibilitychange`),
  `MathExpression` / `Fraction`, `ArithmeticQuizEditor` + `SamplePreview`.
- Pure modulok: `arithmeticGenerator.ts`, `equationGenerator.ts` (a hivatalos algebra.js helyett kis saját
  lineáris-egyenlet generátor racionális számokkal — nincs szükség teljes CAS-ra), `seededRandom.ts`.
- Opcionális: KaTeX (ha a RichText-hez úgyis bekerül, ld. 10-es fájl nyitott kérdése).
- **Méret: M** (generátorok + időzítő + 3 képernyő; a szerkesztő S).
- **Prioritás: P3** — mérnökhallgatóknak az alapművelet-drill alacsony értékű; a lineáris egyenlet mód
  bemelegítőnek jó, de nem alapfunkció.

---

## 10. Nyitott kérdések / edge case-ek

- Alternatívák száma és a rossz válaszok generálási szabálya: implementáció előtt a hivatalos
  `h5p-arithmetic-quiz` forrással egyeztetni (a natív és az iframe-es lejátszás érezhetően ugyanaz legyen).
- Ranglista (`durationMs` alapján) — backend-oldali gamifikációs döntés, nem H5P-része.
- Ugyanaz a `content.json` minden futásnál más feladatsort ad → az xAPI `answers`-ben a generált
  kérdéseket is el kell küldeni, különben az eredmény nem értelmezhető.
- `maxQuestions = 100` mobilon: a pont/idő fejléc marad, nincs pontsor.
