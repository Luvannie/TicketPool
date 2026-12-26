# Giai đoạn 4b-2 – booking service Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

status: complete (viết 2026-12-26 23:57 đến 00:27 giờ máy dev; ba spike và kiểm schema đã chạy trong bản sao tạm; mã của booking chưa được biên dịch ở đâu cả, xem "Những gì kế hoạch KHÔNG kiểm được")

**Goal:** dựng service `booking` (REST + saga + deadline job + `booking.events`) nói chuyện với seat-inventory và payment qua Kafka, message Pact hai chiều (hoặc phương án thay thế do spike A quyết), `scripts/verify-phase4b.sh` trên Compose thật.

**Nguồn:** ADR 0008 mục 5-9 là spec (không quyết định lại); ADR 0006 là hợp đồng thông điệp; ADR 0009 là điều 4b-1 đã dạy. Chỗ spec còn hở được đánh số trong "Errata 4b-2" (Task cuối).

**Nhãn:** mỗi khẳng định mang một nhãn: **from-ADR** (chép từ ADR), **measured-in-scratch** (đã chạy trong bản sao tạm `/tmp/tp-4b2/scratch`, KHÔNG phải cây làm việc), **plan** (chưa chạy). Mã chỉ biên dịch trong bản sao tạm thì nói rõ; implementer phải chạy lại trong cây làm việc và relabel.

(Nội dung được ghi dần; phần "Verified facts" ở ngay dưới khi spike xong.)

## Verified facts (đọc trước khi làm)

Nhãn dùng trong file này: **from-ADR** (chép từ ADR 0006, 0008, 0009), **read-in-repo** (đã đọc ở HEAD `c2bd458`, chưa chạy), **measured-in-scratch** (đã chạy trong bản sao tạm `/tmp/tp-4b2/scratch` = `git archive HEAD`, KHÔNG phải cây làm việc; implementer phải chạy lại và đổi nhãn), **measured-live** (lệnh chỉ đọc trên stack Compose đang chạy), **plan** (chưa chạy). Hai nhãn read-in-repo và measured-live là bổ sung so với đề bài, để không gọi việc đọc file là đo. Bằng chứng đầy đủ của ba spike ở `/tmp/tp-4b2/spikes.md` (ngoài repo; implementer Task 0 chép vào ADR 0010).

### Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch)

- **Kết luận: dùng message Pact thật hai chiều, không cần phương án JSON thô.** pact-jvm `4.7.7` (đã là `pact.version` của services/seat-inventory và services/event-catalog). Seat-inventory đã có `au.com.dius.pact.consumer:junit5`; thêm `au.com.dius.pact.provider:junit5` (event-catalog đã dùng) khi cần verify.
- Jar (`jar tf`): `consumer-4.7.7.jar` có `au.com.dius.pact.consumer.MessagePactBuilder`; consumer junit5 có `ProviderType` (ASYNCH); provider junit5 có `MessageTestTarget`.
- Consumer đã biên dịch và chạy (3 test xanh, hai lần liên tiếp): `@ExtendWith(PactConsumerTestExt.class) @PactTestFor(providerName="seat-inventory", providerType=ProviderType.ASYNCH, pactVersion=PactSpecVersion.V4)`; `@Pact(consumer="booking", provider="seat-inventory") V4Pact m(MessagePactBuilder b){ return b.expectsToReceive("a SeatsHeld reply").withMetadata(Map.of("topic","seat-inventory.replies")).withContent(new PactDslJsonBody()...).toPact(V4Pact.class); }`; test method nhận `List<V4Interaction.AsynchronousMessage> messages` và giải mã `messages.get(0).contentsAsString()` bằng `EnvelopeCodec` thật rồi `codec.payload(envelope, <record của consumer>.class)`. Gọi liền một mạch `.object("payload").stringMatcher(..).stringMatcher(..).closeObject()`: `closeObject()` trả `DslPart` nên không gọi tiếp `stringMatcher` sau nó (lỗi biên dịch đã gặp).
- Provider đã chạy (3 test xanh): lớp `@Provider("...") @PactFolder("../../pacts")` `extends InventoryIntegrationTest` (SpringBootTest + Testcontainers, phải cùng package vì lớp gốc package-private), `@BeforeEach setTarget(new MessageTestTarget())`, `@TestTemplate @ExtendWith(PactVerificationInvocationContextProvider.class) void verify(PactVerificationContext c){ c.verifyInteraction(); }`, và `@PactVerifyProvider("a SeatsHeld reply") String seatsHeld()` gọi `SeatCommandHandler.handle(...)` rồi trả `select envelope::text from outbox where topic = ... and message_key = ? order by id desc limit 1`. Tin được kiểm là dòng outbox do mã sản xuất ghi (không dựng tay).
- File pact: `type "Asynchronous/Messages"`, spec 4.0, không timestamp, LF; chạy consumer hai lần rồi `cmp` ra IDENTICAL (một file chứa 3 interaction). Bước CI `git status --porcelain -- pacts` trên Linux chưa chạy trong spike: **unverified: Task 7a và 7b thấy ở lần CI đầu**.
- Matcher đã chạy: `stringMatcher(regex)` cho UUID và ISO-8601; `stringType` cho mã; `integerType("amountMinor", 2500)` sinh số nguyên JSON, `EnvelopeCodec` (từ chối số thực và chuỗi) giải mã thành `Long`; `eachLike("seats", PactDslJsonRootValue.stringType("A:1:1"))` cho mảng chuỗi độ dài bất kỳ (provider trả 3 ghế, ví dụ 1 ghế: PASS). Pact chỉ liệt kê trường consumer ĐỌC; provider thêm trường khác vẫn PASS (đã đo: `eventId` và `seats` của `SeatsHeld` thật không nằm trong pact).
- Răng: đổi `expiresAt` thành `expires` trong tin dựng tay của provider làm provider test đỏ ("body: $.payload Actual map is missing the following keys: expiresAt"). Răng của bản dùng outbox thật chưa chạy: **unverified: Task 7a và 7b teeth step**.
- Chưa đo: hai consumer khác nhau (seat-inventory, payment) cùng đặt pact lên provider `booking` trong một `@PactFolder`; chạy trên Linux.

### Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch)

- **Kết luận: giữ mặc định, không `missing-topics-fatal`, không chỉnh `metadata.max.age.ms`, không `depends_on: service_healthy`.** Ba lần chạy (Testcontainers `apache/kafka:3.9.1` không auto-create, spring-kafka 4.2.1, kafka-clients 4.4.0, container `KafkaMessageListenerContainer` thuần): consumer đã subscribe topic chưa tồn tại nhận partition sau **0,2 đến 1,0 s** kể từ lúc topic được tạo, ở cả ba lần chờ trước khi tạo topic (17 s, 16 s, 96 s): default 712, 989, 215 ms; một container hai topic (một có sẵn, một chưa có) 802, 816, 320 ms; `metadata.max.age.ms=5000` 622, 211, 353 ms. Không phải 5 phút.
- `missingTopicsFatal=true`: `start()` ném `IllegalStateException: Topic(s) [...] is/are not present and missingTopicsFatal is true` sau 370 đến 539 ms; container khởi động sau khi topic đã có nhận partition sau 46 đến 55 ms.
- Hệ quả: booking dùng **một** `@KafkaListener` cho cả hai topic trả lời, Compose giữ `restart: on-failure` như payment (khi broker chưa sẵn sàng, `spring.kafka.admin.fail-fast: true` làm context chết). App container không có healthcheck trong Compose (**read-in-repo** `deploy/compose/compose.yaml`), nên `service_healthy` cũng không dùng được nếu không thêm healthcheck: số đo cho thấy không cần.
- Chưa đo: Boot autoconfig của `@KafkaListener` (spike dùng container thuần), broker khởi động lại giữa chừng. Task 4 có test với Boot thật (topic ngoại tạo sau khi context lên).

### Spike C – sự kiện từ repo và stack

- **Xác thực (read-in-repo).** Seat-inventory: resource server JWT, `realm_access.roles` thành `ROLE_*`, `/actuator/health/**` mở, còn lại `authenticated()` (`services/seat-inventory/.../config/SecurityConfig.java`). Payment: không JWT, chỉ health, còn lại `denyAll()`. Gateway: WebFlux resource server, mọi đường trừ health cần JWT; route `Path=/api/events/**` và `Path=/api/inventory/**`, **không có filter** (không StripPrefix, không TokenRelay) trong `services/gateway/src/main/resources/application.yaml`. Hệ quả: booking phải phục vụ dưới `/api/bookings` và validate JWT lại như seat-inventory; thêm một route `Path=/api/bookings/**`.
- **Hold và topic (read-in-repo).** `inventory.hold-ttl: PT10M`, `max-seats-per-hold: 8`, `sweeper.interval: PT5S`. Topic: `seat-inventory.commands` (3), `.replies` (3), `.facts` (3), `.commands.DLT` (1); `payment.commands` (3), `payment.replies` (3), `payment.commands.DLT` (1); RF 1; group `seat-inventory` và `payment`; `payment.slow-latency: PT15S`. `DegradingDeadLetterRecoverer` đẩy lỗi sang `<topic>.DLT` với partition -1. **measured-live:** `kafka-topics --list` trên `ticketpool-kafka-1` chưa có `seat-inventory.replies.DLT`, `payment.replies.DLT`, `booking.events` (nên booking phải khai báo, xem E2).
- **Database booking (measured-live).** `deploy/compose/postgres/init.sql` (commit `1e1a44b`, commit Compose đầu tiên) tạo user và DB `booking` cùng `payment`. Trên postgres đang chạy (`docker exec` chỉ đọc): `pg_database` có `booking` (chủ `booking`), `pg_roles` có `booking`, DB booking có 0 bảng. Kiểm mật khẩu **đúng cách**: `pg_hba` của image là `trust` cho 127.0.0.1 nên kết nối loopback không chứng minh gì; qua địa chỉ container (scram-sha-256) mật khẩu của init.sql vào được, mật khẩu sai bị từ chối. **Kết luận: không cần bước cấp phát DB; Flyway của booking tạo bảng ở lần chạy đầu trên volume `ticketpool_pgdata` hiện có** (payment đến bằng đúng đường này, ADR 0009 Task 7). Không bao giờ drop volume.
- **Cổng host (measured-live).** `ziptrip-group` giữ 8083 và 9083, `ziptrip-trip` giữ 8084 (`docker ps` và `netstat -ano`). Payment của dự án này ở `127.0.0.1:18083`. Booking: cổng trong container 8084, cổng host `BOOKING_HOST_PORT` (mặc định 8084; trên máy này 18084).
- **Keycloak (read-in-repo).** Client `ticketpool-cli` (public, password grant bật), user `alice` (customer, có claim `email`) và `olivia` (organizer); role `admin` có trong realm nhưng **không có user admin**. Token sống 300 s (from-ADR 0008 mục 3.3): script verify lấy token bằng hàm `token()` của `scripts/verify-phase3.sh` và lấy lại trước mỗi pha.

### Sự kiện khác (từ đọc code, ngoài spike)

- **measured-in-scratch** Schema `V1__booking.sql` (mục "Hợp đồng dữ liệu") đã được kiểm ngoài kế hoạch: (1) jOOQ `DDLDatabase` (cùng cấu hình pom của payment, module tạm `services/booking-spike`) phân tích được và sinh `tables/Booking.java`, `Outbox.java`, `ProcessedMessages.java`; `SEATS` thành `String[]`, `ATTEMPTS` thành `Integer`, `DEADLINE_AT` thành `OffsetDateTime` (BUILD SUCCESS); (2) áp lên Postgres 17 thật (Testcontainers) và các ràng buộc cư xử đúng: trùng `(owner, idempotency_key)`, 0 ghế, 9 ghế, REFUNDING thiếu `outcome`, `outcome` ở trạng thái khác REFUNDING, FAILED thiếu mã, trạng thái cuối còn `deadline_at`, `outcome = FAILED` thiếu mã: đều bị từ chối; ba dòng hợp lệ vào được; `explain` của truy vấn job cho `Seq Scan` trên bảng 3 dòng (chỉ chứng tỏ cú pháp chỉ mục và truy vấn hợp lệ, không phải kế hoạch truy vấn ở quy mô thật). Mã spike: `/tmp/tp-4b2/scratch/libs/messaging/src/test/java/dev/ticketpool/messaging/SpikeBookingSchemaTest.java`. Khối SQL trong mục "Hợp đồng dữ liệu" đã được so với `/tmp/tp-4b2/booking-v1.sql` (file đã chạy) sau khi bỏ chú thích và khoảng trắng: **giống hệt** (so bằng script lúc 00:23). Lưu ý: test chỉ khẳng định "có ném lỗi", không phân biệt ràng buộc nào ném; Task 1 viết lại `BookingSchemaTest` chặt hơn (khẳng định tên ràng buộc hoặc mã SQLState 23514 và 23505).

