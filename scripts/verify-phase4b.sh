#!/usr/bin/env bash
# Kiểm giai đoạn 4b-2 end-to-end trên stack Compose thật: tạo booking bằng REST với token Keycloak thật, chờ saga chạy qua Kafka tới
# seat-inventory và payment, rồi đọc kết quả qua gateway (/api/bookings, snapshot ghế) và qua psql trong container postgres (outbox của
# booking, bảng payment). Chỉ đi qua gateway (:8080), không dùng cổng host của booking hay payment.
# Chứng minh (năm ca, mỗi ca dùng ghế và Idempotency-Key mới nên chạy lại được):
#   1. đường vui (không paymentToken): 202 + Location, CONFIRMED, snapshot thấy ghế S, đúng một BookingConfirmed trong outbox và đã gửi,
#      payment CHARGED 2500
#   2. thẻ bị từ chối (test_declined): FAILED CARD_DECLINED, ghế nhả về A, đúng một BookingFailed, payment DECLINED
#   3. Idempotency-Key: cùng khóa cùng thân trả cùng id (202); cùng khóa khác thân 422 IDEMPOTENCY_KEY_REUSED; một dòng booking; yêu cầu
#      bị từ chối không tạo booking nào cho ghế của nó
#   4. quyền: người khác GET 404 BOOKING_NOT_FOUND, chủ 200, không token 401, organizer POST 403 và không tạo booking nào cho ghế của nó
#   5. hủy khi PAYMENT_PENDING (test_slow, payment trả sau 15 s): 200, CANCELLED, ghế nhả về A, đúng một BookingCancelled, payment VOIDED
# Không chứng minh: EXPIRED, hoàn tiền khi hold hết hạn, timeout thanh toán và attention (chỉ có test SIMULATED trong booking); đường đọc
# của admin (realm không có user admin); gateway chuyển tiếp bao nhiêu yêu cầu mỗi giây; hành vi khi Kafka chậm hoặc broker khởi động lại.
# Mỗi lần chạy BÁN VĨNH VIỄN đúng một ghế (ca 1: CONFIRMED không hoàn lại được). Hết ghế thì FAIL kèm hướng dẫn
# docs/runbooks/reset-inventory.md; script không tự reset. Không dùng ghế A:1:1 (verify-phase4a cần).
# LOAD_BOOKINGS=N (mặc định 0): sau năm ca, gửi thêm N booking test_declined tuần tự, mỗi booking giữ một ghế KHÁC NHAU rồi nhả, và kiểm
# N dòng FAILED CARD_DECLINED, ghế về A, outbox đã gửi hết, booking không khởi động lại và không bị OOM. Đây là tải của phép đo bộ nhớ trong
# docs/runbooks/resource-baseline.md (không bán ghế nào).
# Đổi gateway bằng GATEWAY (mặc định http://localhost:8080). Mỗi chờ có trần bằng giây (biến *_WAIT_SECONDS); hết trần là FAIL, không treo.
set -Eeuo pipefail
trap 'echo "FAIL unexpected error at line $LINENO: $BASH_COMMAND"' ERR
cd "$(dirname "$0")/.."
GW=${GATEWAY:-http://localhost:8080}
KC=${KEYCLOAK_TOKEN_URL:-http://localhost:8180/realms/ticketpool/protocol/openid-connect/token}
EVENT=e0000000-0000-4000-8000-000000000001
# env MSYS_NO_PATHCONV=1: Git Bash trên Windows đổi đối số kiểu đường dẫn của docker; chỉ tắt cho docker, vì curl cần đường dẫn được dịch
COMPOSE="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml"
BOOKING_DB="$COMPOSE exec -T postgres psql -U postgres -d booking -At"
PAYMENT_DB="$COMPOSE exec -T postgres psql -U postgres -d payment -At"
READY_WAIT_SECONDS=${READY_WAIT_SECONDS:-20}
CONFIRM_WAIT_SECONDS=${CONFIRM_WAIT_SECONDS:-30}
PENDING_WAIT_SECONDS=${PENDING_WAIT_SECONDS:-10}
CANCEL_WAIT_SECONDS=${CANCEL_WAIT_SECONDS:-30}
RELEASE_WAIT_SECONDS=${RELEASE_WAIT_SECONDS:-15}
RELAY_WAIT_SECONDS=${RELAY_WAIT_SECONDS:-20}
LOAD_BOOKINGS=${LOAD_BOOKINGS:-0}

# Mọi FAIL đứng ở shell chính (không trong $(...)), để dòng FAIL không bị nuốt vào biến.
fail() { echo "FAIL $1"; exit 1; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }
is_uuid() { [[ $1 =~ ^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$ ]]; }
clip() { printf '%s' "$1" | tr -d '\r\n' | cut -c1-200; }
# json EXPR [ARG...]: tính EXPR với JSON đọc từ stdin là j và các đối số thêm là mảng a; in chuỗi rỗng khi stdin không phải JSON
json() {
  node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{let r="";try{const j=JSON.parse(s),a=process.argv.slice(2);r=String(eval(process.argv[1]))}catch(e){}process.stdout.write(r)})' "$@"
}

# call CURL_ARG...: một yêu cầu, không thử lại, không bao giờ thoát. Đặt CODE (000 khi không ai trả lời), HEADERS, BODY.
call() {
  local out
  out=$(curl -s -i --connect-timeout 5 --max-time 30 -w '\n%{http_code}' "$@" 2>/dev/null) || true
  CODE=${out##*$'\n'}
  out=${out%$'\n'*}
  HEADERS=${out%%$'\r\n\r\n'*}
  BODY=${out#*$'\r\n\r\n'}
  [[ $CODE =~ ^[0-9]{3}$ ]] || CODE=000
  [ "$CODE" != 000 ] || BODY="no answer from the server (connection refused or timed out)"
}
header() { printf '%s\n' "$HEADERS" | tr -d '\r' | awk -F': ' -v n="$1" 'tolower($1) == tolower(n) { print $2; exit }'; }
expect() { # STATUS WHAT: khẳng định trạng thái HTTP của yêu cầu vừa gọi
  [ "$CODE" = "$1" ] || fail "$2 answered $CODE, expected $1: $(clip "$BODY")"
}
expect_code() { # CODE WHAT: khẳng định trường code của thân lỗi vừa nhận
  [ "$(printf '%s' "$BODY" | json 'j.code')" = "$1" ] || fail "$2 should carry code $1: $(clip "$BODY")"
}

# poll SECONDS COMMAND...: chạy COMMAND ở shell này mỗi 0,5 s cho tới khi thành công (0) hoặc hết SECONDS giây (1); luôn thử ít nhất một lần
poll() {
  local end=$((SECONDS + $1))
  shift
  while ! "$@"; do
    [ "$SECONDS" -lt "$end" ] || return 1
    sleep 0.5
  done
}

token() { # USER PASSWORD -> access token; lặng lẽ trả khác 0 khi Keycloak không trả token
  curl -s --connect-timeout 5 --max-time 20 -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{try{const t=JSON.parse(s).access_token;if(!t)process.exit(1);process.stdout.write(t)}catch(e){process.exit(1)}})'
}
auth() { # token mới (sống 300 s) trước mỗi ca
  local a o
  a=$(token alice alice-dev) || fail "no access token for alice from $KC (is keycloak up?)"
  o=$(token olivia olivia-dev) || fail "no access token for olivia from $KC (is keycloak up?)"
  ALICE="Authorization: Bearer $a"
  OLIVIA="Authorization: Bearer $o"
}

booking_db() { $BOOKING_DB -c "$1" | tr -d '\r'; }
payment_db() { $PAYMENT_DB -c "$1" | tr -d '\r'; }
rows_with_seat() { # SEAT -> số dòng booking (mọi lần chạy) có SEAT; SEAT đã được kiểm dạng khóa ghế, an toàn để đưa vào SQL
  booking_db "select count(*) from booking where '$1' = any(seats)"
}
booking_events() { # ID -> các loại sự kiện của booking trong outbox (topic booking.events), theo thứ tự, cách nhau bằng dấu phẩy
  booking_db "select coalesce(string_agg(type, ',' order by id), '') from outbox where topic = 'booking.events' and message_key = '$1'"
}
events_sent() { # ID TYPES -> 0 khi outbox có đúng TYPES cho booking ID và relay đã gửi hết
  [ "$(booking_events "$1")" = "$2" ] \
    && [ "$(booking_db "select count(*) from outbox where topic = 'booking.events' and message_key = '$1' and sent_at is null")" = 0 ]
}

snapshot() { # đọc snapshot ghế qua gateway vào SNAP
  call -H "$ALICE" "$GW/api/inventory/events/$EVENT/seats"
  expect 200 "GET seat snapshot"
  SNAP=$BODY
}
seat_char() { printf '%s' "$SNAP" | json 'const [s,r,n]=a[0].split(":");try{j.sections.find(x=>x.code===s).rows.find(x=>x.label===r).seats[n-1]||"?"}catch(e){"?"}' "$1"; }
seats_are() { # CHAR SEAT... -> 0 khi snapshot mới cho thấy mọi SEAT đều là CHAR (A trống, H giữ, S bán)
  snapshot
  [ "$(printf '%s' "$SNAP" | json 'a.slice(1).filter(k=>{const [s,r,n]=k.split(":");try{return j.sections.find(x=>x.code===s).rows.find(x=>x.label===r).seats[n-1]!==a[0]}catch(e){return true}}).length' "$@")" = 0 ]
}
# pick COUNT end|start: COUNT ghế AVAILABLE của SNAP, từ cuối (khu và hàng cuối trước) hoặc từ đầu, cách nhau bằng dấu cách; không bao giờ A:1:1
pick() {
  printf '%s' "$SNAP" | json 'const all=[];for(const s of j.sections)for(const r of s.rows)for(let n=1;n<=r.seats.length;n++)if(r.seats[n-1]==="A"&&!(s.code==="A"&&r.label==="1"&&n===1))all.push(s.code+":"+r.label+":"+n);(a[1]==="end"?all.reverse():all).slice(0,Number(a[0])).join(" ")' "$1" "$2"
}

create() { # AUTH-HEADER IDEMPOTENCY-KEY SEAT [PAYMENT-TOKEN]: POST /api/bookings với một ghế
  local token_field=""
  [ -z "${4:-}" ] || token_field=",\"paymentToken\":\"$4\""
  call -X POST -H "$1" -H 'Content-Type: application/json' -H "Idempotency-Key: $2" \
    -d "{\"eventId\":\"$EVENT\",\"seats\":[\"$3\"]$token_field}" "$GW/api/bookings"
}
created() { # khẳng định 202 + Location trỏ tới booking vừa tạo; đặt ID
  expect 202 "POST /api/bookings"
  ID=$(printf '%s' "$BODY" | json 'j.id')
  is_uuid "$ID" || fail "202 without a booking id: $(clip "$BODY")"
  case "$(header Location)" in
    */api/bookings/"$ID") ;;
    *) fail "Location header [$(header Location)] does not point at /api/bookings/$ID" ;;
  esac
}
SEEN=""
state_is() { # ID STATE -> 0 khi booking (đọc bằng alice) đang ở STATE; FAIL ngay khi nó đã dừng ở trạng thái cuối khác. SEEN = "state[/outcome][ failureCode]"
  call -H "$ALICE" "$GW/api/bookings/$1"
  expect 200 "GET /api/bookings/$1"
  SEEN=$(printf '%s' "$BODY" | json 'j.state+(j.outcome?"/"+j.outcome:"")+(j.failureCode?" "+j.failureCode:"")')
  local state=${SEEN%% *}
  [ "$state" != "$2" ] || return 0
  case "$state" in
    CONFIRMED|FAILED|EXPIRED|CANCELLED) fail "booking $1 ended as [$SEEN], expected $2" ;;
  esac
  return 1
}

