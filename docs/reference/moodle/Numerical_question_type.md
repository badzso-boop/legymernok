<!-- Forrás: https://docs.moodle.org/501/en/Numerical_question_type · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Numerical question type

## What is a numerical question?

- Looks like short answer but the number may fall within an **accepted error** (answer 30, error 5 → 25–35 correct).
- Number and unit can be graded separately, or only the number graded with the unit shown as text next to the box.
- Unit input as text box or multiple-choice radio buttons; unit to the right (common) or left (e.g. "$100,00").
- Valid formats/instructions shown near the input.
- Several answers with different accuracy levels/grades possible (example: a root of x² − 3x + 2).
- Text answers no longer allowed — use Short-Answer instead.

## Numerical question set-up

1. Create in a quiz or the question bank.
2. **Category.**
3. **Name.**
4. **Question text** — equations via Algebra filter or TeX filter (admin must enable).
5. **Image** — optional, after the text, before the input.
6. **Default question grade.**
7. **Penalty factor.**
8. **General feedback.**
9. **Answer** — decimal point or comma, or exponential (2.34E+1).
10. **Accepted error** — ± tolerance (answer 5 accepting 4–6 → error 1).
11. **Grade** for this answer — different answers can get different grades.
12. **Feedback** for this answer — shown when response is within its error range.
13. More answers; for all other wrong responses add a `*` answer with grade "None" and feedback.
14. **Units and multipliers:** e.g. "cm" — responses with or without the unit accepted. Extra units with multipliers: main answer 5500 W + kW ×0.001 accepts "5500", "5500W", "5.5kW"; accepted error is scaled too (100 W → 0.1 kW).
15. Save changes.

### Penalty factor

- Adaptive mode only: each attempt after the first loses factor × max grade (10, 0.2 → −2).

## Tips and tricks

- Quiz numerical questions differ slightly from Lesson numerical questions.

## Error messages

- "One of the answers you entered was not a valid number." — decimal separator must be a point, not comma (may still appear in some cases; forum thread linked).

## See also

- Cloze (Embedded Answers); Lesson question types.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Short-Answer_question_type
- https://docs.moodle.org/501/en/Filters
- https://docs.moodle.org/501/en/TeX_filter
- https://docs.moodle.org/501/en/Cloze
- https://docs.moodle.org/501/en/Lesson_question_types
