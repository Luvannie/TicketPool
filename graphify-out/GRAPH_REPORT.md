# Graph Report - TicketPool  (2026-12-26)

## Corpus Check
- 250 files · ~132,048 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: (none) 9, .example 1, .toml 1)

## Summary
- 2230 nodes · 5267 edges · 137 communities (106 shown, 31 thin omitted)
- Extraction: 88% EXTRACTED · 12% INFERRED · 0% AMBIGUOUS · INFERRED: 642 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `dad06a12`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- package.json
- environment
- SeatCommandKafkaTest.java
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- org.springframework.context.annotation.Configuration
- File structure
- org.slf4j.Logger
- org.apache.kafka.clients.consumer.ConsumerRecord
- EventController.java
- compilerOptions
- org.springframework.transaction.support.TransactionTemplate
- CatalogClientPactTest.java
- compilerOptions
- File structure
- PaymentMessages
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.boot.autoconfigure.SpringBootApplication
- payment/ArchitectureTest.java
- HoldService
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- DegradingDeadLetterRecoverer.java
- React + TypeScript + Vite
- verify-phase1.sh
- tsconfig.json
- web.md
- reset-catalog.md
- dev.ticketpool:event-catalog
- dev.ticketpool:gateway
- dev.ticketpool:ticketpool-parent
- File structure
- .hold
- services
- SeatRepository
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- seat-inventory
- EnvelopeCodec
- verify-phase4a.sh
- EventApiTest
- properties
- demo-inventory.sh
- events.ts
- App.tsx
- Event
- PaymentOutcome
- types.ts
- EventDetailPage.test.tsx
- verify-phase4b1.sh
- InventoryException
- EventDetailPage.tsx
- verify-phase3.sh
- reset-inventory.md
- Cấu trúc file
- ADR 0003: Phase 2 deviations from the plan
- .open
- File structure
- org.springframework.boot.test.context.TestConfiguration
- Giai đoạn 3: seat-inventory
- duration
- PaymentRepository
- properties
- README.md
- Giai đoạn 2: event-catalog và giao diện
- Resource baseline (phase 1)
- seat-inventory/src/main/resources/application.yaml
- consumer
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- spring
- PactVerificationTest.java
- SeatCommandKafkaTest
- ADR 0007 – Phase 4a deviations and measured results
- scripts
- catalog/JwtRoleWiringTest.java
- inventory
- org.springframework.context.annotation.Bean
- kafka
- jwt
- management
- HoldConcurrencyTest.java
- uuid
- ADR 0005: Phase 3 deviations from the plan
- EventService
- payment/src/main/resources/application.yaml
- EventListPage.tsx
- consumer
- kafka
- ADR 0009 – Phase 4b-1 deviations and measured results
- spring
- SeatEventPublisher
- HoldRepository
- .charge
- OpenSaleService
- payment
- CatalogLayout
- payment
- PaymentMessages.java
- FakeCatalogClient
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- ExpirySweeper
- HoldStatus
- .layout
- .truncate
- PaymentFailure
- HoldSeats
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- TicketPool
- dependencies
- PaymentCompleterTest
- JwtRoleWiringTest
- PaymentStatus
- PaymentDecisionTest
- gateway/SecurityConfig.java
- RealmRoleConverterTest
- Giai đoạn 1: nền tảng
- payment/MessagingSchemaDriftTest.java
- Kiến trúc TicketPool theo từng giai đoạn
- RandomGenerator

## God Nodes (most connected - your core abstractions)
1. `SeatCommandKafkaTest` - 34 edges
2. `PaymentCommandKafkaTest` - 32 edges
3. `SeatCommandHandlerTest` - 27 edges
4. `InventoryIntegrationTest` - 25 edges
5. `HoldServiceTest` - 25 edges
6. `HoldService` - 22 edges
7. `KafkaErrorHandlingTest` - 22 edges
8. `EventService` - 20 edges
9. `SeatCommandHandler` - 20 edges
10. `Event` - 20 edges

