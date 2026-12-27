# Graph Report - TicketPool  (2026-12-27)

## Corpus Check
- 396 files · ~313,530 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 15 file(s) not represented in the graph (top: (none) 11, .xml 2, .example 1)

## Summary
- 4098 nodes · 11702 edges · 182 communities (150 shown, 32 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 2076 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `68310dd5`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- package.json
- environment
- duration
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- useCreateBooking.test.tsx
- File structure
- InventoryIntegrationTest
- useSessionGuard
- fixtures.ts
- compilerOptions
- BookingWebPactVerificationTest
- compilerOptions
- File structure
- Cấu trúc file
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- org.springframework.context.annotation.Bean
- SagaTableTest
- SeatFactsTest
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- dev.ticketpool.messaging.OutboxWriter
- org.slf4j.Logger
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
- events.ts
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
- useBookingFeed.ts
- .insert
- idempotencyKeys.ts
- uuid
- BookingPage.tsx
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- SeatRepository
- verify-phase3.sh
- InventoryException
- Tasks
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- org.apache.kafka.clients.consumer.ConsumerRecord
- File structure
- PaymentCommandKafkaTest
- Giai đoạn 3: seat-inventory
- BookingException
- presentBooking.test.ts
- properties
- SeatCommandKafkaTest
- BookingController.java
- .run
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- org.junit.jupiter.params.ParameterizedTest
- BookingRepository
- OutboxRelayTest
- .layout
- .open
- booking/JwtRoleWiringTest.java
- inventory
- Reason
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- .payload
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- PaymentRepository
- payment/src/main/resources/application.yaml
- DeadlineServiceTest
- consumer
- kafka
- BookingCommandPactVerificationTest
- spring
- steps
- .write
- Phát hiện, việc đã làm, việc còn mở
- Seed
- payment
- Row
- ADR 0009 – Phase 4b-1 deviations and measured results
- org.springframework.jdbc.core.simple.JdbcClient
- org.junit.jupiter.api.BeforeEach
- EventService
- .listPublished
- Task 1 – Khung module booking và đóng gói cho CI (2026-12-27)
- Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui)
- BookingRestTest
- ReplyPublisherTest
- org.springframework.boot.autoconfigure.SpringBootApplication
- PaymentCommandHandlerTest
- AcceptNegotiationTest.java
- spring
- PaymentOutcome
- TestInfra
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- booking/web/ProblemAdvice.java
- BookingProperties
- WireEdgeTest
- properties
- HoldConcurrencyTest
- EventDetailPage.tsx
- management
- booking/src/main/resources/application.yaml
- consumer
- EventDetailPage.test.tsx
- kafka
- spring
- jwt
- deadline
- SagaInvariantsTest
- InputLimitsTest
- ReplyPublisherTest
- DeadlineScheduler
- PaymentStatus
- TicketPool
- SagaInput
- .outboxRows
- ADR 0003: Phase 2 deviations from the plan
- .truncate
- Sau review đối kháng 4b-1
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- InboxTest
- .of
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- Giai đoạn 1: nền tảng
- ExpirySweeper
- scripts
- dev.ticketpool.messaging.Envelope
- au.com.dius.pact.consumer.junit5.PactTestFor
- org.junit.jupiter.api.Test
- JwtRoleWiringTest
- HoldRepository
- BookingController.java
- PaymentCompleterTest
- Resource baseline (phase 1)
- PaymentFailure
- booking
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- EnvelopeCodec
- Kiến trúc TicketPool theo từng giai đoạn
- ADR 0007 – Phase 4a deviations and measured results
- ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `WireEdgeTest` - 46 edges
4. `BookingRepositoryTest` - 41 edges
5. `DeadlineServiceTest` - 40 edges
6. `ReplyHandlerTest` - 38 edges
7. `SeatCommandKafkaTest` - 36 edges
8. `PaymentCommandKafkaTest` - 35 edges
9. `BookingRestTest` - 35 edges
10. `SagaInput` - 34 edges

## Surprising Connections (you probably didn't know these)
- `Task 1: Module skeleton (M)` --references--> `Envelope`  [INFERRED]
  docs/superpowers/plans/2026-12-27-phase5a-realtime.md → libs/messaging/src/main/java/dev/ticketpool/messaging/Envelope.java
- `Task 5: Stream endpoint, security, errors, shutdown, logging (L)` --references--> `WireEdgeTest`  [INFERRED]
  docs/superpowers/plans/2026-12-27-phase5a-realtime.md → services/booking/src/test/java/dev/ticketpool/booking/WireEdgeTest.java
