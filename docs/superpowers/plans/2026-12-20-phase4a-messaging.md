# TicketPool Giai đoạn 4a – nền thông điệp và seat-inventory qua Kafka Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** seat-inventory nhận lệnh `HoldSeats`, `ConfirmSeats`, `ReleaseSeats` qua Kafka và trả lời **đúng một lần** (trả lời lỗi nghiệp vụ cũng được commit, giao lại không trả lời lần hai, chết giữa commit và publish không mất thông điệp); phát sự kiện ghế (`SeatsHeld`, `SeatsSold`, `SeatsReleased`) kèm version; sweeper nhả hold hết hạn mà không bao giờ thắng cùng lúc với confirm. Mọi cơ chế có test chứng minh, và chứng minh test có răng (hoặc nói thẳng khi không có).

**Architecture:** module Maven mới `libs/messaging` (không publish): envelope, `OutboxWriter` (JdbcClient, cùng transaction với bên gọi), `OutboxRelay` (một relay mỗi service, advisory lock mức transaction, gửi tuần tự theo id, chờ ack), `Inbox` (`processed_messages` ghi cùng transaction với xử lý). Mỗi service tự sở hữu bảng bằng migration Flyway của mình; thư viện chỉ cung cấp DDL tham chiếu có test so khớp. Handler của seat-inventory chạy một transaction: inbox, `HoldService` trong **savepoint** (`PROPAGATION_NESTED`), trả lời qua outbox. Hợp đồng đầy đủ của cả giai đoạn 4 nằm ở `docs/adr/0006-messaging-and-saga-contract.md`; kế hoạch này theo đúng ADR đó và **chỉ** dựng phần 4a. 4b (payment, booking, saga headless, message pact) và 4c (UI giữ ghế và thanh toán) là hai kế hoạch sau.

**Tech Stack:** Java 25, Spring Boot 4.2.1, spring-kafka 4.2.1 (qua `spring-boot-starter-kafka`), kafka-clients 4.4.0, Jackson 3 (`tools.jackson`), jOOQ 3.21.10, Flyway 12, Postgres 17, Kafka `apache/kafka:3.9.1` KRaft một broker, Testcontainers 2.0.5, ArchUnit 1.5.1.

**Điều kiện đầu vào:** nhánh `feat/phase4a-messaging` tách từ master (đã gồm giai đoạn 1-3 và ADR 0006). `JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"`. Lệnh compose luôn có `--env-file .env`. Hook có thể chặn `mvn` và `docker` qua Bash thường: chạy chúng bằng `ctx_execute` (shell). Múi giờ JVM và `-parameters` đã nằm ở pom gốc. Stack Compose của người dùng có thể đang chạy ảnh cũ (đã thấy chạy 13 giờ khi lập kế hoạch); chỉ Task 8 mới tạo lại container.

## Bằng chứng đã có trước khi viết kế hoạch (2026-12-20)

Mã trong kế hoạch này **đã được biên dịch và chạy** trong một worktree tạm (ngoài repo, đã xóa) trên máy dev, JDK 25, Docker Desktop. Kết quả đã đo:

| Phạm vi | Kết quả đo |
|---|---|
| libs/messaging | 21 test xanh (Envelope 4, Inbox 5, KafkaOutboxPublisher 3, OutboxRelay 6, OutboxWriter 3) |
| seat-inventory | 84 test xanh (56 cũ + 28 mới); gateway và event-catalog vẫn xanh |
| Spike savepoint | Đỏ trước khi đổi sang NESTED (3 lỗi: 2 `UnexpectedRollbackException`, 1 `25P02 current transaction is aborted` sau `deadlock detected`), xanh sau |
| Răng: bỏ advisory lock | 2 test relay đỏ (`skipsTheTickWhileAnotherSessionHoldsTheAdvisoryLock`, `twoRelaysRacing...`) |
| Răng: bỏ `ORDER BY id` của relay | **0 test đỏ** (6/6 xanh): không chứng minh được thứ tự id của relay bằng test này; giữ `ORDER BY` như phòng thủ và ghi vào ADR |
| Răng: sweeper bỏ `FOR UPDATE SKIP LOCKED` | `ConfirmSweeperRaceTest` đỏ: 22 vi phạm trong 60 vòng (`hold=RELEASED` nhưng `seat=SOLD`) |
| Răng: `HoldService` dùng REQUIRED thay NESTED | 6 test của `SeatCommandHandlerTest` đỏ |
| Dockerfile | 3 image (gateway, event-catalog, seat-inventory) build được; bỏ dòng `COPY libs/messaging/pom.xml` thì build gateway hỏng |

**UNVERIFIED khi lập kế hoạch (mỗi mục kèm phương án dự phòng; task xử lý ghi trong ngoặc):**
- UNVERIFIED: tạo lại stack Compose với Kafka 3.9.1 và `KAFKA_AUTO_CREATE_TOPICS_ENABLE=false` (Task 8). Dự phòng: nếu broker không lên, đối chiếu log và giữ ảnh 3.9.1 (3.9.0 đã biết hỏng dưới Testcontainers); không quay về auto-create.
- UNVERIFIED: bộ nhớ seat-inventory khi có client Kafka, chưa có con số nào, dư địa khoảng 41 MiB (Task 8). Dự phòng: chuỗi hạ `MaxDirectMemorySize`, `fetch.max.bytes`, `-Xss`, `relay.batch-size` rồi nói thẳng nếu vẫn vượt.
- UNVERIFIED: `scripts/verify-phase4a.sh` chưa chạy lần nào (Task 8). Dự phòng: sửa script (cờ của công cụ console Kafka), không sửa kỳ vọng.
- UNVERIFIED: workflow GitHub chưa chạy (như giai đoạn 3); chỉ kiểm bằng actionlint (Task 8). Dự phòng: ghi vào ADR 0007 là chưa chạy.
- UNVERIFIED: ngữ nghĩa `setCommitRecovered(true)` sau khởi động lại; test chỉ chứng minh thông điệp hỏng sang DLT và không chặn thông điệp sau. Dự phòng: DLT có thể nhận bản trùng, chấp nhận (không ai tiêu thụ DLT).
- UNVERIFIED: seat-inventory khởi động thế nào khi broker không tới được (`KafkaAdmin`; Task 8 Step 7). Dự phòng: `spring.kafka.admin.operation-timeout` ngắn.
- UNVERIFIED: các context test Spring song song giữ cache (`@MockitoSpyBean` tạo context riêng, mỗi context một listener cùng group `seat-inventory` và một relay trên cùng broker): bộ test xanh một lần khi lập kế hoạch nhưng chưa có lời giải thích vì sao các context không giành partition của nhau (Task 6 Step 5 chạy ba lần). Dự phòng: thuộc tính `autoStartup` cho listener, tắt ở context phụ.

**Phiên bản đã kiểm (cách kiểm):**
- `spring-boot-starter-kafka` 4.2.1 kéo `spring-kafka` 4.2.1, `kafka-clients` 4.4.0 (`mvn dependency:tree` trên pom thử dùng BOM Boot 4.2.1).
- Testcontainers 2.0.5: `org.testcontainers.kafka.KafkaContainer(String)`, `getBootstrapServers()`, `withEnv(...)` (`javap` trên jar; **đã chạy** trong test).
- Boot 4.2.1 `spring-boot-kafka` có `ApacheKafkaContainerConnectionDetailsFactory` cho `KafkaContainer` (kiểm jar, **không dùng**: kế hoạch dùng `DynamicPropertyRegistrar`, đã chạy).
- `KafkaTemplate.send(String, K, V)` trả `CompletableFuture<SendResult<K,V>>`; `DefaultErrorHandler(ConsumerRecordRecoverer, BackOff)`; `DeadLetterPublishingRecoverer(KafkaOperations, BiFunction<ConsumerRecord, Exception, TopicPartition>)`; `FixedBackOff(long, long)`; `TopicBuilder.name(..).partitions(..).replicas(..).build()`; `ConcurrentKafkaListenerContainerFactoryConfigurer.setCommonErrorHandler` (`javap`; đường DLT **đã chạy**).
- Jackson 3: `tools.jackson.databind.json.JsonMapper`, `JsonNode`, `readValue`, `readTree`, `valueToTree`, `treeToValue`; `JacksonException` là `RuntimeException` (`javap`, đã chạy).
- `JdbcClient.sql(..).param(..).query(Class).single()/list()`, `.update()` (`javap`, đã chạy).
- Kafka thật (probe sống): `apache/kafka:3.9.0` **không khởi động** dưới `KafkaContainer` 2.0.5 ("advertised.listeners cannot use the nonroutable meta-address 0.0.0.0"); `3.9.1` và `4.0.0` chạy; tạo topic RF 3 trên một broker ném `InvalidReplicationFactorException`; producer idempotent `acks=all` RF 1 gửi được; kafka-clients 4.4.0 nói chuyện được với broker 3.9.1. Vì vậy Compose và test cùng ghim `apache/kafka:3.9.1`.
- `DataSourceTransactionManager` cho savepoint: chứng cứ là test spike (Task 1), không phải `javap`.
- jOOQ `DDLDatabase` đọc được migration có `jsonb`, `generated always as identity`, chỉ mục từng phần (`mvn generate-sources` đã chạy trên V2).

**Quy ước mọi task (CLAUDE.md):** sau khi sửa code chạy `graphify update .` và commit các file `graphify-out/` thay đổi trong cùng commit của task (hoặc một commit chore ngay sau). Brief subagent nào có khám phá code phải chứa quy tắc graphify (dùng `graphify query/def/callers/outline` trước grep). Test tích hợp dùng Postgres và Kafka thật (Testcontainers), không embedded Kafka, không mock DB; test đồng thời không dùng `@Transactional`. Mọi lệnh `mvn`/`docker` chạy qua `ctx_execute`; ví dụ trong kế hoạch viết dạng bash với `export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"`. Commit: Conventional Commits, kết thúc bằng dòng `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.

**Quyết định lệch bản review (đã giải thích trong ADR 0006):** (1) retry **chặn tại chỗ** rồi `<topic>.DLT` thay vì retry topic, vì retry topic phá thứ tự theo key; (2) thêm `SeatsConfirmFailed` và `SeatsReleaseFailed` vào hợp đồng vì confirm và release có lỗi nghiệp vụ; (3) relay gửi tuần tự từng bản ghi và chờ ack (không gửi song song cả lô) để giữ thứ tự khi có lỗi giữa lô.

---

## File structure

```
libs/messaging/                                   (module mới, không publish, không có spring-boot-maven-plugin)
  pom.xml
  src/main/resources/dev/ticketpool/messaging/schema.sql      DDL tham chiếu (không chạy tự động)
  src/main/java/dev/ticketpool/messaging/
    Envelope, EnvelopeCodec, MalformedMessageException
    OutboxWriter, Inbox
    OutboxPublisher, KafkaOutboxPublisher, OutboxRelay, OutboxRelayLoop
    MessagingConfiguration                        service nạp bằng @Import
  src/test/java/dev/ticketpool/messaging/         TestInfra + 5 lớp test
services/seat-inventory/ (package dev.ticketpool.inventory)
  app/        SeatEventPublisher (cổng), ExpirySweeper, HoldService (sửa)
  persistence/ SeatRepository.release trả khóa ghế, HoldRepository.lockExpiredActive
  messaging/  SeatMessages, SeatCommandListener, SeatCommandHandler, OutboxSeatEventPublisher, SeatTopicsConfig, KafkaErrorHandlingConfig
  config/     MessagingWiring, SweeperScheduler
  resources/db/migration/V2__messaging.sql        bảng outbox, processed_messages (của riêng service)
