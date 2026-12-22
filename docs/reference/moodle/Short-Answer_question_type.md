<!-- Forrás: https://docs.moodle.org/501/en/Short-Answer_question_type · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Short-Answer question type

## Introduction

- Student types a word or phrase (question may include an image). Case-sensitive or not. Must match an accepted answer exactly unless wildcards are used. Keep required answers short to avoid rejecting correct but differently phrased answers.
- Available in Quiz and Lesson (Lesson has an extra analysis method).

## Question set-up

1. **Category.**
2. **Name** — for identification.
3. **Question text** — HTML editor; by default the answer box is below the text; **five or more underscores** in the text place the input box inline at that position.
4. **Image** — optional.
5. **Default question grade** — max marks.
6. **Penalty factor** — see below.
7. **General feedback** — shown after answering.
8. **Case sensitivity** — whether capitalisation must match.
9. **Accepted answers** — list of answers to accept, including common misspellings (possibly partial credit); wildcards allow variants.
10. **Grade** per answer — % of the default grade.
11. **Feedback** per answer — good practice: finish with a lone `*` answer as catch-all with its own score/feedback.
12. **Save changes.**

### Penalty factor

- Adaptive mode only: each retry after the first loses factor × max grade (10 points, 0.2 → −2 per retry).

## Wildcard usage

- `*` matches any sequence of characters (e.g. `ran*ing`); literal asterisk: `\*`.
- `fuel*oxygen` accepts many variants (commas, "and", "&", "und"…) but also unwanted ones ("or", "but not") — broad.
- Without wildcards, exact match incl. spelling.

### Worked example: "What does a rocket burn?"

| Order | Answer | Score |
|---|---|---|
| 1 | `oxygen*fuel` | 100% |
| 2 | `*fuel*` | 50% |
| 3 | `*oxygen*` | 50% |
| 4 | `*air*` | 40% |
| 5 | `*` | 0% |

- **Grading:** answers are checked top to bottom; the **first match** determines grade and feedback. No match → wrong, general feedback only. A final `*` guarantees every response is handled.

## Feedback for wrong answers

- List all correct answers explicitly, then a final `*` with 0 grade and the wrong-answer feedback (example "What is a rabbit?": animal / mammal / vertebrate at 100%, `*` catch-all).
- Negative marking is not possible.

## Tip: Prototype your questions

- Add the question to a quiz with 0 points, tell students it is being tested, then add real acceptable responses afterwards.

## Lesson module note

- Lesson offers a **simple** system (as above) and **Regular Expressions** analysis; Quiz supports only the simple system.

## Caveat about the apostrophe character

- Straight apostrophe (') differs from curly quotes (‘ ’), so correct answers can be marked wrong — relevant for programming and language questions.

## See also

- Pattern-match question type (Open University, automatic free-text marking).
- Regular Expression Short-Answer question type (add-on; also usable inside Cloze).
- Preg question type (add-on; multiple regexes, next-character/word hints).

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Quiz
- https://docs.moodle.org/501/en/Lesson_module
- https://docs.moodle.org/501/en/Multiple_Choice_question_type
- https://docs.moodle.org/501/en/Short_answer_analysis
- https://docs.moodle.org/501/en/Pattern-match_question_type
- https://docs.moodle.org/501/en/Regular_Expression_Short-Answer_question_type
- https://docs.moodle.org/501/en/Preg_question_type