- `Task 7: Web SSE reader (M)` --references--> `usePolling()`  [INFERRED]
  docs/superpowers/plans/2026-12-27-phase5a-realtime.md → web/src/hooks/usePolling.ts
- `Self-review` --references--> `SeatStatus`  [INFERRED]
  docs/superpowers/plans/2026-12-27-phase5a-realtime.md → web/src/components/seatStatus.ts
- `Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java

## Import Cycles
- None detected.

## Communities (182 total, 32 thin omitted)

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
Cohesion: 0.08
Nodes (30): jsdom, oxlint, @pact-foundation/pact, @testing-library/jest-dom, @testing-library/user-event, @types/node, @types/react, @types/react-dom (+22 more)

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

### Community 9 - "Section"
Cohesion: 0.14
Nodes (4): Event, SeatRow, Section, Venue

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

### Community 14 - "useCreateBooking.test.tsx"
Cohesion: 0.07
Nodes (26): Cổng cuối (measured, cây `feat/phase4c-ui`, HEAD `e10318a` cộng các tệp tài liệu chưa commit), BOOKING_ID, bookingView(), CREATED_AT, timed(), createSession(), Where(), Wrapper() (+18 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "InventoryIntegrationTest"
Cohesion: 0.21
Nodes (6): Task 7 – Sweeper và race với confirm, SeatSnapshot, Row, Section, SeatSnapshotServiceTest, SweeperTest

### Community 17 - "useSessionGuard"
Cohesion: 0.06
Nodes (69): Task 9: UI seat status and polling, Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Bàn giao từ Task 4 (trạng thái), Chưa kiểm (Task 4), Chưa kiểm (Task 5), Decisions (+61 more)

### Community 18 - "fixtures.ts"
Cohesion: 0.04
Nodes (57): bookingApi, bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, BookingState (+49 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "BookingWebPactVerificationTest"
Cohesion: 0.06
Nodes (30): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Chưa kiểm và ghi chú cho task sau (Task 1), Consumer (measured, `npm run test:pact`), Cổng (measured), Cổng web (measured) (+22 more)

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

### Community 26 - "org.springframework.context.annotation.Bean"
Cohesion: 0.05
Nodes (20): Task 4: FACTOR_BEARER authority, MessagingWiring, SecurityConfig, BookingTopicsConfig, TestcontainersConfig, SecurityConfig, RealmRoleConverterTest, TestcontainersConfig (+12 more)

### Community 27 - "SagaTableTest"
Cohesion: 0.13
Nodes (8): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), SagaTableTest, Exp, Pair, Row

### Community 28 - "SeatFactsTest"
Cohesion: 0.30
Nodes (3): Task 5 – seat-inventory nối vào thư viện, facts, MessagingSchemaDriftTest, SeatFactsTest

### Community 29 - "verify-phase2.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase2.sh script, token()

### Community 30 - ".oxlintrc.json"
Cohesion: 0.33
Nodes (5): plugins, rules, react/only-export-components, react/rules-of-hooks, $schema

### Community 31 - "ADR 0002 – Định danh ghế (seat key)"
Cohesion: 0.40
Nodes (4): ADR 0002 – Định danh ghế (seat key), Bối cảnh, Hệ quả, Quyết định

### Community 32 - "dev.ticketpool.messaging.OutboxWriter"
Cohesion: 0.11
Nodes (9): Task 9: Message pact seat-inventory to realtime (M), OutboxBookingOutbox, OutboxPaymentReplyPublisher, SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher (+1 more)

### Community 33 - "org.slf4j.Logger"
Cohesion: 0.15
Nodes (8): MalformedMessageException, ReplyService, ReplyHandler, ReplyListener, PaymentCommandHandler, PaymentCommandListener, SeatCommandHandler, SeatCommandListener

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.16
Nodes (5): Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, HoldService, ConfirmSweeperRaceTest, HoldServiceTest, InventoryIntegrationTest

### Community 43 - "services"
Cohesion: 0.13
Nodes (14): name, image, mem_limit, ports, profiles, mem_limit, ports, profiles (+6 more)

### Community 44 - "events.ts"
Cohesion: 0.17
Nodes (8): apiGet(), createEventsApi(), eventsApi, AUTH, pact, createInventoryApi(), EventDetail, Page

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
Cohesion: 0.10
Nodes (15): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+7 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.12
Nodes (31): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27) (+23 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 60 - "useBookingFeed.ts"
Cohesion: 0.06
Nodes (40): Chưa kiểm (sau phản biện), Cổng sau sửa (measured, cây `feat/phase4c-ui` sau commit `1be0374`), Lệch so với kế hoạch (Task 2), Nhóm 1 – yêu cầu tạo chưa biết kết quả không bao giờ dẫn tới booking thứ hai (`587b4cc`), Nhóm 2 – poll (`1c83a54`), Nhóm 3 – REFUNDING (`403fc1d`), Nhóm 4 – nút ghế (`811c526`), Nhóm 5 – gia hạn token không gỡ sơ đồ ghế (`1be0374`) (+32 more)

### Community 61 - ".insert"
Cohesion: 0.08
Nodes (14): Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), HoldSeats, Cancel, InsertResult (+6 more)

### Community 62 - "idempotencyKeys.ts"
Cohesion: 0.39
Nodes (6): bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint()

### Community 63 - "uuid"
Cohesion: 0.08
Nodes (3): EventLayout, CreateEventRequest, SeatAlreadyHeldException

### Community 64 - "BookingPage.tsx"
Cohesion: 0.14
Nodes (15): BookingStatus(), BookingStatusProps, CancelControl(), CancelControlProps, estimateSkewMs(), formatClock(), secondsLeft(), NOW (+7 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "InventoryException"
Cohesion: 0.07
Nodes (10): CatalogEventNotFoundException, CatalogUnavailableException, EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException (+2 more)

### Community 70 - "Tasks"
Cohesion: 0.07
Nodes (26): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Lệch so với kế hoạch (Task 8), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`) (+18 more)

