# Dialog Cards (`H5P.Dialogcards` 1.9) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md` (különösen 5: `CardDeck`). Forrás: `docs/reference/h5p/content-types/h5p-dialogcards/semantics.json`.
> Testvér: `26-flashcards.md` (gépelős, pontozott változat) — a kártya-vizuál és a `CardDeck` közös.

## 1. Összefoglaló

Kétoldalú kártyák: elöl fogalom/kérdés, a megfordítás után a válasz. **Önellenőrző** tanulókártya —
nincs gépelés, nincs automatikus pontozás. Két mód: `normal` (lapozgatás) és `repetition`
(ismétléses, Leitner-szerű: a kadét maga jelzi „tudtam / nem tudtam”, a nem tudott kártyák a
következő körben visszajönnek).

**LégyMérnök példa** — „Anyagtan alapfogalmak” (repetition mód):
| Elöl | Hátul |
|---|---|
| Rugalmassági modulus (E) | A feszültség és a nyúlás aránya a rugalmas tartományban; acélnál ≈ 210 GPa |
| Folyáshatár | Az a feszültség, amely felett maradó alakváltozás lép fel |
| 🖼 Szakítódiagram képe | A jelölt pont: szakítószilárdság (Rm) |

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `title` | html, opc. | |
| `mode` | `normal` \| `repetition` | default `normal` |
| `description` | html, opc. | feladatleírás |
| `dialogs[]` (min 1) | group | `text` (html, elöl), `answer` (html, hátul), `image` + `imageAltText`, `audio` (opc.), `tips.front` / `tips.back` |
| `behaviour.enableRetry` | bool | |
| `behaviour.disableBackwardsNavigation` | bool (showWhen: normal) | |
| `behaviour.scaleTextNotCard` | bool | szöveg skálázása fix kártyaméretbe vs. kártya nő |
| `behaviour.randomCards` | bool | |
| `behaviour.maxProficiency` | 3–7, default 5 (showWhen: repetition) | ennyi „tudtam” után számít egy kártya elsajátítottnak |
| `behaviour.quickProgression` | bool (repetition) | „tudtam” jelezhető megfordítás nélkül is |
| l10n (`answer`, `next`, `prev`, `correctAnswer`, `incorrectAnswer`, `round`, `cardsLeft`, `summary*`, …), `confirmStartingOver` | text | i18n felülírja |

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  Anyagtan alapfogalmak  2/12   │  progress: „Kártya 2 / 12”
├──────────────────────────────────┤  (repetition: „2. kör · 5 kártya van hátra”)
│  ┌────────────────────────────┐  │
│  │ ┌ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ┐  │  │  ← mögötte a következő kártya
│  │        [ kép 16:9 ]        │  │    teteje kilóg (stack-hatás)
│  │                            │  │
│  │   Rugalmassági modulus     │  │  h5, középre
│  │          (E)          💡 🔊 │  │  TipButton / audio
│  │                            │  │
│  │      ⟲ Koppints a          │  │
│  │      megfordításhoz        │  │
│  └────────────────────────────┘  │
│        ● ● ○ ○ ○ ○ … (12)        │
├──────────────────────────────────┤
│ normal:     [ ◀ ]  [ Fordítás ]  [ ▶ ] │
│ repetition: [ ✕ Nem tudtam ] [ ✓ Tudtam ] │  csak fordítás után aktív
└──────────────────────────────────┘
```

- **Tap a kártyára = fordítás** (oda-vissza). Swipe ←/→ = következő/előző (`normal`; a
  `disableBackwardsNavigation` a →-swipe-ot tiltja, rugós visszapattanással).
- `repetition` módban **a swipe jelentést kap** (fordítás után): jobbra = Tudtam, balra = Nem tudtam
  (Tinder-minta), a kártya a húzás irányába dől, a háttér success/error árnyalatba vált 30% húzás felett.
  A gombok mindig ott vannak alternatívaként; a swipe-jelentést első alkalommal egy coach-mark mutatja.
- `quickProgression`: a „Tudtam” gomb fordítás előtt is aktív.
- Kártya-magasság: `scaleTextNotCard=true` → fix (min(60vh, 420 px)), a szöveg `clamp()`-pel
  zsugorodik; `false` → a kártya a tartalomhoz nő (a két oldal közül a magasabbhoz — fordításkor ne ugráljon).

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────┐
│ ←  Anyagtan alapfogalmak                       Kártya 2 / 12  │
├──────────────────────────────────────────────────────────────┤
│                 ┌──────────────────────────────┐             │
│   ‹             │  [ kép ]                     │           › │
│  (előző)        │  Rugalmassági modulus (E)    │      (köv.) │
│                 │              💡 🔊            │             │
│                 └──────────────────────────────┘             │
│                       ● ● ○ ○ ○ ○ ○ ○ ○ ○ ○ ○                │
├──────────────────────────────────────────────────────────────┤
│                  [ ✕ Nem tudtam ]  [ ✓ Tudtam ]               │
└──────────────────────────────────────────────────────────────┘
```

