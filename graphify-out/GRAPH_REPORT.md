# Graph Report - TicketPool  (2026-12-31)

## Corpus Check
- 564 files · ~459,973 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 19 file(s) not represented in the graph (top: (none) 13, .xml 4, .example 1)

## Summary
- 6004 nodes · 18033 edges · 267 communities (213 shown, 54 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 3119 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `328b2c06`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- EventDetailPage.realtime.test.tsx
- environment
- SeatChange
- management
- spring
- spring
- types.ts
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- FactConsumerKafkaTest
- File structure
- WireEdgeTest
- useSessionGuard
- BookingPage.test.tsx
- compilerOptions
- DeadlineServiceTest
- org.springframework.boot.test.system.CapturedOutput
- compilerOptions
- File structure
- org.junit.jupiter.api.AfterEach
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- .aBookingGoesThroughEveryPathAndTheAddressStaysOut
- spring
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- Saga.java
- BookingRepository
- verify-phase1.sh
- tsconfig.json
- DeliveryPolicyTest.java
- reset-catalog.md
- dev.ticketpool:event-catalog
- dev.ticketpool:gateway
- dev.ticketpool:ticketpool-parent
- File structure
- .openEvent
- realtime
- PrivacyTest.java
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- RealtimeStreamingTest.java
- seatStream.test.ts
- verify-phase4a.sh
- Booking
- TicketApiTest
- properties
- demo-inventory.sh
- StreamHubTest
- usePolling.ts
- SagaTableTest
- .snapshot
- package.json
- verify-phase5a.sh
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- verify-phase5b.sh
- verify-phase3.sh
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- sse-connections.mjs
- createIdempotencyStore
- Task 4
- File structure
- SagaRunnerLoggingTest
- Giai đoạn 3: seat-inventory
- FactMapperTest
- notification/config/MessagingWiring.java
- properties
- SeatCommandKafkaTest
- RealtimeStreamingTest
- ProblemAdviceLoggingTest
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- MessagingConfiguration
- FactConsumer
- au.com.dius.pact.provider.MessageAndMetadata
- EventService
- autowired
- Giai đoạn 4b-2 – booking service Implementation Plan
- inventory
- .create
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- .require
- org.apache.kafka.clients.consumer.ConsumerRecord
- duration
- payment/src/main/resources/application.yaml
- org.apache.kafka.clients.consumer.ConsumerRecord
- consumer
- kafka
- BookingOutboxTest
- spring
- steps
- autowired
- Task 11
- InventoryException
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- Subscription
- ReplyKafkaTest
- dev.ticketpool.messaging.Envelope
- StreamIT
- SmtpMailSender.java
- Event
- dev.ticketpool.messaging.EnvelopeCodec
- BookingPanel.test.tsx
- .run
- MessagingConfiguration
- ADR 0010 – Phase 4b-2 deviations and measured results
- ReplyHandlerTest
- PaymentCommandHandlerTest
- PaymentCommandKafkaTest
- realtime.spec.ts
- .await
- spring
- org.slf4j.Logger
- booking/text.ts
- JwtRoleWiringTest
- booking/ArchitectureTest.java
- .body
- booking
- test-verify-phase5b-stub.sh
- org.testcontainers.postgresql.PostgreSQLContainer
- SeatCommandHandlerTest
- org.springframework.security.oauth2.jwt.Jwt
- properties
- HoldConcurrencyTest
- org.springframework.context.annotation.Configuration
- management
- booking/src/main/resources/application.yaml
- dev.ticketpool.messaging.OutboxWriter
- consumer
- TestInfra
- kafka
- spring
- jwt
- deadline
- org.springframework.web.bind.annotation.GetMapping
- org.springframework.boot.autoconfigure.SpringBootApplication
- BookingRestTest
- org.springframework.http.ProblemDetail
- .read
- README.md
- DeliveryServiceTest
- uuid
- NotificationRepository.java
- useSeatMap.ts
- org.junit.jupiter.api.Test
- Tasks
- Task 9
- Mode
- .firstDelivery
- org.junit.jupiter.params.ParameterizedTest
- PaymentService.java
- InputLimitsTest
- TicketPool
- .send
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- BookingRepositoryTest
- org.springframework.transaction.support.TransactionTemplate
- .write
- Reason
- notification.yml
- RoutesTest
- SagaInvariantsTest
- .open
- openSeatStream
- EmailAddress
- notification
- Tasks
- realtime
- services
- org.springframework.context.ApplicationContext
- Resource baseline (phase 1)
- PaymentFailure
- ProblemEdgeTest
- PaymentRepository
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- test-verify-phase5b-interrupt.sh
- Tự rà soát
- fake.mjs
- OutboxRelayTest
- org.apache.kafka.clients.admin.NewTopic
- ADR 0007 – Phase 4a deviations and measured results
- .theConsumerBeanFeedsTheHubBeanFromTheRealTopic
- CapacityExceededException
- org.jooq.DSLContext
- BookingIntegrationTest
- SmtpMailSenderTest
- FakeCatalogClient
- StreamAuthTest
- PaymentReplyPactVerificationTest
- EventDetailPage.test.tsx
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- SeatStatus
- Giai đoạn 4b-2: booking service
- ADR 0005: Phase 3 deviations from the plan
- org.springframework.context.annotation.Configuration
- Phase 5b – Notification Service Implementation Plan
- PaymentRepository
- Cấu trúc file
- ADR 0003: Phase 2 deviations from the plan
- Text.java
- StreamClosedLog.java
- BookingOutbox
- RandomGenerator
- AcceptNegotiationTest
- Conventions for every task
- notification/src/main/resources/application.yaml
- BookingViewTest
- CatalogClient
- ShutdownBudgetTest
- scripts
- org.springframework.transaction.PlatformTransactionManager
- Task 6
- ADR 0011 – Phase 4c deviations and measured results
- consumer
- PaymentStatus
- Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE
- java.time.InstantSource
- EmailAddressTest.java
- spring
- RestCatalogClient.java
- BookingEventsKafkaTest
- SagaInput
- delivery
- management
- mail
- datasource
- dev.ticketpool.realtime.app.StreamHub
- PaymentCompleterTest
- jwt
- ReplyPublisherTest
- Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27)
- Deviations from ADR 0012 and the spec
- Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)
- TicketNotFoundException
- Tự rà soát (viết cuối, 2026-12-27 00:27 giờ máy dev; đã sửa theo lượt phản biện của advisor lúc 00:23)
- EventNotProcessedException
- BookingEventsPactVerificationTest
- SecurityTest
- au.com.dius.pact.provider.MessageAndMetadata
- HoldStatus
- InvalidEventIdException
- UnusableTokenException
- HoldAlreadyConfirmedException
- RealmRoleConverterTest
- HoldNotFoundException
- Tokens

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `FactConsumerKafkaTest` - 54 edges
4. `WireEdgeTest` - 45 edges
5. `BookingRepositoryTest` - 41 edges
6. `DeadlineServiceTest` - 40 edges
7. `usePolling()` - 40 edges
8. `useSessionGuard()` - 40 edges
9. `vitest` - 40 edges
10. `ReplyHandlerTest` - 39 edges

