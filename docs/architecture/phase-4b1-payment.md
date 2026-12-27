# Giai đoạn 4b-1: payment service

Mục tiêu: service `payment` nhận lệnh `ChargePayment`, `RefundPayment` qua Kafka và trả lời **đúng một lần**, idempotent theo `bookingId`, kể cả khi lệnh bị giao lại, đến sai thứ tự (hoàn tiền trước tính tiền) hoặc hai lệnh cùng booking đến đồng thời. Kết quả do `paymentToken` quyết định, không có bộ xử lý thẻ thật. Lúc viết trang này booking (4b-2) chưa tồn tại (nay đã có, xem [phase-4b2-booking.md](phase-4b2-booking.md)): lệnh trong test và trong `scripts/verify-phase4b1.sh` do script gửi tay. Hợp đồng ở docs/adr/0006 và docs/adr/0008; lệch so với kế hoạch và số đo thật ở docs/adr/0009.

Các sơ đồ vẽ tay từ mã và cấu hình đã đọc. Chúng **chưa được render thử** (không có mermaid-cli); nhãn đặt trong dấu nháy để tránh ký tự làm hỏng cú pháp.

## Vị trí trong hệ thống

```mermaid
flowchart LR
  booking["Booking: giai đoạn 4b-2 (đã xong)"]:::later -- "payment.commands" --> k[("Kafka")]
  k -- "commands" --> pay["payment :8083"]
  pay -- "replies" --> k
  k -. "replies" .-> booking
  pay --> pg[("Postgres payment:<br/>payment, outbox, processed_messages")]
  classDef later stroke-dasharray: 5 5,color:#888
```

| Topic | Key | Partition | Ai ghi | Ai đọc |
|---|---|---|---|---|
| payment.commands | bookingId | 3 | booking (4b-2) | payment, group `payment` |
| payment.replies | bookingId | 3 | payment | booking (4b-2) |
| payment.commands.DLT | key gốc (bản thu gọn cắt còn 100 ký tự) | 1 | spring-kafka | không ai, đọc tay |

Lệnh: `ChargePayment{bookingId, amountMinor, currency, paymentToken?}`, `RefundPayment{bookingId, reason?}`. Trả lời (đúng một cho mỗi lệnh đã xử lý xong; ba ngoại lệ: Charge gặp dòng `PENDING` chưa có trả lời lúc này, completer trả khi đến hạn; Charge `test_slow` mà Refund làm `VOIDED` trước khi hoàn tất không bao giờ nhận trả lời của Charge, chỉ Refund nhận `PaymentRefunded` (ADR 0008 mục 4); lệnh hỏng sang DLT không có trả lời): `PaymentSucceeded{paymentRef}`, `PaymentFailed{code, message}`, `PaymentRefunded{paymentRef?}`, `RefundFailed{code, message}`; mọi trả lời mang `traceId` của lệnh. Mã lỗi: `CARD_DECLINED`, `INVALID_PAYMENT_TOKEN`, `INVALID_PAYMENT_REQUEST`, `PAYMENT_VOIDED`, `PAYMENT_ID_REUSED`, `REFUND_REJECTED`.

| paymentToken | Kết quả |
|---|---|
| bỏ trống, `test_ok` | tính tiền ngay, `PaymentSucceeded` |
| `test_declined` | `PaymentFailed` `CARD_DECLINED` |
| `test_slow` | dòng `PENDING`, hoàn tất sau `payment.slow-latency` (mặc định 15 s) bởi `PaymentCompleter` |
| `test_refund_fails` | tính tiền được, nhưng hoàn tiền trả `RefundFailed` `REFUND_REJECTED` |
| `test_random` | từ chối với xác suất `payment.random-failure-rate` (0,3) |
| token khác (tối đa 50 ký tự) | `PaymentFailed` `INVALID_PAYMENT_TOKEN` |

## Một lệnh Charge đi qua hệ thống

```mermaid
sequenceDiagram
  participant K as "Kafka commands"
  participant H as "PaymentCommandHandler"
  participant S as "PaymentService"
  participant DB as "Postgres"
  participant C as "PaymentCompleter"
  participant R as "OutboxRelay"
  participant KR as "Kafka replies"
  K->>H: "ChargePayment, key là bookingId"
  H->>DB: "BEGIN, INSERT processed_messages ON CONFLICT DO NOTHING"
  alt "đã có, tức là giao lại"
    H->>DB: "COMMIT, bỏ qua, không trả lời lần hai"
  else "lần đầu"
    H->>S: "charge(request)"
    S->>DB: "INSERT payment PENDING ON CONFLICT DO NOTHING, rồi SELECT FOR UPDATE"
    alt "test_ok, test_declined hoặc token lạ"
      S->>DB: "UPDATE CHARGED hoặc DECLINED"
      H->>DB: "INSERT outbox PaymentSucceeded hoặc PaymentFailed, COMMIT"
    else "test_slow"
      H->>DB: "COMMIT, chưa có trả lời"
      loop "mỗi 500 ms"
        C->>DB: "SELECT PENDING đã đến hạn FOR UPDATE"
      end
      C->>DB: "UPDATE CHARGED, INSERT outbox PaymentSucceeded, COMMIT"
    end
  end
  R->>DB: "đọc outbox chưa gửi"
  R->>KR: "PaymentSucceeded hoặc PaymentFailed"
```

