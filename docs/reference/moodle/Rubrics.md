<!-- Forrás: https://docs.moodle.org/501/en/Rubrics · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Rubrics

## About rubrics

- A rubric is an advanced grading method. It is a grid of **criteria** (rows) against **achievement levels** (cells), and each level is worth a number of points.
- The assessor picks one level for each criterion. The points are summed, then converted to the final grade by comparing the total with the lowest and highest possible totals.

## Enable a rubric in your assignment

- **At setup:** In assignment settings > Grade, set *Grading method* to **Rubric**. *Maximum grade* then scales the final grade.
- **After setup:** Go to the assignment's *Advanced grading* page and choose Rubric in *Change active grading method to*.

## Define your rubric

Use the rubric editor, reached through *Advanced grading*.

- **Define a new rubric from scratch** starts an empty rubric. An existing template can be used instead, where shared templates exist.
- **Name and description:** A short, distinctive name and an optional description.
- **Criteria and levels:** Click a criterion or level to edit it. Tab moves between cells and adds rows. Each level has a description and a point value. Criteria can be added, deleted, reordered and duplicated.
- **Rubric options:**
  - *Allow users to preview rubric:* Students see the rubric before submitting. Recommended.
  - *Remarks:* The assessor can write a free-text comment for each criterion.
  - *Hidden points:* Points per level, and optionally the final grade, can be hidden from students. The rubric then works as feedback only.
  - *Calculate grade based on the rubric having a minimum score of 0* (since 3.2): When ticked, the improved calculation is used. When unticked, the legacy calculation applies.
  - Other display options cover sorting levels and showing the score to the graded student.
- **Save options:**
  - *Save rubric and make it ready:* Activates the rubric.
  - *Save as draft:* Saves without activating.
- **Notes:**
  - Negative points are allowed, for example as a late penalty.
  - A criterion's weight comes from its point values. Doubling a criterion's level points doubles its influence.

## Grading submissions with a rubric

1. Open the assignment and click **Grade**.
2. The grading page shows the first student's work next to the rubric. An expand icon enlarges the rubric, and clicking it again docks it.
3. For each criterion, click the chosen level cell. The selection is shaded pale green by default.
4. If Remarks are enabled, add a comment per criterion.
5. Save changes.

- Feedback comments and feedback files can be given alongside the rubric.
- Every criterion must have a level selected, otherwise the grade cannot be calculated.
- When re-grading, the previous selection is shown shaded pink by default.
- Students may need to scroll down their submission status page to find the completed rubric and remarks.

## Grade calculation

- The normalised score is:
  `Σ(selected points − criterion minimum) / Σ(criterion maximum − criterion minimum)`
  This is then multiplied by the maximum grade.
- **Example:** Two criteria, each with levels 1–4. Selections 2 and 3 give (1 + 2) / (3 + 3) = 50%.
- Choosing the lowest level for every criterion maps to 0%, not to the raw sum of points. This can be counter-intuitive.

## How students access the rubric

- If *Allow users to preview rubric* is ticked, students see the rubric in the assignment information before they submit.

## How teachers access the rubric

- Teachers see the rubric when they open a student's submission from *View all submissions*.
- To show it on the grading page by default, an admin can set the capability `mod/assign:viewownsubmissionsummary` to Allow for editing teachers, either in the assignment or site-wide.

## FAQ

- **Edit a rubric:** *Advanced grading > Edit the current form definition*.
- **Copy rows:** Use the *duplicate* button on a criterion row.
- **Use a different rubric:** Delete the current form under Advanced grading, then create or pick another.
- **Odd totals:** If a criterion has no 0-point level, or uses negative points, use the option that assumes a minimum of 0 points when converting the rubric score.

## See also

- Advanced grading methods
- Mount Orange demo (student and teacher views)
- External resources: a Wikipedia article on rubrics, RubiStar (a free rubric builder), and a blog post on marking with rubrics in Moodle.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Advanced_grading_methods
- https://docs.moodle.org/501/en/Marking_guide
- https://docs.moodle.org/501/en/Grades
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
- https://docs.moodle.org/501/en/Capabilities/mod/assign:viewownsubmissionsummary
