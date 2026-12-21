# Graph Report - TicketPool  (2026-12-21)

## Corpus Check
- 197 files · ~77,710 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 9 file(s) not represented in the graph (top: (none) 8, .example 1)

## Summary
- 1640 nodes · 3534 edges · 103 communities (80 shown, 23 thin omitted)
- Extraction: 88% EXTRACTED · 12% INFERRED · 0% AMBIGUOUS · INFERRED: 418 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `6d1555d7`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- EventListPage.tsx
- with
- event-catalog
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
- CatalogClient
- File structure
- SeatCommandHandlerTest
- SeatCommandKafkaTest.java
- EventController.java
- compilerOptions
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
- services
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- keycloak
- healthcheck
- seat-inventory
- EventApiTest
- .open
- EventService
- Event
- properties
- demo-inventory.sh
- events.ts
- App.tsx
- SeatCommandHandlerTest.java
- types.ts
- EventDetailPage.test.tsx
- OpenSaleService.java
- EnvelopeCodec
- EventDetailPage.tsx
- verify-phase3.sh
- reset-inventory.md
- SeatRepository
- ADR 0003: Phase 2 deviations from the plan
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- File structure
- .create
- Giai đoạn 3: seat-inventory
- dependencies
- TicketPool
- architecture/README.md
- Giai đoạn 1: nền tảng
- Giai đoạn 2: event-catalog và giao diện
- ADR 0005: Phase 3 deviations from the plan
- seat-inventory/src/main/resources/application.yaml
- consumer
- SeatKey
- spring
- inventory/web/ProblemAdvice.java
- OutboxRelayTest
- .doHold
- JwtRoleWiringTest
- scripts
- OutboxRelay
- inventory
- FakeCatalogClient
- kafka
- jwt
- SeatCommandHandler.java
- .write
- TestInfra
- org.springframework.jdbc.core.simple.JdbcClient
- org.slf4j.Logger
- CatalogClientPactTest.java
- .layout

## God Nodes (most connected - your core abstractions)
1. `SeatCommandHandlerTest` - 26 edges
2. `SeatCommandKafkaTest` - 26 edges
3. `HoldServiceTest` - 25 edges
4. `InventoryIntegrationTest` - 23 edges
5. `EventService` - 20 edges
6. `SeatRepository` - 20 edges
7. `Event` - 20 edges
8. `SeatCommandHandler` - 19 edges
9. `EventApiTest` - 19 edges
10. `File structure` - 19 edges

## Surprising Connections (you probably didn't know these)
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `Concurrency test timing (not a throughput measurement)` --references--> `HoldConcurrencyTest`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `The interesting part: no double sale` --references--> `HoldConcurrencyTest`  [INFERRED]
  README.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `Task 6 – Handler, listener, retry chặn, DLT` --references--> `KafkaErrorHandlingConfig`  [INFERRED]
  docs/adr/0007-phase4a-deviations.md → services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/KafkaErrorHandlingConfig.java
- `Task 6 – Handler, listener, retry chặn, DLT` --references--> `SeatCommandHandlerTest`  [INFERRED]
  docs/adr/0007-phase4a-deviations.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/SeatCommandHandlerTest.java

## Import Cycles
- None detected.

## Communities (103 total, 23 thin omitted)

