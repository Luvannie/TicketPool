# Graph Report - TicketPool  (2026-12-27)

## Corpus Check
- 347 files · ~212,164 words
- Verdict: corpus is large enough that graph structure adds value.
- Unclassified: 14 file(s) not represented in the graph (top: (none) 10, .xml 2, .example 1)

## Summary
- 3526 nodes · 10194 edges · 184 communities (144 shown, 40 thin omitted)
- Extraction: 82% EXTRACTED · 18% INFERRED · 0% AMBIGUOUS · INFERRED: 1818 edges (avg confidence: 0.88)
- Token cost: 0 input · 0 output

## Graph Freshness
- Built from commit: `4243842f`
- Run `git rev-parse HEAD` and compare to check if the graph is stale.
- Run `graphify update .` after code changes (no API cost).

## Community Hubs (Navigation)
- PaymentServiceTest
- with
- event-catalog
- package.json
- environment
- KafkaErrorHandlingTest.java
- management
- spring
- spring
- Section
- with
- with
- steps
- TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)
- booking/web/ProblemAdvice.java
- File structure
- WireEdgeTest
- dev.ticketpool.messaging.Envelope
- org.springframework.transaction.PlatformTransactionManager
- compilerOptions
- dev.ticketpool.messaging.EnvelopeCodec
- DegradingDeadLetterRecoverer.java
- compilerOptions
- File structure
- PaymentConcurrencyTest.java
- TicketPool – memo thiết kế (cập nhật 2026-12-18)
- booking/config/SecurityConfig.java
- org.junit.jupiter.params.ParameterizedTest
- Task 7a: Message Pact – booking đọc trả lời của seat-inventory và payment (L, PR B)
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
- ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)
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
- events.ts
- dependencies
- Seed
- InventoryIntegrationTest
- types.ts
- EventDetailPage.test.tsx
- verify-phase4b1.sh
- PaymentCompleterIsolationTest
- App.tsx
- verify-phase3.sh
- reset-inventory.md
- Cấu trúc file
- org.apache.kafka.clients.admin.NewTopic
- org.springframework.context.annotation.Bean
- File structure
- org.springframework.jdbc.core.simple.JdbcClient
- README.md
- org.apache.kafka.clients.consumer.ConsumerRecord
- BookingState
- properties
- ADR 0005: Phase 3 deviations from the plan
- BookingController.java
- Resource baseline (phase 1)
- seat-inventory/src/main/resources/application.yaml
- consumer
- Exp
- spring
- BookingRepositoryTest.java
- OutboxRelayTest
- org.springframework.boot.autoconfigure.SpringBootApplication
- scripts
- inventory
- PaymentCommandKafkaTest
- kafka
- jwt
- management
- SagaRunner
- dev.ticketpool.messaging.OutboxWriter
- InventoryException
- EventService
- payment/src/main/resources/application.yaml
- DeadlineServiceTest
- consumer
- kafka
- BookingOutboxTest
- spring
- steps
- JwtRoleWiringTest
- PaymentCompleter
- .run
- payment
- Row
- assertthat
- payment
- tools.jackson.databind.JsonNode
- MessagingSchemaDriftTest
- ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)
- SeatRepository
- CatalogClient
- Reason
- Exp
- OutboxRelay
- .insert
- FakeCatalogClient
- inventory/web/ProblemAdvice.java
- PaymentRepository
- dev.ticketpool.booking.app.Booking
- EventServiceTest
- spring
- .charge
- Giai đoạn 4b-2 – booking service Implementation Plan
- SeatCommandHandlerTest
- booking/ArchitectureTest.java
- .body
- booking
- au.com.dius.pact.provider.MessageAndMetadata
- TestInfra
- duration
- uuid
- properties
- HoldConcurrencyTest
- Giai đoạn 3: seat-inventory
- management
- booking/src/main/resources/application.yaml
- PaymentReplyPactVerificationTest
- consumer
- org.junit.jupiter.api.Test
- kafka
- spring
- jwt
- deadline
- SagaInvariantsTest
- TicketPool
- ReplyPublisherTest
- PactVerificationTest
- org.junit.jupiter.api.BeforeEach
- org.springframework.context.annotation.Configuration
- DeadlineRule
- .open
- JwtRoleWiringTest
- RealmRoleConverterTest
- RandomGenerator
- ADR 0003: Phase 2 deviations from the plan
- java.util.regex.Pattern
- Giai đoạn 2: event-catalog và giao diện
- EventDetailPage.tsx
- .layout
- .confirm
- Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)
- Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka
- .snapshot
- MessagingSchemaDriftTest
- PaymentStatus
- EventListPage.tsx
- SeatInventoryReplyPactTest.java
- JwtRoleWiringTest
- Capture
- PaymentCompleterTest

