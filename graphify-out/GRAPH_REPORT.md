# Graph Report - TicketPool  (2026-12-31)

## Corpus Check
- 564 files · ~462,567 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 19 file(s) not represented in the graph (top: (none) 13, .xml 4, .example 1)

## Summary
- 6005 nodes · 18039 edges · 257 communities (208 shown, 49 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 3124 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `7f29b00d`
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
- useBookingFeed.test.tsx
- BookingPage.test.tsx
- compilerOptions
- DeadlineServiceTest
- compilerOptions
- File structure
- org.junit.jupiter.api.AfterEach
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- NotificationProperties
- spring
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- Locked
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
- duration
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
- BookingRepository.java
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
- idempotencyKeys.ts
- org.springframework.transaction.PlatformTransactionManager
- File structure
- SagaRunnerLoggingTest
- Giai đoạn 3: seat-inventory
- FactMapperTest
- SmtpMailSenderTest
- properties
- SeatCommandKafkaTest
- RealtimeStreamingTest
- ProblemAdviceLoggingTest
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- SeatMessages
- Saga.java
- au.com.dius.pact.provider.MessageAndMetadata
- EventService
- autowired
- Giai đoạn 4b-2 – booking service Implementation Plan
- inventory
- EventController.java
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
- ADR 0013 – Phase 5a deviations and measured results
- InventoryException
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- Subscription
- useSessionGuard
- dev.ticketpool.messaging.EnvelopeCodec
- StreamIT
- SmtpMailSender.java
- Event
- dev.ticketpool.messaging.EnvelopeCodec
- BookingPanel.test.tsx
- .run
- MessagingConfiguration
- ADR 0010 – Phase 4b-2 deviations and measured results
- org.junit.jupiter.params.ParameterizedTest
- PaymentCommandHandlerTest
- PaymentCommandKafkaTest
- realtime.spec.ts
- .await
- spring
- org.slf4j.Logger
- booking/text.ts
- seatSelection.ts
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
- org.springframework.http.ProblemDetail
- BookingRestTest
- org.slf4j.Logger
- .read
- README.md
- DeliveryServiceTest
- uuid
- NotificationRepository.java
- useSeatMap.ts
- EventApiTest
- Tasks
- Task 9
- Mode
- .firstDelivery
- .open
- PaymentService.java
- InputLimitsTest
- TicketPool
- .send
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- BookingRepositoryTest
- org.junit.jupiter.api.BeforeEach
- .write
- BookingService.java
- notification.yml
- RoutesTest
- SagaInvariantsTest
- org.junit.jupiter.api.Test
- .outboxRows
- EmailAddress
- notification
- Tasks
- realtime
- .charge
- services
- org.springframework.jdbc.core.simple.JdbcClient
- Resource baseline (phase 1)
- PaymentFailure
- ProblemEdgeTest
- PaymentRepository
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- SeatFactsTest
- Cấu trúc file
- fake.mjs
- OutboxRelayTest
- org.apache.kafka.clients.admin.NewTopic
- HoldRepository
- CapacityExceededException
- ADR 0005: Phase 3 deviations from the plan
- BookingIntegrationTest
- SmtpMailSenderTest
- BookingOutbox
- StreamAuthTest
- PaymentReplyPactVerificationTest
- EventDetailPage.test.tsx
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- SeatStatus
- Giai đoạn 4b-2: booking service
- Task 12
- org.springframework.context.annotation.Configuration
- Phase 5b – Notification Service Implementation Plan
- .refund
- dev.ticketpool.messaging.Envelope
- ADR 0003: Phase 2 deviations from the plan
- JwtRoleWiringTest
- Tokens
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- RandomGenerator
- AcceptNegotiationTest
- Conventions for every task
- notification/src/main/resources/application.yaml
- BookingViewTest
- .of
- PrivacyTest
- scripts
- SmallSendBuffer
- Task 6
- ADR 0011 – Phase 4c deviations and measured results
- consumer
- Giai đoạn 5b: vé qua thư và trên trang đặt chỗ
- spring
- RestCatalogClient.java
- BookingEventsKafkaTest
- Saga.java
- delivery
- management
- mail
- datasource
- dev.ticketpool.realtime.app.StreamLimits
- PaymentCompleterTest
- jwt
- MessagingConfiguration
- RefundFailed
- TicketNotFoundException
- Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27)
- EventNotProcessedException
- BookingEventsPactVerificationTest
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)
- HoldStatus
- org.springframework.http.ResponseEntity
- RealmRoleConverterTest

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
- `V8: an accepted mail was reported as a timeout (found in Task 7)` --references--> `Delivered`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → services/notification/src/main/java/dev/ticketpool/notification/app/SendResult.java
- `Task 13: "Xem vé" on the booking page` --references--> `useSessionGuard()`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → web/src/hooks/useSessionGuard.ts
- `Known limits` --references--> `BookingTopicsConfig`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → services/booking/src/main/java/dev/ticketpool/booking/messaging/BookingTopicsConfig.java
- `6. Chứng cứ` --references--> `BookingEventsPactTest`  [INFERRED]
  docs/architecture/phase-5b-notification.md → services/notification/src/test/java/dev/ticketpool/notification/messaging/BookingEventsPactTest.java
