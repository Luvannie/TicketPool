# Graph Report - TicketPool  (2026-12-26)

## Corpus Check
- 251 files · ~133,348 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 11 file(s) not represented in the graph (top: (none) 9, .example 1, .toml 1)

## Summary
- 2266 nodes · 5400 edges · 135 communities (101 shown, 34 thin omitted)
- Extraction: 88% EXTRACTED · 12% INFERRED · 0% AMBIGUOUS · INFERRED: 648 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `682881bb`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- package.json
- environment
- management
- spring
- spring
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- org.springframework.context.annotation.Bean
- File structure
- org.slf4j.Logger
- KafkaErrorHandlingTest
- EventController.java
- compilerOptions
- org.springframework.transaction.support.TransactionTemplate
- compilerOptions
- File structure
- PaymentMessages
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.boot.autoconfigure.SpringBootApplication
- payment/ArchitectureTest.java
- MessagingSchemaDriftTest
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- PaymentDecision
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
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- seat-inventory
- org.slf4j.Logger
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
- usePolling.ts
- verify-phase3.sh
- reset-inventory.md
- Tự rà soát
- ADR 0003: Phase 2 deviations from the plan
- CatalogClientPactTest.java
- File structure
- PaymentCompleterIsolationTest
- Giai đoạn 3: seat-inventory
- EnvelopeCodec
- PaymentRepository
- properties
- README.md
- Giai đoạn 2: event-catalog và giao diện
- Resource baseline (phase 1)
- seat-inventory/src/main/resources/application.yaml
- consumer
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- spring
- PactVerificationTest
- SeatCommandKafkaTest
- ADR 0007 – Phase 4a deviations and measured results
- scripts
- inventory
- SeatRepository
- kafka
- jwt
- management
- SeatCommandHandlerTest.java
- ADR 0005: Phase 3 deviations from the plan
- EventService
- payment/src/main/resources/application.yaml
- EventListPage.tsx
- consumer
- kafka
- ADR 0009 – Phase 4b-1 deviations and measured results
- spring
- .create
- .write
- .charge
- PaymentFailure
- payment
- ADR 0007 – Phase 4a deviations and measured results
- payment
- FakeCatalogClient
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- Section
- SecurityTest
- HoldRepository
- HoldSeats
- Giai đoạn 4b-1: payment service
- TicketPool
- react
- PaymentCompleterTest
- JwtRoleWiringTest
- PaymentStatus
- Cấu trúc file
- org.springframework.context.annotation.Import
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)
- RandomGenerator

## God Nodes (most connected - your core abstractions)
1. `SeatCommandKafkaTest` - 34 edges
2. `KafkaErrorHandlingTest` - 32 edges
3. `PaymentCommandKafkaTest` - 32 edges
4. `SeatCommandHandlerTest` - 27 edges
5. `InventoryIntegrationTest` - 25 edges
6. `HoldServiceTest` - 25 edges
7. `HoldService` - 22 edges
8. `PaymentRepository` - 21 edges
9. `PaymentCompleterIsolationTest` - 21 edges
10. `EventService` - 20 edges

## Surprising Connections (you probably didn't know these)
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `Chứng cứ và giới hạn (đo thật, ADR 0007)` --references--> `ConfirmSweeperRaceTest`  [INFERRED]
  docs/architecture/phase-4a-messaging.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/ConfirmSweeperRaceTest.java
- `Concurrency test timing (not a throughput measurement)` --references--> `HoldConcurrencyTest`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `The interesting part: no double sale` --references--> `HoldConcurrencyTest`  [INFERRED]
  README.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `Task 2: Khung module payment` --references--> `SecurityTest`  [INFERRED]
  docs/superpowers/plans/2026-12-22-phase4b1-payment.md → services/gateway/src/test/java/dev/ticketpool/gateway/SecurityTest.java

## Import Cycles
- None detected.

## Communities (135 total, 34 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.14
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

### Community 16 - "org.slf4j.Logger"
Cohesion: 0.07
Nodes (7): DegradingDeadLetterRecoverer, Degraded, InvalidReferenceException, NotFoundException, ProblemAdvice, RestCatalogClient, ProblemAdvice

