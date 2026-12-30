#!/usr/bin/env bash
# Chạy scripts/verify-phase5b.sh với docker và curl giả (scripts/stub/fake.mjs): không container thật, không mạng, nên kill -9, hangup và hai lần chạy cùng lúc thử được
# mà không giết gì trên stack dev. Mỗi case in một dòng PASS hoặc FAIL; exit 1 nếu có FAIL. Chạy một vài case: bash scripts/test-verify-phase5b-stub.sh clean hup
# Khóa của script nằm trong $TMPDIR (ở đây là thư mục riêng của test) và tên container là stub-notification, nên không chạm khóa của lần chạy thật.
set -uo pipefail
set -m # job nền của bash bỏ qua INT khi không có job control
cd "$(dirname "$0")/.."
T=$(mktemp -d)
trap 'kill $(jobs -p) 2> /dev/null; rm -rf "$T"' EXIT
FAKE=$(cygpath -m "$PWD/scripts/stub/fake.mjs" 2> /dev/null || echo "$PWD/scripts/stub/fake.mjs")
mkdir "$T/bin"
for tool in docker curl; do
  printf '#!/usr/bin/env bash\nexec node -- "%s" %s "$@"\n' "$FAKE" "$tool" > "$T/bin/$tool"
  chmod +x "$T/bin/$tool"
done
export PATH="$T/bin:$PATH" TMPDIR="$T" NOTIFICATION_CONTAINER=stub-notification MSYS_NO_PATHCONV=1
OUT="$T/out.txt"
LOCK="$T/verify-phase5b-$NOTIFICATION_CONTAINER.lock"
DEFAULT_BACKOFF=1s,5s,30s,2m,10m

bad() { echo "FAIL $CASE: $1"; [ ! -s "$OUT" ] || tail -n 4 "$OUT" | sed 's/^/     | /'; kill $(jobs -p) 2> /dev/null; exit 1; }
fresh() { # NAME SMTP [BACKOFF]: một container chạy khỏe, trên mặc định (hoặc trên backoff đã cho, khi .env giả đặt nó)
  FAKE_STATE=$(cygpath -m "$T/state-$1.json" 2> /dev/null || echo "$T/state-$1.json")
  export FAKE_STATE
  rm -rf "$FAKE_STATE" "$FAKE_STATE.events" "$LOCK"
  echo '{"exists":true,"running":true,"core":true,"health":"healthy","backoff":"'"${3:-$DEFAULT_BACKOFF}"'","mode":"NONE","smtp":"'"$2"'","rows":{},"log":[],"bookings":[]}' > "$FAKE_STATE"
}
set_state() { node -e 'const f=process.argv[1],fs=require("fs"),s=JSON.parse(fs.readFileSync(f));Object.assign(s,JSON.parse(process.argv[2]));fs.writeFileSync(f,JSON.stringify(s))' "$FAKE_STATE" "$1"; }
st() { node -e 'const s=JSON.parse(require("fs").readFileSync(process.argv[1])),k=process.argv[2];console.log(k==="synthetic"?Object.values(s.rows).filter((r)=>r.owner==="verify-5b").length:k==="bookings"?s.bookings.length:s[k])' "$FAKE_STATE" "$1"; }
until_event() { # PATTERN [PID]: chờ dòng event, hoặc bỏ cuộc khi script đã chết
  local _
  for _ in $(seq 900); do
    grep -q "$1" "$FAKE_STATE.events" 2> /dev/null && return 0
    [ -z "${2:-}" ] || kill -0 "$2" 2> /dev/null || return 1
    sleep 0.1
  done
  return 1
}
count_events() { local n; n=$(grep -c "$1" "$FAKE_STATE.events" 2> /dev/null) || true; echo "${n:-0}"; }
verify() { bash scripts/verify-phase5b.sh > "$OUT" 2>&1; CODE=$?; }
verify_bg() { bash scripts/verify-phase5b.sh > "${1:-$OUT}" 2>&1 & PID=$!; }
last_line() { tail -n 1 "${1:-$OUT}"; }
on_defaults() {
  [ "$(st backoff)" = "${WANT_BACKOFF:-$DEFAULT_BACKOFF}" ] && [ "$(st mode)" = NONE ] && [ "$(st running)" = true ] && [ "$(st synthetic)" = 0 ] || bad "$1: the container is not running on its defaults (backoff $(st backoff), mode $(st mode), running $(st running), $(st synthetic) synthetic rows)"
}