## Surprising Connections (you probably didn't know these)
- `Số đo (measured)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `8. Đưa phần dùng chung lên libs/messaging (4b-1)` --references--> `MessagingConfiguration`  [INFERRED]
  docs/adr/0008-phase4b-payment-and-booking-design.md → libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java
- `V3: no outbox, no relay, no dead-letter topic (Task 4)` --references--> `MessagingConfiguration`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java

## Import Cycles
- None detected.

## Communities (267 total, 54 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.14
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.16
Nodes (15): condition, depends_on, booking, event-catalog, kafka, postgres, condition, depends_on (+7 more)

### Community 3 - "EventDetailPage.realtime.test.tsx"
Cohesion: 0.07
Nodes (40): Final gate (measured, 2026-12-27), elapse(), event, flush(), json(), layout, removeUser, renderLive() (+32 more)

### Community 4 - "environment"
Cohesion: 0.11
Nodes (19): KAFKA_ADVERTISED_LISTENERS, KAFKA_AUTO_CREATE_TOPICS_ENABLE, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS (+11 more)

### Community 5 - "SeatChange"
Cohesion: 0.10
Nodes (16): Decisions where the plan is silent, and deviations, Not verified in Task 2, Red run (measured), Task 2, SeatChange, CloseReason, CLIENT, ERROR (+8 more)

### Community 6 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 7 - "spring"
Cohesion: 0.07
Nodes (28): name, password, url, username, health, web, include, probes (+20 more)

### Community 8 - "spring"
Cohesion: 0.08
Nodes (25): name, gateway, health, web, include, server, probes, issuer-uri (+17 more)

### Community 9 - "types.ts"
Cohesion: 0.07
Nodes (29): createBookingApi(), bookingUrl(), api(), ApiError, apiGet(), ApiProblem, apiRequest(), RequestOptions (+21 more)

### Community 10 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 11 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 12 - "steps"
Cohesion: 0.08
Nodes (23): defaults, runs-on, steps, run, jobs, build, name, on (+15 more)

### Community 13 - "TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)"
Cohesion: 0.09
Nodes (22): 10. Ngân sách tài nguyên (máy 16 GB, ước lượng chưa đo), 11. Cấu trúc repo (monorepo), 12. Thứ tự triển khai, 13. Câu hỏi còn mở, 1. Mục tiêu và phạm vi, 2. Quyết định công nghệ, 3. Kiến trúc, 4.1 Trạng thái ghế (+14 more)

### Community 14 - "FactConsumerKafkaTest"
Cohesion: 0.24
Nodes (4): J3: wire text in log lines goes through `LogText.oneLine` (B-F2), Teeth (measured; the mutated file was restored each time and `git diff -- <file>` was empty afterwards, bytes 0), SimpleMeterRegistry, FactConsumerKafkaTest

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "WireEdgeTest"
Cohesion: 0.22
Nodes (5): Phát hiện, việc đã làm, việc còn mở, Not verified, Not verified, WireEdgeTest, Reply

### Community 17 - "useSessionGuard"
Cohesion: 0.05
Nodes (75): Bàn giao từ Task 4 (trạng thái), Chưa kiểm (Task 4), Chưa kiểm (Task 5), Decisions, Lệch so với kế hoạch (bảng tổng hợp; chi tiết ở mục từng Task), Lệch so với kế hoạch (Task 2), Lệch so với kế hoạch (Task 4), Task 4 – Logic luồng đặt chỗ: presenter, kho khóa idempotency, đếm ngược, hook polling (2026-12-27, nhánh feat/phase4c-ui) (+67 more)

### Community 18 - "BookingPage.test.tsx"
Cohesion: 0.03
Nodes (62): Task 13: "Xem vé" on the booking page, bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, CreateBookingBody (+54 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "DeadlineServiceTest"
Cohesion: 0.07
Nodes (19): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+11 more)

### Community 21 - "org.springframework.boot.test.system.CapturedOutput"
Cohesion: 0.18
Nodes (3): RawHttp, Reply, TicketWireTest

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "booking/config/SecurityConfig.java"
Cohesion: 0.16
Nodes (5): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - ".aBookingGoesThroughEveryPathAndTheAddressStaysOut"
Cohesion: 0.16
Nodes (7): Task 7: SMTP sender, NotificationProperties, Delivery, Mail, MailSenderConfig, NotificationPropertiesTest, PrivacyTest

### Community 28 - "spring"
Cohesion: 0.05
Nodes (41): name, enable-auto-commit, properties, health, web, include, enabled, filter (+33 more)

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 32 - "Saga.java"
Cohesion: 0.07
Nodes (13): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+5 more)

### Community 33 - "BookingRepository"
Cohesion: 0.11
Nodes (14): Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), Deadline, BookingRepository (+6 more)

### Community 36 - "DeliveryPolicyTest.java"
Cohesion: 0.15
Nodes (16): Task 2: pure domain, DeliveryPolicy, Attempt, ClaimDecision, GiveUp, ResultDecision, RetryAfter, Sent (+8 more)

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.10
Nodes (11): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Red and green (measured), Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, ConfirmSweeperRaceTest, HoldServiceTest, InventoryIntegrationTest (+3 more)

### Community 43 - "realtime"
Cohesion: 0.11
Nodes (24): build, mem_limit, ports, profiles, restart, context, dockerfile, build (+16 more)

### Community 44 - "PrivacyTest.java"
Cohesion: 0.05
Nodes (4): LenientTextDeserializer, DeliverySchedulerTest, RejectedHeaderTest, TestProperties

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.33
Nodes (6): dev.ticketpool:booking, dev.ticketpool:messaging, dev.ticketpool:notification, dev.ticketpool:payment, dev.ticketpool:realtime, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.17
Nodes (25): environment, BOOKING_URI, CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI (+17 more)

### Community 47 - "environment"
Cohesion: 0.12
Nodes (17): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+9 more)

### Community 48 - "gateway"
Cohesion: 0.15
Nodes (13): keycloak, notification, realtime, seat-inventory, depends_on, mem_limit, ports, profiles (+5 more)

### Community 49 - "postgres"
Cohesion: 0.25
Nodes (8): POSTGRES_PASSWORD, environment, image, mem_limit, ports, profiles, volumes, postgres

### Community 50 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 51 - "healthcheck"
Cohesion: 0.42
Nodes (10): interval, retries, start_period, test, timeout, healthcheck, healthcheck, healthcheck (+2 more)

### Community 53 - "seatStream.test.ts"
Cohesion: 0.08
Nodes (23): ADR-0010, GOLDEN_PATH, goldenFrames, goldenText, REASONS, ResyncReason, resyncReason(), SeatStreamOptions (+15 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.12
Nodes (29): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27) (+21 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "StreamHubTest"
Cohesion: 0.16
Nodes (7): Design as built, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; runs with `-Dtest=... -Dsurefire.failIfNoSpecifiedTests=false`; the stress rows are the final test, the others of the final unit tests), StreamClosed, Seats, StreamHub, StreamLimits, StreamHubTest

### Community 60 - "usePolling.ts"
Cohesion: 0.40
Nodes (5): Polled, PollingOptions, PollInterval, PollState, Stored

### Community 61 - "SagaTableTest"
Cohesion: 0.12
Nodes (9): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), Vòng đời của một booking, SagaTableTest, Exp, Pair (+1 more)

### Community 62 - ".snapshot"
Cohesion: 0.43
Nodes (4): SeatSnapshot, Row, Section, SeatSnapshotServiceTest

### Community 63 - "package.json"
Cohesion: 0.06
Nodes (45): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Self-review, jsdom, oxlint, @pact-foundation/pact (+37 more)

### Community 64 - "verify-phase5a.sh"
Cohesion: 0.12
Nodes (40): abandon_booking(), alice_ready(), alive_pids(), auth(), call(), cap_lines(), cap_statuses(), cap_streams_gone() (+32 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 67 - "verify-phase5b.sh"
Cohesion: 0.12
Nodes (43): answers(), book(), booking_ended(), box_env(), call(), cleanup(), code_of(), collect_logs() (+35 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.11
Nodes (12): Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), Caller, CreateBooking, RequestHash (+4 more)

### Community 70 - "sse-connections.mjs"
Cohesion: 0.12
Nodes (13): agent, bump(), count, [countArg, holdArg, eventArg], gateway, holdSeconds, left, live (+5 more)

### Community 71 - "createIdempotencyStore"
Cohesion: 0.36
Nodes (7): Task 4: Booking flow logic (L), bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint()

### Community 72 - "Task 4"
Cohesion: 0.13
Nodes (17): Design as built, Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Findings that are not fixed (for the controller), J4: a topic that gains partitions closes the streams (B-F3), Not verified in Task 1, Not verified in Task 4, Notes for Task 5 (+9 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "SagaRunnerLoggingTest"
Cohesion: 0.17
Nodes (4): SeatsConfirmFailed, SagaRunnerLoggingTest, LockedBooking, SagaSamples

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.12
Nodes (14): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu, Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào (+6 more)

### Community 76 - "FactMapperTest"
Cohesion: 0.23
Nodes (4): Deviations from the plan, and decisions where it is silent, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`), FactMapper, FactMapperTest

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.22
Nodes (4): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, SeatCommandKafkaTest