- Kártya max 560×360 px, középen; oldalsó nyíl-gombok. Billentyű: Space/Enter = fordítás, ←/→ = lapozás,
  repetition-ben `1` = Nem tudtam, `2` = Tudtam (a gombokon jelölve).

## 5. Állapotok, animációk, visszajelzés

| Esemény | Mozgás |
|---|---|
| fordítás | 3D `rotateY 0→180` két fázisban (`slow` × 2, `ease.inOut`), `perspective: 1200px`, `backface-visibility: hidden`; reduced-motion: crossfade 120 ms |
| lapozás | a kártya kicsúszik (x ±110%, rotate ±6°, `spring.soft`), a mögötte lévő előrejön (scale 0.95→1, y 8→0) |
| Tudtam | kártya jobbra repül + success csillámnyom; haptika `vibrate(15)`; a pont-sorban a kártya pöttye success |
| Nem tudtam | kártya balra, a pakli **aljára** csúszik (látható „visszadugás” animáció, `base`) |
| kör vége (repetition) | köztes képernyő: „2. kör kész — 7/12 elsajátítva”, `ProgressRing` (alapok 4.2), `Következő kör` gomb |
| mind elsajátítva | `ScoreBurst` a `summaryAllDone` szöveggel |

- Elsajátítási szint kártyánként: kis 5-pöttyös csík a kártya sarkában (`maxProficiency` darab), töltődik.

## 6. Pontozás

- A hivatalos típus **nem ad tényleges pontszámot** (önértékelés); `normal` módban csak lapozás,
  `repetition` módban kör-összesítő (`summaryCardsRight/Wrong/NotShown`, `summaryCompletedRounds`).
- Nálunk (alapok 6): `normal` → `completed` = minden kártya legalább egyszer megfordítva;
  `score = maxScore = 1` (teljesítés-típus). `repetition` → `completed` = minden kártya elérte a
  `maxProficiency`-t; `score/maxScore` = elsajátított kártyák / összes (információ, nem vizsga), plusz
  `answers` = kártyánkénti tudtam/nem tudtam sorozat (statisztikához).
- Ellenőrizendő a hivatalos forrásban: küld-e xAPI `score`-t repetition módban — ha igen, igazodunk hozzá.
- A haladás (kör, szintek) **mentődik** (piszkozat-attempt), visszatéréskor folytatható.

## 7. Szerkesztő

**Okos szerkesztő = kártyaszerkesztő élő fordítással** (a `SemanticsForm` VerticalTabs-a helyett):