- `7. Giới hạn trung thực` --references--> `BookingTopicsConfig`  [INFERRED]
  docs/architecture/phase-5b-notification.md → services/booking/src/main/java/dev/ticketpool/booking/messaging/BookingTopicsConfig.java

## Import Cycles
- None detected.

## Communities (257 total, 49 thin omitted)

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
Nodes (40): Gates (measured, final tree, 2026-12-28), elapse(), event, flush(), json(), layout, removeUser, renderLive() (+32 more)

### Community 4 - "environment"
Cohesion: 0.11
Nodes (19): KAFKA_ADVERTISED_LISTENERS, KAFKA_AUTO_CREATE_TOPICS_ENABLE, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS (+11 more)

### Community 5 - "SeatChange"
Cohesion: 0.09
Nodes (11): CloseReason, CLIENT, ERROR, OVERFLOW, RESTART, SHUTDOWN, TOKEN_EXPIRED, Ready (+3 more)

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
Cohesion: 0.06
Nodes (40): Lint (oxlint), bookingApi, createBookingApi(), bookingUrl(), api(), apiGet(), apiRequest(), RequestOptions (+32 more)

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
Cohesion: 0.06
Nodes (26): Design as built, Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Findings that are not fixed (for the controller), J3: wire text in log lines goes through `LogText.oneLine` (B-F2), J4: a topic that gains partitions closes the streams (B-F3), Not verified in Task 1, Not verified in Task 4 (+18 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "WireEdgeTest"
Cohesion: 0.24
Nodes (4): Phát hiện, việc đã làm, việc còn mở, Not verified, WireEdgeTest, Reply

### Community 17 - "useBookingFeed.test.tsx"
Cohesion: 0.05
Nodes (45): Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Bàn giao từ Task 4 (trạng thái), Chưa kiểm (Task 4), Chưa kiểm (Task 5), Chưa kiểm (Task 8), Cổng cuối (measured, cây `feat/phase4c-ui`, HEAD `e10318a` cộng các tệp tài liệu chưa commit), Kiểm tra trên trình duyệt thật (measured, không commit), Kiểm tài liệu (measured) (+37 more)

### Community 18 - "BookingPage.test.tsx"
Cohesion: 0.06
Nodes (36): Task 13: "Xem vé" on the booking page, bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, BOOKING_ID (+28 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "DeadlineServiceTest"
Cohesion: 0.05
Nodes (28): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27) (+20 more)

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
Cohesion: 0.17
Nodes (5): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "NotificationProperties"
Cohesion: 0.16
Nodes (7): Review round 2, Task 7: SMTP sender, NotificationProperties, Delivery, Mail, NotificationPropertiesTest, ShutdownBudgetTest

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

### Community 36 - "DeliveryPolicyTest.java"
Cohesion: 0.14
Nodes (17): Task 2: pure domain, DeliveryPolicy, Attempt, ClaimDecision, GiveUp, ResultDecision, RetryAfter, Sent (+9 more)

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.12
Nodes (9): Task 7 – Sweeper và race với confirm, Red and green (measured), Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, ConfirmSweeperRaceTest, HoldServiceTest, InventoryIntegrationTest, SeatFactsPactVerificationTest (+1 more)

### Community 43 - "realtime"
Cohesion: 0.11
Nodes (24): build, mem_limit, ports, profiles, restart, context, dockerfile, build (+16 more)

### Community 44 - "duration"
Cohesion: 0.05
Nodes (6): DeliverySchedulerTest, DeliveryShutdownTest, RejectedHeaderTest, TestProperties, LogText, StreamClosedLog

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
Cohesion: 0.06
Nodes (45): ADR-0010, Deviations from the plan, and decisions where it is silent, Handoff to Task 8 (requirements the hook must meet; nothing here is built yet), Not verified in Task 7, Red run (measured), Requirements carried from Tasks 5 and 6, and where they are enforced, Task 7, Teeth (measured; the new files were `git add`ed first, because `git diff` of an untracked file is always empty; after every mutation the file was written back from the text read before and `git diff --stat` on it was empty) (+37 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.12
Nodes (31): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27) (+23 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "StreamHubTest"
Cohesion: 0.11
Nodes (11): Design as built, Not verified in Task 3, Red run (measured), Task 3, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; runs with `-Dtest=... -Dsurefire.failIfNoSpecifiedTests=false`; the stress rows are the final test, the others of the final unit tests), StreamClosed, Seats, StreamHub (+3 more)

### Community 60 - "BookingRepository.java"
Cohesion: 0.08
Nodes (3): BookingRepository, SeatRepository, SeatRow

### Community 61 - "SagaTableTest"
Cohesion: 0.13
Nodes (8): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), SagaTableTest, Exp, Pair, Row

