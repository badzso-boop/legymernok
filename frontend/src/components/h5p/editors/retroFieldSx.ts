import { retroQuiz } from "../../../theme/retroQuiz";

/** A QUIZ szerkesztő (QuizSidebar/OptionRow) beviteli mező-stílusa. */
export const retroFieldSx = {
  "& .MuiInputBase-root": { color: retroQuiz.text, fontFamily: retroQuiz.font, fontSize: "0.9rem", bgcolor: "rgba(0,0,0,0.3)" },
  "& .MuiInputLabel-root": { color: "#888", fontFamily: retroQuiz.font },
  "& .MuiInputLabel-root.Mui-focused": { color: retroQuiz.amber },
  "& .MuiOutlinedInput-notchedOutline": { borderColor: retroQuiz.border },
  "&:hover .MuiOutlinedInput-notchedOutline": { borderColor: retroQuiz.amber },
  "& .Mui-focused .MuiOutlinedInput-notchedOutline": { borderColor: retroQuiz.amber },
} as const;
