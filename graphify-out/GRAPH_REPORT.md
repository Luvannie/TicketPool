# Graph Report - TicketPool  (2026-12-31)

## Corpus Check
- 560 files · ~452,184 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 19 file(s) not represented in the graph (top: (none) 13, .xml 4, .example 1)

## Summary
- 5934 nodes · 17814 edges · 266 communities (209 shown, 57 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 3112 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `d0194b30`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- EventDetailPage.realtime.test.tsx
- environment
- loggerfactory
- management
- spring
- spring
- assertthat
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- BookingPanel.test.tsx
- File structure
- WireEdgeTest
- usePolling
- BookingPage.test.tsx
- compilerOptions
- booking/web/ProblemAdvice.java
- ProblemAdviceLoggingTest
- compilerOptions
- File structure
- 2. Verified facts
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- EventDetailPage.tsx
- spring
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- Saga.java
- useCreateBooking.test.tsx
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
- BookingRepositoryTest.java
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- seatStream.test.ts
- verify-phase4a.sh
- Booking
- TicketApiTest
- properties
- demo-inventory.sh
- StreamHubTest
- DeadlineServiceTest
- SagaTableTest
- .sweepOnce
- SagaRunnerTest
- verify-phase5a.sh
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- verify-phase5b.sh
- verify-phase3.sh
- react
- sse-connections.mjs
- createIdempotencyStore
- FactMapperTest
- File structure
- MailSender
- Giai đoạn 3: seat-inventory
- org.junit.jupiter.api.extension.ExtendWith
- Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui)
- properties
- SeatCommandKafkaTest
- RealtimeStreamingTest
- BookingRestTest
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- FactConsumer
- FactConsumerKafkaTest
- ADR 0010 – Phase 4b-2 deviations and measured results
- StreamAuthTest
- autowired
- inventory
- .seatsReleased
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- .require
- org.apache.kafka.clients.consumer.ConsumerRecord
- payment/src/main/resources/application.yaml
- org.junit.jupiter.api.Test
- consumer
- kafka
- BookingOutboxTest
- spring
- steps
- Subscription
- InventoryException
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- SubscriptionTest
- package.json
- EventService
- StreamIT
- SmtpMailSender.java
- Event
- CatalogClient
- EventDetailPage.test.tsx
- .run
- EnvelopeCodec
- MessagingConfiguration
- ReplyHandlerTest
- PaymentCommandHandlerTest
- au.com.dius.pact.consumer.junit5.PactTestFor
- realtime.spec.ts
- .await
- spring
- TicketWireTest
- BookingPage.test.tsx
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- uuid
- org.testcontainers.postgresql.PostgreSQLContainer
- org.junit.jupiter.api.BeforeEach
- .create
- properties
- HoldConcurrencyTest
- org.springframework.context.annotation.Configuration
- management
- booking/src/main/resources/application.yaml
- .release
- consumer
- notification/config/MessagingWiring.java
- kafka
- spring
- jwt
- deadline
- org.springframework.web.bind.annotation.GetMapping
- dev.ticketpool.realtime.app.StreamHub
- CancelTest
- inventory/web/ProblemAdvice.java
- BookingEventHandlerTest
- DeliveryServiceTest
- org.slf4j.Logger
- NotificationRepository.java
- useSeatMap.ts
- EventApiTest
- FactConsumer.java
- ADR 0003: Phase 2 deviations from the plan
- Mode
- org.springframework.http.ProblemDetail
- Task 4
- PaymentMessages
- InputLimitsTest
- TicketPool
- ProblemEdgeTest
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- Seed
- Reason
- .firstDelivery
- BookingException
- notification.yml
- RoutesTest
- .write
- dev.ticketpool.booking.persistence.BookingRepository
- EmailAddress
- notification
- EventService
- realtime
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- services
- .charge
- Resource baseline (phase 1)
- PaymentFailure
- au.com.dius.pact.provider.MessageAndMetadata
- PaymentIntegrationTest
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- test-verify-phase5b-interrupt.sh
- .open
- SeatFactsTest
- OutboxRelayTest
- org.apache.kafka.clients.admin.NewTopic
- SagaInvariantsTest
- dev.ticketpool.messaging.OutboxWriter
- CapacityExceededException
- ADR 0005: Phase 3 deviations from the plan
- BookingIntegrationTest
- SmtpMailSenderTest
- PaymentCommandKafkaTest
- Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)
- Giai đoạn 5b: vé qua thư và trên trang đặt chỗ
- PaymentReplyPactVerificationTest
- Task 3
- SeatStatus
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- org.springframework.context.annotation.Primary
- gateway/SecurityConfig.java
- SseFramesTest
- PaymentRepository
- Tasks
- Tasks
- LenientTextDeserializer.java
- org.springframework.http.ProblemDetail
- Cấu trúc file
- .truncate
- Conventions for every task
- notification/src/main/resources/application.yaml
- BookingViewTest
- PaymentFailure
- .read
- JwtRoleWiringTest
- dev.ticketpool.messaging.EnvelopeCodec
- JwtRoleWiringTest
- BookingCommandsPactTest
- consumer
- PaymentStatus
- TestInfra
- PactVerificationTest
- Giai đoạn 1: nền tảng
- spring
- FakeCatalogClient
- Deviations from ADR 0012 and the spec
- SeatFactsPactTest
- delivery
- management
- mail
- datasource
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- .layout
- jwt
- Task 12
- Task 3 – Chọn ghế: reducer, SeatMap thao tác được bằng bàn phím, SelectionSummary (2026-12-27, nhánh feat/phase4c-ui)
- Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE
- BookingEventsPactVerificationTest
- TicketNotFoundException
- JwtRoleWiringTest
- EventNotProcessedException
- .realmRoleConverter
- .stream
- .insert
- HoldStatus
- scripts
- ReplyPublisherTest
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)
- Kiến trúc TicketPool theo từng giai đoạn
- .listPublished

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `FactConsumerKafkaTest` - 54 edges
4. `WireEdgeTest` - 45 edges
5. `BookingRepositoryTest` - 41 edges
6. `DeadlineServiceTest` - 40 edges
7. `useSessionGuard()` - 40 edges
8. `usePolling()` - 40 edges
9. `vitest` - 40 edges
10. `ReplyHandlerTest` - 39 edges

