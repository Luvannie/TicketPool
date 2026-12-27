# Graph Report - TicketPool  (2026-12-28)

## Corpus Check
- 480 files · ~387,509 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 17 file(s) not represented in the graph (top: (none) 12, .xml 3, .example 1)

## Summary
- 5154 nodes · 15312 edges · 240 communities (185 shown, 55 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 2807 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `37e4a5a9`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- package.json
- environment
- org.springframework.context.ApplicationContext
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- BookingPanel.test.tsx
- File structure
- assertthat
- booking/text.ts
- BookingPage.test.tsx
- compilerOptions
- WireEdgeTest
- KafkaErrorHandlingTest.java
- compilerOptions
- File structure
- ADR 0007 – Phase 4a deviations and measured results
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- org.junit.jupiter.params.ParameterizedTest
- spring
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- Saga.java
- org.springframework.context.annotation.Bean
- verify-phase1.sh
- tsconfig.json
- .run
- reset-catalog.md
- dev.ticketpool:event-catalog
- dev.ticketpool:gateway
- dev.ticketpool:ticketpool-parent
- File structure
- .openEvent
- services
- BookingRepository
- dev.ticketpool:messaging
- environment
- environment
- gateway
- postgres
- steps
- healthcheck
- seat-inventory
- reconnect.ts
- verify-phase4a.sh
- Booking
- EventApiTest
- properties
- demo-inventory.sh
- StreamHubTest
- DeadlineServiceTest
- PaymentCommandKafkaTest
- idempotencyKeys.ts
- PeerSimulator
- verify-phase5a.sh
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- SeatRepository
- verify-phase3.sh
- assertthat
- sse-connections.mjs
- assertthat
- dev.ticketpool.messaging.Envelope
- File structure
- .read
- Giai đoạn 3: seat-inventory
- uuid
- org.springframework.context.annotation.Configuration
- properties
- SeatCommandKafkaTest
- RealtimeStreamingTest
- BookingRestTest
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- StreamHubStressTest
- FactConsumerKafkaTest
- OutboxRelayTest
- dev.ticketpool.realtime.app.StreamHub
- BookingWebPactVerificationTest
- org.springframework.context.annotation.Bean
- inventory
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- .require
- .await
- realtime.spec.ts
- payment/src/main/resources/application.yaml
- autowired
- consumer
- kafka
- BookingOutboxTest
- spring
- steps
- FactConsumerKafkaTest.java
- .create
- FactConsumer
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- Subscription
- EventDetailPage.realtime.test.tsx
- EventService.java
- StalledClientTest
- BookingIntegrationTest
- .layout
- EventDetailPage.test.tsx
- Reason
- Tasks
- usePolling
- org.junit.jupiter.params.provider.ValueSource
- PaymentCommandHandlerTest
- org.slf4j.Logger
- AcceptNegotiationTest
- spring
- Task 4
- seatStream.test.ts
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- Envelope
- org.springframework.http.ProblemDetail
- HoldStatus
- MessagingConfiguration.java
- properties
- HoldConcurrencyTest
- Task 6
- management
- booking/src/main/resources/application.yaml
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- consumer
- useBookingFeed.ts
- kafka
- spring
- jwt
- deadline
- StreamController.java
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- FakeCatalogClient
- org.springframework.transaction.PlatformTransactionManager
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- .json
- TicketPool
- useSeatMap.ts
- booking/web/ProblemAdvice.java
- seatStream.ts
- ADR 0003: Phase 2 deviations from the plan
- .truncate
- BookingViewTest
- Golden
- .write
- OutboxWriterTest
- SagaInvariantsTest
- .send
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- useSeatStream.ts
- BookingException
- CatalogClient
- realtime.yml
- .open
- au.com.dius.pact.consumer.junit5.PactTestFor
- ADR 0010 – Phase 4b-2 deviations and measured results
- dev.ticketpool.booking.app.BookingOutbox
- EventDetailPage.tsx
- StreamIT
- Event
- PaymentService.java
- Cấu trúc file
- Giai đoạn 4b-2: booking service
- .charge
- Resource baseline (phase 1)
- PaymentFailure
- SeatFactsPactVerificationTest
- Giai đoạn 1: nền tảng
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- ProblemEdgeTest
- PaymentStatus
- StreamAuthTest
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)
- org.junit.jupiter.api.Test
- ADR 0013 – Phase 5a deviations and measured results
- Subscription
- CapacityExceededException
- .outboxRows
- au.com.dius.pact.provider.MessageAndMetadata
- RealmRoleConverterTest
- Giai đoạn 4b-2 – booking service Implementation Plan
- SeatsHeld
- SmallStreams
- PaymentRepository
- PaymentReplyPactVerificationTest
- SeatStatus
- .snapshot
- ShutdownTest
- ReplyPublisherTest
- SseFramesTest
- Sau review đối kháng 4b-1
- Task 12
- LenientTextDeserializer.java
- realtime
- seat-inventory
- Task 0
- JwtRoleWiringTest
- Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE
- RefundFailed
- Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)
- PaymentCompleter
- PaymentCompleterTest
- Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)
- Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27)
- Kiến trúc TicketPool theo từng giai đoạn
- RandomGenerator
- scripts
- Wire
- wire
- AnyBearerIsAJwt
- InvalidEventIdException
- UnusableTokenException
- FactJson

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `FactConsumerKafkaTest` - 49 edges
4. `WireEdgeTest` - 45 edges
5. `BookingRepositoryTest` - 41 edges
6. `DeadlineServiceTest` - 40 edges
7. `ReplyHandlerTest` - 38 edges
8. `usePolling()` - 38 edges
9. `vitest` - 38 edges
10. `SeatCommandKafkaTest` - 36 edges