### Community 71 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.18
Nodes (11): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c), 6. Độ tin cậy: outbox, relay, inbox, 7. Quy tắc lỗi, 8. Phiên bản và hạ tầng (đã kiểm ngày 2026-12-20) (+3 more)

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "PaymentCommandKafkaTest"
Cohesion: 0.08
Nodes (39): Vị trí trong hệ thống, Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan) (+31 more)

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "BookingException"
Cohesion: 0.10
Nodes (5): BookingException, InvalidToken, KeyReused, NotCancellable, NotFound

### Community 77 - "presentBooking.test.ts"
Cohesion: 0.12
Nodes (23): BookingView, assertNever(), DELAY_NOTICE_AFTER_MS, failureDetail(), formatMoney(), isDelayed(), presentState(), progress() (+15 more)

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "SeatCommandKafkaTest"
Cohesion: 0.19
Nodes (4): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, KafkaTestSupport, SeatCommandKafkaTest

### Community 81 - ".run"
Cohesion: 0.17
Nodes (3): SagaRunnerLoggingTest, LockedBooking, SagaSamples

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

### Community 86 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.07
Nodes (14): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), Test đỏ trước (measured), FailureReply, BookingKafkaTest (+6 more)

### Community 88 - "OutboxRelayTest"
Cohesion: 0.33
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 89 - ".layout"
Cohesion: 0.13
Nodes (5): CreateEventCommand, EventDetail, RowLayout, SectionLayout, VenueRef

### Community 90 - ".open"
Cohesion: 0.06
Nodes (23): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+15 more)

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "Reason"
Cohesion: 0.11
Nodes (14): InvalidRequest, Reason, BODY_NOT_OBJECT, EVENT_ID, KEY_MISSING, KEY_VALUE, MALFORMED, SEAT_COUNT (+6 more)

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

### Community 98 - ".payload"
Cohesion: 0.18
Nodes (3): EnvelopeCodecTest, Money, Sample

### Community 99 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.25
Nodes (7): Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "DeadlineServiceTest"
Cohesion: 0.07
Nodes (21): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+13 more)

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingCommandPactVerificationTest"
Cohesion: 0.05
Nodes (49): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chưa kiểm (Task 7a), Chưa kiểm (Task 7b), Chưa kiểm (Task 9), Chạy lại các script verify trên stack thật (measured) (+41 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 109 - "Phát hiện, việc đã làm, việc còn mở"
Cohesion: 0.17
Nodes (12): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1), 9. Kiểm chứng (+4 more)

### Community 110 - "Seed"
Cohesion: 0.13
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Seed, BookingRepositoryTest

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.35
Nodes (3): BookingSchemaTest, Row, Violation

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.12
Nodes (16): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, Kết luận phase 4b-1 (2026-12-26), Lần chạy CI đầu tiên của PR #3 (2026-12-26), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt), Lệch so với kế hoạch ở Task 8 (đã sửa tại chỗ, thay đổi nhỏ nhất), Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test) (+8 more)

