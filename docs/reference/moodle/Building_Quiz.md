<!-- Forrás: https://docs.moodle.org/501/en/Building_Quiz · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Building Quiz

How teachers build a quiz: adding questions, organising pages and sections, conditions, points, previewing, and handling already-attempted quizzes.

## How a Moodle quiz works

- After adding the quiz and its [Quiz settings](https://docs.moodle.org/501/en/Quiz_settings), the teacher opens the quiz and clicks **Add question**.
- Questions can also be created first in the [Question bank](https://docs.moodle.org/501/en/Question_bank) and added later.
- New users: see the [Quiz quick guide](https://docs.moodle.org/501/en/Quiz_quick_guide).

## Adding questions

- Via the **Add** link on the quiz editing screen: a new question, from the question bank, or a random question.
- In the US "marks" are called "points".

### Creating a new question

- **Add > + a new question** → choose type (description shown on the right) → **Next**.
- Fill in the form, give the correct answer a grade, **Save changes**. **Save changes and continue editing** + preview helps for complex questions.
- Each question row shows type icon/name; edit icon, magnifying-glass preview, bin to delete; **Select multiple items** for bulk delete.

### Adding responses and feedback

- The editor toolbar can be expanded for more formatting. Repeat Add > new question for more questions.

### Choosing a pre-made question

- **Add > + from question bank** to reuse questions from the course or earlier quizzes.
- Click **+** next to a question, or tick several and **Add selected questions to the quiz**.
- Column headers sort (default by type). **Also show questions from sub-categories / old questions** shows everything.
- Import via **Quiz administration > Question bank > Import** ([Import questions](https://docs.moodle.org/501/en/Import_questions)).

### Adding a random question

- **Add > + a random question** → number of questions + bank category (die icon marks it). Can be filtered by tag.
- Random questions never duplicate each other or any fixed question in the same quiz.
- The category must have enough questions or students get an error. More questions = more variety; re-attempts get different questions.
- The random question's grade is rescaled to the grade you set for its slot (see MDL-6340 discussion).

#### Quiz question tags

- Tags can be added on creation or in the question bank, and used to search/filter in the bank and when adding random questions.

### Question categories

- Questions live in bank categories; default category is named after the course (e.g. "Default for Senior Physics").
- You can use a category named after the quiz or subcategories (managed in Question bank > Categories).
- Category access depends on permissions/contexts (see [Question bank](https://docs.moodle.org/501/en/Question_bank)).

## Quiz layout

- Layout setting decides questions per page.
- Arrows-apart icon inserts a page break; arrows-together removes it. **Repaginate** re-layouts the whole quiz. Drag via crosshairs icon to move questions.

### Section headings

- Headings can be added per page: pencil icon at top for page 1; for a new page, click between questions → **+ new section heading**.
- Section headings appear in the Quiz navigation block.

### Randomising the order questions appear

- **Shuffle** checkbox randomises question order. With sections, each section has its own Shuffle box (shuffle one section, keep another fixed).

## Making questions conditional upon other questions

- Only with *Interactive with multiple tries* or *Immediate feedback* behaviour and *Free* navigation.
- Padlock icons between questions: clicking the one above Q2 makes Q2 require Q1 to be answered first; students see Q2 unavailable / greyed out in navigation.
- Descriptions and essays can't be "finished" during an attempt, so nothing can depend on them (no padlock after them).

## Assigning points to questions

- **Questions** page: edit the number next to each question (default 1 point). Top-right box sets **Maximum grade** (default 100.00). Moodle scales automatically (2-point question counts double).

## Quiz section grades

- Optional grade items for groups of questions (e.g. sections): overall grade + per-group grade (Moodle 4.4 feature).

### Quiz with no sections

- Questions → **Grade item setup** → **Add grade item**, rename, then assign each question to a grade item via its dropdown.

### Quiz with questions in sections

- Questions → **Set up a grade for each section**: a grade item is created per section and assigned automatically.

## Customising question numbers

- Question numbers can be customised (e.g. to match an external paper's numbering).

## Previewing the quiz

- Magnifying glass previews one question; **Preview** button previews the whole quiz (behaves like a real attempt with grades/feedback).
- After editing a question during preview, start a new preview to see the change.
- A dummy student account tests more accurately than "switch role to student". See [Quiz FAQ](https://docs.moodle.org/501/en/Quiz_FAQ).

## After quiz has been attempted

- Questions can't be added/removed once attempts exist.
- You can change a question's mark (scores recalculated immediately), preview, and edit questions in the bank — but only small edits (typos, partial-credit grades). Major changes (e.g. removing a choice) can break attempts. Regrade after grading-relevant edits.
- Reset: Results → select all attempts → **Delete selected attempts**.

### Dealing with faulty questions

- Set the faulty question's mark to 0 in the quiz.
- Or edit the question to accept the right answers, then regrade (regrade is per quiz; future uses reflect the edit).
- Or explain the problem in the question text, set mark 0, regrade from Results > Regrade (other quizzes using it also show the note).
- Move/delete the question from its category after changing its mark (it stays in the quiz); some institutions use a "dead"/"bad" category.
- Be careful with shared categories (random pools) — the problem can spread.

## See also

- [Question types](https://docs.moodle.org/501/en/Question_types)
- [Effective quiz practices](https://docs.moodle.org/501/en/Effective_quiz_practices)

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Quiz_activity
- https://docs.moodle.org/501/en/Quiz_quick_guide
- https://docs.moodle.org/501/en/Quiz_settings
- https://docs.moodle.org/501/en/Using_Quiz
- https://docs.moodle.org/501/en/Quiz_reports
- https://docs.moodle.org/501/en/Quiz_FAQ
- https://docs.moodle.org/501/en/Question_bank
- https://docs.moodle.org/501/en/Import_questions
- https://docs.moodle.org/501/en/Question_types
- https://docs.moodle.org/501/en/Effective_quiz_practices
