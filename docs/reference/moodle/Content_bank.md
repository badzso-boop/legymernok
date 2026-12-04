<!-- Forrás: https://docs.moodle.org/501/en/Content_bank · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Content bank

## 1. What is the content bank?
- "An area in Moodle where content (currently H5P content) may be stored, edited and created."
- A Content bank repository makes these files reachable from the file picker too.

## 2. Where is the content bank?
- Boost-based themes: Course navigation > More > Content bank.
- Classic-based themes: Site pages.
- An icon at the top right toggles a **list view**.
- Via the file picker, the Content bank repository lets teachers find and add H5P files to courses.

## 3. How does the content bank work?
- **Add** button: create new H5P content with the built-in editor.
- **Edit**: open existing content for changes.
- **Upload**: upload existing `.h5p` packages, then edit them.
- H5P content types (libraries) are downloaded automatically via cron; they can also be added manually by uploading `.h5p` files.

## 4. H5P options
- **More** dropdown on an item gives extra actions.
- **Copy content**: creates an editable duplicate.

## 5. Content bank custom fields
- If an admin defined custom fields, teachers see/fill them when creating or editing H5P content.

## 6. Searching the content bank
- Search field searches H5P content within the current course.
- When adding an H5P activity, content in other courses/categories can be searched, depending on permissions.

## 7. Viewing unlisted content in the content bank
- Teachers can mark their own content **listed** or **unlisted** from a dropdown and always see their own unlisted items.
- Seeing others' unlisted content requires the "View unlisted content" capability (applies to the content bank and the file picker).
- Users with that capability get a show/hide checkbox for unlisted content.

## 8. Restoring a course with a content bank
- Content bank items are restored together with the course.
- The user performing the restore becomes owner of those items; ownership determines who can edit/delete them (together with the "delete any" / "manage any" capabilities).

## 9. Admin settings
- **Manage content types**: enable/disable content types (Site administration > Plugins > Content bank).
- **Content bank custom fields**: define custom fields for teachers.
- **Repository name**: rename the Content bank repository (Site administration > Repositories > Content bank).

## 10. Capabilities
### Repository: Content bank
- Access course category content bank files (`repository/contentbank:accesscoursecategorycontent`) – manager, course creator.
- Access system content bank files (`repository/contentbank:accessgeneralcontent`) – authenticated user.
- Access course content bank files (`repository/contentbank:accesscoursecontent`) – manager, course creator, teacher.
- View content bank repository (`repository/contentbank:view`) – manager, course creator, teacher.
- View unlisted content from the repository – manager, course creator.

### Course
- Access the content bank (`moodle/contentbank:access`) – manager, course creator, teacher.
- Delete any content (`moodle/contentbank:deleteanycontent`) – manager, course creator.
- Delete content from own content bank (`moodle/contentbank:deleteowncontent`) – authenticated user.
- Manage any content (`moodle/contentbank:manageanycontent`) – manager, course creator.
- Manage own content (`moodle/contentbank:manageowncontent`) – manager, course creator, teacher.
- Upload new content (`moodle/contentbank:upload`) – manager, course creator, teacher.
- Create/edit content using a content type editor (`moodle/contentbank:useeditor`) – manager, course creator.
- Download content (`moodle/contentbank:downloadcontent`) – manager, course creator, teacher.

### H5P
- Access H5P content in the content bank (`contenttype/h5p:access`) – manager, course creator, teacher.
- Upload new H5P content (`contenttype/h5p:upload`) – manager, course creator, teacher.
- Create/edit content using the H5P editor (`contenttype/h5p:useeditor`) – manager, course creator, teacher.

## Kapcsolódó oldalak
- https://docs.moodle.org/501/en/H5P
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:viewunlistedcontent
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:deleteanycontent
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:manageanycontent
- https://docs.moodle.org/501/en/Capabilities/repository/contentbank:accesscoursecategorycontent
- https://docs.moodle.org/501/en/Capabilities/repository/contentbank:accessgeneralcontent
- https://docs.moodle.org/501/en/Capabilities/repository/contentbank:accesscoursecontent
- https://docs.moodle.org/501/en/Capabilities/repository/contentbank:view
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:access
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:deleteowncontent
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:manageowncontent
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:upload
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:useeditor
- https://docs.moodle.org/501/en/Capabilities/moodle/contentbank:downloadcontent
- https://docs.moodle.org/501/en/Capabilities/contenttype/h5p:access
- https://docs.moodle.org/501/en/Capabilities/contenttype/h5p:upload
- https://docs.moodle.org/501/en/Capabilities/contenttype/h5p:useeditor
