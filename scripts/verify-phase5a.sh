#!/usr/bin/env bash
# Kiểm giai đoạn 5a (realtime) end-to-end trên stack Compose thật: mở luồng SSE qua gateway (:8080) bằng token Keycloak thật, tạo MỘT booking
# test_slow bằng REST rồi hủy qua REST, và đọc các frame mà luồng nhận được. Chỉ đi qua gateway; log realtime và gateway đọc bằng docker logs.
# Mỗi mục dưới đây in một dòng PASS. Mục đầu tiên sai thì in một dòng FAIL cuối cùng và thoát khác 0. Chạy lại ngay được (mục 7 chờ).
#   1. không token: 401; Accept: application/xml: 406
#   2. trần theo người dùng, bằng olivia (organizer, nên không tốn chỗ của alice): 10 luồng đều 200 và có frame ready; luồng thứ 11 là 503
#      STREAM_CAPACITY kèm Retry-After
#   3. luồng của alice: 200 text/event-stream, frame đầu tiên là ready
#   4. booking test_slow của alice cho một ghế ở cuối snapshot: frame seats HELD của đúng ghế đó trong 3 s sau khi POST trả lời; hủy qua API:
#      frame seats AVAILABLE reason RELEASED của ghế đó, đứng sau frame HELD, trong 5 s; booking CANCELLED và snapshot thấy ghế về A
#   5. frame ping tới trong 20 s sau frame seats cuối (mỗi frame seats đặt lại đồng hồ heartbeat 15 s của luồng)
#   6. sau khi kill theo pid không còn tiến trình curl nền nào (kill -0 và jobs -r)
#   7. cả 10 luồng của olivia đã rời server (log "stream closed" theo event id ngẫu nhiên của lần chạy); server giữ chỗ của một client rơi
#      khoảng 30 s, nên không chờ thì lần chạy sau gặp 503 ở chính 10 luồng đầu
#   8. token của alice và olivia, "eyJ" và "Bearer" không có trong file đầu ra của các luồng, trong log realtime và log gateway từ lúc script
#      bắt đầu; dòng dài nhất trong log realtime ngắn hơn 2000 ký tự
# Không chứng minh: hành vi trong trình duyệt (web/e2e/realtime.spec.ts), 1000 luồng, token hết hạn giữa luồng, Kafka chậm hoặc khởi động lại.
# Mỗi lần chạy tạo đúng một booking (test_slow, hủy ngay, không bán ghế nào) và không ghi gì vào repo: file tạm nằm trong một thư mục mktemp.
# Đổi gateway bằng GATEWAY, tên container bằng REALTIME_CONTAINER và GATEWAY_CONTAINER. Mỗi chờ có trần; hết trần là FAIL, không treo.
set -Eeuo pipefail
GW=${GATEWAY:-http://localhost:8080}
KC=${KEYCLOAK_TOKEN_URL:-http://localhost:8180/realms/ticketpool/protocol/openid-connect/token}
EVENT=e0000000-0000-4000-8000-000000000001
RT=${REALTIME_CONTAINER:-ticketpool-realtime-1}
GWC=${GATEWAY_CONTAINER:-ticketpool-gateway-1}
CAP=${STREAM_CAP_PER_USER:-10}
READY_WAIT_SECONDS=${READY_WAIT_SECONDS:-20}
PENDING_WAIT_SECONDS=${PENDING_WAIT_SECONDS:-10}
CANCEL_WAIT_SECONDS=${CANCEL_WAIT_SECONDS:-30}
RELEASE_WAIT_SECONDS=${RELEASE_WAIT_SECONDS:-15}
SLOT_WAIT_SECONDS=${SLOT_WAIT_SECONDS:-45}

FAIL_MSG=""
CHECKS=0
BOOKINGS=0
BOOKING_ID=""
BOOKING_DONE=0
CAP_EVENT=""
START=""
ALICE=""
PIDS=()
TMP=$(mktemp -d)
cd "$TMP"

# Mọi FAIL đứng ở shell chính (không trong $(...)). fail chỉ ghi lý do và thoát; dòng FAIL được in SAU KHI dọn dẹp, để nó là dòng cuối.
fail() { FAIL_MSG=$1; exit 1; }
pass() { CHECKS=$((CHECKS + 1)); echo "PASS $1"; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }
is_uuid() { [[ $1 =~ ^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$ ]]; }
clip() { printf '%s' "$1" | tr -d '\r\n' | cut -c1-200; }
now_ms() { date +%s%3N; }
# env MSYS_NO_PATHCONV=1: Git Bash trên Windows đổi đối số kiểu đường dẫn của docker; curl thì cần đường dẫn được dịch
dk() { env MSYS_NO_PATHCONV=1 docker "$@"; }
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
expect() { [ "$CODE" = "$1" ] || fail "$2 answered $CODE, expected $1: $(clip "$BODY")"; }
expect_code() { [ "$(printf '%s' "$BODY" | json 'j.code')" = "$1" ] || fail "$2 should carry code $1: $(clip "$BODY")"; }

# poll SECONDS COMMAND...: chạy COMMAND ở shell này mỗi 0,5 s cho tới khi thành công (0) hoặc hết SECONDS giây (1); luôn thử ít nhất một lần
poll() {
  local end=$((SECONDS + $1))
  shift
  while ! "$@"; do
    [ "$SECONDS" -lt "$end" ] || return 1
    sleep 0.5
  done
}
# wait_until MS COMMAND...: như poll nhưng tính bằng mili giây, thử lại mỗi 0,2 s
wait_until() {
  local end=$(($(now_ms) + $1))
  shift
  while ! "$@"; do
    [ "$(now_ms)" -lt "$end" ] || return 1
    sleep 0.2
  done
}

token() { # USER PASSWORD -> access token; lặng lẽ trả khác 0 khi Keycloak không trả token
  curl -s --connect-timeout 5 --max-time 20 -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{try{const t=JSON.parse(s).access_token;if(!t)process.exit(1);process.stdout.write(t)}catch(e){process.exit(1)}})'
}
auth() { # token mới (sống 300 s; cả lần chạy ngắn hơn nhiều)
  ALICE_T=$(token alice alice-dev) || fail "no access token for alice from $KC (is keycloak up?)"
  OLIVIA_T=$(token olivia olivia-dev) || fail "no access token for olivia from $KC (is keycloak up?)"
  ALICE="Authorization: Bearer $ALICE_T"
  OLIVIA="Authorization: Bearer $OLIVIA_T"
}

# sse MODE EVENT EXPR [ARG...] < FILE: frame là khối kết thúc bằng một dòng trống; khối cuối chưa đủ thì bỏ. MODE=at: in số thứ tự (từ 1) của frame đầu
# tiên có event EVENT mà JSON j của nó thỏa EXPR (a = ARG...), in rỗng khi không có. MODE=names: in tên các event, cách nhau bằng dấu phẩy
sse() {
  node -e '
let s = "";
process.stdin.on("data", d => s += d).on("end", () => {
  const [mode, ev, x, ...a] = process.argv.slice(1);
  const blocks = s.split(/\r?\n\r?\n/);
  blocks.pop();
  const names = [];
  for (let i = 0; i < blocks.length; i++) {
    let e = "message";
    const d = [];
    for (const l of blocks[i].split(/\r?\n/)) {
      if (l.startsWith(":")) continue;
      const k = l.indexOf(":");
      const f = k < 0 ? l : l.slice(0, k);
      let v = k < 0 ? "" : l.slice(k + 1);
      if (v.startsWith(" ")) v = v.slice(1);
      if (f === "event") e = v; else if (f === "data") d.push(v);
    }
    names.push(e);
    if (mode !== "at" || e !== ev) continue;
    let j;
    try { j = JSON.parse(d.join("\n")); } catch (_) { continue; }
    let ok = false;
    try { ok = eval(x); } catch (_) {}
    if (ok) { process.stdout.write(String(i + 1)); return; }
  }
  if (mode === "names") process.stdout.write(names.join(","));
});' "$@"
}
sse_at() { local f=$1; shift; sse at "$@" < "$f"; }
sse_names() { sse names "" "" < "$1"; }

# open_stream NAME TOKEN EVENT SECONDS: luồng nền bằng curl -N; NAME.hdr là đầu trả lời, NAME.out là thân, NAME.err là lỗi của curl. Thêm pid vào PIDS.
open_stream() {
  curl -sS -N --max-time "$4" -D "$1.hdr" -o "$1.out" -H "Authorization: Bearer $2" \
    -H 'Accept: text/event-stream, application/problem+json;q=0.9' "$GW/api/realtime/events/$3/stream" 2> "$1.err" &
  PIDS+=($!)
}
stream_status() { { head -n1 "$1.hdr" 2> /dev/null || true; } | tr -d '\r' | cut -d' ' -f2; }
alive_pids() { local p n=0; for p in "$@"; do ! kill -0 "$p" 2> /dev/null || n=$((n + 1)); done; echo "$n"; }
no_stream_processes() { [ "$(alive_pids "${PIDS[@]}")" = 0 ] && [ -z "$(jobs -rp)" ]; }

log_since() { dk logs --since "$START" "$1" 2>&1; }
cap_lines() { # KIND -> số dòng "stream KIND" của event ngẫu nhiên của lần chạy; chỉ các luồng của olivia mang event này
  log_since "$RT" | grep -c "stream $1 .* event=$CAP_EVENT " || true
}
cap_streams_gone() { local o c; o=$(cap_lines opened); c=$(cap_lines closed); [ "$o" -gt 0 ] && [ "$c" -ge "$o" ]; }

snapshot() { # đọc snapshot ghế qua gateway vào SNAP
  call -H "$ALICE" "$GW/api/inventory/events/$EVENT/seats"
  expect 200 "GET seat snapshot"
  SNAP=$BODY
}
seats_are() { # CHAR SEAT... -> 0 khi snapshot mới cho thấy mọi SEAT đều là CHAR (A trống, H giữ, S bán)
  snapshot
  [ "$(printf '%s' "$SNAP" | json 'a.slice(1).filter(k=>{const [s,r,n]=k.split(":");try{return j.sections.find(x=>x.code===s).rows.find(x=>x.label===r).seats[n-1]!==a[0]}catch(e){return true}}).length' "$@")" = 0 ]
}
# pick COUNT end|start: COUNT ghế AVAILABLE của SNAP, từ cuối (khu và hàng cuối trước) hoặc từ đầu, cách nhau bằng dấu cách; không bao giờ A:1:1
pick() {
  printf '%s' "$SNAP" | json 'const all=[];for(const s of j.sections)for(const r of s.rows)for(let n=1;n<=r.seats.length;n++)if(r.seats[n-1]==="A"&&!(s.code==="A"&&r.label==="1"&&n===1))all.push(s.code+":"+r.label+":"+n);(a[1]==="end"?all.reverse():all).slice(0,Number(a[0])).join(" ")' "$1" "$2"
}
SEEN=""
state_is() { # ID STATE -> 0 khi booking (đọc bằng alice) đang ở STATE; FAIL ngay khi nó đã dừng ở trạng thái cuối khác
  call -H "$ALICE" "$GW/api/bookings/$1"
  expect 200 "GET /api/bookings/$1"
  SEEN=$(printf '%s' "$BODY" | json 'j.state+(j.outcome?"/"+j.outcome:"")+(j.failureCode?" "+j.failureCode:"")')
  local state=${SEEN%% *}
  [ "$state" != "$2" ] || return 0
  case "$state" in
    CONFIRMED | FAILED | EXPIRED | CANCELLED) fail "booking $1 ended as [$SEEN], expected $2" ;;
  esac
  return 1
}

