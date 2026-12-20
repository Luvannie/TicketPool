# Graph Report - TicketPool  (2026-12-20)

## Corpus Check
- 178 files · ~71,769 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 9 file(s) not represented in the graph (top: (none) 8, .example 1)

## Summary
- 1406 nodes · 2771 edges · 85 communities (63 shown, 22 thin omitted)
- Extraction: 90% EXTRACTED · 10% INFERRED · 0% AMBIGUOUS · INFERRED: 285 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `3e9f5c63`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- EventListPage.tsx
- with
- event-catalog
- package.json
- environment
- PactVerificationTest.java
- inventory
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- CatalogClientPactTest.java
- File structure
- EnvelopeCodec
- inventory/web/ProblemAdvice.java
- EventController.java
- compilerOptions
- uuid
- org.springframework.context.annotation.Bean
- compilerOptions
- File structure
- catalog/ArchitectureTest.java
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.boot.autoconfigure.SpringBootApplication
- HoldServiceTest.java
- SeatRepository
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
- dev.ticketpool:seat-inventory
- environment
- environment
- gateway
- postgres
- keycloak
- healthcheck
- seat-inventory
- HoldConcurrencyTest.java
- TestInfra.java
- EventService
- Event
- SecurityTest.java
- demo-inventory.sh
- events.ts
- App.tsx
- types.ts
- EventDetailPage.test.tsx
- SeatSnapshotServiceTest.java
- vitest
- EventDetailPage.tsx
- verify-phase3.sh
- reset-inventory.md
- EventServiceTest
- ADR 0003: Phase 2 deviations from the plan
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- File structure
- .saveVenueWithLayout
- Giai đoạn 3: seat-inventory
- dependencies
- TicketPool
- architecture/README.md
- Giai đoạn 1: nền tảng
- Giai đoạn 2: event-catalog và giao diện
- .open
- MalformedMessageException
- dev.ticketpool:messaging

## God Nodes (most connected - your core abstractions)
1. `HoldServiceTest` - 25 edges
2. `EventService` - 20 edges
3. `Event` - 20 edges
4. `InventoryIntegrationTest` - 20 edges
5. `EventApiTest` - 19 edges
6. `File structure` - 19 edges
7. `PactVerificationTest` - 18 edges
8. `compilerOptions` - 18 edges
9. `SeatRepository` - 17 edges
10. `Section` - 17 edges

## Surprising Connections (you probably didn't know these)
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `Concurrency test timing (not a throughput measurement)` --references--> `HoldConcurrencyTest`  [INFERRED]
  docs/runbooks/resource-baseline.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `The interesting part: no double sale` --references--> `HoldConcurrencyTest`  [INFERRED]
  README.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java
- `Task 6: Handler, listener, retry chặn và DLT (TDD)` --references--> `SavepointSpikeTest`  [INFERRED]
  docs/superpowers/plans/2026-12-20-phase4a-messaging.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/SavepointSpikeTest.java