## God Nodes (most connected - your core abstractions)
1. `Seed` - 69 edges
2. `DeadlineServiceTest` - 40 edges
3. `Booking` - 39 edges
4. `ReplyHandlerTest` - 38 edges
5. `BookingRepositoryTest` - 37 edges
6. `SeatCommandKafkaTest` - 36 edges
7. `PaymentCommandKafkaTest` - 35 edges
8. `SagaInput` - 34 edges
9. `KafkaErrorHandlingTest` - 33 edges
10. `WireEdgeTest` - 32 edges

## Surprising Connections (you probably didn't know these)
- `ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối)` --references--> `BookingProperties`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/main/java/dev/ticketpool/booking/app/BookingProperties.java
- `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` --references--> `FailureReply`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/main/java/dev/ticketpool/booking/messaging/BookingMessages.java
- `Test đỏ trước (measured)` --references--> `CatalogClientPactTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/seat-inventory/src/test/java/dev/ticketpool/inventory/client/CatalogClientPactTest.java
- `Số đo (measured)` --references--> `BookingCommandPactVerificationTest`  [INFERRED]
  docs/adr/0010-phase4b2-deviations.md → services/booking/src/test/java/dev/ticketpool/booking/BookingCommandPactVerificationTest.java
- `Task 16: Pact` --references--> `PactVerificationTest`  [INFERRED]
  docs/adr/0003-phase2-deviations.md → services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java

## Import Cycles
- None detected.

## Communities (184 total, 40 thin omitted)

### Community 0 - "PaymentServiceTest"
Cohesion: 0.14
Nodes (11): PaymentServiceTest, ChargeRow, Given, CHARGED, DECLINED, NONE, PENDING, REFUNDED (+3 more)

### Community 1 - "with"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 2 - "event-catalog"
Cohesion: 0.15
Nodes (14): event-catalog, kafka, postgres, condition, depends_on, mem_limit, ports, profiles (+6 more)

### Community 3 - "package.json"
Cohesion: 0.07
Nodes (33): jsdom, oxlint, @pact-foundation/pact, @playwright/test, @testing-library/jest-dom, @testing-library/react, @testing-library/user-event, @types/node (+25 more)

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

### Community 16 - "WireEdgeTest"
Cohesion: 0.27
Nodes (3): Phát hiện, việc đã làm, việc còn mở, WireEdgeTest, Reply

### Community 17 - "dev.ticketpool.messaging.Envelope"
Cohesion: 0.06
Nodes (20): ADR 0007 – Phase 4a deviations and measured results, CI findings after first GitHub run, Task 0 – Mốc test (2026-12-20, JDK 25.0.5, `mvn -B test`), Task 1 – Spike savepoint, Task 2 – Khung libs/messaging, đóng gói, envelope, Task 3 – OutboxWriter và Inbox, Task 8 – Compose, chạy thật, đo bộ nhớ, Task 5b – DLT de bản ghi lớn và traceId (+12 more)

### Community 18 - "org.springframework.transaction.PlatformTransactionManager"
Cohesion: 0.14
Nodes (4): CatalogClient, ExpirySweeper, OpenSaleService, SeatSnapshotService

### Community 19 - "compilerOptions"
Cohesion: 0.10
Nodes (19): compilerOptions, allowArbitraryExtensions, allowImportingTsExtensions, erasableSyntaxOnly, jsx, lib, module, moduleDetection (+11 more)

### Community 20 - "dev.ticketpool.messaging.EnvelopeCodec"
Cohesion: 0.18
Nodes (6): ReplyService, ReplyHandler, ReplyListener, PaymentCommandListener, SeatCommandHandler, SeatCommandListener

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
Cohesion: 0.19
Nodes (3): SecurityConfig, SecurityConfig, SecurityConfig

### Community 27 - "org.junit.jupiter.params.ParameterizedTest"
Cohesion: 0.06
Nodes (19): Task 6 – Handler, listener, retry chặn, DLT, Chưa kiểm (Task 4), Chưa kiểm (Task 7a), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338), Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27), Test đỏ trước (measured) (+11 more)

### Community 28 - "Task 7a: Message Pact – booking đọc trả lời của seat-inventory và payment (L, PR B)"
Cohesion: 0.23
Nodes (18): 3. Quyết định mở của ADR 0006, Vị trí trong hệ thống, Task 2: Saga là hàm thuần và bảng mọi cặp (M, PR A), Task 4: Nhận trả lời – listener, handler, topic, sự kiện cuối (L, PR A), Task 5: REST – tạo, đọc, hủy (L, PR A), Task 6: Job hạn, cô lập dòng lỗi và các đường SIMULATED (L, PR A), Task 7a: Message Pact – booking đọc trả lời của seat-inventory và payment (L, PR B), Task 7b: Message Pact – seat-inventory và payment đọc lệnh của booking (M, PR B) (+10 more)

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
Cohesion: 0.12
Nodes (11): PaymentDecision, Verdict, PaymentFailure, CARD_DECLINED, INVALID_PAYMENT_REQUEST, INVALID_PAYMENT_TOKEN, PAYMENT_ID_REUSED, PAYMENT_VOIDED (+3 more)

### Community 33 - "React + TypeScript + Vite"
Cohesion: 0.50
Nodes (3): Expanding the Oxlint configuration, React Compiler, React + TypeScript + Vite

### Community 41 - "File structure"
Cohesion: 0.12
Nodes (16): File structure, Self-review, Task 0: Chuẩn bị, Task 10: E2E trạng thái ghế (fixture hiển thị), Task 11: CI cho seat-inventory, Task 12: Chốt giai đoạn, Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có, Task 2: Kiểu miền, repository, hold (TDD) (+8 more)

### Community 42 - ".openEvent"
Cohesion: 0.16
Nodes (4): Task 5 – seat-inventory nối vào thư viện, facts, HoldService, HoldServiceTest, SeatFactsTest

### Community 43 - "services"
Cohesion: 0.20
Nodes (9): name, image, mem_limit, ports, profiles, services, redis, volumes (+1 more)

### Community 44 - "ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết)"
Cohesion: 0.11
Nodes (20): 1. Chia kế hoạch, 2. Ngân sách bộ nhớ (đo 2026-12-22), 4. payment (4b-1), 5. booking (4b-2): saga, 6. Khởi động và topic của service khác, 7. Message Pact (4b-2), 9. Kiểm chứng, ADR 0008 – Giai đoạn 4b: payment và booking saga (thiết kế chi tiết) (+12 more)

### Community 45 - "dev.ticketpool:messaging"
Cohesion: 0.50
Nodes (4): dev.ticketpool:booking, dev.ticketpool:messaging, dev.ticketpool:payment, dev.ticketpool:seat-inventory

### Community 46 - "environment"
Cohesion: 0.24
Nodes (15): CATALOG_URI, CATALOG_URL, DB_PASSWORD, DB_URL, DB_USER, INVENTORY_URI, JAVA_OPTS, KAFKA_BOOTSTRAP_SERVERS (+7 more)

### Community 47 - "environment"
Cohesion: 0.12
Nodes (17): KC_BOOTSTRAP_ADMIN_PASSWORD, KC_BOOTSTRAP_ADMIN_USERNAME, KC_DB, KC_DB_PASSWORD, KC_DB_URL, KC_DB_USERNAME, KC_HEALTH_ENABLED, KC_HOSTNAME (+9 more)

### Community 48 - "gateway"
Cohesion: 0.22
Nodes (9): keycloak, seat-inventory, depends_on, mem_limit, ports, profiles, condition, condition (+1 more)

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
Cohesion: 0.24
Nodes (11): context, dockerfile, build, build, build, build, mem_limit, ports (+3 more)

### Community 53 - "Saga.java"
Cohesion: 0.10
Nodes (14): Việc Task 2 để lại cho Task 3 (cả ba đã làm), SagaInput, Cancel, Deadline, PaymentFailed, PaymentRefunded, PaymentSucceeded, RefundFailed (+6 more)

### Community 54 - "verify-phase4a.sh"
Cohesion: 0.28
Nodes (15): dlt_end(), envelope(), facts_count(), facts_of(), fail(), json(), read_topic(), replies_of() (+7 more)

### Community 55 - "Booking"
Cohesion: 0.23
Nodes (13): Chuyển giao cho Task sau, Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ), Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng), Booking, Command, ChargePayment, ConfirmSeats, HoldSeats (+5 more)

### Community 57 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 59 - "events.ts"
Cohesion: 0.16
Nodes (9): ApiError, apiGet(), describeApiError(), texts, createEventsApi(), AUTH, pact, createInventoryApi() (+1 more)

### Community 60 - "dependencies"
Cohesion: 0.33
Nodes (6): react-dom, dependencies, oidc-client-ts@^3.5.0, react@^19.3.1, react-dom@^19.3.1, react-router@^8.5.5

### Community 61 - "Seed"
Cohesion: 0.13
Nodes (5): Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến), Deadline, Seed, BookingRepositoryTest, SagaRunnerTest

### Community 62 - "InventoryIntegrationTest"
Cohesion: 0.24
Nodes (5): Task 7 – Sweeper và race với confirm, Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts, ConfirmSweeperRaceTest, InventoryIntegrationTest, SweeperTest

### Community 63 - "types.ts"
Cohesion: 0.16
Nodes (15): Lint (oxlint), Other review fixes (no deviation from the plan), Pact check in web.yml, Review fixes, EventLayout, SeatSnapshot, seatKey(), ITEMS (+7 more)

### Community 64 - "EventDetailPage.test.tsx"
Cohesion: 0.20
Nodes (8): event, json(), layout, removeUser, renderPage(), SeatsReply, Session(), stubApi()

### Community 65 - "verify-phase4b1.sh"
Cohesion: 0.30
Nodes (14): charge(), dlt_end(), envelope(), expect_replies(), fail(), joined(), read_topic(), refs_of() (+6 more)

### Community 67 - "App.tsx"
Cohesion: 0.14
Nodes (17): oidc-client-ts, App(), Protected(), Shell(), AuthProvider(), CallbackPage(), AuthContext, AuthState (+9 more)

### Community 68 - "verify-phase3.sh"
Cohesion: 0.60
Nodes (5): code(), fail(), json(), verify-phase3.sh script, token()

### Community 70 - "Cấu trúc file"
Cohesion: 0.08
Nodes (19): 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng), 2. Quét từ cấm và placeholder, 3. Đường dẫn, 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch), 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin), Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22), Cấu trúc file, Giai đoạn 4b-1 – payment service Implementation Plan (+11 more)

### Community 71 - "org.apache.kafka.clients.admin.NewTopic"
Cohesion: 0.19
Nodes (3): BookingTopicsConfig, PaymentTopicsConfig, SeatTopicsConfig

### Community 72 - "org.springframework.context.annotation.Bean"
Cohesion: 0.21
Nodes (5): TestcontainersConfig, AcceptAnyToken, TestcontainersConfig, TestcontainersConfig, TestcontainersConfig

### Community 73 - "File structure"
Cohesion: 0.13
Nodes (14): Bằng chứng đã có trước khi viết kế hoạch (2026-12-20), File structure, Self-review, Task 0: Chuẩn bị, Task 10: Chốt giai đoạn, Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác), Task 2: Khung module libs/messaging, đóng gói, envelope, Task 3: OutboxWriter và Inbox (TDD) (+6 more)

### Community 74 - "org.springframework.jdbc.core.simple.JdbcClient"
Cohesion: 0.15
Nodes (4): 8. Đưa phần dùng chung lên libs/messaging (4b-1), Inbox, KafkaOutboxPublisher, MessagingConfiguration

### Community 75 - "README.md"
Cohesion: 0.10
Nodes (12): ADR 0004 – Thiết kế seat-inventory (giai đoạn 3), Hoãn có chủ ý (ghi lại để không quên), Quyết định, Giai đoạn 1: nền tảng, Kiểm chứng và CI, Luồng đăng nhập và một request có token, Thành phần, Đọc code ở đâu (+4 more)

### Community 77 - "BookingState"
Cohesion: 0.11
Nodes (14): BookingState, CANCELLED, CONFIRMED, CONFIRMING, EXPIRED, FAILED, PAYMENT_PENDING, PENDING (+6 more)

### Community 78 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 79 - "ADR 0005: Phase 3 deviations from the plan"
Cohesion: 0.14
Nodes (13): ADR 0005: Phase 3 deviations from the plan, Adversarial review fixes (post phase 3), Known, deferred (not fixed here), Rendered hold statement (evidence for the CTE FOR UPDATE form), SeatRepository.unavailable takes holdId, Task 12: close-out, Task 2: hold, Task 5: concurrency tests (+5 more)

### Community 80 - "BookingController.java"
Cohesion: 0.10
Nodes (5): Throwing, EventSummary, PageResult, EventController, InventoryController

### Community 81 - "Resource baseline (phase 1)"
Cohesion: 0.25
Nodes (7): Concurrency test timing (not a throughput measurement), event-catalog memory (phase 2), Full core stack after phase 2 (measured), payment (phase 4b-1), Resource baseline (phase 1), seat-inventory memory (phase 3), seat-inventory with Kafka (phase 4a)

### Community 82 - "seat-inventory/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 83 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 84 - "Exp"
Cohesion: 0.19
Nodes (7): Mở và đề xuất cho task sau, Sau review đối kháng PR A (2026-12-27), Số đo của lượt sửa này (measured), Điều đã được kiểm và xanh (reported, người xem xét A, chạy ở `cc362f2`, không chạy lại ở đây), SagaTableTest, Pair, Row

### Community 85 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 87 - "BookingRepositoryTest.java"
Cohesion: 0.12
Nodes (3): BookingProperties, LockedBooking, BookingRepository

### Community 88 - "OutboxRelayTest"
Cohesion: 0.33
Nodes (3): Task 4 – Relay, OutboxRelayTest, Recording

### Community 89 - "org.springframework.boot.autoconfigure.SpringBootApplication"
Cohesion: 0.23
Nodes (4): EventCatalogApplication, GatewayApplication, PaymentApplication, SeatInventoryApplication

### Community 90 - "scripts"
Cohesion: 0.25
Nodes (8): scripts, build, dev, e2e, lint, test, test:pact, typecheck

### Community 92 - "inventory"
Cohesion: 0.29
Nodes (7): inventory, catalog-timeout, catalog-url, hold-ttl, max-seats-per-hold, sweeper, interval

### Community 93 - "PaymentCommandKafkaTest"
Cohesion: 0.09
Nodes (29): ADR 0009 – Phase 4b-1 deviations and measured results, Bộ test và verify (Task 8 Step 5), Chưa kiểm hoặc đã biết nhưng không sửa, F1 – amountMinor không phải số nguyên bị cắt hoặc ép kiểu thay vì bị từ chối, F2 – trường chẩn đoán sai kiểu JSON làm chết cả lệnh, F3 – một dòng PENDING hỏng chặn completer cho mọi dòng sau nó, F4 – lệnh vào DLT không để lại dòng WARN hay ERROR nào, F5 – bản sao Bounded.text của payment cắt giữa cặp surrogate (+21 more)

### Community 94 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 95 - "jwt"
Cohesion: 0.33
Nodes (6): issuer-uri, jwk-set-uri, resourceserver, jwt, oauth2, security

### Community 96 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 98 - "dev.ticketpool.messaging.OutboxWriter"
Cohesion: 0.19
Nodes (7): OutboxPaymentReplyPublisher, SeatEventPublisher, ReleaseReason, EXPIRED, RELEASED, OutboxSeatEventPublisher, SeatFact

### Community 99 - "InventoryException"
Cohesion: 0.07
Nodes (9): EventNotOpenException, HoldAlreadyConfirmedException, HoldExpiredException, HoldIdReusedException, HoldNotFoundException, InvalidSeatRequestException, InventoryException, SeatAlreadyHeldException (+1 more)

### Community 100 - "EventService"
Cohesion: 0.16
Nodes (6): EventService, EventRepository, SectionRepository, VenueRepository, IntegrationTest, QueryCountTest

### Community 101 - "payment/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 102 - "DeadlineServiceTest"
Cohesion: 0.08
Nodes (19): Ba lớp SIMULATED: nói bằng chữ cho rõ, Chưa kiểm (Task 6), Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; tệp đã `git add` trước, khôi phục từ bản chép trong bộ nhớ, `git diff` rỗng sau mỗi lô; tên test là của lớp được chạy), Sau vòng xem xét (một vòng, do người xem xét độc lập đọc toàn bộ lượt này), Số đo (measured), Task 6 – Job hạn, cô lập dòng lỗi và các đường SIMULATED (2026-12-27), Test đỏ trước (measured) (+11 more)

### Community 103 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 104 - "kafka"
Cohesion: 0.29
Nodes (7): fail-fast, operation-timeout, admin, bootstrap-servers, listener, ack-mode, kafka

### Community 105 - "BookingOutboxTest"
Cohesion: 0.16
Nodes (17): Chưa kiểm (Task 7b), Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 10 tham chiếu), Hai file cùng provider `booking` trong một `@PactFolder` (measured; chỗ kế hoạch ghi "chưa đo"), Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), Số đo (measured), Task 7b – Message Pact: seat-inventory và payment đọc lệnh của booking (2026-12-27), Test đỏ trước (measured), Confirmed (+9 more)

### Community 106 - "spring"
Cohesion: 0.29
Nodes (7): name, password, url, username, spring, application, datasource

### Community 107 - "steps"
Cohesion: 0.10
Nodes (20): runs-on, steps, jobs, build, name, on, pull_request, push (+12 more)

### Community 109 - "PaymentCompleter"
Cohesion: 0.31
Nodes (3): DeadlineScheduler, CompleterScheduler, SweeperScheduler

### Community 110 - ".run"
Cohesion: 0.26
Nodes (3): Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy), SagaRunnerLoggingTest, LockedBooking

### Community 111 - "payment"
Cohesion: 0.29
Nodes (7): interval, retry-delay, payment, completer, default-latency, random-failure-rate, slow-latency

### Community 112 - "Row"
Cohesion: 0.11
Nodes (23): ADR 0010 – Phase 4b-2 deviations and measured results, Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này), Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại), Cổng kiểm image từ cây sạch đã commit (measured), Hai commit cho một task, Helper môi trường (ngoài repo), Lệch so với kế hoạch (Task 0), Lệch so với kế hoạch (Task 1) (+15 more)

### Community 114 - "payment"
Cohesion: 0.40
Nodes (5): mem_limit, ports, profiles, restart, payment

### Community 115 - "tools.jackson.databind.JsonNode"
Cohesion: 0.19
Nodes (4): BookingController, BookingView, CreateBookingRequest, Tokens

### Community 117 - "ADR 0006 – Hợp đồng thông điệp và saga (giai đoạn 4)"
Cohesion: 0.12
Nodes (16): 10. Test hợp đồng, 1. Envelope, 2. Định danh, 3.1 Topic, 3.2 Lệnh và trả lời, 3.3 Sự kiện ghế (cho realtime), 3. seat-inventory, 4. payment (kế hoạch 4b) (+8 more)

### Community 118 - "SeatRepository"
Cohesion: 0.23
Nodes (4): Task 6: open sale, CatalogClient, Pact, SeatRepository, NewSeat, SeatRow

### Community 120 - "Reason"
Cohesion: 0.06
Nodes (18): BookingException, InvalidRequest, InvalidToken, KeyReused, NotCancellable, NotFound, Reason, BODY_NOT_OBJECT (+10 more)

### Community 121 - "Exp"
Cohesion: 0.20
Nodes (5): BookingEvent, Cancelled, Expired, Failed, Exp

### Community 122 - "OutboxRelay"
Cohesion: 0.14
Nodes (6): Spike B – topic của service khác chưa có lúc booking khởi động (measured-in-scratch), OutboxPublisher, PublishFailedException, OutboxRelay, Row, OutboxRelayLoop

### Community 123 - ".insert"
Cohesion: 0.12
Nodes (11): Chưa kiểm, Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số), Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27), Test đỏ trước (measured), BookingService, InsertResult, Created (+3 more)

### Community 125 - "FakeCatalogClient"
Cohesion: 0.15
Nodes (4): CatalogUnavailableException, RestCatalogClient, FakeCatalogConfig, FakeCatalogClient

### Community 126 - "inventory/web/ProblemAdvice.java"
Cohesion: 0.19
Nodes (4): InvalidReferenceException, NotFoundException, ProblemAdvice, ProblemAdvice

### Community 127 - "PaymentRepository"
Cohesion: 0.15
Nodes (4): PaymentCompleter, PaymentReplyPublisher, PaymentService, PaymentRepository

### Community 128 - "dev.ticketpool.booking.app.Booking"
Cohesion: 0.15
Nodes (6): BookingCancelled, BookingConfirmed, BookingExpired, BookingFailed, OutboxBookingOutbox, Locked

### Community 129 - "EventServiceTest"
Cohesion: 0.29
Nodes (3): CreateEventCommand, EventDetail, VenueRef

### Community 130 - "spring"
Cohesion: 0.20
Nodes (10): name, enabled, filter, enabled, formcontent, multipart, spring, application (+2 more)

### Community 131 - ".charge"
Cohesion: 0.23
Nodes (6): ChargeRequest, Payment, PaymentOutcome, Failed, Pending, PaymentConcurrencyTest

### Community 132 - "Giai đoạn 4b-2 – booking service Implementation Plan"
Cohesion: 0.12
Nodes (15): Bảng phủ spec (ADR 0008 mục 5 đến 9 và phần đề bài yêu cầu), Cấu trúc file (package gốc `dev.ticketpool.booking`; mọi đường dẫn từ gốc repo), Danh sách task và kích thước, Giai đoạn 4b-2 – booking service Implementation Plan, Lệch so với ADR 0008 (chép vào báo cáo cho người điều phối), Nhất quán tên, Những gì kế hoạch KHÔNG kiểm được (chuyển vào mục "Chưa kiểm" của ADR 0010), Quy ước cho mọi task (+7 more)

### Community 133 - "SeatCommandHandlerTest"
Cohesion: 0.33
Nodes (3): Chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task 7b và Task 10 tham chiếu), BookingRef, SeatCommandHandlerTest

### Community 134 - "booking/ArchitectureTest.java"
Cohesion: 0.06
Nodes (7): LenientTextDeserializer, Text, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest, ArchitectureTest

### Community 135 - ".body"
Cohesion: 0.05
Nodes (21): Chưa kiểm (Task 5), Lệch so với kế hoạch và ADR 0008; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu), Răng (measured; mỗi đột biến chạy xong khôi phục tệp từ bản chép đọc trước đột biến, `git diff` của tệp so với index rỗng; mọi tệp mới đã `git add` trước khi đột biến; tên test là của lớp được chạy), Sau Task 5: danh tính của người gọi bị chặn ở biên, và hai quyết định của người điều phối (commit `fix(booking): bound the caller identity taken from the token`), Số đo (measured, `bash /tmp/tp-4b2/bg.sh t5full3 -pl services/booking -am test`, chạy SAU mọi đột biến (kể cả p và r) và sau khi sửa hai test bearer, mọi tệp đã `git add`, không có thay đổi chưa stage; `t5full1` và `t5full2` trước đó ra 62 và 451, 62 và 452), Task 5 – REST: tạo, đọc, hủy (2026-12-27), Test đỏ trước (measured), Caller (+13 more)

### Community 136 - "booking"
Cohesion: 0.20
Nodes (10): booking, confirm-reply-timeout, currency, hold-reply-timeout, max-attempts, max-seats, payment-margin, payment-timeout (+2 more)

### Community 141 - "properties"
Cohesion: 0.20
Nodes (10): producer, acks, batch-size, buffer-memory, properties, delivery.timeout.ms, enable.idempotence, linger.ms (+2 more)

### Community 143 - "Giai đoạn 3: seat-inventory"
Cohesion: 0.22
Nodes (9): Bằng chứng test, Còn hoãn (có chủ ý), Cốt lõi: hold chạy thế nào, Giai đoạn 3: seat-inventory, Máy trạng thái ghế, Mở bán và đọc trạng thái, Phân tầng, Phía UI (+1 more)

### Community 144 - "management"
Cohesion: 0.22
Nodes (9): health, web, include, probes, management, endpoint, endpoints, enabled (+1 more)

### Community 145 - "booking/src/main/resources/application.yaml"
Cohesion: 0.25
Nodes (7): messaging, relay, ack-timeout, batch-size, poll-interval, server, port

### Community 146 - "PaymentReplyPactVerificationTest"
Cohesion: 0.33
Nodes (3): Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout`, `git diff` của tệp đó rỗng), SeatsHeldReply, PaymentReplyPactVerificationTest