# Dọn dẹp, chạy ở mọi lối ra: kill các luồng nền, hủy booking nếu chưa CANCELLED (test_slow sẽ bị tính tiền sau 15 s và bán ghế), khi lỗi thì chờ
# các luồng của olivia rời server, xóa thư mục tạm, rồi (chỉ khi lỗi) in dòng FAIL cuối cùng.
abandon_booking() {
  local i state
  for i in $(seq 1 20); do
    call -H "$ALICE" "$GW/api/bookings/$BOOKING_ID"
    state=$(printf '%s' "$BODY" | json 'j.state')
    case "$state" in
      CANCELLED | FAILED | EXPIRED) echo "INFO cleanup: booking $BOOKING_ID is $state"; return ;;
      CONFIRMED) echo "INFO cleanup: booking $BOOKING_ID ended CONFIRMED (its seat is sold)"; return ;;
    esac
    call -X POST -H "$ALICE" "$GW/api/bookings/$BOOKING_ID/cancel"
    sleep 1
  done
  echo "INFO cleanup: booking $BOOKING_ID is still [$state] after 20 s"
}
cleanup() {
  local rc=$?
  trap - EXIT ERR INT TERM
  set +eu
  [ "${#PIDS[@]}" = 0 ] || kill "${PIDS[@]}" 2> /dev/null
  if [ "$rc" != 0 ]; then echo "INFO check failed: cleaning up (cancels the booking, waits up to ${SLOT_WAIT_SECONDS}s for the dropped streams)"; fi
  if [ -n "$BOOKING_ID" ] && [ "$BOOKING_DONE" != 1 ]; then abandon_booking; fi
  if [ "$rc" != 0 ] && [ -n "$START" ] && [ -n "$CAP_EVENT" ]; then poll "$SLOT_WAIT_SECONDS" cap_streams_gone; fi
  cd /
  rm -rf "$TMP"
  if [ "$rc" != 0 ]; then echo "FAIL ${FAIL_MSG:-unexpected exit $rc} ($CHECKS checks passed before)"; fi
  exit "$rc"
}
trap cleanup EXIT
trap 'FAIL_MSG="unexpected error at line $LINENO: $(clip "$BASH_COMMAND")"' ERR
trap 'FAIL_MSG="interrupted"; exit 130' INT TERM

