import React, { useCallback, useMemo, useRef, useState } from "react";
import { Alert, Box, Typography } from "@mui/material";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import ResultBanner, { ResultBannerVariant } from "../shared/ResultBanner";
import H5PRichText from "../shared/H5PRichText";
import { retroQuiz } from "../../../theme/retroQuiz";
import { childPlayers } from "./childPlayers";
import { h5pTypeLabelKeys, machineName } from "./typeLabels";
import type {
  H5PAttemptResponse,
  H5PJson,
  H5PPlayerProps,
  QuestionSetChildResult,
  QuestionSetContent,
  QuestionSetFeedback,
} from "../../../types/h5p";

type Phase = "intro" | "questions" | "result";

const toAttempt = (r: QuestionSetChildResult): H5PAttemptResponse => ({
  score: r.score,
  maxScore: r.maxScore,
  percentage: r.maxScore ? Math.round((100 * r.score) / r.maxScore) : 100,
  passed: r.passed,
  submittedAt: null,
  feedback: (r.feedback as H5PJson) ?? null,
});

/** Az `endGame.overallFeedback` sávjai közül az, amelyikbe a százalék esik, a `@score`/`@total` helyőrzőkkel (questionset.js 646). */
function overallFeedback(content: QuestionSetContent, score: number, maxScore: number): string | undefined {
  const percentage = maxScore ? Math.floor((100 * score) / maxScore) : 100;
  const text = content.endGame?.overallFeedback?.find((f) => percentage >= (f.from ?? 0) && percentage <= (f.to ?? 100))?.feedback;
  return text ? text.replace(/@score/g, String(score)).replace(/@total/g, String(maxScore)) : undefined;
}

/**
 * H5P.QuestionSet natív lejátszó (plans/h5p-design/13-question-set.md): bevezető → kérdések → eredmény.
 * A kérdéseket a gyermek-típusok natív lejátszói renderelik (mind mountolva marad, így oda-vissza lapozva megmarad
 * az állapotuk; csak az aktív teszi a gombjait az akció-sávba). Minden ellenőrzés egy szerver oldali lépés
 * (`onStep`), a végső pontszámot a szerver a zárolt lépésekből számolja. Befejezéskor a megválaszolt, de nem
 * ellenőrzött kérdések is kiértékelődnek (mint a hivatalos lejátszóban).
 */
