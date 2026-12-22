<!-- Forrás: https://docs.moodle.org/501/en/Using_Workshop · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Using Workshop

## Workshop phases

- A workshop normally moves through five phases in order: **Setup → Submission → Assessment → Grading evaluation → Closed**. The teacher switches phases manually, and moving back to an earlier phase is possible.
- The **Workshop planner** shows every phase, highlights the current one, and lists the tasks for each phase with a status (done, not done, failed).

### Setup phase

- Participants cannot change their submissions or assessments.
- The teacher edits settings, the grading strategy and the assessment form.
- Switching back to this phase at any time freezes participant work while changes are made.

### Submission phase

- Participants submit their work. Optional access dates (start, end or both) limit the submission window.
- The submissions report shows who has and has not submitted, with filters by submission and last-modified dates.
- A student can delete their own submission while it is still editable and not yet assessed.
- A teacher can delete any submission at any time. If it has already been assessed, a warning says the assessments and reviewers' grades will be affected.

### Assessment phase

- If peer assessment is used, participants assess the submissions allocated to them.
- Optional start and end dates limit the assessment window.

### Grading evaluation phase

- Final grades are calculated for submissions and for assessments, and feedback is provided to authors and reviewers.
- Participants can no longer edit anything.
- The teacher can override calculated grades manually.
- Selected submissions can be **published**, so that all participants see them once the workshop is closed.

### Closed

- Final grades are pushed to the gradebook.
- Participants can view their own submissions, their assessments and any published submissions.

## Workshop grading

- Grades are built up during grading evaluation. They can be edited there, and they reach the gradebook only when the workshop is closed. After closing they can still be changed directly in the gradebook.
- **Grades report notation:** Each cell shows the submission grade, the grading grade in brackets, the reviewer or author, and any weight or override.

### Grade for submission

- The weighted mean of all the assessment grades the submission received, rounded to the decimal places set in the workshop settings.
- The teacher can influence it by adding their own assessment (often with a higher weight) or by overriding the final value.

### Grade for assessment

- Also called the grading grade. It measures how good a participant's assessments were, as judged by a grading evaluation subplugin.
- The only standard subplugin is **Comparison with the best assessment**:
  - The assessment closest to the consensus is treated as the "best" and gets 100%.
  - Other assessments lose points the further they are from it. A strictness setting controls how fast grades drop.
  - The comparison works on individual criterion responses, not on final grades. Two assessments can give the same final grade and still differ.
- **Two-assessor problem:** With only two assessments, neither can be identified as best, so both get 100%. Remedies: add a third assessment (often the teacher's), or give one reviewer a higher weight (for example 2) so theirs is more likely to be picked as best.
- The final assessment grade is the average of the assessor's grading grades.

## Groups and Workshop

- With separate or visible groups (and groupings), a group selector appears on the assessment phase page, the manual allocation page, the grades report, and similar pages.

## See also

- A demo workshop with data on the Moodle demo site (log in as teacher).
- A research paper on Workshop peer review in Year 1 Science.
- The Workshop module forum and a discussion explaining workshop results.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Workshop_activity
- https://docs.moodle.org/501/en/Workshop_settings
- https://docs.moodle.org/501/en/Workshop_grading_strategies
- https://docs.moodle.org/501/en/Workshop_FAQ
- https://docs.moodle.org/501/en/Gradebook
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
- https://docs.moodle.org/501/en/Development:Workshop_2.0_specification