### Community 17 - "KafkaErrorHandlingTest"
Cohesion: 0.06
Nodes (16): Task 4 – Relay, 8. Đưa phần dùng chung lên libs/messaging (4b-1), Inbox, KafkaOutboxPublisher, MessagingConfiguration, OutboxPublisher, PublishFailedException, OutboxRelay (+8 more)

### Community 18 - "EventController.java"
Cohesion: 0.12
Nodes (5): EventService, EventSummary, PageResult, EventController, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "PaymentMessages"
Cohesion: 0.12
Nodes (6): Bounded, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.23
Nodes (4): EventCatalogApplication, GatewayApplication, PaymentApplication, SeatInventoryApplication

### Community 27 - "payment/ArchitectureTest.java"
Cohesion: 0.10
Nodes (6): LenientTextDeserializer, Text, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 32 - "PaymentDecision"
Cohesion: 0.22
Nodes (3): PaymentDecision, PaymentProperties, PaymentDecisionTest

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".hold"
Cohesion: 0.06
Nodes (24): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, SecurityTest, Hold, HoldService, HoldStatus, ACTIVE (+16 more)

### Community 43 - "services"
Cohesion: 0.20
Nodes (9): name, image, mem_limit, ports, profiles, services, redis, volumes (+1 more)

### Community 44 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.15
Nodes (15): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 9. Kiểm chứng (+7 more)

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

