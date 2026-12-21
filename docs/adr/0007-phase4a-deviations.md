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

## Task 6 – Handler, listener, retry chặn, DLT

Đo thật (JDK 25.0.5, Postgres 17 và Kafka 3.9.1 thật):

- Mã nguồn do lần chạy trước để lại đã được đối chiếu từng byte với mã trong kế hoạch: `SeatCommandHandler`, `SeatCommandListener`, `KafkaErrorHandlingConfig`, `SeatCommandHandlerTest` giống hệt. `SavepointSpikeTest` bị xóa đúng như kế hoạch (spike chuyển vào `SeatCommandHandlerTest`).
- TDD: bỏ ba lớp main tạm thời, `test-compile` đỏ `cannot find symbol: class SeatCommandHandler`; khôi phục rồi chạy: `SeatCommandHandlerTest` 11 xanh, `SeatCommandKafkaTest` 10 xanh (kế hoạch ghi 7; thêm 3, xem dưới).
- Toàn bộ chạy ba lần liên tiếp (`mvn -B -pl services/seat-inventory -am test`): cả ba `BUILD SUCCESS`, messaging 22 và seat-inventory 88 mỗi lần, tổng 2:11, 2:05, 2:04 phút (`SeatCommandKafkaTest` 61.8 s, 62.2 s, 61.4 s; `HoldConcurrencyTest` ~17.3 s). Không có flake. gateway 4, event-catalog 36 không đổi. Chưa giải thích được vì sao các context không giành partition của nhau (bộ chạy có 4 context Spring khởi động); chỉ biết là xanh ba lần, không khẳng định an toàn.
- Đầu-cuối thật: `holdCommandYieldsASeatsHeldReplyAndAFactWithoutBookingData` gửi thông điệp thật vào `seat-inventory.commands` (Kafka Testcontainers) và đọc `SeatsHeld` từ `seat-inventory.replies` và `seat-inventory.facts`.
- UNVERIFIED nay đã đo, `setCommitRecovered` sau khởi động lại: test `aRecoveredPoisonMessageIsNotRedeliveredAfterTheConsumerRestarts` (dừng rồi chạy lại container) xanh: thông điệp độc không được giao lại và DLT vẫn đúng 1 bản. Nhưng test này CÓ KHÔNG RĂNG đối với cờ: đổi `setCommitRecovered(true)` thành `false` thì cả 10 test vẫn xanh (offset vẫn được container commit theo chế độ ack mặc định). Cờ này không có tác dụng quan sát được ở cấu hình hiện tại; giữ `true` theo kế hoạch.
- Răng (mỗi đột biến chạy thật, hoàn tác, `git diff` của file rỗng):
  - `HoldService` NESTED thành REQUIRED: 6 test `SeatCommandHandlerTest` đỏ (`holdOfATaken...`, `redelivering...`, `aDeadHoldReplay...`, `deadlockInside...` và 2 lỗi khác) cùng 3 test Kafka đỏ (`aTakenSeat...`, `everyBusinessFailure...`, `aRedeliveredBusinessFailure...`).
  - Bỏ `inbox.firstDelivery` (`if (false)`): 8 test đỏ (4 handler, 4 Kafka, gồm `redelivering...` và `theSameMessageDeliveredTwice...`).
  - Bỏ `addNotRetryableExceptions`: `aMalformedMessage...` vẫn xanh (đúng như kế hoạch dự đoán; chỉ chậm hơn, không phải bằng chứng cho "không retry").
  - Handler ném lại `InventoryException` của hold thay vì trả lời lỗi: `aTakenSeat...` và `everyBusinessFailure...` đỏ. Lưu ý: chúng đỏ ở khẳng định thiếu trả lời, trước khi tới khẳng định đếm DLT; không có đột biến nào chứng minh riêng khẳng định "DLT rỗng".
  - `setCommitRecovered(false)`: không test nào đỏ (xem trên).

Lệch so với kế hoạch:
1. `SeatCommandKafkaTest` có 10 test thay vì 7. Thêm: `everyBusinessFailureIsOneReplyAndNeverReachesTheDeadLetterTopic` (đếm DLT = 0 cho hold ghế đã bị giữ, replay hold chết, confirm sau hết hạn, release sau confirm, và 9 dòng inbox), `aRedeliveredBusinessFailureProducesNoSecondReply` (gửi 3 lần cùng messageId), `aRecoveredPoisonMessageIsNotRedeliveredAfterTheConsumerRestarts`. Lý do: yêu cầu chứng minh lỗi nghiệp vụ được tiêu thụ và không bao giờ sang DLT, và giải quyết UNVERIFIED `setCommitRecovered`.
2. Tổng seat-inventory là 88, không phải 78 của kế hoạch (71 sau Task 5 trừ 4 spike cộng 11 và 10 = 88).
3. Không cần thuộc tính `autoStartup` cho listener: bộ xanh ba lần.

