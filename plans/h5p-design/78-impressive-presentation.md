# 78 — Impressive Presentation (`H5P.ImpressPresentation` 1.3, ALPHA)

> Repo: `h5p/h5p-impressive-presentation` (`docs/reference/h5p/content-types/h5p-impressive-presentation/`) · Hivatkozás: `00-alapok.md` ·
> Méret: **L** · Prioritás: **P3**

> **Javaslat: kihagyható.** Ez egy alfa állapotú, impress.js-alapú 3D-s „Prezi-szerű” prezentáció. A h5p.org listáján szerepel, de a **Hub API nem kínálja** (a Hub-cache nem tartalmazza), ezért Moodle-ben sem telepíthető a Hubról. A Course Presentation (`40-course-presentation.md`) ugyanazt a tartalmat reszponzívabban és akadálymentesebben adja.

## Adatmodell (röviden)
`viewsGroup.views[]`: mindegyik nézethez egy `action` (`AdvancedText` / `MarkTheWords` / `SingleChoiceSet` / `Blanks`), egy `positioning` (`x/y/z`, `rotateX/Y/Z`, `centerText`),
egy `backgroundGroup` és egy `ordering` (`includeInPath`, `uniqueId`) tartozik. Emellett `viewsGroup.perspectiveRatio` és `route`.

## Megjegyzés
A 3D-s kameramozgás mobilon szédítő, és `prefers-reduced-motion` mellett értelmét veszti. Importált tartalomnál a natív megoldás az, hogy a `views[]` a `route` sorrendjében egyszerű diasorként jelenik meg a `StepNavigator`-ral, a 3D-pozíciókat pedig figyelmen kívül hagyjuk.
