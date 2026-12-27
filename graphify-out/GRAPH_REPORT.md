# Graph Report - TicketPool  (2026-12-27)

## Corpus Check
- 454 files · ~343,772 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 17 file(s) not represented in the graph (top: (none) 12, .xml 3, .example 1)

## Summary
- 4800 nodes · 14303 edges · 227 communities (171 shown, 56 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 2638 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `0aca5fa9`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- package.json
- environment
- org.junit.jupiter.api.BeforeEach
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- BookingPanel.tsx
- File structure
- Booking
- usePolling
- fixtures.ts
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
- org.springframework.context.annotation.Bean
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
- StreamHubTest
- booking.pact.test.ts
- au.com.dius.pact.consumer.junit5.PactTestFor
- createIdempotencyStore
- BookingRepository
- useCreateBooking.test.tsx
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- SeatRepository
- verify-phase3.sh
- InventoryException
- booking.spec.ts
- ReplyKafkaTest
- dev.ticketpool.realtime.app.StreamHub
- File structure
- MessagingConfiguration
- Giai đoạn 3: seat-inventory
- org.junit.jupiter.params.ParameterizedTest
- dev.ticketpool.messaging.Envelope
- properties
- SeatCommandKafkaTest
- EventController.java
- com.tngtech.archunit.lang.ArchRule
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- org.junit.jupiter.params.provider.ValueSource
- FactConsumerKafkaTest
- OutboxRelayTest
- .layout
- BookingWebPactVerificationTest
- uuid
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
- uuid
- FactConsumer
- BookingRepositoryTest
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- SubscriptionTest
- Tokens
- Event
- BookingCommandPactVerificationTest
- Golden
- text.ts
- DeadlineServiceTest
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- PaymentConcurrencyTest.java
- ADR 0010 – Phase 4b-2 deviations and measured results
- EnvelopeCodec
- PaymentCommandHandlerTest
- AcceptNegotiationTest
- org.slf4j.Logger
- spring
- AccessTest
- TestInfra
- SeatCommandHandlerTest
- .body
- booking
- org.springframework.http.ProblemDetail
- Event
- ADR 0007 – Phase 4a deviations and measured results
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
- org.slf4j.Logger
- io.micrometer.core.instrument.MeterRegistry
- ReplyPublisherTest
- org.springframework.boot.autoconfigure.SpringBootApplication
- org.springframework.context.annotation.Configuration
- README.md
- SagaRunnerTest
- InputLimitsTest
- TicketPool
- ADR 0013 – Phase 5a deviations and measured results
- SagaInput
- .outboxRows
- ADR 0003: Phase 2 deviations from the plan
- .truncate
- BookingViewTest
- StreamHubStressTest
- Tasks
- InboxTest
- SagaInvariantsTest
- .send
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- Giai đoạn 1: nền tảng
- autowired
- scripts
- org.springframework.context.annotation.Configuration
- realtime.yml
- SagaInput
- au.com.dius.pact.core.model.annotations.Pact
- .snapshot
- ProblemEdgeTest
- .write
- Tasks
- .open
- JwtRoleWiringTest
- Task 5
- org.springframework.security.oauth2.jwt.Jwt
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- Resource baseline (phase 1)
- PaymentFailure
- .admin
- StreamAuthTest
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- EnvelopeCodec
- ProblemAdviceLoggingTest
- SmallStreams
- SweeperTest
- BookingCommandsPactTest
- Subscription
- dev.ticketpool.messaging.OutboxWriter
- CapacityExceededException
- gateway/SecurityConfig.java
- RealmRoleConverterTest
- PaymentCommandKafkaTest
- org.junit.jupiter.api.Test
- JwtRoleWiringTest
- BookingPropertiesTest.java
- SeatStatus
- LenientTextDeserializer.java
- StreamIT
- SseFramesTest
- ReplyPublisherTest
- CloseReason
- payment/ArchitectureTest.java
- realtime
- Text.java
- seat-inventory
- Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27)
- JwtRoleWiringTest
- Sau review đối kháng 4b-1
- PaymentStatus
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `WireEdgeTest` - 46 edges
4. `BookingRepositoryTest` - 41 edges
5. `FactConsumerKafkaTest` - 40 edges
6. `DeadlineServiceTest` - 40 edges
7. `ReplyHandlerTest` - 38 edges
8. `SeatCommandKafkaTest` - 36 edges
9. `PaymentCommandKafkaTest` - 35 edges
10. `BookingRestTest` - 35 edges