## Surprising Connections (you probably didn't know these)
- `8. Đưa phần dùng chung lên libs/messaging (4b-1)` --references--> `MessagingConfiguration`  [INFERRED]
  docs/adr/0008-phase4b-payment-and-booking-design.md → libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java
- `Chứng cứ và giới hạn (đo thật, ADR 0007)` --references--> `ConfirmSweeperRaceTest`  [INFERRED]
  docs/architecture/phase-4a-messaging.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/ConfirmSweeperRaceTest.java
- `Concurrency test timing (not a throughput measurement)` --references--> `HoldConcurrencyTest`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `The interesting part: no double sale` --references--> `HoldConcurrencyTest`  [INFERRED]
  README.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `payment (phase 4b-1)` --references--> `RefundPayment`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/payment/src/main/java/dev/ticketpool/payment/messaging/PaymentMessages.java

## Import Cycles
- None detected.

## Communities (137 total, 31 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.13
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.15
Nodes (14): event-catalog, kafka, postgres, condition, depends_on, mem_limit, ports, profiles (+6 more)

### Community 3 - "package.json"
Cohesion: 0.07
Nodes (33): jsdom, oxlint, @pact-foundation/pact, @playwright/test, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node (+25 more)

### Community 4 - "environment"
Cohesion: 0.14
Nodes (14): KAFKA_ADVERTISED_LISTENERS, KAFKA_AUTO_CREATE_TOPICS_ENABLE, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS (+6 more)

### Community 6 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 7 - "spring"
Cohesion: 0.07
Nodes (28): name, password, url, username, health, web, include, probes (+20 more)

### Community 8 - "spring"
Cohesion: 0.08
Nodes (25): name, gateway, health, web, include, server, probes, issuer-uri (+17 more)

### Community 9 - "Section"
Cohesion: 0.15
Nodes (3): SeatRow, Section, Venue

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

### Community 14 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.16
Nodes (5): SecurityConfig, MessagingWiring, SecurityConfig, MessagingWiring, SecurityConfig

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "org.slf4j.Logger"
Cohesion: 0.08
Nodes (9): OutboxRelay, Row, OutboxRelayLoop, InvalidReferenceException, NotFoundException, ProblemAdvice, CatalogUnavailableException, RestCatalogClient (+1 more)

### Community 17 - "org.apache.kafka.clients.consumer.ConsumerRecord"
Cohesion: 0.05
Nodes (11): Task 4 – Relay, Inbox, KafkaOutboxPublisher, MessagingConfiguration, OutboxPublisher, PublishFailedException, KafkaErrorHandlingTest, KafkaOutboxPublisherTest (+3 more)

### Community 18 - "EventController.java"
Cohesion: 0.11
Nodes (4): EventSummary, PageResult, EventController, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "org.springframework.transaction.support.TransactionTemplate"
Cohesion: 0.13
Nodes (5): PaymentCompleter, PaymentReplyPublisher, PaymentService, OpenSaleService, SeatSnapshotService

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "PaymentMessages"
Cohesion: 0.21
Nodes (5): PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.23
Nodes (4): EventCatalogApplication, GatewayApplication, PaymentApplication, SeatInventoryApplication

### Community 27 - "payment/ArchitectureTest.java"
Cohesion: 0.19
Nodes (4): ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 28 - "HoldService"
Cohesion: 0.21
Nodes (7): OutboxPaymentReplyPublisher, PaymentCommandHandler, PaymentCommandListener, HoldService, OutboxSeatEventPublisher, SeatCommandHandler, SeatCommandListener

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".hold"
Cohesion: 0.07
Nodes (18): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, SeatSnapshot, Row, Section, ConfirmSweeperRaceTest (+10 more)

### Community 43 - "services"
Cohesion: 0.20
Nodes (9): name, image, mem_limit, ports, profiles, services, redis, volumes (+1 more)

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.67
Nodes (3): dev.ticketpool:messaging, dev.ticketpool:payment, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.24
Nodes (15): CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI, JAVA_OPTS, KAFKA_BOOTSTRAP_SERVERS (+7 more)