### Community 62 - ".snapshot"
Cohesion: 0.36
Nodes (4): SeatSnapshot, Row, Section, SeatSnapshotServiceTest

### Community 63 - "package.json"
Cohesion: 0.06
Nodes (41): jsdom, oxlint, @pact-foundation/pact, react-dom, react-router, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event (+33 more)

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
Cohesion: 0.23
Nodes (7): Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 70 - "sse-connections.mjs"
Cohesion: 0.12
Nodes (13): agent, bump(), count, [countArg, holdArg, eventArg], gateway, holdSeconds, left, live (+5 more)

### Community 71 - "idempotencyKeys.ts"
Cohesion: 0.22
Nodes (12): Task 4: Booking flow logic (L), bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint(), Entries (+4 more)

### Community 72 - "org.springframework.transaction.PlatformTransactionManager"
Cohesion: 0.09
Nodes (8): MalformedMessageException, MessagingSchemaDriftTest, MessagingSchemaDriftTest, ExpirySweeper, HoldService, OpenSaleService, SeatEventPublisher, SeatSnapshotService

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "SagaRunnerLoggingTest"
Cohesion: 0.18
Nodes (3): SagaRunnerLoggingTest, LockedBooking, SagaSamples

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.20
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "FactMapperTest"
Cohesion: 0.17
Nodes (9): Decisions where the plan is silent, and deviations, Not verified in Task 2, Red run (measured), Task 2, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`), SeatChange, Ping, FactMapper (+1 more)

### Community 77 - "SmtpMailSenderTest"
Cohesion: 0.33
Nodes (5): Task 9: the address leaves by mail and by nothing else (C6), SendResult, Delivered, Refused, SmtpMailSenderTest

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.20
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

### Community 86 - "SeatMessages"
Cohesion: 0.13
Nodes (14): Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards), Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch), Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Spike C – sự kiện từ repo và stack, Sự kiện khác (từ đọc code, ngoài spike), Verified facts (đọc trước khi làm), Task 9: Message pact seat-inventory to realtime (M), SeatMessages (+6 more)

### Community 87 - "Saga.java"
Cohesion: 0.10
Nodes (15): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+7 more)

### Community 88 - "au.com.dius.pact.provider.MessageAndMetadata"
Cohesion: 0.26
Nodes (3): Task 6: Pact, web consumer and booking provider (M), BookingCommandPactVerificationTest, InventoryReplyPactVerificationTest

### Community 89 - "EventService"
Cohesion: 0.18
Nodes (7): EventService, EventRepository, EventStatus, DRAFT, PUBLISHED, SectionRepository, VenueRepository

### Community 90 - "autowired"
Cohesion: 0.08
Nodes (4): SecurityTest, Tokens, FakeCatalogConfig, FakeCatalogClient

### Community 91 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.10
Nodes (28): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Sau review đối kháng (2026-12-21), Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 8 – Compose, chạy thật, đo bộ nhớ, Vị trí trong hệ thống, Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo) (+20 more)

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "EventController.java"
Cohesion: 0.13
Nodes (6): CreateEventCommand, EventDetail, EventSummary, PageResult, VenueRef, EventController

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
Cohesion: 0.10
Nodes (15): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu, Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế (+7 more)

### Community 98 - ".require"
Cohesion: 0.08
Nodes (7): Open questions of the plan, resolved by tests, Golden, ShutdownTest, SseClient, Frame, StreamClosingTest, StreamEndpointTest

### Community 100 - "duration"
Cohesion: 0.04
Nodes (3): NotReadyException, RealtimeMessages, FactJson

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "org.apache.kafka.clients.consumer.ConsumerRecord"
Cohesion: 0.18
Nodes (4): Not verified in Task 5, DegradingDeadLetterRecoverer, Degraded, Bounded

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.22
Nodes (9): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), LockedBooking, BookingMessages, ChargePayment, ConfirmSeats, HoldSeats, RefundPayment, ReleaseSeats (+1 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 109 - "ADR 0013 – Phase 5a deviations and measured results"
Cohesion: 0.09
Nodes (22): ADR 0013 – Phase 5a deviations and measured results, Counts (measured), Deviations from the plan, Deviations from the plan and the brief, and decisions where it was silent, Deviations from the plan and the brief, and decisions where they were silent, Disk (measured, `df -h`), Latency (measured, same host, ms, UI path through the gateway), Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before") (+14 more)

### Community 110 - "InventoryException"
Cohesion: 0.07
Nodes (9): EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException (+1 more)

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
Cohesion: 0.14
Nodes (7): Deviations from the plan, and decisions where it is silent, Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), StreamEvent, Resync, Subscription, MutableClock, SubscriptionTest

### Community 115 - "useSessionGuard"
Cohesion: 0.10
Nodes (25): Task 9: UI seat status and polling, 3. Decisions for 5a (full detail in the 5a plan), Các quyết định đáng biết, Decisions (ADR 0011 material), Phase 4c – UI hold and pay flow Implementation Plan, PR split, Types and files, UI contract: HTTP problems on create, load and cancel (`toBookingProblem(error, operation)`) (+17 more)

### Community 116 - "dev.ticketpool.messaging.EnvelopeCodec"
Cohesion: 0.12
Nodes (8): ReplyListener, MessagingWiring, BookingEventHandler, BookingEventListener, PaymentCommandHandler, PaymentCommandListener, SeatCommandHandler, SeatCommandListener

### Community 117 - "StreamIT"
Cohesion: 0.11
Nodes (13): Counts and logs (measured), J1: only GET opens a stream (B-F4), J2: a client that stops reading loses its thread and connection within 10 s (B-F5), J5: documentation (B-F6, B-F7, B-F8), J6: gitleaks (B-F1, CI), Live check (the one authorised controller action; measured, one run), Not verified in Fix J, Sửa sau phản biện 5a (Java) (+5 more)

### Community 119 - "Event"
Cohesion: 0.09
Nodes (6): RowLayout, SectionLayout, Event, SeatRow, Section, Venue

### Community 120 - "dev.ticketpool.messaging.EnvelopeCodec"
Cohesion: 0.05
Nodes (14): Chạy pact nhiều lần (measured), Số đo (measured), PaymentReplyPactTest, ReplyPacts, SeatInventoryReplyPactTest, BookingEventsPactTest, BookingCommandsPactTest, SeatFactsPactTest (+6 more)

### Community 121 - "BookingPanel.test.tsx"
Cohesion: 0.06
Nodes (42): Lệch so với kế hoạch (Task 2), Nhóm 2 – poll (`1c83a54`), Self-review, Task 2: API client, wire types, error mapping (M), ApiError, ApiProblem, BookingOutcome, CreateBookingBody (+34 more)

### Community 123 - "MessagingConfiguration"
Cohesion: 0.28
Nodes (14): Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), 1. Sub-phase split, 2. Verified facts, 4. 5b notification (ADR level), 5. 5c waiting room and rate limit (ADR level), 6. Risks and honest limits, 7. Not verified (state when written) (+6 more)

### Community 124 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.11
Nodes (19): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chạy lại các script verify trên stack thật (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Helper môi trường (ngoài repo), Kiểm chéo tài liệu (measured), Lần chạy CI đầu tiên của PR A (2026-12-27) (+11 more)

### Community 125 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.06
Nodes (17): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), Test đỏ trước (measured), FailureReply, BookingKafkaTest (+9 more)

### Community 128 - "realtime.spec.ts"
Cohesion: 0.04
Nodes (36): Lệch so với kế hoạch (Task 7), Decisions where the brief or the plan was silent, and deviations, Deviations from the plan (and why), Task 0: Baseline and ADR 0011 skeleton (S), Task 7: Playwright flows and screenshots (M), Task 8: Docs, ADR 0011, final gate (M), Tasks, @playwright/test (+28 more)

### Community 129 - ".await"
Cohesion: 0.22
Nodes (4): Task 5: what a start and a restart lose (D18), V2: what a start and a restart lose (D18), result of Task 5, KafkaGroup, StartOffsetTest

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "org.slf4j.Logger"
Cohesion: 0.17
Nodes (5): BookingProperties, BookingService, DeadlineService, ReplyService, SagaRunner

### Community 132 - "booking/text.ts"
Cohesion: 0.05
Nodes (54): UI: hold and pay flow, [beforeClock = '', afterClock = ''], COUNTDOWN, COUNTDOWN_NEAR_TWO_MINUTES, countdownShowing(), escapeRegExp(), BookingState, BookingStatus() (+46 more)

### Community 133 - "seatSelection.ts"
Cohesion: 0.19
Nodes (12): Task 3: Seat selection (M), emptySelection, MAX_SEATS, SeatSelection, SelectionAction, SelectionNotice, selectionReducer(), run() (+4 more)

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.07
Nodes (9): Text, LogText, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest (+1 more)

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 137 - "test-verify-phase5b-stub.sh"
Cohesion: 0.24
Nodes (31): bad(), case_clean(), case_dotenv(), case_held(), case_hup(), case_interrupted_restore(), case_killalways(), case_killstop() (+23 more)

### Community 138 - "org.testcontainers.postgresql.PostgreSQLContainer"
Cohesion: 0.17
Nodes (6): TestcontainersConfig, TestcontainersConfig, RecordingSender, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

### Community 139 - "SeatCommandHandlerTest"
Cohesion: 0.24
Nodes (7): Chưa kiểm (Task 7a), Chạy pact nhiều lần (measured), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 7b và Task 10 tham chiếu), Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27), Test đỏ trước (measured), BookingRef, SeatCommandHandlerTest

### Community 140 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.23
Nodes (3): BookingController, BookingView, CreateBookingRequest

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.20
Nodes (5): DeadlineScheduler, DeliveryService, DeliveryScheduler, CompleterScheduler, SweeperScheduler

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "TestInfra"
Cohesion: 0.16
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
Cohesion: 0.13
Nodes (4): TicketService, TicketController, TicketView, InventoryController

### Community 155 - "BookingRestTest"
Cohesion: 0.17
Nodes (9): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 5), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Lệch so với kế hoạch (Task 1), Task 1: Expose `holdExpiresAt` (S, Java), AccessTest (+1 more)

### Community 156 - "org.slf4j.Logger"
Cohesion: 0.19
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 157 - ".read"
Cohesion: 0.17
Nodes (7): Task 2 – Khung libs/messaging, đóng gói, envelope, Envelope, EnvelopeCodec, OutboxWriter, EnvelopeCodecTest, Money, Sample

### Community 158 - "README.md"
Cohesion: 0.18
Nodes (5): Add partitions to booking.events, bad(), box_env(), box_state(), test-verify-phase5b-interrupt.sh script

### Community 161 - "NotificationRepository.java"
Cohesion: 0.13
Nodes (5): Claimed, NotificationRepository, DueNotification, OwnedTicket, NotificationRepositoryTest

### Community 162 - "useSeatMap.ts"
Cohesion: 0.07
Nodes (62): Behaviour as built, Consequences and what was not verified, Deviations from the brief and decisions where it was silent, Deviations from the plan, and decisions where it is silent, Handoff to Task 10 and Task 12, Live check (optional, measured, one run, one machine), Not verified in Task 8, Red runs (measured) (+54 more)

### Community 163 - "EventApiTest"
Cohesion: 0.16
Nodes (3): EventApiTest, EventServiceTest, QueryCountTest

### Community 164 - "Tasks"
Cohesion: 0.09
Nodes (20): ADR 0014 – Phase 5b: deviations, measurements, limits, Baseline (Task 0, measured 2026-12-30, branch feat/phase5b-notification at 42ac76d, core profile up), Final gate after review round 1, Known limits, Measured numbers, Not verified, Review round 1 (backend), Task 0 (+12 more)

### Community 165 - "Task 9"
Cohesion: 0.29
Nodes (7): Byte-for-byte regeneration (measured), Counts (measured), Deviations from the plan, and decisions where it is silent, Existing provider verifications do not see the new pact (measured), Finding: the existing comment on topics is wrong in this tree (measured), Not verified in Task 9, Task 9

### Community 166 - "Mode"
Cohesion: 0.18
Nodes (7): FakeSmtpServer, Mode, ACCEPT, DATA_UNCONFIRMED, QUIT_SILENT, REJECT_RECIPIENT, SILENT

### Community 168 - ".open"
Cohesion: 0.22
Nodes (4): Task 6: open sale, CatalogClient, Pact, OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 169 - "PaymentService.java"
Cohesion: 0.11
Nodes (6): LenientTextDeserializer, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 170 - "InputLimitsTest"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 171 - "TicketPool"
Cohesion: 0.15
Nodes (13): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Realtime seat map (phase 5a), Run it (+5 more)

### Community 172 - ".send"
Cohesion: 0.29
Nodes (3): RawHttp, Reply, WireEdgeTest

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "BookingRepositoryTest"
Cohesion: 0.08
Nodes (16): Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), Java (services/booking) (+8 more)

### Community 175 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.07
Nodes (7): BookingIntegrationTest, IntegrationTest, NotificationRouteSecurityTest, HttpTest, NotificationIntegrationTest, CompleterSchedulerTest, PaymentIntegrationTest

### Community 176 - ".write"
Cohesion: 0.14
Nodes (6): Task 5b – DLT de bản ghi lớn và traceId, OutboxWriterTest, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher

### Community 177 - "BookingService.java"
Cohesion: 0.06
Nodes (18): BookingException, InvalidRequest, InvalidToken, KeyReused, NotCancellable, NotFound, Reason, BODY_NOT_OBJECT (+10 more)

### Community 178 - "notification.yml"
Cohesion: 0.05
Nodes (41): runs-on, steps, jobs, build, name, on, pull_request, push (+33 more)

### Community 179 - "RoutesTest"
Cohesion: 0.13
Nodes (14): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`), Răng (measured) (+6 more)

