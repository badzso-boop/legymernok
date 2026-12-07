# 65 — Information Wall (`H5P.InfoWall` 0.6)

> Repo: `otacke/h5p-info-wall` · Hivatkozás: `00-alapok.md` · Méret: **M** · Prioritás: **P3**
> Forrás: `docs/reference/h5p/content-types/h5p-info-wall/semantics.json`

## 1. Összefoglaló

Kereshető/szűrhető **információs panelek** fala: minden panel egy kép + egy közös tulajdonság-séma
szerinti értéklista (mint egy kis adatbázis-tábla kártyás nézetben). Nincs feladat, referencia-anyag.

**LégyMérnök példa:** „Alkatrész-katalógus” — panelenként egy alkatrész (NE555, LM317, 2N2222):
tulajdonságok *Típus*, *Tápfeszültség*, *Tokozás*, *Tipikus alkalmazás*; vagy „Szerkezeti anyagok”
(Al 7075, Ti-6Al-4V, CFRP: sűrűség, szakítószilárdság, ár).

## 2. Adatmodell (kulcsmezők)

| Mező | Jelentés |
|---|---|
| `infoWall.header` | cím |
| `infoWall.propertiesGroup.properties[]` | oszlop-séma: `label`, `showLabel`, `searchInProperty`, `styling.bold/italic` |
| `infoWall.panels[].entriesGroup.panelTitle` | panel neve (nem jelenik meg feltétlenül, szerkesztői azonosító) |
| `….image` | opcionális kép (`H5P.Image`) |
| `….entries[].value` | html értékek, **index szerint** a `properties[]`-hez rendelve |
| `….keywords` | rejtett kulcsszavak a kereséshez |
| `infoWall.behaviour.offerFilterField` / `modeFilterField` | keresőmező; több szó `and`/`or` kapcsolata |
| `….useFallbackImage` / `fallbackImage`, `imageWidth/Height`, `alternateBackground` | megjelenés |

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ← Alkatrész-katalógus        │
├──────────────────────────────┤
│ 🔍 [ feszültség szab…    ✕ ] │ ← sticky kereső
│ 3 / 12 találat               │
├──────────────────────────────┤
│ ┌────┐ LM317                 │
│ │img │ Típus: lin. szabályzó  │
│ └────┘ Tápfesz.: 3–40 V      │
│        Tokozás: TO-220       │
├──────────────────────────────┤
│ ┌────┐ 7805                  │
│ │img │ …                      │
└──────────────────────────────┘
```

- Kártyák egymás alatt; kép bal oldalt (`imageWidth` arányosan max. 96 px mobilon).
- Találat-kiemelés: a keresett szó `<mark>` (accent 20% háttér) a mezőkben.
- Tap a képen → `MediaFrame` teljes képernyős nagyítás.
- Saját kiegészítés: tulajdonság-chipek a kereső alatt („csak: Tokozás”) — a `searchInProperty`
  mezők közül szűkít; nem változtat az adaton.

## 4. Lejátszó — desktop

```
┌────────────────────────────────────────────────────────────┐
│ Alkatrész-katalógus            🔍 [..............]  ▦ / ☰ │
├───────────────────────────┬────────────────────────────────┤
│ [img] LM317               │ [img] 7805                      │
│ lin. szabályzó · 3–40 V   │ fix 5 V · TO-220               │
├───────────────────────────┼────────────────────────────────┤
│ …                         │ …                               │
└───────────────────────────┴────────────────────────────────┘
```
`sm`+: 2 oszlopos rács; `md`+: választható **táblázat-nézet** (☰) — oszlopok = `properties`,
rendezhető fejléccel (saját kiegészítés, mérnöki adatokhoz ez a természetes).

## 5. Típus-specifikus animációk

- Szűréskor a kártyák `layout` + `AnimatePresence` (fade + 8 px y, stagger 30 ms, max 10 elem).
- Üres találat: kereső-ikon „keresgélő” finom billegése + „Nincs találat” szöveg.

## 6. Pontozás

Nincs pontozás; megnyitáskor `completed` (xAPI `experienced`), mint az Accordion/Text.

## 7. Szerkesztő

- **Okos szerkesztő = táblázat-szerkesztő** (egyedi widget, az eredeti `infoWall` widget megfelelője):
  oszlopok = tulajdonságok (fejlécben: név, „címke látszik”, „kereshető”, félkövér/dőlt), sorok = panelek
  (kép-cella + értékcellák + kulcsszavak). Desktopon rács, mobilon panelenként kártya-űrlap.
- **CSV/TSV beillesztés**: táblázatkezelőből bemásolt adat → panelek (adatlap-katalógusnál nagy nyereség).
- Oszlop törlése/átrendezése az összes panel `entries[]` indexét is átrendezi (index-alapú összerendelés!).

## 8. Akadálymentesség

- Kereső `role="search"`, találatszám `aria-live`; kártyák `article` + `aria-labelledby`.
- Táblázat-nézet valódi `<table>` `scope`-pal; kép alt a `H5P.Image` alt mezőjéből.

## 9. Megvalósítás

`InfoWallPlayer.tsx`, `InfoPanelCard`, `InfoTableView`, `useFilter` (normalizált, ékezet-független
keresés, `and`/`or`). Szerkesztő: `InfoWallGridEditor` + CSV-import. **M**, **P3** — referencia-
tartalomnak hasznos, de nem feladat; a Text/Accordion sok esetben kiváltja.

## 10. Nyitott kérdések

- Az `entries[].value` html: DOMPurify (`RichText`) kötelező; táblázat-rendezésnél numerikus
  értékek felismerése (pl. „3–40 V”) csak heurisztikus.
- Nagy fal (100+ panel) → virtualizált lista.