### Community 53 - "org.slf4j.Logger"
Cohesion: 0.08
Nodes (12): OutboxPaymentReplyPublisher, PaymentCommandHandler, PaymentCommandListener, PaymentCommandHandlerTest, SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED (+4 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 56 - "EventApiTest"
Cohesion: 0.17
Nodes (4): EventApiTest, EventServiceTest, IntegrationTest, QueryCountTest

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "events.ts"
Cohesion: 0.16
Nodes (9): ApiError, apiGet(), describeApiError(), texts, createEventsApi(), AUTH, pact, createInventoryApi() (+1 more)

### Community 60 - "App.tsx"
Cohesion: 0.14
Nodes (16): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, App(), Protected(), Shell(), AuthProvider() (+8 more)

### Community 61 - "Event"
Cohesion: 0.16
Nodes (5): Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 62 - "PaymentOutcome"
Cohesion: 0.47
Nodes (3): Refunded, Succeeded, ReplyPublisherTest

### Community 63 - "types.ts"
Cohesion: 0.19
Nodes (17): isUnauthorized(), EventLayout, SeatSnapshot, seatKey(), ITEMS, SeatLegend(), SeatMap(), layout (+9 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.20
Nodes (8): event, json(), layout, removeUser, renderPage(), SeatsReply, Session(), stubApi()

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 66 - "InventoryException"
Cohesion: 0.07
Nodes (10): CatalogUnavailableException, EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException (+2 more)

### Community 67 - "usePolling.ts"
Cohesion: 0.60
Nodes (3): Polled, Stored, usePolling()

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 70 - "Tự rà soát"
Cohesion: 0.20
Nodes (9): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Giai đoạn 4b-1 – payment service Implementation Plan, Tự rà soát (+1 more)

### Community 71 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.17
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 72 - "CatalogClientPactTest.java"
Cohesion: 0.07
Nodes (13): CatalogClient, CatalogEventNotFoundException, CatalogLayout, Row, Section, InventoryProperties, OpenSaleResult, OpenSaleService (+5 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "EnvelopeCodec"
Cohesion: 0.18
Nodes (6): Task 2 – Khung libs/messaging, đóng gói, envelope, Envelope, EnvelopeCodec, EnvelopeCodecTest, Money, Sample

### Community 77 - "PaymentRepository"
Cohesion: 0.18
Nodes (3): PaymentCompleter, PaymentReplyPublisher, PaymentRepository

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "README.md"
Cohesion: 0.12
Nodes (9): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu, Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4b-1 (+1 more)

### Community 80 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.29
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
Cohesion: 0.25
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 85 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 87 - "SeatCommandKafkaTest"
Cohesion: 0.12
Nodes (5): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, PaymentCommandKafkaTest, SeatCommandKafkaTest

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
Cohesion: 0.15
Nodes (13): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+5 more)

### Community 100 - "EventService"
Cohesion: 0.14
Nodes (3): EventRepository, SectionRepository, VenueRepository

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

### Community 107 - ".create"
Cohesion: 0.24
Nodes (4): CreateEventCommand, EventDetail, VenueRef, CreateEventRequest

### Community 109 - ".charge"
Cohesion: 0.30
Nodes (7): ChargeRequest, Payment, PaymentOutcome, Failed, Pending, PaymentService, PaymentConcurrencyTest

### Community 110 - "PaymentFailure"
Cohesion: 0.17
Nodes (8): Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED, REFUND_REJECTED

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.24
Nodes (6): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Sau review đối kháng (2026-12-21), Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, SeatKey

### Community 114 - "payment"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, payment

### Community 116 - "FakeCatalogClient"
Cohesion: 0.17
Nodes (6): Task 7: web layer, security, ArchUnit, Teeth evidence, FakeCatalogConfig, FakeCatalogClient, JwtRoleWiringTest, KeycloakLikeTokens

### Community 117 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c) (+7 more)

### Community 120 - "Section"
Cohesion: 0.15
Nodes (5): EventLayout, RowLayout, SectionLayout, SeatRow, Section

### Community 123 - "HoldSeats"
Cohesion: 0.19
Nodes (13): 2. Định danh, Task 8 – Compose, chạy thật, đo bộ nhớ, Vị trí trong hệ thống, seat-inventory with Kafka (phase 4a), Messaging without lost or duplicated work, SeatMessages, ConfirmSeats, Failure (+5 more)

### Community 124 - "Giai đoạn 4b-1: payment service"
Cohesion: 0.22
Nodes (10): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ, Một lệnh Charge đi qua hệ thống, Vì sao đúng một lần và vì sao không tính tiền hai lần, Vòng đời một dòng payment (+2 more)

### Community 125 - "TicketPool"
Cohesion: 0.25
Nodes (8): Architecture, Engineering practices, Limits and known gaps, Run it, Status, The interesting part: no double sale, TicketPool, Tiếng Việt

### Community 126 - "react"
Cohesion: 0.17
Nodes (13): oidc-client-ts, react, react-dom, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5 (+5 more)

### Community 129 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 130 - "Cấu trúc file"
Cohesion: 0.22
Nodes (9): Cấu trúc file, Task 0: Chuẩn bị và ADR 0009, Task 2: Khung module payment, Task 3: Miền thanh toán: quyết định, repository, service, Task 4: Nửa trả lời của messaging và PaymentCompleter, Task 5: Nửa nhận lệnh: handler, listener, test Kafka thật, Task 6: Đóng gói: Dockerfile, compose, workflow, Task 7: verify-phase4b1.sh và đo bộ nhớ (+1 more)

### Community 131 - "org.springframework.context.annotation.Import"
Cohesion: 0.31
Nodes (4): MessagingWiring, CompleterSchedulerTest, PaymentIntegrationTest, MessagingWiring

### Community 133 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

## Knowledge Gaps
- **30 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+25 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 670 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **34 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `usePolling.ts` to `ADR 0005: Phase 3 deviations from the plan`, `types.ts`?**
  _High betweenness centrality (0.081) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `SeatCommandKafkaTest` (e.g. with `Task 6 – Handler, listener, retry chặn, DLT` and `Task 5b – DLT de bản ghi lớn và traceId`) actually correct?**
  _`SeatCommandKafkaTest` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _30 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `ADR 0005: Phase 3 deviations from the plan` to `ADR 0007 – Phase 4a deviations and measured results`, `usePolling.ts`?**
  _High betweenness centrality (0.071) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `ADR 0005: Phase 3 deviations from the plan` connect `ADR 0005: Phase 3 deviations from the plan` to `FakeCatalogClient`, `README.md`?**
  _High betweenness centrality (0.045) - this node is a cross-community bridge._