deploy/compose/compose.yaml                        Kafka 3.9.1, không auto-create, seat-inventory nối Kafka
services/*/Dockerfile                              COPY libs/messaging (pom cho cả 3, mã nguồn cho seat-inventory)
.github/workflows/{gateway,event-catalog,seat-inventory}.yml   thêm libs/** vào paths
scripts/verify-phase4a.sh, docs/architecture/phase-4a-messaging.md, docs/adr/0007-phase4a-deviations.md
```

---
### Task 0: Chuẩn bị

- [ ] **Step 1:** `git status` sạch, nhánh `feat/phase4a-messaging`, `git log --oneline -3` thấy commit ADR 0006. Đọc `docs/adr/0006-messaging-and-saga-contract.md` (mọi tên topic, type, mã lỗi dưới đây lấy từ đó) và mục "Hoãn có chủ ý" của ADR 0004.
- [ ] **Step 2:** đo mốc test hiện có (qua `ctx_execute`):

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B test
```

Kết quả mong đợi: `BUILD SUCCESS`; seat-inventory `Tests run: 56`.
- [ ] **Step 3:** ghi lại trạng thái stack Compose (`docker ps --format '{{.Names}} {{.Status}}'`). Không tạo lại container ở các task trước Task 8.

### Task 1: SPIKE savepoint (làm đầu tiên, trước mọi thứ khác)

Mục tiêu: chứng minh, trên Postgres thật, rằng handler của consumer commit được dòng inbox và trả lời lỗi **kể cả khi** `HoldService` thất bại, bằng cách chạy `HoldService` trong savepoint. `HoldService` hiện dùng `TransactionTemplate` dùng chung của Boot (REQUIRED): khi được gọi trong transaction ngoài, lỗi nghiệp vụ đánh dấu transaction ngoài **rollback-only**, và sau `deadlock detected` Postgres từ chối mọi lệnh sau trong transaction (`25P02`). Spike dùng handler giả dạng (code test) cùng bảng thật; Task 6 thay bằng handler thật.

**Files:** Create `services/seat-inventory/src/main/resources/db/migration/V2__messaging.sql`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SavepointSpikeTest.java`; Modify `services/seat-inventory/pom.xml` (awaitility), `services/seat-inventory/src/main/java/dev/ticketpool/inventory/app/HoldService.java`

- [ ] **Step 1: Migration V2** `services/seat-inventory/src/main/resources/db/migration/V2__messaging.sql` (bảng của riêng seat-inventory; Task 2 chép đúng DDL này vào DDL tham chiếu của thư viện):

```sql
create table outbox (
  id          bigint generated always as identity primary key,
  message_id  uuid         not null unique,
  topic       varchar(200) not null,
  message_key varchar(200) not null,
  type        varchar(100) not null,
  envelope    jsonb        not null,
  created_at  timestamptz  not null default now(),
  sent_at     timestamptz
);

create index outbox_unsent on outbox (id) where sent_at is null;

create table processed_messages (
  message_id   uuid         not null,
  consumer     varchar(100) not null,
  processed_at timestamptz  not null default now(),
  primary key (message_id, consumer)
);
```

- [ ] **Step 2: Thêm awaitility** (BOM Boot quản lý phiên bản) vào `services/seat-inventory/pom.xml`, ngay trước dòng ArchUnit:

```xml
    <dependency><groupId>org.awaitility</groupId><artifactId>awaitility</artifactId><scope>test</scope></dependency>
```

- [ ] **Step 3: Test spike.** Ba test của bản review cộng một kiểm chứng kết nối. Test (c) làm deadlock xác định bằng cách cho phiên đối thủ đặt `deadlock_timeout = '10s'` (user của Testcontainers là superuser) để handler (mặc định 1 s) luôn là nạn nhân; nếu lỡ là phiên đối thủ thì test tự bỏ qua (`assumeTrue`), và khi đó phải báo cáo "không chứng minh được (c)". Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SavepointSpikeTest.java`:

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.InventoryException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class SavepointSpikeTest extends InventoryIntegrationTest {

  @Autowired HoldService holds;
  @Autowired PlatformTransactionManager tm;
  @Autowired JdbcClient jdbcClient;
  @Autowired DSLContext dsl;
  @Autowired DataSource dataSource;

  /** Mô phỏng handler của consumer: inbox, hold, trả lời (thành công hoặc lỗi) trong một transaction. */
  private void handleHold(UUID messageId, UUID bookingId, UUID eventId, List<String> seats) {
    new TransactionTemplate(tm).executeWithoutResult(status -> {
      int first = jdbcClient.sql("insert into processed_messages (message_id, consumer) values (:id, 'spike') on conflict do nothing")
          .param("id", messageId).update();
      if (first == 0) {
        return;
      }
      String type;
      try {
        holds.hold(bookingId, eventId, "owner", seats);
        type = "SeatsHeld";
      } catch (InventoryException e) {
        type = "SeatsHoldFailed:" + e.code();
      }
      jdbcClient.sql("insert into outbox (message_id, topic, message_key, type, envelope) values (:m, 'replies', :k, :t, '{}'::jsonb)")
          .param("m", UUID.randomUUID()).param("k", bookingId.toString()).param("t", type).update();
    });
  }

  private List<String> replyTypes(UUID bookingId) {
    return jdbc.queryForList("select type from outbox where message_key = ? order by id", String.class, bookingId.toString());
  }

  private int inboxRows() {
    return jdbc.queryForObject("select count(*) from processed_messages", Integer.class);
  }

  @Test
  void holdOfATakenSeatYieldsOneFailureReplyAndOneInboxRow() {
    jdbc.execute("truncate table outbox, processed_messages");
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();

    handleHold(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2"));

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed:SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from hold where hold_id = ?::uuid", Integer.class, booking)).isZero();
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
  }

  @Test
  void redeliveringTheSameMessageYieldsNoSecondReply() {
    jdbc.execute("truncate table outbox, processed_messages");
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();
    UUID messageId = UUID.randomUUID();

    handleHold(messageId, booking, event, List.of("A:1:1"));
    handleHold(messageId, booking, event, List.of("A:1:1"));

    assertThat(replyTypes(booking)).hasSize(1);
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void jooqAndJdbcClientShareTheTransactionBoundConnection() {
    new TransactionTemplate(tm).executeWithoutResult(status -> {
      Integer viaJdbc = jdbcClient.sql("select pg_backend_pid()").query(Integer.class).single();
      Integer viaJooq = dsl.fetchOne("select pg_backend_pid()").get(0, Integer.class);
      assertThat(viaJooq).isEqualTo(viaJdbc);
    });
  }

  @Test
  void deadlockInsideTheHoldStillCommitsTheFailureReply() throws Exception {
    jdbc.execute("truncate table outbox, processed_messages");
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    ExecutorService pool = Executors.newSingleThreadExecutor();
    try (Connection other = dataSource.getConnection()) {
      other.setAutoCommit(false);
      try (var st = other.createStatement()) {
        st.execute("set deadlock_timeout = '10s'");
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 2 for update");
      }
      Future<?> handler = pool.submit(() -> handleHold(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2")));
      await().atMost(Duration.ofSeconds(10)).until(
          () -> jdbc.queryForObject("select count(*) from pg_locks where not granted", Integer.class) >= 1);
      try (var st = other.createStatement()) {
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 1 for update");
      } catch (SQLException e) {
        org.junit.jupiter.api.Assumptions.assumeTrue(false, "the competing session was the deadlock victim: " + e.getSQLState());
      }
      handler.get(30, TimeUnit.SECONDS);
      other.rollback();
    } finally {
      pool.shutdownNow();
    }

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed:SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
  }
}
```

- [ ] **Step 4: Chạy, kỳ vọng ĐỎ** (HoldService chưa đổi):

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl services/seat-inventory -am test -Dtest=SavepointSpikeTest -Dsurefire.failIfNoSpecifiedTests=false
```

Đã đo khi lập kế hoạch: `Tests run: 4, Failures: 0, Errors: 3`; ba test lỗi là `holdOfATaken...` và `redelivering...` với `UnexpectedRollbackException: Transaction rolled back because it has been marked as rollback-only`, và `deadlockInside...` với `PSQLException: ERROR: deadlock detected` rồi `25P02 current transaction is aborted, commands ignored until end of transaction block`. `jooqAndJdbcClientShare...` xanh ngay. Nếu test nào khác xanh ở bước này, **dừng**: test không có răng, tìm lý do trước khi đi tiếp.

- [ ] **Step 5: Sửa `HoldService`**: dùng `TransactionTemplate` **riêng** với `PROPAGATION_NESTED` (không đụng `TransactionTemplate` dùng chung của Boot, `OpenSaleService` còn dùng nó). Không có transaction ngoài thì NESTED hành xử như REQUIRED, nên 56 test cũ là phép thử hồi quy. Trong `HoldService.java` thêm import:

```java
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
```

và thay constructor (bản cũ nhận `TransactionTemplate tx` làm tham số thứ ba):

```java
  public HoldService(SeatRepository seats, HoldRepository holds, PlatformTransactionManager transactionManager, InventoryProperties properties) {
    this.seats = seats;
    this.holds = holds;
    this.tx = new TransactionTemplate(transactionManager);
    // NESTED: gọi từ handler của consumer thì chạy trong savepoint, lỗi nghiệp vụ không làm transaction ngoài rollback-only;
    // gọi không có transaction ngoài (REST, test) thì hành xử như REQUIRED.
    this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
    this.properties = properties;
  }
```

Confirm và release dùng chung `tx` nên cũng chạy NESTED.

- [ ] **Step 6: Chạy lại, kỳ vọng XANH** (spike) rồi toàn bộ seat-inventory:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl services/seat-inventory -am test -Dtest=SavepointSpikeTest -Dsurefire.failIfNoSpecifiedTests=false
```

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl services/seat-inventory -am test
```

Mong đợi: spike `Tests run: 4, Failures: 0, Errors: 0`; seat-inventory `Tests run: 60` (56 + 4), `BUILD SUCCESS`.
- [ ] **Step 7: Ghi kết quả vào ghi chú task** (vào ADR 0007 ở Task 10): mỗi test (a), (b), (c), kết nối jOOQ = JdbcClient; đỏ rồi xanh; nếu (c) bị bỏ qua thì ghi "không chứng minh được". **Phương án dự phòng nếu NESTED không chạy** (không xảy ra khi đo): handler đổi sang hai transaction: transaction 1 thử `inbox + hold + trả lời thành công`; nếu `InventoryException` hoặc deadlock thì rollback cả transaction 1 và transaction 2 ghi `inbox + trả lời lỗi`.
- [ ] **Step 8: Commit** (`graphify update .` trước):

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "test(inventory): spike proving the consumer transaction survives a failed hold via savepoint

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 2: Khung module libs/messaging, đóng gói, envelope

Mục tiêu: module Maven mới build được ở mọi nơi build repo (Dockerfile, CI) **trước** khi có logic. Thêm module vào pom gốc làm mọi build `-pl services/x -am` đòi thấy `libs/messaging/pom.xml` (Maven nạp toàn bộ reactor), nên mọi Dockerfile phải `COPY` nó ngay trong task này.

**Files:** Create `libs/messaging/pom.xml`, `libs/messaging/src/main/resources/dev/ticketpool/messaging/schema.sql`, `libs/messaging/src/main/java/dev/ticketpool/messaging/Envelope.java`, `libs/messaging/src/main/java/dev/ticketpool/messaging/MalformedMessageException.java`, `libs/messaging/src/main/java/dev/ticketpool/messaging/EnvelopeCodec.java`, `libs/messaging/src/test/java/dev/ticketpool/messaging/EnvelopeCodecTest.java`; Modify `pom.xml`, `services/gateway/Dockerfile`, `services/event-catalog/Dockerfile`, `services/seat-inventory/Dockerfile`, `.github/workflows/{gateway,event-catalog,seat-inventory}.yml`

- [ ] **Step 1: Thêm module** vào `pom.xml` gốc, **trước** `services/gateway`:

```xml
    <module>libs/messaging</module>
```

- [ ] **Step 2: `libs/messaging/pom.xml`.** Không khai báo `spring-boot-maven-plugin`: repackage làm jar không dùng được làm dependency. Phiên bản mọi thư viện do BOM Boot 4.2.1 quản lý.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <parent>
    <groupId>dev.ticketpool</groupId>
    <artifactId>ticketpool-parent</artifactId>
    <version>0.1.0-SNAPSHOT</version>
    <relativePath>../../pom.xml</relativePath>
  </parent>
  <artifactId>messaging</artifactId>

  <dependencies>
    <dependency><groupId>org.springframework</groupId><artifactId>spring-jdbc</artifactId></dependency>
    <dependency><groupId>org.springframework</groupId><artifactId>spring-context</artifactId></dependency>
    <dependency><groupId>org.springframework.kafka</groupId><artifactId>spring-kafka</artifactId></dependency>
    <dependency><groupId>tools.jackson.core</groupId><artifactId>jackson-databind</artifactId></dependency>
    <dependency><groupId>org.slf4j</groupId><artifactId>slf4j-api</artifactId></dependency>

    <dependency><groupId>org.junit.jupiter</groupId><artifactId>junit-jupiter</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.assertj</groupId><artifactId>assertj-core</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.awaitility</groupId><artifactId>awaitility</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-postgresql</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-kafka</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><scope>test</scope></dependency>
    <dependency><groupId>com.zaxxer</groupId><artifactId>HikariCP</artifactId><scope>test</scope></dependency>
    <dependency><groupId>ch.qos.logback</groupId><artifactId>logback-classic</artifactId><scope>test</scope></dependency>
  </dependencies>
</project>
```

- [ ] **Step 3: Kiểm phiên bản thật** (không tin trí nhớ):

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl libs/messaging dependency:tree
```

Kỳ vọng thấy (đã đo): `org.springframework.kafka:spring-kafka:jar:4.2.1:compile`, `org.apache.kafka:kafka-clients:jar:4.4.0:compile`, `tools.jackson.core:jackson-databind:jar:3.1.9:compile`, `org.testcontainers:testcontainers-kafka:jar:2.0.5:test`. Khác đi thì dừng và cập nhật kế hoạch này trước.

- [ ] **Step 4: DDL tham chiếu** `libs/messaging/src/main/resources/dev/ticketpool/messaging/schema.sql` (chép nguyên DDL của `V2__messaging.sql` ở Task 1, thêm phần chú thích đầu):

```sql
-- DDL tham chiếu cho outbox và inbox (ADR 0006 mục 6). KHÔNG chạy tự động:
-- mỗi service chép đoạn này vào migration Flyway CỦA MÌNH (vd. V2__messaging.sql).
-- Test của service so cột với file này để phát hiện lệch.
create table outbox (
  id          bigint generated always as identity primary key,
  message_id  uuid         not null unique,
  topic       varchar(200) not null,
  message_key varchar(200) not null,
  type        varchar(100) not null,
  envelope    jsonb        not null,
  created_at  timestamptz  not null default now(),
  sent_at     timestamptz
);

create index outbox_unsent on outbox (id) where sent_at is null;

create table processed_messages (
  message_id   uuid         not null,
  consumer     varchar(100) not null,
  processed_at timestamptz  not null default now(),
  primary key (message_id, consumer)
);
```

- [ ] **Step 5: Envelope, exception, codec.**

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/Envelope.java`:

```java
package dev.ticketpool.messaging;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Bao thư của mọi thông điệp Kafka (ADR 0006 mục 1). Là value của bản ghi, dạng JSON. */
public record Envelope(UUID messageId, String type, String key, Instant occurredAt, String traceId, JsonNode payload) {}
```

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/MalformedMessageException.java`:

```java
package dev.ticketpool.messaging;

/** Thông điệp không đọc được hoặc thiếu trường bắt buộc: retry vô ích, đi thẳng DLT. */
public class MalformedMessageException extends RuntimeException {

  public MalformedMessageException(String message) {
    super(message);
  }

  public MalformedMessageException(String message, Throwable cause) {
    super(message, cause);
  }
}
```

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/EnvelopeCodec.java`:

```java
package dev.ticketpool.messaging;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Đọc và ghi envelope bằng Jackson 3. Bỏ qua trường lạ (ADR 0006 mục 1: thêm trường là tương thích). */
public final class EnvelopeCodec {

  private final JsonMapper mapper;

  public EnvelopeCodec() {
    this(JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build());
  }

  public EnvelopeCodec(JsonMapper mapper) {
    this.mapper = mapper;
  }

  public String write(Envelope envelope) {
    try {
      return mapper.writeValueAsString(envelope);
    } catch (JacksonException e) {
      throw new IllegalStateException("Cannot serialize envelope " + envelope.messageId(), e);
    }
  }

  public Envelope read(String json) {
    Envelope envelope;
    try {
      envelope = mapper.readValue(json, Envelope.class);
    } catch (JacksonException e) {
      throw new MalformedMessageException("Not a valid envelope", e);
    }
    if (envelope == null || envelope.messageId() == null || isBlank(envelope.type()) || isBlank(envelope.key())
        || envelope.payload() == null || envelope.payload().isNull()) {
      throw new MalformedMessageException("Envelope is missing messageId, type, key or payload");
    }
    return envelope;
  }

  public JsonNode toTree(Object payload) {
    return mapper.valueToTree(payload);
  }

  public <T> T payload(Envelope envelope, Class<T> type) {
    try {
      return mapper.treeToValue(envelope.payload(), type);
    } catch (JacksonException e) {
      throw new MalformedMessageException("Payload of " + envelope.type() + " does not match " + type.getSimpleName(), e);
    }
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
```

- [ ] **Step 6: Test codec** (thuần, không cần Docker):

Tạo `libs/messaging/src/test/java/dev/ticketpool/messaging/EnvelopeCodecTest.java`:

```java
package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EnvelopeCodecTest {

  private final EnvelopeCodec codec = new EnvelopeCodec();

  record Sample(String name, int count) {}

  @Test
  void roundTripKeepsEveryField() {
    UUID id = UUID.randomUUID();
    Envelope in = new Envelope(id, "HoldSeats", "b-1", Instant.parse("2026-12-20T10:00:00Z"), "abc", codec.toTree(new Sample("x", 2)));

    String json = codec.write(in);
    Envelope out = codec.read(json);

    assertThat(out.messageId()).isEqualTo(id);
    assertThat(out.type()).isEqualTo("HoldSeats");
    assertThat(out.key()).isEqualTo("b-1");
    assertThat(out.occurredAt()).isEqualTo(Instant.parse("2026-12-20T10:00:00Z"));
    assertThat(out.traceId()).isEqualTo("abc");
    assertThat(codec.payload(out, Sample.class)).isEqualTo(new Sample("x", 2));
    assertThat(json).contains("\"occurredAt\":\"2026-12-20T10:00:00Z\"");
  }

  @Test
  void unknownEnvelopeAndPayloadFieldsAreIgnored() {
    String json = """
        {"messageId":"%s","type":"T","key":"k","occurredAt":"2026-12-20T10:00:00Z","traceId":null,"extra":1,
         "payload":{"name":"x","count":3,"future":true}}
        """.formatted(UUID.randomUUID());

    Envelope env = codec.read(json);

    assertThat(codec.payload(env, Sample.class)).isEqualTo(new Sample("x", 3));
  }

  @Test
  void malformedInputIsReportedAsMalformedMessage() {
    assertThatThrownBy(() -> codec.read("not json")).isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> codec.read("{\"type\":\"T\"}")).isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> codec.read("{\"messageId\":\"" + UUID.randomUUID() + "\",\"type\":\"T\",\"key\":\"k\"}"))
        .isInstanceOf(MalformedMessageException.class);
  }

  @Test
  void payloadOfTheWrongShapeIsMalformed() {
    Envelope env = new Envelope(UUID.randomUUID(), "T", "k", Instant.now(), null, codec.toTree(Map.of("count", "not-a-number")));

    assertThatThrownBy(() -> codec.payload(env, Sample.class)).isInstanceOf(MalformedMessageException.class);
  }
}
```

- [ ] **Step 7: Dockerfile.** Ba Dockerfile Maven đều thêm một dòng ngay sau `COPY pom.xml .`:

```dockerfile
COPY libs/messaging/pom.xml libs/messaging/pom.xml
```

Riêng `services/seat-inventory/Dockerfile` (phụ thuộc thư viện nên cần cả mã nguồn) thêm `COPY libs/messaging libs/messaging` ngay trước `COPY services/seat-inventory services/seat-inventory`. Kết quả đầu file:

```dockerfile
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY libs/messaging/pom.xml libs/messaging/pom.xml
COPY services/gateway/pom.xml services/gateway/pom.xml
COPY services/event-catalog/pom.xml services/event-catalog/pom.xml
COPY services/seat-inventory/pom.xml services/seat-inventory/pom.xml
COPY libs/messaging libs/messaging
COPY services/seat-inventory services/seat-inventory
RUN mvn -q -B -pl services/seat-inventory -am package -DskipTests
```

- [ ] **Step 8: Workflow.** Ba workflow Maven thêm `'libs/**'` vào cả hai danh sách `paths:` (push và pull_request), ngay sau mục `services/<tên>/**`; ví dụ seat-inventory:

```yaml
    paths: ['services/seat-inventory/**', 'libs/**', 'pacts/**', 'pom.xml', '.github/workflows/seat-inventory.yml']
```

`web.yml` và `secrets.yml` không build Maven nên **không** thêm.

- [ ] **Step 9: Chạy test thư viện, rồi build image gateway** (kiểm `COPY` đủ; bỏ dòng `COPY libs/messaging/pom.xml` thì lệnh này hỏng, đã đo):

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl libs/messaging test
```

```bash
docker build -q -f services/gateway/Dockerfile -t ticketpool/gateway:probe-4a . && docker rmi ticketpool/gateway:probe-4a
```

Mong đợi: `Tests run: 4` (EnvelopeCodecTest), `BUILD SUCCESS`; `docker build` in ra `sha256:...`.
- [ ] **Step 10: Commit** (`graphify update .` trước):

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "feat(messaging): add libs/messaging module with envelope codec and packaging

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 3: OutboxWriter và Inbox (TDD)

**Files:** Create `libs/messaging/src/main/java/dev/ticketpool/messaging/OutboxWriter.java`, `libs/messaging/src/main/java/dev/ticketpool/messaging/Inbox.java`, `libs/messaging/src/test/java/dev/ticketpool/messaging/TestInfra.java`, `libs/messaging/src/test/java/dev/ticketpool/messaging/OutboxWriterTest.java`, `libs/messaging/src/test/java/dev/ticketpool/messaging/InboxTest.java`

- [ ] **Step 1: Hạ tầng test.** Một Postgres và một Kafka thật cho cả JVM test của thư viện, **cùng image Kafka với Compose** (`apache/kafka:3.9.1`; 3.9.0 không khởi động dưới `KafkaContainer` 2.0.5) và `KAFKA_AUTO_CREATE_TOPICS_ENABLE=false` như Compose:

Tạo `libs/messaging/src/test/java/dev/ticketpool/messaging/TestInfra.java`:

```java
package dev.ticketpool.messaging;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Postgres và Kafka thật, một lần cho cả JVM test. Không mock DB, không embedded Kafka. */
final class TestInfra {

  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");
  static final KafkaContainer KAFKA =
      new KafkaContainer("apache/kafka:3.9.1").withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");
  static final HikariDataSource DATA_SOURCE;
  static final JdbcClient JDBC;
  static final TransactionTemplate TX;

  static {
    POSTGRES.start();
    KAFKA.start();
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(POSTGRES.getJdbcUrl());
    config.setUsername(POSTGRES.getUsername());
    config.setPassword(POSTGRES.getPassword());
    config.setMaximumPoolSize(10);
    DATA_SOURCE = new HikariDataSource(config);
    JDBC = JdbcClient.create(DATA_SOURCE);
    TX = new TransactionTemplate(new DataSourceTransactionManager(DATA_SOURCE));
    try (var in = TestInfra.class.getResourceAsStream("/dev/ticketpool/messaging/schema.sql")) {
      JdbcClient.create(DATA_SOURCE).sql(new String(in.readAllBytes())).update();
    } catch (java.io.IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private TestInfra() {}

  static DataSource dataSource() {
    return DATA_SOURCE;
  }

  static void resetTables() {
    JDBC.sql("truncate table outbox, processed_messages").update();
  }

  static String newTopic(int partitions) {
    String name = "t-" + UUID.randomUUID();
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", KAFKA.getBootstrapServers()))) {
      admin.createTopics(List.of(new NewTopic(name, partitions, (short) 1))).all().get();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    return name;
  }

  static KafkaTemplate<String, String> newTemplate() {
    return newTemplate(true);
  }

  static KafkaTemplate<String, String> newTemplate(boolean idempotent) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", KAFKA.getBootstrapServers());
    props.put("enable.idempotence", idempotent);
    props.put("acks", idempotent ? "all" : "1");
    props.put("max.block.ms", 3000);
    props.put("request.timeout.ms", 3000);
    props.put("delivery.timeout.ms", 6000);
    props.put("key.serializer", StringSerializer.class.getName());
    props.put("value.serializer", StringSerializer.class.getName());
    return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props));
  }

  /** Đọc từ đầu topic: chờ đến khi có ít nhất atLeast bản ghi, rồi đọc thêm quiet để bắt bản trùng. */
  static List<ConsumerRecord<String, String>> consume(String topic, int atLeast, Duration quiet) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", KAFKA.getBootstrapServers());
    props.put("group.id", "test-" + UUID.randomUUID());
    props.put("auto.offset.reset", "earliest");
    props.put("enable.auto.commit", false);
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());
    List<ConsumerRecord<String, String>> out = new ArrayList<>();
    try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
      consumer.subscribe(List.of(topic));
      long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
      while (out.size() < atLeast && System.nanoTime() < deadline) {
        consumer.poll(Duration.ofMillis(200)).forEach(out::add);
      }
      long quietEnd = System.nanoTime() + quiet.toNanos();
      while (System.nanoTime() < quietEnd) {
        consumer.poll(Duration.ofMillis(200)).forEach(out::add);
      }
    }
    return out;
  }
}
```

- [ ] **Step 2: Viết test trước** (chưa có lớp nên chưa biên dịch được):

Tạo `libs/messaging/src/test/java/dev/ticketpool/messaging/OutboxWriterTest.java`:

```java
package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OutboxWriterTest {

  private final EnvelopeCodec codec = new EnvelopeCodec();
  private final OutboxWriter writer = new OutboxWriter(TestInfra.JDBC, codec, Clock.systemUTC());

  @BeforeEach
  void clean() {
    TestInfra.resetTables();
  }

  private int outboxRows() {
    return TestInfra.JDBC.sql("select count(*) from outbox").query(Integer.class).single();
  }

  @Test
  void committedWriteStoresTheFullEnvelope() {
    UUID id = TestInfra.TX.execute(s -> writer.write("topic-a", "SeatsHeld", "b-1", Map.of("n", 1), "trace-1"));

    String json = TestInfra.JDBC.sql("select envelope::text from outbox where message_id = :id").param("id", id)
        .query(String.class).single();
    Envelope env = codec.read(json);
    assertThat(env.messageId()).isEqualTo(id);
    assertThat(env.type()).isEqualTo("SeatsHeld");
    assertThat(env.key()).isEqualTo("b-1");
    assertThat(env.traceId()).isEqualTo("trace-1");
    assertThat(env.payload().get("n").asInt()).isEqualTo(1);
    assertThat(TestInfra.JDBC.sql("select topic from outbox").query(String.class).single()).isEqualTo("topic-a");
    assertThat(TestInfra.JDBC.sql("select sent_at is null from outbox").query(Boolean.class).single()).isTrue();
  }

  @Test
  void rolledBackTransactionLeavesNoMessage() {
    assertThatThrownBy(() -> TestInfra.TX.executeWithoutResult(s -> {
      writer.write("topic-a", "SeatsHeld", "b-1", Map.of("n", 1), null);
      throw new IllegalStateException("business step failed after the write");
    })).isInstanceOf(IllegalStateException.class);

    assertThat(outboxRows()).isZero();
  }

  @Test
  void writeOutsideATransactionIsRefused() {
    assertThatThrownBy(() -> writer.write("topic-a", "SeatsHeld", "b-1", Map.of(), null))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("transaction");
    assertThat(outboxRows()).isZero();
  }
}
```

Tạo `libs/messaging/src/test/java/dev/ticketpool/messaging/InboxTest.java`:

```java
package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InboxTest {

  private final Inbox inbox = new Inbox(TestInfra.JDBC);

  @BeforeEach
  void clean() {
    TestInfra.resetTables();
  }

  @Test
  void secondDeliveryOfTheSameMessageIsRecognised() {
    UUID id = UUID.randomUUID();

    boolean first = TestInfra.TX.execute(s -> inbox.firstDelivery(id, "c"));
    boolean second = TestInfra.TX.execute(s -> inbox.firstDelivery(id, "c"));

    assertThat(first).isTrue();
    assertThat(second).isFalse();
  }

  @Test
  void theSameMessageIsNewForAnotherConsumer() {
    UUID id = UUID.randomUUID();

    assertThat(deliver(id, "c1")).isTrue();
    assertThat(deliver(id, "c2")).isTrue();
  }

  @Test
  void rollbackForgetsTheMessageSoARedeliveryIsProcessed() {
    UUID id = UUID.randomUUID();

    assertThatThrownBy(() -> TestInfra.TX.executeWithoutResult(s -> {
      assertThat(inbox.firstDelivery(id, "c")).isTrue();
      throw new IllegalStateException("handling failed");
    })).isInstanceOf(IllegalStateException.class);

    assertThat(deliver(id, "c")).isTrue();
  }

  @Test
  void concurrentDuplicateWaitsForTheFirstAndThenSeesItAsDuplicate() throws Exception {
    UUID id = UUID.randomUUID();
    CountDownLatch firstInserted = new CountDownLatch(1);

    CompletableFuture<Boolean> first = CompletableFuture.supplyAsync(() -> TestInfra.TX.execute(s -> {
      boolean r = inbox.firstDelivery(id, "c");
      firstInserted.countDown();
      sleep(600);
      return r;
    }));
    assertThat(firstInserted.await(10, TimeUnit.SECONDS)).isTrue();
    CompletableFuture<Boolean> second = CompletableFuture.supplyAsync(() -> TestInfra.TX.execute(s -> inbox.firstDelivery(id, "c")));

    assertThat(first.get(10, TimeUnit.SECONDS)).isTrue();
    assertThat(second.get(10, TimeUnit.SECONDS)).isFalse();
  }

  @Test
  void usingTheInboxOutsideATransactionIsRefused() {
    assertThatThrownBy(() -> inbox.firstDelivery(UUID.randomUUID(), "c")).isInstanceOf(IllegalStateException.class);
  }

  private boolean deliver(UUID id, String consumer) {
    return Boolean.TRUE.equals(TestInfra.TX.execute(s -> inbox.firstDelivery(id, consumer)));
  }

  private static void sleep(long ms) {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
```

- [ ] **Step 3: Hiện thực.**

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/OutboxWriter.java`:

```java
package dev.ticketpool.messaging;

import java.time.Clock;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Ghi thông điệp vào bảng outbox trong CÙNG transaction với thay đổi nghiệp vụ của bên gọi. */
public class OutboxWriter {

  private final JdbcClient jdbc;
  private final EnvelopeCodec codec;
  private final Clock clock;

  public OutboxWriter(JdbcClient jdbc, EnvelopeCodec codec, Clock clock) {
    this.jdbc = jdbc;
    this.codec = codec;
    this.clock = clock;
  }

  /** Trả messageId. Ném IllegalStateException nếu không có transaction đang chạy. */
  public UUID write(String topic, String type, String key, Object payload, String traceId) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("OutboxWriter.write must run inside the caller's transaction");
    }
    Envelope envelope = new Envelope(UUID.randomUUID(), type, key, clock.instant(), traceId, codec.toTree(payload));
    jdbc.sql("""
        insert into outbox (message_id, topic, message_key, type, envelope)
        values (:messageId, :topic, :key, :type, cast(:envelope as jsonb))
        """)
        .param("messageId", envelope.messageId())
        .param("topic", topic)
        .param("key", key)
        .param("type", type)
        .param("envelope", codec.write(envelope))
        .update();
    return envelope.messageId();
  }
}
```

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/Inbox.java`:

```java
package dev.ticketpool.messaging;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Khử trùng phía consumer: ghi messageId trong CÙNG transaction với xử lý (bảng processed_messages). */
public class Inbox {

  private final JdbcClient jdbc;

  public Inbox(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** true nếu đây là lần giao đầu tiên (đã ghi nhận); false nếu đã xử lý trước đó. */
  public boolean firstDelivery(UUID messageId, String consumer) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("Inbox.firstDelivery must run inside the handler's transaction");
    }
    int inserted = jdbc.sql("""
        insert into processed_messages (message_id, consumer) values (:messageId, :consumer)
        on conflict do nothing
        """)
        .param("messageId", messageId)
        .param("consumer", consumer)
        .update();
    return inserted == 1;
  }
}
```

- [ ] **Step 4: Chạy:**

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl libs/messaging test
```

Mong đợi: `Tests run: 12` (4 + 3 + 5), `BUILD SUCCESS`. (Đã đo: lần biên dịch đầu của `InboxTest` báo `reference to assertThat is ambiguous` với `TX.execute(lambda)`; mã trên đã dùng hàm `deliver` để tránh.)
- [ ] **Step 5: Răng.** `rolledBackTransactionLeavesNoMessage` chứng minh outbox cùng transaction; `writeOutsideATransactionIsRefused` chứng minh không ghi ngoài transaction; `concurrentDuplicateWaitsForTheFirstAndThenSeesItAsDuplicate` chứng minh khử trùng khi hai bản trùng đến đồng thời. Kiểm răng: tạm sửa `Inbox.firstDelivery` thành luôn `return true`; `secondDeliveryOfTheSameMessageIsRecognised` và `concurrentDuplicate...` phải đỏ. Hoàn tác. (Chưa chạy khi lập kế hoạch: nếu hai test đó **không** đỏ, báo cáo và sửa test.)
- [ ] **Step 6: Commit:**

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "feat(messaging): add transactional outbox writer and inbox

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 4: Relay: một relay mỗi service, thứ tự, ack (TDD)

Lệch có chủ ý khỏi spec 4.5 (SKIP LOCKED theo lô): xem ADR 0006 mục 6. Mỗi lô là một transaction mở đầu bằng `pg_try_advisory_xact_lock(7411001)` (mức transaction vì Hikari tái dùng kết nối; khóa session sẽ rò sang request khác), bỏ qua nhịp nếu không lấy được; đọc `ORDER BY id`; gửi **từng** bản ghi và chờ ack; đánh dấu `sent_at` **chỉ** những id đã ack, dừng ở lỗi đầu tiên. Đánh dấu bằng `id in (...)` chứ **không** `id <= max`: id có thể commit không theo thứ tự (sequence cấp lúc INSERT), `id <= max` sẽ đánh dấu nhầm hàng chưa gửi.

**Files:** Create `libs/messaging/src/main/java/dev/ticketpool/messaging/OutboxPublisher.java`, `KafkaOutboxPublisher.java`, `OutboxRelay.java`, `OutboxRelayLoop.java`, `MessagingConfiguration.java`, `libs/messaging/src/test/java/dev/ticketpool/messaging/KafkaOutboxPublisherTest.java`, `OutboxRelayTest.java`

- [ ] **Step 1: Test trước:**

Tạo `libs/messaging/src/test/java/dev/ticketpool/messaging/KafkaOutboxPublisherTest.java`:

```java
package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class KafkaOutboxPublisherTest {

  @Test
  void publishesToADeclaredTopicAndReturnsAfterTheAck() {
    String topic = TestInfra.newTopic(1);
    KafkaOutboxPublisher publisher = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5));

    publisher.publish(topic, "k", "v");

    var records = TestInfra.consume(topic, 1, Duration.ZERO);
    assertThat(records).hasSize(1);
    assertThat(records.get(0).key()).isEqualTo("k");
    assertThat(records.get(0).value()).isEqualTo("v");
  }

  @Test
  void refusesATopicThatWasNeverDeclared() {
    KafkaOutboxPublisher publisher = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(8));

    assertThatThrownBy(() -> publisher.publish("never-declared-" + System.nanoTime(), "k", "v"))
        .isInstanceOf(OutboxPublisher.PublishFailedException.class);
  }

  @Test
  void refusesAProducerThatIsNotIdempotent() {
    assertThatThrownBy(() -> new KafkaOutboxPublisher(TestInfra.newTemplate(false), Duration.ofSeconds(5)))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("idempotence");
  }
}
```

Tạo `libs/messaging/src/test/java/dev/ticketpool/messaging/OutboxRelayTest.java`:

```java
package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OutboxRelayTest {

  private final EnvelopeCodec codec = new EnvelopeCodec();
  private final OutboxWriter writer = new OutboxWriter(TestInfra.JDBC, codec, Clock.systemUTC());

  /** Ghi sẵn trong bộ nhớ, có thể làm hỏng lần gửi thứ failAt (đếm từ 1). */
  private static final class Recording implements OutboxPublisher {
    final List<String> values = new ArrayList<>();
    final int failAt;

    Recording(int failAt) {
      this.failAt = failAt;
    }

    @Override
    public void publish(String topic, String key, String value) {
      if (values.size() + 1 == failAt) {
        throw new PublishFailedException("broker down", new RuntimeException());
      }
      values.add(value);
    }
  }

  @BeforeEach
  void clean() {
    TestInfra.resetTables();
  }

  private void write(String topic, String key, int n) {
    TestInfra.TX.executeWithoutResult(s -> writer.write(topic, "Evt", key, Map.of("n", n), null));
  }

  private OutboxRelay relay(OutboxPublisher publisher, int batch) {
    return new OutboxRelay(TestInfra.JDBC, TestInfra.TX, publisher, batch);
  }

  private int unsent() {
    return TestInfra.JDBC.sql("select count(*) from outbox where sent_at is null").query(Integer.class).single();
  }

  private int payloadN(String value) {
    return codec.read(value).payload().get("n").asInt();
  }

  @Test
  void publishesInIdOrderAndMarksRowsSent() {
    for (int i = 1; i <= 5; i++) {
      write("t", "k", i);
    }
    Recording publisher = new Recording(0);

    int sent = relay(publisher, 100).relayOnce();

    assertThat(sent).isEqualTo(5);
    assertThat(publisher.values.stream().map(this::payloadN)).containsExactly(1, 2, 3, 4, 5);
    assertThat(unsent()).isZero();
    assertThat(relay(publisher, 100).relayOnce()).isZero();
  }

  @Test
  void stopsAtTheFirstFailureAndMarksOnlyWhatWasAcked() {
    for (int i = 1; i <= 5; i++) {
      write("t", "k", i);
    }
    Recording failing = new Recording(3);

    int sent = relay(failing, 100).relayOnce();

    assertThat(sent).isEqualTo(2);
    assertThat(failing.values.stream().map(this::payloadN)).containsExactly(1, 2);
    assertThat(unsent()).isEqualTo(3);

    Recording healthy = new Recording(0);
    assertThat(relay(healthy, 100).relayOnce()).isEqualTo(3);
    assertThat(healthy.values.stream().map(this::payloadN)).containsExactly(3, 4, 5);
  }

  @Test
  void skipsTheTickWhileAnotherSessionHoldsTheAdvisoryLock() throws Exception {
    write("t", "k", 1);
    Recording publisher = new Recording(0);
    try (Connection other = TestInfra.dataSource().getConnection()) {
      other.setAutoCommit(false);
      try (var st = other.createStatement()) {
        st.execute("select pg_advisory_xact_lock(" + OutboxRelay.LOCK_KEY + ")");
      }

      assertThat(relay(publisher, 100).relayOnce()).isZero();
      assertThat(publisher.values).isEmpty();
      other.commit();
    }

    assertThat(relay(publisher, 100).relayOnce()).isEqualTo(1);
  }

  @Test
  void rowsCommittedBeforeACrashAreSentAfterTheRelayRestarts() {
    String topic = TestInfra.newTopic(1);
    for (int i = 1; i <= 10; i++) {
      write(topic, "k", i);
    }
    assertThat(unsent()).isEqualTo(10);

    OutboxPublisher publisher = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5));
    OutboxRelayLoop restarted = new OutboxRelayLoop(relay(publisher, 100), Duration.ofMillis(50));
    restarted.start();
    try {
      Awaitility.await().atMost(Duration.ofSeconds(20)).until(() -> unsent() == 0);
    } finally {
      restarted.stop();
    }

    List<ConsumerRecord<String, String>> records = TestInfra.consume(topic, 10, Duration.ofSeconds(1));
    assertThat(records.stream().map(r -> payloadN(r.value()))).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9, 10);
  }

  @Test
  void aLostAckCausesAResendWithTheSameMessageId() {
    String topic = TestInfra.newTopic(1);
    for (int i = 1; i <= 3; i++) {
      write(topic, "k", i);
    }
    OutboxPublisher real = new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5));
    AtomicInteger calls = new AtomicInteger();
    OutboxPublisher losesTheAckOnce = (t, k, v) -> {
      real.publish(t, k, v);
      if (calls.incrementAndGet() == 2) {
        throw new OutboxPublisher.PublishFailedException("ack lost after the broker stored the record", new RuntimeException());
      }
    };

    assertThat(relay(losesTheAckOnce, 100).relayOnce()).isEqualTo(1);
    assertThat(relay(losesTheAckOnce, 100).relayOnce()).isEqualTo(2);

    List<ConsumerRecord<String, String>> records = TestInfra.consume(topic, 4, Duration.ofSeconds(1));
    List<UUID> ids = records.stream().map(r -> codec.read(r.value()).messageId()).toList();
    assertThat(ids).hasSize(4);
    assertThat(new HashSet<>(ids)).hasSize(3);
    assertThat(unsent()).isZero();
  }

  @Test
  void twoRelaysRacingPublishEveryMessageExactlyOnceAndKeepPerKeyOrder() {
    String topic = TestInfra.newTopic(3);
    int keys = 5;
    int perKey = 30;
    for (int n = 1; n <= perKey; n++) {
      for (int k = 0; k < keys; k++) {
        write(topic, "key-" + k, n);
      }
    }
    OutboxRelay a = relay(new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5)), 20);
    OutboxRelay b = relay(new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5)), 20);

    CompletableFuture<Void> ra = CompletableFuture.runAsync(() -> drain(a));
    CompletableFuture<Void> rb = CompletableFuture.runAsync(() -> drain(b));
    CompletableFuture.allOf(ra, rb).join();

    List<ConsumerRecord<String, String>> records = TestInfra.consume(topic, keys * perKey, Duration.ofSeconds(2));
    Set<UUID> ids = new HashSet<>();
    Map<String, Integer> lastSeen = new HashMap<>();
    for (ConsumerRecord<String, String> r : records) {
      ids.add(codec.read(r.value()).messageId());
      int n = payloadN(r.value());
      assertThat(n).as("per-key order for " + r.key()).isGreaterThan(lastSeen.getOrDefault(r.key(), 0));
      lastSeen.put(r.key(), n);
    }
    assertThat(records).hasSize(keys * perKey);
    assertThat(ids).hasSize(keys * perKey);
  }

  private void drain(OutboxRelay relay) {
    long deadline = System.nanoTime() + Duration.ofSeconds(60).toNanos();
    while (unsent() > 0 && System.nanoTime() < deadline) {
      relay.relayOnce();
    }
  }
}
```

- [ ] **Step 2: Hiện thực.** `KafkaOutboxPublisher` từ chối khởi động nếu producer không idempotent hoặc `acks` khác `all` (biến quy tắc thành kiểm tra tất định thay vì một dòng trong tài liệu). `KafkaTemplate.send` có thể ném `KafkaException` **đồng bộ** (đã đo khi topic chưa khai báo: `Send failed` sau `max.block.ms`), nên mọi `RuntimeException` đều được gói thành `PublishFailedException`.

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/OutboxPublisher.java`:

```java
package dev.ticketpool.messaging;

/** Gửi một bản ghi và CHỈ trả về khi broker đã ack. Ném PublishFailedException nếu không. */
@FunctionalInterface
public interface OutboxPublisher {

  void publish(String topic, String key, String value);

  class PublishFailedException extends RuntimeException {
    public PublishFailedException(String message, Throwable cause) {
      super(message, cause);
    }
  }
}
```

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/KafkaOutboxPublisher.java`:

```java
package dev.ticketpool.messaging;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.kafka.core.KafkaTemplate;

/** Gửi đồng bộ qua KafkaTemplate. Từ chối khởi động nếu producer không idempotent hoặc acks khác all. */
public class KafkaOutboxPublisher implements OutboxPublisher {

  private final KafkaTemplate<String, String> kafka;
  private final Duration ackTimeout;

  public KafkaOutboxPublisher(KafkaTemplate<String, String> kafka, Duration ackTimeout) {
    Map<String, Object> config = kafka.getProducerFactory().getConfigurationProperties();
    if (!"true".equals(String.valueOf(config.get("enable.idempotence")))) {
      throw new IllegalStateException("Outbox relay needs enable.idempotence=true, got " + config.get("enable.idempotence"));
    }
    String acks = String.valueOf(config.get("acks"));
    if (!acks.equals("all") && !acks.equals("-1")) {
      throw new IllegalStateException("Outbox relay needs acks=all, got " + acks);
    }
    this.kafka = kafka;
    this.ackTimeout = ackTimeout;
  }

  @Override
  public void publish(String topic, String key, String value) {
    try {
      kafka.send(topic, key, value).get(ackTimeout.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new PublishFailedException("Interrupted while publishing to " + topic, e);
    } catch (ExecutionException | TimeoutException | RuntimeException e) {
      throw new PublishFailedException("Broker did not ack " + topic + "/" + key, e);
    }
  }
}
```

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/OutboxRelay.java`:

```java
package dev.ticketpool.messaging;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Đúng MỘT relay hoạt động mỗi service: mỗi lô là một transaction mở đầu bằng advisory lock mức transaction.
 * Gửi tuần tự theo id, chờ ack từng bản ghi, đánh dấu đã gửi những bản ghi được ack trước lỗi đầu tiên.
 */
public class OutboxRelay {

  /** Hằng số khóa advisory; mỗi service có database riêng nên cùng giá trị không va nhau. */
  public static final long LOCK_KEY = 7_411_001L;

  private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

  private record Row(long id, String topic, String key, String envelope) {}

  private final JdbcClient jdbc;
  private final TransactionTemplate tx;
  private final OutboxPublisher publisher;
  private final int batchSize;

  public OutboxRelay(JdbcClient jdbc, TransactionTemplate tx, OutboxPublisher publisher, int batchSize) {
    this.jdbc = jdbc;
    this.tx = tx;
    this.publisher = publisher;
    this.batchSize = batchSize;
  }

  /** Số bản ghi đã gửi và đánh dấu trong nhịp này; 0 nếu không có gì hoặc relay khác đang giữ khóa. */
  public int relayOnce() {
    Integer sent = tx.execute(status -> {
      boolean locked = jdbc.sql("select pg_try_advisory_xact_lock(:key)").param("key", LOCK_KEY)
          .query(Boolean.class).single();
      if (!locked) {
        return 0;
      }
      List<Row> rows = jdbc.sql("""
          select id, topic, message_key, envelope::text as envelope
          from outbox where sent_at is null order by id limit :batch
          """)
          .param("batch", batchSize)
          .query((rs, i) -> new Row(rs.getLong("id"), rs.getString("topic"), rs.getString("message_key"), rs.getString("envelope")))
          .list();
      List<Long> acked = new ArrayList<>();
      for (Row row : rows) {
        try {
          publisher.publish(row.topic(), row.key(), row.envelope());
          acked.add(row.id());
        } catch (RuntimeException e) {
          log.warn("Outbox publish failed at id {} ({}); stopping this batch", row.id(), e.getMessage());
          break;
        }
      }
      if (!acked.isEmpty()) {
        jdbc.sql("update outbox set sent_at = now() where id in (:ids)").param("ids", acked).update();
      }
      return acked.size();
    });
    return sent == null ? 0 : sent;
  }
}
```

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/OutboxRelayLoop.java`:

```java
package dev.ticketpool.messaging;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.SmartLifecycle;

/** Vòng lặp nền gọi OutboxRelay; ngủ khi không có việc. start/stop được, để test mô phỏng chết và khởi động lại. */
public class OutboxRelayLoop implements SmartLifecycle {

  private static final Logger log = LoggerFactory.getLogger(OutboxRelayLoop.class);

  private final OutboxRelay relay;
  private final Duration idleDelay;
  private volatile Thread thread;

  public OutboxRelayLoop(OutboxRelay relay, Duration idleDelay) {
    this.relay = relay;
    this.idleDelay = idleDelay;
  }

  @Override
  public synchronized void start() {
    if (thread != null) {
      return;
    }
    thread = Thread.ofPlatform().name("outbox-relay").daemon().start(this::run);
  }

  @Override
  public synchronized void stop() {
    Thread t = thread;
    if (t == null) {
      return;
    }
    thread = null;
    t.interrupt();
    try {
      t.join(10_000);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }

  @Override
  public boolean isRunning() {
    return thread != null;
  }

  private void run() {
    while (!Thread.currentThread().isInterrupted()) {
      try {
        if (relay.relayOnce() == 0) {
          Thread.sleep(idleDelay.toMillis());
        }
      } catch (InterruptedException e) {
        return;
      } catch (RuntimeException e) {
        log.warn("Outbox relay tick failed: {}", e.toString());
        try {
          Thread.sleep(idleDelay.toMillis());
        } catch (InterruptedException ie) {
          return;
        }
      }
    }
  }
}
```

`MessagingConfiguration` là chỗ service nạp bằng `@Import`; nó cần sẵn `JdbcClient`, `KafkaTemplate<String,String>` và `PlatformTransactionManager` (Boot cung cấp). **Chưa có test nào nạp lớp này riêng**: nó được chạy lần đầu trong Task 5.

Tạo `libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java`:

```java
package dev.ticketpool.messaging;

import java.time.Clock;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Service nạp bằng @Import(MessagingConfiguration.class). Cần sẵn JdbcClient, KafkaTemplate<String,String>, PlatformTransactionManager. */
@Configuration(proxyBeanMethods = false)
public class MessagingConfiguration {

  @Bean
  EnvelopeCodec envelopeCodec() {
    return new EnvelopeCodec();
  }

  @Bean
  OutboxWriter outboxWriter(JdbcClient jdbc, EnvelopeCodec codec) {
    return new OutboxWriter(jdbc, codec, Clock.systemUTC());
  }

  @Bean
  Inbox inbox(JdbcClient jdbc) {
    return new Inbox(jdbc);
  }

  @Bean
  OutboxPublisher outboxPublisher(KafkaTemplate<String, String> kafka, @Value("${messaging.relay.ack-timeout:5s}") Duration ackTimeout) {
    return new KafkaOutboxPublisher(kafka, ackTimeout);
  }

  @Bean
  OutboxRelay outboxRelay(JdbcClient jdbc, PlatformTransactionManager tm, OutboxPublisher publisher,
      @Value("${messaging.relay.batch-size:100}") int batchSize) {
    return new OutboxRelay(jdbc, new TransactionTemplate(tm), publisher, batchSize);
  }

  @Bean
  OutboxRelayLoop outboxRelayLoop(OutboxRelay relay, @Value("${messaging.relay.poll-interval:300ms}") Duration pollInterval) {
    return new OutboxRelayLoop(relay, pollInterval);
  }
}
```

- [ ] **Step 3: Chạy:**

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl libs/messaging test
```

Mong đợi: `Tests run: 21` (4 + 3 + 5 + 3 + 6), `BUILD SUCCESS`.
- [ ] **Step 4: Răng, làm từng đột biến một, hoàn tác sau mỗi lần, báo kết quả thật:**
  1. Trong `OutboxRelay.relayOnce` thay dòng lấy khóa bằng `boolean locked = true;`. Đã đo: **2 test đỏ** (`skipsTheTickWhileAnotherSessionHoldsTheAdvisoryLock`, `twoRelaysRacingPublishEveryMessageExactlyOnceAndKeepPerKeyOrder` với thông báo `per-key order for key-2`).
  2. Bỏ `order by id` khỏi câu SELECT. Đã đo: **0 test đỏ**. Heap Postgres trả hàng theo thứ tự chèn nên không có test nào bắt được; **không** được trích bộ test này làm bằng chứng cho `ORDER BY id`. Giữ nó như phòng thủ và ghi nhận trong ADR 0007 (cùng kiểu với `ORDER BY` của giai đoạn 3 ở ADR 0005).
  3. Đổi `id in (:ids)` thành `id <= :last`: test hiện tại **không** bắt được (suy luận, chưa đo; cần id commit không theo thứ tự); nếu muốn chứng minh, thêm test chèn hàng id thấp trong transaction chưa commit (hai kết nối), chạy `relayOnce`, rồi commit và kiểm hàng thấp vẫn chưa `sent`. Không bắt buộc ở 4a; ghi vào ADR 0007 như một lỗ hổng test đã biết.
- [ ] **Step 5: Commit:**

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "feat(messaging): add single-active outbox relay with advisory lock and ordered acked publishing

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 5: seat-inventory nối vào thư viện: hạ tầng, cổng sự kiện ghế, facts

Mục tiêu: seat-inventory phụ thuộc `libs/messaging` và Kafka; `HoldService` phát fact (`SeatsHeld`, `SeatsSold`, `SeatsReleased`) vào outbox **trong savepoint của chính thao tác** (fact và thay đổi ghế cùng sống hoặc cùng chết); ranh giới package được ArchUnit ép. Chưa có handler: test của fact đi cùng handler ở Task 6 (cùng transaction).

**Files:** Modify `services/seat-inventory/pom.xml`, `services/seat-inventory/src/main/resources/application.yaml`, `services/seat-inventory/src/main/java/dev/ticketpool/inventory/app/HoldService.java`, `services/seat-inventory/src/main/java/dev/ticketpool/inventory/persistence/SeatRepository.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/InventoryIntegrationTest.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/TestcontainersConfig.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/ArchitectureTest.java`; Create `services/seat-inventory/src/main/java/dev/ticketpool/inventory/app/SeatEventPublisher.java`, `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/SeatMessages.java`, `OutboxSeatEventPublisher.java`, `SeatTopicsConfig.java`, `services/seat-inventory/src/main/java/dev/ticketpool/inventory/config/MessagingWiring.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/KafkaTestSupport.java`, `MessagingSchemaDriftTest.java`

- [ ] **Step 1: Test trước (đỏ).** Ba luật ArchUnit mới, thêm vào cuối `ArchitectureTest` (trước dấu `}` cuối). Chỉ `messagingUsesAppOnly` đỏ ở bước này, vì package `..inventory.messaging..` chưa tồn tại (`that` rỗng, điều ADR 0005 đã gặp với `web`); hai luật kia xanh ngay vì chưa lớp nào vi phạm, và chúng chỉ có răng khi có vi phạm (Step 9):

```java

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary = noClasses()
      .that().resideOutsideOfPackages("..inventory.messaging..", "..inventory.config..")
      .should().dependOnClassesThat().resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..", "dev.ticketpool.messaging..");

  @ArchTest
  static final ArchRule appDoesNotKnowAboutMessaging = noClasses()
      .that().resideInAPackage("..inventory.app..")
      .should().dependOnClassesThat().resideInAPackage("..inventory.messaging..");

  @ArchTest
  static final ArchRule messagingUsesAppOnly = noClasses()
      .that().resideInAPackage("..inventory.messaging..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "..inventory.persistence..", "..inventory.web..", "..inventory.client..", "..inventory.jooq..");
```

và test lệch schema (migration của service phải khớp DDL tham chiếu của thư viện; đây là cách "mỗi service tự sở hữu bảng" vẫn không trôi khỏi tài liệu):

Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/MessagingSchemaDriftTest.java`:

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Autowired;

/** Migration của service phải khớp DDL tham chiếu trong libs/messaging (cột, kiểu, nullable). */
class MessagingSchemaDriftTest extends InventoryIntegrationTest {

  @Autowired PlatformTransactionManager tm;

  private List<Map<String, Object>> columns(String schema) {
    return jdbc.queryForList("""
        select table_name, column_name, data_type, is_nullable, is_identity
        from information_schema.columns
        where table_schema = ? and table_name in ('outbox', 'processed_messages')
        order by table_name, ordinal_position
        """, schema);
  }

  @Test
  void serviceMigrationMatchesTheLibraryReferenceDdl() throws IOException {
    String ddl;
    try (var in = getClass().getResourceAsStream("/dev/ticketpool/messaging/schema.sql")) {
      ddl = new String(in.readAllBytes());
    }
    jdbc.execute("drop schema if exists libref cascade");
    jdbc.execute("create schema libref");
    new TransactionTemplate(tm).executeWithoutResult(status -> {
      jdbc.execute("set local search_path to libref");
      jdbc.execute(ddl);
    });

    assertThat(columns("libref")).isNotEmpty();
    assertThat(columns("public")).isEqualTo(columns("libref"));
    jdbc.execute("drop schema libref cascade");
  }
}
```

- [ ] **Step 2: Phụ thuộc.** Trong `services/seat-inventory/pom.xml`, đầu danh sách `<dependencies>`:

```xml
    <dependency><groupId>dev.ticketpool</groupId><artifactId>messaging</artifactId><version>${project.version}</version></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-kafka</artifactId></dependency>
```

và cạnh awaitility:

```xml
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-kafka</artifactId><scope>test</scope></dependency>
```

- [ ] **Step 3: Cấu hình** `application.yaml`. Thêm khối `kafka` dưới `spring` (cạnh `datasource`), khối `messaging` và `inventory.sweeper`. Bộ nhớ: dư địa của seat-inventory chỉ khoảng 41 MiB (đã đo 71,9 phần trăm của 512 MiB ở giai đoạn 3, mục tiêu dưới 80 phần trăm), nên `buffer.memory` của producer (mặc định 32 MiB) hạ xuống 4 MB, `fetch.max.bytes` 1 MiB, `max.partition.fetch.bytes` 256 KiB. Khoảng chặn `max.block.ms`/`request.timeout.ms`/`delivery.timeout.ms` giữ relay (đang giữ một transaction DB suốt thời gian chờ ack) khỏi treo khi broker chết:

```yaml
spring:
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    producer:
      acks: all
      buffer-memory: 4MB
      batch-size: 16KB
      properties:
        enable.idempotence: true
        linger.ms: 0
        max.block.ms: 5000
        request.timeout.ms: 5000
        delivery.timeout.ms: 10000
    consumer:
      group-id: seat-inventory
      auto-offset-reset: earliest
      enable-auto-commit: false
      max-poll-records: 20
      properties:
        fetch.max.bytes: 1048576
        max.partition.fetch.bytes: 262144
    listener:
      ack-mode: record
messaging:
  relay:
    batch-size: 100
    poll-interval: 300ms
    ack-timeout: 5s
inventory:
  sweeper:
    interval: PT5S
```

(`auto-offset-reset: earliest` là bắt buộc: group mới phải đọc lệnh gửi trước khi group tồn tại.) Phần còn lại của file giữ nguyên; khối `inventory:` chỉ thêm khóa `sweeper`.

- [ ] **Step 4: Cổng và hợp đồng thông điệp.**

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/app/SeatEventPublisher.java`:

```java
package dev.ticketpool.inventory.app;

import java.util.List;
import java.util.UUID;

/**
 * Cổng phát sự kiện ghế (ADR 0006 mục 3.3). Phải được gọi trong transaction đang chạy:
 * bản cài đặt ghi vào outbox cùng transaction với thay đổi ghế.
 */
public interface SeatEventPublisher {

  enum ReleaseReason { RELEASED, EXPIRED }

  void seatsHeld(UUID eventId, List<String> seats, long version);

  void seatsSold(UUID eventId, List<String> seats, long version);

  void seatsReleased(UUID eventId, List<String> seats, long version, ReleaseReason reason);
}
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/SeatMessages.java`:

```java
package dev.ticketpool.inventory.messaging;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Hợp đồng thông điệp của seat-inventory (ADR 0006 mục 3). Tên topic và type là chuỗi cố định, không đổi tùy tiện. */
public final class SeatMessages {

  public static final String COMMANDS = "seat-inventory.commands";
  public static final String REPLIES = "seat-inventory.replies";
  public static final String FACTS = "seat-inventory.facts";
  public static final String COMMANDS_DLT = COMMANDS + ".DLT";

  public static final String HOLD_SEATS = "HoldSeats";
  public static final String CONFIRM_SEATS = "ConfirmSeats";
  public static final String RELEASE_SEATS = "ReleaseSeats";

  public static final String SEATS_HELD = "SeatsHeld";
  public static final String SEATS_HOLD_FAILED = "SeatsHoldFailed";
  public static final String SEATS_CONFIRMED = "SeatsConfirmed";
  public static final String SEATS_CONFIRM_FAILED = "SeatsConfirmFailed";
  public static final String SEATS_RELEASED = "SeatsReleased";
  public static final String SEATS_RELEASE_FAILED = "SeatsReleaseFailed";

  public static final String SEATS_SOLD = "SeatsSold";

  private SeatMessages() {}

  public record HoldSeats(UUID bookingId, UUID eventId, String owner, List<String> seats) {}

  public record ConfirmSeats(UUID bookingId) {}

  public record ReleaseSeats(UUID bookingId) {}

  public record SeatsHeldReply(UUID bookingId, UUID eventId, List<String> seats, Instant expiresAt) {}

  public record SeatsConfirmedReply(UUID bookingId, UUID eventId, List<String> seats) {}

  public record SeatsReleasedReply(UUID bookingId) {}

  /** Dùng chung cho SeatsHoldFailed, SeatsConfirmFailed, SeatsReleaseFailed. */
  public record Failure(UUID bookingId, String code, String message) {}

  public record SeatFact(UUID eventId, List<String> seats, long version) {}

  public record SeatReleasedFact(UUID eventId, List<String> seats, long version, String reason) {}
}
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/OutboxSeatEventPublisher.java`:

```java
package dev.ticketpool.inventory.messaging;

import dev.ticketpool.inventory.app.SeatEventPublisher;
import dev.ticketpool.messaging.OutboxWriter;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Ghi sự kiện ghế vào outbox, key = eventId (ADR 0006 mục 3.3). Facts không mang bookingId hay owner. */
@Component
class OutboxSeatEventPublisher implements SeatEventPublisher {

  private final OutboxWriter outbox;

  OutboxSeatEventPublisher(OutboxWriter outbox) {
    this.outbox = outbox;
  }

  @Override
  public void seatsHeld(UUID eventId, List<String> seats, long version) {
    outbox.write(SeatMessages.FACTS, SeatMessages.SEATS_HELD, eventId.toString(),
        new SeatMessages.SeatFact(eventId, seats, version), null);
  }

  @Override
  public void seatsSold(UUID eventId, List<String> seats, long version) {
    outbox.write(SeatMessages.FACTS, SeatMessages.SEATS_SOLD, eventId.toString(),
        new SeatMessages.SeatFact(eventId, seats, version), null);
  }

  @Override
  public void seatsReleased(UUID eventId, List<String> seats, long version, ReleaseReason reason) {
    outbox.write(SeatMessages.FACTS, SeatMessages.SEATS_RELEASED, eventId.toString(),
        new SeatMessages.SeatReleasedFact(eventId, seats, version, reason.name()), null);
  }
}
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/SeatTopicsConfig.java`:

```java
package dev.ticketpool.inventory.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Topic do seat-inventory sở hữu, khai báo tường minh, RF 1 (một broker). Broker không auto-create. */
@Configuration(proxyBeanMethods = false)
class SeatTopicsConfig {

  @Bean
  NewTopic seatCommandsTopic() {
    return TopicBuilder.name(SeatMessages.COMMANDS).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic seatRepliesTopic() {
    return TopicBuilder.name(SeatMessages.REPLIES).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic seatFactsTopic() {
    return TopicBuilder.name(SeatMessages.FACTS).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic seatCommandsDeadLetterTopic() {
    return TopicBuilder.name(SeatMessages.COMMANDS_DLT).partitions(1).replicas(1).build();
  }
}
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/config/MessagingWiring.java`:

```java
package dev.ticketpool.inventory.config;

import dev.ticketpool.messaging.MessagingConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Import(MessagingConfiguration.class)
class MessagingWiring {}
```

- [ ] **Step 5: `SeatRepository.release` trả khóa ghế thực sự được nhả.** Fact `SeatsReleased` chỉ được liệt kê ghế thực sự chuyển HELD sang AVAILABLE (người khác có thể đã giữ lại ghế quá hạn). Thay **toàn bộ** phương thức `release` (từ Javadoc `/** Nhả các ghế còn HELD ...` đến dấu `}` đóng của nó) bằng:

```java
  /**
   * Nhả các ghế còn HELD của đúng hold này (kể cả đã quá hạn nhưng chưa bị ai giữ lại) và trả khóa các ghế
   * THỰC SỰ được nhả (có thể ít hơn số ghế của hold nếu người khác đã giữ lại ghế quá hạn).
   */
  public List<String> release(UUID eventId, UUID holdId) {
    return dsl.resultQuery("""
            with picked as (
              select section_code, row_label, seat_number from seat
              where event_id = {0} and hold_id = {1} and status = 'HELD'
              order by section_code, row_label, seat_number for update)
            update seat set status = 'AVAILABLE', hold_id = null, hold_expires_at = null,
                            updated_seq = nextval('seat_change_seq')
            from picked
            where seat.event_id = {0} and seat.section_code = picked.section_code
              and seat.row_label = picked.row_label and seat.seat_number = picked.seat_number
            returning seat.section_code, seat.row_label, seat.seat_number
            """, DSL.val(eventId), DSL.val(holdId))
        .fetch(r -> new SeatKey(r.get(0, String.class), r.get(1, String.class), r.get(2, Integer.class)).value());
  }

```

`HoldService.release` là nơi gọi duy nhất.

- [ ] **Step 6: `HoldService` phát fact.** Thay toàn bộ file bằng bản dưới (khác Task 1: thêm tham số `SeatEventPublisher`, ba chỗ phát fact, `release` dùng danh sách khóa):

```java
package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.HoldRepository;
import dev.ticketpool.inventory.persistence.SeatRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class HoldService {

  private final SeatRepository seats;
  private final HoldRepository holds;
  private final TransactionTemplate tx;
  private final InventoryProperties properties;
  private final SeatEventPublisher events;

  public HoldService(SeatRepository seats, HoldRepository holds, PlatformTransactionManager transactionManager,
      InventoryProperties properties, SeatEventPublisher events) {
    this.seats = seats;
    this.holds = holds;
    this.tx = new TransactionTemplate(transactionManager);
    // NESTED: gọi từ handler của consumer thì chạy trong savepoint, lỗi nghiệp vụ không làm transaction ngoài rollback-only;
    // gọi không có transaction ngoài (REST, test) thì hành xử như REQUIRED.
    this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
    this.properties = properties;
    this.events = events;
  }

  public Hold hold(UUID holdId, UUID eventId, String owner, List<String> seatKeys) {
    List<SeatKey> keys = validate(seatKeys);
    List<String> sorted = keys.stream().map(SeatKey::value).sorted().toList();
    try {
      return tx.execute(status -> doHold(holdId, eventId, owner, keys, sorted));
    } catch (DeadlockLoserDataAccessException | CannotAcquireLockException e) {
      throw new SeatAlreadyHeldException(sorted);
    }
  }

  private Hold doHold(UUID holdId, UUID eventId, String owner, List<SeatKey> keys, List<String> sorted) {
    int inserted = holds.insertIfAbsent(holdId, eventId, owner, sorted, properties.holdTtl());
    if (inserted == 0) {
      Hold existing = holds.find(holdId).orElseThrow();
      if (!existing.eventId().equals(eventId) || !existing.seatKeys().equals(sorted)) {
        throw new HoldIdReusedException();
      }
      if (existing.status() == HoldStatus.RELEASED
          || (existing.status() == HoldStatus.ACTIVE && holds.isExpired(holdId))) {
        throw new HoldExpiredException();
      }
      return existing;
    }
    int updated = seats.hold(eventId, keys, holdId, properties.holdTtl());
    if (updated != keys.size()) {
      List<String> missing = seats.missing(eventId, keys);
      if (!missing.isEmpty()) {
        throw new SeatNotFoundException(missing);
      }
      throw new SeatAlreadyHeldException(seats.unavailable(eventId, keys, holdId));
    }
    events.seatsHeld(eventId, sorted, seats.version(eventId));
    return holds.find(holdId).orElseThrow();
  }

  public Hold confirm(UUID holdId) {
    try {
      return tx.execute(status -> {
        Hold hold = holds.findForUpdate(holdId).orElseThrow(HoldNotFoundException::new);
        if (hold.status() == HoldStatus.CONFIRMED) {
          return hold;
        }
        if (hold.status() == HoldStatus.RELEASED) {
          throw new HoldExpiredException();
        }
        int sold = seats.confirm(hold.eventId(), holdId);
        if (sold != hold.seatKeys().size()) {
          throw new HoldExpiredException();
        }
        holds.setStatus(holdId, HoldStatus.CONFIRMED);
        events.seatsSold(hold.eventId(), hold.seatKeys(), seats.version(hold.eventId()));
        return holds.find(holdId).orElseThrow();
      });
    } catch (DeadlockLoserDataAccessException | CannotAcquireLockException e) {
      throw new HoldExpiredException();
    }
  }

  public void release(UUID holdId) {
    tx.executeWithoutResult(status -> {
      Hold hold = holds.findForUpdate(holdId).orElse(null);
      if (hold == null || hold.status() == HoldStatus.RELEASED) {
        return;
      }
      if (hold.status() == HoldStatus.CONFIRMED) {
        throw new HoldAlreadyConfirmedException();
      }
      List<String> freed = seats.release(hold.eventId(), holdId);
      holds.setStatus(holdId, HoldStatus.RELEASED);
      if (!freed.isEmpty()) {
        events.seatsReleased(hold.eventId(), freed, seats.version(hold.eventId()), SeatEventPublisher.ReleaseReason.RELEASED);
      }
    });
  }

  private List<SeatKey> validate(List<String> seatKeys) {
    if (seatKeys == null || seatKeys.isEmpty()) {
      throw new InvalidSeatRequestException("At least one seat is required");
    }
    if (seatKeys.size() > properties.maxSeatsPerHold()) {
      throw new InvalidSeatRequestException("At most " + properties.maxSeatsPerHold() + " seats per hold");
    }
    if (new HashSet<>(seatKeys).size() != seatKeys.size()) {
      throw new InvalidSeatRequestException("Duplicate seats in request");
    }
    List<SeatKey> keys = new ArrayList<>();
    for (String k : seatKeys) {
      keys.add(SeatKey.parse(k));
    }
    return Collections.unmodifiableList(keys);
  }
}
```

- [ ] **Step 7: Hạ tầng test.** Mọi context test dùng chung một broker thật. Không có `DynamicPropertyRegistrar` thì context nào không kế thừa cấu hình Kafka sẽ chờ `localhost:9092`.

Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/KafkaTestSupport.java`:

```java
package dev.ticketpool.inventory;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.testcontainers.kafka.KafkaContainer;

/** Một broker thật cho cả JVM test, giống Compose: apache/kafka, không auto-create topic. Không dùng embedded Kafka. */
public final class KafkaTestSupport {

  public static final KafkaContainer KAFKA =
      new KafkaContainer("apache/kafka:3.9.1").withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");

  static {
    KAFKA.start();
  }

  private KafkaTestSupport() {}

  public static String bootstrapServers() {
    return KAFKA.getBootstrapServers();
  }

  public static void send(String topic, String key, String value) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", bootstrapServers());
    props.put("key.serializer", StringSerializer.class.getName());
    props.put("value.serializer", StringSerializer.class.getName());
    try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
      producer.send(new ProducerRecord<>(topic, key, value)).get();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** Đọc từ đầu topic những bản ghi có key đã cho; chờ đến khi đủ atLeast, rồi đọc thêm quiet để bắt bản thừa. */
  public static List<ConsumerRecord<String, String>> consumeKey(String topic, String key, int atLeast, Duration quiet) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", bootstrapServers());
    props.put("group.id", "test-" + UUID.randomUUID());
    props.put("auto.offset.reset", "earliest");
    props.put("enable.auto.commit", false);
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());
    List<ConsumerRecord<String, String>> out = new ArrayList<>();
    try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
      consumer.subscribe(List.of(topic));
      long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
      while (out.size() < atLeast && System.nanoTime() < deadline) {
        consumer.poll(Duration.ofMillis(200)).forEach(r -> {
          if (key.equals(r.key())) {
            out.add(r);
          }
        });
      }
      long quietEnd = System.nanoTime() + quiet.toNanos();
      while (System.nanoTime() < quietEnd) {
        consumer.poll(Duration.ofMillis(200)).forEach(r -> {
          if (key.equals(r.key())) {
            out.add(r);
          }
        });
      }
    }
    return out;
  }

  public static Admin admin() {
    return Admin.create(Map.of("bootstrap.servers", bootstrapServers()));
  }
}
```

Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/TestcontainersConfig.java`:

