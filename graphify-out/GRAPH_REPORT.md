# Graph Report - TicketPool  (2026-12-27)

## Corpus Check
- 252 files · ~148,986 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 12 file(s) not represented in the graph (top: (none) 9, .example 1, .toml 1)

## Summary
- 2310 nodes · 5496 edges · 144 communities (106 shown, 38 thin omitted)
- Extraction: 87% EXTRACTED · 13% INFERRED · 0% AMBIGUOUS · INFERRED: 701 edges (avg confidence: 0.87)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `c2bd458f`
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
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- catalog/config/SecurityConfig.java
- File structure
- DegradingDeadLetterRecoverer.java
- KafkaErrorHandlingTest
- EventController.java
- compilerOptions
- ExpirySweeper
- org.slf4j.Logger
- compilerOptions
- File structure
- PaymentMessages
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.boot.autoconfigure.SpringBootApplication
- PaymentCommandHandlerTest
- SeatCommandHandlerTest.java
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- PaymentFailure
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
- RefundFailed
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- seat-inventory
- SeatCommandHandlerTest.java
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
- PaymentCompleterIsolationTest
- EventDetailPage.tsx
- verify-phase3.sh
- reset-inventory.md
- Cấu trúc file
- ADR 0003: Phase 2 deviations from the plan
- JwtRoleWiringTest
- File structure
- EnvelopeCodec
- Giai đoạn 3: seat-inventory
- EnvelopeCodec
- PaymentRepository
- properties
- OpenSaleServiceTest.java
- README.md
- Resource baseline (phase 1)
- seat-inventory/src/main/resources/application.yaml
- consumer
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- spring
- PactVerificationTest
- SeatCommandKafkaTest
- ADR 0007 – Phase 4a deviations and measured results
- SeatRepository
- scripts
- catalog/JwtRoleWiringTest.java
- inventory
- org.junit.jupiter.api.BeforeEach
- kafka
- jwt
- management
- InventoryApiTest
- payment/ArchitectureTest.java
- EventService
- payment/src/main/resources/application.yaml
- EventListPage.tsx
- consumer
- kafka
- ADR 0009 – Phase 4b-1 deviations and measured results
- spring
- Giai đoạn 4b-2 – booking service Implementation Plan
- .write
- .charge
- org.springframework.transaction.support.TransactionTemplate
- payment
- payment
- CatalogClientPactTest.java
- FakeCatalogClient
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- uuid
- .open
- SeatEventPublisher
- dev.ticketpool.messaging.Envelope
- org.springframework.boot.test.context.TestConfiguration
- Task 7a: Message Pact – booking đọc trả lời của seat-inventory và payment (L, PR B)
- org.springframework.context.annotation.Bean
- TicketPool
- dependencies
- PaymentCompleterTest
- JwtRoleWiringTest
- PaymentStatus
- CatalogClientPactTest.java
- gateway/SecurityConfig.java
- PaymentMessages.java
- PaymentCompleter
- ConfirmSweeperRaceTest.java
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- .layout
- Giai đoạn 2: event-catalog và giao diện
- Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)
- HoldStatus
- RealmRoleConverterTest
- Text

## God Nodes (most connected - your core abstractions)
1. `SeatCommandKafkaTest` - 34 edges
2. `KafkaErrorHandlingTest` - 33 edges
3. `PaymentCommandKafkaTest` - 32 edges
4. `SeatCommandHandlerTest` - 28 edges
5. `InventoryIntegrationTest` - 26 edges
6. `HoldServiceTest` - 25 edges
7. `PaymentCompleterIsolationTest` - 23 edges
8. `HoldService` - 22 edges
9. `PaymentRepository` - 21 edges
10. `EventService` - 20 edges

## Surprising Connections (you probably didn't know these)
- `Task 3: BookingRepository, LockedBooking và cổng outbox duy nhất (L, PR A)` --references--> `PaymentIntegrationTest`  [INFERRED]
  docs/superpowers/plans/2026-12-26-phase4b2-booking.md → services/payment/src/test/java/dev/ticketpool/payment/PaymentIntegrationTest.java
- `Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010)` --references--> `RefundFailed`  [INFERRED]
  docs/superpowers/plans/2026-12-26-phase4b2-booking.md → services/payment/src/main/java/dev/ticketpool/payment/app/PaymentOutcome.java
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `Giới hạn đã biết` --references--> `ChargePayment`  [INFERRED]
  docs/architecture/phase-4b1-payment.md → services/payment/src/main/java/dev/ticketpool/payment/messaging/PaymentMessages.java