- **read-in-repo** `OutboxWriter.write` tự sinh `UUID.randomUUID()` cho mỗi lần ghi và trả về; không có tham số messageId từ ngoài. Vậy "messageId mới cho MỖI thông điệp" (ADR 0008 mục 5) đúng theo cấu trúc, miễn là booking chỉ ghi qua `OutboxWriter`; test của booking khẳng định hai lần gửi lại cùng một lệnh cho hai messageId khác nhau. Khóa inbox là `(message_id, consumer)` (`Inbox.java`).
- **read-in-repo** `EnvelopeCodec` từ chối số thực và chuỗi ở trường số nguyên (ADR 0009 F1): `amountMinor` của `ChargePayment` đi ra phải là `long` (Jackson ghi `2500`, không `2500.0`); test của booking đọc lại JSON đã ghi và so chuỗi `"amountMinor":2500`.
- **read-in-repo** thông điệp thật: seat-inventory `SeatMessages` (`HoldSeats(bookingId,eventId,owner,seats)`, `ConfirmSeats(bookingId)`, `ReleaseSeats(bookingId)`; trả lời `SeatsHeld(bookingId,eventId,seats,expiresAt)`, `SeatsHoldFailed|SeatsConfirmFailed|SeatsReleaseFailed(bookingId,code,message)`, `SeatsConfirmed(bookingId,eventId,seats)`, `SeatsReleased(bookingId)`). Payment `PaymentMessages` (`ChargePayment(bookingId, Long amountMinor, currency, paymentToken)`, `RefundPayment(bookingId, reason)`; `PaymentSucceeded(bookingId,paymentRef)`, `PaymentFailed|RefundFailed(bookingId,code,message)`, `PaymentRefunded(bookingId,paymentRef|null)`). Handler của cả hai ném `MalformedMessageException` (thẳng DLT) nếu `key` của envelope khác `bookingId` trong payload (`SeatCommandHandler.requireBookingId`).
- **read-in-repo** mẫu cần chép: `services/payment` (pom với jOOQ `DDLDatabase`, Flyway V1 và V2 `messaging`, `MessagingWiring` `@Import(MessagingConfiguration.class)`, `SecurityConfig`, ArchUnit `ArchitectureTest`, `TestcontainersConfig` dùng `KafkaTestSupport.bootstrapServers()`, `MessagingSchemaDriftTest`). Seat-inventory: `SecurityConfig.realmRoleConverter()` (chép, bản thứ ba; việc gom vào thư viện là quyết định của người điều phối, ngoài kế hoạch này).
- **read-in-repo** CI: `seat-inventory.yml` có path `pacts/**` và bước `git status --porcelain -- pacts | tee /dev/stderr | (! grep .)`; `payment.yml` chưa có cả hai. SHA đã ghim: `actions/checkout@11d5960a326750d5838078e36cf38b85af677262`, `actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3`, trivy `ghcr.io/aquasecurity/trivy:0.77.0`. Cả bốn Dockerfile hiện có đều `COPY` pom của mọi module (đến `services/payment/pom.xml`): thêm module booking vào `pom.xml` gốc **làm hỏng build image của cả bốn** nếu thiếu một dòng `COPY services/booking/pom.xml` (from-ADR 0009 Task 2; cổng kiểm là `docker build` ở Task 1).
- **from-ADR 0009** Mốc test: libs/messaging 62, gateway 4, event-catalog 36, seat-inventory 101, payment 90 (tổng 293); log test của libs/messaging phải dưới DEBUG (`logback-test.xml`) vì dòng log hàng megabyte làm treo runner CI: booking giữ `logback-test.xml` root INFO, `org.apache.kafka` WARN. Bộ nhớ: payment 70,6 phần trăm (đọc cao nhất 76,3), seat-inventory 78,3 phần trăm (README); booking có cùng cấu trúc với seat-inventory (JWT, Kafka, jOOQ, web) nên **inferred** gần 75 đến 80 phần trăm: Task 9 đo, không đoán, và có đòn bẩy ghi sẵn.
- **from-ADR 0006 mục 6 và 0009** Bản ghi lỗi sang `<topic>.DLT`; nếu đẩy DLT hỏng thì bản ghi bị giao lại mãi và chặn partition. Booking consume `seat-inventory.replies` và `payment.replies` nên phải có `seat-inventory.replies.DLT` và `payment.replies.DLT` (E2).
- **inferred** Group `booking` mới với `auto-offset-reset: earliest` sẽ đọc **mọi** trả lời cũ còn trong `seat-inventory.replies` và `payment.replies` (các script verify 4a và 4b-1 để lại; ADR 0009: 257 dòng outbox của payment). Không dòng booking nào khớp: handler phải ghi log và tiêu thụ, không ném (E3).

## Danh sách task và kích thước

Cỡ: S dưới 20 phút, M khoảng 30 phút, L 40 đến 45 phút cho một implementer subagent chạy TDD. Mười hai task (0 đến 6, 7a, 7b, 8 đến 10) nhiều hơn mười, nên **cắt thành hai PR** ngay sau Task 6.

| Task | Nội dung | Cỡ | PR |
|---|---|---|---|
| 0 | Mốc test, môi trường (cổng 18083 và 18084), helper, ADR 0010 khung, chạy lại hai spike nhỏ trên cây làm việc | S | A |
| 1 | Khung module booking (pom, schema, bảo mật, ArchUnit nền), Dockerfile, COPY ở bốn Dockerfile cũ, `booking.yml` | M | A |
| 2 | Saga là hàm thuần và test bảng trên MỌI cặp (trạng thái × đầu vào) | M | A |
| 3 | `BookingRepository`, `LockedBooking`, `BookingOutbox` (cổng duy nhất tới outbox), luật ArchUnit | L | A |
| 4 | Nhận trả lời: listener một cho hai topic, handler, topic và DLT, `booking.events` | L | A |
| 5 | REST: tạo (Idempotency-Key), đọc (404 cho người khác), hủy | L | A |
| 6 | Job hạn, cô lập dòng lỗi, đường SIMULATED (hoàn tiền khi hold hết hạn, timeout thanh toán, `attention`) | L | A |
| 7a | Message Pact: booking đọc trả lời (hai pact), seat-inventory và payment verify bằng handler thật, CI của pacts ở payment | L | B |
| 7b | Message Pact: seat-inventory và payment đọc lệnh (hai pact), booking verify bằng dòng outbox thật | M | B |
| 8 | Compose, gateway, `.env` cổng, cổng kiểm `docker build` cả năm image | M | B |
| 9 | `scripts/verify-phase4b.sh` trên stack thật, đo bộ nhớ theo quy tắc 80 phần trăm | L | B |
| 10 | Tài liệu: trang kiến trúc, README, ADR 0010, Errata 4b-2 vào ADR 0008, runbook | M | B |

**Cắt PR (plan).** PR A = Task 0 đến 6: module booking tự đứng, xanh bằng Testcontainers, đã có Dockerfile, bốn dòng `COPY` và `booking.yml` (nếu không PR A merge mà không có CI cho module mới và làm hỏng build image của bốn service cũ). Không sửa file nào của seat-inventory và payment. PR B = Task 7a đến 10: chạm test và CI của hai service kia, Compose, gateway, stack thật và tài liệu. Lý do: PR A dài (khoảng 60 file mới) nhưng cô lập, review được bằng test; PR B nhỏ về dòng nhưng rộng về bề mặt (ba service, CI, Compose) và cần stack thật chạy. Nếu người điều phối muốn một PR, thứ tự task vẫn đúng.

**Phụ thuộc.** 1 trước mọi task; 2 độc lập với DB; 3 cần 1 và 2; 4 cần 3; 5 cần 3; 6 cần 3, 4, 5 (dùng cả đường REST để tạo booking); 7a cần 4 (record thông điệp và `ReplyHandler.toInput` của booking) và 3; 7b cần 3 và 7a; 8 cần 1; 9 cần 5, 6, 8; 10 cuối.

## Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo)

| Đường dẫn | Việc | Trách nhiệm |
|---|---|---|
| `pom.xml` | Modify | thêm `<module>services/booking</module>` |
| `services/booking/pom.xml` | Create | như payment, thêm `spring-boot-starter-oauth2-resource-server`, `spring-security-test`, pact (Task 7a và 7b) |
| `services/booking/Dockerfile` | Create | như payment, `EXPOSE 8084` |
| `services/{gateway,event-catalog,seat-inventory,payment}/Dockerfile` | Modify | thêm `COPY services/booking/pom.xml services/booking/pom.xml` |
| `.github/workflows/booking.yml` | Create | chép `seat-inventory.yml` (read-in-repo): `paths` của cả `push` và `pull_request` = `['services/booking/**', 'libs/**', 'pacts/**', 'pom.xml', '.github/workflows/booking.yml']` (có `pacts/**` để pact do seat-inventory hay payment đổi kích hoạt verify của booking); hai action giữ nguyên SHA ghim của file mẫu; `-pl services/booking -am verify`; `git status --porcelain -- pacts`; build image; trivy 0.77.0 |
| `services/booking/src/main/resources/{application.yaml,db/migration/V1__booking.sql,V2__messaging.sql}` | Create | cấu hình, schema (bên dưới), DDL outbox/inbox chép từ payment |
| `.../booking/app/` | Create | `BookingState`, `Outcome`, `SagaInput`, `Command`, `BookingEvent`, `DeadlineRule`, `Transition`, `Saga`, `SagaTimeouts`, `Booking`, `LockedBooking` (interface), `BookingOutbox` (cổng), `SagaRunner`, `BookingService`, `CreateBooking`, `ReplyService`, `DeadlineService`, `BookingProperties`, `RequestLimits` |
| `.../booking/persistence/BookingRepository.java` | Create | jOOQ; lớp lồng `private static final class Locked implements LockedBooking` |
| `.../booking/messaging/` | Create | `BookingMessages` (hằng và record dây), `OutboxBookingOutbox`, `ReplyListener`, `ReplyHandler`, `BookingTopicsConfig` |
| `.../booking/web/` | Create | `BookingController`, `ProblemAdvice`, `CreateBookingRequest`, `BookingView` |
| `.../booking/config/` | Create | `SecurityConfig`, `MessagingWiring`, `DeadlineScheduler` |
| `services/booking/src/test/...` | Create | test từng task; `src/test/resources/logback-test.xml` |
| `services/{seat-inventory,payment}/pom.xml, src/test/...` | Modify (Task 7a và 7b) | pact consumer và provider, `pact.rootDir` |
| `pacts/{booking-seat-inventory,booking-payment,seat-inventory-booking,payment-booking}.json` | Create (Task 7a và 7b) | do test ghi, commit |
| `deploy/compose/compose.yaml`, `services/gateway/src/main/resources/application.yaml` | Modify (Task 8) | service booking, route `/api/bookings/**` |
| `scripts/verify-phase4b.sh` | Create (Task 9) | |
| `docs/adr/0010-phase4b2-deviations.md`, `docs/adr/0008-...md` (Errata 4b-2), `docs/architecture/phase-4b2-booking.md`, `README.md`, `docs/runbooks/resource-baseline.md` | Create/Modify (Task 10) | |

## Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)

### Schema `V1__booking.sql` (plan; từ ADR 0008 mục 5, thêm cột ghi ở E4 và E20)

```sql
create table booking (
  id              uuid         primary key,
  owner           varchar(100) not null,                -- jwt.sub
  idempotency_key varchar(100) not null,
  request_hash    char(64)     not null,                -- SHA-256 hex, xem E10
  event_id        uuid         not null,
  seats           text[]       not null check (cardinality(seats) between 1 and 8),
  payment_token   varchar(50),
  amount_minor    bigint       not null check (amount_minor > 0),
  currency        varchar(3)   not null,
  contact_email   varchar(254),                         -- claim email, có thể NULL (E11)
  trace_id        varchar(100) not null,                -- E4
  state           varchar(16)  not null check (state in ('PENDING','PAYMENT_PENDING','CONFIRMING','REFUNDING','CONFIRMED','FAILED','EXPIRED','CANCELLED')),
  outcome         varchar(10)  check (outcome in ('EXPIRED','CANCELLED','FAILED')),
  failure_code    varchar(40),
  hold_expires_at timestamptz,                          -- từ SeatsHeld.expiresAt
  deadline_at     timestamptz,
  attempts        int          not null default 0 check (attempts between 0 and 5),
  attention       boolean      not null default false,
  created_at      timestamptz  not null default now(),
  updated_at      timestamptz  not null default now(),
  unique (owner, idempotency_key),
  check ((state = 'REFUNDING') = (outcome is not null)),
  check (state not in ('CONFIRMED','FAILED','EXPIRED','CANCELLED') or (deadline_at is null and not attention)),
  check (state <> 'FAILED' or failure_code is not null),
  check (outcome is distinct from 'FAILED' or failure_code is not null)
);
create index booking_due on booking (deadline_at) where deadline_at is not null and not attention;
```

`V2__messaging.sql` chép nguyên của payment (outbox, processed_messages); `MessagingSchemaDriftTest` giữ chúng khớp `libs/messaging/.../schema.sql`.

### Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan)

`unit-price-minor: 2500`, `currency: USD`, `hold-reply-timeout: PT30S`, `payment-timeout: PT120S`, `payment-margin: PT30S`, `confirm-reply-timeout: PT30S`, `refund-reply-timeout: PT30S`, `max-attempts: 5`, `max-seats: 8`, `deadline.interval: PT5S`, `deadline.batch: 50`, `deadline.retry-delay: PT60S` (E14), `deadline.enabled: true` (test tắt). `amountMinor = unit-price-minor × số ghế`, lưu lúc tạo. Hằng giới hạn (8 ghế, khóa 100, token 50) nằm ở `RequestLimits`, không ở cấu hình.

### `LockedBooking` – cách duy nhất để ghi outbox (plan)

```java
// app/LockedBooking.java  (interface; không dùng sealed vì lớp cài đặt nằm ở package khác (persistence): ArchUnit ép thay cho compiler)
public interface LockedBooking { Booking booking(); }          // ảnh chụp dòng đã khóa, đọc sau khi khóa
// app/BookingOutbox.java  (cổng; mọi phương thức có tham số đầu là LockedBooking, ArchUnit kiểm)
public interface BookingOutbox {
  void send(LockedBooking b, Command c);                        // HoldSeats|ChargePayment|ConfirmSeats|ReleaseSeats|RefundPayment
  void emit(LockedBooking b, BookingEvent e);                   // BookingConfirmed|Failed|Expired|Cancelled -> booking.events
}
// persistence/BookingRepository.java
Optional<LockedBooking> lock(UUID id);                          // SELECT ... FOR UPDATE, rỗng nếu không có dòng
InsertResult insert(NewBooking n);                              // Created(LockedBooking) | Existing(Booking); ON CONFLICT (owner, idempotency_key) DO NOTHING rồi đọc lại, KHÔNG bắt DuplicateKeyException
Booking apply(LockedBooking b, Transition t);                   // UPDATE theo Transition (deadline tính bằng now() của Postgres), trả dòng mới
List<UUID> dueIds(int limit);                                   // deadline_at <= now() and not attention order by deadline_at, không khóa
void postpone(UUID id, Duration by);                            // E14, transaction riêng
Optional<Booking> find(UUID id);                                // đọc không khóa cho GET
```

Ràng buộc cấu trúc (ArchUnit, Task 3): (1) chỉ `OutboxBookingOutbox` phụ thuộc `dev.ticketpool.messaging.OutboxWriter`; (2) chỉ `BookingRepository$Locked` cài `LockedBooking`; (3) không trường nào có kiểu `LockedBooking` (giữ làm biến cục bộ hoặc tham số); (4) mọi phương thức public của `BookingOutbox` nhận `LockedBooking` làm tham số đầu. Giới hạn đã biết (plan): không có gì chặn một `LockedBooking` của transaction cũ bị truyền sang transaction mới; `OutboxWriter` chỉ kiểm là có transaction. Ghi vào ADR 0010.

