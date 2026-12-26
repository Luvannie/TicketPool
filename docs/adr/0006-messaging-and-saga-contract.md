# ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)

Trạng thái: đề xuất, 2026-12-20. Bổ sung cho spec mục 4.4, 4.5, 4.7 và ADR 0004. Một chỗ **lệch có chủ ý** khỏi spec 4.5 (mục 6) và một chỗ lệch khỏi yêu cầu "retry topic" của bản review (mục 7); cả hai có lý do bên dưới.

Giai đoạn 4 chia ba kế hoạch. ADR này chốt hợp đồng cho **cả ba** để 4b và 4c không quyết định lại:

| Kế hoạch | Nội dung | Dùng phần nào của ADR này |
|---|---|---|
| 4a | libs/messaging (envelope, outbox, relay, inbox) và seat-inventory qua Kafka (lệnh, trả lời, sự kiện ghế, sweeper) | mục 1-3, 6-10 |
| 4b | payment và booking, saga chạy headless (không UI), message pact. **Chia lại thành 4b-1 (payment) và 4b-2 (booking) bởi ADR 0008** | mục 4-5 |
| 4c | UI giữ ghế và thanh toán | mục 5 (REST của booking), mục 3.3 (sự kiện ghế dùng cho realtime ở giai đoạn 5) |

## 1. Envelope

Mọi thông điệp Kafka là một chuỗi JSON UTF-8 (key và value đều là String; không dùng serde JSON của spring-kafka). Value là envelope:

| Trường | Kiểu | Ý nghĩa |
|---|---|---|
| messageId | UUID | Do bên ghi outbox cấp **lúc ghi**, giữ nguyên qua mọi lần gửi lại. Inbox dựa vào trường này để khử trùng |
| type | string | Tên lệnh hoặc sự kiện, duy nhất **trong một topic** (cặp topic + type định danh hợp đồng; xem mục 3.3) |
| key | string | Bằng key của bản ghi Kafka (bookingId hoặc eventId), lặp lại để consumer log và DLT không cần header |
| occurredAt | ISO-8601 UTC | Lúc ghi outbox |
| traceId | string hoặc null | Chuỗi mờ (opaque), nullable. Bên khởi tạo (booking, từ request REST) sinh, đề nghị 32 ký tự hex; mọi **lệnh và trả lời** do một lệnh gây ra chép nguyên traceId của nó. **Sự kiện ghế (facts) không mang traceId trong 4a** (null): một fact không do đúng một lệnh gây ra (sweeper không có lệnh nào đứng sau). Chưa có tracing thật (giai đoạn 6), chỉ để log ghép được |
| payload | object JSON | Nội dung theo từng type (mục 3-5) |

Quy ước payload: tên trường camelCase; ghế là chuỗi `section:row:number` (cùng `SeatKey.value`, ADR 0002); thời gian ISO-8601 UTC; tiền là số nguyên đơn vị nhỏ nhất (`amountMinor`) kèm `currency` ISO 4217. Consumer bỏ qua trường lạ (thêm trường là tương thích; đổi nghĩa hoặc bỏ trường thì phải đổi `type`).

## 2. Định danh

- **bookingId = holdId = paymentId.** Booking tạo bookingId (UUID) khi nhận `POST /bookings`. Đó cũng là `holdId` gửi seat-inventory (ADR 0004 mục 3 đã cho bên gọi cấp holdId, và gửi lại cùng holdId là idempotent) và `paymentId` gửi payment. Một booking có đúng một hold và tối đa một khoản thanh toán.
- **Idempotency-Key (REST) -> bookingId**: booking có ràng buộc duy nhất `(owner, idempotency_key)`; gửi lại cùng khóa trả về booking cũ (cùng bookingId), khác body thì 422. Khóa này **không đi qua Kafka**.
- **Danh tính**: không chuyển JWT qua Kafka. `owner` là **dữ liệu** trong `HoldSeats`, bằng `jwt.sub` do booking điền. Kiểm "ai được xem, hủy booking này" nằm ở REST của booking (4b); seat-inventory chỉ lưu owner (cột `hold.owner`) và không kiểm. Client credentials của service vẫn hoãn (đã ghi ở ADR 0004).

## 3. seat-inventory

### 3.1 Topic

