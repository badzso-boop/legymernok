import { request, type FullConfig } from "@playwright/test";
import { credentials, saveState } from "./env";

/**
 * Előkészítés a valódi helyi stacken:
 *  - a H5P feature flag bekapcsolva (admin API);
 *  - a teszt-kadét létezik (ha nem, regisztráljuk — ez Gitea-fiókot is létrehoz);
 *  - egy friss csillagrendszer ennek a futásnak (ebben hozza létre a tesztek a missziókat).
 */
export default async function globalSetup(config: FullConfig) {
  const baseURL = config.projects[0].use.baseURL ?? "http://localhost:5173";
  const api = await request.newContext({ baseURL });

  const login = async (username: string, password: string) => {
    const res = await api.post("/api/auth/login", { data: { username, password } });
    return res.ok() ? ((await res.json()).token as string) : null;
  };

  const adminToken = await login(credentials.admin.username, credentials.admin.password);
  if (!adminToken) throw new Error("Az admin nem tud belépni — fut a stack, és a SEED_ADMIN_* helyes?");
  const auth = { Authorization: `Bearer ${adminToken}` };

  const flag = await api.put("/api/feature-flags/h5p_missions", { headers: auth, data: { enabled: true } });
  if (!flag.ok()) throw new Error(`A h5p_missions flag nem kapcsolható be: ${flag.status()}`);

  if (!(await login(credentials.cadet.username, credentials.cadet.password))) {
    const reg = await api.post("/api/auth/register", {
      data: {
        username: credentials.cadet.username,
        email: credentials.cadet.email,
        password: credentials.cadet.password,
        fullName: "Playwright Kadét",
      },
    });
    if (!reg.ok()) throw new Error(`A teszt-kadét regisztrációja sikertelen: ${reg.status()} ${await reg.text()}`);
  }

  const runId = new Date().toISOString().replace(/[-:T]/g, "").slice(0, 14);
  const system = await api.post("/api/star-systems", {
    headers: auth,
    data: { name: `PW H5P ${runId}`, description: "Playwright E2E — H5P feladattípusok" },
  });
  if (!system.ok()) throw new Error(`Csillagrendszer létrehozása sikertelen: ${system.status()}`);
  saveState({ starSystemId: (await system.json()).id, runId });
  await api.dispose();
}
