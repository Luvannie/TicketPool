# Giai đoạn 4b-2: booking service

Mục tiêu: service `booking` nhận yêu cầu đặt vé qua REST và chạy saga: giữ ghế ở seat-inventory, tính tiền ở payment, xác nhận ghế; khi một bước hỏng, hết hạn hoặc bị hủy thì bù trừ (nhả ghế, hoàn tiền). Booking nói chuyện với hai service kia chỉ qua Kafka. Mỗi bước của saga là một hàm thuần trên (trạng thái × đầu vào); trạng thái mới và mọi lệnh đi ra được ghi trong **một** transaction. Hợp đồng ở docs/adr/0006 và docs/adr/0008 (khối Errata 4b-2 ở cuối ADR 0008); lệch so với kế hoạch và số đo thật ở docs/adr/0010.

Các sơ đồ vẽ tay từ mã và cấu hình đã đọc. Chúng **chưa được render thử ở đây** (không có mermaid-cli, ổ đĩa gần đầy nên không cài gì); nhãn đặt trong dấu nháy như các trang trước.

## Vị trí trong hệ thống

```mermaid
flowchart LR
  user(["Người dùng, token Keycloak"]) -- "Bearer JWT" --> gw["Gateway :8080"]
  gw -- "/api/bookings/**, giữ Authorization" --> bk["booking :8084"]
  bk -- "commands, booking.events" --> k[("Kafka")]
  k -- "replies" --> bk
  k <--> inv["seat-inventory"]
  k <--> pay["payment"]
  bk --> pgb[("Postgres booking:<br/>booking, outbox, processed_messages")]
  bk -. "kiểm chữ ký" .-> kc["Keycloak"]
```

| Topic | Key | Partition | Ai ghi | Ai đọc |
|---|---|---|---|---|
| seat-inventory.commands, payment.commands | bookingId | 3 | booking | seat-inventory, payment |
| seat-inventory.replies, payment.replies | bookingId | 3 | seat-inventory, payment | booking: một listener, group `booking` |
| booking.events | bookingId | 3 | booking, cùng transaction với trạng thái cuối | chưa ai (notification ở giai đoạn 5) |
| seat-inventory.replies.DLT, payment.replies.DLT | key gốc | 1 | spring-kafka | không ai, đọc tay; booking khai báo hai topic này |

| Yêu cầu | Kết quả |
|---|---|
| `POST /api/bookings`, header `Idempotency-Key`, thân JSON `{eventId, seats[], paymentToken?}`, vai `customer` | 202, `Location` và view (`id, eventId, seats, state, outcome, failureCode, paymentDeadline, amountMinor, currency, createdAt, updatedAt`; `paymentDeadline` do giai đoạn 4c thêm, chỉ khác null khi `state` là PAYMENT_PENDING, ở đó nó là `deadline_at`). Cùng khóa cùng thân: 202 booking cũ; cùng khóa khác thân: 422 `IDEMPOTENCY_KEY_REUSED`; đầu vào sai: 400 `INVALID_BOOKING_REQUEST`; không có vai: 403 |
| `GET /api/bookings/{id}` | 200 cho chủ (`jwt.sub`) hoặc `admin`; mọi trường hợp khác 404 `BOOKING_NOT_FOUND`, không phân biệt "không có" với "của người khác" |
| `POST /api/bookings/{id}/cancel` | 200 từ PENDING và PAYMENT_PENDING, và khi đã đang hủy (không gửi thêm lệnh); 409 `BOOKING_NOT_CANCELLABLE` từ các trạng thái còn lại; 404 như GET |

Giá là 2500 × số ghế, USD, tính lúc tạo (`booking.unit-price-minor`). Token có `sub` vắng, quá 100 ký tự hoặc có ký tự lạ: 401 `INVALID_TOKEN`. `Accept` không đáp ứng được: 406, trước khi handler chạy. POST tạo chỉ nhận thân JSON; multipart và thân form đã tắt (xem Giới hạn).

## Một booking đi qua hệ thống

