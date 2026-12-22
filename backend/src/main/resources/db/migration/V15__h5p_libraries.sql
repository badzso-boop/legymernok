-- =============================================================================
-- V15: telepített hivatalos H5P-library-k (plans/h5p_fejlesztesi_terv.md, PR 6)
--
-- A natív lejátszóval nem rendelkező típusok a hivatalos H5P-lejátszóval futnak (sandboxolt iframe). Ehhez a
-- library-k kódja a h5p_data volume-on van: <h5p.storage.path>/libraries/<machine_name>-<major>.<minor>/.
-- Telepíteni (futtatható kódot behozni) csak h5p:manage_libraries joggal lehet. Új típusú tartalom csak
-- telepített ÉS engedélyezett fő library-val importálható / játszható le.
-- =============================================================================

CREATE TABLE h5p_libraries (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    machine_name    VARCHAR(127) NOT NULL,
    major_version   INTEGER NOT NULL,
    minor_version   INTEGER NOT NULL,
    patch_version   INTEGER NOT NULL,
    title           VARCHAR(255) NOT NULL,
    -- futtatható fő tartalomtípus (library.json "runnable": 1), nem csak függőség
    runnable        BOOLEAN NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT FALSE,
    installed_by    UUID REFERENCES cadets(id) ON DELETE SET NULL,
    installed_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (machine_name, major_version, minor_version)
);
