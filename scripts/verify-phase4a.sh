#!/usr/bin/env bash
# Kiểm giai đoạn 4a end-to-end qua Kafka thật trong Compose: gửi lệnh bằng console producer,
# đọc trả lời, fact và DLT từ các topic, kiểm snapshot qua gateway, rồi chờ sweeper nhả hold hết hạn.
# Chạy lại được: mỗi lần dùng bookingId mới và kết thúc với ghế A:1:1 trở về AVAILABLE.
set -euo pipefail
cd "$(dirname "$0")/.."
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token
EVENT=e0000000-0000-4000-8000-000000000001
SEAT=A:1:1
# env MSYS_NO_PATHCONV=1: Git Bash trên Windows đổi /opt/... thành đường dẫn Windows; chỉ tắt cho docker, vì curl cần /dev/null được dịch
COMPOSE="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml"
KAFKA_BIN="$COMPOSE exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin"
BROKER=localhost:19092
PSQL="$COMPOSE exec -T postgres psql -U postgres -d inventory -At"
SWEEP_WAIT_SECONDS=${SWEEP_WAIT_SECONDS:-40}

token() {
  curl -s -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))'
}
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(String(eval(process.argv[1])))})' "$1"; }
fail() { echo "FAIL $1"; exit 1; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }

envelope() { # type bookingId payloadJson
  node -e 'const [type,key,payload]=process.argv.slice(1);console.log(JSON.stringify({messageId:crypto.randomUUID(),type,key,occurredAt:new Date().toISOString(),traceId:"verify4a",payload:JSON.parse(payload)}))' "$@"
}
send() { # topic key envelopeJson
  printf '%s#%s\n' "$2" "$3" | $KAFKA_BIN/kafka-console-producer.sh --bootstrap-server $BROKER --topic "$1" \
    --property parse.key=true --property key.separator='#' >/dev/null
}
read_topic() { # topic -> mỗi dòng "key<TAB>envelopeJson", từ đầu topic
  $KAFKA_BIN/kafka-console-consumer.sh --bootstrap-server $BROKER --topic "$1" \
    --from-beginning --timeout-ms 6000 --property print.key=true 2>/dev/null | tr -d '\r'
}
# replies_of bookingId -> "Type[:code]" mỗi dòng một trả lời, theo thứ tự trong topic
replies_of() {
  read_topic seat-inventory.replies | awk -F'\t' -v k="$1" '$1==k{print $2}' \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{for(const l of s.split("\n").filter(Boolean)){const e=JSON.parse(l);console.log(e.type+(e.payload.code?":"+e.payload.code:""))}})'
}
# facts_of Type -> các envelope fact loại Type của SEAT trong EVENT, mỗi dòng một envelope
facts_of() {
  read_topic seat-inventory.facts | cut -f2- \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const [t,seat,ev]=process.argv.slice(1);for(const l of s.split("\n").filter(Boolean)){const e=JSON.parse(l);if(e.type===t&&e.payload.eventId===ev&&e.payload.seats.includes(seat))console.log(l)}})' "$1" "$SEAT" "$EVENT"
}
facts_count() { facts_of "$1" | wc -l | tr -d ' '; }
dlt_end() { $KAFKA_BIN/kafka-get-offsets.sh --bootstrap-server $BROKER --topic seat-inventory.commands.DLT | awk -F: '{n+=$3} END{print n+0}'; }
snapshot() { curl -s -H "$ALICE" "$GW/api/inventory/events/$EVENT/seats"; }
seat_char() { snapshot | json "j.sections.find(s=>s.code==='A').rows[0].seats[0]"; }
seat_status() { $PSQL -c "select status from seat where event_id='$EVENT' and section_code='A' and row_label='1' and seat_number=1"; }

ALICE="Authorization: Bearer $(token alice alice-dev)"
OLIVIA="Authorization: Bearer $(token olivia olivia-dev)"
curl -s -o /dev/null -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open"
[ "$(seat_char)" = A ] || fail "seat $SEAT should start AVAILABLE (run docs/runbooks/reset-inventory.md)"

DLT0=$(dlt_end)
HELD0=$(facts_count SeatsHeld)
REL0=$(facts_count SeatsReleased)

