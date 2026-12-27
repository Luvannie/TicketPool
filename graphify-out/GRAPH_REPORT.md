# Graph Report - TicketPool  (2026-12-27)

## Corpus Check
- 392 files · ~279,852 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: (none) 10, .xml 2, .example 1)

## Summary
- 4007 nodes · 11427 edges · 192 communities (148 shown, 44 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 1940 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `2cdb130d`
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
- assertthat
- File structure
- PeerSimulator
- booking/web/ProblemAdvice.java
- fixtures.ts
- compilerOptions
- BookingWebPactVerificationTest
- compilerOptions
- File structure
- Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.context.annotation.Configuration
- org.junit.jupiter.params.ParameterizedTest
- org.junit.jupiter.api.BeforeEach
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
- .openEvent
- services
- Reason
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- seat-inventory
- Saga.java
- verify-phase4a.sh
- Booking
- EventApiTest
- properties
- demo-inventory.sh
- types.ts
- BookingMessages
- Seed
- idempotencyKeys.ts
- Lệch so với kế hoạch (Task 4)
- EventDetailPage.test.tsx
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- verify-phase3.sh
- reset-inventory.md
- Cấu trúc file
- Giai đoạn 4b-2 – booking service Implementation Plan
- FakeCatalogClient
- File structure
- MessagingConfiguration
- Giai đoạn 3: seat-inventory
- org.apache.kafka.clients.consumer.ConsumerRecord
- presentBooking.test.ts
- properties
- SeatCommandKafkaTest
- BookingController.java
- .run
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- ExpirySweeper
- org.springframework.context.annotation.Bean
- OutboxRelayTest
- TestInfra
- scripts
- BookingRestTest.java
- inventory
- BookingService.java
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- InventoryIntegrationTest
- uuid
- PaymentRepository
- payment/src/main/resources/application.yaml
- DeadlineServiceTest
- consumer
- kafka
- BookingOutboxTest
- spring
- steps
- BookingIntegrationTest
- SagaInput
- SagaRunnerTest
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- InboxTest
- ADR 0007 – Phase 4a deviations and measured results
- org.testcontainers.postgresql.PostgreSQLContainer
- CatalogClient
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- tools.jackson.databind.JsonNode
- BookingRestTest
- Event
- MessagingSchemaDriftTest
- .json
- PaymentCommandHandlerTest
- org.springframework.transaction.PlatformTransactionManager
- BookingRestTest
- ADR 0010 – Phase 4b-2 deviations and measured results
- spring
- .charge
- client.ts
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- DegradingDeadLetterRecoverer.java
- SagaInvariantsTest
- WireEdgeTest
- ProblemAdviceLoggingTest
- properties
- HoldConcurrencyTest
- seatSelection.ts
- management
- booking/src/main/resources/application.yaml
- Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui)
- consumer
- SeatRepository
- kafka
- spring
- jwt
- deadline
- SagaTableTest
- org.springframework.http.ProblemDetail
- PaymentMessages
- BookingCommandPactVerificationTest
- DeadlineScheduler
- README.md
- PaymentStatus
- EventService.java
- TicketPool
- InventoryReplyPactVerificationTest
- PaymentCommandKafkaTest
- .outboxRows
- ADR 0003: Phase 2 deviations from the plan
- JwtRoleWiringTest
- .write
- Sau review đối kháng 4b-1
- Task 7b – Đếm ngược theo hạn thanh toán thật (2026-12-27)
- OutboxRelayLoop
- ADR 0007 – Phase 4a deviations and measured results
- Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- Giai đoạn 1: nền tảng
- dev.ticketpool.messaging.OutboxWriter
- booking.spec.ts
- Event
- PaymentMessages.java
- gateway/SecurityConfig.java
- au.com.dius.pact.consumer.junit5.PactTestFor
- InventoryApiTest
- RealmRoleConverterTest
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- MessagingSchemaDriftTest
- JwtRoleWiringTest
- HoldStatus
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- Tokens
- Resource baseline (phase 1)
- RefundFailed
- booking

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `WireEdgeTest` - 43 edges
4. `BookingRepositoryTest` - 40 edges
5. `DeadlineServiceTest` - 40 edges
6. `ReplyHandlerTest` - 38 edges
7. `SeatCommandKafkaTest` - 36 edges
8. `PaymentCommandKafkaTest` - 35 edges
9. `BookingRestTest` - 35 edges
10. `SagaInput` - 34 edges

