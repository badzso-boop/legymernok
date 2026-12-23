import { readFileSync, existsSync, writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

/** A repó gyökér `.env`-jének beolvasása (gitignore-olt, helyi teszt-adatok) — külön függőség nélkül. */
const here = dirname(fileURLToPath(import.meta.url));
const envFile = join(here, "..", "..", ".env");

function readEnv(): Record<string, string> {
  if (!existsSync(envFile)) return {};
  const out: Record<string, string> = {};
  for (const line of readFileSync(envFile, "utf-8").split(/\r?\n/)) {
    const m = line.match(/^([A-Z0-9_]+)=(.*)$/);
    if (m) out[m[1]] = m[2].trim();
  }
  return out;
}

const env = { ...readEnv(), ...process.env } as Record<string, string | undefined>;

function required(key: string): string {
  const value = env[key];
  if (!value) throw new Error(`Hiányzik a ${key} (a gyökér .env-ben vagy környezeti változóként)`);
  return value;
}

export const credentials = {
  admin: { username: env.SEED_ADMIN_USERNAME ?? "local_admin", password: required("SEED_ADMIN_PASSWORD") },
  cadet: {
    username: env.PW_CADET_USERNAME ?? "pw_kadet",
    password: required("PW_CADET_PASSWORD"),
    email: env.PW_CADET_EMAIL ?? "pw_kadet@legymernok.local",
  },
};

/** A h5p.org-ról letöltött hivatalos példacsomagok mappája. */
export const samplesDir = env.PW_H5P_SAMPLES ?? "G:/Projects/legymernok-h5p-samples";

/** A global-setup által létrehozott közös adatok (csillagrendszer) — gitignore-olt fájl. */
const stateFile = join(here, ".state.json");
export interface RunState {
  starSystemId: string;
  runId: string;
}
export const saveState = (state: RunState) => writeFileSync(stateFile, JSON.stringify(state, null, 2));
export const loadState = (): RunState => JSON.parse(readFileSync(stateFile, "utf-8"));
