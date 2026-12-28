# „A szag nyomában” — forgatókönyv (#78, 1. történet)

> Elágazó történet a szaglásról. Formátum: `H5P.BranchingScenario`, a lejátszó terve:
> [`../story_learning.md`](../story_learning.md). A jelenetek száma (J0, J1, …) megegyezik a
> `content[]` tömb indexével, tehát a szöveg egy az egyben átvihető a `content.json`-ba.

| | |
|---|---|
| **Korosztály** | 10–14 év (feltevés, pilotban ellenőrizendő) |
| **Terjedelem** | 20 szöveges jelenet és kérdés + 2 képes jelenet (20, 21), 3 befejezés; a legrövidebb út kb. 13–15 jelenet (kb. 500 szó) |
| **Forrás** | `h5p-stories/a-szag-nyomaban/`; csomagolás: `python h5p-stories/build.py a-szag-nyomaban` |
| **Előismeret** | nem kell; a „gén” és a „receptor” a történetben kap magyarázatot |
| **Pontozás** | `static-end-score`: a befejezés adja a pontot (max. 3) |

**Mit visz magával a gyerek?**

1. A szag: molekulák, amelyek az orrban receptorokhoz kötődnek. A receptor jelet indít az agy felé.
2. A receptorok receptje a génjeinkben van. Az embernek nagyjából 400 működő szaglóreceptor-génje van.
3. Egy szagot nem egy receptor azonosít, hanem több receptor együttes **mintázata**.
4. Az orr jó nyomozó, de rossz biztonsági műszer: hozzászokik a szagokhoz, és van gáz, amit nem érez.

**Szereplők:** *te* (a kadét), *Luca* (fedélzeti mérnök), *Bit* (a robotod, ő kezeli a műszereket).

**Hangnem:** rossz döntésnél nincs „HIBÁS!” felirat. A döntésnek következménye van, a történet megmutatja,
miért nem vált be, és visszavisz a döntéshez.

---

## Jelenetek

### J0 · szöveg · Banánszag hajnalban
Hajnali 5:40. A *Hajnalcsillag* űrhajó csendben száguld két bolygó között.

Arra ébredsz, hogy **banánszag** van. Erős, édes, összetéveszthetetlen.

Csak egy baj van vele: a hajón hetek óta nincs banán.

→ J1

### J1 · kérdés · Mit teszel először?
- A) Megkérem Bitet, hogy mérje meg a levegőt → J2
- B) Elindulok az orrom után → J3
- C) Visszafekszem, a banánszag nem bánt senkit → J4

### J2 · szöveg · A sárga lámpa
Bit megpörgeti a szenzorait. A kijelzőn a zöld lámpa helyett **sárga** ég.

„Szén-dioxid. Több van belőle, mint szokott” – mondja. – „Még nem veszélyes, de emelkedik.”

Közben odaér Luca, a fülkeszomszédod, és ő is szimatol. Csak a banánt érzitek. Persze: **a szén-dioxidnak nincs szaga.** Valami történik a
hajón, és az orrotok csak a felét veszi észre.

→ J5

### J3 · szöveg · Hova tűnt a szag?
A folyosón erősödik a szag. Jobbra, balra, megint jobbra… aztán pár perc múlva mintha elvágták volna.

Szembejön Luca, és fintorog: „Fúj, mi ez a tömény banán?”

Ő érzi, te már nem. A szag nem tűnt el: **az orrod szokott hozzá.** Bit közben halkan pittyeg: „A levegőben
a szén-dioxid is több a szokásosnál. Annak nincs szaga, azt egyikőtök sem érezheti.”

→ J5

### J4 · szöveg · Rossz ébresztő
Egy óra múlva Luca ráz fel. Fáj a fejed.

„Kelj fel! Emelkedik a szén-dioxid a levegőben, attól is fájhat a fejed. Nem érezted, mert **nincs szaga**.
Csak ezt a fura banánszagot érezni mindenhol.”

Két rejtély egyszerre: egy szag, aminek nem kéne itt lennie, és egy gáz, amit nem lehet kiszagolni.

