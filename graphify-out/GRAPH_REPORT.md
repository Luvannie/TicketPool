# Graph Report - TicketPool  (2026-12-31)

## Corpus Check
- 556 files · ~445,296 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 19 file(s) not represented in the graph (top: (none) 13, .xml 4, .example 1)

## Summary
- 5887 nodes · 17667 edges · 256 communities (206 shown, 50 thin omitted)
- Extraction: 83% EXTRACTED · 17% INFERRED · 0% AMBIGUOUS · INFERRED: 3086 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `1fa7af59`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- EventDetailPage.realtime.test.tsx
- environment
- assertthat
- management
- spring
- spring
- KafkaErrorHandlingTest.java
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- BookingPanel.test.tsx
- File structure
- WireEdgeTest
- ReplyKafkaTest
- BookingPage.test.tsx
- compilerOptions
- booking/web/ProblemAdvice.java
- ProblemAdviceLoggingTest
- compilerOptions
- File structure
- KafkaErrorHandlingTest
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- org.slf4j.Logger
- spring
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- Saga.java
- idempotencyKeys.ts
- verify-phase1.sh
- tsconfig.json
- DeliveryPolicyTest.java
- reset-catalog.md
- dev.ticketpool:event-catalog
- dev.ticketpool:gateway
- dev.ticketpool:ticketpool-parent
- File structure
- .openEvent
- realtime
- SmtpMailSenderTest.java
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- event-catalog
- seatStream.test.ts
- verify-phase4a.sh
- Booking
- org.junit.jupiter.api.Test
- properties
- demo-inventory.sh
- StreamHubTest
- DeadlineServiceTest
- PaymentCommandKafkaTest
- HoldService
- BookingRepositoryTest
- verify-phase5a.sh
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- verify-phase5b.sh
- verify-phase3.sh
- EventDetailPage.tsx
- sse-connections.mjs
- duration
- org.junit.jupiter.params.ParameterizedTest
- File structure
- .write
- Giai đoạn 3: seat-inventory
- PeerSimulator
- seatStatus.ts
- properties
- SeatCommandKafkaTest
- RealtimeStreamingTest
- BookingRestTest
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- FactConsumer
- FactConsumerKafkaTest
- ADR 0010 – Phase 4b-2 deviations and measured results
- SagaRunnerTest
- usePolling
- instant
- inventory
- Tasks
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- .require
- OutboxRelayTest
- org.junit.jupiter.params.provider.ValueSource
- payment/src/main/resources/application.yaml
- InventoryApiTest
- consumer
- kafka
- BookingOutboxTest
- spring
- steps
- org.junit.jupiter.api.BeforeEach
- org.springframework.boot.autoconfigure.SpringBootApplication
- InventoryException
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- Subscription
- package.json
- .create
- StreamIT
- autowired
- Event
- MailSender
- EventDetailPage.test.tsx
- SagaRunnerLoggingTest
- Conventions for every task
- SmtpMailSender.java
- ReplyHandlerTest
- PaymentCommandHandlerTest
- duration
- realtime.spec.ts
- .await
- spring
- TicketWireTest
- presentBooking.test.ts
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- 2. Verified facts
- org.testcontainers.postgresql.PostgreSQLContainer
- .create
- properties
- HoldConcurrencyTest
- DeadlineService
- management
- booking/src/main/resources/application.yaml
- SeatRepository
- consumer
- PrivacyTest
- kafka
- spring
- jwt
- deadline
- org.springframework.web.bind.annotation.GetMapping
- Task 4
- BookingPropertiesTest.java
- inventory/web/ProblemAdvice.java
- BookingEventHandlerTest
- DeliveryServiceTest
- .json
- NotificationRepository.java
- useSeatMap.ts
- EventApiTest
- Task 0
- ADR 0003: Phase 2 deviations from the plan
- Mode
- org.springframework.http.ProblemDetail
- dev.ticketpool.realtime.app.StreamHub
- PaymentMessages
- Reason
- TicketPool
- ProblemEdgeTest
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- PaymentRepository
- BookingException
- org.springframework.context.annotation.Bean
- Task 6
- notification.yml
- BookingProperties
- au.com.dius.pact.consumer.junit5.PactTestFor
- Exp
- RefundFailed
- EmailAddress
- MessagingConfiguration
- EventService
- SagaTableTest.java
- FakeCatalogClient
- services
- .charge
- Resource baseline (phase 1)
- PaymentFailure
- RoutesTest
- FactConsumerPartitionCountTest
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- createBookingApi
- org.apache.kafka.clients.consumer.ConsumerRecord
- BookingViewTest
- AccessTest
- SagaInput
- Event
- .outboxRows
- CapacityExceededException
- BookingIntegrationTest
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- Giai đoạn 4b-2 – booking service Implementation Plan
- Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)
- Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE
- au.com.dius.pact.provider.MessageAndMetadata
- .completeDue
- SeatStatus
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- SmallStreams
- gateway/SecurityConfig.java
- SseFramesTest
- test-verify-phase5b-interrupt.sh
- Tasks
- notification/config/MessagingWiring.java
- LenientTextDeserializer.java
- AnyBearerIsAJwt
- seat-inventory
- Cấu trúc file
- InvalidEventIdException
- Task 10
- Phase 5b – Notification Service Implementation Plan
- .open
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- .read
- CatalogClient
- map
- UnusableTokenException
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- consumer
- PaymentStatus
- Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)
- java.time.InstantSource
- Giai đoạn 1: nền tảng
- spring
- EmailAddressTest.java
- Tasks
- MessagingSchemaDriftTest
- delivery
- management
- mail
- datasource
- useCreateBooking.test.tsx
- jwt
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)
- RandomGenerator
- SmallSendBuffer
- HoldStatus
- EventNotProcessedException
- .realmRoleConverter
- scripts

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `FactConsumerKafkaTest` - 54 edges
4. `WireEdgeTest` - 45 edges
5. `BookingRepositoryTest` - 41 edges
6. `DeadlineServiceTest` - 40 edges
7. `useSessionGuard()` - 40 edges
8. `usePolling()` - 40 edges
9. `vitest` - 40 edges
10. `ReplyHandlerTest` - 39 edges

