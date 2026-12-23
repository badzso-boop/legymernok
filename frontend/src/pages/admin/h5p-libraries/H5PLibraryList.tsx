import React, { useCallback, useEffect, useRef, useState } from "react";
import {
  Alert,
  Box,
  Button,
  Chip,
  LinearProgress,
  Switch,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Typography,
} from "@mui/material";
import { Upload as UploadIcon } from "@mui/icons-material";
import { useTranslation } from "react-i18next";
import { h5pApi } from "../../../api/client";
import type { H5PLibrary } from "../../../types/h5p";

/** A backend üzleti hibaüzenete (400/403), ha van. */
const apiError = (err: unknown): { status?: number; message?: string } => {
  const response = (err as { response?: { status?: number; data?: { message?: string } } })?.response;
  return { status: response?.status, message: response?.data?.message };
};

/**
 * Hivatalos H5P-library-k (plans/h5p_fejlesztesi_terv.md PR 6): egy .h5p csomag library-inak telepítése és a
 * futtatható (fő) típusok engedélyezése. A telepítés futtatható kódot hoz be (a kadétok böngészőjében, sandboxolt
 * iframe-ben fut) — a jogot (h5p:manage_libraries) a backend ellenőrzi.
 */
const H5PLibraryList: React.FC = () => {
  const { t } = useTranslation();
  const fileInput = useRef<HTMLInputElement>(null);
  const [libraries, setLibraries] = useState<H5PLibrary[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [installed, setInstalled] = useState<H5PLibrary[] | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setLibraries(await h5pApi.listLibraries());
      setError(null);
    } catch (err) {
      // 404: a h5p_missions feature flag ki van kapcsolva
      setError(apiError(err).status === 404 ? t("h5pLibraries.flagOff") : t("h5pLibraries.errors.load"));
    } finally {
      setLoading(false);
    }
  }, [t]);

  useEffect(() => {
    void load();
  }, [load]);

  const install = async (file: File | undefined) => {
    if (!file) return;
    setBusy(true);
    setError(null);
    try {
      setInstalled(await h5pApi.installLibraries(file));
      await load();
    } catch (err) {
      setError(apiError(err).message || t("h5pLibraries.errors.install"));
    } finally {
      setBusy(false);
      if (fileInput.current) fileInput.current.value = "";
    }
  };

  const toggle = async (library: H5PLibrary) => {
    setBusy(true);
    try {
      const updated = await h5pApi.setLibraryEnabled(library.id, !library.enabled);
      setLibraries((prev) => prev.map((l) => (l.id === updated.id ? updated : l)));
    } catch (err) {
      setError(apiError(err).message || t("h5pLibraries.errors.update"));
    } finally {
      setBusy(false);
    }
  };

  return (
    <Box>
      <Box sx={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap", gap: 2, mb: 2 }}>
        <Typography variant="h5">{t("h5pLibraries.title")}</Typography>
        <input ref={fileInput} type="file" accept=".h5p" hidden onChange={(e) => install(e.target.files?.[0])} data-cy="h5p-library-input" />
        <Button variant="contained" startIcon={<UploadIcon />} onClick={() => fileInput.current?.click()} disabled={busy}>
          {t("h5pLibraries.install")}
        </Button>
      </Box>

      <Alert severity="warning" sx={{ mb: 2 }}>{t("h5pLibraries.securityNote")}</Alert>
      {error && <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError(null)}>{error}</Alert>}
      {installed && (
        <Alert severity="success" sx={{ mb: 2 }} onClose={() => setInstalled(null)}>
          {t("h5pLibraries.installed")}{" "}
          {installed.map((l) => `${l.machineName} ${l.majorVersion}.${l.minorVersion} (${t(`h5pLibraries.action.${l.action ?? "UNCHANGED"}`)})`).join(", ")}
        </Alert>
      )}
      {(loading || busy) && <LinearProgress sx={{ mb: 1 }} />}

      <TableContainer>
        <Table size="small" aria-label={t("h5pLibraries.title")}>
          <TableHead>
            <TableRow>
              <TableCell>{t("h5pLibraries.name")}</TableCell>
              <TableCell>{t("h5pLibraries.version")}</TableCell>
              <TableCell>{t("h5pLibraries.kind")}</TableCell>
              <TableCell align="right">{t("h5pLibraries.enabled")}</TableCell>
            </TableRow>
          </TableHead>
          <TableBody>
            {libraries.map((l) => (
              <TableRow key={l.id} data-testid="h5p-library-row">
                <TableCell>
                  <Typography variant="body2" sx={{ fontWeight: l.runnable ? 600 : 400 }}>{l.title}</Typography>
                  <Typography variant="caption" color="text.secondary">{l.machineName}</Typography>
                </TableCell>
                <TableCell>{l.majorVersion}.{l.minorVersion}.{l.patchVersion}</TableCell>
                <TableCell>
                  <Chip size="small" label={t(l.runnable ? "h5pLibraries.contentType" : "h5pLibraries.dependency")}
                    color={l.runnable ? "primary" : "default"} variant={l.runnable ? "filled" : "outlined"} />
                </TableCell>
                <TableCell align="right">
                  {l.runnable ? (
                    <Switch checked={l.enabled} onChange={() => toggle(l)} disabled={busy}
                      slotProps={{ input: { role: "switch", "aria-label": t("h5pLibraries.toggle", { name: l.title }) } }} />
                  ) : (
                    "—"
                  )}
                </TableCell>
              </TableRow>
            ))}
            {!loading && libraries.length === 0 && !error && (
              <TableRow>
                <TableCell colSpan={4}>
                  <Typography variant="body2" color="text.secondary">{t("h5pLibraries.empty")}</Typography>
                </TableCell>
              </TableRow>
            )}
          </TableBody>
        </Table>
      </TableContainer>
    </Box>
  );
};

export default H5PLibraryList;
