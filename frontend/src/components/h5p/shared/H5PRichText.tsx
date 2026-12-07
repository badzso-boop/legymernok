import React, { useMemo } from "react";
import { renderSafeHtml } from "./html";

/** Biztonságos H5P-HTML megjelenítő — ld. `./html.tsx` (`renderSafeHtml`). */
const H5PRichText: React.FC<{ html: string | undefined | null }> = ({ html }) => {
  const rendered = useMemo(() => (html ? renderSafeHtml(html) : null), [html]);
  return <>{rendered}</>;
};

export default H5PRichText;