## Surprising Connections (you probably didn't know these)
- `The interesting part: no double sale` --references--> `HoldConcurrencyTest`  [INFERRED]
  README.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `Realtime seat map (phase 5a)` --references--> `useSeatMap()`  [INFERRED]
  README.md → web/src/realtime/useSeatMap.ts
- `V3: no outbox, no relay, no dead-letter topic (Task 4)` --references--> `MessagingConfiguration`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java
- `V8: an accepted mail was reported as a timeout (found in Task 7)` --references--> `Delivered`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → services/notification/src/main/java/dev/ticketpool/notification/app/SendResult.java
- `V10: the plan's dead-letter check could not go red (Task 9)` --references--> `BookingEventsKafkaTest`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → services/notification/src/test/java/dev/ticketpool/notification/BookingEventsKafkaTest.java

## Import Cycles
- None detected.

## Communities (266 total, 57 thin omitted)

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
Cohesion: 0.08
Nodes (38): elapse(), event, flush(), json(), layout, removeUser, renderLive(), renderPage() (+30 more)

### Community 4 - "environment"
Cohesion: 0.11
Nodes (19): KAFKA_ADVERTISED_LISTENERS, KAFKA_AUTO_CREATE_TOPICS_ENABLE, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS (+11 more)

### Community 5 - "loggerfactory"
Cohesion: 0.06
Nodes (3): Capture, NotReadyException, Capture

### Community 6 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 7 - "spring"
Cohesion: 0.07
Nodes (28): name, password, url, username, health, web, include, probes (+20 more)

### Community 8 - "spring"
Cohesion: 0.08
Nodes (25): name, gateway, health, web, include, server, probes, issuer-uri (+17 more)

### Community 9 - "assertthat"
Cohesion: 0.05
Nodes (6): DeliverySchedulerTest, RejectedHeaderTest, PaymentProperties, LogText, RealtimeMessages, InventoryProperties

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

