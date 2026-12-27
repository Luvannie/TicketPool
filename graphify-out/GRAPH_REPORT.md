# Graph Report - TicketPool  (2026-12-27)

## Corpus Check
- 427 files · ~330,334 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 17 file(s) not represented in the graph (top: (none) 12, .xml 3, .example 1)

## Summary
- 4493 nodes · 13100 edges · 218 communities (173 shown, 45 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 2386 edges (avg confidence: 0.89)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `ecea0236`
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
- BookingPanel.tsx
- File structure
- ReplyKafkaTest
- useSessionGuard
- fixtures.ts
- compilerOptions
- WireEdgeTest
- duration
- compilerOptions
- File structure
- Cấu trúc file
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- SagaTableTest
- spring
- verify-phase2.sh
- .oxlintrc.json
- ADR 0002 – Định danh ghế (seat key)
- ADR 0011 – Phase 4c deviations and measured results
- DeadlineServiceTest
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
- useCreateBooking.test.tsx
- BookingProperties
- createIdempotencyStore
- BookingRepository
- pollDelayMs
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- SeatRepository
- verify-phase3.sh
- InventoryException
- booking.spec.ts
- org.junit.jupiter.params.provider.ValueSource
- StreamHub
- File structure
- dev.ticketpool.messaging.Envelope
- Giai đoạn 3: seat-inventory
- Giai đoạn 4b-2 – booking service Implementation Plan
- SeatMessages
- properties
- org.apache.kafka.clients.consumer.ConsumerRecord
- BookingController.java
- .run
- seat-inventory/src/main/resources/application.yaml
- consumer
- verify-phase4b.sh
- spring
- ReplyHandlerTest
- FactConsumerKafkaTest
- OutboxRelayTest
- Event
- BookingWebPactVerificationTest
- uuid
- inventory
- assertthat
- kafka
- jwt
- management
- Giai đoạn 2: event-catalog và giao diện
- .payload
- StreamHubStressTest
- PaymentRepository
- payment/src/main/resources/application.yaml
- org.junit.jupiter.params.ParameterizedTest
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
- booking/web/ProblemAdvice.java
- Event
- BookingCommandPactVerificationTest
- EventDetailPage.test.tsx
- types.ts
- SimulatedPeerTestBase
- Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)
- PaymentConcurrencyTest.java
- ADR 0010 – Phase 4b-2 deviations and measured results
- BookingRestTest
- uuid
- PaymentCommandHandlerTest
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- AcceptNegotiationTest
- SagaRunnerTest
- spring
- map
- TestInfra
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- org.springframework.http.ProblemDetail
- java.util.regex.Pattern
- SecurityTest
- Reason
- properties
- HoldConcurrencyTest
- EventDetailPage.tsx
- management
- booking/src/main/resources/application.yaml
- org.apache.kafka.clients.admin.NewTopic
- consumer
- EventDetailPage.test.tsx
- kafka
- spring
- jwt
- deadline
- org.springframework.transaction.support.TransactionTemplate
- Task 4
- ReplyPublisherTest
- org.springframework.boot.autoconfigure.SpringBootApplication
- DeadlineScheduler
- README.md
- PaymentStatus
- InputLimitsTest
- TicketPool
- ADR 0013 – Phase 5a deviations and measured results
- SagaInput
- .outboxRows
- ADR 0003: Phase 2 deviations from the plan
- BookingViewTest
- Sau review đối kháng 4b-1
- Tasks
- InboxTest
- PaymentReplyPactVerificationTest
- 2. Verified facts
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- architecture/README.md
- org.slf4j.Logger
- scripts
- org.springframework.context.annotation.Configuration
- realtime.yml
- SagaTableTest
- au.com.dius.pact.consumer.junit5.PactTestFor
- .snapshot
- org.springframework.context.annotation.Import
- .write
- RoutesTest
- org.junit.jupiter.api.Test
- JwtRoleWiringTest
- PeerSimulator
- tools.jackson.databind.JsonNode
- Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)
- Resource baseline (phase 1)
- PaymentFailure
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
- booking
- Giai đoạn 4c: giao diện giữ ghế và thanh toán
- EnvelopeCodec
- .create
- BookingException
- SweeperTest
- OutboxRelayLoop
- Subscription
- .theConsumerBeanFeedsTheHubBeanFromTheRealTopic
- CapacityExceededException
- gateway/SecurityConfig.java
- BookingPropertiesTest.java
- RealmRoleConverterTest
- org.junit.jupiter.api.Test
- JwtRoleWiringTest
- Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)
- Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)
- SeatStatus
- Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)
- org.springframework.context.ApplicationContext
- SseFramesTest
- HoldStatus
- MessagingSchemaDriftTest

