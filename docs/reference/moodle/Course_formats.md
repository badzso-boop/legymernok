<!-- Forrás: https://docs.moodle.org/501/en/Course_formats · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Course formats

## What is a course format?
- The layout of a course. Teachers choose it in Course navigation > Settings > Course format.
- Admins can enable/disable/delete formats and set their display order at Site administration > Plugins > Course formats > Manage course formats.
- From the same admin page (edit links of Custom and Weekly sections), admins can turn indentation of course items on/off and reset existing indentation.

## Standard course formats
### Custom sections
- Course split into sections with teacher-defined titles; content/activities go into each section.
- Best for objective-based courses where objectives take varying time (e.g. scaffolded learning).
- Initial number of sections: "Number of sections (numsections)" at Site administration > Courses > Course default settings.

### Weekly sections
- Sections correspond to weeks starting from the course start date; the current week is highlighted.
- Best when all students work on the same material at the same time.
- The course start date must be correct (important when restoring a course for a new cohort).
- **Course relative dates** feature can show section dates relative to each student's own start.
- Initial number: "Maximum initial number of sections (maxinitialsections)" at Site administration > Plugins > Weekly sections.

#### Show one section per page
- Setting: Course settings > Course format > Course layout > "Show one section per page" (Weekly/Custom sections only).
- Course home lists only section names, descriptions and activity counts (clickable); opening a section shows only that section, other sections are reached via the Course index on the left.

### Single activity
- One section containing one activity; a dropdown selects the activity type.
- New in Moodle 5.1: the **Additional activities block** lets teachers add further activities to such a course.

### Social
- Legacy format centred on a forum.
- Disabled by default from Moodle 5.1 and scheduled for removal.
- Recommended replacement: Single activity format set to Forum + Additional activities block.

## Additional course formats
- Community-contributed formats are available in the Moodle plugins directory (moodle.org).

## Kapcsolódó oldalak
- https://docs.moodle.org/501/en/Course_relative_dates
- https://docs.moodle.org/501/en/Additional_activities_block
- https://docs.moodle.org/501/en/Category:New_features
