import React, { useMemo, useState } from "react";
import { Box, Button, Checkbox, FormControlLabel, IconButton, MenuItem, TextField, Tooltip, Typography } from "@mui/material";
import { ArrowDown, ArrowUp, ChevronDown, ChevronRight, Trash2 } from "lucide-react";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";
import HtmlTextField from "./HtmlTextField";
import { retroFieldSx } from "./retroFieldSx";
import MultiChoiceEditor from "./MultiChoiceEditor";
import TrueFalseEditor from "./TrueFalseEditor";
import BlanksEditor from "./BlanksEditor";
import DragTextEditor from "./DragTextEditor";
import {
  QS_CHILD_TYPES,
  QS_MAX_QUESTIONS,
  childSummary,
  isQsChildType,
  newQuestionSetChild,
  validateQuestionSetDetailed,
  type OverrideChoice,
  type QsChildType,
} from "./questionSetModel";
import { h5pTypeLabelKeys, machineName } from "../players/typeLabels";
import type {
  BlanksContent,
  DragTextContent,
  H5PJson,
  MultiChoiceContent,
  QuestionSetChild,
  QuestionSetContent,
  TrueFalseContent,
} from "../../../types/h5p";

interface Props {
  value: QuestionSetContent;
  onChange: (next: QuestionSetContent) => void;
}

const captionSx = { color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 } as const;
const iconSx = { color: retroQuiz.muted } as const;
const outlinedSx = { fontFamily: retroQuiz.font, borderColor: retroQuiz.amber, color: retroQuiz.amber, borderRadius: 0 } as const;
const checkboxSx = { color: retroQuiz.control, "&.Mui-checked": { color: retroQuiz.amber } } as const;
const labelSx = { fontFamily: retroQuiz.font, fontSize: "0.85rem", color: retroQuiz.muted } as const;

/** A gyermek saját okos szerkesztője. */
const ChildEditor: React.FC<{ child: QuestionSetChild; onChange: (params: H5PJson) => void }> = ({ child, onChange }) => {
  switch (machineName(child.library)) {
    case "H5P.MultiChoice":
      return <MultiChoiceEditor value={child.params as MultiChoiceContent} onChange={onChange} />;
    case "H5P.TrueFalse":
      return <TrueFalseEditor value={child.params as TrueFalseContent} onChange={onChange} />;
    case "H5P.Blanks":
      return <BlanksEditor value={child.params as BlanksContent} onChange={onChange} />;
    case "H5P.DragText":
      return <DragTextEditor value={child.params as DragTextContent} onChange={onChange} />;
    default:
      return null;
  }
};

/**
 * Kérdéssor szerkesztő (plans/h5p-design/13-question-set.md 7.): bevezető oldal, kérdések listája fel/le/törlés
 * gombokkal, új kérdésnél típusválasztó (a kérdéssor-gyermekként használható natív típusok), a kijelölt kérdés a
 * gyermek saját szerkesztőjével nyílik. Az importált tartalom többi mezője (szövegek, videók stb.) érintetlen marad.
 */
