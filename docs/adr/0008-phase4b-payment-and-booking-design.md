# ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)

Trạng thái: đề xuất, 2026-12-22. Bổ sung ADR 0006 mục 4-5; **thay** bảng chia kế hoạch của ADR 0006 (4b thành 4b-1 và 4b-2). Những chỗ mở rộng hợp đồng của ADR 0006 được đánh dấu **[mở rộng]**.

## 1. Chia kế hoạch

| Kế hoạch | Nội dung | PR |
|---|---|---|
| 4b-1 | service **payment** (thanh toán giả, idempotent, void/hoàn tiền), đưa error handler của consumer lên libs/messaging, Compose/CI/verify cho payment | riêng |
| 4b-2 | service **booking** (saga, REST, Idempotency-Key, phân quyền chủ booking, timeout và đối soát), message Pact hai chiều, `verify-phase4b.sh` | riêng |
| 4c | UI giữ ghế và thanh toán | riêng |

Lý do: kế hoạch 4a (một service mới) dài hơn 3.400 dòng. Payment tự kiểm chứng được độc lập (gửi lệnh qua Kafka thật, đọc trả lời); booking cần cả payment và seat-inventory chạy, nên đi sau. Kế hoạch 4b-2 được viết **sau** khi 4b-1 merge, để dùng điều học được (ADR 0009).

## 2. Ngân sách bộ nhớ (đo 2026-12-22)

`docker stats --no-stream`, một mẫu, khoảng 75 s sau `up -d` của profile core (máy 16 GB, Docker thấy 7,9 GB, chưa có `~/.wslconfig`):

| Container | Dùng | Giới hạn |
|---|---|---|
| seat-inventory | 370,9 MiB | 512 MiB (72,5 phần trăm) |
| event-catalog | 385,6 MiB | 512 MiB |
| gateway | 366,6 MiB | 512 MiB |
| kafka | 402,3 MiB | 768 MiB |
| keycloak | 391,6 MiB | 900 MiB |
| postgres | 85,8 MiB | 384 MiB |
| redis | 10,4 MiB | 128 MiB |

Tổng bảy container: 2.013 MiB (tính). Thêm payment và booking cùng cấu hình (`-Xmx128m`, limit 512m) khoảng +740 MiB (**suy ra** từ seat-inventory, chưa đo), tổng khoảng 2,8 GB: vừa 7,9 GB của core. Quy tắc giữ nguyên: mỗi service dưới 80 phần trăm limit; đo lại cuối 4b-1 (payment) và 4b-2 (booking) bằng cùng phương pháp. Profile `full` (quan sát) vẫn cần `~/.wslconfig`, việc của người dùng, không đổi.

## 3. Quyết định mở của ADR 0006

1. **Nguồn `amountMinor`**: cấu hình của booking, `booking.unit-price-minor` (mặc định 2500) và `booking.currency` (mặc định USD); số tiền = số ghế nhân đơn giá, lưu trên dòng booking lúc tạo. Catalog hiện không có giá (đã kiểm: không có price/amount/currency trong event-catalog). Đưa giá vào catalog đụng JPA, pact của web và UI; booking gọi catalog đồng bộ giữa saga thêm phụ thuộc không có service credentials. Giá thật theo hạng ghế là hoãn có chủ ý.
2. **Cách làm payment thất bại có tính tất định** **[mở rộng]**: `ChargePayment` có thêm trường `paymentToken` (chuỗi, tùy chọn, tối đa 50 ký tự), kiểu `tok_chargeDeclined` của Stripe; booking nhận trường này trong body REST và chép nguyên. Consumer cũ bỏ qua trường lạ nên tương thích (ADR 0006 mục 1). Token và hành vi:

| Token (rỗng = `test_ok`) | Hành vi |
|---|---|
| `test_ok` | Tính tiền thành công, ngay lập tức (độ trễ `payment.default-latency`, mặc định 0) |
| `test_declined` | `PaymentFailed` mã `CARD_DECLINED` |
| `test_slow` | Thành công sau `payment.slow-latency` (mặc định 15 s); dùng để kiểm timeout của booking và nhánh thanh toán đến muộn |
| `test_refund_fails` | Tính tiền thành công; `RefundPayment` luôn trả `RefundFailed` mã `REFUND_REJECTED` |
| `test_random` | Thất bại `CARD_DECLINED` với xác suất `payment.random-failure-rate` (mặc định 0,3); dùng cho tải sau này |
| token khác | `PaymentFailed` mã `INVALID_PAYMENT_TOKEN` |

   Lý do không dùng API admin để đổi chế độ: realm Keycloak chưa có user admin (đã kiểm: chỉ có alice và olivia), và import realm không chạy lại trên Keycloak đã có dữ liệu. Token đi cùng request thì mỗi test tự chọn nhánh, không có trạng thái toàn cục.
3. **`contactEmail`**: claim `email` của access token. Đã kiểm token thật của alice (client `ticketpool-cli`): có `email`, `sub`, vai trò `customer`, sống 300 s.
4. **Người không phải chủ booking gọi `GET /bookings/{id}`: 404** (không lộ sự tồn tại), trừ vai trò `admin`. Test bằng alice và olivia.

## 4. payment (4b-1)

- Không có REST nghiệp vụ; chỉ actuator (health) và Spring Security từ chối mọi đường khác. Vì vậy payment **không** là resource server JWT (không có endpoint để bảo vệ) và không đi qua gateway. Cổng 8083, publish `127.0.0.1` như các service khác.
- DB `payment` (user `payment`, đã có sẵn trên volume hiện tại; đã kiểm bằng `psql`). Bảng `payment` (khóa chính `booking_id`): `status` ∈ PENDING, CHARGED, DECLINED, VOIDED, REFUNDED; `amount_minor`, `currency`, `payment_token`, `payment_ref` (cấp lúc CHARGED, dạng `pay_` cộng 12 ký tự hex), `failure_code`, `complete_at`, `created_at`, `updated_at`. Cùng V2 migration outbox/inbox như seat-inventory (DDL tham chiếu của libs/messaging, có test lệch).
- Topic payment khai báo (RF 1, không auto-create): `payment.commands` (3 partition), `payment.replies` (3), `payment.commands.DLT` (1). Group `payment`. Key = bookingId.
- **Hoàn tất bất đồng bộ** (không ngủ trong listener, không giữ transaction): `ChargePayment` ghi dòng PENDING với `complete_at = now() + độ trễ` (đồng hồ Postgres duy nhất). Độ trễ 0 thì quyết định ngay trong cùng transaction. Một scheduler (mặc định 500 ms) chọn dòng PENDING đến hạn bằng `FOR UPDATE`, quyết định theo token, ghi trả lời vào outbox. Một hàm quyết định dùng chung cho hai đường.
- **Idempotent theo bookingId** (ngoài inbox): bảng dưới.

| Lệnh | Trạng thái hiện có | Kết quả |
|---|---|---|
| ChargePayment | không có dòng | tạo PENDING; hoàn tất như trên |
| ChargePayment | PENDING | không trả lời lúc này (scheduler sẽ trả); không tạo thêm |
| ChargePayment | CHARGED | `PaymentSucceeded` cùng `paymentRef` |
| ChargePayment | DECLINED | `PaymentFailed` cùng mã |
| ChargePayment | VOIDED hoặc REFUNDED | `PaymentFailed` mã `PAYMENT_VOIDED` |
| ChargePayment | số tiền hoặc tiền tệ khác dòng đã có | `PaymentFailed` mã `PAYMENT_ID_REUSED` |
| RefundPayment | không có dòng | tạo dòng **VOIDED** (bia mộ: Charge đến sau không tính tiền); `PaymentRefunded` (paymentRef null) |
| RefundPayment | PENDING | VOIDED; `PaymentRefunded` (paymentRef null); scheduler bỏ qua dòng này |
| RefundPayment | CHARGED | REFUNDED; `PaymentRefunded` cùng paymentRef (trừ token `test_refund_fails`: `RefundFailed` `REFUND_REJECTED`, dòng giữ CHARGED) |
| RefundPayment | DECLINED, VOIDED, REFUNDED | không đổi; `PaymentRefunded` |

