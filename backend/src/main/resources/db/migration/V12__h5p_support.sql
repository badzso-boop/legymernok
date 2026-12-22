-- =============================================================================
-- V12: H5P-missziók alapja (plans/h5p_fejlesztesi_terv.md, PR 1)
--
-- - új mission_type: H5P (a CHECK constraint-et a V5 mintájára bővítjük)
-- - h5p_contents: egy H5P-misszió tartalma — a hivatalos content.json és h5p.json
--   (H5P-kompatibilis formátum, D-25); a médiafájlok a h5p_data volume-on vannak,
--   a storage_key nevű mappában
-- - h5p_missions feature flag, alapértelmezetten KIKAPCSOLVA (H5PFeatureGateFilter)
-- =============================================================================

ALTER TABLE missions DROP CONSTRAINT missions_mission_type_check;

ALTER TABLE missions ADD CONSTRAINT missions_mission_type_check
    CHECK (mission_type IN ('CODING', 'CIRCUIT_SIMULATION', 'QUIZ', 'CONTENT', 'FILL_IN_BLANK', 'H5P'));

CREATE TABLE h5p_contents (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    mission_id     UUID NOT NULL UNIQUE REFERENCES missions(id),
    main_library   VARCHAR(255) NOT NULL,
    major_version  INTEGER NOT NULL,
    minor_version  INTEGER NOT NULL,
    title          VARCHAR(255) NOT NULL,
    content_json   JSONB NOT NULL,
    h5p_json       JSONB NOT NULL,
    -- a médiafájlok mappája (<h5p.storage.path>/content/<storage_key>/); minden import újat kap
    storage_key    UUID NOT NULL,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

INSERT INTO feature_flags (key, enabled, description)
VALUES ('h5p_missions', false, 'H5P-missziók (létrehozás, import/export, lejátszás) engedélyezése')
ON CONFLICT (key) DO NOTHING;