| Topic | Bên khai báo (NewTopic) | Producer | Consumer | Key | Partition |
|---|---|---|---|---|---|
| seat-inventory.commands | seat-inventory | booking | seat-inventory (group `seat-inventory`) | bookingId | 3 |
| seat-inventory.replies | seat-inventory | seat-inventory | booking (group `booking`) | bookingId | 3 |
| seat-inventory.facts | seat-inventory | seat-inventory | realtime (giai đoạn 5) | eventId | 3 |
| seat-inventory.commands.DLT | seat-inventory | spring-kafka (lỗi kỹ thuật) | không ai (đọc tay) | giữ key gốc | 1 |

Khai báo tường minh bằng bean `NewTopic`, replication factor **1**. Lý do: Compose chỉ có một broker; một live probe ngày 2026-12-20 (Testcontainers, apache/kafka:3.9.1) cho thấy tạo topic với RF 3 trên một broker ném `InvalidReplicationFactorException`. (`acks=all` với RF 1 gửi được; probe không cho thấy `acks=all` hỏng, nên không nêu nó làm lý do.) **Không auto-create**: broker chạy với `KAFKA_AUTO_CREATE_TOPICS_ENABLE=false` (Compose và container test), nên gõ sai tên topic thì gửi thất bại thay vì lặng lẽ tạo topic mới. Số partition 3 chọn một lần; đổi sau này đổi cách ánh xạ key sang partition, nên coi là cố định.

### 3.2 Lệnh và trả lời

Lệnh (`seat-inventory.commands`, key = bookingId):

| type | payload | Hiệu ứng |
|---|---|---|
| HoldSeats | `bookingId, eventId, owner, seats[]` | `HoldService.hold(bookingId, eventId, owner, seats)` |
| ConfirmSeats | `bookingId` | `HoldService.confirm(bookingId)` |
| ReleaseSeats | `bookingId` | `HoldService.release(bookingId)` |

Trả lời (`seat-inventory.replies`, key = bookingId, mỗi lệnh sinh **đúng một** trả lời):

| type | payload | Khi nào |
|---|---|---|
| SeatsHeld | `bookingId, eventId, seats[], expiresAt` | Hold thành công (kể cả gửi lại cùng holdId khi hold còn sống hoặc đã CONFIRMED) |
| SeatsHoldFailed | `bookingId, code, message` | SEAT_ALREADY_HELD, SEAT_NOT_FOUND, INVALID_SEAT_REQUEST, HOLD_ID_REUSED, HOLD_EXPIRED (gửi lại hold đã chết, ADR 0004 mục 3) |
| SeatsConfirmed | `bookingId, eventId, seats[]` | Confirm thành công hoặc đã CONFIRMED |
| SeatsConfirmFailed | `bookingId, code, message` | HOLD_EXPIRED (nhánh hoàn tiền của spec 4.4), HOLD_NOT_FOUND |
| SeatsReleased | `bookingId` | Release thành công hoặc no-op (hold không tồn tại hoặc đã RELEASED) |
| SeatsReleaseFailed | `bookingId, code, message` | HOLD_ALREADY_CONFIRMED |

Bản review ban đầu chỉ liệt kê SeatsHeld, SeatsHoldFailed, SeatsConfirmed, SeatsReleased. **Thiếu SeatsConfirmFailed và SeatsReleaseFailed**: confirm có thể thất bại bằng HOLD_EXPIRED (đó là cái kích hoạt hoàn tiền) và release có thể thất bại bằng HOLD_ALREADY_CONFIRMED; luật ở mục 7 bắt mọi lỗi nghiệp vụ thành trả lời, nên hợp đồng phải có hai type này. Trả lời là sự thật về hold tại lúc xử lý; booking **bỏ qua** trả lời không khớp trạng thái hiện tại của nó (ví dụ SeatsHeld muộn đến sau khi booking đã FAILED).

Sweeper (mục 9) **không** gửi trả lời cho booking: hold hết hạn lặng lẽ, booking phát hiện qua timeout của chính nó hoặc qua SeatsConfirmFailed(HOLD_EXPIRED).

### 3.3 Sự kiện ghế (cho realtime)

Topic `seat-inventory.facts`, key = **eventId**. Payload chung: `eventId, seats[], version`; không chứa bookingId, owner hay holdId (sẽ đến trình duyệt qua SSE).

