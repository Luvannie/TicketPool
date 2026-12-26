#!/usr/bin/env bash
# Kiểm giai đoạn 4b-1 end-to-end qua Kafka thật trong Compose: gửi lệnh bằng console producer, đọc payment.replies
# và payment.commands.DLT, kiểm bảng payment bằng psql, kiểm /actuator/health. Mỗi lần chạy dùng bookingId mới nên chạy lại được.
# Không kiểm: token test_random (ngẫu nhiên) và các bảng idempotency đã có test tích hợp từng dòng (PaymentServiceTest).
# Cổng host của payment mặc định 8083; đổi bằng PAYMENT_HOST_PORT khi cổng bị chiếm (cùng biến được compose.yaml đọc).
set -euo pipefail
cd "$(dirname "$0")/.."
PAYMENT=http://localhost:${PAYMENT_HOST_PORT:-8083}
# env MSYS_NO_PATHCONV=1: Git Bash trên Windows đổi /opt/... thành đường dẫn Windows; chỉ tắt cho docker, vì curl cần /dev/null được dịch
COMPOSE="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml"
KAFKA_BIN="$COMPOSE exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin"
BROKER=localhost:19092
PSQL="$COMPOSE exec -T postgres psql -U postgres -d payment -At"
SLOW_WAIT_SECONDS=${SLOW_WAIT_SECONDS:-30}
SETTLE_SECONDS=${SETTLE_SECONDS:-5}

fail() { echo "FAIL $1"; exit 1; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }

envelope() { # type bookingId payloadJson
  node -e 'const [type,key,payload]=process.argv.slice(1);console.log(JSON.stringify({messageId:crypto.randomUUID(),type,key,occurredAt:new Date().toISOString(),traceId:"verify4b1",payload:JSON.parse(payload)}))' "$@"
}
charge() { # bookingId amountMinor currency token -> một dòng key#envelope
  printf '%s#%s\n' "$1" "$(envelope ChargePayment "$1" "{\"bookingId\":\"$1\",\"amountMinor\":$2,\"currency\":\"$3\",\"paymentToken\":\"$4\"}")"
}
refund() { # bookingId -> một dòng key#envelope
  printf '%s#%s\n' "$1" "$(envelope RefundPayment "$1" "{\"bookingId\":\"$1\",\"reason\":\"verify\"}")"
}
send() { # đọc các dòng key#envelope từ stdin, gửi trong MỘT lần chạy producer (thứ tự cùng key được giữ)
  $KAFKA_BIN/kafka-console-producer.sh --bootstrap-server $BROKER --topic payment.commands \
    --property parse.key=true --property key.separator='#' >/dev/null
}
read_topic() { # topic -> mỗi dòng "key<TAB>envelopeJson", từ đầu topic
  $KAFKA_BIN/kafka-console-consumer.sh --bootstrap-server $BROKER --topic "$1" \
    --from-beginning --timeout-ms 6000 --property print.key=true 2>/dev/null | tr -d '\r'
}
# replies_of bookingId -> "Type[:code]" mỗi dòng một trả lời, theo thứ tự trong topic, từ bản đọc $REPLIES
replies_of() {
  printf '%s\n' "$REPLIES" | awk -F'\t' -v k="$1" '$1==k{print $2}' \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{for(const l of s.split("\n").filter(Boolean)){const e=JSON.parse(l);console.log(e.type+(e.payload.code?":"+e.payload.code:""))}})'
}
# refs_of bookingId -> các paymentRef khác nhau (khác null) trong trả lời của booking, mỗi dòng một giá trị
refs_of() {
  printf '%s\n' "$REPLIES" | awk -F'\t' -v k="$1" '$1==k{print $2}' \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const r=new Set();for(const l of s.split("\n").filter(Boolean)){const p=JSON.parse(l).payload;if(p.paymentRef)r.add(p.paymentRef)}console.log([...r].join("\n"))})'
}
joined() { tr '\n' ' ' | sed 's/ $//'; }
expect_replies() { # bookingId "Type Type:code ..."
  [ "$(replies_of "$1" | joined)" = "$2" ] || fail "booking $1 expected replies [$2], got [$(replies_of "$1" | joined)]"
}
dlt_end() { $KAFKA_BIN/kafka-get-offsets.sh --bootstrap-server $BROKER --topic payment.commands.DLT | awk -F: '{n+=$3} END{print n+0}'; }
status_of() { $PSQL -c "select status from payment where booking_id='$1'"; }

[ "$(curl -s -o /dev/null -w '%{http_code}' $PAYMENT/actuator/health)" = 200 ] || fail "payment /actuator/health should answer 200 on $PAYMENT"
[ "$(curl -s -o /dev/null -w '%{http_code}' $PAYMENT/payments)" = 403 ] || fail "every other path should be denied with 403"

