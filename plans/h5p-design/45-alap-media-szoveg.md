# 45 — Alap média- és szöveg-típusok: Text, Advanced Text, Image, Video (+ Audio)

> Közös szabályok: `00-alapok.md`. Források: `docs/reference/h5p/content-types/{h5p-text,
> h5p-advanced-text,h5p-image,h5p-video}/semantics.json`. A `H5P.Audio` repója **nincs letöltve** —
> a lenti mezőlista emlékezetből, implementálás előtt a `semantics.json`-nal ellenőrizendő.
>
> Ezek a „levél”-típusok: ritkán önálló missionök, szinte mindig **Column, Interactive Book,
> Course Presentation, Accordion** gyermekei. Közös jellemző: nincs pontszám, a mi
> `RichText` / `MediaFrame` közös komponenseink (00-alapok 5.) vékony típus-csomagolói.

---

## 1. Összefoglaló

| Típus | Mi | LégyMérnök példa |
|---|---|---|
| `H5P.Text 1.1` | Formázott szöveg (régi, egyszerű) | — (importból jön; újat AdvancedTexttel hozunk létre) |
| `H5P.AdvancedText 1.1` | Formázott szöveg betű-beállításokkal | „A Kepler-törvények” magyarázó bekezdés kódrészlettel |
| `H5P.Image 1.1` | Egy kép alt-szöveggel, nagyítással | Holdkomp-keresztmetszet, felcímkézett ábra |
| `H5P.Video 1.6` | Feltöltött videó vagy YouTube/Vimeo, felirattal | Hajtómű-próbapad felvétele, magyar felirattal |
| `H5P.Audio 1.5` | Hangfájl lejátszó | Apollo–13 „Houston, we've had a problem” rádióforgalom |

**Önálló missionként** egy AdvancedText ≈ a mostani markdown CONTENT mission (ld. 10.); egy
Image/Video mission ritka, de lehetséges („nézd meg a videót” lépés egy Mission Groupban).

---

## 2. Adatmodell

```
H5P.Text / H5P.AdvancedText
  text      html   tags: strong, em, del, a, ul, ol, h2, h3, hr, pre, code
                   AdvancedText: + `font` beállítások (betűcsalád/méret/szín/háttér a CKEditorban)

H5P.Image
  file         image
  decorative   boolean (false)        # dekoratív → felolvasó kihagyja
  alt          text, showWhen(!decorative), nullWhenHidden   # kötelező, ha nem dekoratív
  title        text (opcionális)      # hover-szöveg
  contentName, expandImage, minimizeImage   (l10n)

H5P.Video
  sources      video                  # fájl(ok) (mp4/webm) VAGY YouTube/Vimeo/Panopto URL
  visuals  { poster: image, fit: bool(true), controls: bool(true) }
  playback { autoplay: bool(false), loop: bool(false), hasNoAutoPause: bool(false) }
  a11y.videoTrack[] { label, kind: subtitles|captions|descriptions|chapters, srcLang, track: file(.vtt) }
  l10n { loading, noSources, networkFailure, invalidYtId, … }

H5P.Audio (ellenőrizendő)
  files        audio (list)           # mp3/ogg/wav
  playerMode   minimalistic | full | transparent
  fitToWrapper, controls, autoplay    boolean
  l10n { playAudio, pauseAudio, audioNotSupported, … }
```

---

## 3. Lejátszó — mobil

```
 Szöveg (Advanced Text)          Kép                              Videó (saját fájl)
┌────────────────────────────┐  ┌────────────────────────────┐   ┌────────────────────────────┐
│ ## Kepler 3. törvénye      │  │ ┌────────────────────────┐ │   │ ┌────────────────────────┐ │
│ A keringési idő négyzete   │  │ │                        │ │   │ │     [poster]   ▶       │ │
│ arányos a fél nagytengely  │  │ │   [holdkomp.png]   ⤢   │ │   │ │                        │ │
│ köbével:                   │  │ │                        │ │   │ ├────────────────────────┤ │
│ ┌────────────────────────┐ │  │ └────────────────────────┘ │   │ │▶ ━━━━●──────── 1:12 CC⛶│ │
│ │ T² / a³ = állandó      │ │  │ Holdkomp keresztmetszete   │   │ └────────────────────────┘ │
│ └────────────────────────┘ │  │ (title → felirat mobilon)  │   │  Hang (minimalistic / full)│
│ • bolygók • műholdak       │  └────────────────────────────┘   │  ( ▶ )   ━━━●──── 0:24/1:30│
└────────────────────────────┘                                   └────────────────────────────┘
```

