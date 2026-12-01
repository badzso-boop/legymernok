<!-- Forrás: https://docs.moodle.org/501/en/Question_behaviours · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Question behaviours

## How questions behave

Behaviours selectable in quiz settings and when previewing questions:

- **Deferred feedback:** students answer all questions and submit the whole quiz before any grading or feedback.
- **Adaptive mode / Adaptive mode (no penalties):** several attempts per question before moving on; at minimum "Whether correct" must be ticked under "During the attempt" in Review options.
- **Manual grading** (disabled by default): no result until the teacher grades every question manually; can confuse learners, enable with care.
- **Interactive with multiple tries:** student answers and clicks **Check**; on a wrong answer, **Try again**. Needs a hint per retry (a blank non-breaking space is enough). A correct answer locks the response. After too many wrong tries the question is graded wrong/partially correct and feedback shown; then locked unless "Allow redo within an attempt" is on. Feedback per try plus overall. Number of tries = hints + 1 (minimum 3).
- **Immediate feedback:** graded during the attempt like interactive, but only one submission, cannot be changed.
- **Deferred feedback / Immediate feedback with Certainty-based marking (CBM):** student also states confidence; grade adjusted by certainty.
- **Conditional questions:** with Interactive with multiple tries or Immediate feedback and "Free" navigation, a question can be shown only after a previous one is answered (padlock icons on the editing page).

## Certainty-based marking

- Three confidence levels: **Not very sure** (<67%), **Fairly sure** (>67%), **Very sure** (>80%).
- Mark is scaled by confidence: e.g. a correct low-confidence guess yields 0.33 instead of 1; a confident wrong answer yields -2 instead of 0.
- Example images: correct/very sure, correct/fairly sure, correct/not very sure, wrong/very sure, wrong/not very sure. Detailed guide: Using certainty-based marking.

## Managing question behaviours

- Admins enable/disable behaviours site-wide: *Site administration > Plugins > Question behaviours > Manage question behaviours*.

## Deferred feedback with explanation

- Extra behaviour (since 2.6): like deferred feedback plus a text box to explain reasoning. Explanation is not auto-graded and not required.
- Uses: partial credit for correct method in a wrong answer; student reflection on review.
- Default prompt "Explain your reasons" changeable via Language customization.

## Interactive with explanation

- Add-on behaviour (Moodle 3.x, based on Tim Hunt's deferred-with-explanation): interactive with multiple tries plus an explanation box; not auto-graded, not required. Code on GitHub.

## See also

- External resources: UCL CBM project, forum discussions on CBM and all-or-nothing grading, demo quiz, blog post on CBM, Open University resource on computer-marked assessment styles.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Quiz_settings
- https://docs.moodle.org/501/en/Quiz_settings#Question_behaviour
- https://docs.moodle.org/501/en/Using_certainty-based_marking
- https://docs.moodle.org/501/en/Language_customization
- https://docs.moodle.org/501/en/qbehaviour_interactiveexplain