### Community 0 - "EventListPage.tsx"
Cohesion: 0.24
Nodes (11): react-router, eventsApi, EventDetail, EventSummary, Page, RowLayout, SectionLayout, dateFormat (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.18
Nodes (11): event-catalog, postgres, condition, depends_on, mem_limit, ports, profiles, depends_on (+3 more)

### Community 3 - "package.json"
Cohesion: 0.07
Nodes (33): jsdom, oxlint, @pact-foundation/pact, @playwright/test, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node (+25 more)

### Community 4 - "environment"
Cohesion: 0.15
Nodes (13): KAFKA_ADVERTISED_LISTENERS, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS, KAFKA_NODE_ID (+5 more)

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

### Community 9 - "Section"
Cohesion: 0.12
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

### Community 14 - "CatalogClient"
Cohesion: 0.15
Nodes (4): CatalogClient, ClientConfigAccess, ClientConfig, CatalogClientPactTest

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "SeatCommandHandlerTest"
Cohesion: 0.08
Nodes (18): SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher, SeatCommandHandler, SeatCommandListener, SeatMessages (+10 more)

### Community 17 - "SeatCommandKafkaTest.java"
Cohesion: 0.07
Nodes (3): Task 6 – Handler, listener, retry chặn, DLT, KafkaTestSupport, SeatCommandKafkaTest

### Community 18 - "EventController.java"
Cohesion: 0.12
Nodes (3): EventSummary, PageResult, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 21 - "org.springframework.context.annotation.Bean"
Cohesion: 0.07
Nodes (10): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest, AcceptAnyToken, TestcontainersConfig, SecurityConfig, SecurityConfig, KafkaErrorHandlingConfig (+2 more)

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
Cohesion: 0.08
Nodes (9): CatalogUnavailableException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException (+1 more)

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
Cohesion: 0.07
Nodes (21): Task 5 – seat-inventory nối vào thư viện, facts, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, JwtRoleWiringTest, FakeKeycloak, Hold, HoldService, HoldStatus, ACTIVE (+13 more)

### Community 43 - "services"
Cohesion: 0.20
Nodes (9): name, image, mem_limit, ports, profiles, services, redis, volumes (+1 more)

### Community 44 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.29
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 46 - "environment"
Cohesion: 0.24
Nodes (13): CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI, JAVA_OPTS, KEYCLOAK_ISSUER (+5 more)

### Community 47 - "environment"
Cohesion: 0.20
Nodes (10): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+2 more)

### Community 48 - "gateway"
Cohesion: 0.22
Nodes (9): keycloak, seat-inventory, depends_on, mem_limit, ports, profiles, condition, condition (+1 more)

### Community 49 - "postgres"
Cohesion: 0.25
Nodes (8): POSTGRES_PASSWORD, environment, image, mem_limit, ports, profiles, volumes, postgres

### Community 50 - "keycloak"
Cohesion: 0.29
Nodes (7): command, image, mem_limit, ports, profiles, volumes, keycloak

### Community 51 - "healthcheck"
Cohesion: 0.25
Nodes (11): interval, retries, test, healthcheck, image, mem_limit, ports, profiles (+3 more)

### Community 52 - "seat-inventory"
Cohesion: 0.28
Nodes (9): context, dockerfile, build, build, build, mem_limit, ports, profiles (+1 more)

### Community 53 - "EventApiTest"
Cohesion: 0.17
Nodes (4): EventApiTest, EventServiceTest, IntegrationTest, QueryCountTest

### Community 54 - ".open"
Cohesion: 0.24
Nodes (3): OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 56 - "Event"
Cohesion: 0.17
Nodes (5): Event, EventRepository, EventStatus, DRAFT, PUBLISHED

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "events.ts"
Cohesion: 0.16
Nodes (9): ApiError, apiGet(), describeApiError(), texts, createEventsApi(), AUTH, pact, createInventoryApi() (+1 more)

### Community 60 - "App.tsx"
Cohesion: 0.14
Nodes (17): oidc-client-ts, App(), Protected(), Shell(), AuthProvider(), CallbackPage(), AuthContext, AuthState (+9 more)