for tool in curl node docker; do command -v "$tool" > /dev/null || fail "$tool is not installed"; done
auth
START=$(dk exec "$RT" date -u +%Y-%m-%dT%H:%M:%SZ | tr -d '\r') || fail "cannot run date in container $RT (is the core stack up?)"
[[ $START =~ ^[0-9]{4}-[0-9]{2}-[0-9]{2}T[0-9]{2}:[0-9]{2}:[0-9]{2}Z$ ]] || fail "unexpected start time [$(clip "$START")] from container $RT"

# 1. không token: 401; Accept không thỏa được: 406
realtime_route_up() { call --max-time 5 "$GW/api/realtime/events/$EVENT/stream"; [ "$CODE" = 401 ]; }
poll "$READY_WAIT_SECONDS" realtime_route_up || fail "anonymous GET of the stream through $GW did not answer 401 within ${READY_WAIT_SECONDS}s (last answer $CODE: $(clip "$BODY"))"
call --max-time 5 -H "$ALICE" -H 'Accept: application/xml' "$GW/api/realtime/events/$EVENT/stream"
expect 406 "GET of the stream with Accept: application/xml"
pass "no token 401, Accept application/xml 406 (code $(printf '%s' "$BODY" | json 'j.code'))"
call -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open"
expect 200 "POST open event $EVENT as olivia"

