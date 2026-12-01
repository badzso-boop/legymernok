<!-- Forrás: https://docs.moodle.org/501/en/Calculated_question_type · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Calculated question type

## Introduction

- Numerical questions with **wildcards** in curly braces (e.g. `{base}`, `{height}`); Moodle substitutes random values per attempt.
- Example: area of a rectangle, answer formula `{base}*{height}`; response graded against the formula result. Values vary, so the question rarely looks the same twice.

## Is this really the question type for you?

- Purpose: many versions of a question with different numbers. At least one wildcard must appear in an answer formula. No randomness needed → use Numerical.

## Simple calculated question type

- Simplified variant with the most-used features (own page).

## Wildcards and datasets

- Values come from a predefined **dataset** (keeps values realistic), not any number.
- **Private** dataset: one wildcard in one question. **Shared** dataset: one wildcard across all calculated questions in the category that use it.

## Question set-up

Three-page wizard.

### Page 1. Editing a Calculated question

1. **Category** — changing it requires "Update the category" to refresh shared wildcards.
2. **Shared wildcards** — listed under the category.
3. **Name** — for the question bank.
4. **Question text** — must contain ≥1 wildcard; inline computed values via `{=...}` e.g. `{={A}+{B}}`.
5. **Image** — optional, shown after the text (or embed via HTML editor).
6. **Default question grade** — max marks.
7. **Penalty factor** — see below.
8. **General feedback** — shown after answering.
9. **Answer formula** — must include all wildcards from the text (see syntax).
10. **Grade** per answer — % of marks; one must be 100%; others partial (e.g. 50% for nearly right).
11. **Tolerance** + **tolerance type**.
12. **Correct answer shows** + **Format** — display precision as decimals or significant figures.
13. **Feedback** per answer.
14. "Add another answer blank" for more formulas.
15. **Units** — e.g. unit `cm`, answer 15: "15cm" and "15" accepted. Extra units with **multiplier** (5500 W ≙ 5.5 kW with 0.001); allowed error scaled by multiplier too.
16. "Next page" saves and continues; when editing, "Next page (new question)" clones into a new question.

#### Penalty factor

- Adaptive mode only (multiple tries within an attempt): each extra try loses factor × max grade (grade 10, factor 0.2 → −2 per extra try).

### Tolerance

Example: correct answer 200, tolerance 0.5:
- **Relative** — proportional: accepts 100–300; good when magnitudes vary widely.
- **Nominal** — fixed ±: accepts 199.5–200.5; good when answers differ little.
- **Geometric** — upper limit as relative (300), lower = answer/(1+tolerance) ≈ 133.33; avoids accepting 0 when relative tolerance ≥ 1.
- **Significant figures** only affects display of the correct answer in review/reports, not grading (3 s.f.: 13.333 → 13.3, 1236 → 1240).

### Page 2. Choose dataset properties

- Each wildcard in the formula needs a dataset: **private** or **shared** (other calculated questions in the same category); shared saves time for many similar questions.
- "Will use the same existing private dataset as before" = a tentative private dataset already exists; keep it.
- Wildcard-looking text not used in formulas can be designated as wildcard or not.

### Page 3. Edit the datasets

#### Adding/deleting your own values

- Type values in each wildcard's **Param** field, click **Add** (item count 1); repeat; max 100 items. Delete N items via the **Delete** section.

#### Letting Moodle create values

1. **Range of Values** lower/upper limits.
2. Decimal places.
3. Distribution: **uniform** or **loguniform** (values near lower limit more likely).
4. "force regeneration".
5. Number of sets to add (list max 100).
6. **Add**.
- "Get New Item to Add" previews a generated item before adding.

#### Finishing off

- More values → fewer repeats. Deleted values can be restored via "reuse previous value if available". Save changes.

#### What does the 'Update the datasets parameters' button do?

- Changes a shared wildcard's range for all questions using that shared dataset — use carefully. Without it, new values are generated only for the current question.

## Correct answer formula syntax

### DO NOT PUT THE = sign in the formula.

- Multiple answer formulas allowed, each with its own grade, at least one 100%.
- Calculator-style: `3 + 5 * sin(3/{x})`; powers via `pow({x},3)` (not `^`); function args in parentheses; no implicit multiplication (`5x`, `5(23)` fail) — always `*`; extra parentheses are safer.

## Available functions

- Trig (radians): sin, cos, tan, asin, acos, atan, atan2(y,x), sinh, cosh, tanh, asinh, acosh, atanh; deg2rad, rad2deg.
- log (natural), log10, log1p, exp, expm1.
- pow, sqrt, abs.
- ceil, floor, round(value, decimals), fmod.
- max, min.
- bindec, decbin, octdec, decoct.
- pi(), rand.
- is_finite, is_infinite, is_nan.

## Predefined constants

- Only `pi()` (no other constants).

## Synchronization

- Shared wildcards can give the same values across questions in a quiz (e.g. perimeter and area questions sharing `{radius}`).
- Works only if questions are in the **same category** and have the **same number of datasets**. Move such questions by editing each, not bulk move.

## I have a problem: The wild card values are reset when trying to add a new parameter

- Known issue MDL-37744; the Formulas question type plugin is suggested as an alternative.

## See also

- Forum threads on the edit datasets page and on capital vs lowercase unit letters.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Simple_calculated_question_type
- https://docs.moodle.org/501/en/Numerical_question_type
- https://docs.moodle.org/501/en/Formulas_question_type
