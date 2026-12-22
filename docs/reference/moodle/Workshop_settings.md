<!-- Forrás: https://docs.moodle.org/501/en/Workshop_settings · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Workshop settings

## General

- **Name, Description:** The workshop's title and instructions. A checkbox shows the description on the course page.

## Grading settings

- **Grading strategy:** Sets the assessment form and how grades are calculated. It cannot be changed once the submission phase has started.
  - *Accumulative grading:* Each criterion gets a numeric grade, with optional weights and comments. A final grade is calculated from these.
  - *Comments:* Feedback only, with no grade. Reviewers respond to one field or to a series of guiding questions.
  - *Number of errors:* Each assertion is marked yes/no (passed or failed), with an optional comment. The grade depends on the number of failures.
  - *Rubric:* The reviewer picks a level for each criterion, which gives a numeric grade. Each level needs a unique grade. Rubrics cannot be imported or reused from elsewhere.
- **Grade for submission:** Maximum grade for the submission (0–100). A grade category can be chosen if categories exist.
- **Submission grade to pass:** Can drive activity completion and conditional access.
- **Grade for assessment:** Maximum grade for the quality of a student's peer assessments (0–100). A category can be chosen.
- **Assessment grade to pass:** Can also be used for completion and conditional access.
- **Decimal places in grades:** Rounding used for displayed grades.

## Submission settings

- **Instructions for submission:** Shown when students open the workshop. Explain what a good submission needs.
- **Maximum number of submission attachments:** 0–7. With 0, submissions are text only.
- **Maximum submission attachment size:** Capped by the course upload limit.
- **Submission attachment allowed file types:** Restricts file types. Admins can add uncommon types under Server > File types.
- **Late submissions:** Allow submissions after the deadline. Late submissions cannot be edited (one attempt only) and must be allocated in the normal way.
- Allocation is configured after saving, through *Allocate submissions* on the workshop dashboard.

## Assessment settings

- **Instructions for assessment:** Shown in the assessment phase, before students review their peers.
- **Use self-assessment:** A student can be allocated their own work to assess. In large groups this is less likely to happen.

## Feedback

- **Overall feedback mode:** A text box at the end of each assessment form for overall comments. It can be disabled, optional or required, and attachments can be allowed with count, size and type limits.
- **Conclusion:** Text shown when the workshop is closed, for example how to view received assessments and what to do next.

## Example submissions

- **Use examples:** The teacher provides example submissions to show what is expected.
- **Mode of examples assessment:**
  - assessment of examples is voluntary, or
  - examples must be assessed before the student's own submission, or
  - examples become available after the student's own submission and must be assessed before peer assessment.
- Examples are added in the setup phase with *Add example submission*.
- Assessments of examples do not count toward the assessment grade.

## Availability

- **Open for submissions from / Submissions deadline:** Each date must be enabled first. The dates appear in the course calendar.
- **Open for assessment from / Deadline for assessment:** Same, for the assessment window.
- Setting only an opening time gives an open-ended workshop.
- **Switch to the next phase after the submissions deadline:** At the next cron run after the deadline, the workshop moves automatically to the assessment phase. Other phase changes, including closing the workshop to reveal assessments, stay manual.

## Other settings

- Common module settings, Restrict access, Activity completion, Tags and Competencies. *Save and display* leads to the workshop dashboard.

## Setup phase

- **Edit assessment form:** Defines the criteria for the chosen grading strategy. Add an example submission if students should see the form when they submit.
- Pick the grading strategy (see above).

## Submission phase

- **Allocate submissions:** How peers get submissions to review.
  - **Manual allocation:** The teacher pairs reviewers with authors. Students can review even if they have not submitted.
  - **Random allocation:**
    - *Number of reviews:* 0–30, either per submission or per reviewer.
    - *Prevent reviews by peers from the same group.*
    - *Remove current allocations:* Clears existing allocations.
    - *Participants can assess without having submitted anything.*
    - *Add self-assessments:* Each student also reviews their own work.
  - **Scheduled allocation:** Runs random allocation automatically when the submission deadline passes and the workshop moves to assessment. It uses the same options as random allocation.

## Assessment phase

- **Examples:** Students practise on example submissions and compare their assessment with the teacher's reference assessment. These grades do not count. The teacher can re-edit a reference with *Re-assess*.
- **Peer assessment:** Each student assesses the allocated peer submissions. The grade for assessment is combined with the grade for submission in the gradebook.
- **Self-assessment:** If enabled, a student may assess their own work, and this counts toward the assessment grade.

## Grading evaluation phase

- **Grading evaluation settings:**
  - *Grade calculation method:* Only one built-in method, **Comparison with the best assessment**. A hypothetical "best" assessment is found, and each reviewer is scored by how closely they match it, criterion by criterion.
  - *Comparison of assessments:* How strictly deviation is penalised: very lax, lax, fair, strict or very strict.
- **Workshop toolbox:**
  - *Clear all aggregated grades:* Resets the calculated submission and assessment grades so they can be recalculated.
  - *Clear assessments:* Resets the assessment and submission grades. Reviewers must re-save their forms to recalculate.

## Site administration settings

- Site-wide defaults are under Site administration > Plugins > Activity modules > Workshop.

## See also

- Rubistar (external), Workshop FAQ, and a forum thread on authentic peer and self assessment.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Workshop_activity
- https://docs.moodle.org/501/en/Using_Workshop
- https://docs.moodle.org/501/en/Workshop_grading_strategies
- https://docs.moodle.org/501/en/Workshop_FAQ
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
- https://docs.moodle.org/501/en/Activity_completion
- https://docs.moodle.org/501/en/Conditional_activities
- https://docs.moodle.org/501/en/Common_module_settings
- https://docs.moodle.org/501/en/Restrict_access
- https://docs.moodle.org/501/en/Tags
- https://docs.moodle.org/501/en/Competencies