## God Nodes (most connected - your core abstractions)
1. `Seed` - 78 edges
2. `Booking` - 54 edges
3. `WireEdgeTest` - 46 edges
4. `BookingRepositoryTest` - 41 edges
5. `DeadlineServiceTest` - 40 edges
6. `FactConsumerKafkaTest` - 39 edges
7. `ReplyHandlerTest` - 38 edges
8. `SeatCommandKafkaTest` - 36 edges
9. `PaymentCommandKafkaTest` - 35 edges
10. `BookingRestTest` - 35 edges

## Surprising Connections (you probably didn't know these)
- `Polling baseline (measured, n = 3, F7 repeated in this tree)` --references--> `usePolling()`  [INFERRED]
  docs/adr/0013-phase5a-deviations.md → web/src/hooks/usePolling.ts
- `Số đo (measured)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Đo trước: hai bài kiểm cùng tên provider "booking" (measured, `t4c6-coex`)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0011-phase4c-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java
- `Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây)` --references--> `SagaTableTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/app/SagaTableTest.java

## Import Cycles
- None detected.

## Communities (218 total, 45 thin omitted)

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
Nodes (29): jsdom, oxlint, @pact-foundation/pact, @testing-library/jest-dom, @testing-library/user-event, @types/node, @types/react, @types/react-dom (+21 more)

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

### Community 14 - "BookingPanel.tsx"
Cohesion: 0.11
Nodes (24): Task 3: Seat selection (M), vitest, PaymentTestToken, BookingPanel(), BookingPanelProps, failed(), Props, renderPanel() (+16 more)

### Community 15 - "File structure"
Cohesion: 0.09
Nodes (21): File structure, Self-review, Task 0: Chuẩn bị, Task 10: SeatMap và seatKey (TDD, thuần giao diện), Task 11: Đăng nhập OIDC (Authorization Code + PKCE), Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị), Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt, Task 14: E2E Playwright và Feature Map (+13 more)

### Community 16 - "ReplyKafkaTest"
Cohesion: 0.20
Nodes (7): Chưa kiểm (Task 4), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), BookingApplication, BookingKafkaTest, ReplyKafkaTest

### Community 17 - "useSessionGuard"
Cohesion: 0.04
Nodes (65): Task 9: UI seat status and polling, Bundle sản xuất (bàn giao 6, measured, `grep -F` trên `dist/assets/index-*.js`), Bàn giao từ Task 4 (trạng thái), Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 4), Chưa kiểm (Task 5), Kiểm tra trên trình duyệt thật (measured, không commit) (+57 more)

### Community 18 - "fixtures.ts"
Cohesion: 0.05
Nodes (43): bookingBody(), HEADERS, instant(), OTHER_SEATS, pact, STATES, BookingStatus(), BookingStatusProps (+35 more)

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "WireEdgeTest"
Cohesion: 0.07
Nodes (22): Mở và đề xuất cho task sau, Phát hiện, việc đã làm, việc còn mở, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), Not verified, Bản đồ tới code, Chứng cứ (đo thật, chi tiết ở docs/adr/0010-phase4b2-deviations.md) (+14 more)

### Community 21 - "duration"
Cohesion: 0.06
Nodes (3): TestInfra, NotReadyException, FactJson

### Community 22 - "compilerOptions"
Cohesion: 0.12
Nodes (16): compilerOptions, allowImportingTsExtensions, erasableSyntaxOnly, lib, module, moduleDetection, noEmit, noFallthroughCasesInSwitch (+8 more)

### Community 23 - "File structure"
Cohesion: 0.14
Nodes (13): File structure, Self-review, Task 0: Cài JDK 25 (thủ công, một lần), Task 1: Parent POM và file gốc, Task 2: Compose hạ tầng profile core, Task 3: Realm Keycloak, Task 4: Service gateway (TDD), Task 5: ArchUnit ép ranh giới service (+5 more)