### Community 14 - "BookingPanel.test.tsx"
Cohesion: 0.11
Nodes (23): Task 3: Seat selection (M), PaymentTestToken, BookingPanel(), BookingPanelProps, failed(), Props, renderPanel(), DEFAULT_PAYMENT_TOKEN (+15 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "WireEdgeTest"
Cohesion: 0.22
Nodes (5): Phát hiện, việc đã làm, việc còn mở, Not verified, Not verified, WireEdgeTest, Reply

### Community 17 - "usePolling"
Cohesion: 0.04
Nodes (83): Task 9: UI seat status and polling, ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bàn giao từ Task 4 (trạng thái), Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (sau phản biện), Chưa kiểm (Task 2) (+75 more)

### Community 18 - "BookingPage.test.tsx"
Cohesion: 0.05
Nodes (40): Task 13: "Xem vé" on the booking page, createBookingApi(), bookingUrl(), api(), bookingBody(), HEADERS, instant(), OTHER_SEATS (+32 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "2. Verified facts"
Cohesion: 0.16
Nodes (21): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Chưa kiểm (Task 9), Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), Răng (measured), Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27), Test đỏ trước (measured), 1. Sub-phase split (+13 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "booking/config/SecurityConfig.java"
Cohesion: 0.15
Nodes (6): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "EventDetailPage.tsx"
Cohesion: 0.07
Nodes (41): Lint (oxlint), apiGet(), describeApiError(), isUnauthorized(), texts, createEventsApi(), eventsApi, createInventoryApi() (+33 more)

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
Nodes (31): 4. payment (4b-1), Errata 4b-2, Lần khởi động đầu của booking (measured; chụp một lần, không lặp lại được vì group `booking` đã commit offset), Việc Task 2 để lại cho Task 3 (cả ba đã làm), Bản đồ tới code, Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ (+23 more)

### Community 33 - "useCreateBooking.test.tsx"
Cohesion: 0.05
Nodes (42): Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Chưa kiểm (Task 8), Cổng cuối (measured, cây `feat/phase4c-ui`, HEAD `e10318a` cộng các tệp tài liệu chưa commit), Kiểm tài liệu (measured), Lệch so với kế hoạch (Task 8), Mục "Not verified" của kế hoạch: trạng thái sau Task 8 (danh sách ở cuối tệp giữ nguyên văn bản), Task 8 – Tài liệu, đóng ADR, cổng cuối (2026-12-27, nhánh feat/phase4c-ui, HEAD lúc bắt đầu e10318a), Tệp đã đổi (+34 more)

### Community 36 - "DeliveryPolicyTest.java"
Cohesion: 0.17
Nodes (17): Task 2: pure domain, DeliveryPolicy, Attempt, ClaimDecision, GiveUp, ResultDecision, RetryAfter, Sent (+9 more)

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.17
Nodes (3): HoldServiceTest, InventoryIntegrationTest, SeatFactsPactVerificationTest

### Community 43 - "realtime"
Cohesion: 0.11
Nodes (24): build, mem_limit, ports, profiles, restart, context, dockerfile, build (+16 more)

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
Cohesion: 0.07
Nodes (38): ADR-0010, Deviations from the plan, and decisions where it is silent, Handoff to Task 8 (requirements the hook must meet; nothing here is built yet), Not verified in Task 7, Red run (measured), Requirements carried from Tasks 5 and 6, and where they are enforced, Task 7, Teeth (measured; the new files were `git add`ed first, because `git diff` of an untracked file is always empty; after every mutation the file was written back from the text read before and `git diff --stat` on it was empty) (+30 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.11
Nodes (30): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27), Test đỏ trước (measured) (+22 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 60 - "DeadlineServiceTest"
Cohesion: 0.07
Nodes (19): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+11 more)

### Community 61 - "SagaTableTest"
Cohesion: 0.08
Nodes (21): Bộ test và verify, Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md), Giai đoạn 4b-2: booking service, Giới hạn đã biết, Hạn và `attention` (+13 more)

### Community 62 - ".sweepOnce"
Cohesion: 0.19
Nodes (8): Task 7 – Sweeper và race với confirm, Red and green (measured), SeatSnapshot, Row, Section, ConfirmSweeperRaceTest, SeatSnapshotServiceTest, SweeperTest