### Community 180 - "SagaInvariantsTest"
Cohesion: 0.30
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 181 - "org.junit.jupiter.api.Test"
Cohesion: 0.08
Nodes (10): JwtRoleWiringTest, KeycloakLikeTokens, SecurityTest, SecurityTest, CatalogLayout, Row, Section, InventoryApiTest (+2 more)

### Community 183 - "EmailAddress"
Cohesion: 0.10
Nodes (11): 5. Địa chỉ nằm ở đâu và khi nào mất, ConfirmedBooking, DeliveryState, FAILED, NO_RECIPIENT, PENDING, SENT, EmailAddress (+3 more)

### Community 184 - "notification"
Cohesion: 0.33
Nodes (6): mem_limit, ports, profiles, restart, stop_grace_period, notification

### Community 185 - "Tasks"
Cohesion: 0.18
Nodes (11): Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M), Task 1: Module skeleton (M), Task 2: Fact mapping and SSE frames (M), Task 3: Subscription and StreamHub (M), Task 4: Kafka fact consumer (L) (+3 more)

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

### Community 193 - "PaymentRepository"
Cohesion: 0.18
Nodes (4): PaymentCompleter, PaymentReplyPublisher, PaymentService, PaymentRepository

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 196 - "Cấu trúc file"
Cohesion: 0.09
Nodes (20): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+12 more)

