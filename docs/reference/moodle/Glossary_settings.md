<!-- Forrás: https://docs.moodle.org/501/en/Glossary_settings · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Glossary settings

## General

- **Name, Description:** Optionally shown on the course page.
- **Is this glossary global?** Visible to admins only. Entries of a global glossary are auto-linked across the whole site. It can live in any course, but the front page is recommended.
- **Glossary type:** *Main* or *Secondary*. A course can have only one main glossary. Entries from secondary glossaries can be exported to the main one with the "Export to main glossary" icon.

## Entries

- **Approved by default:** If Yes, student entries are published immediately. If No, a teacher must approve each entry.
- **Always allow editing:** If Yes, students can always edit their own entries. If No, only within the editing period set in Site policies.
- **Duplicate entries allowed:** The same concept may have several entries.
- **Allow comments on entries:** Comments below definitions. Comments must be enabled site-wide.
- **Automatically link glossary entries:** Works with the Glossary auto-linking filter (an admin must enable it).
  - Concepts are linked wherever they appear in the course: forum posts, resources, summaries, and so on.
  - Linking must also be enabled on each entry.
  - Text can be excluded with `<nolink>` tags.
  - Category names are linked too.

## Appearance

- **Display format:**
  - *Simple, dictionary style:* Separate entries like a dictionary. No author shown, attachments as links.
  - *Continuous without author:* Entries run on with no separators except the editing icons (depends on the theme).
  - *Full with author:* Forum-like, with author and date. Attachments as links.
  - *Full without author:* Forum-like, without the author. Attachments as links.
  - *Encyclopedia:* Like Full with author, but attached images are shown inline.
  - *Entry list:* Concepts listed as links.
  - *FAQ:* Adds "QUESTION" and "ANSWER" labels automatically.
- **Format comparison:**
  - Entry list, Simple and Continuous show the concept, definition and images, with attachments as links.
  - FAQ and Full without author add the date.
  - Full with author adds the author and date.
  - Encyclopedia shows everything, with attachments inline.
- **Approval display format:** The format used when reviewing entries for approval. For example, a tutor sees authors while students see anonymous entries.
- **Entries shown per page:** Default 10. Set it to 1 to show one definition at a time.
- **Show alphabet links:** Browse by letter.
- **Show 'ALL' link:** All entries on one page.
- **Show 'Special' link:** Entries starting with special characters such as @ or #.
- **Allow print view:** A printer-friendly link for students. Teachers always have it.

## Ratings

- **Roles with permission to rate:** Entries can be rated on a scale. Only teachers by default. Students can be given the permission under the glossary's More > Permissions.
- **Aggregate type and scale:** How ratings combine into a grade. Ratings go to the gradebook.
- **Grade to pass:** Can be combined with activity completion and restrict access to gate follow-up activities.

## RSS

Only shown if RSS is enabled site-wide and for the glossary module.

- **RSS feed for this activity:** None, concepts with authors, or concepts without authors.
- **Number of RSS recent articles:** How many of the latest entries appear in the feed. Older ones drop off. Busy glossaries need a higher number.
- When enabled, an "RSS feed for this glossary" item appears in the action menu. It outputs XML for feed readers.

## Grade

- Collapsed by default. Sets the gradebook category for ratings.

## Other settings

- Common module settings, Restrict access, Activity completion, Tags and Competencies, depending on configuration.

## Glossary permissions

- Role overrides are managed under Glossary administration > Permissions.

## Site administration settings

- Defaults for glossary and entry options are under Site administration > Plugins > Activity modules > Glossary.
- Display formats can be hidden with the eye icon, which reduces the choices offered to teachers.
- Each format's configure icon sets options such as the default sort order and which browsing tabs are visible. For example, formats without authors can hide "Browse by author".

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Glossary_activity
- https://docs.moodle.org/501/en/Using_Glossary
- https://docs.moodle.org/501/en/Glossary_FAQ
- https://docs.moodle.org/501/en/Glossary_auto-linking_filter
- https://docs.moodle.org/501/en/Site_policies
- https://docs.moodle.org/501/en/Managing_filters
- https://docs.moodle.org/501/en/Scales
- https://docs.moodle.org/501/en/Gradebook
- https://docs.moodle.org/501/en/Activity_completion
- https://docs.moodle.org/501/en/Restrict_access
- https://docs.moodle.org/501/en/XML
- https://docs.moodle.org/501/en/Common_module_settings
- https://docs.moodle.org/501/en/Tags
- https://docs.moodle.org/501/en/Competencies
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
