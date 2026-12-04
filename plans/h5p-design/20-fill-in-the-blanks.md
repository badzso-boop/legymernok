# Fill in the Blanks (`H5P.Blanks` 1.14) — natív lejátszó + szerkesztő

> Alapok: `00-alapok.md` (a hivatkozott pontok onnan). Forrás: `docs/reference/h5p/content-types/h5p-blanks/semantics.json`.
> Rokon: `21-drag-the-words.md` (ugyanaz a szöveg-markup család), meglévő `FILL_IN_BLANK` mission
> (`frontend/src/components/play/FillInBlankView.tsx`).

## 1. Összefoglaló

Szöveg, amelyben a hiányzó szavakat a kadét **begépeli**. Felidézést (recall) mér, nem felismerést —
ezért nehezebb, mint a Drag the Words. Mérnöki fogalmak, mértékegységek, képletelemek, kódrészlet-
kulcsszavak gyakorlására ideális.

**LégyMérnök példa** — „Hajtómű-alapok” csillagrendszer:
> A rakétahajtómű tolóereje: F = ṁ · *vₑ/ve:kiáramlási sebesség*. A fajlagos impulzus mértékegysége
> a *másodperc/s/sec*. Az oxidálószer a Saturn V első fokozatában folyékony *oxigén/LOX*.

### Viszony a meglévő `FILL_IN_BLANK` mission-típushoz — döntés

A meglévő `FILL_IN_BLANK` **nem** gépelős: `[[key]]` sablon, blank-enként opciólista (1 helyes),
közös, kevert chip-pool, tap-to-place, **szerveroldali** pontozás (a helyes válasz nem jut le a
kliensre), `passThreshold`, `FillInBlankAttempt` előzmény. Funkcionálisan ez a **Drag the Words +
distraktorok** megfelelője, nem a `H5P.Blanks`-é.

| Kérdés | Javaslat |
|---|---|
| Összevonás `H5P.Blanks`-szel? | **Nem.** Más interakció (gépelés vs. választás). |
| Migráció | `FILL_IN_BLANK` → `H5P.DragText` konverter (ld. `21` 10. pont): `[[k]]` → `*helyes*`, a rossz opciók → `distractors`. Egyirányú, admin-eszköz, a régi rekord megmarad. |
| Kivezetés | A `FILL_IN_BLANK` **marad**, amíg kell a szerveroldali, titkos-megoldású pontozás (vizsga-jellegű feladat). Új gyakorló feladat már H5P-típusként készüljön. Hosszú távon: a natív `DragTextPlayer` kap egy „szerveroldali pontozás” módot, és akkor a `FILL_IN_BLANK` beolvad. |
| Közös kód | A `FillInBlankView` tap-to-place logikája → `shared/DragChip`/`DropZone` (alapok 5) — mindkét lejátszó ezt használja. |

## 2. Adatmodell

| Mező | Típus | Megjegyzés |
|---|---|---|
| `media.type` | library (Image/Video/Audio) | opcionális, a feladat fölött; `media.disableImageZooming` |
| `text` | html | feladatleírás („Töltsd ki a hiányzó szavakat”) |
| `questions[]` | list (1–31) of html | szövegblokkok (bekezdések); ezekben a markup |
| `overallFeedback[]` | `{from,to,feedback}` | pontsávos összegző szöveg → `ScoreBurst` |
| `behaviour.*` | ld. 7. pont | |
| `confirmCheck`, `confirmRetry` | dialógus-szövegek | csak ha `behaviour.confirm*Dialog` |
| l10n / a11y szövegek | text | felülírjuk i18n-nel (alapok 8) |

**Markup (a `questions[]` html-jén belül):** `*válasz*` — `*a/b/c*` alternatívák — `*válasz:tipp*`.
Pl. `*másodperc/s/sec:Az Isp idő dimenziójú*`. Parser: `parseClozeText(html) → Segment[]`
(`{kind:'text', html}` | `{kind:'blank', answers:string[], tip?:string}`), a html-tageken belüli
`*`-ot nem értelmezi. Ugyanez a parser (paraméterezve) szolgálja ki a 21-et is.

## 3. Lejátszó — mobil (360–430 px)

```
┌──────────────────────────────────┐
│ ←  Hajtómű-alapok        ●●○ 2/3 │  MissionPlayerShell fejléc
├──────────────────────────────────┤
│ Töltsd ki a hiányzó szavakat!     │  h6
│ ┌──────────────────────────────┐ │
│ │ A tolóerő: F = ṁ ·           │ │
│ │ ┌────────────┐               │ │
│ │ │ vₑ         │ 💡  . A fajl. │ │  inline input, szöveggel együtt tördel
│ │ └────────────┘               │ │
│ │ impulzus mértékegysége a     │ │
│ │ ┌────────────┐ .             │ │
│ │ │▌           │               │ │  fókuszban: accent keret + glow
│ │ └────────────┘               │ │
│ └──────────────────────────────┘ │
│  Kitöltve: 1/3                    │  text-secondary, aria-live
├──────────────────────────────────┤
│ [ ◀ ] [ ▶ ]      [ Ellenőrzés ]  │  akció-sáv; ◀▶ = előző/köv. mező
└──────────────────────────────────┘
```

