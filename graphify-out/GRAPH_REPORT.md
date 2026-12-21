# Graph Report - TicketPool  (2026-12-21)

## Corpus Check
- 203 files · ~84,645 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 10 file(s) not represented in the graph (top: (none) 8, .example 1, .toml 1)

## Summary
- 1713 nodes · 3798 edges · 102 communities (81 shown, 21 thin omitted)
- Extraction: 87% EXTRACTED · 13% INFERRED · 0% AMBIGUOUS · INFERRED: 492 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `f842b633`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- .write
- with
- seat-inventory
- package.json
- environment
- PactVerificationTest.java
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- EnvelopeCodec
- File structure
- uuid
- SeatCommandKafkaTest.java
- EventController.java
- compilerOptions
- HoldConcurrencyTest.java
- org.springframework.context.annotation.Bean
- compilerOptions
- File structure
- catalog/ArchitectureTest.java
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.boot.autoconfigure.SpringBootApplication
- HoldServiceTest.java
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
- EventApiTest
- verify-phase4a.sh
- EventService
- Event
- properties
- demo-inventory.sh
- events.ts
- App.tsx
- InventoryApiTest
- types.ts
- EventDetailPage.test.tsx
- SeatRepository
- HoldService
- EventDetailPage.tsx
- verify-phase3.sh
- reset-inventory.md
- ADR 0003: Phase 2 deviations from the plan
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- File structure
- .write
- Giai đoạn 3: seat-inventory
- EventServiceTest
- OutboxRelayTest
- HoldRepository
- Giai đoạn 1: nền tảng
- Giai đoạn 2: event-catalog và giao diện
- TicketPool
- seat-inventory/src/main/resources/application.yaml
- consumer
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- spring
- .open
- SeatKey
- usePolling.ts
- org.springframework.kafka.core.KafkaTemplate
- scripts
- FakeCatalogClient
- inventory
- CatalogClientPactTest
- kafka
- jwt
- Review fixes
- ADR 0005: Phase 3 deviations from the plan
- org.springframework.jdbc.core.simple.JdbcClient
- JwtRoleWiringTest
- HoldSeats
- HoldStatus

## God Nodes (most connected - your core abstractions)
1. `SeatCommandKafkaTest` - 29 edges
2. `SeatCommandHandlerTest` - 27 edges
3. `InventoryIntegrationTest` - 25 edges
4. `HoldServiceTest` - 25 edges
5. `HoldService` - 24 edges
6. `EventService` - 20 edges
7. `SeatCommandHandler` - 20 edges
8. `Event` - 20 edges
9. `EventApiTest` - 19 edges
10. `File structure` - 19 edges

## Surprising Connections (you probably didn't know these)
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `seat-inventory with Kafka (phase 4a)` --references--> `ReleaseSeats`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/SeatMessages.java
- `Chứng cứ và giới hạn (đo thật, ADR 0007)` --references--> `ConfirmSweeperRaceTest`  [INFERRED]
  docs/architecture/phase-4a-messaging.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/ConfirmSweeperRaceTest.java
- `Concurrency test timing (not a throughput measurement)` --references--> `HoldConcurrencyTest`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `The interesting part: no double sale` --references--> `HoldConcurrencyTest`  [INFERRED]
  README.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java

## Import Cycles
- None detected.

## Communities (102 total, 21 thin omitted)

### Community 0 - ".write"
Cohesion: 0.17
Nodes (6): OutboxWriterTest, ReleaseReason, EXPIRED, RELEASED, SeatFact, SeatReleasedFact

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

### Community 5 - "PactVerificationTest.java"
Cohesion: 0.08
Nodes (3): PactVerificationTest, SecurityTest, MessagingWiring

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

### Community 14 - "EnvelopeCodec"
Cohesion: 0.21
Nodes (4): Envelope, EnvelopeCodec, EnvelopeCodecTest, Sample

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 17 - "SeatCommandKafkaTest.java"
Cohesion: 0.11
Nodes (4): Task 6 – Handler, listener, retry chặn, DLT, TestInfra, KafkaTestSupport, SeatCommandKafkaTest

### Community 18 - "EventController.java"
Cohesion: 0.11
Nodes (4): EventSummary, PageResult, EventController, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 21 - "org.springframework.context.annotation.Bean"
Cohesion: 0.07
Nodes (10): Task 4: FACTOR_BEARER authority, MalformedMessageException, SecurityConfig, RealmRoleConverterTest, TestcontainersConfig, SecurityConfig, SecurityConfig, KafkaErrorHandlingConfig (+2 more)

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "catalog/ArchitectureTest.java"
Cohesion: 0.30
Nodes (3): ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.26
Nodes (3): EventCatalogApplication, GatewayApplication, SeatInventoryApplication

### Community 27 - "HoldServiceTest.java"
Cohesion: 0.11
Nodes (7): HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException, SeatNotFoundException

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
Cohesion: 0.29
Nodes (6): Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".hold"
Cohesion: 0.08
Nodes (17): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, SeatSnapshot, Row, Section, ConfirmSweeperRaceTest (+9 more)

### Community 43 - "redis"
Cohesion: 0.40
Nodes (5): image, mem_limit, ports, profiles, redis