### Community 197 - "fake.mjs"
Cohesion: 0.29
Nodes (12): Review round 1 (edge), curl(), docker(), finish(), note(), read(), resolved, sleep() (+4 more)

### Community 198 - "OutboxRelayTest"
Cohesion: 0.17
Nodes (8): Task 4 – Relay, OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxRelayLoop, OutboxRelayTest, Recording

### Community 199 - "org.apache.kafka.clients.admin.NewTopic"
Cohesion: 0.17
Nodes (4): BookingTopicsConfig, AnyBearerIsAJwt, PaymentTopicsConfig, SeatTopicsConfig

### Community 203 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.14
Nodes (13): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+5 more)

### Community 204 - "BookingIntegrationTest"
Cohesion: 0.08
Nodes (19): Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Consumer (measured, `npm run test:pact`), Cổng (measured), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với kế hoạch (Task 6), Lệch so với yêu cầu của người điều phối và kế hoạch (+11 more)

### Community 205 - "SmtpMailSenderTest"
Cohesion: 0.11
Nodes (9): MailSender, FailMode, ALWAYS, EVERY_NTH, NONE, TicketMail, FailingMailSender, LoggingMailSender (+1 more)

### Community 206 - "BookingOutbox"
Cohesion: 0.29
Nodes (7): Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Số đo (measured), Task 7b – Message Pact: seat-inventory và payment đọc lệnh của booking (2026-12-27), Test đỏ trước (measured), BookingOutbox