DLT0=$(dlt_end)
A=$(uuid); B=$(uuid); C=$(uuid); D=$(uuid); E=$(uuid); F=$(uuid); G=$(uuid); H=$(uuid); I=$(uuid)
{
  # A: vòng đời đầy đủ: tính tiền, gửi lại, hoàn tiền, hoàn tiền lại, rồi tính tiền muộn
  charge "$A" 2500 USD test_ok; charge "$A" 2500 USD test_ok; refund "$A"; refund "$A"; charge "$A" 2500 USD test_ok
  # B: thẻ bị từ chối, gửi lại vẫn bị từ chối, hoàn tiền một khoản chưa từng tính là thành công không kèm paymentRef
  charge "$B" 2500 USD test_declined; charge "$B" 2500 USD test_ok; refund "$B"
  # C: token lạ; D: số tiền âm không được phản chiếu lại
  charge "$C" 2500 USD tok_made_up
  charge "$D" -123456789 USD test_ok
  # E: hoàn tiền bị từ chối, tiền vẫn ở trạng thái CHARGED
  charge "$E" 2500 USD test_refund_fails; refund "$E"
  # F: hoàn tiền trước khi tính tiền để lại bia mộ, lệnh tính tiền đến sau bị PAYMENT_VOIDED
  refund "$F"; charge "$F" 2500 USD test_ok
  # G: cùng booking nhưng khác số tiền
  charge "$G" 2500 USD test_ok; charge "$G" 2600 USD test_ok
  # H: test_slow, chưa có trả lời cho đến khi PaymentCompleter hoàn tất; I: test_slow rồi hoàn tiền khi còn PENDING
  charge "$H" 2500 USD test_slow
  charge "$I" 2500 USD test_slow; refund "$I"
} | send
sleep "$SETTLE_SECONDS"
# H còn PENDING và chưa có dòng outbox nào: kiểm bằng psql NGAY, trước lần đọc Kafka chậm, để không đua với độ trễ 15 s của test_slow
[ "$(status_of "$H")" = PENDING ] || fail "booking H should be PENDING right after a test_slow charge, got $(status_of "$H")"
[ "$($PSQL -c "select count(*) from outbox where message_key='$H'")" = 0 ] || fail "booking H must have no reply before the completer runs"
REPLIES=$(read_topic payment.replies)

expect_replies "$A" "PaymentSucceeded PaymentSucceeded PaymentRefunded PaymentRefunded PaymentFailed:PAYMENT_VOIDED"
[ "$(refs_of "$A" | wc -l | tr -d ' ')" = 1 ] || fail "booking A should carry one single paymentRef in every reply, got: $(refs_of "$A" | joined)"
[ "$(status_of "$A")" = REFUNDED ] || fail "booking A should end REFUNDED, got $(status_of "$A")"
expect_replies "$B" "PaymentFailed:CARD_DECLINED PaymentFailed:CARD_DECLINED PaymentRefunded"
[ -z "$(refs_of "$B")" ] || fail "booking B was never charged, so no reply may carry a paymentRef"
[ "$(status_of "$B")" = DECLINED ] || fail "booking B should end DECLINED"
expect_replies "$C" "PaymentFailed:INVALID_PAYMENT_TOKEN"
expect_replies "$D" "PaymentFailed:INVALID_PAYMENT_REQUEST"
printf '%s\n' "$REPLIES" | awk -F'\t' -v k="$D" '$1==k' | grep -q 123456789 && fail "the INVALID_PAYMENT_REQUEST reply must not echo the amount"
[ -z "$(status_of "$D")" ] || fail "an invalid request must not create a payment row"
expect_replies "$E" "PaymentSucceeded RefundFailed:REFUND_REJECTED"
[ "$(status_of "$E")" = CHARGED ] || fail "booking E should stay CHARGED after a rejected refund"
expect_replies "$F" "PaymentRefunded PaymentFailed:PAYMENT_VOIDED"
[ "$(status_of "$F")" = VOIDED ] || fail "booking F should end VOIDED"
expect_replies "$G" "PaymentSucceeded PaymentFailed:PAYMENT_ID_REUSED"
expect_replies "$I" "PaymentRefunded"
[ "$(status_of "$I")" = VOIDED ] || fail "booking I should be VOIDED by the refund while PENDING"
[ "$(dlt_end)" = "$DLT0" ] || fail "business outcomes must not reach the DLT (end offset $DLT0 -> $(dlt_end))"

# H: chờ PaymentCompleter (@Scheduled) hoàn tất, không ai gửi thêm lệnh nào
for _ in $(seq 1 "$SLOW_WAIT_SECONDS"); do
  [ "$(status_of "$H")" = CHARGED ] && break
  sleep 1
done
[ "$(status_of "$H")" = CHARGED ] || fail "the completer did not charge booking H within ${SLOW_WAIT_SECONDS}s"
sleep "$SETTLE_SECONDS"
REPLIES=$(read_topic payment.replies)
expect_replies "$H" "PaymentSucceeded"
expect_replies "$I" "PaymentRefunded"
[ "$(status_of "$I")" = VOIDED ] || fail "the completer must never charge booking I after its refund"

# J: lệnh không hiểu được đi thẳng vào DLT, không trả lời, không chặn lệnh sau
J=$(uuid); K=$(uuid)
{
  printf '%s#%s\n' "$J" "$(envelope ChargePayment "$J" '{"amountMinor":2500,"currency":"USD"}')"
  charge "$K" 2500 USD test_ok
} | send
sleep "$SETTLE_SECONDS"
REPLIES=$(read_topic payment.replies)
expect_replies "$K" "PaymentSucceeded"
expect_replies "$J" ""
[ "$(dlt_end)" = $((DLT0 + 1)) ] || fail "the command without a bookingId should add exactly one DLT record (end offset $DLT0 -> $(dlt_end))"

echo "PASS phase 4b-1 payment"