### Community 147 - "consumer"
Cohesion: 0.25
Nodes (8): auto-offset-reset, enable-auto-commit, group-id, max-poll-records, properties, consumer, fetch.max.bytes, max.partition.fetch.bytes

### Community 148 - "org.junit.jupiter.api.Test"
Cohesion: 0.12
Nodes (5): RequestHash, RequestHashTest, SecurityTest, SecurityTest, InventoryApiTest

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
Cohesion: 0.25
Nodes (3): Lỗ hổng của chính test này, đo trước khi sửa (measured), SagaInvariantsTest, Step

### Community 154 - "TicketPool"
Cohesion: 0.25
Nodes (8): Architecture, Engineering practices, Limits and known gaps, Run it, Status, The interesting part: no double sale, TicketPool, Tiếng Việt

### Community 155 - "ReplyPublisherTest"
Cohesion: 0.16
Nodes (7): Succeeded, PaymentMessages, BookingRef, Failure, PaymentRefundedReply, PaymentSucceededReply, ReplyPublisherTest

### Community 157 - "org.junit.jupiter.api.BeforeEach"
Cohesion: 0.11
Nodes (3): BookingIntegrationTest, CompleterSchedulerTest, PaymentIntegrationTest

### Community 158 - "org.springframework.context.annotation.Configuration"
Cohesion: 0.27
Nodes (4): MessagingWiring, SecurityConfig, MessagingWiring, MessagingWiring