```mermaid
sequenceDiagram
  participant C as "Client"
  participant B as "booking REST"
  participant DB as "Postgres booking"
  participant R as "OutboxRelay"
  participant SI as "seat-inventory"
  participant P as "payment"
  participant L as "ReplyListener"
  C->>B: "POST /api/bookings, Idempotency-Key"
  B->>DB: "INSERT booking PENDING, outbox HoldSeats, COMMIT"
  B-->>C: "202 + Location"
  R->>SI: "HoldSeats"
  SI-->>L: "SeatsHeld{expiresAt} hoặc SeatsHoldFailed{code}"
  L->>DB: "inbox, khóa dòng, PAYMENT_PENDING, outbox ChargePayment"
  R->>P: "ChargePayment{amountMinor, currency, paymentToken}"
  alt "thẻ được duyệt"
    P-->>L: "PaymentSucceeded"
    L->>DB: "CONFIRMING, outbox ConfirmSeats"
    R->>SI: "ConfirmSeats"
    SI-->>L: "SeatsConfirmed"
    L->>DB: "CONFIRMED, outbox booking.events BookingConfirmed"
  else "thẻ bị từ chối"
    P-->>L: "PaymentFailed{CARD_DECLINED}"
    L->>DB: "FAILED, outbox ReleaseSeats và BookingFailed"
    R->>SI: "ReleaseSeats"
  end
```

Hủy khi đang chờ thanh toán (PAYMENT_PENDING), cùng các thành phần như trên:

```mermaid
sequenceDiagram
  participant C as "Client"
  participant B as "booking REST"
  participant DB as "Postgres booking"
  participant R as "OutboxRelay"
  participant P as "payment"
  participant L as "ReplyListener"
  C->>B: "POST /api/bookings/{id}/cancel"
  B->>DB: "khóa dòng, REFUNDING với outcome CANCELLED, outbox ReleaseSeats và RefundPayment, COMMIT"
  B-->>C: "200 view"
  R->>P: "RefundPayment{reason CANCELLED}"
  P-->>L: "PaymentRefunded"
  L->>DB: "CANCELLED, outbox booking.events BookingCancelled"
```

## Vòng đời của một booking

```mermaid
stateDiagram-v2
  [*] --> PENDING: "tạo, gửi HoldSeats"
  PENDING --> PAYMENT_PENDING: "SeatsHeld, gửi ChargePayment"
  PENDING --> FAILED: "SeatsHoldFailed hoặc quá hạn, ReleaseSeats nếu quá hạn"
  PENDING --> CANCELLED: "Cancel, ReleaseSeats"
  PAYMENT_PENDING --> CONFIRMING: "PaymentSucceeded, gửi ConfirmSeats"
  PAYMENT_PENDING --> FAILED: "PaymentFailed, ReleaseSeats"
  PAYMENT_PENDING --> REFUNDING: "quá hạn (outcome FAILED) hoặc Cancel (outcome CANCELLED)"
  CONFIRMING --> CONFIRMED: "SeatsConfirmed"
  CONFIRMING --> REFUNDING: "SeatsConfirmFailed HOLD_EXPIRED hoặc HOLD_NOT_FOUND (outcome EXPIRED)"
  CONFIRMING --> CONFIRMING: "quá hạn, gửi lại ConfirmSeats, tối đa 5 lần"
  REFUNDING --> REFUNDING: "RefundFailed hoặc quá hạn, gửi lại RefundPayment, tối đa 5 lần"
  REFUNDING --> EXPIRED: "PaymentRefunded, outcome EXPIRED"
  REFUNDING --> CANCELLED: "PaymentRefunded, outcome CANCELLED"
  REFUNDING --> FAILED: "PaymentRefunded, outcome FAILED"
```

Tám trạng thái, mười bốn đầu vào mẫu, 112 cặp (trạng thái × đầu vào); `SagaTableTest` đòi mỗi cặp có đúng một kết quả mong đợi, hoặc "bỏ qua" (không đổi gì, không lệnh, không sự kiện, ghi log). Một `PaymentSucceeded` đến muộn khi booking đã FAILED, EXPIRED hoặc CANCELLED không đổi trạng thái và gửi `RefundPayment` (lý do `LATE_PAYMENT`). CONFIRMED không bao giờ sinh lệnh hoàn tiền. `booking.events` chỉ ra khi vào trạng thái cuối, cùng transaction.

## Vì sao chỉ có một đường ghi outbox

