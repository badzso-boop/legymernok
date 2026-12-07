<!-- Forrás: https://docs.moodle.org/501/en/Drag_and_drop_into_text_question_type · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Drag and drop into text question type

## How to create a question

- **Question name:** for the question bank; not shown to students.
- **Question text:** passage in the text editor; gaps marked as `[[1]]`, `[[2]]` … (number = choice number).
- **Choices:** the correct word/phrase in the box with the matching number; extra choices act as distractors.
- **Shuffle:** randomises the order of draggable choices.
- **Allowed formatting** in choices: sub, sup, b, i, em, strong.

### Groups

- Choices in the same group share a colour and can only be dropped into gaps of that colour (e.g. Group 1 verbs = white, Group 2 possessive adjectives = grey).
- **Unlimited:** a choice can be used in more than one gap.
- Drag boxes are single-line; for long phrases use short labels.

## Scoring and Feedback

- All gaps equally weighted; each correct gap earns its share (partial credit); wrong gaps earn nothing; no negative marking.
- Interactive with multiple tries: combined feedback after each try and at the end; the "show number of correct responses" option is controlled by the "Settings for multiple tries" section.
- **Penalty for each incorrect try:** available mark reduced from the 2nd try (example: ~2/3 on 2nd try, ~1/3 on 3rd).
- Multiple-tries marking: mark reduced by penalty each try; a choice correct when first selected keeps credit if left in place.
- **Hints** define the number of tries (3 tries = 2 hints); when exhausted, the question finishes, general feedback shows, score is computed.
- **Clear incorrect responses:** wrong choices removed on "Try again".
- **Show the number of correct responses:** adds the count to feedback.

## Accessibility

- Keyboard: Tab moves between gaps, Space cycles choices for the focused gap.

## Is there a wildcard for blanks to be empty?

- No built-in option; add a "blank-looking" drag item. Whitespace-only items are ignored, so use a non-breaking space (one click in TinyMCE, or the HTML entity).

## See also

- Developed by the UK Open University (formerly a contributed plugin, now core); YouTube demo video.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/TinyMCE_editor
- https://docs.moodle.org/501/en/Text_editor