### Community 159 - "DeadlineRule"
Cohesion: 0.15
Nodes (13): ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối), Chưa kiểm, Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất, Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới), Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27), Test đỏ trước (measured), DeadlineRule, CONFIRM_REPLY (+5 more)

### Community 161 - "JwtRoleWiringTest"
Cohesion: 0.29
Nodes (5): CatalogLayout, Row, Section, JwtRoleWiringTest, KeycloakLikeTokens

### Community 163 - "RealmRoleConverterTest"
Cohesion: 0.39
Nodes (3): Task 4: FACTOR_BEARER authority, SecurityConfig, RealmRoleConverterTest

### Community 165 - "ADR 0003: Phase 2 deviations from the plan"
Cohesion: 0.17
Nodes (12): ADR 0003: Phase 2 deviations from the plan, Checked "unverified" items (no change needed), Hoãn có chủ ý sau review, Task 10: testing-library cleanup, Task 12: ApiError without parameter properties, Task 15: workflow branch filter, Task 16: Pact, Task 17: event-catalog heap cap (+4 more)

### Community 167 - "java.util.regex.Pattern"
Cohesion: 0.33
Nodes (3): Sau review đối kháng (2026-12-21), LogText, SeatKey

### Community 168 - "Giai đoạn 2: event-catalog và giao diện"
Cohesion: 0.29
Nodes (6): Giai đoạn 2: event-catalog và giao diện, Kiểm chứng, Luồng xem sơ đồ ghế, Mô hình ghế: ghế không phải là một dòng DB, Phân tầng trong event-catalog, Tầng UI