### Saga: đầu vào, trạng thái, bảng mong đợi (from-ADR 0008 mục 5; dạng dữ liệu test là plan)

Đầu vào mẫu (14 giá trị, 12 loại): `SeatsHeld`, `SeatsHoldFailed(SEAT_ALREADY_HELD)`, `SeatsConfirmed`, `SeatsConfirmFailed(HOLD_EXPIRED)`, `SeatsConfirmFailed(HOLD_NOT_FOUND)`, `SeatsConfirmFailed(OTHER)`, `SeatsReleased`, `SeatsReleaseFailed(HOLD_ALREADY_CONFIRMED)`, `PaymentSucceeded`, `PaymentFailed(CARD_DECLINED)`, `PaymentRefunded`, `RefundFailed(REFUND_REJECTED)`, `Cancel`, `Deadline`. Tám trạng thái. `8 × 14 = 112` cặp; mỗi cặp phải có đúng một kết quả mong đợi trong test (bảng dưới hoặc `IGNORED`: trạng thái, `attempts`, `outcome` không đổi, không lệnh, không sự kiện).

```
state            input                         -> next (outcome/code)             commands                         event            deadline        attempts
PENDING          SeatsHeld                     -> PAYMENT_PENDING                 [ChargePayment]                  -                PAYMENT_WINDOW  0
PENDING          SeatsHoldFailed(c)            -> FAILED(c)                       []                               BookingFailed(c) NONE            0
PENDING          Deadline                      -> FAILED(HOLD_TIMEOUT)            [ReleaseSeats]                   BookingFailed    NONE            0
PENDING          Cancel                        -> CANCELLED                       [ReleaseSeats]                   BookingCancelled NONE            0
PAYMENT_PENDING  PaymentSucceeded              -> CONFIRMING                      [ConfirmSeats]                   -                CONFIRM_REPLY   0
PAYMENT_PENDING  PaymentFailed(c)              -> FAILED(c)                       [ReleaseSeats]                   BookingFailed(c) NONE            0
PAYMENT_PENDING  Deadline                      -> REFUNDING(FAILED,PAYMENT_TIMEOUT) [ReleaseSeats,RefundPayment(PAYMENT_TIMEOUT)] -   REFUND_REPLY    0
PAYMENT_PENDING  Cancel                        -> REFUNDING(CANCELLED)            [ReleaseSeats,RefundPayment(CANCELLED)] -        REFUND_REPLY    0
CONFIRMING       SeatsConfirmed                -> CONFIRMED                       []                               BookingConfirmed NONE            0
CONFIRMING       SeatsConfirmFailed(HOLD_EXPIRED|HOLD_NOT_FOUND) -> REFUNDING(EXPIRED) [RefundPayment(EXPIRED_HOLD)]  -                REFUND_REPLY    0   (đặt lại 0, E5)
CONFIRMING       Deadline, attempts<5          -> CONFIRMING                      [ConfirmSeats]                   -                CONFIRM_REPLY   +1
CONFIRMING       Deadline, attempts=5          -> CONFIRMING, attention=true      []                               -                NONE            5   (log ERROR)
REFUNDING        PaymentRefunded               -> outcome (EXPIRED|CANCELLED|FAILED) []                            BookingExpired|BookingCancelled|BookingFailed(code) NONE 0
REFUNDING        RefundFailed|Deadline, attempts<5 -> REFUNDING                   [RefundPayment(reason của outcome)] -              REFUND_REPLY    +1
REFUNDING        RefundFailed|Deadline, attempts=5 -> REFUNDING, attention=true   []                               -                NONE            5   (E6)
FAILED|EXPIRED|CANCELLED PaymentSucceeded      -> (không đổi)                     [RefundPayment(LATE_PAYMENT)]    -                NONE            giữ
(mọi cặp còn lại)                              -> IGNORED
```

`PAYMENT_WINDOW` = `LEAST(now() + payment-timeout, hold_expires_at - payment-margin)` tính trong SQL của `apply` (saga thuần chỉ trả tên quy tắc, không biết đồng hồ). `reason` của RefundPayment theo `outcome`: EXPIRED là `EXPIRED_HOLD`, CANCELLED là `CANCELLED`, FAILED(PAYMENT_TIMEOUT) là `PAYMENT_TIMEOUT`. Hủy qua REST nằm ngoài hàm thuần ở chỗ ánh xạ mã HTTP (E13): `Cancel` bị `IGNORED` trong CONFIRMING, CONFIRMED, FAILED, EXPIRED, REFUNDING(không CANCELLED) thì REST trả 409; trong CANCELLED hoặc REFUNDING(CANCELLED) thì 200 không gửi thêm lệnh.

### REST (from-ADR 0006 mục 5 và ADR 0008 mục 3, 5; đường dẫn theo E1)

| Yêu cầu | Kết quả |
|---|---|
| `POST /api/bookings` header `Idempotency-Key` (bắt buộc, 1 đến 100 ký tự), body `{eventId, seats[], paymentToken?}`, vai `customer` | 202, `Location: /api/bookings/{id}`, body `BookingView`; thiếu khóa hoặc đầu vào vi phạm giới hạn: 400 `INVALID_BOOKING_REQUEST`; cùng khóa cùng hash: 202 booking cũ; cùng khóa khác hash: 422 `IDEMPOTENCY_KEY_REUSED`; không có vai `customer`: 403; không token: 401 |
| `GET /api/bookings/{id}` | 200 `BookingView` cho chủ (`jwt.sub == owner`) hoặc `admin`; mọi trường hợp khác (không tồn tại, người khác) 404 `BOOKING_NOT_FOUND` |
| `POST /api/bookings/{id}/cancel` | theo E13 |

`BookingView` (plan): `id, eventId, seats, state, outcome, failureCode, amountMinor, currency, createdAt, updatedAt` (không có owner, token, email, `attention`, `attempts`).

### Sổ Errata 4b-2 (chỗ ADR 0008 hở hoặc cần chốt; Task 10 chép vào ADR 0008 và ADR 0010 sau khi đối chiếu với mã)

| # | Chỗ hở, quyết định của kế hoạch (nhãn plan) |
|---|---|
| E1 | ADR 0006 mục 5 viết `POST /bookings`; gateway không có StripPrefix và các service dùng `/api/<service>`: booking phục vụ `/api/bookings`, `/api/bookings/{id}`, `/api/bookings/{id}/cancel`; gateway thêm route `Path=/api/bookings/**` (biến `BOOKING_URI`) |
| E2 | Booking phải khai báo `booking.events` (3 partition) và `seat-inventory.replies.DLT`, `payment.replies.DLT` (1 partition mỗi cái, RF 1); ADR không nêu. Thiếu DLT thì một trả lời hỏng chặn partition (ADR 0009 Task 5b) |
| E3 | Trả lời cho bookingId không có dòng (trả lời cũ còn trong topic từ verify-phase4a và 4b-1, hoặc dòng đã xóa): ghi INFO và tiêu thụ, ghi inbox; không ném |
| E4 | Cột `trace_id` trên `booking`: job hạn và handler không có envelope lệnh để chép; sinh một lần lúc tạo (UUID bỏ gạch, 32 ký tự), mọi lệnh của booking mang nó |
| E5 | `attempts` đếm số lần gửi LẠI (0 khi vào trạng thái); trần 5: lần quá hạn thứ sáu đặt `attention`. Đặt lại 0 ở mọi lần đổi trạng thái (PAYMENT_PENDING sang CONFIRMING, CONFIRMING sang REFUNDING) |
| E6 | Trần 5 áp dụng cả đường `RefundFailed`. `RefundFailed` gửi lại ngay (đúng bảng ADR) nên với token `test_refund_fails` trần đạt trong vài giây; ghi nhận, không đổi bảng ADR; test SIMULATED phủ |
| E7 | Trả lời đến muộn sau `attention = true` vẫn chuyển trạng thái như bình thường; mọi lần chuyển đặt `attention = false`; job bỏ qua dòng `attention` |
| E8 | Cặp bị bỏ qua ghi INFO (ADR); riêng `SeatsReleaseFailed`, `SeatsConfirmFailed` mã lạ và `PaymentFailed` trong CONFIRMING ghi WARN vì là dấu hiệu bất thường |
| E9 | Giới hạn đầu vào: 1 đến 8 ghế, mỗi khóa 1 đến 100 ký tự, không trùng, không ký tự điều khiển hay NUL (outbox là jsonb); `paymentToken` tối đa 50 ký tự, không ký tự điều khiển; khóa idempotency 1 đến 100 ký tự in được; vi phạm là 400 không phản chiếu giá trị, thông báo tối đa 200 ký tự |
| E10 | `request_hash` = SHA-256 hex của `eventId + "\n" + ghế sắp xếp nối bằng "," + "\n" + paymentToken`, token rỗng hoặc vắng là một (cùng nghĩa `test_ok`); `test_ok` tường minh là khác |
| E11 | Thiếu claim `email`: vẫn tạo booking, `contact_email` NULL, `BookingConfirmed.contactEmail` null |
| E12 | Bảo mật: chỉ `POST` tạo có `hasRole("customer")`; `GET` và `cancel` chỉ `authenticated()`, quyết 404 trong service (olivia nhận 404 chứ không 403); `admin` đọc được mọi booking (chỉ có unit test: realm không có user admin) |
| E13 | Hủy: 200 + view cho PENDING (sang CANCELLED), PAYMENT_PENDING (sang REFUNDING(CANCELLED)), CANCELLED và REFUNDING(CANCELLED) (không gửi thêm); 409 `BOOKING_NOT_CANCELLABLE` cho CONFIRMING, CONFIRMED, FAILED, EXPIRED, REFUNDING(outcome khác); 404 cho không phải chủ |
| E14 | Job hạn cô lập dòng lỗi như ADR 0009 F3: mỗi dòng một transaction, lỗi thì ghi một dòng ERROR (tên lớp, thông báo bỏ ký tự điều khiển, cắt 200) và đẩy `deadline_at` thêm `deadline.retry-delay` trong transaction nhỏ riêng; dòng hỏng vĩnh viễn ghi ERROR mỗi 60 s (không trần) |
| E15 | Một `@KafkaListener` (group `booking`) cho cả `seat-inventory.replies` và `payment.replies`, rẽ theo (topic, type); khóa inbox `consumer` = tên topic; `key` envelope khác `bookingId` payload là thông điệp hỏng (DLT) như hai service kia |
| E16 | Compose: cổng container 8084, cổng host `BOOKING_HOST_PORT`; gateway thêm `BOOKING_URI` và `depends_on` booking |
| E17 | `SeatsHeld.expiresAt` lưu vào `hold_expires_at`; HoldSeats gửi ghế đúng thứ tự request; hash dùng bản sắp xếp |
| E18 | Test của booking tự tạo bốn topic của hai service kia (`seat-inventory.commands`, `.replies`, `payment.commands`, `.replies`) trước khi context lên; nếu không relay chặn ở lần gửi đầu (topic không có, không auto-create) |
| E19 | Pact: bốn file `booking-seat-inventory`, `booking-payment`, `seat-inventory-booking`, `payment-booking`; chỉ liệt kê trường consumer đọc (`paymentRef` không có trong `PaymentRefunded` vì có thể null) |
| E20 | `PAYMENT_WINDOW` cần `hold_expires_at`; nếu hold đã gần hết hạn (`hold_expires_at - margin` ở quá khứ) hạn đến ngay và booking đi nhánh REFUNDING(PAYMENT_TIMEOUT) |
| E21 | Script verify không dùng ghế A:1:1 (verify-phase4a cần) và chọn ghế AVAILABLE từ snapshot; mỗi lần chạy bán đúng 1 ghế vĩnh viễn (CONFIRMED không hoàn lại được, ADR 0008 mục 5) |

## Quy ước cho mọi task

- **Ngôn ngữ:** văn xuôi tiếng Việt; định danh, code, lệnh tiếng Anh; Java thụt 2 dấu cách như file hiện có. Một test mới bắt đầu bằng một **test đỏ có tên**; chạy thấy đỏ vì đúng lý do (thiếu lớp là đỏ biên dịch, ghi rõ) rồi mới viết mã.
- **Chạy lệnh:** `mvn`, `docker`, `docker compose` chỉ chạy được qua công cụ `mcp__plugin_context-mode_context-mode__ctx_execute` (language `shell`). `ctx_execute` đổi `mvn` thành `mvn.cmd` **trong heredoc**: ghi file script bằng công cụ ghi file và `grep -c mvn.cmd` phải ra 0. Git Bash: `MSYS_NO_PATHCONV=1` trước mọi lệnh `docker` có đối số kiểu đường dẫn. Mỗi lần gọi dưới 9 phút: chạy nền bằng `bash /tmp/tp-4b2/bg.sh <tên> <đối số mvn>`, đọc `/tmp/tp-4b2/<tên>.out` khi có `<tên>.done`. Lọc test: `-Dtest=<Lớp> -Dsurefire.failIfNoSpecifiedTests=false`.
- **Docker:** không chạm container `ziptrip-*`; không `docker compose down -v`, không drop volume hay database; không dừng stack lõi của người điều phối (Task 8 và 9 chỉ tạo lại `booking` và `gateway`, và chỉ khi người điều phối đang chạy stack).
- **Giờ chỉ lấy từ Postgres** (`now()`). Đầu vào client không bao giờ được phản chiếu vào trả lời hay outbox mà không bị chặn độ dài (một dòng outbox không gửi được chặn cả relay, ADR 0006 mục 6).
- **Răng (teeth):** mỗi task có một đột biến tạm thời phải làm một test **có tên** đỏ. Ghi kết quả đo thật vào ADR 0010; nếu đột biến không làm đỏ, ghi đúng như vậy, đừng viết là đã chứng minh. Khôi phục file rồi `git diff` phải rỗng cho file đó.
- **Commit:** Conventional Commits; trước mỗi commit chạy `graphify update .` rồi `git add` cả `graphify-out`; thông điệp kết thúc bằng một dòng trống rồi `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`. Không commit `.env`.
- **ADR 0010:** mỗi task nối thêm một mục `## Task N – ...` với số đo thật và mọi lệch so với kế hoạch này và ADR 0008 (số lấy từ output lệnh, không gõ tay). Nhãn trong ADR 0010: measured, inferred, guess như ADR 0009.