### Community 82 - "seat-inventory/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 83 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 84 - "verify-phase4b.sh"
Cohesion: 0.21
Nodes (29): auth(), booking_db(), booking_events(), booking_ready(), booking_runtime(), call(), clip(), create() (+21 more)

### Community 85 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 86 - "MessagingConfiguration"
Cohesion: 0.12
Nodes (7): Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Inbox, OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxRelayLoop

### Community 87 - "FactConsumer"
Cohesion: 0.20
Nodes (3): Sửa sau phản biện 5a (vòng ba), FactConsumer, FactConsumerPartitionCountTest

### Community 89 - "EventService"
Cohesion: 0.12
Nodes (7): Event, EventRepository, EventStatus, DRAFT, PUBLISHED, SectionRepository, VenueRepository

### Community 91 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.12
Nodes (28): Vị trí trong hệ thống, Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Quy ước cho mọi task, Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch), Spike C – sự kiện từ repo và stack, Sự kiện khác (từ đọc code, ngoài spike) (+20 more)

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - ".create"
Cohesion: 0.10
Nodes (10): CreateEventCommand, EventDetail, EventLayout, EventService, EventSummary, PageResult, RowLayout, SectionLayout (+2 more)

### Community 94 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 95 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 96 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 97 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.29
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 98 - ".require"
Cohesion: 0.09
Nodes (5): Open questions of the plan, resolved by tests, Golden, SseClient, Frame, StreamEndpointTest