### Community 169 - "EventDetailPage.tsx"
Cohesion: 0.26
Nodes (12): Task 9: UI seat status and polling, react, isUnauthorized(), SeatLegend(), AsyncState, useAsync(), Polled, Stored (+4 more)

### Community 170 - ".layout"
Cohesion: 0.13
Nodes (7): RowLayout, SectionLayout, Event, EventStatus, DRAFT, PUBLISHED, Venue

### Community 171 - ".confirm"
Cohesion: 0.18
Nodes (6): Hold, HoldStatus, ACTIVE, CONFIRMED, RELEASED, HoldRepository

### Community 172 - "Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**)"
Cohesion: 0.29
Nodes (7): Cấu hình `booking.*` (from-ADR 0008 mục 3 và 5; tên khóa là plan), Hợp đồng dữ liệu dùng chung (từ ADR 0008 mục 5 trừ khi ghi khác; mọi đoạn code dưới đây là **plan, chưa biên dịch**), `LockedBooking` – cách duy nhất để ghi outbox (plan), REST (from-ADR 0006 mục 5 và ADR 0008 mục 3, 5; đường dẫn theo E1), Saga: đầu vào, trạng thái, bảng mong đợi (from-ADR 0008 mục 5; dạng dữ liệu test là plan), Schema `V1__booking.sql` (plan; từ ADR 0008 mục 5, thêm cột ghi ở E4 và E20), Sổ Errata 4b-2 (chỗ ADR 0008 hở hoặc cần chốt; Task 10 chép vào ADR 0008 và ADR 0010 sau khi đối chiếu với mã)

