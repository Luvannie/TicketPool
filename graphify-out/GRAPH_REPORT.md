# Graph Report - TicketPool  (2026-12-27)

## Corpus Check
- 470 files · ~357,607 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 17 file(s) not represented in the graph (top: (none) 12, .xml 3, .example 1)

## Summary
- 4952 nodes · 14692 edges · 234 communities (178 shown, 56 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 2693 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `e92c94a3`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- package.json
- environment
- autowired
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- EventDetailPage.tsx
- File structure
- Booking
- usePolling
- BookingPage.test.tsx
- compilerOptions
- WireEdgeTest
- duration
- compilerOptions
- File structure
- Cấu trúc file
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- ReplyHandlerTest
- spring
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- RealtimeStreamingTest
- .read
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
- PaymentCommandHandlerTest.java
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- seat-inventory
- seatStream.test.ts
- verify-phase4a.sh
- Booking
- EventApiTest
- properties
- demo-inventory.sh
- StreamHubTest
- Seed
- PaymentCommandKafkaTest
- createIdempotencyStore
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- useSeatMap.test.tsx
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- SeatRepository
- verify-phase3.sh
- InventoryException
- booking.spec.ts
- dev.ticketpool.realtime.app.StreamHub
- File structure
- 2. Verified facts
- Giai đoạn 3: seat-inventory
- dev.ticketpool.messaging.Envelope
- properties
- SeatCommandKafkaTest
- EventService
- useCreateBooking.ts
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- org.junit.jupiter.params.provider.ValueSource
- FactConsumerKafkaTest
- OutboxRelayTest
- Event
- BookingWebPactVerificationTest
- org.springframework.context.annotation.Bean
- inventory
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- .require
- .await
- PaymentRepository
- payment/src/main/resources/application.yaml
- Task 4
- consumer
- kafka
- BookingOutboxTest
- spring
- steps
- org.junit.jupiter.api.BeforeEach
- FactConsumer
- BookingRepositoryTest
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- Subscription
- Reason
- SectionRepository
- InventoryReplyPactVerificationTest
- Golden
- autowired
- SeatChange
- Saga.java
- .charge
- ADR 0010 – Phase 4b-2 deviations and measured results
- seatSelection.ts
- PaymentCommandHandlerTest
- inventory/web/ProblemAdvice.java
- AcceptNegotiationTest
- org.slf4j.Logger
- spring
- AccessTest
- StreamHubStressTest
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- au.com.dius.pact.consumer.junit5.PactTestFor
- HoldStatus
- Reason
- properties
- HoldConcurrencyTest
- seatStatus.ts
- management
- booking/src/main/resources/application.yaml
- org.apache.kafka.clients.admin.NewTopic
- consumer
- EventDetailPage.tsx
- kafka
- spring
- jwt
- deadline
- org.junit.jupiter.params.ParameterizedTest
- org.springframework.http.ProblemDetail
- ReplyPublisherTest
- SeatFactsTest
- org.springframework.context.annotation.Configuration
- README.md
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- InputLimitsTest
- TicketPool
- useSeatMap.ts
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- .outboxRows
- ADR 0003: Phase 2 deviations from the plan
- .truncate
- BookingViewTest
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- .seatsReleased
- ADR 0007 – Phase 4a deviations and measured results
- SagaInvariantsTest
- .send
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- architecture/README.md
- RoutesTest
- RefundFailed
- org.springframework.context.annotation.Configuration
- realtime.yml
- SagaInput
- PaymentCompleter
- ProblemEdgeTest
- .write
- Tasks
- .get
- ADR 0007 – Phase 4a deviations and measured results
- apiGet
- BookingController.java
- dev.ticketpool.messaging.Envelope
- Resource baseline (phase 1)
- PaymentFailure
- PaymentReplyPactVerificationTest
- StreamAuthTest
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- MessagingConfiguration
- ProblemAdviceLoggingTest
- SmallStreams
- Task 6
- .open
- Giai đoạn 4b-2: booking service
- CapacityExceededException
- gateway/SecurityConfig.java
- ShutdownTest
- RealmRoleConverterTest
- Giai đoạn 4b-2 – booking service Implementation Plan
- org.junit.jupiter.api.Test
- BookingCommandPactVerificationTest
- PaymentMessages.java
- io.micrometer.core.instrument.MeterRegistry
- SeatStatus
- Sau review đối kháng 4b-1
- Task 7b – Đếm ngược theo hạn thanh toán thật (2026-12-27)
- StreamIT
- SseFramesTest
- ReplyPublisherTest
- org.springframework.context.annotation.Configuration
- FakeCatalogClient
- realtime
- Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)
- seat-inventory
- Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này)
- JwtRoleWiringTest
- Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27)
- PaymentStatus
- RandomGenerator
- .emit
- InvalidEventIdException
- au.com.dius.pact.core.model.annotations.Pact
- java.util.regex.Pattern
- scripts
- list

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `WireEdgeTest` - 46 edges
4. `BookingRepositoryTest` - 41 edges
5. `FactConsumerKafkaTest` - 40 edges
6. `DeadlineServiceTest` - 40 edges
7. `ReplyHandlerTest` - 38 edges
8. `vitest` - 38 edges
9. `SeatCommandKafkaTest` - 36 edges
10. `usePolling()` - 36 edges

