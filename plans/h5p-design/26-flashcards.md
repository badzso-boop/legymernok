# Flashcards (`H5P.Flashcards` 1.7) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md`. Forrás: `docs/reference/h5p/content-types/h5p-flashcards/semantics.json`.
> Közös alap: `25-dialog-cards.md` (`CardDeck`, `FlipCard`, `CardDeckEditor`), `20-fill-in-the-blanks.md`
> (`textMatch.ts`, mobil-billentyűzet kezelés).

## 1. Összefoglaló

Kártyasor: kép és/vagy kérdés, a kadét **begépeli** a választ, a kártya ellenőrzés után megfordul és a
helyes választ mutatja. A végén eredménytábla. A Dialog Cards gépelős, automatikusan pontozott párja —
felidézést mér, képfelismeréshez kiváló.

**LégyMérnök példa** — „Logikai kapuk felismerése”:
| Kép | Kérdés | Válasz (`/` = alternatíva) |
|---|---|---|
| 🖼 ÉS-kapu szimbólum | Melyik kapu? | `ÉS/AND` |
| 🖼 NEM-VAGY szimbólum | Melyik kapu? | `NOR/NEM-VAGY/NEMVAGY` |
| 🖼 XOR szimbólum | Melyik kapu? | `XOR/KIZÁRÓ VAGY` |

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `description` | text (plain) | feladatleírás |
| `cards[]` (min 1) | group | `text` (plain, opc.), `answer` (plain, opc.; `/` alternatívák, `\/` escape), `image` + `imageAltText` (opc.), `tip.tip` (html, opc.) |
| `caseSensitive` | bool, default **false** | |
| `showSolutionsRequiresInput` | bool, default true | a „Helyes válasz” csak beírás után |
| `randomCards` | bool | |
| l10n (`progressText`, `next`, `previous`, `checkAnswerText`, `defaultAnswerText`, `correctAnswerText`, `incorrectAnswerText`, `showSolutionText`, `results`, `ofCorrect`, `showResults`, `answerShortText`, `retry`, `cardsHeader`, `scoreHeader`) + a11y announcements | text | i18n felülírja |

Megjegyzés: a mezők **gyökérszinten** vannak (nincs `behaviour` csoport) — a szerkesztő ettől
függetlenül a mi „További beállítások” szekciónkba gyűjti őket.

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐
│ ←  Logikai kapuk          3 / 8  │
├──────────────────────────────────┤
│  ┌────────────────────────────┐  │
│  │      [ kapuszimbólum ]     │  │  kép max 40vh (billentyűzet mellett
│  │                            │  │  automatikusan 25vh-ra zsugorodik)
│  │      Melyik kapu?      💡  │  │
│  └────────────────────────────┘  │
│  ┌────────────────────────────┐  │
│  │ Válaszod…                  │  │  input, a kártya ALATT (nem rajta)
│  └────────────────────────────┘  │
│        ● ● ◐ ○ ○ ○ ○ ○           │  ●=helyes ✕=hibás ◐=aktuális
├──────────────────────────────────┤
│ [ ◀ ]     [ Ellenőrzés ]   [ ▶ ] │
└──────────────────────────────────┘
 ellenőrzés után:
│  ┌────────────────────────────┐  │
│  │  ✓ Helyes!   (vagy ✕)      │  │  kártya hátoldal: helyes válasz
│  │  NOR                       │  │
│  │  Te: „NEMVAGY” ✓           │  │
│  └────────────────────────────┘  │
```

- **Billentyűzet:** `enterKeyHint="go"`; Enter = Ellenőrzés, ellenőrzés után Enter = következő kártya
  (fókusz marad az inputon → a billentyűzet nem csukódik be kártyák között — gyors gépelős ritmus).
  `autoCapitalize="off"`, `autoCorrect="off"`, `spellCheck=false`. A `visualViewport` hook (20) a kártyát
  és a gombsort a billentyűzet fölé igazítja, a kép zsugorodik.
- Swipe ←/→ a kártyán = lapozás (ellenőrzés nélkül is lehet lapozni, H5P-vel egyezően); nyitott
  billentyűzetnél a swipe tiltva (véletlen lapozás ellen), csak a ◀ ▶.
- Az utolsó kártya után: `Eredmények` gomb → eredménytábla (ld. 4).

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────┐
│ ←  Logikai kapuk                                        3 / 8  │
├───────────────────────────────────────────────────────────────┤
│  ‹   ┌──────────────────────┐  ┌──────────────────────┐    ›  │
│      │  [ kapuszimbólum ]   │  │ Melyik kapu?      💡  │       │
│      │                      │  │ [ Válaszod…        ]  │       │
│      │                      │  │ [ Ellenőrzés ]        │       │
│      └──────────────────────┘  └──────────────────────┘       │
│                     ● ● ◐ ○ ○ ○ ○ ○                           │
└───────────────────────────────────────────────────────────────┘
 Eredménytábla (utolsó után, mindkét méretben):
┌──────────────────────────────────────────────┐
│  6 / 8 helyes                (ProgressRing)  │
│  Kártya              Válaszod   Helyes   Pont │
│  🖼 Melyik kapu? (1)  AND        ÉS/AND    ✓1 │
│  🖼 Melyik kapu? (2)  NAND       NOR       ✕0 │
│                         [ Újra ]  [ Tovább ] │
└──────────────────────────────────────────────┘
```

- ≥ 900 px: kép bal, kérdés + input jobb (kétoszlopos kártya), max 1100 px. Billentyű: Enter
  ellenőriz/továbblép, Alt+←/→ lapoz (sima nyíl az inputban a kurzort mozgatja).
- Mobilon az eredménytábla kártyás lista (soronként egy kártya: kép-bélyeg, válaszod, helyes, ✓/✕).