### Community 173 - "Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka"
Cohesion: 0.25
Nodes (8): Bản đồ tới code, Chứng cứ và giới hạn (đo thật, ADR 0007), Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka, Khởi động và bộ nhớ, Một lệnh đi qua hệ thống, Phân tầng trong seat-inventory, Relay: lệch có chủ ý khỏi spec 4.5, Sweeper

### Community 175 - ".snapshot"
Cohesion: 0.36
Nodes (4): SeatSnapshot, Row, Section, SeatSnapshotServiceTest

### Community 178 - "PaymentStatus"
Cohesion: 0.29
Nodes (6): PaymentStatus, CHARGED, DECLINED, PENDING, REFUNDED, VOIDED

### Community 179 - "EventListPage.tsx"
Cohesion: 0.24
Nodes (11): react-router, eventsApi, EventDetail, EventSummary, Page, RowLayout, SectionLayout, dateFormat (+3 more)

### Community 180 - "SeatInventoryReplyPactTest.java"
Cohesion: 0.07
Nodes (11): Chạy pact nhiều lần (measured), Chạy pact nhiều lần (measured), Số đo (measured), Task 7a – Message Pact: booking đọc trả lời của seat-inventory và payment (2026-12-27), Test đỏ trước (measured), PaymentReplyPactTest, ReplyPacts, SeatInventoryReplyPactTest (+3 more)