WHY=""
booking_ready() { # booking trả lời qua gateway: 401 cho người ẩn danh; với alice 404 có code BOOKING_NOT_FOUND (route thiếu cũng trả 404, nhưng thân khác)
  call "$GW/api/bookings/$(uuid)"
  if [ "$CODE" != 401 ]; then
    WHY="anonymous GET /api/bookings/<id> answered $CODE [$(clip "$BODY")], expected 401"
    return 1
  fi
  call -H "$ALICE" "$GW/api/bookings/$(uuid)"
  if [ "$CODE" != 404 ] || [ "$(printf '%s' "$BODY" | json 'j.code')" != BOOKING_NOT_FOUND ]; then
    WHY="alice GET /api/bookings/<id> answered $CODE [$(clip "$BODY")], expected 404 with code BOOKING_NOT_FOUND"
    return 1
  fi
}
booking_runtime() { # -> "<RestartCount> <OOMKilled>" của container booking
  env MSYS_NO_PATHCONV=1 docker inspect -f '{{.RestartCount}} {{.State.OOMKilled}}' "$($COMPOSE ps -q booking | tr -d '\r')" | tr -d '\r'
}

load() { # N booking test_declined tuần tự, mỗi booking một ghế khác nhau
  local n=$1 run seats i
  run=$(uuid | cut -c1-8)
  auth
  snapshot
  # shellcheck disable=SC2207
  seats=($(pick "$n" start))
  [ "${#seats[@]}" = "$n" ] || fail "only ${#seats[@]} AVAILABLE seats for a load of $n (run docs/runbooks/reset-inventory.md)"
  local runtime0
  runtime0=$(booking_runtime)
  for i in $(seq 1 "$n"); do
    [ $(((i - 1) % 25)) != 0 ] || auth
    create "$ALICE" "verify4b-load-$run-$i" "${seats[i-1]}" test_declined
    created
    poll "$CONFIRM_WAIT_SECONDS" state_is "$ID" FAILED || fail "load booking $i ($ID) did not reach FAILED within ${CONFIRM_WAIT_SECONDS}s, last seen [$SEEN]"
    [ "$SEEN" = "FAILED CARD_DECLINED" ] || fail "load booking $i ($ID) ended as [$SEEN], expected [FAILED CARD_DECLINED]"
    [ $((i % 25)) != 0 ] || echo "load $i/$n bookings declined"
  done
  poll "$RELEASE_WAIT_SECONDS" seats_are A "${seats[@]}" || fail "the $n load seats did not all return to AVAILABLE within ${RELEASE_WAIT_SECONDS}s"
  [ "$(booking_db "select count(*) from booking where idempotency_key like 'verify4b-load-$run-%' and state = 'FAILED' and failure_code = 'CARD_DECLINED'")" = "$n" ] \
    || fail "expected $n FAILED CARD_DECLINED rows for load run $run"
  poll "$RELAY_WAIT_SECONDS" outbox_drained || fail "the booking outbox still has unsent rows after ${RELAY_WAIT_SECONDS}s: $(booking_db "select count(*) from outbox where sent_at is null")"
  echo "INFO outbox sent/total $(booking_db "select count(*) filter (where sent_at is not null) || '/' || count(*) from outbox")"
  [ "$(booking_runtime)" = "$runtime0" ] || fail "booking container changed during the load: [$runtime0] -> [$(booking_runtime)]"
  [ "${runtime0#* }" = false ] || fail "booking container was OOM-killed [$runtime0]"
  echo "PASS load: $n declined bookings, seats AVAILABLE again, outbox fully sent, booking restarts/oom [$runtime0]"
}
outbox_drained() { [ "$(booking_db "select count(*) from outbox where sent_at is null")" = 0 ]; }