## 5. Állapotok, animációk, visszajelzés

| Esemény | Mozgás |
|---|---|
| ellenőrzés | a kártya megfordul (`FlipCard`, 25) a hátoldalra: helyes válasz + saját válasz; helyesnél ✓ pop + csillagpor, hibásnál az input rázás (alapok 4.2), **nem** a kártya |
| lapozás | `CardDeck` csúsztatás (25), a pont-sor aktív pöttye `layout` csúszással követ |
| pont-sor | ellenőrzött kártya pöttye success/error színre + mini ikon |
| eredménytábla | sorok stagger 60 ms beúszás, a számláló `celebrate` alatt pörög fel |

- Megfordított kártya visszafordítható (tap) — a kadét újra megnézheti a kérdést; a válasz nem módosítható.

## 6. Pontozás (hivatalos)

- `maxScore` = kártyák száma **amelyeknek van `answer`-e**; 1 pont / helyes kártya.
- Egyezés: trim; `caseSensitive` szerint; bármely `/`-alternatíva (a `\/` szó szerinti `/`).
  Elgépelés-tolerancia **nincs** (eltér a 20-tól) — a `textMatch.ts` hívása `tolerance:0`-val.
- Ellenőrzés kártyánként egyszer; `retry` az eredménytáblán az egész paklit újraindítja.
- `showSolutionsRequiresInput`: üres inputtal az Ellenőrzés nem mutat megoldást („Előbb írj be valamit”).
- `answers`: kártyánként a beírt string (xAPI `fill-in` kártyánként, összesítve a parent statementben).

## 7. Szerkesztő

A `CardDeckEditor` (25) flashcard-mezőkkel:

```
 Mobil                                  Desktop
┌──────────────────────────────┐       ┌────────────────────────┬────────────────────────┐
│ Leírás [Melyik kapu látható?]│       │ Kártyák (8) [+][📋][🖼⇪]│  ┌ kártya-előnézet ──┐ │
│ ┌ Kártya 3/8 ─── ▲▼🗑 ─────┐ │       │ 1 🖼 ÉS-kapu        ⠿   │  │ [kép]  Melyik     │ │
│ │ [🖼 kép csere]  Alt: [__]│ │       │ 2 🖼 NOR            ⠿   │  │        kapu?      │ │
│ │ Kérdés [Melyik kapu?   ] │ │       │ 3 🖼 XOR            ⠿   │  └──────────────────┘ │
│ │ Elfogadott válaszok:     │ │       │                        │  Elfogadott:            │
│ │ (NOR ×)(NEM-VAGY ×)[+__] │ │       │                        │  (XOR ×)(KIZÁRÓ VAGY ×) │
│ │ [💡 Tipp]                │ │       │                        │  [💡 Tipp]              │
│ └──────────────────────────┘ │       └────────────────────────┴────────────────────────┘
└──────────────────────────────┘
```

- **Elfogadott válaszok chip-listaként** (Enter = új) — a szerkesztő szerializálja `/`-re és escape-eli a
  `/`-t; a szerző nem lát `\/`-t.
- **Tömeges kép-feltöltés** (`🖼⇪`): több kép egyszerre → kártyánként egy; a válasz előtöltve a fájlnévből
  („nor-kapu.png” → „nor kapu”), az alt-szöveg = válasz (szerkeszthető).
- Tömeges szöveges beillesztés (`kérdés ; válasz1/válasz2`), mint a 25-ben.
- Validáció: kártyánként legalább kép vagy kérdés; válasz nélküli kártya figyelmeztetés („nem pontozódik”).
- **Fő mezők:** `description`, kártyák. **„További beállítások”:** `caseSensitive`, `randomCards`,
  `showSolutionsRequiresInput`; kártyánként a `tip` a kártya „⋯” menüjében. l10n/a11y a „Haladó” fülön.

## 8. Akadálymentesség

- Input `aria-label` = kérdés szövege (vagy kép alt + „Válaszod”); ellenőrzés után `aria-live`
  felolvassa a `correctAnswerAnnouncement` / `cardAnnouncement` szöveget; lapozáskor `pageAnnouncement`.
- Kép alt-szöveg kötelező (validáció), mert itt a kép maga a kérdés.
- Az eredménytábla valódi `<table>` fejlécekkel (`cardsHeader`, `scoreHeader`).

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `players/FlashcardsPlayer.tsx` | `CardDeck` + `FlipCard` (25) + `AnswerInput` + `ResultsTable` |
| `shared/textMatch.ts` | (20) `/`-alternatívák, `\/` escape, case |
| `editors/CardDeckEditor.tsx` | (25) + `AcceptedAnswersInput` + tömeges kép-feltöltés |

- **Méret: M** (a 25 közös alapjaira épül; új: input-ritmus mobilon, eredménytábla, tömeges kép).
- Függőség: nincs új.
- **Prioritás: P2** — a 25 után közvetlenül (közös alap).

## 10. Nyitott kérdések / edge case-ek

- Szám-válaszok (`4,7` vs `4.7`): a hivatalos nem normalizál → a szerző adja meg mindkettőt; a
  szerkesztő javasolja automatikusan („Hozzáadjam a `4.7` alakot is?”).
- Ékezet nélküli bevitel (`NEMVAGY` vs `NEM-VAGY`): csak explicit alternatívával — a szerkesztő
  „gyakori változatok” javaslata (kötőjel nélkül, ékezet nélkül) egy kattintással felveszi.
- Kártya csak képpel és válasz nélkül: lapozható, de nem pontozódik — a pont-sorban szürke pötty.
- `randomCards` + visszatérés (perzisztált állapot): a keverés seedje az attempt-állapotban mentődik.