### Community 100 - "duration"
Cohesion: 0.06
Nodes (3): NotReadyException, RealtimeMessages, FactJson

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "org.apache.kafka.clients.consumer.ConsumerRecord"
Cohesion: 0.15
Nodes (3): Not verified in Task 5, DegradingDeadLetterRecoverer, Degraded

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.21
Nodes (10): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), LockedBooking, BookingMessages, BookingRef, ChargePayment, ConfirmSeats, HoldSeats, RefundPayment (+2 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 108 - "autowired"
Cohesion: 0.09
Nodes (5): PactVerificationTest, AcceptAnyToken, NotificationIntegrationTest, CompleterSchedulerTest, PaymentIntegrationTest

### Community 109 - "Task 11"
Cohesion: 0.33
Nodes (6): Deviations from the plan and the brief, and decisions where they were silent, Not verified in Task 11, Task 11, Teeth (measured; the script was `git add`ed first, each mutation is one exact-string edit, the file was restored with `git checkout --`, and `git diff --quiet` plus `git diff --stat` were empty after every restore; after every run the Windows process list held 0 curl processes; every mutated run exited 1 with the FAIL line as its last line. m11 and m12 ran on the booking-less copy of the script, a scratch file outside the repo, because the booking budget was spent), The other scripts after phase 5a changed the gateway (measured), Two clean runs back to back (measured)

### Community 110 - "InventoryException"
Cohesion: 0.11
Nodes (7): EventNotOpenException, HoldExpiredException, HoldIdReusedException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException, SeatNotFoundException

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.21
Nodes (11): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured) (+3 more)

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.08
Nodes (24): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate (+16 more)

### Community 114 - "Subscription"
Cohesion: 0.10
Nodes (11): Deviations from the plan, and decisions where it is silent, Not verified in Task 3, Red run (measured), Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), Task 3, StreamEvent, Resync, Subscription (+3 more)

### Community 115 - "ReplyKafkaTest"
Cohesion: 0.22
Nodes (7): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), FailureReply, BookingKafkaTest, ReplyKafkaTest

### Community 116 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.12
Nodes (7): ReplyHandler, ReplyListener, PaymentCommandListener, SeatCommandHandler, SeatCommandListener, SeatsConfirmedReply, SeatsReleasedReply

### Community 117 - "StreamIT"
Cohesion: 0.11
Nodes (13): Counts and logs (measured), J1: only GET opens a stream (B-F4), J2: a client that stops reading loses its thread and connection within 10 s (B-F5), J5: documentation (B-F6, B-F7, B-F8), J6: gitleaks (B-F1, CI), Live check (the one authorised controller action; measured, one run), Not verified in Fix J, Sửa sau phản biện 5a (Java) (+5 more)

### Community 119 - "Event"
Cohesion: 0.12
Nodes (3): SeatRow, Section, Venue

### Community 120 - "dev.ticketpool.messaging.EnvelopeCodec"
Cohesion: 0.07
Nodes (10): Chạy pact nhiều lần (measured), Số đo (measured), PaymentReplyPactTest, ReplyPacts, SeatInventoryReplyPactTest, BookingEventsPactTest, BookingCommandsPactTest, SeatFactsPactTest (+2 more)

