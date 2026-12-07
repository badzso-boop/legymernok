<!-- Forrás: https://docs.moodle.org/501/en/Moodle_XML_format · letöltve: 2026-12-01 · összefoglaló (nem szó szerinti másolat) -->
# Moodle XML format

## A word about validity (and CDATA)

- The parser assumes well-formed XML and reports no errors — validate hand-written files first (e.g. open in a browser).
- Embedded HTML must be wrapped in CDATA:

```xml
<questiontext format="html">
  <text><![CDATA[ ...HTML here... ]]></text>
</questiontext>
```

## Overall structure of XML file

- `<?xml version="1.0" ?>` must be the very first line; root `<quiz>` contains any number of `<question>` elements. File must be UTF-8. Exporting sample questions is a good way to learn the format.
- **Categories:** a dummy `<question type="category">` sets the category for following questions; path `$course$/Name`; created if missing (requires "Get category from file" on import); several category entries allowed.

```xml
<question type="category">
  <category><text>$course$/XXXX</text></category>
</question>
```

## Tags common to all question types

- `type` attribute: `multichoice`, `truefalse`, `shortanswer`, `matching`, `cloze`, `essay`, `numerical`, `description` (plus `category`).
- Required: `<name>` and `<questiontext>`; `format` attribute = `html` (default), `moodle_auto_format`, `plain_text`, `markdown`.

```xml
<question type="multichoice">
  <name><text>Name of question</text></name>
  <questiontext format="html"><text>What is the answer?</text></questiontext>
  ...
</question>
```

- Optional: `<tags>` (`<tag><text>…</text></tag>`), `<penalty>`, `<generalfeedback>`, `<defaultgrade>`, `<hidden>`.
- Images: `<image>` URL, optionally `<image_base64>` data. 1.9 exports may only have relative URLs; 2.x/3.x exports usually embed files.

## Multiple choice

- Each choice is `<answer fraction="…">` (100 correct, 0 wrong) with `<text>` and optional `<feedback>`.
- Extra: `<single>` true (radio) / false (checkboxes), `<shuffleanswers>` 1/0, `<correctfeedback>`, `<partiallycorrectfeedback>`, `<incorrectfeedback>`, `<answernumbering>` none/abc/ABCD/123.

```xml
<answer fraction="100"><text>The correct answer</text><feedback><text>Correct!</text></feedback></answer>
<answer fraction="0"><text>A distractor</text><feedback><text>Ooops!</text></feedback></answer>
<shuffleanswers>1</shuffleanswers><single>true</single><answernumbering>abc</answernumbering>
```

## True/false

- Two answers with text `true` and `false`, fraction 100/0, optional feedback.

## Short answer

- One `<answer>` per accepted alternative with own fraction/feedback; `<usecase>` 1 = case-sensitive, 0 = not.

## Numerical response

- `<answer fraction="100"><text>23</text><feedback>…</feedback></answer>`; optional `<tolerance>`; `<unit>` elements with multipliers (e.g. metres ×1000 when main answer is km).
- Deprecated (<1.7.2): `<fraction>` element with 0–1 value, answer without `<text>` — still importable.

## Matching

- `<shuffleanswers>`; each pair a `<subquestion>` with `<text>` (item) and `<answer><text>` (match). No feedback/weights.

```xml
<subquestion>
  <text>1st item of pair 1</text>
  <answer><text>2nd item of pair 1</text></answer>
</subquestion>
```

## Essay

- One `<answer fraction="0"><text></text></answer>`; no answer/grade. Deprecated old format still imports.

## Other question types

### Cloze

- Supported; relies on Cloze syntax in `<questiontext>` (no details on this page).

### Description response type

- Only the common header elements.

### Random matching

- Cannot be imported/exported.

## Text formats

- `format` attribute goes on the parent of `<text>` (historical quirk). Values `html`, `moodle_auto_format`, `plain_text`, `markdown` (↔ FORMAT_* constants). Missing on questiontext → `html`; other parts inherit the questiontext format. Default changed from moodle_auto_format to html around Nov 2011.

## Useful utilities

- Cross XML format plugin (convert between question types); online Moodle XML converter (vletools.com); R script spreadsheet → XML (multichoice, shortanswer, truefalse; tested 3.7); R/exams; getmarked (Google Forms ↔ Moodle).

## See also

- Aiken format; Import and export FAQ; Frank Ralf/Moodle XML1 (WIP).

## Kapcsolódó oldalak

- https://docs.moodle.org/501/en/Quiz_module
- https://docs.moodle.org/501/en/Formatting_options
- https://docs.moodle.org/501/en/Aiken_format
- https://docs.moodle.org/501/en/Import_and_export_FAQ
- https://docs.moodle.org/501/en/User:Frank_Ralf/Moodle_XML1