case_clean() {
  fresh clean ''
  verify
  [ "$CODE" = 0 ] || bad "a clean run exits $CODE"
  [[ $(last_line) == "OK 7 checks, defaults restored"* ]] || bad "the last line is not OK"
  on_defaults "after a clean run"
  [ ! -e "$LOCK" ] || bad "the lock is still there after the run"
}
case_hup() { # E-4: un hangup in check 6 must not end with an OK line
  fresh hup ''
  export FAKE_SLOW=1000
  verify_bg
  until_event 'up end mode=ALWAYS' "$PID" || bad "the script never reached the failure phase"
  kill -HUP "$PID"
  { wait "$PID"; CODE=$?; } 2> /dev/null
  [ "$CODE" = 129 ] || bad "HUP: exit $CODE, expected 129"
  [[ $(last_line) == "FAIL interrupted"* ]] || bad "HUP: the last line is [$(last_line)], expected FAIL interrupted"
  on_defaults "after HUP"
}
case_smtp() { # E-3: un container ngoài mặc định khi script thất bại sớm không được mất địa chỉ SMTP
  fresh smtp mailpit
  node -e 'const f=process.argv[1],fs=require("fs"),s=JSON.parse(fs.readFileSync(f));s.mode="ALWAYS";s.health="starting";fs.writeFileSync(f,JSON.stringify(s))' "$FAKE_STATE"
  verify
  [ "$CODE" = 0 ] || bad "exit $CODE for a run that found the container off its defaults"
  [ "$(st smtp)" = mailpit ] || bad "the container lost its SMTP host: [$(st smtp)] after a run that started on mode ALWAYS"
  on_defaults "after a run that started off its defaults"
}
case_twice() { # E-5: lần chạy thứ hai bị từ chối, lần thứ nhất không bị động tới
  fresh twice ''
  export FAKE_SLOW=500
  verify_bg "$T/first.txt"
  first=$PID
  until_event 'stop begin' "$first" || bad "the first run never reached its first recreate"
  bash scripts/verify-phase5b.sh > "$OUT" 2>&1; second=$?
  [ "$second" != 0 ] || bad "the second run exits 0 while the first one is running"
  grep -q 'FAIL.*another run.*pid '"$first" "$OUT" || bad "the second run does not say that run $first holds the lock"
  { wait "$first"; CODE=$?; } 2> /dev/null
  [ "$CODE" = 0 ] || { cp "$T/first.txt" "$OUT"; bad "the first run exits $CODE"; }
  [[ $(last_line "$T/first.txt") == "OK 7 checks, defaults restored"* ]] || { cp "$T/first.txt" "$OUT"; bad "the first run does not end with OK 7 checks"; }
  [ "$(count_events 'up end')" = 3 ] || bad "the container was recreated $(count_events 'up end') times, expected 3 (checks 5 and 6, then the restore)"
  on_defaults "after both runs"
  [ ! -e "$LOCK" ] || bad "the lock is still there after both runs"
}
case_held() { # một tiến trình còn sống giữ khóa: từ chối rõ ràng, không đụng gì, khóa còn nguyên
  fresh held ''
  sleep 60 &
  holder=$!
  mkdir "$LOCK"
  echo "$holder" > "$LOCK/pid"
  verify
  [ "$CODE" = 1 ] || bad "exit $CODE with the lock held, expected 1"
  grep -q 'FAIL.*pid '"$holder" "$OUT" || bad "the refusal does not name pid $holder"
  [ "$(count_events 'stop begin')" = 0 ] && [ "$(count_events 'up begin')" = 0 ] || bad "a refused run touched the container"
  [ "$(cat "$LOCK/pid")" = "$holder" ] || bad "a refused run removed or changed the lock of another run"
  [ "$(st bookings)" = 0 ] || bad "a refused run sold a seat"
  kill "$holder"
}
case_stale() { # khóa còn lại sau kill -9: pid đã chết, lần chạy sau nhận lại khóa
  fresh stale ''
  sleep 0 &
  dead=$!
  wait "$dead"
  kill -0 "$dead" 2> /dev/null && bad "pid $dead is still alive: the case cannot prove anything"
  mkdir "$LOCK"
  echo "$dead" > "$LOCK/pid"
  verify
  [ "$CODE" = 0 ] || bad "exit $CODE with a stale lock"
  grep -q "^INFO .*lock.*pid $dead" "$OUT" || bad "no INFO line about the stale lock of pid $dead"
  [ ! -e "$LOCK" ] || bad "the lock is still there after the run"
}
case_nopid() { # bị giết giữa mkdir và lúc ghi pid: khóa không có pid là khóa chết
  fresh nopid ''
  mkdir "$LOCK"
  verify
  [ "$CODE" = 0 ] || bad "exit $CODE with a lock that has no pid"
  grep -q '^INFO .*lock' "$OUT" || bad "no INFO line about the lock without a pid"
  [ ! -e "$LOCK" ] || bad "the lock is still there after the run"
}