## Surprising Connections (you probably didn't know these)
- `Đỏ trước (measured)` --references--> `seatKey()`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → web/src/components/seatKey.ts
- `Xanh (measured)` --references--> `counter()`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → web/src/booking/idempotencyKeys.test.ts
- `Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Consumer (measured, `npm run test:pact`)` --references--> `Tokens`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingRestTest.java
- `Lệch so với kế hoạch (Task 6)` --references--> `BookingViewTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingViewTest.java

## Import Cycles
- None detected.

## Communities (192 total, 44 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.14
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.14
Nodes (16): depends_on, event-catalog, kafka, postgres, condition, depends_on, condition, depends_on (+8 more)

### Community 3 - "package.json"
Cohesion: 0.06
Nodes (35): jsdom, oxlint, @pact-foundation/pact, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node, @types/react (+27 more)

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

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "PeerSimulator"
Cohesion: 0.13
Nodes (6): PeerSimulator, Reply, Script, Seen, SimulatedAttentionTest, SimulatedPeerTestBase

### Community 18 - "fixtures.ts"
Cohesion: 0.05
Nodes (42): bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, BOOKING_ID, bookingView() (+34 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "BookingWebPactVerificationTest"
Cohesion: 0.12
Nodes (10): Chưa kiểm (Task 6), Consumer (measured, `npm run test:pact`), Cổng (measured), Lệch so với kế hoạch (Task 6), Provider (measured), Task 6 – Pact: consumer web và provider `booking-rest` (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`) (+2 more)

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)"
Cohesion: 0.12
Nodes (15): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Lệch so với kế hoạch (Task 8), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`) (+7 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.17
Nodes (4): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.05
Nodes (19): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), Test đỏ trước (measured), BookingApplication, FailureReply (+11 more)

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
Nodes (13): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+5 more)

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.15
Nodes (5): Task 5 – seat-inventory nối vào thư viện, facts, SecurityTest, Hold, HoldServiceTest, SeatFactsTest

### Community 43 - "services"
Cohesion: 0.13
Nodes (14): name, image, mem_limit, ports, profiles, mem_limit, ports, profiles (+6 more)

### Community 44 - "Reason"
Cohesion: 0.13
Nodes (13): InvalidRequest, Reason, BODY_NOT_OBJECT, EVENT_ID, KEY_MISSING, KEY_VALUE, MALFORMED, SEAT_COUNT (+5 more)

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.50
Nodes (4): dev.ticketpool:booking, dev.ticketpool:messaging, dev.ticketpool:payment, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.24
Nodes (17): environment, BOOKING_URI, CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI (+9 more)

### Community 47 - "environment"
Cohesion: 0.12
Nodes (17): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+9 more)

### Community 48 - "gateway"
Cohesion: 0.18
Nodes (11): condition, booking, keycloak, seat-inventory, depends_on, mem_limit, ports, profiles (+3 more)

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
Cohesion: 0.25
Nodes (11): build, context, dockerfile, build, mem_limit, ports, profiles, build (+3 more)

### Community 53 - "Saga.java"
Cohesion: 0.09
Nodes (11): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+3 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.08
Nodes (32): Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27), Test đỏ trước (measured), Hạn thanh toán: `deadline_at` có đúng là lúc Deadline làm hỏng khoản thanh toán không (+24 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "types.ts"
Cohesion: 0.09
Nodes (27): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 2: API client, wire types, error mapping (M), Types and files, apiGet(), createEventsApi() (+19 more)

### Community 60 - "BookingMessages"
Cohesion: 0.14
Nodes (12): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Chưa kiểm (Task 9), Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), Răng (measured), Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27), Test đỏ trước (measured), BookingCancelled (+4 more)

### Community 61 - "Seed"
Cohesion: 0.08
Nodes (13): Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), BookingRepository, Created (+5 more)

### Community 62 - "idempotencyKeys.ts"
Cohesion: 0.09
Nodes (21): BookingState, CreateBookingBody, EVENT_ID, createIdempotencyStore(), read(), without(), write(), draftFingerprint() (+13 more)

### Community 63 - "Lệch so với kế hoạch (Task 4)"
Cohesion: 0.08
Nodes (36): Task 9: UI seat status and polling, Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Bàn giao từ Task 4 (trạng thái), Chưa kiểm (Task 4), Chưa kiểm (Task 5), Decisions, Kiểm tra trên trình duyệt thật (measured, không commit), Lệch so với kế hoạch (Task 4) (+28 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.07
Nodes (51): Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, react, react-dom, react-router, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1 (+43 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 70 - "Cấu trúc file"
Cohesion: 0.10
Nodes (19): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+11 more)

### Community 71 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.13
Nodes (27): 3.3 Sự kiện ghế (cho realtime), Vị trí trong hệ thống, Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Quy ước cho mọi task, Task 0: Mốc, môi trường, ADR 0010 khung (S, PR A), Task 10: Tài liệu, ADR 0010, Errata 4b-2 (M, PR B) (+19 more)

### Community 72 - "FakeCatalogClient"
Cohesion: 0.10
Nodes (8): Task 7: web layer, security, ArchUnit, Teeth evidence, CatalogEventNotFoundException, CatalogUnavailableException, RestCatalogClient, FakeCatalogConfig, FakeCatalogClient, JwtRoleWiringTest

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "MessagingConfiguration"
Cohesion: 0.13
Nodes (6): 8. Đưa phần dùng chung lên libs/messaging (4b-1), EnvelopeCodec, Inbox, KafkaOutboxPublisher, MessagingConfiguration, OutboxWriter

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 77 - "presentBooking.test.ts"
Cohesion: 0.08
Nodes (39): BookingView, BookingStatus(), BookingStatusProps, CancelControl(), estimateSkewMs(), formatClock(), secondsLeft(), NOW (+31 more)

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.19
Nodes (4): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, SeatCommandKafkaTest

### Community 80 - "BookingController.java"
Cohesion: 0.11
Nodes (3): BookingController, EventController, InventoryController

### Community 81 - ".run"
Cohesion: 0.20
Nodes (5): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), BookingProperties, Deadline, SagaRunnerLoggingTest, LockedBooking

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

### Community 86 - "ExpirySweeper"
Cohesion: 0.20
Nodes (4): ExpirySweeper, OpenSaleService, SeatSnapshotService, HoldRepository

### Community 87 - "org.springframework.context.annotation.Bean"
Cohesion: 0.25
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 88 - "OutboxRelayTest"
Cohesion: 0.33
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 90 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 91 - "BookingRestTest.java"
Cohesion: 0.09
Nodes (5): KeycloakLikeTokens, AcceptAnyToken, MessagingSchemaDriftTest, SecurityTest, KeycloakLikeTokens

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "BookingService.java"
Cohesion: 0.10
Nodes (5): BookingException, InvalidToken, KeyReused, NotCancellable, NotFound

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

### Community 98 - "InventoryIntegrationTest"
Cohesion: 0.17
Nodes (9): Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, SeatSnapshot, Row, Section, ConfirmSweeperRaceTest, InventoryIntegrationTest, SeatSnapshotServiceTest (+1 more)

### Community 99 - "uuid"
Cohesion: 0.05
Nodes (11): EventLayout, CreateEventRequest, EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException (+3 more)

### Community 100 - "PaymentRepository"
Cohesion: 0.15
Nodes (3): PaymentCompleter, PaymentReplyPublisher, PaymentRepository

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "DeadlineServiceTest"
Cohesion: 0.15
Nodes (13): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+5 more)

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.12
Nodes (22): Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Số đo (measured), Task 7b – Message Pact: seat-inventory và payment đọc lệnh của booking (2026-12-27), Test đỏ trước (measured), BookingEvent (+14 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 108 - "BookingIntegrationTest"
Cohesion: 0.14
Nodes (13): Not verified, Phase 4c – UI hold and pay flow Implementation Plan, PR split, Self-review, Task 0: Baseline and ADR 0011 skeleton (S), Task 1: Expose `holdExpiresAt` (S, Java), Task 4: Booking flow logic (L), Task 6: Pact, web consumer and booking provider (M) (+5 more)

### Community 109 - "SagaInput"
Cohesion: 0.08
Nodes (31): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 9. Kiểm chứng (+23 more)

### Community 110 - "SagaRunnerTest"
Cohesion: 0.15
Nodes (3): BookingService, Cancel, SagaRunnerTest

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.21
Nodes (11): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured) (+3 more)

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.12
Nodes (16): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, Kết luận phase 4b-1 (2026-12-26), Lần chạy CI đầu tiên của PR #3 (2026-12-26), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt), Lệch so với kế hoạch ở Task 8 (đã sửa tại chỗ, thay đổi nhỏ nhất), Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test) (+8 more)

### Community 116 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.17
Nodes (5): Sau review đối kháng (2026-12-21), Text, LogText, Bounded, SeatKey

### Community 117 - "org.testcontainers.postgresql.PostgreSQLContainer"
Cohesion: 0.17
Nodes (4): TestcontainersConfig, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

### Community 118 - "CatalogClient"
Cohesion: 0.29
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 119 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.14
Nodes (14): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3. seat-inventory, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c) (+6 more)

### Community 121 - "BookingRestTest"
Cohesion: 0.18
Nodes (10): Errata 4b-2, Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 5), Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Lệch so với kế hoạch (Task 1) (+2 more)

### Community 122 - "Event"
Cohesion: 0.14
Nodes (7): RowLayout, SectionLayout, Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 125 - ".json"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 127 - "org.springframework.transaction.PlatformTransactionManager"
Cohesion: 0.11
Nodes (11): MalformedMessageException, DeadlineService, ReplyService, SagaRunner, ReplyHandler, ReplyListener, PaymentCommandHandler, PaymentCommandListener (+3 more)

### Community 129 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.11
Nodes (19): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Chưa kiểm (Task 7a), Chạy pact nhiều lần (measured), Helper môi trường (ngoài repo), Lần chạy CI đầu tiên của PR A (2026-12-27), Lần chạy CI đầu tiên của PR B (2026-12-27), Lệch so với kế hoạch (Task 0) (+11 more)

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - ".charge"
Cohesion: 0.13
Nodes (12): Vì sao đúng một lần và vì sao không tính tiền hai lần, ChargeRequest, Payment, PaymentOutcome, Failed, Pending, Refunded, Succeeded (+4 more)

### Community 132 - "client.ts"
Cohesion: 0.10
Nodes (25): Lệch so với kế hoạch (Task 2), bookingApi, createBookingApi(), bookingUrl(), api(), ApiError, ApiProblem, apiRequest() (+17 more)

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.08
Nodes (5): ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 139 - "WireEdgeTest"
Cohesion: 0.05
Nodes (42): Phát hiện, việc đã làm, việc còn mở, ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (Task 2), Chưa kiểm (Task 3), Chưa kiểm (Task 7), Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật) (+34 more)

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "seatSelection.ts"
Cohesion: 0.11
Nodes (24): PaymentTestToken, BookingPanel(), BookingPanelProps, Props, renderPanel(), CancelControlProps, DEFAULT_PAYMENT_TOKEN, PAYMENT_TEST_MODES (+16 more)

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui)"
Cohesion: 0.21
Nodes (9): Chưa kiểm và ghi chú cho task sau (Task 1), Java (services/booking), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`) (+1 more)

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "SeatRepository"
Cohesion: 0.07
Nodes (20): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+12 more)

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

