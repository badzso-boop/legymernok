<!-- Forrás: https://docs.moodle.org/501/en/H5P · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# H5P

## 1. About H5P
- H5P is an HTML5 package format for interactive content (interactive videos, quizzes, presentations, etc.).
- Content can be created in the Content bank, on h5p.com, or in the LUMI desktop app, then added as an H5P activity or embedded into other activities/resources.
- For summative assessment (exams) the docs recommend the Quiz activity instead of H5P, for security reasons.

## 2. Creating and editing H5P content in the Content bank
- Open the Content bank from course navigation (Boost: navigation drawer / "More"; Classic: Site pages in the Navigation block).
- Click **Add** and choose a content type to start the H5P editor.

## 3. Creating and editing H5P content elsewhere
- Content can be authored on h5p.com, in LUMI (Windows/Mac/Linux desktop app), or on CurrikiStudio (open-source H5P authoring server).
- Download the resulting `.h5p` file before uploading to Moodle.
- Upload limits (incl. the course max file size) may block large H5P files.
- The Moodle server must have the matching H5P libraries installed, otherwise the content will not work.
- Files copied to the server via FTP can be reached through the File system repository and then uploaded to the Content bank.

## 4. Creating H5P resources from Moodle standard questions
- The "Repurpose resources" content-type plugin converts certain standard question types into H5P content:
  - Essay → H5P Essay
  - Multiple Choice → H5P Multiple Choice
  - Short answer → H5P Guess the Answer
  - True/False → H5P True/False
- All questions of a question category can be imported together into a Column, Single Choice Set, Dialog Cards or Flash Cards content.
- The created content lands in the Content bank, where it can be edited and combined with other content via copy/paste.

### 4.1 Add an activity or create a resource?
- Drag-and-dropping an `.h5p` file onto the course page asks whether to create an **H5P activity** or a **File resource**.
- An H5P *resource* is just a downloadable file; an H5P *activity* is interactive for students (and can be graded).

## 5. Adding an H5P activity to a course
- See the H5P activity page for the setup steps.

## 6. Embedding H5P into other activities
- The text editor has an **H5P button** (usable e.g. in Lesson or Book).
- Steps: click the H5P button → Browse repositories → pick the H5P file in the Content bank → choose to make a **copy** or a **shortcut (alias)** → select file → set display options (incl. "Auto-play in mobile app") → Insert.
- A shortcut stays linked to the original: edits made in the Content bank update every embedded instance.

## 7. Using H5P content in languages other than English
- As of April 2021, the Content bank shows content-type names/descriptions only in English.
- LUMI can display them in other languages. See "Translating plugins".

## 8. Admin settings
- The **Display H5P filter** must be enabled; external sources (e.g. h5p.com) must be listed as *allowed sources* in the filter settings for H5P to render inside other activities.

### 8.1 Manage H5P content types
- Location: Site administration > H5P > Manage H5P content types.
- A scheduled task downloads content types (libraries) from h5p.org automatically; check that it is enabled and has run (especially after an upgrade).
- If the task cannot run, admins can upload the library files manually.
- Without the libraries, teachers get an error when uploading H5P content.
- Admins can disable specific content types (e.g. those duplicating quiz functionality).

### 8.2 H5P settings (Site administration > H5P > H5P settings)
#### 8.2.1 H5P framework handler
- Selects which version of the H5P framework (core library) Moodle uses.
#### 8.2.2 Custom CSS
- A text field for CSS applied to all H5P content (example: changing the colour of presentation slide titles).
- Available from Moodle 4.3.3+ (Build 20240223, version 2023100903.02).

## 9. Capabilities
- Add embedded H5P (Atto plugin) — default: Teacher.
- Set H5P display options (`moodle/h5p:setdisplayoptions`) — default: Teacher.
- Manage H5P content types (`moodle/h5p:updatelibraries`) — default: Manager only.
- Deploy H5P content (`moodle/h5p:deploy`) — default: Manager and Teacher.

## 10. See also
- H5P activity, H5P FAQ, LUMI, a comparison chart of H5P vs. quiz questions, a MoodleMoot 2020 video, H5P.org's own Moodle documentation, and a discussion on why H5P should not be used for high-stakes assessment.

## Kapcsolódó oldalak
- https://docs.moodle.org/501/en/H5P_activity
- https://docs.moodle.org/501/en/H5P_FAQ
- https://docs.moodle.org/501/en/Content_bank
- https://docs.moodle.org/501/en/Quiz_activity
- https://docs.moodle.org/501/en/File_system_repository
- https://docs.moodle.org/501/en/Repurpose_resources_content_type_plugin
- https://docs.moodle.org/501/en/Essay_question_type
- https://docs.moodle.org/501/en/Multiple_Choice_question_type
- https://docs.moodle.org/501/en/Short-Answer_question_type
- https://docs.moodle.org/501/en/True/False_question_type
- https://docs.moodle.org/501/en/Resources
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Lesson
- https://docs.moodle.org/501/en/Book
- https://docs.moodle.org/501/en/Text_editor
- https://docs.moodle.org/501/en/Display_H5P_filter
- https://docs.moodle.org/501/en/Translating_plugins
- https://docs.moodle.org/501/en/Capabilities/moodle/h5p:setdisplayoptions
- https://docs.moodle.org/501/en/Capabilities/moodle/h5p:updatelibraries
- https://docs.moodle.org/501/en/Capabilities/moodle/h5p:deploy
- https://docs.moodle.org/501/en/Managing_content
- https://docs.moodle.org/501/en/Working_with_files
- https://docs.moodle.org/501/en/Repositories
- https://docs.moodle.org/501/en/Working_with_media
- https://docs.moodle.org/501/en/Filters
- https://docs.moodle.org/501/en/Category:H5P
