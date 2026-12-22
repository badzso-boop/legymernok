import React, { useEffect, useRef, useState } from "react";
import { Alert, Box, Button, CircularProgress, TextField, Typography } from "@mui/material";
import { Download, Save, Upload } from "lucide-react";
import { useTranslation } from "react-i18next";
import { h5pApi } from "../../../api/client";
import { useAuth } from "../../../context/AuthContext";
import { retroQuiz } from "../../../theme/retroQuiz";
import type { BlanksContent, DragTextContent, H5PJson, MultiChoiceContent, QuestionSetContent, SingleChoiceSetContent, TrueFalseContent } from "../../../types/h5p";
import { h5pTypeLabelKeys } from "../players";
import MultiChoiceEditor from "./MultiChoiceEditor";
import TrueFalseEditor from "./TrueFalseEditor";
import { newMultiChoiceContent, validateMultiChoice } from "./multiChoiceModel";
import { newTrueFalseContent, validateTrueFalse } from "./trueFalseModel";
import SingleChoiceSetEditor from "./SingleChoiceSetEditor";
import { newSingleChoiceSetContent, validateSingleChoiceSet } from "./singleChoiceSetModel";
import BlanksEditor from "./BlanksEditor";
import { newBlanksContent, validateBlanks } from "./blanksModel";
import DragTextEditor from "./DragTextEditor";
import { newDragTextContent, validateDragText } from "./dragTextModel";
import QuestionSetEditor from "./QuestionSetEditor";
import { newQuestionSetContent, validateQuestionSet } from "./questionSetModel";
import { retroFieldSx } from "./retroFieldSx";

/** A szerkesztőben létrehozható natív típusok (a többi csak importálható, ha a backend elfogadja). */
const EDITABLE_TYPES = {
  "H5P.MultiChoice": { create: newMultiChoiceContent, validate: (c: H5PJson) => validateMultiChoice(c as MultiChoiceContent) },
  "H5P.TrueFalse": { create: newTrueFalseContent, validate: (c: H5PJson) => validateTrueFalse(c as TrueFalseContent) },
  "H5P.SingleChoiceSet": {
    create: newSingleChoiceSetContent,
    validate: (c: H5PJson) => validateSingleChoiceSet(c as SingleChoiceSetContent),
  },
  "H5P.Blanks": { create: newBlanksContent, validate: (c: H5PJson) => validateBlanks(c as BlanksContent) },
  "H5P.DragText": { create: newDragTextContent, validate: (c: H5PJson) => validateDragText(c as DragTextContent) },
  "H5P.QuestionSet": { create: newQuestionSetContent, validate: (c: H5PJson) => validateQuestionSet(c as QuestionSetContent) },
} as const;
type EditableType = keyof typeof EDITABLE_TYPES;

const isEditable = (lib: string): lib is EditableType => lib in EDITABLE_TYPES;

/** A backend üzleti hibaüzenete (400/403), ha van. */
const apiErrorMessage = (err: unknown): string | undefined =>
  (err as { response?: { data?: { message?: string } } })?.response?.data?.message;

interface Draft {
  mainLibrary: string;
  title: string;
  content: H5PJson;
}

const buttonSx = {
  fontFamily: retroQuiz.font,
  borderColor: retroQuiz.amber,
  color: retroQuiz.amber,
  "&:hover": { borderColor: retroQuiz.amber, bgcolor: retroQuiz.hover },
} as const;

/**
 * H5P-misszió tartalom-szerkesztője a MissionEditorPage-en (QUIZ-szerkesztő stílus). Új tartalomnál
 * típusválasztó vagy `.h5p` import; meglévőnél a típus okos szerkesztője + mentés/export/import.
 */