- Đầu vào sai (số tiền không dương, tiền tệ không phải ba chữ hoa, token quá dài) là lỗi nghiệp vụ: `PaymentFailed` mã `INVALID_PAYMENT_REQUEST`, **không** phản chiếu giá trị, `message` cắt 200 ký tự (bài học review 4a). Thiếu hoặc sai `bookingId` là thông điệp hỏng (không có key để trả lời): thẳng DLT.
- `RefundPayment.reason` là chuỗi mở, tối đa 50 ký tự, chỉ để log: EXPIRED_HOLD, CANCELLED, PAYMENT_TIMEOUT, LATE_PAYMENT **[mở rộng]**. Không dùng để rẽ nhánh.

## 5. booking (4b-2): saga

**Trạng thái**: PENDING, PAYMENT_PENDING, CONFIRMING, REFUNDING, và cuối: CONFIRMED, FAILED, EXPIRED, CANCELLED. So với ADR 0006: bỏ SEATS_HELD (chuyển SEATS_HELD sang PAYMENT_PENDING và gửi ChargePayment là **một** bước nguyên tử, không có trạng thái quan sát được); thêm CONFIRMING (đã trả tiền, chờ SeatsConfirmed) và REFUNDING (đã yêu cầu hoàn tiền, chờ PaymentRefunded; dòng booking giữ `outcome` ∈ EXPIRED, CANCELLED, FAILED kèm `failure_code` cho đích cuối).

Bảng (trạng thái × đầu vào) → (trạng thái mới; lệnh gửi). Mọi cặp **không có** trong bảng bị bỏ qua và ghi log INFO. Mô hình là hàm thuần có test theo bảng trên mọi cặp.

| Trạng thái | Đầu vào | Mới | Gửi |
|---|---|---|---|
| (tạo) | POST /bookings | PENDING | HoldSeats |
| PENDING | SeatsHeld | PAYMENT_PENDING | ChargePayment |
| PENDING | SeatsHoldFailed(code) | FAILED(code) | |
| PENDING | quá hạn `hold-reply-timeout` | FAILED(HOLD_TIMEOUT) | ReleaseSeats |
| PENDING | hủy | CANCELLED | ReleaseSeats |
| PAYMENT_PENDING | PaymentSucceeded | CONFIRMING | ConfirmSeats |
| PAYMENT_PENDING | PaymentFailed(code) | FAILED(code) | ReleaseSeats |
| PAYMENT_PENDING | quá hạn thanh toán | REFUNDING(FAILED, PAYMENT_TIMEOUT) | ReleaseSeats, RefundPayment |
| PAYMENT_PENDING | hủy | REFUNDING(CANCELLED) | ReleaseSeats, RefundPayment |
| CONFIRMING | SeatsConfirmed | CONFIRMED | |
| CONFIRMING | SeatsConfirmFailed (HOLD_EXPIRED hoặc HOLD_NOT_FOUND) | REFUNDING(EXPIRED) | RefundPayment |
| CONFIRMING | quá hạn `confirm-reply-timeout` | CONFIRMING (lần `attempts` + 1) | ConfirmSeats (messageId mới) |
| REFUNDING | PaymentRefunded | `outcome` | |
| REFUNDING | RefundFailed, hoặc quá hạn `refund-reply-timeout` | REFUNDING (`attempts` + 1) | RefundPayment (messageId mới) |
| FAILED, EXPIRED, CANCELLED | PaymentSucceeded (đến muộn) | không đổi | RefundPayment (LATE_PAYMENT) |