### Community 207 - "StreamAuthTest"
Cohesion: 0.14
Nodes (11): Deviations from the plan, and decisions where it is silent, Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures), Red runs (measured), Task 5, Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`), Phía server, StreamClosedLogTest, FailureTest (+3 more)

### Community 208 - "PaymentReplyPactVerificationTest"
Cohesion: 0.29
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), SeatsHeldReply, PaymentReplyPactVerificationTest

### Community 209 - "EventDetailPage.test.tsx"
Cohesion: 0.06
Nodes (53): Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, react, describeApiError(), isUnauthorized(), texts, App(), Protected() (+45 more)

### Community 210 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+7 more)

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 212 - "Giai đoạn 4b-2: booking service"
Cohesion: 0.20
Nodes (10): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md), Giai đoạn 4b-2: booking service, Giới hạn đã biết, Hạn và `attention`, Khởi động và bộ nhớ, Một booking đi qua hệ thống, Vì sao chỉ có một đường ghi outbox (+2 more)

### Community 213 - "Task 12"
Cohesion: 0.25
Nodes (8): Attempts (measured; one sample per cell; limit 409.6 MiB = 80% of 512 MiB), Final gate (measured, 2026-12-27), Findings of the memory gate, Not verified in Task 12, Task 12, The committed configuration, proven (measured), The method and its scratch files (measured, all outside the repo), The plan's final gate item by item, and the scan of the diff (measured unless marked)

### Community 214 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.20
Nodes (5): MessagingWiring, SecurityConfig, ShutdownBudget, MessagingWiring, MessagingWiring

### Community 215 - "Phase 5b – Notification Service Implementation Plan"
Cohesion: 0.33
Nodes (5): Decisions the implementer needs, Deviations found while planning, File structure, Phase 5b – Notification Service Implementation Plan, Spec sentences served

### Community 216 - ".refund"
Cohesion: 0.15
Nodes (13): Payment, PaymentOutcome, Failed, Pending, Refunded, Succeeded, PaymentStatus, CHARGED (+5 more)

### Community 218 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.12
Nodes (15): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties (+7 more)

### Community 219 - "JwtRoleWiringTest"
Cohesion: 0.33
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), JwtRoleWiringTest, FakeKeycloak

### Community 221 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.31
Nodes (3): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestLimits

### Community 224 - "Conventions for every task"
Cohesion: 0.12
Nodes (16): Conventions for every task, Task 0: ADR 0014 skeleton and baseline, Task 10: Message pact booking to notification, Task 12: Compose, the first start and mailpit, Task 14: scripts/verify-phase5b.sh, Task 15: Documents and the final gate, Task 16: Review gates before the merge, Task 1: Module skeleton (+8 more)

### Community 225 - "notification/src/main/resources/application.yaml"
Cohesion: 0.22
Nodes (8): org.apache.coyote.http11.Http11Processor, org.eclipse.angus.mail, org.jooq, logging, level, notification, server, port

### Community 226 - "BookingViewTest"
Cohesion: 0.23
Nodes (8): Chưa kiểm và ghi chú cho task sau (Task 1), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`), BookingViewTest

