<!-- Forrás: https://docs.moodle.org/501/en/Assignment_settings · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Assignment settings

## General

- **Description:** General explanation of the assignment. A checkbox controls whether it is also shown on the course page.
- **Additional files:** Supporting files for students, such as example submissions or answer templates.
- **Activity instructions:** Detailed directions shown to students only while they edit and submit.

## Availability

- **Allow submissions from:** Submissions are blocked before this date, but the assignment and its materials stay visible.
- **Due date:** Later submissions are still accepted but flagged as late. Unticking the checkbox removes the date, and the dashboard then shows "No Due Date".
- **Cut-off date:** After this date the submit button is hidden and no submissions are possible.
- **Remind me to grade by:** Puts the assignment on the teacher's Timeline block and Calendar. It appears once at least one student has submitted.
- **Time limit:** Works like a quiz time limit, but submissions after the limit are still accepted and flagged as late. A site admin must enable timed assignments first.

## Submission types

- **Online text:** Students type in an autosaving text editor. An optional word limit warns students when exceeded. Numbers and contractions count as single words.
- **File submissions:** Students upload one or more files. Teachers can annotate PDF, DOCX and ODT files in the browser, which needs Ghostscript and a document converter.
- **Comments display:** Annotation comments can be collapsed so the original text is easier to read.
- **Maximum submission size:** Limit per uploaded file. It cannot exceed the course-level limit.
- **Accepted file types:** Restricts uploads to the chosen types. Blank means all types. Students see the list of accepted types.
- **Submission comments:** If enabled, students can add a note to the teacher when submitting. With anonymous submissions, these comments appear under participant numbers.

## Feedback types

- **Feedback comments:** Markers comment on each submission. Audio and video comments are possible.
- **Annotate PDF:** Comments, stamps and other annotation tools on submitted documents. An admin must enable it.
- **Offline grading worksheet:** Download the grading list (for example as a spreadsheet) to grade offline.
  - **Editing grades offline:** Upload the edited worksheet, confirm the changes, and the grades and comments move to the gradebook.
- **Feedback files:** Markers upload files such as marked-up work, guides or audio feedback, either per student or in bulk.
  - Bulk upload steps: download all submissions, edit the files keeping the same filenames, zip them into a new folder, upload and confirm.
  - Mac users should remove the `__MACOSX` folder from the zip.
- **Comment inline:** The marker comments directly in the student's online text submission.

## Submission settings

- **Require students to click the submit button:**
  - *No:* Students can edit at any time. Teachers can still prevent changes from the Submissions page.
  - *Yes:* Students save drafts until they submit. Submitted work is locked unless the teacher reverts it to draft, individually or in bulk.
- **Require students to accept the submission statement:** Students must agree to an honesty statement ("this is my own work"). An admin can force it site-wide or leave it to teachers. Individual and group submissions can have different statements.
- **Allowed attempts:** Maximum number of submission attempts. After the last one, the submission cannot be reopened.
- **Grant attempts:** Available when attempts are more than one or unlimited. Further attempts can be granted:
  - manually,
  - automatically after grading, or
  - automatically until the student passes.

## Group submission settings

- **Students submit in groups:** Turns group submission on.
- **Require group to make submission:** Students who are not in a group cannot submit. An admin can enforce this site-wide.
- **Require all group members to submit:** The group submission counts as submitted only when every member has submitted. Shown only if "Require students to click the submit button" is on.
- **Grouping for student groups:** Which grouping supplies the groups. Students who are in no group go into a "Default group".

## Notifications

- **Learner notifications:** Reminders for assignments due in 7 days, due in 48 hours, and overdue. An admin controls these site-wide.
- **Teacher notifications:**
  - Notify students when their grading is done.
  - Notify graders about submissions.
  - Notify graders about late submissions.
- In group mode, a teacher must be a member of the group to receive notifications.

## Grade

- Grade type, scale or points, and grading method are covered on the Grade points and Advanced grading methods pages.
- **Grade to pass:** Can be combined with Activity completion and Restrict access, so follow-up activities unlock only after passing.