- `payment (phase 4b-1)` --references--> `RefundPayment`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/payment/src/main/java/dev/ticketpool/payment/messaging/PaymentMessages.java

## Import Cycles
- None detected.

## Communities (144 total, 38 thin omitted)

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

### Community 14 - "catalog/config/SecurityConfig.java"
Cohesion: 0.18
Nodes (3): SecurityConfig, SecurityConfig, SecurityConfig

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 17 - "KafkaErrorHandlingTest"
Cohesion: 0.08
Nodes (11): Task 4 – Relay, 8. Đưa phần dùng chung lên libs/messaging (4b-1), KafkaOutboxPublisher, MessagingConfiguration, OutboxPublisher, PublishFailedException, KafkaErrorHandlingTest, KafkaOutboxPublisherTest (+3 more)

### Community 18 - "EventController.java"
Cohesion: 0.09
Nodes (7): CreateEventCommand, EventDetail, EventSummary, PageResult, CreateEventRequest, EventController, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 21 - "org.slf4j.Logger"
Cohesion: 0.17
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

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

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 32 - "PaymentFailure"
Cohesion: 0.09
Nodes (12): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+4 more)

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".hold"
Cohesion: 0.07
Nodes (18): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, HoldService, SeatSnapshot, Row, Section (+10 more)

### Community 43 - "services"
Cohesion: 0.20
Nodes (9): name, image, mem_limit, ports, profiles, services, redis, volumes (+1 more)

### Community 44 - "RefundFailed"
Cohesion: 0.22
Nodes (10): 4. payment (4b-1), Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ, Một lệnh Charge đi qua hệ thống, Vòng đời một dòng payment (+2 more)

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

### Community 53 - "SeatCommandHandlerTest.java"
Cohesion: 0.21
Nodes (5): OutboxPaymentReplyPublisher, PaymentCommandHandler, PaymentCommandListener, SeatCommandHandler, SeatCommandListener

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
Nodes (17): oidc-client-ts, App(), Protected(), Shell(), AuthProvider(), CallbackPage(), AuthContext, AuthState (+9 more)

### Community 61 - "Event"
Cohesion: 0.13
Nodes (6): VenueRef, Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 62 - "PaymentOutcome"
Cohesion: 0.47
Nodes (3): Refunded, Succeeded, ReplyPublisherTest

### Community 63 - "types.ts"
Cohesion: 0.16
Nodes (15): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, EventLayout, SeatSnapshot, seatKey(), ITEMS (+7 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.20
Nodes (8): event, json(), layout, removeUser, renderPage(), SeatsReply, Session(), stubApi()

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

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
Cohesion: 0.17
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 72 - "JwtRoleWiringTest"
Cohesion: 0.29
Nodes (5): CatalogLayout, Row, Section, JwtRoleWiringTest, KeycloakLikeTokens

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "EnvelopeCodec"
Cohesion: 0.17
Nodes (3): EnvelopeCodec, Inbox, OutboxWriter

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "EnvelopeCodec"
Cohesion: 0.20
Nodes (4): Envelope, EnvelopeCodecTest, Money, Sample

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "OpenSaleServiceTest.java"
Cohesion: 0.09
Nodes (7): CatalogUnavailableException, HoldAlreadyConfirmedException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException

### Community 80 - "README.md"
Cohesion: 0.09
Nodes (12): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định, Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu (+4 more)

### Community 81 - "Resource baseline (phase 1)"
Cohesion: 0.25
Nodes (7): Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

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
Cohesion: 0.11
Nodes (9): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch), Spike C – sự kiện từ repo và stack, Sự kiện khác (từ đọc code, ngoài spike), Verified facts (đọc trước khi làm), KafkaTestSupport, PaymentCommandKafkaTest (+1 more)

### Community 88 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.22
Nodes (8): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 3 – OutboxWriter và Inbox, Task 8 – Compose, chạy thật, đo bộ nhớ, InboxTest

### Community 89 - "SeatRepository"
Cohesion: 0.05
Nodes (20): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+12 more)

### Community 90 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.13
Nodes (5): MessagingWiring, CompleterSchedulerTest, MessagingSchemaDriftTest, PaymentIntegrationTest, MessagingWiring

### Community 94 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 95 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 96 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 98 - "InventoryApiTest"
Cohesion: 0.22
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), FakeKeycloak, InventoryApiTest

