<!-- Forrás: https://docs.moodle.org/501/en/Drag_and_drop_markers_question_type · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Drag and drop markers question type

## How to create a question

- **Question name:** for the question bank; not shown to students.
- **Question text:** in the editor.
- **Preview > background image:** upload; images larger than 600×400 are shown at that max size; grid lines help positioning.
- **Markers:** text labels students drag onto the image.
- **Number** (per marker): how many times it can be used — default "Unlimited" (stays available); 1 = removed after use.
- **Drop zones > shape:** circle, polygon or rectangle.
- **Drop zones > Marker:** which marker is correct for that zone.
- **Positioning:** drag/resize zones with the mouse, or type coordinates (the "?" help icon next to each zone explains the coordinate format per shape; the page itself does not spell out the syntax).
- **Sizing advice:** make zones slightly larger than needed — better to accept a slightly-off answer than reject a correct one.
- Save and preview to check.
- Student note: the small circle at the marker's top-left is what must land inside the target area, not the whole marker.

### Using markers and drop zones more than once

- "Unlimited" markers can be reused; several markers can share one zone (example: Great Britain / UK / British Isles overlap).

### Creating polygons

- New polygon starts as a triangle; click it to show corner handles; Ctrl (Win) / Cmd (Mac) + click-drag a handle adds a new handle.

## Scoring and feedback

- All zones equally weighted; a zone scores only if a correct marker is in it; no negative marking for wrong zones.
- **Extra-marker penalty:** with n zones, n+m markers placed and p correct, score = p/(n+m).
- Interactive with multiple tries: mark reduced by the penalty factor each try; correct choices kept in place keep credit.
- Feedback options (per hint): *Show the number of correct responses*; *State which markers are incorrectly placed*; *Move incorrectly placed markers back to default start position below image* on "Try again".

## Accessibility

- Keyboard: Tab between markers, arrow keys to position. Not accessible to visually impaired users.

## See also

- Originally a UK Open University contributed plugin, now core; video tutorial linked.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Drag_and_drop_onto_image_question_type