[[ $LOAD_BOOKINGS =~ ^[0-9]+$ ]] || fail "LOAD_BOOKINGS must be a whole number, got [$(clip "$LOAD_BOOKINGS")]"

# 0. đường tới booking: gateway -> route /api/bookings -> JWT của booking; và psql qua compose
auth
poll "$READY_WAIT_SECONDS" booking_ready || fail "booking is not reachable through $GW within ${READY_WAIT_SECONDS}s: $WHY"
[ "$(booking_db 'select 1')" = 1 ] || fail "cannot query the booking database through docker compose exec (is the core stack up?)"
call -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open"
expect 200 "POST open event $EVENT as olivia"
snapshot
read -r G1 G2 G3 G4 G5 <<<"$(pick 5 end)"
[ -n "${G5:-}" ] || fail "fewer than 5 AVAILABLE seats in event $EVENT (run docs/runbooks/reset-inventory.md)"
for seat in $G1 $G2 $G3 $G4 $G5; do
  [[ $seat =~ ^[A-Za-z0-9]+:[A-Za-z0-9]+:[0-9]+$ ]] || fail "unexpected seat key [$(clip "$seat")] in the snapshot"
done
echo "INFO seats G1=$G1 G2=$G2 G3=$G3 G4=$G4 G5=$G5"