# 2. trần theo người dùng
CAP_EVENT=$(uuid)
for i in $(seq 1 "$CAP"); do open_stream "cap$i" "$OLIVIA_T" "$CAP_EVENT" 40; done
cap_statuses() { local i; for i in $(seq 1 "$CAP"); do printf '%s ' "$(stream_status "cap$i")"; done; }
cap_streams_open() {
  local i
  for i in $(seq 1 "$CAP"); do
    [ "$(stream_status "cap$i")" = 200 ] && [ "$(sse_at "cap$i.out" ready true)" = 1 ] || return 1
  done
}
wait_until 5000 cap_streams_open || fail "the first $CAP streams of olivia are not all 200 with a first frame ready within 5 s (statuses: $(cap_statuses)); does olivia still hold slots from an earlier run? they free about 30 s after a client drops"
call --max-time 5 -H "$OLIVIA" -H 'Accept: text/event-stream, application/problem+json;q=0.9' "$GW/api/realtime/events/$CAP_EVENT/stream"
expect 503 "stream number $((CAP + 1)) of olivia"
expect_code STREAM_CAPACITY "stream number $((CAP + 1)) of olivia"
[ "$(header Retry-After)" = 5 ] || fail "stream number $((CAP + 1)) of olivia should carry Retry-After 5, got [$(clip "$(header Retry-After)")]"
kill "${PIDS[@]}" 2> /dev/null || true
pass "stream cap: the first $CAP streams of olivia 200 with ready, number $((CAP + 1)) 503 STREAM_CAPACITY with Retry-After 5"