### Community 114 - "org.springframework.jdbc.core.simple.JdbcClient"
Cohesion: 0.13
Nodes (6): Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxRelayLoop

### Community 115 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.10
Nodes (5): Task 3: BookingRepository, LockedBooking và cổng outbox duy nhất (L, PR A), PactVerificationTest, AcceptAnyToken, CompleterSchedulerTest, PaymentIntegrationTest

### Community 116 - "EventService"
Cohesion: 0.12
Nodes (9): EventService, EventRepository, EventStatus, DRAFT, PUBLISHED, SectionRepository, VenueRepository, EventController (+1 more)

### Community 117 - ".listPublished"
Cohesion: 0.27
Nodes (3): EventSummary, PageResult, QueryCountTest

### Community 118 - "Task 1 – Khung module booking và đóng gói cho CI (2026-12-27)"
Cohesion: 0.25
Nodes (8): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured)

### Community 119 - "Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui)"
Cohesion: 0.06
Nodes (29): Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (Task 7), Hành vi thật của trình duyệt (measured; lần đầu các đường này chạy trên stack thật), Lệch so với kế hoạch (Task 7), Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui), Teeth (measured), Xanh (measured), Đỏ trước (measured) (+21 more)

### Community 121 - "BookingRestTest"
Cohesion: 0.20
Nodes (8): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 5), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Lệch so với kế hoạch (Task 1), AccessTest, BookingRestTest

### Community 123 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.19
Nodes (6): Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), BookingApplication, EventCatalogApplication, GatewayApplication, PaymentApplication, SeatInventoryApplication

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - "PaymentOutcome"
Cohesion: 0.30
Nodes (7): ChargeRequest, Payment, PaymentOutcome, Failed, Pending, PaymentService, PaymentConcurrencyTest

### Community 132 - "TestInfra"
Cohesion: 0.12
Nodes (3): KafkaOutboxPublisher, KafkaOutboxPublisherTest, TestInfra

### Community 133 - "SeatCommandHandlerTest"
Cohesion: 0.33
Nodes (3): Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 7b và Task 10 tham chiếu), BookingRef, SeatCommandHandlerTest

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.06
Nodes (7): LenientTextDeserializer, Text, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 137 - "booking/web/ProblemAdvice.java"
Cohesion: 0.12
Nodes (5): ProblemAdvice, InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 138 - "BookingProperties"
Cohesion: 0.23
Nodes (7): Test đỏ trước (measured), BookingOutbox, BookingProperties, Deadline, BookingService, DeadlineService, SagaRunner

### Community 139 - "WireEdgeTest"
Cohesion: 0.06
Nodes (38): ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Chưa kiểm (Task 2), Chưa kiểm (Task 3), Chưa kiểm (Task 8), Kiểm tra trên trình duyệt thật (measured, không commit), Kiểm tài liệu (measured), Lệch so với kế hoạch (Task 0) (+30 more)

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "EventDetailPage.tsx"
Cohesion: 0.10
Nodes (28): Task 3: Seat selection (M), isUnauthorized(), inventoryApi, EventLayout, SeatSnapshot, emptySelection, MAX_SEATS, SeatSelection (+20 more)

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "EventDetailPage.test.tsx"
Cohesion: 0.06
Nodes (53): Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, react, react-dom, react-router, @testing-library/react, dependencies, oidc-client-ts@^3.5.0 (+45 more)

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

### Community 153 - "SagaInvariantsTest"
Cohesion: 0.30
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 154 - "InputLimitsTest"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 155 - "ReplyPublisherTest"
Cohesion: 0.12
Nodes (6): Bounded, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 157 - "DeadlineScheduler"
Cohesion: 0.21
Nodes (5): DeadlineScheduler, PaymentCompleter, PaymentReplyPublisher, CompleterScheduler, SweeperScheduler

### Community 159 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 161 - "TicketPool"
Cohesion: 0.17
Nodes (12): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Run it, Status (+4 more)

### Community 163 - "SagaInput"
Cohesion: 0.25
Nodes (16): 4. payment (4b-1), Errata 4b-2, Lần khởi động đầu của booking (measured; chụp một lần, không lặp lại được vì group `booking` đã commit offset), Phát hiện, việc đã làm, việc còn mở, Việc Task 2 để lại cho Task 3 (cả ba đã làm), Vị trí trong hệ thống, SagaInput, PaymentFailed (+8 more)

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.12
Nodes (16): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, Task 10: testing-library cleanup (+8 more)