- Ghi được một booking chỉ qua `BookingRepository.lock(id)` (`SELECT ... FOR UPDATE`) hoặc `insert`; cả hai trả `LockedBooking`. Hàm gửi (`BookingOutbox.send`, `emit`) nhận `LockedBooking` làm tham số đầu. REST, handler trả lời và job hạn đều đi qua `SagaRunner`, chỗ duy nhất gọi `Saga.step`.
- `OutboxBookingOutbox` là lớp duy nhất chạm `OutboxWriter`, nên mỗi thông điệp có `messageId` mới (`OutboxWriter` tự sinh). Dùng lại một `messageId` cho booking khác sẽ bị inbox của bên nhận bỏ qua không trả lời (ADR 0006 mục 6).
- ArchUnit giữ cấu trúc: chỉ `BookingRepository$Locked` cài `LockedBooking` (nên `LockedBooking` có hai phương thức, để lambda không giả được bằng chứng khóa), không trường nào giữ `LockedBooking`, `web` không biết `persistence` hay cổng outbox, và `Saga` không biết gì ngoài JDK lõi và các kiểu của saga, không đọc đồng hồ hay số ngẫu nhiên. Giờ chỉ lấy từ `now()` của Postgres.
- Giới hạn đã biết: không gì chặn một `LockedBooking` của transaction cũ bị đưa sang transaction mới, và không luật nào cấm SQL tay ghi bảng `outbox`.

## Hạn và `attention`

| Trạng thái chờ | Hạn | Khi quá hạn |
|---|---|---|
| PENDING | 30 s (`hold-reply-timeout`) | FAILED (`HOLD_TIMEOUT`), gửi `ReleaseSeats` |
| PAYMENT_PENDING | `LEAST(now() + 120 s, hold_expires_at − 30 s)` | REFUNDING (outcome FAILED, `PAYMENT_TIMEOUT`): `ReleaseSeats` và `RefundPayment`; nếu hold sắp hết thì hạn đến ngay |
| CONFIRMING, REFUNDING | 30 s | gửi lại lệnh, tối đa 5 lần; lần quá hạn thứ sáu đặt `attention = true`, ghi ERROR, bỏ hạn, không còn lệnh: chờ người xử lý tay |

Job chạy mỗi 5 s, lô 50. Mỗi dòng một transaction: khóa dòng rồi **kiểm lại** trạng thái và hạn, nên một trả lời đến trước thắng cuộc đua. Một dòng hỏng ghi một dòng ERROR (tên lớp, thông báo cắt 200 ký tự) rồi bị lùi hạn 60 s trong transaction nhỏ riêng, không chặn các dòng sau. Một trả lời đến muộn sau `attention` vẫn chuyển trạng thái và xóa `attention`. `RefundFailed` được gửi lại ngay (không chờ hạn), nên với một payment luôn từ chối hoàn tiền, trần 5 đạt sau sáu lượt đi về qua Kafka (đo với peer giả, không với payment thật).

## Giới hạn đã biết

Cái gì được chứng minh bằng gì (chi tiết và số đo ở ADR 0010):

- **Qua Tomcat thật** (`WireEdgeTest`, socket thô, chuỗi lọc bảo mật thật; bộ giải mã JWT là bản giả của test): thân multipart, thân form có %-escape hỏng, PUT, PATCH, DELETE form, ký tự điều khiển trong tiêu đề, id không phải UUID, không dòng ERROR và không dòng log từ 1000 ký tự. MockMvc không thấy lớp lỗi này: HTTP thật từng tìm ra hai lỗi 500 mà MockMvc bỏ sót, nên multipart và bộ lọc thân form đã tắt, `consumes` là JSON cho POST tạo, `produces` JSON và problem+json cho cả controller.
- **Chỉ qua MockMvc** (bộ giải mã JWT giả, bộ chuyển đổi vai thật): quyền (chủ, người khác, organizer; `admin` đọc, hủy và bị từ chối khi tạo), idempotency, giới hạn đầu vào, hủy, `Accept`, `contactEmail` vắng (token của bob không có claim email). **Chưa có trên stack thật**: `admin` (realm Keycloak không có user admin) và `contactEmail` vắng.
- **SIMULATED, peer giả** (`PeerSimulator`): EXPIRED với hoàn tiền khi hold hết hạn, timeout thanh toán, `attention`. Chúng chứng minh đường đi của booking khi peer nói đúng câu kịch bản; chúng **không** chứng minh seat-inventory thật trả `HOLD_EXPIRED` hay payment thật im lặng. Các nhánh này không có trong `verify-phase4b.sh` (không chờ được 10 phút).
- **Chưa chứng minh**: không có giới hạn kích thước thân yêu cầu; không có test đi qua gateway ngoài script chạy tay trên stack thật; `RefundFailed` đến sau khi booking đã kết thúc chỉ ghi ERROR (không thử lại, không `attention`); một lô có dòng kẹt cũ nhất có thể bỏ đói dòng khỏe (đếm dòng đã ghi thay vì đã lấy); khóa dòng do phiên ngoài giữ làm job và listener đứng chờ (không `lock_timeout`); một deadlock trong `confirm` của seat-inventory được ánh xạ thành `HOLD_EXPIRED`, và nếu ghế vẫn được bán thì booking kết thúc EXPIRED sau khi đã hoàn tiền cho ghế đã bán (người xem xét báo cáo, chưa ép thử); chưa chạy trên runner GitHub sạch với bốn file pact mới.

## Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md)

- Bộ test cuối, `mvn -B test` toàn reactor: libs/messaging 62, gateway 7, event-catalog 36, seat-inventory 110, payment 97, booking 545, tổng 857, 0 lỗi; Postgres và Kafka thật qua Testcontainers.
- Message Pact hai chiều, bốn file, 16 interaction (6 và 4 booking đọc trả lời, 3 và 3 booking gửi lệnh). Provider verify bằng handler thật và dòng outbox thật, và so cả topic; đổi tên một trường hay một type làm đúng interaction đó đỏ.
- Thử phá, mỗi lần đo rồi hoàn lại (ví dụ): bỏ `FOR UPDATE` của `lock` làm hai test khóa đỏ; bỏ bước kiểm lại sau khóa của job làm `aReplyThatWinsTheRaceIsNotOverwrittenByTheDeadline` đỏ; hash ghế nối bằng dấu phẩy thay vì xuống dòng làm ba test đỏ; hoàn tác riêng `spring.mvc.formcontent.filter.enabled: false` làm ba ca PUT, PATCH, DELETE của `WireEdgeTest` đỏ. Một thử phá **không** làm đỏ: bỏ `setInstance` của `ProblemDetail` (ADR 0010 Task 5, Lệch 4), nên dòng đó bị xóa khỏi mã.
- `scripts/verify-phase4b.sh` trên stack Compose thật, qua gateway: năm ca (đường vui tới CONFIRMED, thẻ bị từ chối, idempotency, quyền, hủy khi PAYMENT_PENDING) PASS ở mọi lần chạy đã ghi, mỗi lần bán đúng một ghế.

## Khởi động và bộ nhớ

Container 512 MiB, `-Xmx128m`, `-XX:MaxDirectMemorySize=64m`, cổng 8084 trong container (cổng host `BOOKING_HOST_PORT`). Lần khởi động đầu, group `booking` mới (`auto-offset-reset: earliest`) đọc 8970 trả lời cũ còn trong hai topic replies và ghi mỗi cái một dòng INFO "unknown booking" (E3), không ném, không DLT. Bộ nhớ sau hai lần chạy script và tải 100 booking bị từ chối: 377.2 MiB (73.68%), dưới quy tắc 80% (409.6 MiB). Hai lần đọc sớm hơn của cùng container là 399.8 MiB (78.08%) và 405.1 MiB (79.11%), cách ngưỡng 4.5 MiB ở lần cao nhất: bảng là một mẫu, không phải cận. Số đo và phương pháp: mục `booking (phase 4b-2)` trong docs/runbooks/resource-baseline.md.

## Bản đồ tới code

| Muốn hiểu | Mở |
|---|---|
| Saga là hàm thuần, bảng mọi cặp | services/booking/src/main/java/dev/ticketpool/booking/app/Saga.java, Transition.java; test SagaTableTest |
| Một đường ghi outbox | services/booking/.../persistence/BookingRepository.java, app/LockedBooking.java, app/BookingOutbox.java, messaging/OutboxBookingOutbox.java, app/SagaRunner.java |
| REST: tạo, đọc, hủy; idempotency | services/booking/.../web/BookingController.java, app/BookingService.java, app/RequestHash.java, app/RequestLimits.java |
| Lỗi chuẩn hóa, không phản chiếu đầu vào | services/booking/.../web/ProblemAdvice.java, app/BookingException.java |
| Nhận trả lời, topic và DLT | services/booking/.../messaging/ReplyListener.java, ReplyHandler.java, BookingTopicsConfig.java |
| Hạn, cô lập dòng lỗi | services/booking/.../app/DeadlineService.java, config/DeadlineScheduler.java |
| Schema | services/booking/src/main/resources/db/migration/V1__booking.sql |
| Message Pact | pacts/booking-seat-inventory.json, booking-payment.json, seat-inventory-booking.json, payment-booking.json; test trong services/booking, seat-inventory và payment |
| Route và Compose | services/gateway/src/main/resources/application.yaml, deploy/compose/compose.yaml |
| Chạy trên stack thật | scripts/verify-phase4b.sh |