const H5PEditorPanel: React.FC<{ missionId: string }> = ({ missionId }) => {
  const { t } = useTranslation();
  const { hasRole } = useAuth();
  const fileInput = useRef<HTMLInputElement>(null);
  const [draft, setDraft] = useState<Draft | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [savedAt, setSavedAt] = useState<number | null>(null);
  /** Van-e már a szerveren tartalom (csak akkor exportálható). */
  const [persisted, setPersisted] = useState(false);

  useEffect(() => {
    let active = true;
    h5pApi
      .getContent(missionId)
      .then((res) => {
        if (!active) return;
        setDraft({ mainLibrary: res.mainLibrary, title: res.title, content: res.content });
        setPersisted(true);
      })
      .catch((err: { response?: { status?: number } }) => {
        if (active && err?.response?.status !== 404) setError(t("h5p.editor.errors.load"));
      })
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
    };
  }, [missionId, t]);

  const save = async () => {
    if (!draft) return;
    const validationError = isEditable(draft.mainLibrary) ? EDITABLE_TYPES[draft.mainLibrary].validate(draft.content) : null;
    if (!draft.title.trim()) return setError(t("h5p.editor.errors.titleRequired"));
    if (validationError) return setError(t(validationError));
    setBusy(true);
    setError(null);
    try {
      const res = await h5pApi.saveContent(missionId, draft);
      setDraft({ mainLibrary: res.mainLibrary, title: res.title, content: res.content });
      setSavedAt(Date.now());
      setPersisted(true);
    } catch (err) {
      setError(apiErrorMessage(err) || t("h5p.editor.errors.save"));
    } finally {
      setBusy(false);
    }
  };

  const importFile = async (file: File | undefined) => {
    if (!file) return;
    if (draft && !window.confirm(t("h5p.editor.confirmReplace"))) return;
    setBusy(true);
    setError(null);
    try {
      const res = await h5pApi.importPackage(missionId, file);
      setDraft({ mainLibrary: res.mainLibrary, title: res.title, content: res.content });
      setSavedAt(Date.now());
      setPersisted(true);
    } catch (err) {
      setError(apiErrorMessage(err) || t("h5p.editor.errors.import"));
    } finally {
      setBusy(false);
      if (fileInput.current) fileInput.current.value = "";
    }
  };

  const exportFile = async () => {
    setBusy(true);
    try {
      const blob = await h5pApi.exportPackage(missionId);
      const url = URL.createObjectURL(blob);
      const a = document.createElement("a");
      a.href = url;
      a.download = `mission-${missionId}.h5p`;
      a.click();
      // Azonnali visszavonás egyes böngészőkben (Firefox) megszakítja a letöltést.
      setTimeout(() => URL.revokeObjectURL(url), 10_000);
    } catch {
      setError(t("h5p.editor.errors.export"));
    } finally {
      setBusy(false);
    }
  };

  if (loading) {
    return (
      <Box sx={{ display: "flex", justifyContent: "center", py: 4 }}>
        <CircularProgress />
      </Box>
    );
  }

  const importButton = hasRole("h5p:import") && (
    <>
      <input ref={fileInput} type="file" accept=".h5p" hidden onChange={(e) => importFile(e.target.files?.[0])} data-cy="h5p-import-input" />
      <Button variant="outlined" startIcon={<Upload size={16} />} onClick={() => fileInput.current?.click()} disabled={busy} sx={buttonSx}>
        {t("h5p.editor.import")}
      </Button>
    </>
  );

  return (
    <Box sx={{ bgcolor: retroQuiz.panel, border: `2px solid ${retroQuiz.border}`, p: { xs: 2, sm: 3 }, color: retroQuiz.text }}>
      <Typography sx={{ fontFamily: retroQuiz.font, color: retroQuiz.amber, mb: 2 }}>
        [H5P] {draft ? t(h5pTypeLabelKeys[draft.mainLibrary] ?? draft.mainLibrary) : t("h5p.editor.chooseType")}
      </Typography>

      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}
      {savedAt && !error && <Alert severity="success" sx={{ mb: 2 }}>{t("h5p.editor.saved")}</Alert>}

      {!draft && (
        <Box sx={{ display: "flex", flexWrap: "wrap", gap: 2 }}>
          {(Object.keys(EDITABLE_TYPES) as EditableType[]).map((lib) => (
            <Button
              key={lib}
              variant="outlined"
              onClick={() => setDraft({ mainLibrary: lib, title: "", content: EDITABLE_TYPES[lib].create() })}
              sx={buttonSx}
              data-cy={`h5p-new-${lib}`}
            >
              + {t(h5pTypeLabelKeys[lib])}
            </Button>
          ))}
          {importButton}
        </Box>
      )}

      {draft && (
        <>
          <TextField
            fullWidth
            size="small"
            label={t("h5p.editor.title")}
            value={draft.title}
            onChange={(e) => setDraft({ ...draft, title: e.target.value })}
            sx={{ ...retroFieldSx, mb: 3 }}
            inputProps={{ maxLength: 255, "data-cy": "h5p-title" }}
          />
          {draft.mainLibrary === "H5P.MultiChoice" && (
            <MultiChoiceEditor value={draft.content as MultiChoiceContent} onChange={(content) => setDraft({ ...draft, content })} />
          )}
          {draft.mainLibrary === "H5P.TrueFalse" && (
            <TrueFalseEditor value={draft.content as TrueFalseContent} onChange={(content) => setDraft({ ...draft, content })} />
          )}
          {draft.mainLibrary === "H5P.SingleChoiceSet" && (
            <SingleChoiceSetEditor value={draft.content as SingleChoiceSetContent} onChange={(content) => setDraft({ ...draft, content })} />
          )}
          {draft.mainLibrary === "H5P.Blanks" && (
            <BlanksEditor value={draft.content as BlanksContent} onChange={(content) => setDraft({ ...draft, content })} />
          )}
          {draft.mainLibrary === "H5P.DragText" && (
            <DragTextEditor value={draft.content as DragTextContent} onChange={(content) => setDraft({ ...draft, content })} />
          )}
          {draft.mainLibrary === "H5P.QuestionSet" && (
            <QuestionSetEditor value={draft.content as QuestionSetContent} onChange={(content) => setDraft({ ...draft, content })} />
          )}
          {!isEditable(draft.mainLibrary) && (
            <Alert severity="info">{t("h5p.editor.notEditableYet", { type: draft.mainLibrary })}</Alert>
          )}

          <Box sx={{ display: "flex", flexWrap: "wrap", gap: 2, mt: 3 }}>
            {isEditable(draft.mainLibrary) && (
              <Button variant="contained" startIcon={<Save size={16} />} onClick={save} disabled={busy}
                sx={{ fontFamily: retroQuiz.font, bgcolor: retroQuiz.green, color: "#000", "&:hover": { bgcolor: retroQuiz.green } }}
                data-cy="h5p-save-btn">
                {t("save")}
              </Button>
            )}
            {hasRole("h5p:export") && persisted && (
              <Button variant="outlined" startIcon={<Download size={16} />} onClick={exportFile} disabled={busy} sx={buttonSx}>
                {t("h5p.editor.export")}
              </Button>
            )}
            {importButton}
          </Box>
        </>
      )}
    </Box>
  );
};

export default H5PEditorPanel;
