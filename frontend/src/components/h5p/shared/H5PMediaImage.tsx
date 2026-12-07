import React, { useEffect, useState } from "react";
import { Box } from "@mui/material";
import { h5pApi } from "../../../api/client";
import { retroQuiz } from "../../../theme/retroQuiz";
import type { H5PMediaLibrary } from "../../../types/h5p";

/**
 * A feladathoz csatolt kép (`media.type` = `H5P.Image`). A fájl a backendről, hitelesítve, blobként
 * jön. Külső URL-t (http/https) szándékosan NEM töltünk be (követés, vegyes tartalom); videó/hang a
 * későbbi alapelem-PR-ban.
 */
const H5PMediaImage: React.FC<{ missionId: string; media?: H5PMediaLibrary }> = ({ missionId, media }) => {
  const path = media?.library?.startsWith("H5P.Image ") ? media.params?.file?.path : undefined;
  const [url, setUrl] = useState<string | null>(null);

  useEffect(() => {
    if (!path || /^[a-z]+:/i.test(path)) return;
    let objectUrl: string | null = null;
    let active = true;
    h5pApi
      .getMedia(missionId, path)
      .then((blob) => {
        if (!active) return;
        objectUrl = URL.createObjectURL(blob);
        setUrl(objectUrl);
      })
      .catch(() => setUrl(null));
    return () => {
      active = false;
      if (objectUrl) URL.revokeObjectURL(objectUrl);
    };
  }, [missionId, path]);

  if (!url) return null;
  return (
    <Box sx={{ mb: 3, border: `1px solid ${retroQuiz.border}`, textAlign: "center" }}>
      <Box
        component="img"
        src={url}
        alt={media?.params?.alt ?? ""}
        sx={{ maxWidth: "100%", maxHeight: { xs: "40vh", sm: "50vh" }, display: "block", mx: "auto" }}
      />
    </Box>
  );
};

export default H5PMediaImage;
