import React from "react";
import { Box, Checkbox, FormControlLabel, IconButton, MenuItem, TextField, Tooltip, Typography } from "@mui/material";
import { ArrowDown, ArrowUp, Plus, Trash2 } from "lucide-react";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";
import { MAX_ANSWERS, MC_BEHAVIOUR_DEFAULTS } from "./multiChoiceModel";
import HtmlTextField from "./HtmlTextField";
import { retroFieldSx } from "./retroFieldSx";
import type { MultiChoiceAnswer, MultiChoiceContent } from "../../../types/h5p";



interface Props {
  value: MultiChoiceContent;
  onChange: (next: MultiChoiceContent) => void;
}

/**
 * Feleletválasztós szerkesztő a QUIZ-szerkesztő mintájára. Csak a mezőket módosítja, amiket kezel —
 * egy importált tartalom többi mezője (UI-szövegek, overallFeedback stb.) érintetlen marad.
 * A szöveg sima szövegként szerkeszthető; mentéskor H5P-kompatibilis HTML lesz belőle.
 */
const MultiChoiceEditor: React.FC<Props> = ({ value, onChange }) => {
  const { t } = useTranslation();
  const answers = value.answers ?? [];
  const behaviour = value.behaviour ?? {};

  const setAnswers = (next: MultiChoiceAnswer[]) => onChange({ ...value, answers: next });
  const updateAnswer = (index: number, patch: Partial<MultiChoiceAnswer>) =>
    setAnswers(answers.map((a, i) => (i === index ? { ...a, ...patch } : a)));
  const move = (index: number, delta: number) => {
    const target = index + delta;
    if (target < 0 || target >= answers.length) return;
    const next = [...answers];
    [next[index], next[target]] = [next[target], next[index]];
    setAnswers(next);
  };
  const setBehaviour = (patch: Partial<NonNullable<MultiChoiceContent["behaviour"]>>) =>
    onChange({ ...value, behaviour: { ...behaviour, ...patch } });

  return (
    <Box sx={{ color: retroQuiz.text, fontFamily: retroQuiz.font }}>
      <HtmlTextField
        fullWidth
        multiline
        minRows={2}
        label={t("h5p.editor.question")}
        html={value.question ?? ""}
        onHtmlChange={(question) => onChange({ ...value, question })}
        sx={{ ...retroFieldSx, mb: 3 }}
        inputProps={{ "data-cy": "h5p-mc-question" }}
      />

      <Typography variant="caption" sx={{ color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 }}>
        {t("h5p.editor.answers")}
      </Typography>
      {answers.map((answer, index) => (
        <Box
          key={index}
          sx={{
            display: "flex", alignItems: "center", gap: 1, mb: 1.5, p: 1,
            bgcolor: "rgba(255,255,255,0.03)",
            border: `1px solid ${answer.correct ? retroQuiz.green : "#222"}`,
          }}
        >
          <Tooltip title={t("quizEditor.isCorrect").toUpperCase()}>
            <Checkbox
              checked={!!answer.correct}
              onChange={(e) => updateAnswer(index, { correct: e.target.checked })}
              sx={{ color: retroQuiz.control, "&.Mui-checked": { color: retroQuiz.green } }}
              inputProps={{ "aria-label": t("quizEditor.isCorrect") }}
            />
          </Tooltip>
          <HtmlTextField
            fullWidth
            size="small"
            placeholder={t("h5p.editor.answerPlaceholder", { n: index + 1 })}
            html={answer.text ?? ""}
            onHtmlChange={(text) => updateAnswer(index, { text })}
            sx={retroFieldSx}
          />
          <IconButton size="small" onClick={() => move(index, -1)} disabled={index === 0} aria-label={t("h5p.editor.moveUp")} sx={{ color: retroQuiz.dim }}>
            <ArrowUp size={16} />
          </IconButton>
          <IconButton size="small" onClick={() => move(index, 1)} disabled={index === answers.length - 1} aria-label={t("h5p.editor.moveDown")} sx={{ color: retroQuiz.dim }}>
            <ArrowDown size={16} />
          </IconButton>
          <IconButton
            size="small"
            onClick={() => setAnswers(answers.filter((_, i) => i !== index))}
            disabled={answers.length <= 2}
            aria-label={t("h5p.editor.removeAnswer")}
            sx={{ color: retroQuiz.dim, "&:hover": { color: retroQuiz.red } }}
          >
            <Trash2 size={16} />
          </IconButton>
        </Box>
      ))}
      <Box
        component="button"
        type="button"
        onClick={() =>
          setAnswers([...answers, { text: "", correct: false, tipsAndFeedback: { tip: "", chosenFeedback: "", notChosenFeedback: "" } }])
        }
        disabled={answers.length >= MAX_ANSWERS}
        sx={{
          display: "flex", alignItems: "center", gap: 1, px: 1.5, py: 1, mb: 3, cursor: "pointer",
          bgcolor: "transparent", color: retroQuiz.amber, border: `1px dashed ${retroQuiz.amber}`, fontFamily: retroQuiz.font,
          "&:disabled": { opacity: 0.4, cursor: "default" },
        }}
      >
        <Plus size={14} /> {t("quizEditor.addOption")}
      </Box>

      <Typography variant="caption" sx={{ color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 }}>
        {t("h5p.editor.moreSettings")}
      </Typography>
      <Box sx={{ display: "flex", flexWrap: "wrap", gap: 2, alignItems: "center" }}>
        <TextField
          select
          size="small"
          label={t("h5p.editor.mcType")}
          value={behaviour.type ?? "auto"}
          onChange={(e) => setBehaviour({ type: e.target.value as "auto" | "multi" | "single" })}
          sx={{ ...retroFieldSx, minWidth: 200 }}
        >
          <MenuItem value="auto">{t("h5p.editor.mcTypeAuto")}</MenuItem>
          <MenuItem value="single">{t("quizEditor.singleSelection")}</MenuItem>
          <MenuItem value="multi">{t("quizEditor.multiSelection")}</MenuItem>
        </TextField>
        <TextField
          type="number"
          size="small"
          label={t("h5p.editor.passPercentage")}
          value={behaviour.passPercentage ?? 100}
          onChange={(e) => setBehaviour({ passPercentage: Math.min(100, Math.max(0, Number(e.target.value) || 0)) })}
          sx={{ ...retroFieldSx, width: 160 }}
          inputProps={{ min: 0, max: 100 }}
        />
        {(
          [
            ["randomAnswers", "h5p.editor.randomAnswers"],
            ["singlePoint", "h5p.editor.singlePoint"],
            ["enableRetry", "h5p.editor.enableRetry"],
            ["enableSolutionsButton", "h5p.editor.enableSolutions"],
          ] as const
        ).map(([key, label]) => (
          <FormControlLabel
            key={key}
            control={
              <Checkbox
                checked={behaviour[key] ?? MC_BEHAVIOUR_DEFAULTS[key]}
                onChange={(e) => setBehaviour({ [key]: e.target.checked })}
                sx={{ color: retroQuiz.control, "&.Mui-checked": { color: retroQuiz.amber } }}
              />
            }
            label={<Typography sx={{ fontFamily: retroQuiz.font, fontSize: "0.85rem", color: retroQuiz.muted }}>{t(label)}</Typography>}
          />
        ))}
      </Box>
    </Box>
  );
};


export default MultiChoiceEditor;