## Task 0: Mốc, môi trường, ADR 0010 khung (S, PR A)

**Mục tiêu:** có số đo trên cây làm việc để các task sau so sánh, và hai helper môi trường.

**Files:** `docs/adr/0010-phase4b2-deviations.md` (Create). Ngoài repo: `/tmp/tp-4b2/{mvnq.sh,bg.sh,env.sh}`.

1. Nhánh `feat/phase4b2-booking`, `git status --short` rỗng (trừ file kế hoạch).
2. Helper: `cp /tmp/tp-4b1/mvnq.sh /tmp/tp-4b1/bg.sh /tmp/tp-4b2/` rồi `sed -i 's#/tmp/tp-4b1#/tmp/tp-4b2#g'` cả hai (đường `cd` giữ `/d/project/TicketPool`). Ghi `/tmp/tp-4b2/env.sh` bằng công cụ ghi file: với mỗi cổng, nếu một container KHÔNG phải `ticketpool-*` giữ nó thì xuất biến: `docker ps --format '{{.Names}} {{.Ports}}' | grep -v '^ticketpool-' | grep -q ':8083->' && export PAYMENT_HOST_PORT=18083` và cùng dòng cho `:8084->` với `BOOKING_HOST_PORT=18084`. (measured-live: `ziptrip-group` giữ 8083, `ziptrip-trip` giữ 8084.) Nội dung đầy đủ ba file (đọc từ `/tmp/tp-4b1/` lúc viết kế hoạch, read-in-repo/measured-live; nếu thư mục đó đã bị xóa thì tạo lại đúng như sau, đổi `tp-4b1` thành `tp-4b2`):

```bash
# /tmp/tp-4b2/mvnq.sh   (usage: mvnq.sh <logname> <mvn args...>)
name=$1; shift
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool
mvn -B "$@" > "/tmp/tp-4b2/$name.log" 2>&1; code=$?
echo "exit=$code"
grep -aE "Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$" "/tmp/tp-4b2/$name.log"
grep -aE "BUILD (SUCCESS|FAILURE)" "/tmp/tp-4b2/$name.log"
exit $code

# /tmp/tp-4b2/bg.sh    (usage: bg.sh <logname> <mvn args...>; ghi <logname>.out rồi <logname>.done)
name=$1
rm -f "/tmp/tp-4b2/$name.done" "/tmp/tp-4b2/$name.out"
bash /tmp/tp-4b2/mvnq.sh "$@" > "/tmp/tp-4b2/$name.out" 2>&1
echo finished > "/tmp/tp-4b2/$name.done"

# /tmp/tp-4b2/env.sh    (source trước mọi lệnh docker compose; bản 4b-1 chỉ có dòng 8083)
if docker ps --format '{{.Names}} {{.Ports}}' | grep -v '^ticketpool-' | grep -q ':8083->'; then export PAYMENT_HOST_PORT=18083; fi
if docker ps --format '{{.Names}} {{.Ports}}' | grep -v '^ticketpool-' | grep -q ':8084->'; then export BOOKING_HOST_PORT=18084; fi
```

Ba file này phải được ghi bằng công cụ ghi file (không bằng heredoc trong `ctx_execute`: nó đổi `mvn` thành `mvn.cmd` trong heredoc); sau khi ghi, `grep -c "mvn.cmd" /tmp/tp-4b2/*.sh` phải ra 0. Gọi `mvn` bằng lệnh gọi `ctx_execute` chạy `bash /tmp/tp-4b2/bg.sh ...` nên chính lệnh gọi không chứa chữ `mvn`.
3. Mốc: `bash /tmp/tp-4b2/bg.sh t0 -pl libs/messaging,services/gateway,services/event-catalog,services/seat-inventory,services/payment test`. **Kỳ vọng (from-ADR 0009, 293 test, khoảng 6 đến 7 phút):** 62, 4, 36, 101, 90, 0 lỗi. Ghi số đo thật và thời gian vào ADR 0010; lệch thì ghi, đừng sửa.
4. Chụp trạng thái tồn kho cho Task 9 (chỉ đọc, `docker exec ... psql -U postgres -d inventory -At -c "select status, count(*) from seat group by 1"`): số ghế AVAILABLE hiện có. Nếu dưới 10, ghi vào ADR 0010 rằng Task 9 cần `docs/runbooks/reset-inventory.md` trước (việc của người điều phối).
5. Tạo `docs/adr/0010-phase4b2-deviations.md`: tiêu đề, dòng trạng thái "đang ghi dần", câu nhãn như ADR 0009, mục `## Task 0` với số đo ở bước 3 và 4, và danh sách "Chưa kiểm khi viết kế hoạch" (mục cuối của kế hoạch này).

**Commit:** `docs(adr): start ADR 0010 with the 4b-2 baseline`. **Kết quả quan sát được:** ADR có số đo thật; `git status` sạch.

## Task 1: Khung module booking và đóng gói cho CI (M, PR A)

**Mục tiêu:** module `services/booking` khởi động, có schema và bảo mật, build được thành image, và có CI, **trong cùng PR** với việc thêm module vào pom gốc (nếu không build image của bốn service cũ hỏng, from-ADR 0009 Task 2).

**Files:** xem bảng "Cấu trúc file". Chép từ `services/payment` rồi đổi tên: `pom.xml` (artifact `booking`; thêm `spring-boot-starter-oauth2-resource-server` và `spring-security-test`; jOOQ package `dev.ticketpool.booking.jooq`), `BookingApplication`, `MessagingWiring`, `TestcontainersConfig`, `logback-test.xml` (root INFO, `org.apache.kafka` WARN: **bắt buộc**, ADR 0009 CI), `Dockerfile` (`EXPOSE 8084`, `-pl services/booking`), `application.yaml` (`server.port: 8084`, `spring.application.name: booking`, datasource `DB_URL`/`DB_USER`/`DB_PASSWORD`, kafka như payment với `consumer.group-id: booking`, `resourceserver.jwt` như seat-inventory, `booking.*` ở mục cấu hình), `V1__booking.sql`, `V2__messaging.sql`, `config/SecurityConfig` (chép `realmRoleConverter` từ seat-inventory; `/actuator/health/**` mở; `POST /api/bookings` `hasRole("customer")`; `anyRequest().authenticated()` — E12), `.github/workflows/booking.yml` (chép `seat-inventory.yml`, đổi tên và `-pl services/booking`, paths `services/booking/**`, `libs/**`, `pacts/**`, `pom.xml`; **giữ nguyên các SHA đã ghim**). Thêm một dòng `COPY services/booking/pom.xml services/booking/pom.xml` (ngay sau dòng của payment) vào Dockerfile của gateway, event-catalog, seat-inventory, payment; thêm `<module>services/booking</module>` vào `pom.xml` gốc.

**Test đỏ trước** (đỏ biên dịch vì module chưa có; ghi lại thông báo):
- `SecurityTest.healthIsOpenWithoutAToken` (200), `bookingsRequireAToken` (`GET /api/bookings/{uuid}` không token là 401), `aValidTokenPassesSecurity` (`jwt()` của spring-security-test: 404 hoặc 200 chứ không 401/403; chưa có controller nên 404).
- `BookingSchemaTest` (JDBC trực tiếp): `idempotencyKeyIsUniquePerOwner` (cùng owner và khóa lần hai vi phạm, owner khác thì được); `stateMustBeOneOfTheEight`; `refundingRequiresAnOutcomeAndNothingElseHasOne`; `atMostEightSeats` và `atLeastOneSeat`; `aFailedBookingNeedsAFailureCode`.
- `MessagingSchemaDriftTest.serviceMigrationMatchesTheLibraryReferenceDdl` (chép của payment).
- `ArchitectureTest` năm luật chép của payment (không phụ thuộc service khác; chỉ `persistence` chạm `booking.jooq`; `app` không chạm jOOQ, Kafka, `booking.messaging`, thư viện messaging trừ `Text`; `messaging` không chạm `persistence` và `jooq`; ngoài `messaging` và `config` không chạm Kafka và thư viện) cộng một luật: `web` không chạm `persistence`.

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test` → libs/messaging 62 xanh, booking xanh (số test theo đếm thật; ghi vào ADR 0010). Sau đó cổng kiểm image **từ cây sạch đã commit**: `git archive HEAD | tar -x -C /tmp/tp-4b2/gate` rồi `MSYS_NO_PATHCONV=1 docker build -f services/<x>/Dockerfile -t ticketpool/<x>:gate4b2 .` cho cả năm service (gateway, event-catalog, seat-inventory, payment, booking), exit 0; `docker rmi` các tag `:gate4b2`. `actionlint` cho `booking.yml`: `MSYS_NO_PATHCONV=1 docker run --rm -v "$PWD:/repo" -w /repo rhysd/actionlint:latest .github/workflows/booking.yml` exit 0 (`4b-1 đã đo cách này`, from-ADR 0009 Task 6).

**Răng:** (a) bỏ `unique (owner, idempotency_key)` khỏi V1 → `BookingSchemaTest.idempotencyKeyIsUniquePerOwner` đỏ; (b) trong bản sao `/tmp/tp-4b2/gate` xóa dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway rồi `docker build` → phải hỏng với `Child module ... does not exist` (đo và ghi lại câu thật; 4b-1 chỉ có kể lại từ bản sao tạm).

**Commit:** `feat(booking): add the booking module skeleton, schema, security and CI`. **Ghi ADR 0010:** số test, thời gian build bốn image, kết quả răng, jOOQ có sinh bảng `booking` không (đếm).

## Task 2: Saga là hàm thuần và bảng mọi cặp (M, PR A)

**Mục tiêu:** toàn bộ luật chuyển trạng thái của ADR 0008 mục 5 nằm trong một hàm thuần, và một test đi qua **mọi** cặp (trạng thái × đầu vào), kể cả cặp phải bị bỏ qua. Không DB, không Spring.

**Files:** `app/{BookingState,Outcome,SagaInput,Command,BookingEvent,DeadlineRule,Transition,Booking,Saga,SagaTimeouts}.java`; test `SagaTableTest`, `SagaInvariantsTest`.

**Hình dữ liệu (plan):** `BookingState` (8 giá trị, `isTerminal()` cho CONFIRMED, FAILED, EXPIRED, CANCELLED). `SagaInput` sealed, 12 record như danh sách đầu vào mẫu; `SeatsHeld` mang `Instant holdExpiresAt`; `SeatsHoldFailed|SeatsConfirmFailed|SeatsReleaseFailed|PaymentFailed|RefundFailed` mang `String code`. `Command` sealed: `HoldSeats`, `ChargePayment`, `ConfirmSeats`, `ReleaseSeats`, `RefundPayment(String reason)`. `BookingEvent` sealed: `Confirmed`, `Failed(code)`, `Expired`, `Cancelled`. `Booking` record: `id, owner, eventId, seats, paymentToken, amountMinor, currency, contactEmail, traceId, state, outcome, failureCode, holdExpiresAt, attempts, attention, due, createdAt, updatedAt` (không có `deadlineAt`: saga không đọc đồng hồ; `due` là boolean do SQL tính lúc `lock`/`find`: `deadline_at is not null and deadline_at <= now()`, để job kiểm lại sau khi khóa mà không đưa đồng hồ vào mã Java). `Transition` record: `boolean ignored, BookingState state, Outcome outcome, String failureCode, int attempts, boolean attention, DeadlineRule deadline, List<Command> commands, Optional<BookingEvent> event` cùng `Transition.ignored()`. `Saga.step(Booking, SagaInput, SagaTimeouts)` `-> Transition` (`SagaTimeouts` chỉ mang `maxAttempts`; thời lượng ở `apply`). `Saga.create()` trả trạng thái đầu: PENDING, `[HoldSeats]`, `DeadlineRule.HOLD_REPLY`.

**Test đỏ trước** (đỏ biên dịch vì chưa có lớp):
- `SagaTableTest.everyPairHasExactlyTheExpectedResult` (`@ParameterizedTest`, 112 ca, tên ca là `state x input`): bảng mong đợi ở mục "Saga" là **dữ liệu test** (một `List<Row>` trong test: `Row(from, attemptsBefore, input, to, outcome, code, commands, eventType, deadline, attemptsAfter, attention)`); mọi cặp không có trong bảng phải `ignored()` với state, `attempts`, `outcome` không đổi, không lệnh, không sự kiện. Thêm các ca `attempts = 5` cho CONFIRMING và REFUNDING (`Deadline` và `RefundFailed`) và `attempts = 4` (`còn gửi lại được`).
- `SagaTableTest.theTableCoversEveryPairExactlyOnce`: `BookingState.values() × tập đầu vào mẫu` khớp hợp của hàng bảng và tập bị bỏ qua, không hàng nào lặp (đọc tập đầu vào mẫu bằng phản xạ trên `SagaInput` permitted subclasses để thêm đầu vào mới mà quên bảng thì đỏ).
- `SagaInvariantsTest`: `aTerminalStateIsNeverLeft` (từ CONFIRMED, FAILED, EXPIRED, CANCELLED chỉ `PaymentSucceeded` cho ra lệnh, và chỉ `RefundPayment(LATE_PAYMENT)`; trạng thái không đổi); `anEventIsEmittedExactlyWhenATerminalStateIsEntered`; `attemptsNeverExceedTheCap` và `everyTransitionClearsAttention` (đi bước ngẫu nhiên cố định seed, 10.000 bước qua 14 đầu vào, bắt đầu từ `Saga.create()`); `refundReasonFollowsTheOutcome` (EXPIRED_HOLD, CANCELLED, PAYMENT_TIMEOUT); `aSecondSagaStepWithTheSameInputGivesTheSameTransition` (thuần: gọi hai lần ra bằng nhau).

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t2 -pl services/booking -am test -Dtest='Saga*' -Dsurefire.failIfNoSpecifiedTests=false` → 112 + 2 + 6 ca xanh (số thật ghi vào ADR 0010).

**Răng:** (a) xóa dòng `PENDING × Deadline` khỏi `Saga` → `everyPairHasExactlyTheExpectedResult[PENDING x Deadline]` đỏ; (b) đổi `attempts < max` thành `attempts <= max` → ca `attempts = 5` đỏ (CONFIRMING và REFUNDING); (c) thêm một `SagaInput` mới không có trong bảng → `theTableCoversEveryPairExactlyOnce` đỏ.

