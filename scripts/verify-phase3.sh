#!/usr/bin/env bash
set -euo pipefail
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token
EVENT=e0000000-0000-4000-8000-000000000001
DRAFT=e0000000-0000-4000-8000-000000000003

token() {
  curl -s -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))'
}
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(String(eval(process.argv[1])))})' "$1"; }
fail() { echo "FAIL $1"; exit 1; }

ALICE="Authorization: Bearer $(token alice alice-dev)"
OLIVIA="Authorization: Bearer $(token olivia olivia-dev)"

[ "$(code $GW/api/inventory/events/$EVENT/seats)" = 401 ] || fail "anonymous seats should be 401"
[ "$(code -X POST -H "$ALICE" $GW/api/inventory/events/$EVENT/open)" = 403 ] || fail "customer open should be 403"
[ "$(code -X POST -H "$OLIVIA" $GW/api/inventory/events/$DRAFT/open)" = 404 ] || fail "draft event open should be 404"
[ "$(code -X POST -H "$OLIVIA" $GW/api/inventory/events/00000000-0000-4000-8000-000000000000/open)" = 404 ] || fail "unknown event open should be 404"

FIRST=$(curl -s -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open")
[ "$(echo "$FIRST" | json 'j.seatsTotal')" = 208 ] || fail "open should leave 208 seats, got: $FIRST"
SECOND=$(curl -s -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open")
[ "$(echo "$SECOND" | json 'j.seatsCreated')" = 0 ] || fail "second open should create 0 seats, got: $SECOND"

SNAP=$(curl -s -H "$ALICE" "$GW/api/inventory/events/$EVENT/seats")
[ "$(echo "$SNAP" | json 'j.sections.flatMap(s=>s.rows).reduce((n,r)=>n+r.seats.length,0)')" = 208 ] || fail "snapshot should describe 208 seats"
[ "$(echo "$SNAP" | json 'j.sections.map(s=>s.code).join(",")')" = "A,B,C" ] || fail "section order"
[ "$(echo "$SNAP" | json 'typeof j.version')" = number ] || fail "snapshot version"

echo "PASS phase 3 api"
