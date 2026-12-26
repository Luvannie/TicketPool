# Graph Report - TicketPool  (2026-12-26)

## Corpus Check
- 246 files · ~121,385 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: (none) 8, .example 1, .toml 1)

## Summary
- 2125 nodes · 5006 edges · 137 communities (104 shown, 33 thin omitted)
- Extraction: 88% EXTRACTED · 12% INFERRED · 0% AMBIGUOUS · INFERRED: 601 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `df4a6f4a`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- seat-inventory
- package.json
- environment
- PactVerificationTest
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- org.springframework.context.annotation.Bean
- File structure
- ConfirmSweeperRaceTest.java
- PaymentDecision
- EventController.java
- compilerOptions
- org.springframework.transaction.support.TransactionTemplate
- CatalogClientPactTest.java
- compilerOptions
- File structure
- catalog/ArchitectureTest.java
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.boot.autoconfigure.SpringBootApplication
- InventoryException
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- Resource baseline (phase 1)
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
- redis
- README.md
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- keycloak
- healthcheck
- seat-inventory
- SeatCommandHandler
- verify-phase4a.sh
- .saveVenueWithLayout
- properties
- demo-inventory.sh
- events.ts
- App.tsx
- DegradingDeadLetterRecoverer.java
- PaymentConcurrencyTest.java
- types.ts
- EventDetailPage.test.tsx
- Event
- dev.ticketpool.messaging.Envelope
- EventDetailPage.tsx
- verify-phase3.sh
- reset-inventory.md
- Tự rà soát
- ADR 0003: Phase 2 deviations from the plan
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- File structure
- .newTemplate
- Giai đoạn 3: seat-inventory
- org.apache.kafka.clients.consumer.ConsumerRecord
- PaymentRepository
- properties
- Giai đoạn 1: nền tảng
- Giai đoạn 2: event-catalog và giao diện
- SeatMessages
- seat-inventory/src/main/resources/application.yaml
- consumer
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- spring
- dev.ticketpool.messaging.OutboxWriter
- SeatCommandKafkaTest
- org.slf4j.Logger
- .open
- scripts
- catalog/JwtRoleWiringTest.java
- inventory
- SeatRepository
- kafka
- jwt
- management
- instant
- EventService.java
- payment/src/main/resources/application.yaml
- RestCatalogClient.java
- consumer
- kafka
- ADR 0009 – Phase 4b-1 deviations and measured results
- spring
- FakeCatalogClient
- MessagingConfiguration
- .charge
- ADR 0005: Phase 3 deviations from the plan
- payment
- org.springframework.jdbc.core.simple.JdbcClient
- .publish
- org.springframework.context.annotation.Import
- TicketPool
- org.junit.jupiter.api.BeforeEach
- OutboxRelayTest
- uuid
- OutboxRelay
- PaymentFailure
- HoldStatus
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)
- SecurityTest
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- HoldRepository
- Cấu trúc file
- PaymentCompleterTest
- EventServiceTest.java
- SeatKey
- usePolling.ts
- ReplyPublisherTest
- Review fixes
- InvalidReferenceException
- NotFoundException
- MessagingSchemaDriftTest
- HoldNotFoundException

## God Nodes (most connected - your core abstractions)
1. `SeatCommandKafkaTest` - 32 edges
2. `SeatCommandHandlerTest` - 27 edges
3. `PaymentCommandKafkaTest` - 26 edges
4. `InventoryIntegrationTest` - 25 edges
5. `HoldServiceTest` - 25 edges
6. `HoldService` - 22 edges
7. `KafkaErrorHandlingTest` - 21 edges
8. `EventService` - 20 edges
9. `SeatCommandHandler` - 20 edges
10. `Event` - 20 edges

## Surprising Connections (you probably didn't know these)
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `8. Đưa phần dùng chung lên libs/messaging (4b-1)` --references--> `MessagingConfiguration`  [INFERRED]
  docs/adr/0008-phase4b-payment-and-booking-design.md → libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java