## Surprising Connections (you probably didn't know these)
- `Polling baseline (measured, n = 3, F7 repeated in this tree)` --references--> `usePolling()`  [INFERRED]
  docs/adr/0013-phase5a-deviations.md → web/src/hooks/usePolling.ts
- `Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards)` --references--> `RoutesTest`  [INFERRED]
  docs/adr/0013-phase5a-deviations.md → services/gateway/src/test/java/dev/ticketpool/gateway/RoutesTest.java
- `Số đo (measured)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java

## Import Cycles
- None detected.

## Communities (227 total, 56 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.13
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.20
Nodes (12): depends_on, event-catalog, kafka, postgres, condition, depends_on, condition, depends_on (+4 more)

### Community 3 - "package.json"
Cohesion: 0.06
Nodes (37): jsdom, oxlint, @pact-foundation/pact, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node, @types/react (+29 more)

### Community 4 - "environment"
Cohesion: 0.11
Nodes (19): KAFKA_ADVERTISED_LISTENERS, KAFKA_AUTO_CREATE_TOPICS_ENABLE, KAFKA_CONTROLLER_LISTENER_NAMES, KAFKA_CONTROLLER_QUORUM_VOTERS, KAFKA_HEAP_OPTS, KAFKA_INTER_BROKER_LISTENER_NAME, KAFKA_LISTENER_SECURITY_PROTOCOL_MAP, KAFKA_LISTENERS (+11 more)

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

### Community 14 - "BookingPanel.tsx"
Cohesion: 0.10
Nodes (23): Task 3: Seat selection (M), vitest, BookingPanel(), BookingPanelProps, failed(), Props, renderPanel(), DEFAULT_PAYMENT_TOKEN (+15 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "Booking"
Cohesion: 0.16
Nodes (6): Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hạn thanh toán: `deadline_at` có đúng là lúc Deadline làm hỏng khoản thanh toán không, Booking, SagaRunnerLoggingTest, LockedBooking, SagaSamples

### Community 17 - "usePolling"
Cohesion: 0.06
Nodes (55): Task 9: UI seat status and polling, ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bàn giao từ Task 4 (trạng thái), Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (sau phản biện), Chưa kiểm (Task 2) (+47 more)

### Community 18 - "fixtures.ts"
Cohesion: 0.06
Nodes (34): api(), bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, BOOKING_ID (+26 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "WireEdgeTest"
Cohesion: 0.14
Nodes (15): Phát hiện, việc đã làm, việc còn mở, Not verified, Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md), Giai đoạn 4b-2: booking service, Giới hạn đã biết, Hạn và `attention`, Khởi động và bộ nhớ (+7 more)

### Community 21 - "duration"
Cohesion: 0.04
Nodes (3): NotReadyException, RealtimeMessages, FactJson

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
Nodes (5): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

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

### Community 32 - "RealtimeStreamingTest"
Cohesion: 0.09
Nodes (11): Built (measured unless marked), Controller action: build and recreate (measured), Live check through the gateway (measured, one run; event id masked), Not verified in Task 6, Red run (measured), Task 5 concerns, as seen through the gateway, Task 6, Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards) (+3 more)

### Community 33 - ".read"
Cohesion: 0.19
Nodes (5): Task 2 – Khung libs/messaging, đóng gói, envelope, Envelope, EnvelopeCodecTest, Money, Sample

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.16
Nodes (3): Task 5 – seat-inventory nối vào thư viện, facts, HoldServiceTest, SeatFactsTest

### Community 43 - "services"
Cohesion: 0.13
Nodes (14): mem_limit, ports, profiles, restart, name, mem_limit, ports, profiles (+6 more)

### Community 44 - "org.springframework.context.annotation.Bean"
Cohesion: 0.17
Nodes (4): TestcontainersConfig, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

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

### Community 53 - "Saga.java"
Cohesion: 0.08
Nodes (13): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+5 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.11
Nodes (27): Chưa kiểm, Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27), Test đỏ trước (measured), BookingEvent, Cancelled (+19 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 60 - "booking.pact.test.ts"
Cohesion: 0.08
Nodes (21): createBookingApi(), bookingUrl(), ApiError, apiGet(), ApiProblem, apiRequest(), RequestOptions, Timed (+13 more)

### Community 61 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.19
Nodes (4): Chạy pact nhiều lần (measured), PaymentReplyPactTest, SeatInventoryReplyPactTest, CatalogClientPactTest

### Community 62 - "createIdempotencyStore"
Cohesion: 0.14
Nodes (15): Task 4: Booking flow logic (L), CreateBookingBody, bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint() (+7 more)

### Community 63 - "BookingRepository"
Cohesion: 0.09
Nodes (14): Chuyển giao cho Task sau, Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), BookingRepository (+6 more)

### Community 64 - "useCreateBooking.test.tsx"
Cohesion: 0.06
Nodes (32): Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Chưa kiểm (Task 8), Cổng cuối (measured, cây `feat/phase4c-ui`, HEAD `e10318a` cộng các tệp tài liệu chưa commit), Kiểm tài liệu (measured), Lệch so với kế hoạch (Task 5), Lệch so với kế hoạch (Task 8), Mục "Not verified" của kế hoạch: trạng thái sau Task 8 (danh sách ở cuối tệp giữ nguyên văn bản), Task 8 – Tài liệu, đóng ADR, cổng cuối (2026-12-27, nhánh feat/phase4c-ui, HEAD lúc bắt đầu e10318a) (+24 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 66 - "PaymentCompleterIsolationTest"
Cohesion: 0.19
Nodes (9): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ, Một lệnh Charge đi qua hệ thống, Vì sao đúng một lần và vì sao không tính tiền hai lần, Vòng đời một dòng payment (+1 more)

### Community 67 - "SeatRepository"
Cohesion: 0.07
Nodes (12): Task 5: concurrency tests, Teeth evidence, Sau review đối kháng (2026-12-21), Hold, HoldStatus, ACTIVE, CONFIRMED, RELEASED (+4 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "InventoryException"
Cohesion: 0.06
Nodes (11): CatalogEventNotFoundException, CatalogUnavailableException, EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException (+3 more)

### Community 70 - "booking.spec.ts"
Cohesion: 0.07
Nodes (26): Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (Task 7), Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật), Lệch so với kế hoạch (Task 7), Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured) (+18 more)

### Community 71 - "ReplyKafkaTest"
Cohesion: 0.17
Nodes (8): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), BookingApplication, FailureReply, BookingKafkaTest, ReplyKafkaTest

### Community 72 - "dev.ticketpool.realtime.app.StreamHub"
Cohesion: 0.11
Nodes (6): Behaviour as built, Props, RealtimeProperties, StreamConfig, StreamShutdown, StreamController

### Community 73 - "File structure"
Cohesion: 0.12
Nodes (15): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+7 more)

### Community 74 - "MessagingConfiguration"
Cohesion: 0.06
Nodes (46): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm (Task 8), Chưa kiểm (Task 9), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Hai lần chạy liên tiếp của bản cuối (measured), Image (measured), Lệch so với kế hoạch (Task 8) (+38 more)

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.29
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), ReplyMappingTest, FailureType

### Community 77 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.14
Nodes (5): ReplyHandler, ReplyListener, PaymentCommandListener, SeatCommandHandler, SeatCommandListener

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.24
Nodes (3): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, SeatCommandKafkaTest

### Community 80 - "EventController.java"
Cohesion: 0.13
Nodes (6): CreateEventCommand, EventDetail, EventSummary, PageResult, EventController, EventServiceTest

### Community 81 - "com.tngtech.archunit.lang.ArchRule"
Cohesion: 0.24
Nodes (4): ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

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

### Community 86 - "org.junit.jupiter.params.provider.ValueSource"
Cohesion: 0.19
Nodes (8): Decisions where the plan is silent, and deviations, Not verified in Task 2, Red run (measured), Task 2, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`), Ping, FactMapper, FactMapperTest

