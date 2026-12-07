import React from "react";
import { Box, Typography } from "@mui/material";
import { motion, useReducedMotion } from "framer-motion";
import { Check, X } from "lucide-react";
import { retroQuiz, retroMotion } from "../../../theme/retroQuiz";
import H5PRichText from "./H5PRichText";

export type ChoiceState = "idle" | "selected" | "correct" | "incorrect" | "missed";

interface ChoiceTileProps {
  html: string;
  multi: boolean;
  state: ChoiceState;
  disabled?: boolean;
  feedback?: string;
  onToggle: () => void;
}

const COLORS: Record<ChoiceState, string> = {
  idle: retroQuiz.muted,
  selected: retroQuiz.amber,
  correct: retroQuiz.green,
  incorrect: retroQuiz.red,
  missed: retroQuiz.green,
};

/**
 * Egy válaszlehetőség a QUIZ OptionRow/QuestionCardView mintájára (monospace, amber kiválasztás),
 * kiegészítve az ellenőrzés utáni állapotokkal: helyes (zöld ✓), hibás (piros ✕, rázás),
 * kimaradt helyes (szaggatott zöld keret). Színen kívül mindig ikon is jelzi az állapotot.
 */
const ChoiceTile: React.FC<ChoiceTileProps> = ({ html, multi, state, disabled, feedback, onToggle }) => {
  const reduceMotion = useReducedMotion();
  const color = COLORS[state];
  const checked = state !== "idle" && state !== "missed";
  const borderStyle = state === "missed" ? "dashed" : "solid";

  return (
    <motion.div animate={!reduceMotion && state === "incorrect" ? retroMotion.shake : undefined}>
      <Box
        component="button"
        type="button"
        role={multi ? "checkbox" : "radio"}
        aria-checked={checked}
        disabled={disabled}
        onClick={onToggle}
        data-state={state}
        sx={{
          display: "flex", alignItems: "flex-start", gap: 1.5, width: "100%", textAlign: "left",
          mb: 1, p: 1.5, minHeight: 44, cursor: disabled ? "default" : "pointer",
          bgcolor: "transparent", color,
          border: `1px ${borderStyle} ${state === "idle" ? "transparent" : color}`,
          fontFamily: retroQuiz.font, fontSize: "1rem",
          transition: "color 120ms, border-color 120ms",
          "&:hover": disabled ? undefined : { bgcolor: retroQuiz.hover },
          "&:focus-visible": { outline: `2px solid ${retroQuiz.amber}`, outlineOffset: 2 },
          "& p, & div": { m: 0 },
        }}
      >
        <Box
          aria-hidden
          sx={{
            flexShrink: 0, width: 20, height: 20, mt: "2px",
            border: `2px solid ${state === "idle" ? retroQuiz.control : color}`,
            borderRadius: multi ? 0 : "50%",
            display: "flex", alignItems: "center", justifyContent: "center",
          }}
        >
          {state === "correct" && <Check size={14} />}
          {state === "incorrect" && <X size={14} />}
          {state === "selected" && <Box sx={{ width: 10, height: 10, bgcolor: color, borderRadius: multi ? 0 : "50%" }} />}
        </Box>
        <Box sx={{ flex: 1 }}>
          <H5PRichText html={html} />
          {feedback && (
            <Typography variant="caption" sx={{ display: "block", mt: 0.5, color: retroQuiz.muted, fontFamily: retroQuiz.font }}>
              <H5PRichText html={feedback} />
            </Typography>
          )}
        </Box>
      </Box>
    </motion.div>
  );
};

export default ChoiceTile;