## Task 7 – Sweeper và race với confirm

Đo thật (JDK 25.0.5, Postgres 17 và Kafka 3.9.1 thật):

- TDD: viết `SweeperTest` và `ConfirmSweeperRaceTest` trước; `test-compile` đỏ `cannot find symbol: class ExpirySweeper` (chỉ thiếu lớp đó). Sau khi hiện thực: seat-inventory `Tests run: 96, Failures: 0, Errors: 0` (88 + 7 SweeperTest + 1 race), messaging 22.
- `ConfirmSweeperRaceTest` chạy bốn lần với mã đúng (một lần trong bộ đầy đủ, ba lần riêng): `RACE confirmed/lost` = 44/16, 47/13, 46/14, 43/17; không vi phạm; mỗi lần khoảng 23 s (kế hoạch ước 10 đến 20 s). Cả hai kết quả đều xảy ra mỗi lần.
- Răng A (bỏ cả `.forUpdate().skipLocked()` trong `lockExpiredActive`): race test ĐỎ, **26 vi phạm trên 60 vòng**, tất cả dạng `confirm won but hold=RELEASED seat=SOLD releaseFacts=0 soldFacts=1` (ghế đã bán mà hold bị ghi đè RELEASED). Kế hoạch đo 22; số khác nhau giữa các lần chạy vì test phụ thuộc thời gian. Đã hoàn tác.
- Răng B (giữ `FOR UPDATE`, chỉ bỏ `SKIP LOCKED`): race test **vẫn XANH** (49/11, không vi phạm). Đúng lý thuyết: ở READ COMMITTED, `FOR UPDATE` chờ khóa rồi đánh giá lại `status = 'ACTIVE'` trên dòng đã CONFIRMED nên bỏ qua nó. Vậy bất biến confirm-vs-sweeper do `FOR UPDATE` (kết hợp khóa hold phía confirm) giữ; `SKIP LOCKED` chỉ để sweeper không chờ. Test KHÔNG chứng minh được `SKIP LOCKED` riêng.
- Răng C (bỏ `FOR UPDATE` ở `findForUpdate` phía confirm/release): race test ĐỎ nhưng dạng lỗi, không phải vi phạm bất biến: `DeadlockLoserDataAccessException: deadlock detected` trong `SeatRepository.release` (confirm khóa ghế trước hold, sweeper khóa hold rồi ghế). Đã hoàn tác.
- Răng D (A áp lên `SweeperTest`): `twoSweepersRunningAtOnceReleaseOneExpiredHoldWithExactlyOneFact` ĐỎ ở vòng 0 (`hold handled by exactly one sweeper`: hai sweeper cùng xử lý một hold). Lưu ý: số fact vẫn là 1 vì lần nhả thứ hai không giải phóng ghế nào nên không phát fact; ràng buộc "mỗi hold một sweeper" là khẳng định tổng số hold đã xử lý bằng 1.
- Hoàn tác từng đột biến được kiểm: `git diff --stat` chỉ còn `HoldRepository.java | 11 +++` (phương thức mới `lockExpiredActive`).
- Đã kiểm bằng `SweeperTest` (7 test): hold hết hạn được nhả, ghế AVAILABLE, hold RELEASED, `updated_seq` tăng, version của snapshot (qua `SeatSnapshotService`) tăng, đúng một fact `SeatsReleased` mang `"version"` bằng version snapshot mới và `"reason": "EXPIRED"`, không chứa holdId; hold còn sống không bị đụng; quét hai lần vẫn một fact; ghế đã bị hold khác giữ không nằm trong fact; hold CONFIRMED không bị quét.

Lệch so với kế hoạch:
1. Thêm hai test vào `SweeperTest` (7 thay vì 5; tổng seat-inventory 96, không phải 84 của kế hoạch vốn dựa trên cơ sở 78): version của fact khớp snapshot sau khi quét, và hai sweeper chạy đồng thời trên cùng một hold hết hạn (30 vòng).
2. **Giới hạn của bản sửa phát hiện giai đoạn 3** ("version của snapshot không đổi khi hold hết hạn", ADR 0005 mục Known, deferred): sweeper chỉ sửa điều này **từ lúc nó chạy**, tức trễ tối đa một chu kỳ quét (mặc định `inventory.sweeper.interval` = PT5S). Giữa lúc hold hết hạn và nhịp quét kế, snapshot vẫn coi ghế quá hạn là trống mà version chưa nhảy; `SweeperTest` chỉ chứng minh version nhảy SAU `sweepOnce()`. Không phát hành bản sửa nào cho khoảng trễ đó.
3. Sweeper không trả lời booking (ADR 0006 mục 3.2).
4. UNVERIFIED còn lại: `SweeperScheduler` (`@Scheduled`, mặc định bật) chưa được chạy thật trong test nào (các test đặt `inventory.sweeper.enabled=false`); chỉ `sweepOnce()` được kiểm. Task 8 kiểm trên stack thật.