### Community 64 - "verify-phase5a.sh"
Cohesion: 0.12
Nodes (40): abandon_booking(), alice_ready(), alive_pids(), auth(), call(), cap_lines(), cap_statuses(), cap_streams_gone() (+32 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 67 - "verify-phase5b.sh"
Cohesion: 0.13
Nodes (37): answers(), book(), booking_ended(), box_env(), call(), cleanup(), code_of(), collect_logs() (+29 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "react"
Cohesion: 0.10
Nodes (30): oidc-client-ts, react, react-router, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-router@^8.5.5, bookingApi (+22 more)

### Community 70 - "sse-connections.mjs"
Cohesion: 0.12
Nodes (13): agent, bump(), count, [countArg, holdArg, eventArg], gateway, holdSeconds, left, live (+5 more)

### Community 71 - "createIdempotencyStore"
Cohesion: 0.12
Nodes (17): Task 4: Booking flow logic (L), CreateBookingBody, bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint() (+9 more)

### Community 72 - "FactMapperTest"
Cohesion: 0.23
Nodes (4): Deviations from the plan, and decisions where it is silent, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`), FactMapper, FactMapperTest

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "MailSender"
Cohesion: 0.08
Nodes (14): Review round 1 (backend), MailSender, NotificationProperties, Delivery, FailMode, ALWAYS, EVERY_NTH, NONE (+6 more)

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 77 - "Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui)"
Cohesion: 0.20
Nodes (10): Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (Task 7), Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật), Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured), Ảnh bằng chứng (measured; đã mở từng ảnh bằng công cụ Read) (+2 more)

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.21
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

### Community 86 - "FactConsumer"
Cohesion: 0.11
Nodes (5): Design as built, Sửa sau phản biện 5a (vòng ba), FactConsumer, Escalate, FactConsumerPartitionCountTest

### Community 87 - "FactConsumerKafkaTest"
Cohesion: 0.19
Nodes (5): J3: wire text in log lines goes through `LogText.oneLine` (B-F2), J4: a topic that gains partitions closes the streams (B-F3), Teeth (measured; the mutated file was restored each time and `git diff -- <file>` was empty afterwards, bytes 0), SimpleMeterRegistry, FactConsumerKafkaTest

### Community 88 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.11
Nodes (19): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chạy lại các script verify trên stack thật (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Helper môi trường (ngoài repo), Kiểm chéo tài liệu (measured), Lần chạy CI đầu tiên của PR A (2026-12-27) (+11 more)

### Community 89 - "StreamAuthTest"
Cohesion: 0.11
Nodes (13): Deviations from the plan, and decisions where it is silent, Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures), Red runs (measured), Task 5, Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`), Phía server, StreamClosedLogTest, FailureTest (+5 more)

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - ".seatsReleased"
Cohesion: 0.18
Nodes (7): Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards), Task 9: Message pact seat-inventory to realtime (M), ReleaseReason, EXPIRED, RELEASED, SeatFact, SeatReleasedFact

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

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "org.junit.jupiter.api.Test"
Cohesion: 0.11
Nodes (5): RequestHash, RequestHashTest, SecurityTest, SecurityTest, InventoryApiTest

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.23
Nodes (9): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), LockedBooking, BookingMessages, ChargePayment, ConfirmSeats, HoldSeats, RefundPayment, ReleaseSeats (+1 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 109 - "Subscription"
Cohesion: 0.12
Nodes (4): StreamClosed, StreamHub, Subscription, StreamHubStressTest

### Community 110 - "InventoryException"
Cohesion: 0.06
Nodes (11): CatalogEventNotFoundException, CatalogUnavailableException, EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException (+3 more)

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.21
Nodes (11): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured) (+3 more)

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.08
Nodes (24): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate (+16 more)

### Community 114 - "SubscriptionTest"
Cohesion: 0.19
Nodes (5): Deviations from the plan, and decisions where it is silent, Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), Resync, MutableClock, SubscriptionTest

### Community 115 - "package.json"
Cohesion: 0.07
Nodes (34): jsdom, oxlint, @pact-foundation/pact, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node, @types/react (+26 more)

### Community 116 - "EventService"
Cohesion: 0.21
Nodes (4): CreateEventCommand, EventDetail, VenueRef, Event

### Community 117 - "StreamIT"
Cohesion: 0.06
Nodes (32): ADR 0013 – Phase 5a deviations and measured results, Counts and logs (measured), Counts (measured), Deviations from the plan, Deviations from the plan and the brief, and decisions where it was silent, Deviations from the plan and the brief, and decisions where they were silent, Disk (measured, `df -h`), J2: a client that stops reading loses its thread and connection within 10 s (B-F5) (+24 more)

### Community 119 - "Event"
Cohesion: 0.13
Nodes (3): SeatRow, Section, Venue

### Community 120 - "CatalogClient"
Cohesion: 0.29
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 121 - "EventDetailPage.test.tsx"
Cohesion: 0.09
Nodes (28): Task 5: Booking page, panel, cancel control, routes (L), react-dom, react-dom@^19.3.1, App(), Protected(), Shell(), CallbackPage(), ErrorBoundary (+20 more)

### Community 122 - ".run"
Cohesion: 0.18
Nodes (3): SagaRunnerLoggingTest, LockedBooking, SagaSamples

### Community 123 - "EnvelopeCodec"
Cohesion: 0.16
Nodes (3): EnvelopeCodec, Inbox, OutboxWriter

### Community 124 - "MessagingConfiguration"
Cohesion: 0.12
Nodes (8): Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), KafkaOutboxPublisher, MessagingConfiguration, OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxRelayLoop

### Community 125 - "ReplyHandlerTest"
Cohesion: 0.05
Nodes (24): Chưa kiểm (Task 4), Chưa kiểm (Task 7a), Chạy pact nhiều lần (measured), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27) (+16 more)

### Community 127 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.20
Nodes (5): Chạy pact nhiều lần (measured), Số đo (measured), PaymentReplyPactTest, SeatInventoryReplyPactTest, CatalogClientPactTest

