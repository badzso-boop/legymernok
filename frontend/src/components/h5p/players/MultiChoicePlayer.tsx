import React, { useEffect, useMemo, useState } from "react";
import { Alert, Box } from "@mui/material";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import TaskCard from "../shared/TaskCard";
import ChoiceTile, { type ChoiceState } from "../shared/ChoiceTile";
import ResultBanner from "../shared/ResultBanner";
import H5PMediaImage from "../shared/H5PMediaImage";
import type { H5PAttemptResponse, H5PPlayerProps, MultiChoiceContent, MultiChoiceFeedback } from "../../../types/h5p";

function shuffledIndices(count: number): number[] {
  const order = Array.from({ length: count }, (_, i) => i);
  for (let i = order.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [order[i], order[j]] = [order[j], order[i]];
  }
  return order;
}

/**
 * H5P.MultiChoice natív lejátszó (plans/h5p-design/10-multiple-choice.md) a QUIZ dizájnjában.
 * A helyességet a szerver dönti el (a tartalomban nincs `correct`); a válasz az EREDETI indexeket
 * küldi, a keverés csak megjelenítés.
 */
const MultiChoicePlayer: React.FC<H5PPlayerProps<MultiChoiceContent>> = ({ missionId, content, meta, onSubmit, onComplete, alreadyPassed, active, onAnswerChange }) => {
  const { t } = useTranslation();
  const answers = useMemo(() => content.answers ?? [], [content.answers]);
  const singleAnswer = meta.singleAnswer === true;
  const enableRetry = content.behaviour?.enableRetry !== false;
  const order = useMemo(
    () => (content.behaviour?.randomAnswers ? shuffledIndices(answers.length) : answers.map((_, i) => i)),
    [answers, content.behaviour?.randomAnswers],
  );

  const [selected, setSelected] = useState<number[]>([]);
  const [result, setResult] = useState<H5PAttemptResponse | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const feedback = result?.feedback as MultiChoiceFeedback | null | undefined;

  useEffect(() => {
    onAnswerChange?.(selected.length ? { selected: [...selected].sort((a, b) => a - b) } : null);
  }, [selected, onAnswerChange]);

  const toggle = (index: number) => {
    if (result) return;
    setSelected((prev) =>
      singleAnswer ? [index] : prev.includes(index) ? prev.filter((i) => i !== index) : [...prev, index],
    );
  };

  const check = async () => {
    setSubmitting(true);
    setError(null);
    try {
      setResult(await onSubmit({ selected: [...selected].sort((a, b) => a - b) }));
    } catch {
      setError(t("h5p.player.submitError"));
    } finally {
      setSubmitting(false);
    }
  };

  const retry = () => {
    setSelected([]);
    setResult(null);
  };

  const stateOf = (index: number): ChoiceState => {
    if (!feedback) return selected.includes(index) ? "selected" : "idle";
    const item = feedback.answers?.find((a) => a.index === index);
    if (item?.selected) return item.correct ? "correct" : "incorrect";
    return item?.correct ? "missed" : "idle";
  };

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      <TaskCard
        question={content.question}
        modeLabel={singleAnswer ? t("quizEditor.singleSelection") : t("quizEditor.multiSelection")}
        modeHighlighted={!singleAnswer}
        media={<H5PMediaImage missionId={missionId} media={content.media?.type} />}
      >
        <Box role={singleAnswer ? "radiogroup" : "group"}>
          {order.map((index) => (
            <ChoiceTile
              key={index}
              html={answers[index].text}
              multi={!singleAnswer}
              state={stateOf(index)}
              disabled={!!result || submitting}
              feedback={feedback?.answers?.find((a) => a.index === index)?.feedback}
              onToggle={() => toggle(index)}
            />
          ))}
        </Box>
      </TaskCard>

      {result && <ResultBanner result={result} />}
      {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

      {active !== false && (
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
      )}
    </Box>
  );
};

export default MultiChoicePlayer;
