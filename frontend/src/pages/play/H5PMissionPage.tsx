import React from "react";
import { useLocation, useNavigate, useParams, useSearchParams } from "react-router-dom";
import H5PMissionView from "../../components/h5p/H5PMissionView";
import { MissionPlayerShell } from "../../components/shared/MissionPlayerShell";

/** Önálló H5P-misszió (`/play/h5p/:missionId`) — ugyanaz a minta, mint a ContentMissionPage. */
const H5PMissionPage: React.FC = () => {
  const { missionId } = useParams<{ missionId: string }>();
  const location = useLocation();
  const navigate = useNavigate();
  const [searchParams] = useSearchParams();
  const starSystemId =
    (location.state as { starSystemId?: string } | null)?.starSystemId ?? searchParams.get("ss") ?? undefined;

  const handleBack = () => {
    if (starSystemId) navigate(`/star-systems/${starSystemId}`);
    else navigate(-1);
  };

  return (
    <MissionPlayerShell onBack={handleBack}>
      <H5PMissionView missionId={missionId!} onComplete={handleBack} />
    </MissionPlayerShell>
  );
};

export default H5PMissionPage;