- **Input szélessége:** `ch`-alapú, a leghosszabb alternatíva hossza + 2 (min 6ch, max 100% sor);
  a szöveg körülötte tördel. `separateLines=true` → minden mező külön sorba, teljes szélességgel.
- **Mobil billentyűzet:** `inputMode="text"`, `autoCapitalize="off"`, `autoCorrect="off"`,
  `spellCheck=false`, `autoComplete="off"`, `enterKeyHint="next"` (utolsó mezőnél `"done"`).
  Enter → következő üres mező; utolsónál → billentyűzet zár (`blur`), `Ellenőrzés` fókuszba.
- **Billentyűzet ne takarja ki:** fókuszkor `scrollIntoView({block:'center'})`, a `visualViewport`
  `resize` eseményre az akció-sáv a billentyűzet fölé kerül (`bottom = innerHeight − vv.height − vv.offsetTop`).
  Nyitott billentyűzetnél az akció-sávban a **◀ ▶ mezőléptető** jelenik meg (mint natív form-navigáció),
  az `Ellenőrzés` ikonná szűkül.
- **Tipp** (`💡` = `TipButton`): tap → popover a mező fölött; nem veszi el a fókuszt az inputtól.
- Számok/egységek: ha minden alternatíva numerikus → `inputMode="decimal"` (automatikus).

## 4. Lejátszó — desktop (≥ 900 px)

```
┌───────────────────────────────────────────────────────────────┐
│ ←  Hajtómű-alapok                              Feladat 2/3 ━━○ │
├───────────────────────────────────────────────────────────────┤
│         [ MediaFrame: hajtómű-metszet, max 760 px ]           │
│  Töltsd ki a hiányzó szavakat!                                 │
│  A tolóerő: F = ṁ · [ vₑ      ]💡. A fajlagos impulzus          │
│  mértékegysége a [ s        ]. Az oxidálószer folyékony         │
│  [ LOX      ] ✓.                                                │
│                                                                 │
│  ┌ FeedbackBanner ───────────────────────────────────────────┐ │
│  │ 2/3 pont · „Jó úton jársz, kadét!”                         │ │
│  └────────────────────────────────────────────────────────────┘ │
│                       [ Újra ]  [ Megoldás ]  [ Tovább → ]      │
└───────────────────────────────────────────────────────────────┘
```

- Tab / Shift+Tab mezőről mezőre; Enter = következő mező; Ctrl+Enter = Ellenőrzés.
- Tartalomszélesség max 760 px (alapok 3), sorköz 1.9 a beágyazott inputok miatt.

## 5. Állapotok, animációk, visszajelzés

| Állapot | Megjelenés / mozgás |
|---|---|
| üres | szaggatott alsó keret (`--color-border`) |
| gépelés | folytonos accent alsó keret, `fast` |
| ellenőrzött helyes | success keret + ✓ az input végén (alapok 4.2 pop); input `readOnly` |
| ellenőrzött hibás | error keret + rázás + ✕; a mező szerkeszthető marad (`Újra` nélkül is javítható) |
| elgépelés elfogadva (`acceptSpellingErrors`) | success keret + kis „~” jel, tooltip: „Elfogadva, helyesen: *vₑ*” |
| megoldás | a hibás érték áthúzva, mellette a helyes (első alternatíva) beúszik `y: 8→0`, stagger 60 ms |
| `autoCheck` | ellenőrzés a mező `blur`-jén, csak az adott mezőre; Enter-re is |

- Ellenőrzéskor a mezők **sorban** (60 ms stagger) kapják az eredményt, nem egyszerre — „szkenner”
  hatás, Space témán egy halvány accent fénycsík fut végig a szövegen (`slow`, csak ha nincs reduced-motion).

## 6. Pontozás (hivatalos `H5P.Blanks`)

- `maxScore` = blankok száma; 1 pont / helyes mező.
- Egyezés: trim + belső szóközök normalizálása; `caseSensitive` (alapértelmezés **true**!) szerint;
  bármely `/`-alternatíva elfogad.
- `acceptSpellingErrors`: Levenshtein — 3–9 karakteres válasznál 1, > 9 karakternél 2 hiba fér bele;
  < 3 karakternél pontos egyezés kell.
- `showSolutionsRequiresInput`: a `Megoldás` csak minden mező kitöltése után.
- `enableRetry` + `allowRetryIfCorrect`; `enableSolutionsButton`; `confirmCheckDialog` (nem kompatibilis
  `autoCheck`-kel — a szerkesztő tiltja a kombinációt).
- Eredmény: `answers` = mezőnkénti begépelt string (xAPI `fill-in`, `response` `[,]` elválasztással).

## 7. Szerkesztő

**Okos szerkesztő — „jelöld ki és alakítsd hiánnyá”:**