### Community 88 - "OutboxRelayTest"
Cohesion: 0.33
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 90 - "BookingWebPactVerificationTest"
Cohesion: 0.09
Nodes (19): Số đo (measured), Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Consumer (measured, `npm run test:pact`), Cổng (measured), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với kế hoạch (Task 6) (+11 more)

### Community 91 - "uuid"
Cohesion: 0.10
Nodes (6): KeycloakLikeTokens, SecurityTest, AcceptAnyToken, SecurityTest, FakeCatalogConfig, KeycloakLikeTokens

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
Cohesion: 0.15
Nodes (3): Open questions of the plan, resolved by tests, Frame, StreamEndpointTest

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "Task 4"
Cohesion: 0.18
Nodes (17): Design as built, Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Findings that are not fixed (for the controller), Not verified in Task 1, Not verified in Task 4, Notes for Task 5, Red run (measured) (+9 more)

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.15
Nodes (16): Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Số đo (measured), Task 7b – Message Pact: seat-inventory và payment đọc lệnh của booking (2026-12-27), Test đỏ trước (measured), BookingOutbox (+8 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 110 - "BookingRepositoryTest"
Cohesion: 0.13
Nodes (4): Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Java (services/booking), Seed, BookingRepositoryTest

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.21
Nodes (11): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured) (+3 more)

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.12
Nodes (16): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, Kết luận phase 4b-1 (2026-12-26), Lần chạy CI đầu tiên của PR #3 (2026-12-26), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt), Lệch so với kế hoạch ở Task 8 (đã sửa tại chỗ, thay đổi nhỏ nhất), Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test) (+8 more)

