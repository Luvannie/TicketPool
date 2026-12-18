# Graph Report - TicketPool  (2026-12-18)

## Corpus Check
- 98 files · ~25,160 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 6 file(s) not represented in the graph (top: (none) 5, .example 1)

## Summary
- 807 nodes · 1352 edges · 41 communities (29 shown, 12 thin omitted)
- Extraction: 95% EXTRACTED · 5% INFERRED · 0% AMBIGUOUS · INFERRED: 66 edges (avg confidence: 0.86)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `5d889d7a`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- EventListPage.tsx
- org.junit.jupiter.api.Test
- environment
- package.json
- environment
- PactVerificationTest.java
- config/SecurityConfig.java
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- Event
- File structure
- EventService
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
- .layout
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

## God Nodes (most connected - your core abstractions)
1. `EventService` - 20 edges
2. `Event` - 20 edges
3. `EventApiTest` - 19 edges
4. `File structure` - 19 edges
5. `compilerOptions` - 18 edges
6. `Section` - 17 edges
7. `PactVerificationTest` - 17 edges
8. `IntegrationTest` - 16 edges
9. `Venue` - 15 edges
10. `compilerOptions` - 15 edges

## Surprising Connections (you probably didn't know these)
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `Task 4: FACTOR_BEARER authority` --references--> `RealmRoleConverterTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/config/RealmRoleConverterTest.java
- `Lint (oxlint)` --references--> `useAuth()`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → web/src/auth/useAuth.ts
- `Lint (oxlint)` --references--> `seatKey()`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → web/src/components/seatKey.ts
- `EventController` --references--> `EventService`  [EXTRACTED]
  services/event-catalog/src/main/java/dev/ticketpool/catalog/web/EventController.java → services/event-catalog/src/main/java/dev/ticketpool/catalog/app/EventService.java

## Import Cycles
- None detected.

## Communities (41 total, 12 thin omitted)

### Community 0 - "EventListPage.tsx"
Cohesion: 0.06
Nodes (51): oidc-client-ts, react, react-dom, react-router, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1 (+43 more)

### Community 1 - "org.junit.jupiter.api.Test"
Cohesion: 0.07
Nodes (6): EventApiTest, EventServiceTest, IntegrationTest, JwtRoleWiringTest, QueryCountTest, SecurityTest

### Community 2 - "environment"
Cohesion: 0.05
Nodes (48): context, dockerfile, event-catalog, keycloak, postgres, CATALOG_URI, DB_PASSWORD, DB_URL (+40 more)

### Community 3 - "package.json"
Cohesion: 0.06
Nodes (41): jsdom, oxlint, @pact-foundation/pact, @playwright/test, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node (+33 more)

### Community 4 - "environment"
Cohesion: 0.05
Nodes (41): KAFKA_ADVERTISED_LISTENERS, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS, KAFKA_NODE_ID (+33 more)

### Community 5 - "PactVerificationTest.java"
Cohesion: 0.10
Nodes (4): FakeKeycloak, PactVerificationTest, AcceptAnyToken, TestcontainersConfig

### Community 6 - "config/SecurityConfig.java"
Cohesion: 0.10
Nodes (4): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest, SecurityConfig

### Community 7 - "spring"
Cohesion: 0.07
Nodes (28): name, password, url, username, health, web, include, probes (+20 more)

### Community 8 - "spring"
Cohesion: 0.08
Nodes (25): name, gateway, health, web, include, server, probes, issuer-uri (+17 more)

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

### Community 14 - "Event"
Cohesion: 0.16
Nodes (7): EventDetail, VenueRef, Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "EventService"
Cohesion: 0.17
Nodes (4): EventService, EventRepository, SectionRepository, VenueRepository

### Community 17 - "ProblemAdvice.java"
Cohesion: 0.18
Nodes (3): InvalidReferenceException, NotFoundException, ProblemAdvice

### Community 18 - "EventController.java"
Cohesion: 0.14
Nodes (3): EventSummary, PageResult, EventController

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 21 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.12
Nodes (16): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 10: testing-library cleanup (+8 more)

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-18) (+1 more)

### Community 27 - ".layout"
Cohesion: 0.36
Nodes (3): EventLayout, RowLayout, SectionLayout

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

## Knowledge Gaps
- **5 isolated node(s):** `dev.ticketpool:ticketpool-parent`, `dev.ticketpool:event-catalog`, `DRAFT`, `PUBLISHED`, `dev.ticketpool:gateway`
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 332 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **12 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `ADR 0003: Phase 2 deviations from the plan` connect `ADR 0003: Phase 2 deviations from the plan` to `config/SecurityConfig.java`?**
  _High betweenness centrality (0.131) - this node is a cross-community bridge._
- **What connects `dev.ticketpool:ticketpool-parent`, `dev.ticketpool:event-catalog`, `DRAFT` to the rest of the system?**
  _5 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `EventListPage.tsx` be split into smaller, more focused modules?**
  _Cohesion score 0.057946069994262765 - nodes in this community are weakly interconnected._
- **Why does `Lint (oxlint)` connect `ADR 0003: Phase 2 deviations from the plan` to `EventListPage.tsx`?**
  _High betweenness centrality (0.120) - this node is a cross-community bridge._
- **Should `org.junit.jupiter.api.Test` be split into smaller, more focused modules?**
  _Cohesion score 0.0741745816372682 - nodes in this community are weakly interconnected._
- **Should `environment` be split into smaller, more focused modules?**
  _Cohesion score 0.04521276595744681 - nodes in this community are weakly interconnected._
- **Should `package.json` be split into smaller, more focused modules?**
  _Cohesion score 0.05673758865248227 - nodes in this community are weakly interconnected._