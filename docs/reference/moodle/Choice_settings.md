<!-- Forrás: https://docs.moodle.org/501/en/Choice_settings · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Choice settings

## General

- **Name, Description:** The question or statement students respond to. It can optionally be shown on the course page.
- **Display mode for the options:** *Horizontal* suits a few options, *vertical* suits many.

## Options

- **Allow choice to be updated:** Students can change their answer after submitting.
- **Allow more than one choice to be selected:** Off gives single choice (radio buttons). On gives multiple choice (checkboxes).
- **Limit the number of responses allowed:** Caps how many students can pick each option.
  - A limit of 0 for an option means nobody can pick it when limiting is on.
  - In group mode, the limit applies per group.
- **Show available spaces:** With limits on, each option shows its remaining capacity and how many have already chosen it.
- **Option 1…n (Choices):** The answer options. Each can have its own limit.

## Availability

- **Allow responses from / Allow responses until:** The window in which students can respond.
- **Show preview:** Students can see the options before the window opens.

### Results

- **Publish results:** Whether and when students see the results:
  - do not publish,
  - after the student answers,
  - after the choice is closed, or
  - always.
- **Privacy of results:** Results are shown anonymously or with names.
- **Show column for unanswered:** Adds a column listing students who have not responded yet, useful for quick checks.
- **Include responses from inactive/suspended users:** Whether these responses are counted. Depends on the organisation's policy.

## Downloading results

- Teachers open *View … responses* and export to ODS, Excel or plain text.

## Other settings

- Depending on site and course configuration: Common module settings, Restrict access, Activity completion, Tags and Competencies.
- If the Choice does not display as expected, check the site settings.

## Site administration settings

- Whether a description is required is set in the common Activity modules settings.
- **Choice capabilities:**
  - `mod/choice:downloadresponses`: download responses
  - `mod/choice:deleteresponses`: delete responses
  - `mod/choice:readresponses`: read responses
  - `mod/choice:choose`: record a choice
  - `mod/choice:addinstance`: add a new choice

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Choice_activity
- https://docs.moodle.org/501/en/Using_Choice
- https://docs.moodle.org/501/en/Choice_FAQ
- https://docs.moodle.org/501/en/Activities
- https://docs.moodle.org/501/en/Managing_a_Moodle_course
- https://docs.moodle.org/501/en/Common_module_settings
- https://docs.moodle.org/501/en/Restrict_access
- https://docs.moodle.org/501/en/Activity_completion
- https://docs.moodle.org/501/en/Tags
- https://docs.moodle.org/501/en/Competencies
- https://docs.moodle.org/501/en/Capabilities/mod/choice:downloadresponses
- https://docs.moodle.org/501/en/Capabilities/mod/choice:deleteresponses
- https://docs.moodle.org/501/en/Capabilities/mod/choice:readresponses
- https://docs.moodle.org/501/en/Capabilities/mod/choice:choose
- https://docs.moodle.org/501/en/Capabilities/mod/choice:addinstance
