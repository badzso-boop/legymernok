import React, { useEffect, useMemo, useRef, useState } from "react";
import { Alert, Box, LinearProgress, Typography } from "@mui/material";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import TaskCard from "../shared/TaskCard";
import ChoiceTile, { type ChoiceState } from "../shared/ChoiceTile";
import ResultBanner from "../shared/ResultBanner";
import { retroQuiz } from "../../../theme/retroQuiz";
import type {
  H5PAttemptResponse,
  H5PPlayerProps,
  SingleChoiceSetContent,
  SingleChoiceStepFeedback,
} from "../../../types/h5p";

/**
 * H5P.SingleChoiceSet — villámkvíz (plans/h5p-design/12-single-choice-set.md) a QUIZ dizájnjában.
 * Kérdésenként egy koppintás → a szerver azonnal kiértékeli és zárolja a választ → zöld/piros, a helyes
 * válasz megmutatva → (autoContinue esetén) automatikus továbblépés. A végén a pontszámot a szerver a
 * zárolt lépésekből számolja.
 */
const SingleChoiceSetPlayer: React.FC<H5PPlayerProps<SingleChoiceSetContent>> = ({
  content, session, onStep, onSubmit, onComplete, onRestart, alreadyPassed,
}) => {
  const { t } = useTranslation();
  const choices = useMemo(() => content.choices ?? [], [content.choices]);
  const behaviour = content.behaviour ?? {};
  const autoContinue = behaviour.autoContinue !== false;
  const enableRetry = behaviour.enableRetry !== false;

  // A már megválaszolt lépések (folytatáskor a szerver munkamenetéből).
  const initialAnswered = useMemo(() => {
    const map: Record<number, SingleChoiceStepFeedback> = {};
    const answered = (session?.answered as SingleChoiceStepFeedback[] | undefined) ?? [];
    answered.forEach((a) => (map[a.question] = a));
    return map;
  }, [session]);
  const firstOpen = typeof session?.nextQuestion === "number" ? (session.nextQuestion as number) : 0;

  const [answered, setAnswered] = useState<Record<number, SingleChoiceStepFeedback>>(initialAnswered);
  const [current, setCurrent] = useState(firstOpen === -1 ? Math.max(choices.length - 1, 0) : firstOpen);
  const [busy, setBusy] = useState(false);
  const [result, setResult] = useState<H5PAttemptResponse | null>(null);
  const [error, setError] = useState<string | null>(null);
  const timer = useRef<ReturnType<typeof setTimeout> | null>(null);

  useEffect(() => () => {
    if (timer.current) clearTimeout(timer.current);
  }, []);

  const allAnswered = choices.length > 0 && choices.every((_, i) => answered[i]);

  const finish = async () => {
    setBusy(true);
    setError(null);
    try {
      setResult(await onSubmit({}));
    } catch {
      setError(t("h5p.player.submitError"));
    } finally {
      setBusy(false);
    }
  };

  const goNext = () => {
    if (timer.current) clearTimeout(timer.current);
    if (current < choices.length - 1) setCurrent(current + 1);
    else void finish();
  };

  const answer = async (displayIndex: number) => {
    if (busy || answered[current] || !onStep) return;
    setBusy(true);
    setError(null);
    try {
      const feedback = (await onStep({ question: current, answer: displayIndex })) as unknown as SingleChoiceStepFeedback;
      setAnswered((prev) => ({ ...prev, [current]: feedback }));
      if (autoContinue) {
        const delay = feedback.correct ? (behaviour.timeoutCorrect ?? 2000) : (behaviour.timeoutWrong ?? 3000);
        timer.current = setTimeout(goNext, delay);
      }
    } catch {
      setError(t("h5p.player.submitError"));
    } finally {
      setBusy(false);
    }
  };

  const stateOf = (index: number): ChoiceState => {
    const fb = answered[current];
    if (!fb) return "idle";
    if (index === fb.answer) return fb.correct ? "correct" : "incorrect";
    return index === fb.correctAnswer ? "missed" : "idle";
  };

  if (choices.length === 0) {
    return <Alert severity="warning">{t("h5p.player.loadError")}</Alert>;
  }

  const question = choices[current];
  const answeredCount = Object.keys(answered).length;

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      <Box sx={{ width: "100%", maxWidth: "700px", mb: 4 }}>
        <Box sx={{ display: "flex", justifyContent: "space-between", mb: 1 }}>
          <Typography variant="caption" sx={{ fontFamily: retroQuiz.font, color: "#888" }}>
            [{t("quizEditor.progress")}: {current + 1} / {choices.length}]
          </Typography>
          <Typography variant="caption" sx={{ fontFamily: retroQuiz.font, color: retroQuiz.green }}>
            {Object.values(answered).filter((a) => a.correct).length} ✓
          </Typography>
        </Box>
        <LinearProgress
          variant="determinate"
          value={(answeredCount / choices.length) * 100}
          sx={{ height: 4, bgcolor: retroQuiz.tagBg, "& .MuiLinearProgress-bar": { bgcolor: retroQuiz.green } }}
        />
      </Box>

      {!result && (
        <TaskCard question={question.question} modeLabel={t("h5p.types.singleChoiceSet")}>
          <Box role="radiogroup">
            {question.answers.map((text, index) => (
              <ChoiceTile
                key={`${current}-${index}`}
                html={text}
                multi={false}
                state={stateOf(index)}
                disabled={busy || !!answered[current]}
                onToggle={() => answer(index)}
              />
            ))}
          </Box>
        </TaskCard>
      )}

      {result && <ResultBanner result={result} />}
      {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

      <MissionPlayerActions>
        {!result && answered[current] && (!autoContinue || allAnswered) && (
          <RetroButton
            color={current < choices.length - 1 ? "yellow" : "green"}
            labelKey={current < choices.length - 1 ? "h5p.player.next" : "h5p.player.finish"}
            onClick={goNext}
            disabled={busy}
            data-cy="h5p-scs-next-btn"
          />
        )}
        {result && !result.passed && enableRetry && onRestart && (
          <RetroButton color="red" labelKey="h5p.player.retry" onClick={onRestart} data-cy="h5p-retry-btn" />
        )}
        {(result?.passed || (alreadyPassed && !result)) && onComplete && (
          <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
        )}
      </MissionPlayerActions>
    </Box>
  );
};

export default SingleChoiceSetPlayer;
