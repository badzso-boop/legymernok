import React, { useEffect, useMemo, useState } from "react";
import { Alert, Box, Typography } from "@mui/material";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import TaskCard from "../shared/TaskCard";
import ResultBanner from "../shared/ResultBanner";
import TipButton from "../shared/TipButton";
import { retroQuiz } from "../../../theme/retroQuiz";
import type { BlankFeedback, DragTextContent, H5PAttemptResponse, H5PPlayerProps } from "../../../types/h5p";

const tileSx = {
  fontFamily: retroQuiz.font,
  fontSize: "16px",
  borderRadius: 0,
  cursor: "pointer",
  px: 1.25,
  py: 0.5,
  minHeight: 36,
  "&:focus-visible": { outline: `2px solid ${retroQuiz.amber}`, outlineOffset: 2 },
  "&:disabled": { cursor: "default" },
} as const;

/**
 * H5P.DragText natív lejátszó (plans/h5p-design/21-drag-the-words.md) a QUIZ dizájnjában, koppintásos móddal
 * (mint a `FillInBlankView`): koppints egy szóra, majd egy helyre; foglalt helyre a régi szó visszamegy, egy
 * kitöltött helyre koppintva (kijelölt szó nélkül) a szó visszakerül. Minden elem gomb, így billentyűzetről is
 * kezelhető. A szólistát a szerver keveri, a válasz a szavak SZÖVEGÉT küldi helyenként.
 */