## Surprising Connections (you probably didn't know these)
- `Not verified in Task 9` --references--> `FactConsumerKafkaTest`  [INFERRED]
  docs/adr/0013-phase5a-deviations.md → services/realtime/src/test/java/dev/ticketpool/realtime/messaging/FactConsumerKafkaTest.java
- `Số đo (measured)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `8. Đưa phần dùng chung lên libs/messaging (4b-1)` --references--> `MessagingConfiguration`  [INFERRED]
  docs/adr/0008-phase4b-payment-and-booking-design.md → libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java

## Import Cycles
- None detected.

## Communities (240 total, 55 thin omitted)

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
Cohesion: 0.06
Nodes (38): jsdom, oxlint, @pact-foundation/pact, react-dom, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node (+30 more)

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

### Community 9 - "Section"
Cohesion: 0.14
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

### Community 14 - "BookingPanel.test.tsx"
Cohesion: 0.11
Nodes (23): Task 3: Seat selection (M), PaymentTestToken, BookingPanel(), BookingPanelProps, failed(), Props, renderPanel(), DEFAULT_PAYMENT_TOKEN (+15 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "assertthat"
Cohesion: 0.07
Nodes (3): LogText, IdleStreamTest, InventoryProperties

### Community 17 - "booking/text.ts"
Cohesion: 0.06
Nodes (49): UI: hold and pay flow, [beforeClock = '', afterClock = ''], COUNTDOWN, COUNTDOWN_NEAR_TWO_MINUTES, countdownShowing(), escapeRegExp(), BookingState, BookingStatus() (+41 more)

### Community 18 - "BookingPage.test.tsx"
Cohesion: 0.04
Nodes (51): Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, BOOKING_ID (+43 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "WireEdgeTest"
Cohesion: 0.24
Nodes (5): Phát hiện, việc đã làm, việc còn mở, Not verified, Not verified, WireEdgeTest, Reply

### Community 21 - "KafkaErrorHandlingTest.java"
Cohesion: 0.09
Nodes (3): ProblemAdviceLoggingTest, Capture, Capture

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.09
Nodes (19): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+11 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "booking/config/SecurityConfig.java"
Cohesion: 0.17
Nodes (5): SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.06
Nodes (19): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), Test đỏ trước (measured), BookingApplication, FailureReply (+11 more)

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
Cohesion: 0.05
Nodes (24): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), BookingState, CANCELLED, CONFIRMED (+16 more)

### Community 33 - "org.springframework.context.annotation.Bean"
Cohesion: 0.23
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 36 - ".run"
Cohesion: 0.09
Nodes (10): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), BookingProperties, Deadline, BookingService, ReplyService, Cancel, SagaRunner, SagaRunnerLoggingTest (+2 more)

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.11
Nodes (10): Task 5 – seat-inventory nối vào thư viện, facts, Task 7 – Sweeper và race với confirm, Red and green (measured), Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, Hold, ConfirmSweeperRaceTest, HoldServiceTest, InventoryIntegrationTest (+2 more)

### Community 43 - "services"
Cohesion: 0.13
Nodes (14): mem_limit, ports, profiles, restart, name, mem_limit, ports, profiles (+6 more)

### Community 44 - "BookingRepository"
Cohesion: 0.06
Nodes (16): Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), Java (services/booking), HoldSeats (+8 more)

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.40
Nodes (5): dev.ticketpool:booking, dev.ticketpool:messaging, dev.ticketpool:payment, dev.ticketpool:realtime, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.21
Nodes (20): environment, BOOKING_URI, CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI (+12 more)

### Community 47 - "environment"
Cohesion: 0.12
Nodes (17): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+9 more)

### Community 48 - "gateway"
Cohesion: 0.22
Nodes (9): condition, booking, keycloak, realtime, seat-inventory, depends_on, condition, condition (+1 more)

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
Cohesion: 0.17
Nodes (16): build, context, dockerfile, build, mem_limit, ports, profiles, build (+8 more)

### Community 53 - "reconnect.ts"
Cohesion: 0.22
Nodes (13): Handoff to Task 8 (requirements the hook must meet; nothing here is built yet), Not verified in Task 7, Red run (measured), Requirements carried from Tasks 5 and 6, and where they are enforced, Task 7, Teeth (measured; the new files were `git add`ed first, because `git diff` of an untracked file is always empty; after every mutation the file was written back from the text read before and `git diff --stat` on it was empty), Phía web, afterStream() (+5 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.11
Nodes (27): Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27), Test đỏ trước (measured), Hạn thanh toán: `deadline_at` có đúng là lúc Deadline làm hỏng khoản thanh toán không (+19 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 60 - "DeadlineServiceTest"
Cohesion: 0.10
Nodes (16): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+8 more)

### Community 62 - "idempotencyKeys.ts"
Cohesion: 0.14
Nodes (15): Task 4: Booking flow logic (L), CreateBookingBody, bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint() (+7 more)

### Community 63 - "PeerSimulator"
Cohesion: 0.12
Nodes (7): PeerSimulator, Reply, Script, Seen, SimulatedAttentionTest, SimulatedExpiredHoldRefundTest, SimulatedPeerTestBase

### Community 64 - "verify-phase5a.sh"
Cohesion: 0.12
Nodes (40): abandon_booking(), alice_ready(), alive_pids(), auth(), call(), cap_lines(), cap_statuses(), cap_streams_gone() (+32 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 67 - "SeatRepository"
Cohesion: 0.11
Nodes (3): HoldRepository, SeatRepository, SeatRow

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "assertthat"
Cohesion: 0.05
Nodes (12): MalformedMessageException, CatalogEventNotFoundException, CatalogUnavailableException, EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException (+4 more)

### Community 70 - "sse-connections.mjs"
Cohesion: 0.12
Nodes (13): agent, bump(), count, [countArg, holdArg, eventArg], gateway, holdSeconds, left, live (+5 more)

### Community 71 - "assertthat"
Cohesion: 0.11
Nodes (3): SecurityTest, SecurityTest, StubTokens

### Community 72 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.13
Nodes (9): ReplyHandler, ReplyListener, PaymentCommandHandler, PaymentCommandListener, OutboxSeatEventPublisher, SeatCommandHandler, SeatCommandListener, SeatsConfirmedReply (+1 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - ".read"
Cohesion: 0.16
Nodes (3): EnvelopeCodecTest, Money, Sample

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 77 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.27
Nodes (4): MessagingWiring, SecurityConfig, MessagingWiring, MessagingWiring

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.22
Nodes (4): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, SeatCommandKafkaTest

### Community 81 - "BookingRestTest"
Cohesion: 0.20
Nodes (8): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Lệch so với kế hoạch (Task 1), AccessTest, BookingRestTest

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

### Community 86 - "StreamHubStressTest"
Cohesion: 0.10
Nodes (9): Design as built, Not verified in Task 3, Red run (measured), Task 3, StreamClosed, StreamHub, StreamLimits, MutableClock (+1 more)

### Community 88 - "OutboxRelayTest"
Cohesion: 0.10
Nodes (11): Task 4 – Relay, Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Inbox, OutboxPublisher, PublishFailedException, OutboxRelay, Row (+3 more)

### Community 89 - "dev.ticketpool.realtime.app.StreamHub"
Cohesion: 0.12
Nodes (6): Behaviour as built, RealtimeProperties, StreamClosedLog, StreamConfig, StreamShutdown, StreamController

### Community 90 - "BookingWebPactVerificationTest"
Cohesion: 0.08
Nodes (19): Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Consumer (measured, `npm run test:pact`), Cổng (measured), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với kế hoạch (Task 6), Lệch so với yêu cầu của người điều phối và kế hoạch (+11 more)

### Community 91 - "org.springframework.context.annotation.Bean"
Cohesion: 0.19
Nodes (4): TestcontainersConfig, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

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
Nodes (4): Open questions of the plan, resolved by tests, Frame, StreamClosingTest, StreamEndpointTest

### Community 99 - ".await"
Cohesion: 0.14
Nodes (3): KafkaErrorHandlingTest, KafkaOutboxPublisherTest, TestInfra

### Community 100 - "realtime.spec.ts"
Cohesion: 0.05
Nodes (34): Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (Task 7), Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật), Lệch so với kế hoạch (Task 7), Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured) (+26 more)

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "autowired"
Cohesion: 0.16
Nodes (3): CompleterSchedulerTest, MessagingSchemaDriftTest, PaymentIntegrationTest

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.13
Nodes (21): Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Số đo (measured), Task 7b – Message Pact: seat-inventory và payment đọc lệnh của booking (2026-12-27), Test đỏ trước (measured), BookingEvent (+13 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 109 - ".create"
Cohesion: 0.23
Nodes (3): BookingController, BookingView, CreateBookingRequest

### Community 110 - "FactConsumer"
Cohesion: 0.13
Nodes (3): Design as built, FactConsumer, Escalate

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
Cohesion: 0.25
Nodes (3): Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), Resync, SubscriptionTest

### Community 115 - "EventDetailPage.realtime.test.tsx"
Cohesion: 0.08
Nodes (35): elapse(), event, flush(), json(), layout, removeUser, renderLive(), renderPage() (+27 more)

### Community 116 - "EventService.java"
Cohesion: 0.14
Nodes (6): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 118 - "BookingIntegrationTest"
Cohesion: 0.16
Nodes (7): Task 0: Baseline and ADR 0011 skeleton (S), Task 1: Expose `holdExpiresAt` (S, Java), Task 6: Pact, web consumer and booking provider (M), Task 8: Docs, ADR 0011, final gate (M), Tasks, BookingIntegrationTest, SagaRunnerTest

### Community 119 - ".layout"
Cohesion: 0.27
Nodes (3): EventLayout, RowLayout, SectionLayout

### Community 121 - "EventDetailPage.test.tsx"
Cohesion: 0.08
Nodes (39): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, App(), Protected() (+31 more)

### Community 122 - "Reason"
Cohesion: 0.12
Nodes (13): InvalidRequest, Reason, BODY_NOT_OBJECT, EVENT_ID, KEY_MISSING, KEY_VALUE, MALFORMED, SEAT_COUNT (+5 more)

### Community 123 - "Tasks"
Cohesion: 0.12
Nodes (16): Not verified, Phase 5a – Realtime (SSE) Implementation Plan, PR split, Self-review, Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M) (+8 more)

### Community 124 - "usePolling"
Cohesion: 0.05
Nodes (70): Task 9: UI seat status and polling, ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bàn giao từ Task 4 (trạng thái), Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 3), Chưa kiểm (Task 4) (+62 more)

### Community 125 - "org.junit.jupiter.params.provider.ValueSource"
Cohesion: 0.20
Nodes (6): Not verified in Task 2, Red run (measured), Task 2, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`), FactMapper, FactMapperTest

