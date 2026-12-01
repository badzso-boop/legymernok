<!-- Forrás: https://docs.moodle.org/501/en/H5P_activity · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# H5P activity

## 1. What is the H5P activity?
- Adds H5P content (from the Content bank or an uploaded `.h5p` package) to a course as a standalone activity.
- Content can also be authored on h5p.com or in LUMI, downloaded, and uploaded to the course Content bank.
- To link to H5P content hosted on another site, that site must be added as an allowed source (Administration > Plugins > Filters > Display H5P > Allowed sources). Not needed for Content bank or uploaded packages.
- H5P content can alternatively be embedded into other activities/resources (e.g. Lesson, Book) via the H5P button of the TinyMCE editor.

## 2. How is it set up?
1. Make sure an H5P file exists (uploaded or created in the Content bank).
2. With editing on, choose "H5P" in the activity chooser.
3. Enter a name and optionally a description.
4. **Package file**: add the H5P file via the file picker (upload, or pick from the Content bank).
   - **Alias (shortcut)**: later changes to the source content are reflected in the course.
   - **Copy**: changes to the source are *not* reflected.
5. Expand the remaining settings sections (grading, completion, etc.) and click **Save and return to course**.

## 3. How does it work?
### 3.1 Student view
- Students open the activity via its icon on the course page.
- Depending on settings, the activity can be graded (reports to the gradebook).
- Students see their own attempts through the **Attempts report** link.
- Attempts report columns:
  - **Success** – whether the student scored 100%.
  - **Completion** – whether the student reached the end of the content.
- The report reflects only H5P-reported data; it is not tied to "Grade to pass" or activity completion settings.

### 3.2 Teacher view
- Teachers see all users' attempts via the Attempts report.
- The displayed count is the total number of attempts, not unique students.

## 4. Capabilities
- `mod/h5pactivity:addinstance` – add a new H5P activity.
- `mod/h5pactivity:reviewattempts` – review H5P attempts.
- `mod/h5pactivity:submit` – submit H5P attempts.
- `mod/h5pactivity:view` – view H5P.

## 5. More information
- Forum discussion on adding a timer to an H5P activity.
- H5P overview, H5P FAQ, H5P migration tool (moving content from the older `mod_hvp` plugin), H5P essay (auto-graded essay content type).

## Kapcsolódó oldalak
- https://docs.moodle.org/501/en/H5P
- https://docs.moodle.org/501/en/H5P_FAQ
- https://docs.moodle.org/501/en/H5P_migration_tool
- https://docs.moodle.org/501/en/H5P_essay
- https://docs.moodle.org/501/en/Content_bank
- https://docs.moodle.org/501/en/Lesson
- https://docs.moodle.org/501/en/Lesson_activity
- https://docs.moodle.org/501/en/Book
- https://docs.moodle.org/501/en/Working_with_files
- https://docs.moodle.org/501/en/Capabilities/mod/h5pactivity:addinstance
- https://docs.moodle.org/501/en/Capabilities/mod/h5pactivity:reviewattempts
- https://docs.moodle.org/501/en/Capabilities/mod/h5pactivity:submit
- https://docs.moodle.org/501/en/Capabilities/mod/h5pactivity:view
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Quiz_activity
- https://docs.moodle.org/501/en/SCORM_activity