### Community 153 - "SagaTableTest"
Cohesion: 0.12
Nodes (9): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), SagaTableTest, Exp, Pair (+1 more)

### Community 154 - "org.springframework.http.ProblemDetail"
Cohesion: 0.17
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 155 - "PaymentMessages"
Cohesion: 0.13
Nodes (6): OutboxPaymentReplyPublisher, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 157 - "DeadlineScheduler"
Cohesion: 0.20
Nodes (6): DeadlineScheduler, MessagingWiring, CompleterScheduler, MessagingWiring, MessagingWiring, SweeperScheduler

### Community 158 - "README.md"
Cohesion: 0.16
Nodes (7): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định, Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4b-2, Kiến trúc TicketPool theo từng giai đoạn

### Community 159 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 160 - "EventService.java"
Cohesion: 0.11
Nodes (8): EventService, EventSummary, PageResult, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 161 - "TicketPool"
Cohesion: 0.18
Nodes (11): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Run it, Status (+3 more)

### Community 163 - "PaymentCommandKafkaTest"
Cohesion: 0.20
Nodes (6): Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch), Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Spike C – sự kiện từ repo và stack, Sự kiện khác (từ đọc code, ngoài spike), Verified facts (đọc trước khi làm), PaymentCommandKafkaTest

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 168 - "Sau review đối kháng 4b-1"
Cohesion: 0.25
Nodes (8): F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate, Những gì reviewer KHÔNG thử, và lần sửa này cũng không thử, Sau review đối kháng 4b-1, Số đo cuối

