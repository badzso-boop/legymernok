import React from "react";
import { Box, Checkbox, FormControlLabel, TextField, ToggleButton, ToggleButtonGroup, Typography } from "@mui/material";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";
import HtmlTextField from "./HtmlTextField";
import { retroFieldSx } from "./retroFieldSx";
import type { TrueFalseContent } from "../../../types/h5p";


interface Props {
  value: TrueFalseContent;
  onChange: (next: TrueFalseContent) => void;
}

/** Igaz/hamis szerkesztő: állítás, helyes válasz, opcionális visszajelzések. */
const TrueFalseEditor: React.FC<Props> = ({ value, onChange }) => {
  const { t } = useTranslation();
  const behaviour = value.behaviour ?? {};
  const setBehaviour = (patch: Partial<NonNullable<TrueFalseContent["behaviour"]>>) =>
    onChange({ ...value, behaviour: { ...behaviour, ...patch } });

  return (
    <Box sx={{ color: retroQuiz.text, fontFamily: retroQuiz.font }}>
      <HtmlTextField
        fullWidth
        multiline
        minRows={2}
        label={t("h5p.editor.statement")}
        html={value.question ?? ""}
        onHtmlChange={(question) => onChange({ ...value, question })}
        sx={{ ...retroFieldSx, mb: 3 }}
        inputProps={{ "data-cy": "h5p-tf-question" }}
      />
      <Typography variant="caption" sx={{ color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 }}>
        {t("h5p.editor.correctAnswer")}
      </Typography>
      <ToggleButtonGroup
        exclusive
        value={value.correct ?? "true"}
        onChange={(_, v) => v && onChange({ ...value, correct: v })}
        sx={{ mb: 3, "& .MuiToggleButton-root": { fontFamily: retroQuiz.font, color: retroQuiz.muted, borderColor: retroQuiz.border, px: 3 },
              "& .Mui-selected": { color: `${retroQuiz.green} !important`, borderColor: `${retroQuiz.green} !important` } }}
      >
        <ToggleButton value="true">{t("h5p.player.true")}</ToggleButton>
        <ToggleButton value="false">{t("h5p.player.false")}</ToggleButton>
      </ToggleButtonGroup>

      <Typography variant="caption" sx={{ color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 }}>
        {t("h5p.editor.moreSettings")}
      </Typography>
      <Box sx={{ display: "grid", gap: 2, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" }, mb: 1 }}>
        <TextField size="small" label={t("h5p.editor.feedbackOnCorrect")} value={behaviour.feedbackOnCorrect ?? ""}
          onChange={(e) => setBehaviour({ feedbackOnCorrect: e.target.value })} sx={retroFieldSx} />
        <TextField size="small" label={t("h5p.editor.feedbackOnWrong")} value={behaviour.feedbackOnWrong ?? ""}
          onChange={(e) => setBehaviour({ feedbackOnWrong: e.target.value })} sx={retroFieldSx} />
      </Box>
      {(
        [
          ["enableRetry", "h5p.editor.enableRetry"],
          ["enableSolutionsButton", "h5p.editor.enableSolutions"],
        ] as const
      ).map(([key, label]) => (
        <FormControlLabel
          key={key}
          control={
            <Checkbox checked={behaviour[key] ?? true} onChange={(e) => setBehaviour({ [key]: e.target.checked })}
              sx={{ color: retroQuiz.control, "&.Mui-checked": { color: retroQuiz.amber } }} />
          }
          label={<Typography sx={{ fontFamily: retroQuiz.font, fontSize: "0.85rem", color: retroQuiz.muted }}>{t(label)}</Typography>}
        />
      ))}
    </Box>
  );
};


export default TrueFalseEditor;