## Surprising Connections (you probably didn't know these)
- `Polling baseline (measured, n = 3, F7 repeated in this tree)` --references--> `usePolling()`  [INFERRED]
  docs/adr/0013-phase5a-deviations.md → web/src/hooks/usePolling.ts
- `Live check (optional, measured, one run, one machine)` --references--> `usePolling()`  [INFERRED]
  docs/adr/0013-phase5a-deviations.md → web/src/hooks/usePolling.ts
- `Số đo (measured)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java

## Import Cycles
- None detected.

## Communities (234 total, 56 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.14
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.20
Nodes (12): depends_on, event-catalog, kafka, postgres, condition, depends_on, condition, depends_on (+4 more)

### Community 3 - "package.json"
Cohesion: 0.09
Nodes (29): jsdom, oxlint, @pact-foundation/pact, @testing-library/jest-dom, @testing-library/user-event, @types/node, @types/react, @types/react-dom (+21 more)

### Community 4 - "environment"
Cohesion: 0.11
Nodes (19): KAFKA_ADVERTISED_LISTENERS, KAFKA_AUTO_CREATE_TOPICS_ENABLE, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS (+11 more)

### Community 5 - "autowired"
Cohesion: 0.09
Nodes (4): CreateEventRequest, PactVerificationTest, AcceptAnyToken, FactJson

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

### Community 14 - "EventDetailPage.tsx"
Cohesion: 0.07
Nodes (32): BookingState, CreateBookingBody, EventDetail, Page, PaymentTestToken, RowLayout, SectionLayout, ADR-0012 (+24 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "Booking"
Cohesion: 0.18
Nodes (4): SeatsConfirmFailed, SagaRunnerLoggingTest, LockedBooking, SagaSamples

### Community 17 - "usePolling"
Cohesion: 0.05
Nodes (64): Task 9: UI seat status and polling, ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Bàn giao từ Task 4 (trạng thái), Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 4) (+56 more)

### Community 18 - "BookingPage.test.tsx"
Cohesion: 0.04
Nodes (47): bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, BOOKING_ID, bookingView() (+39 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "WireEdgeTest"
Cohesion: 0.24
Nodes (5): Phát hiện, việc đã làm, việc còn mở, Not verified, Not verified, WireEdgeTest, Reply

### Community 21 - "duration"
Cohesion: 0.05
Nodes (4): KafkaTestSupport, TestInfra, NotReadyException, RealtimeMessages

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "Cấu trúc file"
Cohesion: 0.10
Nodes (19): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+11 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "booking/config/SecurityConfig.java"
Cohesion: 0.17
Nodes (4): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "ReplyHandlerTest"
Cohesion: 0.06
Nodes (19): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), Test đỏ trước (measured), BookingApplication, FailureReply (+11 more)

### Community 28 - "spring"
Cohesion: 0.05
Nodes (38): name, enable-auto-commit, properties, health, web, include, enabled, filter (+30 more)

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 33 - ".read"
Cohesion: 0.24
Nodes (3): EnvelopeCodecTest, Money, Sample

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.13
Nodes (8): Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, ConfirmSweeperRaceTest, HoldServiceTest, InventoryIntegrationTest, SeatSnapshotServiceTest, SweeperTest

### Community 43 - "services"
Cohesion: 0.13
Nodes (14): mem_limit, ports, profiles, restart, name, mem_limit, ports, profiles (+6 more)

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.40
Nodes (5): dev.ticketpool:booking, dev.ticketpool:messaging, dev.ticketpool:payment, dev.ticketpool:realtime, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.22
Nodes (19): environment, BOOKING_URI, CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI (+11 more)

### Community 47 - "environment"
Cohesion: 0.12
Nodes (17): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+9 more)

### Community 48 - "gateway"
Cohesion: 0.15
Nodes (13): condition, booking, keycloak, realtime, seat-inventory, depends_on, mem_limit, ports (+5 more)

### Community 49 - "postgres"
Cohesion: 0.25
Nodes (8): POSTGRES_PASSWORD, environment, image, mem_limit, ports, profiles, volumes, postgres

### Community 50 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 51 - "healthcheck"
Cohesion: 0.21
Nodes (14): interval, retries, start_period, test, timeout, healthcheck, healthcheck, healthcheck (+6 more)

### Community 52 - "seat-inventory"
Cohesion: 0.24
Nodes (12): build, context, dockerfile, build, mem_limit, ports, profiles, build (+4 more)

### Community 53 - "seatStream.test.ts"
Cohesion: 0.06
Nodes (42): ADR-0010, Deviations from the plan, and decisions where it is silent, Handoff to Task 8 (requirements the hook must meet; nothing here is built yet), Not verified in Task 7, Red run (measured), Requirements carried from Tasks 5 and 6, and where they are enforced, Task 7, Teeth (measured; the new files were `git add`ed first, because `git diff` of an untracked file is always empty; after every mutation the file was written back from the text read before and `git diff --stat` on it was empty) (+34 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.11
Nodes (28): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27) (+20 more)

### Community 56 - "EventApiTest"
Cohesion: 0.14
Nodes (4): EventApiTest, EventServiceTest, IntegrationTest, QueryCountTest

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "StreamHubTest"
Cohesion: 0.17
Nodes (6): Design as built, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; runs with `-Dtest=... -Dsurefire.failIfNoSpecifiedTests=false`; the stress rows are the final test, the others of the final unit tests), Seats, StreamHub, StreamLimits, StreamHubTest

### Community 60 - "Seed"
Cohesion: 0.06
Nodes (23): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+15 more)

### Community 62 - "createIdempotencyStore"
Cohesion: 0.20
Nodes (13): Task 0: Baseline and ADR 0011 skeleton (S), Task 1: Expose `holdExpiresAt` (S, Java), Task 4: Booking flow logic (L), Task 6: Pact, web consumer and booking provider (M), Task 7: Playwright flows and screenshots (M), Task 8: Docs, ADR 0011, final gate (M), Tasks, bodyOf() (+5 more)

### Community 63 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.15
Nodes (5): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestHash, RequestLimits, RequestHashTest

### Community 64 - "useSeatMap.test.tsx"
Cohesion: 0.10
Nodes (31): elapse(), event, flush(), json(), layout, removeUser, renderLive(), renderPage() (+23 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 67 - "SeatRepository"
Cohesion: 0.14
Nodes (4): Task 5: concurrency tests, Teeth evidence, HoldRepository, SeatRepository

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "InventoryException"
Cohesion: 0.08
Nodes (9): EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException (+1 more)

### Community 70 - "booking.spec.ts"
Cohesion: 0.05
Nodes (49): Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (Task 7), Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật), Lệch so với kế hoạch (Task 7), Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured) (+41 more)

### Community 72 - "dev.ticketpool.realtime.app.StreamHub"
Cohesion: 0.08
Nodes (8): Behaviour as built, Design as built, KafkaConsumerConfig, RealtimeProperties, StreamClosedLog, StreamConfig, StreamShutdown, MutableClock

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "2. Verified facts"
Cohesion: 0.25
Nodes (14): Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), 1. Sub-phase split, 2. Verified facts, 4. 5b notification (ADR level), 5. 5c waiting room and rate limit (ADR level), 6. Risks and honest limits, 7. Not verified (state when written) (+6 more)

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 77 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.14
Nodes (7): ReplyHandler, ReplyListener, OutboxPaymentReplyPublisher, PaymentCommandListener, OutboxSeatEventPublisher, SeatCommandHandler, SeatCommandListener

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.24
Nodes (3): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, SeatCommandKafkaTest

### Community 80 - "EventService"
Cohesion: 0.15
Nodes (7): CreateEventCommand, EventDetail, EventService, EventSummary, PageResult, VenueRef, EventController

### Community 81 - "useCreateBooking.ts"
Cohesion: 0.04
Nodes (66): Chưa kiểm (sau phản biện), Chưa kiểm (Task 2), Cổng sau sửa (measured, cây `feat/phase4c-ui` sau commit `1be0374`), Lệch so với kế hoạch (Task 2), Nhóm 1 – yêu cầu tạo chưa biết kết quả không bao giờ dẫn tới booking thứ hai (`587b4cc`), Nhóm 2 – poll (`1c83a54`), Nhóm 3 – REFUNDING (`403fc1d`), Nhóm 4 – nút ghế (`811c526`) (+58 more)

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

### Community 87 - "FactConsumerKafkaTest"
Cohesion: 0.20
Nodes (3): Notes for Task 5, Teeth (measured; the mutated file was restored each time and `git diff -- <file>` was empty afterwards, bytes 0), FactConsumerKafkaTest

### Community 88 - "OutboxRelayTest"
Cohesion: 0.17
Nodes (6): Task 4 – Relay, OutboxRelay, Row, OutboxRelayLoop, OutboxRelayTest, Recording

### Community 89 - "Event"
Cohesion: 0.11
Nodes (8): RowLayout, SectionLayout, Event, EventRepository, EventStatus, DRAFT, PUBLISHED, Venue

### Community 90 - "BookingWebPactVerificationTest"
Cohesion: 0.17
Nodes (9): Chưa kiểm (Task 6), Consumer (measured, `npm run test:pact`), Cổng (measured), Lệch so với kế hoạch (Task 6), Provider (measured), Task 6 – Pact: consumer web và provider `booking-rest` (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`) (+1 more)

