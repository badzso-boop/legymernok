import React, { useEffect, useRef, useState } from "react";
import { Alert, Box, ButtonBase, Typography } from "@mui/material";
import { motion, useReducedMotion } from "framer-motion";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import TaskCard from "../shared/TaskCard";
import H5PMediaImage from "../shared/H5PMediaImage";
import H5PRichText from "../shared/H5PRichText";
import ResultBanner from "../shared/ResultBanner";
import { retroQuiz } from "../../../theme/retroQuiz";
import type {
  BranchingContent,
  BranchingScreen,
  BranchingView,
  H5PAttemptResponse,
  H5PImageFile,
  H5PJson,
  H5PPlayerProps,
} from "../../../types/h5p";

/** A történet képei puszta `{path}` objektumok; a közös képmegjelenítő H5P.Image-et vár. */
const StoryImage: React.FC<{ missionId: string; image?: H5PImageFile; alt?: string }> = ({ missionId, image, alt }) =>
  image ? (
    <H5PMediaImage key={image.path} missionId={missionId} media={{ library: "H5P.Image 1.1", params: { file: image, alt } }} />
  ) : null;

const StoryText: React.FC<{ html?: string }> = ({ html }) =>
  html ? (
    <Box
      sx={{
        fontFamily: retroQuiz.font, fontSize: { xs: "1rem", sm: "1.05rem" }, lineHeight: 1.7, overflowWrap: "anywhere",
        "& p": { mt: 0, mb: 2 }, "& ul, & ol": { mt: 0, mb: 2, pl: 3 }, "& strong": { color: retroQuiz.amber },
      }}
    >
      <H5PRichText html={html} />
    </Box>
  ) : null;

/**
 * H5P.BranchingScenario — elágazó történet (plans/story_learning.md). A történetet a szerver vezeti: minden lépésre
 * csak a következő jelenetet (vagy a befejezést) adja vissza. A döntéseken nincs helyes/hibás jelölés, mert
 * következményük van, nem osztályzatuk.
 */