### Community 114 - "SubscriptionTest"
Cohesion: 0.20
Nodes (4): Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), Resync, MutableClock, SubscriptionTest

### Community 116 - "Event"
Cohesion: 0.15
Nodes (6): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 117 - "BookingCommandPactVerificationTest"
Cohesion: 0.19
Nodes (6): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Task 6: Pact, web consumer and booking provider (M), SeatsHeldReply, BookingCommandPactVerificationTest, PaymentReplyPactVerificationTest, InventoryReplyPactVerificationTest

### Community 119 - "text.ts"
Cohesion: 0.06
Nodes (55): Phase 4c – UI hold and pay flow Implementation Plan, PR split, Types and files, Verified facts, UI: hold and pay flow, BookingOutcome, BookingState, BookingView (+47 more)

### Community 120 - "DeadlineServiceTest"
Cohesion: 0.07
Nodes (19): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+11 more)

### Community 121 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.20
Nodes (8): Chưa kiểm (Task 5), Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 122 - "PaymentConcurrencyTest.java"
Cohesion: 0.18
Nodes (10): ChargeRequest, Payment, PaymentOutcome, Failed, Pending, Refunded, RefundFailed, PaymentService (+2 more)

### Community 123 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.10
Nodes (20): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chạy lại các script verify trên stack thật (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Helper môi trường (ngoài repo), Kiểm chéo tài liệu (measured) (+12 more)

### Community 129 - "org.slf4j.Logger"
Cohesion: 0.13
Nodes (7): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), BookingProperties, Deadline, BookingService, DeadlineService, ReplyService, SagaRunner

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "AccessTest"
Cohesion: 0.23
Nodes (8): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Lệch so với kế hoạch (Task 1), Task 1: Expose `holdExpiresAt` (S, Java), AccessTest

### Community 132 - "TestInfra"
Cohesion: 0.18
Nodes (3): KafkaOutboxPublisher, KafkaOutboxPublisherTest, TestInfra

### Community 133 - "SeatCommandHandlerTest"
Cohesion: 0.30
Nodes (3): Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 7b và Task 10 tham chiếu), BookingRef, SeatCommandHandlerTest

### Community 135 - ".body"
Cohesion: 0.16
Nodes (3): BookingRestTest, CallerIdentityTest, IdempotencyTest

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 137 - "org.springframework.http.ProblemDetail"
Cohesion: 0.07
Nodes (10): LogText, ProblemAdvice, InvalidReferenceException, NotFoundException, ProblemAdvice, LogText, InvalidEventIdException, ProblemAdvice (+2 more)

### Community 138 - "Event"
Cohesion: 0.18
Nodes (6): VenueRef, Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 139 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.33
Nodes (5): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 8 – Compose, chạy thật, đo bộ nhớ

