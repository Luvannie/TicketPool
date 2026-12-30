#!/usr/bin/env bash
# Ngắt scripts/verify-phase5b.sh giữa pha hỏng (container đang ở fail-mode ALWAYS) và kiểm lối ra: mã thoát 130 (HUP: 129), container notification healthy
# với backoff và fail-mode mặc định, không còn dòng verify-5b. Chạy với TERM rồi INT, hoặc chỉ tín hiệu được nêu (TERM, INT, HUP). Mỗi tín hiệu bán một hoặc hai ghế.
set -euo pipefail
set -m # job nền của bash bỏ qua INT khi không có job control, khi đó INT không chứng minh gì
cd "$(dirname "$0")/.."
BOX=ticketpool-notification-1
box_env() { docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' "$BOX" 2> /dev/null | tr -d '\r' | sed -n "s/^$1=//p"; }
OUT=$(mktemp)
trap 'rm -f "$OUT"' EXIT
bad() { echo "FAIL $1"; exit 1; }

for signal in "${@:-TERM INT}"; do for s in $signal; do
  bash scripts/verify-phase5b.sh > "$OUT" 2>&1 &
  pid=$!
  until [ "$(box_env NOTIFICATION_MAIL_FAIL_MODE || true)" = ALWAYS ]; do
    kill -0 "$pid" 2> /dev/null || { cat "$OUT"; bad "the script ended before the failure phase"; }
    sleep 0.3
  done
  kill -"$s" "$pid"
  code=0
  wait "$pid" 2> /dev/null || code=$?
  tail -n 2 "$OUT"
  want=130
  [ "$s" != HUP ] || want=129
  [ "$code" = "$want" ] || bad "$s: exit $code, expected $want"
  grep -q '^FAIL interrupted' "$OUT" || bad "$s: the last line does not say interrupted"
  [ "$(box_env NOTIFICATION_DELIVERY_BACKOFF)" = 1s,5s,30s,2m,10m ] || bad "$s: backoff is not the default"
  [ "$(box_env NOTIFICATION_MAIL_FAIL_MODE)" = NONE ] || bad "$s: fail mode is not the default"
  [ "$(docker inspect -f '{{.State.Health.Status}}' "$BOX")" = healthy ] || bad "$s: the container is not healthy"
  left=$(env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres \
    psql -U postgres -d notify -At -c "select count(*) from notification where owner = 'verify-5b'" | tr -d '\r')
  [ "$left" = 0 ] || bad "$s: $left synthetic rows left"
  echo "PASS $s in the failure phase: exit $want, $BOX healthy on its defaults, no synthetic row left"
done; done
