# Graph Report - TicketPool  (2026-12-20)

## Corpus Check
- 158 files · ~45,758 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 7 file(s) not represented in the graph (top: (none) 6, .example 1)

## Summary
- 1231 nodes · 2402 edges · 74 communities (57 shown, 17 thin omitted)
- Extraction: 91% EXTRACTED · 9% INFERRED · 0% AMBIGUOUS · INFERRED: 219 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `af35dd40`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- EventDetailPage.tsx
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
- SecurityTest.java
- ProblemAdvice.java
- EventController.java
- compilerOptions
- uuid
- ADR 0003: Phase 2 deviations from the plan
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
- HoldService
- EventService
- Event
- CatalogClientPactTest.java
- demo-inventory.sh
- events.pact.test.ts
- App.tsx
- EventListPage.tsx
- org.junit.jupiter.api.Test
- seatStatus.ts
- EventDetailPage.test.tsx
- EventService.java
- react
- vitest
- verify-phase3.sh
- reset-inventory.md
- .layout
- list
- SeatSnapshotServiceTest.java
- SeatNotFoundException.java

## God Nodes (most connected - your core abstractions)
1. `HoldServiceTest` - 21 edges
2. `EventService` - 20 edges
3. `Event` - 20 edges
4. `EventApiTest` - 19 edges
5. `File structure` - 19 edges
6. `PactVerificationTest` - 18 edges
7. `InventoryIntegrationTest` - 18 edges
8. `compilerOptions` - 18 edges
9. `SeatRepository` - 17 edges
10. `Section` - 17 edges