const QuestionSetEditor: React.FC<Props> = ({ value, onChange }) => {
  const { t } = useTranslation();
  const questions = useMemo(() => value.questions ?? [], [value.questions]);
  const [open, setOpen] = useState<number | null>(null);
  const intro = value.introPage ?? {};
  const endGame = value.endGame ?? {};
  const override = value.override ?? {};
  const problem = validateQuestionSetDetailed(value);

  const setQuestions = (next: QuestionSetChild[]) => onChange({ ...value, questions: next });
  const setChildParams = (i: number, params: H5PJson) =>
    setQuestions(questions.map((q, j) => (j === i ? { ...q, params } : q)));
  const move = (i: number, d: -1 | 1) => {
    const next = [...questions];
    [next[i], next[i + d]] = [next[i + d], next[i]];
    setQuestions(next);
    if (open === i) setOpen(i + d);
    else if (open === i + d) setOpen(i);
  };
  const remove = (i: number) => {
    setQuestions(questions.filter((_, j) => j !== i));
    if (open === i) setOpen(null);
    else if (open !== null && open > i) setOpen(open - 1);
  };
  const add = (type: QsChildType) => {
    setQuestions([...questions, newQuestionSetChild(type)]);
    setOpen(questions.length);
  };

  const setOverride = (key: "retryButton" | "showSolutionButton", choice: OverrideChoice) => {
    const next = { ...override } as Record<string, unknown>;
    if (choice) next[key] = choice;
    else delete next[key];
    onChange({ ...value, override: next as QuestionSetContent["override"] });
  };

  return (
    <Box sx={{ color: retroQuiz.text, fontFamily: retroQuiz.font }}>
      <FormControlLabel
        control={<Checkbox checked={intro.showIntroPage === true} sx={checkboxSx}
          onChange={(e) => onChange({ ...value, introPage: { ...intro, showIntroPage: e.target.checked } })} />}
        label={<Typography sx={labelSx}>{t("h5p.editor.qsShowIntro")}</Typography>}
      />
      {intro.showIntroPage && (
        <Box sx={{ display: "grid", gap: 2, mt: 1, mb: 2 }}>
          <TextField size="small" label={t("h5p.editor.qsIntroTitle")} value={intro.title ?? ""} sx={retroFieldSx}
            inputProps={{ maxLength: 200 }} onChange={(e) => onChange({ ...value, introPage: { ...intro, title: e.target.value } })} />
          <HtmlTextField multiline minRows={2} label={t("h5p.editor.qsIntroText")} html={intro.introduction ?? ""} sx={retroFieldSx}
            onHtmlChange={(introduction) => onChange({ ...value, introPage: { ...intro, introduction } })} />
        </Box>
      )}

      <Typography variant="caption" sx={{ ...captionSx, mt: 2 }}>{t("h5p.editor.qsQuestions", { count: questions.length })}</Typography>
      {questions.map((q, i) => {
        const lib = machineName(q.library);
        const isOpen = open === i;
        const rowError = problem?.question === i;
        return (
          <Box key={q.subContentId ?? i} data-testid="h5p-qs-row"
            sx={{ border: `1px solid ${rowError ? retroQuiz.red : isOpen ? retroQuiz.amber : retroQuiz.border}`, mb: 1.5 }}>
            <Box sx={{ display: "flex", alignItems: "center", gap: 1, px: 1, py: 0.5 }}>
              <IconButton size="small" sx={iconSx} onClick={() => setOpen(isOpen ? null : i)}
                aria-label={t(isOpen ? "h5p.editor.qsCollapse" : "h5p.editor.qsEdit")} aria-expanded={isOpen}>
                {isOpen ? <ChevronDown size={16} /> : <ChevronRight size={16} />}
              </IconButton>
              <Box component="button" type="button" onClick={() => setOpen(isOpen ? null : i)}
                sx={{ flex: 1, minWidth: 0, textAlign: "left", bgcolor: "transparent", border: 0, color: retroQuiz.text, cursor: "pointer",
                      fontFamily: retroQuiz.font, p: 0.5, display: "flex", gap: 1, alignItems: "baseline", overflow: "hidden" }}>
                <Typography component="span" sx={{ color: retroQuiz.amber, fontFamily: retroQuiz.font, fontSize: "0.85rem", flexShrink: 0 }}>
                  {i + 1}. {t(h5pTypeLabelKeys[lib] ?? lib)}
                </Typography>
                <Typography component="span" noWrap sx={{ color: retroQuiz.muted, fontFamily: retroQuiz.font, fontSize: "0.85rem" }}>
                  {childSummary(q) || "—"}
                </Typography>
              </Box>
              <Tooltip title={t("h5p.editor.moveUp")}>
                <span><IconButton size="small" disabled={i === 0} onClick={() => move(i, -1)} sx={iconSx} aria-label={t("h5p.editor.moveUp")}><ArrowUp size={16} /></IconButton></span>
              </Tooltip>
              <Tooltip title={t("h5p.editor.moveDown")}>
                <span><IconButton size="small" disabled={i === questions.length - 1} onClick={() => move(i, 1)} sx={iconSx} aria-label={t("h5p.editor.moveDown")}><ArrowDown size={16} /></IconButton></span>
              </Tooltip>
              <Tooltip title={t("h5p.editor.removeQuestion")}>
                <IconButton size="small" onClick={() => remove(i)} sx={iconSx} aria-label={t("h5p.editor.removeQuestion")}><Trash2 size={16} /></IconButton>
              </Tooltip>
            </Box>
            {rowError && (
              <Typography sx={{ color: retroQuiz.red, fontSize: "0.8rem", px: 2, pb: 1 }}>{t(problem.key)}</Typography>
            )}
            {isOpen && (
              <Box sx={{ borderTop: `1px solid ${retroQuiz.border}`, p: { xs: 1.5, sm: 2 } }}>
                {isQsChildType(lib) ? (
                  <ChildEditor child={q} onChange={(params) => setChildParams(i, params)} />
                ) : (
                  <Typography sx={{ color: retroQuiz.red }}>{t("h5p.editor.errors.unsupportedChild")}</Typography>
                )}
              </Box>
            )}
          </Box>
        );
      })}

      <Typography variant="caption" sx={{ ...captionSx, mt: 2 }}>{t("h5p.editor.qsAddQuestion")}</Typography>
      <Box sx={{ display: "flex", flexWrap: "wrap", gap: 1, mb: 3 }}>
        {(Object.keys(QS_CHILD_TYPES) as QsChildType[]).map((type) => (
          <Button key={type} size="small" variant="outlined" sx={outlinedSx} disabled={questions.length >= QS_MAX_QUESTIONS}
            onClick={() => add(type)} data-cy={`h5p-qs-add-${type}`}>
            + {t(h5pTypeLabelKeys[type])}
          </Button>
        ))}
      </Box>

      <Typography variant="caption" sx={captionSx}>{t("h5p.editor.moreSettings")}</Typography>
      <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" }, mb: 2 }}>
        <TextField size="small" type="number" label={t("h5p.editor.passPercentage")} value={value.passPercentage ?? 50} sx={retroFieldSx}
          inputProps={{ min: 0, max: 100 }}
          onChange={(e) => onChange({ ...value, passPercentage: Math.max(0, Math.min(100, Number(e.target.value) || 0)) })} />
        <TextField size="small" select label={t("h5p.editor.qsProgressType")} value={value.progressType ?? "dots"} sx={retroFieldSx}
          onChange={(e) => onChange({ ...value, progressType: e.target.value as "dots" | "textual" })}>
          <MenuItem value="dots">{t("h5p.editor.qsProgressDots")}</MenuItem>
          <MenuItem value="textual">{t("h5p.editor.qsProgressTextual")}</MenuItem>
        </TextField>
        {(["retryButton", "showSolutionButton"] as const).map((key) => (
          <TextField key={key} size="small" select label={t(`h5p.editor.qsOverride.${key}`)} value={(override[key] as OverrideChoice) ?? ""} sx={retroFieldSx}
            SelectProps={{ displayEmpty: true }} InputLabelProps={{ shrink: true }}
            onChange={(e) => setOverride(key, e.target.value as OverrideChoice)}>
            <MenuItem value="">{t("h5p.editor.qsOverride.perQuestion")}</MenuItem>
            <MenuItem value="on">{t("h5p.editor.qsOverride.on")}</MenuItem>
            <MenuItem value="off">{t("h5p.editor.qsOverride.off")}</MenuItem>
          </TextField>
        ))}
      </Box>
      <Box sx={{ display: "flex", flexDirection: "column" }}>
        <FormControlLabel
          control={<Checkbox checked={value.disableBackwardsNavigation === true} sx={checkboxSx}
            onChange={(e) => onChange({ ...value, disableBackwardsNavigation: e.target.checked })} />}
          label={<Typography sx={labelSx}>{t("h5p.editor.qsDisableBackwards")}</Typography>}
        />
        <FormControlLabel
          control={<Checkbox checked={endGame.showRetryButton !== false} sx={checkboxSx}
            onChange={(e) => onChange({ ...value, endGame: { ...endGame, showRetryButton: e.target.checked } })} />}
          label={<Typography sx={labelSx}>{t("h5p.editor.enableRetry")}</Typography>}
        />
        <FormControlLabel
          control={<Checkbox checked={value.randomQuestions === true} sx={checkboxSx}
            onChange={(e) => onChange({ ...value, randomQuestions: e.target.checked })} />}
          label={<Typography sx={labelSx}>{t("h5p.editor.qsRandom")}</Typography>}
        />
      </Box>
      <TextField size="small" type="number" label={t("h5p.editor.qsPoolSize", { count: questions.length })} value={value.poolSize ?? 0}
        sx={{ ...retroFieldSx, mt: 1, maxWidth: 320 }} inputProps={{ min: 0, max: questions.length }}
        helperText={t("h5p.editor.qsPoolSizeHelp")}
        onChange={(e) => {
          const n = Math.max(0, Math.min(questions.length, Math.floor(Number(e.target.value) || 0)));
          onChange({ ...value, poolSize: n || undefined });
        }} />
    </Box>
  );
};

export default QuestionSetEditor;