**Szöveg (`TextBlock`):** a `RichText` rendereli, DOMPurify + a `tags` whitelist. Tipográfia
**azonos** a `MarkdownContent`-ével (közös `.lm-prose` stílus-objektumba kiemelve), hogy egy
CONTENT mission és egy H5P szöveg ne nézzen ki másképp. `pre/code` blokk vízszintesen görgethető
(egyetlen engedett vízszintes scroll). AdvancedText `font` beállításai: a **betűcsaládot és
-méretet ignoráljuk** (design system), a színeket a legközelebbi tokenre képezzük (ld. 10.);
a `<a>` linkek külső hivatkozás esetén `target=_blank rel=noopener` + ↗ ikon.

**Kép (`ImageBlock` = `MediaFrame`):** `aspect-ratio` a kép méretéből (a `file.width/height`
mezőből, így nincs layout-ugrás), `max-height: 50vh`, `object-fit: contain`. Tap → **teljes
képernyős lightbox** pinch-zoommal és dupla-tap 2×-es nagyítással, lefelé swipe zár.
A `title` mobilon nincs hover → a kép alatti **felirat** (`caption`) lesz. Dekoratív kép:
nincs lightbox, nincs fókusz.

**Videó (`VideoBlock`):**
- *Saját fájl:* HTML5 `<video>` **saját vezérlősávval** (a design systemben): play/pause, sáv
  (buffer + lejátszott + fejezet-jelölők a `kind=chapters` VTT-ből), idő, sebesség (0.75–2×),
  CC (felirat-sávok közti váltás), teljes képernyő. `controls=false` → csak tap-to-play/pause.
  Poster a `visuals.poster`-ből; ha nincs, az első képkocka.
- *YouTube/Vimeo/Panopto:* **click-to-load** — előbb csak a poster/borítókép + „▶ Lejátszás
  (YouTube)” (adatvédelem, sebesség), kattintásra a hivatalos embed (`youtube-nocookie.com`)
  `MediaFrame`-ben. Saját vezérlősáv itt nincs (a provider-é marad).
- Mobilon fekvőbe fordítva lejátszás közben → automatikus teljes képernyő (00-alapok 3.).
- `hasNoAutoPause=false` (alap) → a videó **megáll, ha kigörgetik** a képből (≥ 50% takarva) —
  a hivatalos viselkedés megfelelője.

**Hang (`AudioBlock`):** `playerMode`: `minimalistic` → kerek ▶ gomb (64 px) körkörös haladás-
gyűrűvel; `full` → vízszintes sáv (play, sáv, idő, sebesség); `transparent` → csak a gomb, háttér
nélkül (CP-diákon kép fölé). Lejátszás közben a Shell fejlécében mini „♪ szól” jelző, ha a
lejátszó kigörgetett (hang nem áll meg görgetésre, csak diaváltásra/fejezetváltásra).

---

## 4. Lejátszó — desktop

- Szöveg: 760 px; kép/videó: 1100 px-ig „kitörhet” Column-ban (ld. `42-column.md` 4.).
- Kép: hover → enyhe `scale 1.01` + ⤢ ikon; `title` → natív tooltip helyett MUI `Tooltip`;
  kattintás → lightbox (görgővel zoom, drag-pásztázás, Esc zár).
- Videó: billentyűk (fókuszban): Space play/pause, ←/→ ±5 s, ↑/↓ hangerő, F teljes képernyő,
  C felirat; hover-re megjelenő vezérlősáv, 2 s inaktivitás után elhalványul.

---

## 5. Állapotok, animációk, visszajelzés