| type | Khi nào | Thêm |
|---|---|---|
| SeatsHeld | Hold thành công (một lần chuyển trạng thái; gửi lại idempotent không phát lại) | |
| SeatsSold | Confirm thành công | |
| SeatsReleased | Release hoặc sweeper nhả ghế; chỉ liệt kê ghế **thực sự** chuyển HELD -> AVAILABLE | `reason`: RELEASED hoặc EXPIRED |

`version` = max(updated_seq) của sự kiện đọc trong cùng transaction sau khi đổi ghế (cùng nguồn với `version` của snapshot, ADR 0004 mục 8). Giới hạn đã biết, không sửa ở đây: sequence cấp số lúc đổi chứ không lúc commit, nên version là gợi ý "tải lại snapshot khi nghi ngờ", không phải nhật ký đầy đủ.

**Tên trùng**: SeatsHeld xuất hiện ở cả `replies` (cho booking) và `facts` (cho realtime) với key và payload khác nhau. Quy tắc: `type` chỉ duy nhất **trong một topic**; consumer luôn gắn deserializer theo (topic, type). Trong code, payload là các lớp tách biệt (`SeatsHeldReply` và `SeatsHeldFact`). Giữ tên SeatsHeld/SeatsReleased/SeatsSold của spec 4.7 cho facts thay vì đổi tên.

## 4. payment (kế hoạch 4b)

| Topic | Bên khai báo | Producer -> Consumer | Key | type và payload |
|---|---|---|---|---|
| payment.commands | payment | booking -> payment | bookingId | **ChargePayment** `bookingId, amountMinor, currency`; **RefundPayment** `bookingId, reason` (EXPIRED_HOLD, CANCELLED) |
| payment.replies | payment | payment -> booking | bookingId | **PaymentSucceeded** `bookingId, paymentRef`; **PaymentFailed** `bookingId, code, message` (CARD_DECLINED, PAYMENT_TIMEOUT, ...); **PaymentRefunded** `bookingId, paymentRef`; **RefundFailed** `bookingId, code, message` |

Payment idempotent theo bookingId: ChargePayment gửi lại trả đúng kết quả cũ, không tính tiền hai lần; RefundPayment cho khoản chưa tính tiền là no-op trả PaymentRefunded. Nguồn của `amountMinor` do 4b quyết (catalog hiện chưa có giá; hợp đồng giữ trường này). Payment giả cấu hình được tỉ lệ lỗi và độ trễ (spec 7); độ trễ nằm trong payment, không trong hợp đồng. **Ràng buộc thời gian**: timeout chờ thanh toán của booking phải **ngắn hơn** hold TTL (10 phút, `inventory.hold-ttl`), để nhánh "thanh toán xong nhưng hold đã chết" hiếm và chỉ là lưới an toàn. Con số cụ thể do 4b chốt.

## 5. booking (kế hoạch 4b và 4c)

Saga (spec 4.4) bằng các thông điệp trên: `POST /bookings` -> PENDING -> HoldSeats -> (SeatsHeld) SEATS_HELD -> ChargePayment -> PAYMENT_PENDING -> (PaymentSucceeded) -> ConfirmSeats -> (SeatsConfirmed) CONFIRMED. Bù trừ: SeatsHoldFailed -> FAILED; PaymentFailed -> ReleaseSeats -> FAILED; SeatsConfirmFailed(HOLD_EXPIRED) -> RefundPayment -> (PaymentRefunded) EXPIRED; hủy -> ReleaseSeats (và RefundPayment nếu đã trả tiền) -> CANCELLED.

Topic `booking.events` (booking khai báo; producer booking; consumer notification ở giai đoạn 5; key bookingId): **BookingConfirmed** `bookingId, eventId, owner, seats[], contactEmail`; **BookingFailed** `bookingId, code`; **BookingExpired** `bookingId`; **BookingCancelled** `bookingId`. `contactEmail` là dữ liệu cá nhân trong Kafka (booking lấy từ claim email của JWT lúc tạo); chỉ BookingConfirmed mang nó, và retention giữ mặc định (7 ngày). Thông điệp lệnh/trả lời của seat-inventory và payment không mang email.