### Community 44 - "README.md"
Cohesion: 0.15
Nodes (7): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định, Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4a, Kiến trúc TicketPool theo từng giai đoạn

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

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "EventService"
Cohesion: 0.15
Nodes (6): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 56 - "Event"
Cohesion: 0.13
Nodes (7): RowLayout, SectionLayout, Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "events.ts"
Cohesion: 0.16
Nodes (8): ApiError, apiGet(), texts, createEventsApi(), AUTH, pact, createInventoryApi(), inventoryApi

### Community 60 - "App.tsx"
Cohesion: 0.14
Nodes (12): react-dom, react-router, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5, App() (+4 more)

### Community 61 - "InventoryApiTest"
Cohesion: 0.13
Nodes (6): JwtRoleWiringTest, FakeKeycloak, CatalogLayout, Row, Section, InventoryApiTest

### Community 63 - "types.ts"
Cohesion: 0.16
Nodes (16): EventDetail, EventLayout, EventSummary, Page, RowLayout, SeatSnapshot, SectionLayout, seatKey() (+8 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.14
Nodes (14): oidc-client-ts, AuthProvider(), AuthContext, AuthState, userManager, config, event, json() (+6 more)

### Community 66 - "HoldService"
Cohesion: 0.05
Nodes (14): OutboxRelayLoop, InvalidReferenceException, NotFoundException, ProblemAdvice, ExpirySweeper, HoldService, OpenSaleService, SeatEventPublisher (+6 more)

### Community 67 - "EventDetailPage.tsx"
Cohesion: 0.21
Nodes (20): react, describeApiError(), isUnauthorized(), eventsApi, Protected(), useAuth(), SeatLegend(), countStatuses() (+12 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 71 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.17
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 72 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c) (+7 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - ".write"
Cohesion: 0.24
Nodes (7): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 3 – OutboxWriter và Inbox, InboxTest

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.20
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "EventServiceTest"
Cohesion: 0.26
Nodes (5): CreateEventCommand, EventDetail, VenueRef, CreateEventRequest, EventServiceTest

### Community 77 - "OutboxRelayTest"
Cohesion: 0.31
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 79 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 80 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.29
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 81 - "TicketPool"
Cohesion: 0.25
Nodes (8): Architecture, Engineering practices, Limits and known gaps, Run it, Status, The interesting part: no double sale, TicketPool, Tiếng Việt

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

### Community 86 - ".open"
Cohesion: 0.24
Nodes (3): OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 87 - "SeatKey"
Cohesion: 0.36
Nodes (4): Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Sau review đối kháng (2026-12-21), SeatKey

### Community 88 - "usePolling.ts"
Cohesion: 0.47
Nodes (4): Task 9: UI seat status and polling, Polled, Stored, usePolling()

### Community 90 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 91 - "FakeCatalogClient"
Cohesion: 0.12
Nodes (6): AcceptAnyToken, CatalogEventNotFoundException, CatalogUnavailableException, RestCatalogClient, FakeCatalogConfig, FakeCatalogClient

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "CatalogClientPactTest"
Cohesion: 0.13
Nodes (5): CatalogClient, InventoryProperties, ClientConfigAccess, ClientConfig, CatalogClientPactTest

### Community 94 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 95 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 96 - "Review fixes"
Cohesion: 0.50
Nodes (4): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes

### Community 97 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0005: Phase 3 deviations from the plan, Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests, Task 6: open sale, CatalogClient, Pact, Task 7: web layer, security, ArchUnit (+4 more)

### Community 99 - "org.springframework.jdbc.core.simple.JdbcClient"
Cohesion: 0.15
Nodes (7): Inbox, MessagingConfiguration, OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxWriter

### Community 102 - "HoldSeats"
Cohesion: 0.23
Nodes (11): 2. Định danh, Task 8 – Compose, chạy thật, đo bộ nhớ, Vị trí trong hệ thống, Messaging without lost or duplicated work, SeatMessages, ConfirmSeats, Failure, HoldSeats (+3 more)

### Community 104 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

## Knowledge Gaps
- **12 isolated node(s):** `dev.ticketpool:ticketpool-parent`, `ACTIVE`, `CONFIRMED`, `RELEASED`, `dev.ticketpool:event-catalog` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 544 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **21 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `usePolling.ts` to `EventDetailPage.tsx`, `SeatKey`?**
  _High betweenness centrality (0.112) - this node is a cross-community bridge._
- **What connects `dev.ticketpool:ticketpool-parent`, `ACTIVE`, `CONFIRMED` to the rest of the system?**
  _12 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `SeatKey` to `usePolling.ts`, `ADR 0005: Phase 3 deviations from the plan`?**
  _High betweenness centrality (0.099) - this node is a cross-community bridge._
- **Should `package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.06951219512195123 - nodes in this community are weakly interconnected._
- **Why does `HoldService` connect `HoldService` to `SeatCommandHandlerTest.java`, `.hold`, `HoldRepository`, `SeatCommandKafkaTest.java`, `HoldConcurrencyTest.java`, `SeatKey`, `HoldServiceTest.java`, `CatalogClientPactTest`?**
  _High betweenness centrality (0.059) - this node is a cross-community bridge._
- **Should `environment` be split into smaller, more focused modules?**
  _Cohesion score 0.14285714285714285 - nodes in this community are weakly interconnected._