→ J5

### J5 · szöveg · Utazás az orrodba
„Ha tudjuk, *mi* ez a szag, tudjuk, *honnan* jön” – mondja Bit, és kivetít egy képet: az orrod belseje, óriásira
nagyítva.

Egy apró, lebegő valami sodródik befelé a levegővel. Egy **molekula**: olyan parányi, hogy szabad szemmel
nem láthatod. A neve izoamil-acetát, ez adja a banán jellegzetes illatát.

A molekula leér egy nedves, nyálkás felületre. Ott szaglósejtek milliói várják.

→ 20 (kép: „Az orrod belseje”) → J6

### J6 · kérdés · Honnan tudja az orrod, hogy megérkezett?
- A) A molekula rákapcsolódik egy receptorra, és az jelet indít → J8
- B) A molekula továbbrepül egyenesen az agyadba → J7
- C) A molekula megszínezi az orrod belsejét → J7

### J7 · szöveg · Nézzük meg lassítva
Bit visszatekeri a felvételt.

A molekula nem utazik tovább, és semmit sem színez be. Megáll egy sejt felszínén, egy különleges formájú
„fogadóhelynél”. Ez a **receptor**. Amikor a molekula rákapcsolódik, a sejt felélénkül, mint amikor
megnyomnak egy csengőt.

Az agyadba nem a molekula jut el, hanem a csengetés: egy **elektromos jel**.

→ J6

### J8 · szöveg · Négyszáz recept
Csing! A receptor jelez, a sejt elektromos jelet küld az agyad felé.

„És honnan tudja a tested, hogyan kell receptort építeni?” – kérdezed.

„Recept alapján” – feleli Bit. – „A **gén** olyan, mint egy recept a sejtjeidben. Neked nagyjából **400
működő szaglóreceptor-gén** jutott. Minden szaglósejt kiválaszt közülük egyet, és csak azt a
receptorfajtát építi meg.”

→ J9

### J9 · kérdés · 400-féle receptor, mégis sokkal több szagot különböztetsz meg. Hogyan?
- A) Több receptor jelez egyszerre, és az agyam a mintázatot ismeri fel → J11
- B) Minden szagnak saját receptora van, csak még nem találták meg mindet → J10
- C) Az agyam csak a leghangosabb receptorra figyel → J10

### J10 · szöveg · Gondolj a zongorára
Bit leüt egy billentyűt egy képzeletbeli zongorán. Aztán hármat egyszerre.

„Ha minden dallamhoz külön billentyű kellene, hamar elfogynának. De ugyanazokból a billentyűkből rengeteg
**akkordot** lehet összerakni.”

Egy receptor több hasonló molekulára is jelezhet, és egy molekula több receptort is megszólaltathat.

→ J9

### J11 · szöveg · A szagok akkordjai
Pontosan! A szag olyan, mint egy **akkord**: az számít, mely receptorok szólnak *együtt*.

Bit három mintát tárol. Az egyszerűség kedvéért csak öt receptort figyel:

- **Banán:** 1, 3, 4
- **Élesztő** (kelt tészta): 2, 5
- **Ragasztó:** 1, 4, 5

„Most pedig megmérem a folyosó levegőjét…”

→ 21 (kép: „Bit szagtára”) → J12

### J12 · kérdés · A folyosón mind az öt receptor jelez: 1, 2, 3, 4, 5. Melyik két szag keveredik?
A kérdés alatt a három minta is látszik, mert innen nem lehet visszalapozni a táblázathoz.

- A) Banán és élesztő → J14
- B) Banán és ragasztó → J13
- C) Élesztő és ragasztó → J13

### J13 · szöveg · Hiányzik egy hang
Rakjátok egymás mellé a mintákat!

- Banán és ragasztó együtt: 1, 3, 4, 5. Ki hiányzik? A **2-es**.
- Élesztő és ragasztó együtt: 1, 2, 4, 5. Ki hiányzik? A **3-as**.

A folyosón viszont mind az öt jelzett.

