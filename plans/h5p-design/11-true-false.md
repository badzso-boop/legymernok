# 11 — True/False (`H5P.TrueFalse 1.8`)

> Forrás: `docs/reference/h5p/content-types/h5p-true-false/semantics.json` · Közös szabályok: `00-alapok.md`
> Lejátszó: `players/TrueFalsePlayer.tsx` · Szerkesztő: `editors/TrueFalseEditor.tsx`

---

## 1. Összefoglaló

Egyetlen állítás (opcionális médiával), a kadét eldönti: **Igaz** vagy **Hamis**. A legegyszerűbb
pontozott típus, 1 pont. Önállóan ritka, főleg Question Set / Interactive Video / Course Presentation
gyermekeként fut (gyors „bemelegítő” vagy videó-közbeni ellenőrzés).

**Pedagógiai cél:** tévhitek gyors cáfolása, egy állítás kiértékelése; a `feedbackOnWrong` itt adja a
tanulási értéket.

**LégyMérnök példa (Asztrodinamika rendszer):**
> *„A Nemzetközi Űrállomáson a súlytalanság oka, hogy ott nincs gravitáció.”* → **Hamis**.
> `feedbackOnWrong`: „400 km-en a gravitáció még ~90%-os — az ISS folyamatosan szabadesésben van a Föld
> körül.” · `feedbackOnCorrect`: „Pontosan: szabadesés, nem gravitáció-hiány.”

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `question` | html | az állítás |
| `media.type` | library (`Image`/`Video`/`Audio`) | opcionális; `disableImageZooming` |
| `correct` | `"true"` \| `"false"` (string!) | radioGroup widget, default `"true"` |
| `behaviour.enableRetry` / `enableSolutionsButton` / `enableCheckButton` | bool | akció-sáv |
| `behaviour.confirmCheckDialog` / `confirmRetryDialog` | bool | |
| `behaviour.autoCheck` | bool (false) | tap = azonnali ellenőrzés |
| `behaviour.feedbackOnCorrect` / `feedbackOnWrong` | text, max 2048 | egyedi visszajelzés |
| `l10n.trueText` / `falseText` | text | gombfelirat — **ez az egy l10n mező, amit a szerkesztő elöl mutat**, mert tartalmi (pl. „Igen/Nem”, „Nyitott/Zárt”) |
| `l10n.*` többi, `confirmCheck.*`, `confirmRetry.*` | text | i18n-ből |

---

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  ASZTRODINAMIKA       ▓▓░░ 2/4 │
├──────────────────────────────────┤
│ ┌──────────────────────────────┐ │
│ │     [ fotó: ISS a Föld       │ │  MediaFrame (opcionális)
│ │       felett ]               │ │
│ └──────────────────────────────┘ │
│                                  │
│  „A Nemzetközi Űrállomáson a     │  h6, középre zárt
│   súlytalanság oka, hogy ott     │  idézet-stílusú kártya
│   nincs gravitáció.”             │  (bg-elevated / glass)
│                                  │
│ ┌──────────────┐┌──────────────┐ │
│ │      ✓       ││      ✕       │ │  két nagy csempe egymás
│ │    IGAZ      ││    HAMIS     │ │  mellett, min. 96 px magas,
│ └──────────────┘└──────────────┘ │  a hüvelykujj-zóna fölött
├──────────────────────────────────┤
│ [        ELLENŐRZÉS        ]     │
└──────────────────────────────────┘
```

Ellenőrzés után (hibás válasz):

```
│ ┌──────────────┐┌──────────────┐ │
│ │ ✕  IGAZ      ││    HAMIS     │ │  választott: error + rázás
│ └──────────────┘└──────────────┘ │  (Megoldásnál a HAMIS: success
│ ╭─ FeedbackBanner ─────────────╮ │   szaggatott keret, „ez lett
│ │ ✕ 0 / 1  ·  400 km-en a      │ │   volna a helyes”)
│ │ gravitáció még ~90%-os …     │ │
│ ╰──────────────────────────────╯ │
│ [ ÚJRA ]            [ MEGOLDÁS ] │
```

**Interakciók**
- Tap a csempén = kiválasztás; újabb tap a másikon = csere. `autoCheck`: a tap azonnal ellenőriz és zárol.
- **Swipe-gesztus (opcionális, beállításban kapcsolható, alapból ki):** a kijelentés-kártya jobbra
  húzása = Igaz, balra = Hamis (Tinder-szerű), 30% küszöb felett választ; alatta visszarugózik
  (`spring.snap`). A gombok mindig maradnak — a swipe csak gyorsító.
- Ha a kép a kérdés lényege (pl. „Ez a kapcsolás párhuzamos?”), a `MediaFrame` nagyobb (max 50vh).

---

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────┐
│ ←  ASZTRODINAMIKA                                 ▓▓▓░ 2 / 4  │
├───────────────────────────────────────────────────────────────┤
│   ┌──────────────────────┐   „A Nemzetközi Űrállomáson a      │  médiával: 2 oszlop
│   │  [ ISS fotó ]        │    súlytalanság oka, hogy ott      │  (kép bal, állítás +
│   │                      │    nincs gravitáció.”    (h5)      │   gombok jobb)
│   └──────────────────────┘   ┌───────────┐ ┌───────────┐     │
│                              │ ✓  IGAZ   │ │ ✕  HAMIS  │     │
│                              └───────────┘ └───────────┘     │
│                                              [ Ellenőrzés ]   │
└───────────────────────────────────────────────────────────────┘
```

