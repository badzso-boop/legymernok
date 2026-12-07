import React from "react";
import { Box, Typography } from "@mui/material";
import { motion, useReducedMotion } from "framer-motion";
import { useTranslation } from "react-i18next";
import { retroQuiz, retroMotion } from "../../../theme/retroQuiz";
import type { H5PAttemptResponse } from "../../../types/h5p";
import H5PRichText from "./H5PRichText";

/** Ellenőrzés utáni eredménysor a kártya alatt (pontszám + üzenet), QUIZ-színekkel. */
const ResultBanner: React.FC<{ result: H5PAttemptResponse; message?: string }> = ({ result, message }) => {
  const { t } = useTranslation();
  const reduceMotion = useReducedMotion();
  const color = result.passed ? retroQuiz.green : retroQuiz.red;
  return (
    <motion.div
      initial={reduceMotion ? false : { opacity: 0, y: 8 }}
      animate={reduceMotion ? undefined : result.passed ? { y: 0, ...retroMotion.flash } : { opacity: 1, y: 0 }}
    >
      <Box
        role="status"
        aria-live="polite"
        data-testid="h5p-result"
        sx={{
          mt: 3, p: 2, maxWidth: "700px", width: "100%",
          border: `2px solid ${color}`, bgcolor: retroQuiz.panel, color: retroQuiz.text,
          fontFamily: retroQuiz.font,
        }}
      >
        <Typography sx={{ fontFamily: retroQuiz.font, color, fontWeight: "bold" }}>
          {result.passed ? t("h5p.player.passed") : t("h5p.player.failed")}{" "}
          [{t("h5p.player.score", { score: result.score, max: result.maxScore })}]
        </Typography>
        {message && (
          <Box sx={{ mt: 1, color: retroQuiz.muted, "& p": { m: 0 } }}>
            <H5PRichText html={message} />
          </Box>
        )}
      </Box>
    </motion.div>
  );
};

export default ResultBanner;