# 1. đường vui
auth
create "$ALICE" "$(uuid)" "$G1"
created
B1=$ID
poll "$CONFIRM_WAIT_SECONDS" state_is "$B1" CONFIRMED || fail "booking $B1 did not reach CONFIRMED within ${CONFIRM_WAIT_SECONDS}s, last seen [$SEEN]"
poll "$RELEASE_WAIT_SECONDS" seats_are S "$G1" || fail "seat $G1 should be SOLD (S) in the snapshot, got [$(seat_char "$G1")]"
poll "$RELAY_WAIT_SECONDS" events_sent "$B1" BookingConfirmed || fail "booking.events of $B1 should be exactly [BookingConfirmed] and sent, got [$(booking_events "$B1")]"
[ "$(payment_db "select status || ':' || amount_minor from payment where booking_id = '$B1'")" = CHARGED:2500 ] \
  || fail "payment of $B1 should be CHARGED:2500, got [$(payment_db "select status || ':' || coalesce(amount_minor::text, '') from payment where booking_id = '$B1'")]"
echo "PASS case 1 happy path: booking $B1 CONFIRMED, seat $G1 sold, one BookingConfirmed sent, payment CHARGED 2500"

# 2. thẻ bị từ chối
auth
create "$ALICE" "$(uuid)" "$G2" test_declined
created
B2=$ID
poll "$CONFIRM_WAIT_SECONDS" state_is "$B2" FAILED || fail "booking $B2 did not reach FAILED within ${CONFIRM_WAIT_SECONDS}s, last seen [$SEEN]"
[ "$SEEN" = "FAILED CARD_DECLINED" ] || fail "booking $B2 should fail with CARD_DECLINED, got [$SEEN]"
poll "$RELEASE_WAIT_SECONDS" seats_are A "$G2" || fail "seat $G2 should be AVAILABLE again within ${RELEASE_WAIT_SECONDS}s, got [$(seat_char "$G2")]"
poll "$RELAY_WAIT_SECONDS" events_sent "$B2" BookingFailed || fail "booking.events of $B2 should be exactly [BookingFailed] and sent, got [$(booking_events "$B2")]"
[ "$(payment_db "select status from payment where booking_id = '$B2'")" = DECLINED ] || fail "payment of $B2 should be DECLINED"
echo "PASS case 2 declined card: booking $B2 FAILED CARD_DECLINED, seat $G2 AVAILABLE again, one BookingFailed sent"

