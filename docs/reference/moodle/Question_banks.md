<!-- Forrás: https://docs.moodle.org/501/en/Question_banks · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Question banks

## What is a question bank?

- A dedicated space where teachers create, preview and edit questions, used by the Quiz activity or other question-using add-on activities.
- Questions are organised in categories and subcategories.
- Embedded video "Question banks in Moodle 5.0". Sites upgraded from 4.x should read "Question banks in upgraded sites".

## Question bank types

- **Course shared question bank**
  - *Course navigation > More > Question banks*.
  - Reusable and shareable across courses; reachable from a quiz via *Add questions from question bank > Switch bank*.
  - A course can have several shared banks; a dedicated "question banks" course is also possible, so some courses have none.
- **Quiz question bank**
  - *Quiz navigation > Question bank*.
  - Private to that quiz; cannot be used elsewhere. Convenient default storage for *Quiz > Add a new question*.
  - Other add-on activities may also have private question areas.
- A quiz can mix questions from any accessible course shared bank and its own quiz bank.

## Question sharing across courses

- Course banks are available in every course where the user is a teacher, so questions can be added to any of their quizzes.
- Editing a question in a course bank updates every usage.
- To pin a version in a quiz, set the version to a specific number instead of "Always latest" on the quiz questions page.
- All teachers in the course can access its banks.
- Only questions with status **Ready** can be added to quizzes (not **Draft**) — check status if a question can't be found.

## Question sharing with teachers in other courses

1. Enrol the person in the course (student, non-editing teacher or custom role).
2. *Course navigation > More > Question banks*.
3. On the chosen bank, three-dots menu > *Assign roles*.
4. Choose Non-editing teacher.
5. Add the person.

- Steps 2–5 unnecessary if the user already has `moodle/question:useall` and `moodle/question:usemine`.
- The shared teacher can add those questions to any quiz in their courses but cannot edit them.
- Multiple course banks allow sharing different questions with different teachers.
- Non-editing teacher needs both capabilities "Allow" — default on new 5.1 installs, manual on upgraded sites.

## Question bank filters

- Category; Hidden questions; Type; Time modified (before/after/between); Status (ready/draft); Keyword search over name, ID number, question text and general feedback.

## Question bank columns

- Teachers can rearrange, remove, resize and reset columns in their own view.
- Admin: available columns via *Site administration > Plugins > Question bank plugins > Manage Question bank plugins*; extra columns via *Question custom fields*; ordering via *Column sort order*.
- Columns:
  - **Question** — title, inline-editable; never shown to students.
  - **Actions** — edit, duplicate, preview, history, versions.
  - **Status** — ready vs needs checking (draft); settable on creation or in the column.
  - **Version** — number of edits (details in history).
  - **Created by** — original author.
  - **Comments** — peer review / QA comments.
  - **Usage** — number of quizzes using it, with details link.
  - **Last used** — last student attempt.
  - **Needs checking** — flags questions whose results suggest a problem.
  - **Modified by** — last editor.
  - **Facility index**, **Discriminative efficiency** — see Quiz statistics report.

## Other Resources

- Video by a Moodle.org "Helpful Moodler" on Moodle 5 question management and sharing (multi-language captions).

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Quiz_activity
- https://docs.moodle.org/501/en/Question_categories
- https://docs.moodle.org/501/en/Questions#Question_custom_fields
- https://docs.moodle.org/501/en/Question_banks_in_upgraded_sites
- https://docs.moodle.org/501/en/Quiz_statistics_report
