<!-- Forrás: https://docs.moodle.org/501/en/GIFT_format · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# GIFT format

Plain-text format for multiple-choice, true-false, short answer, matching, missing word, numerical, essay and description questions; importable into Moodle and exportable from question banks.

## General instructions

- At least one blank line between questions. Question text first; answers in `{ }`; `=` correct, `~` wrong; `#` feedback; `//` comment (not imported); weights `%50%`.

### UTF-8 encoding

- Save as UTF-8 (ANSI only without special characters; "Unicode" = UTF-16 fails).

### Format symbols

| Symbol | Meaning |
|---|---|
| `//` | comment to end of line |
| `::title::` | question title (optional; otherwise the text becomes the title) |
| `[html]` `[moodle]` `[plain]` `[markdown]` | text format of the question text |
| `{` | start of answers (no answers → description) |
| `{T}` `{F}` `{TRUE}` `{FALSE}` | true/false |
| `=` / `~` | correct / wrong answer |
| `=item -> match` | matching pair |
| `#feedback` | feedback for the preceding answer |
| `####general feedback` | general feedback |
| `{#` | start of numeric answers |
| `answer:tolerance` | number ± tolerance |
| `low..high` | numeric range |
| `=%n%answer:tolerance` | n% credit for one of several numeric ranges |
| `}` | end of answers |
| `\` | escape `~ = # { } :` |
| `\n` | newline in question text |

### Format symbols explained

- Anatomy: optional `//` comment line, optional `::title::`, question text, `{answers}` (curly braces, not parentheses), per-answer `#` feedback, blank line after `}`. Titles help organise lists; avoid identical titles.

## Question format examples

### Multiple choice

`Capital of France? {=Paris ~Lyon ~Marseille ~Nice}` — can be split across lines with `#` feedback per answer.

### Multiple choice with multiple right answers

- Partial weights (e.g. `~%50%A ~%50%B ~%-100%C`) → checkboxes; negative weights penalise wrong options.

### True-false

`::Sun::The sun rises in the east.{T}`

### Short answer

`Two plus two equals {=four =4}` — all answers `=`, no `~`; a single answer may omit `=` if not confusable with T/F.

### Matching

`Match each animal to its sound. { =Cat -> Meow =Dog -> Woof =Cow -> Moo }` — at least 3 pairs; no feedback or weights.

### Missing word

`Water boils at {~50 =100 ~200} degrees Celsius.` — answers placed where the blank appears (any question type can use this form).

### Numerical questions

- `{#1822:5}` → 1817–1827; `{#3.14159:0.0005}`; range `{#3.141..3.142}`; multiple with partial credit `{# =1822:0 =%50%1822:2 }`. No tolerance → 0. Check boundary values.

### Essay

`Question text {}` — nothing between the braces.

### Description

- Text only, no answer part (instructions before a group of questions).

## Options

### Line Comments

- Lines starting with `//` skipped. Export adds comments with ID and tags, e.g. `// [id:123] [tag:basic]`, which are reimported.

### Question Name

- `::Name::Question text {answers}`; without a name the whole text is used.

### Feedback

- MC: shown for the chosen option; short answer: when that answer entered; true/false: one feedback for wrong, optional second for right (`{T#wrong fb#right fb}`); numeric: `#` after answer. General feedback via `####`.

### Percentage Answer Weights

- `~%50%half credit`; combinable with feedback; 5 decimals (one-third = `%33.33333%`). Import "Match grades" setting: error or round to nearest valid grade.

### Multiple Answers

- Several partial weights, none 100%; total ≤100% else error; negative weights stop "tick everything".

### Special Characters ~ = # { }

- Escape `~ = # { } :` with `\`; backslash removed on import; a literal backslash must be escaped too.

### HTML in answers

- Prefix the question with `[html]` so HTML is interpreted correctly.

### Specifying Categories

- `$CATEGORY: name` (blank line before/after) sets the category for following questions; nested via `tom/dick/harry`; missing ones created; literal slash = `//`; questions before the first modifier go to the import-screen category; "from file" option must be ticked. Exports show e.g. `$system$/...`.

### Making questions case sensitive

- Short answer is case-insensitive by default; admins can change `usecase` in `question/format/gift/format.php` (0 → 1) — unusual need.

## Hints and Tips

- Always use `::title::`; set text format with `[html]`/`[moodle]`/`[plain]`/`[markdown]`.
- Lesson import: correct → next page, wrong → same page; set Max attempts 1 to always move forward (message suppressed by blank/nbsp feedback).
- Escape `{ } = # ~` in TeX math, or search-replace before import.
- Convert T/F to MC: export and replace `(T)` with `(=True ~False)`.

## Tools that create or process GIFTs

- Excel cloze/GIFT generator, Word macros/templates, Excel sheets, LibreOffice/OpenOffice templates, online generator, parsers (Ruby, JavaScript PEG.js grammar + online validator, Python), Vim syntax, escaping tool.

## GIFT format with medias (images, sound...)

- Optional "GIFT with medias" plugin imports a ZIP with a GIFT file plus media files (same syntax).

## See also

- GIFT reference sheet PDF; Import and export FAQ; Aiken format; forum thread on GIFT tools.

## External links

- Online plain text → GIFT converter.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Question_bank
- https://docs.moodle.org/501/en/Adding_a_question_page
- https://docs.moodle.org/501/en/UTF-8
- https://docs.moodle.org/501/en/Converting_files_to_UTF-8
- https://docs.moodle.org/501/en/Formatting_text
- https://docs.moodle.org/501/en/Gift_with_medias_format
- https://docs.moodle.org/501/en/Import_and_export_FAQ
- https://docs.moodle.org/501/en/Aiken_Format
