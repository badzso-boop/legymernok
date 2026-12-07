<!-- Forrás: https://docs.moodle.org/501/en/Gradebook · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Grader report

> Note: the URL "Gradebook" redirects to the "Grader report" page in the 5.1 docs.

## Grader report (introduction)
- The Grader report is the course gradebook (reached from course navigation). It collects graded items from assessed activities so they can be viewed, changed, categorised and totalled.
- Grades show as raw points by default (e.g. 27 out of 36), not percentages.
- Admins set system-level defaults; some can be overridden by users, others are fixed — so views may differ between users.

## Hiding settings globally
- **Show minimum grade** (Site administration > Grades > General settings): if disabled, minimum grade defaults to 0 and cannot be edited.
- **Allow category grades to be manually overridden** (Site administration > Grades > Grade category settings): if disabled, category totals cannot be overridden.

## Display
- Header rows: course → categories → one column per graded item. Uncategorised items go into a general category named after the course (renamable).
- Category ⋮ menu: show grades only / totals only / grades and totals.
- Grade item ⋮ menu: collapse column (+ sign to expand), Single view, sort ascending/descending, hide, lock, edit item, grade analysis.
- "Collapsed columns" link lists and searches collapsed columns.

### Scrolling through the gradebook
- Uses whole-window scrolling; horizontal scrollbar is at the bottom of the browser window.

### Searching and filtering
- Group dropdown when course group mode is Visible/Separate groups.
- Type-ahead search by name, email, ID number, other identity fields or group name.

### Records per page
- 20, 100 or All students per page; the choice persists across courses. "All" shows up to 5,000 with pagination beyond.

## Viewing and editing grades
### Viewing Assignment feedback
- An asterisk icon marks feedback; the column ⋮ menu opens it in a modal.

### Altering the grades
- Turn editing on, type grades directly, Save changes.
- Cell menu "Edit grade": set grade, written feedback, other attributes.
- Manually changed grades show an *overridden* icon (box with pencil).

### Altering the grades using Single view
- Bulk entry for one grade item or one user.
- Per-row Override checkbox or Override All enables changes.
- "Bulk insert grades" (Actions menu): fill a chosen value into empty grades only or all grades.
- Ctrl+arrow keys move between cells.

### Hiding columns or individual grades
- Hide or lock items via the ⋮ menu.
- Quiz grade visibility is controlled by the quiz's Review options, not the gradebook.

### Recalculating
- After an assessment changes (e.g. a question's max grade), toggle "Turn editing on" twice to force recalculation.

## Gradebook capabilities
- `gradereport/grader:view` – View the grader report; default: manager, teacher, non-editing teacher.

## Extending the gradebook
- Three plugin types: grade reports, grade import plugins, grade export plugins.

## See also
- Gradebook plugins forum on moodle.org; Moodle Academy course "Assessment: Exploring Gradebook".

## Kapcsolódó oldalak
- https://docs.moodle.org/501/en/Grade_items
- https://docs.moodle.org/501/en/Grade_categories
- https://docs.moodle.org/501/en/Capabilities/gradereport/grader:view