**Commit:** `feat(booking): add the saga as a pure function with an every-pair table test`.

## Task 3: BookingRepository, LockedBooking và cổng outbox duy nhất (L, PR A)

**Mục tiêu:** chỉ có **một** đường để ghi một booking và ghi outbox của nó (ADR 0008 mục 5): `lock(id)` hoặc `insert` trả `LockedBooking`; gửi thông điệp nhận `LockedBooking`; ArchUnit ép cấu trúc.

**Files:** `app/{LockedBooking,BookingOutbox,BookingProperties,SagaRunner}.java`, `persistence/BookingRepository.java`, `messaging/{BookingMessages,OutboxBookingOutbox}.java`, `config/MessagingWiring.java` (sửa); test `BookingRepositoryTest`, `BookingConcurrencyTest`, `BookingOutboxTest`, `ArchitectureTest` (thêm luật), base `BookingIntegrationTest` (chép `PaymentIntegrationTest`: `@SpringBootTest` + `truncate`).

**Hình dữ liệu:** API ở mục "LockedBooking". `SagaRunner.run(LockedBooking, SagaInput) -> Optional<Booking>` là chỗ DUY NHẤT gọi `Saga.step`, `repo.apply`, `outbox.send` cho từng lệnh theo thứ tự trong `Transition.commands` và `outbox.emit` cho sự kiện, trong transaction của người gọi (`@Transactional(propagation = MANDATORY)`). `BookingMessages`: hằng topic và type, và record dây **của booking** (không dùng lại lớp của seat-inventory hay payment, ArchUnit cấm): `HoldSeats(bookingId,eventId,owner,seats)`, `ConfirmSeats(bookingId)`, `ReleaseSeats(bookingId)`, `ChargePayment(bookingId, long amountMinor, currency, paymentToken)`, `RefundPayment(bookingId, reason)`, và sự kiện `booking.events`: `BookingConfirmed(bookingId,eventId,owner,seats,contactEmail)`, `BookingFailed(bookingId,code)`, `BookingExpired(bookingId)`, `BookingCancelled(bookingId)` (from-ADR 0006 mục 5). Khóa Kafka = bookingId; `traceId` lấy từ `booking().traceId()` (E4).

**Test đỏ trước:**
- `BookingRepositoryTest`: `insertCreatesAPendingRowAndReturnsItLocked`; `insertWithTheSameOwnerAndKeyReturnsExistingWithoutADuplicateKeyError` (không ném, một dòng); `lockOfAnUnknownIdIsEmpty`; `applyWritesTheDeadlineFromThePostgresClock` (HOLD_REPLY: `deadline_at - now()` trong [29 s, 31 s]); `paymentWindowIsTheEarlierOfTimeoutAndHoldExpiryMinusMargin` (hai ca: hold còn lâu thì ≈ 120 s; hold hết sau 60 s thì ≈ 30 s; hold hết sau 10 s thì deadline đã ở quá khứ, E20); `dueIdsReturnsOnlyDueNonAttentionRowsOldestFirstUpToTheLimit`; `applyClearsAttentionAndWritesAttempts`.
- `BookingConcurrencyTest`: `twoTransactionsLockingOneBookingSerialize` (hai thread, thread 2 `lock` lúc thread 1 giữ khóa; sau commit thread 1 thread 2 thấy `attempts` đã tăng, cuối cùng `attempts = 2` không mất cập nhật); `eightSimultaneousInsertsWithOneKeyMakeOneRow` (một `Created`, bảy `Existing`).
- `BookingOutboxTest` (đọc dòng outbox thật): `everyCommandGoesToTheRightTopicWithTypeKeyAndTrace` (5 lệnh); `holdSeatsCarriesOwnerEventAndSeatsInRequestOrder`; `chargePaymentCarriesAmountAsAJsonIntegerAndTheTokenVerbatim` (chuỗi JSON chứa `"amountMinor":2500`, không có `2500.0` và không có dấu nháy quanh số); `sendingTheSameCommandTwiceUsesTwoDifferentMessageIds`; `anEventGoesToBookingEventsInTheSameTransaction` (rollback transaction thì không có dòng); `sendWithoutATransactionIsRejected`; `bookingConfirmedCarriesTheContactEmailAndNothingElseDoes` (chỉ `BookingConfirmed` có email).
- `ArchitectureTest` thêm: `onlyOutboxBookingOutboxTouchesTheOutboxWriter`; `onlyTheRepositoryImplementsLockedBooking` (lớp lồng `BookingRepository$Locked`); `noFieldHoldsALockedBooking`; `everyBookingOutboxMethodTakesALockedBookingFirst`; `bookingDoesNotUseOtherServicesMessageClasses` (không phụ thuộc `dev.ticketpool.inventory..` và `dev.ticketpool.payment..`; luật đầu tiên của file đã có sẵn, kiểm nó phủ cả hai).

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t3 -pl services/booking -am test` xanh (số thật vào ADR 0010; không dùng `sleep` trong test: dùng `CountDownLatch` và `Awaitility`).

**Răng:** (a) bỏ `for update` khỏi `lock` → `twoTransactionsLockingOneBookingSerialize` đỏ (`attempts = 1`); (b) thêm vào `web` (hoặc `app`) một lớp có `@Autowired OutboxWriter` → `onlyOutboxBookingOutboxTouchesTheOutboxWriter` đỏ (và `app` đã đỏ ở luật Task 1); (c) cho `OutboxBookingOutbox` nhận `messageId` từ ngoài và dùng lại → `sendingTheSameCommandTwiceUsesTwoDifferentMessageIds` đỏ; (d) bắt `DuplicateKeyException` thay cho `ON CONFLICT DO NOTHING` → `eightSimultaneousInsertsWithOneKeyMakeOneRow` đỏ (transaction đã bị hủy).

**Commit:** `feat(booking): add the locked-booking repository and the only path to the outbox`.

## Task 4: Nhận trả lời – listener, handler, topic, sự kiện cuối (L, PR A)

**Mục tiêu:** trả lời của seat-inventory và payment đi qua inbox, khóa dòng booking, hàm saga, và ghi lệnh kế tiếp cùng `booking.events` trong **một** transaction.

**Files:** `messaging/{ReplyListener,ReplyHandler,BookingTopicsConfig}.java`; `app/ReplyService.java`; test `ReplyHandlerTest`, `ReplyKafkaTest`, base `BookingKafkaTest` (dùng `KafkaTestSupport` của test-jar libs/messaging).

**Hình dữ liệu:** `ReplyListener`: một `@KafkaListener(id = "booking-replies", topics = {"seat-inventory.replies", "payment.replies"}, groupId = "booking")` (E15). `ReplyHandler.handle(String topic, Envelope e)`: một transaction (`TransactionTemplate`): `inbox.firstDelivery(e.messageId(), topic)` (false thì bỏ qua), kiểm `e.key()` bằng `bookingId` trong payload (sai thì `MalformedMessageException`), `ReplyService.apply(bookingId, SagaInput)`. `ReplyService`: `repo.lock(id)`; rỗng thì INFO và thoát (E3); có thì `SagaRunner.run`. Ánh xạ (topic, type) sang `SagaInput` là hàm thuần `ReplyHandler.toInput(String topic, Envelope e)` (Task 7a và 7b gọi lại đúng hàm này); type lạ trong topic là `MalformedMessageException` (DLT). Record dây trả lời (chỉ trường booking ĐỌC, E19): `SeatsHeld(bookingId, expiresAt)`, `SeatsHoldFailed|SeatsConfirmFailed|SeatsReleaseFailed(bookingId, code)`, `SeatsConfirmed(bookingId)`, `SeatsReleased(bookingId)`, `PaymentSucceeded(bookingId)`, `PaymentFailed|RefundFailed(bookingId, code)`, `PaymentRefunded(bookingId)`. `BookingTopicsConfig`: `NewTopic` `booking.events` (3 partition), `seat-inventory.replies.DLT` và `payment.replies.DLT` (1 partition), RF 1 (E2). Booking **không** khai báo `seat-inventory.replies` hay `payment.replies` (do service kia sở hữu).

**Test đỏ trước:**
- `ReplyHandlerTest` (gọi handler trực tiếp, Postgres thật, ghi dòng booking bằng `repo.insert`): `eachReplyAdvancesTheSagaAndWritesTheNextCommand` (tham số hóa: SeatsHeld sang PAYMENT_PENDING cộng `ChargePayment` đúng `amountMinor, currency, paymentToken`; PaymentSucceeded sang CONFIRMING cộng `ConfirmSeats`; SeatsConfirmed sang CONFIRMED cộng `BookingConfirmed` cùng `contactEmail`; PaymentFailed sang FAILED cộng `ReleaseSeats` cộng `BookingFailed`; SeatsConfirmFailed(HOLD_EXPIRED) sang REFUNDING(EXPIRED) cộng `RefundPayment(EXPIRED_HOLD)`; PaymentRefunded trong REFUNDING sang EXPIRED cộng `BookingExpired`); `aDuplicateDeliveryIsIgnoredAndDoesNotSendTwice` (cùng messageId hai lần: một dòng outbox); `aReplyForAnUnknownBookingIsConsumedWithoutAnError` (không ném, có dòng inbox, không dòng outbox); `anIgnoredPairIsConsumedAndLoggedAndChangesNothing` (SeatsHeld muộn khi FAILED); `aLatePaymentSucceededAfterFailureSendsRefundPaymentLatePayment` (mỗi lần giao với messageId khác thì một `RefundPayment` mới, mỗi cái có messageId riêng); `aKeyThatIsNotTheBookingIdIsMalformed`; `aTechnicalFailureRollsBackTheInboxRowAndTheStateChange` (`@MockitoSpyBean` trên `BookingOutbox` với `doAnswer(i -> { i.callRealMethod(); throw new IllegalStateException("boom"); })`: **gọi `emit` thật rồi mới ném**, để dòng outbox đã được ghi lúc lỗi xảy ra; sau lỗi: không dòng inbox, state cũ, **không dòng outbox nào**: sự kiện cuối cùng transaction với trạng thái cuối. Spy chỉ ném mà không gọi hàm thật thì đột biến (c) bên dưới không bị bắt); `aReplyAfterAttentionStillTransitionsAndClearsIt` (E7).
- `ReplyKafkaTest` (Boot thật, Kafka thật; **tạo bốn topic ngoại trước khi context lên**, E18): `aReplyOnEachTopicAdvancesTheBooking` (bản ghi JSON thô gửi bằng `KafkaTestSupport.send`, không dùng lớp của service khác); `aTopicThatAppearsAfterTheContextStartsIsPickedUp` (context lên khi `payment.replies` chưa có, tạo topic, gửi trả lời, dòng booking tiến trong 15 s; spike B đo 0,2 đến 1,0 s); `aMalformedReplyGoesToItsDeadLetterTopicAndTheNextOneStillRuns` (DLT `seat-inventory.replies.DLT` có đúng một bản ghi, trả lời tốt sau đó vẫn được xử lý); `theThreeTopicsBookingOwnsAreDeclared` (`booking.events`, hai DLT tồn tại).

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t4 -pl services/booking -am test` xanh; chạy riêng `-Dtest=ReplyKafkaTest` ba lần liên tiếp để thấy ổn định (4b-1 làm vậy cho lớp Kafka).

**Răng:** (a) bỏ lời gọi `inbox.firstDelivery` → `aDuplicateDeliveryIsIgnoredAndDoesNotSendTwice` đỏ; (b) ném `IllegalStateException` khi không có dòng → `aReplyForAnUnknownBookingIsConsumedWithoutAnError` đỏ (và ghi lại: ba lần retry rồi DLT cho từng trả lời cũ khi khởi động); (c) ghi `emit` bằng transaction riêng (`REQUIRES_NEW`) → `aTechnicalFailureRollsBackTheInboxRowAndTheStateChange` đỏ, vì dòng outbox do `emit` thật ghi vẫn còn dù trạng thái đã hoàn tác.

**Commit:** `feat(booking): consume seat-inventory and payment replies through the inbox and the saga`.

## Task 5: REST – tạo, đọc, hủy (L, PR A)

**Mục tiêu:** `POST /api/bookings` với Idempotency-Key, `GET /api/bookings/{id}` với 404 cho người khác, `POST /api/bookings/{id}/cancel`, đúng bảng REST và E9 đến E13.

**Files:** `web/{BookingController,ProblemAdvice,CreateBookingRequest,BookingView}.java`, `app/{BookingService,RequestLimits,CreateBooking}.java`; test `CreateBookingTest`, `IdempotencyTest`, `InputLimitsTest`, `AccessTest`, `CancelTest`, `RequestHashTest` (đơn vị).

**Hình dữ liệu:** `BookingService.create(Principal sub, String email, String key, CreateBookingRequest)`: kiểm giới hạn (E9) → băm (E10) → `repo.insert(NewBooking)`: `Created(locked)` thì `SagaRunner` chạy bước tạo (`Saga.create()`: ghi `HoldSeats` và hạn `HOLD_REPLY`); `Existing(b)` thì so `request_hash`: khớp trả `b`, khác ném `IdempotencyKeyReusedException` (422). `amountMinor = unitPriceMinor × seats.size()` (from-ADR 0008 mục 3); `traceId` = UUID bỏ gạch (E4). `ProblemAdvice` trả `application/problem+json` với trường `code` như seat-inventory (`INVALID_BOOKING_REQUEST`, `IDEMPOTENCY_KEY_REUSED`, `BOOKING_NOT_FOUND`, `BOOKING_NOT_CANCELLABLE`); `message` cắt 200 ký tự bằng `Text.truncate` (ArchUnit cho phép đúng lớp `Text`) và **không** chứa giá trị client. `BookingService.cancel`: `lock`, kiểm chủ (không phải chủ, không phải admin thì 404), `SagaRunner.run(Cancel)`, ánh xạ theo E13: `ignored` mà trạng thái là CANCELLED hoặc REFUNDING(CANCELLED) thì 200 không đổi gì, còn lại bị ignored thì 409.