→ J12

### J14 · szöveg · A tettes él!
Banán **és** élesztő! Luca a homlokára csap: „A labor! Ott nevelik az élesztőt a kenyérkísérlethez!”

Az élesztő apró, élő gomba. Van egy **ATF1** nevű génje: ez egy olyan enzim receptje, amellyel
izoamil-acetátot készít. Igen, ugyanazt a banánillatú molekulát!

Bit közbeszól: „Az élesztő erjedés közben **szén-dioxidot** is termel. Sokat.”

Egyszerre két rejtély oldódik meg. A labor ajtaja előtt álltok.

→ J15

### J15 · kérdés · „Én már alig érzem a banánt, biztos elmúlt” – mondja Luca. Mit teszel?
- A) Bemegyek, ha már nincs szag, nincs baj → J16
- B) Előbb megnézem a labor műszerét az ajtó melletti kijelzőn → J17
- C) Lezárom a labort, és szólok a kapitánynak, a többit bízzuk másra → VÉGE: Biztonságban, félig megoldva (2 pont)

### J16 · szöveg · Az orrod becsapott
Két lépés után szédülni kezdesz. Bit karja elkap, és kihúz a folyosóra. Az ajtó becsukódik.

„A szag nem múlt el” – mondja Bit. – „Csak megszoktátok. A szén-dioxidot pedig sosem éreztétek.”

→ VÉGE: Megoldva, de szerencséd volt (1 pont)

### J17 · szöveg · Piros
A kijelzőn **piros** lámpa ég: a laborban nagyon sok a szén-dioxid.

Luca elsápad. „Pedig én már semmit sem éreztem…”

„Az orr hozzászokik” – feleled. – „A műszer nem.”

→ J18

### J18 · kérdés · Hogyan tovább?
- A) Kintről bekapcsoljuk az elszívást, és megvárjuk, amíg a műszer zöldre vált → VÉGE: Rejtély megoldva! (3 pont)
- B) Porszűrő maszkban gyorsan beszaladok → J19
- C) Befújunk egy kis légfrissítőt → J19

### J19 · szöveg · Ez most nem segít
Bit megrázza a fejét.

„A porszűrő maszk a **porszemeket** fogja meg. A szén-dioxid gáz, simán átjut rajta. A légfrissítő pedig csak
**új szagot** tesz a régi mellé, a gáz közben ugyanúgy ott marad.”

A baj a levegővel van, tehát a levegőt kell kicserélni.

→ J18

---

## Befejezések

### Rejtély megoldva! (3 pont)
Az elszívó felzúg, a lámpa pirosról sárgára, majd zöldre vált. Most már bemehettek: az élesztős tartály fedele
félrecsúszott, onnan szökött ki minden. Luca rögzíti a fedelet.

**Amit ma megfejtettél:** a szag molekulákból áll, a receptoraid mintázatként ismerik fel, a receptorok receptje
pedig a génjeidben van. És azt is tudod, mikor kell az orrod helyett a műszernek hinned.

*Az élesztő naplójában találsz egy furcsa bejegyzést: „ATF1 – extra példányok beépítve.” Valaki átírta a receptet?
Folytatása következik…*

### Biztonságban, félig megoldva (2 pont)
Jól tetted, hogy szóltál: így senkinek nem esett baja. A kapitány intézi a többit.

De vajon mennyi szén-dioxid volt a laborban, és hogyan lehet biztonságosan megszabadulni tőle? Menj vissza az
ajtóhoz, és derítsd ki!

### Megoldva, de szerencséd volt (1 pont)
Jó helyen jártál: a banánszag és a szén-dioxid is a laborból jön. De ha Bit nincs ott, nagy baj is lehetett volna.

**Ha már nem érzel egy szagot, az nem jelenti azt, hogy elmúlt.** Menj vissza az ajtóhoz, és nézd meg, mit tehettél
volna másképp!

---

## Tények és források