```
 Mobil                                   Desktop
┌──────────────────────────────┐        ┌────────────────────────┬─────────────────────┐
│ Mód: (•) Lapozás ( ) Ismétlés│        │ Kártyák (12)  [+][📋]   │  ┌───────────────┐  │
│ ┌ Kártya 2/12 ── ▲▼🗑 ─────┐ │        │ 1 Rugalmassági mod. ⠿  │  │ ELÖL          │  │
│ │ ┌──────────────────────┐ │ │        │ 2 Folyáshatár       ⠿  │  │ [kép]         │  │
│ │ │ ELÖL  [Folyáshatár ]  │ │ │        │ 3 🖼 Szakítódiagram  ⠿  │  │ Folyáshatár   │  │
│ │ │ [🖼 Kép] [🔊] [💡]     │ │ │        │ ...                    │  └───────────────┘  │
│ │ └──────────────────────┘ │ │        │                        │  [⟲ Fordít]         │
│ │ [⟲ Hátoldal szerkesztése]│ │        │                        │  HÁTUL: [Az a fesz…]│
│ └──────────────────────────┘ │        │                        │  💡 tipp hátra: [ ] │
│  ◀ swipe a kártyák között ▶   │        └────────────────────────┴─────────────────────┘
└──────────────────────────────┘
```

- A kártya **maga a szerkesztő**: elöl/hátul WYSIWYG (TipTap, kis eszköztár), a `⟲` megfordítja —
  a szerző azt látja, amit a kadét. Mobilon swipe a kártyák között, mint lejátszáskor.
- **Tömeges beillesztés**: kétoszlopos szöveg (tab vagy `;` elválasztó, pl. táblázatból másolva) →
  kártyák. Gyors-sablon: „Fogalom–definíció (10 kártya)”.
- Kép feltöltésekor az `imageAltText` kötelező mező (H5P-ban opcionális, nálunk validáció-figyelmeztetés).
- **Fő mezők:** `title`, `mode`, `description`, kártyák. **„További beállítások”:** teljes `behaviour`
  (`enableRetry`, `disableBackwardsNavigation`, `scaleTextNotCard`, `randomCards`, `maxProficiency`,
  `quickProgression` — a mód szerint showWhen), kártyánként `audio` és `tips` (kártya „⋯” menüjében).
  l10n és `confirmStartingOver` csak a „Haladó” fülön.

## 8. Akadálymentesség

- Kártya: `button` `aria-pressed` (megfordítva), `aria-label` a `cardFrontLabel`/`cardBackLabel`
  szerint + tartalom; fordításkor `aria-live` felolvassa az új oldalt.
- A swipe-jelentésnek mindig van gombos és billentyűs megfelelője (1/2).
- Az elsajátítás-pöttyök szövegesen is: „Elsajátítás: 3 / 5”.

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `shared/CardDeck.tsx` | (alapok 5) + `FlipCard` (3D fordítás) + `useSwipeDecision` (repetition swipe) — a 26 is használja |
| `shared/leitner.ts` | körök, szintek, `maxProficiency`, perzisztálható állapot |
| `players/DialogCardsPlayer.tsx` | módváltás, kör-összesítő képernyő |
| `editors/CardDeckEditor.tsx` | élő fordítós kártyaszerkesztő (a 26 is, más mezőkkel) |

- **Méret: M** (a `CardDeck`/`FlipCard` közös alap itt készül el; a Leitner-logika kicsi).
- Függőség: framer-motion drag (meglévő), nincs új.
- **Prioritás: P2** — a pontozott típusok után, de olcsó és gyakori „önálló tanulás” eszköz; a
  `CardDeck` itt elkészülő alapja miatt a 26 előtt érdemes.

## 10. Nyitott kérdések / edge case-ek

- Csak kép, szöveg nélkül (elöl): a kártya kép-központú elrendezésre vált (kép kitölti).
- Hosszú hátoldal (> 400 karakter) `scaleTextNotCard=true` mellett: a betű min 14 px-ig zsugorodik, utána
  a kártyán belül görget (görgetés és swipe ütközés: a swipe csak vízszintes > 30° szögnél indul).
- Hang: automatikus lejátszás nincs (mobil-böngésző tiltja is); 🔊 gomb.
- Repetition-állapot több eszköz között: szerveren mentett attempt-piszkozat — a backend-végpont
  (`POST /api/h5p/{missionId}/attempts`) kapjon `state` mezőt (a H5P `getCurrentState` megfelelője).
