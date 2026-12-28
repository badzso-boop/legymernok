/** H5P-missziók (plans/h5p_fejlesztesi_terv.md). A `content` a hivatalos H5P content.json formátum. */

export type H5PJson = Record<string, unknown>;

export interface H5PAttemptResponse {
  score: number;
  maxScore: number;
  percentage: number;
  passed: boolean;
  submittedAt: string | null;
  /** Típusfüggő visszajelzés — csak közvetlenül beküldés után van kitöltve. */
  feedback: H5PJson | null;
}

export interface H5PPlayResponse {
  missionId: string;
  title: string;
  mainLibrary: string;
  /** A tartalom a helyes válaszok NÉLKÜL (a szerver kivágja). */
  content: H5PJson;
  meta: H5PJson;
  lastAttempt: H5PAttemptResponse | null;
  /** Lépésenkénti típusoknál (villámkvíz) a szerver oldali munkamenet állása. */
  session?: H5PJson | null;
}

export interface H5PContentResponse {
  missionId: string;
  mainLibrary: string;
  majorVersion: number;
  minorVersion: number;
  title: string;
  /** Teljes tartalom (helyes válaszokkal) — csak szerkesztési joggal érhető el. */
  content: H5PJson;
  mediaFiles: string[];
  updatedAt: string | null;
}

export interface SaveH5PContentRequest {
  mainLibrary: string;
  title: string;
  content: H5PJson;
}

/** H5P.MultiChoice content.json (a minket érintő mezők). */
export interface MultiChoiceAnswer {
  text: string;
  correct?: boolean;
  tipsAndFeedback?: { tip?: string; chosenFeedback?: string; notChosenFeedback?: string };
}

export interface MultiChoiceContent extends H5PJson {
  question: string;
  answers: MultiChoiceAnswer[];
  media?: { type?: H5PMediaLibrary };
  behaviour?: {
    enableRetry?: boolean;
    enableSolutionsButton?: boolean;
    type?: "auto" | "multi" | "single";
    singlePoint?: boolean;
    randomAnswers?: boolean;
    passPercentage?: number;
  } & H5PJson;
}

export interface MultiChoiceFeedback {
  answers: { index: number; selected: boolean; correct?: boolean; feedback?: string }[];
  showSolutions: boolean;
}

/** H5P.TrueFalse content.json. */
export interface TrueFalseContent extends H5PJson {
  question: string;
  correct?: "true" | "false";
  l10n?: { trueText?: string; falseText?: string } & H5PJson;
  media?: { type?: H5PMediaLibrary };
  behaviour?: {
    enableRetry?: boolean;
    enableSolutionsButton?: boolean;
    feedbackOnCorrect?: string;
    feedbackOnWrong?: string;
  } & H5PJson;
}

export interface TrueFalseFeedback {
  correct: boolean;
  correctAnswer?: boolean;
  showSolutions: boolean;
  message?: string;
}

/** Beágyazott média-library (pl. `H5P.Image 1.1`). */
export interface H5PMediaLibrary {
  library?: string;
  params?: { file?: { path?: string }; alt?: string } & H5PJson;
}

/** A lejátszók közös felülete. */
export interface H5PPlayerProps<C extends H5PJson = H5PJson> {
  missionId: string;
  content: C;
  meta: H5PJson;
  /** Beküldi a választ; a szerver pontoz és visszajelzést ad. */
  onSubmit: (answers: H5PJson) => Promise<H5PAttemptResponse>;
  /** Sikeres teljesítés után a „Tovább” gomb. */
  onComplete?: () => void;
  /** A kadét korábban már sikeresen teljesítette — a „Tovább” ekkor új kitöltés nélkül is elérhető. */
  alreadyPassed?: boolean;
  /** Lépésenkénti típusok: a munkamenet állása, egy lépés beküldése, és újrakezdés (új munkamenet). */
  session?: H5PJson | null;
  onStep?: (step: H5PJson) => Promise<H5PJson>;
  onRestart?: () => void;
  /**
   * Kérdéssoron belül: csak az aktív (látható) kérdés teheti a gombjait a közös akció-sávba. Alapból true.
   */
  active?: boolean;
  /** Kérdéssoron belül: a kadét aktuális (még nem ellenőrzött) válasza, vagy null, ha még nem válaszolt. */
  onAnswerChange?: (answers: H5PJson | null) => void;
}

/** H5P.SingleChoiceSet (villámkvíz): minden kérdés ELSŐ válasza a helyes (a lejátszó a szervertől kevert sorrendet kap). */
export interface SingleChoiceSetContent extends H5PJson {
  choices: { question: string; answers: string[] }[];
  behaviour?: {
    autoContinue?: boolean;
    timeoutCorrect?: number;
    timeoutWrong?: number;
    enableRetry?: boolean;
    passPercentage?: number;
  } & H5PJson;
}

export interface SingleChoiceStepFeedback {
  question: number;
  answer: number;
  correct: boolean;
  correctAnswer: number;
  done: boolean;
  total: number;
}

/** Hézagkitöltés/szóbehúzás szöveg-darabja a lejátszónak: szöveg, vagy üres hely (a megoldás NINCS benne). */
export type BlanksSegment =
  | { type: "text"; html: string }
  | { type: "blank"; index: number; tip?: string };

