<!-- Forrás: https://docs.moodle.org/501/en/Using_Assignment · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Using Assignment

## What are the options for submitting work in Moodle?

- **File submissions:** The student uploads a file for assessment.
- **Online text:** The student types the answer directly in Moodle.
- **Audio/video:** Recorded through the text editor's record button.
- **Offline assignment:** Untick all submission types to grade work done outside Moodle.

## Which type of assignment submission suits you best?

Each subsection pairs a teaching goal with the settings that achieve it.

### Shorter or longer responses typed online
- Set *Online text* to Yes. It is quick to start and autosaves. Very long texts are better as file uploads.

### Work downloadable in a specific program
- Set *File submissions* to Yes, then set *Maximum number of uploaded files* and *Maximum submission size*.
- With reopened attempts, drafts stay visible.
- The teacher must download files to view them.

### Files submitted at different times for a project
- Use file submissions with several allowed files. All files share one grade.

### Response to a video, sound file or image
- Enable online text. Students embed the media with the editor's media icon.

### Answering questions about media
- Use the Quiz instead. An assignment is effectively a single question.

### Grading offline work
- Untick all submission types.

### Viewing, commenting on and returning assignments
- Use file submissions. PDFs can be annotated inline if Ghostscript is set up.

### Student comments with uploads
- *Submission comments*. Only available if comments are enabled site-wide.

### Student-controlled drafts
- Set *Require students to click the submit button* to Yes.

### Ongoing journal or iterative work
- Set *Require students to click the submit button* to No.
- Consider preventing late submissions or locking submissions before grading.
- There is no version history.

### Group submissions
- Set *Students submit in groups* to Yes.
- So that every member must contribute, also turn on *Require students to click the submit button* and *Require all group members to submit*.

### Anonymous grading
- Enable *Anonymous submissions*. Students get random participant numbers.
- Identities can still be revealed in settings or traced through logs.

### Offline grading worksheet
- Enable *Offline grading worksheet* (an admin must enable file feedback and the worksheet).
- Download the submissions and the worksheet, then upload the grades and feedback.

### Hiding grades until a chosen time
- Use marking workflow.

### Timed assignment
- An admin must enable timed assignments. Then set the time limit in the Availability section.

### Moderation or allocating markers
- Use marking allocation.

## How do students submit their assignments?

- **Landing page:** Shows the name, an optional description and a submission status table. The table includes submission status, grading status, due date, time remaining, last modified date and submission details.
- Teachers can hide the description until students start, showing instructions only at that point.
- **Submission statuses:** Nothing submitted · Draft (not submitted) · Submitted for grading.
- **Grading statuses:** Not graded · Graded.

### File submission
- Click *Add submission*, upload (drag and drop works), then *Save changes*. Click *Submit assignment* if required.
- After final submission, no changes are allowed.
- Caveat: if both file and text submissions are enabled and a word limit is set, a student can end up with "No attempt" status while files are saved.

### Access controlled links
- If an admin has enabled the Google Drive or OneDrive repositories, a student can submit a link-based copy of a document.
- The student keeps the original, but can no longer edit the submitted copy. The teacher can edit it and return a copy.

### Online text
- Click *Add submission*, type or paste the text, then *Save changes* and *Submit assignment*.
- The first 100 characters appear as a preview.

### Submission comments
- Optional, enabled by the admin. A private two-way note channel between student and staff.

## How do teachers grade assignments?

- **Grading summary:** Participants, drafts, submitted, due date and time remaining.
- **Grade** opens the first student. **Save and show next** moves on. **View all submissions** opens the grading table.

### Filtering submissions
- Filter by status, for example "Not submitted".

### Allocating submissions to markers
- Use groups, or marking allocation (one marker per submission). Small groups can weaken anonymity.

### Submission status
Students may have drafts they never submitted. Teachers can:
- **Prevent submission changes** for a single student (icon in the Edit column).
- **Lock submissions** for selected students (from the "With selected" menu).
- **Revert the submission to draft** for one or more students.
- **Unlocking after grading:** If *Grant attempts* is "Automatically" or "Automatically until pass", saving a grade unlocks the submission. With "Manually", use *Allow another attempt*.

