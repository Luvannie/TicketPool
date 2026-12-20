# ADR 0007 – Phase 4a deviations and measured results

Trạng thái: đang ghi dần theo từng task của kế hoạch `docs/superpowers/plans/2026-12-20-phase4a-messaging.md`. Mỗi mục: kết quả đo thật, lệch so với kế hoạch và lý do.

## Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`)

| Module | Surefire |
|---|---|
| gateway | Tests run: 4, Failures: 0, Errors: 0, Skipped: 0 |
| event-catalog | Tests run: 36, Failures: 0, Errors: 0, Skipped: 0 |
| seat-inventory | Tests run: 56, Failures: 0, Errors: 0, Skipped: 0 |

Stack Compose đang chạy ảnh cũ (7 container, 13-14 giờ); không đụng tới trước Task 8. Không có lệch.

## Task 1 – Spike savepoint

Kết quả đo (Postgres thật qua Testcontainers, `SavepointSpikeTest`, 4 test):

- Trước khi sửa `HoldService` (REQUIRED): `Tests run: 4, Failures: 0, Errors: 3`.
  - (a) `holdOfATakenSeatYieldsOneFailureReplyAndOneInboxRow`: `UnexpectedRollbackException ... marked as rollback-only`.
  - (b) `redeliveringTheSameMessageYieldsNoSecondReply`: cùng lỗi.
  - (c) `deadlockInsideTheHoldStillCommitsTheFailureReply`: `PSQLException: deadlock detected`, sau đó `25P02 current transaction is aborted` khi ghi trả lời. Handler là nạn nhân deadlock (không bị `assumeTrue` bỏ qua).
  - `jooqAndJdbcClientShareTheTransactionBoundConnection`: xanh ngay (jOOQ và JdbcClient dùng chung một kết nối gắn transaction).
- Sau khi đổi `HoldService` sang `TransactionTemplate` riêng với `PROPAGATION_NESTED`: `Tests run: 4, Failures: 0, Errors: 0, Skipped: 0` (Skipped 0 nghĩa là (c) chạy thật, đã chứng minh được).
- seat-inventory đầy đủ: `Tests run: 60, Failures: 0, Errors: 0` (56 cũ + 4). gateway 4, event-catalog 36 không đổi.

Lệch so với kế hoạch: không có. Phương án dự phòng hai transaction không cần dùng.

## Task 2 – Khung libs/messaging, đóng gói, envelope

Đo thật (JDK 25.0.5):

- TDD: viết `EnvelopeCodecTest` trước; `mvn -B -pl libs/messaging test` đỏ với `COMPILATION ERROR ... cannot find symbol` (chưa có `Envelope`, `EnvelopeCodec`, `MalformedMessageException`). Sau khi hiện thực: `Tests run: 4, Failures: 0, Errors: 0`.
- `dependency:tree`: `spring-kafka 4.2.1`, `kafka-clients 4.4.0`, `jackson-databind 3.1.9`, `testcontainers-kafka 2.0.5` (khớp kế hoạch).
- Ba image build được sau thay đổi (`docker build -q`, exit 0): gateway, event-catalog, seat-inventory; đã xóa ảnh probe.
- Bỏ dòng `COPY libs/messaging/pom.xml libs/messaging/pom.xml` khỏi `services/gateway/Dockerfile`: `docker build` exit 1 ở bước `RUN mvn -q -B -pl services/gateway -am package -DskipTests`. Đã khôi phục; `git diff` của file chỉ còn đúng một dòng `+COPY libs/messaging/pom.xml ...`.
- actionlint (`rhysd/actionlint:latest` qua Docker, toàn bộ workflow): exit 0, không cảnh báo. Workflow GitHub vẫn chưa chạy thật.
- `mvn -B test` toàn repo: messaging 4, gateway 4, event-catalog 36, seat-inventory 60, BUILD SUCCESS.

Lệch so với kế hoạch: không có.

## Task 3 – OutboxWriter và Inbox

Đo thật:

- TDD: viết `TestInfra`, `OutboxWriterTest`, `InboxTest` trước; `mvn -B -pl libs/messaging test` đỏ với `COMPILATION ERROR ... cannot find symbol: class Inbox / class OutboxWriter` (chỉ thiếu hai lớp này). Sau khi hiện thực: `Tests run: 12, Failures: 0, Errors: 0` (Envelope 4, Inbox 5, OutboxWriter 3). Postgres 17 và Kafka `apache/kafka:3.9.1` thật khởi động trong `TestInfra`.
- Răng 1: `Inbox.firstDelivery` luôn `return true` thì `secondDeliveryOfTheSameMessageIsRecognised` và `concurrentDuplicateWaitsForTheFirstAndThenSeesItAsDuplicate` ĐỎ (`Tests run: 12, Failures: 2`), đúng như kế hoạch dự đoán. Đã hoàn tác.
- Răng 2 (thêm, ngoài kế hoạch): bỏ kiểm tra `isActualTransactionActive` ở cả `Inbox` và `OutboxWriter` thì `usingTheInboxOutsideATransactionIsRefused` và `writeOutsideATransactionIsRefused` ĐỎ (Failures: 2). Đã hoàn tác.
- Hoàn tác được kiểm bằng so sánh byte nội dung hai file với đoạn mã trong kế hoạch (file chưa được track nên `git diff` không dùng được): giống hệt.
- Chưa có đột biến riêng cho `rolledBackTransactionLeavesNoMessage`: test này chỉ bảo vệ gián tiếp (ghi ngoài transaction đã bị chặn bởi guard); không có đột biến nào chứng minh nó đỏ riêng.
- `mvn -B test` toàn repo sau task: messaging 12, gateway 4, event-catalog 36, seat-inventory 60, BUILD SUCCESS.

Lệch so với kế hoạch: không có.

## Task 4 – Relay

Đo thật (JDK 25.0.5, Postgres 17 và Kafka 3.9.1 thật):

- TDD: viết `KafkaOutboxPublisherTest` và `OutboxRelayTest` trước; `mvn -B -pl libs/messaging test` đỏ với `COMPILATION ERROR ... cannot find symbol` / `package OutboxPublisher does not exist` (chỉ thiếu các lớp relay). Sau khi hiện thực: `Tests run: 21, Failures: 0, Errors: 0` (Envelope 4, Inbox 5, KafkaOutboxPublisher 3, OutboxRelay 6, OutboxWriter 3).
- Răng 1: `boolean locked = true;` thay cho `pg_try_advisory_xact_lock`: `OutboxRelayTest` `Tests run: 6, Failures: 2` (`skipsTheTickWhileAnotherSessionHoldsTheAdvisoryLock`, `twoRelaysRacingPublishEveryMessageExactlyOnceAndKeepPerKeyOrder` với `[per-key order for key-1]`). Đã hoàn tác.
- Răng 2: bỏ `order by id`: **0 test đỏ** (6/6 xanh). Bộ test này KHÔNG chứng minh `ORDER BY id`; giữ làm phòng thủ (cùng kiểu ADR 0005).
- Răng 3: `id in (:ids)` thành `id <= :last`: 6 test của kế hoạch **vẫn xanh** (không bắt được lỗi này), đúng như kế hoạch suy luận.
- Lệch có chủ ý so với kế hoạch: thêm test thứ 7 `aRowCommittedWithALowerIdWhileTheBatchIsInFlightIsNotMarkedSent` để lấp lỗ hổng răng 3. Một transaction thứ hai chèn hàng id thấp nhưng chưa commit, hàng id cao commit trước; publisher commit hàng thấp ngay trong lúc gửi (sau SELECT, trước UPDATE). Với `id <= :last`: `expected: 1 but was: 0` (hàng thấp bị đánh dấu đã gửi mà chưa gửi). Với `id in`: xanh. Đã hoàn tác; `git diff` của mã nguồn chính rỗng.
- Độ ổn định: `OutboxRelayTest` (7 test) chạy 3 lần liên tiếp, đều `Failures: 0`, lớp mất 14.86 s, 15.11 s, 14.85 s.
- Chết giữa commit và publish: `rowsCommittedBeforeACrashAreSentAfterTheRelayRestarts` mô phỏng bằng cách ghi 10 hàng rồi chỉ khởi động `OutboxRelayLoop` sau đó (không kill tiến trình thật); đủ 10 bản ghi theo thứ tự 1..10 trên topic.
- Mất ack: `aLostAckCausesAResendWithTheSameMessageId` (broker đã lưu, publisher ném lỗi): log `Outbox publish failed at id 18 (ack lost after the broker stored the record); stopping this batch`; topic có 4 bản ghi, 3 messageId khác nhau, nghĩa là giao ít nhất một lần, trùng cùng messageId (consumer dùng inbox để khử trùng).
- `MessagingConfiguration` chưa có test nạp riêng; lần chạy đầu ở Task 5.