## Task 8 – Compose, chạy thật, đo bộ nhớ

Đo thật trên stack Compose (profile core), JDK 25.0.5, Docker Desktop, một máy dev. Đây là lần đầu mã chạy với Kafka thật trong Compose.

Tạo lại stack và topic:

- `docker compose config -q` ok. `up -d --build` exit 0; 7 container, `RestartCount` = 0 và không OOM cho cả 7 sau khởi động. Kafka `apache/kafka:3.9.1` lên khỏe, log broker `auto.create.topics.enable = false`.
- `kafka-topics --list` có đúng `seat-inventory.commands` (3 partition), `seat-inventory.commands.DLT` (1), `seat-inventory.facts` (3), `seat-inventory.replies` (3), RF 1, cộng `__consumer_offsets`. Log seat-inventory không có `Could not configure topics` ở lần khởi động đó. `Started SeatInventoryApplication in 6.786 seconds`.
- Lần `up` đầu có một lỗi thoáng qua: `Conflict. The container name "/771bc08292ca_ticketpool-event-catalog-1" is already in use` (container đổi tên còn sót của lần recreate trước); compose tự giải quyết, `up` exit 0 và event-catalog chạy.
- `SweeperScheduler` (`@Scheduled`, chưa từng chạy thật trước Task 8): đã chạy trong container ngay sau khi khởi động (log `scheduling-1` của jOOQ) và nhả hold hết hạn thật trong `verify-phase4a.sh` (xem dưới). UNVERIFIED trước đó nay đã đo.

`scripts/verify-phase4a.sh` (chạy thật 4 lần, `PASS phase 4a messaging` cả 4 (3 lần liền không reset giữa các lần, lần 4 sau reset inventory); mỗi lần khoảng 160 giây (đo 164 s) vì mỗi lần đọc topic là một JVM console consumer):

- HoldSeats thật vào `seat-inventory.commands` bằng console producer: trả lời `SeatsHeld` trong `seat-inventory.replies`, fact `SeatsHeld` cộng đúng một trong `seat-inventory.facts` (không có bookingId), snapshot qua gateway :8080 thấy `H`.
- HoldSeats xung đột: `SeatsHoldFailed:SEAT_ALREADY_HELD`, offset cuối của `.DLT` không đổi (0 trước và sau).
- Hết hạn: script đẩy `hold.expires_at` về quá khứ bằng psql (không chờ 10 phút TTL, đây là mô phỏng thời gian, không phải chờ thật) rồi KHÔNG gửi lệnh nào; `SweeperScheduler` nhả trong nhịp quét (PT5S), một fact `SeatsReleased` với `reason=EXPIRED` và `version` bằng version snapshot, snapshot về `A`, booking không nhận trả lời nào từ sweeper.
- ReleaseSeats bằng lệnh: `SeatsReleased` trả lời, fact `reason=RELEASED`, snapshot `A`.
- verify-phase1 và verify-phase3 cũng PASS trên stack mới. Web e2e sau khi reset catalog và inventory theo runbook: `6 passed (13.5s)`.
- Tải bộ nhớ: 200 `ReleaseSeats` cho hold không tồn tại chạy hết đường consumer, inbox, outbox, relay; `outbox` `sent = total = 224` sau 20 giây (không thông điệp kẹt).

Lệch so với kế hoạch (script):

1. Git Bash trên Windows đổi `/opt/kafka/bin` thành `C:/Program Files/Git/opt/...` nên `docker exec` hỏng. Script dùng `env MSYS_NO_PATHCONV=1 docker compose` (chỉ cho docker; đặt export toàn script làm hỏng `curl -o /dev/null`, exit 23, đã đo).
2. Kế hoạch chỉ yêu cầu hold, hold xung đột, release. Thêm: kiểm DLT rỗng, kiểm fact trên topic facts, bước sweeper hết hạn (yêu cầu của lần chạy này), và chạy lại được (bookingId mới, kết thúc với ghế trống). Điều kiện đầu vẫn là ghế A:1:1 trống: `scripts/demo-inventory.sh` (do e2e chạy) giữ A:1:1 nên cần reset inventory theo runbook trước khi chạy lại.
3. Kỳ vọng không đổi; không sửa kỳ vọng nào.