### Community 24 - "Cấu trúc file"
Cohesion: 0.15
Nodes (12): Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan, Task 0: Chuẩn bị và ADR 0009, Task 2: Khung module payment, Task 3: Miền thanh toán: quyết định, repository, service, Task 4: Nửa trả lời của messaging và PaymentCompleter, Task 5: Nửa nhận lệnh: handler, listener, test Kafka thật (+4 more)

### Community 25 - "TicketPool – memo thiết kế (cập nhật 2026-12-18)"
Cohesion: 0.20
Nodes (9): Bối cảnh, Ghi chú vận hành, Quyết định bổ sung, Quyết định đã chốt, Thiết kế phần 1 – kiến trúc (đã duyệt), Thiết kế phần 2 – nghiệp vụ (đã duyệt 2026-12-17), Thiết kế phần 3 – vận hành (đã duyệt), TicketPool – memo thiết kế (cập nhật 2026-12-20) (+1 more)

### Community 26 - "booking/config/SecurityConfig.java"
Cohesion: 0.20
Nodes (3): SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "SagaTableTest"
Cohesion: 0.16
Nodes (4): SagaTableTest, Exp, Pair, Row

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

### Community 32 - "ADR 0011 – Phase 4c deviations and measured results"
Cohesion: 0.05
Nodes (42): ADR 0011 – Phase 4c deviations and measured results, Baseline (Task 0, 2026-12-27, nhánh feat/phase4c-ui, HEAD 15bca16), Bộ đếm ngược so với hạn thanh toán thật (measured, một lần chạy thăm dò; tệp thăm dò đã xóa), Chưa kiểm (sau phản biện), Chưa kiểm (Task 2), Chưa kiểm (Task 3), Chưa kiểm (Task 7), Chưa kiểm (Task 8) (+34 more)

### Community 33 - "DeadlineServiceTest"
Cohesion: 0.20
Nodes (6): Chưa kiểm (Task 6), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured), DeadlineServiceTest

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.15
Nodes (6): Task 5 – seat-inventory nối vào thư viện, facts, Hold, ConfirmSweeperRaceTest, HoldServiceTest, InventoryIntegrationTest, SeatFactsTest

### Community 43 - "services"
Cohesion: 0.13
Nodes (14): name, image, mem_limit, ports, profiles, mem_limit, ports, profiles (+6 more)

### Community 44 - "org.springframework.context.annotation.Bean"
Cohesion: 0.17
Nodes (4): TestcontainersConfig, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.40
Nodes (5): dev.ticketpool:booking, dev.ticketpool:messaging, dev.ticketpool:payment, dev.ticketpool:realtime, dev.ticketpool:seat-inventory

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
Cohesion: 0.11
Nodes (13): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+5 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.12
Nodes (29): Chuyển giao cho Task sau, Chưa kiểm, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27), Test đỏ trước (measured) (+21 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 60 - "useCreateBooking.test.tsx"
Cohesion: 0.06
Nodes (33): Lệch so với kế hoạch (Task 2), Nhóm 2 – poll (`1c83a54`), Self-review, Task 2: API client, wire types, error mapping (M), createBookingApi(), bookingUrl(), api(), ApiError (+25 more)

### Community 61 - "BookingProperties"
Cohesion: 0.10
Nodes (17): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), BookingOutbox (+9 more)

### Community 62 - "createIdempotencyStore"
Cohesion: 0.22
Nodes (12): Task 4: Booking flow logic (L), bodyOf(), createIdempotencyStore(), read(), without(), write(), draftFingerprint(), Entries (+4 more)

### Community 64 - "pollDelayMs"
Cohesion: 0.21
Nodes (11): Các quyết định đáng biết, estimateSkewMs(), formatClock(), secondsLeft(), NOW, PaymentCountdown(), PaymentCountdownProps, backoffMs() (+3 more)

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 66 - "PaymentCompleterIsolationTest"
Cohesion: 0.21
Nodes (4): Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md), Vì sao đúng một lần và vì sao không tính tiền hai lần, PaymentCompleterIsolationTest, PaymentCompleterTest