## Task 5 – seat-inventory nối vào thư viện, facts

Đo thật (JDK 25.0.5, Postgres 17 và Kafka 3.9.1 thật):

- TDD: viết ba luật ArchUnit và `MessagingSchemaDriftTest` trước. Đỏ: `messagingUsesAppOnly ... failed to check any classes` (đúng điều kế hoạch báo) và `MessagingSchemaDriftTest` NullPointerException (`schema.sql` chưa trên classpath). Viết thêm `SeatFactsTest` (7 test, ngoài kế hoạch) trước khi sửa `HoldService`: đỏ 5/7 (`holdWritesASeatsHeldFactCarryingTheSnapshotVersion`, `confirmWrites...`, `releaseLists...`, `idempotentRepeats...`, `aFailedHoldInsideASavepoint...`); hai test "không có fact" xanh tầm thường trước khi cài đặt, nên có răng chỉ qua đột biến bên dưới.
- Sau khi cài đặt: seat-inventory `Tests run: 71, Failures: 0, Errors: 0` (60 cũ + 3 luật ArchUnit + 1 drift + 7 SeatFactsTest; ArchitectureTest 7). Cả repo: messaging 22, gateway 4, event-catalog 36, seat-inventory 71, BUILD SUCCESS. 60 test cũ (HoldServiceTest 22, HoldConcurrencyTest 5, SavepointSpikeTest 4...) vẫn xanh.
- `HoldConcurrencyTest` chạy riêng 3 lần: 5/5 xanh mỗi lần (14.95 s, 14.87 s, 15.15 s).
- `MessagingConfiguration` nạp lần đầu: context lên được, không cần sửa. Relay chạy thật trong các context test (log `Outbox publish failed ... Interrupted while publishing` một lần khi đóng context đang gửi dở, lành tính). Không có `Could not configure topics` khi broker sống (đã đếm = 0).
- Răng (mỗi đột biến chạy thật, hoàn tác, so sánh nội dung file trước/sau giống hệt):
  - field `Inbox` trong `HoldService`: `onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary` đỏ (1 vi phạm).
  - field `SeatMessages` trong `HoldService`: `appDoesNotKnowAboutMessaging` đỏ.
  - `created_at` đổi thành `created` trong V2: `MessagingSchemaDriftTest` đỏ.
  - `PROPAGATION_REQUIRES_NEW`: `aRolledBackOuterTransactionLeavesNoSeatChangeAndNoFact` đỏ (ghế vẫn HELD, hold đã commit ngoài transaction ngoài).
  - `PROPAGATION_REQUIRED`: `SeatFactsTest` có 1 lỗi `UnexpectedRollbackException ... rollback-only` (test savepoint).
  - `seatsReleased` truyền `hold.seatKeys()` thay vì `freed`: `releaseListsOnlySeatsThatWereReallyFreed...` đỏ.
  - version cố định 0: `holdWritesASeatsHeldFactCarryingTheSnapshotVersion` đỏ.
  - Giới hạn: không có đột biến nào làm `aFailedHoldWithoutAnOuterTransactionWritesNoFact` đỏ riêng (fact và hold cùng nằm trong savepoint, bỏ savepoint thì test khác đỏ trước).
- Khởi động khi Kafka không tới được (UNVERIFIED trong kế hoạch, nay đã đo bằng test thử bỏ đi, `bootstrap-servers=127.0.0.1:1`): context VẪN LÊN (không crash), nhưng `KafkaAdmin` chặn 30 s mặc định rồi log `ERROR Could not configure topics`; tổng khởi động 46.7 s. Topic KHÔNG được tạo và `KafkaAdmin` không thử lại khi broker lên sau, trong khi broker tắt auto-create: service chạy mà thiếu topic. Chưa đặt `spring.kafka.admin.fail-fast` (quyết định cho Task 8: fail-fast để Compose khởi động lại).

Lệch so với kế hoạch:
1. Thêm `spring.kafka.admin.operation-timeout: 5s` vào `application.yaml` (phương án dự phòng của kế hoạch): khởi động khi Kafka chết giảm 46.7 s xuống 21.8 s (đo lại). Còn khoảng 10 s sau lỗi KafkaAdmin chưa truy nguyên.
2. Thêm `SeatFactsTest` (7 test): kế hoạch hoãn test fact sang Task 6, nhưng yêu cầu chứng minh sớm rằng hold bị rollback không ghi fact và fact mang version.