### Community 127 - "org.slf4j.Logger"
Cohesion: 0.17
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "Task 4"
Cohesion: 0.13
Nodes (16): Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Findings that are not fixed (for the controller), Not verified in Task 1, Not verified in Task 4, Notes for Task 5, Red run (measured), Red runs (measured) (+8 more)

### Community 132 - "seatStream.test.ts"
Cohesion: 0.18
Nodes (12): GOLDEN_PATH, goldenFrames, goldenText, encoder, ok(), run(), streamOf(), createSseParser() (+4 more)

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.07
Nodes (8): Text, LogText, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 137 - "Envelope"
Cohesion: 0.19
Nodes (21): Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), 1. Sub-phase split, 2. Verified facts, 3. Decisions for 5a (full detail in the 5a plan), 4. 5b notification (ADR level), 5. 5c waiting room and rate limit (ADR level), 6. Risks and honest limits (+13 more)

### Community 139 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "Task 6"
Cohesion: 0.15
Nodes (13): Lệch so với kế hoạch (Task 8), Răng (measured), Test đỏ trước (measured, `bash /tmp/tp-4b2/bg.sh t8red2 -pl services/gateway test -Dtest=RoutesTest,BookingRouteSecurityTest`), Controller action: build and recreate (measured), Live check through the gateway (measured, one run; event id masked), Not verified in Task 6, Red run (measured), Task 5 concerns, as seen through the gateway (+5 more)

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.23
Nodes (8): Chưa kiểm (Task 5), Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "useBookingFeed.ts"
Cohesion: 0.06
Nodes (46): Chưa kiểm (sau phản biện), Chưa kiểm (Task 2), Cổng sau sửa (measured, cây `feat/phase4c-ui` sau commit `1be0374`), Lệch so với kế hoạch (Task 2), Nhóm 1 – yêu cầu tạo chưa biết kết quả không bao giờ dẫn tới booking thứ hai (`587b4cc`), Nhóm 2 – poll (`1c83a54`), Nhóm 3 – REFUNDING (`403fc1d`), Nhóm 4 – nút ghế (`811c526`) (+38 more)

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

