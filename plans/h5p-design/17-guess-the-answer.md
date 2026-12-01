# 17 — Guess the Answer (`H5P.GuessTheAnswer 1.5`)

> Forrás: `docs/reference/h5p/content-types/h5p-guess-the-answer/semantics.json`, `README.md` · Közös szabályok: `00-alapok.md`
> Lejátszó: `players/GuessTheAnswerPlayer.tsx` · Szerkesztő: `editors/GuessTheAnswerEditor.tsx`

---

## 1. Összefoglaló

Kép vagy videó + kérdés; a kadét **fejben** tippel, majd egy gombbal felfedi a választ. Nincs bevitel,
nincs pontozás (README: „the user will just click to see the answer. No input.”). A legegyszerűbb típus —
gondolkodtató nyitókérdésnek, kíváncsiság-felkeltésnek, egy tartalom-misszió „ráhangoló” elemének jó.

**Pedagógiai cél:** előzetes tudás aktiválása, becslés / predikció („mit gondolsz, mi fog történni?”).

**LégyMérnök példa (Szerkezettan rendszer, „Hídépítés” küldetés nyitánya):**
> Kép: a Tacoma Narrows híd hullámzó pályateste (1940). *„Mi okozta, hogy ez a függőhíd négy hónappal az
> átadás után leszakadt?”* → Felfedés: „Aeroelasztikus öngerjesztett lengés (flutter): a ~64 km/h-s szél
> a pálya csavaró lengését erősítette, nem egyszerű rezonancia.”

---

## 2. Adatmodell (kulcsmezők)

| Mező | Típus | Megjegyzés |
|---|---|---|
| `taskDescription` | html, opcionális | kérdés / feladat |
| `media.type` | library (`H5P.Image` \| `H5P.Video`) | a feladat vizuális magja (Audio nincs) |
| `solutionLabel` | textarea, default „Click to see the answer.” | a felfedő gomb felirata — **tartalmi mező**, nem l10n |
| `solutionText` | textarea, **kötelező** | a válasz (sima szöveg, nem html) |

Nincs `behaviour`, nincs feedback, nincs `l10n` csoport.

---

## 3. Lejátszó — mobil

```
┌──────────────────────────────────┐            felfedés után
│ ←  HÍDÉPÍTÉS                     │   ┌──────────────────────────────────┐
├──────────────────────────────────┤   │ …                                │
│ ┌──────────────────────────────┐ │   │ Mi okozta, hogy ez a függőhíd …? │
│ │                              │ │   │ ┌──────────────────────────────┐ │
│ │  [ Tacoma Narrows híd,       │ │   │ │ 💡 VÁLASZ                    │ │
│ │    hullámzó pálya — kép      │ │   │ │ Aeroelasztikus öngerjesztett │ │
│ │    vagy videó ]              │ │   │ │ lengés (flutter): a ~64 km/h-│ │
│ │                              │ │   │ │ s szél a pálya csavaró …     │ │
│ └──────────────────────────────┘ │   │ └──────────────────────────────┘ │
│ Mi okozta, hogy ez a függőhíd    │   ├──────────────────────────────────┤
│ négy hónappal az átadás után     │   │ [ ELREJTÉS ]        [ TOVÁBB → ] │
│ leszakadt?                       │   └──────────────────────────────────┘
│                                  │
│ ┌ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ┐ │   „lezárt” válasz-kártya: szaggatott
│   🔒 Gondold végig, aztán         │   keret, elmosott (blur) ál-szöveg-
│      fedd fel!                    │   sávok — jelzi, hogy itt van a válasz
│ └ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ┘ │
├──────────────────────────────────┤
│ [ MUTASD A VÁLASZT ]              │   = solutionLabel (ha a default angol
└──────────────────────────────────┘     szöveg maradt → i18n felirat)
```

**Interakciók**
- Felfedés: akció-sáv gombja **vagy** tap a lezárt kártyán. Elrejtés (opcionális, nálunk igen; H5P-ban
  a felfedés után a gomb eltűnik) — újra-tippeléshez a következő megtekintésnél.
- Videó médiánál a felfedő gomb a videó alatt mindig elérhető (nem kell végignézni).
- Kép: tap → teljes képernyős nagyítás (`MediaFrame`), ott pinch-zoom.

---

## 4. Lejátszó — desktop

