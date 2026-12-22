<!-- Forrás: https://docs.moodle.org/501/en/Drag_and_drop_onto_image_question_type · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Drag and drop onto image question type

## How to create a question

Students drag words and/or images from a list onto predefined drop zones on a background image.

- **Name:** for the question bank; not shown to students.
- **Question text:** in the text editor.
- **Preview:** upload the **background image** (shown below the upload box).
- **Draggable items:**
  - **Type:** "draggable image" or "draggable text" (mixable).
  - Image max 150×100 px (larger scaled on import); each image gets a text **descriptor**; replace by uploading another file.
  - Text formatting: `<sub>`, `<sup>`, `<b>`, `<i>`, `<em>`, `<strong>`, `<br/>`.
  - **Group:** colour-coded; items only drop onto zones of the same group colour.
  - **Unlimited:** item usable in several zones.
- **Drop zones:**
  - For each zone choose which draggable item belongs there; "Refresh preview".
  - Optional transparent drop zones; items snap to nearby zones.
  - Coordinates filled automatically by dragging items to their position on the preview image.

### Example one

- "Climb the Moodle ladder" (based on the Pedagogy page): staircase background, stage texts as draggable text (no groups/unlimited), assign each zone, drag texts onto steps in preview, save.

### Example two

- Map of Europe: capitals as draggable text (Group 2), flags as draggable images (Group 1); zones of different groups shown in different colours; position and save.

## Scoring and feedback

- All zones equally weighted; only correctly filled zones score; no penalty for wrong placements.
- Combined feedback visibility depends on the quiz's Specific feedback review setting.
- **Penalty for each incorrect try:** reduced mark from 2nd try (~0.6667 on 2nd, ~0.3333 on 3rd in the example).
- Interactive with multiple tries: mark reduced by penalty each try; a correct choice made early and kept earns credit.
- **Hints:** any number; 3 tries = 2 hints; when exhausted, question ends, general feedback, score.
- **Clear incorrect responses** on "Try again".
- **Show the number of correct responses** in feedback.

## Accessibility

- Keyboard accessible (Tab between zones, Space cycles choices) but not accessible to visually impaired users.

## Example (muscles in anatomy)

- Forum example of anatomy labelling: default styling looks untidy; extra CSS (Site admin > Appearance > Additional HTML > "When BODY is opened") removes zone/marker borders and backgrounds and uses a small Arial font to look like diagram legends.
- To keep correct answers in place between tries: Multiple tries section → Hint 1 → tick "Clear incorrect responses".

## See also

- Originally a UK Open University contributed plugin, now core.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Pedagogy
- https://docs.moodle.org/dev/CSS