### Community 91 - "org.springframework.context.annotation.Bean"
Cohesion: 0.08
Nodes (15): Task 7: web layer, security, ArchUnit, Teeth evidence, Tokens, KeycloakLikeTokens, TestcontainersConfig, FakeKeycloak, TestcontainersConfig, AnyBearerIsAJwt (+7 more)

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

### Community 97 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.29
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 98 - ".require"
Cohesion: 0.16
Nodes (3): Frame, StreamClosingTest, StreamEndpointTest

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "Task 4"
Cohesion: 0.08
Nodes (26): ADR 0013 – Phase 5a deviations and measured results, Counts (measured), Deviations from the plan, Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Disk (measured, `df -h`), Findings that are not fixed (for the controller), Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before") (+18 more)

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.17
Nodes (16): Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), BookingEvent, Cancelled, Confirmed, Expired, Failed, BookingOutbox (+8 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 108 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.10
Nodes (3): Capture, StreamClosedLogTest, Capture

### Community 110 - "BookingRepositoryTest"
Cohesion: 0.07
Nodes (16): Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), Java (services/booking) (+8 more)

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.21
Nodes (11): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured) (+3 more)

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.12
Nodes (16): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, Kết luận phase 4b-1 (2026-12-26), Lần chạy CI đầu tiên của PR #3 (2026-12-26), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt), Lệch so với kế hoạch ở Task 8 (đã sửa tại chỗ, thay đổi nhỏ nhất), Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test) (+8 more)