```
 Mobil (Szerkesztés fül)               Desktop (bal panel; jobb: élő előnézet)
┌──────────────────────────────┐      ┌──────────────────────────────┬────────────┐
│ Feladatleírás [__________]   │      │ B I • ⤶  [⬚ Hiány] [💡 Tipp]  │  előnézet  │
│ ┌ Szövegblokk 1 ──── ↑ ↓ 🗑 ┐ │      │ A tolóerő: F = ṁ · ⟦vₑ⟧ .     │ (mobil/    │
│ │ A tolóerő: F = ṁ · ⟦vₑ⟧ .  │ │      │ A fajl. impulzus egysége ⟦s⟧ │  desktop   │
│ └────────────────────────────┘ │      │                              │  keret)    │
│ [+ Szövegblokk]               │      │ ┌ ⟦s⟧ hiány ─────────────────┐ │            │
│ ── kijelölés után: ──────────  │      │ │ Elfogadott: s · sec · másodp│ │            │
│ [⬚ Hiánnyá alakít] [💡]        │      │ │ [+ alternatíva]  Tipp: [___]│ │            │
└──────────────────────────────┘      └──────────────────────────────┴────────────┘
```

- TipTap-alapú szerkesztő (a `RichText`-tel egyező tag-készlet); a hiány egy **inline node** (`⟦…⟧`
  chip), nem nyers csillag. Szó kijelölése (mobilon: hosszú nyomás → kijelölés → lebegő eszköztár)
  → „Hiánnyá alakít”. Chip-re tap → oldalsó/alsó lap: alternatívák (chip-lista, Enter új), tipp.
- Mentéskor szerializálás `*a/b:tipp*` markupra; betöltéskor visszaparse → az `.h5p` export 1:1.
- „Kód” fül (haladó): nyers markup szerkesztése, élő parse-hibajelzéssel (pl. páratlan `*`).
- Validáció: legalább 1 hiány; alternatíva nem üres; `/` és `:` a válaszban escape-elve (`\/`).
- **Fő mezők elöl:** feladatleírás, szövegblokkok, média. **„További beállítások”** (összecsukva):
  teljes `behaviour` csoport (`caseSensitive`, `acceptSpellingErrors`, `autoCheck`, `separateLines`,
  `enableRetry`, `allowRetryIfCorrect`, `enableSolutionsButton`, `showSolutionsRequiresInput`,
  `confirmCheckDialog`, `confirmRetryDialog`), `overallFeedback`, `confirmCheck`/`confirmRetry`,
  `media.disableImageZooming`. A gombfeliratok és a11y szövegek csak a „Haladó” (`SemanticsForm`) fülön.
- Saját alapértelmezés új tartalomnál: `caseSensitive=false` (mérnöki rövidítéseknél a H5P `true`
  defaultja frusztráló) — a szerkesztő ezt **explicit** beírja a `content.json`-ba, így exportban is érvényes.
- Gyors-sablon: „Mértékegységek (5 hiány)”, „Képlet kiegészítés”.

## 8. Akadálymentesség

- Minden input `aria-label` = `inputLabel` („Hiány @num / @total”), tipp esetén `aria-describedby`
  → tipp-szöveg + „Tipp elérhető”.
- Ellenőrzés után `aria-invalid` + `aria-live` bejelentés mezőnként („'s' helyes”, „'m' hibás”).
- Nem csak szín: ✓/✕ ikon minden mezőn (alapok 2).
- A szöveg a képernyőolvasónak folyó szövegként olvasható (az inputok inline maradnak, nem táblázat).

## 9. Megvalósítás

| Elem | Leírás |
|---|---|
| `shared/clozeParser.ts` | `*…*` markup ⇄ szegmensek (Blanks + DragText közös), escape, unit tesztekkel |
| `shared/textMatch.ts` | normalizálás, case, Levenshtein-tolerancia (Flashcards is használja) |
| `players/BlanksPlayer.tsx` | `ClozeInput` komponens + `useVisualViewportBar` hook |
| `editors/ClozeEditor.tsx` | TipTap + `BlankNode` (DragText is: `mode="blanks" \| "drag"`) |

- **Méret: M** (parser + TipTap node a legnagyobb rész; a 21 újrahasznosítja).
- Függőség: TipTap (már tervezett a `RichText`/`SemanticsForm`-hoz), `fastest-levenshtein` (kicsi).
- **Prioritás: P1** — az egyik leggyakoribb H5P típus, és a 21/22 alapját adja.

## 10. Nyitott kérdések / edge case-ek

- A megoldás a `content.json`-ban a kliensen van (alapok 1; `h5p_support.md` 5.2 „Csalás”). Opció:
  a backend az `answers`-ből **újrapontoz** a mentett `content.json` alapján (olcsó szövegtípusoknál) —
  döntés kell, típusonként vagy globálisan.
- Html-tag a hiányon belül (`*<b>x</b>*`): a hivatalos lejátszó a tageket eldobja — mi is (plain text).
- Nagyon hosszú válasz (> 30 karakter) mobilon: a mező teljes sorra nő, ne vágjuk le.
- `autoCheck` + mobil: a blur minden billentyűzet-zárásra is lefut — csak nem üres mezőnél ellenőrizzünk.
- iOS automatikus nagybetű az első karakteren: `autoCapitalize="off"` kötelező, különben case-sensitive
  módban hamis hibák.