# 3. Idempotency-Key
auth
K3=$(uuid)
create "$ALICE" "$K3" "$G3" test_declined
created
B3=$ID
create "$ALICE" "$K3" "$G3" test_declined
created
[ "$ID" = "$B3" ] || fail "replaying Idempotency-Key $K3 with the same body returned booking $ID, expected $B3"
G4_ROWS=$(rows_with_seat "$G4")
create "$ALICE" "$K3" "$G4" test_declined
expect 422 "Idempotency-Key $K3 reused with other seats"
expect_code IDEMPOTENCY_KEY_REUSED "the reused Idempotency-Key"
[ "$(rows_with_seat "$G4")" = "$G4_ROWS" ] || fail "the 422 request created a booking for seat $G4 (rows $G4_ROWS -> $(rows_with_seat "$G4"))"
[ "$(booking_db "select count(*) from booking where idempotency_key = '$K3'")" = 1 ] || fail "Idempotency-Key $K3 should have exactly one booking row"
poll "$CONFIRM_WAIT_SECONDS" state_is "$B3" FAILED || fail "booking $B3 did not reach FAILED within ${CONFIRM_WAIT_SECONDS}s, last seen [$SEEN]"
poll "$RELEASE_WAIT_SECONDS" seats_are A "$G3" || fail "seat $G3 should be AVAILABLE again within ${RELEASE_WAIT_SECONDS}s, got [$(seat_char "$G3")]"
echo "PASS case 3 idempotency: replay returned $B3, other body 422 IDEMPOTENCY_KEY_REUSED, one row"