Khởi động khi broker không tới được (quan sát thật, chưa quyết định từ trước):

| Tình huống | Kết quả đo |
|---|---|
| A. `stop kafka` (container dừng, DNS `kafka` biến mất) rồi restart seat-inventory, cấu hình cũ | Crash. `KafkaAdmin` chỉ log `Could not create admin` (không chết), nhưng tạo consumer của listener ném `No resolvable bootstrap urls`, `Application run failed`. Container `exited`, `RestartCount=0` vì Compose không có chính sách restart. Không tự lành khi bật lại Kafka. |
| B. broker tồn tại nhưng không trả lời (`docker pause`, Kafka mới chưa có topic), `fail-fast` mặc định (false) | Lên được sau 19.6 giây, `/actuator/health` UP, log `Could not configure topics`. Sau `unpause` 75 giây: broker vẫn chỉ có `__consumer_offsets`, topic KHÔNG bao giờ được tạo, consumer cảnh báo `UNKNOWN_TOPIC` mỗi giây. Dịch vụ điếc mà báo khỏe: chặn bởi auto-create tắt. |
| C. như B nhưng `spring.kafka.admin.fail-fast: true` và `restart: on-failure` | Crash lặp (`IllegalStateException: Could not configure topics`, RestartCount 0 lên 6 trong khoảng 2 phút). Sau `unpause` lên trong 15 giây (`Started ... in 5.29 seconds`), đủ 4 topic. |
| D. như A nhưng có `restart: on-failure` | Container lặp restart khi Kafka dừng (RestartCount 5), sau `start kafka` tự lên và health UP; outbox `sent = total = 224`. Chưa thử với outbox còn tồn trong lúc broker chết (không có lệnh nào được gửi lúc đó). |

Quyết định từ quan sát: `fail-fast: true` (đổi so với mặc định false, đúng nhánh B, đo được) và `restart: on-failure` cho seat-inventory. Lý do: với auto-create tắt, khởi động không có topic là trạng thái không hợp lệ; thà chết và thử lại còn hơn sống điếc với health UP. Kế hoạch dự kiến thêm `fail-fast: false`, ngược chiều: mặc định đã là false và chính nó gây ra tình huống B, nên không áp dụng. `operation-timeout: 5s` giữ nguyên (đã có). Không có test tự động cho cấu hình này (kiểm bằng chạy Compose, tình huống B và C ở trên); `mvn -B test` toàn repo sau thay đổi: messaging 22, gateway 4, event-catalog 36, seat-inventory 96, BUILD SUCCESS.

Bộ nhớ (một mẫu mỗi hàng, máy dev, `docker stats --no-stream`): xem `docs/runbooks/resource-baseline.md`. seat-inventory sau khởi động 361.8 MiB, sau tải 401.1 MiB (78.3 phần trăm, dưới 409.6 MiB nhưng chỉ cách 8.5 MiB). Không đổi heap hay giới hạn. Đo trước khi thêm `fail-fast` và `restart` (hai thay đổi không đụng bộ nhớ, nhưng chưa đo lại).

Chưa kiểm: workflow GitHub chưa chạy thật (actionlint exit 0 ở Task 2, không chạy lại); outbox có tồn khi broker chết rồi sống lại (chỉ thử khi outbox rỗng); hold hết hạn thật sau 10 phút (script dùng `expires_at` đẩy về quá khứ).

## Sau review đối kháng (2026-12-21)

Hai phát hiện được chứng minh bằng lần chạy, đã sửa (mỗi cái một commit, test Kafka + Postgres thật viết trước và đã đỏ đúng lý do):