# 1. giữ ghế: trả lời SeatsHeld, fact SeatsHeld, snapshot thấy H
B1=$(uuid); B2=$(uuid); B3=$(uuid)
send seat-inventory.commands "$B1" "$(envelope HoldSeats "$B1" "{\"bookingId\":\"$B1\",\"eventId\":\"$EVENT\",\"owner\":\"verify\",\"seats\":[\"$SEAT\"]}")"
sleep 3
[ "$(replies_of "$B1" | head -1)" = SeatsHeld ] || fail "first hold should answer SeatsHeld, got: $(replies_of "$B1")"
[ "$(facts_count SeatsHeld)" = $((HELD0 + 1)) ] || fail "first hold should add exactly one SeatsHeld fact for $SEAT"
[ "$(seat_char)" = H ] || fail "seat $SEAT should be HELD in the snapshot"

# 2. giữ lại ghế đã bị giữ: lỗi nghiệp vụ là một trả lời, không vào DLT
send seat-inventory.commands "$B2" "$(envelope HoldSeats "$B2" "{\"bookingId\":\"$B2\",\"eventId\":\"$EVENT\",\"owner\":\"verify\",\"seats\":[\"$SEAT\"]}")"
sleep 3
[ "$(replies_of "$B2")" = "SeatsHoldFailed:SEAT_ALREADY_HELD" ] || fail "second hold should fail with SEAT_ALREADY_HELD, got: $(replies_of "$B2")"
[ "$(dlt_end)" = "$DLT0" ] || fail "a business failure must not reach the DLT (end offset $DLT0 -> $(dlt_end))"

# 3. hold hết hạn: đẩy expires_at về quá khứ rồi chờ SweeperScheduler (@Scheduled) nhả, không gửi lệnh nào
[ "$($PSQL -c "update hold set expires_at = now() - interval '1 second' where status='ACTIVE' and '$SEAT' = any(seat_keys) and event_id='$EVENT' returning 1" | head -1)" = 1 ] \
  || fail "expected an ACTIVE hold on $SEAT to expire"
for _ in $(seq 1 "$SWEEP_WAIT_SECONDS"); do
  [ "$(seat_status)" = AVAILABLE ] && break
  sleep 1
done
[ "$(seat_status)" = AVAILABLE ] || fail "sweeper did not release the expired hold within ${SWEEP_WAIT_SECONDS}s"
sleep 2
[ "$(facts_count SeatsReleased)" = $((REL0 + 1)) ] || fail "sweeper should emit exactly one SeatsReleased fact"
FACT=$(facts_of SeatsReleased | tail -1)
[ "$(echo "$FACT" | json 'j.payload.reason')" = EXPIRED ] || fail "sweeper fact should carry reason EXPIRED, got: $FACT"
[ "$(echo "$FACT" | json 'j.payload.version')" = "$(snapshot | json 'j.version')" ] || fail "sweeper fact version should equal the snapshot version, got: $FACT"
[ "$(seat_char)" = A ] || fail "seat $SEAT should be AVAILABLE in the snapshot after the sweep"
[ "$(replies_of "$B1")" = SeatsHeld ] || fail "the sweeper must not reply to the booking, got: $(replies_of "$B1")"

# 4. nhả bằng lệnh: giữ lại rồi ReleaseSeats
send seat-inventory.commands "$B3" "$(envelope HoldSeats "$B3" "{\"bookingId\":\"$B3\",\"eventId\":\"$EVENT\",\"owner\":\"verify\",\"seats\":[\"$SEAT\"]}")"
sleep 3
[ "$(replies_of "$B3" | head -1)" = SeatsHeld ] || fail "hold after the sweep should answer SeatsHeld, got: $(replies_of "$B3")"
send seat-inventory.commands "$B3" "$(envelope ReleaseSeats "$B3" "{\"bookingId\":\"$B3\"}")"
sleep 3
[ "$(replies_of "$B3" | tail -1)" = SeatsReleased ] || fail "release should answer SeatsReleased, got: $(replies_of "$B3")"
[ "$(seat_char)" = A ] || fail "seat $SEAT should be AVAILABLE again"
[ "$(dlt_end)" = "$DLT0" ] || fail "no command of this run may reach the DLT"

echo "PASS phase 4a messaging"
