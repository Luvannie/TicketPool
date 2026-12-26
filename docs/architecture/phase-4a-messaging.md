# Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka

Mục tiêu: seat-inventory nhận lệnh giữ, xác nhận, nhả ghế qua Kafka và trả lời **đúng một lần** dù thông điệp bị giao lại, dù lệnh thất bại, dù tiến trình chết giữa chừng. Booking và payment (4b) chưa tồn tại: lệnh trong test và trong `scripts/verify-phase4a.sh` do script gửi tay. Hợp đồng đầy đủ của cả giai đoạn 4 ở docs/adr/0006; lệch so với kế hoạch và số đo thật ở docs/adr/0007.

Các sơ đồ dưới đây vẽ tay từ mã và cấu hình đã đọc (graphify không thấy luồng Kafka). Chúng **chưa được render thử** (không kéo được ảnh mermaid-cli); nhãn đã được đặt trong dấu nháy để tránh ký tự làm hỏng cú pháp.

## Vị trí trong hệ thống

```mermaid
flowchart LR
  booking["Booking: giai đoạn 4b"]:::later -- "seat-inventory.commands" --> k[("Kafka")]
  k -- "commands" --> inv["seat-inventory"]
  inv -- "replies, facts" --> k
  k -. "replies" .-> booking
  k -. "facts" .-> rt["realtime: giai đoạn 5"]:::later
  inv --> pg[("Postgres inventory:<br/>seat, hold, outbox, processed_messages")]
  classDef later stroke-dasharray: 5 5,color:#888
```

Topic (khai báo bằng `NewTopic`, RF 1, broker `apache/kafka:3.9.1` **không** auto-create):

| Topic | Key | Partition | Ai ghi | Ai đọc |
|---|---|---|---|---|
| seat-inventory.commands | bookingId | 3 | booking (4b) | seat-inventory, group `seat-inventory` |
| seat-inventory.replies | bookingId | 3 | seat-inventory | booking (4b) |
| seat-inventory.facts | eventId | 3 | seat-inventory | realtime (giai đoạn 5) |
| seat-inventory.commands.DLT | giữ key gốc | 1 | spring-kafka | không ai, đọc tay |

Lệnh: `HoldSeats`, `ConfirmSeats`, `ReleaseSeats`. Trả lời (đúng một cho mỗi lệnh): `SeatsHeld` / `SeatsHoldFailed`, `SeatsConfirmed` / `SeatsConfirmFailed`, `SeatsReleased` / `SeatsReleaseFailed`. Sự kiện ghế (facts): `SeatsHeld`, `SeatsSold`, `SeatsReleased` (kèm `reason` là `RELEASED` hoặc `EXPIRED`), mỗi cái mang `eventId, seats, version`, không có bookingId hay owner, và **không mang traceId** (traceId của lệnh chỉ được chép sang trả lời). Tên trùng giữa replies và facts là có chủ ý: `type` chỉ duy nhất trong một topic.

Không có JWT trên Kafka: `owner` là dữ liệu trong `HoldSeats` (booking điền từ `jwt.sub`), seat-inventory chỉ lưu, không kiểm. Kiểm ai được xem hay hủy booking nằm ở REST của booking (4b).

## Một lệnh đi qua hệ thống

```mermaid
sequenceDiagram
  participant K as Kafka commands
  participant L as SeatCommandListener
  participant H as SeatCommandHandler
  participant DB as Postgres
  participant R as OutboxRelay
  participant KR as Kafka replies và facts
  K->>L: HoldSeats, key là bookingId
  L->>H: handle envelope
  H->>DB: BEGIN
  H->>DB: INSERT processed_messages ON CONFLICT DO NOTHING
  alt đã có, tức là giao lại
    H->>DB: COMMIT, bỏ qua, không trả lời lần hai
  else lần đầu
    H->>DB: SAVEPOINT, HoldService chạy PROPAGATION_NESTED
    alt giữ được ghế
      H->>DB: UPDATE ghế, INSERT hold, INSERT outbox fact SeatsHeld
    else lỗi nghiệp vụ
      H->>DB: ROLLBACK TO SAVEPOINT
    end
    H->>DB: INSERT outbox trả lời SeatsHeld hoặc SeatsHoldFailed
    H->>DB: COMMIT
  end
  L-->>K: ack offset, ack-mode record
  loop khi hết việc thì ngủ 300 ms
    R->>DB: BEGIN, pg_try_advisory_xact_lock
    R->>DB: SELECT outbox chưa gửi ORDER BY id LIMIT 100
    R->>KR: gửi từng bản ghi, chờ ack tối đa 5 s
    R->>DB: UPDATE sent_at cho các bản ghi đã ack, COMMIT
  end
```