## Vòng đời một dòng payment

```mermaid
stateDiagram-v2
  [*] --> CHARGED: "Charge, token duyệt, độ trễ 0"
  [*] --> DECLINED: "Charge, token bị từ chối"
  [*] --> PENDING: "Charge test_slow"
  [*] --> VOIDED: "Refund đến trước Charge (bia mộ)"
  PENDING --> CHARGED: "completer, đến hạn"
  PENDING --> DECLINED: "completer, quyết định từ chối"
  PENDING --> VOIDED: "Refund khi còn PENDING"
  CHARGED --> REFUNDED: "Refund"
```

Nhánh còn lại: Charge gặp `VOIDED` hoặc `REFUNDED` trả `PAYMENT_VOIDED`; Charge khác số tiền hoặc tiền tệ trả `PAYMENT_ID_REUSED` (kiểm trước mọi trạng thái); Refund gặp `REFUNDED` trả lại `paymentRef` đã lưu, gặp `DECLINED` hoặc `VOIDED` trả `PaymentRefunded` không kèm ref; `test_refund_fails` giữ `CHARGED` và trả `RefundFailed`.

## Vì sao đúng một lần và vì sao không tính tiền hai lần

- **Hai lệnh cùng booking đồng thời:** cả hai chèn `ON CONFLICT DO NOTHING` rồi `SELECT ... FOR UPDATE` cùng một dòng, nên tuần tự hóa tại dòng; kết quả giống nhau, một `paymentRef` (`PaymentConcurrencyTest`, 25 vòng, Postgres thật).
- **Refund trong lúc completer chạy:** cả hai khóa cùng dòng; completer chỉ chọn dòng còn `status = PENDING`, nên dòng đã `VOIDED` không bao giờ bị tính tiền (đã đo: bỏ điều kiện đó làm đỏ `PaymentCompleterTest`). Test đó chạy tuần tự (Refund xong rồi mới chạy completer), nên việc loại trừ lẫn nhau khi hai giao dịch thật sự chạy đua là suy ra từ khóa dòng, chưa có test chạy đua cho cặp này.
- **Lỗi nghiệp vụ là trả lời đã commit**, không bao giờ vào DLT; lỗi kỹ thuật rollback cả inbox, dòng payment và outbox rồi thử lại (tối đa 3 lần cách nhau 1 giây, cấu hình dùng chung với seat-inventory trong `libs/messaging`), hết thì `payment.commands.DLT`. Nếu chính bản ghi DLT vượt `max.request.size` (lệnh sát 1 MiB cộng header lỗi), thư viện đẩy bản thu gọn (key cắt 100 ký tự, 500 ký tự đầu của value, header chính, không có stack trace) khi và chỉ khi lỗi đẩy là `RecordTooLargeException` (`DegradingDeadLetterRecoverer`, ADR 0009 mục Task 5b).
- **Một dòng hỏng không chặn các dòng sau:** mỗi dòng đến hạn chạy trong savepoint riêng của transaction nhịp; dòng ném lỗi bị hoàn tác riêng, ghi ERROR (loại exception và thông báo cắt 200 ký tự) và bị lùi `complete_at` thêm `payment.completer.retry-delay` (mặc định 60 s, đồng hồ Postgres), các dòng khỏe trong cùng nhịp vẫn hoàn tất (`PaymentCompleterIsolationTest`).
- Mỗi bản ghi vào `payment.commands.DLT` để lại đúng một dòng WARN trong log của payment (toạ độ, khóa cắt 100 ký tự, loại và thông báo exception cắt 200 ký tự, không bao giờ giá trị).
- Giờ chỉ lấy từ Postgres (`now()`); đầu vào Postgres không chứa được bị chặn **trước** khi chạm DB (token quá 50 ký tự, ký tự điều khiển, `traceId` khổng lồ), vì một dòng outbox không gửi được sẽ chặn cả relay.

## Giới hạn đã biết