# 4. quyền (booking B3 của alice; hai yêu cầu bị từ chối (422 ở ca 3, 403 ở đây) không được tạo booking nào cho ghế G4)
auth
call -H "$OLIVIA" "$GW/api/bookings/$B3"
expect 404 "olivia GET of alice's booking"
expect_code BOOKING_NOT_FOUND "olivia GET of alice's booking"
call -H "$ALICE" "$GW/api/bookings/$B3"
expect 200 "alice GET of her own booking"
call "$GW/api/bookings/$B3"
expect 401 "anonymous GET of a booking"
create "$OLIVIA" "$(uuid)" "$G4" test_declined
expect 403 "olivia (organizer) POST /api/bookings"
[ "$(rows_with_seat "$G4")" = "$G4_ROWS" ] || fail "the 403 request created a booking for seat $G4 (rows $G4_ROWS -> $(rows_with_seat "$G4"))"
echo "PASS case 4 access: other user 404, owner 200, anonymous 401, organizer POST 403, the 422 and 403 requests created no booking for seat $G4"

# 5. hủy khi PAYMENT_PENDING
auth
create "$ALICE" "$(uuid)" "$G5" test_slow
created
B5=$ID
poll "$PENDING_WAIT_SECONDS" state_is "$B5" PAYMENT_PENDING || fail "booking $B5 did not reach PAYMENT_PENDING within ${PENDING_WAIT_SECONDS}s, last seen [$SEEN]"
call -X POST -H "$ALICE" "$GW/api/bookings/$B5/cancel"
expect 200 "POST cancel of $B5 in PAYMENT_PENDING"
poll "$CANCEL_WAIT_SECONDS" state_is "$B5" CANCELLED || fail "booking $B5 did not reach CANCELLED within ${CANCEL_WAIT_SECONDS}s, last seen [$SEEN]"
poll "$RELEASE_WAIT_SECONDS" seats_are A "$G5" || fail "seat $G5 should be AVAILABLE again within ${RELEASE_WAIT_SECONDS}s, got [$(seat_char "$G5")]"
poll "$RELAY_WAIT_SECONDS" events_sent "$B5" BookingCancelled || fail "booking.events of $B5 should be exactly [BookingCancelled] and sent, got [$(booking_events "$B5")]"
[ "$(payment_db "select status from payment where booking_id = '$B5'")" = VOIDED ] || fail "payment of $B5 should be VOIDED (the refund won against the slow charge)"
echo "PASS case 5 cancel: booking $B5 CANCELLED while PAYMENT_PENDING, seat $G5 AVAILABLE again, payment VOIDED, one BookingCancelled sent"

[ "$LOAD_BOOKINGS" = 0 ] || load "$LOAD_BOOKINGS"
echo "PASS phase 4b booking"