- `Chứng cứ và giới hạn (đo thật, ADR 0007)` --references--> `ConfirmSweeperRaceTest`  [INFERRED]
  docs/architecture/phase-4a-messaging.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/ConfirmSweeperRaceTest.java
- `Concurrency test timing (not a throughput measurement)` --references--> `HoldConcurrencyTest`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `The interesting part: no double sale` --references--> `HoldConcurrencyTest`  [INFERRED]
  README.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java

## Import Cycles
- None detected.

## Communities (137 total, 33 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.15
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "seat-inventory"
Cohesion: 0.17
Nodes (12): kafka, postgres, depends_on, condition, depends_on, condition, depends_on, mem_limit (+4 more)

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

### Community 14 - "org.springframework.context.annotation.Bean"
Cohesion: 0.06
Nodes (13): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest, TestcontainersConfig, SecurityConfig, CompleterScheduler, SecurityConfig, PaymentTopicsConfig (+5 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 17 - "PaymentDecision"
Cohesion: 0.11
Nodes (6): PaymentDecision, Verdict, PaymentProperties, PaymentDecisionTest, RandomGenerator, InventoryProperties

### Community 18 - "EventController.java"
Cohesion: 0.11
Nodes (4): EventSummary, PageResult, EventController, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "org.springframework.transaction.support.TransactionTemplate"
Cohesion: 0.18
Nodes (7): PaymentCompleter, PaymentReplyPublisher, ExpirySweeper, HoldService, OpenSaleService, SeatEventPublisher, SeatSnapshotService

### Community 21 - "CatalogClientPactTest.java"
Cohesion: 0.12
Nodes (5): CatalogClient, CatalogEventNotFoundException, ClientConfigAccess, ClientConfig, CatalogClientPactTest

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "catalog/ArchitectureTest.java"
Cohesion: 0.26
Nodes (4): ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.23
Nodes (4): EventCatalogApplication, GatewayApplication, PaymentApplication, SeatInventoryApplication

### Community 27 - "InventoryException"
Cohesion: 0.09
Nodes (7): HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException, SeatNotFoundException

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 32 - "Resource baseline (phase 1)"
Cohesion: 0.33
Nodes (5): Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), Resource baseline (phase 1), seat-inventory memory (phase 3)

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".hold"
Cohesion: 0.08
Nodes (16): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, SeatSnapshot, Row, Section, HoldConcurrencyTest (+8 more)

### Community 43 - "redis"
Cohesion: 0.40
Nodes (5): image, mem_limit, ports, profiles, redis

### Community 44 - "README.md"
Cohesion: 0.20
Nodes (4): Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4a, Kiến trúc TicketPool theo từng giai đoạn

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.67
Nodes (3): dev.ticketpool:messaging, dev.ticketpool:payment, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.22
Nodes (14): CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI, JAVA_OPTS, KAFKA_BOOTSTRAP_SERVERS (+6 more)

### Community 47 - "environment"
Cohesion: 0.20
Nodes (10): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+2 more)

### Community 48 - "gateway"
Cohesion: 0.18
Nodes (11): event-catalog, keycloak, seat-inventory, condition, depends_on, mem_limit, ports, profiles (+3 more)

### Community 49 - "postgres"
Cohesion: 0.25
Nodes (8): POSTGRES_PASSWORD, environment, image, mem_limit, ports, profiles, volumes, postgres

### Community 50 - "keycloak"
Cohesion: 0.17
Nodes (11): command, image, mem_limit, ports, profiles, volumes, name, services (+3 more)

### Community 51 - "healthcheck"
Cohesion: 0.25
Nodes (11): interval, retries, test, healthcheck, image, mem_limit, ports, profiles (+3 more)

### Community 52 - "seat-inventory"
Cohesion: 0.28
Nodes (9): context, dockerfile, build, mem_limit, ports, profiles, build, build (+1 more)

