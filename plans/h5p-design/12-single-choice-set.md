# 12 — Single Choice Set (`H5P.SingleChoiceSet 1.11`)

> Forrás: `docs/reference/h5p/content-types/h5p-single-choice-set/semantics.json`,
> `docs/reference/h5p/h5p-org/documentation_content-author-guide_tutorials-for-authors_single-choice-set.md`
> Közös szabályok: `00-alapok.md` · Lejátszó: `players/SingleChoiceSetPlayer.tsx` · Szerkesztő: `editors/SingleChoiceSetEditor.tsx`

---

## 1. Összefoglaló

Gyors tempójú kérdéssor: kérdésenként 2–4 válasz, **pontosan egy helyes** (a szerkesztőben mindig az
első). Nincs „Ellenőrzés” gomb: a tap azonnal kiértékel, majd (alapból) automatikusan továbblép.
Végén eredménytábla. Hangulatában „villámkvíz” — a LégyMérnök gamifikációjához ez illik a legjobban.

**Pedagógiai cél:** ismétlés, felidézés, gyors önellenőrzés; azonnali visszajelzés kérdésenként.

**LégyMérnök példa (Anyagismeret rendszer, „Hővédő pajzs” küldetés — 6 kérdés):**
> *Melyik anyag a legjobb hőszigetelő az űrsikló hővédő csempéiben?* → **Szilícium-dioxid kerámia** ·
> Alumínium · Réz. — *Mit jelent az ablatív hővédelem?* → **Az anyag elpárolog és elviszi a hőt** · …

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `choices[]` | list, min 1 | kérdések |
| `choices[].question` | html | |
| `choices[].answers[]` | list of html, **min 2, max 4** | **az első a helyes**; lejátszáskor keverve |
| `overallFeedback[]` | range-lista | eredmény-diára |
| `behaviour.autoContinue` | bool (true) | automatikus továbblépés |
| `behaviour.timeoutCorrect` / `timeoutWrong` | ms (2000 / 3000) | showWhen: csak `autoContinue` mellett |
| `behaviour.soundEffectsEnabled` | bool (true) | ld. 10. pont |
| `behaviour.enableRetry` / `enableSolutionsButton` | bool | eredmény-dia gombjai |
| `behaviour.passPercentage` | 0–100 (100) | `success` küszöb |
| `l10n.*` | szöveg | i18n-ből (`slideOfTotal`, `resultHeader`, `totalScore`, …) |

