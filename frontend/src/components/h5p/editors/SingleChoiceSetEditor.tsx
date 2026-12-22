import React from "react";
import { Box, Checkbox, FormControlLabel, IconButton, Radio, TextField, Tooltip, Typography } from "@mui/material";
import { ArrowDown, ArrowUp, Plus, Trash2 } from "lucide-react";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";
import HtmlTextField from "./HtmlTextField";
import { retroFieldSx } from "./retroFieldSx";
import { newSingleChoiceQuestion, SCS_MAX_ANSWERS, SCS_MAX_QUESTIONS, SCS_MIN_ANSWERS } from "./singleChoiceSetModel";
import type { SingleChoiceSetContent } from "../../../types/h5p";

type Choice = SingleChoiceSetContent["choices"][number];

interface Props {
  value: SingleChoiceSetContent;
  onChange: (next: SingleChoiceSetContent) => void;
}

const addButtonSx = {
  display: "flex", alignItems: "center", gap: 1, px: 1.5, py: 1, cursor: "pointer",
  bgcolor: "transparent", color: retroQuiz.amber, border: `1px dashed ${retroQuiz.amber}`, fontFamily: retroQuiz.font,
  "&:disabled": { opacity: 0.4, cursor: "default" },
} as const;

/**
 * Villámkvíz szerkesztő. A H5P formátumban minden kérdés ELSŐ válasza a helyes; itt a tanár bármelyiket
 * megjelölheti helyesnek (rádiógomb), és a szerkesztő azt teszi az első helyre — a kadét úgyis
 * a szerver által kevert sorrendben látja.
 */
const SingleChoiceSetEditor: React.FC<Props> = ({ value, onChange }) => {
  const { t } = useTranslation();
  const choices = value.choices ?? [];
  const behaviour = value.behaviour ?? {};

  const setChoices = (next: Choice[]) => onChange({ ...value, choices: next });
  const updateChoice = (index: number, patch: Partial<Choice>) =>
    setChoices(choices.map((c, i) => (i === index ? { ...c, ...patch } : c)));
  const moveChoice = (index: number, delta: number) => {
    const target = index + delta;
    if (target < 0 || target >= choices.length) return;
    const next = [...choices];
    [next[index], next[target]] = [next[target], next[index]];
    setChoices(next);
  };
  const markCorrect = (qIndex: number, aIndex: number) => {
    const answers = [...choices[qIndex].answers];
    const [picked] = answers.splice(aIndex, 1);
    updateChoice(qIndex, { answers: [picked, ...answers] });
  };
  const setBehaviour = (patch: Partial<NonNullable<SingleChoiceSetContent["behaviour"]>>) =>
    onChange({ ...value, behaviour: { ...behaviour, ...patch } });

  return (
    <Box sx={{ color: retroQuiz.text, fontFamily: retroQuiz.font }}>
      {choices.map((choice, qIndex) => (
        <Box key={qIndex} sx={{ border: `1px solid ${retroQuiz.border}`, p: 2, mb: 2, position: "relative" }}>
          <Box sx={{ display: "flex", alignItems: "center", gap: 1, mb: 2 }}>
            <Typography sx={{ fontFamily: retroQuiz.font, color: retroQuiz.amber, flex: 1 }}>
              #{qIndex + 1}
            </Typography>
            <IconButton size="small" onClick={() => moveChoice(qIndex, -1)} disabled={qIndex === 0} aria-label={t("h5p.editor.moveUp")} sx={{ color: retroQuiz.dim }}>
              <ArrowUp size={16} />
            </IconButton>
            <IconButton size="small" onClick={() => moveChoice(qIndex, 1)} disabled={qIndex === choices.length - 1} aria-label={t("h5p.editor.moveDown")} sx={{ color: retroQuiz.dim }}>
              <ArrowDown size={16} />
            </IconButton>
            <IconButton
              size="small"
              onClick={() => setChoices(choices.filter((_, i) => i !== qIndex))}
              disabled={choices.length <= 1}
              aria-label={t("h5p.editor.removeQuestion")}
              sx={{ color: retroQuiz.dim, "&:hover": { color: retroQuiz.red } }}
            >
              <Trash2 size={16} />
            </IconButton>
          </Box>
          <HtmlTextField
            fullWidth
            size="small"
            label={t("h5p.editor.question")}
            html={choice.question ?? ""}
            onHtmlChange={(question) => updateChoice(qIndex, { question })}
            sx={{ ...retroFieldSx, mb: 2 }}
          />
          {(choice.answers ?? []).map((answer, aIndex) => (
            <Box
              key={aIndex}
              sx={{
                display: "flex", alignItems: "center", gap: 1, mb: 1,
                border: `1px solid ${aIndex === 0 ? retroQuiz.green : "#222"}`,
              }}
            >
              <Tooltip title={t("quizEditor.isCorrect").toUpperCase()}>
                <Radio
                  checked={aIndex === 0}
                  onChange={() => markCorrect(qIndex, aIndex)}
                  sx={{ color: retroQuiz.control, "&.Mui-checked": { color: retroQuiz.green } }}
                  inputProps={{ "aria-label": t("quizEditor.isCorrect") }}
                />
              </Tooltip>
              <HtmlTextField
                fullWidth
                size="small"
                placeholder={t("h5p.editor.answerPlaceholder", { n: aIndex + 1 })}
                html={answer ?? ""}
                onHtmlChange={(html) =>
                  updateChoice(qIndex, { answers: choice.answers.map((a, i) => (i === aIndex ? html : a)) })
                }
                sx={retroFieldSx}
              />
              <IconButton
                size="small"
                onClick={() => updateChoice(qIndex, { answers: choice.answers.filter((_, i) => i !== aIndex) })}
                disabled={choice.answers.length <= SCS_MIN_ANSWERS}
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
            onClick={() => updateChoice(qIndex, { answers: [...choice.answers, ""] })}
            disabled={choice.answers.length >= SCS_MAX_ANSWERS}
            sx={{ ...addButtonSx, mt: 1 }}
          >
            <Plus size={14} /> {t("quizEditor.addOption")}
          </Box>
        </Box>
      ))}

      <Box
        component="button"
        type="button"
        onClick={() => setChoices([...choices, newSingleChoiceQuestion()])}
        disabled={choices.length >= SCS_MAX_QUESTIONS}
        sx={{ ...addButtonSx, mb: 3 }}
        data-cy="h5p-scs-add-question"
      >
        <Plus size={14} /> {t("h5p.editor.addQuestion")}
      </Box>

      <Typography variant="caption" sx={{ color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 }}>
        {t("h5p.editor.moreSettings")}
      </Typography>
      <Box sx={{ display: "flex", flexWrap: "wrap", gap: 2, alignItems: "center" }}>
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
            ["autoContinue", "h5p.editor.autoContinue"],
            ["enableRetry", "h5p.editor.enableRetry"],
          ] as const
        ).map(([key, label]) => (
          <FormControlLabel
            key={key}
            control={
              <Checkbox
                checked={behaviour[key] ?? true}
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

export default SingleChoiceSetEditor;
