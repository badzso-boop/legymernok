import React, { useEffect, useState } from "react";
import { Alert, Box } from "@mui/material";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import TaskCard from "../shared/TaskCard";
import ChoiceTile, { type ChoiceState } from "../shared/ChoiceTile";
import ResultBanner from "../shared/ResultBanner";
import H5PMediaImage from "../shared/H5PMediaImage";
import { escapeHtml } from "../shared/html";
import type { H5PAttemptResponse, H5PPlayerProps, TrueFalseContent, TrueFalseFeedback } from "../../../types/h5p";

/** H5P.TrueFalse natív lejátszó (plans/h5p-design/11-true-false.md) a QUIZ dizájnjában. */
const TrueFalsePlayer: React.FC<H5PPlayerProps<TrueFalseContent>> = ({ missionId, content, onSubmit, onComplete, alreadyPassed, active, onAnswerChange }) => {
  const { t } = useTranslation();
  const enableRetry = content.behaviour?.enableRetry !== false;
  const [answer, setAnswer] = useState<boolean | null>(null);
  const [result, setResult] = useState<H5PAttemptResponse | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const feedback = result?.feedback as TrueFalseFeedback | null | undefined;

  useEffect(() => {
    onAnswerChange?.(answer === null ? null : { answer });
  }, [answer, onAnswerChange]);
  // A tartalom saját feliratai (l10n), ha a készítő megadta; különben a mi i18n szövegünk.
  const trueLabel = escapeHtml(content.l10n?.trueText?.trim() || t("h5p.player.true"));
  const falseLabel = escapeHtml(content.l10n?.falseText?.trim() || t("h5p.player.false"));

  const check = async () => {
    if (answer === null) return;
    setSubmitting(true);
    setError(null);
    try {
      setResult(await onSubmit({ answer }));
    } catch {
      setError(t("h5p.player.submitError"));
    } finally {
      setSubmitting(false);
    }
  };

  const stateOf = (value: boolean): ChoiceState => {
    if (!feedback) return answer === value ? "selected" : "idle";
    if (answer === value) return feedback.correct ? "correct" : "incorrect";
    return feedback.correctAnswer === value ? "missed" : "idle";
  };

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      <TaskCard
        question={content.question}
        modeLabel={t("h5p.types.trueFalse")}
        media={<H5PMediaImage missionId={missionId} media={content.media?.type} />}
      >
        <Box role="radiogroup" sx={{ display: "grid", gridTemplateColumns: { xs: "1fr", sm: "1fr 1fr" }, gap: 1 }}>
          {[true, false].map((value) => (
            <ChoiceTile
              key={String(value)}
              html={value ? trueLabel : falseLabel}
              multi={false}
              state={stateOf(value)}
              disabled={!!result || submitting}
              onToggle={() => !result && setAnswer(value)}
            />
          ))}
        </Box>
      </TaskCard>

      {result && <ResultBanner result={result} message={feedback?.message ? escapeHtml(feedback.message) : undefined} />}
      {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

      {active !== false && (
      <MissionPlayerActions>
        {!result && (
          <RetroButton color="green" labelKey="h5p.player.check" onClick={check} disabled={answer === null || submitting} data-cy="h5p-check-btn" />
        )}
        {result && !result.passed && enableRetry && (
          <RetroButton color="red" labelKey="h5p.player.retry" onClick={() => { setAnswer(null); setResult(null); }} data-cy="h5p-retry-btn" />
        )}
        {(result?.passed || (alreadyPassed && !result)) && onComplete && (
          <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
        )}
      </MissionPlayerActions>
      )}
    </Box>
  );
};

export default TrueFalsePlayer;
