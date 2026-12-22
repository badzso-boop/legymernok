import React, { useMemo, useState } from "react";
import { Alert, Box, ClickAwayListener, Tooltip } from "@mui/material";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import TaskCard from "../shared/TaskCard";
import ResultBanner from "../shared/ResultBanner";
import { renderSafeHtml, slotMarker } from "../shared/html";
import { retroQuiz } from "../../../theme/retroQuiz";
import type { BlankFeedback, BlanksContent, BlanksSegment, H5PAttemptResponse, H5PPlayerProps } from "../../../types/h5p";

/** Egy kérdés HTML-je, a hézagok helyén jelölővel — így a mező a bekezdésen belül marad. */
function questionHtml(segments: BlanksSegment[]): string {
  return segments.map((s) => (s.type === "text" ? s.html : slotMarker(s.index))).join("");
}

interface BlankInputProps {
  index: number;
  total: number;
  value: string;
  tip?: string;
  feedback?: BlankFeedback["blanks"][number];
  disabled: boolean;
  onChange: (value: string) => void;
}

const BlankInput: React.FC<BlankInputProps> = ({ index, total, value, tip, feedback, disabled, onChange }) => {
  const { t } = useTranslation();
  const [tipOpen, setTipOpen] = useState(false);
  const color = feedback ? (feedback.correct ? retroQuiz.green : retroQuiz.red) : retroQuiz.control;
  return (
    <Box component="span" sx={{ display: "inline-flex", alignItems: "center", gap: 0.5, mx: 0.5, my: 0.25, verticalAlign: "middle", flexWrap: "wrap" }}>
      <Box
        component="input"
        type="text"
        value={value}
        disabled={disabled}
        onChange={(e: React.ChangeEvent<HTMLInputElement>) => onChange(e.target.value)}
        aria-label={t("h5p.player.blankLabel", { n: index + 1, total })}
        data-testid={`h5p-blank-${index}`}
        data-state={feedback ? (feedback.correct ? "correct" : "incorrect") : "idle"}
        autoComplete="off"
        autoCapitalize="off"
        autoCorrect="off"
        spellCheck={false}
        maxLength={200}
        sx={{
          // ≥ 16px: mobilon így nem nagyít rá a böngésző
          fontSize: "16px",
          fontFamily: retroQuiz.font,
          color: retroQuiz.text,
          bgcolor: retroQuiz.bg,
          border: `2px solid ${color}`,
          borderRadius: 0,
          px: 1,
          py: 0.25,
          // a ch-alapú szélességhez a vízszintes padding és a keret is hozzájön
          width: `calc(${Math.max(6, Math.min(24, value.length + 1))}ch + 24px)`,
          maxWidth: "100%",
          outline: "none",
          "&:focus": { borderColor: retroQuiz.amber },
          "&:disabled": { opacity: 1 },
        }}
      />
      {feedback && (
        <Box component="span" aria-label={feedback.correct ? t("h5p.player.correct") : t("h5p.player.wrong")} sx={{ color, fontWeight: "bold" }}>
          {feedback.correct ? "✓" : "✕"}
        </Box>
      )}
      {feedback?.solution && (
        <Box component="span" sx={{ color: retroQuiz.green, fontSize: "0.85em" }} data-testid={`h5p-solution-${index}`}>
          {t("h5p.player.solution", { solution: feedback.solution })}
        </Box>
      )}
      {tip && !feedback && (
        <ClickAwayListener onClickAway={() => setTipOpen(false)}>
          <Tooltip title={tip} open={tipOpen} disableFocusListener disableHoverListener disableTouchListener placement="top" arrow>
            <Box
              component="button"
              type="button"
              aria-label={t("h5p.player.tip")}
              aria-expanded={tipOpen}
              onClick={() => setTipOpen((o) => !o)}
              sx={{
                fontFamily: retroQuiz.font, fontSize: "0.8rem", width: 24, height: 24, p: 0, cursor: "pointer",
                bgcolor: retroQuiz.tagBg, color: retroQuiz.amber, border: `1px solid ${retroQuiz.tagBorder}`, borderRadius: 0,
              }}
            >
              ?
            </Box>
          </Tooltip>
        </ClickAwayListener>
      )}
    </Box>
  );
};

/**
 * H5P.Blanks natív lejátszó (plans/h5p-design/20-fill-in-the-blanks.md) a QUIZ dizájnjában. A szerver a
 * szöveget megoldás nélküli `segments`-ként küldi; a pontozás (alternatívák, kis/nagybetű, elgépelés) ott van.
 */
const BlanksPlayer: React.FC<H5PPlayerProps<BlanksContent>> = ({ content, meta, onSubmit, onComplete, alreadyPassed }) => {
  const { t } = useTranslation();
  const questions = useMemo(() => content.segments ?? [], [content.segments]);
  const tips = useMemo(() => {
    const map = new Map<number, string | undefined>();
    questions.flat().forEach((s) => s.type === "blank" && map.set(s.index, s.tip));
    return map;
  }, [questions]);
  const total = typeof meta.blankCount === "number" ? meta.blankCount : tips.size;
  const enableRetry = content.behaviour?.enableRetry !== false;

  const [values, setValues] = useState<string[]>(() => Array(total).fill(""));
  const [result, setResult] = useState<H5PAttemptResponse | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const feedback = result?.feedback as BlankFeedback | null | undefined;

  const setValue = (index: number, value: string) =>
    setValues((prev) => prev.map((v, i) => (i === index ? value : v)));

  const check = async () => {
    setSubmitting(true);
    setError(null);
    try {
      setResult(await onSubmit({ answers: values }));
    } catch {
      setError(t("h5p.player.submitError"));
    } finally {
      setSubmitting(false);
    }
  };

  const retry = () => {
    setValues(Array(total).fill(""));
    setResult(null);
  };

  const renderSlot = (index: number) => (
    <BlankInput
      key={index}
      index={index}
      total={total}
      value={values[index] ?? ""}
      tip={tips.get(index)}
      feedback={feedback?.blanks?.find((b) => b.index === index)}
      disabled={!!result || submitting}
      onChange={(v) => setValue(index, v)}
    />
  );

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      <TaskCard question={content.text ?? ""}>
        <Box sx={{ fontFamily: retroQuiz.font, fontSize: { xs: "1rem", sm: "1.15rem" }, lineHeight: 2.2, color: retroQuiz.text, "& p": { my: 1 } }}>
          {questions.map((segments, i) => (
            <Box key={i} data-testid="h5p-blanks-question" sx={{ mb: 2 }}>
              {renderSafeHtml(questionHtml(segments), renderSlot)}
            </Box>
          ))}
        </Box>
      </TaskCard>

      {result && <ResultBanner result={result} />}
      {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

      <MissionPlayerActions>
        {!result && (
          <RetroButton color="green" labelKey="h5p.player.check" onClick={check} disabled={submitting} data-cy="h5p-check-btn" />
        )}
        {result && !result.passed && enableRetry && (
          <RetroButton color="red" labelKey="h5p.player.retry" onClick={retry} data-cy="h5p-retry-btn" />
        )}
        {(result?.passed || (alreadyPassed && !result)) && onComplete && (
          <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
        )}
      </MissionPlayerActions>
    </Box>
  );
};

export default BlanksPlayer;