- Média nélkül: 1 oszlop, max 760 px, a két gomb középen 240 px széles.
- Billentyűk: `I` / `T` / `←` = Igaz, `H` / `F` / `→` = Hamis, `Enter` = Ellenőrzés.

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Kiválasztás | a választott csempe ikonja (✓/✕) scale 1 → 1.15 → 1 (`fast`); a másik csempe opacity 0.6 |
| Swipe | kártya `rotate` = x/20 fok, a háttér a húzás irányába success/error tint (max 15%); elengedésre visszarugózik vagy kirepül (`spring.soft`), majd visszaúszik középre kiválasztott állapottal |
| Helyes | alapok 4.2 + az állítás-kártyán rövid „pecsét” ✓ (scale 1.4 → 1, rotate −8°, `spring.snap`) |
| Hibás | alapok 4.2 (rázás a választott csempén); a kártyára „HAMIS”/„IGAZ” pecsét error színnel |
| Megoldás | a helyes csempe szaggatott success keretet kap, 1× pulzál |

---

## 6. Pontozás

- `maxScore = 1`; `score = (válasz === correct) ? 1 : 0`. Nincs részpont, nincs büntetés.
- `success = score === 1`. A `correct` mező string (`"true"`/`"false"`) — összehasonlítás előtt
  `=== "true"` konverzió.
- Válasz nélkül Megoldás: a H5P engedi (nincs `showSolutionsRequiresInput`) — követjük.
- xAPI `answers`: `"true"` / `"false"` (H5P `true-false` interactionType).

---

## 7. Szerkesztő

```
Mobil / desktop bal panel (egy kártyán elfér)
┌──────────────────────────────────────┐
│ Állítás                               │
│ [ A Nemzetközi Űrállomáson a …      ] │  RichText (alapból egyszerű szöveg)
│ [+ Kép / videó / hang]                │
│ Az állítás…   ( ✓ IGAZ )  ( ✕ HAMIS ) │  nagy szegmentált kapcsoló
│ Visszajelzés, ha eltalálja            │
│ [ Pontosan: szabadesés, …           ] │
│ Visszajelzés, ha téved                │
│ [ 400 km-en a gravitáció …          ] │
│ ▸ Gombfeliratok (Igaz / Hamis)        │  l10n.trueText/falseText
│ ▸ További beállítások                 │
└──────────────────────────────────────┘
```

- **Tömeges létrehozás (okos funkció):** „Állítás-lista” mód — soronként egy állítás, a sor végén
  `(I)`/`(H)` jelölés → egy kattintással **Question Set-be** csomagolt True/False sorozat lesz belőle
  (13-ban leírt sablon). Ez a leggyakoribb valós használat.
- A két visszajelzés-mező **elöl** van (a H5P-ban a `behaviour` alá van dugva, pedig ez a típus
  tartalmi lényege).
- **„További beállítások”:** `enableRetry`, `enableSolutionsButton`, `autoCheck`, `confirmCheckDialog`,
  `confirmRetryDialog`, `media.disableImageZooming`.
- Haladó fül: minden `l10n.*`, `confirmCheck.*`, `confirmRetry.*`.

---

## 8. Akadálymentesség

- A két csempe `role="radiogroup"` „Az állítás igaz vagy hamis?” címkével; nyilakkal váltás.
- A swipe-gesztus csak kiegészítő; képernyőolvasó mellett (vagy reduced motion esetén) kikapcsolva.
- Az ikon (✓/✕) mellett mindig szöveg — a színvak felhasználónak is egyértelmű, melyik gomb melyik.
- Visszajelzés `aria-live="polite"` sávban, a pecsét-animáció `aria-hidden`.

---

## 9. Megvalósítás

- Komponensek: `TrueFalsePlayer`, `BinaryChoice` (két `ChoiceTile` variáns, swipe-pal — újrahasználható
  pl. Branching Scenario igen/nem döntéseihez), `TrueFalseEditor`, „Állítás-lista → Question Set”
  konverter (`editors/quickBuilders.ts`).
- Swipe: framer-motion `drag="x"` + `dragConstraints`, nincs új függőség.
- **Méret: S.**
- **Prioritás: P1** — triviális, de a Question Set-ek gyakori eleme, és a közös `ref` API-t (check /
  showSolutions / reset / getResult) egyszerű esetben validálja.

---

## 10. Nyitott kérdések / edge case-ek

- Swipe alapból ki vagy be mobilon? Javaslat: ki; a beállításokban kapcsolható, mert véletlen görgetés
  közben választhat.
- Ha a `l10n.trueText`/`falseText` angol alapérték maradt (importált tartalom), a mi i18n-ünk írja felül;
  ha módosított (nem default), azt mutatjuk (alapok 8.).
- Video médiánál az állítás csak a videó után legyen-e aktív? H5P-ban nem — nem tesszük kötelezővé.