### Community 168 - "Sau review đối kháng 4b-1"
Cohesion: 0.25
Nodes (8): F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate, Những gì reviewer KHÔNG thử, và lần sửa này cũng không thử, Sau review đối kháng 4b-1, Số đo cuối

### Community 169 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.26
Nodes (4): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestLimits, Tokens

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "Giai đoạn 1: nền tảng"
Cohesion: 0.33
Nodes (5): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu

### Community 175 - "ExpirySweeper"
Cohesion: 0.09
Nodes (4): MessagingSchemaDriftTest, ExpirySweeper, OpenSaleService, SeatSnapshotService

### Community 176 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 178 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.13
Nodes (10): 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, SeatMessages, Failure, SeatReleasedFact, SeatsConfirmedReply (+2 more)

### Community 180 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.08
Nodes (8): Chạy pact nhiều lần (measured), Số đo (measured), PaymentReplyPactTest, ReplyPacts, SeatInventoryReplyPactTest, BookingCommandsPactTest, CatalogClientPactTest, BookingCommandsPactTest

### Community 181 - "org.junit.jupiter.api.Test"
Cohesion: 0.10
Nodes (5): JwtRoleWiringTest, KeycloakLikeTokens, InventoryApiTest, JwtRoleWiringTest, KeycloakLikeTokens

### Community 185 - "JwtRoleWiringTest"
Cohesion: 0.33
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), JwtRoleWiringTest, FakeKeycloak

### Community 186 - "HoldRepository"
Cohesion: 0.21
Nodes (6): Hold, HoldStatus, ACTIVE, CONFIRMED, RELEASED, HoldRepository

### Community 188 - "BookingController.java"
Cohesion: 0.23
Nodes (3): BookingController, BookingView, CreateBookingRequest

### Community 189 - "PaymentCompleterTest"
Cohesion: 0.20
Nodes (9): Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ, Một lệnh Charge đi qua hệ thống, Vì sao đúng một lần và vì sao không tính tiền hai lần, Vòng đời một dòng payment (+1 more)

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.22
Nodes (8): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

### Community 191 - "PaymentFailure"
Cohesion: 0.09
Nodes (13): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+5 more)

### Community 193 - "booking"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, booking

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 195 - "EnvelopeCodec"
Cohesion: 0.16
Nodes (3): EnvelopeCodec, Inbox, OutboxWriter

### Community 196 - "Kiến trúc TicketPool theo từng giai đoạn"
Cohesion: 0.50
Nodes (4): Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4c, Kiến trúc TicketPool theo từng giai đoạn

### Community 199 - "ADR 0007 – Phase 4a deviations and measured results"
Cohesion: 0.20
Nodes (8): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Sau review đối kháng (2026-12-21), Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 8 – Compose, chạy thật, đo bộ nhớ, SeatKey

### Community 200 - "ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)"
Cohesion: 0.50
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

## Knowledge Gaps
- **48 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+43 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1045 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **32 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `useSessionGuard` to `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `EventDetailPage.tsx`, `fixtures.ts`, `EventDetailPage.test.tsx`, `Booking`, `useBookingFeed.ts`?**
  _High betweenness centrality (0.056) - this node is a cross-community bridge._
- **Are the 48 inferred relationships involving `Seed` (e.g. with `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` and `.twoTransactionsLockingOneBookingSerialize()`) actually correct?**
  _`Seed` has 48 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _48 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `Verified facts` connect `Booking` to `Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)`, `DeadlineServiceTest`, `BookingCommandPactVerificationTest`, `WireEdgeTest`, `Seed`, `useSessionGuard`?**
  _High betweenness centrality (0.030) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `BookingIntegrationTest` connect `DeadlineServiceTest` to `org.slf4j.Logger`, `BookingCommandPactVerificationTest`, `WireEdgeTest`, `Seed`, `ExpirySweeper`, `Row`, `org.junit.jupiter.api.BeforeEach`, `BookingWebPactVerificationTest`, `Booking`, `Task 1 – Khung module booking và đóng gói cho CI (2026-12-27)`, `Task 7 – Luồng Playwright (xác nhận, từ chối, hủy) và ba ảnh bằng chứng (2026-12-27, nhánh feat/phase4c-ui)`, `org.junit.jupiter.params.ParameterizedTest`, `BookingRestTest`, `org.junit.jupiter.api.Test`, `booking/JwtRoleWiringTest.java`, `.insert`?**
  _High betweenness centrality (0.024) - this node is a cross-community bridge._