### Community 47 - "environment"
Cohesion: 0.12
Nodes (17): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+9 more)

### Community 48 - "gateway"
Cohesion: 0.22
Nodes (9): keycloak, seat-inventory, depends_on, mem_limit, ports, profiles, condition, condition (+1 more)

### Community 49 - "postgres"
Cohesion: 0.25
Nodes (8): POSTGRES_PASSWORD, environment, image, mem_limit, ports, profiles, volumes, postgres

### Community 50 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 51 - "healthcheck"
Cohesion: 0.25
Nodes (11): interval, retries, test, healthcheck, image, mem_limit, ports, profiles (+3 more)

### Community 52 - "seat-inventory"
Cohesion: 0.24
Nodes (11): context, dockerfile, build, build, build, build, mem_limit, ports (+3 more)

### Community 53 - "EnvelopeCodec"
Cohesion: 0.05
Nodes (16): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 3 – OutboxWriter và Inbox, Task 5b – DLT de bản ghi lớn và traceId, Envelope (+8 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 56 - "EventApiTest"
Cohesion: 0.15
Nodes (4): EventApiTest, EventServiceTest, IntegrationTest, QueryCountTest

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "events.ts"
Cohesion: 0.16
Nodes (9): ApiError, apiGet(), describeApiError(), texts, createEventsApi(), AUTH, pact, createInventoryApi() (+1 more)

### Community 60 - "App.tsx"
Cohesion: 0.14
Nodes (17): oidc-client-ts, App(), Protected(), Shell(), AuthProvider(), CallbackPage(), AuthContext, AuthState (+9 more)

### Community 61 - "Event"
Cohesion: 0.14
Nodes (8): CreateEventCommand, EventDetail, VenueRef, Event, EventStatus, DRAFT, PUBLISHED, CreateEventRequest

### Community 63 - "types.ts"
Cohesion: 0.16
Nodes (15): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, EventLayout, SeatSnapshot, seatKey(), ITEMS (+7 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.20
Nodes (8): event, json(), layout, removeUser, renderPage(), SeatsReply, Session(), stubApi()

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 66 - "InventoryException"
Cohesion: 0.10
Nodes (7): HoldAlreadyConfirmedException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException, SeatNotFoundException

### Community 67 - "EventDetailPage.tsx"
Cohesion: 0.26
Nodes (12): Task 9: UI seat status and polling, react, isUnauthorized(), SeatLegend(), AsyncState, useAsync(), Polled, Stored (+4 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 70 - "Cấu trúc file"
Cohesion: 0.08
Nodes (19): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+11 more)

### Community 71 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.18
Nodes (11): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 17: event-catalog heap cap, Task 3: surefire JVM timezone (+3 more)

### Community 72 - ".open"
Cohesion: 0.22
Nodes (4): Task 6: open sale, CatalogClient, Pact, OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "org.springframework.boot.test.context.TestConfiguration"
Cohesion: 0.29
Nodes (3): TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "duration"
Cohesion: 0.21
Nodes (4): PaymentDecision, Verdict, PaymentProperties, InventoryProperties

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "README.md"
Cohesion: 0.18
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 80 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.33
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 81 - "Resource baseline (phase 1)"
Cohesion: 0.33
Nodes (5): Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), Resource baseline (phase 1), seat-inventory memory (phase 3)

### Community 82 - "seat-inventory/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 83 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 84 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 85 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 86 - "PactVerificationTest.java"
Cohesion: 0.09
Nodes (4): Task 16: Pact, PactVerificationTest, CompleterSchedulerTest, PaymentIntegrationTest

### Community 87 - "SeatCommandKafkaTest"
Cohesion: 0.12
Nodes (5): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, PaymentCommandKafkaTest, SeatCommandKafkaTest

### Community 88 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.36
Nodes (4): Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Sau review đối kháng (2026-12-21), SeatKey

### Community 90 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 94 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 95 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 96 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 99 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.20
Nodes (9): ADR 0005: Phase 3 deviations from the plan, Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests, Task 8: image, compose, gateway route, verify, Tasks 10-11: demo fixture, e2e, CI (+1 more)

### Community 100 - "EventService"
Cohesion: 0.14
Nodes (4): EventService, EventRepository, SectionRepository, VenueRepository

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "EventListPage.tsx"
Cohesion: 0.24
Nodes (11): react-router, eventsApi, EventDetail, EventSummary, Page, RowLayout, SectionLayout, dateFormat (+3 more)

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.13
Nodes (15): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, Kết luận phase 4b-1 (2026-12-26), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt), Lệch so với kế hoạch ở Task 8 (đã sửa tại chỗ, thay đổi nhỏ nhất), Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test), Task 1 – Handler lỗi Kafka lên libs/messaging (+7 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "SeatEventPublisher"
Cohesion: 0.20
Nodes (5): SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED, SeatFact

### Community 109 - ".charge"
Cohesion: 0.33
Nodes (5): ChargeRequest, PaymentOutcome, Failed, Pending, PaymentConcurrencyTest

### Community 110 - "OpenSaleService"
Cohesion: 0.29
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 111 - "payment"
Cohesion: 0.33
Nodes (6): interval, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "CatalogLayout"
Cohesion: 0.60
Nodes (3): CatalogLayout, Row, Section

### Community 114 - "payment"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, payment

### Community 116 - "FakeCatalogClient"
Cohesion: 0.13
Nodes (8): Task 7: web layer, security, ArchUnit, Teeth evidence, FakeKeycloak, AcceptAnyToken, FakeCatalogConfig, FakeCatalogClient, JwtRoleWiringTest, KeycloakLikeTokens

### Community 117 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c) (+7 more)

### Community 118 - "ExpirySweeper"
Cohesion: 0.32
Nodes (3): CompleterScheduler, ExpirySweeper, SweeperScheduler

### Community 119 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 120 - ".layout"
Cohesion: 0.24
Nodes (3): EventLayout, RowLayout, SectionLayout

### Community 121 - ".truncate"
Cohesion: 0.27
Nodes (3): Degraded, Text, Bounded

### Community 122 - "PaymentFailure"
Cohesion: 0.20
Nodes (7): PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED, REFUND_REJECTED

### Community 123 - "HoldSeats"
Cohesion: 0.17
Nodes (13): 2. Định danh, Task 8 – Compose, chạy thật, đo bộ nhớ, Vị trí trong hệ thống, seat-inventory with Kafka (phase 4a), Messaging without lost or duplicated work, SeatMessages, ConfirmSeats, Failure (+5 more)

### Community 124 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.10
Nodes (26): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1) (+18 more)