### Community 67 - "SeatRepository"
Cohesion: 0.09
Nodes (9): Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Sau review đối kháng (2026-12-21), Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, HoldService, SeatKey, HoldRepository, SeatRepository (+1 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 69 - "InventoryException"
Cohesion: 0.05
Nodes (13): CatalogEventNotFoundException, CatalogUnavailableException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException (+5 more)

### Community 70 - "booking.spec.ts"
Cohesion: 0.12
Nodes (13): Lệch so với kế hoạch (Task 7), @playwright/test, [beforeClock = '', afterClock = ''], COUNTDOWN, COUNTDOWN_NEAR_TWO_MINUTES, countdownShowing(), escapeRegExp(), channel() (+5 more)

### Community 71 - "org.junit.jupiter.params.provider.ValueSource"
Cohesion: 0.20
Nodes (3): Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`), FactMapper, FactMapperTest

### Community 72 - "StreamHub"
Cohesion: 0.12
Nodes (4): Deviations from the plan, and decisions where it is silent, StreamClosed, StreamHub, MutableClock

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.17
Nodes (4): ReplyHandler, ReplyListener, PaymentCommandListener, SeatCommandListener

### Community 75 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 76 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.16
Nodes (22): 2. Định danh, Vị trí trong hệ thống, Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Quy ước cho mọi task, Task 0: Mốc, môi trường, ADR 0010 khung (S, PR A), Task 10: Tài liệu, ADR 0010, Errata 4b-2 (M, PR B) (+14 more)

### Community 77 - "SeatMessages"
Cohesion: 0.14
Nodes (11): 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, Sự kiện khác (từ đọc code, ngoài spike), SeatMessages, Failure, SeatReleasedFact (+3 more)

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "org.apache.kafka.clients.consumer.ConsumerRecord"
Cohesion: 0.07
Nodes (8): Task 6 – Handler, listener, retry chặn, DLT, Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging, DegradingDeadLetterRecoverer, Degraded, KafkaErrorHandlingTest, KafkaTestSupport, PaymentCommandKafkaTest, SeatCommandKafkaTest

### Community 80 - "BookingController.java"
Cohesion: 0.11
Nodes (4): EventSummary, PageResult, EventController, InventoryController

### Community 81 - ".run"
Cohesion: 0.18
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

### Community 88 - "OutboxRelayTest"
Cohesion: 0.31
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 89 - "Event"
Cohesion: 0.13
Nodes (6): RowLayout, SectionLayout, Event, EventStatus, DRAFT, PUBLISHED

### Community 90 - "BookingWebPactVerificationTest"
Cohesion: 0.09
Nodes (19): Chưa kiểm (Task 6), Chưa kiểm (Task 7b), Consumer (measured, `npm run test:pact`), Cổng (measured), Cổng web (measured), e2e và số đo trên trình duyệt, Lệch so với kế hoạch (Task 6), Lệch so với yêu cầu của người điều phối và kế hoạch (+11 more)

### Community 91 - "uuid"
Cohesion: 0.10
Nodes (5): Tokens, KeycloakLikeTokens, SecurityTest, AcceptAnyToken, KeycloakLikeTokens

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

### Community 98 - ".payload"
Cohesion: 0.26
Nodes (3): EnvelopeCodecTest, Money, Sample

### Community 99 - "StreamHubStressTest"
Cohesion: 0.16
Nodes (7): Design as built, Not verified in Task 3, Red run (measured), Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub), Task 3, StreamLimits, StreamHubStressTest

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.31
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), ReplyMappingTest, FailureType

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.22
Nodes (9): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Confirmed, LockedBooking, ChargePayment, ConfirmSeats, HoldSeats, RefundPayment, ReleaseSeats (+1 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.21
Nodes (11): Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Lệch so với kế hoạch (Task 1), Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured), Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`), Task 1 – Khung module booking và đóng gói cho CI (2026-12-27), Test đỏ trước (measured) (+3 more)

### Community 113 - "ADR 0009 – Phase 4b-1 deviations and measured results"
Cohesion: 0.12
Nodes (16): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, Kết luận phase 4b-1 (2026-12-26), Lần chạy CI đầu tiên của PR #3 (2026-12-26), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt), Lệch so với kế hoạch ở Task 8 (đã sửa tại chỗ, thay đổi nhỏ nhất), Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test) (+8 more)