## Surprising Connections (you probably didn't know these)
- `V3: no outbox, no relay, no dead-letter topic (Task 4)` --references--> `MessagingConfiguration`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java
- `V8: an accepted mail was reported as a timeout (found in Task 7)` --references--> `Delivered`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → services/notification/src/main/java/dev/ticketpool/notification/app/SendResult.java
- `V10: the plan's dead-letter check could not go red (Task 9)` --references--> `BookingEventsKafkaTest`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → services/notification/src/test/java/dev/ticketpool/notification/BookingEventsKafkaTest.java
- `Task 13: "Xem vé" on the booking page` --references--> `useSessionGuard()`  [INFERRED]
  docs/adr/0014-phase5b-deviations.md → web/src/hooks/useSessionGuard.ts
- `Số đo (measured)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java

## Import Cycles
- None detected.

## Communities (256 total, 50 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.14
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.12
Nodes (19): condition, depends_on, booking, event-catalog, kafka, postgres, condition, condition (+11 more)

### Community 3 - "EventDetailPage.realtime.test.tsx"
Cohesion: 0.06
Nodes (51): Chưa kiểm (Task 8), Cổng cuối (measured, cây `feat/phase4c-ui`, HEAD `e10318a` cộng các tệp tài liệu chưa commit), Kiểm tài liệu (measured), Lệch so với kế hoạch (Task 8), Mục "Not verified" của kế hoạch: trạng thái sau Task 8 (danh sách ở cuối tệp giữ nguyên văn bản), Task 8 – Tài liệu, đóng ADR, cổng cuối (2026-12-27, nhánh feat/phase4c-ui, HEAD lúc bắt đầu e10318a), Tệp đã đổi, Final gate (measured, 2026-12-27) (+43 more)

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

### Community 14 - "BookingPanel.test.tsx"
Cohesion: 0.07
Nodes (35): Chưa kiểm (sau phản biện), Cổng sau sửa (measured, cây `feat/phase4c-ui` sau commit `1be0374`), Nhóm 1 – yêu cầu tạo chưa biết kết quả không bao giờ dẫn tới booking thứ hai (`587b4cc`), Nhóm 2 – poll (`1c83a54`), Nhóm 3 – REFUNDING (`403fc1d`), Nhóm 4 – nút ghế (`811c526`), Nhóm 5 – gia hạn token không gỡ sơ đồ ghế (`1be0374`), Sửa sau phản biện 4c (2026-12-27) (+27 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "WireEdgeTest"
Cohesion: 0.13
Nodes (15): Phát hiện, việc đã làm, việc còn mở, Not verified, Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md), Giai đoạn 4b-2: booking service, Giới hạn đã biết, Hạn và `attention`, Khởi động và bộ nhớ (+7 more)

### Community 17 - "ReplyKafkaTest"
Cohesion: 0.19
Nodes (6): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), BookingApplication, ReplyKafkaTest

### Community 18 - "BookingPage.test.tsx"
Cohesion: 0.03
Nodes (72): Task 13: "Xem vé" on the booking page, [beforeClock = '', afterClock = ''], COUNTDOWN, COUNTDOWN_NEAR_TWO_MINUTES, countdownShowing(), escapeRegExp(), bookingBody(), HEADERS (+64 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "booking/config/SecurityConfig.java"
Cohesion: 0.15
Nodes (6): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "org.slf4j.Logger"
Cohesion: 0.07
Nodes (7): DeadlineService, ReplyService, SagaRunner, Capture, BookingEventListener, PaymentCompleter, Capture

### Community 28 - "spring"
Cohesion: 0.05
Nodes (41): name, enable-auto-commit, properties, health, web, include, enabled, filter (+33 more)

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 32 - "Saga.java"
Cohesion: 0.08
Nodes (13): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+5 more)

### Community 33 - "idempotencyKeys.ts"
Cohesion: 0.24
Nodes (11): bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint(), Entries, Entry (+3 more)

### Community 36 - "DeliveryPolicyTest.java"
Cohesion: 0.15
Nodes (16): Task 2: pure domain, DeliveryPolicy, Attempt, ClaimDecision, GiveUp, ResultDecision, RetryAfter, Sent (+8 more)

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.11
Nodes (9): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, ConfirmSweeperRaceTest, HoldServiceTest, InventoryIntegrationTest, SeatFactsTest (+1 more)

### Community 43 - "realtime"
Cohesion: 0.11
Nodes (24): build, mem_limit, ports, profiles, restart, context, dockerfile, build (+16 more)

### Community 44 - "SmtpMailSenderTest.java"
Cohesion: 0.07
Nodes (4): DeliverySchedulerTest, PrivacyTest, LogText, StreamClosedLog

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.33
Nodes (6): dev.ticketpool:booking, dev.ticketpool:messaging, dev.ticketpool:notification, dev.ticketpool:payment, dev.ticketpool:realtime, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.17
Nodes (25): environment, BOOKING_URI, CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI (+17 more)

### Community 47 - "environment"
Cohesion: 0.12
Nodes (17): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+9 more)

### Community 48 - "gateway"
Cohesion: 0.15
Nodes (13): keycloak, notification, realtime, seat-inventory, depends_on, mem_limit, ports, profiles (+5 more)

### Community 49 - "postgres"
Cohesion: 0.25
Nodes (8): POSTGRES_PASSWORD, environment, image, mem_limit, ports, profiles, volumes, postgres

### Community 50 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 51 - "healthcheck"
Cohesion: 0.42
Nodes (10): interval, retries, start_period, test, timeout, healthcheck, healthcheck, healthcheck (+2 more)

### Community 52 - "event-catalog"
Cohesion: 0.40
Nodes (5): depends_on, mem_limit, ports, profiles, event-catalog

### Community 53 - "seatStream.test.ts"
Cohesion: 0.07
Nodes (38): ADR-0010, Deviations from the plan, and decisions where it is silent, Handoff to Task 8 (requirements the hook must meet; nothing here is built yet), Not verified in Task 7, Red run (measured), Requirements carried from Tasks 5 and 6, and where they are enforced, Task 7, Teeth (measured; the new files were `git add`ed first, because `git diff` of an untracked file is always empty; after every mutation the file was written back from the text read before and `git diff --stat` on it was empty) (+30 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.13
Nodes (26): Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27), Test đỏ trước (measured) (+18 more)

### Community 56 - "org.junit.jupiter.api.Test"
Cohesion: 0.08
Nodes (8): Task 8: GET /api/notifications/{bookingId}/ticket, JwtRoleWiringTest, SecurityTest, JwtRoleWiringTest, MessagingSchemaDriftTest, TicketApiTest, SecurityTest, JwtRoleWiringTest

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "StreamHubTest"
Cohesion: 0.11
Nodes (9): Design as built, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; runs with `-Dtest=... -Dsurefire.failIfNoSpecifiedTests=false`; the stress rows are the final test, the others of the final unit tests), SeatChange, Seats, StreamHub, StreamLimits, MutableClock, StreamHubStressTest (+1 more)

### Community 60 - "DeadlineServiceTest"
Cohesion: 0.19
Nodes (5): Chưa kiểm (Task 6), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Test đỏ trước (measured), DeadlineSchedulerWiringTest, DeadlineServiceTest

### Community 62 - "HoldService"
Cohesion: 0.43
Nodes (4): SeatSnapshot, Row, Section, SeatSnapshotServiceTest

### Community 63 - "BookingRepositoryTest"
Cohesion: 0.09
Nodes (11): Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Java (services/booking), BookingService, HoldSeats, SeatsHeld, BookingRepository, Created (+3 more)

### Community 64 - "verify-phase5a.sh"
Cohesion: 0.12
Nodes (40): abandon_booking(), alice_ready(), alive_pids(), auth(), call(), cap_lines(), cap_statuses(), cap_streams_gone() (+32 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 67 - "verify-phase5b.sh"
Cohesion: 0.13
Nodes (37): answers(), book(), booking_ended(), box_env(), call(), cleanup(), code_of(), collect_logs() (+29 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "EventDetailPage.tsx"
Cohesion: 0.06
Nodes (54): react, react-router, bookingApi, ApiError, apiGet(), RequestOptions, Timed, describeApiError() (+46 more)

### Community 70 - "sse-connections.mjs"
Cohesion: 0.12
Nodes (13): agent, bump(), count, [countArg, holdArg, eventArg], gateway, holdSeconds, left, live (+5 more)

### Community 72 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.21
Nodes (3): SeatsConfirmed, ReplyMappingTest, FailureType

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - ".write"
Cohesion: 0.23
Nodes (3): Task 3 – OutboxWriter và Inbox, InboxTest, OutboxWriterTest

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "PeerSimulator"
Cohesion: 0.13
Nodes (7): PeerSimulator, Reply, Script, Seen, SimulatedAttentionTest, SimulatedExpiredHoldRefundTest, SimulatedPeerTestBase

### Community 77 - "seatStatus.ts"
Cohesion: 0.10
Nodes (24): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Chưa kiểm (Task 3), Kiểm tra trên trình duyệt thật (measured, không commit), Lệch so với kế hoạch (Task 3), Task 3 – Chọn ghế: reducer, SeatMap thao tác được bằng bàn phím, SelectionSummary (2026-12-27, nhánh feat/phase4c-ui) (+16 more)

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.22
Nodes (4): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, SeatCommandKafkaTest

### Community 81 - "BookingRestTest"
Cohesion: 0.17
Nodes (9): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 5), Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Đối chiếu Errata E1 đến E21 với mã (đọc mã chỉ-đọc, cộng đọc lại), AcceptNegotiationTest (+1 more)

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
Cohesion: 0.24
Nodes (4): J3: wire text in log lines goes through `LogText.oneLine` (B-F2), Teeth (measured; the mutated file was restored each time and `git diff -- <file>` was empty afterwards, bytes 0), SimpleMeterRegistry, FactConsumerKafkaTest

### Community 88 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.09
Nodes (23): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chưa kiểm (Task 7a), Chạy lại các script verify trên stack thật (measured), Chạy pact nhiều lần (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Helper môi trường (ngoài repo) (+15 more)

### Community 89 - "SagaRunnerTest"
Cohesion: 0.13
Nodes (11): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ, Một lệnh Charge đi qua hệ thống, Vì sao đúng một lần và vì sao không tính tiền hai lần, Vị trí trong hệ thống (+3 more)

### Community 90 - "usePolling"
Cohesion: 0.05
Nodes (78): Task 9: UI seat status and polling, ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Bàn giao từ Task 4 (trạng thái), Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 4) (+70 more)

### Community 91 - "instant"
Cohesion: 0.06
Nodes (7): KeycloakLikeTokens, AcceptAnyToken, RecordingSender, SecurityTest, Tokens, FakeCatalogConfig, KeycloakLikeTokens

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "Tasks"
Cohesion: 0.09
Nodes (18): Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards), Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M), Task 1: Module skeleton (M), Task 2: Fact mapping and SSE frames (M), Task 3: Subscription and StreamHub (M) (+10 more)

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
Cohesion: 0.13
Nodes (10): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI, Bản đồ nhanh tới code, Cách tự khám phá bằng graphify (+2 more)

### Community 98 - ".require"
Cohesion: 0.06
Nodes (17): Deviations from the plan, and decisions where it is silent, Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures), Open questions of the plan, resolved by tests, Red runs (measured), Task 5, Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`), Phía server, StreamClosedLogTest (+9 more)

