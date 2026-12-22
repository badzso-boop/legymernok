import type React from "react";
import type { H5PPlayerProps } from "../../../types/h5p";
import MultiChoicePlayer from "./MultiChoicePlayer";
import TrueFalsePlayer from "./TrueFalsePlayer";
import BlanksPlayer from "./BlanksPlayer";
import DragTextPlayer from "./DragTextPlayer";

/**
 * A kérdéssor-gyermekként is használható natív lejátszók (a backend `QuestionSetScorer` gyermek-típusai).
 * Külön fájlban, hogy a `QuestionSetPlayer` és az `index.ts` ne importálja körbe egymást.
 */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export const childPlayers: Record<string, React.FC<H5PPlayerProps<any>>> = {
  "H5P.MultiChoice": MultiChoicePlayer,
  "H5P.TrueFalse": TrueFalsePlayer,
  "H5P.Blanks": BlanksPlayer,
  "H5P.DragText": DragTextPlayer,
};