| Állítás | Hol | Forrás |
|---|---|---|
| Az embernek kb. 400 működő szaglóreceptor-génje van (az elemzés 388-at talált) | J8 | [Evolution of olfactory receptor genes in the human genome (2003)](https://pubmed.ncbi.nlm.nih.gov/14507991/) |
| Egy szaglósejt egyetlen fajta receptort készít; a jelek mintázattá állnak össze | J8, J9 | [Orvosi Nobel-díj 2004, sajtóközlemény (Axel, Buck)](https://www.nobelprize.org/prizes/medicine/2004/press-release/) |
| Egy receptor több molekulát ismer fel, egy molekulát több receptor; a kombináció azonosít | J10, J11 | [Malnic és mtsai, 1999](https://pubmed.ncbi.nlm.nih.gov/10089886/) |
| Az izoamil-acetát banánillatú, az élesztőben az ATF1 (és az ATF2) génről készülő enzim állítja elő | J5, J14 | [PMC194970](https://pmc.ncbi.nlm.nih.gov/articles/PMC194970), [PMC91891](https://pmc.ncbi.nlm.nih.gov/articles/PMC91891) |
| Az orr percek alatt hozzászokhat egy szaghoz | J3, J16 | [Városigáz-szagosító vizsgálata: a résztvevők felénél kb. 2 perc](https://www.jstage.jst.go.jp/article/jao/43/1/43_45/_article) |
| Veszélyes gázt nem szabad szag alapján megítélni | J15–J17 | [AIChE biztonsági lap](https://aiche.org/sites/default/files/cep/20210919.pdf) |
| A szén-dioxid színtelen, szagtalan | J2–J4 | [NIOSH/CDC](https://www.cdc.gov/niosh/pel88/124-38.html) |
| Az erjedés zárt térben veszélyes mennyiségű szén-dioxidot termelhet | J14, J17 | [WorkSafeBC](https://www.worksafebc.com/en/resources/health-safety/risk-advisory/confined-spaces-in-craft-brewing) |
| Emelkedett szén-dioxid az űrállomáson fejfájással jár együtt | J4 | [NASA OCHMO-TB-004](https://www.nasa.gov/wp-content/uploads/2023/12/ochmo-tb-004-carbon-dioxide.pdf) |

A források nagy részét keresési kivonatból ellenőriztük, nem a teljes cikkekből. **Publikálás előtt egy
biológiatanár vagy szakember nézze át a szöveget.**

### Tudatos egyszerűsítések
- A receptorok száma (1–5) és a három szagminta **kitalált**, szemléltetésre való.
- Két szag keveréke a valóságban nem a minták puszta összege: a molekulák egymás hatását gyengíthetik is.
- Az érett banán illatát sok molekula adja, az izoamil-acetát csak a legjellegzetesebb.
- A „recept” hasonlat a gén és a fehérje kapcsolatára való, a szabályozásról nem beszél.
- A zöld/sárga/piros szintek nem valós határértékek.

### Beszélgetésindítók tanároknak
1. Mikor bíznál jobban az orrodban, és mikor a műszerben?
2. Miért nem veszed észre a saját lakásod szagát, a vendég viszont igen?
3. Miért adnak szagosító anyagot a földgázhoz, és miért nem elég mégsem az orrunkra hagyatkozni?

---

## Képek (saját SVG-rajzok, a csomagban PNG-ként)

| Jelenet | Kép | Alternatív szöveg |
|---|---|---|
| kezdőképernyő | sötét hálófülke, sárgás illatcsík úszik be az ajtón | Hálófülke egy űrhajón, az ajtón sárga illatcsík kígyózik be |
| 20 (J5 után) | az orrüreg nagyítva, a molekula a szaglósejtek felett | Rajz az orr belsejéről: egy molekula lebeg a szaglósejtek felett |
| 21 (J11 után) | öt számozott lámpa, három minta (a számok jelölnek, nem a színek) | Banán: 1, 3, 4. Élesztő: 2, 5. Ragasztó: 1, 4, 5. |
| 3 pontos befejezés | Bit, a lefedett tartály és a zöld műszer | lásd `content.json` |