### Community 116 - "Event"
Cohesion: 0.15
Nodes (6): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 117 - "BookingCommandPactVerificationTest"
Cohesion: 0.29
Nodes (3): Task 6: Pact, web consumer and booking provider (M), BookingCommandPactVerificationTest, InventoryReplyPactVerificationTest

### Community 118 - "EventDetailPage.test.tsx"
Cohesion: 0.22
Nodes (15): BookingStub(), event, Go(), json(), layout, leaveDuringTheRequest(), removeUser, renderBookingPage() (+7 more)

### Community 119 - "types.ts"
Cohesion: 0.11
Nodes (31): Types and files, BookingOutcome, BookingState, BookingView, RowLayout, SectionLayout, assertNever(), DELAY_NOTICE_AFTER_MS (+23 more)

### Community 120 - "SimulatedPeerTestBase"
Cohesion: 0.25
Nodes (6): Ba lớp SIMULATED: nói bằng chữ cho rõ, Số đo (measured), SimulatedAttentionTest, SimulatedExpiredHoldRefundTest, SimulatedPaymentTimeoutTest, SimulatedPeerTestBase

### Community 121 - "Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy)"
Cohesion: 0.25
Nodes (7): Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), CreateBooking, BookingExceptionTest, CreateBookingTest

### Community 122 - "PaymentConcurrencyTest.java"
Cohesion: 0.18
Nodes (10): ChargeRequest, Payment, PaymentOutcome, Failed, Pending, Refunded, Succeeded, PaymentService (+2 more)

### Community 123 - "ADR 0010 – Phase 4b-2 deviations and measured results"
Cohesion: 0.08
Nodes (24): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Chưa kiểm (Task 7a), Chưa kiểm (Task 7b), Chạy pact nhiều lần (measured), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo") (+16 more)

### Community 124 - "BookingRestTest"
Cohesion: 0.18
Nodes (10): Bộ test và verify, Chưa kiểm hoặc đã biết nhưng không sửa, Chưa kiểm (Task 5), Cập nhật cho mục "Chưa kiểm khi viết kế hoạch" (mục đó giữ nguyên văn bản), Kết luận phase 4b-2 (2026-12-27), Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt; khối `## Errata 4b-2` của ADR 0008 là bản đầy đủ), Lệch so với kế hoạch (Task 1), Task 1: Expose `holdExpiresAt` (S, Java) (+2 more)

### Community 127 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.20
Nodes (10): 10. Test hợp đồng, 1. Envelope, 4. payment (kế hoạch 4b), 5. booking (kế hoạch 4b và 4c), 6. Độ tin cậy: outbox, relay, inbox, 7. Quy tắc lỗi, 8. Phiên bản và hạ tầng (đã kiểm ngày 2026-12-20), 9. Sweeper và facts (+2 more)

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.05
Nodes (14): Task 9: Message pact seat-inventory to realtime (M), OutboxBookingOutbox, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, SeatEventPublisher (+6 more)

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 137 - "org.springframework.http.ProblemDetail"
Cohesion: 0.18
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 138 - "java.util.regex.Pattern"
Cohesion: 0.12
Nodes (4): LenientTextDeserializer, Text, LogText, Bounded

### Community 139 - "SecurityTest"
Cohesion: 0.19
Nodes (8): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Tự rà soát, SecurityTest, MessagingSchemaDriftTest

### Community 140 - "Reason"
Cohesion: 0.13
Nodes (13): InvalidRequest, Reason, BODY_NOT_OBJECT, EVENT_ID, KEY_MISSING, KEY_VALUE, MALFORMED, SEAT_COUNT (+5 more)

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "EventDetailPage.tsx"
Cohesion: 0.08
Nodes (33): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, apiGet(), describeApiError(), isUnauthorized(), texts (+25 more)

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "org.apache.kafka.clients.admin.NewTopic"
Cohesion: 0.25
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "EventDetailPage.test.tsx"
Cohesion: 0.06
Nodes (47): Task 5: Booking page, panel, cancel control, routes (L), oidc-client-ts, react, react-dom, react-router, @testing-library/react, dependencies, oidc-client-ts@^3.5.0 (+39 more)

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

