# 53 — Image Sequencing (`H5P.ImageSequencing` 1.1)

> Repo: `jithin-space/h5p-ImageSequencing` · Forrás: `docs/reference/h5p/content-types/h5p-image-sequencing/semantics.json`
> Hivatkozás: `00-alapok.md` · Méret: **M** · Prioritás: **P2**

---

## 1. Összefoglaló

Képek (kártyák) sorba rendezése. A helyes sorrend a szerkesztésben megadott sorrend; a lejátszó
keverve mutatja. Folyamatok, technológiai lépések, fázisok rendezésére való — a Sort the Paragraphs
vizuális párja.

**LégyMérnök példa (Gyártástechnológia):** *Rendezd a NYÁK-gyártás lépéseit:* fotó/rajz kártyák
(rézlemez → fotoreziszt → levilágítás → maratás → fúrás → forrasztásgátló). Űr-téma: rakétaindítás
fázisai (felszállás → Max-Q → fokozatleválás → pályára állás).

## 2. Adatmodell (kulcsmezők)

| Mező | Megjegyzés |
|---|---|
| `taskDescription` | feladat szöveg (plain) |
| `altTaskDescription` | képernyőolvasós utasítás (nyilakkal rendezés) |
| `sequenceImages[].imageElement.image` | kép; **a lista sorrendje = helyes sorrend** |
| `…imageElement.imageDescription` | kötelező leírás (alt + kártya-felirat) |
| `…imageElement.audio` | opcionális hang a kártyához (▶ gomb) |
| `behaviour.enableSolution` / `enableRetry` / `enableResume` | Megoldás / Újra / **Folytatás** (ellenőrzés után a jelenlegi állásból folytatható) |
| `l10n.totalMoves`, `l10n.timeSpent` | a hivatalos UI mozgás-számlálót és időt mutat |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ Rendezd a gyártási lépéseket │
│ Lépések: 7     ⏱ 0:42        │ ← totalMoves / timeSpent (kis, másodlagos)
├──────────────────────────────┤
│ 1 ┌────┐ Rézlemez       ≡ ▲▼ │ ← függőleges lista mobilon
│   └────┘                     │   (kép bal, leírás jobb)
│ 2 ┌────┐ Maratás        ≡ ▲▼ │
│   └────┘                     │
│ 3 ┌────┐ Levilágítás    ≡ ▲▼ │
│   └────┘                     │
│ 4 ┌────┐ Fúrás          ≡ ▲▼ │
├──────────────────────────────┤
│         [ Ellenőrzés ]       │
└──────────────────────────────┘
```
- Mobilon **függőleges lista** (a hivatalos vízszintes kártyasor 360 px-en nem fér el): húzás a `≡`
  fogantyúval (@dnd-kit sortable, autoscroll), alternatívaként ▲▼ gombok és **tap-to-place** (két kártya
  egymás utáni érintése → csere).
- Kép-tap → `MediaFrame` nagyítás; hang-ikon → lejátszás.

## 4. Lejátszó — desktop

```
┌──────────────────────────────────────────────────────────────┐
│ Lépések: 7  ⏱ 0:42                                           │
│ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐ ┌──────┐          │
│ │ img  │→│ img  │→│ img  │→│ img  │→│ img  │→│ img  │  vízszintes,
│ │Rézlem│ │Marat.│ │Levil.│ │Fúrás │ │ ...  │ │ ...  │  sortörés ha kell
│ └──1───┘ └──2───┘ └──3───┘ └──4───┘ └──5───┘ └──6───┘          │
└──────────────────────────────────────────────────────────────┘
```
- Rács-elrendezés (`flex-wrap`), a sorszám és a → nyíl jelzi az irányt. Billentyű: fókusz + Space felvesz, ←→ mozgat.

## 5. Típus-specifikus animációk

- Átrendezés: `layout` animáció, `spring.snap`; húzás közben a kártya enyhén megdől (rotate 2°) és árnyékot kap.
- Ellenőrzés: kártyánként balról jobbra/fentről lefelé stagger (60 ms) ✓/✕ — „futószalag” érzet.
- Megoldás: a kártyák a helyes pozícióba úsznak (`layout`), a rosszul állók pályája szaggatott vonallal
  látszik egy pillanatig. **Folytatás**: a jelölések fade-out, a sorrend megmarad.

## 6. Pontozás

- Pont = helyes pozícióban lévő kártyák száma; max = kártyák száma. `success`: teljes pont.
- A mozgásszám és az idő csak kijelzés (nem pontoz) — xAPI-ba és az `answers`-be bekerül, XP-re nincs hatása.

## 7. Szerkesztő

- **Okos szerkesztő:** vízszintes (desktop) / függőleges (mobil) kártyasor **a helyes sorrendben**;
  „+ Kép” (tömeges feltöltés: fájlnév szerinti sorrend), kártyán: leírás (kötelező), opcionális hang,
  ↑/↓ és drag handle. Felül magyarázó sáv: „Ebben a sorrendben add meg — a kadét keverve kapja.”
- Előnézet-gomb „Keverés megtekintése”. A generikus `SemanticsForm` elegendő alap — az okos réteg kényelmi.
- Validáció: min. 3 kép (2-nél értelmetlen a feladat), leírás kötelező.

## 8. Akadálymentesség

- `altTaskDescription` a lista `aria-describedby`-je; mozgatáskor `aria-live`: „Maratás áthelyezve 2.-ről
  3. helyre” (a hivatalos `ariaMoveDescription` mintájára, saját i18n-nel).

## 9. Megvalósítás

- `players/ImageSequencingPlayer.tsx` — közös `shared/SortableList` a Sort the Paragraphs tervvel (`23-sort-paragraphs.md`)
  (képes variáns), `MediaFrame`. `editors/ImageSequencingEditor.tsx`. Méret **M**. **P2.**

## 10. Nyitott kérdések / edge case-ek

- A hivatalos pontozás pozíció-alapú (nem „helyes szomszéd-pár”) — egy elcsúszás sok pontot visz; ez
  így marad a kompatibilitás miatt, a visszajelzésben jelezzük, melyik elem áll jó helyen.
- Kép nélküli (csak szöveg) sorrendezésre a Sort the Paragraphs való, nem ez.
