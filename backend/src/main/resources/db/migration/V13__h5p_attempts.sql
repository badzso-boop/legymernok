-- =============================================================================
-- V13: H5P-missziók kitöltései (plans/h5p_fejlesztesi_terv.md, PR 2)
--
-- A natív típusokat a szerver pontozza (H5PScorer) — a kliens a helyes válaszokat
-- nem kapja meg. ON DELETE CASCADE: kadét vagy misszió törlésekor a kitöltései is mennek.
-- =============================================================================

CREATE TABLE h5p_attempts (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cadet_id     UUID NOT NULL REFERENCES cadets(id) ON DELETE CASCADE,
    mission_id   UUID NOT NULL REFERENCES missions(id) ON DELETE CASCADE,
    score        INTEGER NOT NULL,
    max_score    INTEGER NOT NULL,
    percentage   INTEGER NOT NULL,
    passed       BOOLEAN NOT NULL,
    answers      JSONB NOT NULL,
    submitted_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX idx_h5p_attempts_mission_cadet ON h5p_attempts (mission_id, cadet_id);