### Community 229 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 231 - "Task 6"
Cohesion: 0.15
Nodes (11): Lệch so với kế hoạch (Task 8), Controller action: build and recreate (measured), Live check through the gateway (measured, one run; event id masked), Not verified in Task 6, Red run (measured), Task 5 concerns, as seen through the gateway, Task 6, Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards) (+3 more)

### Community 232 - "ADR 0011 – Phase 4c deviations and measured results"
Cohesion: 0.05
Nodes (41): ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bộ test và verify, Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (sau phản biện), Chưa kiểm (Task 2), Chưa kiểm (Task 3) (+33 more)

### Community 233 - "consumer"
Cohesion: 0.17
Nodes (12): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, bootstrap-servers, consumer, listener (+4 more)

### Community 236 - "Giai đoạn 5b: vé qua thư và trên trang đặt chỗ"
Cohesion: 0.25
Nodes (8): 1. Khách thấy gì, 2. Trạng thái của một thư, 3. Luồng: từ bản ghi Kafka tới thư, 4. Vì sao làm vậy, 6. Chứng cứ, 7. Giới hạn trung thực, 8. Bản đồ từ câu hỏi tới file, Giai đoạn 5b: vé qua thư và trên trang đặt chỗ

### Community 239 - "spring"
Cohesion: 0.17
Nodes (12): name, enabled, filter, timeout-per-shutdown-phase, enabled, formcontent, multipart, spring (+4 more)

