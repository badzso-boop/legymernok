import React, { useMemo, useState } from "react";
import { Box, Checkbox, Chip, FormControlLabel, IconButton, TextField, Tooltip, Typography } from "@mui/material";
import { Plus, Undo2 } from "lucide-react";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";
import HtmlTextField from "./HtmlTextField";
import { retroFieldSx } from "./retroFieldSx";
import { DraftTextField, StarTextField } from "./StarTextField";
import { blankInners, replaceBlank, unwrapBlank } from "./starTextModel";
import { DRAGTEXT_BEHAVIOUR_DEFAULTS, dragTextPreview, formatDistractors, parseDistractors, previewScoreDragText } from "./dragTextModel";
import { decodeEntities, formatDragText, parseDragText, type DragTextSolution } from "../shared/starMarkup";
import { escapeHtml } from "../shared/html";
import DragTextPlayer from "../players/DragTextPlayer";
import type { DragTextContent } from "../../../types/h5p";

interface Props {
  value: DragTextContent;
  onChange: (next: DragTextContent) => void;
}

const captionSx = { color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 } as const;
const iconSx = { color: retroQuiz.muted } as const;
const rtrim = (s: string) => s.replace(/\s+$/, "");
/** A szó és a visszajelzés nem tartalmazhat *, : és \ karaktert (parse-text.js lex), a tipp * és \ karaktert. */
const WORD_FORBIDDEN = "*:\\";
const TIP_FORBIDDEN = "*\\";

/**
 * Szóbehúzás szerkesztő (plans/h5p-design/21-drag-the-words.md): feladatleírás, szöveg „Hézag lesz” gombbal,
 * behúzandó szavanként tipp és visszajelzések, zavaró szavak chip-listaként, élő előnézet.
 */