### Overriding deadlines
- Overrides can be set per user or per group, from *More > Overrides* (Boost theme).
- Group overrides can be ranked. A user override always takes precedence.

### Granting extensions
- In the grading table, choose Edit menu > *Grant extension*, set a date and time, and save.

### Quick grading
- Enter numeric grades directly in the grading table, then *Save all quick grading changes*.
- It does not suit feedback, rubrics or multiple markers well.

### Grading individual submissions
- Open from the green tick or the Edit menu. Enter a grade, comments and feedback files (drag and drop).

#### Annotating submissions
- Works for PDF, DOCX and ODT files (needs Ghostscript and unoconv), and for online text set to "Comment inline".
- Tools: stamps, a comment bank, comment search and filter, page rotation, and collapsible panels.
- Students should download the annotated PDF rather than preview it.

### Controlling notifications

#### Notifying as you mark
- The *Notify students* checkbox sends the notification immediately, or the teacher can grade silently.

#### Keeping grades hidden
- Hide grades in the Grader report, or use marking workflow (better with many markers).

#### Marking workflow examples
- Mark everything and set each grade to "Marking completed", then batch-change all to "Released".

### Offline marking (bulk download and upload)
Requires Feedback comments, Feedback files and Offline grading worksheet to be enabled. Rubrics and marking guides block the upload.

#### Enable settings
- Turn on the three feedback types above.

#### Download submissions
- *Download all submissions* as a zip (online text is saved as HTML), optionally in per-student folders, or download only selected submissions.

#### Download the worksheet
- Export the CSV grading worksheet, including existing grades and comments.

#### Grade and annotate
- Enter grades and comments in the CSV.
- Annotate the files inside the student folders without renaming the folders.
- Zip the feedback files.

#### Upload the worksheet
- Use *Upload grading worksheet*. An option allows overwriting records that were modified more recently in Moodle. Confirm the preview.

#### Upload feedback files
- Use *Upload multiple feedback files in a zip*, then confirm.

### Same feedback for multiple students
- Select the students, choose *With selected > Send feedback files*, upload the file and confirm.
- The file appears alongside each student's individual feedback.

## Keeping records (archiving, exporting, backing up)

- When students are unenrolled, their records become hidden in the gradebook, so institutions may need their own archive.
- **Export marks:** Grades > Export, choose a spreadsheet format. Options include the visible group, including feedback comments, and choosing which grade items to export. Preview, then download.
- **Download original submissions:** *View all submissions > Download all submissions*.

## Tips and Tricks

- Reuse on another site: backup and restore.
- Reuse in another course: course import.
- If a resubmitted file seems not to have uploaded, the browser cache may be showing the old version. Clear the cache.

## See also

### Examples from Mount Orange demo site
- Links to teacher and student views of inline PDF annotation, marker allocation and workflow, group submissions, a submission statement, rubric feedback, and anonymous grading.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Assignment_activity
- https://docs.moodle.org/501/en/Assignment_settings
- https://docs.moodle.org/501/en/Assignment_settings#Use_marking_allocation
- https://docs.moodle.org/501/en/Assignment_settings#Use_marking_.28grading.29_workflow
- https://docs.moodle.org/501/en/Assignment_FAQ
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
- https://docs.moodle.org/501/en/Text_editor
- https://docs.moodle.org/501/en/Quiz
- https://docs.moodle.org/501/en/Comments#Enabling_comments
- https://docs.moodle.org/501/en/Wiki
- https://docs.moodle.org/501/en/Boost_theme
- https://docs.moodle.org/501/en/Google_Drive_repository
- https://docs.moodle.org/501/en/OneDrive_repository
- https://docs.moodle.org/501/en/Grade_hiding
- https://docs.moodle.org/501/en/Notifications
- https://docs.moodle.org/501/en/Universal_Office_Converter_(unoconv)
- https://docs.moodle.org/501/en/Activity_backup
- https://docs.moodle.org/501/en/Import_course_data