REST của booking (4b, UI ở 4c): `POST /bookings` (header `Idempotency-Key` bắt buộc, body `eventId, seats[]`) trả 202 và `Location`; `GET /bookings/{id}` (chỉ chủ booking, hoặc admin); `POST /bookings/{id}/cancel`. Không có endpoint nào của seat-inventory cho khách.

## 6. Độ tin cậy: outbox, relay, inbox

- **Outbox** (bảng `outbox`) ghi **trong cùng transaction** với thay đổi nghiệp vụ, bằng `JdbcClient`; ghi ngoài transaction là lỗi. Thông điệp chỉ tồn tại nếu thay đổi nghiệp vụ được commit.
- **Relay: đúng một relay hoạt động mỗi service.** Mỗi lô bắt đầu bằng `pg_try_advisory_xact_lock(<hằng số>)` (mức transaction, không phải session, vì Hikari tái dùng kết nối: khóa session sẽ rò sang request khác); không lấy được khóa thì bỏ qua nhịp. Đọc `WHERE sent_at IS NULL ORDER BY id`, gửi **từng bản ghi theo thứ tự id và chờ broker ack** trước khi gửi bản ghi kế, đánh dấu đã gửi **đến bản ghi cuối cùng được ack liên tục theo thứ tự id** (gặp lỗi đầu tiên thì dừng; không đánh dấu bản ghi nào sau lỗi). Producer `enable.idempotence=true`, `acks=all`. Poll mỗi 200-500 ms, không LISTEN/NOTIFY. Relay giữ một transaction DB suốt thời gian chờ ack nên bị chặn trên bằng `max.block.ms`, `request.timeout.ms`, `delivery.timeout.ms` ngắn (kế hoạch 4a đặt giá trị).
- **Lệch có chủ ý khỏi spec 4.5** (`SELECT ... FOR UPDATE SKIP LOCKED` theo lô, nhiều relay song song): nhiều relay lấy các lô rời nhau và gửi đồng thời, nên hai thông điệp cùng key đi bởi hai relay có thể đến Kafka sai thứ tự. Một relay duy nhất bằng advisory lock đổi thông lượng lấy thứ tự; với quy mô này (vài trăm thông điệp mỗi giây là thừa) thông lượng không phải ràng buộc. Thông lượng của relay **chưa đo**: 4a chỉ kiểm tính đúng đắn (và đẩy 200 lệnh qua đường đầy đủ để xem bộ nhớ); số đo thông lượng thuộc giai đoạn 6 (k6).
- **Thứ tự theo key: nói đúng mức.** Id outbox lấy từ sequence lúc **INSERT**, không phải lúc commit: relay có thể gửi id 11 trước id 10 nếu 10 commit muộn hơn. Vì vậy thứ tự theo key chỉ đúng khi các bên ghi cùng một key đã **tuần tự hóa với nhau đến lúc commit**: (a) trả lời của seat-inventory theo bookingId: một consumer thread commit xong bản ghi này rồi mới đọc bản ghi kế của cùng key; (b) lệnh và `booking.events` của booking theo bookingId: **bắt buộc** mọi đường ghi outbox của một booking (REST, handler trả lời, job timeout) khóa dòng booking (`SELECT ... FOR UPDATE`) trước khi ghi và giữ đến commit. **Không đúng** cho facts theo eventId (nhiều hold của cùng sự kiện commit đồng thời): facts dựa vào `version` (mục 3.3), không dựa vào thứ tự. Relay còn có thể gửi trùng (chết sau khi gửi, trước khi đánh dấu), nên consumer phải idempotent; thứ tự quan sát được có thể là A, B, A, B, và inbox khử bản trùng.
- **Một bản ghi không bao giờ gửi được sẽ chặn cả relay.** Thứ tự id nghiêm ngặt, dừng ở lỗi đầu tiên và không auto-create topic cộng lại: một dòng outbox luôn thất bại (tên topic gõ sai, bản ghi quá lớn) chặn **toàn bộ** thông điệp ra của service đó vô thời hạn. Hiện chưa có DLQ cho outbox. Biện pháp phòng: tên topic chỉ đến từ hằng số trong code (`SeatMessages`), không từ dữ liệu. Biện pháp vận hành khi xảy ra: tìm dòng kẹt (`select id, topic, left(envelope::text, 80) from outbox where sent_at is null order by id limit 1`), sửa dòng (nếu sai tên topic) hoặc xóa nó (chấp nhận mất thông điệp đó), rồi relay tự chạy tiếp. Log của relay cảnh báo `Outbox publish failed at id N` mỗi nhịp, là tín hiệu để phát hiện.
- **Inbox** (bảng `processed_messages`, khóa chính `(message_id, consumer)`): consumer ghi messageId **trong cùng transaction** với xử lý; `INSERT ... ON CONFLICT DO NOTHING` trả 0 dòng nghĩa là đã xử lý, bỏ qua (và vẫn ack offset).
- **Quy tắc cho producer: `messageId` duy nhất cho MỖI thông điệp.** Khóa inbox là `(message_id, consumer)`, không có loại lệnh hay bookingId, nên một producer dùng lại messageId cho lệnh khác hoặc booking khác bị bỏ qua **im lặng, không có trả lời** (đã đo, xem ADR 0007 mục "Sau review đối kháng"). Booking (4b) phải sinh UUID mới cho từng thông điệp; gửi lại **cùng một** thông điệp (retry) mới giữ nguyên messageId. Seat-inventory không phát hiện vi phạm này.
- **Đầu vào được phản chiếu phải bị chặn kích thước.** Một dòng outbox không gửi được chặn cả relay (điểm trên). Vì vậy seat-inventory từ chối khóa ghế dài hơn 100 ký tự và owner dài hơn 100 ký tự (hoặc chứa NUL) bằng `INVALID_SEAT_REQUEST` **không phản chiếu giá trị**, và cắt `message` của mọi trả lời lỗi còn 200 ký tự. Booking cũng phải giới hạn độ dài khóa ghế trước khi gửi (phòng thủ nhiều lớp), và mọi service sau này phải giữ nguyên tắc: không đưa dữ liệu client vào trả lời mà không cắt. Thư viện cắt `traceId` của mọi envelope gửi đi còn tối đa 100 ký tự trong `OutboxWriter.write` (cắt chứ không từ chối, vì traceId chỉ để đối chiếu log), và bản ghi lỗi quá lớn để đẩy nguyên vẹn sang `<topic>.DLT` được đẩy sang DLT dưới dạng bản thu gọn (cùng key cắt 100 ký tự, JSON nhỏ, không stack trace) để partition của topic nguồn không bị kẹt mãi (ADR 0009, Task 5b).
- **Mỗi service tự sở hữu bảng**: thư viện libs/messaging cung cấp DDL tham chiếu (tài liệu hóa, có test) nhưng từng service tạo bảng bằng migration Flyway **của mình**; test của service so sánh cột với DDL tham chiếu để phát hiện lệch.
- **Dọn bảng** (xóa outbox đã gửi, processed_messages cũ) hoãn có chủ ý; ghi vào danh sách hoãn.

