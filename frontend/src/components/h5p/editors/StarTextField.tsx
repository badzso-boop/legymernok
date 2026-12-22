import React, { useEffect, useRef, useState } from "react";
import { Box, Button, TextField, type TextFieldProps } from "@mui/material";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";
import { retroFieldSx } from "./retroFieldSx";
import { wrapSelection } from "./starTextModel";

interface StarTextFieldProps {
  label: string;
  value: string;
  onChange: (value: string) => void;
  helper: string;
  dataCy?: string;
}

/**
 * Csillagos jelölésű szöveg mezője „Hézag lesz” gombbal: a kijelölt szót `*…*`-gal körbeteszi, így a tanárnak
 * nem kell a jelölést kézzel írnia.
 */
export const StarTextField: React.FC<StarTextFieldProps> = ({ label, value, onChange, helper, dataCy }) => {
  const { t } = useTranslation();
  const inputRef = useRef<HTMLTextAreaElement | null>(null);
  const [error, setError] = useState(false);

  const makeBlank = () => {
    const el = inputRef.current;
    const next = el ? wrapSelection(value, el.selectionStart ?? 0, el.selectionEnd ?? 0) : null;
    if (next === null) {
      setError(true);
      return;
    }
    setError(false);
    onChange(next);
  };

  return (
    <Box sx={{ mb: 2 }}>
      <TextField
        fullWidth
        multiline
        minRows={3}
        label={label}
        value={value}
        onChange={(e) => {
          setError(false);
          onChange(e.target.value);
        }}
        inputRef={inputRef}
        error={error}
        helperText={error ? t("h5p.editor.selectWordFirst") : helper}
        sx={{ ...retroFieldSx, "& .MuiFormHelperText-root": { fontFamily: retroQuiz.font, color: error ? retroQuiz.red : retroQuiz.dim } }}
        inputProps={{ "data-cy": dataCy }}
      />
      <Button
        size="small"
        variant="outlined"
        // mousedown-nál ne vegye el a fókuszt (és a kijelölést) a szövegmezőtől
        onMouseDown={(e) => e.preventDefault()}
        onClick={makeBlank}
        sx={{ mt: 1, fontFamily: retroQuiz.font, borderColor: retroQuiz.amber, color: retroQuiz.amber, borderRadius: 0 }}
        data-cy={dataCy ? `${dataCy}-make-blank` : undefined}
      >
        [*] {t("h5p.editor.makeBlank")}
      </Button>
    </Box>
  );
};

type DraftTextFieldProps = Omit<TextFieldProps, "value" | "onChange"> & {
  /** A jelölésből visszaolvasott (normalizált) érték. */
  value: string;
  onValueChange: (raw: string) => void;
  /** Amit a jelölés a beírt szövegből csinál (pl. trim) — ha a draft így egyezik, nem szinkronizál vissza. */
  normalize: (raw: string) => string;
  /** A jelölést elrontó karakterek, gépeléskor kiszűrve. */
  forbidden: string;
};

/**
 * Egy hézag-mező (változat, tipp, visszajelzés) saját draft-állapottal: a jelölés trimmel, így enélkül a
 * gépelés közbeni szóköz azonnal eltűnne.
 */
export const DraftTextField: React.FC<DraftTextFieldProps> = ({ value, onValueChange, normalize, forbidden, ...rest }) => {
  const [draft, setDraft] = useState(value);
  useEffect(() => {
    if (normalize(draft) !== value) setDraft(value);
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [value]);
  return (
    <TextField
      size="small"
      {...rest}
      value={draft}
      onChange={(e) => {
        const raw = e.target.value.split("").filter((c) => !forbidden.includes(c)).join("");
        setDraft(raw);
        onValueChange(raw);
      }}
      sx={{ ...retroFieldSx, ...(rest.sx as object) }}
    />
  );
};