### Community 154 - "Task 4"
Cohesion: 0.18
Nodes (17): Design as built, Deviations from the plan, and decisions where it is silent, Deviations from the plan and findings, Findings that are not fixed (for the controller), Not verified in Task 1, Not verified in Task 4, Notes for Task 5, Red run (measured) (+9 more)

### Community 155 - "ReplyPublisherTest"
Cohesion: 0.13
Nodes (6): OutboxPaymentReplyPublisher, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply

### Community 156 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.21
Nodes (4): EventCatalogApplication, GatewayApplication, PaymentApplication, SeatInventoryApplication

### Community 157 - "DeadlineScheduler"
Cohesion: 0.20
Nodes (6): DeadlineScheduler, PaymentCompleter, PaymentReplyPublisher, CompleterScheduler, ExpirySweeper, SweeperScheduler

### Community 158 - "README.md"
Cohesion: 0.29
Nodes (3): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định

### Community 159 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 160 - "InputLimitsTest"
Cohesion: 0.21
Nodes (3): Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), InputLimitsTest, Case

### Community 161 - "TicketPool"
Cohesion: 0.18
Nodes (11): Architecture, Booking: a saga over Kafka and REST, Engineering practices, Limits and known gaps, Messaging without lost or duplicated work, Payment over Kafka, Run it, Status (+3 more)

### Community 162 - "ADR 0013 – Phase 5a deviations and measured results"
Cohesion: 0.11
Nodes (17): ADR 0013 – Phase 5a deviations and measured results, Counts (measured), Deviations from the plan, Disk (measured, `df -h`), Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before"), Not verified, Polling baseline (measured, n = 3, F7 repeated in this tree), Ports and containers (measured, `docker ps`) (+9 more)

### Community 163 - "SagaInput"
Cohesion: 0.14
Nodes (23): 4. payment (4b-1), Errata 4b-2, Lần khởi động đầu của booking (measured; chụp một lần, không lặp lại được vì group `booking` đã commit offset), Việc Task 2 để lại cho Task 3 (cả ba đã làm), Bản đồ tới code, Giai đoạn 4b-1: payment service, Giới hạn đã biết, Khởi động và bộ nhớ (+15 more)

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.15
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 167 - "BookingViewTest"
Cohesion: 0.13
Nodes (9): Chưa kiểm và ghi chú cho task sau (Task 1), Lỗi và chỗ lệch của kế hoạch, chỉ báo cáo (không sửa kế hoạch), Số đo toàn module (measured, `bash /tmp/tp-4b2/bg.sh t4c1 -pl services/booking -am verify`), Task 1 – Lộ `holdExpiresAt` trong view booking (2026-12-27, JDK 25.0.5.1, nhánh feat/phase4c-ui), Teeth (measured), Test đỏ trước (measured, `t4c1-red`), Xanh (measured, `t4c1-green`), Seed (+1 more)

### Community 168 - "Sau review đối kháng 4b-1"
Cohesion: 0.25
Nodes (8): F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate, Những gì reviewer KHÔNG thử, và lần sửa này cũng không thử, Sau review đối kháng 4b-1, Số đo cuối

### Community 169 - "Tasks"
Cohesion: 0.18
Nodes (11): Task 0: Baselines and ADR 0013 skeleton (S), Task 10: Playwright flows (M), Task 11: verify-phase5a.sh (S), Task 12: Memory gate, docs, ADR 0013, final gate (M), Task 1: Module skeleton (M), Task 2: Fact mapping and SSE frames (M), Task 3: Subscription and StreamHub (M), Task 4: Kafka fact consumer (L) (+3 more)

### Community 170 - "InboxTest"
Cohesion: 0.20
Nodes (8): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 3 – OutboxWriter và Inbox, Task 8 – Compose, chạy thật, đo bộ nhớ, InboxTest

### Community 171 - "PaymentReplyPactVerificationTest"
Cohesion: 0.33
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), SeatsHeldReply, PaymentReplyPactVerificationTest