## 7. Quy tắc lỗi

| Loại | Ví dụ | Xử lý |
|---|---|---|
| **Lỗi nghiệp vụ** | SEAT_ALREADY_HELD, SEAT_NOT_FOUND, INVALID_SEAT_REQUEST, HOLD_EXPIRED, HOLD_ID_REUSED, HOLD_NOT_FOUND, HOLD_ALREADY_CONFIRMED, CARD_DECLINED | Thành **trả lời** (`...Failed`), ghi outbox cùng transaction với dòng inbox, thông điệp được **tiêu thụ** (commit offset). Không retry, không DLT |
| **Lỗi kỹ thuật** | DB sập, deadlock không xử lý được, lỗi mạng, bug | Transaction của handler rollback hoàn toàn (không có dòng inbox, không có trả lời); consumer retry **chặn** tại chỗ (tối đa 3 lần xử lý gồm lần đầu, cách 1 s), hết lần thì đẩy sang `<topic>.DLT` |
| **Thông điệp hỏng** | JSON sai, type lạ, thiếu bookingId | Không retry (vô ích); đẩy thẳng DLT |

Hai điểm bắt buộc cho handler (cần spike ở 4a vì không biết trước khi chạy): (1) lỗi nghiệp vụ trong `HoldService` không được làm transaction của handler rollback-only, vì dòng inbox và trả lời lỗi phải commit; (2) từ giai đoạn 3, gửi lại lệnh của hold đã chết **ném** HOLD_EXPIRED; handler phải biến nó thành `SeatsHoldFailed` chứ không để thành lỗi kỹ thuật.