/** H5P.Blanks — szerkesztéskor a `questions` (csillagos jelöléssel), lejátszáskor a `segments` van kitöltve. */
export interface BlanksContent extends H5PJson {
  text?: string;
  questions?: string[];
  segments?: BlanksSegment[][];
  behaviour?: {
    enableRetry?: boolean;
    enableSolutionsButton?: boolean;
    caseSensitive?: boolean;
    acceptSpellingErrors?: boolean;
    showSolutionsRequiresInput?: boolean;
    separateLines?: boolean;
    autoCheck?: boolean;
  } & H5PJson;
}

export type DragTextSegment =
  | { type: "text"; text: string }
  | { type: "blank"; index: number; tip?: string };

/** H5P.DragText — szerkesztéskor `textField`/`distractors`, lejátszáskor `segments` + kevert `words`. */
export interface DragTextContent extends H5PJson {
  taskDescription?: string;
  textField?: string;
  distractors?: string;
  segments?: DragTextSegment[];
  words?: string[];
  behaviour?: {
    enableRetry?: boolean;
    enableSolutionsButton?: boolean;
    instantFeedback?: boolean;
  } & H5PJson;
}

/** Hézagonkénti visszajelzés (Blanks és DragText). */
export interface BlankFeedback {
  blanks: { index: number; correct: boolean; solution?: string; feedback?: string }[];
  showSolutions: boolean;
}

/** Kérdéssor egy gyermeke. Lejátszáskor a `params` a gyermek pontozója által megtisztított tartalom + `meta`. */
export interface QuestionSetChild {
  library: string;
  subContentId?: string;
  params: H5PJson;
  meta?: H5PJson;
  metadata?: H5PJson;
}

export interface OverallFeedbackRange {
  from?: number;
  to?: number;
  feedback?: string;
}

/** H5P.QuestionSet content.json (a minket érintő mezők). */
export interface QuestionSetContent extends H5PJson {
  introPage?: { showIntroPage?: boolean; title?: string; introduction?: string; startButtonText?: string } & H5PJson;
  questions: QuestionSetChild[];
  progressType?: "dots" | "textual";
  passPercentage?: number;
  disableBackwardsNavigation?: boolean;
  randomQuestions?: boolean;
  poolSize?: number;
  endGame?: {
    showResultPage?: boolean;
    showSolutionButton?: boolean;
    showRetryButton?: boolean;
    overallFeedback?: OverallFeedbackRange[];
  } & H5PJson;
  override?: { checkButton?: boolean; showSolutionButton?: "on" | "off"; retryButton?: "on" | "off" } & H5PJson;
}

/** Egy kérdéssor-gyermek szerveren zárolt ellenőrzése. */
export interface QuestionSetChildResult {
  question?: number;
  score: number;
  maxScore: number;
  passed: boolean;
  locked: boolean;
  feedback?: H5PJson;
}

export interface QuestionSetFeedback {
  questions: { question: number; library: string; score: number; maxScore: number; answered: boolean }[];
}

/** Telepített hivatalos H5P-library (admin, h5p:manage_libraries). */
export interface H5PLibrary {
  id: string;
  machineName: string;
  majorVersion: number;
  minorVersion: number;
  patchVersion: number;
  title: string;
  /** Futtatható fő tartalomtípus (nem csak függőség). */
  runnable: boolean;
  enabled: boolean;
  updatedAt: string | null;
  /** Csak telepítés válaszában: INSTALLED | UPDATED | UNCHANGED. */
  action?: string | null;
}

/** A hivatalos lejátszóval futó tartalom `meta`-ja (H5PPlayService.fallbackPlay). */
export interface H5PFallbackMeta extends H5PJson {
  fallback: true;
  h5pJson: H5PJson;
  contentPath: string;
  librariesPath: string;
  /** Pont nélküli (bemutató) típus: a „Megnéztem” teljesít. */
  nonScored?: boolean;
}

/** Puszta H5P-képfájl (nem `H5P.Image` library), pl. a történet kezdő- és befejező képernyőjén. */
export interface H5PImageFile {
  path: string;
  mime?: string;
  width?: number;
  height?: number;
}

export interface BranchingScreen {
  title?: string;
  subtitle?: string;
  image?: H5PImageFile;
}

export interface BranchingScene {
  node: number;
  type: "text" | "image" | "question";
  canGoBack: boolean;
  title?: string;
  text?: string;
  image?: H5PImageFile;
  imageAlt?: string;
  question?: string;
  alternatives?: string[];
}

/** Hol tart a történet: vagy jelenet, vagy befejezés. A `feedback` a választásra adott köztes visszajelzés. */
export interface BranchingView {
  stepCount: number;
  scene?: BranchingScene;
  ending?: BranchingScreen & { score: number; maxScore: number; canReturnToDecision: boolean };
  feedback?: BranchingScreen;
}

/** H5P.BranchingScenario lejátszáskor: a szerver csak a kezdőképernyőt és az aktuális jelenetet adja ki. */
export interface BranchingContent extends H5PJson, BranchingView {
  title?: string;
  startScreen?: BranchingScreen & { imageAlt?: string };
}
