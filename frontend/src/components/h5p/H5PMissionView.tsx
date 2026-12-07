import React, { useCallback, useEffect, useState } from "react";
import { Alert, Box, CircularProgress, Typography } from "@mui/material";
import { useTranslation } from "react-i18next";
import { h5pApi } from "../../api/client";
import { MissionPlayerHeaderPortal } from "../shared/MissionPlayerShell";
import { retroQuiz } from "../../theme/retroQuiz";
import type { H5PJson, H5PPlayResponse } from "../../types/h5p";
import { nativePlayers } from "./players";

interface H5PMissionViewProps {
  missionId: string;
  /** Sikeres teljesítés utáni „Tovább” (csoportban a következő lépés, önállóan vissza a rendszerhez). */
  onComplete?: () => void;
}

/**
 * Egy H5P-misszió betöltése és a natív lejátszó kiválasztása a `mainLibrary` alapján.
 * Önálló oldalon (`H5PMissionPage`) és a Mission Group lejátszóban is ez fut.
 */
const H5PMissionView: React.FC<H5PMissionViewProps> = ({ missionId, onComplete }) => {
  const { t } = useTranslation();
  // A betöltött állapot missionId-hoz kötve: másik misszióra váltáskor a régi adat nem látszik.
  const [loaded, setLoaded] = useState<{ missionId: string; data?: H5PPlayResponse; error?: boolean } | null>(null);

  useEffect(() => {
    let active = true;
    h5pApi
      .getPlay(missionId)
      .then((data) => active && setLoaded({ missionId, data }))
      .catch(() => active && setLoaded({ missionId, error: true }));
    return () => {
      active = false;
    };
  }, [missionId]);

  const current = loaded?.missionId === missionId ? loaded : null;
  const data = current?.data ?? null;
  const error = current?.error ?? false;

  const submit = useCallback((answers: H5PJson) => h5pApi.submitAttempt(missionId, answers), [missionId]);

  if (error) {
    return <Alert severity="error">{t("h5p.player.loadError")}</Alert>;
  }
  if (!data) {
    return (
      <Box sx={{ display: "flex", justifyContent: "center", py: 6 }}>
        <CircularProgress />
      </Box>
    );
  }

  const Player = nativePlayers[data.mainLibrary];
  return (
    <Box sx={{ width: "100%", bgcolor: retroQuiz.bg, color: retroQuiz.text, p: { xs: 2, sm: 4 }, pt: { xs: 4, sm: 5 } }}>
      <MissionPlayerHeaderPortal title={data.title} />
      {data.lastAttempt?.passed && (
        <Typography variant="caption" sx={{ display: "block", mb: 3, fontFamily: retroQuiz.font, color: retroQuiz.green }}>
          [{t("h5p.player.alreadyCompleted")}]
        </Typography>
      )}
      {Player ? (
        <Player key={missionId} missionId={missionId} content={data.content} meta={data.meta} onSubmit={submit} onComplete={onComplete} alreadyPassed={!!data.lastAttempt?.passed} />
      ) : (
        <Alert severity="warning">{t("h5p.player.unsupportedType", { type: data.mainLibrary })}</Alert>
      )}
    </Box>
  );
};

export default H5PMissionView;