### Community 99 - "payment/ArchitectureTest.java"
Cohesion: 0.19
Nodes (4): ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 100 - "EventService"
Cohesion: 0.17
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
Cohesion: 0.08
Nodes (24): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate (+16 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.12
Nodes (15): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quy ước cho mọi task (+7 more)

### Community 109 - ".charge"
Cohesion: 0.27
Nodes (8): Vì sao đúng một lần và vì sao không tính tiền hai lần, ChargeRequest, Payment, PaymentOutcome, Failed, Pending, PaymentService, PaymentConcurrencyTest

### Community 110 - "org.springframework.transaction.support.TransactionTemplate"
Cohesion: 0.18
Nodes (4): Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), OutboxRelay, Row, OutboxRelayLoop

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 114 - "payment"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, payment

### Community 115 - "CatalogClientPactTest.java"
Cohesion: 0.19
Nodes (4): CatalogClient, ClientConfigAccess, ClientConfig, CatalogClientPactTest

### Community 116 - "FakeCatalogClient"
Cohesion: 0.21
Nodes (3): RestCatalogClient, FakeCatalogConfig, FakeCatalogClient

### Community 117 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.14
Nodes (14): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3. seat-inventory, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c) (+6 more)

### Community 119 - ".open"
Cohesion: 0.25
Nodes (3): OpenSaleResult, OpenSaleService, OpenSaleServiceTest

### Community 120 - "SeatEventPublisher"
Cohesion: 0.20
Nodes (7): SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher, SeatFact, SeatReleasedFact

### Community 122 - "org.springframework.boot.test.context.TestConfiguration"
Cohesion: 0.29
Nodes (3): TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

### Community 123 - "Task 7a: Message Pact – booking đọc trả lời của seat-inventory và payment (L, PR B)"
Cohesion: 0.22
Nodes (19): 3.3 Sự kiện ghế (cho realtime), 3. Quyết định mở của ADR 0006, Vị trí trong hệ thống, Task 2: Saga là hàm thuần và bảng mọi cặp (M, PR A), Task 4: Nhận trả lời – listener, handler, topic, sự kiện cuối (L, PR A), Task 5: REST – tạo, đọc, hủy (L, PR A), Task 6: Job hạn, cô lập dòng lỗi và các đường SIMULATED (L, PR A), Task 7a: Message Pact – booking đọc trả lời của seat-inventory và payment (L, PR B) (+11 more)

### Community 125 - "TicketPool"
Cohesion: 0.25
Nodes (8): Architecture, Engineering practices, Limits and known gaps, Run it, Status, The interesting part: no double sale, TicketPool, Tiếng Việt

### Community 126 - "dependencies"
Cohesion: 0.33
Nodes (6): react-dom, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5

### Community 129 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 133 - "PaymentCompleter"
Cohesion: 0.24
Nodes (4): PaymentCompleter, PaymentReplyPublisher, CompleterScheduler, SweeperScheduler

### Community 135 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.22
Nodes (9): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 9. Kiểm chứng, ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết), Errata 4b-1 (+1 more)

### Community 137 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.29
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 138 - "Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)"
Cohesion: 0.29
Nodes (7): Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), REST (from-ADR 0006 mục 5 và ADR 0008 mục 3, 5; đường dẫn theo E1), Saga: đầu vào, trạng thái, bảng mong đợi (from-ADR 0008 mục 5; dạng dữ liệu test là plan), Schema `V1__booking.sql` (plan; từ ADR 0008 mục 5, thêm cột ghi ở E4 và E20), Sổ Errata 4b-2 (chỗ ADR 0008 hở hoặc cần chốt; Task 10 chép vào ADR 0008 và ADR 0010 sau khi đối chiếu với mã)

### Community 139 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

## Knowledge Gaps
- **30 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+25 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 693 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **38 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `EventDetailPage.tsx` to `SeatRepository`?**
  _High betweenness centrality (0.066) - this node is a cross-community bridge._
- **Are the 3 inferred relationships involving `SeatCommandKafkaTest` (e.g. with `Task 6 – Handler, listener, retry chặn, DLT` and `Task 5b – DLT de bản ghi lớn và traceId`) actually correct?**
  _`SeatCommandKafkaTest` has 3 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _30 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `SeatRepository` to `EventDetailPage.tsx`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `ADR 0005: Phase 3 deviations from the plan` connect `SeatRepository` to `EventDetailPage.tsx`?**
  _High betweenness centrality (0.035) - this node is a cross-community bridge._