### Community 153 - "StreamController.java"
Cohesion: 0.10
Nodes (5): Throwing, EventSummary, PageResult, EventController, InventoryController

### Community 154 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.21
Nodes (4): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestLimits, Tokens

### Community 156 - "FakeCatalogClient"
Cohesion: 0.21
Nodes (3): RestCatalogClient, FakeCatalogConfig, FakeCatalogClient

### Community 157 - "org.springframework.transaction.PlatformTransactionManager"
Cohesion: 0.15
Nodes (6): MessagingSchemaDriftTest, ExpirySweeper, HoldService, OpenSaleService, SeatEventPublisher, SeatSnapshotService

### Community 159 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.13
Nodes (15): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+7 more)

### Community 160 - ".json"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 161 - "TicketPool"
Cohesion: 0.17
Nodes (12): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Realtime seat map (phase 5a), Run it (+4 more)

### Community 162 - "useSeatMap.ts"
Cohesion: 0.09
Nodes (41): Behaviour as built, Deviations from the brief and decisions where it was silent, Deviations from the plan, and decisions where it is silent, Handoff to Task 10 and Task 12, Live check (optional, measured, one run, one machine), Not verified in Task 8, Red runs (measured), Task 8 (+33 more)

### Community 164 - "seatStream.ts"
Cohesion: 0.21
Nodes (11): ADR-0010, Deviations from the plan, and decisions where it is silent, openSeatStream(), REASONS, ResyncReason, resyncReason(), SeatStreamOptions, STALE_AFTER_MS (+3 more)

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 166 - ".truncate"
Cohesion: 0.29
Nodes (3): Not verified in Task 5, DegradingDeadLetterRecoverer, Degraded