### Community 53 - "SeatCommandHandler"
Cohesion: 0.21
Nodes (5): MalformedMessageException, PaymentCommandHandler, PaymentCommandListener, SeatCommandHandler, SeatCommandListener

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 56 - ".saveVenueWithLayout"
Cohesion: 0.22
Nodes (3): EventServiceTest, IntegrationTest, QueryCountTest

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "events.ts"
Cohesion: 0.16
Nodes (8): ApiError, apiGet(), texts, createEventsApi(), AUTH, pact, createInventoryApi(), inventoryApi

### Community 60 - "App.tsx"
Cohesion: 0.14
Nodes (12): react-dom, react-router, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5, App() (+4 more)

### Community 61 - "DegradingDeadLetterRecoverer.java"
Cohesion: 0.14
Nodes (3): DegradingDeadLetterRecoverer, Degraded, Text

### Community 62 - "PaymentConcurrencyTest.java"
Cohesion: 0.28
Nodes (7): PaymentOutcome, Failed, Pending, Refunded, RefundFailed, Succeeded, PaymentService

### Community 63 - "types.ts"
Cohesion: 0.16
Nodes (16): EventDetail, EventLayout, EventSummary, Page, RowLayout, SeatSnapshot, SectionLayout, seatKey() (+8 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.14
Nodes (14): oidc-client-ts, AuthProvider(), AuthContext, AuthState, userManager, config, event, json() (+6 more)

### Community 65 - "Event"
Cohesion: 0.21
Nodes (4): RowLayout, SectionLayout, Event, Venue

### Community 66 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.07
Nodes (14): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 3 – OutboxWriter và Inbox, Envelope, EnvelopeCodecTest (+6 more)

### Community 67 - "EventDetailPage.tsx"
Cohesion: 0.21
Nodes (20): react, describeApiError(), isUnauthorized(), eventsApi, Protected(), useAuth(), SeatLegend(), countStatuses() (+12 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 70 - "Tự rà soát"
Cohesion: 0.20
Nodes (9): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Giai đoạn 4b-1 – payment service Implementation Plan, Tự rà soát (+1 more)

### Community 71 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.17
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 72 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c) (+7 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 77 - "PaymentRepository"
Cohesion: 0.16
Nodes (8): Payment, PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED, PaymentRepository

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 80 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.29
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 81 - "SeatMessages"
Cohesion: 0.23
Nodes (11): 2. Định danh, Task 8 – Compose, chạy thật, đo bộ nhớ, Vị trí trong hệ thống, seat-inventory with Kafka (phase 4a), Messaging without lost or duplicated work, SeatMessages, ConfirmSeats, Failure (+3 more)

### Community 82 - "seat-inventory/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 83 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 84 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.25
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 85 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 86 - "dev.ticketpool.messaging.OutboxWriter"
Cohesion: 0.17
Nodes (6): OutboxPaymentReplyPublisher, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher, SeatFact

### Community 87 - "SeatCommandKafkaTest"
Cohesion: 0.13
Nodes (5): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, PaymentCommandKafkaTest, SeatCommandKafkaTest

### Community 89 - ".open"
Cohesion: 0.22
Nodes (4): Task 6: open sale, CatalogClient, Pact, OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 90 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 91 - "catalog/JwtRoleWiringTest.java"
Cohesion: 0.06
Nodes (10): EventApiTest, JwtRoleWiringTest, FakeKeycloak, SecurityTest, CatalogLayout, Row, Section, InventoryApiTest (+2 more)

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

### Community 98 - "instant"
Cohesion: 0.14
Nodes (4): CreateEventCommand, EventDetail, VenueRef, CreateEventRequest

### Community 100 - "EventService.java"
Cohesion: 0.17
Nodes (4): EventService, EventRepository, SectionRepository, VenueRepository

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.22
Nodes (8): ADR 0009 – Phase 4b-1 deviations and measured results, Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test), Task 1 – Handler lỗi Kafka lên libs/messaging, Task 2 – Khung module payment, Task 3 – Miền thanh toán, Task 4 – Nửa trả lời và completer, Task 5 – Nửa nhận lệnh, Đo thêm và lệch so với kế hoạch (Task 0)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "FakeCatalogClient"
Cohesion: 0.27
Nodes (4): Task 7: web layer, security, ArchUnit, Teeth evidence, FakeCatalogConfig, FakeCatalogClient

### Community 108 - "MessagingConfiguration"
Cohesion: 0.16
Nodes (3): KafkaOutboxPublisher, OutboxPublisher, PublishFailedException

### Community 110 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.20
Nodes (9): ADR 0005: Phase 3 deviations from the plan, Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests, Task 8: image, compose, gateway route, verify, Tasks 10-11: demo fixture, e2e, CI (+1 more)

### Community 111 - "payment"
Cohesion: 0.33
Nodes (6): interval, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "org.springframework.jdbc.core.simple.JdbcClient"
Cohesion: 0.17
Nodes (4): EnvelopeCodec, Inbox, MessagingConfiguration, OutboxWriter

### Community 113 - ".publish"
Cohesion: 0.13
Nodes (7): Bounded, PaymentMessages, ChargePayment, Failure, PaymentRefundedReply, PaymentSucceededReply, RefundPayment

### Community 115 - "TicketPool"
Cohesion: 0.25
Nodes (8): Architecture, Engineering practices, Limits and known gaps, Run it, Status, The interesting part: no double sale, TicketPool, Tiếng Việt

### Community 117 - "OutboxRelayTest"
Cohesion: 0.31
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 119 - "OutboxRelay"
Cohesion: 0.26
Nodes (3): OutboxRelay, Row, OutboxRelayLoop

### Community 120 - "PaymentFailure"
Cohesion: 0.22
Nodes (7): PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED, REFUND_REJECTED

### Community 121 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 122 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 124 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.17
Nodes (11): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1) (+3 more)

