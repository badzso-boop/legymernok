/** Gépnév → i18n kulcs a típus nevéhez (`h5p.types.*`). */
export const h5pTypeLabelKeys: Record<string, string> = {
  "H5P.MultiChoice": "h5p.types.multiChoice",
  "H5P.TrueFalse": "h5p.types.trueFalse",
  "H5P.SingleChoiceSet": "h5p.types.singleChoiceSet",
  "H5P.Blanks": "h5p.types.blanks",
  "H5P.DragText": "h5p.types.dragText",
  "H5P.QuestionSet": "h5p.types.questionSet",
  "H5P.BranchingScenario": "h5p.types.branchingScenario",
};

/** `"H5P.MultiChoice 1.16"` → `H5P.MultiChoice`. */
export const machineName = (library: string) => library.split(" ")[0];
