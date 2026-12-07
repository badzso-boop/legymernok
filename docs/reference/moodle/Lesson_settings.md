<!-- Forrás: https://docs.moodle.org/501/en/Lesson_settings · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Lesson settings

## General

- **Name, Description:** Instructions for students. They can optionally be shown on the course page, and the description appears on every lesson page.

## Appearance

- **Progress bar:** A bar at the bottom of each page showing how far the student has got.
  - Content-only lessons: the bar does not reset on a re-take.
  - Lessons with questions and re-takes: the bar resets to 0%.
  - It is only reliable when pages run in a straightforward order.
- **Display menu:** A left-hand list of content page titles. Only pages marked "Display in menu?" are listed, never question pages.
- **Linked media** (advanced): An uploaded media file shown as a link in a "Linked media" block on every page. The admin sets the pop-up size.
- **Display ongoing score** (advanced): Shows the student a running score. Teachers previewing the lesson do not see it.
- **Minimum grade to display menu** (advanced): The menu appears only after the student has completed the lesson once with at least this grade. After that they can review and navigate freely.
- **Slideshow** (advanced): Displays the lesson as a slideshow. The admin sets the height, width and background colour site-wide.
- **Maximum number of answers** (advanced): How many answer boxes the page editor shows by default. Changing it affects only the editing screen and does not delete existing answers.
- **Use default feedback** (advanced):
  - *Yes:* If no feedback is written for an answer, the standard "That's the correct answer" / "That's the wrong answer" is shown.
  - *No:* Only the custom feedback is shown, and blank feedback shows nothing.
- **Link to next activity** (advanced): Shows a link to a chosen activity at the end of the lesson.

## Availability

- **Available from / Deadline:** The window in which the lesson can be accessed.
- **Time limit:** Maximum time allowed for an attempt.
- **Password protected lesson / Password:** Requires a password to enter.
- **Allow lesson to be attempted offline using the mobile app:** Students can download the lesson, complete it offline in the Moodle app, and sync later. It cannot be combined with a time limit.

## Flow control

- **Allow student review:** A *Review lesson* button on the final page lets students view, but not change, their earlier answers.
- **Provide option to try a question again:** Shows a retry button after a wrong answer. For it to work, wrong answers must jump to a page other than "This page".
- **Maximum number of attempts:** Attempts allowed per question (or unlimited). When the limit is reached, the student moves to the next page.
  - With retry off, each extra attempt costs points.
  - With retry on, retries have no penalty but show an extra dialogue.
  - Test with a real student account.
- **Action after correct answer** (advanced):
  - *Normal:* follow the lesson path (default).
  - *Show an unseen page:* a random page not yet seen.
  - *Show an unanswered page:* a random page not yet answered.
- **Number of pages to show** (advanced): Only used with the unseen or unanswered actions. Sets how many pages are shown before the lesson ends.

## Grade

- **Grade type / Maximum grade / Grade category / Grade to pass:** Standard grade settings. *Grade to pass* can drive activity completion and restrict access, so later activities unlock only after passing.
- **Practice lesson:** Not counted in the gradebook. Attempts are still saved and appear in reports. Enable *Re-takes allowed* if students should repeat it. Older practice lessons default to re-takes allowed.
- **Custom scoring:** Gives each answer its own positive or negative score instead of right = 1 / wrong = 0.
- **Re-takes allowed:** Students may repeat the lesson. Applies only to lessons with question pages. Content-only lessons can always be re-taken.
- **Handling of re-takes** (advanced): The grade is either the *mean* or the *maximum* of all attempts. Question analysis always uses first attempts.
- **Minimum number of questions** (advanced): How many questions count toward the grade. Students see how many they have answered and how many remain. Use 0 with content pages, and add explanatory text if you use it.

## Other settings

- Depending on site and course configuration: Common module settings, Restrict access, Activity completion, Tags and Competencies.

## User and group overrides

- Per user or per group, a teacher can override the password, availability and deadline, time limit, question retries and re-takes.
- If a user is in several overridden groups, the most lenient value wins: the earliest "Available from" and the latest "Deadline".
- A user override always beats a group override.

## Site administration settings

- At Site administration > Plugins > Activity modules > Lesson, admins set default values, choose which features teachers can see, and mark features as *Advanced* (shown only after "Show more…").

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Lesson_activity
- https://docs.moodle.org/501/en/Building_Lesson
- https://docs.moodle.org/501/en/Using_Lesson
- https://docs.moodle.org/501/en/Lesson_FAQ
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
- https://docs.moodle.org/501/en/Common_module_settings
- https://docs.moodle.org/501/en/Restrict_access
- https://docs.moodle.org/501/en/Activity_completion
- https://docs.moodle.org/501/en/Tags
- https://docs.moodle.org/501/en/Competencies
