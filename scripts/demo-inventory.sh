#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token
EVENT=e0000000-0000-4000-8000-000000000001

TOKEN=$(curl -s -d "client_id=ticketpool-cli&grant_type=password&username=olivia&password=olivia-dev" "$KC" \
  | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))')
curl -sf -X POST -H "Authorization: Bearer $TOKEN" "$GW/api/inventory/events/$EVENT/open" > /dev/null

docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres -d inventory <<SQL
update seat set status = 'AVAILABLE', hold_id = null, hold_expires_at = null where event_id = '$EVENT';
update seat set status = 'HELD', hold_id = gen_random_uuid(), hold_expires_at = now() + interval '1 hour'
  where event_id = '$EVENT' and section_code = 'A' and row_label = '1' and seat_number in (1, 2);
update seat set status = 'SOLD', hold_id = gen_random_uuid(), hold_expires_at = null
  where event_id = '$EVENT' and section_code = 'A' and row_label = '1' and seat_number = 3;
update seat set status = 'HELD', hold_id = gen_random_uuid(), hold_expires_at = now() - interval '1 minute'
  where event_id = '$EVENT' and section_code = 'A' and row_label = '1' and seat_number = 4;
SQL
echo "demo inventory ready: A:1:1-2 held, A:1:3 sold, A:1:4 held but expired (shows available)"