**Test đỏ trước:**
- `CreateBookingTest`: `createReturns202WithLocationAndAPendingView`; `itWritesExactlyOneHoldSeatsWithTheOwnerSeatsAndTrace` (`owner = jwt.sub`, ghế đúng thứ tự); `amountIsUnitPriceTimesSeatsAndCurrencyComesFromConfig` (2 ghế thành 5000 USD; cấu hình khác thì khác); `paymentTokenIsCopiedVerbatimAndEmailComesFromTheClaim`; `aMissingEmailClaimStillCreatesTheBooking` (E11); `theFirstDeadlineIsThirtySecondsOnThePostgresClock`.
- `IdempotencyTest`: `replayWithTheSameBodyReturns202WithTheSameIdAndNoSecondMessage`; `sameKeyDifferentSeatsIs422` và `...DifferentToken...` và `...DifferentEvent...`; `sameKeyDifferentOwnerIsADifferentBooking`; `seatOrderDoesNotChangeTheHash`; `anAbsentTokenAndAnEmptyTokenAreTheSameBodyButExplicitTestOkIsNot` (E10); `eightSimultaneousRequestsWithOneKeyMakeOneBookingAndOneHoldSeats` (thread thật).
- `InputLimitsTest` (tham số hóa, mọi ca 400 `INVALID_BOOKING_REQUEST`, không giá trị gửi lên xuất hiện trong thân trả lời, không dòng booking, không dòng outbox): 9 ghế; 0 ghế; ghế trùng; ghế 101 ký tự (và 100 thì được); ghế rỗng; ghế chứa NUL; ghế chứa ký tự điều khiển; `paymentToken` 51 ký tự (50 thì được) và chứa NUL; `Idempotency-Key` 101 ký tự, rỗng, vắng; `eventId` không phải UUID; JSON hỏng; một chuỗi ghế dài 10 000 ký tự (400, không phản chiếu). Giới hạn kích thước thân request nói chung **không** nằm trong ADR 0008 và `server.tomcat.max-http-form-post-size` chỉ áp cho form, không cho JSON: không làm trong 4b-2, ghi vào mục "Chưa kiểm" của ADR 0010.
- `AccessTest`: alice tạo; alice GET 200; **olivia GET 404** (không 403); admin (jwt có `realm_access.roles = [admin]`, unit test vì realm không có user admin, E12) GET 200; không token 401; `olivia POST` 403; id không tồn tại 404; olivia hủy booking của alice 404 và dòng không đổi.
- `CancelTest` (đặt trạng thái trực tiếp bằng SQL rồi gọi REST): PENDING sang 200 CANCELLED, `ReleaseSeats`, `BookingCancelled`; PAYMENT_PENDING sang 200 REFUNDING (outcome CANCELLED), `ReleaseSeats` và `RefundPayment(CANCELLED)`; CANCELLED và REFUNDING(CANCELLED) sang 200 và số dòng outbox không đổi; CONFIRMING, CONFIRMED, FAILED, EXPIRED, REFUNDING(EXPIRED) sang 409 `BOOKING_NOT_CANCELLABLE`.

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t5 -pl services/booking -am test` xanh.

**Răng:** (a) bỏ so sánh `request_hash` → `sameKeyDifferentSeatsIs422` đỏ; (b) bỏ kiểm chủ trong `get` → `olivia GET 404` đỏ; (c) đổi `authenticated()` của GET thành `hasRole("customer")` → olivia nhận 403 và ca 404 đỏ (chứng minh E12); (d) nâng giới hạn ghế từ 8 lên 9 → ca 9 ghế đỏ.

**Commit:** `feat(booking): add the booking REST API with idempotency keys and owner-only reads`.

## Task 6: Job hạn, cô lập dòng lỗi và các đường SIMULATED (L, PR A)

**Mục tiêu:** mọi trạng thái chờ có hạn; job quét 5 s, lô 50, một transaction mỗi dòng, kiểm lại sau khi khóa; dòng lỗi không chặn dòng khác (ADR 0009 F3); ba đường mà script verify không chờ nổi được chứng minh bằng Testcontainers và ghi rõ là **mô phỏng**.

**Files:** `app/DeadlineService.java`, `config/DeadlineScheduler.java` (`@ConditionalOnProperty booking.deadline.enabled`, vòng lặp tiếp khi lô đầy như `CompleterScheduler` của payment); test `DeadlineServiceTest`, ba lớp `Simulated*Test` và `PeerSimulator` (test helper: consumer của `seat-inventory.commands` và `payment.commands` theo kịch bản, trả lời bằng JSON thô qua `KafkaTestSupport.send`).

**Hình dữ liệu:** `DeadlineService.runOnce()` trả số dòng đã lấy: `ids = repo.dueIds(50)` rồi với mỗi id một `TransactionTemplate`: `repo.lock(id)`; **kiểm lại sau khi khóa**: `booking().due()` và `not booking().attention()` (dòng đã bị trả lời cập nhật thì bỏ qua); `SagaRunner.run(Deadline)`. Lỗi trong một dòng: transaction dòng đó hoàn tác, `repo.postpone(id, retry-delay)` trong transaction riêng, một dòng ERROR không in giá trị (E14).

**Test đỏ trước:**
- `DeadlineServiceTest` (Postgres thật, đặt `deadline_at` bằng SQL, không `sleep`): `aDuePendingBookingFailsWithHoldTimeoutAndReleasesTheSeats`; `aDuePaymentPendingBookingStartsTheRefundAndReleasesTheSeats`; `aDueConfirmingBookingResendsConfirmSeatsWithANewMessageId` (`attempts` 0 sang 1; hạn mới); `aDueConfirmingBookingAtTheCapRaisesAttentionAndSendsNothing` (cộng một dòng ERROR); `aDueRefundingBookingResendsRefundPaymentAndStopsAtTheCapToo`; `anAttentionRowIsNeverPicked`; `aBatchIsAtMostFiftyAndTheSchedulerLoopDrainsTheRest` (120 dòng đến hạn, ba lần `runOnce` lấy 50, 50, 20); `eachRowHasItsOwnTransaction`; `aReplyThatWinsTheRaceIsNotOverwrittenByTheDeadline` (thread A giữ khóa và áp `SeatsHeld`, job chờ khóa, sau commit job thấy hạn đã đổi và không làm gì: state PAYMENT_PENDING); `aPoisonRowDoesNotBlockTheRowsAfterIt` (spy `BookingOutbox` ném cho đúng một id: dòng đó vẫn state cũ, `deadline_at` lùi ≈ 60 s, các dòng khác (cả trước và sau nó, 120 dòng) xong, ERROR đúng một dòng, thông báo ≤ 200 ký tự không chứa ký tự điều khiển).
- Ba lớp SIMULATED (Boot thật, Postgres và Kafka thật, `PeerSimulator` **giả** seat-inventory và payment; bốn topic ngoại tạo trước, E18; tên lớp và `@DisplayName` bắt đầu bằng `SIMULATED`; dùng `booking.*-timeout` ngắn hoặc đặt `deadline_at` bằng SQL rồi gọi `runOnce()` thay vì chờ):
  - `SimulatedExpiredHoldRefundTest`: đi thật từ `POST` qua SeatsHeld, PaymentSucceeded; peer trả `SeatsConfirmFailed(HOLD_EXPIRED)` cho ConfirmSeats; mong `RefundPayment(EXPIRED_HOLD)` trên `payment.commands`, peer trả `PaymentRefunded`, booking EXPIRED, `booking.events` có đúng một `BookingExpired`, thứ tự lệnh theo key đúng (HoldSeats, ChargePayment, ConfirmSeats, RefundPayment).
  - `SimulatedPaymentTimeoutTest`: peer không trả lời ChargePayment; `runOnce()` sau khi đặt hạn: REFUNDING(FAILED, PAYMENT_TIMEOUT), thấy `ReleaseSeats` và `RefundPayment(PAYMENT_TIMEOUT)`, peer trả `PaymentRefunded` sang FAILED(PAYMENT_TIMEOUT) và `BookingFailed`; sau đó peer gửi `PaymentSucceeded` muộn: thấy `RefundPayment(LATE_PAYMENT)` và booking vẫn FAILED.
  - `SimulatedAttentionTest`: peer không bao giờ trả `SeatsConfirmed`: sau năm lần gửi lại (tổng sáu `ConfirmSeats`, sáu messageId khác nhau) dòng có `attention = true`, ERROR, không còn lệnh; rồi `SeatsConfirmed` muộn đưa booking sang CONFIRMED và xóa `attention`; ca thứ hai: peer trả `RefundFailed(REFUND_REJECTED)` mỗi lần: trần đạt sau năm lần gửi lại tức thì (E6), `attention = true`.

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t6 -pl services/booking -am test` xanh; ba lớp `Simulated*` chạy ba lần liên tiếp không lần nào đỏ. Ghi vào ADR 0010 bằng chữ rằng chúng **mô phỏng** peer, không chứng minh peer thật nói đúng (việc của Pact ở Task 7a và 7b và script ở Task 9).

**Răng:** (a) bỏ bước kiểm lại sau khi khóa → `aReplyThatWinsTheRaceIsNotOverwrittenByTheDeadline` đỏ; (b) bỏ trần (`attempts < max` luôn đúng) → `aDueConfirmingBookingAtTheCapRaisesAttentionAndSendsNothing` và `SimulatedAttentionTest` đỏ; (c) bỏ `postpone` → `aPoisonRowDoesNotBlockTheRowsAfterIt` đỏ (dòng hỏng quay lại mỗi nhịp); (d) bỏ savepoint hoặc transaction riêng (dùng một transaction cho cả lô) → cùng test đỏ.

**Commit:** `feat(booking): add the deadline job and the simulated refund, timeout and attention paths`.

**Điểm cắt PR:** ở đây. Trước khi mở PR A: `mvn -B -pl services/booking -am verify` xanh, bốn image cũ và booking build được, ADR 0010 có mục Task 0 đến 6.

## Task 7a: Message Pact – booking đọc trả lời của seat-inventory và payment (L, PR B)

**Mục tiêu:** ADR 0008 mục 7 và ADR 0006 mục 10: booking viết pact cho các trả lời nó đọc; seat-inventory và payment verify bằng **handler thật và dòng outbox thật**. Dùng message Pact thật (spike A, measured-in-scratch: chạy được trên Boot 4 và Jackson 3), không dùng JSON thô. File pact được commit; test consumer ghi lại đúng file đó và CI kiểm không có khác biệt.

**Bốn file (E19), 16 interaction.** Chỉ liệt kê trường consumer ĐỌC; `messageId` và `key` bằng `stringMatcher` UUID, `type` bằng `stringValue` (đổi tên type làm đỏ), mã lỗi bằng `stringType`, thời gian bằng regex ISO-8601 kết thúc `Z`, `seats` bằng `eachLike(..., PactDslJsonRootValue.stringType(...))`, `amountMinor` bằng `integerType`.

| File (consumer → provider) | Interaction (description) | Trường đọc trong payload |
|---|---|---|
| `booking-seat-inventory.json` (booking → seat-inventory), 6 | `a SeatsHeld reply` | `bookingId`, `expiresAt` |
| | `a SeatsHoldFailed reply`, `a SeatsConfirmFailed reply`, `a SeatsReleaseFailed reply` | `bookingId`, `code` |
| | `a SeatsConfirmed reply`, `a SeatsReleased reply` | `bookingId` |
| `booking-payment.json` (booking → payment), 4 | `a PaymentSucceeded reply`, `a PaymentRefunded reply` (không `paymentRef`: có thể null) | `bookingId` |
| | `a PaymentFailed reply`, `a RefundFailed reply` | `bookingId`, `code` |
| `seat-inventory-booking.json` (seat-inventory → booking), 3 | `a HoldSeats command` | `bookingId`, `eventId`, `owner`, `seats` |
| | `a ConfirmSeats command`, `a ReleaseSeats command` | `bookingId` |
| `payment-booking.json` (payment → booking), 3 | `a ChargePayment command with a payment token`, `a ChargePayment command without a payment token` | `bookingId`, `amountMinor` (integer), `currency` (`[A-Z]{3}`), `paymentToken` (chỉ ở ca có token) |
| | `a RefundPayment command` | `bookingId`, `reason` |

**Files:** booking: `pom.xml` (consumer và provider junit5, `pact.version` 4.7.7, surefire `pact.rootDir=../../pacts`), `src/test/.../pact/SeatInventoryReplyPactTest.java`, `PaymentReplyPactTest.java`. seat-inventory: `pom.xml` (thêm `au.com.dius.pact.provider:junit5` test; đã đo ở bản sao tạm), `src/test/java/dev/ticketpool/inventory/InventoryReplyPactVerificationTest.java` (**cùng package `dev.ticketpool.inventory`** vì `InventoryIntegrationTest` là package-private; kế thừa nó như spike A). payment: `pom.xml` (`pact.version`, provider junit5, surefire `pact.rootDir`), `src/test/java/dev/ticketpool/payment/PaymentReplyPactVerificationTest.java` (kế thừa `PaymentIntegrationTest`: scheduler **tắt**, test tự gọi `PaymentCompleter.completeDue()` khi cần). `.github/workflows/payment.yml`: thêm `'pacts/**'` vào cả hai `paths` và dòng `- run: git status --porcelain -- pacts | tee /dev/stderr | (! grep .)` sau bước `verify` (đúng như `seat-inventory.yml`, read-in-repo).