## Surprising Connections (you probably didn't know these)
- `Task 6: open sale, CatalogClient, Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0005-phase3-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `Task 7: web layer, security, ArchUnit` --references--> `FakeCatalogClient`  [INFERRED]
  docs/adr/0005-phase3-deviations.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/FakeCatalogConfig.java
- `Task 9: UI seat status and polling` --references--> `usePolling()`  [INFERRED]
  docs/adr/0005-phase3-deviations.md → web/src/hooks/usePolling.ts
- `Task 9: UI seat status and polling` --references--> `useSessionGuard()`  [INFERRED]
  docs/adr/0005-phase3-deviations.md → web/src/hooks/useSessionGuard.ts
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java

## Import Cycles
- None detected.

## Communities (74 total, 17 thin omitted)

### Community 0 - "EventDetailPage.tsx"
Cohesion: 0.47
Nodes (7): isUnauthorized(), SeatLegend(), AsyncState, useAsync(), useSessionGuard(), EventDetailPage(), isNotOpen()

### Community 1 - "with"
Cohesion: 0.08
Nodes (23): runs-on, steps, jobs, build, name, on, pull_request, push (+15 more)

### Community 2 - "event-catalog"
Cohesion: 0.18
Nodes (11): event-catalog, postgres, condition, depends_on, mem_limit, ports, profiles, depends_on (+3 more)

### Community 3 - "package.json"
Cohesion: 0.06
Nodes (37): jsdom, oxlint, @pact-foundation/pact, @playwright/test, @testing-library/jest-dom, @testing-library/user-event, @types/node, @types/react (+29 more)

### Community 4 - "environment"
Cohesion: 0.15
Nodes (13): KAFKA_ADVERTISED_LISTENERS, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS, KAFKA_NODE_ID (+5 more)

### Community 5 - "PactVerificationTest.java"
Cohesion: 0.07
Nodes (17): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 10: testing-library cleanup (+9 more)

### Community 6 - "inventory"
Cohesion: 0.07
Nodes (29): name, password, url, username, health, web, include, probes (+21 more)

### Community 7 - "spring"
Cohesion: 0.07
Nodes (28): name, password, url, username, health, web, include, probes (+20 more)

### Community 8 - "spring"
Cohesion: 0.08
Nodes (25): name, gateway, health, web, include, server, probes, issuer-uri (+17 more)

### Community 9 - "Section"
Cohesion: 0.14
Nodes (3): SeatRow, Section, Venue

### Community 10 - "with"
Cohesion: 0.08
Nodes (23): runs-on, steps, jobs, build, name, on, pull_request, push (+15 more)

### Community 11 - "with"
Cohesion: 0.08
Nodes (23): runs-on, steps, jobs, build, name, on, pull_request, push (+15 more)

### Community 12 - "steps"
Cohesion: 0.08
Nodes (23): defaults, runs-on, steps, run, jobs, build, name, on (+15 more)

### Community 13 - "TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)"
Cohesion: 0.09
Nodes (22): 10. Ngân sách tài nguyên (máy 16 GB, ước lượng chưa đo), 11. Cấu trúc repo (monorepo), 12. Thứ tự triển khai, 13. Câu hỏi còn mở, 1. Mục tiêu và phạm vi, 2. Quyết định công nghệ, 3. Kiến trúc, 4.1 Trạng thái ghế (+14 more)

### Community 14 - "CatalogClientPactTest.java"
Cohesion: 0.12
Nodes (5): CatalogClient, InventoryProperties, ClientConfigAccess, ClientConfig, CatalogClientPactTest

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 17 - "ProblemAdvice.java"
Cohesion: 0.17
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 18 - "EventController.java"
Cohesion: 0.11
Nodes (4): EventSummary, PageResult, EventController, InventoryController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 21 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.07
Nodes (11): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest, TestcontainersConfig, SecurityConfig, CatalogUnavailableException, RestCatalogClient, SecurityConfig (+3 more)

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
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-18) (+1 more)

### Community 26 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.26
Nodes (3): EventCatalogApplication, GatewayApplication, SeatInventoryApplication

### Community 27 - "HoldServiceTest.java"
Cohesion: 0.13
Nodes (5): HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InventoryException

### Community 28 - "SeatRepository"
Cohesion: 0.06
Nodes (24): ADR 0005: Phase 3 deviations from the plan, Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 2: hold, Task 5: concurrency tests, Task 6: open sale, CatalogClient, Pact, Task 8: image, compose, gateway route, verify, Task 9: UI seat status and polling (+16 more)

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
Cohesion: 0.50
Nodes (3): event-catalog memory (phase 2), Full core stack after phase 2 (measured), Resource baseline (phase 1)

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".hold"
Cohesion: 0.10
Nodes (10): HoldService, SeatSnapshot, Row, Section, HoldConcurrencyTest, Attempt, HoldServiceTest, InventoryApiTest (+2 more)

### Community 43 - "services"
Cohesion: 0.20
Nodes (9): name, image, mem_limit, ports, profiles, services, redis, volumes (+1 more)

### Community 44 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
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
Cohesion: 0.20
Nodes (6): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 56 - "Event"
Cohesion: 0.21
Nodes (4): CreateEventCommand, EventDetail, VenueRef, Event

### Community 57 - "CatalogClientPactTest.java"
Cohesion: 0.25
Nodes (3): CatalogEventNotFoundException, InvalidSeatRequestException, OpenSaleResult

### Community 59 - "events.pact.test.ts"
Cohesion: 0.16
Nodes (9): ApiError, apiGet(), describeApiError(), texts, createEventsApi(), AUTH, pact, createInventoryApi() (+1 more)

### Community 60 - "App.tsx"
Cohesion: 0.31
Nodes (10): App(), Protected(), Shell(), AuthProvider(), CallbackPage(), useAuth(), EventListPage(), removeUser (+2 more)

### Community 61 - "EventListPage.tsx"
Cohesion: 0.24
Nodes (11): react-router, eventsApi, EventDetail, EventSummary, Page, RowLayout, SectionLayout, dateFormat (+3 more)

### Community 62 - "org.junit.jupiter.api.Test"
Cohesion: 0.07
Nodes (8): Task 7: web layer, security, ArchUnit, Teeth evidence, EventApiTest, JwtRoleWiringTest, FakeKeycloak, AcceptAnyToken, JwtRoleWiringTest, KeycloakLikeTokens

### Community 63 - "seatStatus.ts"
Cohesion: 0.22
Nodes (11): EventLayout, SeatSnapshot, seatKey(), ITEMS, SeatMap(), layout, BY_CHAR, countStatuses() (+3 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.22
Nodes (8): event, json(), layout, removeUser, renderPage(), SeatsReply, Session(), stubApi()

### Community 65 - "EventService.java"
Cohesion: 0.15
Nodes (3): EventStatus, DRAFT, PUBLISHED

### Community 66 - "react"
Cohesion: 0.19
Nodes (12): oidc-client-ts, react, react-dom, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5 (+4 more)

### Community 67 - "vitest"
Cohesion: 0.16
Nodes (8): @testing-library/react, vitest, @testing-library/react@^16.3.3, vitest@^5.1.2, ErrorBoundary, State, Polled, usePolling()

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 71 - "list"
Cohesion: 0.29
Nodes (3): EventLayout, RowLayout, SectionLayout

## Knowledge Gaps
- **9 isolated node(s):** `ACTIVE`, `CONFIRMED`, `RELEASED`, `dev.ticketpool:event-catalog`, `dev.ticketpool:gateway` (+4 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 436 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **17 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `ADR 0005: Phase 3 deviations from the plan` connect `SeatRepository` to `org.junit.jupiter.api.Test`?**
  _High betweenness centrality (0.119) - this node is a cross-community bridge._
- **What connects `ACTIVE`, `CONFIRMED`, `RELEASED` to the rest of the system?**
  _9 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.08333333333333333 - nodes in this community are weakly interconnected._
- **Why does `Task 9: UI seat status and polling` connect `SeatRepository` to `EventDetailPage.tsx`, `vitest`?**
  _High betweenness centrality (0.116) - this node is a cross-community bridge._
- **Should `package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.05813953488372093 - nodes in this community are weakly interconnected._
- **Why does `useSessionGuard()` connect `EventDetailPage.tsx` to `SeatRepository`, `EventListPage.tsx`, `App.tsx`?**
  _High betweenness centrality (0.062) - this node is a cross-community bridge._
- **Should `PactVerificationTest.java` be split into smaller, more focused modules?**
  _Cohesion score 0.07051282051282051 - nodes in this community are weakly interconnected._