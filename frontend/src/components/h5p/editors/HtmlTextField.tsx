import React, { useEffect, useState } from "react";
import { TextField, type TextFieldProps } from "@mui/material";
import { htmlToPlainText, plainTextToHtml } from "../shared/html";

type Props = Omit<TextFieldProps, "value" | "onChange"> & {
  /** H5P html mező értéke. */
  html: string;
  onHtmlChange: (html: string) => void;
};

/**
 * Sima szöveges szerkesztő egy H5P `html` mezőhöz. A begépelt szöveget saját állapotban tartja (így a
 * sorvégi szóköz/új sor nem vész el gépelés közben), és minden változáskor HTML-t ad tovább. Ha kívülről
 * más tartalom érkezik (pl. import után), újraszinkronizál.
 */
const HtmlTextField: React.FC<Props> = ({ html, onHtmlChange, ...rest }) => {
  const [draft, setDraft] = useState(() => htmlToPlainText(html));

  useEffect(() => {
    if (plainTextToHtml(draft) !== html) {
      setDraft(htmlToPlainText(html));
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [html]);

  return (
    <TextField
      {...rest}
      value={draft}
      onChange={(e) => {
        setDraft(e.target.value);
        onHtmlChange(plainTextToHtml(e.target.value));
      }}
    />
  );
};

export default HtmlTextField;