# 3. luồng của alice
open_stream alice "$ALICE_T" "$EVENT" 60
alice_ready() { [ "$(stream_status alice)" = 200 ] && [ "$(sse_at alice.out ready 'j.heartbeatSeconds>0')" = 1 ]; }
T_OPEN=$(now_ms)
wait_until 3000 alice_ready || fail "alice's stream is not 200 with a first frame ready within 3 s (status [$(stream_status alice)], frames [$(sse_names alice.out)], err [$(clip "$(cat alice.err)")])"
READY_MS=$(($(now_ms) - T_OPEN))
grep -qi '^content-type: text/event-stream' alice.hdr || fail "alice's stream is not text/event-stream: $(clip "$(grep -i '^content-type' alice.hdr || true)")"
pass "alice's stream: 200 text/event-stream, first frame ready after $READY_MS ms"

# 4. booking test_slow: giữ ghế rồi hủy qua API
snapshot
SEAT=$(pick 1 end)
[[ $SEAT =~ ^[A-Za-z0-9]+:[A-Za-z0-9]+:[0-9]+$ ]] || fail "no AVAILABLE seat in event $EVENT (run docs/runbooks/reset-inventory.md): [$(clip "$SEAT")]"
call -X POST -H "$ALICE" -H 'Content-Type: application/json' -H "Idempotency-Key: $(uuid)" \
  -d "{\"eventId\":\"$EVENT\",\"seats\":[\"$SEAT\"],\"paymentToken\":\"test_slow\"}" "$GW/api/bookings"
expect 202 "POST /api/bookings for seat $SEAT"
BOOKING_ID=$(printf '%s' "$BODY" | json 'j.id')
is_uuid "$BOOKING_ID" || { BOOKING_ID=""; fail "202 without a booking id: $(clip "$BODY")"; }
BOOKINGS=1
T_POST=$(now_ms)
held_seen() { H_IDX=$(sse_at alice.out seats 'j.eventId===a[0]&&j.status==="HELD"&&j.seats.includes(a[1])&&!("reason" in j)' "$EVENT" "$SEAT"); [ -n "$H_IDX" ]; }
wait_until 3000 held_seen || fail "no frame seats HELD for seat $SEAT within 3 s of the booking answer (frames [$(sse_names alice.out)])"
HELD_MS=$(($(now_ms) - T_POST))
pass "frame seats HELD for $SEAT arrived $HELD_MS ms after the booking answer (polled every 0.2 s: an upper bound), frame number $H_IDX"
poll "$PENDING_WAIT_SECONDS" state_is "$BOOKING_ID" PAYMENT_PENDING || fail "booking $BOOKING_ID did not reach PAYMENT_PENDING within ${PENDING_WAIT_SECONDS}s, last seen [$SEEN]"
call -X POST -H "$ALICE" "$GW/api/bookings/$BOOKING_ID/cancel"
expect 200 "POST cancel of $BOOKING_ID in PAYMENT_PENDING"
T_CANCEL=$(now_ms)
released_seen() { R_IDX=$(sse_at alice.out seats 'j.eventId===a[0]&&j.status==="AVAILABLE"&&j.reason==="RELEASED"&&j.seats.includes(a[1])' "$EVENT" "$SEAT"); [ -n "$R_IDX" ]; }
wait_until 5000 released_seen || fail "no frame seats AVAILABLE with reason RELEASED for seat $SEAT within 5 s of the cancel answer (frames [$(sse_names alice.out)])"
T_RELEASED=$(now_ms)
[ "$R_IDX" -gt "$H_IDX" ] || fail "frame AVAILABLE (number $R_IDX) is not after frame HELD (number $H_IDX) for seat $SEAT"
poll "$CANCEL_WAIT_SECONDS" state_is "$BOOKING_ID" CANCELLED || fail "booking $BOOKING_ID did not reach CANCELLED within ${CANCEL_WAIT_SECONDS}s, last seen [$SEEN]"
BOOKING_DONE=1
poll "$RELEASE_WAIT_SECONDS" seats_are A "$SEAT" || fail "seat $SEAT should be AVAILABLE in the snapshot within ${RELEASE_WAIT_SECONDS}s after the cancel"
pass "frame seats AVAILABLE reason RELEASED for $SEAT arrived $((T_RELEASED - T_CANCEL)) ms after the cancel answer, frame number $R_IDX after HELD $H_IDX; booking $BOOKING_ID CANCELLED, seat AVAILABLE in the snapshot"

