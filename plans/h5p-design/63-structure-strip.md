# 63 — Structure Strip (`H5P.StructureStrip` 1.1)

> Repo: `otacke/h5p-structure-strip` · Hivatkozás: `00-alapok.md` · Méret: **M** · Prioritás: **P3**
> Forrás: `docs/reference/h5p/content-types/h5p-structure-strip/semantics.json`

## 1. Összefoglaló

Írás-támogató „váz”: a szöveget a készítő által megadott, színkódolt **szakaszokra** bontja
(pl. Bevezetés / Módszer / Eredmény / Következtetés), és minden szakaszhoz a **relatív hosszra**
ad visszajelzést (túl rövid / túl hosszú a többihez képest). Nem tartalmat, hanem szerkezetet
értékel.

**LégyMérnök példa:** „Mérési jegyzőkönyv: RC-tag időállandója” — Cél (1) · Elrendezés (1) ·
Mérési eredmények (2) · Hibaanalízis (2) · Konklúzió (1); vagy „Tervezési indoklás” egy
rakéta-hajtómű anyagválasztásához.

## 2. Adatmodell (kulcsmezők)

| Mező | Jelentés |
|---|---|
| `media.type` | opcionális kép/videó/hang a feladat fölött (`MediaFrame`) |
| `taskDescription` | html feladatleírás |
| `sections[].sectionParams.title` / `.description` | szakaszcím + súgó-szöveg (html) |
| `sections[].sectionParams.weight` | relatív súly → elvárt hossz-arány (`weight / Σweight`) |
| `sections[].sectionParams.colorBackground` / `.colorText` | szakaszszín (nálunk tokenre képezve, ld. 10.) |
| `behaviour.slack` | tűrés %-ban (def. 10) a szakasz elvárt arányához képest |
| `behaviour.textLengthMin` / `textLengthMax` | abszolút össz-hossz korlát (másodlagos) |
| `behaviour.feedbackMode` | `onRequest` (gombra) / `whileTyping` (élő) |
| `behaviour.enableRetry` | Újra gomb |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ← Jegyzőkönyv: RC-tag   2/5 │
├──────────────────────────────┤
│ Írd meg a jegyzőkönyvet a    │
│ megadott szerkezetben.       │
│ ▓▓▓▓▓▓░░░░ arány-sáv          │ ← StructureBar: szakaszok súly szerint
├──────────────────────────────┤
│ ▌Cél                     ⓘ   │ ← bal színcsík + cím, ⓘ = description
│ ┌──────────────────────────┐ │
│ │ Az RC-tag τ-jának mérése │ │ ← autosize textarea
│ └──────────────────────────┘ │
│  ✓ 64 kar. · megfelelő       │ ← szakasz-visszajelzés (whileTyping)
│ ▌Mérési eredmények       ⓘ   │
│ ┌──────────────────────────┐ │
│ │                          │ │
│ └──────────────────────────┘ │
│  ! túl rövid (−40%)          │
├──────────────────────────────┤
│ [ Visszajelzés ]  [ Kész ]   │ ← MissionPlayerActions
└──────────────────────────────┘
```

- Szakaszok egymás alatt, mind nyitva; a fókuszban lévő szakasz színcsíkja kiszélesedik.
- `onRequest` módban a szakasz-sorok csak a „Visszajelzés” gomb után jelennek meg.
- A felső **StructureBar** két sávból áll: elvárt arány (halvány) és tényleges arány (telt) —
  egy pillantásra látszik, melyik szakasz „lóg ki”.

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────┬───────────────────┐
│ Feladat + média                              │ Szerkezet          │
│ ▌Cél            [textarea................]   │ Cél        ██▌  ✓  │
│ ▌Elrendezés     [textarea................]   │ Elrendezés █▌   !  │
│ ▌Eredmények     [textarea................]   │ Eredmények ████ ✓  │
│ ▌Hibaanalízis   [textarea................]   │ Hibaan.    ▌    !  │
│ ▌Konklúzió      [textarea................]   │ össz: 812 kar.     │
└──────────────────────────────────────────────┴───────────────────┘
```
Max. szélesség 1100 px; a jobb oldali „Szerkezet” panel sticky, kattintásra a szakaszra görget.

## 5. Típus-specifikus animációk

- StructureBar szegmensek szélessége `layout` animációval követi a gépelést (`duration.base`, debounce 300 ms).
- Szakasz-állapot váltás (✓ ↔ !) ikon-crossfade; **nincs rázás** gépelés közben (zavaró lenne).
- „Kész” → rövid `ScoreBurst` pont nélkül („Szerkezet rendben” / „Nézd át a jelölt részeket”).

## 6. Pontozás

Nincs pontozás (az eredeti sem ad pontot; xAPI `completed` + a beírt szövegek). Eredmény:
`{ score: 0, maxScore: 0, completed: true, answers: { sections: string[] } }`. A szöveg a
tanári felületen olvasható (mint az Essay). Szakaszállapot-logika (az eredetit követve):
elvárt = `weight/Σweight`, tényleges = `len/Σlen`; ha `|tényleges − elvárt| > slack%` → túl rövid / hosszú;
ezen felül `textLengthMin/Max` az össz-hosszra külön jelzés.

## 7. Szerkesztő

- **Okos szerkesztő:** szakasz-lista kártyákkal (cím, leírás, súly stepper 1–10), fel/le gombok;
  élő StructureBar előnézet a súlyokból. Szín: választó a téma-palettából (6 token-szín), nem szabad hex.
- Gyors-sablonok: „Mérési jegyzőkönyv (5 rész)”, „Tervezési indoklás (Probléma–Opciók–Döntés–Kockázat)”,
  „IMRaD cikk-összefoglaló”.
- `slack`, `textLengthMin/Max`, `feedbackMode` a „További beállítások” alatt. Generikus `SemanticsForm` elég, egyedi widget nem kell.

## 8. Akadálymentesség

- Minden textarea `aria-describedby` → szakasz-leírás + élő állapot (`aria-live="polite"`, debounce-olva).
- A színcsík mellett mindig a szakasz címe; állapot ikon + szöveg („túl rövid”).

## 9. Megvalósítás

`StructureStripPlayer.tsx`, `StructureBar` (shared-be is jó, a Cornell/Essay is használhatja), `SectionTextarea`.
Állapot-mentés (piszkozat) a közös attempt-state API-val. Függőség nincs. **M**, **P3** — hasznos
írásfeladatokhoz, de a platform fókuszában (kód, kvíz, áramkör) mellékes.

## 10. Nyitott kérdések

- A `colorBackground`/`colorText` importált hex értékek kontrasztja témánként nem garantált → a lejátszó
  a legközelebbi token-színre képez, exportkor az eredeti hex marad.
- Karakter vs. szó alapú hossz: az eredeti karaktert számol; maradjunk ennél (kompatibilitás).
