#!/usr/bin/env bash
# Ngắt scripts/verify-phase5b.sh giữa pha hỏng (container đang ở fail-mode ALWAYS) và kiểm lối ra: mã thoát 130 (HUP: 129), container notification healthy
# với backoff và fail-mode mặc định, không còn dòng verify-5b. Chạy với TERM rồi INT, hoặc chỉ tín hiệu được nêu (TERM, INT, HUP, KILL). Mỗi tín hiệu bán một hoặc hai ghế.
# KILL (kill -9, mã 137) giết script đúng lúc nó dừng container ở check 5, nên không có lối ra nào chạy: test đòi container còn tắt hoặc còn ngoài mặc định, rồi chạy
# script LẦN NỮA và đòi nó trả lại container (một dòng INFO) và exit 0. Lần đó bán thêm hai ghế. Nếu cú giết đến sớm hoặc muộn quá và không để lại gì để trả thì test thất bại: chạy lại.
set -euo pipefail
set -m # job nền của bash bỏ qua INT khi không có job control, khi đó INT không chứng minh gì
cd "$(dirname "$0")/.."
BOX=ticketpool-notification-1
box_env() { docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' "$BOX" 2> /dev/null | tr -d '\r' | sed -n "s/^$1=//p"; }
box_state() { docker inspect -f "$1" "$BOX" 2> /dev/null | tr -d '\r' || true; }
OUT=$(mktemp)
trap 'rm -f "$OUT"' EXIT
bad() { echo "FAIL $1"; exit 1; }

for signal in "${@:-TERM INT}"; do for s in $signal; do
  bash scripts/verify-phase5b.sh > "$OUT" 2>&1 &
  pid=$!
  if [ "$s" = KILL ]; then
    until [ "$(box_state '{{.State.Running}}')" = false ]; do
      kill -0 "$pid" 2> /dev/null || { cat "$OUT"; bad "the script ended before it stopped the container"; }
      sleep 0.1
    done
  else
    until [ "$(box_env NOTIFICATION_MAIL_FAIL_MODE || true)" = ALWAYS ]; do
      kill -0 "$pid" 2> /dev/null || { cat "$OUT"; bad "the script ended before the failure phase"; }
      sleep 0.3
    done
  fi
  kill -"$s" "$pid"
  code=0
  wait "$pid" 2> /dev/null || code=$?
  tail -n 2 "$OUT"
  want=130
  [ "$s" != HUP ] || want=129
  [ "$s" != KILL ] || want=137
  [ "$code" = "$want" ] || bad "$s: exit $code, expected $want"
  if [ "$s" = KILL ]; then
    sleep 8 # compose stop (and an up, if the kill came after it) is a child of the killed script and finishes on its own
    if [ "$(box_state '{{.State.Running}}')" = true ] && [ "$(box_env NOTIFICATION_DELIVERY_BACKOFF)" = 1s,5s,30s,2m,10m ] && [ "$(box_env NOTIFICATION_MAIL_FAIL_MODE)" = NONE ]; then
      bad "KILL: the kill left the container running on its defaults, so it proves nothing: run again"
    fi
    echo "kill -9 left $BOX running=$(box_state '{{.State.Running}}'), backoff $(box_env NOTIFICATION_DELIVERY_BACKOFF); running the script again"
    bash scripts/verify-phase5b.sh > "$OUT" 2>&1 || { cat "$OUT"; bad "KILL: the run after the kill did not exit 0"; }
    tail -n 2 "$OUT"
    grep -q '^INFO .*restoring it on its defaults before this run' "$OUT" || bad "KILL: the run after the kill did not say that it restored the container first"
    grep -q '^OK 7 checks' "$OUT" || bad "KILL: the run after the kill did not end with OK 7 checks"
  else
    grep -q '^FAIL interrupted' "$OUT" || bad "$s: the last line does not say interrupted"
  fi
  [ "$(box_env NOTIFICATION_DELIVERY_BACKOFF)" = 1s,5s,30s,2m,10m ] || bad "$s: backoff is not the default"
  [ "$(box_env NOTIFICATION_MAIL_FAIL_MODE)" = NONE ] || bad "$s: fail mode is not the default"
  [ "$(box_state '{{.State.Health.Status}}')" = healthy ] || bad "$s: the container is not healthy"
  left=$(env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres \
    psql -U postgres -d notify -At -c "select count(*) from notification where owner = 'verify-5b'" | tr -d '\r')
  [ "$left" = 0 ] || bad "$s: $left synthetic rows left"
  where="in the failure phase"
  [ "$s" != KILL ] || where="during the first stop"
  echo "PASS $s $where: exit $want, $BOX healthy on its defaults, no synthetic row left"
done; done