### Community 126 - "Cấu trúc file"
Cohesion: 0.22
Nodes (9): Cấu trúc file, Task 0: Chuẩn bị và ADR 0009, Task 2: Khung module payment, Task 3: Miền thanh toán: quyết định, repository, service, Task 4: Nửa trả lời của messaging và PaymentCompleter, Task 5: Nửa nhận lệnh: handler, listener, test Kafka thật, Task 6: Đóng gói: Dockerfile, compose, workflow, Task 7: verify-phase4b1.sh và đo bộ nhớ (+1 more)

### Community 128 - "EventServiceTest.java"
Cohesion: 0.31
Nodes (4): EventLayout, EventStatus, DRAFT, PUBLISHED

### Community 129 - "SeatKey"
Cohesion: 0.36
Nodes (4): Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Sau review đối kháng (2026-12-21), SeatKey

### Community 130 - "usePolling.ts"
Cohesion: 0.47
Nodes (4): Task 9: UI seat status and polling, Polled, Stored, usePolling()

### Community 132 - "Review fixes"
Cohesion: 0.50
Nodes (4): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes

## Knowledge Gaps
- **30 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+25 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 643 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **33 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `usePolling.ts` to `SeatKey`, `EventDetailPage.tsx`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Are the 2 inferred relationships involving `SeatCommandKafkaTest` (e.g. with `Task 6 – Handler, listener, retry chặn, DLT` and `Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging`) actually correct?**
  _`SeatCommandKafkaTest` has 2 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _30 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `SeatKey` to `usePolling.ts`, `ADR 0005: Phase 3 deviations from the plan`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._
- **Should `package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.06951219512195123 - nodes in this community are weakly interconnected._
- **Why does `ADR 0003: Phase 2 deviations from the plan` connect `ADR 0003: Phase 2 deviations from the plan` to `Review fixes`, `README.md`, `org.springframework.context.annotation.Bean`?**
  _High betweenness centrality (0.036) - this node is a cross-community bridge._