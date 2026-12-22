-- =============================================================================
-- V14: H5P lépésenkénti kitöltési munkamenet (plans/h5p_fejlesztesi_terv.md, PR 3)
--
-- Azokhoz a típusokhoz, ahol a lejátszó kérdésenként azonnal visszajelzést ad
-- (H5P.SingleChoiceSet): a szerver itt tárolja a válaszok kevert sorrendjét és a
-- kérdésenkénti ELSŐ (zárolt) választ — a végső pontszám ebből számolódik, nem a
-- kliens által beküldött adatból. Kadétonként és missziónként legfeljebb egy.
-- =============================================================================

CREATE TABLE h5p_sessions (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cadet_id    UUID NOT NULL REFERENCES cadets(id) ON DELETE CASCADE,
    mission_id  UUID NOT NULL REFERENCES missions(id) ON DELETE CASCADE,
    state       JSONB NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (cadet_id, mission_id)
);
