# Történetes tanulás — elágazó történet lejátszó (#78)

**Cél:** a gyerek egy történet szereplőjeként tanul: dönt, látja a döntése következményét, és közben ért meg egy
jelenséget. Az első tartalom: [„A szag nyomában”](stories/a-szag-nyomaban.md).

**Megoldás:** natív `H5P.BranchingScenario` lejátszó a meglévő H5P-alapokra. A teljes UI-terv (szerkesztővel):
[`h5p-design/34-branching-scenario.md`](h5p-design/34-branching-scenario.md). Ez a dokumentum az **első,
szűkített változatot** írja le.

---

## 1. Miért így?

- **Nem kell új missziótípus, migráció vagy végpont.** A `H5P` misszió, a `h5p_sessions` tábla és a `/play`,
  `/steps`, `/attempts` végpontok elegendők; a villámkvíz (`SingleChoiceSetScorer`) ugyanezt a lépésenkénti
  mintát használja.
- **Szabványos formátum:** a történet `.h5p`-ként importálható és exportálható.
- **A szerver vezeti a történetet.** A kliens egyszerre csak az aktuális jelenetet kapja meg, így a folytatás
  és a befejezések nem olvashatók ki a hálózati forgalomból.

## 2. Hatókör

| Első változat | Később, ha a történet beválik |
|---|---|
| lejátszó, mobil és desktop | grafikus szerkesztő (34-es terv, 7. fejezet) |
| `H5P.AdvancedText`, `H5P.Image`, `H5P.BranchingQuestion` jelenetek | videó, Image Hotspots, Interactive Video, Course Presentation |
| mindhárom pontozási mód (gyermek-pontok nélkül) | gyermek-feladatok pontjai |
| tartalom betöltése `.h5p` importtal | „felfedezett befejezések: 2/3” jelvény |

Nem támogatott gyermek-típusnál az import és a mentés érthető hibaüzenettel elutasítja a tartalmat. Ezzel a típus
a hivatalos lejátszón (fallback) sem futtatható tovább; ez ma nem érint tartalmat, mert élesben nincs telepített
H5P-library.

---

## 3. Backend

### 3.1 `BranchingScenarioScorer` (`usesSession() = true`)

A tartalom a `content.branchingScenario` kulcs alatt van. A csomópont azonosítója a `content[]` index.

**Munkamenet-állapot** (`h5p_sessions.state`; a `contentHash`-t a `H5PPlayService` teszi hozzá):

```json
{ "path": [ { "node": 0 }, { "node": 1, "alternative": 1 } ], "current": 3, "ended": false }
```

**Lépések** (`POST /steps`):

| `step` | Mikor érvényes | Hatás |
|---|---|---|
| `{"action":"proceed","node":0}` | tartalom-jelenet | a `nextContentId`-re lép |
| `{"action":"choose","node":1,"alternative":2}` | kérdés-jelenet | az alternatíva `nextContentId`-jére lép |
| `{"action":"back","node":3}` | ha a jelenet engedi a visszalépést | az előző jelenetre lép |
| `{"action":"lastDecision"}` | befejezésnél, beküldés előtt | visszaáll az út utolsó kérdésére |
| `{"action":"restart"}` | bármikor | üres út, 0. jelenet |

- A `node` mezőnek egyeznie kell az aktuális jelenettel, különben 400. Ez védi ki a dupla kattintást és a két
  fülön futó játékot; a lejátszó ilyenkor újratölti az állást (`onRestart`, mint a villámkvíznél).
- A válasz a következő jelenet megtisztított tartalma, vagy a befejezés (cím, szöveg, kép, pont, max. pont), és ha
  van, a választáshoz tartozó köztes visszajelzés.
- Az út hossza legfeljebb 500 lépés (a hurkok miatt kell korlát), utána csak `restart` megy (és `back`, ahol a jelenet engedi).
- `lastDecision` és `restart` a hivatalos lejátszó viselkedésének bővítése, a `content.json`-t nem érinti.

**Beküldés után** a `H5PPlayService.submit` törli a munkamenetet, ezért `lastDecision` már nem hívható: onnantól
csak a teljes újrakezdés marad (`onRestart` → új `/play`).