Ba loại lỗi (ADR 0006 mục 7):

| Loại | Ví dụ | Kết quả |
|---|---|---|
| Nghiệp vụ | SEAT_ALREADY_HELD, HOLD_EXPIRED, HOLD_NOT_FOUND | Thành trả lời `...Failed`, dòng inbox và trả lời **được commit**, offset được ack, không vào DLT |
| Kỹ thuật | DB sập, deadlock, bug | Không COMMIT nên dòng inbox cũng mất. Consumer retry **chặn tại chỗ**: 3 lần xử lý gồm lần đầu, cách 1 s, rồi sang `seat-inventory.commands.DLT` |
| Thông điệp hỏng | JSON sai, type lạ, thiếu bookingId, key khác bookingId trong payload | `MalformedMessageException`, không retry, thẳng DLT |

Retry chặn thay vì retry topic vì retry topic cho thông điệp sau của cùng key vượt qua thông điệp đang chờ, tức phá thứ tự theo bookingId. Đổi lại một lỗi kỹ thuật chặn partition khoảng 2 s (hai lần chờ 1 s).

### Relay: lệch có chủ ý khỏi spec 4.5

Spec 4.5 nêu `SELECT ... FOR UPDATE SKIP LOCKED` theo lô với nhiều relay song song. Mã thật dùng **một relay mỗi service**, giữ `pg_try_advisory_xact_lock` mức transaction, gửi tuần tự theo id và chờ ack từng bản ghi, dừng ở lỗi đầu tiên và chỉ đánh dấu những bản ghi đã ack trước đó. Lý do: nhiều relay gửi đồng thời có thể làm hai thông điệp cùng key đến Kafka sai thứ tự. Cái giá: thông lượng của relay **chưa đo** (giai đoạn 6), và một dòng outbox luôn thất bại (tên topic sai, bản ghi quá lớn) chặn **toàn bộ** thông điệp ra của service đó cho đến khi sửa tay; chưa có DLQ cho outbox. Cách xử lý ở ADR 0006 mục 6.

Id outbox lấy lúc INSERT, không phải lúc commit, nên "thứ tự id" không bằng "thứ tự commit". Với trả lời theo bookingId thì đúng vì một consumer thread commit xong mới đọc bản ghi kế của cùng key. Facts theo eventId **không** có bảo đảm thứ tự: consumer dựa vào `version`.

## Sweeper

```mermaid
sequenceDiagram
  participant S as ExpirySweeper
  participant DB as Postgres
  Note over S: SweeperScheduler gọi mỗi 5 s sau khi nhịp trước xong
  S->>DB: BEGIN
  S->>DB: SELECT hold ACTIVE quá hạn FOR UPDATE SKIP LOCKED LIMIT 50
  S->>DB: nhả ghế bằng UPDATE RETURNING, tăng updated_seq
  S->>DB: hold thành RELEASED
  S->>DB: INSERT outbox fact SeatsReleased reason EXPIRED, nếu có ghế thật sự được nhả
  S->>DB: COMMIT
```

Nếu một nhịp xử lý đủ 50 hold thì scheduler quét tiếp ngay. Sweeper **không** trả lời booking: hold hết hạn lặng lẽ, booking tự phát hiện bằng timeout hoặc bằng `SeatsConfirmFailed(HOLD_EXPIRED)`.

Confirm khóa dòng hold trước. Sweeper khóa dòng hold bằng `FOR UPDATE SKIP LOCKED`, nên với một hold đang bị confirm giữ, sweeper hoặc bỏ qua nó hoặc (nếu chờ) đánh giá lại `status = 'ACTIVE'` và thấy đã CONFIRMED. Chỉ một bên thắng.

