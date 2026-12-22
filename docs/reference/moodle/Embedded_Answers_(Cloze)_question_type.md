<!-- Forrás: https://docs.moodle.org/501/en/Embedded_Answers_(Cloze)_question_type · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Embedded Answers (Cloze) question type

A text passage (Moodle format) with embedded sub-questions: dropdowns, radio buttons, checkboxes, short-text or numerical inputs. Created by hand, with an editor plugin, or by import.

## Cloze Editor version for TinyMCE

- Graphical Cloze editor plugin for TinyMCE (Moodle 4.1+). Hot Potatoes can also produce Cloze-like questions, but Cloze is more flexible.

## Question set-up

1. Category.
2. Descriptive name.
3. Question text with embedded sub-questions (Moodle format).
4. Optional image (above text).
5. Default question grade.
6. Penalty factor.
7. Optional general feedback.
8. Editor "syntax check" to verify decoded sub-questions (can't catch errors that silently merge two sub-questions).
9. Save.

### Penalty factor

- Adaptive mode only: each wrong retry costs penalty × max grade (10 × 0.2 = 2). Applied per sub-question — only incorrect parts are penalised.

## Question rendering

- Short-answer/numerical inputs inline; width = longest answer + random extra, adapts to the response in review.
- Dropdowns size to the longest option.

## Format

Sub-question types:
- **SHORTANSWER / SA / MW** — short answer, case-insensitive.
- **SHORTANSWER_C / SAC / MWC** — case-sensitive.
- **NUMERICAL / NM** — numeric with tolerance.
- **MULTICHOICE / MC** — inline dropdown.
- **MULTICHOICE_V / MCV** — vertical radio buttons.
- **MULTICHOICE_H / MCH** — horizontal radio buttons.
- **MULTIRESPONSE / MR** — vertical checkboxes.
- **MULTIRESPONSE_H / MRH** — horizontal checkboxes.

### Shuffle sub questions

- Shuffled-answer variants (when shuffle is on): MULTICHOICE_S/MCS, MULTICHOICE_VS/MCVS, MULTICHOICE_HS/MCHS, MULTIRESPONSE_S/MRS, MULTIRESPONSE_HS/MRHS (since 3.0, MDL-38214).

Sub-question structure: `{` → optional weight → `:TYPE:` → answers separated by `~`; `=` = fully correct, `%NN%` = partial percentage; `#` starts feedback → `}`.

Example: `{1:SHORTANSWER:=Berlin} is the capital of Germany.`

Escaping/entry tips:
- In answers escape `}`, `#`, `~`, `/`, `"`, `\` with backslash.
- In feedback escape `~` and `}`; replace `"` with the HTML entity.
- `{` needs no escaping (helps TeX). Unicode look-alike characters can avoid escaping issues.
- Pasting into WYSIWYG can insert line breaks that break questions — use source/HTML mode.

### Examples

- **Example 1:** four dropdown MC items (city–state), feedback per option; short answer "capital of France" with `=Paris` 100%, `%50%Marseille`, catch-all `*`.
- **Example 2:** inline MC, SA and NM with partial credit; MCV/MCH layouts with manual numbering; SHORTANSWER_C where "MOODLE" = full, "moodle" = feedback only, "Moodle" = 50%; plain symbols like `www.moodle.org`, `:-)` fine; weights e.g. `{:MULTICHOICE:=Yes#Correct~No#...}`, `{3:NUMERICAL:=3:2}`.

## Detailed syntax explanations

1. Each sub-question in `{ }`.
2. Weight before the colon; omitted = 1 (`{:` works).
3. Type follows the colon.
4. REGEXP plugin sub-questions possible if installed.
5. MULTICHOICE and SHORTANSWER share syntax; only display differs.
6. Answer order irrelevant, except the catch-all wrong answer.
7. Correct: `=` or `%100%` (`=` reportedly unreliable with SHORTANSWER).
8. Wrong: nothing or `%0%`; negative (`%-25%`) deducts points — not supported in "Interactive with multiple tries".
9. Any 0–100% for partial credit.
10. Answers separated by `~`.
11. Feedback after `#` (optional).
12. Feedback/correct answers shown in a popup on icon click if review options allow; HTML allowed.
13. Catch-all wrong SHORTANSWER: `*` as last answer.
14. Avoid `%#`, `%~`, `%}`, `=#`, `=%`, `=}`, `~#`, `~%`, `~}` (empty answers / misparsing).

## Feedback

- For MULTICHOICE/MULTICHOICE_V feedback appears when clicking the green tick / red cross icon (older versions: hover).

## Images in multichoice questions

- Images allowed in choices of MCV, MCH, MR, MRH and shuffled variants; not in dropdowns (MC/MCS — `<option>` is text-only).
- Needs a fixed URL; insert `<img>` manually in HTML; width attribute scales proportionally.

## Equations in multichoice questions

- Not in dropdowns; MCV/MCH/MCVS/MCHS support LaTeX, MathML, AsciiMath (also in feedback). In LaTeX write `{`/`}` as HTML entities; prefer `\(`…`\)` delimiters.

## Dropdown choice titles

- Tooltips for MC/MCS options via a small JavaScript snippet (narrows wide dropdowns).

## Numerical Cloze questions

- Plain input; tolerance gives a range; decimal comma and scientific notation accepted; possible false positives (e.g. "50/1000" read as 50; fractions/percentages restricted since 1.8).
- Syntax: `{2:NUMERICAL:=23.8:0.1#...~%50%23.8:2#...}` — weight 2; 23.7–23.9 full credit; 21.8–25.8 half credit. Feedback may contain HTML. Broad catch-all ranges with `%0%` can give general feedback for out-of-range/zero/negative values. Pre-1.7 also allowed text answers like "NaN".

## All or nothing

1. **Negative points:** correct = full points, `%-100%` catch-all cancels the score on wrong answer (not in Interactive with multiple tries).
2. **Plugins:** Adaptive mode (all or nothing) / Deferred feedback (all or nothing) behaviours.

## Importing CLOZE questions

- A single-line text file in Cloze format imports as one question; all Cloze code for one question must be on one line.
- Multiple questions: Moodle XML with `type="cloze"`, text in CDATA.

## Cloze editor plugin for the old TinyMCE editor

- Graphical Cloze editor plugin for Moodle 1.9/2.x/3.x.

## Cloze editor plugin for the new TinyMCE editor for Moodle 4.1 and newer

- Graphical editor for TinyMCE (4.1+).

## Question with 1 media (e.g. audio) and several subquestions

- Embed one audio/video in the text and ask several MC sub-questions about it (example uses the 3.5.2+ record audio tool).

## Questions with student notes and feedback for teacher

- Add SHORTANSWER sub-questions with weight 0 as ungraded note fields; only the MC item is graded.

## Troubleshooting: The equal sign (=) doesn't seem to work with SHORTANSWER.

- The editor may insert hidden HTML (e.g. `<span>`) inside braces; inspect HTML source and remove it.

## See also

- Cloze editor for TinyMCE plugin; external Excel-based Cloze/GIFT generator.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Hot_Potatoes
- https://docs.moodle.org/501/en/Regular_Expression_Short-Answer_question_type
- https://docs.moodle.org/501/en/Text_editor
- https://docs.moodle.org/501/en/unicode
- https://docs.moodle.org/501/en/Cloze_editor_for_TinyMCE
