#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

ROOT="$HOME/olpirt-stride-next"
cd "$ROOT"

echo "========== DIG 1: GIT =========="
git status --short --branch
git diff --check

echo "========== DIG 1B: GENESIS38 38-AGENT CONTRACT =========="
if [[ -f android-app/app/src/main/assets/genesis38/genesis-registry.json ]]; then
  command -v node >/dev/null 2>&1 || { echo "FAIL: Node.js is required for Genesis38 asset validation" >&2; exit 2; }
  NODE_MAJOR="$(node -p 'Number(process.versions.node.split(".")[0])')"
  test "$NODE_MAJOR" -ge 20 || { echo "FAIL: Node.js 20+ is required for the Genesis38 council test" >&2; exit 2; }
  node -e 'const r=require("./android-app/app/src/main/assets/genesis38/genesis-registry.json"); if(r.pets.length!==38||new Set(r.pets.map(p=>p.id)).size!==38)process.exit(1); console.log("PASS: 38 unique creature identities");'
  node --check android-app/app/src/main/assets/genesis38/app.js
  node --check android-app/app/src/main/assets/genesis38/agent-council.js
  node android-app/tools/test-agent-council.mjs
  echo "PASS: 38-agent collaboration contract"
else
  echo "SKIP: Genesis38 registry is not present in this checkout"
fi

echo "========== DIG 2: ORIGINAL COMPANIONS =========="
for ID in YARO-0001 CANIS-ORIG-0001 CANIS-ORIG-0002; do
  grep -q "$ID" canis/src/alpha.cpp
  echo "PASS: $ID exists in native registry"
done

echo "========== DIG 3: NATIVE GO TESTS =========="
cd gateway-go
CGO_ENABLED=1 go test -count=1 -v ./...

echo "========== DIG 4: GO BUILD =========="
CGO_ENABLED=1 go build -o canis-sett-gateway .

echo "========== DIG 5: OPENAPI CONTRACT =========="
test -s openapi.yaml
grep -q 'listCanisCompanions' openapi.yaml
grep -q 'interactWithCanisCompanion' openapi.yaml
echo "PASS: OpenAPI operations present"

echo "========== DIG 6: START GATEWAY =========="
export CANIS_GATEWAY_TOKEN="local-development-token"

./canis-sett-gateway > "$HOME/canis-gateway.log" 2>&1 &
SERVER_PID=$!

cleanup() {
  kill "$SERVER_PID" 2>/dev/null || true
}
trap cleanup EXIT

BASE="http://127.0.0.1:8080"
TOKEN="$CANIS_GATEWAY_TOKEN"

READY=0
for attempt in $(seq 1 20); do
  if curl -fsS "$BASE/health" >/dev/null 2>&1; then
    READY=1
    break
  fi
  sleep 1
done
test "$READY" = 1
echo "PASS: Gateway health"

echo "========== DIG 7: AUTHORIZATION =========="
CODE=$(curl -s -o /dev/null -w '%{http_code}' \
  "$BASE/v1/companions")
test "$CODE" = 401
echo "PASS: unauthenticated access rejected"

echo "========== DIG 8: NATIVE REGISTRY =========="
REGISTRY=$(curl -fsS \
  -H "Authorization: Bearer $TOKEN" \
  "$BASE/v1/companions")

printf '%s\n' "$REGISTRY"

for ID in YARO-0001 CANIS-ORIG-0001 CANIS-ORIG-0002; do
  printf '%s' "$REGISTRY" | grep -q "$ID"
  echo "PASS: $ID discovered through HTTP"
done

echo "========== DIG 9: LIVE INTERACTIONS =========="
for ID in YARO-0001 CANIS-ORIG-0001 CANIS-ORIG-0002; do
  RESPONSE=$(curl -fsS -X POST \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d '{"message":"Hello, are you here?"}' \
    "$BASE/v1/companions/$ID/interact")

  printf '%s\n' "$RESPONSE"
  printf '%s' "$RESPONSE" | grep -q '"response"'
  echo "PASS: $ID native interaction"
done

echo "========== DIG COMPLETE =========="
