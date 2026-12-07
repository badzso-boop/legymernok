<!-- Forrás: https://docs.moodle.org/501/en/Safe_exam_browser · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Safe Exam Browser

## Features

SEB is a customised, open-source (Mozilla Public Licence) browser for Windows, macOS and iOS; the quiz has built-in settings to require it.

### Scope and functionality

- **Platforms:** Windows 7/8.1/10/11; macOS 10.7+ (10.11+ recommended); iOS 9.3.5+.
- Must be installed on the student's device.
- Similar to the quiz "Browser security" (full-screen pop-up with JS security) option but more effective as local software.
- Quiz can only be attempted in SEB.
- No URL/search field; back/forward and reload can be disabled.
- Cannot be quit until the test is submitted.
- Switching to other apps disabled by default; specific third-party apps can be allowed.
- Shortcuts (Win+Tab, Alt+Tab, Ctrl+Alt+Del, Alt+F4, Print Screen, Cmd+Tab) disabled/ineffective; screenshots disabled.
- Clipboard cleared on start and quit; right-click context menu disabled.
- URL filter can allow specific sites/pages/resources.
- Spell checking and dictionary lookup disabled by default, optionally allowed.

**Configuration file:** students need an SEB config file with the rules, made with the SEB config tool or directly in Moodle.

**Quiz page options (config created in Moodle):**
1. Download SEB (default: official download page).
2. Launch SEB, which applies settings and opens the quiz (works from another browser only with SEB 3.0.1 Win / 2.1.5pre2 macOS or later; otherwise download and open the config).
3. Download the configuration file (also usable as a template).
4. Return to the course.

**Validation:**
- **Browser Exam Keys:** one or more keys validating which SEB versions/configs may access the quiz.
- **Config Key:** Moodle sends a Config Key HTTP header; combined with the request URL into a SHA256 hash. Min versions macOS 2.1.5pre2, Windows 2.4, iOS 2.1.16. Calculated automatically; easier than Browser Exam Keys.

### Safe Exam Browser settings

- **Require the use of Safe Exam Browser:**
  - *No*;
  - *Yes – Configure manually* (no template; set in quiz settings);
  - *Yes – Use an existing template* (admin template; manual settings override template values; only shown if an enabled template exists);
  - *Yes – Upload my own config* (teacher uploads a file; manual settings/templates disabled);
  - *Yes – Use SEB client config* (Moodle holds no config; any SEB config accepted; file distributed separately, like ≤3.8).
- **Safe Exam Browser config template:** which template (only with "Use an existing template").
- **Show Safe Exam Browser download button:** on the quiz start page (manual, template, upload, client config).
- **Show Exit Safe Exam Browser button, configured with this quit link:** quit link creates an "Exit SEB" button after submission (no password needed); empty hides it (manual).
- **Ask user to confirm quitting:** confirmation for the quit link (not for Quit button/Ctrl-Q/close) (manual).
- **Enable quitting of SEB:** allow Quit button, Ctrl-Q, close button (manual or template).
- **Quit password:** required to quit via those controls; otherwise only confirmation (manual or template).
- **Enable reload in exam:** reload via task bar, toolbar, iOS side menu, F5/Cmd+R; offline caching may fail if reloaded without internet (manual).
- **Show SEB task bar** (manual).
- **Show reload button**, **Show time**, **Show keyboard layout**, **Show Wi-Fi control**, **Enable audio controls** — task bar controls (manual + task bar shown).
- **Mute on startup** (manual + task bar + audio controls).
- **Enable spell checking** (manual).
- **Enable URL filtering** (manual); **Filter also embedded content**; **Expressions allowed** / **Regex allowed** (matching URLs allowed); **Expressions blocked** / **Regex blocked** (matching URLs blocked) — all require URL filtering on.
- **Allowed browser exam keys:** one per line; empty = no check. With "Upload my own config" or "Use SEB client config". With uploaded configs Moodle changes the Start URL/format, so keys must be recalculated from the re-downloaded config per SEB version (not needed with client config). Config Key is simpler.

### What setting prevails

- Moodle interface value overrides the template value; an empty interface value still overrides/resets the template value.
- Examples: template yes + Moodle yes → yes; template quit password 123 + Moodle 456 → 456; template 123 + Moodle empty → no password; Moodle "no" with nothing in template → no; nothing anywhere → no.

## Site administration settings

*Site administration > Plugins > Activity modules > Quiz > Safe Exam Browser templates*.

### Templates

Reusable SEB configs managed by admins (or users with the capability).

#### Create a template:

1. Create a quiz and set SEB options.
2. On the quiz page choose "Download Configuration".
3. "Add new template" form: upload the .seb file.
4. Save.

#### Editing a template

- Shows contents as raw plist XML (hard to edit).

### General settings

- **Auto-configure SEB:** forces SEB to reconfigure when opening the quiz.
- **Show Safe Exam Browser config links:** whether to show config links when access is blocked, and protocol (seb:// or http://).
- **Safe Exam Browser download link:** download URL.
- **Quiz password required:** every SEB quiz must have a password.
- **Display blocks before starting quiz** / **Display blocks after finishing quiz**.

### Capabilities

- One `quizaccess/seb:manage_*` capability per SEB setting (client config, configure manually, config file, URL filtering, browser exam keys, reload, spell checking, quit, audio, expressions/regex allowed/blocked, embedded content, quit link, mute, quit password, require SEB, keyboard layout, reload button, task bar, time, Wi-Fi, download link, template, confirm quit), plus `quizaccess/seb:managetemplates`.

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_usesebclientconfig
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_configuremanually
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_filemanager_sebconfigfile
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_activateurlfiltering
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_allowedbrowserexamkeys
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_allowreloadinexam
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_allowspellchecking
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_allowuserquitseb
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_enableaudiocontrol
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_expressionsallowed
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_expressionsblocked
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_filterembeddedcontent
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_linkquitseb
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_muteonstartup
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_quitpassword
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_regexallowed
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_regexblocked
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_requiresafeexambrowser
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_showkeyboardlayout
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_showreloadbutton
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_showsebtaskbar
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_showtime
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_showwificontrol
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_showsebdownloadlink
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_templateid
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:manage_seb_userconfirmquit
- https://docs.moodle.org/501/en/Capabilities/quizaccess/seb:managetemplates
