import React, { useEffect, useRef, useState } from "react";
import { Alert, Box, CircularProgress } from "@mui/material";
import { useTranslation } from "react-i18next";
import RetroButton from "../../RetroButton";
import { MissionPlayerActions } from "../../shared/MissionPlayerShell";
import ResultBanner from "../shared/ResultBanner";
import { retroQuiz } from "../../../theme/retroQuiz";
import type { H5PAttemptResponse, H5PFallbackMeta, H5PJson, H5PPlayerProps } from "../../../types/h5p";

/** A lejátszó-oldal (public/h5p-player/player.js) üzenetei. */
type PlayerMessage =
  | { type: "h5p-ready" }
  | { type: "h5p-loaded" }
  | { type: "h5p-error"; message?: string }
  | { type: "h5p-resize"; height?: number }
  | { type: "h5p-xapi"; verb?: string; score?: { raw: number; max: number } | null; success?: boolean | null; root?: boolean };

/**
 * Pont nélküli (bemutató) típusok: itt nincs xAPI-pontszám, a kadét a „Megnéztem” gombbal teljesít. Más típusnál a
 * gomb nem jelenik meg (különben megkerülhetné a feladatot).
 */
const NON_SCORED_LIBRARIES = new Set([
  "H5P.Accordion", "H5P.Dialogcards", "H5P.ImageHotspots", "H5P.Timeline", "H5P.Agamotto", "H5P.ImageJuxtaposition",
  "H5P.ImageSlider", "H5P.Chart", "H5P.Collage", "H5P.AdvancedText", "H5P.Column", "H5P.Flashcards",
]);

const SCORING_VERBS = new Set(["answered", "completed"]);

/**
 * A natív lejátszóval nem rendelkező H5P-típusok a hivatalos lejátszóval (h5p-standalone), sandboxolt iframe-ben
 * (plans/h5p_fejlesztesi_terv.md PR 6): `sandbox="allow-scripts"`, allow-same-origin NÉLKÜL — a library-k kódja
 * átlátszatlan originben fut, a fő oldal localStorage-át (JWT) nem éri el. A tartalmat mi küldjük be postMessage-dzsel,
 * a pontot a H5P xAPI-eseményéből adjuk be (CLIENT_XAPI: a szerver csak a korlátokat ellenőrzi).
 */
const FallbackH5PPlayer: React.FC<H5PPlayerProps> = ({ mainLibrary, content, meta, onSubmit, onComplete, alreadyPassed }) => {
  const { t } = useTranslation();
  const iframeRef = useRef<HTMLIFrameElement>(null);
  const [height, setHeight] = useState(480);
  const [loaded, setLoaded] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [result, setResult] = useState<H5PAttemptResponse | null>(null);
  const [submitting, setSubmitting] = useState(false);
  const lastSubmitted = useRef<string | null>(null);
  const fallback = meta as H5PFallbackMeta;
  const library = mainLibrary ?? "";
  const nonScored = NON_SCORED_LIBRARIES.has(library);

  const submitRef = useRef<(answers: H5PJson) => Promise<void>>(async () => undefined);
  submitRef.current = async (answers: H5PJson) => {
    const key = JSON.stringify(answers);
    if (lastSubmitted.current === key) return; // ugyanaz az eredmény (pl. answered + completed) csak egyszer
    lastSubmitted.current = key;
    setSubmitting(true);
    try {
      setResult(await onSubmit(answers));
      setError(null);
    } catch {
      lastSubmitted.current = null;
      setError(t("h5p.player.submitError"));
    } finally {
      setSubmitting(false);
    }
  };

  useEffect(() => {
    const onMessage = (event: MessageEvent) => {
      // Csak a saját iframe-ünk üzenete (az originje "null", ezért a forrás ablakot nézzük).
      if (!iframeRef.current || event.source !== iframeRef.current.contentWindow) return;
      const data = event.data as PlayerMessage;
      if (!data || typeof data !== "object") return;
      switch (data.type) {
        case "h5p-ready":
          iframeRef.current.contentWindow?.postMessage(
            {
              type: "h5p-init",
              h5pJson: fallback.h5pJson,
              contentJson: content,
              contentPath: fallback.contentPath,
              librariesPath: fallback.librariesPath,
            },
            "*", // az iframe originje átlátszatlan; a tartalom a kadétnál amúgy is megvan
          );
          break;
        case "h5p-loaded":
          setLoaded(true);
          break;
        case "h5p-error":
          setError(t("h5p.player.loadError"));
          break;
        case "h5p-resize":
          if (typeof data.height === "number" && Number.isFinite(data.height)) {
            setHeight(Math.max(200, Math.min(4000, Math.ceil(data.height) + 8)));
          }
          break;
        case "h5p-xapi": {
          const score = data.score;
          if (!data.root || !score || !SCORING_VERBS.has(data.verb ?? "")) return;
          const max = Math.round(score.max);
          const raw = Math.round(score.raw);
          if (!(max >= 0) || !(raw >= 0) || raw > max) return;
          const answers: H5PJson = { score: raw, maxScore: max };
          if (typeof data.success === "boolean") answers.success = data.success;
          void submitRef.current(answers);
          break;
        }
      }
    };
    window.addEventListener("message", onMessage);
    return () => window.removeEventListener("message", onMessage);
  }, [content, fallback.h5pJson, fallback.contentPath, fallback.librariesPath, t]);

  return (
    <Box sx={{ display: "flex", flexDirection: "column", alignItems: "center", width: "100%" }}>
      <Box sx={{ width: "100%", maxWidth: 1100, position: "relative", border: `2px solid ${retroQuiz.border}`, bgcolor: retroQuiz.bg }}>
        {!loaded && !error && (
          <Box sx={{ position: "absolute", inset: 0, display: "flex", alignItems: "center", justifyContent: "center" }}>
            <CircularProgress size={28} />
          </Box>
        )}
        <iframe
          ref={iframeRef}
          title={t("h5p.player.officialPlayerTitle")}
          src="/h5p-player/player.html"
          // allow-same-origin SZÁNDÉKOSAN nincs: a futtatott library-kód így nem fér a fő oldal tárolóihoz.
          sandbox="allow-scripts"
          referrerPolicy="no-referrer"
          data-testid="h5p-fallback-iframe"
          style={{ width: "100%", height, border: 0, display: "block", background: retroQuiz.bg }}
        />
      </Box>

      {result && <ResultBanner result={result} />}
      {error && <Alert severity="error" sx={{ mt: 2 }}>{error}</Alert>}

      <MissionPlayerActions>
        {nonScored && !result && loaded && (
          <RetroButton color="green" labelKey="h5p.player.markDone" onClick={() => submitRef.current({ score: 0, maxScore: 0 })}
            disabled={submitting} data-cy="h5p-mark-done-btn" />
        )}
        {(result?.passed || (alreadyPassed && !result)) && onComplete && (
          <RetroButton color="yellow" labelKey="h5p.player.next" onClick={onComplete} data-cy="h5p-next-btn" />
        )}
      </MissionPlayerActions>
    </Box>
  );
};

export default FallbackH5PPlayer;
