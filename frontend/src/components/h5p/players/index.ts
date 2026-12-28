import type React from "react";
import type { H5PPlayerProps } from "../../../types/h5p";
import BranchingScenarioPlayer from "./BranchingScenarioPlayer";
import SingleChoiceSetPlayer from "./SingleChoiceSetPlayer";
import QuestionSetPlayer from "./QuestionSetPlayer";
import { childPlayers } from "./childPlayers";

export { h5pTypeLabelKeys } from "./typeLabels";

/**
 * Gépnév → natív lejátszó. A backend `H5PNativeTypeRegistry`/`H5PScorerRegistry` párja: csak olyan
 * típus kerülhet ide, aminek van szerver oldali pontozója.
 */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export const nativePlayers: Record<string, React.FC<H5PPlayerProps<any>>> = {
  ...childPlayers,
  "H5P.SingleChoiceSet": SingleChoiceSetPlayer,
  "H5P.QuestionSet": QuestionSetPlayer,
  "H5P.BranchingScenario": BranchingScenarioPlayer,
};