### Community 114 - "Subscription"
Cohesion: 0.14
Nodes (9): Deviations from the plan, and decisions where it is silent, Not verified in Task 3, Red run (measured), Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), Task 3, StreamEvent, Resync, Subscription (+1 more)

### Community 115 - "Reason"
Cohesion: 0.12
Nodes (13): InvalidRequest, Reason, BODY_NOT_OBJECT, EVENT_ID, KEY_MISSING, KEY_VALUE, MALFORMED, SEAT_COUNT (+5 more)

### Community 119 - "autowired"
Cohesion: 0.16
Nodes (3): EventLayout, CompleterSchedulerTest, PaymentIntegrationTest

### Community 120 - "SeatChange"
Cohesion: 0.10
Nodes (14): Decisions where the plan is silent, and deviations, Not verified in Task 2, Red run (measured), Task 2, SeatChange, CloseReason, CLIENT, ERROR (+6 more)

### Community 121 - "Saga.java"
Cohesion: 0.06
Nodes (21): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), BookingState, CANCELLED, CONFIRMED, CONFIRMING (+13 more)

### Community 122 - ".charge"
Cohesion: 0.27
Nodes (8): Vì sao đúng một lần và vì sao không tính tiền hai lần, ChargeRequest, Payment, PaymentOutcome, Failed, Pending, PaymentService, PaymentConcurrencyTest

