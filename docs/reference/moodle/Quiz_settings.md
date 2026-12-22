<!-- Forrás: https://docs.moodle.org/501/en/Quiz_settings · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Quiz settings

Options available when creating/editing a Moodle quiz activity. Question setup itself is on [Building Quiz](https://docs.moodle.org/501/en/Building_Quiz).

## General

- **Name and description:** the name is the link students click; the optional description explains what to do.

## Timing

- **Time-zone note:** the user's profile time zone only changes how times are displayed, not the actual quiz timing.
- **Open the quiz:** when attempts can start. Before it, students see the intro but not the questions. If only an opening date is set, the quiz stays open afterwards.
- **Close the quiz:** after this, no new attempts. Answers submitted after closing are saved but not marked. Students can still see the description and review attempts (depending on review options).
- **Default:** with no dates enabled, the quiz is always available.
- **Time limit:** none by default. When set, a countdown timer is shown (students can hide it; it reappears at 100 s left). On expiry the attempt is auto-submitted with answers so far; answers entered after time-out earn no marks.
- **When time expires:**
  - *Open attempts are submitted automatically* (default).
  - *Grace period* — submission allowed but no new answers; reveals a **Submission grace period** field.
  - *Attempts must be submitted before time expires*, otherwise they are not counted.
  - These only matter if the student left a timed attempt open and time ran out later; an actively worked attempt is always submitted at zero.
- **Pre-create attempts:** available if enabled site-wide and an opening time is set; creates attempts ahead of time for performance. Once created, questions can't be changed. Teacher-choosable unless locked.
- **Timing examples (five scenarios):**
  1. A student who submits late may still start the next attempt after the enforced delay.
  2. A slightly late auto-submission is accepted if within the grace period (e.g., server load).
  3. A longer delay (120 s in the example) is rejected.
  4. Moodle can't tell why a delay happened; admin setting `quiz | graceperiodmin` (default 60 s) governs this.
  5. With multiple group overrides, user overrides win; otherwise the most generous group values apply.

## Grade

- **Grade category:** gradebook category for the quiz.
- **Attempts allowed:** number of attempts per student; multiple attempts make the quiz more of a learning activity.
- **Grade to pass:** passing grade; can drive activity completion and conditional access.
- **Grading method** (with multiple attempts): *Highest grade*, *Average grade*, *First grade*, *Last grade*.

## Layout

- **New page:** how many questions per page when questions are added; does not change existing questions. Page breaks can be moved manually / via repaginate on the editing screen. One question per page reduces server load for heavy media.
- **Navigation method** (Show more): *Free* — any order; *Sequential* — must proceed in order, no going back or skipping.

## Question behaviour

- **How questions behave:** controls feedback and retries — e.g. *Interactive with multiple tries* (immediate feedback, retries, hints, penalties), *Deferred feedback* (traditional exam), others. See [Question behaviours](https://docs.moodle.org/501/en/Question_behaviours).
- **Allow redo within an attempt** (Show more): in Interactive / Immediate feedback modes, a student can redo a question after finishing it, for learning. Requirements/notes:
  - the question must contain hints;
  - must be added manually, not random (else a different question may appear);
  - the slot grade is based on the most recently started question;
  - by default 3 tries before redo; more tries come from adding hints in the question's "Multiple tries" section.
- **Each attempt builds on the last** (Show more): *Yes* — new attempt continues the previous one (same questions, order, random values, score); *No* — fresh attempt. Not part of user overrides, so it must be set before students start.

## Review options

What students see after attempts. Each item can be enabled for four time windows: *During the attempt* (only for behaviours with a Check button), *Immediately after the attempt* (within 2 minutes of submit), *Later, while the quiz is still open*, *After the quiz is closed*.

- **The attempt:** shows the student's responses; must be on before Whether correct / Specific feedback / General feedback / Right answer can be on.
- **Whether correct:** correct/incorrect per response.
- **Maximum marks:** max mark per question.
- **Marks:** awarded marks and quiz grade (requires Maximum marks).
- **Specific feedback:** response-specific feedback.
- **General feedback:** question-wide feedback.
- **Right answer:** shows the correct answer (coverage varies by type; Matching does not reveal correct answers for wrong responses).
- **Overall feedback:** grade-range feedback.
- Tip: ticking a box in a time window reveals that item at that time; leaving "Later"/"After" unticked still lets students see the grade without reopening the quiz.
- Users with `moodle/grade:viewhidden` (teachers/admins) always see everything.
- If attempt review is disabled, only Marks and Overall feedback can be shown.

### How can we show our students only the wrong answers

- A jQuery script hides correctly answered questions on the review page so only wrong/partially correct questions show.
- Placement: site level (Additional HTML), course level (HTML block on "Any page" + "Show blocks during quiz attempts" = Yes), quiz level (HTML block on "Review quiz attempt page"), or question level (in the question text; affects that page only).
- Source: a Moodle forum discussion.

## Appearance

- **Show the user's picture:** large image or thumbnail (e.g., for proctoring).
- **Decimal places in grades:** display precision of grades (0 = integers); display only.
- **Decimal places in question grades** (advanced): separate precision for per-question grades.
- **Show blocks during quiz attempts** (advanced): whether side blocks are visible during attempts.

## Safe Exam Browser

- **Require the use of Safe Exam Browser:** enables SEB settings. SEB is a locked-down browser installed on student devices (full screen, no web navigation, disabled shortcuts like copy/paste, approved apps/sites allowed).
- **Configuration choices:** *Configure manually*, *Use an existing template*, *Upload my own config*, *Use SEB client config*.
- Details: [Safe exam browser](https://docs.moodle.org/501/en/Safe_exam_browser).

## Extra restrictions on attempts

- **Require password:** password needed to attempt (site-wide requirement possible since 3.9).
- **Require network address:** restrict to IPs/subnets (full IPs, partial prefixes, CIDR); no domain names; spaces ignored. Useful for invigilated exams.
- **Enforced delay between attempts:** wait time (seconds–weeks) after the 1st attempt, and separately after later attempts.
- **Browser security** (advanced): anti-cheating measures, not foolproof.
  - *Full screen pop-up with JavaScript security:* requires JS, full-screen popup without course navigation, tries to block copy/paste.
- **Allow quiz to be attempted offline using the mobile app:** only for deferred-feedback quizzes (with/without CBM); impossible with a time limit, network restriction, or sequential navigation.

## Overall feedback

- Feedback shown after an attempt depending on the grade achieved; written in the rich text editor.
- **Grade boundaries:** percentages (e.g. "31.41%") or numbers (e.g. "7" out of 10); each boundary starts a range with its own feedback.
- Example: 100% boundary "Well done", 40% boundary "study again"; 0% and 100% limits set automatically.
- Any number of boundaries; form starts with 5, "Add 3 fields" adds more; to reduce, remove all and re-add.
- Troubleshooting: "out-of-sequence boundaries" errors may mean the quiz's maximum grade is 0 — must be > 0.

## Outcomes

- Only if Outcomes are enabled by admin and used in the course. See [Outcomes](https://docs.moodle.org/501/en/Outcomes).

## Other settings

- Shared settings depending on configuration: [Common module settings](https://docs.moodle.org/501/en/Common_module_settings), [Restrict access](https://docs.moodle.org/501/en/Restrict_access), [Activity completion](https://docs.moodle.org/501/en/Activity_completion), [Tags](https://docs.moodle.org/501/en/Tags), [Competencies](https://docs.moodle.org/501/en/Competencies).

## Group and User overrides

- Overrides change dates, time limit and number of attempts per group or per user (Quiz administration). With multiple group overrides the most lenient dates apply; a user override always beats group overrides.

### Group overrides

- "Add group override". Useful when groups sit the quiz at different times; allows different passwords/time windows. The student must be in exactly one matching group (none or multiple → override doesn't work).

### User overrides

- "Add user override". For individual exceptions (e.g. sit a day early with a separate password).

### Inactive override

- If the override falls outside the quiz's access restrictions, a warning appears and it becomes inactive.
- Example: 1-hour quiz 14:00–15:00, a student extended to 15:15; if Restrict access still ends at 15:00, they can't enter after 15:00 — remove or extend the "until" restriction.
- Possible bug: warning may not show if no "from" restriction date is set.
- Also check other restrictions (group/role) and that the quiz isn't hidden.

## How to allow only some students (not all) to review the quiz correct answers

- Scenario: one randomised quiz for many groups, answers hidden to prevent sharing; a small group needs to review answers.
- Solution: assign those students the Non-editing teacher role locally in the quiz (Locally assigned roles). They can review attempts and grades but, being local, can't access the question bank or other quizzes.

## Site administration settings

### Pre-create quiz attempts

- Purpose: performance for large synchronous exams.
- Use a short pre-create period (questions can't be edited after attempts exist). A scheduled task runs hourly by default; can be scheduled e.g. overnight with a 12-hour period.
- Steps: Site administration > Plugins > Quiz > General settings → set "Pre-create period" (hours) → in default quiz settings tick "Enable pre-create attempts" (optionally advanced/locked) → save.
- Teacher view: "Pre-create attempts" only appears when the quiz has an opening time; hours-before-open is site-wide.

## See also

- How can we show our students only the wrong answers

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Quiz_activity
- https://docs.moodle.org/501/en/Quiz_quick_guide
- https://docs.moodle.org/501/en/Building_Quiz
- https://docs.moodle.org/501/en/Using_Quiz
- https://docs.moodle.org/501/en/Quiz_reports
- https://docs.moodle.org/501/en/Quiz_FAQ
- https://docs.moodle.org/501/en/Question_behaviours
- https://docs.moodle.org/501/en/Capabilities/moodle/grade:viewhidden
- https://docs.moodle.org/501/en/Safe_exam_browser
- https://docs.moodle.org/501/en/Text_editor
- https://docs.moodle.org/501/en/Activity_completion
- https://docs.moodle.org/501/en/Conditional_activities
- https://docs.moodle.org/501/en/Outcomes
- https://docs.moodle.org/501/en/Common_module_settings
- https://docs.moodle.org/501/en/Restrict_access
- https://docs.moodle.org/501/en/Tags
- https://docs.moodle.org/501/en/Competencies
- https://docs.moodle.org/501/en/How_can_we_show_our_students_only_the_wrong_answers
- https://docs.moodle.org/dev/Translation_langconfig