### Community 140 - "Reason"
Cohesion: 0.07
Nodes (18): BookingException, InvalidRequest, InvalidToken, KeyReused, NotCancellable, NotFound, Reason, BODY_NOT_OBJECT (+10 more)

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "seatStatus.ts"
Cohesion: 0.12
Nodes (22): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Chưa kiểm (Task 3), Kiểm tra trên trình duyệt thật (measured, không commit), Lệch so với kế hoạch (Task 3), Task 3 – Chọn ghế: reducer, SeatMap thao tác được bằng bàn phím, SelectionSummary (2026-12-27, nhánh feat/phase4c-ui) (+14 more)

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "org.apache.kafka.clients.admin.NewTopic"
Cohesion: 0.23
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "EventDetailPage.tsx"
Cohesion: 0.06
Nodes (65): Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, react, react-dom, react-router, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1 (+57 more)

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

### Community 153 - "org.slf4j.Logger"
Cohesion: 0.10
Nodes (9): MalformedMessageException, MessagingSchemaDriftTest, MessagingSchemaDriftTest, ExpirySweeper, HoldService, InventoryProperties, OpenSaleService, SeatEventPublisher (+1 more)

### Community 155 - "ReplyPublisherTest"
Cohesion: 0.12
Nodes (7): PaymentReplyPublisher, OutboxPaymentReplyPublisher, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 156 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.21
Nodes (4): EventCatalogApplication, GatewayApplication, PaymentApplication, SeatInventoryApplication

### Community 157 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.19
Nodes (7): DeadlineScheduler, MessagingWiring, PaymentCompleter, CompleterScheduler, MessagingWiring, MessagingWiring, SweeperScheduler

### Community 158 - "README.md"
Cohesion: 0.21
Nodes (4): Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4c, Kiến trúc TicketPool theo từng giai đoạn

### Community 160 - "InputLimitsTest"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 161 - "TicketPool"
Cohesion: 0.18
Nodes (11): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Run it, Status (+3 more)

### Community 162 - "ADR 0013 – Phase 5a deviations and measured results"
Cohesion: 0.12
Nodes (15): ADR 0013 – Phase 5a deviations and measured results, Counts (measured), Deviations from the plan, Disk (measured, `df -h`), Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before"), Not verified, Polling baseline (measured, n = 3, F7 repeated in this tree), Ports and containers (measured, `docker ps`) (+7 more)

### Community 163 - "SagaInput"
Cohesion: 0.12
Nodes (26): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1) (+18 more)

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 166 - ".truncate"
Cohesion: 0.14
Nodes (3): Not verified in Task 5, DegradingDeadLetterRecoverer, Degraded

### Community 167 - "BookingViewTest"
Cohesion: 0.23
Nodes (8): Chưa kiểm và ghi chú cho task sau (Task 1), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`), BookingViewTest

### Community 168 - "StreamHubStressTest"
Cohesion: 0.14
Nodes (9): Design as built, Deviations from the plan, and decisions where it is silent, Not verified in Task 3, Red run (measured), Task 3, StreamClosed, StreamHub, StreamLimits (+1 more)

### Community 169 - "Tasks"
Cohesion: 0.17
Nodes (7): Task 9: Message pact seat-inventory to realtime (M), ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher, SeatFact, SeatReleasedFact

### Community 171 - "SagaInvariantsTest"
Cohesion: 0.29
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 172 - ".send"
Cohesion: 0.27
Nodes (3): RawHttp, Reply, WireEdgeTest

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.25
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 175 - "autowired"
Cohesion: 0.10
Nodes (4): BookingIntegrationTest, BookingRouteSecurityTest, CompleterSchedulerTest, PaymentIntegrationTest

### Community 176 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 177 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.29
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 178 - "realtime.yml"
Cohesion: 0.09
Nodes (21): runs-on, steps, jobs, build, name, on, pull_request, push (+13 more)

### Community 179 - "SagaInput"
Cohesion: 0.11
Nodes (11): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), SagaInput, Deadline, RefundFailed, SagaTableTest (+3 more)

### Community 181 - ".snapshot"
Cohesion: 0.36
Nodes (4): SeatSnapshot, Row, Section, SeatSnapshotServiceTest

### Community 184 - "Tasks"
Cohesion: 0.17
Nodes (12): Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M), Task 1: Module skeleton (M), Task 2: Fact mapping and SSE frames (M), Task 3: Subscription and StreamHub (M), Task 4: Kafka fact consumer (L) (+4 more)

### Community 185 - ".open"
Cohesion: 0.07
Nodes (17): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 6: open sale, CatalogClient, Pact (+9 more)

### Community 187 - "Task 5"
Cohesion: 0.12
Nodes (10): Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures), Red runs (measured), Task 5, Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`), StreamClosedLogTest, SimpleMeterRegistry, FailureTest, ShutdownTest (+2 more)