### Community 167 - "BookingViewTest"
Cohesion: 0.23
Nodes (8): Chưa kiểm và ghi chú cho task sau (Task 1), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`), BookingViewTest

### Community 169 - ".write"
Cohesion: 0.08
Nodes (11): Task 5b – DLT de bản ghi lớn và traceId, Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards), Task 9: Message pact seat-inventory to realtime (M), EnvelopeCodec, OutboxWriter, OutboxWriterTest, ReleaseReason, EXPIRED (+3 more)

### Community 171 - "SagaInvariantsTest"
Cohesion: 0.24
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 172 - ".send"
Cohesion: 0.21
Nodes (4): RawHttp, Reply, StreamMethodTest, WireEdgeTest

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "useSeatStream.ts"
Cohesion: 0.25
Nodes (10): Consequences and what was not verified, Red runs (measured), Task 8b, Teeth (measured; each mutation applied to the file named, then `src/realtime/useSeatMap.test.tsx` and `src/pages/EventDetailPage.realtime.test.tsx` run (49 tests, 50 once `aStreamThatCameBackWhileTheEventIsNotOpenSaysNothing` was added; `EventDetailPage.test.tsx` was not part of the mutation runs), the file written back from the text read before the mutation and compared equal afterwards), StreamToken, parseSeatDelta(), sleep(), TokenBox (+2 more)

### Community 175 - "BookingException"
Cohesion: 0.10
Nodes (5): BookingException, InvalidToken, KeyReused, NotCancellable, NotFound

### Community 177 - "CatalogClient"
Cohesion: 0.29
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 178 - "realtime.yml"
Cohesion: 0.09
Nodes (21): runs-on, steps, jobs, build, name, on, pull_request, push (+13 more)

### Community 179 - ".open"
Cohesion: 0.24
Nodes (3): OpenSaleResult, NewSeat, OpenSaleServiceTest

### Community 180 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.07
Nodes (10): Chạy pact nhiều lần (measured), Số đo (measured), SeatsConfirmed, PaymentReplyPactTest, ReplyPacts, SeatInventoryReplyPactTest, BookingCommandsPactTest, SeatFactsPactTest (+2 more)

### Community 181 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.08
Nodes (26): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 7a), Chạy lại các script verify trên stack thật (measured), Chạy pact nhiều lần (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured) (+18 more)

### Community 183 - "EventDetailPage.tsx"
Cohesion: 0.07
Nodes (41): react-router, ApiError, apiGet(), ApiProblem, RequestOptions, describeApiError(), isUnauthorized(), texts (+33 more)

### Community 185 - "Event"
Cohesion: 0.13
Nodes (7): CreateEventCommand, EventDetail, VenueRef, Event, EventStatus, DRAFT, PUBLISHED

### Community 186 - "PaymentService.java"
Cohesion: 0.13
Nodes (6): OutboxPaymentReplyPublisher, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 187 - "Cấu trúc file"
Cohesion: 0.11
Nodes (18): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+10 more)

### Community 188 - "Giai đoạn 4b-2: booking service"
Cohesion: 0.20
Nodes (10): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md), Giai đoạn 4b-2: booking service, Giới hạn đã biết, Hạn và `attention`, Khởi động và bộ nhớ, Một booking đi qua hệ thống, Vì sao chỉ có một đường ghi outbox (+2 more)

### Community 189 - ".charge"
Cohesion: 0.27
Nodes (8): Vì sao đúng một lần và vì sao không tính tiền hai lần, ChargeRequest, Payment, PaymentOutcome, Failed, Pending, PaymentService, PaymentConcurrencyTest

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.22
Nodes (9): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), realtime and gateway under 1000 streams (phase 5a), Resource baseline (phase 1), seat-inventory memory (phase 3) (+1 more)

### Community 191 - "PaymentFailure"
Cohesion: 0.11
Nodes (11): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+3 more)

### Community 192 - "SeatFactsPactVerificationTest"
Cohesion: 0.19
Nodes (8): Byte-for-byte regeneration (measured), Counts (measured), Deviations from the plan, and decisions where it is silent, Existing provider verifications do not see the new pact (measured), Finding: the existing comment on topics is wrong in this tree (measured), Not verified in Task 9, Task 9, SeatFactsPactVerificationTest

### Community 193 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 196 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 197 - "StreamAuthTest"
Cohesion: 0.16
Nodes (9): Deviations from the plan, and decisions where it is silent, Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures), Red runs (measured), Task 5, Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`), Phía server, StreamClosedLogTest, FailureTest (+1 more)

