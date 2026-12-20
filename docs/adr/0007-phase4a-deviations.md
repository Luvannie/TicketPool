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