| Esemény | Animáció |
|---|---|
| Kép betöltése | skeleton (shimmer) → kép `opacity 0→1` + `blur(8px→0)`, `duration.slow`, `ease.out` |
| Lightbox nyitás | shared-element: a kép `layoutId`-vel nő a teljes képernyőre (`spring.soft`), scrim fade `duration.base` |
| Videó vezérlősáv | fade `duration.base`; play ↔ pause ikon morph `duration.fast` |
| Videó végig nézve | a sáv végén ✓ pop (`spring.snap`) — csak ha completion-t számolunk (6.) |
| Hang (minimalistic) | gyűrű folyamatos haladás (`stroke-dashoffset`, nem tween, a `timeupdate`-ből) |

Reduced-motion: nincs blur, nincs shared-element, `autoplay` **kikapcsolva** akkor is, ha a tartalom kéri.

---

## 6. Pontozás és completion

- Egyik sem pontoz (`maxScore = 0`).
- **Completion (a konténerek haladásához):**
  - Text/AdvancedText/Image: megtekintve (≥ 50% látható ≥ 1 s).
  - Video: a **ténylegesen lejátszott** szakaszok uniója ≥ 90% (előretekeréssel nem csalható;
    intervallum-halmaz a `timeupdate`-ből). YouTube-nál a provider-API `ENDED` vagy ≥ 90% `getCurrentTime`.
  - Audio: ugyanaz, mint a videónál.
- Önálló missionként a „Kész” gomb video/audio esetén a completion-ig `disabled` + „Még 1:20 van
  hátra” felirat — ez szerzői beállítás (`legymernok.requireFullWatch`, alap: ki).

---

## 7. Szerkesztő

A generikus `SemanticsForm` mindegyikhez működik, de a mezőwidgetek (rich text, kép, videó, hang)
**maguk a `SemanticsForm` alapelemei** — ezek közös komponensek, minden más típus is ezeket használja:

| Widget | Megoldás |
|---|---|
| `html` (`RichTextEditor`) | **TipTap** (MIT, új függőség) — a `tags` whitelistből generált extension-készlettel (pl. ha nincs `h2`, nincs címsor-gomb). Lebegő buborék-eszköztár kijelölésre, `/` parancsmenü, markdown-gyorsírás (`**`, `- `, ``` ``` ```), beillesztéskor sanitize + nem engedett tagek levetkőzése. AdvancedText szín: csak a token-palettából. |
| `image` (`ImageField`) | drag&drop / fájlválasztó / mobilon kamera; kliensoldali átméretezés (max. 2560 px, WebP), előnézet, csere/törlés; fókuszpont nem kell |
| `video` (`VideoField`) | két fül: **Feltöltés** (mp4/webm, méretkorlát, haladás-csík) · **Link** (YouTube/Vimeo/Panopto felismerés, borító-előnézet, hibás ID azonnali jelzése) |
| `audio` (`AudioField`) | feltöltés + mini-lejátszó előnézet |
| `file` (VTT) | feltöltés + VTT-szintaxis ellenőrzés, nyelv-kód választó |

**Okos kiegészítések típusonként:**
- *Image:* alt-szöveg **kötelező**, ha nem dekoratív — piros validáció; a „Dekoratív” kapcsoló
  magyarázattal („csak díszítés, nem hordoz információt”). (4. fázis: AI alt-szöveg javaslat.)
- *Video:* poster automatikus kinyerése a feltöltött videó egy kiválasztott képkockájából (canvas
  capture, csúszkával); `autoplay` kapcsoló mellett figyelmeztetés („mobilon csak némítva indul”).
- *Text → AdvancedText:* importált `H5P.Text`-et szerkesztéskor felajánljuk AdvancedTextre
  alakítani (ugyanaz a `text` mező, csak a `library` változik).

```
 Desktop: Video blokk szerkesztése (Column-on belül)        Mobil: ugyanez sheetben
┌──────────────────────────────────────────────┐           ┌──────────────────────────┐
│ ▶ VIDEÓ                                      │           │ ✕  Videó          [Kész] │
│ [ Feltöltés │ Link ]                         │           │ [Feltöltés│Link]         │
│ ┌──────────────────────────────────────────┐ │           │ ┌──────────────────────┐ │
│ │ próbapad.mp4  48 MB  ▓▓▓▓▓▓▓▓▓▓ kész ✓  │ │           │ │ próbapad.mp4  ✓      │ │
│ └──────────────────────────────────────────┘ │           │ └──────────────────────┘ │
│ Borítókép: [képkocka ━━━●━━ 0:14] [feltölt]  │           │ Borítókép [képkocka ▸]   │
│ Feliratok: [hu – Magyar ✓] [+ VTT]           │           │ Feliratok [+ VTT]        │
│ ▸ További: automatikus lejátszás, ismétlés,  │           │ ▸ További beállítások    │
│   kitöltés, vezérlők, auto-szünet            │           │                          │
└──────────────────────────────────────────────┘           └──────────────────────────┘
```

---

## 8. Akadálymentesség

- Kép: `alt` → `<img alt>`; dekoratív → `alt="" role="presentation"`, nincs fókusz. Lightbox
  `role="dialog"`, fókuszcsapda, Esc.
- Videó: saját vezérlők gombok `aria-label`-lel, a sáv `role="slider"` (`aria-valuetext`
  „1 perc 12 másodperc / 3 perc”); feliratok `<track>`-ként (a böngésző saját megjelenítője
  helyett saját, tokenizált felirat-réteg, de a `<track>` megmarad a natív a11y miatt);
  `descriptions` sáv opcionális felolvasásra.
- Videó/hang `autoplay` csak némítva, és soha `prefers-reduced-motion` esetén.
- Szöveg: a `h2/h3` szintek a szülő-konténerhez igazítva (Book-fejezetben `h2` → `h3`-ként
  renderelve, ha a fejezetcím a `h2`) — vizuálisan nem változik.

---

## 9. Megvalósítás

| Komponens | Méret |
|---|---|
| `players/TextPlayer.tsx` (Text + AdvancedText közös), `.lm-prose` stílus kiemelése a `MarkdownContent`-ből | S |
| `players/ImagePlayer.tsx` + `shared/Lightbox.tsx` (pinch-zoom: saját pointer-kezelés vagy kis lib) | S |
| `players/VideoPlayer.tsx`, `shared/media/VideoControls.tsx`, `useWatchedRanges.ts`, `ProviderEmbed.tsx` | M |
| `players/AudioPlayer.tsx` (3 `playerMode`) | S |
| `editors/fields/RichTextEditor.tsx` (TipTap), `ImageField`, `VideoField`, `AudioField`, `VttField` | M |

- **Összesítve: M.** Új függőségek: `@tiptap/react` + starter-kit (MIT), `dompurify` (ha még
  nincs). A mezőwidgetek a `SemanticsForm` része — ezért ez a csomag **minden más típus előfeltétele**.
- **Prioritás: P1** — ezek nélkül egyetlen konténer (Column, Book, CP, Accordion) sem fut natívan.

---

## 10. Nyitott kérdések / edge case-ek

- **Markdown vs. HTML:** a CONTENT missionök markdownban vannak, a H5P szöveg HTML. Hosszú távon
  a CONTENT mission is lehetne egy AdvancedText-missziós H5P — de a meglévő `ContentMissionView`
  (lapozás, `MarkdownContent`) marad; csak a stílust osztják meg. Migráció nem cél.
- AdvancedText `font` színek: a CKEditor tetszőleges hex színt enged — kontraszt-ellenőrzés
  mindhárom témán, ha nem megfelelő → a legközelebbi token, különben eldobjuk (exportkor az
  eredeti marad a `content.json`-ban, mert csak megjelenítéskor képezünk).
- Panopto és egyéb providerek: csak link-kártya, amíg nincs igény.
- Nagy videók tárolása/streamelése: backend-oldali limit és esetleg HLS-transzkódolás — külön
  döntés (a `.h5p` export fájlmérete is nő).
- `H5P.Audio` pontos semantics-e: a repót le kell tölteni a `docs/reference/h5p/content-types/` alá.
