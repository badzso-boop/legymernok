# 74 — Personality Quiz (`H5P.PersonalityQuiz` 1.0)

> Repo: `LumeniaAS/h5p-personality-quiz` (`docs/reference/h5p/content-types/h5p-personality-quiz/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **M** · Prioritás: **P3**

> **Javaslat: kihagyható** a tananyagban, mert nincs helyes válasz és nem mér tudást. Egyetlen értelmes használat: onboarding („Melyik mérnöki irány illik hozzád? — Elektro / Gépész / Szoftver / Űrtechnika”), amely után a platform csillagrendszert ajánl. Ezt később saját onboarding-funkcióként érdemes megírni, nem H5P-ként.

## Adatmodell (röviden)
`titleScreen.*`, `resultScreen.animation` (`none` / `fade-in` / `wheel`), `personalities[]` (`name`, `description`, `image`),
`questions[]` (`text`, `image`, `answers[]`, ahol az `answers[].personality` egy személyiség **nevére** hivatkozó szöveg, nem id-re: átnevezéskor törik).

## Ha mégis kell
- Lejátszó: kérdésenként `ChoiceTile` lista, a választás azonnal továbblép (nincs Ellenőrzés gomb). Az eredmény a legtöbb szavazatot kapott személyiség. Holtversenynél a hivatalos lejátszó viselkedését a forrásból kell ellenőrizni.
- A `wheel` eredmény-animáció helyett Space témán „radar-pásztázás”, amely a kiválasztott profilon áll meg; `prefers-reduced-motion` esetén azonnal megjelenik az eredmény.
- A `buttonColor` és `progressbarColor` mezőket figyelmen kívül hagyjuk, helyettük a téma-tokenek érvényesek.
- Pontozás nincs; `completed` = eredmény megjelent.
- Szerkesztő: a válaszokhoz a személyiséget legördülőből lehet választani, átnevezéskor a hivatkozások automatikusan frissülnek.