---

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  HŐVÉDŐ PAJZS      ●●●○○○ 3/6  │  StepNavigator (pontsor, nem kattintható)
├──────────────────────────────────┤
│                                  │
│  Melyik anyag a legjobb hő-      │  h6
│  szigetelő az űrsikló hővédő     │
│  csempéiben?                     │
│                                  │
│ ┌──────────────────────────────┐ │
│ │  A  Alumínium                │ │  ChoiceTile (radio), betűjel
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │  B  Szilícium-dioxid kerámia │ │
│ └──────────────────────────────┘ │
│ ┌──────────────────────────────┐ │
│ │  C  Réz                      │ │
│ └──────────────────────────────┘ │
│                                  │
│  ▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁   │  autoContinue visszaszámláló-csík
├──────────────────────────────────┤  (csak válasz után látszik)
│  🔊      [ TOVÁBB → ]             │  akció-sáv: némítás + Tovább
└──────────────────────────────────┘  (Tovább csak válasz után)
```

Eredmény-dia:

```
┌──────────────────────────────────┐
│          ◯ 83%                    │  ProgressRing + ScoreBurst
│       5 / 6 helyes   +40 XP       │
│   „Szép munka, mérnök!”           │  overallFeedback
│ ┌──────────────────────────────┐ │
│ │ 1  Leg jobb hőszigetelő…   ✓ │ │  eredménytábla: kérdés + ✓/✕
│ │ 2  Ablatív hővédelem…      ✓ │ │  tap egy sorra → lenyílik:
│ │ 3  Visszatérési szög…      ✕ │ │  „Helyes válasz: …”
│ │    └ Helyes: 6–7°            │ │
│ └──────────────────────────────┘ │
│ [ MEGOLDÁSOK ]       [ ÚJRA ]    │
└──────────────────────────────────┘
```

**Interakciók**
- Tap = végleges válasz (nincs visszavonás — H5P-viselkedés). A többi csempe azonnal `disabled`.
- Hibás válasznál a helyes is kiemelődik (missed → success), hogy tanuljon belőle.
- `autoContinue`: `timeoutCorrect`/`timeoutWrong` után a következő kérdés becsúszik; a visszaszámláló-csík
  mutatja a hátralévő időt. **Tap bárhol a csíkon / Tovább gomb** azonnal lép. **Tap-and-hold a
  feedback-on = szünet** (olvasási idő; a H5P-ból hiányzik, akadálymentességi kiegészítés).
- `autoContinue = false`: nincs csík, Tovább gomb kötelező.
- Swipe balra = Tovább, de **csak már megválaszolt** kérdésnél; visszafelé navigáció nincs (H5P sem engedi).

---

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────┐
│ ←  HŐVÉDŐ PAJZS                            ● ● ● ○ ○ ○   3/6  │
├───────────────────────────────────────────────────────────────┤
│           Melyik anyag a legjobb hőszigetelő …?  (h5)         │  max 760 px
│     ┌──────────────────┐ ┌──────────────────┐ ┌──────────────┐│  ≤ 3 rövid válasz:
│     │ A  Alumínium     │ │ B  SiO₂ kerámia  │ │ C  Réz       ││  egy sorban;
│     └──────────────────┘ └──────────────────┘ └──────────────┘│  4 → 2×2 rács
│     ▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁▁                 [ Tovább → ]  │
└───────────────────────────────────────────────────────────────┘
```

- Billentyűk: `1`–`4` / `A`–`D` választ, `Enter`/`→` Tovább, `Space` szünetelteti az auto-továbblépést,
  `M` némít.
- Eredménytábla desktopon két oszlop: kérdés | a te válaszod | helyes válasz | pont.

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Kérdésváltás | a régi dia balra ki (x 0 → −40, opacity → 0), az új jobbról be (`slow`, `ease.inOut`); a pontsor aktuális pontja accent-re vált és `scale` 1 → 1.3 → 1 |
| Helyes | alapok 4.2; a pontsor adott pontja success színt kap ✓-vel |
| Hibás | alapok 4.2 rázás a választotton, 150 ms késleltetéssel a helyes csempe success-re vált (missed) |
| Visszaszámláló-csík | `scaleX` 1 → 0 lineárisan `timeout*` ms alatt; szünetnél megáll és halványan pulzál |
| Sorozat (streak) | 3+ egymás utáni helyesnél a fejlécben „🔥 3” chip ugrik be (`spring.snap`) — csak vizuális, pontot nem ad |
| Eredmény-dia | `ScoreBurst`; a táblázat sorai stagger 60 ms |

---

## 6. Pontozás

- `maxScore` = kérdések száma; kérdésenként 1 pont, ha az (egyetlen, végleges) választás a helyes.
- Nincs büntetés, nincs részpont. `success = score / maxScore × 100 ≥ passPercentage` (alapból 100!).
- Megoldás mutatása („Megoldások”): külön *megoldáslista* nézet (`solutionViewTitle`) — kérdésenként a
  helyes válasz; H5P-ban ez a pontot nem módosítja, de a feladatot lezárja; Újra visszaállít mindent.
- `answers`: kérdésenként a választott alternatíva **eredeti** indexe (0 = helyes) — kompatibilis a H5P
  `getCurrentState`-tel.

---

## 7. Szerkesztő

**Okos szerkesztő — „kártyasor” nézet** (mindegyik kérdés egy kompakt kártya):