### Community 169 - "Task 7b – Đếm ngược theo hạn thanh toán thật (2026-12-27)"
Cohesion: 0.25
Nodes (8): Chưa kiểm (Task 7b), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với yêu cầu của người điều phối và kế hoạch, Pact, Quyết định cũ bị thay thế (kế hoạch không sửa; mục Task 1 và Task 7 phía trên giữ nguyên làm lịch sử), Task 7b – Đếm ngược theo hạn thanh toán thật (2026-12-27), Web

### Community 170 - "OutboxRelayLoop"
Cohesion: 0.14
Nodes (6): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxRelayLoop

### Community 171 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.33
Nodes (5): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 8 – Compose, chạy thật, đo bộ nhớ

### Community 172 - "Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)"
Cohesion: 0.33
Nodes (6): Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chạy lại các script verify trên stack thật (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Kiểm chéo tài liệu (measured), Lệch so với kế hoạch ở Task 10, Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 175 - "dev.ticketpool.messaging.OutboxWriter"
Cohesion: 0.20
Nodes (7): SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher, SeatFact, SeatReleasedFact

### Community 176 - "booking.spec.ts"
Cohesion: 0.13
Nodes (12): Lệch so với kế hoạch (Task 7), @playwright/test, [beforeClock = '', afterClock = ''], COUNTDOWN, COUNTDOWN_NEAR_TWO_MINUTES, countdownShowing(), escapeRegExp(), loginAs() (+4 more)

### Community 177 - "Event"
Cohesion: 0.29
Nodes (3): CreateEventCommand, EventDetail, VenueRef

### Community 180 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.06
Nodes (13): Task 2 – Khung libs/messaging, đóng gói, envelope, Chạy pact nhiều lần (measured), Số đo (measured), Envelope, EnvelopeCodecTest, Money, Sample, PaymentReplyPactTest (+5 more)

### Community 183 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.15
Nodes (5): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestHash, RequestLimits, RequestHashTest

### Community 185 - "JwtRoleWiringTest"
Cohesion: 0.33
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), JwtRoleWiringTest, FakeKeycloak