### Anonymous submissions

- Hides student identities from markers and shows random participant numbers instead.
- Students cannot see their final grade or rubric until identities are revealed with *Reveal student identities*.
- Feedback comments remain visible either way.
- The page notes this may not meet every organisation's privacy requirements.
- Users with the relevant capabilities (by default, managers) can view identities and see anonymous submissions in reports.

### Use marking (grading) workflow

Grades and feedback stay hidden from students until released. The workflow states are:

1. Not marked
2. In marking
3. Marking completed
4. In review
5. Ready for release
6. Released

If the grade is locked or overridden in the gradebook, changing the workflow state has no effect.

### Use marking allocation

- Available when marking workflow is on.
- Assigns a specific marker to each student's submission.

## Other settings

- Common module settings, Restrict access, Activity completion, Tags and Competencies. Which of these appear depends on the site and course configuration.

## Assignment capabilities

- Export own submission (`mod/assign:exportownsubmission`)
- Grade assignment (`mod/assign:grade`)
- Submit assignment (`mod/assign:submit`)
- View assignment (`mod/assign:view`)
- Related: `mod/assign:viewblinddetails` (see identities in anonymous mode) and `moodle/site:viewanonymousevents`.
- Role permissions are changed from the gear (Actions) menu.

## Site administration settings

Located at Site administration > Plugins > Activity modules > Assignment.

### Assignment settings

- **Defaults and locks:** Admins set default values, mark settings as *Advanced* (hidden behind "Show more…"), or *Locked* (teachers cannot change them).
- **Maximum assignments per page:** Caps the grading table for courses with more than 100 participants and removes "All" from the per-page dropdown.
- **Submission statement:** The honesty text. With the default "No", teachers decide whether to require it.
  - Multi-language content can be handled with the multi-lang filter.
  - Known bug MDL-54731: the default statement does not display in the user's language. The workaround is to enter the statement manually in each needed language.

### Submission plugins

- Enable, disable, reorder or set defaults for submission plugins (online text, file submission, submission comments).
- **Submission comments:** Also needs comments enabled under Advanced features. Otherwise the comments link does not appear.

### Feedback plugins

#### Manage assignment feedback plugins

- Enable, disable, reorder or set defaults for feedback plugins.
- **Annotate PDF:** Admins can upload the stamp images used for annotation. Default stamps can be recovered from the plugin's `pix` folder if deleted.

##### Check Ghostscript

- Shows the configured Ghostscript path and whether it is installed correctly. Ghostscript is required for PDF annotation.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Assignment_activity
- https://docs.moodle.org/501/en/Using_Assignment
- https://docs.moodle.org/501/en/Assignment_FAQ
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
- https://docs.moodle.org/501/en/Timeline_block
- https://docs.moodle.org/501/en/Calendar
- https://docs.moodle.org/501/en/Document_converters
- https://docs.moodle.org/501/en/File_picker
- https://docs.moodle.org/501/en/Grade_points
- https://docs.moodle.org/501/en/Advanced_grading_methods
- https://docs.moodle.org/501/en/Activity_completion
- https://docs.moodle.org/501/en/Restrict_access
- https://docs.moodle.org/501/en/Notifications
- https://docs.moodle.org/501/en/Common_module_settings
- https://docs.moodle.org/501/en/Tags
- https://docs.moodle.org/501/en/Competencies
- https://docs.moodle.org/501/en/Multi-language_content_filter
- https://docs.moodle.org/501/en/Capabilities/mod/assign:viewblinddetails
- https://docs.moodle.org/501/en/Capabilities/moodle/site:viewanonymousevents
- https://docs.moodle.org/501/en/Capabilities/mod/assign:exportownsubmission
- https://docs.moodle.org/501/en/Capabilities/mod/assign:grade
- https://docs.moodle.org/501/en/Capabilities/mod/assign:submit
- https://docs.moodle.org/501/en/Capabilities/mod/assign:view