### Community 63 - "types.ts"
Cohesion: 0.16
Nodes (15): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, EventLayout, SeatSnapshot, seatKey(), ITEMS (+7 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.20
Nodes (8): event, json(), layout, removeUser, renderPage(), SeatsReply, Session(), stubApi()

### Community 66 - "EnvelopeCodec"
Cohesion: 0.15
Nodes (8): ADR 0007 – Phase 4a deviations and measured results, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Envelope, EnvelopeCodec, EnvelopeCodecTest, Sample

### Community 67 - "EventDetailPage.tsx"
Cohesion: 0.26
Nodes (12): Task 9: UI seat status and polling, react, isUnauthorized(), SeatLegend(), AsyncState, useAsync(), Polled, Stored (+4 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 71 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.17
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 72 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.12
Nodes (15): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+7 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - ".create"
Cohesion: 0.22
Nodes (5): CreateEventCommand, EventDetail, EventService, VenueRef, EventController

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "dependencies"
Cohesion: 0.33
Nodes (6): react-dom, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5

### Community 77 - "TicketPool"
Cohesion: 0.25
Nodes (8): Architecture, Engineering practices, Limits and known gaps, Run it, Status, The interesting part: no double sale, TicketPool, Tiếng Việt

### Community 78 - "architecture/README.md"
Cohesion: 0.29
Nodes (4): Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 3, Kiến trúc TicketPool theo từng giai đoạn

### Community 79 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 80 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.33
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 81 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.17
Nodes (12): ADR 0005: Phase 3 deviations from the plan, Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests, Task 6: open sale, CatalogClient, Pact, Task 7: web layer, security, ArchUnit (+4 more)

### Community 82 - "seat-inventory/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 83 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 84 - "SeatKey"
Cohesion: 0.40
Nodes (3): Adversarial review fixes (post phase 3), Known, deferred (not fixed here), SeatKey

### Community 85 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 86 - "inventory/web/ProblemAdvice.java"
Cohesion: 0.18
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 87 - "OutboxRelayTest"
Cohesion: 0.33
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 89 - "JwtRoleWiringTest"
Cohesion: 0.24
Nodes (5): CatalogLayout, Row, Section, JwtRoleWiringTest, KeycloakLikeTokens

### Community 90 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 91 - "OutboxRelay"
Cohesion: 0.16
Nodes (6): KafkaOutboxPublisher, MessagingConfiguration, OutboxPublisher, PublishFailedException, OutboxRelay, Row

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "FakeCatalogClient"
Cohesion: 0.19
Nodes (3): RestCatalogClient, FakeCatalogConfig, FakeCatalogClient

### Community 94 - "kafka"
Cohesion: 0.33
Nodes (6): operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 95 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 97 - ".write"
Cohesion: 0.27
Nodes (3): Task 3 – OutboxWriter và Inbox, InboxTest, OutboxWriterTest

### Community 102 - ".layout"
Cohesion: 0.31
Nodes (3): EventLayout, RowLayout, SectionLayout

## Knowledge Gaps
- **12 isolated node(s):** `EXPIRED`, `RELEASED`, `dev.ticketpool:event-catalog`, `dev.ticketpool:gateway`, `dev.ticketpool:ticketpool-parent` (+7 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 541 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **23 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `EventDetailPage.tsx` to `SeatKey`?**
  _High betweenness centrality (0.072) - this node is a cross-community bridge._
- **What connects `EXPIRED`, `RELEASED`, `dev.ticketpool:event-catalog` to the rest of the system?**
  _12 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `SeatKey` to `ADR 0005: Phase 3 deviations from the plan`, `EventDetailPage.tsx`?**
  _High betweenness centrality (0.066) - this node is a cross-community bridge._
- **Should `package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.06951219512195123 - nodes in this community are weakly interconnected._
- **Why does `ADR 0005: Phase 3 deviations from the plan` connect `ADR 0005: Phase 3 deviations from the plan` to `EventDetailPage.tsx`, `ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)`, `SeatKey`?**
  _High betweenness centrality (0.062) - this node is a cross-community bridge._
- **Should `PactVerificationTest.java` be split into smaller, more focused modules?**
  _Cohesion score 0.08084163898117387 - nodes in this community are weakly interconnected._