### Community 99 - "OutboxRelayTest"
Cohesion: 0.18
Nodes (4): Task 4 – Relay, KafkaOutboxPublisherTest, OutboxRelayTest, Recording

### Community 100 - "org.junit.jupiter.params.provider.ValueSource"
Cohesion: 0.23
Nodes (3): Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`), FactMapper, FactMapperTest

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "InventoryApiTest"
Cohesion: 0.19
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), FakeKeycloak, InventoryApiTest

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.17
Nodes (15): Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Số đo (measured), Task 7b – Message Pact: seat-inventory và payment đọc lệnh của booking (2026-12-27), Test đỏ trước (measured), BookingOutbox (+7 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 108 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.07
Nodes (3): BookingEventsPactVerificationTest, PactVerificationTest, CatalogEventNotFoundException

### Community 109 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.17
Nodes (6): EventCatalogApplication, GatewayApplication, NotificationApplication, PaymentApplication, RealtimeApplication, SeatInventoryApplication

### Community 110 - "InventoryException"
Cohesion: 0.07
Nodes (10): CatalogUnavailableException, EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException (+2 more)

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.21
Nodes (11): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured) (+3 more)

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.08
Nodes (24): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate (+16 more)

### Community 114 - "Subscription"
Cohesion: 0.12
Nodes (10): Deviations from the plan, and decisions where it is silent, Not verified in Task 3, Red run (measured), Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), Task 3, StreamEvent, Ready, Resync (+2 more)

### Community 115 - "package.json"
Cohesion: 0.07
Nodes (37): jsdom, oxlint, @pact-foundation/pact, react-dom, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node (+29 more)

### Community 116 - ".create"
Cohesion: 0.17
Nodes (4): CreateEventCommand, EventDetail, VenueRef, CreateEventRequest

### Community 117 - "StreamIT"
Cohesion: 0.13
Nodes (11): Counts and logs (measured), J2: a client that stops reading loses its thread and connection within 10 s (B-F5), J5: documentation (B-F6, B-F7, B-F8), J6: gitleaks (B-F1, CI), Live check (the one authorised controller action; measured, one run), Not verified in Fix J, Sửa sau phản biện 5a (Java), IdleStreamTest (+3 more)

### Community 118 - "autowired"
Cohesion: 0.08
Nodes (4): NotificationRouteSecurityTest, HttpTest, NotificationIntegrationTest, CompleterSchedulerTest

### Community 119 - "Event"
Cohesion: 0.14
Nodes (3): SeatRow, Section, Venue

### Community 120 - "MailSender"
Cohesion: 0.12
Nodes (13): MailSender, FailMode, ALWAYS, EVERY_NTH, NONE, SendResult, Delivered, Refused (+5 more)

### Community 121 - "EventDetailPage.test.tsx"
Cohesion: 0.09
Nodes (32): Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, App(), Protected(), Shell(), AuthProvider(), CallbackPage(), AuthContext (+24 more)

### Community 122 - "SagaRunnerLoggingTest"
Cohesion: 0.16
Nodes (4): SeatsConfirmFailed, SagaRunnerLoggingTest, LockedBooking, SagaSamples

### Community 123 - "Conventions for every task"
Cohesion: 0.12
Nodes (16): Conventions for every task, Task 0: ADR 0014 skeleton and baseline, Task 10: Message pact booking to notification, Task 12: Compose, the first start and mailpit, Task 14: scripts/verify-phase5b.sh, Task 15: Documents and the final gate, Task 16: Review gates before the merge, Task 1: Module skeleton (+8 more)

### Community 125 - "ReplyHandlerTest"
Cohesion: 0.19
Nodes (4): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Test đỏ trước (measured), BookingKafkaTest, ReplyHandlerTest

### Community 128 - "realtime.spec.ts"
Cohesion: 0.04
Nodes (39): Lệch so với kế hoạch (Task 7), Attempts (measured; one sample per cell; limit 409.6 MiB = 80% of 512 MiB), Decisions where the brief or the plan was silent, and deviations, Deviations from the plan (and why), Findings of the memory gate, Not verified in Task 12, Task 12, The committed configuration, proven (measured) (+31 more)

### Community 129 - ".await"
Cohesion: 0.22
Nodes (4): Task 5: what a start and a restart lose (D18), V2: what a start and a restart lose (D18), result of Task 5, KafkaGroup, StartOffsetTest

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "TicketWireTest"
Cohesion: 0.19
Nodes (3): RawHttp, Reply, TicketWireTest

### Community 132 - "presentBooking.test.ts"
Cohesion: 0.08
Nodes (31): Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (Task 7), Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật), Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured), Ảnh bằng chứng (measured; đã mở từng ảnh bằng công cụ Read) (+23 more)

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.07
Nodes (9): Text, LogText, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest (+1 more)

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 137 - "2. Verified facts"
Cohesion: 0.09
Nodes (26): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Chưa kiểm (Task 9), Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), Răng (measured), Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27), Test đỏ trước (measured), 1. Sub-phase split (+18 more)

### Community 138 - "org.testcontainers.postgresql.PostgreSQLContainer"
Cohesion: 0.18
Nodes (5): TestcontainersConfig, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

### Community 140 - ".create"
Cohesion: 0.18
Nodes (4): BookingController, BookingView, CreateBookingRequest, Tokens

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "DeadlineService"
Cohesion: 0.16
Nodes (7): DeadlineScheduler, MessagingWiring, DeliveryScheduler, CompleterScheduler, MessagingWiring, MessagingWiring, SweeperScheduler

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "SeatRepository"
Cohesion: 0.06
Nodes (24): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+16 more)

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "PrivacyTest"
Cohesion: 0.17
Nodes (7): Task 7: SMTP sender, NotificationProperties, Delivery, Mail, MailSenderConfig, NotificationPropertiesTest, TestProperties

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

### Community 153 - "org.springframework.web.bind.annotation.GetMapping"
Cohesion: 0.10
Nodes (7): EventSummary, PageResult, EventController, TicketService, TicketController, TicketView, InventoryController

### Community 154 - "Task 4"
Cohesion: 0.14
Nodes (17): Design as built, Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Findings that are not fixed (for the controller), J4: a topic that gains partitions closes the streams (B-F3), Not verified in Task 1, Not verified in Task 4, Notes for Task 5 (+9 more)

### Community 156 - "inventory/web/ProblemAdvice.java"
Cohesion: 0.17
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 157 - "BookingEventHandlerTest"
Cohesion: 0.23
Nodes (4): Task 4: consumer of booking.events, BookingEventHandlerTest, BookingEventsKafkaTest, EventJson

### Community 160 - ".json"
Cohesion: 0.20
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 161 - "NotificationRepository.java"
Cohesion: 0.13
Nodes (6): DeliveryService, Claimed, NotificationRepository, DueNotification, OwnedTicket, NotificationRepositoryTest

### Community 162 - "useSeatMap.ts"
Cohesion: 0.07
Nodes (59): Behaviour as built, Consequences and what was not verified, Deviations from the brief and decisions where it was silent, Deviations from the plan, and decisions where it is silent, Handoff to Task 10 and Task 12, Live check (optional, measured, one run, one machine), Not verified in Task 8, Red runs (measured) (+51 more)

### Community 164 - "Task 0"
Cohesion: 0.29
Nodes (7): Counts (measured), Deviations from the plan, Disk (measured, `df -h`), Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before"), Polling baseline (measured, n = 3, F7 repeated in this tree), Ports and containers (measured, `docker ps`), Task 0

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 166 - "Mode"
Cohesion: 0.18
Nodes (7): FakeSmtpServer, Mode, ACCEPT, DATA_UNCONFIRMED, QUIT_SILENT, REJECT_RECIPIENT, SILENT

### Community 169 - "PaymentMessages"
Cohesion: 0.13
Nodes (6): Bounded, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 170 - "Reason"
Cohesion: 0.12
Nodes (13): InvalidRequest, Reason, BODY_NOT_OBJECT, EVENT_ID, KEY_MISSING, KEY_VALUE, MALFORMED, SEAT_COUNT (+5 more)

### Community 171 - "TicketPool"
Cohesion: 0.17
Nodes (12): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Realtime seat map (phase 5a), Run it (+4 more)

### Community 172 - "ProblemEdgeTest"
Cohesion: 0.14
Nodes (6): J1: only GET opens a stream (B-F4), ProblemEdgeTest, RawHttp, Reply, StreamMethodTest, WireEdgeTest

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.25
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 175 - "BookingException"
Cohesion: 0.13
Nodes (5): BookingException, InvalidToken, KeyReused, NotCancellable, NotFound

### Community 176 - "org.springframework.context.annotation.Bean"
Cohesion: 0.19
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 177 - "Task 6"
Cohesion: 0.21
Nodes (8): Controller action: build and recreate (measured), Live check through the gateway (measured, one run; event id masked), Not verified in Task 6, Red run (measured), Task 5 concerns, as seen through the gateway, Task 6, Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards), RealtimeRouteSecurityTest

### Community 178 - "notification.yml"
Cohesion: 0.05
Nodes (41): runs-on, steps, jobs, build, name, on, pull_request, push (+33 more)

### Community 179 - "BookingProperties"
Cohesion: 0.13
Nodes (11): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chưa kiểm, Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), Việc Task 2 để lại cho Task 3 (cả ba đã làm), BookingProperties (+3 more)

### Community 180 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.06
Nodes (13): Chạy pact nhiều lần (measured), Số đo (measured), PaymentReplyPactTest, ReplyPacts, SeatInventoryReplyPactTest, BookingEventsPactTest, BookingCommandsPactTest, SeatFactsPactTest (+5 more)

### Community 181 - "Exp"
Cohesion: 0.22
Nodes (5): BookingEvent, Cancelled, Expired, Failed, Exp

### Community 182 - "RefundFailed"
Cohesion: 0.14
Nodes (14): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quét chỗ trống (+6 more)

### Community 183 - "EmailAddress"
Cohesion: 0.13
Nodes (10): ConfirmedBooking, DeliveryState, FAILED, NO_RECIPIENT, PENDING, SENT, EmailAddress, Ticket (+2 more)

### Community 184 - "MessagingConfiguration"
Cohesion: 0.11
Nodes (9): Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Inbox, KafkaOutboxPublisher, MessagingConfiguration, OutboxPublisher, PublishFailedException, OutboxRelay, Row (+1 more)

### Community 185 - "EventService"
Cohesion: 0.13
Nodes (6): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 188 - "services"
Cohesion: 0.12
Nodes (15): image, mem_limit, ports, profiles, user, name, image, mem_limit (+7 more)

### Community 189 - ".charge"
Cohesion: 0.17
Nodes (9): ChargeRequest, Payment, PaymentOutcome, Failed, Pending, Succeeded, PaymentReplyPublisher, PaymentConcurrencyTest (+1 more)

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.22
Nodes (9): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), realtime and gateway under 1000 streams (phase 5a), Resource baseline (phase 1), seat-inventory memory (phase 3) (+1 more)

### Community 191 - "PaymentFailure"
Cohesion: 0.12
Nodes (11): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+3 more)

### Community 192 - "RoutesTest"
Cohesion: 0.19
Nodes (8): Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Lệch so với kế hoạch (Task 8), Răng (measured), Test đỏ trước (measured, `bash /tmp/tp-4b2/bg.sh t8red2 -pl services/gateway test -Dtest=RoutesTest,BookingRouteSecurityTest`), Task 6: Gateway route, Compose (M), Task 11: Gateway route, BookingRouteSecurityTest, RoutesTest

### Community 193 - "FactConsumerPartitionCountTest"
Cohesion: 0.18
Nodes (10): ADR 0013 – Phase 5a deviations and measured results, Deviations from the plan and the brief, and decisions where they were silent, Not verified, Not verified in Task 11, Sửa sau phản biện 5a (vòng ba), Task 11, Teeth (measured; the script was `git add`ed first, each mutation is one exact-string edit, the file was restored with `git checkout --`, and `git diff --quiet` plus `git diff --stat` were empty after every restore; after every run the Windows process list held 0 curl processes; every mutated run exited 1 with the FAIL line as its last line. m11 and m12 ran on the booking-less copy of the script, a scratch file outside the repo, because the booking budget was spent), The other scripts after phase 5a changed the gateway (measured) (+2 more)

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 195 - "createBookingApi"
Cohesion: 0.21
Nodes (10): Chưa kiểm (Task 2), Lệch so với kế hoạch (Task 2), Task 2 – Client API, kiểu dữ liệu wire, ánh xạ lỗi (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured, `npx vitest run src/api src/booking`), createBookingApi(), bookingUrl() (+2 more)

### Community 196 - "org.apache.kafka.clients.consumer.ConsumerRecord"
Cohesion: 0.14
Nodes (3): Not verified in Task 5, DegradingDeadLetterRecoverer, Degraded

### Community 197 - "BookingViewTest"
Cohesion: 0.23
Nodes (8): Chưa kiểm và ghi chú cho task sau (Task 1), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`), BookingViewTest