Quy tắc kèm theo:
- **Hủy qua REST**: PENDING và PAYMENT_PENDING như bảng. CONFIRMING và CONFIRMED trả **409** `BOOKING_NOT_CANCELLABLE` (ghế đã hoặc sắp bán; hoàn vé đã bán cần lệnh "bỏ bán" mà seat-inventory chưa có: hoãn có chủ ý). REFUNDING với `outcome` CANCELLED và CANCELLED: 200, idempotent, không gửi thêm lệnh. Các trạng thái khác: 409.
- **Thanh toán đến muộn** (PaymentSucceeded khi booking đã FAILED, EXPIRED hoặc CANCELLED): luôn gửi RefundPayment (idempotent ở payment). Trong REFUNDING, CONFIRMING, CONFIRMED thì bỏ qua (hoàn tiền đã được yêu cầu, hoặc đang hợp lệ, hoặc là bản gửi trùng).
- **Hạn (deadline) cho mọi trạng thái chờ**, lưu `deadline_at` trên dòng booking, so với đồng hồ Postgres của booking. PENDING: 30 s (không có trả lời thường do seat-inventory đẩy lệnh vào DLT, đã đo ở 4a). PAYMENT_PENDING: `LEAST(now() + payment-timeout, hold_expires_at − margin)` với mặc định 120 s và 30 s, nên luôn trước hạn hold (10 phút) bằng cấu trúc. CONFIRMING và REFUNDING: 30 s, tối đa 5 lần gửi lại; quá số lần thì đặt `attention = true`, bỏ hạn, log ERROR (không tự hoàn tiền khi chưa biết kết quả confirm; can thiệp tay). Job quét 5 s, lô 50, mỗi dòng một transaction, **kiểm lại trạng thái và hạn sau khi khóa dòng** (một trả lời có thể thắng cuộc đua).
- **Cấu trúc thay vì quy ước** (ADR 0006 mục 6, thứ tự theo key): chỉ có **một** đường để có booking ghi được: `BookingRepository.lock(id)` (`SELECT ... FOR UPDATE`) hoặc `insert`, trả về kiểu `LockedBooking`; hàm gửi thông điệp nhận `LockedBooking` và tự sinh `messageId` UUID mới cho **mỗi** thông điệp. Không có đường ghi outbox nào khác của booking (REST, handler trả lời, job hạn đều đi qua đây). Test kiến trúc cấm gọi trực tiếp OutboxWriter ngoài lớp này.
- **Idempotency-Key**: duy nhất `(owner, idempotency_key)`; `request_hash` là SHA-256 của (eventId, ghế đã sắp xếp, paymentToken). Cùng khóa cùng hash: 202 với booking cũ. Cùng khóa khác hash: 422. Hai request đồng thời cùng khóa: ràng buộc duy nhất phân xử, bên thua đọc lại. Khóa tối đa 100 ký tự.
- **Giới hạn đầu vào ở booking** (phòng thủ nhiều lớp, ADR 0006 mục 6): tối đa 8 ghế, mỗi khóa ghế tối đa 100 ký tự, không trùng ghế, `paymentToken` tối đa 50 ký tự.
- **booking.events** phát cùng transaction với bước chuyển sang trạng thái cuối (BookingConfirmed, BookingFailed, BookingExpired, BookingCancelled). Chưa có consumer (notification ở giai đoạn 5).
- **Phân quyền**: tạo booking cần vai trò `customer`; `GET` chỉ chủ (`jwt.sub` bằng `owner`) hoặc `admin`, còn lại 404 (mục 3.4); hủy cùng quy tắc với GET.

## 6. Khởi động và topic của service khác

Booking consume `seat-inventory.replies` và `payment.replies` do service khác khai báo, trong khi broker không auto-create: cùng họ với lỗi "khỏe mạnh nhưng điếc" của 4a. Chưa biết mất bao lâu để consumer tự bắt được topic mới (`metadata.max.age.ms` mặc định 5 phút). 4b-2 **đo** việc này bằng spike trước khi chọn giữa `depends_on: service_healthy`, `missing-topics-fatal` kèm `restart: on-failure`, hoặc cả hai. Không chọn bằng suy đoán.

## 7. Message Pact (4b-2)

Hai chiều, theo hợp đồng ADR 0006 mục 10: booking viết pact cho trả lời nó consume (seat-inventory và payment verify); seat-inventory và payment viết pact cho lệnh chúng consume (booking verify). Vì vậy 4b-2 sửa cả test của seat-inventory và payment. API message của pact-jvm 4.7.7 **phải được đọc từ jar** (như đã làm với Kafka và Testcontainers) trước khi viết mã kế hoạch; nếu không dùng được trên Boot 4 (Jackson 3), phương án thay thế là test hợp đồng JSON thô như 4a, ghi rõ thay đổi trong ADR 0010.