### Community 198 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 199 - "org.junit.jupiter.api.Test"
Cohesion: 0.09
Nodes (4): JwtRoleWiringTest, KeycloakLikeTokens, InventoryApiTest, MessagingSchemaDriftTest

### Community 200 - "ADR 0013 – Phase 5a deviations and measured results"
Cohesion: 0.13
Nodes (15): ADR 0013 – Phase 5a deviations and measured results, Deviations from the plan and the brief, and decisions where it was silent, Deviations from the plan and the brief, and decisions where they were silent, Latency (measured, same host, ms, UI path through the gateway), Not verified, Not verified, Not verified in Task 11, Per-test times (measured, list reporter, three full runs) (+7 more)

### Community 206 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.08
Nodes (36): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Sau review đối kháng (2026-12-21), Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 8 – Compose, chạy thật, đo bộ nhớ, Vị trí trong hệ thống (+28 more)

### Community 207 - "SeatsHeld"
Cohesion: 0.09
Nodes (32): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1) (+24 more)

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 212 - ".snapshot"
Cohesion: 0.36
Nodes (4): SeatSnapshot, Row, Section, SeatSnapshotServiceTest

### Community 214 - "ReplyPublisherTest"
Cohesion: 0.47
Nodes (3): Refunded, Succeeded, ReplyPublisherTest

