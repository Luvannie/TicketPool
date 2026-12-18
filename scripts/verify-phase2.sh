#!/usr/bin/env bash
set -euo pipefail
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token

token() {
  curl -s -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))'
}
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(String(eval(process.argv[1])))})' "$1"; }
fail() { echo "FAIL $1"; exit 1; }

ALICE=$(token alice alice-dev)
OLIVIA=$(token olivia olivia-dev)
A="Authorization: Bearer $ALICE"
O="Authorization: Bearer $OLIVIA"

[ "$(code $GW/api/events)" = 401 ] || fail "anonymous list should be 401"

LIST=$(curl -s -H "$A" "$GW/api/events")
[ "$(echo "$LIST" | json 'j.total')" = 2 ] || fail "expected 2 published events, got: $LIST"
ID=$(echo "$LIST" | json 'j.items[0].id')
[ "$(echo "$LIST" | json 'j.items[0].title')" = "Hòa nhạc Mùa Xuân" ] || fail "first event title"

[ "$(code -H "$A" $GW/api/events/$ID)" = 200 ] || fail "detail"
LAYOUT=$(curl -s -H "$A" "$GW/api/events/$ID/layout")
SEATS=$(echo "$LAYOUT" | json 'j.sections.flatMap(s=>s.rows).reduce((n,r)=>n+r.seatCount,0)')
[ "$SEATS" = 208 ] || fail "expected 208 seats, got $SEATS"

[ "$(code -H "$A" $GW/api/events/00000000-0000-4000-8000-000000000000)" = 404 ] || fail "unknown event should be 404"

VENUE=$(curl -s -H "$A" "$GW/api/events/$ID" | json 'j.venue.id')
BODY="{\"title\":\"Kịch mới\",\"startsAt\":\"2027-09-01T19:00:00Z\",\"venueId\":\"$VENUE\"}"
[ "$(code -X POST -H "$A" -H 'Content-Type: application/json' -d "$BODY" $GW/api/events)" = 403 ] || fail "customer create should be 403"
[ "$(code -X POST -H "$O" -H 'Content-Type: application/json' -d "$BODY" $GW/api/events)" = 201 ] || fail "organizer create should be 201"

echo "PASS phase 2 api"