### Community 241 - "BookingEventsKafkaTest"
Cohesion: 0.21
Nodes (5): Task 4: consumer of booking.events, V10: the plan's dead-letter check could not go red (Task 9), BookingEventHandlerTest, BookingEventsKafkaTest, EventJson

### Community 242 - "Saga.java"
Cohesion: 0.14
Nodes (25): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 9. Kiểm chứng (+17 more)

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

### Community 247 - "dev.ticketpool.realtime.app.StreamLimits"
Cohesion: 0.23
Nodes (3): Behaviour as built, RealtimeProperties, StreamConfig

### Community 248 - "PaymentCompleterTest"
Cohesion: 0.20
Nodes (9): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ, Một lệnh Charge đi qua hệ thống, Vì sao đúng một lần và vì sao không tính tiền hai lần, Vòng đời một dòng payment (+1 more)

### Community 249 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 252 - "MessagingConfiguration"
Cohesion: 0.12
Nodes (13): 8. Đưa phần dùng chung lên libs/messaging (4b-1), Deviations from ADR 0012 and the spec, V11: the ticket panel sits after the "back" link, not before it (found in Task 13), V12: a 500 of the gateway right after notification was recreated (Task 14), V1: the claim follows HoldRepository, not the deadline job, V3: no outbox, no relay, no dead-letter topic (Task 4), V4: the ticket code comes from a random id, V5: admin access is proven with stub tokens only (Task 8) (+5 more)

### Community 253 - "RefundFailed"
Cohesion: 0.14
Nodes (14): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quét chỗ trống (+6 more)

### Community 255 - "Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27)"
Cohesion: 0.40
Nodes (5): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Chưa kiểm (Task 9), Răng (measured), Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27), Test đỏ trước (measured)

### Community 259 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 260 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 261 - "org.springframework.http.ResponseEntity"
Cohesion: 0.17
Nodes (3): InvalidEventIdException, ProblemAdvice, UnusableTokenException

### Community 264 - "RealmRoleConverterTest"
Cohesion: 0.39
Nodes (3): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest

## Knowledge Gaps
- **88 isolated node(s):** `NOTIFICATION_MAIL_SMTP_HOST`, `NOTIFICATION_DELIVERY_BACKOFF`, `NOTIFICATION_MAIL_FAIL_MODE`, `PATH`, `TMPDIR` (+83 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1434 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **49 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `useSessionGuard` to `useSeatMap.ts`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `Tasks`, `booking/text.ts`, `ADR 0011 – Phase 4c deviations and measured results`, `types.ts`, `useBookingFeed.test.tsx`, `EventDetailPage.test.tsx`, `BookingPage.test.tsx`, `seatStream.test.ts`, `BookingPanel.test.tsx`, `MessagingConfiguration`?**
  _High betweenness centrality (0.055) - this node is a cross-community bridge._
- **What connects `NOTIFICATION_MAIL_SMTP_HOST`, `NOTIFICATION_DELIVERY_BACKOFF`, `NOTIFICATION_MAIL_FAIL_MODE` to the rest of the system?**
  _88 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `2. Verified facts` connect `MessagingConfiguration` to `useSeatMap.ts`, `Task 6`, `org.apache.kafka.clients.admin.NewTopic`, `types.ts`, `WireEdgeTest`, `Saga.java`, `RoutesTest`, `useSessionGuard`, `MessagingConfiguration`, `.read`, `AcceptNegotiationTest`?**
  _High betweenness centrality (0.024) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `usePolling()` connect `useSeatMap.ts` to `Tasks`, `booking/text.ts`, `seatSelection.ts`, `idempotencyKeys.ts`, `ADR 0011 – Phase 4c deviations and measured results`, `types.ts`, `ADR 0005: Phase 3 deviations from the plan`, `ADR 0013 – Phase 5a deviations and measured results`, `useBookingFeed.test.tsx`, `useSessionGuard`, `seatStream.test.ts`, `BookingPanel.test.tsx`, `MessagingConfiguration`, `package.json`?**
  _High betweenness centrality (0.023) - this node is a cross-community bridge._
- **Should `EventDetailPage.realtime.test.tsx` be split into smaller, more focused modules?**
  _Cohesion score 0.07407407407407407 - nodes in this community are weakly interconnected._