### Community 125 - "TicketPool"
Cohesion: 0.25
Nodes (8): Architecture, Engineering practices, Limits and known gaps, Run it, Status, The interesting part: no double sale, TicketPool, Tiếng Việt

### Community 126 - "dependencies"
Cohesion: 0.33
Nodes (6): react-dom, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5

### Community 129 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 133 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 135 - "Kiến trúc TicketPool theo từng giai đoạn"
Cohesion: 0.50
Nodes (4): Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4b-1, Kiến trúc TicketPool theo từng giai đoạn

## Knowledge Gaps
- **30 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+25 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 668 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **31 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `EventDetailPage.tsx` to `ADR 0007 – Phase 4a deviations and measured results`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `SeatCommandKafkaTest` (e.g. with `Task 6 – Handler, listener, retry chặn, DLT` and `Task 5b – DLT de bản ghi lớn và traceId`) actually correct?**
  _`SeatCommandKafkaTest` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _30 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.13230769230769232 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `ADR 0007 – Phase 4a deviations and measured results` to `EventDetailPage.tsx`, `ADR 0005: Phase 3 deviations from the plan`?**
  _High betweenness centrality (0.058) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `ADR 0005: Phase 3 deviations from the plan` connect `ADR 0005: Phase 3 deviations from the plan` to `ADR 0007 – Phase 4a deviations and measured results`, `EventDetailPage.tsx`, `.open`, `FakeCatalogClient`?**
  _High betweenness centrality (0.038) - this node is a cross-community bridge._