### Community 172 - "2. Verified facts"
Cohesion: 0.14
Nodes (22): Bộ nhớ (measured; bảng đầy đủ ở `docs/runbooks/resource-baseline.md`, mục `## booking (phase 4b-2)`), Chưa kiểm (Task 9), Hai lần chạy liên tiếp của bản cuối (measured), Lệch so với kế hoạch (Task 9), Răng (measured), Task 9 – verify-phase4b.sh trên stack thật và đo bộ nhớ (2026-12-27), Test đỏ trước (measured), 1. Sub-phase split (+14 more)

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.22
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 174 - "architecture/README.md"
Cohesion: 0.15
Nodes (9): Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu, Bản đồ nhanh tới code, Cách tự khám phá bằng graphify, Hệ thống sau giai đoạn 4c (+1 more)

### Community 175 - "org.slf4j.Logger"
Cohesion: 0.18
Nodes (6): BookingService, DeadlineService, ReplyService, SagaRunner, PaymentCommandHandler, SeatCommandHandler

### Community 176 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 177 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.26
Nodes (3): CatalogClient, ClientConfigAccess, ClientConfig

### Community 178 - "realtime.yml"
Cohesion: 0.09
Nodes (21): runs-on, steps, jobs, build, name, on, pull_request, push (+13 more)

### Community 179 - "SagaTableTest"
Cohesion: 0.28
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 180 - "au.com.dius.pact.consumer.junit5.PactTestFor"
Cohesion: 0.08
Nodes (8): Chạy pact nhiều lần (measured), Số đo (measured), PaymentReplyPactTest, ReplyPacts, SeatInventoryReplyPactTest, BookingCommandsPactTest, CatalogClientPactTest, BookingCommandsPactTest

### Community 181 - ".snapshot"
Cohesion: 0.26
Nodes (5): EventNotOpenException, SeatSnapshot, Row, Section, SeatSnapshotServiceTest

### Community 182 - "org.springframework.context.annotation.Import"
Cohesion: 0.58
Nodes (3): MessagingWiring, MessagingWiring, MessagingWiring

### Community 183 - ".write"
Cohesion: 0.28
Nodes (3): Task 5b – DLT de bản ghi lớn và traceId, Envelope, OutboxWriterTest

### Community 184 - "RoutesTest"
Cohesion: 0.10
Nodes (15): Bộ nhớ (measured một mẫu, chưa phải phép đo của Task 9), Chưa kiểm (Task 8), Cấu hình Compose (measured; chạy trong shell mới, không in `config` vì có giá trị từ `.env`), Image (measured), Lệch so với kế hoạch (Task 8), Mã trạng thái khi upstream từ chối kết nối (measured), Qua gateway (measured, `curl`, token `alice` từ Keycloak, id ngẫu nhiên `242d3f51-0650-4e72-8a53-a2054f472b37`), Răng (measured) (+7 more)

### Community 185 - "org.junit.jupiter.api.Test"
Cohesion: 0.17
Nodes (8): Task 6: open sale, CatalogClient, Pact, CatalogLayout, Row, Section, OpenSaleResult, OpenSaleService, NewSeat, OpenSaleServiceTest

### Community 187 - "PeerSimulator"
Cohesion: 0.20
Nodes (4): PeerSimulator, Reply, Script, Seen

### Community 188 - "tools.jackson.databind.JsonNode"
Cohesion: 0.23
Nodes (3): BookingController, BookingView, CreateBookingRequest

### Community 189 - "Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`)"
Cohesion: 0.15
Nodes (5): Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Caller, RequestHash, RequestLimits, RequestHashTest

### Community 190 - "Resource baseline (phase 1)"
Cohesion: 0.22
Nodes (8): booking (phase 4b-2), Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

### Community 191 - "PaymentFailure"
Cohesion: 0.09
Nodes (13): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+5 more)

### Community 192 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.17
Nodes (12): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 3. Quyết định mở của ADR 0006, 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 8. Đưa phần dùng chung lên libs/messaging (4b-1), 9. Kiểm chứng (+4 more)

### Community 193 - "booking"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, booking

### Community 194 - "Giai đoạn 4c: giao diện giữ ghế và thanh toán"
Cohesion: 0.12
Nodes (13): Bản đồ component và hook, Bản đồ tới code, Chứng cứ, Giai đoạn 4c: giao diện giữ ghế và thanh toán, Giới hạn trung thực, Hủy, Luồng thẻ bị từ chối, Luồng đường vui: chọn ghế tới "Đặt chỗ thành công" (+5 more)