### Community 128 - "realtime.spec.ts"
Cohesion: 0.05
Nodes (32): Lệch so với kế hoạch (Task 7), Decisions where the brief or the plan was silent, and deviations, Deviations from the plan (and why), @playwright/test, channel(), contrastWithWhite(), Actor, chooseSeat() (+24 more)

### Community 129 - ".await"
Cohesion: 0.22
Nodes (4): Task 5: what a start and a restart lose (D18), V2: what a start and a restart lose (D18), result of Task 5, KafkaGroup, StartOffsetTest

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "TicketWireTest"
Cohesion: 0.19
Nodes (3): RawHttp, Reply, TicketWireTest

### Community 132 - "BookingPage.test.tsx"
Cohesion: 0.06
Nodes (50): UI: hold and pay flow, [beforeClock = '', afterClock = ''], COUNTDOWN, COUNTDOWN_NEAR_TWO_MINUTES, countdownShowing(), escapeRegExp(), BookingStatus(), BookingStatusProps (+42 more)

### Community 133 - "SeatCommandHandlerTest"
Cohesion: 0.30
Nodes (3): Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 7b và Task 10 tham chiếu), BookingRef, SeatCommandHandlerTest

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.07
Nodes (9): Text, LogText, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest (+1 more)

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 138 - "org.testcontainers.postgresql.PostgreSQLContainer"
Cohesion: 0.13
Nodes (8): TestcontainersConfig, TestcontainersConfig, AnyBearerIsAJwt, RecordingSender, TestcontainersConfig, TestcontainersConfig, SmallSendBuffer, TestcontainersConfig

### Community 139 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.07
Nodes (9): BookingIntegrationTest, MessagingSchemaDriftTest, NotificationRouteSecurityTest, HttpTest, MessagingSchemaDriftTest, NotificationIntegrationTest, CompleterSchedulerTest, MessagingSchemaDriftTest (+1 more)

### Community 140 - ".create"
Cohesion: 0.23
Nodes (3): BookingController, BookingView, CreateBookingRequest

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.15
Nodes (7): DeadlineScheduler, MessagingWiring, DeliveryScheduler, CompleterScheduler, MessagingWiring, MessagingWiring, SweeperScheduler

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - ".release"
Cohesion: 0.13
Nodes (6): Task 6: open sale, CatalogClient, Pact, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, HoldRepository, SeatRepository, NewSeat, SeatRow

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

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
Cohesion: 0.10
Nodes (6): Throwing, EventController, TicketService, TicketController, TicketView, InventoryController

### Community 154 - "dev.ticketpool.realtime.app.StreamHub"
Cohesion: 0.12
Nodes (5): Behaviour as built, KafkaConsumerConfig, RealtimeProperties, StreamConfig, StreamShutdown

### Community 155 - "CancelTest"
Cohesion: 0.13
Nodes (7): Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 5), Lệch so với kế hoạch (Task 1), AccessTest, BookingRestTest, CancelTest, Start

### Community 156 - "inventory/web/ProblemAdvice.java"
Cohesion: 0.19
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 157 - "BookingEventHandlerTest"
Cohesion: 0.22
Nodes (4): Task 4: consumer of booking.events, BookingEventHandlerTest, BookingEventsKafkaTest, EventJson

### Community 160 - "org.slf4j.Logger"
Cohesion: 0.08
Nodes (11): MalformedMessageException, DeadlineService, DeliveryService, PaymentCompleter, PaymentReplyPublisher, PaymentCommandHandler, ExpirySweeper, HoldService (+3 more)

### Community 161 - "NotificationRepository.java"
Cohesion: 0.14
Nodes (5): Claimed, NotificationRepository, DueNotification, OwnedTicket, NotificationRepositoryTest

### Community 162 - "useSeatMap.ts"
Cohesion: 0.06
Nodes (62): Behaviour as built, Consequences and what was not verified, Deviations from the brief and decisions where it was silent, Deviations from the plan, and decisions where it is silent, Gates (measured, final tree, 2026-12-28), Handoff to Task 10 and Task 12, Live check (optional, measured, one run, one machine), Not verified in Task 8 (+54 more)

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.12
Nodes (15): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties (+7 more)

### Community 166 - "Mode"
Cohesion: 0.18
Nodes (7): FakeSmtpServer, Mode, ACCEPT, DATA_UNCONFIRMED, QUIT_SILENT, REJECT_RECIPIENT, SILENT

### Community 167 - "org.springframework.http.ProblemDetail"
Cohesion: 0.17
Nodes (3): InvalidEventIdException, ProblemAdvice, UnusableTokenException

