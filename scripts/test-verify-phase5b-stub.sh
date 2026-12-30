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
DEFAULT_BACKOFF=1s,5s,30s,2m,10m

bad() { echo "FAIL $CASE: $1"; [ ! -s "$OUT" ] || tail -n 4 "$OUT" | sed 's/^/     | /'; kill $(jobs -p) 2> /dev/null; exit 1; }
fresh() { # NAME SMTP: một container chạy khỏe, trên mặc định
  FAKE_STATE=$(cygpath -m "$T/state-$1.json" 2> /dev/null || echo "$T/state-$1.json")
  export FAKE_STATE
  rm -f "$FAKE_STATE" "$FAKE_STATE.events"
  echo '{"exists":true,"running":true,"health":"healthy","backoff":"'$DEFAULT_BACKOFF'","mode":"NONE","smtp":"'"$2"'","rows":{},"log":[],"bookings":[]}' > "$FAKE_STATE"
}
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
count_events() { grep -c "$1" "$FAKE_STATE.events" 2> /dev/null || true; }
verify() { bash scripts/verify-phase5b.sh > "$OUT" 2>&1; CODE=$?; }
verify_bg() { bash scripts/verify-phase5b.sh > "${1:-$OUT}" 2>&1 & PID=$!; }
last_line() { tail -n 1 "${1:-$OUT}"; }
on_defaults() {
  [ "$(st backoff)" = "$DEFAULT_BACKOFF" ] && [ "$(st mode)" = NONE ] && [ "$(st running)" = true ] && [ "$(st synthetic)" = 0 ] || bad "$1: the container is not running on its defaults (backoff $(st backoff), mode $(st mode), running $(st running), $(st synthetic) synthetic rows)"
}

case_clean() {
  fresh clean ''
  verify
  [ "$CODE" = 0 ] || bad "a clean run exits $CODE"
  [[ $(last_line) == "OK 7 checks, defaults restored"* ]] || bad "the last line is not OK"
  on_defaults "after a clean run"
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
  [ "$(st smtp)" = mailpit ] || bad "the container lost its SMTP host: [$(st smtp)] after a run that started on mode ALWAYS"
  on_defaults "after a run that started off its defaults"
}

CASES=("$@")
[ "${#CASES[@]}" -gt 0 ] || CASES=(clean hup smtp)
FAILED=0
for CASE in "${CASES[@]}"; do
  if (CASE=$CASE; "case_$CASE"); then echo "PASS $CASE"; else FAILED=1; fi
done
exit "$FAILED"
