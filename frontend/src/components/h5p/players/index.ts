import type React from "react";
import type { H5PPlayerProps } from "../../../types/h5p";
import MultiChoicePlayer from "./MultiChoicePlayer";
import TrueFalsePlayer from "./TrueFalsePlayer";
import SingleChoiceSetPlayer from "./SingleChoiceSetPlayer";
import BlanksPlayer from "./BlanksPlayer";
import DragTextPlayer from "./DragTextPlayer";

/**
 * Gépnév → natív lejátszó. A backend `H5PNativeTypeRegistry`/`H5PScorerRegistry` párja: csak olyan
 * típus kerülhet ide, aminek van szerver oldali pontozója.
 */
// eslint-disable-next-line @typescript-eslint/no-explicit-any
export const nativePlayers: Record<string, React.FC<H5PPlayerProps<any>>> = {
  "H5P.MultiChoice": MultiChoicePlayer,
  "H5P.TrueFalse": TrueFalsePlayer,
  "H5P.SingleChoiceSet": SingleChoiceSetPlayer,
  "H5P.Blanks": BlanksPlayer,
  "H5P.DragText": DragTextPlayer,
};

/** Gépnév → i18n kulcs a típus nevéhez (`h5p.types.*`). */
export const h5pTypeLabelKeys: Record<string, string> = {
  "H5P.MultiChoice": "h5p.types.multiChoice",
  "H5P.TrueFalse": "h5p.types.trueFalse",
  "H5P.SingleChoiceSet": "h5p.types.singleChoiceSet",
  "H5P.Blanks": "h5p.types.blanks",
  "H5P.DragText": "h5p.types.dragText",
};