### Community 198 - "AccessTest"
Cohesion: 0.35
Nodes (4): Errata 4b-2, Lệch so với kế hoạch (Task 1), Task 1: Expose `holdExpiresAt` (S, Java), AccessTest

### Community 199 - "SagaInput"
Cohesion: 0.10
Nodes (13): Lỗ hổng của chính test này, đo trước khi sửa (measured), Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), SagaInput, Deadline, RefundFailed (+5 more)

### Community 200 - "Event"
Cohesion: 0.14
Nodes (7): EventLayout, RowLayout, SectionLayout, Event, EventStatus, DRAFT, PUBLISHED

### Community 204 - "BookingIntegrationTest"
Cohesion: 0.06
Nodes (20): Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Consumer (measured, `npm run test:pact`), Cổng (measured), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với kế hoạch (Task 6), Lệch so với yêu cầu của người điều phối và kế hoạch (+12 more)

### Community 205 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.17
Nodes (12): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1), 9. Kiểm chứng (+4 more)

### Community 206 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.10
Nodes (29): Vị trí trong hệ thống, Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Quy ước cho mọi task, Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch), Spike C – sự kiện từ repo và stack, Sự kiện khác (từ đọc code, ngoài spike) (+21 more)

### Community 207 - "Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)"
Cohesion: 0.22
Nodes (9): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`), Số đo (measured), Task 8 – Compose, gateway và cổng kiểm image (2026-12-27) (+1 more)

### Community 208 - "Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE"
Cohesion: 0.29
Nodes (7): Bản đồ tới code, Chứng cứ, Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE, Giới hạn trung thực, Hợp đồng của luồng, Luồng: mở luồng, snapshot, delta, Vị trí trong hệ thống

### Community 209 - "au.com.dius.pact.provider.MessageAndMetadata"
Cohesion: 0.10
Nodes (16): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Byte-for-byte regeneration (measured), Counts (measured), Deviations from the plan, and decisions where it is silent, Existing provider verifications do not see the new pact (measured), Finding: the existing comment on topics is wrong in this tree (measured), Not verified in Task 9, Red and green (measured) (+8 more)

### Community 210 - ".completeDue"
Cohesion: 0.26
Nodes (4): Task 3: BookingRepository, LockedBooking và cổng outbox duy nhất (L, PR A), MessagingSchemaDriftTest, PaymentCompleterTest, PaymentIntegrationTest

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 212 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.15
Nodes (5): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestHash, RequestLimits, RequestHashTest

### Community 215 - "SseFramesTest"
Cohesion: 0.10
Nodes (14): Decisions where the plan is silent, and deviations, Not verified in Task 2, Red run (measured), Task 2, CloseReason, CLIENT, ERROR, OVERFLOW (+6 more)

### Community 216 - "test-verify-phase5b-interrupt.sh"
Cohesion: 0.83
Nodes (3): bad(), box_env(), test-verify-phase5b-interrupt.sh script

### Community 217 - "Tasks"
Cohesion: 0.14
Nodes (12): Task 0, Task 10: message pact booking -> notification, Task 11: gateway route, Task 12: Compose, the first start and mailpit, Task 13: "Xem vé" on the booking page, Task 14: scripts/verify-phase5b.sh on the real stack, Task 1: module skeleton, Task 3: table and repository (+4 more)

### Community 221 - "seat-inventory"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, seat-inventory

### Community 222 - "Cấu trúc file"
Cohesion: 0.10
Nodes (19): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+11 more)

### Community 224 - "Task 10"
Cohesion: 0.29
Nodes (7): Deviations from the plan and the brief, and decisions where it was silent, Latency (measured, same host, ms, UI path through the gateway), Not verified, Per-test times (measured, list reporter, three full runs), Task 10, Teeth (measured; each mutation applied with an exact-string edit, the file restored with `git checkout --`, and `git diff -- <file>` empty afterwards: "diff lines: 0" was printed after every restore), What the spec does

### Community 225 - "Phase 5b – Notification Service Implementation Plan"
Cohesion: 0.33
Nodes (5): Decisions the implementer needs, Deviations found while planning, File structure, Phase 5b – Notification Service Implementation Plan, Spec sentences served

### Community 226 - ".open"
Cohesion: 0.22
Nodes (4): Task 6: open sale, CatalogClient, Pact, OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 227 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.23
Nodes (7): Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 228 - ".read"
Cohesion: 0.09
Nodes (7): Task 5b – DLT de bản ghi lớn và traceId, Envelope, EnvelopeCodec, OutboxWriter, EnvelopeCodecTest, Money, Sample

### Community 229 - "CatalogClient"
Cohesion: 0.29
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 230 - "map"
Cohesion: 0.06
Nodes (16): MalformedMessageException, ReplyHandler, ReplyListener, BookingEventHandler, PaymentService, PaymentCommandHandler, PaymentCommandListener, FactJson (+8 more)

### Community 232 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+7 more)

### Community 233 - "consumer"
Cohesion: 0.17
Nodes (12): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, bootstrap-servers, consumer, listener (+4 more)

### Community 234 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 235 - "Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)"
Cohesion: 0.20
Nodes (13): 4. payment (4b-1), Ba lớp SIMULATED: nói bằng chữ cho rõ, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Lần khởi động đầu của booking (measured; chụp một lần, không lặp lại được vì group `booking` đã commit offset), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Vòng đời một dòng payment (+5 more)

### Community 236 - "java.time.InstantSource"
Cohesion: 0.18
Nodes (4): Behaviour as built, StreamClosed, RealtimeProperties, StreamConfig

### Community 237 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 239 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 241 - "Tasks"
Cohesion: 0.12
Nodes (16): ADR 0014 – Phase 5b: deviations, measurements, limits, Baseline (Task 0, measured 2026-12-30, branch feat/phase5b-notification at 42ac76d, core profile up), Deviations from ADR 0012 and the spec, Known limits, Measured numbers, Not verified, Review rounds, Test counts (measured, `mvnq` output; `-pl services/notification -am`) (+8 more)

### Community 243 - "delivery"
Cohesion: 0.22
Nodes (8): backoff, enabled, interval, lease, notification, delivery, server, port

### Community 244 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 245 - "mail"
Cohesion: 0.22
Nodes (9): connect-timeout, fail-every-nth, fail-mode, from, read-timeout, smtp-host, smtp-port, write-timeout (+1 more)

### Community 246 - "datasource"
Cohesion: 0.29
Nodes (7): logServerErrorDetail, hikari, password, url, username, data-source-properties, datasource

### Community 248 - "useCreateBooking.test.tsx"
Cohesion: 0.07
Nodes (15): BookingState, CreateBookingBody, CREATED_AT, timed(), IdempotencyStore, confirmed, CREATED_MS, get (+7 more)

### Community 249 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 251 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 255 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 261 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

## Knowledge Gaps
- **84 isolated node(s):** `NOTIFICATION_MAIL_SMTP_HOST`, `NOTIFICATION_DELIVERY_BACKOFF`, `NOTIFICATION_MAIL_FAIL_MODE`, `CHARGED`, `DECLINED` (+79 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1405 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **50 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `usePolling` to `EventDetailPage.test.tsx`, `useSeatMap.ts`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `EventDetailPage.tsx`, `2. Verified facts`, `BookingPage.test.tsx`, `seatStream.test.ts`, `Tasks`?**
  _High betweenness centrality (0.052) - this node is a cross-community bridge._
- **What connects `NOTIFICATION_MAIL_SMTP_HOST`, `NOTIFICATION_DELIVERY_BACKOFF`, `NOTIFICATION_MAIL_FAIL_MODE` to the rest of the system?**
  _84 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `usePolling()` connect `usePolling` to `Task 10`, `useSeatMap.ts`, `Task 0`, `EventDetailPage.tsx`, `2. Verified facts`, `BookingPanel.test.tsx`, `SeatRepository`, `package.json`, `seatStream.test.ts`, `Tasks`?**
  _High betweenness centrality (0.035) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Verified facts` connect `2. Verified facts` to `RoutesTest`, `.read`, `seatStatus.ts`, `WireEdgeTest`, `BookingRestTest`, `org.springframework.context.annotation.Bean`, `MessagingConfiguration`, `usePolling`, `BookingRepositoryTest`?**
  _High betweenness centrality (0.032) - this node is a cross-community bridge._
- **Should `event-catalog` be split into smaller, more focused modules?**
  _Cohesion score 0.12280701754385964 - nodes in this community are weakly interconnected._