const QuestionSetPlayer: React.FC<H5PPlayerProps<QuestionSetContent>> = ({
  missionId, content, meta, session, onStep, onSubmit, onComplete, onRestart, alreadyPassed,
}) => {
  const { t } = useTranslation();
  const questions = useMemo(() => content.questions ?? [], [content.questions]);
  const total = questions.length;
  const backwardsDisabled = content.disableBackwardsNavigation === true;
  const readOnly = session?.preview === true || session?.locked === true;
  // override.checkButton = false: csak a végén van ellenőrzés — a gyermekek gombjai rejtve (a szerver sem árul el pontot).
  const checkAtEndOnly = content.override?.checkButton === false;

  /** A munkamenetből visszatöltött eredmények (újratöltés után ezek a kérdések már ellenőrzöttek). */
  const restored = useMemo(
    () => ((session?.results as (QuestionSetChildResult | null)[] | undefined) ?? []).map((r) => r ?? null),
    [session],
  );
  const [results, setResults] = useState<(QuestionSetChildResult | null)[]>(() =>
    Array.from({ length: total }, (_, i) => restored[i] ?? null),
  );
  const [answered, setAnswered] = useState<boolean[]>(() => Array(total).fill(false));
  const answersRef = useRef<(H5PJson | null)[]>(Array(total).fill(null));
  /** Kérdésenként az ebben a nézetben utoljára ellenőrzött válasz (JSON) — ebből tudjuk, változott-e azóta. */
  const lastCheckedRef = useRef<(string | undefined)[]>(Array(total).fill(undefined));
  const resultsRef = useRef(results);
  resultsRef.current = results;
  /** Folyamatban lévő ellenőrzések: a Befejezés megvárja őket. */
  const pendingRef = useRef(new Set<Promise<unknown>>());

  const [phase, setPhase] = useState<Phase>(content.introPage?.showIntroPage ? "intro" : "questions");
  const [current, setCurrent] = useState(0);
  const [finalResult, setFinalResult] = useState<H5PAttemptResponse | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const record = useCallback((pos: number, r: QuestionSetChildResult | null) => {
    resultsRef.current = resultsRef.current.map((x, i) => (i === pos ? r : x));
    setResults(resultsRef.current);
  }, []);

  const step = useCallback(
    async (payload: H5PJson): Promise<H5PJson> => {
      if (!onStep) throw new Error("no step handler");
      const promise = onStep(payload);
      pendingRef.current.add(promise);
      try {
        return await promise;
      } finally {
        pendingRef.current.delete(promise);
      }
    },
    [onStep],
  );

  const check = useCallback(
    async (pos: number, answers: H5PJson): Promise<QuestionSetChildResult> => {
      const r = (await step({ question: pos, answers })) as unknown as QuestionSetChildResult;
      lastCheckedRef.current[pos] = JSON.stringify(answers);
      record(pos, r);
      return r;
    },
    [step, record],
  );

  /** Kérdésenként stabil callbackek (a gyermekek effectje ezektől függ). */
  const handlers = useMemo(
    () =>
      questions.map((_, pos) => ({
        submit: async (answers: H5PJson) => toAttempt(await check(pos, answers)),
        change: (answers: H5PJson | null) => {
          answersRef.current[pos] = answers;
          setAnswered((prev) => (prev[pos] === !!answers ? prev : prev.map((x, i) => (i === pos ? !!answers : x))));
        },
      })),
    [questions, check],
  );

  const goTo = (pos: number) => {
    if (pos < 0 || pos >= total) return;
    if (backwardsDisabled && pos < current) return;
    setCurrent(pos);
  };

  const finish = async () => {
    const unanswered = resultsRef.current.filter((r, i) => !r && !answersRef.current[i]).length;
    if (unanswered > 0 && !window.confirm(t("h5p.player.qsUnansweredConfirm", { count: unanswered }))) return;
    setBusy(true);
    setError(null);
    try {
      // Egy gyermek épp folyamatban lévő ellenőrzése előbb fusson le (különben a lenti újraellenőrzés ütközne vele).
      await Promise.allSettled([...pendingRef.current]);
      // A hivatalos lejátszó befejezéskor minden kérdés AKTUÁLIS válaszát pontozza: a nem ellenőrzött vagy az
      // ellenőrzés óta módosított válaszokat kiértékeljük, az újrapróbálás után üresen hagyottat töröljük (0 pont).
      for (let i = 0; i < total; i++) {
        const stored = resultsRef.current[i];
        if (stored?.locked) continue;
        const answers = answersRef.current[i];
        const last = lastCheckedRef.current[i];
        if (answers && JSON.stringify(answers) !== last) {
          await check(i, answers);
        } else if (!answers && stored && last !== undefined) {
          await step({ question: i, clear: true });
          lastCheckedRef.current[i] = undefined;
          record(i, null);
        }
      }
      setFinalResult(await onSubmit({}));
      setPhase("result");
    } catch {
      setError(t("h5p.player.submitError"));
    } finally {
      setBusy(false);
    }
  };

  if (session?.locked === true) {
    return (
      <Box sx={{ width: "100%" }}>
        <Alert severity="info">{t("h5p.player.locked")}</Alert>
        {alreadyPassed && onComplete && (
          <MissionPlayerActions>
            <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
          </MissionPlayerActions>
        )}
      </Box>
    );
  }

  if (phase === "intro") {
    const passPercentage = content.passPercentage ?? 50;
    const count = typeof meta.questionCount === "number" ? meta.questionCount : total;
    return (
      <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
        <Box sx={{ width: "100%", maxWidth: 700, bgcolor: retroQuiz.panel, border: `2px solid ${retroQuiz.border}`, p: { xs: 2.5, sm: 4 }, color: retroQuiz.text }}>
          <Typography component="h2" sx={{ fontFamily: retroQuiz.font, color: retroQuiz.amber, fontSize: { xs: "1.2rem", sm: "1.5rem" }, mb: 1 }}>
            {content.introPage?.title || t("h5p.types.questionSet")}
          </Typography>
          <Typography sx={{ fontFamily: retroQuiz.font, color: retroQuiz.muted, fontSize: "0.85rem", mb: 2 }}>
            {t("h5p.player.qsIntroMeta", { count, pass: passPercentage })}
          </Typography>
          <Box sx={{ fontFamily: retroQuiz.font, lineHeight: 1.6, "& p": { mt: 0 } }}>
            <H5PRichText html={content.introPage?.introduction} />
          </Box>
        </Box>
        <MissionPlayerActions>
          <RetroButton color="green" labelKey="h5p.player.qsStart" onClick={() => setPhase("questions")} data-cy="h5p-qs-start" />
          {alreadyPassed && onComplete && (
            <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
          )}
        </MissionPlayerActions>
      </Box>
    );
  }

  if (phase === "result" && finalResult) {
    const feedback = finalResult.feedback as QuestionSetFeedback | null;
    return (
      <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
        <ResultBanner result={finalResult} message={overallFeedback(content, finalResult.score, finalResult.maxScore)} />
        <Box component="table" data-testid="h5p-qs-results"
          sx={{ mt: 3, width: "100%", maxWidth: 700, borderCollapse: "collapse", fontFamily: retroQuiz.font, color: retroQuiz.text,
                "& th, & td": { borderBottom: `1px solid ${retroQuiz.border}`, p: 1, textAlign: "left" }, "& th": { color: retroQuiz.dim, fontWeight: "normal" } }}>
          <thead>
            <tr>
              <th>#</th>
              <th>{t("h5p.player.qsType")}</th>
              <th>{t("h5p.player.qsPoints")}</th>
            </tr>
          </thead>
          <tbody>
            {(feedback?.questions ?? []).map((q) => {
              const full = q.maxScore > 0 && q.score === q.maxScore;
              const color = !q.answered ? retroQuiz.dim : full ? retroQuiz.green : retroQuiz.red;
              return (
                <tr key={q.question}>
                  <td>{q.question + 1}</td>
                  <td>{t(h5pTypeLabelKeys[q.library] ?? q.library)}</td>
                  <td style={{ color }}>
                    {q.score} / {q.maxScore} {!q.answered ? "–" : full ? "✓" : "✕"}
                  </td>
                </tr>
              );
            })}
          </tbody>
        </Box>
        <MissionPlayerActions>
          {content.endGame?.showRetryButton !== false && onRestart && (
            <RetroButton color="red" labelKey="h5p.player.retry" onClick={onRestart} data-cy="h5p-retry-btn" />
          )}
          {finalResult.passed && onComplete && (
            <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
          )}
        </MissionPlayerActions>
      </Box>
    );
  }

  const dotState = (i: number) => {
    const r = results[i];
    if (r && typeof r.score !== "number") return "answered"; // csak-a-végén-ellenőrzés: a pont rejtett
    if (r) return r.maxScore > 0 && r.score === r.maxScore ? "correct" : "incorrect";
    return answered[i] ? "answered" : "empty";
  };
  const dotColor = { correct: retroQuiz.green, incorrect: retroQuiz.red, answered: retroQuiz.amber, empty: retroQuiz.control } as const;

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      <Box sx={{ width: "100%", maxWidth: 700, display: "flex", alignItems: "center", justifyContent: "space-between", mb: 3, gap: 2 }}>
        <Typography aria-live="polite" sx={{ fontFamily: retroQuiz.font, color: retroQuiz.amber, fontSize: "0.85rem" }} data-testid="h5p-qs-progress">
          {t("h5p.player.qsProgress", { current: current + 1, total })}
        </Typography>
        {content.progressType !== "textual" && total <= 30 && (
          <Box role="tablist" aria-label={t("h5p.player.qsNavigation")} sx={{ display: "flex", flexWrap: "wrap", gap: 0.75, justifyContent: "flex-end" }}>
            {questions.map((_, i) => {
              const state = dotState(i);
              return (
                <Box
                  key={i}
                  component="button"
                  type="button"
                  role="tab"
                  aria-selected={i === current}
                  aria-label={t("h5p.player.qsDot", { n: i + 1, state: t(`h5p.player.qsState.${state}`) })}
                  // visszalépés-tiltásnál a pontsor nem navigál (questionset.js handleProgressDotClick)
                  disabled={backwardsDisabled}
                  onClick={() => goTo(i)}
                  data-testid={`h5p-qs-dot-${i}`}
                  data-state={state}
                  sx={{
                    width: 14, height: 14, p: 0, borderRadius: "50%", cursor: "pointer",
                    border: `2px solid ${i === current ? retroQuiz.text : dotColor[state]}`,
                    bgcolor: state === "empty" ? "transparent" : dotColor[state],
                    "&:disabled": { cursor: "default", opacity: 0.6 },
                  }}
                />
              );
            })}
          </Box>
        )}
      </Box>

      {questions.map((q, i) => {
        const Child = childPlayers[machineName(q.library)];
        const previous = restored[i];
        return (
          <Box key={i} role="tabpanel" hidden={i !== current} sx={{ width: "100%", display: i === current ? "flex" : "none", flexDirection: "column", alignItems: "center" }}>
            {previous && typeof previous.score === "number" && (
              <Alert severity={previous.locked ? "info" : "success"} sx={{ mb: 2, width: "100%", maxWidth: 700 }}>
                {t("h5p.player.qsPreviouslyChecked", { score: previous.score, max: previous.maxScore })}
              </Alert>
            )}
            {previous?.locked ? null : Child ? (
              <ResultBannerVariant.Provider value="question">
              <Child
                missionId={missionId}
                content={q.params}
                meta={q.meta ?? {}}
                onSubmit={handlers[i].submit}
                onAnswerChange={handlers[i].change}
                active={i === current && !busy && !checkAtEndOnly && !readOnly}
              />
              </ResultBannerVariant.Provider>
            ) : (
              <Alert severity="warning">{t("h5p.player.unsupportedType", { type: q.library })}</Alert>
            )}
          </Box>
        );
      })}

      {readOnly && <Alert severity="info" sx={{ mt: 2 }}>{t("h5p.player.qsPreview")}</Alert>}
      {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

      <MissionPlayerActions>
        {current > 0 && !backwardsDisabled && (
          <RetroButton color="blue" labelKey="h5p.player.qsPrevious" onClick={() => goTo(current - 1)} disabled={busy} data-cy="h5p-qs-prev" />
        )}
        {current < total - 1 ? (
          <RetroButton color="blue" labelKey="h5p.player.qsNext" onClick={() => goTo(current + 1)} disabled={busy} data-cy="h5p-qs-next" />
        ) : (
          !readOnly && <RetroButton color="yellow" labelKey="h5p.player.finish" onClick={finish} disabled={busy} data-cy="h5p-qs-finish" />
        )}
      </MissionPlayerActions>
    </Box>
  );
};

export default QuestionSetPlayer;