const DragTextPlayer: React.FC<H5PPlayerProps<DragTextContent>> = ({ content, meta, onSubmit, onComplete, alreadyPassed, active, onAnswerChange }) => {
  const { t } = useTranslation();
  const segments = useMemo(() => content.segments ?? [], [content.segments]);
  const words = useMemo(() => content.words ?? [], [content.words]);
  const zoneCount = typeof meta.blankCount === "number" ? meta.blankCount : segments.filter((s) => s.type === "blank").length;
  const enableRetry = content.behaviour?.enableRetry !== false;

  /** Helyenként a benne lévő szó indexe a `words`-ben. */
  const [placements, setPlacements] = useState<(number | null)[]>(() => Array(zoneCount).fill(null));
  const [selectedWord, setSelectedWord] = useState<number | null>(null);
  const [result, setResult] = useState<H5PAttemptResponse | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const feedback = result?.feedback as BlankFeedback | null | undefined;
  const locked = !!result || submitting;

  useEffect(() => {
    onAnswerChange?.(placements.some((w) => w !== null) ? { placements: placements.map((w) => (w === null ? null : words[w])) } : null);
  }, [placements, words, onAnswerChange]);

  const pool = words.map((_, i) => i).filter((i) => !placements.includes(i));

  const clickWord = (wordIndex: number) => {
    if (locked) return;
    setSelectedWord((prev) => (prev === wordIndex ? null : wordIndex));
  };

  const clickZone = (zone: number) => {
    if (locked) return;
    if (selectedWord !== null) {
      setPlacements((prev) => prev.map((w, i) => (i === zone ? selectedWord : w)));
      setSelectedWord(null);
    } else if (placements[zone] !== null) {
      setPlacements((prev) => prev.map((w, i) => (i === zone ? null : w)));
    }
  };

  const check = async () => {
    setSubmitting(true);
    setError(null);
    setSelectedWord(null);
    try {
      setResult(await onSubmit({ placements: placements.map((w) => (w === null ? null : words[w])) }));
    } catch {
      setError(t("h5p.player.submitError"));
    } finally {
      setSubmitting(false);
    }
  };

  const retry = () => {
    setPlacements(Array(zoneCount).fill(null));
    setResult(null);
  };

  const renderZone = (zone: number, tip?: string) => {
    const wordIndex = placements[zone];
    const word = wordIndex === null ? null : words[wordIndex];
    const item = feedback?.blanks?.find((b) => b.index === zone);
    const color = item ? (item.correct ? retroQuiz.green : retroQuiz.red) : selectedWord !== null ? retroQuiz.amber : retroQuiz.control;
    return (
      <Box component="span" key={`z${zone}`} sx={{ display: "inline-flex", alignItems: "center", gap: 0.5, mx: 0.5, my: 0.25, verticalAlign: "middle", flexWrap: "wrap" }}>
        <Box
          component="button"
          type="button"
          onClick={() => clickZone(zone)}
          disabled={locked}
          aria-label={word ? t("h5p.player.dropZone", { n: zone + 1, word }) : t("h5p.player.dropZoneEmpty", { n: zone + 1 })}
          data-testid={`h5p-zone-${zone}`}
          data-state={item ? (item.correct ? "correct" : "incorrect") : word ? "filled" : "empty"}
          sx={{
            ...tileSx,
            minWidth: "7ch",
            color: word ? retroQuiz.text : retroQuiz.dim,
            bgcolor: retroQuiz.bg,
            border: `2px ${word ? "solid" : "dashed"} ${color}`,
          }}
        >
          {word ?? "____"}
        </Box>
        {tip && !item && <TipButton tip={tip} />}
        {item && (
          <Box component="span" sx={{ color, fontWeight: "bold" }} aria-label={item.correct ? t("h5p.player.correct") : t("h5p.player.wrong")}>
            {item.correct ? "✓" : "✕"}
          </Box>
        )}
        {item?.solution && (
          <Box component="span" sx={{ color: retroQuiz.green, fontSize: "0.85em" }} data-testid={`h5p-solution-${zone}`}>
            {t("h5p.player.solution", { solution: item.solution })}
          </Box>
        )}
        {item?.feedback && (
          <Box component="span" sx={{ color: retroQuiz.muted, fontSize: "0.85em" }}>{item.feedback}</Box>
        )}
      </Box>
    );
  };

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      <TaskCard question={content.taskDescription ?? ""}>
        <Box
          data-testid="h5p-dragtext-text"
          sx={{ fontFamily: retroQuiz.font, fontSize: { xs: "1rem", sm: "1.15rem" }, lineHeight: 2.2, color: retroQuiz.text, whiteSpace: "pre-wrap", mb: 3 }}
        >
          {segments.map((s, i) => (s.type === "text" ? <React.Fragment key={i}>{s.text}</React.Fragment> : renderZone(s.index, s.tip)))}
        </Box>

        {!result && (
          <>
            <Typography sx={{ fontFamily: retroQuiz.font, color: retroQuiz.amber, fontSize: "0.8rem", mb: 1 }}>
              {t("h5p.player.wordPool")}
            </Typography>
            <Box role="group" aria-label={t("h5p.player.wordPool")} sx={{ display: "flex", flexWrap: "wrap", gap: 1, minHeight: 40 }}>
              {pool.map((i) => (
                <Box
                  key={i}
                  component="button"
                  type="button"
                  onClick={() => clickWord(i)}
                  disabled={locked}
                  aria-pressed={selectedWord === i}
                  data-testid="h5p-word"
                  sx={{
                    ...tileSx,
                    color: selectedWord === i ? retroQuiz.bg : retroQuiz.text,
                    bgcolor: selectedWord === i ? retroQuiz.amber : retroQuiz.tagBg,
                    border: `2px solid ${selectedWord === i ? retroQuiz.amber : retroQuiz.tagBorder}`,
                  }}
                >
                  {words[i]}
                </Box>
              ))}
              {pool.length === 0 && (
                <Typography sx={{ fontFamily: retroQuiz.font, color: retroQuiz.dim, fontSize: "0.85rem" }}>{t("h5p.player.wordPoolEmpty")}</Typography>
              )}
            </Box>
            <Typography sx={{ fontFamily: retroQuiz.font, color: retroQuiz.dim, fontSize: "0.75rem", mt: 1.5 }}>
              {t("h5p.player.dragHint")}
            </Typography>
          </>
        )}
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

export default DragTextPlayer;