### Community 121 - "BookingPanel.test.tsx"
Cohesion: 0.11
Nodes (22): Task 3: Seat selection (M), BookingPanel(), BookingPanelProps, failed(), Props, renderPanel(), DEFAULT_PAYMENT_TOKEN, PAYMENT_TEST_MODES (+14 more)

### Community 123 - "MessagingConfiguration"
Cohesion: 0.14
Nodes (24): Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), 1. Sub-phase split, 2. Verified facts, 3. Decisions for 5a (full detail in the 5a plan), 4. 5b notification (ADR level), 5. 5c waiting room and rate limit (ADR level), 6. Risks and honest limits (+16 more)

### Community 124 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.08
Nodes (24): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chưa kiểm (Task 9), Chạy lại các script verify trên stack thật (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Helper môi trường (ngoài repo) (+16 more)

### Community 128 - "realtime.spec.ts"
Cohesion: 0.04
Nodes (46): Lệch so với kế hoạch (Task 7), Attempts (measured; one sample per cell; limit 409.6 MiB = 80% of 512 MiB), Decisions where the brief or the plan was silent, and deviations, Deviations from the plan (and why), Findings of the memory gate, Not verified in Task 12, Task 12, The committed configuration, proven (measured) (+38 more)

### Community 129 - ".await"
Cohesion: 0.23
Nodes (4): Task 5: what a start and a restart lose (D18), V2: what a start and a restart lose (D18), result of Task 5, KafkaGroup, StartOffsetTest

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "org.slf4j.Logger"
Cohesion: 0.21
Nodes (6): BookingProperties, BookingService, DeadlineService, ReplyService, SagaRunner, BookingEventListener

### Community 132 - "booking/text.ts"
Cohesion: 0.06
Nodes (50): BookingState, BookingView, BookingStatus(), BookingStatusProps, CancelControl(), CancelControlProps, formatClock(), secondsLeft() (+42 more)

### Community 133 - "JwtRoleWiringTest"
Cohesion: 0.13
Nodes (7): JwtRoleWiringTest, KeycloakLikeTokens, CatalogLayout, Row, Section, JwtRoleWiringTest, KeycloakLikeTokens

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.08
Nodes (7): ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 137 - "test-verify-phase5b-stub.sh"
Cohesion: 0.24
Nodes (31): bad(), case_clean(), case_dotenv(), case_held(), case_hup(), case_interrupted_restore(), case_killalways(), case_killstop() (+23 more)

### Community 138 - "org.testcontainers.postgresql.PostgreSQLContainer"
Cohesion: 0.15
Nodes (7): TestcontainersConfig, TestcontainersConfig, AnyBearerIsAJwt, TestcontainersConfig, TestcontainersConfig, SmallSendBuffer, TestcontainersConfig

### Community 140 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.23
Nodes (3): BookingController, BookingView, CreateBookingRequest

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 142 - "HoldConcurrencyTest"
Cohesion: 0.27
Nodes (3): HoldConcurrencyTest, Attempt, MessagingSchemaDriftTest

### Community 143 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.19
Nodes (7): DeadlineScheduler, DeliveryService, DeliveryScheduler, PaymentCompleter, PaymentReplyPublisher, CompleterScheduler, SweeperScheduler

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "dev.ticketpool.messaging.OutboxWriter"
Cohesion: 0.13
Nodes (7): OutboxBookingOutbox, OutboxPaymentReplyPublisher, SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "TestInfra"
Cohesion: 0.13
Nodes (3): KafkaOutboxPublisher, KafkaOutboxPublisherTest, TestInfra

### Community 149 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 150 - "spring"
Cohesion: 0.50
Nodes (4): password, url, username, datasource

### Community 151 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 152 - "deadline"
Cohesion: 0.40
Nodes (5): deadline, batch, enabled, interval, retry-delay

### Community 153 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.11
Nodes (4): TicketService, TicketController, TicketView, InventoryController

### Community 154 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.17
Nodes (6): EventCatalogApplication, GatewayApplication, NotificationApplication, PaymentApplication, RealtimeApplication, SeatInventoryApplication

### Community 155 - "BookingRestTest"
Cohesion: 0.13
Nodes (7): Errata 4b-2, Chưa kiểm (Task 5), Lệch so với kế hoạch (Task 1), AccessTest, BookingRestTest, CancelTest, Start

### Community 156 - "org.springframework.http.ProblemDetail"
Cohesion: 0.09
Nodes (7): ProblemAdvice, InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice, ProblemAdvice, ProblemAdvice

### Community 157 - ".read"
Cohesion: 0.16
Nodes (5): Task 2 – Khung libs/messaging, đóng gói, envelope, Envelope, EnvelopeCodecTest, Money, Sample

### Community 158 - "README.md"
Cohesion: 0.14
Nodes (7): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định, Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 5b, Kiến trúc TicketPool theo từng giai đoạn

### Community 161 - "NotificationRepository.java"
Cohesion: 0.12
Nodes (5): Claimed, NotificationRepository, DueNotification, OwnedTicket, NotificationRepositoryTest

### Community 162 - "useSeatMap.ts"
Cohesion: 0.05
Nodes (79): Task 9: UI seat status and polling, ADR 0013 – Phase 5a deviations and measured results, Behaviour as built, Consequences and what was not verified, Counts (measured), Deviations from the brief and decisions where it was silent, Deviations from the plan, Deviations from the plan, and decisions where it is silent (+71 more)

### Community 163 - "org.junit.jupiter.api.Test"
Cohesion: 0.08
Nodes (10): Task 1: Khung module booking và đóng gói cho CI (M, PR A), SecurityTest, EventApiTest, EventServiceTest, IntegrationTest, JwtRoleWiringTest, FakeKeycloak, QueryCountTest (+2 more)

### Community 164 - "Tasks"
Cohesion: 0.14
Nodes (12): Task 0, Task 10: message pact booking -> notification, Task 11: gateway route, Task 12: Compose, the first start and mailpit, Task 13: "Xem vé" on the booking page, Task 14: scripts/verify-phase5b.sh on the real stack, Task 15: documents and the final gate, Task 1: module skeleton (+4 more)

### Community 165 - "Task 9"
Cohesion: 0.33
Nodes (6): Byte-for-byte regeneration (measured), Counts (measured), Existing provider verifications do not see the new pact (measured), Finding: the existing comment on topics is wrong in this tree (measured), Not verified in Task 9, Task 9

### Community 166 - "Mode"
Cohesion: 0.18
Nodes (7): FakeSmtpServer, Mode, ACCEPT, DATA_UNCONFIRMED, QUIT_SILENT, REJECT_RECIPIENT, SILENT

### Community 168 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.19
Nodes (5): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), BookingPropertiesTest, Props, ReplyMappingTest, FailureType