**Megtisztítás:** a `/play` válasza csak a kezdőképernyőt, a jelenlegi jelenetet és a feliratokat tartalmazza. Ha a
munkamenet már befejezésnél tart (`ended`), a jelenet helyett a befejezést küldi, ponttal és maximummal együtt.
A kimenet engedélylistával, **új objektumként** épül; a villámkvíz `deepCopy` + felülírás mintája itt a teljes
`content[]`-et és az `endScreens`-t kiadná. A jelenet a `sanitizeForPlayer(content, state)` eredményében van, mert
előnézetnél a szolgáltatás nem hívja a `sessionView`-t. A `scoreSession` `feedback` mezője `null`.
Kérdésnél csak az alternatívák `text` mezője megy ki, a `nextContentId`, a `feedback` és a pontszám nem. Ha a
`randomizeBranchingQuestions` be van kapcsolva, a kevert sorrend a munkamenetben tárolódik.

**Médiafájlok:** a `/media` nem nézi a munkamenetet, tehát aki ismeri egy későbbi jelenet képének nevét, lekérheti.
Az első tartalomnál ezért a fájlnevek ne legyenek kitalálhatók (véletlen név, nem `j17.png`).

**Előnézet** (`mission:start` nélkül): a kezdőképernyő és a 0. jelenet látszik, továbblépni nem lehet.

### 3.2 Pontozás