### Community 188 - "org.springframework.security.oauth2.jwt.Jwt"
Cohesion: 0.12
Nodes (4): BookingController, BookingView, CreateBookingRequest, InventoryController

### Community 189 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.31
Nodes (3): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestLimits

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.22
Nodes (8): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

### Community 191 - "PaymentFailure"
Cohesion: 0.10
Nodes (12): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+4 more)

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 195 - "EnvelopeCodec"
Cohesion: 0.11
Nodes (8): Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Inbox, OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxRelayLoop, OutboxWriter

### Community 198 - "SweeperTest"
Cohesion: 0.24
Nodes (5): Task 7 – Sweeper và race với confirm, ConfirmSweeperRaceTest, InventoryIntegrationTest, MessagingSchemaDriftTest, SweeperTest

### Community 206 - "PaymentCommandKafkaTest"
Cohesion: 0.05
Nodes (59): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+51 more)

### Community 207 - "org.junit.jupiter.api.Test"
Cohesion: 0.13
Nodes (3): RequestHash, RequestHashTest, InventoryApiTest

### Community 208 - "JwtRoleWiringTest"
Cohesion: 0.27
Nodes (4): CatalogLayout, Row, Section, JwtRoleWiringTest

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 215 - "SseFramesTest"
Cohesion: 0.14
Nodes (5): SeatChange, Ready, Seats, SseFrames, SseFramesTest

### Community 217 - "CloseReason"
Cohesion: 0.29
Nodes (7): CloseReason, CLIENT, ERROR, OVERFLOW, RESTART, SHUTDOWN, TOKEN_EXPIRED

### Community 219 - "realtime"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, realtime

### Community 221 - "seat-inventory"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, seat-inventory

### Community 222 - "Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27)"
Cohesion: 0.50
Nodes (4): Chưa kiểm (Task 7a), Chạy pact nhiều lần (measured), Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27), Test đỏ trước (measured)

### Community 223 - "JwtRoleWiringTest"
Cohesion: 0.33
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), JwtRoleWiringTest, FakeKeycloak

### Community 224 - "Sau review đối kháng 4b-1"
Cohesion: 0.25
Nodes (8): F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate, Những gì reviewer KHÔNG thử, và lần sửa này cũng không thử, Sau review đối kháng 4b-1, Số đo cuối

### Community 226 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 229 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

## Knowledge Gaps
- **58 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+53 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1150 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **56 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `EventDetailPage.tsx` to `useCreateBooking.test.tsx`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `MessagingConfiguration`, `usePolling`, `text.ts`?**
  _High betweenness centrality (0.049) - this node is a cross-community bridge._
- **Are the 48 inferred relationships involving `Seed` (e.g. with `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` and `.twoTransactionsLockingOneBookingSerialize()`) actually correct?**
  _`Seed` has 48 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _58 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.12923076923076923 - nodes in this community are weakly interconnected._
- **Why does `WireEdgeTest` connect `WireEdgeTest` to `AcceptNegotiationTest`, `TicketPool`, `AccessTest`, `org.junit.jupiter.api.BeforeEach`, `MessagingConfiguration`, `autowired`, `SagaInput`, `BookingCommandPactVerificationTest`, `text.ts`, `Tasks`, `Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)`, `BookingWebPactVerificationTest`?**
  _High betweenness centrality (0.041) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Envelope` connect `.read` to `SeatCommandHandlerTest`, `MessagingConfiguration`, `uuid`, `PaymentCommandKafkaTest`, `BookingCommandPactVerificationTest`, `FactConsumerKafkaTest`, `.write`, `Tasks`, `uuid`?**
  _High betweenness centrality (0.023) - this node is a cross-community bridge._