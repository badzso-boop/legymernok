// A hivatalos H5P-lejátszó (h5p-standalone) futtatható fájljainak másolása a public/h5p-player/standalone/ alá,
// hogy a sandboxolt lejátszó-oldal (public/h5p-player/player.html) a saját originjéről töltse be őket.
// A predev/prebuild futtatja; a cél mappa gitignore-olt (generált).
import { cpSync, existsSync, mkdirSync, rmSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const root = join(dirname(fileURLToPath(import.meta.url)), "..");
const src = join(root, "node_modules", "h5p-standalone", "dist");
const dest = join(root, "public", "h5p-player", "standalone");

if (!existsSync(src)) {
  console.error("h5p-standalone nincs telepítve (npm ci)");
  process.exit(1);
}
rmSync(dest, { recursive: true, force: true });
mkdirSync(dest, { recursive: true });
for (const item of ["main.bundle.js", "frame.bundle.js", "styles", "fonts", "images"]) {
  if (existsSync(join(src, item))) cpSync(join(src, item), join(dest, item), { recursive: true });
}
console.log("h5p-standalone → public/h5p-player/standalone");
