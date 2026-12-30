#!/usr/bin/env bash
# Kiểm giai đoạn 5b (notification) trên stack Compose thật, qua gateway và token Keycloak thật. Mỗi mục một dòng PASS; sai thì một dòng FAIL cuối cùng.
#   1. vé: không token 401, không có vé 404 TICKET_NOT_FOUND, Accept text/html 406
#   2. booking thật test_ok thành CONFIRMED: vé đúng mã và ghế, dòng SENT với 1 lần gửi, địa chỉ đã xóa, đúng một dòng log gửi (có mailpit: đúng một thư)
#   3. olivia đọc vé của alice: 404 giống hệt "không có vé"
#   4. BookingConfirmed thứ hai cho cùng booking với messageId khác: dòng không đổi, không gửi thêm
#   5. người nhận ở tên miền luôn hỏng: 6 lần thử rồi FAILED INJECTED, địa chỉ đã xóa
#   6. mail server hỏng hoàn toàn (fail-mode ALWAYS): booking thật vẫn CONFIRMED, thư FAILED sau 6 lần, vé vẫn đọc được
#   7. log của notification qua cả ba đời container: có đủ booking của lần chạy, không địa chỉ, không token, không dòng nào dài từ 2000 ký tự
# Mỗi lần chạy BÁN HAI ghế (mục 2 và 6). Mục 5 và 6 tạo lại RIÊNG container notification với backoff 1 giây; mọi lối ra (EXIT, INT, TERM, HUP) trả nó
# về cấu hình mặc định rồi kiểm lại; lần chạy trước bị kill -9 (container tắt, hoặc còn ở backoff ngắn hay fail-mode ALWAYS) thì lần này trả lại TRƯỚC khi bán ghế, và nói một dòng INFO. Dòng tổng hợp của script (owner verify-5b) bị xóa ở cuối.
# "Mặc định" là giá trị compose tự phân giải cho hai biến đó khi shell không export gì (.env rồi compose.yaml): backoff đặt trong .env là mặc định, không phải lệch.
# Postgres hoặc kafka không chạy thì script dừng ngay với một dòng FAIL và không đụng container nào: tạo lại notification khi không có chúng chỉ chờ 120 giây rồi thất bại.
# Một lần chạy một lúc: khóa mkdir trong $TMPDIR mang tên container; lần thứ hai thoát ngay với FAIL và không chạm container. Khóa của lần chạy bị kill -9 tự được dọn.
# Trong lúc mục 6 chạy, booking thật của người khác cũng mất thư: chỉ chạy trên stack dev. Còn thư PENDING thì script dừng trước mục 5.
# Không chứng minh: gửi trùng khi tiến trình chết giữa gửi và đánh dấu (DeliveryServiceTest), lần khởi động đầu của group (ADR 0014, Task 12).
# Đổi container bằng NOTIFICATION_CONTAINER, gateway bằng GATEWAY. Test của lối ra: scripts/test-verify-phase5b-interrupt.sh.
set -Eeuo pipefail
cd "$(dirname "$0")/.."
GW=${GATEWAY:-http://localhost:8080}
KC=${KEYCLOAK_TOKEN_URL:-http://localhost:8180/realms/ticketpool/protocol/openid-connect/token}
MAILPIT=http://127.0.0.1:${MAILPIT_HOST_PORT:-18025}
EVENT=e0000000-0000-4000-8000-000000000001
COMPOSE="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml"
BOX=${NOTIFICATION_CONTAINER:-ticketpool-notification-1}
DEFAULT_BACKOFF="" # đọc từ compose khi stack đã chạy, sau khi unset hai biến dưới đây
DEFAULT_FAIL_MODE=""
unset NOTIFICATION_DELIVERY_BACKOFF NOTIFICATION_MAIL_FAIL_MODE
LOCK=${TMPDIR:-/tmp}/verify-phase5b-$BOX.lock # hai lần chạy cùng tạo lại một container, nên khóa mang tên container

lock() { # mkdir là nguyên tử; khóa của một lần chạy đã chết (kill -9) thì dọn, vì pid trong khóa không còn sống
  local holder try tick
  mkdir -p "${LOCK%/*}" 2> /dev/null || { echo "FAIL cannot make ${LOCK%/*} for the lock: set TMPDIR to a directory that exists"; exit 1; }
  for try in 1 2 3; do
    if mkdir "$LOCK" 2> /dev/null; then
      echo $$ > "$LOCK/pid"
      return 0
    fi
    holder=""
    for tick in 1 2 3 4 5; do # lần chạy giữ khóa ghi pid ngay sau mkdir
      holder=$(cat "$LOCK/pid" 2> /dev/null || true)
      [ -z "$holder" ] || break
      sleep 0.2
    done
    if [ -n "$holder" ] && kill -0 "$holder" 2> /dev/null; then
      echo "FAIL another run of this script (pid $holder) holds $LOCK: two runs would recreate $BOX under each other. Delete that directory only if the pid is not a run of this script"
      exit 1
    fi
    echo "INFO removing $LOCK, the lock of a run that is gone (pid ${holder:-unknown})"
    rm -rf "$LOCK"
  done
  echo "FAIL could not take $LOCK"
  exit 1
}
release_lock() { [ "$(cat "$LOCK/pid" 2> /dev/null)" != "$$" ] || rm -rf "$LOCK"; }
lock

LOGS=$(mktemp)
START=""
FAIL_MSG=""
CHECKS=0
RECREATED=0
ARMED=0 # 1 từ lúc stack chạy và mặc định đã biết: chỉ từ đó cleanup mới được trả container và xóa dòng tổng hợp
RESTORE_FAILED=0 # 1 khi lần trả lại ở đầu script đã thất bại: cleanup không lặp lại điều đã thất bại
PRODUCED=()

fail() { FAIL_MSG=$1; exit 1; }
pass() { CHECKS=$((CHECKS + 1)); echo "PASS $1"; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{let r="";try{const j=JSON.parse(s),a=process.argv.slice(2);r=String(eval(process.argv[1]))}catch(e){}process.stdout.write(r)})' "$@"; }
sql() { $COMPOSE exec -T postgres psql -U postgres -d notify -At -c "$1" | tr -d '\r'; }
call() {
  local out
  out=$(curl -s --connect-timeout 5 --max-time 30 -w '\n%{http_code}' "$@" 2> /dev/null) || true
  CODE=${out##*$'\n'}
  BODY=${out%$'\n'*}
}
code_of() { printf '%s' "$BODY" | json 'j.code||"-"'; } # thân trả lời không bao giờ được in ra
expect() { [ "$CODE" = "$1" ] || fail "$2 answered $CODE (code $(code_of)), expected $1"; }
poll() { # SECONDS COMMAND...
  local end=$((SECONDS + $1)); shift
  while ! "$@"; do [ "$SECONDS" -lt "$end" ] || return 1; sleep 0.5; done
}
token() {
  curl -s --connect-timeout 5 --max-time 20 -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$1-dev" "$KC" | json 'j.access_token||""'
}

core_up() { # postgres và kafka đang chạy; không có chúng container notification không bao giờ khỏe
  local running
  running=$($COMPOSE --profile core ps --status running --services 2> /dev/null | tr -d '\r') || return 1
  grep -qx postgres <<< "$running" && grep -qx kafka <<< "$running"
}
compose_default() { # NAME: giá trị compose cho container notification khi shell không export gì; không bao giờ in cả cấu hình (nó có mật khẩu)
  $COMPOSE --profile core config --format json 2> /dev/null | json 'j.services.notification.environment[a[0]]||""' "$1"
}
box_env() { docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' "$BOX" 2> /dev/null | tr -d '\r' | sed -n "s/^$1=//p"; }
exists() { docker inspect -f x "$BOX" > /dev/null 2>&1; }
healthy() { [ "$(docker inspect -f '{{.State.Health.Status}}' "$BOX" 2> /dev/null)" = healthy ]; }
is_running() { [ "$(docker inspect -f '{{.State.Running}}' "$BOX" 2> /dev/null | tr -d '\r')" = true ]; }
on_defaults() { [ "$(box_env NOTIFICATION_DELIVERY_BACKOFF)" = "$DEFAULT_BACKOFF" ] && [ "$(box_env NOTIFICATION_MAIL_FAIL_MODE)" = "$DEFAULT_FAIL_MODE" ]; }
collect_logs() { [ -z "$START" ] || docker logs --since "$START" "$BOX" >> "$LOGS" 2>&1 || true; }
answers() { call "$GW/api/notifications/$NONE/ticket"; [ "$CODE" = 401 ] && ticket "$ALICE" "$NONE" && [ "$CODE" = 404 ]; }
recreate() { # dừng trước rồi mới đọc log: log của một container mất theo nó, kể cả các dòng lúc tắt
  $COMPOSE --profile core stop notification > /dev/null 2>&1 || true
  collect_logs
  $COMPOSE --profile core up -d --no-deps --no-build --force-recreate notification > /dev/null 2>&1 || return 1
  poll 120 healthy
}
RESTORE_HINT="read docker logs --tail 50 $BOX, then run docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --no-deps --force-recreate notification"
restore() {
  unset NOTIFICATION_DELIVERY_BACKOFF NOTIFICATION_MAIL_FAIL_MODE
  recreate && on_defaults
}
needs_restore() { exists && { ! is_running || ! on_defaults; }; } # một lần chạy bị kill -9 để lại container tắt, hoặc đang ở backoff ngắn hay fail-mode ALWAYS
row() { sql "select state || ':' || attempts || ':' || coalesce(last_error, '-') || ':' || (contact_email is null) from notification where booking_id = '$1'"; }
row_is() { [ "$(row "$1")" = "$2" ]; }
row_exists() { [ -n "$(row "$1")" ]; }

cleanup() {
  local code=$? id
  trap - EXIT ERR
  trap '' INT TERM HUP
  set +eu
  if [ "$ARMED" = 1 ]; then
    if [ "$RESTORE_FAILED" != 1 ] && { [ "$RECREATED" = 1 ] || needs_restore; }; then
      [ "$code" = 0 ] || echo "INFO restoring the default configuration of $BOX"
      if ! restore && ! restore; then
        code=1
        FAIL_MSG="${FAIL_MSG:+$FAIL_MSG; }$BOX was NOT restored to its defaults: $RESTORE_HINT"
      fi
    fi
    # một bản ghi đã gửi mà chưa được đọc sẽ tạo lại dòng sau khi xóa, nên chờ nó trước
    for id in "${PRODUCED[@]}"; do poll 20 row_exists "$id"; done
    if exists && ! sql "delete from notification where owner = 'verify-5b'" > /dev/null 2>&1; then
      code=1
      FAIL_MSG="${FAIL_MSG:+$FAIL_MSG; }the synthetic rows (owner verify-5b) were not deleted"
    fi
  fi
  rm -f "$LOGS"
  release_lock
  if [ "$code" = 0 ]; then
    echo "OK $CHECKS checks, defaults restored, ${SECONDS}s"
  else
    echo "FAIL ${FAIL_MSG:-unexpected exit $code} ($CHECKS checks passed before)"
  fi
  exit "$code"
}
trap cleanup EXIT
trap 'FAIL_MSG="unexpected error at line $LINENO"' ERR
trap 'FAIL_MSG="interrupted"; exit 130' INT TERM
trap 'FAIL_MSG="interrupted"; exit 129' HUP

produce() { # RECORD_KEY JSON
  printf '%s#%s\n' "$1" "$2" | $COMPOSE exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin/kafka-console-producer.sh \
    --bootstrap-server localhost:19092 --topic booking.events --property parse.key=true --property key.separator='#' > /dev/null 2>&1
}
confirmed() { # BOOKING_ID OWNER EMAIL_JSON
  node -e 'const [id,owner,email,eventId]=process.argv.slice(1);console.log(JSON.stringify({messageId:crypto.randomUUID(),type:"BookingConfirmed",key:id,occurredAt:new Date().toISOString(),traceId:"verify-5b",payload:{bookingId:id,eventId,owner,seats:["Z:9:9"],contactEmail:JSON.parse(email)}}))' "$1" "$2" "$3" "$EVENT"
}
sends() { docker logs --since "$START" "$BOX" 2>&1 | grep -c "ticket mail bookingId=$1 " || true; }
sends_are() { [ "$(sends "$1")" = "$2" ]; }
ticket() { call -H "Authorization: Bearer $1" "$GW/api/notifications/$2/ticket"; }
ticket_ready() { ticket "$ALICE" "$1"; [ "$CODE" = 200 ]; }
nothing_pending() { [ "$(sql "select count(*) from notification where state = 'PENDING'")" = 0 ]; }
mails() { curl -s --max-time 10 "$MAILPIT/api/v1/messages?limit=200" | json 'j.messages.filter(m=>m.Subject.includes(a[0])).length' "$1"; }
one_mail() { [ "$(mails "$1")" = 1 ]; }
booking_ended() {
  call -H "Authorization: Bearer $ALICE" "$GW/api/bookings/$1"
  STATE=$(printf '%s' "$BODY" | json 'j.state')
  case "$STATE" in CONFIRMED | FAILED | EXPIRED | CANCELLED) return 0 ;; *) return 1 ;; esac
}
book() { # bán ghế trống cuối cùng; đặt ID và SEAT
  call -H "Authorization: Bearer $ALICE" "$GW/api/inventory/events/$EVENT/seats"
  expect 200 "seat snapshot"
  SEAT=$(printf '%s' "$BODY" | json 'const f=[];for(const s of j.sections)for(const r of s.rows)for(let n=1;n<=r.seats.length;n++)if(r.seats[n-1]==="A")f.push(s.code+":"+r.label+":"+n);f.at(-1)||""')
  [ -n "$SEAT" ] || fail "no free seat: run scripts/demo-inventory.sh"
  call -X POST -H "Authorization: Bearer $ALICE" -H 'Content-Type: application/json' -H "Idempotency-Key: $(uuid)" \
    -d "{\"eventId\":\"$EVENT\",\"seats\":[\"$SEAT\"],\"paymentToken\":\"test_ok\"}" "$GW/api/bookings"
  expect 202 "POST booking"
  ID=$(printf '%s' "$BODY" | json 'j.id')
  [[ $ID =~ ^[0-9a-f-]{36}$ ]] || fail "202 without a booking id"
  poll 60 booking_ended "$ID" || fail "booking $ID did not end in 60 s"
  [ "$STATE" = CONFIRMED ] || fail "booking $ID ended as $STATE"
}

SMTP=$(box_env NOTIFICATION_MAIL_SMTP_HOST || true)
export NOTIFICATION_MAIL_SMTP_HOST=$SMTP # tạo lại container không được bật hay tắt thư thật, kể cả khi script thất bại ngay dòng sau
for tool in curl node docker; do command -v "$tool" > /dev/null || fail "$tool is not installed"; done
core_up || fail "$BOX is not healthy: start the core profile first (postgres and kafka are not running)"
DEFAULT_BACKOFF=$(compose_default NOTIFICATION_DELIVERY_BACKOFF || true)
DEFAULT_FAIL_MODE=$(compose_default NOTIFICATION_MAIL_FAIL_MODE || true)
{ [ -n "$DEFAULT_BACKOFF" ] && [ -n "$DEFAULT_FAIL_MODE" ]; } || fail "docker compose config does not say which backoff and fail mode notification starts with"
ARMED=1
if needs_restore; then
  RECREATED=1 # một tín hiệu giữa lúc trả lại cũng phải trả lại tiếp
  if is_running; then WHY="off its defaults (backoff $(box_env NOTIFICATION_DELIVERY_BACKOFF), fail mode $(box_env NOTIFICATION_MAIL_FAIL_MODE))"; else WHY="not running"; fi
  echo "INFO $BOX is $WHY: restoring it on its defaults before this run (an earlier run was killed?)"
  restore || { RESTORE_FAILED=1; fail "$BOX could not be restored on its defaults: $RESTORE_HINT"; }
  RECREATED=0
fi
healthy || fail "$BOX is not healthy: start the core profile first"
START=$(docker exec "$BOX" date -u +%Y-%m-%dT%H:%M:%SZ | tr -d '\r')
ALICE=$(token alice); [ -n "$ALICE" ] || fail "no token for alice"
OLIVIA=$(token olivia); [ -n "$OLIVIA" ] || fail "no token for olivia"
call -X POST -H "Authorization: Bearer $OLIVIA" "$GW/api/inventory/events/$EVENT/open"; expect 200 "open the demo event"

NONE=$(uuid)
poll 30 answers || fail "GET of a missing ticket through $GW does not answer 401 and 404 within 30 s (last answer $CODE)" # container mới có thể có IP mới mà gateway chưa biết (ADR 0014, Task 14)
call "$GW/api/notifications/$NONE/ticket"; expect 401 "ticket without token"
ticket "$ALICE" "$NONE"; expect 404 "missing ticket"
MISSING=$BODY
[ "$(code_of)" = TICKET_NOT_FOUND ] || fail "a missing ticket has code $(code_of)"
call -H "Authorization: Bearer $ALICE" -H 'Accept: text/html' "$GW/api/notifications/$NONE/ticket"; expect 406 "ticket as html"
pass "1 ticket endpoint: 401, 404 TICKET_NOT_FOUND, 406"

book
FIRST=$ID
poll 15 ticket_ready "$FIRST" || fail "no ticket for $FIRST after 15 s: $CODE"
WANT="TP-$(printf '%s' "$FIRST" | cut -c1-8 | tr a-f A-F) $SEAT"
[ "$(printf '%s' "$BODY" | json 'j.ticketCode+" "+j.seats.join(",")')" = "$WANT" ] || fail "the ticket of $FIRST is not [$WANT]"
poll 30 row_is "$FIRST" "SENT:1:-:true" || fail "check 2: mail row of $FIRST is [$(row "$FIRST")], expected SENT:1:-:true"
poll 5 sends_are "$FIRST" 1 || fail "$(sends "$FIRST") sends for $FIRST, expected one"
if [ -n "$SMTP" ]; then
  poll 5 one_mail "${WANT%% *}" || fail "mailpit has [$(mails "${WANT%% *}")] mails for $FIRST, expected one"
  pass "2 booking $FIRST: ticket served, one mail in mailpit, address dropped"
else
  pass "2 booking $FIRST: ticket served, one mail logged (mailpit is off), address dropped"
fi

ticket "$OLIVIA" "$FIRST"; expect 404 "someone else's ticket"
[ "$BODY" = "$MISSING" ] || fail "someone else's ticket differs from a missing one"
pass "3 someone else's ticket is the same 404 as none"

MARKER=$(uuid)
BEFORE=$(sql "select md5(n::text) from notification n where booking_id = '$FIRST'")
PRODUCED+=("$MARKER")
produce "$FIRST" "$(confirmed "$FIRST" verify-5b '"second@example.test"')"
produce "$FIRST" "$(confirmed "$MARKER" verify-5b null)" # cùng key, cùng partition: có dòng này thì bản ghi trước đã được đọc
poll 30 row_is "$MARKER" "NO_RECIPIENT:0:-:true" || fail "the marker record was not stored: [$(row "$MARKER")]"
[ "$(sql "select md5(n::text) from notification n where booking_id = '$FIRST'")" = "$BEFORE" ] || fail "a second message changed the row of $FIRST"
sends_are "$FIRST" 1 || fail "a second message sent a second mail for $FIRST"
pass "4 a second BookingConfirmed for the same booking changes nothing"

poll 60 nothing_pending || fail "mails of other bookings are still PENDING: they would fail for good in checks 5 and 6, run again later"
RECREATED=1
export NOTIFICATION_DELIVERY_BACKOFF=1s,1s,1s,1s,1s
recreate || fail "notification did not come back with the short backoff"
poll 30 answers || fail "the gateway does not reach the new notification container (last answer $CODE)"
BAD=$(uuid)
PRODUCED+=("$BAD")
produce "$BAD" "$(confirmed "$BAD" verify-5b '"someone@fail.example.test"')"
poll 60 row_is "$BAD" "FAILED:6:INJECTED:true" || fail "the failing recipient ended as [$(row "$BAD")], expected FAILED:6:INJECTED:true"
poll 5 sends_are "$BAD" 6 || fail "$(sends "$BAD") attempts logged for $BAD, expected 6"
pass "5 a recipient that always fails: six attempts, FAILED, address dropped"

poll 60 nothing_pending || fail "mails of other bookings are still PENDING before check 6, run again later"
export NOTIFICATION_MAIL_FAIL_MODE=ALWAYS
recreate || fail "notification did not come back with fail-mode ALWAYS"
ALICE=$(token alice); [ -n "$ALICE" ] || fail "no token for alice"
poll 30 answers || fail "the gateway does not reach the new notification container (last answer $CODE)"
book
poll 60 row_is "$ID" "FAILED:6:INJECTED:true" || fail "mail row of $ID is [$(row "$ID")], expected FAILED:6:INJECTED:true"
booking_ended "$ID" || true
[ "$STATE" = CONFIRMED ] || fail "booking $ID is $STATE after its mail failed"
ticket "$ALICE" "$ID"; expect 200 "ticket of a booking whose mail failed"
poll 5 sends_are "$ID" 6 || fail "$(sends "$ID") attempts logged for $ID, expected 6"
pass "6 mail down: booking $ID stays CONFIRMED and its ticket is readable"

collect_logs
for id in "$FIRST" "$BAD" "$ID"; do grep -q "bookingId=$id " "$LOGS" || fail "the collected log misses booking $id: it does not cover the whole run"; done
! grep -qE '[A-Za-z0-9._%+-]+@([A-Za-z0-9-]+\.)+[A-Za-z]+' "$LOGS" || fail "the log contains an address"
! grep -qE 'eyJ|Bearer ' "$LOGS" || fail "the log contains a token"
LONGEST=$(awk '{ if (length($0) > m) m = length($0) } END { print m + 0 }' "$LOGS")
[ "$LONGEST" -lt 2000 ] || fail "longest log line: $LONGEST"
pass "7 log of three container lives ($(wc -l < "$LOGS" | tr -d ' ') lines): no address, no token, longest line $LONGEST"
