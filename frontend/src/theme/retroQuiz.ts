import type { TargetAndTransition } from "framer-motion";

/**
 * A QUIZ misszió (components/forge/quiz/QuizPlayer, QuestionCardView) retro-terminál színei közös
 * konstansként — minden H5P-típus ezt a kinézetet követi (plans/h5p-design/00-alapok.md 1.5, D-24).
 * A QUIZ maga még a saját nyers értékeit használja; később átállítható ide.
 */
export const retroQuiz = {
  bg: "#000",
  panel: "#0a0a0a",
  border: "#333",
  tagBg: "#222",
  tagBorder: "#444",
  amber: "#ffb000",
  green: "#32cd32",
  red: "#ff4444",
  text: "#fff",
  muted: "#aaa",
  dim: "#666",
  control: "#444",
  hover: "rgba(255,255,255,0.05)",
  font: "monospace",
} as const;

/** Rövid, QUIZ-stílusú visszajelző mozgások (framer-motion), reduced-motion esetén kikapcsolva. */
export const retroMotion: Record<"shake" | "flash", TargetAndTransition> = {
  shake: { x: [0, -6, 6, -6, 6, 0], transition: { duration: 0.24 } },
  flash: { opacity: [1, 0.4, 1, 0.4, 1], transition: { duration: 0.32 } },
};