## 8. Đưa phần dùng chung lên libs/messaging (4b-1)

Payment là consumer thứ hai, nên `KafkaErrorHandlingConfig` (retry chặn 1 + 2 lần cách 1 s, DLT `<topic>.DLT`, thông điệp hỏng không retry) chuyển từ seat-inventory vào `MessagingConfiguration` của libs/messaging, để payment và booking dùng đúng một bản. Kiểm hành vi không đổi: 99 test của seat-inventory vẫn xanh. Helper test Kafka (`KafkaTestSupport`) cũng đi lên libs dưới dạng test-jar nếu payment cần sao chép quá ~80 dòng.

## 9. Kiểm chứng

`verify-phase4b.sh` (4b-2) trên Compose: đường vui tới CONFIRMED; `test_declined` tới FAILED và ghế quay lại AVAILABLE trong snapshot; replay Idempotency-Key trả cùng id; cùng khóa khác body trả 422; người khác GET trả 404; hủy khi PAYMENT_PENDING. Script **không** chờ được 10 phút: nhánh EXPIRED và hoàn tiền (hold hết hạn giữa lúc thanh toán) và timeout thanh toán nằm trong test Testcontainers với TTL ngắn, ghi rõ là **mô phỏng** (như hết hạn ở 4a). Payment (4b-1) có `verify-phase4b1.sh` gửi lệnh qua Kafka thật và đọc trả lời theo bảng mục 4.

## Hoãn có chủ ý

Giá theo hạng ghế (catalog); hoàn vé đã bán (lệnh bỏ bán ở seat-inventory); API admin và danh sách booking của tôi (4c); outbox DLQ; dọn bảng; client credentials giữa service; payment qua gateway (không cần); retry topic; tracing thật.

## Errata 4b-1

Thêm 2026-12-26 khi đóng 4b-1; phần thân ADR này giữ nguyên. Khi cài đặt mục 3.2 và mục 4, kế hoạch 4b-1 gặp năm chỗ ADR chưa nói. Quyết định, bằng chứng và số đo nằm ở [ADR 0009](0009-phase4b1-deviations.md), mục Task 2 và Task 3.

1. **Cột `trace_id`**: mục 4 liệt kê các cột của bảng `payment` mà không có `trace_id`. Completer trả lời bất đồng bộ nên phải chép `traceId` của lệnh (ADR 0006 mục 1). Đã thêm cột `trace_id varchar(100)`.
2. **`amount_minor` và `currency` cho phép NULL**: bia mộ VOIDED do RefundPayment đến trước ChargePayment (mục 4, dòng "không có dòng") chưa biết số tiền. Hai cột cùng NULL hoặc cùng có giá trị.
3. **Thứ tự kiểm tra**: hai bảng của mục 4 không nói thứ tự khi nhiều dòng cùng khớp (ví dụ VOIDED cộng số tiền khác). Đã chọn: hợp lệ hóa đầu vào, chèn PENDING bằng `ON CONFLICT DO NOTHING`, khóa dòng, kiểm số tiền và tiền tệ (`PAYMENT_ID_REUSED`) trước mọi trạng thái, rồi theo trạng thái; bia mộ không có số tiền nên bỏ qua kiểm số tiền.
4. **Token lạ và token không lưu được**: mục 3.2 cho token lạ mã `INVALID_PAYMENT_TOKEN` và mục 4 cho token quá dài mã `INVALID_PAYMENT_REQUEST`, nhưng không nói token lạ có để lại dòng hay không, và không nói về ký tự điều khiển. Đã chọn: token lạ hợp lệ tạo dòng DECLINED với `failure_code` `INVALID_PAYMENT_TOKEN` (gửi lại ra đúng trả lời đó); token quá 50 ký tự hoặc có ký tự điều khiển là `INVALID_PAYMENT_REQUEST`, không tạo dòng và bị chặn trước khi chạm DB.
5. **`reason` của RefundPayment**: mục 4 nói "chỉ để log, tối đa 50 ký tự" và không nói gì về giá trị dài hơn. Đã chọn: không bao giờ lưu, không từ chối, không phản chiếu vào trả lời; chỉ log, cắt 50 ký tự (đọc mã, không có test cho log).
