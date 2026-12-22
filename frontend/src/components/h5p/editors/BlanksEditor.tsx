import React, { useMemo, useState } from "react";
import { Box, Checkbox, FormControlLabel, IconButton, Tooltip, Typography } from "@mui/material";
import { ArrowDown, ArrowUp, Plus, Trash2, Undo2 } from "lucide-react";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";
import HtmlTextField from "./HtmlTextField";
import { retroFieldSx } from "./retroFieldSx";
import { DraftTextField, StarTextField } from "./StarTextField";
import { blankInners, replaceBlank, unwrapBlank } from "./starTextModel";
import { BLANKS_BEHAVIOUR_DEFAULTS, blanksPreview, previewScoreBlanks } from "./blanksModel";
import { formatBlanks, jsTrim, parseBlanks } from "../shared/starMarkup";
import { escapeHtml, htmlToPlainText, plainTextToHtml } from "../shared/html";
import BlanksPlayer from "../players/BlanksPlayer";
import type { BlanksContent } from "../../../types/h5p";

interface Props {
  value: BlanksContent;
  onChange: (next: BlanksContent) => void;
}

const captionSx = { color: "#888", fontFamily: retroQuiz.font, display: "block", mb: 1 } as const;
const iconSx = { color: retroQuiz.muted } as const;

const htmlsOf = (questions: string[] | undefined) => (questions?.length ? questions : [""]);
const toPlains = (questions: string[] | undefined) => htmlsOf(questions).map((q) => htmlToPlainText(q ?? ""));

/**
 * Hézagkitöltés szerkesztő (plans/h5p-design/20-fill-in-the-blanks.md): szövegek listája, kijelölés → „Hézag
 * lesz”, hézagonként elfogadott változatok és tipp külön mezőkben (a `*a/b:tipp*` jelölést a szerkesztő írja),
 * beállítások és élő előnézet. A szövegeket sima szövegként szerkeszti (mint a többi H5P-szerkesztő).
 */
