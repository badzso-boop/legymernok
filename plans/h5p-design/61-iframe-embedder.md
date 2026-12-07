# 61 — Iframe Embedder (`H5P.IFrameEmbed` 1.0)

> Repo: `h5p/h5p-iframe-embed` (`docs/reference/h5p/content-types/h5p-iframe-embed/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **S** · Prioritás: **P2**

## 1. Összefoglaló

Külső weboldal (vagy a csomagba feltöltött HTML) beágyazása iframe-be. Mérnöki platformon ez a
**kapu az interaktív szimulációkhoz**: PhET (fizika), Falstad (áramkör-szimulátor), Desmos/GeoGebra
(függvények), Wokwi (Arduino/ESP32 szimuláció), CircuitJS. Önmagában nem feladat, de egy
Interactive Book / Column oldalán egy kvíz mellett nagyon értékes („állítsd be a szimulátorban a
rezgőkört, majd válaszolj”).

## 2. Adatmodell (`semantics.json`)

| Mező | Jelentés |
|---|---|
| `source` | URL (vagy `/content` alatti relatív út) |
| `width` / `minWidth` / `height` | CSS méretek (alap 500px / 300px / 500px) |
| `resizeSupported` | teljes képernyő gomb + illeszkedés a környezethez |

**Natív lejátszó eltérés:** a fix `width`-et nem tartjuk be (mobil!) — mindig 100% szélesség, a
`width:height` arányt `aspect-ratio`-ként használjuk; `minWidth` alatt vízszintes görgetés helyett
„Megnyitás teljes képernyőn” kártya jelenik meg.

## 3. Lejátszó — mobil

```
┌──────────────────────────────┐
│ ←  Rezgőkör szimulátor       │
├──────────────────────────────┤
│ ┌──────────────────────────┐ │
│ │  ◌ betöltés…  (skeleton) │ │
│ │                          │ │
│ │   [falstad.com iframe]   │ │  ← aspect-ratio a width/height-ből
│ │                          │ │
│ └──────────────────────────┘ │
│ 🔒 falstad.com  ⤢  ↗ új lap  │  ← forrás-sáv: domain, teljes képernyő, külső megnyitás
├──────────────────────────────┤
│              Tovább ▶        │
└──────────────────────────────┘
```

- Ha `minWidth` > képernyőszélesség (pl. Wokwi 900px): az iframe helyén előnézeti kártya
  („Ez a szimuláció nagy képernyőt igényel — ⤢ Megnyitás teljes képernyőn / fekvő módban”).

## 4. Lejátszó — desktop

Max. 1100 px, a megadott arányban; ⤢ teljes képernyő (`requestFullscreen` a wrapperre, nem az iframe-re,
hogy a forrás-sáv/kilépés gomb megmaradjon).

## 5. Állapotok, animációk

- Skeleton shimmer betöltésig (`onLoad`); 10 s után „Nem tölt be? ↗ Megnyitás új lapon” üzenet
  (sok oldal `X-Frame-Options: DENY`-jal tiltja a beágyazást — ezt a böngésző nem jelzi megbízhatóan).
- Belépés: 200 ms fade. Egyéb típus-specifikus mozgás nincs.

## 6. Pontozás

Nincs pontozás (a külső tartalom nem küld eredményt). `completed` = betöltve + ≥ 10 s a nézetben.

## 7. Szerkesztő

- **Okos szerkesztő:** URL-mező beillesztéskor azonnali élő előnézettel; ismert szolgáltatásoknál
  (PhET, Falstad, Desmos, GeoGebra, Wokwi, YouTube) **preset**: helyes embed-URL-re alakítás
  (pl. `phet.colorado.edu/.../X_en.html` → `_all.html` embed), ajánlott arány és `minWidth`.
- Méret: „Arány” választó (16:9 / 4:3 / 1:1 / egyedi), ami a `width`/`height`-et tölti ki px-ben.
- Ha a domain nincs az engedélyezett listán: hiba + „Admin jóváhagyását kérem” gomb (ld. 8.).
- Feltöltött HTML (`/content/...`) **nem támogatott** a natív szerkesztőben (XSS-kockázat); importnál
  ilyen tartalom csak a sandboxolt fallback-lejátszóban fut.

## 8. Biztonság és akadálymentesség

- **Domain allowlist** (admin által szerkeszthető, backend-oldalon tárolt): csak `https://`, csak
  engedélyezett hostok; a szerver mentéskor is validál (nem csak a kliens).
- `sandbox="allow-scripts allow-same-origin allow-popups allow-forms"` — `allow-top-navigation` soha;
  `referrerpolicy="no-referrer"`, `allow=` csak a szükséges (`fullscreen`; Wokwihez `serial` nem).
- **CSP:** a frontend nginx `frame-src` direktívája az allowlistből generálódik (különben a böngésző
  blokkol) — ez infra-változás, a frontend konténer nginx configját érinti.
- Az iframe-nek kötelező `title` (= a mission címe vagy a készítő által megadott leírás).
- Billentyűzet-csapda elkerülése: a forrás-sáv gombjai az iframe előtt/után fókuszálhatók.

## 9. Megvalósítás

`players/IFrameEmbedPlayer.tsx` + `editors/IFrameEmbedEditor.tsx` + backend allowlist-ellenőrzés.
Méret **S** (+ kis infra: CSP). Prioritás **P2** — a szimulációk miatt mérnöki szempontból értékes.

**Moodle-export:** a `content.json` változatlan, a hivatalos lejátszó ott a megadott fix px méreteket
használja — ezért a szerkesztő a px-értékeket is kitölti, nem csak az arányt.

## 10. Nyitott kérdések

- Allowlist kezelése: globális admin-lista vagy csillagrendszerenkénti? Javaslat: globális, induló
  tartalom: phet.colorado.edu, falstad.com, www.desmos.com, www.geogebra.org, wokwi.com, www.youtube-nocookie.com.
- Saját Gitea-ban hostolt HTML-szimulációk beágyazása (azonos origin!) — külön biztonsági döntést igényel.