### Community 168 - "Task 4"
Cohesion: 0.19
Nodes (15): Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Findings that are not fixed (for the controller), Not verified in Task 1, Not verified in Task 4, Notes for Task 5, Red run (measured), Red runs (measured) (+7 more)

### Community 169 - "PaymentMessages"
Cohesion: 0.12
Nodes (7): Bounded, OutboxPaymentReplyPublisher, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 170 - "InputLimitsTest"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 171 - "TicketPool"
Cohesion: 0.15
Nodes (13): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Realtime seat map (phase 5a), Run it (+5 more)

### Community 172 - "ProblemEdgeTest"
Cohesion: 0.13
Nodes (6): J1: only GET opens a stream (B-F4), ProblemEdgeTest, RawHttp, Reply, StreamMethodTest, WireEdgeTest

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "Seed"
Cohesion: 0.09
Nodes (6): Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Java (services/booking), Deadline, BookingRepository, Seed, BookingRepositoryTest

### Community 175 - "Reason"
Cohesion: 0.12
Nodes (13): InvalidRequest, Reason, BODY_NOT_OBJECT, EVENT_ID, KEY_MISSING, KEY_VALUE, MALFORMED, SEAT_COUNT (+5 more)

### Community 177 - "BookingException"
Cohesion: 0.13
Nodes (5): BookingException, InvalidToken, KeyReused, NotCancellable, NotFound

### Community 178 - "notification.yml"
Cohesion: 0.05
Nodes (41): runs-on, steps, jobs, build, name, on, pull_request, push (+33 more)

### Community 179 - "RoutesTest"
Cohesion: 0.15
Nodes (11): Lệch so với kế hoạch (Task 8), Controller action: build and recreate (measured), Live check through the gateway (measured, one run; event id masked), Not verified in Task 6, Red run (measured), Task 5 concerns, as seen through the gateway, Task 6, Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards) (+3 more)

### Community 181 - ".write"
Cohesion: 0.29
Nodes (3): Task 5b – DLT de bản ghi lớn và traceId, Envelope, OutboxWriterTest

### Community 182 - "dev.ticketpool.booking.persistence.BookingRepository"
Cohesion: 0.15
Nodes (8): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), BookingProperties, BookingService, ReplyService, SagaRunner

### Community 183 - "EmailAddress"
Cohesion: 0.11
Nodes (11): 5. Địa chỉ nằm ở đâu và khi nào mất, ConfirmedBooking, DeliveryState, FAILED, NO_RECIPIENT, PENDING, SENT, EmailAddress (+3 more)

### Community 184 - "notification"
Cohesion: 0.33
Nodes (6): mem_limit, ports, profiles, restart, stop_grace_period, notification

### Community 185 - "EventService"
Cohesion: 0.12
Nodes (9): EventService, EventRepository, EventStatus, DRAFT, PUBLISHED, SectionRepository, VenueRepository, IntegrationTest (+1 more)

### Community 186 - "realtime"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, realtime

### Community 187 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.20
Nodes (9): Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), Task 1: Expose `holdExpiresAt` (S, Java), CreateBooking, BookingExceptionTest (+1 more)

### Community 188 - "services"
Cohesion: 0.10
Nodes (19): mem_limit, ports, profiles, image, mem_limit, ports, profiles, user (+11 more)

### Community 189 - ".charge"
Cohesion: 0.20
Nodes (10): Vì sao đúng một lần và vì sao không tính tiền hai lần, ChargeRequest, Payment, PaymentOutcome, Failed, Pending, Refunded, Succeeded (+2 more)

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.20
Nodes (10): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), notification (phase 5b), payment (phase 4b-1), realtime and gateway under 1000 streams (phase 5a), Resource baseline (phase 1) (+2 more)

### Community 191 - "PaymentFailure"
Cohesion: 0.15
Nodes (3): PaymentDecision, PaymentDecisionTest, RandomGenerator

### Community 192 - "au.com.dius.pact.provider.MessageAndMetadata"
Cohesion: 0.26
Nodes (3): Task 6: Pact, web consumer and booking provider (M), BookingCommandPactVerificationTest, InventoryReplyPactVerificationTest

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 195 - "test-verify-phase5b-interrupt.sh"
Cohesion: 0.83
Nodes (3): bad(), box_env(), test-verify-phase5b-interrupt.sh script

### Community 197 - "SeatFactsTest"
Cohesion: 0.30
Nodes (3): Task 5 – seat-inventory nối vào thư viện, facts, MessagingSchemaDriftTest, SeatFactsTest