1. **Trả lời lỗi quá lớn chặn relay** (đo: lệnh `HoldSeats` có khóa ghế ~1 MB, 1.048.434 B, broker nhận; `SeatKey.parse` phản chiếu khóa vào `Malformed seat key: ...` nên dòng outbox 1.048.455 B; relay ném `RecordTooLargeException` (`max.request.size` 1048576) mỗi ~300 ms và các dòng sau bị kẹt). Test `anOversizedSeatKeyYieldsOneSmallReplyThatIsSentAndDoesNotBlockTheOutbox` đỏ vì không có trả lời nào đến được (98 dòng log RecordTooLarge). Sửa hai lớp: `HoldService.validate` từ chối khóa ghế dài hơn 100 ký tự trước `SeatKey.parse`, không phản chiếu giá trị (số ghế tối đa mỗi hold đã bị chặn sẵn bởi `max-seats-per-hold`); `SeatCommandHandler` cắt `message` của mọi trả lời lỗi còn 200 ký tự. Nay trả lời nhỏ hơn 2 KB, được gửi, và `HoldSeats` bình thường sau đó vẫn ra `SeatsHeld` cùng fact (không còn dòng outbox `sent_at is null`).
2. **Owner/khóa ghế mà DB không lưu được thì không có trả lời** (đo: owner 101 ký tự hoặc owner/khóa chứa NUL qua `validate`, lỗi `DataIntegrityViolationException` ở insert hold, bị coi là lỗi kỹ thuật, 3 lần rồi DLT, booking không bao giờ nhận trả lời). Test `ownerAndSeatKeyValuesTheDatabaseCannotStoreAreInvalidRequestRepliesNotDeadLetters` đỏ vì không có `SeatsHoldFailed`. Sửa: `validate` kiểm owner (không null, tối đa 100, không NUL; khớp `hold.owner varchar(100)`) và khóa ghế (không NUL); cả ba trường hợp nay là đúng một `SeatsHoldFailed:INVALID_SEAT_REQUEST`, DLT rỗng, một dòng inbox mỗi lệnh.

Biết nhưng hoãn có chủ ý:

3. **Khóa inbox không có loại lệnh** (đo: `ConfirmSeats` dùng lại messageId của một `HoldSeats` đã xử lý, và `HoldSeats` của booking khác dùng cùng messageId, đều bị bỏ qua im lặng, không trả lời, offset vẫn commit). Không đổi khóa `(message_id, consumer)`; đưa thành quy tắc hợp đồng ở ADR 0006 mục 6: messageId duy nhất cho mỗi thông điệp, booking (4b) sinh UUID mới cho từng thông điệp. Cũng ghi ở đó: booking phải giới hạn độ dài khóa ghế (phòng thủ nhiều lớp) và một dòng relay không gửi được vẫn chặn outbox nên mọi đầu vào được phản chiếu phải bị chặn kích thước.

Reviewer **không** thăm dò (vẫn chưa kiểm): công bằng của sweeper với 200 hold hết hạn, rebalance giữa lúc handler đang chạy, outbox tồn đọng khi broker chết, tính đơn điệu của `version` trong facts khi đồng thời.

## CI findings after first GitHub run

Lần chạy GitHub đầu tiên của PR #2 đỏ ở hai workflow.

1. **Workflow secrets (gitleaks), 3 phát hiện `generic-api-key`: dương tính giả.** Cả ba nằm trong `graphify-out/.graphify_partition_cache.json`, cache một dòng JSON do công cụ graphify sinh ra (id node đã băm), không phải bí mật. Tái hiện cục bộ với gitleaks v8.24.3 (bản CI): `leaks found: 3`; bản v8.21.2 không bắt. Sửa: `.gitleaks.toml` ở gốc repo, `useDefault = true` và allowlist đường dẫn `graphify-out/`; chỉ đường dẫn đó, không tắt rule. Sau sửa, quét toàn bộ 90 commit của nhánh: `no leaks found` (cả v8.24.3 và v8.21.2). Rò rỉ thật vẫn bị bắt: file thử chứa token dạng GitHub PAT ngoài `graphify-out/` bị rule `github-pat` báo, đã xoá.
2. **Workflow seat-inventory (trivy image), HIGH trong app jar: CVE phụ thuộc thật.** Kafka client thêm ở 4a kéo theo `at.yawk.lz4:lz4-java` 1.11.2 (CVE-2026-106451, sửa ở 1.11.4) và `org.xerial.snappy:snappy-java` 1.1.10.7 (CVE-2026-108106, CVE-2026-93451, sửa ở 1.1.10.9). Sửa: ghim 1.11.4 và 1.1.10.9 trong `dependencyManagement` của pom gốc (mọi module dùng Kafka đều hưởng; chọn đúng phiên bản sửa tối thiểu, đều có trên Maven Central). `mvn dependency:tree` cho messaging và seat-inventory cho thấy hai bản được ghim thắng. Sau sửa: `mvn -B test` messaging 22, gateway 4, event-catalog 36, seat-inventory 99, BUILD SUCCESS; trivy 0.77.0 với lệnh của workflow (`--severity CRITICAL,HIGH --exit-code 1 --ignore-unfixed`) trên ba image seat-inventory, gateway, event-catalog đều 0 lỗ hổng, exit 0.