- `Task 6: open sale, CatalogClient, Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0005-phase3-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java

## Import Cycles
- None detected.

## Communities (85 total, 22 thin omitted)

### Community 0 - "EventListPage.tsx"
Cohesion: 0.28
Nodes (9): react, EventSummary, AsyncState, useAsync(), dateFormat, EventListPage(), EventListView(), formatStart() (+1 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.18
Nodes (11): event-catalog, postgres, condition, depends_on, mem_limit, ports, profiles, depends_on (+3 more)

### Community 3 - "package.json"
Cohesion: 0.06
Nodes (37): jsdom, oxlint, @pact-foundation/pact, @playwright/test, @testing-library/jest-dom, @testing-library/user-event, @types/node, @types/react (+29 more)

### Community 4 - "environment"
Cohesion: 0.15
Nodes (13): KAFKA_ADVERTISED_LISTENERS, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS, KAFKA_NODE_ID (+5 more)

### Community 6 - "inventory"
Cohesion: 0.07
Nodes (29): name, password, url, username, health, web, include, probes (+21 more)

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

### Community 14 - "CatalogClientPactTest.java"
Cohesion: 0.11
Nodes (6): CatalogClient, CatalogEventNotFoundException, InventoryProperties, ClientConfigAccess, ClientConfig, CatalogClientPactTest

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "EnvelopeCodec"
Cohesion: 0.09
Nodes (12): ADR 0007 – Phase 4a deviations and measured results, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 2 – Khung libs/messaging, đóng gói, envelope, Task 3 – OutboxWriter và Inbox, Envelope, EnvelopeCodec, Inbox, OutboxWriter (+4 more)

### Community 17 - "inventory/web/ProblemAdvice.java"
Cohesion: 0.17
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 18 - "EventController.java"
Cohesion: 0.11
Nodes (4): EventSummary, PageResult, EventController, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 21 - "org.springframework.context.annotation.Bean"
Cohesion: 0.10
Nodes (9): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest, AcceptAnyToken, TestcontainersConfig, SecurityConfig, SecurityConfig, KeycloakLikeTokens (+1 more)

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

### Community 28 - "SeatRepository"
Cohesion: 0.06
Nodes (19): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+11 more)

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
Cohesion: 0.05
Nodes (21): Task 1 – Spike savepoint, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, EventApiTest, JwtRoleWiringTest, FakeKeycloak, Hold, HoldService, HoldStatus (+13 more)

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

### Community 55 - "EventService"
Cohesion: 0.17
Nodes (5): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest

### Community 56 - "Event"
Cohesion: 0.18
Nodes (5): Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 59 - "events.ts"
Cohesion: 0.14
Nodes (11): ApiError, apiGet(), describeApiError(), texts, createEventsApi(), eventsApi, AUTH, pact (+3 more)

### Community 60 - "App.tsx"
Cohesion: 0.14
Nodes (19): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, oidc-client-ts, react-router, App(), Protected() (+11 more)

### Community 63 - "types.ts"
Cohesion: 0.19
Nodes (13): inventoryApi, EventLayout, RowLayout, SeatSnapshot, SectionLayout, seatKey(), ITEMS, SeatMap() (+5 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.20
Nodes (8): event, json(), layout, removeUser, renderPage(), SeatsReply, Session(), stubApi()

### Community 66 - "vitest"
Cohesion: 0.19
Nodes (6): @testing-library/react, vitest, @testing-library/react@^16.3.3, vitest@^5.1.2, ErrorBoundary, State

### Community 67 - "EventDetailPage.tsx"
Cohesion: 0.35
Nodes (9): isUnauthorized(), SeatLegend(), countStatuses(), Polled, Stored, usePolling(), useSessionGuard(), EventDetailPage() (+1 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 70 - "EventServiceTest"
Cohesion: 0.36
Nodes (4): CreateEventCommand, EventDetail, VenueRef, CreateEventRequest

### Community 71 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.17
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 72 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (14): 10. Test hợp đồng, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c) (+6 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - ".saveVenueWithLayout"
Cohesion: 0.18
Nodes (4): RowLayout, SectionLayout, EventServiceTest, QueryCountTest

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

### Community 86 - ".open"
Cohesion: 0.08
Nodes (12): Task 7: web layer, security, ArchUnit, Teeth evidence, CatalogLayout, Row, Section, OpenSaleResult, OpenSaleService, RestCatalogClient (+4 more)

## Knowledge Gaps
- **10 isolated node(s):** `dev.ticketpool:event-catalog`, `dev.ticketpool:gateway`, `dev.ticketpool:ticketpool-parent`, `dev.ticketpool:seat-inventory`, `DRAFT` (+5 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 491 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **22 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `EventDetailPage.tsx` to `vitest`, `SeatRepository`?**
  _High betweenness centrality (0.081) - this node is a cross-community bridge._
- **What connects `dev.ticketpool:event-catalog`, `dev.ticketpool:gateway`, `dev.ticketpool:ticketpool-parent` to the rest of the system?**
  _10 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `SeatRepository` to `EventDetailPage.tsx`?**
  _High betweenness centrality (0.070) - this node is a cross-community bridge._
- **Should `package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.05813953488372093 - nodes in this community are weakly interconnected._
- **Why does `ADR 0005: Phase 3 deviations from the plan` connect `SeatRepository` to `ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)`, `.open`?**
  _High betweenness centrality (0.055) - this node is a cross-community bridge._
- **Should `PactVerificationTest.java` be split into smaller, more focused modules?**
  _Cohesion score 0.12923076923076923 - nodes in this community are weakly interconnected._