### Community 198 - "OutboxRelayTest"
Cohesion: 0.33
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 199 - "org.apache.kafka.clients.admin.NewTopic"
Cohesion: 0.19
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 200 - "SagaInvariantsTest"
Cohesion: 0.30
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 203 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.08
Nodes (21): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+13 more)

### Community 204 - "BookingIntegrationTest"
Cohesion: 0.10
Nodes (17): Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Consumer (measured, `npm run test:pact`), Cổng (measured), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với kế hoạch (Task 6), Lệch so với yêu cầu của người điều phối và kế hoạch (+9 more)

### Community 205 - "SmtpMailSenderTest"
Cohesion: 0.13
Nodes (8): Task 7: SMTP sender, SendResult, Delivered, Refused, TicketMail, LoggingMailSender, SendersTest, SmtpMailSenderTest

### Community 206 - "PaymentCommandKafkaTest"
Cohesion: 0.05
Nodes (57): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+49 more)

### Community 207 - "Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)"
Cohesion: 0.13
Nodes (14): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`), Răng (measured) (+6 more)

### Community 208 - "Giai đoạn 5b: vé qua thư và trên trang đặt chỗ"
Cohesion: 0.21
Nodes (9): 1. Khách thấy gì, 2. Trạng thái của một thư, 3. Luồng: từ bản ghi Kafka tới thư, 4. Vì sao làm vậy, 6. Chứng cứ, 7. Giới hạn trung thực, 8. Bản đồ từ câu hỏi tới file, Giai đoạn 5b: vé qua thư và trên trang đặt chỗ (+1 more)

### Community 209 - "PaymentReplyPactVerificationTest"
Cohesion: 0.29
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), SeatsHeldReply, PaymentReplyPactVerificationTest

### Community 210 - "Task 3"
Cohesion: 0.31
Nodes (5): Design as built, Not verified in Task 3, Red run (measured), Task 3, StreamLimits

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 212 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.31
Nodes (3): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestLimits

### Community 213 - "org.springframework.context.annotation.Primary"
Cohesion: 0.13
Nodes (8): Task 1: Khung module booking và đóng gói cho CI (M, PR A), Tokens, KeycloakLikeTokens, FakeKeycloak, AcceptAnyToken, Tokens, StubTokens, KeycloakLikeTokens

### Community 215 - "SseFramesTest"
Cohesion: 0.11
Nodes (18): Decisions where the plan is silent, and deviations, Not verified in Task 2, Red run (measured), Task 2, SeatChange, StreamEvent, CloseReason, CLIENT (+10 more)

### Community 217 - "Tasks"
Cohesion: 0.14
Nodes (12): Task 0, Task 10: message pact booking -> notification, Task 11: gateway route, Task 12: Compose, the first start and mailpit, Task 13: "Xem vé" on the booking page, Task 14: scripts/verify-phase5b.sh on the real stack, Task 15: documents and the final gate, Task 1: module skeleton (+4 more)

### Community 218 - "Tasks"
Cohesion: 0.18
Nodes (11): Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M), Task 1: Module skeleton (M), Task 2: Fact mapping and SSE frames (M), Task 3: Subscription and StreamHub (M), Task 4: Kafka fact consumer (L) (+3 more)

### Community 222 - "Cấu trúc file"
Cohesion: 0.10
Nodes (19): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+11 more)

### Community 223 - ".truncate"
Cohesion: 0.23
Nodes (3): Not verified in Task 5, DegradingDeadLetterRecoverer, Degraded

### Community 224 - "Conventions for every task"
Cohesion: 0.10
Nodes (20): Conventions for every task, Decisions the implementer needs, Deviations found while planning, File structure, Phase 5b – Notification Service Implementation Plan, Spec sentences served, Task 0: ADR 0014 skeleton and baseline, Task 12: Compose, the first start and mailpit (+12 more)

### Community 225 - "notification/src/main/resources/application.yaml"
Cohesion: 0.22
Nodes (8): org.apache.coyote.http11.Http11Processor, org.eclipse.angus.mail, org.jooq, logging, level, notification, server, port

### Community 226 - "BookingViewTest"
Cohesion: 0.23
Nodes (8): Chưa kiểm và ghi chú cho task sau (Task 1), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`), BookingViewTest

### Community 227 - "PaymentFailure"
Cohesion: 0.18
Nodes (9): Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED, REFUND_REJECTED (+1 more)

### Community 228 - ".read"
Cohesion: 0.18
Nodes (4): EnvelopeCodecTest, Money, Sample, BookingCommandsPactTest

### Community 229 - "JwtRoleWiringTest"
Cohesion: 0.27
Nodes (4): CatalogLayout, Row, Section, JwtRoleWiringTest