### Community 169 - "PaymentService.java"
Cohesion: 0.12
Nodes (6): Bounded, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 170 - "InputLimitsTest"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 171 - "TicketPool"
Cohesion: 0.15
Nodes (13): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Realtime seat map (phase 5a), Run it (+5 more)

### Community 172 - ".send"
Cohesion: 0.27
Nodes (3): RawHttp, Reply, WireEdgeTest

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "BookingRepositoryTest"
Cohesion: 0.12
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Seed, BookingRepositoryTest

### Community 175 - "org.springframework.transaction.support.TransactionTemplate"
Cohesion: 0.18
Nodes (4): ExpirySweeper, HoldService, OpenSaleService, SeatSnapshotService

### Community 176 - ".write"
Cohesion: 0.13
Nodes (4): Task 5b – DLT de bản ghi lớn và traceId, EnvelopeCodec, OutboxWriter, OutboxWriterTest

### Community 177 - "Reason"
Cohesion: 0.06
Nodes (18): BookingException, InvalidRequest, InvalidToken, KeyReused, NotCancellable, NotFound, Reason, BODY_NOT_OBJECT (+10 more)

### Community 178 - "notification.yml"
Cohesion: 0.05
Nodes (41): runs-on, steps, jobs, build, name, on, pull_request, push (+33 more)

### Community 179 - "RoutesTest"
Cohesion: 0.11
Nodes (17): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Lệch so với kế hoạch (Task 8), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`) (+9 more)

### Community 180 - "SagaInvariantsTest"
Cohesion: 0.20
Nodes (4): Lỗ hổng của chính test này, đo trước khi sửa (measured), HoldSeats, SagaInvariantsTest, Step

### Community 181 - ".open"
Cohesion: 0.24
Nodes (3): OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 182 - "openSeatStream"
Cohesion: 0.19
Nodes (17): Deviations from the plan, and decisions where it is silent, Handoff to Task 8 (requirements the hook must meet; nothing here is built yet), Not verified in Task 7, Red run (measured), Requirements carried from Tasks 5 and 6, and where they are enforced, Task 7, Teeth (measured; the new files were `git add`ed first, because `git diff` of an untracked file is always empty; after every mutation the file was written back from the text read before and `git diff --stat` on it was empty), Phía web (+9 more)

### Community 183 - "EmailAddress"
Cohesion: 0.08
Nodes (19): 1. Khách thấy gì, 2. Trạng thái của một thư, 3. Luồng: từ bản ghi Kafka tới thư, 4. Vì sao làm vậy, 5. Địa chỉ nằm ở đâu và khi nào mất, 6. Chứng cứ, 7. Giới hạn trung thực, 8. Bản đồ từ câu hỏi tới file (+11 more)

### Community 184 - "notification"
Cohesion: 0.33
Nodes (6): mem_limit, ports, profiles, restart, stop_grace_period, notification

### Community 185 - "Tasks"
Cohesion: 0.13
Nodes (15): Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards), Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M), Task 1: Module skeleton (M), Task 2: Fact mapping and SSE frames (M), Task 3: Subscription and StreamHub (M) (+7 more)

### Community 186 - "realtime"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, realtime

### Community 188 - "services"
Cohesion: 0.10
Nodes (19): mem_limit, ports, profiles, image, mem_limit, ports, profiles, user (+11 more)

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.20
Nodes (10): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), notification (phase 5b), payment (phase 4b-1), realtime and gateway under 1000 streams (phase 5a), Resource baseline (phase 1) (+2 more)

### Community 191 - "PaymentFailure"
Cohesion: 0.10
Nodes (12): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+4 more)

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 195 - "test-verify-phase5b-interrupt.sh"
Cohesion: 0.70
Nodes (4): bad(), box_env(), box_state(), test-verify-phase5b-interrupt.sh script

### Community 196 - "Tự rà soát"
Cohesion: 0.20
Nodes (9): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Giai đoạn 4b-1 – payment service Implementation Plan, Tự rà soát (+1 more)

### Community 197 - "fake.mjs"
Cohesion: 0.29
Nodes (12): Review round 1 (edge), curl(), docker(), finish(), note(), read(), resolved, sleep() (+4 more)

### Community 198 - "OutboxRelayTest"
Cohesion: 0.33
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 199 - "org.apache.kafka.clients.admin.NewTopic"
Cohesion: 0.16
Nodes (4): Add partitions to booking.events, BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 200 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.22
Nodes (7): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Sau review đối kháng (2026-12-21), Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 8 – Compose, chạy thật, đo bộ nhớ, SeatKey

### Community 203 - "org.jooq.DSLContext"
Cohesion: 0.10
Nodes (3): HoldRepository, SeatRepository, SeatRow

### Community 204 - "BookingIntegrationTest"
Cohesion: 0.08
Nodes (21): Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Cổng (measured), Cổng web (measured), e2e và số đo trên trình duyệt, Java (services/booking), Lệch so với kế hoạch (Task 6), Lệch so với yêu cầu của người điều phối và kế hoạch (+13 more)

### Community 205 - "SmtpMailSenderTest"
Cohesion: 0.09
Nodes (14): MailSender, FailMode, ALWAYS, EVERY_NTH, NONE, SendResult, Delivered, Refused (+6 more)

### Community 206 - "FakeCatalogClient"
Cohesion: 0.25
Nodes (4): Task 7: web layer, security, ArchUnit, Teeth evidence, FakeCatalogConfig, FakeCatalogClient

### Community 207 - "StreamAuthTest"
Cohesion: 0.10
Nodes (14): Behaviour as built, Deviations from the plan, and decisions where it is silent, Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures), Red runs (measured), Task 5, Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`), Phía server, StreamClosedLogTest (+6 more)