### Community 123 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.10
Nodes (20): ADR 0010 – Phase 4b-2 deviations and measured results, Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 7a), Chưa kiểm (Task 7b), Chạy pact nhiều lần (measured), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Helper môi trường (ngoài repo), Lần chạy CI đầu tiên của PR A (2026-12-27) (+12 more)

### Community 124 - "seatSelection.ts"
Cohesion: 0.19
Nodes (12): Task 3: Seat selection (M), emptySelection, MAX_SEATS, SeatSelection, SelectionAction, SelectionNotice, selectionReducer(), run() (+4 more)

### Community 127 - "inventory/web/ProblemAdvice.java"
Cohesion: 0.17
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 129 - "org.slf4j.Logger"
Cohesion: 0.10
Nodes (8): BookingProperties, Deadline, BookingService, ReplyService, Cancel, SagaRunner, Props, SagaRunnerTest

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "AccessTest"
Cohesion: 0.19
Nodes (9): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 5), Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Lệch so với kế hoạch (Task 1), AccessTest (+1 more)

### Community 133 - "SeatCommandHandlerTest"
Cohesion: 0.30
Nodes (3): Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 7b và Task 10 tham chiếu), BookingRef, SeatCommandHandlerTest

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.07
Nodes (7): Text, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 138 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.29
Nodes (3): Số đo (measured), PaymentReplyPactTest, SeatInventoryReplyPactTest

### Community 139 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 140 - "Reason"
Cohesion: 0.14
Nodes (5): BookingException, InvalidToken, KeyReused, NotCancellable, NotFound

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "seatStatus.ts"
Cohesion: 0.14
Nodes (19): Lint (oxlint), Chưa kiểm (Task 3), Kiểm tra trên trình duyệt thật (measured, không commit), Lệch so với kế hoạch (Task 3), Task 3 – Chọn ghế: reducer, SeatMap thao tác được bằng bàn phím, SelectionSummary (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured) (+11 more)

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "org.apache.kafka.clients.admin.NewTopic"
Cohesion: 0.19
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "EventDetailPage.tsx"
Cohesion: 0.05
Nodes (63): Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, react, react-dom, react-router, @testing-library/react, vitest, dependencies (+55 more)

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

### Community 154 - "org.springframework.http.ProblemDetail"
Cohesion: 0.23
Nodes (3): ProblemAdvice, ProblemAdvice, UnusableTokenException

### Community 155 - "ReplyPublisherTest"
Cohesion: 0.13
Nodes (6): Bounded, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 156 - "SeatFactsTest"
Cohesion: 0.30
Nodes (3): Task 5 – seat-inventory nối vào thư viện, facts, MessagingSchemaDriftTest, SeatFactsTest

### Community 157 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.31
Nodes (3): DeadlineScheduler, CompleterScheduler, SweeperScheduler

### Community 158 - "README.md"
Cohesion: 0.29
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 159 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+7 more)

### Community 160 - "InputLimitsTest"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 161 - "TicketPool"
Cohesion: 0.18
Nodes (11): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Run it, Status (+3 more)

### Community 162 - "useSeatMap.ts"
Cohesion: 0.10
Nodes (41): Behaviour as built, Deviations from the plan, and decisions where it is silent, Handoff to Task 10 and Task 12, Live check (optional, measured, one run, one machine), Not verified in Task 8, Red runs (measured), Task 8, Teeth (measured; every new file was `git add`ed first, each file written back from the text read before the mutation, `git diff --stat` on it empty afterwards; run on the files named) (+33 more)

### Community 163 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.17
Nodes (12): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1), 9. Kiểm chứng (+4 more)

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.12
Nodes (15): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties (+7 more)

### Community 166 - ".truncate"
Cohesion: 0.14
Nodes (3): Not verified in Task 5, DegradingDeadLetterRecoverer, Degraded