### Community 186 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 187 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.25
Nodes (7): Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.22
Nodes (8): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

### Community 192 - "RefundFailed"
Cohesion: 0.14
Nodes (14): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quét chỗ trống (+6 more)

### Community 193 - "booking"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, booking

## Knowledge Gaps
- **48 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+43 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1012 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **44 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `EventDetailPage.test.tsx` to `client.ts`, `BookingIntegrationTest`, `presentBooking.test.ts`, `types.ts`, `idempotencyKeys.ts`, `Lệch so với kế hoạch (Task 4)`?**
  _High betweenness centrality (0.121) - this node is a cross-community bridge._
- **Are the 48 inferred relationships involving `Seed` (e.g. with `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` and `.twoTransactionsLockingOneBookingSerialize()`) actually correct?**
  _`Seed` has 48 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _48 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `Verified facts` connect `BookingIntegrationTest` to `EventDetailPage.test.tsx`, `WireEdgeTest`, `Booking`, `tools.jackson.databind.JsonNode`, `Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)`, `BookingCommandPactVerificationTest`, `Seed`?**
  _High betweenness centrality (0.111) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `BookingIntegrationTest` connect `BookingIntegrationTest` to `DeadlineServiceTest`, `JwtRoleWiringTest`, `BookingOutboxTest`, `.openEvent`, `WireEdgeTest`, `org.junit.jupiter.api.BeforeEach`, `SagaRunnerTest`, `Row`, `BookingWebPactVerificationTest`, `MessagingSchemaDriftTest`, `BookingRestTest`, `org.junit.jupiter.params.ParameterizedTest`, `BookingCommandPactVerificationTest`, `Seed`, `org.springframework.transaction.PlatformTransactionManager`?**
  _High betweenness centrality (0.051) - this node is a cross-community bridge._