**Retry: chặn tại chỗ thay vì retry topic** (lệch khỏi bản review, có chủ ý). Retry topic không chặn partition nhưng cho các thông điệp sau của **cùng key** vượt qua thông điệp đang chờ retry, tức phá thứ tự theo key (ví dụ ReleaseSeats vượt qua HoldSeats đang retry). Retry chặn giữ thứ tự và đơn giản hơn (ít topic, ít container hơn trên máy 16 GB), đổi lại một thông điệp lỗi kỹ thuật chặn partition tối đa ~3 s. Chấp nhận. Nếu số đo sau này cho thấy chặn đầu hàng đáng kể, thêm retry topic là thay đổi cục bộ trong cấu hình consumer.

## 8. Phiên bản và hạ tầng (đã kiểm ngày 2026-12-20)

- spring-boot-starter-kafka 4.2.1 -> spring-kafka 4.2.1, kafka-clients 4.4.0 (dependency:tree trên BOM Boot 4.2.1).
- Testcontainers 2.0.5: `org.testcontainers.kafka.KafkaContainer` (javap). **Phát hiện**: image Compose hiện tại `apache/kafka:3.9.0` **không khởi động** dưới `KafkaContainer` (live probe: "advertised.listeners cannot use the nonroutable meta-address 0.0.0.0"); 3.9.1 và 4.0.0 chạy. Compose và test cùng ghim `apache/kafka:3.9.1`. kafka-clients 4.4.0 nói chuyện được với broker 3.9.1 (live probe: gửi idempotent, acks=all thành công).
- Producer: `buffer.memory` nhỏ và fetch size của consumer bị chặn để vừa 512 MiB của container (mục tiêu seat-inventory dưới 80 phần trăm, đã đo 71,9 phần trăm ở giai đoạn 3); số liệu và phương án dự phòng nằm trong kế hoạch 4a.

## 9. Sweeper và facts

Sweeper chọn hold ACTIVE đã quá hạn, **khóa dòng hold bằng `FOR UPDATE SKIP LOCKED`** (confirm đã khóa dòng hold trước, nên hai bên loại trừ nhau), nhả ghế, tăng `updated_seq`, đặt hold RELEASED và ghi fact `SeatsReleased(reason=EXPIRED)` vào outbox, tất cả trong một transaction. Hệ quả: confirm và sweeper không thể cùng thắng (không có "SOLD kèm sự kiện nhả").

Điều này sửa phát hiện của giai đoạn 3 "version của snapshot không đổi khi hold hết hạn" (ADR 0005, mục Known, deferred) **chỉ từ lúc sweeper chạy**: giữa lúc hold hết hạn và lần quét kế, snapshot vẫn hiển thị ghế đã quá hạn là AVAILABLE (đọc hiệu lực, ADR 0004 mục 7) nhưng version chưa nhảy. Chu kỳ quét ngắn (mặc định 5 s) giảm khoảng này, không xóa nó.

## 10. Test hợp đồng

Spec 7 hứa message pact cho Kafka. Chúng **đến ở 4b**, khi booking là consumer đầu tiên của `seat-inventory.replies` và producer đầu tiên của `seat-inventory.commands`; 4a không đổi file pact nào (`pacts/` giữ nguyên). Trong 4a, hợp đồng được giữ bằng test tích hợp với Kafka thật (payload dựng bằng JSON thô trong test, không dùng lớp của chính service, để đổi tên trường làm test đỏ).

## Hậu quả và hoãn có chủ ý

- libs/messaging thành module Maven thứ tư; mọi Dockerfile và workflow Maven phải biết nó (kế hoạch 4a liệt kê).
- Hoãn: dọn outbox/inbox; Debezium/CDC (bài tập nâng cao); retry topic; tracing thật; client credentials giữa service; Redis cache đọc; kiểm `aud`/`azp`.
- Rủi ro đã biết: seat-inventory đã dùng 71,9 phần trăm bộ nhớ trước khi thêm client Kafka; có thể phải tăng limit hoặc giảm heap, quyết theo số đo ở 4a, không đoán.