repaired_first() { # BOOKINGS_BEFORE EVENTS_BEFORE: lần chạy sau tạo lại container trên mặc định TRƯỚC khi bán ghế nào, và nói một dòng
  grep -q '^INFO .*restoring it on its defaults before this run' "$OUT" || bad "no INFO line that the container is restored first"
  [ "$(grep 'up end' "$FAKE_STATE.events" | sed -n "$(($2 + 1))p")" = "up end mode=NONE smtp=[] bookings=$1" ] || bad "the first recreate of the next run is [$(grep 'up end' "$FAKE_STATE.events" | sed -n "$(($2 + 1))p")], expected mode NONE with $1 bookings: the repair came after a sale"
}
case_killstop() { # E-2: kill -9 trong lúc dừng container ở check 5: container tắt, lần sau phải trả lại
  fresh killstop ''
  export FAKE_SLOW=3000
  verify_bg "$T/first.txt"
  first=$PID
  until_event 'stop begin' "$first" || bad "the first run never reached its first recreate"
  kill -9 "$first"
  { wait "$first"; } 2> /dev/null
  until_event 'stop end' || bad "the stop of the killed run never ended"
  [ "$(st running)" = false ] || bad "the case did not leave the container stopped"
  FAKE_SLOW=0
  sold=$(st bookings); recreated=$(count_events 'up end')
  verify
  [ "$CODE" = 0 ] || bad "the run after the kill exits $CODE"
  repaired_first "$sold" "$recreated"
  [[ $(last_line) == "OK 7 checks, defaults restored"* ]] || bad "the last line is not OK 7 checks"
  on_defaults "after the run that followed the kill"
}
case_killalways() { # E-2: kill -9 khi container đang ở fail-mode ALWAYS: lần sau không được bán ghế trên cấu hình hỏng
  fresh killalways ''
  verify_bg "$T/first.txt"
  first=$PID
  until_event 'up end mode=ALWAYS' "$first" || bad "the first run never reached the failure phase"
  kill -9 "$first"
  { wait "$first"; } 2> /dev/null
  [ "$(st mode)" = ALWAYS ] || bad "the case did not leave the container on ALWAYS"
  sold=$(st bookings); recreated=$(count_events 'up end')
  verify
  [ "$CODE" = 0 ] || bad "the run after the kill exits $CODE"
  repaired_first "$sold" "$recreated"
  [[ $(last_line) == "OK 7 checks, defaults restored"* ]] || bad "the last line is not OK 7 checks"
  on_defaults "after the run that followed the kill"
}