const BranchingScenarioPlayer: React.FC<H5PPlayerProps<BranchingContent>> = ({
  missionId, content, meta, session, onStep, onSubmit, onComplete, onRestart, alreadyPassed, active = true,
}) => {
  const { t } = useTranslation();
  const reduceMotion = useReducedMotion();
  // Előnézet (nincs mission:start) vagy lezárt: csak a kezdés és az első jelenet látszik.
  const readOnly = session?.preview === true || session?.locked === true;
  const [view, setView] = useState<BranchingView>(content);
  const [started, setStarted] = useState(session?.started === true);
  /** A választásra adott köztes visszajelzés, a következő jelenet előtt. */
  const [feedback, setFeedback] = useState<BranchingScreen | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(false);
  const [result, setResult] = useState<H5PAttemptResponse | null>(null);
  const mounted = useRef(true);
  const autoSubmitted = useRef(false);
  const card = useRef<HTMLDivElement>(null);

  useEffect(() => {
    mounted.current = true;
    return () => {
      mounted.current = false;
    };
  }, []);

  const { scene, ending } = view;
  const scored = meta.scored === true;
  const bestEnding = !!ending && (!scored || (ending.maxScore > 0 && ending.score === ending.maxScore));
  const phase = !started ? "intro" : feedback ? "feedback" : ending ? "ending" : "scene";
  const screenKey = `${phase}-${view.stepCount}`;

  // Jelenetváltáskor a fókusz (és a görgetés) az új kártyára kerül; az első megjelenéskor nem.
  const shownScreen = useRef(screenKey);
  useEffect(() => {
    if (shownScreen.current === screenKey) return;
    shownScreen.current = screenKey;
    card.current?.focus({ preventScroll: true });
    card.current?.scrollIntoView?.({ block: "center" });
  }, [screenKey]);

  const step = async (payload: H5PJson) => {
    if (busy || readOnly || !onStep) return;
    setBusy(true);
    setError(false);
    try {
      const next = (await onStep(payload)) as unknown as BranchingView;
      if (!mounted.current) return;
      setView(next);
      setFeedback(next.feedback ?? null);
    } catch (err) {
      if (!mounted.current) return;
      // 400: a történet már máshol tart (dupla kattintás, másik fül, közben módosult) → az állás újratöltése.
      const status = (err as { response?: { status?: number } })?.response?.status;
      if (status === 400 && onRestart) onRestart();
      else setError(true);
    } finally {
      if (mounted.current) setBusy(false);
    }
  };

  const submit = async () => {
    setBusy(true);
    setError(false);
    try {
      const attempt = await onSubmit({});
      if (mounted.current) setResult(attempt);
    } catch (err) {
      if (!mounted.current) return;
      // 400: a munkamenet már lezárult (másik fül beküldte, a válasz elveszett) → az állás újratöltése.
      const status = (err as { response?: { status?: number } })?.response?.status;
      if (status === 400 && onRestart) onRestart();
      else setError(true);
    } finally {
      if (mounted.current) setBusy(false);
    }
  };

  // A legjobb befejezésnél nincs min gondolkodni: magától beküldjük (hibánál a „Befejezés” gomb marad).
  useEffect(() => {
    if (!bestEnding || readOnly || autoSubmitted.current) return;
    autoSubmitted.current = true;
    void submit();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [bestEnding, readOnly]);

  const alternatives = phase === "scene" && scene?.type === "question" ? scene.alternatives ?? [] : [];
  const choose = (alternative: number) => void step({ action: "choose", node: scene?.node, alternative });

  // 1–9: választás billentyűvel.
  useEffect(() => {
    if (!active || alternatives.length === 0) return;
    const onKey = (e: KeyboardEvent) => {
      if (e.repeat || e.ctrlKey || e.altKey || e.metaKey) return;
      if (e.target instanceof HTMLElement && e.target.closest("input, textarea, select, [contenteditable]")) return;
      const index = Number(e.key) - 1;
      if (Number.isInteger(index) && index >= 0 && index < alternatives.length) choose(index);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  const restart = () => {
    if (window.confirm(t("h5p.player.storyRestartConfirm"))) void step({ action: "restart" });
  };

  const screenCard = (screen: BranchingScreen, imageAlt?: string) => (
    <TaskCard
      question={screen.title || screen.subtitle || ""}
      modeLabel={t("h5p.types.branchingScenario")}
      media={<StoryImage missionId={missionId} image={screen.image} alt={imageAlt} />}
    >
      {screen.title && <StoryText html={screen.subtitle} />}
    </TaskCard>
  );

  const renderScene = () => {
    if (!scene) return <Alert severity="warning">{t("h5p.player.loadError")}</Alert>;
    if (scene.type === "question") {
      return (
        <TaskCard question={scene.question ?? ""} modeLabel={t("h5p.player.storyDecision")} modeHighlighted>
          {alternatives.map((text, index) => (
            <ButtonBase
              key={index}
              onClick={() => choose(index)}
              disabled={busy || readOnly}
              data-testid="h5p-story-choice"
              sx={{
                display: "flex", alignItems: "flex-start", justifyContent: "flex-start", gap: 1.5, width: "100%",
                minHeight: 48, mb: 1.5, p: 1.5, textAlign: "left",
                color: retroQuiz.text, border: `1px solid ${retroQuiz.control}`, fontFamily: retroQuiz.font, fontSize: "1rem",
                "&:hover": { bgcolor: retroQuiz.hover, borderColor: retroQuiz.amber },
                "&.Mui-focusVisible": { outline: `2px solid ${retroQuiz.amber}`, outlineOffset: 2 },
              }}
            >
              <Box component="span" aria-hidden sx={{ color: retroQuiz.amber, flexShrink: 0 }}>{index + 1}.</Box>
              <Box component="span" sx={{ minWidth: 0, overflowWrap: "anywhere" }}><H5PRichText html={text} /></Box>
            </ButtonBase>
          ))}
        </TaskCard>
      );
    }
    return (
      <TaskCard
        question={scene.title || scene.text || ""}
        modeLabel={t("h5p.types.branchingScenario")}
        media={<StoryImage missionId={missionId} image={scene.image} alt={scene.imageAlt} />}
      >
        {scene.title && <StoryText html={scene.text} />}
      </TaskCard>
    );
  };

  const canProceed = phase === "scene" && !!scene && scene.type !== "question" && !readOnly;
  const start = content.startScreen;

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      {started && (
        <Box sx={{ width: "100%", maxWidth: "700px", display: "flex", justifyContent: "space-between", alignItems: "center", mb: 3, minHeight: 32 }}>
          <Typography variant="caption" sx={{ fontFamily: retroQuiz.font, color: retroQuiz.muted }}>
            [{t("h5p.player.storySteps", { count: view.stepCount })}]
          </Typography>
          {!readOnly && !result && !bestEnding && view.stepCount > 0 && (
            <ButtonBase onClick={restart} disabled={busy} data-cy="h5p-story-restart-btn"
              sx={{ fontFamily: retroQuiz.font, fontSize: "0.75rem", color: retroQuiz.muted, p: 1, textDecoration: "underline" }}>
              {t("h5p.player.storyRestart")}
            </ButtonBase>
          )}
        </Box>
      )}

      <motion.div
        key={screenKey}
        initial={reduceMotion ? false : { opacity: 0, x: 24 }}
        animate={{ opacity: 1, x: 0 }}
        transition={{ duration: 0.2 }}
        style={{ width: "100%", display: "flex", justifyContent: "center" }}
      >
        <Box ref={card} tabIndex={-1} data-testid={`h5p-story-${phase}`}
          sx={{ width: "100%", display: "flex", justifyContent: "center", "&:focus": { outline: "none" } }}>
          {phase === "intro" && screenCard({ ...start, title: start?.title || content.title }, start?.imageAlt)}
          {phase === "feedback" && feedback && screenCard(feedback)}
          {phase === "ending" && ending && screenCard(ending)}
          {phase === "scene" && renderScene()}
        </Box>
      </motion.div>

      {phase === "ending" && ending && scored && !result && !bestEnding && (
        <Typography sx={{ mt: 2, fontFamily: retroQuiz.font, color: retroQuiz.amber }} data-testid="h5p-story-score">
          {t("h5p.player.score", { score: ending.score, max: ending.maxScore })}
        </Typography>
      )}
      {result && <ResultBanner result={result} />}
      {readOnly && started && <Alert severity="info" sx={{ mt: 2 }}>{t("h5p.player.storyPreview")}</Alert>}
      {error && <Alert severity="error" sx={{ mt: 2 }}>{t("h5p.player.submitError")}</Alert>}

      {active && (
        <MissionPlayerActions>
          {phase === "intro" && (
            <RetroButton color="green" labelKey="h5p.player.storyStart" onClick={() => setStarted(true)} data-cy="h5p-story-start-btn" />
          )}
          {phase === "scene" && scene?.canGoBack && !readOnly && (
            <RetroButton color="red" labelKey="h5p.player.storyBack" disabled={busy}
              onClick={() => void step({ action: "back", node: scene.node })} data-cy="h5p-story-back-btn" />
          )}
          {phase === "feedback" && (
            <RetroButton color="yellow" labelKey="h5p.player.next" onClick={() => setFeedback(null)} data-cy="h5p-story-next-btn" />
          )}
          {canProceed && (
            <RetroButton color="yellow" labelKey="h5p.player.next" disabled={busy}
              onClick={() => void step({ action: "proceed", node: scene.node })} data-cy="h5p-story-next-btn" />
          )}
          {phase === "ending" && ending && !result && (
            <>
              {!bestEnding && ending.canReturnToDecision && (
                <RetroButton color="yellow" labelKey="h5p.player.storyLastDecision" disabled={busy}
                  onClick={() => void step({ action: "lastDecision" })} data-cy="h5p-story-decision-btn" />
              )}
              {(!bestEnding || error) && (
                <RetroButton color="green" labelKey="h5p.player.finish" disabled={busy}
                  onClick={() => void submit()} data-cy="h5p-story-finish-btn" />
              )}
            </>
          )}
          {result && onRestart && (
            <RetroButton color="red" labelKey="h5p.player.retry" onClick={onRestart} data-cy="h5p-retry-btn" />
          )}
          {(result?.passed || (alreadyPassed && !result && phase === "intro")) && onComplete && (
            <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
          )}
        </MissionPlayerActions>
      )}
    </Box>
  );
};

export default BranchingScenarioPlayer;