### Community 195 - "EnvelopeCodec"
Cohesion: 0.12
Nodes (8): EnvelopeCodec, Inbox, MessagingConfiguration, OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxWriter

### Community 196 - ".create"
Cohesion: 0.29
Nodes (3): CreateEventCommand, EventDetail, VenueRef

### Community 197 - "BookingException"
Cohesion: 0.13
Nodes (5): BookingException, InvalidToken, KeyReused, NotCancellable, NotFound

### Community 199 - "OutboxRelayLoop"
Cohesion: 0.21
Nodes (5): Spike A – message Pact chạy được trên Boot 4 / Jackson 3 (measured-in-scratch), Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), Spike C – sự kiện từ repo và stack, Verified facts (đọc trước khi làm), OutboxRelayLoop

### Community 205 - "RealmRoleConverterTest"
Cohesion: 0.39
Nodes (3): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest

### Community 207 - "org.junit.jupiter.api.Test"
Cohesion: 0.14
Nodes (5): Task 1: Khung module booking và đóng gói cho CI (M, PR A), JwtRoleWiringTest, FakeKeycloak, SecurityTest, InventoryApiTest

### Community 208 - "JwtRoleWiringTest"
Cohesion: 0.13
Nodes (12): ADR 0005: Phase 3 deviations from the plan, Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests, Task 7: web layer, security, ArchUnit, Task 8: image, compose, gateway route, verify (+4 more)

### Community 210 - "Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)"
Cohesion: 0.14
Nodes (13): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quét chỗ trống (+5 more)

### Community 211 - "SeatStatus"
Cohesion: 0.40
Nodes (4): SeatStatus, AVAILABLE, HELD, SOLD

### Community 213 - "Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)"
Cohesion: 0.33
Nodes (6): Bộ test cuối (measured, `bash /tmp/tp-4b2/bg.sh t10all test`, toàn reactor, chạy nền, sau commit `.gitattributes`), Chạy lại các script verify trên stack thật (measured), Commit riêng: `.gitattributes` ép LF cho `*.sh` (measured), Kiểm chéo tài liệu (measured), Lệch so với kế hoạch ở Task 10, Task 10 – Tài liệu, bộ test cuối, chạy lại verify, Errata 4b-2 (2026-12-27)

### Community 215 - "SseFramesTest"
Cohesion: 0.09
Nodes (17): Decisions where the plan is silent, and deviations, Not verified in Task 2, Red run (measured), Task 2, SeatChange, CloseReason, CLIENT, ERROR (+9 more)

### Community 217 - "HoldStatus"
Cohesion: 0.40
Nodes (4): HoldStatus, ACTIVE, CONFIRMED, RELEASED

## Knowledge Gaps
- **58 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+53 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 1107 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **45 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `useSessionGuard()` connect `EventDetailPage.test.tsx` to `ADR 0011 – Phase 4c deviations and measured results`, `Giai đoạn 4c: giao diện giữ ghế và thanh toán`, `2. Verified facts`, `EventDetailPage.tsx`, `useSessionGuard`, `types.ts`, `useCreateBooking.test.tsx`?**
  _High betweenness centrality (0.061) - this node is a cross-community bridge._
- **Are the 48 inferred relationships involving `Seed` (e.g. with `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` and `.twoTransactionsLockingOneBookingSerialize()`) actually correct?**
  _`Seed` has 48 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _58 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `WireEdgeTest` connect `WireEdgeTest` to `AcceptNegotiationTest`, `TicketPool`, `KafkaErrorHandlingTest.java`, `Tasks`, `2. Verified facts`, `useSessionGuard`, `BookingCommandPactVerificationTest`, `org.springframework.context.annotation.Import`, `BookingWebPactVerificationTest`, `BookingRestTest`, `uuid`?**
  _High betweenness centrality (0.035) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `Verified facts` connect `2. Verified facts` to `AcceptNegotiationTest`, `pollDelayMs`, `EnvelopeCodec`, `SagaInput`, `EventDetailPage.tsx`, `useSessionGuard`, `org.apache.kafka.clients.admin.NewTopic`, `WireEdgeTest`, `EventDetailPage.test.tsx`, `.write`, `RoutesTest`?**
  _High betweenness centrality (0.030) - this node is a cross-community bridge._