### Community 181 - "JwtRoleWiringTest"
Cohesion: 0.33
Nodes (3): Task 1: Khung module booking và đóng gói cho CI (M, PR A), JwtRoleWiringTest, FakeKeycloak

## Knowledge Gaps
- **48 isolated node(s):** `CHARGED`, `DECLINED`, `NONE`, `PENDING`, `REFUNDED` (+43 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 858 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **40 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `usePolling()` connect `EventDetailPage.tsx` to `ADR 0005: Phase 3 deviations from the plan`?**
  _High betweenness centrality (0.058) - this node is a cross-community bridge._
- **Are the 43 inferred relationships involving `Seed` (e.g. with `Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)` and `.twoTransactionsLockingOneBookingSerialize()`) actually correct?**
  _`Seed` has 43 INFERRED edges - model-reasoned connections that need verification._
- **What connects `CHARGED`, `DECLINED`, `NONE` to the rest of the system?**
  _48 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `PaymentServiceTest` be split into smaller, more focused modules?**
  _Cohesion score 0.14492753623188406 - nodes in this community are weakly interconnected._
- **Why does `Adversarial review fixes (post phase 3)` connect `ADR 0005: Phase 3 deviations from the plan` to `EventDetailPage.tsx`, `java.util.regex.Pattern`?**
  _High betweenness centrality (0.053) - this node is a cross-community bridge._
- **Should `with` be split into smaller, more focused modules?**
  _Cohesion score 0.09523809523809523 - nodes in this community are weakly interconnected._
- **Why does `ADR 0005: Phase 3 deviations from the plan` connect `ADR 0005: Phase 3 deviations from the plan` to `EventDetailPage.tsx`, `SeatRepository`?**
  _High betweenness centrality (0.022) - this node is a cross-community bridge._