# 5. heartbeat
ping_seen() { P_IDX=$(sse_at alice.out ping true); [ -n "$P_IDX" ] && [ "$P_IDX" -gt "$R_IDX" ]; }
wait_until $((20000 - ($(now_ms) - T_RELEASED))) ping_seen || fail "no frame ping within 20 s of the last seats frame (frames [$(sse_names alice.out)])"
pass "frame ping number $P_IDX arrived $(($(now_ms) - T_RELEASED)) ms after the last seats frame (heartbeat 15 s)"

# 6. không tiến trình nền nào còn lại
kill "${PIDS[@]}" 2> /dev/null || true
poll 5 no_stream_processes || fail "$(alive_pids "${PIDS[@]}") of ${#PIDS[@]} background curl processes are still alive 5 s after kill, running jobs: $(jobs -rp | wc -l | tr -d ' ')"
pass "no background process left: ${#PIDS[@]} curl streams killed by pid, kill -0 finds none, no running job"

# 7. các luồng của olivia đã rời server
OPENED=$(cap_lines opened)
[ "$OPENED" = "$CAP" ] || fail "the realtime log holds $OPENED lines 'stream opened' for olivia's event $CAP_EVENT, expected exactly $CAP (the refused stream must not open)"
T_GONE=$(now_ms)
poll "$SLOT_WAIT_SECONDS" cap_streams_gone || fail "only $(cap_lines closed) of $CAP streams of olivia left the server within ${SLOT_WAIT_SECONDS}s"
pass "olivia's $CAP streams left the server $((($(now_ms) - T_GONE) / 1000)) s after the last check (log 'stream closed'), so the script can run again at once"

# 8. nhật ký và đầu ra không chứa token; dòng log dài nhất ngắn hơn 2000 ký tự
NEEDLES=(-e "$ALICE_T" -e "$OLIVIA_T" -e eyJ -e Bearer)
FILES_HIT=$({ grep -rlF "${NEEDLES[@]}" . || true; } | wc -l | tr -d ' ')
FILES_BYTES=$(cat ./*.out ./*.hdr ./*.err | wc -c | tr -d ' ')
RT_LOG=$(log_since "$RT")
GW_LOG=$(log_since "$GWC")
RT_HITS=$(printf '%s\n' "$RT_LOG" | grep -cF "${NEEDLES[@]}" || true)
GW_HITS=$(printf '%s\n' "$GW_LOG" | grep -cF "${NEEDLES[@]}" || true)
RT_OPENED=$(printf '%s\n' "$RT_LOG" | grep -c 'stream opened' || true)
[ "$RT_OPENED" -ge $((CAP + 1)) ] || fail "the realtime log since $START holds $RT_OPENED lines 'stream opened', expected at least $((CAP + 1)): the log window does not cover this run"
[ "$FILES_HIT" = 0 ] || fail "$FILES_HIT stream output files contain a token, eyJ or Bearer"
[ "$RT_HITS" = 0 ] || fail "$RT_HITS lines of the realtime log contain a token, eyJ or Bearer"
[ "$GW_HITS" = 0 ] || fail "$GW_HITS lines of the gateway log contain a token, eyJ or Bearer"
RT_LINES=$(printf '%s\n' "$RT_LOG" | wc -l | tr -d ' ')
pass "no token, eyJ or Bearer in $FILES_BYTES bytes of stream output, in $RT_LINES realtime log lines ($RT_OPENED opened) and in the gateway log since $START"
LONGEST=$(dk logs "$RT" 2>&1 | awk '{ if (length($0) > m) m = length($0) } END { print m + 0 }')
[ "$LONGEST" -lt 2000 ] || fail "the longest line of the realtime container log is $LONGEST characters, the limit is 2000"
pass "the longest line of the realtime container log is $LONGEST characters (limit 2000)"

echo "PASS phase 5a realtime ($CHECKS checks, $BOOKINGS booking created and cancelled, ${SECONDS}s)"
