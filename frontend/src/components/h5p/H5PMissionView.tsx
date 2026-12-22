import React, { useCallback, useEffect, useState } from "react";
import { Alert, Box, CircularProgress, Typography } from "@mui/material";
import { useTranslation } from "react-i18next";
import { h5pApi } from "../../api/client";
import { MissionPlayerHeaderPortal } from "../shared/MissionPlayerShell";
import { retroQuiz } from "../../theme/retroQuiz";
import type { H5PJson, H5PPlayResponse } from "../../types/h5p";
import { nativePlayers } from "./players";
import FallbackH5PPlayer from "./players/FallbackH5PPlayer";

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
  // Újrakezdéskor (villámkvíz) új munkamenet kell: a tartalmat újra lekérjük.
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    h5pApi
      .getPlay(missionId)
      .then((data) => active && setLoaded({ missionId, data }))
      .catch(() => active && setLoaded({ missionId, error: true }));
    return () => {
      active = false;
    };
  }, [missionId, reloadKey]);

  const current = loaded?.missionId === missionId ? loaded : null;
  const data = current?.data ?? null;
  const error = current?.error ?? false;

  const submit = useCallback((answers: H5PJson) => h5pApi.submitAttempt(missionId, answers), [missionId]);
  const step = useCallback((s: H5PJson) => h5pApi.step(missionId, s), [missionId]);
  const restart = useCallback(() => {
    setLoaded(null);
    setReloadKey((k) => k + 1);
  }, []);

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

  // Natív lejátszó, ha van; különben a hivatalos H5P-lejátszó (telepített library-val, sandboxolt iframe-ben).
  const Player = nativePlayers[data.mainLibrary] ?? (data.meta?.fallback === true ? FallbackH5PPlayer : undefined);
  return (
    <Box sx={{ width: "100%", bgcolor: retroQuiz.bg, color: retroQuiz.text, p: { xs: 2, sm: 4 }, pt: { xs: 4, sm: 5 } }}>
      <MissionPlayerHeaderPortal title={data.title} />
      {data.lastAttempt?.passed && (
        <Typography variant="caption" sx={{ display: "block", mb: 3, fontFamily: retroQuiz.font, color: retroQuiz.green }}>
          [{t("h5p.player.alreadyCompleted")}]
        </Typography>
      )}
      {Player ? (
        <Player
          key={`${missionId}-${reloadKey}`}
          missionId={missionId}
          mainLibrary={data.mainLibrary}
          content={data.content}
          meta={data.meta}
          session={data.session}
          onSubmit={submit}
          onStep={step}
          onRestart={restart}
          onComplete={onComplete}
          alreadyPassed={!!data.lastAttempt?.passed}
        />
      ) : (
        <Alert severity="warning">{t("h5p.player.unsupportedType", { type: data.mainLibrary })}</Alert>
      )}
    </Box>
  );
};

export default H5PMissionView;