```java
package dev.ticketpool.inventory;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer("postgres:17");
  }

  /** Mọi context test dùng chung một broker Kafka thật; không có dòng này context sẽ chờ localhost:9092. */
  @Bean
  DynamicPropertyRegistrar kafkaBootstrap() {
    return registry -> registry.add("spring.kafka.bootstrap-servers", KafkaTestSupport::bootstrapServers);
  }
}
```

Trong `InventoryIntegrationTest` đổi hai chỗ: annotation (tắt sweeper nền để test không bị nó chen vào; test sweeper gọi `sweepOnce()` trực tiếp) và câu truncate:

```java
@SpringBootTest(properties = {"spring.datasource.hikari.maximum-pool-size=40", "inventory.sweeper.enabled=false"})
```

```java
    jdbc.execute("truncate table seat, hold, outbox, processed_messages");
```

- [ ] **Step 8: Luật ArchUnit thứ tư cần package `messaging` tồn tại** (đã có từ Step 4). Chạy:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl services/seat-inventory -am test
```

Mong đợi: `BUILD SUCCESS`; seat-inventory `Tests run: 64` (56 cũ + 4 spike + 3 luật ArchUnit mới + 1 test lệch schema), trong đó ArchitectureTest `Tests run: 7`. Đây cũng là lần đầu `MessagingConfiguration` được nạp thật: nếu context không lên vì không tìm được `KafkaTemplate<String,String>` thì đọc lỗi, đừng đoán (đã đo: lên được).
- [ ] **Step 9: Răng.** Thêm tạm `import dev.ticketpool.messaging.Inbox;` và một field `Inbox` vào `HoldService`: `onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary` phải đỏ (import đơn thuần không vào bytecode, cần field); thêm tạm một field kiểu `dev.ticketpool.inventory.messaging.SeatMessages` vào `HoldService` thì `appDoesNotKnowAboutMessaging` phải đỏ. Đổi tên một cột trong `V2__messaging.sql` (ví dụ `created_at` thành `created`): `MessagingSchemaDriftTest` phải đỏ. Hoàn tác cả hai (chưa chạy khi lập kế hoạch; nếu không đỏ thì báo cáo).
- [ ] **Step 10: Commit:**

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "feat(inventory): wire the messaging library and emit seat facts through the outbox

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 6: Handler, listener, retry chặn và DLT (TDD)

Quy tắc (ADR 0006 mục 7): lỗi nghiệp vụ thành **trả lời** và thông điệp được tiêu thụ; lỗi kỹ thuật rollback sạch (kể cả dòng inbox), retry chặn 1 lần đầu + 2 lần cách 1 s rồi sang `seat-inventory.commands.DLT`; thông điệp hỏng thẳng DLT. Từ giai đoạn 3 gửi lại lệnh hold của hold đã chết **ném** `HOLD_EXPIRED`: handler biến nó thành `SeatsHoldFailed`.

**Files:** Create `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/SeatCommandHandler.java`, `SeatCommandListener.java`, `KafkaErrorHandlingConfig.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SeatCommandHandlerTest.java`, `SeatCommandKafkaTest.java`; Delete `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SavepointSpikeTest.java`

- [ ] **Step 1: Test trước.** `SeatCommandHandlerTest` gọi handler trực tiếp (có spike (a), (b), (c) và kết nối, nay chạy qua handler thật; thay `SavepointSpikeTest`, xóa file đó). `SeatCommandKafkaTest` đi qua Kafka thật; payload dựng bằng JSON thô (ADR 0006 mục 10) và `@MockitoSpyBean` để gây lỗi kỹ thuật:

Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SeatCommandHandlerTest.java`:

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.messaging.SeatCommandHandler;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import javax.sql.DataSource;
import org.jooq.DSLContext;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class SeatCommandHandlerTest extends InventoryIntegrationTest {

  @Autowired SeatCommandHandler handler;
  @Autowired HoldService holds;
  @Autowired EnvelopeCodec codec;
  @Autowired PlatformTransactionManager tm;
  @Autowired JdbcClient jdbcClient;
  @Autowired DSLContext dsl;
  @Autowired DataSource dataSource;

  private Envelope command(UUID messageId, String type, UUID bookingId, Object payload) {
    return new Envelope(messageId, type, bookingId.toString(), Instant.now(), "trace-1", codec.toTree(payload));
  }

  private Envelope holdCommand(UUID messageId, UUID bookingId, UUID eventId, List<String> seats) {
    return command(messageId, "HoldSeats", bookingId,
        Map.of("bookingId", bookingId, "eventId", eventId, "owner", "alice", "seats", seats));
  }

  private List<String> replyTypes(UUID bookingId) {
    return jdbc.queryForList("select type from outbox where topic = 'seat-inventory.replies' and message_key = ? order by id",
        String.class, bookingId.toString());
  }

  private String replyField(UUID bookingId, String field) {
    return jdbc.queryForObject("select envelope->'payload'->>? from outbox where topic = 'seat-inventory.replies' and message_key = ?",
        String.class, field, bookingId.toString());
  }

  private int inboxRows() {
    return jdbc.queryForObject("select count(*) from processed_messages", Integer.class);
  }

  @Test
  void holdSucceedsWithAReplyAndAFact() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();

    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2")));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld");
    assertThat(replyField(booking, "expiresAt")).isNotNull();
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(jdbc.queryForList("select type from outbox where topic = 'seat-inventory.facts' and message_key = ?", String.class, event.toString()))
        .containsExactly("SeatsHeld");
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void holdOfATakenSeatYieldsOneFailureReplyAndOneInboxRow() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();

    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2")));

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed");
    assertThat(replyField(booking, "code")).isEqualTo("SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from hold where hold_id = ?::uuid", Integer.class, booking)).isZero();
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
  }

  @Test
  void redeliveringTheSameMessageYieldsNoSecondReply() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();
    Envelope cmd = holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1"));

    handler.handle(cmd);
    handler.handle(cmd);

    assertThat(replyTypes(booking)).hasSize(1);
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void aDeadHoldReplayBecomesAFailureReplyNotATechnicalError() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));
    handler.handle(command(UUID.randomUUID(), "ReleaseSeats", booking, Map.of("bookingId", booking)));

    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld", "SeatsReleased", "SeatsHoldFailed");
    assertThat(jdbc.queryForObject(
        "select envelope->'payload'->>'code' from outbox where type = 'SeatsHoldFailed' and message_key = ?", String.class, booking.toString()))
        .isEqualTo("HOLD_EXPIRED");
  }

  @Test
  void confirmAfterExpiryYieldsConfirmFailedWithHoldExpired() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));
    expireHold(booking);

    handler.handle(command(UUID.randomUUID(), "ConfirmSeats", booking, Map.of("bookingId", booking)));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld", "SeatsConfirmFailed");
    assertThat(jdbc.queryForObject(
        "select envelope->'payload'->>'code' from outbox where type = 'SeatsConfirmFailed'", String.class)).isEqualTo("HOLD_EXPIRED");
    assertThat(seatStatus(event, "A:1:1")).isNotEqualTo("SOLD");
  }

  @Test
  void confirmThenReleaseYieldsConfirmedThenReleaseFailed() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1")));
    handler.handle(command(UUID.randomUUID(), "ConfirmSeats", booking, Map.of("bookingId", booking)));
    handler.handle(command(UUID.randomUUID(), "ReleaseSeats", booking, Map.of("bookingId", booking)));

    assertThat(replyTypes(booking)).containsExactly("SeatsHeld", "SeatsConfirmed", "SeatsReleaseFailed");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
    assertThat(jdbc.queryForList("select type from outbox where topic = 'seat-inventory.facts' order by id", String.class))
        .containsExactly("SeatsHeld", "SeatsSold");
  }

  @Test
  void releaseOfAnUnknownHoldIsAcknowledged() {
    UUID booking = UUID.randomUUID();

    handler.handle(command(UUID.randomUUID(), "ReleaseSeats", booking, Map.of("bookingId", booking)));

    assertThat(replyTypes(booking)).containsExactly("SeatsReleased");
  }

  @Test
  void anUnknownCommandTypeIsMalformedAndLeavesNoTraceInTheInbox() {
    UUID booking = UUID.randomUUID();

    assertThatThrownBy(() -> handler.handle(command(UUID.randomUUID(), "Bogus", booking, Map.of("bookingId", booking))))
        .isInstanceOf(MalformedMessageException.class);

    assertThat(inboxRows()).isZero();
    assertThat(replyTypes(booking)).isEmpty();
  }

  @Test
  void aKeyThatDisagreesWithTheBookingIdIsMalformed() {
    UUID booking = UUID.randomUUID();
    Envelope wrongKey = new Envelope(UUID.randomUUID(), "ReleaseSeats", UUID.randomUUID().toString(), Instant.now(), null,
        codec.toTree(Map.of("bookingId", booking)));

    assertThatThrownBy(() -> handler.handle(wrongKey)).isInstanceOf(MalformedMessageException.class);
  }

  @Test
  void jooqAndJdbcClientShareTheTransactionBoundConnection() {
    new TransactionTemplate(tm).executeWithoutResult(status -> {
      Integer viaJdbc = jdbcClient.sql("select pg_backend_pid()").query(Integer.class).single();
      Integer viaJooq = dsl.fetchOne("select pg_backend_pid()").get(0, Integer.class);
      assertThat(viaJooq).isEqualTo(viaJdbc);
    });
  }

  @Test
  void deadlockInsideTheHoldStillCommitsTheFailureReply() throws Exception {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    ExecutorService pool = Executors.newSingleThreadExecutor();
    try (Connection other = dataSource.getConnection()) {
      other.setAutoCommit(false);
      try (var st = other.createStatement()) {
        st.execute("set deadlock_timeout = '10s'");
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 2 for update");
      }
      Future<?> running = pool.submit(() -> handler.handle(holdCommand(UUID.randomUUID(), booking, event, List.of("A:1:1", "A:1:2"))));
      await().atMost(Duration.ofSeconds(10)).until(
          () -> jdbc.queryForObject("select count(*) from pg_locks where not granted", Integer.class) >= 1);
      try (var st = other.createStatement()) {
        st.execute("select 1 from seat where event_id = '" + event + "' and section_code = 'A' and row_label = '1' and seat_number = 1 for update");
      } catch (SQLException e) {
        Assumptions.assumeTrue(false, "the competing session was the deadlock victim: " + e.getSQLState());
      }
      running.get(30, TimeUnit.SECONDS);
      other.rollback();
    } finally {
      pool.shutdownNow();
    }

    assertThat(replyTypes(booking)).containsExactly("SeatsHoldFailed");
    assertThat(replyField(booking, "code")).isEqualTo("SEAT_ALREADY_HELD");
    assertThat(inboxRows()).isEqualTo(1);
  }
}
```

Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SeatCommandKafkaTest.java`:

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.SeatEventPublisher;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Kafka thật, Postgres thật. Payload dựng bằng JSON thô để đổi tên trường làm test đỏ (ADR 0006 mục 10). */
class SeatCommandKafkaTest extends InventoryIntegrationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired HoldService holds;
  @MockitoSpyBean SeatEventPublisher events;

  @AfterEach
  void resetSpy() {
    reset(events);
  }

  private static String envelope(UUID messageId, String type, UUID bookingId, String payload) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-20T10:00:00Z","traceId":"trace-1","payload":%s}
        """.formatted(messageId, type, bookingId, payload);
  }

  private static String holdPayload(UUID bookingId, UUID eventId, String... seats) {
    String list = String.join("\",\"", seats);
    return "{\"bookingId\":\"" + bookingId + "\",\"eventId\":\"" + eventId + "\",\"owner\":\"alice\",\"seats\":[\"" + list + "\"]}";
  }

  private static String bookingPayload(UUID bookingId) {
    return "{\"bookingId\":\"" + bookingId + "\"}";
  }

  private static JsonNode parse(ConsumerRecord<String, String> record) {
    return JSON.readTree(record.value());
  }

  private List<ConsumerRecord<String, String>> replies(UUID bookingId, int atLeast) {
    return KafkaTestSupport.consumeKey("seat-inventory.replies", bookingId.toString(), atLeast, Duration.ofSeconds(1));
  }

  @Test
  void holdCommandYieldsASeatsHeldReplyAndAFactWithoutBookingData() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1", "A:1:2")));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    JsonNode env = parse(reply.get(0));
    assertThat(env.get("type").asString()).isEqualTo("SeatsHeld");
    assertThat(env.get("traceId").asString()).isEqualTo("trace-1");
    assertThat(env.get("payload").get("seats").size()).isEqualTo(2);
    assertThat(env.get("payload").get("expiresAt").asString()).isNotBlank();

    List<ConsumerRecord<String, String>> facts =
        KafkaTestSupport.consumeKey("seat-inventory.facts", event.toString(), 1, Duration.ofSeconds(1));
    assertThat(facts).hasSize(1);
    JsonNode fact = parse(facts.get(0));
    assertThat(fact.get("type").asString()).isEqualTo("SeatsHeld");
    assertThat(fact.get("payload").get("version").asLong()).isPositive();
    assertThat(fact.get("payload").has("bookingId")).isFalse();
    assertThat(fact.get("payload").has("owner")).isFalse();
    assertThat(fact.get("payload").has("holdId")).isFalse();
  }

  @Test
  void aTakenSeatYieldsOneSeatsHoldFailedReplyAndNothingElse() {
    UUID event = openEvent();
    holds.hold(UUID.randomUUID(), event, "first", List.of("A:1:1"));
    UUID booking = UUID.randomUUID();

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1")));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    assertThat(parse(reply.get(0)).get("type").asString()).isEqualTo("SeatsHoldFailed");
    assertThat(parse(reply.get(0)).get("payload").get("code").asString()).isEqualTo("SEAT_ALREADY_HELD");
  }

  @Test
  void theSameMessageDeliveredTwiceProducesOneReply() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    String cmd = envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1"));

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), cmd);
    KafkaTestSupport.send("seat-inventory.commands", booking.toString(), cmd);

    assertThat(replies(booking, 1)).hasSize(1);
    await().atMost(Duration.ofSeconds(10)).until(() ->
        jdbc.queryForObject("select count(*) from processed_messages", Integer.class) == 1);
  }

  @Test
  void aMalformedMessageGoesStraightToTheDeadLetterTopicAndDoesNotBlockTheNextOne() {
    UUID event = openEvent();
    UUID badBooking = UUID.randomUUID();
    UUID goodBooking = UUID.randomUUID();

    KafkaTestSupport.send("seat-inventory.commands", badBooking.toString(), "this is not json");
    KafkaTestSupport.send("seat-inventory.commands", goodBooking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", goodBooking, holdPayload(goodBooking, event, "A:1:1")));

    assertThat(replies(goodBooking, 1)).hasSize(1);
    List<ConsumerRecord<String, String>> dead =
        KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", badBooking.toString(), 1, Duration.ZERO);
    assertThat(dead).hasSize(1);
    assertThat(dead.get(0).value()).isEqualTo("this is not json");
  }

  @Test
  void aTechnicalFailureIsRetriedAndRolledBackSoTheReplyAppearsOnce() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("boom 1")).doThrow(new IllegalStateException("boom 2")).doCallRealMethod()
        .when(events).seatsHeld(any(), any(), anyLong());

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1")));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    assertThat(parse(reply.get(0)).get("type").asString()).isEqualTo("SeatsHeld");
    verify(events, times(3)).seatsHeld(any(), any(), anyLong());
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(1);
  }

  @Test
  void aTechnicalFailureThatNeverClearsEndsInTheDeadLetterTopicWithNoSideEffects() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("always")).when(events).seatsHeld(any(), any(), anyLong());

    KafkaTestSupport.send("seat-inventory.commands", booking.toString(),
        envelope(UUID.randomUUID(), "HoldSeats", booking, holdPayload(booking, event, "A:1:1")));

    List<ConsumerRecord<String, String>> dead =
        KafkaTestSupport.consumeKey("seat-inventory.commands.DLT", booking.toString(), 1, Duration.ZERO);
    assertThat(dead).hasSize(1);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from outbox where message_key = ?", Integer.class, booking.toString())).isZero();
    verify(events, times(3)).seatsHeld(any(), any(), anyLong());
  }

  @Test
  void topicsAreDeclaredWithReplicationFactorOneAndNothingAutoCreates() throws Exception {
    try (var admin = KafkaTestSupport.admin()) {
      var described = admin.describeTopics(List.of(
          "seat-inventory.commands", "seat-inventory.replies", "seat-inventory.facts", "seat-inventory.commands.DLT")).allTopicNames().get();
      for (TopicDescription d : described.values()) {
        assertThat(d.partitions().get(0).replicas()).as(d.name()).hasSize(1);
      }
      assertThat(described.get("seat-inventory.commands").partitions()).hasSize(3);
      assertThat(described.get("seat-inventory.commands.DLT").partitions()).hasSize(1);
    }
  }
}
```

- [ ] **Step 2: Hiện thực.** Handler: inbox, rồi dispatch theo `type`; `InventoryException` thành trả lời lỗi; mọi thứ khác bay ra ngoài làm rollback cả transaction. `requireBookingId` khóa envelope `key` bằng `bookingId` trong payload (giữ giả định thứ tự theo key).

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/SeatCommandHandler.java`:

```java
package dev.ticketpool.inventory.messaging;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.InventoryException;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.messaging.OutboxWriter;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Xử lý một lệnh trong MỘT transaction: dòng inbox, thay đổi ghế (HoldService chạy trong savepoint) và trả lời.
 * Lỗi nghiệp vụ (InventoryException) thành trả lời lỗi và transaction VẪN commit; lỗi kỹ thuật bay ra ngoài,
 * rollback tất cả (kể cả dòng inbox) để consumer retry rồi DLT.
 */
@Component
public class SeatCommandHandler {

  static final String CONSUMER = SeatMessages.COMMANDS;

  private static final Logger log = LoggerFactory.getLogger(SeatCommandHandler.class);

  private final HoldService holds;
  private final Inbox inbox;
  private final OutboxWriter outbox;
  private final EnvelopeCodec codec;
  private final TransactionTemplate tx;

  SeatCommandHandler(HoldService holds, Inbox inbox, OutboxWriter outbox, EnvelopeCodec codec,
      PlatformTransactionManager transactionManager) {
    this.holds = holds;
    this.inbox = inbox;
    this.outbox = outbox;
    this.codec = codec;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public void handle(Envelope envelope) {
    tx.executeWithoutResult(status -> {
      if (!inbox.firstDelivery(envelope.messageId(), CONSUMER)) {
        log.info("Duplicate delivery of {} {} ignored", envelope.type(), envelope.messageId());
        return;
      }
      switch (envelope.type()) {
        case SeatMessages.HOLD_SEATS -> hold(envelope);
        case SeatMessages.CONFIRM_SEATS -> confirm(envelope);
        case SeatMessages.RELEASE_SEATS -> release(envelope);
        default -> throw new MalformedMessageException("Unknown command type " + envelope.type());
      }
    });
  }

  private void hold(Envelope envelope) {
    SeatMessages.HoldSeats cmd = codec.payload(envelope, SeatMessages.HoldSeats.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    if (cmd.eventId() == null || cmd.owner() == null) {
      throw new MalformedMessageException("HoldSeats needs eventId and owner");
    }
    try {
      Hold hold = holds.hold(bookingId, cmd.eventId(), cmd.owner(), cmd.seats());
      reply(envelope, bookingId, SeatMessages.SEATS_HELD,
          new SeatMessages.SeatsHeldReply(bookingId, hold.eventId(), hold.seatKeys(), hold.expiresAt()));
    } catch (InventoryException e) {
      reply(envelope, bookingId, SeatMessages.SEATS_HOLD_FAILED, new SeatMessages.Failure(bookingId, e.code(), e.getMessage()));
    }
  }

  private void confirm(Envelope envelope) {
    SeatMessages.ConfirmSeats cmd = codec.payload(envelope, SeatMessages.ConfirmSeats.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    try {
      Hold hold = holds.confirm(bookingId);
      reply(envelope, bookingId, SeatMessages.SEATS_CONFIRMED,
          new SeatMessages.SeatsConfirmedReply(bookingId, hold.eventId(), hold.seatKeys()));
    } catch (InventoryException e) {
      reply(envelope, bookingId, SeatMessages.SEATS_CONFIRM_FAILED, new SeatMessages.Failure(bookingId, e.code(), e.getMessage()));
    }
  }

  private void release(Envelope envelope) {
    SeatMessages.ReleaseSeats cmd = codec.payload(envelope, SeatMessages.ReleaseSeats.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    try {
      holds.release(bookingId);
      reply(envelope, bookingId, SeatMessages.SEATS_RELEASED, new SeatMessages.SeatsReleasedReply(bookingId));
    } catch (InventoryException e) {
      reply(envelope, bookingId, SeatMessages.SEATS_RELEASE_FAILED, new SeatMessages.Failure(bookingId, e.code(), e.getMessage()));
    }
  }

  private void reply(Envelope command, UUID bookingId, String type, Object payload) {
    outbox.write(SeatMessages.REPLIES, type, bookingId.toString(), payload, command.traceId());
  }

  private static UUID requireBookingId(Envelope envelope, UUID bookingId) {
    if (bookingId == null || !bookingId.toString().equals(envelope.key())) {
      throw new MalformedMessageException("Envelope key must equal the bookingId in the payload");
    }
    return bookingId;
  }
}
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/SeatCommandListener.java`:

```java
package dev.ticketpool.inventory.messaging;

import dev.ticketpool.messaging.EnvelopeCodec;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class SeatCommandListener {

  private final SeatCommandHandler handler;
  private final EnvelopeCodec codec;

  SeatCommandListener(SeatCommandHandler handler, EnvelopeCodec codec) {
    this.handler = handler;
    this.codec = codec;
  }

  @KafkaListener(id = "seat-inventory-commands", topics = SeatMessages.COMMANDS, groupId = "seat-inventory")
  void onCommand(ConsumerRecord<String, String> record) {
    handler.handle(codec.read(record.value()));
  }
}
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/KafkaErrorHandlingConfig.java`:

```java
package dev.ticketpool.inventory.messaging;

import dev.ticketpool.messaging.MalformedMessageException;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

/**
 * Lỗi kỹ thuật: retry chặn tại chỗ (1 lần đầu + 2 retry, cách 1 s) rồi sang <topic>.DLT (ADR 0006 mục 7).
 * Thông điệp hỏng: thẳng DLT. Lỗi nghiệp vụ không bao giờ đến đây (handler đã biến thành trả lời).
 */
@Configuration(proxyBeanMethods = false)
class KafkaErrorHandlingConfig {

  @Bean
  DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
    DeadLetterPublishingRecoverer recoverer =
        new DeadLetterPublishingRecoverer(template, (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));
    DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
    handler.addNotRetryableExceptions(MalformedMessageException.class);
    handler.setCommitRecovered(true);
    return handler;
  }
}
```

- [ ] **Step 3: Chạy:**

```bash
git rm services/seat-inventory/src/test/java/dev/ticketpool/inventory/SavepointSpikeTest.java
```

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl services/seat-inventory -am test -Dtest="SeatCommandHandlerTest,SeatCommandKafkaTest" -Dsurefire.failIfNoSpecifiedTests=false
```

Mong đợi: `SeatCommandHandlerTest Tests run: 11`, `SeatCommandKafkaTest Tests run: 7` (test lỗi kỹ thuật mất khoảng 2 đến 3 s mỗi cái vì backoff 1 s). Rồi toàn bộ:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl services/seat-inventory -am test
```

Mong đợi seat-inventory `Tests run: 78` (56 + 1 lệch schema + 3 ArchUnit + 11 + 7).
- [ ] **Step 4: Răng, báo kết quả thật:**
  1. `HoldService`: đổi `PROPAGATION_NESTED` thành `PROPAGATION_REQUIRED`. Đã đo: **6 test của `SeatCommandHandlerTest` đỏ** (`holdOfATaken...`, `redelivering...`, `aDeadHoldReplay...`, `confirmAfterExpiry...`, `confirmThenRelease...`, `deadlockInside...`).
  2. `KafkaErrorHandlingConfig`: bỏ `addNotRetryableExceptions`. Kỳ vọng `aMalformedMessage...` vẫn xanh nhưng chậm thêm 2 s (retry vô ích): chỉ là sự khác biệt về thời gian, nên **không** coi test đó là bằng chứng cho "không retry"; ghi vào ADR 0007.
  3. `SeatCommandHandler.handle`: bỏ dòng `inbox.firstDelivery` (luôn xử lý). `redeliveringTheSameMessage...` và `theSameMessageDeliveredTwice...` phải đỏ (chưa chạy khi lập kế hoạch).
  Hoàn tác từng đột biến.
- [ ] **Step 5: Độ ổn định.** `SeatCommandKafkaTest` dùng `@MockitoSpyBean` nên có context Spring riêng (và Postgres riêng); các context được cache cùng sống trong JVM test, mỗi context có một listener cùng group `seat-inventory` và một relay trên cùng broker. Chạy cả bộ **ba lần liên tiếp**:

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
for i in 1 2 3; do mvn -B -pl services/seat-inventory -am test 2>&1 | grep -E "Tests run:.*Fail.*[1-9]|BUILD"; done
```

Mong đợi ba lần `BUILD SUCCESS`. Nếu có lần nào đỏ vì thông điệp bị context khác tiêu thụ (trả lời đến chậm hoặc không đến), đó là tranh partition giữa các listener: thêm thuộc tính `inventory.messaging.listener-enabled` (mặc định true) vào `@KafkaListener(autoStartup = "${inventory.messaging.listener-enabled:true}")`, đặt `false` cho context phụ trong test, chạy lại ba lần, và ghi vào ADR 0007. Nếu xanh cả ba lần, vẫn ghi "xanh 3 lần, chưa giải thích vì sao các context không giành nhau" thay vì khẳng định an toàn.
- [ ] **Step 6: Commit:**

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "feat(inventory): consume seat commands over Kafka with inbox, savepoint and failure replies

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 7: Sweeper và race với confirm (TDD)

**Sửa phát hiện của giai đoạn 3** "version của snapshot không đổi khi hold hết hạn" (ADR 0005, mục Known, deferred) **chỉ từ lúc sweeper chạy**: giữa lúc hold hết hạn và nhịp quét kế (mặc định 5 s) snapshot vẫn coi ghế quá hạn là trống mà version chưa nhảy. Sweeper không gửi trả lời cho booking (ADR 0006 mục 3.2).

**Files:** Create `services/seat-inventory/src/main/java/dev/ticketpool/inventory/app/ExpirySweeper.java`, `services/seat-inventory/src/main/java/dev/ticketpool/inventory/config/SweeperScheduler.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SweeperTest.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/ConfirmSweeperRaceTest.java`; Modify `services/seat-inventory/src/main/java/dev/ticketpool/inventory/persistence/HoldRepository.java`

- [ ] **Step 1: Test trước.** `ConfirmSweeperRaceTest` không dùng `@Transactional`: 60 vòng, mỗi vòng một hold có TTL 0 đến 11 ms, confirm và vòng `sweepOnce()` (120 ms) chạy trên hai luồng qua `CyclicBarrier`. Bất biến: confirm thắng thì hold CONFIRMED, ghế SOLD, đúng một fact `SeatsSold`, không fact nhả; confirm thua thì ghế không SOLD, không fact `SeatsSold`, và hold RELEASED thì có đúng một fact nhả. TTL thay đổi để cả hai kết quả xảy ra (đã đo: 48 đến 63 vòng confirm thắng, 12 đến 17 thua; in `RACE confirmed=.. lost=..`):

Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SweeperTest.java`:

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.inventory.app.ExpirySweeper;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.persistence.SeatRepository;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SweeperTest extends InventoryIntegrationTest {

  @Autowired ExpirySweeper sweeper;
  @Autowired HoldService holds;
  @Autowired SeatRepository seats;

  private List<String> releaseFacts(UUID event) {
    return jdbc.queryForList(
        "select envelope::text from outbox where topic = 'seat-inventory.facts' and type = 'SeatsReleased' and message_key = ? order by id",
        String.class, event.toString());
  }

  private String holdStatus(UUID holdId) {
    return jdbc.queryForObject("select status from hold where hold_id = ?::uuid", String.class, holdId);
  }

  @Test
  void expiredHoldIsReleasedWithAFactAndTheSnapshotVersionMoves() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(holdId);
    long before = seats.version(event);

    int swept = sweeper.sweepOnce();

    assertThat(swept).isEqualTo(1);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(holdStatus(holdId)).isEqualTo("RELEASED");
    assertThat(seats.version(event)).isGreaterThan(before);
    List<String> facts = releaseFacts(event);
    assertThat(facts).hasSize(1);
    assertThat(facts.get(0)).contains("\"reason\": \"EXPIRED\"").contains("A:1:1").contains("A:1:2").doesNotContain(holdId.toString());
  }

  @Test
  void aLiveHoldIsLeftAlone() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1"));

    assertThat(sweeper.sweepOnce()).isZero();

    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(holdStatus(holdId)).isEqualTo("ACTIVE");
    assertThat(releaseFacts(event)).isEmpty();
  }

  @Test
  void sweepingTwiceReleasesOnceAndEmitsOneFact() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1"));
    expireHold(holdId);

    sweeper.sweepOnce();
    sweeper.sweepOnce();

    assertThat(releaseFacts(event)).hasSize(1);
  }

  @Test
  void seatsAlreadyTakenByAnotherHoldAreNotReportedAsReleased() {
    UUID event = openEvent();
    UUID first = UUID.randomUUID();
    holds.hold(first, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(first);
    UUID second = UUID.randomUUID();
    holds.hold(second, event, "bob", List.of("A:1:1"));

    sweeper.sweepOnce();

    assertThat(holdStatus(first)).isEqualTo("RELEASED");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(second);
    List<String> facts = releaseFacts(event);
    assertThat(facts).hasSize(1);
    assertThat(facts.get(0)).contains("A:1:2").doesNotContain("A:1:1");
  }

  @Test
  void aConfirmedHoldIsNeverSwept() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    holds.hold(holdId, event, "alice", List.of("A:1:1"));
    holds.confirm(holdId);
    jdbc.update("update hold set expires_at = now() - interval '1 second' where hold_id = ?::uuid", holdId);

    assertThat(sweeper.sweepOnce()).isZero();

    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
  }
}
```

Tạo `services/seat-inventory/src/test/java/dev/ticketpool/inventory/ConfirmSweeperRaceTest.java`:

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.inventory.app.ExpirySweeper;
import dev.ticketpool.inventory.app.HoldExpiredException;
import dev.ticketpool.inventory.app.HoldService;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Không dùng @Transactional: hai luồng thật, hai transaction thật. */
class ConfirmSweeperRaceTest extends InventoryIntegrationTest {

  @Autowired ExpirySweeper sweeper;
  @Autowired HoldService holds;

  @Test
  void confirmAndSweeperNeverBothWin() throws Exception {
    List<String> violations = new ArrayList<>();
    int confirmed = 0;
    int released = 0;
    for (int i = 0; i < 60; i++) {
      UUID event = openEvent();
      UUID holdId = UUID.randomUUID();
      holds.hold(holdId, event, "alice", List.of("A:1:1"));
      long ttlMillis = i % 12;
      jdbc.update("update seat set hold_expires_at = now() + (? * interval '1 millisecond') where hold_id = ?::uuid", ttlMillis, holdId);
      jdbc.update("update hold set expires_at = now() + (? * interval '1 millisecond') where hold_id = ?::uuid", ttlMillis, holdId);

      CyclicBarrier start = new CyclicBarrier(2);
      CompletableFuture<Boolean> confirm = CompletableFuture.supplyAsync(() -> {
        await(start);
        try {
          holds.confirm(holdId);
          return true;
        } catch (HoldExpiredException e) {
          return false;
        }
      });
      CompletableFuture<Void> sweep = CompletableFuture.runAsync(() -> {
        await(start);
        long end = System.nanoTime() + 120_000_000L;
        while (System.nanoTime() < end) {
          sweeper.sweepOnce();
        }
      });
      boolean confirmWon = confirm.get();
      sweep.get();

      String holdStatus = jdbc.queryForObject("select status from hold where hold_id = ?::uuid", String.class, holdId);
      String seat = seatStatus(event, "A:1:1");
      int releaseFacts = jdbc.queryForObject(
          "select count(*) from outbox where topic = 'seat-inventory.facts' and type = 'SeatsReleased' and message_key = ?", Integer.class, event.toString());
      int soldFacts = jdbc.queryForObject(
          "select count(*) from outbox where topic = 'seat-inventory.facts' and type = 'SeatsSold' and message_key = ?", Integer.class, event.toString());
      if (confirmWon) {
        confirmed++;
        if (!holdStatus.equals("CONFIRMED") || !seat.equals("SOLD") || releaseFacts != 0 || soldFacts != 1) {
          violations.add("i=" + i + " confirm won but hold=" + holdStatus + " seat=" + seat + " releaseFacts=" + releaseFacts + " soldFacts=" + soldFacts);
        }
      } else {
        released++;
        if (seat.equals("SOLD") || soldFacts != 0 || holdStatus.equals("CONFIRMED")) {
          violations.add("i=" + i + " confirm lost but hold=" + holdStatus + " seat=" + seat + " soldFacts=" + soldFacts);
        }
        if (holdStatus.equals("RELEASED") && releaseFacts != 1) {
          violations.add("i=" + i + " hold RELEASED but releaseFacts=" + releaseFacts);
        }
      }
    }
    System.out.println("RACE confirmed=" + confirmed + " lost=" + released);
    assertThat(violations).isEmpty();
  }

  private static void await(CyclicBarrier barrier) {
    try {
      barrier.await();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}
```

- [ ] **Step 2: Hiện thực.** `HoldRepository` (thêm trước `isExpired`):

```java
  /** Hold ACTIVE đã quá hạn, khóa dòng bằng FOR UPDATE SKIP LOCKED (bỏ qua hold đang bị confirm hoặc release giữ). */
  public List<Hold> lockExpiredActive(int limit) {
    return dsl.selectFrom(HOLD)
        .where(HOLD.STATUS.eq(HoldStatus.ACTIVE.name()))
        .and(HOLD.EXPIRES_AT.le(DSL.currentOffsetDateTime()))
        .orderBy(HOLD.EXPIRES_AT)
        .limit(limit)
        .forUpdate().skipLocked()
        .fetch(HoldRepository::toHold);
  }
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/app/ExpirySweeper.java`:

```java
package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.HoldRepository;
import dev.ticketpool.inventory.persistence.SeatRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Nhả hold đã hết hạn. Mỗi nhịp là MỘT transaction: khóa dòng hold (SKIP LOCKED, nên bỏ qua hold đang bị confirm
 * giữ), nhả ghế, bump updated_seq, đặt hold RELEASED và ghi fact vào outbox. Confirm khóa dòng hold trước,
 * nên confirm và sweeper loại trừ nhau: không bao giờ vừa SOLD vừa có sự kiện nhả.
 */
@Service
public class ExpirySweeper {

  public static final int BATCH = 50;

  private final SeatRepository seats;
  private final HoldRepository holds;
  private final SeatEventPublisher events;
  private final TransactionTemplate tx;

  public ExpirySweeper(SeatRepository seats, HoldRepository holds, SeatEventPublisher events,
      PlatformTransactionManager transactionManager) {
    this.seats = seats;
    this.holds = holds;
    this.events = events;
    this.tx = new TransactionTemplate(transactionManager);
  }

  /** Số hold đã xử lý trong nhịp này (tối đa BATCH). */
  public int sweepOnce() {
    Integer swept = tx.execute(status -> {
      List<Hold> expired = holds.lockExpiredActive(BATCH);
      for (Hold hold : expired) {
        List<String> freed = seats.release(hold.eventId(), hold.holdId());
        holds.setStatus(hold.holdId(), HoldStatus.RELEASED);
        if (!freed.isEmpty()) {
          events.seatsReleased(hold.eventId(), freed, seats.version(hold.eventId()), SeatEventPublisher.ReleaseReason.EXPIRED);
        }
      }
      return expired.size();
    });
    return swept == null ? 0 : swept;
  }
}
```

Tạo `services/seat-inventory/src/main/java/dev/ticketpool/inventory/config/SweeperScheduler.java`:

```java
package dev.ticketpool.inventory.config;

import dev.ticketpool.inventory.app.ExpirySweeper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "inventory.sweeper.enabled", havingValue = "true", matchIfMissing = true)
class SweeperScheduler {

  private final ExpirySweeper sweeper;

  SweeperScheduler(ExpirySweeper sweeper) {
    this.sweeper = sweeper;
  }

  @Scheduled(fixedDelayString = "${inventory.sweeper.interval:PT5S}")
  void tick() {
    while (sweeper.sweepOnce() >= ExpirySweeper.BATCH) {
      // còn hold quá hạn: quét tiếp ngay
    }
  }
}
```

- [ ] **Step 3: Chạy:**

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B -pl services/seat-inventory -am test
```

Mong đợi seat-inventory `Tests run: 84` (78 + 5 + 1), `BUILD SUCCESS`; `ConfirmSweeperRaceTest` mất khoảng 10 đến 20 s.
- [ ] **Step 4: Răng.** Trong `lockExpiredActive` bỏ `.forUpdate().skipLocked()`. Đã đo: `ConfirmSweeperRaceTest` **đỏ**, 22 vi phạm trong 60 vòng, đều dạng `confirm won but hold=RELEASED seat=SOLD releaseFacts=0 soldFacts=1` (sweeper ghi đè trạng thái CONFIRMED thành RELEASED: ghế bán rồi mà hold báo đã nhả). Hoàn tác. Test dựa vào thời gian nên có thể không đỏ ở lần chạy khác; nếu bạn chạy 3 lần mà không đỏ, ghi "không tái hiện được" thay vì nói có răng.
- [ ] **Step 5: Commit:**

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "feat(inventory): sweep expired holds with SKIP LOCKED and emit release facts

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 8: Compose, image, chạy thật, đo bộ nhớ

Mục tiêu: seat-inventory chạy trong Compose nói chuyện với Kafka thật; kiểm tra end-to-end bằng script; đo bộ nhớ (mục tiêu đỉnh dưới 80 phần trăm của 512 MiB = 409,6 MiB; đã đo 368,2 MiB ở giai đoạn 3 nên dư địa chỉ khoảng 41 MiB và client Kafka chưa có số đo nào).

**Files:** Modify `deploy/compose/compose.yaml`; Create `scripts/verify-phase4a.sh`

- [ ] **Step 1: Compose.** Ba chỗ sửa (broker dùng cổng INTERNAL `kafka:19092` cho container, healthcheck của broker đã có):

  1. Ảnh Kafka: `image: apache/kafka:3.9.0` thành `image: apache/kafka:3.9.1` (3.9.0 không chạy được dưới `KafkaContainer` 2.0.5; test và Compose phải cùng ảnh). Đổi `:3.9.0` ở mọi nơi khác nếu `grep -rn "kafka:3.9.0" .` còn thấy.
  2. Trong `kafka.environment`, trước `KAFKA_HEAP_OPTS`:
```yaml
      KAFKA_AUTO_CREATE_TOPICS_ENABLE: "false"
```
  3. Trong `seat-inventory`: thêm biến môi trường `KAFKA_BOOTSTRAP_SERVERS` (sau `CATALOG_URL`) và `depends_on` Kafka khỏe:
```yaml
      CATALOG_URL: http://event-catalog:8081
      KAFKA_BOOTSTRAP_SERVERS: kafka:19092
```
```yaml
    depends_on:
      postgres: { condition: service_healthy }
      kafka: { condition: service_healthy }
      event-catalog: { condition: service_started }
```

- [ ] **Step 2: Script kiểm 4a.** Gửi lệnh bằng console producer trong container Kafka (`key#json`), đọc `seat-inventory.replies`, kiểm snapshot qua gateway: giữ ghế (SeatsHeld, snapshot thấy `H`), giữ lại ghế đã bị giữ (`SeatsHoldFailed:SEAT_ALREADY_HELD`), nhả (`SeatsReleased`, snapshot thấy `A`). **Chưa chạy lần nào khi lập kế hoạch**; sửa script nếu công cụ console của Kafka khác kỳ vọng (ví dụ cờ `--timeout-ms`), không sửa kỳ vọng.

Tạo `scripts/verify-phase4a.sh`:

```bash
#!/usr/bin/env bash
# Kiểm giai đoạn 4a end-to-end qua Kafka thật trong Compose: gửi lệnh bằng console producer, đọc trả lời và fact.
set -euo pipefail
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token
EVENT=e0000000-0000-4000-8000-000000000001
COMPOSE="docker compose --env-file .env -f deploy/compose/compose.yaml"
KAFKA_BIN="$COMPOSE exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin"

token() {
  curl -s -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))'
}
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(String(eval(process.argv[1])))})' "$1"; }
fail() { echo "FAIL $1"; exit 1; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }

envelope() { # type bookingId payloadJson
  node -e 'const [type,key,payload]=process.argv.slice(1);console.log(JSON.stringify({messageId:crypto.randomUUID(),type,key,occurredAt:new Date().toISOString(),traceId:"verify4a",payload:JSON.parse(payload)}))' "$@"
}
send() { # topic key envelopeJson
  printf '%s#%s\n' "$2" "$3" | $KAFKA_BIN/kafka-console-producer.sh --bootstrap-server localhost:19092 --topic "$1" \
    --property parse.key=true --property key.separator='#' >/dev/null
}
replies_of() { # bookingId -> "Type[:code]" mỗi dòng một trả lời, theo thứ tự trong topic
  $KAFKA_BIN/kafka-console-consumer.sh --bootstrap-server localhost:19092 --topic seat-inventory.replies \
      --from-beginning --timeout-ms 8000 --property print.key=true 2>/dev/null \
    | awk -F'\t' -v k="$1" '$1==k{print $2}' \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{for(const l of s.split("\n").filter(Boolean)){const e=JSON.parse(l);console.log(e.type+(e.payload.code?":"+e.payload.code:""))}})'
}
seat_char() { curl -s -H "$1" "$GW/api/inventory/events/$EVENT/seats" | json "j.sections.find(s=>s.code==='A').rows[0].seats[0]"; }

ALICE="Authorization: Bearer $(token alice alice-dev)"
OLIVIA="Authorization: Bearer $(token olivia olivia-dev)"
curl -s -o /dev/null -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open"
[ "$(seat_char "$ALICE")" = A ] || fail "seat A:1:1 should start AVAILABLE (run docs/runbooks/reset-inventory.md)"

B1=$(uuid); B2=$(uuid)
send seat-inventory.commands "$B1" "$(envelope HoldSeats "$B1" "{\"bookingId\":\"$B1\",\"eventId\":\"$EVENT\",\"owner\":\"verify\",\"seats\":[\"A:1:1\"]}")"
sleep 3
[ "$(replies_of "$B1" | head -1)" = SeatsHeld ] || fail "first hold should answer SeatsHeld, got: $(replies_of "$B1")"
[ "$(seat_char "$ALICE")" = H ] || fail "seat A:1:1 should be HELD in the snapshot"

send seat-inventory.commands "$B2" "$(envelope HoldSeats "$B2" "{\"bookingId\":\"$B2\",\"eventId\":\"$EVENT\",\"owner\":\"verify\",\"seats\":[\"A:1:1\"]}")"
sleep 3
[ "$(replies_of "$B2")" = "SeatsHoldFailed:SEAT_ALREADY_HELD" ] || fail "second hold should fail with SEAT_ALREADY_HELD, got: $(replies_of "$B2")"

send seat-inventory.commands "$B1" "$(envelope ReleaseSeats "$B1" "{\"bookingId\":\"$B1\"}")"
sleep 3
[ "$(replies_of "$B1" | tail -1)" = SeatsReleased ] || fail "release should answer SeatsReleased"
[ "$(seat_char "$ALICE")" = A ] || fail "seat A:1:1 should be AVAILABLE again"

echo "PASS phase 4a messaging"
```

- [ ] **Step 3: Kiểm cú pháp Compose và workflow:**

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml config -q && echo compose-ok
docker run --rm -v "$PWD:/repo" -w /repo rhysd/actionlint:latest -color; echo actionlint-exit=$?
```

Mong đợi `compose-ok` và `actionlint-exit=0`.
- [ ] **Step 4: Tạo lại stack** (Kafka bị tạo lại, không có volume nên topic cũ mất, đúng ý; seat-inventory tự tạo bốn topic khi khởi động):

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
sleep 60
docker compose --env-file .env -f deploy/compose/compose.yaml exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:19092 --list
```

Mong đợi danh sách có `seat-inventory.commands`, `seat-inventory.commands.DLT`, `seat-inventory.facts`, `seat-inventory.replies`. Ghi lại: seat-inventory khởi động mất bao lâu (log `Started SeatInventoryApplication in N seconds`).
- [ ] **Step 5: Chạy các script kiểm** (nếu ghế A:1:1 không phải `AVAILABLE`, theo `docs/runbooks/reset-inventory.md`):

```bash
bash scripts/verify-phase1.sh && bash scripts/verify-phase3.sh && bash scripts/verify-phase4a.sh
```

Mong đợi `PASS phase 1 ...`, `PASS phase 3 api`, `PASS phase 4a messaging`.
- [ ] **Step 6: Đo bộ nhớ** (cùng phương pháp phụ lục "seat-inventory memory (phase 3)" của `docs/runbooks/resource-baseline.md`: một mẫu mỗi hàng, ghi rõ). Mẫu 1: `docker stats --no-stream` sau 60 s không request. Rồi verify-phase1/3/4a, 300 lần `GET /api/inventory/events/{id}/seats` qua gateway với token alice (300 trên 300 trả 200), và **200 lệnh `ReleaseSeats` cho hold không tồn tại** (đi hết đường consumer, inbox, outbox, relay mà không cần ghế), sinh bằng:

```bash
node -e 'for(let i=0;i<200;i++){const b=crypto.randomUUID();console.log(b+"#"+JSON.stringify({messageId:crypto.randomUUID(),type:"ReleaseSeats",key:b,occurredAt:new Date().toISOString(),traceId:"load",payload:{bookingId:b}}))}' \
  | docker compose --env-file .env -f deploy/compose/compose.yaml exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:19092 --topic seat-inventory.commands --property parse.key=true --property key.separator='#'
sleep 20
docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -U postgres -d inventory -c "select count(*) filter (where sent_at is not null) as sent, count(*) as total from outbox"
docker stats --no-stream
```

Mong đợi `sent = total` (outbox đã được relay dọn hết vào Kafka, không thông điệp nào kẹt). Mẫu 2: `docker stats --no-stream` ngay sau. Ghi bảng seat-inventory (sau khởi động, sau tải), so với 409,6 MiB. **Quy tắc quyết định, không nới điều kiện để tuyên bố thắng:**
  - Đỉnh dưới 409,6 MiB: giữ nguyên, ghi vào resource-baseline.
  - Trên: thử lần lượt (mỗi lần đo lại cùng phương pháp, giữ cái nào giúp được, hoàn tác cái không giúp): hạ `-XX:MaxDirectMemorySize` từ 64m xuống 32m; hạ `spring.kafka.consumer.properties.fetch.max.bytes`; `-Xss512k`; giảm `messaging.relay.batch-size`. Nếu vẫn trên, nói thẳng "vượt 80 phần trăm, đo được N MiB" và quyết định riêng (tăng `mem_limit` hay bỏ mục tiêu) trong ADR 0007; không đổi con số mục tiêu cho khớp.
  - Đo cả kafka (limit 768 MiB) và tổng lõi (giai đoạn 3 đã đo khoảng 2,2 GB), ghi vào cùng bảng.
- [ ] **Step 7: Quan sát khi broker không tới được** (chưa biết trước; `KafkaAdmin` có thể chặn khởi động): `docker compose --env-file .env -f deploy/compose/compose.yaml stop kafka && docker compose --env-file .env -f deploy/compose/compose.yaml restart seat-inventory`; sau 90 s đọc `docker compose ... logs seat-inventory | grep -E "Started|Connection to node"` và `curl -s localhost:8082/actuator/health`. Ghi: có lên không, mất bao lâu, `/actuator/health` báo gì. Nếu service không lên trong 90 s, thêm vào `application.yaml` (tên khóa đã kiểm bằng `javap` trên `KafkaProperties$SimpleAdmin`: `isFailFast`, `getOperationTimeout`, `getCloseTimeout`; `Admin` thêm `isAutoCreate`, `isModifyTopicConfigs`):

```yaml
spring:
  kafka:
    admin:
      fail-fast: false
      operation-timeout: 5s
      close-timeout: 5s
```

rồi đo lại. Sau đó `docker compose ... start kafka` và xác nhận relay tự đẩy phần outbox còn lại (`sent = total`).
- [ ] **Step 8: Commit:**

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "feat(deploy): pin Kafka 3.9.1 without topic auto-create and connect seat-inventory to it

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 9: Tài liệu kiến trúc, README, runbook

**Files:** Create `docs/architecture/phase-4a-messaging.md`; Modify `docs/architecture/README.md`, `README.md`, `docs/runbooks/resource-baseline.md`

- [ ] **Step 1: Trang kiến trúc** (sơ đồ vẽ tay từ cấu hình và test đã đọc; graphify không thấy luồng Kafka):

Tạo `docs/architecture/phase-4a-messaging.md`:

````markdown
# Giai đoạn 4a: nền thông điệp và seat-inventory qua Kafka

Mục tiêu: seat-inventory nhận lệnh giữ, xác nhận, nhả ghế qua Kafka và trả lời **đúng một lần** dù thông điệp bị giao lại, dù lệnh thất bại, dù tiến trình chết giữa chừng. Booking và payment (4b) chưa tồn tại: lệnh trong test và trong verify script do script gửi tay. Hợp đồng đầy đủ của cả giai đoạn 4 ở docs/adr/0006.

## Vị trí trong hệ thống

```mermaid
flowchart LR
  booking[Booking: giai đoạn 4b]:::later -- seat-inventory.commands --> k[(Kafka)]
  k -- commands --> inv[seat-inventory]
  inv -- replies, facts --> k
  k -. replies .-> booking
  k -. facts .-> rt[realtime: giai đoạn 5]:::later
  inv --> pg[(Postgres: inventory<br/>seat, hold, outbox, processed_messages)]
  classDef later stroke-dasharray: 5 5,color:#888
```

## Một lệnh đi qua hệ thống

```mermaid
sequenceDiagram
  participant K as Kafka (commands)
  participant L as SeatCommandListener
  participant H as SeatCommandHandler
  participant DB as Postgres
  participant R as OutboxRelay
  participant KR as Kafka (replies, facts)
  K->>L: HoldSeats (key = bookingId)
  L->>H: handle(envelope)
  H->>DB: BEGIN
  H->>DB: INSERT processed_messages ON CONFLICT DO NOTHING
  alt đã có (giao lại)
    H->>DB: COMMIT (bỏ qua, không trả lời lần hai)
  else lần đầu
    H->>DB: SAVEPOINT (HoldService chạy NESTED)
    alt hold được
      H->>DB: UPDATE ghế, INSERT hold, INSERT outbox (fact SeatsHeld)
    else lỗi nghiệp vụ
      H->>DB: ROLLBACK TO SAVEPOINT
    end
    H->>DB: INSERT outbox (trả lời SeatsHeld hoặc SeatsHoldFailed)
    H->>DB: COMMIT
  end
  L-->>K: ack offset
  loop mỗi 300 ms
    R->>DB: BEGIN, pg_try_advisory_xact_lock
    R->>DB: SELECT outbox chưa gửi ORDER BY id
    R->>KR: gửi từng bản ghi, chờ ack
    R->>DB: UPDATE sent_at, COMMIT
  end
```

Lỗi kỹ thuật (DB sập, bug) thì **không** có COMMIT: dòng inbox cũng mất, consumer retry tại chỗ 2 lần cách 1 s rồi đẩy sang `seat-inventory.commands.DLT`.

## Sweeper

```mermaid
sequenceDiagram
  participant S as ExpirySweeper (mỗi 5 s)
  participant DB as Postgres
  S->>DB: BEGIN
  S->>DB: SELECT hold ACTIVE quá hạn FOR UPDATE SKIP LOCKED
  S->>DB: nhả ghế (UPDATE ... RETURNING), bump updated_seq
  S->>DB: hold = RELEASED, INSERT outbox (fact SeatsReleased, reason EXPIRED)
  S->>DB: COMMIT
```

Confirm khóa dòng hold trước, sweeper bỏ qua dòng đang bị khóa, nên chỉ một bên thắng. Sweeper sửa việc "version của snapshot không đổi khi hold hết hạn" (ADR 0005) **chỉ từ lúc nó chạy**: trong tối đa một chu kỳ quét snapshot vẫn thấy ghế quá hạn là trống mà version chưa nhảy.

## Phân tầng trong seat-inventory

| Package | Vai trò | Quy tắc (ArchitectureTest) |
|---|---|---|
| app | HoldService, ExpirySweeper, cổng SeatEventPublisher | không biết messaging, Kafka, thư viện libs/messaging |
| messaging | SeatCommandListener, SeatCommandHandler, OutboxSeatEventPublisher, topic, DLT | chỉ package này (và config) được dùng Kafka và libs/messaging; không gọi persistence, web, client |
| persistence | SeatRepository, HoldRepository | như giai đoạn 3 |

## Bản đồ tới code

| Muốn hiểu | Mở |
|---|---|
| Envelope, outbox, relay, inbox | libs/messaging/src/main/java/dev/ticketpool/messaging/ |
| Vì sao handler không bị rollback-only | HoldService (PROPAGATION_NESTED) và SeatCommandHandlerTest |
| Hợp đồng topic, type, mã lỗi | docs/adr/0006-messaging-and-saga-contract.md, SeatMessages.java |
| Chạy thử bằng tay | bash scripts/verify-phase4a.sh |
````

- [ ] **Step 2: `docs/architecture/README.md`.** Thêm hàng này vào bảng đầu (sau hàng phase-3):

```markdown
| [phase-4a-messaging.md](phase-4a-messaging.md) | libs/messaging và seat-inventory qua Kafka | Làm sao lệnh đến đúng một lần, trả lời đúng một lần? |
```

Đổi tiêu đề `## Hệ thống sau giai đoạn 3` thành `## Hệ thống sau giai đoạn 4a` và thay **toàn bộ** khối mermaid dưới nó (từ `flowchart LR` đến `classDef`) và đoạn giải thích ngay sau khối bằng:

````markdown
```mermaid
flowchart LR
  user([Người dùng]) --> web[Web React :5173]
  web -- OIDC PKCE --> kc[Keycloak :8180]
  web -- Bearer JWT --> gw[Gateway :8080]
  gw -- /api/events/** --> cat[event-catalog :8081]
  gw -- /api/inventory/** --> inv[seat-inventory :8082]
  inv -- REST + JWT của organizer --> cat
  cat --> pgc[(Postgres: catalog)]
  inv --> pgi[(Postgres: inventory<br/>seat, hold, outbox, processed_messages)]
  inv <-->|commands, replies, facts| kafka[(Kafka)]
  booking[booking: giai đoạn 4b]:::idle -.-> kafka
  gw -. kiểm chữ ký .-> kc
  cat -. kiểm chữ ký .-> kc
  inv -. kiểm chữ ký .-> kc
  redis[(Redis)]:::idle
  classDef idle stroke-dasharray: 5 5,color:#888
```

Nét đứt: Redis đã chạy trong Compose nhưng chưa service nào dùng; booking (giai đoạn 4b) chưa tồn tại. Kafka chỉ có seat-inventory dùng.
````

Thêm hai hàng vào bảng "Bản đồ nhanh tới code":

```markdown
| Outbox, relay, inbox | libs/messaging/src/main/java/dev/ticketpool/messaging/ |
| Lý do quyết định giai đoạn 4 | docs/adr/ (0006 hợp đồng thông điệp, 0007 lệch kế hoạch 4a) |
```
- [ ] **Step 3: `README.md`.** Bảng Status: thay hàng `| 4 | booking and payment (saga, outbox, Kafka) | next |` bằng ba hàng:

```markdown
| 4a | messaging foundation (outbox, relay, inbox) and seat-inventory over Kafka, expiry sweeper | done |
| 4b | payment and booking: saga with compensation, headless | next |
| 4c | UI hold and pay flow | planned |
```

Mục "Limits and known gaps": thay câu "No payment or booking flow yet (phase 4). Kafka and Redis run in Compose but no service uses them yet. Deferred on purpose and written down: expiry sweeper and events, Redis cache, hold ownership checks, `aud`/`azp` validation." bằng: "No payment or booking flow yet (phase 4b). Only seat-inventory uses Kafka; Redis is unused. Deferred on purpose and written down: Redis cache, hold ownership checks (they belong to booking's REST API), `aud`/`azp` validation, outbox and inbox cleanup. The snapshot version moves when a hold lapses only from the moment the sweeper runs (up to 5 s late). See ADR 0006 and ADR 0007." Thêm mục ngắn "Messaging without lost or duplicated work" (3 đến 5 gạch đầu dòng) nêu **chỉ** những điều đã đo ở Task 1 đến 8 (số test, răng, giới hạn trung thực: `ORDER BY id` của relay không được test chứng minh), kèm dòng `bash scripts/verify-phase4a.sh` trong "Run it". Dùng đúng số liệu từ ADR 0007, không số nào chưa đo.
- [ ] **Step 4: `docs/runbooks/resource-baseline.md`.** Thêm mục "## seat-inventory memory with the Kafka client (phase 4a)" theo đúng khuôn của mục phase 3: ngày đo, phương pháp (copy Task 8 Step 6), bảng `after start / after verify + 300 reads + 200 commands / limit / peak / limit` cho seat-inventory, gateway, event-catalog, kafka, kết luận so với 80 phần trăm kèm nhãn (measured), nêu rõ đây là một mẫu.
- [ ] **Step 5: `graphify update .`** rồi commit:

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "docs: add phase 4a architecture page and update README status and memory baseline

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

### Task 10: Chốt giai đoạn

- [ ] **Step 1: ADR 0007 `docs/adr/0007-phase4a-deviations.md`** (tiếng Việt như ADR 0005; chỉ ghi số đo **thật** của lần thực hiện này). Khung bắt buộc, theo thứ tự:
  1. **Task 1 spike**: ba test (a) (b) (c) và kết nối jOOQ = JdbcClient: đỏ trước, xanh sau, nguyên văn lỗi đỏ; nêu (c) có bị `assumeTrue` bỏ qua không. Nêu phương án dự phòng có cần dùng không.
  2. **Lệch kế hoạch**: mọi chỗ mã trong kế hoạch này phải sửa để chạy (kèm lý do), hoặc "không lệch" cho từng task.
  3. **Bảng răng** (đột biến, test đỏ nào, hoặc **không test nào đỏ**): advisory lock; `ORDER BY id` của relay; NESTED sang REQUIRED; sweeper không SKIP LOCKED; `Inbox` luôn true; bỏ `firstDelivery` ở handler; `addNotRetryableExceptions`. Giá trị đã đo khi lập kế hoạch nằm ở đầu kế hoạch này; ghi giá trị của lần thực hiện, và nếu khác thì nói khác ở đâu.
  4. **Số đo bộ nhớ** từ Task 8 và quyết định kèm theo; thời gian khởi động khi broker chết; `docker stats` kafka.
  5. **Đã biết, hoãn có chủ ý** (nguyên văn): dọn bảng outbox và `processed_messages`; `ORDER BY id` của relay chưa được test chứng minh; thiếu test cho lỗi `id <= max` (id commit không theo thứ tự); `commitRecovered` chưa kiểm sau khởi động lại; facts theo eventId chỉ có thứ tự "tải lại khi nghi ngờ" qua `version`; **một dòng outbox không gửi được chặn toàn bộ relay** (không DLQ cho outbox; biện pháp phòng và vận hành ở ADR 0006 mục 6; spike đã vô tình ghi dòng topic `replies` chưa khai báo, chỉ vô hại vì không ai đọc Kafka ở đó); facts không mang `traceId` (ADR 0006 mục 1); sweeper trễ tối đa một chu kỳ; relay giữ một kết nối DB tối đa `max.block.ms` khi broker chết; `verify-phase4a.sh` và workflow GitHub chạy lần nào, kết quả.
- [ ] **Step 2: Kiểm toàn bộ bằng chứng mới** (không dựa vào lần chạy cũ):

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool && mvn -B test
```

Mong đợi `BUILD SUCCESS`; libs/messaging `Tests run: 21`; seat-inventory `Tests run: 84`; gateway và event-catalog xanh. Rồi `cd web && npm test && npm run typecheck && npm run lint` (web không đổi, chạy để chắc không gãy), `bash scripts/verify-phase1.sh && bash scripts/verify-phase3.sh && bash scripts/verify-phase4a.sh`, và `cd web && npm run e2e` sau khi reset hai DB theo runbook. Cuối cùng `git status --porcelain -- pacts` phải rỗng (4a không đổi hợp đồng REST, file pact giữ nguyên).
- [ ] **Step 3: Interrogate (review đối kháng).** Giao một subagent mới (brief tự đứng được: mục tiêu là *phá* diff của nhánh này; chứa quy tắc graphify; chỉ giữ phát hiện có bằng chứng chạy được: test đỏ, script tái hiện, output lệnh; báo cáo, không tự sửa). Hướng gợi ý, mỗi hướng một test viết thử: gửi cùng `messageId` đồng thời từ hai partition; `HoldSeats` với `bookingId` đã `CONFIRMED`; hold hết hạn đúng lúc `ConfirmSeats`; relay chết giữa gửi và đánh dấu rồi khởi động lại hai bản; seat `facts` mang dữ liệu cá nhân. Sửa từng phát hiện có bằng chứng trong commit riêng, test đỏ trước.
- [ ] **Step 4: PR** (sẵn sàng review, không phải draft; thân tối đa khoảng 40 dòng: Why, What changed, Scope, Tradeoffs, Blast Radius, Verification; bảng dài và log để trong file, link từ thân). Kết thúc thân bằng dòng `🤖 Generated with [Claude Code](https://claude.com/claude-code)`. Không push khi chưa có yêu cầu của người dùng.
- [ ] **Step 5: Commit:**

```bash
git add -A libs services deploy .github scripts docs pom.xml graphify-out 2>/dev/null; git status --short
git commit -m "docs(adr): record phase 4a deviations, teeth and measurements

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

## Self-review

**Spec coverage (spec mục, ADR 0006 mục, nơi hiện thực):**

| Yêu cầu | Task |
|---|---|
| Spec 4.5 outbox cùng transaction, at-least-once | 3, 4 (lệch có chủ ý: một relay, ADR 0006 mục 6) |
| Spec 4.5 consumer idempotent, `processed_messages` cùng transaction | 3 (`Inbox`), 6 (handler) |
| Spec 4.5 khóa partition theo bookingId/eventId | 5 (`SeatMessages`, `OutboxSeatEventPublisher`), 6 |
| Spec 4.5 retry và DLQ cho lỗi kỹ thuật | 6 (retry chặn rồi `.DLT`; lệch retry topic, ADR 0006 mục 7) |
| Spec 4.3 job quét hết hạn `SKIP LOCKED`, phát `SeatsReleased` | 7 |
| Spec 4.7 sự kiện ghế kèm version | 5 (fact trong `HoldService`), 7 |
| Spec 3 "thư viện outbox viết bằng `JdbcClient` thuần" | 2, 3, 4 |
| Spec 7 Testcontainers Kafka và Postgres thật; test đồng thời không `@Transactional`; Pact message | 3 đến 7 (Pact message ở 4b, ADR 0006 mục 10) |
| ADR 0004 hoãn: sweeper và sự kiện; phân quyền chủ hold (thuộc REST của booking, 4b) | 7; ghi ở ADR 0006 mục 2 |
| ADR 0005 known: version snapshot khi hold hết hạn | 7 (chỉ từ lúc sweeper chạy) |
| holdId = bookingId; owner là dữ liệu trong `HoldSeats` | 6 (`HoldSeats.owner`), ADR 0006 mục 2 |
| Mọi lỗi nghiệp vụ thành trả lời (kể cả `HOLD_EXPIRED` khi gửi lại hold đã chết) | 6 (`aDeadHoldReplay...`) |
| Dockerfile `COPY libs/messaging`; workflow `libs/**`; pom gốc có module | 2 |
| Compose: Kafka bootstrap cho seat-inventory, không auto-create, ảnh 3.9.1 | 8 |
| `docker stats` bộ nhớ, đỉnh dưới 80 phần trăm | 8 |
| ArchUnit giữ xanh và mở rộng cho ranh giới `messaging` | 5 |
| docs/architecture trang 4a, README | 9 |
| File pact giữ nguyên | không task nào sửa `pacts/`; Task 10 Step 2 chạy `git status --porcelain -- pacts` phải rỗng |

**Quét chỗ trống:** trước khi báo xong chạy `grep -n "TBD\|TODO\|FIXME\|similar to Task" docs/superpowers/plans/2026-12-20-phase4a-messaging.md docs/adr/0006-messaging-and-saga-contract.md` (khi viết chỉ dòng chứa chính lệnh này khớp). Chỗ cố ý để người thực hiện điền bằng số đo thật: bảng bộ nhớ (Task 8, 9), nội dung ADR 0007 (Task 10), phần README "Messaging" (Task 9); mỗi chỗ có khuôn và nguồn số liệu.

**Nhất quán kiểu và tên:** `Envelope(messageId, type, key, occurredAt, traceId, payload: JsonNode)` dùng nguyên trong `EnvelopeCodec`, `OutboxWriter`, `SeatCommandHandler`, test. `OutboxWriter.write(topic, type, key, payload, traceId)` (5 tham số) được gọi đúng thế trong `OutboxSeatEventPublisher` và handler. `Inbox.firstDelivery(UUID, String)` khớp. `OutboxRelay.LOCK_KEY` dùng trong test. `SeatEventPublisher.seatsHeld/seatsSold(UUID, List<String>, long)` và `seatsReleased(.., ReleaseReason)` khớp `HoldService`, `ExpirySweeper`, `OutboxSeatEventPublisher`. `SeatRepository.release` trả `List<String>` (Task 5) và `HoldService`, `ExpirySweeper` dùng đúng. `HoldService` constructor Task 1 (4 tham số) rồi Task 5 (5 tham số): mọi test dựng `HoldService` bằng `@Autowired`, không `new`. Topic: `seat-inventory.commands|replies|facts|commands.DLT` giống ADR, `SeatMessages`, `SeatTopicsConfig`, test, script. Type: `SeatsHeld, SeatsHoldFailed, SeatsConfirmed, SeatsConfirmFailed, SeatsReleased, SeatsReleaseFailed` (trả lời) và `SeatsHeld, SeatsSold, SeatsReleased` (facts) giống ADR mục 3.

**Rủi ro còn lại, theo mức:** (1) bộ nhớ seat-inventory chưa có số đo với client Kafka, dư địa mỏng (Task 8 quyết theo số đo); (2) `ORDER BY id` của relay và lỗi `id <= max` không có test chứng minh; (3) `verify-phase4a.sh`, workflow GitHub, `commitRecovered` sau khởi động lại, khởi động khi broker chết chưa chạy; (4) test sweeper dựa vào thời gian, có thể không tái hiện đột biến ở mọi lần chạy; (5) một dòng outbox không gửi được chặn toàn bộ relay của service (không có DLQ cho outbox); (6) nhiều context Spring test cùng nghe một group trên một broker (Task 6 Step 5).