### Community 167 - "BookingViewTest"
Cohesion: 0.23
Nodes (8): Chưa kiểm và ghi chú cho task sau (Task 1), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`), BookingViewTest

### Community 168 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.25
Nodes (7): Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 169 - ".seatsReleased"
Cohesion: 0.09
Nodes (16): Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M), Task 2: Fact mapping and SSE frames (M), Task 3: Subscription and StreamHub (M), Task 4: Kafka fact consumer (L), Task 5: Stream endpoint, security, errors, shutdown, logging (L) (+8 more)

### Community 171 - "SagaInvariantsTest"
Cohesion: 0.28
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 172 - ".send"
Cohesion: 0.29
Nodes (3): RawHttp, Reply, WireEdgeTest

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "architecture/README.md"
Cohesion: 0.15
Nodes (9): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu, Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4c (+1 more)

### Community 175 - "RoutesTest"
Cohesion: 0.20
Nodes (7): Lệch so với kế hoạch (Task 8), Răng (measured), Test đỏ trước (measured, `bash /tmp/tp-4b2/bg.sh t8red2 -pl services/gateway test -Dtest=RoutesTest,BookingRouteSecurityTest`), Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards), Task 6: Gateway route, Compose (M), BookingRouteSecurityTest, RoutesTest

### Community 176 - "RefundFailed"
Cohesion: 0.14
Nodes (14): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quét chỗ trống (+6 more)

### Community 177 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.13
Nodes (6): Chạy pact nhiều lần (measured), CatalogClient, CatalogEventNotFoundException, ClientConfigAccess, ClientConfig, CatalogClientPactTest

### Community 178 - "realtime.yml"
Cohesion: 0.09
Nodes (21): runs-on, steps, jobs, build, name, on, pull_request, push (+13 more)

### Community 179 - "SagaInput"
Cohesion: 0.13
Nodes (22): 4. payment (4b-1), Errata 4b-2, Lần khởi động đầu của booking (measured; chụp một lần, không lặp lại được vì group `booking` đã commit offset), Việc Task 2 để lại cho Task 3 (cả ba đã làm), Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Giai đoạn 4b-1: payment service, Giới hạn đã biết (+14 more)

### Community 181 - "PaymentCompleter"
Cohesion: 0.29
Nodes (3): PaymentCompleter, PaymentReplyPublisher, PaymentCompleterTest

### Community 183 - ".write"
Cohesion: 0.23
Nodes (5): Task 2 – Khung libs/messaging, đóng gói, envelope, Task 5b – DLT de bản ghi lớn và traceId, Task 1: Module skeleton (M), Envelope, OutboxWriterTest

### Community 184 - "Tasks"
Cohesion: 0.22
Nodes (9): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`), Số đo (measured), Task 8 – Compose, gateway và cổng kiểm image (2026-12-27) (+1 more)

### Community 185 - ".get"
Cohesion: 0.23
Nodes (3): BookingController, BookingView, CreateBookingRequest

### Community 186 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.10
Nodes (16): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 8: image, compose, gateway route, verify (+8 more)

### Community 187 - "apiGet"
Cohesion: 0.21
Nodes (6): apiGet(), createEventsApi(), AUTH, pact, createInventoryApi(), inventoryApi

### Community 189 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.17
Nodes (3): BookingCommandsPactTest, SeatsConfirmedReply, SeatsReleasedReply

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.22
Nodes (8): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

### Community 191 - "PaymentFailure"
Cohesion: 0.12
Nodes (11): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+3 more)