- Không có bộ xử lý thẻ thật; không có xác thực trên Kafka (payment không có JWT, chỉ `/actuator/health` mở).
- Khóa inbox là `(message_id, consumer)`: dùng lại `messageId` cho booking khác bị bỏ qua không trả lời (ADR 0006, có test ghi lại).
- `amountMinor` không phải số nguyên (10.5, 1e3, 10.0, "100", true, [1], ngoài phạm vi long) hoặc `ChargePayment` có trường sai kiểu mà `bookingId` đọc được: `PaymentFailed` `INVALID_PAYMENT_REQUEST`, không tạo dòng, không sang DLT (sửa sau review đối kháng, ADR 0009). Chỉ `bookingId` thiếu hoặc sai, JSON hỏng và type lạ là thông điệp hỏng: sang DLT, không trả lời. `reason` của Refund và `traceId` của bao thư nhận mọi kiểu JSON (object và mảng thành chuỗi JSON cắt 100 ký tự), không còn làm hỏng lệnh. Một dòng outbox không gửi được vẫn chặn relay (không có DLQ cho outbox).
- `traceId` bị cắt còn 100 ký tự ở `OutboxWriter` (thư viện) nhưng ký tự điều khiển chỉ bị bỏ ở payment: một NUL trong `traceId` của lệnh seat-inventory nhiều khả năng làm cast `jsonb` thất bại và lệnh sang DLT không có trả lời (suy ra, chưa chạy). Facts của seat-inventory ghi `traceId` null.
- Bản DLT thu gọn chỉ kích hoạt khi lỗi đẩy là `RecordTooLargeException`; đường broker từ chối bất đồng bộ chưa chạy (ADR 0009 mục Task 5b).
- Một completer duy nhất mỗi instance (hai instance và `listener.concurrency` lớn hơn 1 chưa được thử); `FOR UPDATE` thường (ADR 0008 chỉ nói `FOR UPDATE`, không nói `SKIP LOCKED`; kế hoạch chọn không `SKIP LOCKED`): nhiều instance sẽ chờ nhau, không tính tiền hai lần (suy ra từ khóa dòng, chưa chạy nhiều instance). Throughput của completer và relay chưa đo.

## Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md)

- 90 test của module payment, 62 của libs/messaging và 101 của seat-inventory (số của lần `mvn -B test` cuối, ADR 0009 mục "Sau review đối kháng 4b-1"), Postgres và Kafka thật qua Testcontainers, ArchUnit giữ `app` không biết Kafka, jOOQ hay `libs/messaging` (trừ lớp `Text`, hàm cắt chuỗi thuần; hai luật vẫn đỏ khi `app` chạm lớp khác của thư viện, đã đo bằng đột biến).
- Thử phá, mỗi lần đo rồi hoàn lại: bỏ `ON CONFLICT DO NOTHING` làm hai test đồng thời lỗi `DuplicateKeyException`; bỏ điều kiện `status = PENDING` của completer làm cả hai test completer đỏ; bỏ giới hạn 50 ký tự của token làm test token ~1 MB đỏ: không có trả lời; lúc đo (Task 5, trước Task 5b) lệnh cũng không sang được DLT vì bản DLT vượt `max.request.size`, và chưa đo lại sau Task 5b; bỏ savepoint, bỏ try-catch hoặc bỏ `postpone` của completer làm `PaymentCompleterIsolationTest` đỏ (sau review đối kháng).
- `scripts/verify-phase4b1.sh` chạy trên stack Compose thật (Kafka thật): vòng đời đầy đủ, từ chối, token lạ, số tiền âm không bị phản chiếu, hoàn tiền trước tính tiền, khác số tiền, `test_slow` hoàn tất bởi completer, hoàn tiền khi còn `PENDING`, và lệnh hỏng vào DLT đúng một bản ghi.

## Khởi động và bộ nhớ

Giới hạn container 512 MiB, `-Xmx128m`, `-XX:MaxDirectMemorySize=64m`, cùng `JAVA_OPTS` với seat-inventory. Số đo và phương pháp (một mẫu cho mỗi hàng): mục `payment (phase 4b-1)` trong docs/runbooks/resource-baseline.md.

## Bản đồ tới code

| Muốn hiểu | Mở |
|---|---|
| Quyết định kết quả theo token | services/payment/src/main/java/dev/ticketpool/payment/app/PaymentDecision.java |
| Idempotent theo booking, thứ tự kiểm tra | services/payment/src/main/java/dev/ticketpool/payment/app/PaymentService.java |
| Dòng payment, khóa dòng, bia mộ | services/payment/src/main/java/dev/ticketpool/payment/persistence/PaymentRepository.java, resources/db/migration/V1__payment.sql |
| Hoàn tất bất đồng bộ | services/payment/src/main/java/dev/ticketpool/payment/app/PaymentCompleter.java, config/CompleterScheduler.java |
| Nhận lệnh: inbox, trả lời, DLT | services/payment/src/main/java/dev/ticketpool/payment/messaging/PaymentCommandHandler.java, PaymentCommandListener.java |
| Trả lời qua outbox | services/payment/src/main/java/dev/ticketpool/payment/messaging/OutboxPaymentReplyPublisher.java |
| Retry, DLT, lệnh hỏng | libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java |
| DLT khi bản ghi quá lớn | libs/messaging/src/main/java/dev/ticketpool/messaging/DegradingDeadLetterRecoverer.java |
