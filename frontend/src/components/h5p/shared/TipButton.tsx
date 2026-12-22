import React, { useState } from "react";
import { Box, ClickAwayListener, Tooltip } from "@mui/material";
import { useTranslation } from "react-i18next";
import { retroQuiz } from "../../../theme/retroQuiz";

/** Kis „?” gomb, ami kattintásra (érintőképernyőn is) megmutatja a hézag tippjét. */
const TipButton: React.FC<{ tip: string }> = ({ tip }) => {
  const { t } = useTranslation();
  const [open, setOpen] = useState(false);
  return (
    <ClickAwayListener onClickAway={() => setOpen(false)}>
      <Tooltip title={tip} open={open} disableFocusListener disableHoverListener disableTouchListener placement="top" arrow>
        <Box
          component="button"
          type="button"
          aria-label={t("h5p.player.tip")}
          aria-expanded={open}
          onClick={() => setOpen((o) => !o)}
          sx={{
            fontFamily: retroQuiz.font, fontSize: "0.8rem", width: 24, height: 24, p: 0, cursor: "pointer",
            bgcolor: retroQuiz.tagBg, color: retroQuiz.amber, border: `1px solid ${retroQuiz.tagBorder}`, borderRadius: 0,
          }}
        >
          ?
        </Box>
      </Tooltip>
    </ClickAwayListener>
  );
};

export default TipButton;