### Community 230 - "dev.ticketpool.messaging.EnvelopeCodec"
Cohesion: 0.10
Nodes (9): ReplyHandler, ReplyListener, BookingEventHandler, BookingEventListener, PaymentCommandListener, SeatCommandHandler, SeatCommandListener, SeatsConfirmedReply (+1 more)

### Community 233 - "consumer"
Cohesion: 0.17
Nodes (12): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, bootstrap-servers, consumer, listener (+4 more)

### Community 234 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 236 - "PactVerificationTest"
Cohesion: 0.20
Nodes (7): Byte-for-byte regeneration (measured), Counts (measured), Existing provider verifications do not see the new pact (measured), Finding: the existing comment on topics is wrong in this tree (measured), Not verified in Task 9, Task 9, PactVerificationTest

### Community 237 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 239 - "spring"
Cohesion: 0.17
Nodes (12): name, enabled, filter, timeout-per-shutdown-phase, enabled, formcontent, multipart, spring (+4 more)

### Community 240 - "FakeCatalogClient"
Cohesion: 0.21
Nodes (3): RestCatalogClient, FakeCatalogConfig, FakeCatalogClient

### Community 241 - "Deviations from ADR 0012 and the spec"
Cohesion: 0.11
Nodes (18): ADR 0014 – Phase 5b: deviations, measurements, limits, Baseline (Task 0, measured 2026-12-30, branch feat/phase5b-notification at 42ac76d, core profile up), Deviations from ADR 0012 and the spec, Known limits, Measured numbers, Not verified, Test counts (measured, `mvnq` output; `-pl services/notification -am`), V10: the plan's dead-letter check could not go red (Task 9) (+10 more)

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

### Community 247 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.17
Nodes (12): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1), 9. Kiểm chứng (+4 more)

### Community 248 - ".layout"
Cohesion: 0.31
Nodes (3): EventLayout, RowLayout, SectionLayout

### Community 249 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 250 - "Task 12"
Cohesion: 0.25
Nodes (8): Attempts (measured; one sample per cell; limit 409.6 MiB = 80% of 512 MiB), Final gate (measured, 2026-12-27), Findings of the memory gate, Not verified in Task 12, Task 12, The committed configuration, proven (measured), The method and its scratch files (measured, all outside the repo), The plan's final gate item by item, and the scan of the diff (measured unless marked)

### Community 251 - "Task 3 – Chọn ghế: reducer, SeatMap thao tác được bằng bàn phím, SelectionSummary (2026-12-27, nhánh feat/phase4c-ui)"
Cohesion: 0.29
Nodes (7): Chưa kiểm (Task 3), Kiểm tra trên trình duyệt thật (measured, không commit), Lệch so với kế hoạch (Task 3), Task 3 – Chọn ghế: reducer, SeatMap thao tác được bằng bàn phím, SelectionSummary (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured)

### Community 252 - "Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE"
Cohesion: 0.29
Nodes (7): Bản đồ tới code, Chứng cứ, Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE, Giới hạn trung thực, Hợp đồng của luồng, Luồng: mở luồng, snapshot, delta, Vị trí trong hệ thống

### Community 259 - ".insert"
Cohesion: 0.11
Nodes (20): Chuyển giao cho Task sau, Chưa kiểm, Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Số đo (measured) (+12 more)

### Community 260 - "HoldStatus"
Cohesion: 0.33
Nodes (5): Hold, HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 261 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 263 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 264 - "Kiến trúc TicketPool theo từng giai đoạn"
Cohesion: 0.50
Nodes (4): Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 5b, Kiến trúc TicketPool theo từng giai đoạn

## Knowledge Gaps
- **84 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+79 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1423 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **57 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `usePolling` to `EventDetailPage.test.tsx`, `useSeatMap.ts`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `react`, `BookingPage.test.tsx`, `seatStream.test.ts`, `2. Verified facts`, `Tasks`, `EventDetailPage.tsx`?**
  _High betweenness centrality (0.054) - this node is a cross-community bridge._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _84 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `Lệch so với kế hoạch (bảng tổng hợp; chi tiết ở mục từng Task)` connect `usePolling` to `CancelTest`, `Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)`?**
  _High betweenness centrality (0.022) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Verified facts` connect `usePolling` to `au.com.dius.pact.provider.MessageAndMetadata`, `org.junit.jupiter.api.BeforeEach`, `Seed`, `WireEdgeTest`, `Booking`, `Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)`?**
  _High betweenness centrality (0.019) - this node is a cross-community bridge._
- **Should `EventDetailPage.realtime.test.tsx` be split into smaller, more focused modules?**
  _Cohesion score 0.07767722473604827 - nodes in this community are weakly interconnected._