const BlanksEditor: React.FC<Props> = ({ value, onChange }) => {
  const { t } = useTranslation();
  const [plains, setPlains] = useState<string[]>(() => toPlains(value.questions));
  /** Amit legutóbb mi adtunk tovább — ha ettől eltér, a tartalom kívülről jött (import, mentés). */
  const [emitted, setEmitted] = useState<string[] | undefined>(value.questions);
  const behaviour = value.behaviour ?? {};

  // Renderelés közbeni igazítás (nem effect): kívülről jött tartalomnál újraszinkronizál.
  if (value.questions !== emitted) {
    setEmitted(value.questions);
    setPlains(toPlains(value.questions));
  }

  // A szövegek és a HTML-jük együtt mozognak: a nem módosított kérdés HTML-je (pl. importált lista, félkövér)
  // érintetlen marad, csak a ténylegesen szerkesztett kérdés alakul át sima szövegből.
  const commit = (nextPlains: string[], nextHtmls: string[]) => {
    setPlains(nextPlains);
    setEmitted(nextHtmls);
    onChange({ ...value, questions: nextHtmls });
  };
  const htmls = htmlsOf(value.questions);
  const setQuestion = (i: number, text: string) =>
    commit(plains.map((q, j) => (j === i ? text : q)), htmls.map((h, j) => (j === i ? plainTextToHtml(text) : h)));
  const move = (i: number, d: -1 | 1) => {
    const swap = <T,>(arr: T[]) => {
      const next = [...arr];
      [next[i], next[i + d]] = [next[i + d], next[i]];
      return next;
    };
    commit(swap(plains), swap(htmls));
  };
  const setBehaviour = (patch: Partial<NonNullable<BlanksContent["behaviour"]>>) =>
    onChange({ ...value, behaviour: { ...behaviour, ...patch } });

  /** Minden hézag: melyik szövegben, hányadik. */
  const blanks = useMemo(
    // a parseBlanks HTML-t vár (tagek kiszedése, entitás-dekódolás) — a sima szöveget előbb escape-eljük
    () => plains.flatMap((q, qi) => blankInners(q).map((inner, n) => ({ qi, n, ...parseBlanks(escapeHtml(inner)) }))),
    [plains],
  );

  const updateBlank = (qi: number, n: number, solutions: string[], tip: string) =>
    setQuestion(qi, replaceBlank(plains[qi], n, formatBlanks(solutions, tip).slice(1, -1)));

  const preview = useMemo(() => blanksPreview(value), [value]);

  return (
    <Box sx={{ color: retroQuiz.text, fontFamily: retroQuiz.font }}>
      <HtmlTextField
        fullWidth
        multiline
        minRows={2}
        label={t("h5p.editor.taskDescription")}
        html={value.text ?? ""}
        onHtmlChange={(text) => onChange({ ...value, text })}
        sx={{ ...retroFieldSx, mb: 3 }}
        inputProps={{ "data-cy": "h5p-blanks-text" }}
      />

      {plains.map((q, i) => (
        <Box key={i} sx={{ display: "flex", gap: 1, alignItems: "flex-start" }}>
          <Box sx={{ flex: 1 }}>
            <StarTextField
              label={t("h5p.editor.blanksText", { n: i + 1 })}
              value={q}
              onChange={(text) => setQuestion(i, text)}
              helper={t("h5p.editor.blanksHelp")}
              dataCy={`h5p-blanks-question-${i}`}
            />
          </Box>
          <Box sx={{ display: "flex", flexDirection: "column" }}>
            <Tooltip title={t("h5p.editor.moveUp")}>
              <span><IconButton size="small" disabled={i === 0} onClick={() => move(i, -1)} sx={iconSx}><ArrowUp size={16} /></IconButton></span>
            </Tooltip>
            <Tooltip title={t("h5p.editor.moveDown")}>
              <span><IconButton size="small" disabled={i === plains.length - 1} onClick={() => move(i, 1)} sx={iconSx}><ArrowDown size={16} /></IconButton></span>
            </Tooltip>
            <Tooltip title={t("h5p.editor.removeQuestion")}>
              <span>
                <IconButton size="small" disabled={plains.length === 1} onClick={() => commit(plains.filter((_, j) => j !== i), htmls.filter((_, j) => j !== i))} sx={iconSx}>
                  <Trash2 size={16} />
                </IconButton>
              </span>
            </Tooltip>
          </Box>
        </Box>
      ))}
      <Box
        component="button"
        type="button"
        onClick={() => commit([...plains, ""], [...htmls, ""])}
        sx={{ display: "flex", alignItems: "center", gap: 1, mb: 3, bgcolor: "transparent", border: `1px dashed ${retroQuiz.control}`,
              color: retroQuiz.muted, fontFamily: retroQuiz.font, px: 2, py: 1, cursor: "pointer" }}
      >
        <Plus size={14} /> {t("h5p.editor.addQuestion")}
      </Box>

      <Typography variant="caption" sx={captionSx}>{t("h5p.editor.blanksList")}</Typography>
      {blanks.length === 0 && (
        <Typography sx={{ color: retroQuiz.dim, fontSize: "0.85rem", mb: 2 }}>{t("h5p.editor.errors.noBlanks")}</Typography>
      )}
      {blanks.map((b, k) => (
        <Box key={`${b.qi}-${b.n}`} data-testid="h5p-blank-row" sx={{ border: `1px solid ${retroQuiz.border}`, p: 1.5, mb: 1.5 }}>
          <Box sx={{ display: "flex", alignItems: "center", justifyContent: "space-between", mb: 1 }}>
            <Typography sx={{ color: retroQuiz.amber, fontFamily: retroQuiz.font, fontSize: "0.85rem" }}>
              #{k + 1} — {t("h5p.editor.acceptedAnswers")}
            </Typography>
            <Tooltip title={t("h5p.editor.removeBlank")}>
              <IconButton size="small" sx={iconSx} aria-label={t("h5p.editor.removeBlank")}
                onClick={() => setQuestion(b.qi, unwrapBlank(plains[b.qi], b.n, b.solutions[0] ?? ""))}>
                <Undo2 size={16} />
              </IconButton>
            </Tooltip>
          </Box>
          <Box sx={{ display: "flex", flexWrap: "wrap", gap: 1, alignItems: "center" }}>
            {b.solutions.map((s, si) => (
              <Box key={si} sx={{ display: "flex", alignItems: "center" }}>
                <DraftTextField
                  value={s}
                  normalize={jsTrim}
                  forbidden="*/:"
                  placeholder={t("h5p.editor.alternativePlaceholder", { n: si + 1 })}
                  inputProps={{ "aria-label": t("h5p.editor.alternativePlaceholder", { n: si + 1 }), maxLength: 100 }}
                  onValueChange={(raw) => updateBlank(b.qi, b.n, b.solutions.map((x, xi) => (xi === si ? raw : x)), b.tip ?? "")}
                />
                {b.solutions.length > 1 && (
                  <IconButton size="small" sx={iconSx} aria-label={t("h5p.editor.removeAlternative")}
                    onClick={() => updateBlank(b.qi, b.n, b.solutions.filter((_, xi) => xi !== si), b.tip ?? "")}>
                    <Trash2 size={14} />
                  </IconButton>
                )}
              </Box>
            ))}
            <Tooltip title={t("h5p.editor.addAlternative")}>
              <IconButton size="small" sx={iconSx} aria-label={t("h5p.editor.addAlternative")}
                onClick={() => updateBlank(b.qi, b.n, [...b.solutions, ""], b.tip ?? "")}>
                <Plus size={16} />
              </IconButton>
            </Tooltip>
          </Box>
          <DraftTextField
            fullWidth
            value={b.tip ?? ""}
            normalize={jsTrim}
            forbidden="*"
            label={t("h5p.editor.tip")}
            inputProps={{ maxLength: 200 }}
            onValueChange={(raw) => updateBlank(b.qi, b.n, b.solutions, raw)}
            sx={{ mt: 1.5 }}
          />
        </Box>
      ))}

      <Typography variant="caption" sx={{ ...captionSx, mt: 3 }}>{t("h5p.editor.moreSettings")}</Typography>
      <Box sx={{ display: "flex", flexDirection: "column" }}>
        {(
          [
            ["caseSensitive", "h5p.editor.caseSensitive"],
            ["acceptSpellingErrors", "h5p.editor.acceptSpellingErrors"],
            ["enableRetry", "h5p.editor.enableRetry"],
            ["enableSolutionsButton", "h5p.editor.enableSolutions"],
            ["showSolutionsRequiresInput", "h5p.editor.showSolutionsRequiresInput"],
          ] as const
        ).map(([key, label]) => (
          <FormControlLabel
            key={key}
            control={
              <Checkbox checked={behaviour[key] ?? BLANKS_BEHAVIOUR_DEFAULTS[key]} onChange={(e) => setBehaviour({ [key]: e.target.checked })}
                sx={{ color: retroQuiz.control, "&.Mui-checked": { color: retroQuiz.amber } }} />
            }
            label={<Typography sx={{ fontFamily: retroQuiz.font, fontSize: "0.85rem", color: retroQuiz.muted }}>{t(label)}</Typography>}
          />
        ))}
      </Box>

      {preview.meta.blankCount > 0 && (
        <>
          <Typography variant="caption" sx={{ ...captionSx, mt: 3 }}>{t("h5p.editor.preview")}</Typography>
          <Typography sx={{ color: retroQuiz.dim, fontFamily: retroQuiz.font, fontSize: "0.75rem", mb: 1 }}>{t("h5p.editor.previewNote")}</Typography>
          <Box sx={{ bgcolor: retroQuiz.bg, p: { xs: 1, sm: 2 } }}>
            <BlanksPlayer
              key={JSON.stringify(preview.content.segments)}
              missionId="preview"
              content={preview.content}
              meta={preview.meta}
              onSubmit={async (answers) => previewScoreBlanks(value, (answers.answers as string[]) ?? [])}
            />
          </Box>
        </>
      )}
    </Box>
  );
};

export default BlanksEditor;
