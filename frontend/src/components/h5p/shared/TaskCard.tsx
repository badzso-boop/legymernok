import React from "react";
import { Box, Typography } from "@mui/material";
import { retroQuiz } from "../../../theme/retroQuiz";
import H5PRichText from "./H5PRichText";

interface TaskCardProps {
  /** A feladat szövege (H5P html). */
  question: string;
  /** Bal felső címke, pl. „EGY VÁLASZ”. */
  modeLabel?: string;
  modeHighlighted?: boolean;
  /** Jobb felső címke, pl. „VALUE: 1 PTS”. */
  valueLabel?: string;
  media?: React.ReactNode;
  children: React.ReactNode;
}

/** A QUIZ `QuestionCardView` kinézete: szögletes kártya, amber sáv a kérdés előtt, címkék a felső szélen. */
const TaskCard: React.FC<TaskCardProps> = ({ question, modeLabel, modeHighlighted, valueLabel, media, children }) => (
  <Box
    sx={{
      width: "100%",
      maxWidth: "700px",
      bgcolor: retroQuiz.panel,
      border: `2px solid ${retroQuiz.border}`,
      p: { xs: 2.5, sm: 4 },
      position: "relative",
      boxShadow: "0 0 20px rgba(0,0,0,0.5)",
      color: retroQuiz.text,
    }}
  >
    {modeLabel && (
      <Box
        sx={{
          position: "absolute", top: -12, left: 20, bgcolor: retroQuiz.tagBg, px: 1,
          border: `1px solid ${modeHighlighted ? retroQuiz.green : "#555"}`,
        }}
      >
        <Typography variant="caption" sx={{ color: modeHighlighted ? retroQuiz.green : retroQuiz.dim, fontFamily: retroQuiz.font, fontSize: "0.7rem" }}>
          {modeLabel}
        </Typography>
      </Box>
    )}
    {valueLabel && (
      <Box sx={{ position: "absolute", top: -12, right: 20, bgcolor: retroQuiz.tagBg, px: 1, border: `1px solid ${retroQuiz.tagBorder}` }}>
        <Typography variant="caption" sx={{ color: retroQuiz.amber, fontFamily: retroQuiz.font, fontSize: "0.7rem" }}>
          {valueLabel}
        </Typography>
      </Box>
    )}
    <Box
      component="div"
      data-testid="h5p-question"
      sx={{
        fontFamily: retroQuiz.font,
        fontSize: { xs: "1.1rem", sm: "1.4rem" },
        lineHeight: 1.4,
        borderLeft: `4px solid ${retroQuiz.amber}`,
        pl: 2,
        mb: 4,
        "& p": { m: 0 },
      }}
    >
      <H5PRichText html={question} />
    </Box>
    {media}
    {children}
  </Box>
);

export default TaskCard;