A hivatalos [`scoring.js`](https://github.com/h5p/h5p-branching-scenario/blob/master/src/scripts/scoring.js) szerint:

| Mód | Pont | Maximum | `passed` |
|---|---|---|---|
| `static-end-score` | az elért befejezés pontja | a legmagasabb pontú **elérhető** befejezés | pont = maximum |
| `dynamic-score` | a **bejárt úton** választott alternatívák és jelenetek pontja | a **bejárt út** kérdéseinek elérhető maximuma | pont = maximum, és a maximum nem 0 |
| `no-score` | 0 | 0 | bármely befejezés elérése |

- **Eltérés a hivatalostól:** az elérhetetlen befejezést a hivatalos lejátszó is beszámítja a maximumba. Nálunk
  attól teljesíthetetlen lenne a misszió, ezért kihagyjuk.
- A pont mindig az aktuális útból számolódik; visszalépésnél a levágott ág pontja elvész. Hurokban egy jelenet
  egyszer számít, az utolsó választással.
- `scoreSession` csak `ended = true` mellett fut le, különben 400.
- „A szag nyomában” `static-end-score` módú: a misszió a 3 pontos befejezéssel teljesül. A `lastDecision` miatt
  ehhez nem kell az egész történetet újrajátszani.

### 3.3 Validáció (`validateContent`, mentéskor és importkor)

Elutasítjuk, ha:
- nincs jelenet, vagy 200-nál több van;
- a jelenet típusa nem támogatott;
- egy `nextContentId` nem egész szám, vagy nem létező jelenetre mutat (negatív = befejezés, hiányzó = `-1`,
  a hivatalos lejátszóval egyezően);
- egy kérdésnek kettőnél kevesebb alternatívája van, vagy üres egy alternatíva szövege;
- egy elérhető jelenetből **nem vezet út befejezéshez** (végtelen hurok, a misszió teljesíthetetlen lenne);
- egy befejezéshez nincs se saját `feedback`, se alapértelmezett `endScreens[0]`;
- `static-end-score` mellett minden elérhető befejezés 0 pontos;
- `dynamic-score` mellett nincs olyan út, amely végig a legtöbb pontot érő döntésekkel, pontot szerezve befejezéshez
  vezet (a misszió teljesíthetetlen lenne);
- egy kép-jelenet fájlneve hiányzik vagy nem engedélyezett típusú.

Elérhetetlen jelenet nem hiba, legfeljebb a későbbi szerkesztő figyelmeztet rá.

### 3.4 Érintett fájlok

| Fájl | Változás |
|---|---|
| `service/h5p/H5PNativeTypeRegistry.java` | `H5P.BranchingScenario` → 1.11 |
| `service/h5p/scoring/BranchingScenarioScorer.java` | új |
| `service/h5p/scoring/BranchingGraph.java` | új: élek, elérhetőség, „minden jelenetből van kiút” |

---

## 4. Frontend

| Fájl | Szerep |
|---|---|
| `players/BranchingScenarioPlayer.tsx` | kezdőképernyő → jelenet → befejezés; az állást a szervertől kapja |
| `players/index.ts`, `players/typeLabels.ts`, i18n (hu, en) | regisztráció, feliratok |
| `types/h5p.ts` | jelenet, befejezés és lépés típusai |

- **Jelenet:** `TaskCard` + `H5PRichText`, képnél `H5PMediaImage`. **Döntés:** `ChoiceTile` lista; a koppintás azonnal
  továbbvisz. A csempéken nincs zöld/piros jelölés, mert a döntésnek következménye van, nem osztályzata.
- **Gombok** a közös `MissionPlayerActions` sávban: „Tovább”, illetve „Vissza”, ha a tartalom engedi.
- **Befejezés:** cím, szöveg, elért pont. Maximális pontnál (és pontozás nélküli történetnél) a beküldés automatikus,
  utána „Tovább” és „Újrakezdés” látszik. Alacsonyabb pontnál **beküldés előtt** a kadét választ: „Vissza az utolsó
  döntéshez” vagy „Befejezés” (beküldi a mostani eredményt, utána már csak újrakezdeni lehet).
- **Képek:** a `startScreenImage`, az `endScreenImage` és a `feedback.image` puszta `{path, …}` objektum, a
  `H5PMediaImage` viszont `{library, params.file}` alakot vár, és mást szó nélkül kihagy. A lejátszó ezeket becsomagolja.
- **Félbehagyás:** a munkamenet megmarad, a `/play` ugyanahhoz a jelenethez tér vissza.
- **Haladás:** csak a megtett lépések száma látszik; „x/N” nem lehet, mert az út hossza a döntésektől függ.
- **Akadálymentesség:** jelenetváltáskor a fókusz az új jelenet címére kerül, `aria-live` bejelentéssel;
  az 1–9 billentyű választ; `prefers-reduced-motion` mellett nincs csúszó animáció; 360 px szélességen nincs
  vízszintes görgetés.

Az `AdvancedText` jelenet címe a H5P `metadata.title` mezőjéből jön, ha a `showContentTitle` be van kapcsolva.

---

## 5. Tesztek

- **`BranchingGraph`:** hurok kijárattal és anélkül, összefutó ágak, elérhetetlen jelenet, hibás index.
- **`BranchingScenarioScorer`:** minden lépés; rossz `node` → 400; befejezés előtti beküldés → 400;
  `lastDecision` után új pont, beküldés után 400; elérhetetlen befejezés nem számít a maximumba;
  `/play` befejezett állapotban; mindhárom pontozási mód, a dinamikus maximum a bejárt útra.
- **Szivárgás-teszt:** a `/play` és a `/steps` válaszában nincs `nextContentId`, `endScreenScore`, és nincs benne
  más jelenet szövege.
- **Vitest:** döntés, köztes visszajelzés, befejezés, visszalépés, folytatás félbehagyás után, 400-as válasz kezelése.
- **Tartalom-teszt:** „A szag nyomában” `content.json`-ja átmegy a validáción, és mindhárom befejezés elérhető.
- **E2E:** egy végigjátszás mobil nézetben.

## 6. PR-bontás

| PR | Tartalom | Kész, ha |
|---|---|---|
| **A** (ez) | forgatókönyv + terv | jóváhagyott szöveg |
| **B** | backend: scorer, gráf, validáció, tesztek | a teljes történet végigjátszható a `/steps` végponton |
| **C** | frontend lejátszó, i18n, Vitest, E2E | mobilon és desktopon végigjátszható |
| **D** | „A szag nyomában” `.h5p` csomag, képek | importálva, élesben kipróbálva |

A `h5p_missions` flag élesben be van kapcsolva, de új tartalom nélkül a B és a C a kadétoknak nem látszik.

## 7. Nyitott kérdések

1. **Hol jelenjen meg?** A Navigátor Akadémia felülete még nem készült el. Javaslat: a pilothoz egy „Biológia”
   csillagrendszer a mai felületen, később áttehető az Akadémiába.
2. **Lektor:** ki nézi át a biológiai szöveget publikálás előtt?
3. **Képek:** rajzolt vagy generált? SVG nem tölthető fel (biztonsági okból tiltott), PNG vagy WebP kell.
4. **Második történet:** a génmódosítás. Az első történet vége ezt vezeti fel (az élesztőbe extra ATF1-példányokat
   építettek). Valós alapja van: a több ATF1-példányt hordozó élesztő
   [több acetát-észtert termelt](https://doi.org/10.1128/aem.60.8.2786-2792.1994), mint a kontroll (Fujii és
   mtsai, 1994).