Sweeper sửa việc "version của snapshot không đổi khi hold hết hạn" (ADR 0005) **chỉ từ lúc nó chạy**: trong tối đa một chu kỳ quét (5 s) snapshot vẫn coi ghế quá hạn là trống mà version chưa nhảy.

## Chứng cứ và giới hạn (đo thật, ADR 0007)

Số test (surefire, `mvn -B test`): messaging 22, gateway 4, event-catalog 36, seat-inventory 96. Test dùng Postgres và Kafka thật qua Testcontainers.

| Cơ chế | Đột biến thử | Kết quả đo |
|---|---|---|
| Advisory lock của relay | thay bằng `locked = true` | 2 test relay đỏ |
| Savepoint (NESTED) | đổi sang REQUIRED | 6 test handler và 3 test Kafka đỏ |
| Inbox | `firstDelivery` bỏ qua | 8 test đỏ |
| Sweeper loại trừ confirm | bỏ cả `FOR UPDATE SKIP LOCKED` | `ConfirmSweeperRaceTest` đỏ, 26 vi phạm trên 60 vòng |
| Thứ tự `ORDER BY id` của relay | bỏ `order by id` | **không test nào đỏ**: không được chứng minh, giữ làm phòng thủ |
| `SKIP LOCKED` riêng | bỏ `SKIP LOCKED`, giữ `FOR UPDATE` | **race test vẫn xanh**: bất biến do `FOR UPDATE` giữ, `SKIP LOCKED` chỉ để sweeper khỏi chờ, test không chứng minh riêng nó |
| `setCommitRecovered(true)` | đổi thành false | không test nào đỏ: cờ không có tác dụng quan sát được ở cấu hình hiện tại |

Chưa kiểm: workflow GitHub chưa chạy thật; outbox còn tồn khi broker chết rồi sống lại; hold hết hạn thật sau 10 phút (script đẩy `expires_at` về quá khứ); thông lượng relay.

## Khởi động và bộ nhớ

Broker tắt auto-create topic, nên service khởi động mà thiếu topic sẽ sống điếc nhưng báo khỏe (đã đo). Vì vậy `spring.kafka.admin.fail-fast: true` và `restart: on-failure` trong Compose: không tạo được topic thì chết và thử lại.

seat-inventory với client Kafka: 401.1 MiB trên giới hạn 512 MiB, tức **78.3 phần trăm**, dưới mục tiêu 80 phần trăm (409.6 MiB) đúng 8.5 MiB. Một mẫu, máy dev; xem docs/runbooks/resource-baseline.md. Biên mỏng, coi là có nguy cơ.

## Phân tầng trong seat-inventory

| Package | Vai trò | Quy tắc (ArchitectureTest) |
|---|---|---|
| app | HoldService, ExpirySweeper, cổng SeatEventPublisher | không biết messaging, Kafka, libs/messaging |
| messaging | SeatCommandListener, SeatCommandHandler, OutboxSeatEventPublisher, topic, DLT | chỉ messaging và config được dùng Kafka và libs/messaging; messaging chỉ gọi app |
| persistence | SeatRepository, HoldRepository | như giai đoạn 3 |
| config | MessagingWiring, SweeperScheduler | nối dây |

## Bản đồ tới code

| Muốn hiểu | Mở |
|---|---|
| Envelope, outbox, relay, inbox | libs/messaging/src/main/java/dev/ticketpool/messaging/ |
| Vì sao handler không bị rollback-only | HoldService (PROPAGATION_NESTED) và SeatCommandHandlerTest |
| Retry chặn và DLT | libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java (bean kafkaErrorHandler), DegradingDeadLetterRecoverer.java (DLT thu gọn, dòng WARN mỗi bản ghi) |
| Hợp đồng topic, type, mã lỗi | docs/adr/0006-messaging-and-saga-contract.md, SeatMessages.java |
| Chạy thử bằng tay | bash scripts/verify-phase4a.sh |