### Community 215 - "SseFramesTest"
Cohesion: 0.10
Nodes (15): Decisions where the plan is silent, and deviations, Deviations from the plan, and decisions where it is silent, SeatChange, CloseReason, CLIENT, ERROR, OVERFLOW, RESTART (+7 more)

### Community 216 - "Sau review đối kháng 4b-1"
Cohesion: 0.25
Nodes (8): F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate, Những gì reviewer KHÔNG thử, và lần sửa này cũng không thử, Sau review đối kháng 4b-1, Số đo cuối

### Community 217 - "Task 12"
Cohesion: 0.25
Nodes (8): Attempts (measured; one sample per cell; limit 409.6 MiB = 80% of 512 MiB), Final gate (measured, 2026-12-27), Findings of the memory gate, Not verified in Task 12, Task 12, The committed configuration, proven (measured), The method and its scratch files (measured, all outside the repo), The plan's final gate item by item, and the scan of the diff (measured unless marked)

### Community 219 - "realtime"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, realtime

### Community 221 - "seat-inventory"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, seat-inventory

### Community 222 - "Task 0"
Cohesion: 0.29
Nodes (7): Counts (measured), Deviations from the plan, Disk (measured, `df -h`), Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before"), Polling baseline (measured, n = 3, F7 repeated in this tree), Ports and containers (measured, `docker ps`), Task 0