### Community 193 - "StreamAuthTest"
Cohesion: 0.20
Nodes (8): Deviations from the plan, and decisions where it is silent, Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures), Red runs (measured), Task 5, Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`), FailureTest, StreamAuthTest, StreamLogTest

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 195 - "MessagingConfiguration"
Cohesion: 0.09
Nodes (7): EnvelopeCodec, Inbox, KafkaOutboxPublisher, MessagingConfiguration, OutboxPublisher, PublishFailedException, OutboxWriter

### Community 198 - "Task 6"
Cohesion: 0.24
Nodes (7): Controller action: build and recreate (measured), Live check through the gateway (measured, one run; event id masked), Not verified in Task 6, Red run (measured), Task 5 concerns, as seen through the gateway, Task 6, RealtimeRouteSecurityTest

### Community 199 - ".open"
Cohesion: 0.11
Nodes (11): Task 6: open sale, CatalogClient, Pact, CatalogLayout, Row, Section, OpenSaleResult, SeatSnapshot, Row, Section (+3 more)

### Community 201 - "Giai đoạn 4b-2: booking service"
Cohesion: 0.20
Nodes (10): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md), Giai đoạn 4b-2: booking service, Giới hạn đã biết, Hạn và `attention`, Khởi động và bộ nhớ, Một booking đi qua hệ thống, Vì sao chỉ có một đường ghi outbox (+2 more)

### Community 205 - "RealmRoleConverterTest"
Cohesion: 0.39
Nodes (3): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest

### Community 206 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.11
Nodes (30): Vị trí trong hệ thống, Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Quy ước cho mọi task, Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch), Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Spike C – sự kiện từ repo và stack (+22 more)

### Community 207 - "org.junit.jupiter.api.Test"
Cohesion: 0.10
Nodes (4): JwtRoleWiringTest, SecurityTest, SecurityTest, InventoryApiTest

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 212 - "Sau review đối kháng 4b-1"
Cohesion: 0.25
Nodes (8): F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate, Những gì reviewer KHÔNG thử, và lần sửa này cũng không thử, Sau review đối kháng 4b-1, Số đo cuối

### Community 213 - "Task 7b – Đếm ngược theo hạn thanh toán thật (2026-12-27)"
Cohesion: 0.25
Nodes (8): Chưa kiểm (Task 7b), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với yêu cầu của người điều phối và kế hoạch, Pact, Quyết định cũ bị thay thế (kế hoạch không sửa; mục Task 1 và Task 7 phía trên giữ nguyên làm lịch sử), Task 7b – Đếm ngược theo hạn thanh toán thật (2026-12-27), Web

### Community 215 - "SseFramesTest"
Cohesion: 0.20
Nodes (3): Ready, SseFrames, SseFramesTest

### Community 217 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.54
Nodes (3): MessagingWiring, MessagingWiring, MessagingWiring

### Community 219 - "realtime"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, realtime

### Community 220 - "Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)"
Cohesion: 0.33
Nodes (6): Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chạy lại các script verify trên stack thật (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Kiểm chéo tài liệu (measured), Lệch so với kế hoạch ở Task 10, Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)

### Community 221 - "seat-inventory"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, seat-inventory

### Community 222 - "Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này)"
Cohesion: 0.40
Nodes (5): Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Spike A – message Pact của pact-jvm 4.7.7 trên Boot 4.2.1 / Jackson 3 (measured-in-scratch), Spike B – consumer của topic do service khác khai báo, topic chưa tồn tại lúc khởi động, Spike C – sự kiện từ repo và stack, Spike D (ngoài đề bài) – schema booking V1 (measured-in-scratch)

### Community 224 - "Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27)"
Cohesion: 0.40
Nodes (5): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Chưa kiểm (Task 9), Răng (measured), Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27), Test đỏ trước (measured)

### Community 226 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 236 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 243 - "list"
Cohesion: 0.08
Nodes (6): MessagingSchemaDriftTest, ExpirySweeper, HoldService, OpenSaleService, SeatEventPublisher, SeatSnapshotService

## Knowledge Gaps
- **62 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+57 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1188 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `usePolling` to `useSeatMap.ts`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `2. Verified facts`, `EventDetailPage.tsx`, `useCreateBooking.ts`, `EventDetailPage.tsx`, `seatStream.test.ts`?**
  _High betweenness centrality (0.083) - this node is a cross-community bridge._
- **Are the 48 inferred relationships involving `Seed` (e.g. with `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` and `.twoTransactionsLockingOneBookingSerialize()`) actually correct?**
  _`Seed` has 48 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _62 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `Envelope` connect `.write` to `PaymentReplyPactVerificationTest`, `.read`, `MessagingConfiguration`, `autowired`, `SeatCommandHandlerTest`, `2. Verified facts`, `Giai đoạn 4b-2 – booking service Implementation Plan`, `usePolling`, `InventoryReplyPactVerificationTest`, `FactConsumerKafkaTest`, `.get`, `dev.ticketpool.messaging.Envelope`?**
  _High betweenness centrality (0.038) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Verified facts` connect `usePolling` to `Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)`, `BookingRepositoryTest`, `BookingCommandPactVerificationTest`, `WireEdgeTest`, `Booking`, `Seed`?**
  _High betweenness centrality (0.033) - this node is a cross-community bridge._