**Thứ tự (pact phải được commit TRƯỚC test provider tương ứng, vì thiếu pact thì verify đỏ):**
1. Test consumer của booking ghi `booking-seat-inventory.json` và `booking-payment.json`; mỗi interaction giải mã thông điệp **bằng đường sản xuất** `ReplyHandler.toInput(topic, envelope)` (Task 4) rồi khẳng định `SagaInput` (loại, `code`, `holdExpiresAt`). Chạy hai lần, `cmp` hai file; commit pact.
2. Test provider seat-inventory: mỗi `@PactVerifyProvider("<description>")` dựng `Envelope` lệnh bằng helper của `SeatCommandHandlerTest` (đọc và chép, đã tồn tại), gọi `SeatCommandHandler.handle(Envelope)` rồi trả `select envelope::text from outbox where type = ? order by id desc limit 1` (mẫu đã chạy ở spike A). Trình tự mỗi ca: **SeatsHeld** = `HoldSeats` ghế trống. **SeatsHoldFailed** = `HoldSeats` hai lần cùng ghế với hai bookingId, lấy dòng của lần hai. **SeatsConfirmed** = `HoldSeats` rồi `ConfirmSeats`. **SeatsConfirmFailed** = `ConfirmSeats` khi chưa có hold (HOLD_NOT_FOUND). **SeatsReleased** = `HoldSeats` rồi `ReleaseSeats`. **SeatsReleaseFailed** = `HoldSeats`, `ConfirmSeats`, `ReleaseSeats` (HOLD_ALREADY_CONFIRMED). Tên record và type đã kiểm tồn tại (read-in-repo): `SeatMessages.SeatsHeldReply`, `SeatMessages.Failure`, hằng `SEATS_HELD` v.v.
3. Test provider payment: dựng `Envelope` bằng helper của `PaymentCommandHandlerTest` (đã có `charge(...)`), gọi `PaymentCommandHandler.handle(Envelope)` (đã kiểm tồn tại, read-in-repo), đọc dòng `outbox` theo type. **PaymentSucceeded** = `ChargePayment` `test_ok`; **PaymentFailed** = `ChargePayment` `test_declined`. Đọc code thì hai ca này trả lời ngay khi độ trễ bằng 0 (`PaymentService.onCharge`, `decideNow`); **nếu sau `handle` chưa có dòng trả lời** (dòng còn PENDING) thì gọi `PaymentCompleter.completeDue()` rồi đọc, và ghi cách nào đúng vào ADR 0010. **PaymentRefunded** = `RefundPayment` cho booking chưa từng tính tiền (bia mộ, `paymentRef` null). **RefundFailed** = `ChargePayment` `test_refund_fails` (cộng `completeDue()` nếu cần) rồi `RefundPayment` (REFUND_REJECTED). Mọi lệnh mang `messageId` mới.