const DragTextEditor: React.FC<Props> = ({ value, onChange }) => {
  const { t } = useTranslation();
  const [newDistractor, setNewDistractor] = useState("");
  // A H5P a textField-et htmlspecialchars-szal tárolja (ld. a hivatalos editor/export): a szerkesztő dekódolva
  // mutatja, és escape-elve menti.
  const text = useMemo(() => decodeEntities(value.textField ?? ""), [value.textField]);
  const behaviour = value.behaviour ?? {};
  const distractors = useMemo(() => parseDistractors(value.distractors), [value.distractors]);
  const zones = useMemo(() => blankInners(text).map((inner) => parseDragText(inner, false)), [text]);
  const preview = useMemo(() => dragTextPreview(value), [value]);

  const setText = (plain: string) => onChange({ ...value, textField: escapeHtml(plain) });
  const updateZone = (n: number, patch: Partial<DragTextSolution>) =>
    setText(replaceBlank(text, n, formatDragText({ ...zones[n], ...patch }).slice(1, -1)));
  const setBehaviour = (patch: Partial<NonNullable<DragTextContent["behaviour"]>>) =>
    onChange({ ...value, behaviour: { ...behaviour, ...patch } });

  const addDistractor = () => {
    const word = newDistractor.trim();
    if (!word) return;
    onChange({ ...value, distractors: formatDistractors([...distractors, word]) });
    setNewDistractor("");
  };

  return (
    <Box sx={{ color: retroQuiz.text, fontFamily: retroQuiz.font }}>
      <HtmlTextField
        fullWidth
        multiline
        minRows={2}
        label={t("h5p.editor.taskDescription")}
        html={value.taskDescription ?? ""}
        onHtmlChange={(taskDescription) => onChange({ ...value, taskDescription })}
        sx={{ ...retroFieldSx, mb: 3 }}
        inputProps={{ "data-cy": "h5p-dragtext-description" }}
      />

      <StarTextField
        label={t("h5p.editor.dragTextText")}
        value={text}
        onChange={setText}
        helper={t("h5p.editor.dragTextHelp")}
        dataCy="h5p-dragtext-text"
      />

      <Typography variant="caption" sx={{ ...captionSx, mt: 1 }}>{t("h5p.editor.words")}</Typography>
      {zones.length === 0 && (
        <Typography sx={{ color: retroQuiz.dim, fontSize: "0.85rem", mb: 2 }}>{t("h5p.editor.errors.noBlanks")}</Typography>
      )}
      {zones.map((z, n) => (
        <Box key={n} data-testid="h5p-word-row" sx={{ border: `1px solid ${retroQuiz.border}`, p: 1.5, mb: 1.5 }}>
          <Box sx={{ display: "flex", gap: 1, alignItems: "center" }}>
            <Typography sx={{ color: retroQuiz.amber, fontFamily: retroQuiz.font, fontSize: "0.85rem", minWidth: 32 }}>#{n + 1}</Typography>
            <DraftTextField
              value={z.text}
              normalize={rtrim}
              forbidden={WORD_FORBIDDEN}
              label={t("h5p.editor.wordText")}
              inputProps={{ maxLength: 100 }}
              onValueChange={(raw) => updateZone(n, { text: raw })}
              sx={{ flex: 1 }}
            />
            <Tooltip title={t("h5p.editor.removeBlank")}>
              <IconButton size="small" sx={iconSx} aria-label={t("h5p.editor.removeBlank")} onClick={() => setText(unwrapBlank(text, n, z.text))}>
                <Undo2 size={16} />
              </IconButton>
            </Tooltip>
          </Box>
          <Box sx={{ display: "grid", gap: 1.5, gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr 1fr" }, mt: 1.5 }}>
            <DraftTextField value={z.tip ?? ""} normalize={rtrim} forbidden={TIP_FORBIDDEN} label={t("h5p.editor.tip")}
              inputProps={{ maxLength: 200 }} onValueChange={(raw) => updateZone(n, { tip: raw })} />
            <DraftTextField value={z.correctFeedback ?? ""} normalize={rtrim} forbidden={WORD_FORBIDDEN} label={t("h5p.editor.correctFeedback")}
              inputProps={{ maxLength: 200 }} onValueChange={(raw) => updateZone(n, { correctFeedback: raw })} />
            <DraftTextField value={z.incorrectFeedback ?? ""} normalize={rtrim} forbidden={WORD_FORBIDDEN} label={t("h5p.editor.incorrectFeedback")}
              inputProps={{ maxLength: 200 }} onValueChange={(raw) => updateZone(n, { incorrectFeedback: raw })} />
          </Box>
        </Box>
      ))}

      <Typography variant="caption" sx={{ ...captionSx, mt: 3 }}>{t("h5p.editor.distractors")}</Typography>
      <Box sx={{ display: "flex", flexWrap: "wrap", gap: 1, mb: 1.5 }}>
        {distractors.map((word, i) => (
          <Chip
            key={`${word}-${i}`}
            label={word}
            onDelete={() => onChange({ ...value, distractors: formatDistractors(distractors.filter((_, j) => j !== i)) })}
            deleteIcon={<span aria-label={t("h5p.editor.removeDistractor", { word })}>✕</span>}
            sx={{ fontFamily: retroQuiz.font, borderRadius: 0, bgcolor: retroQuiz.tagBg, color: retroQuiz.text, border: `1px solid ${retroQuiz.tagBorder}`,
                  "& .MuiChip-deleteIcon": { color: retroQuiz.muted, fontSize: "0.8rem" } }}
          />
        ))}
      </Box>
      <Box sx={{ display: "flex", gap: 1, alignItems: "center", mb: 3 }}>
        <TextField
          size="small"
          placeholder={t("h5p.editor.distractorPlaceholder")}
          value={newDistractor}
          onChange={(e) => setNewDistractor(e.target.value.split("").filter((c) => !WORD_FORBIDDEN.includes(c)).join(""))}
          onKeyDown={(e) => {
            if (e.key === "Enter") {
              e.preventDefault();
              addDistractor();
            }
          }}
          sx={retroFieldSx}
          inputProps={{ maxLength: 100, "aria-label": t("h5p.editor.distractorPlaceholder"), "data-cy": "h5p-dragtext-distractor" }}
        />
        <IconButton size="small" sx={iconSx} aria-label={t("h5p.editor.addDistractor")} onClick={addDistractor}>
          <Plus size={16} />
        </IconButton>
      </Box>

      <Typography variant="caption" sx={captionSx}>{t("h5p.editor.moreSettings")}</Typography>
      <Box sx={{ display: "flex", flexDirection: "column" }}>
        {(
          [
            ["enableRetry", "h5p.editor.enableRetry"],
            ["enableSolutionsButton", "h5p.editor.enableSolutions"],
          ] as const
        ).map(([key, label]) => (
          <FormControlLabel
            key={key}
            control={
              <Checkbox checked={behaviour[key] ?? DRAGTEXT_BEHAVIOUR_DEFAULTS[key]} onChange={(e) => setBehaviour({ [key]: e.target.checked })}
                sx={{ color: retroQuiz.control, "&.Mui-checked": { color: retroQuiz.amber } }} />
            }
            label={<Typography sx={{ fontFamily: retroQuiz.font, fontSize: "0.85rem", color: retroQuiz.muted }}>{t(label)}</Typography>}
          />
        ))}
      </Box>

      {preview.meta.blankCount > 0 && (
        <>
          <Typography variant="caption" sx={{ ...captionSx, mt: 3 }}>{t("h5p.editor.preview")}</Typography>
          <Typography sx={{ color: retroQuiz.dim, fontFamily: retroQuiz.font, fontSize: "0.75rem", mb: 1 }}>{t("h5p.editor.previewNote")}</Typography>
          <Box sx={{ bgcolor: retroQuiz.bg, p: { xs: 1, sm: 2 } }}>
            <DragTextPlayer
              key={JSON.stringify([preview.content.segments, preview.content.words])}
              missionId="preview"
              content={preview.content}
              meta={preview.meta}
              onSubmit={async (answers) => previewScoreDragText(value, (answers.placements as (string | null)[]) ?? [])}
            />
          </Box>
        </>
      )}
    </Box>
  );
};

export default DragTextEditor;
