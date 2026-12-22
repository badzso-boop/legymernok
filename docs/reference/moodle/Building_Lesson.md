<!-- Forrás: https://docs.moodle.org/501/en/Building_Lesson · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Building Lesson

## Planning your lesson

- A lesson is a set of **pages**, either content pages or question pages, linked in an order the teacher defines.
- Decide in advance:
  - graded and linear, or ungraded and branching (non-linear)?
  - can students revisit pages?
- Sketching the page flow on paper helps.
- Further reading: Using Lesson, Lesson FAQ.

## Adding content and questions to your lesson

- *Save and display* after the settings opens the lesson editor directly.
- After *Save and return to course*, reach the editor through the lesson's administration menu > Edit.

### Import questions

- Imports questions from a file in a supported format, for use as lesson question pages.

### Add a cluster

- A **cluster** is a group of question pages shown to the student in random order.
- It is bounded by a "Cluster" page at the start and an "End of cluster" page at the end.

### Add a content page

A page of information with navigation buttons. The student's button choice is not scored.

- **Page title:** Shown at the top of the page. Teachers see it in the collapsed editing view and in jump dropdowns. It is also used by the display menu.
- **Page contents:** Created with the full text editor, including multimedia.
- **Content (button text):** Labels for the buttons the student clicks.
  - A checkbox lays the buttons out horizontally.
  - Unticked, the buttons are centred vertically.
- **Number of buttons:** Limited by *Maximum number of answers* in Lesson settings.
- **Jump:** The destination of each button.
  - *Relative jumps:* "This page", "Next page", "Previous page", "End of lesson".
  - *Absolute jumps:* A specific page chosen by title.

### Add a question page

- Asks a question. Lesson question types are separate from the Quiz question bank.
- **Components:** Page title, page contents (the question), and for each answer: **Answer**, **Response** (feedback), **Jump** and **Score**.
- Short answer and numeric questions accept only plain text in the answer fields.

## Question types

- **Multiple choice:** The answers are shuffled for each student.
  - A *multiple answer* option allows several correct selections. The student must pick all the correct answers and no wrong ones to get credit.
  - Group the correct answers first, all with the same score, response and jump. Then group the wrong answers the same way.
  - Media can be added to answers and responses.
- **Essay:** A long free-text answer, graded manually by a teacher.
  - Students and teachers can attach files, audio and video.
  - Non-editing teachers can grade essays.
  - For essay-heavy work, the Assignment activity is suggested instead.
- **Matching:** Two lists are paired. The first list keeps its order and the second is shuffled. Every pair must be correct to earn the score.
- **Numerical:** The answer is a number. A range can be accepted with a colon (for example, `10:12` accepts 10 to 12).
- **Short answer:** A typed word or phrase.
  - The teacher lists acceptable answers and can use wildcards.
  - Five or more underscores in the question text create an inline gap-fill box, and more underscores make it wider.
- **True/false:** The student judges whether a statement is true or false.

## Moving your lesson forward

- The editor lists each page with its title, type and jumps.
- Action icons per page: **Move** (when there are several pages), **Edit**, **Preview**, **Delete** and **Duplicate**.
- An *Add a new page* dropdown inserts a page of the chosen type after the current one.

### Collapsed view

- A compact outline of the lesson structure.

### Expanded view

- Full detail per page, including answers, responses, scores and jumps.

## Ending your lesson

- Set a jump to **End of lesson** to finish.
- The student then sees a generic end-of-lesson screen with links back to the course and to their grades.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Lesson_activity
- https://docs.moodle.org/501/en/Lesson_settings
- https://docs.moodle.org/501/en/Using_Lesson
- https://docs.moodle.org/501/en/Lesson_FAQ
- https://docs.moodle.org/501/en/Import_questions
- https://docs.moodle.org/501/en/Clusters
- https://docs.moodle.org/501/en/Text_editor
- https://docs.moodle.org/501/en/Jumps
- https://docs.moodle.org/501/en/Quiz
- https://docs.moodle.org/501/en/Question_types
- https://docs.moodle.org/501/en/Assignment_activity
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