**Test đỏ trước:** test consumer đỏ vì thiếu mã (biên dịch, cần `ReplyHandler.toInput`); mỗi lớp provider đỏ vì **thiếu file pact** (ghi lại thông báo thật của pact-jvm) cho tới khi pact đã commit.

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t7a -pl services/booking,services/seat-inventory,services/payment -am test -Dtest='*Pact*' -Dsurefire.failIfNoSpecifiedTests=false` xanh; chạy lần hai rồi `git status --porcelain -- pacts` rỗng (`cmp` cho từng file). **unverified: Linux** (CI lần đầu): máy này là Windows, nhưng `.gitattributes` ép `pacts/*.json eol=lf` và spike A không thấy CR.

**Răng (mỗi cái đo rồi khôi phục):** (a) đổi `expiresAt` thành `expires` trong `SeatsHeldReply` của seat-inventory → `InventoryReplyPactVerificationTest` ca `a SeatsHeld reply` đỏ (spike A đo thông báo `missing the following keys: expiresAt` với bản dựng tay; với dòng outbox thật chưa đo, **unverified**); (b) đổi tên trường `bookingId` trong record `SeatsHeld` của booking → test consumer đỏ, và nếu chỉ sửa interaction cho khớp thì `git diff pacts/` không rỗng (bằng chứng cho bước CI); (c) đổi type `PaymentRefunded` thành `PaymentRefund` ở payment → `PaymentReplyPactVerificationTest` ca `a PaymentRefunded reply` đỏ.

**Commit:** `test(contract): add message pacts for the replies booking consumes` (kèm sửa `payment.yml`).

## Task 7b: Message Pact – seat-inventory và payment đọc lệnh của booking (M, PR B)

**Mục tiêu:** hướng ngược lại của 7a: seat-inventory và payment là consumer của lệnh, booking là provider và verify bằng **dòng outbox thật** do `BookingOutbox` ghi (Task 3). Bảng interaction của hai file `seat-inventory-booking.json` (3) và `payment-booking.json` (3) nằm ở Task 7a.

**Files:** seat-inventory: `src/test/java/dev/ticketpool/inventory/messaging/BookingCommandsPactTest.java` (consumer `seat-inventory`, provider `booking`; cùng thư mục với `CatalogClientPactTest` để lấy mẫu). payment: `src/test/java/dev/ticketpool/payment/BookingCommandsPactTest.java`. booking: `src/test/.../pact/BookingCommandPactVerificationTest.java` (`@Provider("booking")`, `@PactFolder("../../pacts")`). Hai pom đã có dep consumer từ 7a hoặc đã có sẵn (`CatalogClientPactTest` dùng consumer junit5 ở seat-inventory; payment cần thêm consumer junit5 và `pact.version` nếu 7a chưa thêm).

**Thứ tự:** (1) test consumer ở seat-inventory giải mã bằng `codec.payload(envelope, SeatMessages.HoldSeats.class)` (và `ConfirmSeats`, `ReleaseSeats` thật); ở payment bằng `PaymentMessages.ChargePayment.class` và `RefundPayment.class` thật, với `amountMinor` là `integerType` (đọc `EnvelopeCodec`: số thực hoặc chuỗi bị từ chối). Chạy hai lần, `cmp`, commit hai pact. (2) `BookingCommandPactVerificationTest`: mỗi `@PactVerifyProvider` tạo booking bằng `repo.insert` trong `TransactionTemplate`, gọi `BookingOutbox` với `LockedBooking` tương ứng (HoldSeats, ConfirmSeats, ReleaseSeats, ChargePayment có token, ChargePayment không token (booking có `paymentToken` rỗng), RefundPayment) rồi đọc dòng outbox. **Chưa đo:** hai file pact cùng provider `booking` trong một `@PactFolder` (spike A chỉ có một consumer). Nếu pact-jvm chỉ nạp được một, tách thành hai lớp provider, mỗi lớp lọc consumer bằng `@Consumer("seat-inventory")` và `@Consumer("payment")` (tên annotation cần kiểm khi làm, **unverified**).

**Test đỏ trước:** consumer đỏ vì thiếu lớp; provider đỏ vì thiếu pact, ghi thông báo thật.

**Lệnh và kết quả:** `bash /tmp/tp-4b2/bg.sh t7b -pl services/booking,services/seat-inventory,services/payment -am test -Dtest='*Pact*' -Dsurefire.failIfNoSpecifiedTests=false` xanh, hai lần, `git status --porcelain -- pacts` rỗng. Chạy cả `mvn -B -pl services/seat-inventory,services/payment -am verify` để chắc không test cũ nào đỏ vì pom mới.

**Răng:** (a) đổi tên trường `owner` trong record `HoldSeats` của booking → `BookingCommandPactVerificationTest` ca `a HoldSeats command` đỏ; (b) đổi `amountMinor` của `ChargePayment` ở booking sang `double` → ca `a ChargePayment command ...` đỏ; (c) đổi tên trường `reason` của `RefundPayment` ở booking → ca `a RefundPayment command` đỏ.

**Commit:** `test(contract): add message pacts for the commands booking produces`.

## Task 8: Compose, gateway và cổng kiểm image (M, PR B)

**Mục tiêu:** booking chạy trong Compose (chỉ loopback, `mem_limit: 512m`, cổng host qua biến), gateway định tuyến `/api/bookings/**` (E1, E16), và năm image build được từ cây sạch.

**Files:** `deploy/compose/compose.yaml`, `services/gateway/src/main/resources/application.yaml`, test mới `services/gateway/src/test/java/dev/ticketpool/gateway/RoutesTest.java`.

**Hình dữ liệu (plan):** service `booking` như `payment`: `profiles: [core, full]`; `DB_URL: jdbc:postgresql://postgres:5432/booking`, `DB_USER: booking`, `DB_PASSWORD` (giá trị dev ở `init.sql`, đặt như các service khác trong Compose), `KAFKA_BOOTSTRAP_SERVERS: kafka:19092`, `KEYCLOAK_ISSUER` và `KEYCLOAK_JWKS` như seat-inventory, `JAVA_OPTS` như seat-inventory; `restart: on-failure`; `depends_on` postgres và kafka `service_healthy` (**không** thêm gì cho topic ngoại: spike B); `ports: ["127.0.0.1:${BOOKING_HOST_PORT:-8084}:8084"]`; `mem_limit: 512m`. Gateway: env `BOOKING_URI: http://booking:8084`, `depends_on` `booking: { condition: service_started }`. Route: `- id: booking`, `uri: ${BOOKING_URI:http://localhost:8084}`, `predicates: [Path=/api/bookings/**]`.

**Test đỏ trước:** `RoutesTest.routesIncludeBookingBehindTheApiPrefix` (context riêng **chỉ đọc** `RouteDefinitionLocator`, không gọi mạng: id gồm `event-catalog`, `seat-inventory`, `booking`; predicate `Path` của booking là `/api/bookings/**` và uri chứa `8084` khi biến `BOOKING_URI` không đặt); `BookingRouteSecurityTest` (context khác với `properties = {"BOOKING_URI=http://localhost:1", "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks"}` như `SecurityTest` đặt jwks: `GET /api/bookings/<uuid>` không token là 401; có `mockJwt()` thì status **không** là 401 hay 403 (yêu cầu đã qua bảo mật và bị chuyển tiếp tới cổng 1, nơi không có gì; mã chính xác khi upstream từ chối kết nối là unverified, đừng khẳng định 502 hay 503 trước khi đo). Lý do tách: mặc định `localhost:8084` là cổng mà một container của dự án khác đang giữ trên máy này (spike C), nên test không được chuyển tiếp tới đó.

**Lệnh và kết quả:** (1) `bash /tmp/tp-4b2/bg.sh t8a -pl services/gateway test` xanh. (2) Cấu hình: `source /tmp/tp-4b2/env.sh; docker compose --env-file .env -f deploy/compose/compose.yaml --profile core config -q` exit 0; `... config | grep -A1 'published:'` cho booking ra `"18084"` khi `BOOKING_HOST_PORT=18084` và `"8084"` khi không đặt (đo cả hai). (3) Cổng kiểm năm image từ `git archive HEAD` như Task 1, **mỗi** image exit 0. (4) **Chỉ khi người điều phối đang chạy stack lõi:** `source /tmp/tp-4b2/env.sh; docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build booking gateway` (tạo lại đúng hai service này), đợi 75 s: `docker logs ticketpool-booking-1` có `Started BookingApplication` và Flyway áp 2 migration; `docker exec ticketpool-postgres-1 psql -U postgres -d booking -At -c '\dt'` có `booking`, `outbox`, `processed_messages`, `flyway_schema_history` (**đo trên volume hiện có, không cấp phát gì thêm**); `kafka-topics --list` có `booking.events`, `seat-inventory.replies.DLT`, `payment.replies.DLT`; `curl -s -o /dev/null -w '%{http_code}' http://localhost:18084/actuator/health` là 200; `GET http://localhost:8080/api/bookings/<uuid ngẫu nhiên>` qua gateway: không token 401, token alice 404 `BOOKING_NOT_FOUND`. Ghi lại thời gian `Started` và việc booking đã nhận hết trả lời cũ (log: các dòng INFO "no booking" cho trả lời của script 4a và 4b-1, E3) mà không có ERROR.

**Răng:** xóa dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway trong bản sao `/tmp/tp-4b2/gate` → `docker build` hỏng (nếu Task 1 đã đo thì chỉ dẫn chiếu tới số đo đó); đổi predicate route thành `/api/booking/**` → `RoutesTest` đỏ.

**Commit:** `feat(deploy): run booking in Compose behind the gateway on /api/bookings`.

## Task 9: verify-phase4b.sh trên stack thật và đo bộ nhớ (L, PR B)

**Mục tiêu:** ADR 0008 mục 9: đường vui tới CONFIRMED; `test_declined` tới FAILED và ghế AVAILABLE lại trong snapshot; replay Idempotency-Key trả cùng id; cùng khóa khác body 422; người khác GET 404; hủy khi PAYMENT_PENDING. Cộng đo bộ nhớ theo quy tắc 80 phần trăm.

**Files:** `scripts/verify-phase4b.sh` (LF, ghi bằng công cụ ghi file; `bash -n` và `file | grep -c CRLF` ra 0), `docs/runbooks/resource-baseline.md` (mục `## booking (phase 4b-2)`).

**Cách script chạy (plan):**
- **Token:** hàm `token()` chép từ `scripts/verify-phase3.sh` (client `ticketpool-cli`, password grant, `alice` là customer, `olivia` là organizer; không có user admin nên đường đọc của admin chỉ có unit test). **Lấy token mới ngay trước mỗi pha** (sống 300 s; script chạy tới vài phút do `test_slow`).
- **Ghế (E21):** mở sự kiện `e0000000-0000-4000-8000-000000000001` bằng olivia (idempotent), lấy snapshot `/api/inventory/events/$EVENT/seats` (`sections[].rows[].seats` là chuỗi, mỗi ký tự một ghế theo số tăng dần: `A` trống, `H` giữ, `S` bán; read-in-repo `SeatSnapshot.java`); chọn **5 ghế AVAILABLE từ cuối** (khu và hàng cuối trước), khóa ghế `section:row:number`; **không bao giờ `A:1:1`** (verify-phase4a cần). Không đủ 5 thì `FAIL` kèm gợi ý `docs/runbooks/reset-inventory.md` (script không tự reset). Mỗi lần chạy bán đúng **một** ghế vĩnh viễn (ca vui; CONFIRMED không hoàn lại được, ADR 0008 mục 5); các ca còn lại hold rồi nhả. Nhờ chọn ghế từ snapshot, script chạy lại được cho tới khi hết ghế mà không cần reset sau mỗi lần.
- Các ca (mỗi bookingId và khóa idempotency mới; chờ bằng vòng `poll` có trần, không `sleep` cố định; đọc DB bằng `docker compose exec -T postgres psql -U postgres -d booking -At` như script 4a và 4b-1):
  1. **Vui:** `POST /api/bookings` alice, ghế G1, không token: 202 và `Location`; poll `GET` tới `CONFIRMED` (trần 30 s); snapshot G1 là `S`; `booking.events` của id có đúng một `BookingConfirmed` (psql, bảng `outbox` của DB booking); DB `payment` dòng `CHARGED` với `amount_minor = 2500`.
  2. **Bị từ chối:** G2, `paymentToken: test_declined`: poll tới `FAILED`, `failureCode = CARD_DECLINED`; poll snapshot tới G2 là `A` (trần 15 s); một `BookingFailed`.
  3. **Idempotency:** G3 với `test_declined`, khóa K: 202 id X; gửi lại cùng thân và khóa: 202 cùng X; cùng khóa, ghế G4: 422 `IDEMPOTENCY_KEY_REUSED`; psql: `count(*) from booking where idempotency_key = K` bằng 1.
  4. **Quyền:** olivia `GET` booking X: 404; alice: 200; không token: 401; olivia `POST`: 403.
  5. **Hủy khi PAYMENT_PENDING:** G5, `test_slow` (payment trả sau 15 s): poll tới `PAYMENT_PENDING` (trần 10 s), `POST .../cancel` alice: 200; poll tới `CANCELLED` (trần 30 s); snapshot G5 là `A`; DB payment dòng `VOIDED` (bia mộ: lệnh hoàn tiền thắng, ADR 0008 mục 4).
- In `PASS phase 4b booking` khi mọi kiểm đạt; `FAIL <lý do>` và exit 1 khi không. Chạy hai lần liên tiếp: lần hai vẫn PASS (chọn ghế mới).
- **Không kiểm trong script (nằm ở Task 6, SIMULATED):** EXPIRED và hoàn tiền khi hold hết hạn giữa lúc thanh toán, timeout thanh toán, `attention = true`.

**Test đỏ trước (script):** chạy script trước khi Task 8 tạo lại stack (hoặc với `booking` chưa chạy): phải `FAIL` ở ca 1 với lý do đọc được, không treo quá trần. Không dừng stack của người điều phối để tạo ca này.

**Đo bộ nhớ (cùng phương pháp 4b-1, ADR 0009 Task 7; một mẫu mỗi hàng):** (i) sau `up` và 75 s: `docker stats --no-stream` cho `ticketpool-booking-1`; (ii) sau script PASS cộng 100 booking `test_declined` tuần tự qua gateway (mỗi cái hold rồi nhả, không bán ghế) và 20 s: đo lại; kiểm outbox đã gửi/tổng bằng nhau, `RestartCount = 0`. Quy tắc: dưới 80 phần trăm của 512 MiB (409,6 MiB). Ghi cả đỉnh của các mẫu và (nếu đọc thêm lúc rảnh) lần đọc cao nhất, như 4b-1 ghi 76,3 phần trăm. **Nếu vượt 80 phần trăm** (inferred có thể xảy ra: seat-inventory 78,3 phần trăm): kéo **một đòn bẩy mỗi lần** và đo lại cùng phương pháp: `-Xmx` 128m xuống 112m, `-XX:MaxDirectMemorySize` 64m xuống 48m, `fetch.max.bytes` của consumer (đã 1 MiB), `-Xss`; giữ đòn bẩy nào làm đạt mà test vẫn xanh, ghi các đòn bẩy đã thử vào ADR 0010 cùng số đo. Ghi tổng bộ nhớ của stack lõi sau khi có booking (ADR 0008 mục 2 ước tính khoảng 2,8 GB, **inferred**).

**Răng:** trên bản sao script ở `/tmp/tp-4b2/`, đổi trạng thái mong đợi của ca 1 từ `CONFIRMED` sang `FAILED` → script phải `FAIL` exit 1 (đo); đổi mã 404 của ca 4 thành 403 → `FAIL`.

**Commit:** `test(verify): add verify-phase4b.sh and the booking memory measurement`.

## Task 10: Tài liệu, ADR 0010, Errata 4b-2 (M, PR B)

**Mục tiêu:** đóng 4b-2 bằng tài liệu mà mọi số lấy từ ADR 0010 (số đo thật), không từ kế hoạch này.

**Files:** `docs/architecture/phase-4b2-booking.md` (Create; theo mẫu `phase-4b1-payment.md`: vị trí trong hệ thống, một booking đi qua hệ thống (sequence mermaid: vui, declined, hủy), vòng đời (state diagram 8 trạng thái), vì sao một đường duy nhất ghi outbox, hạn và `attention`, giới hạn đã biết, chứng cứ, bộ nhớ, bản đồ tới code; nói rõ nếu sơ đồ chưa render thử), `docs/architecture/README.md` (hàng mới và sơ đồ hệ thống thêm booking), `README.md` (hàng 4b-2 thành `done`, mục mô tả booking, số test, câu bộ nhớ; sửa câu "No booking flow yet" và dòng "Chưa có: booking"), `docs/adr/0010-phase4b2-deviations.md` (đóng: mục "Kết luận", "Lệch so với ADR 0008", "Chưa kiểm"), `docs/adr/0008-phase4b-payment-and-booking-design.md` (thêm khối `## Errata 4b-2` cuối file: E1 đến E21 đã đối chiếu với mã, mỗi mục một đoạn ngắn trỏ ADR 0010; thân ADR giữ nguyên), `docs/runbooks/resource-baseline.md` (đã có từ Task 9; kiểm lại mục bộ nhớ).

**Việc:** (1) mỗi mục E trong sổ Errata: đối chiếu với mã đã merge; mục nào mã làm khác thì sửa lời Errata (và ghi ở ADR 0010) chứ không sửa mã; (2) bảng "Chưa kiểm" của ADR 0010 gồm mọi thứ mà bộ test và script chưa chứng minh (xem mục cuối kế hoạch này, đối chiếu lại); (3) số test cuối: `mvn -B test` toàn reactor, ghi từng module và tổng; (4) chạy lại các script verify liên tiếp (phase 1, 3, 4a, 4b-1, 4b) với reset inventory giữa chúng theo `docs/runbooks/reset-inventory.md` (thêm `--profile core` và `source /tmp/tp-4b2/env.sh`, chờ 30 s sau restart, như 4b-1) nếu người điều phối cho phép chạm stack; (5) kiểm `grep -rn "No booking flow\|Chưa có: booking\|booking: giai đoạn 4b-2" README.md docs/` không còn câu cũ.

**Test đỏ trước:** không có mã; kiểm bằng `grep` ở bước (5) và `git diff --stat` chỉ chạm file tài liệu.

**Răng:** không áp dụng (tài liệu); thay bằng kiểm chéo: mỗi con số trong trang kiến trúc tìm được trong ADR 0010 bằng `grep`.

**Commit:** `docs: record phase 4b-2 (architecture page, ADR 0010, errata, README)`.

## Tự rà soát (viết cuối, 2026-12-27 00:27 giờ máy dev; đã sửa theo lượt phản biện của advisor lúc 00:23)

### Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu)

| Yêu cầu | Task | Ghi chú |
|---|---|---|
| Mục 5: 8 trạng thái, bảng (trạng thái × đầu vào), hàm thuần, test mọi cặp | 2 | 112 cặp, ca `attempts = 5`, bất biến |
| Mục 5: PAYMENT_PENDING hạn `LEAST(...)` luôn trước hold | 3 (SQL), 6 | E20 |
| Mục 5: hủy qua REST, 409 cho CONFIRMING và CONFIRMED, idempotent cho CANCELLED | 5 | E13 |
| Mục 5: thanh toán đến muộn gửi RefundPayment(LATE_PAYMENT) | 2, 4, 6 | |
| Mục 5: hạn cho mọi trạng thái chờ, quét 5 s, lô 50, một transaction mỗi dòng, kiểm lại sau khóa, trần 5 rồi `attention` | 3, 6 | E5, E7, E14 |
| Mục 5: `lock`/`insert` trả `LockedBooking` là đường duy nhất tới outbox; ArchUnit; messageId mới mỗi thông điệp | 3 | OutboxWriter tự sinh messageId (read-in-repo) |
| Mục 5: Idempotency-Key, `request_hash`, 422, bên thua đọc lại | 5 | E10; `ON CONFLICT DO NOTHING` rồi đọc lại |
| Mục 5: giới hạn 8 ghế, khóa ghế 100, token 50, khóa idempotency 100 | 5 | E9 |
| Mục 5: `booking.events` cùng transaction với trạng thái cuối | 3, 4 | test rollback |
| Mục 5 và 3.4: phân quyền customer, chủ hoặc admin, 404 | 1, 5 | E12; admin chỉ unit test |
| Mục 3.1, 3.3: `amountMinor = 2500 × ghế`, USD, claim email | 5 | E11 |
| Mục 6: thứ tự khởi động, topic của service khác | spike B, 4, 8 | đo; giữ mặc định + `restart: on-failure` |
| Mục 7: message Pact hai chiều, sửa test seat-inventory và payment | 7 | spike A: dùng được; bốn file |
| Mục 9: `verify-phase4b.sh` năm ca | 9 | token, chọn ghế, không cần reset mỗi lần |
| Mục 9: EXPIRED, timeout thanh toán, `attention` bằng Testcontainers, ghi MÔ PHỎNG | 6 | ba lớp `Simulated*` |
| Mục 2: bộ nhớ dưới 80 phần trăm | 9 | đòn bẩy ghi sẵn |
| Đóng gói: Dockerfile, bốn dòng COPY, Compose, gateway, `booking.yml` (SHA ghim, `libs/**`), cổng host biến, DB trên volume cũ | 1, 8 | DB đã có (measured-live) |
| Tài liệu: trang kiến trúc, README, ADR 0010, Errata 4b-2, runbook bộ nhớ | 9, 10 | |

### Quét chỗ trống

Đã quét file này tìm `TBD`, `TODO`, `XXX`, `FIXME`, `???` và các câu "sẽ quyết sau": kết quả: mỗi từ khóa xuất hiện đúng một lần, chính là câu liệt kê này (grep -c), nên không có chỗ trống thật. Quyết định còn để cho implementer (có chủ ý, có nơi ghi): cách đặt tên lớp test phụ và thứ tự bước `-Dtest`; kiểm tra cách nạp hai pact cùng provider ở Task 7b (có phương án dự phòng).

### Nhất quán tên

Các tên dùng xuyên task: `LockedBooking` (interface ở `app`, cài bởi `BookingRepository$Locked`), `BookingOutbox` (cổng ở `app`) và `OutboxBookingOutbox` (cài đặt ở `messaging`, lớp duy nhất chạm `OutboxWriter`), `SagaRunner` (chỗ duy nhất gọi `Saga.step`), `ReplyHandler.toInput` (Task 4, 7), `BookingMessages`, `BookingIntegrationTest`, `PeerSimulator`, `RequestLimits`, cấu hình `booking.*`, mã lỗi `INVALID_BOOKING_REQUEST`, `IDEMPOTENCY_KEY_REUSED`, `BOOKING_NOT_FOUND`, `BOOKING_NOT_CANCELLABLE`, tên mô tả pact ở bảng Task 7a và 7b. Kiểm bằng `grep -o | wc -l` lúc viết (số lần xuất hiện trong file này): `LockedBooking` 27, `BookingOutbox` 20 (trong đó `OutboxBookingOutbox` 7), `SagaRunner` 8, `ReplyHandler` 8, `ReplyService` 4, `DeadlineService` 5, `BookingService` 4, `BookingRepository` 10, `BookingMessages` 4, `RequestLimits` 4, `PeerSimulator` 3, `SagaTimeouts` 4, `DeadlineRule` 4. Mỗi tên xuất hiện ở nơi định nghĩa và ít nhất một nơi dùng; không có hai tên cho cùng một thứ (đã rà bằng mắt, không bằng công cụ).

### Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010)

1. Mọi mã Java của booking, mọi đoạn Java và SQL trong file này ngoài hai thứ đã chạy trong bản sao tạm (mẫu Pact ở spike A, schema V1 ở trên): **plan**, chưa biên dịch trong cây làm việc. Không có "measured" nào về hành vi của booking.
2. Message Pact trên Linux CI và bước `git status -- pacts` ở đó; hai consumer cùng một provider `booking` trong một `@PactFolder`; răng của bản provider dùng handler thật (spike A chỉ thấy răng ở bản dựng tay).
3. Spike B dùng `KafkaMessageListenerContainer` thuần, một broker, ba lần; chưa đo qua autoconfig Boot, khi broker khởi động lại, hay khi nhiều consumer cùng group đang rebalance. Task 4 có test Boot thật cho "topic đến muộn".
4. Gateway chuyển tiếp header `Authorization` xuống `booking` như xuống seat-inventory (inferred từ các script cũ PASS); route `/api/bookings/**` chưa chạy.
5. Bộ nhớ của booking (inferred 75 đến 80 phần trăm, chưa đo); tổng stack lõi sau booking (ADR 0008: khoảng 2,8 GB, inferred).
6. Hình dạng snapshot dùng cho chọn ghế ở Task 9 đọc từ `SeatSnapshot.java` (`A`, `H`, `S`), chưa chạy; số ghế AVAILABLE hiện có trên stack: Task 0 đo.
7. Thời lượng task (30 đến 45 phút) là ước tính, chưa đo; Task 7 đã tách thành 7a và 7b, nhưng 7a (hai module cũ, hai provider, CI) vẫn có thể sát 45 phút.
8. Hàng đợi: `RefundFailed` gửi lại tức thì (E6) làm cạn trần trong vài giây: ghi nhận, không sửa; throughput của job hạn và relay của booking không đo.
9. Đường đọc của `admin` chỉ có unit test (realm không có user admin); contactEmail thiếu (E11) chỉ có unit test.
10. Không chạy `mvn` toàn reactor trong lần viết kế hoạch này; số mốc 293 test là của ADR 0009, Task 0 đo lại.
11. Không có giới hạn kích thước thân request ở booking (ADR 0008 không đòi; Task 5 chỉ giới hạn từng trường). Một thân JSON rất lớn được Spring đọc hết trước khi từ chối: ghi vào ADR 0010, chưa đo.
12. Mã trạng thái gateway trả khi upstream từ chối kết nối (Task 8, `BookingRouteSecurityTest`) chưa đo; test chỉ khẳng định "không phải 401/403".

### Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối)

Không đổi bảng saga hay thiết kế mục 5 đến 9. Phần bổ sung và lệch nhỏ đều nằm trong sổ E1 đến E21: đường dẫn `/api/bookings` (E1), ba topic booking phải khai báo (E2), trả lời cho booking không tồn tại (E3), cột `trace_id` (E4), nghĩa của `attempts` và các mép của trần (E5 đến E7), mức log (E8), quy tắc đầu vào và hash (E9, E10, E11), bảo mật và mã hủy (E12, E13), cô lập dòng lỗi của job (E14), một listener hai topic (E15), cổng Compose và gateway (E16), kết quả của spike B (không dùng `missing-topics-fatal` hay `service_healthy`, khác với danh sách phương án ở mục 6 chỉ ở chỗ chọn "không cần gì thêm"), và việc dùng message Pact thật (mục 7 để mở khả năng JSON thô).