```
┌───────────────────────────────────────────────────────────────────┐
│ ←  HÍDÉPÍTÉS                                                       │
├───────────────────────────────────┬───────────────────────────────┤
│                                   │ Mi okozta, hogy ez a függőhíd │
│   [ kép / videó, 16:9 ]           │ négy hónappal az átadás után  │
│                                   │ leszakadt?                    │
│                                   │ ┌ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ┐ │
│                                   │   🔒 lezárt válasz-kártya     │
│                                   │ └ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ─ ┘ │
│                                   │        [ Mutasd a választ ]   │
└───────────────────────────────────┴───────────────────────────────┘
```

- `md`+: kétoszlopos (média 60% | kérdés + válasz 40%), max 1100 px; média nélkül 1 oszlop, 760 px.
- Billentyű: `Enter`/`Space` a fókuszált gombon; `V` = válasz mutatása/elrejtése.

---

## 5. Állapotok, animációk, visszajelzés (típus-specifikus)

| Esemény | Animáció |
|---|---|
| Lezárt kártya | a blur-sávokon lassú „shimmer” (2,4 s ciklus, csak Space témán, reduced motion-nél ki) |
| Felfedés | **kártyafordítás**: `rotateX` 0 → 90° (`slow` fele, `ease.inOut`), tartalomcsere, 90° → 0° (`spring.soft`); a 🔒 ikon 💡-ra vált scale pop-pal; Space-en kis csillagpor-burst a kártya széléről |
| Elrejtés | fordított fordítás, `base` |
| Nincs helyes/hibás koreográfia, nincs `ScoreBurst` — a felfedés maga a „befejezés” (rövid `vibrate(15)`) |

---

## 6. Pontozás

- Nincs pontozás: `maxScore = 0`, `score = 0`. Az eredményobjektum: `completed = true` az első
  felfedéskor, `success` nincs megadva (`undefined`).
- XP: a backend „részvételi” XP-t adhat teljesítésért (`maxScore = 0` → az alapok 6. képlete nem
  alkalmazható; külön szabály kell, ld. 10.).
- Konténerben (Course Presentation, Column, Interactive Book): a szülő a `maxScore = 0` gyermeket kihagyja
  az összesítésből.

---

## 7. Szerkesztő

A generikus `SemanticsForm` önmagában elég (4 mező); az okos szerkesztő csak sorrend + egy kényelmi elem:

```
┌──────────────────────────────────────┐
│ Kép vagy videó                        │
│ [  ⬆ Húzd ide / Tallózás  ]           │  MediaFrame-feltöltő, alt-szöveg mező
│ Kérdés                                │
│ [ Mi okozta, hogy ez a függőhíd …   ] │
│ Válasz                                │
│ [ Aeroelasztikus öngerjesztett …    ] │  textarea (kötelező)
│ Gomb felirata  [Mutasd a választ    ] │  alapérték: i18n szöveg, nem az angol
└──────────────────────────────────────┘
```

- Sorrend a lejátszóval egyezik (média → kérdés → válasz) — a H5P-ban a média a kérdés után jön.
- Új tartalomnál a `solutionLabel` alapértéke a magyar i18n szöveg; importnál, ha az angol default
  maradt, üresnek tekintjük (és a lejátszó a saját i18n feliratát mutatja).
- **„További beállítások”:** nincs (minden mező elöl).
- Gyors-sablon: „Becslős nyitókérdés” (kép + „Szerinted mekkora…?”).

---

## 8. Akadálymentesség

- A felfedő gomb `aria-expanded` + `aria-controls` a válasz-régióra; felfedéskor a válasz `aria-live`.
- A lezárt kártya ál-szövegsávjai `aria-hidden`, helyette „A válasz rejtve van” szöveg.
- Kép alt-szövege kötelező a szerkesztőben (figyelmeztetés, nem hiba), mert itt a kép a feladat része.

---

## 9. Megvalósítás

- Komponensek: `GuessTheAnswerPlayer`, `RevealCard` (újrahasználható: Dialog Cards / Flashcards
  fordításához is), `GuessTheAnswerEditor` (vékony).
- **Méret: S.**
- **Prioritás: P3** — triviális és pont nélküli; a `RevealCard` miatt érdemes a Dialog Cards előtt vagy
  azzal együtt megépíteni.

---

## 10. Nyitott kérdések / edge case-ek

- **Önértékelés (LégyMérnök-kiegészítés):** felfedés után „Eltaláltam ✓ / Nem találtam el ✕” gomb —
  csak a `legymernok` kulcs alatt, statisztikának, nem módosítja a H5P-eredményt. Bevezessük?
- Részvételi XP szabály `maxScore = 0` típusokra (Guess the Answer, Accordion, Text …) — közös backend
  döntés.
- `solutionText` sima szöveg: sortöréseket megőrizzük (`white-space: pre-line`), html-t nem renderelünk.