### Community 209 - "EventDetailPage.test.tsx"
Cohesion: 0.08
Nodes (36): oidc-client-ts, react, react-dom, react-router, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1 (+28 more)

### Community 210 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+7 more)

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 212 - "Giai đoạn 4b-2: booking service"
Cohesion: 0.22
Nodes (9): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md), Giai đoạn 4b-2: booking service, Giới hạn đã biết, Hạn và `attention`, Khởi động và bộ nhớ, Một booking đi qua hệ thống, Vì sao chỉ có một đường ghi outbox (+1 more)

### Community 213 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+4 more)

### Community 214 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.20
Nodes (5): MessagingWiring, SecurityConfig, ShutdownBudget, MessagingWiring, MessagingWiring

### Community 215 - "Phase 5b – Notification Service Implementation Plan"
Cohesion: 0.33
Nodes (5): Decisions the implementer needs, Deviations found while planning, File structure, Phase 5b – Notification Service Implementation Plan, Spec sentences served

### Community 216 - "PaymentRepository"
Cohesion: 0.22
Nodes (9): ChargeRequest, Payment, PaymentOutcome, Failed, Pending, Refunded, Succeeded, PaymentService (+1 more)

### Community 217 - "Cấu trúc file"
Cohesion: 0.22
Nodes (9): Cấu trúc file, Task 0: Chuẩn bị và ADR 0009, Task 2: Khung module payment, Task 3: Miền thanh toán: quyết định, repository, service, Task 4: Nửa trả lời của messaging và PaymentCompleter, Task 5: Nửa nhận lệnh: handler, listener, test Kafka thật, Task 6: Đóng gói: Dockerfile, compose, workflow, Task 7: verify-phase4b1.sh và đo bộ nhớ (+1 more)

### Community 218 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 221 - "BookingOutbox"
Cohesion: 0.29
Nodes (7): Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Số đo (measured), Task 7b – Message Pact: seat-inventory và payment đọc lệnh của booking (2026-12-27), Test đỏ trước (measured), BookingOutbox

### Community 223 - "AcceptNegotiationTest"
Cohesion: 0.24
Nodes (7): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Đối chiếu Errata E1 đến E21 với mã (đọc mã chỉ-đọc, cộng đọc lại), AcceptNegotiationTest

### Community 224 - "Conventions for every task"
Cohesion: 0.12
Nodes (16): Conventions for every task, Task 0: ADR 0014 skeleton and baseline, Task 10: Message pact booking to notification, Task 12: Compose, the first start and mailpit, Task 14: scripts/verify-phase5b.sh, Task 15: Documents and the final gate, Task 16: Review gates before the merge, Task 1: Module skeleton (+8 more)

### Community 225 - "notification/src/main/resources/application.yaml"
Cohesion: 0.22
Nodes (8): org.apache.coyote.http11.Http11Processor, org.eclipse.angus.mail, org.jooq, logging, level, notification, server, port

### Community 226 - "BookingViewTest"
Cohesion: 0.16
Nodes (12): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm và ghi chú cho task sau (Task 1), Kết luận phase 4c (2026-12-27), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured) (+4 more)

### Community 227 - "CatalogClient"
Cohesion: 0.21
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 229 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 230 - "org.springframework.transaction.PlatformTransactionManager"
Cohesion: 0.13
Nodes (4): MalformedMessageException, BookingEventHandler, PaymentCommandHandler, MessagingSchemaDriftTest

### Community 231 - "Task 6"
Cohesion: 0.21
Nodes (8): Controller action: build and recreate (measured), Live check through the gateway (measured, one run; event id masked), Not verified in Task 6, Red run (measured), Task 5 concerns, as seen through the gateway, Task 6, Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards), RealtimeRouteSecurityTest

