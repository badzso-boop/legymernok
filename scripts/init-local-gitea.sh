#!/usr/bin/env bash
# Helyi (fejlesztői/teszt) Gitea inicializálása egy friss `docker compose --profile standalone up` után.
#
# Mit csinál (idempotens, többször is futtatható):
#   1. megvárja, hogy a Gitea válaszoljon;
#   2. ha nincs admin felhasználó, létrehozza (GITEA_ADMIN_USERNAME / GITEA_ADMIN_PASSWORD);
#   3. ellenőrzi a GITEA_ADMIN_TOKEN-t, és ha érvénytelen, a Gitea API-n újat generál → .env;
#   4. a Gitea API-n új runner-regisztrációs tokent kér → .env REGISTRATION_TOKEN;
#   5. ha a runner nincs regisztrálva ennél a Gitea-példánynál, félreteszi a régi runner/.runner fájlt
#      és újraindítja a runnert (meg a backendet, hogy az új admin tokent lássa, és a frontendet);
#   6. lefuttatja a scripts/bootstrap-gitea-templates.sh-t (template repók).
#
# CSAK helyi/teszt stackhez! A homelab élő példányán ne futtasd: a .env-et átírja.
# Használat (a repó gyökeréből, Linuxon vagy Windowson Git Bash-ből):
#   ./scripts/init-local-gitea.sh

set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ENV_FILE="$ROOT/.env"
GITEA_URL="${GITEA_URL:-http://localhost:3001}"
GITEA_CONTAINER="${GITEA_CONTAINER:-legymernok-gitea}"
RUNNER_CONTAINER="${RUNNER_CONTAINER:-legymernok-gitea-runner}"

[ -f "$ENV_FILE" ] || { echo "Nincs .env: $ENV_FILE" >&2; exit 1; }

env_get() { grep -E "^$1=" "$ENV_FILE" | tail -n1 | cut -d= -f2- | tr -d '\r' || true; }
env_set() {
  local key="$1" val="$2"
  if grep -qE "^$key=" "$ENV_FILE"; then
    # a sed helyettesítő részében a | és & speciális — a tokenek hex/base64-esek, de biztos ami biztos
    local esc; esc=$(printf '%s' "$val" | sed -e 's/[|&\\]/\\&/g')
    sed -i -E "s|^$key=.*|$key=$esc|" "$ENV_FILE"
  else
    printf '\n%s=%s\n' "$key" "$val" >> "$ENV_FILE"
  fi
}
json_field() { sed -nE "s/.*\"$1\"[[:space:]]*:[[:space:]]*\"([^\"]*)\".*/\1/p" | head -n1; }

ADMIN_USER="$(env_get GITEA_ADMIN_USERNAME)"; ADMIN_USER="${ADMIN_USER:-legymernok_admin}"
ADMIN_PASS="$(env_get GITEA_ADMIN_PASSWORD)"
[ -n "$ADMIN_PASS" ] || { echo "GITEA_ADMIN_PASSWORD hiányzik a .env-ből" >&2; exit 1; }

echo "1) Gitea elérhetőség ($GITEA_URL) ..."
for i in $(seq 1 60); do
  curl -sf "$GITEA_URL/api/healthz" >/dev/null 2>&1 && break
  [ "$i" = 60 ] && { echo "A Gitea nem válaszol." >&2; exit 1; }
  sleep 2
done

echo "2) Admin felhasználó ($ADMIN_USER) ..."
code=$(curl -s -o /dev/null -w '%{http_code}' "$GITEA_URL/api/v1/users/$ADMIN_USER")
if [ "$code" = "404" ]; then
  # MSYS_NO_PATHCONV: Git Bash alatt ne alakítsa át a konténeren belüli útvonalakat
  MSYS_NO_PATHCONV=1 docker exec -u git "$GITEA_CONTAINER" gitea admin user create --admin \
    --username "$ADMIN_USER" --password "$ADMIN_PASS" \
    --email "$ADMIN_USER@legymernok.local" --must-change-password=false >/dev/null
  echo "   létrehozva"
else
  echo "   már létezik"
fi

echo "3) Admin API token ..."
TOKEN="$(env_get GITEA_ADMIN_TOKEN)"
code=$(curl -s -o /dev/null -w '%{http_code}' -H "Authorization: token $TOKEN" "$GITEA_URL/api/v1/user")
if [ "$code" != "200" ]; then
  resp=$(curl -s -u "$ADMIN_USER:$ADMIN_PASS" -H 'Content-Type: application/json' \
    -d "{\"name\":\"legymernok-local-$(date +%Y%m%d%H%M%S)\",\"scopes\":[\"all\"]}" \
    "$GITEA_URL/api/v1/users/$ADMIN_USER/tokens")
  TOKEN=$(printf '%s' "$resp" | json_field sha1)
  [ -n "$TOKEN" ] || { echo "Token generálás sikertelen: $resp" >&2; exit 1; }
  env_set GITEA_ADMIN_TOKEN "$TOKEN"
  echo "   új token generálva → .env GITEA_ADMIN_TOKEN"
else
  echo "   a meglévő token érvényes"
fi

echo "4) Runner regisztrációs token ..."
resp=$(curl -s -X POST -H "Authorization: token $TOKEN" "$GITEA_URL/api/v1/admin/actions/runners/registration-token")
REG=$(printf '%s' "$resp" | json_field token)
if [ -z "$REG" ]; then   # régebbi Gitea: GET végpont
  resp=$(curl -s -H "Authorization: token $TOKEN" "$GITEA_URL/api/v1/admin/runners/registration-token")
  REG=$(printf '%s' "$resp" | json_field token)
fi
[ -n "$REG" ] || { echo "Runner token kérés sikertelen: $resp" >&2; exit 1; }
env_set REGISTRATION_TOKEN "$REG"
echo "   → .env REGISTRATION_TOKEN"

echo "5) Runner regisztráció ..."
cd "$ROOT"
if [ ! -f runner/.runner ] || docker logs --tail 30 "$RUNNER_CONTAINER" 2>&1 | grep -q 'unregistered runner'; then
  [ -f runner/.runner ] && mv runner/.runner "runner/.runner.bak-$(date +%Y%m%d%H%M%S)"
  echo "   runner újraregisztrálása"
else
  echo "   a runner már regisztrálva van"
fi
docker compose --profile standalone up -d --force-recreate runner backend >/dev/null
docker restart legymernok-frontend >/dev/null 2>&1 || true   # nginx a régi backend IP-t cache-eli
sleep 10
if docker logs --tail 20 "$RUNNER_CONTAINER" 2>&1 | grep -q 'unregistered runner'; then
  echo "   FIGYELEM: a runner még mindig nincs regisztrálva — nézd meg: docker logs $RUNNER_CONTAINER" >&2
else
  echo "   runner rendben"
fi

echo "6) Template repók ..."
GITEA_URL="$GITEA_URL" GITEA_ADMIN_USERNAME="$ADMIN_USER" GITEA_ADMIN_TOKEN="$TOKEN" \
  bash "$ROOT/scripts/bootstrap-gitea-templates.sh"

echo "Kész."