### Community 223 - "JwtRoleWiringTest"
Cohesion: 0.33
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), JwtRoleWiringTest, FakeKeycloak

### Community 224 - "Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE"
Cohesion: 0.29
Nodes (7): Bản đồ tới code, Chứng cứ, Giai đoạn 5a: ghế đổi theo thời gian thực qua SSE, Giới hạn trung thực, Hợp đồng của luồng, Luồng: mở luồng, snapshot, delta, Vị trí trong hệ thống

### Community 225 - "RefundFailed"
Cohesion: 0.29
Nodes (7): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quét chỗ trống, Tự rà soát (viết cuối, 2026-12-27 00:27 giờ máy dev; đã sửa theo lượt phản biện của advisor lúc 00:23), RefundFailed

### Community 226 - "Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)"
Cohesion: 0.29
Nodes (7): Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), REST (from-ADR 0006 mục 5 và ADR 0008 mục 3, 5; đường dẫn theo E1), Saga: đầu vào, trạng thái, bảng mong đợi (from-ADR 0008 mục 5; dạng dữ liệu test là plan), Schema `V1__booking.sql` (plan; từ ADR 0008 mục 5, thêm cột ghi ở E4 và E20), Sổ Errata 4b-2 (chỗ ADR 0008 hở hoặc cần chốt; Task 10 chép vào ADR 0008 và ADR 0010 sau khi đối chiếu với mã)

### Community 227 - "PaymentCompleter"
Cohesion: 0.43
Nodes (3): PaymentCompleter, PaymentReplyPublisher, CompleterScheduler

### Community 229 - "Task 8 – Compose, gateway và cổng kiểm image (2026-12-27)"
Cohesion: 0.22
Nodes (9): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`), Số đo (measured), Task 8 – Compose, gateway và cổng kiểm image (2026-12-27) (+1 more)

### Community 230 - "Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27)"
Cohesion: 0.40
Nodes (5): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Chưa kiểm (Task 9), Răng (measured), Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27), Test đỏ trước (measured)

### Community 231 - "Kiến trúc TicketPool theo từng giai đoạn"
Cohesion: 0.50
Nodes (4): Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 5a, Kiến trúc TicketPool theo từng giai đoạn

### Community 233 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

## Knowledge Gaps
- **62 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+57 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1246 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **55 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `usePolling` to `useSeatMap.ts`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `Envelope`, `useBookingFeed.ts`, `reconnect.ts`, `EventDetailPage.tsx`, `EventDetailPage.test.tsx`, `Tasks`?**
  _High betweenness centrality (0.064) - this node is a cross-community bridge._
- **Are the 48 inferred relationships involving `Seed` (e.g. with `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` and `.twoTransactionsLockingOneBookingSerialize()`) actually correct?**
  _`Seed` has 48 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _62 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `Verified facts` connect `usePolling` to `au.com.dius.pact.provider.MessageAndMetadata`, `BookingRepository`, `Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)`, `WireEdgeTest`, `BookingIntegrationTest`, `Booking`?**
  _High betweenness centrality (0.033) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Envelope` connect `Envelope` to `StreamAuthTest`, `assertthat`, `.write`, `.read`, `uuid`, `au.com.dius.pact.provider.MessageAndMetadata`, `Giai đoạn 4b-2 – booking service Implementation Plan`, `SeatsHeld`, `PaymentReplyPactVerificationTest`, `FactConsumerKafkaTest`, `Tasks`?**
  _High betweenness centrality (0.030) - this node is a cross-community bridge._