### Community 232 - "ADR 0011 – Phase 4c deviations and measured results"
Cohesion: 0.04
Nodes (55): ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (sau phản biện), Chưa kiểm (Task 2), Chưa kiểm (Task 3), Chưa kiểm (Task 7) (+47 more)

### Community 233 - "consumer"
Cohesion: 0.17
Nodes (12): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, bootstrap-servers, consumer, listener (+4 more)

### Community 234 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 236 - "Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE"
Cohesion: 0.29
Nodes (7): Bản đồ tới code, Chứng cứ, Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE, Giới hạn trung thực, Hợp đồng của luồng, Luồng: mở luồng, snapshot, delta, Vị trí trong hệ thống

### Community 239 - "spring"
Cohesion: 0.17
Nodes (12): name, enabled, filter, timeout-per-shutdown-phase, enabled, formcontent, multipart, spring (+4 more)

### Community 241 - "BookingEventsKafkaTest"
Cohesion: 0.22
Nodes (4): Task 4: consumer of booking.events, BookingEventHandlerTest, BookingEventsKafkaTest, EventJson

### Community 242 - "SagaInput"
Cohesion: 0.08
Nodes (36): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1) (+28 more)

### Community 243 - "delivery"
Cohesion: 0.40
Nodes (5): backoff, enabled, interval, lease, delivery

### Community 244 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 245 - "mail"
Cohesion: 0.22
Nodes (9): connect-timeout, fail-every-nth, fail-mode, from, read-timeout, smtp-host, smtp-port, write-timeout (+1 more)

### Community 246 - "datasource"
Cohesion: 0.29
Nodes (7): logServerErrorDetail, hikari, password, url, username, data-source-properties, datasource

### Community 247 - "dev.ticketpool.realtime.app.StreamHub"
Cohesion: 0.12
Nodes (3): RealtimeProperties, StreamConfig, StreamShutdown

### Community 249 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 251 - "Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27)"
Cohesion: 0.33
Nodes (6): Chưa kiểm (Task 7a), Chạy pact nhiều lần (measured), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27), Test đỏ trước (measured), SeatsHeldReply

### Community 252 - "Deviations from ADR 0012 and the spec"
Cohesion: 0.09
Nodes (21): ADR 0014 – Phase 5b: deviations, measurements, limits, Baseline (Task 0, measured 2026-12-30, branch feat/phase5b-notification at 42ac76d, core profile up), Deviations from ADR 0012 and the spec, Final gate after review round 1, Known limits, Measured numbers, Not verified, Review round 1 (backend) (+13 more)

### Community 253 - "Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)"
Cohesion: 0.29
Nodes (7): Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), REST (from-ADR 0006 mục 5 và ADR 0008 mục 3, 5; đường dẫn theo E1), Saga: đầu vào, trạng thái, bảng mong đợi (from-ADR 0008 mục 5; dạng dữ liệu test là plan), Schema `V1__booking.sql` (plan; từ ADR 0008 mục 5, thêm cột ghi ở E4 và E20), Sổ Errata 4b-2 (chỗ ADR 0008 hở hoặc cần chốt; Task 10 chép vào ADR 0008 và ADR 0010 sau khi đối chiếu với mã)

### Community 255 - "Tự rà soát (viết cuối, 2026-12-27 00:27 giờ máy dev; đã sửa theo lượt phản biện của advisor lúc 00:23)"
Cohesion: 0.33
Nodes (6): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quét chỗ trống, Tự rà soát (viết cuối, 2026-12-27 00:27 giờ máy dev; đã sửa theo lượt phản biện của advisor lúc 00:23)

### Community 260 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 264 - "RealmRoleConverterTest"
Cohesion: 0.39
Nodes (3): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest

## Knowledge Gaps
- **88 isolated node(s):** `NONE`, `ALWAYS`, `EVERY_NTH`, `CHARGED`, `DECLINED` (+83 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1434 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **54 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `useSessionGuard` to `useSeatMap.ts`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `Tasks`, `booking/text.ts`, `ADR 0011 – Phase 4c deviations and measured results`, `types.ts`, `BookingPage.test.tsx`, `openSeatStream`, `MessagingConfiguration`?**
  _High betweenness centrality (0.050) - this node is a cross-community bridge._
- **What connects `NONE`, `ALWAYS`, `EVERY_NTH` to the rest of the system?**
  _88 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `WireEdgeTest` connect `WireEdgeTest` to `BookingRestTest`, `BookingIntegrationTest`, `autowired`, `useSessionGuard`, `Giai đoạn 4b-2: booking service`, `org.junit.jupiter.api.AfterEach`, `Tasks`, `MessagingConfiguration`, `SagaTableTest`, `AcceptNegotiationTest`?**
  _High betweenness centrality (0.020) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `ADR 0011 – Phase 4c deviations and measured results` connect `ADR 0011 – Phase 4c deviations and measured results` to `BookingViewTest`, `BookingIntegrationTest`, `WireEdgeTest`, `useSessionGuard`, `README.md`?**
  _High betweenness centrality (0.020) - this node is a cross-community bridge._
- **Should `EventDetailPage.realtime.test.tsx` be split into smaller, more focused modules?**
  _Cohesion score 0.07337526205450734 - nodes in this community are weakly interconnected._