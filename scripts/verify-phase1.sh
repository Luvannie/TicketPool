#!/usr/bin/env bash
set -euo pipefail
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token

code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

[ "$(code $GW/actuator/health)" = 200 ] || { echo "FAIL health"; exit 1; }
[ "$(code $GW/api/unrouted)" = 401 ] || { echo "FAIL anonymous should be 401"; exit 1; }

TOKEN=$(curl -s -d "client_id=ticketpool-cli&grant_type=password&username=alice&password=alice-dev" $KC \
  | sed -E 's/.*"access_token":"([^"]+)".*/\1/')
[ "$(code -H "Authorization: Bearer $TOKEN" $GW/api/unrouted)" = 404 ] || { echo "FAIL token should pass security (404)"; exit 1; }
echo "PASS phase 1"