```
Mobil                                   Desktop (bal: lista · jobb: élő előnézet)
┌──────────────────────────────┐        ┌───────────────────────────┬───────────────┐
│ Kérdés 1                ↑ ↓ ⋮│        │ 1 Melyik anyag …     ↑↓⋮  │  [ előnézet:  │
│ [Melyik anyag a legjobb…   ] │        │   ✓ SiO₂ kerámia          │    aktuálisan │
│ ✓ [Szilícium-dioxid kerámia] │ ← zöld │   ✕ Alumínium             │    szerkesztett│
│ ✕ [Alumínium              ]  │   sáv  │   ✕ Réz          [+]      │    kérdés ]   │
│ ✕ [Réz                    ]  │        │ 2 Mit jelent az abla…  ↑↓⋮│               │
│ [+ rossz válasz] (max 4)     │        │ [+ Kérdés]  [⇪ Szövegből] │               │
│ [+ Kérdés]                   │        │ ▸ További beállítások     │               │
└──────────────────────────────┘        └───────────────────────────┴───────────────┘
```

- **A „mindig az első a helyes” szabályt vizuálisan tesszük egyértelművé:** az első sor fix zöld
  „Helyes válasz” címkét kap, a többi „Rossz válasz”; a felcserélés gombja („Ez legyen a helyes”) a sor
  menüjében a tömbben az elejére mozgat. A H5P-ban ez csak egy leírás-szöveg — gyakori hibaforrás.
- **Szövegből import** (`⇪`): beillesztett blokk, kérdésenként üres sorral elválasztva, első sor kérdés,
  második a helyes, többi rossz → kérdéslista. Ugyanez a SingleChoiceSet H5P „textual” módjának megfelelője.
- Validáció: kérdésenként 2–4 válasz (a `+` gomb 4-nél eltűnik), üres válasz nem lehet.
- **Elöl:** `choices`, `behaviour.autoContinue` („Automatikus továbblépés”), `passPercentage`.
- **„További beállítások”:** `timeoutCorrect`, `timeoutWrong` (másodpercben mutatva, csúszkával 1–10 s),
  `soundEffectsEnabled`, `enableRetry`, `enableSolutionsButton`, `overallFeedback`.
- Haladó: `l10n.*`.

---

## 8. Akadálymentesség

- Képernyőolvasó vagy `prefers-reduced-motion` esetén az `autoContinue` alapból felfüggesztve
  (Tovább gomb kötelező) — a 2–3 s túl rövid a visszajelzés felolvasására.
- Kérdésváltáskor a fókusz a kérdés címére ugrik (`tabIndex=-1`, `focus()`), `aria-live` bemondja:
  „3. kérdés a 6-ból”.
- Eredmény: `correctText`/`incorrectText` + „a helyes válasz: …” bemondás.
- Hang csak kiegészítő; némító gomb mindig elérhető, ha `soundEffectsEnabled`.

---

## 9. Megvalósítás

- Komponensek: `SingleChoiceSetPlayer`, `SlideTransition` (közös, Question Set is használja),
  `AutoAdvanceBar`, `ResultTable` (közös — Question Set, Summary is), `SingleChoiceSetEditor`,
  `TextImportDialog` (közös szöveges gyorsbevitel).
- Hang: kis `useSfx` hook (két rövid hangfájl), a felhasználói beállítás (alapok 4.2) és a
  `soundEffectsEnabled` ÉS-kapcsolata.
- **Méret: M.**
- **Prioritás: P1** — egyszerű, nagy pedagógiai/gamifikációs haszon, és a `SlideTransition`/`ResultTable`
  közös darabokat itt építjük meg először.

---

## 10. Nyitott kérdések / edge case-ek

- `soundEffectsEnabled = true` (H5P default) vs. a mi „hang alapból ki” szabályunk: javaslat — a mi
  felhasználói beállításunk nyer; a mező csak a némító gomb megjelenítését szabályozza.
- `passPercentage` default 100 → importált tartalomnál a „sikeres” ritka; az XP a pontarányból jön,
  így nem gond, de a „teljesítve” jelzés igen — backend döntse, mi számít teljesítésnek.
- Félbehagyás és folytatás: a megválaszolt kérdések állapotát (`getCurrentState`) mentjük.
- 1 kérdéses készlet: pontsor helyett nincs progress, eredmény-dia marad.