case_stackdown() { # FX-1: postgres and kafka are not running: nothing to repair, no wait, one clear line
  fresh stackdown ''
  set_state '{"running":false,"core":false,"health":"starting"}'
  local began=$SECONDS _
  verify_bg
  for _ in $(seq 150); do
    kill -0 "$PID" 2> /dev/null || break
    [ ! -s "$FAKE_STATE.events" ] || { kill -9 "$PID"; bad "the script stopped or recreated the container although postgres and kafka are down"; }
    sleep 0.1
  done
  kill -0 "$PID" 2> /dev/null && { kill -9 "$PID"; bad "still running after 15 s"; }
  { wait "$PID"; CODE=$?; } 2> /dev/null
  [ "$CODE" = 1 ] || bad "exit $CODE, expected 1"
  [[ $(last_line) == "FAIL "*"start the core profile first"* ]] || bad "the last line is [$(last_line)]"
  ! grep -q 'NOT restored\|synthetic rows' "$OUT" || bad "the run reports a repair or a cleanup that did not happen"
  [ $((SECONDS - began)) -lt 10 ] || bad "took $((SECONDS - began)) s to say so"
  [ ! -e "$LOCK" ] || bad "the lock is still there"
}
case_dotenv() { # FX-1: a backoff in .env is the default, not a deviation: no repair, the checks run, the container ends on it
  export FAKE_DOTENV_BACKOFF=2s,2s
  WANT_BACKOFF=2s,2s
  fresh dotenv '' 2s,2s
  verify
  [ "$CODE" = 0 ] || bad "exit $CODE with a backoff set in .env"
  [[ $(last_line) == "OK 7 checks, defaults restored"* ]] || bad "the last line is not OK 7 checks"
  ! grep -q 'restoring it on its defaults' "$OUT" || bad "the run took the .env backoff for a deviation and recreated the container first"
  [ "$(count_events 'up end')" = 3 ] || bad "the container was recreated $(count_events 'up end') times, expected 3 (checks 5 and 6, then the restore)"
  on_defaults "after a run with a backoff in .env"
}
case_restorefail() { # FX-1: a restore that fails at the start is not tried again by the cleanup
  fresh restorefail ''
  set_state '{"running":false}'
  export FAKE_UP_FAIL=1
  verify
  [ "$CODE" = 1 ] || bad "exit $CODE, expected 1"
  [ "$(count_events 'up begin')" = 1 ] || bad "the restore was tried $(count_events 'up begin') times, expected 1"
  [[ $(last_line) == "FAIL "*"could not be restored"* ]] || bad "the last line is [$(last_line)]"
  [ ! -e "$LOCK" ] || bad "the lock is still there"
}
case_interrupted_restore() { # a signal during the restore of the start still restores in the cleanup
  fresh interrupted_restore ''
  set_state '{"running":false}'
  export FAKE_SLOW=1500
  verify_bg
  until_event 'up begin' "$PID" || bad "the script never began the restore"
  kill -TERM "$PID"
  { wait "$PID"; CODE=$?; } 2> /dev/null
  [ "$CODE" = 130 ] || bad "exit $CODE, expected 130"
  [ "$(count_events 'up end')" = 2 ] || bad "the container was recreated $(count_events 'up end') times, expected 2 (the interrupted one and the cleanup's)"
  on_defaults "after a signal during the restore"
}

case_notmp() { # TMPDIR does not exist: the lock directory is made, and no lock "of a run that is gone" is claimed
  fresh notmp ''
  export TMPDIR="$T/absent/deeper"
  verify
  [ "$CODE" = 0 ] || bad "exit $CODE with a TMPDIR that does not exist"
  ! grep -q 'removing' "$OUT" || bad "the run claims to remove the lock of a run that is gone, and there was none"
  [[ $(last_line) == "OK 7 checks, defaults restored"* ]] || bad "the last line is not OK 7 checks"
  [ ! -e "$TMPDIR/verify-phase5b-$NOTIFICATION_CONTAINER.lock" ] || bad "the lock is still there after the run"
}
case_notmpbad() { # TMPDIR cannot be made (a file is in the way): one FAIL line that names it, nothing about a dead lock
  fresh notmpbad ''
  : > "$T/afile"
  export TMPDIR="$T/afile/sub"
  verify
  [ "$CODE" = 1 ] || bad "exit $CODE with a TMPDIR that cannot be made, expected 1"
  [ "$(grep -c '' "$OUT")" = 1 ] || bad "expected one line of output, got $(grep -c '' "$OUT")"
  [[ $(last_line) == "FAIL "*"afile/sub"*"TMPDIR"* ]] || bad "the line is [$(last_line)]"
  [ "$(count_events 'stop begin')" = 0 ] || bad "the container was touched"
}

CASES=("$@")
[ "${#CASES[@]}" -gt 0 ] || CASES=(clean hup smtp twice held stale nopid killstop killalways stackdown dotenv restorefail interrupted_restore notmp notmpbad)
FAILED=0
for CASE in "${CASES[@]}"; do
  if (CASE=$CASE; "case_$CASE"); then echo "PASS $CASE"; else FAILED=1; fi
done
exit "$FAILED"
