# TicketPool Giai đoạn 3 – seat-inventory: giữ ghế, chống bán trùng Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** Service seat-inventory giữ ghế, xác nhận và nhả ghế **không bao giờ bán trùng** dưới tải đồng thời (có test chứng minh, và chứng minh test có răng); UI sơ đồ ghế tô màu ghế trống / đang giữ / đã bán.

**Architecture:** Spring MVC + jOOQ + Flyway + Postgres (DB inventory). Lõi là HoldService với ba thao tác hold, confirm, release; mỗi thao tác là một câu UPDATE có điều kiện (kèm CTE chọn ghế theo thứ tự cố định FOR UPDATE) và so số dòng bị ảnh hưởng với số ghế yêu cầu, thiếu thì rollback cả giao dịch. Ghế được tạo khi organizer "mở bán" (lấy layout từ event-catalog bằng REST, chuyển tiếp JWT). Mọi quyết định thiết kế ở docs/adr/0004-seat-inventory-design.md; kế hoạch này theo đúng ADR đó.

**Tech Stack:** Java 25, Spring Boot 4.2.1, jOOQ 3.21.10 (codegen bằng DDLDatabase), Flyway 12, Postgres 17, Testcontainers 2.0.5, ArchUnit 1.5.1, Pact JVM 4.7.7 (consumer và provider), React/TypeScript, Vitest, Playwright.

**Điều kiện đầu vào:** nhánh feat/phase3-seat-inventory tách từ master (đã gồm giai đoạn 1 và 2, graph graphify đã commit). JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot". Lệnh compose luôn có --env-file .env. Hook có thể chặn mvn qua Bash: dùng ctx_execute. Múi giờ JVM và -parameters đã nằm ở pom gốc.

**Phiên bản đã kiểm trên Maven Central (2026-12-18):** spring-boot-starter-jooq và spring-boot-starter-restclient 4.2.1; BOM Boot quản lý jooq.version 3.21.10; jooq-codegen-maven, jooq-meta-extensions 3.21.10; au.com.dius.pact.consumer:junit5 4.7.7.
**Chưa kiểm (rủi ro):** DDLDatabase có đọc được migration thật (sequence, default nextval, CHECK với OR, mảng text[]) không (Task 1 là spike, có phương án dự phòng); cú pháp jOOQ WITH ... UPDATE ... FROM ... FOR UPDATE; API Pact JVM consumer 4.7.7 với Boot 4; chữ ký RestClient trong Boot 4.

**Quy ước mọi task (CLAUDE.md):** sau khi sửa code chạy graphify update . và commit các file graphify-out/ thay đổi trong cùng commit của task (hoặc một commit chore ngay sau). Brief subagent nào có khám phá code phải chứa quy tắc graphify (dùng graphify query/def/callers trước grep).

---

## File structure

services/seat-inventory/ (package dev.ticketpool.inventory):
- app/ – SeatKey, Hold, HoldStatus, HoldService, OpenSaleService, SeatSnapshotService, DTO, ngoại lệ nghiệp vụ, CatalogClient (interface), InventoryProperties. Không phụ thuộc web, jOOQ hay HTTP client.
- persistence/ – SeatRepository, HoldRepository (chỉ lớp này dùng mã jOOQ sinh ra).
- client/ – RestCatalogClient (RestClient tới event-catalog).
- web/ – InventoryController, ProblemAdvice.
- config/ – SecurityConfig.
- src/main/resources/db/migration/V1__inventory.sql.
- Mã jOOQ sinh vào target/generated-sources/jooq, package dev.ticketpool.inventory.jooq.
Gateway: route /api/inventory/**. Web: statuses trên SeatMap, polling. scripts/verify-phase3.sh, scripts/demo-inventory.sh, pacts/seat-inventory-event-catalog.json, workflow seat-inventory.yml.

---

### Task 0: Chuẩn bị

- [ ] **Step 1:** git status sạch (ADR 0004 đã commit cùng kế hoạch), nhánh feat/phase3-seat-inventory. Stack compose chạy (5+ container Up); bash scripts/verify-phase1.sh in PASS phase 1.
- [ ] **Step 2:** đọc docs/adr/0004-seat-inventory-design.md; mọi tên mã lỗi dưới đây lấy từ đó.

### Task 1: Spike jOOQ codegen + khung module + sửa Dockerfile hiện có

Mục tiêu: chứng minh codegen chạy không cần DB, trước khi viết logic.

**Files:** Create services/seat-inventory/pom.xml, src/main/resources/db/migration/V1__inventory.sql, src/main/java/dev/ticketpool/inventory/SeatInventoryApplication.java, src/main/resources/application.yaml; Modify pom.xml (module), services/gateway/Dockerfile, services/event-catalog/Dockerfile

- [ ] **Step 1: Thêm module** vào pom.xml gốc: <module>services/seat-inventory</module>

- [ ] **Step 2: V1__inventory.sql**

```sql
create sequence seat_change_seq;

create table seat (
  event_id        uuid        not null,
  section_code    varchar(20) not null,
  row_label       varchar(20) not null,
  seat_number     int         not null check (seat_number >= 1),
  section_order   int         not null,
  row_order       int         not null,
  status          varchar(10) not null check (status in ('AVAILABLE', 'HELD', 'SOLD')),
  hold_id         uuid,
  hold_expires_at timestamptz,
  updated_seq     bigint      not null default nextval('seat_change_seq'),
  primary key (event_id, section_code, row_label, seat_number),
  check (
    (status = 'AVAILABLE' and hold_id is null and hold_expires_at is null)
    or (status = 'HELD' and hold_id is not null and hold_expires_at is not null)
    or (status = 'SOLD' and hold_id is not null and hold_expires_at is null)
  )
);

create index seat_event_seq on seat (event_id, updated_seq);
create index seat_hold on seat (hold_id) where hold_id is not null;

create table hold (
  hold_id    uuid primary key,
  event_id   uuid         not null,
  owner      varchar(100) not null,
  seat_keys  text[]       not null,
  status     varchar(10)  not null check (status in ('ACTIVE', 'CONFIRMED', 'RELEASED')),
  expires_at timestamptz  not null,
  created_at timestamptz  not null default now()
);
```
Các ràng buộc CHECK làm trạng thái không hợp lệ không biểu diễn được ngay ở DB (CLAUDE.md §3).

- [ ] **Step 3: services/seat-inventory/pom.xml**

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
  <artifactId>seat-inventory</artifactId>

  <properties>
    <jooq.version>3.21.10</jooq.version>
    <pact.version>4.7.7</pact.version>
  </properties>

  <dependencies>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-jooq</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-flyway</artifactId></dependency>
    <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-database-postgresql</artifactId></dependency>
    <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><scope>runtime</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-oauth2-resource-server</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-actuator</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-restclient</artifactId></dependency>

    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc-test</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-testcontainers</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-postgresql</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-junit-jupiter</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-test</artifactId><scope>test</scope></dependency>
    <dependency><groupId>com.tngtech.archunit</groupId><artifactId>archunit-junit5</artifactId><scope>test</scope></dependency>
    <dependency><groupId>au.com.dius.pact.consumer</groupId><artifactId>junit5</artifactId><version>${pact.version}</version><scope>test</scope></dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.jooq</groupId>
        <artifactId>jooq-codegen-maven</artifactId>
        <version>${jooq.version}</version>
        <dependencies>
          <dependency>
            <groupId>org.jooq</groupId>
            <artifactId>jooq-meta-extensions</artifactId>
            <version>${jooq.version}</version>
          </dependency>
        </dependencies>
        <executions>
          <execution>
            <id>generate-jooq</id>
            <phase>generate-sources</phase>
            <goals><goal>generate</goal></goals>
            <configuration>
              <generator>
                <database>
                  <name>org.jooq.meta.extensions.ddl.DDLDatabase</name>
                  <properties>
                    <property><key>scripts</key><value>src/main/resources/db/migration/*.sql</value></property>
                    <property><key>sort</key><value>flyway</value></property>
                    <property><key>unqualifiedSchema</key><value>none</value></property>
                    <property><key>defaultNameCase</key><value>lower</value></property>
                  </properties>
                </database>
                <target>
                  <packageName>dev.ticketpool.inventory.jooq</packageName>
                  <directory>target/generated-sources/jooq</directory>
                </target>
              </generator>
            </configuration>
          </execution>
        </executions>
      </plugin>
      <plugin>
        <groupId>org.apache.maven.plugins</groupId>
        <artifactId>maven-surefire-plugin</artifactId>
        <configuration>
          <systemPropertyVariables>
            <pact.rootDir>../../pacts</pact.rootDir>
          </systemPropertyVariables>
        </configuration>
      </plugin>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
```
(Nếu root pom đã khai báo surefire trong pluginManagement với argLine, cấu hình ở đây chỉ thêm systemPropertyVariables; kiểm argLine UTC vẫn còn hiệu lực.)

- [ ] **Step 4: SeatInventoryApplication.java và application.yaml**

```java
package dev.ticketpool.inventory;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SeatInventoryApplication {
  public static void main(String[] args) {
    SpringApplication.run(SeatInventoryApplication.class, args);
  }
}
```
```yaml
server:
  port: 8082
spring:
  application:
    name: seat-inventory
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/inventory}
    username: ${DB_USER:inventory}
    password: ${DB_PASSWORD}
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER:http://localhost:8180/realms/ticketpool}
          jwk-set-uri: ${KEYCLOAK_JWKS:http://localhost:8180/realms/ticketpool/protocol/openid-connect/certs}
inventory:
  catalog-url: ${CATALOG_URL:http://localhost:8081}
  hold-ttl: PT10M
  max-seats-per-hold: 8
  catalog-timeout: PT2S
management:
  endpoints:
    web:
      exposure:
        include: health
  endpoint:
    health:
      probes:
        enabled: true
```

- [ ] **Step 5: Chạy spike**

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"; export PATH="$JAVA_HOME/bin:$PATH"
mvn -q -B -pl services/seat-inventory generate-sources
ls services/seat-inventory/target/generated-sources/jooq/dev/ticketpool/inventory/jooq/
```
Expected: có Tables.java, tables/Seat.java, tables/Hold.java. Kiểm thêm Seat có trường EVENT_ID, STATUS, HOLD_EXPIRES_AT, UPDATED_SEQ và Hold có SEAT_KEYS kiểu String[].
**Nếu DDLDatabase lỗi** (không đọc được sequence/default nextval/CHECK/text[]): thử các thuộc tính của DDLDatabase (parseDialect=POSTGRES, parseUnknownFunctions=IGNORE hoặc tương đương theo tài liệu jOOQ 3.21); nếu vẫn không được, phương án dự phòng: sinh mã một lần (chạy codegen với Testcontainers hoặc DB cục bộ), commit vào src/main/generated/java, thêm vào build-helper, ghi vào docs/adr/0005-phase3-deviations.md, và đưa bước "regenerate" vào docs/runbooks. Không được chuyển sang cách cần Docker lúc docker build.

- [ ] **Step 6: Sửa Dockerfile hiện có** (root pom giờ liệt kê module mới; nếu thiếu COPY pom thì Maven báo "child module does not exist"). Trong services/gateway/Dockerfile và services/event-catalog/Dockerfile thêm dòng ngay sau dòng COPY pom của event-catalog:
```dockerfile
COPY services/seat-inventory/pom.xml services/seat-inventory/pom.xml
```
Kiểm bằng docker build -f services/gateway/Dockerfile -t ticketpool/gateway:dev . và tương tự cho event-catalog. Expected: cả hai build thành công.

- [ ] **Step 7: Commit** git add pom.xml services && git commit -m "build(seat-inventory): add module skeleton, schema and jooq codegen" (kèm graphify update . nếu thay đổi graph).

### Task 2: Kiểu miền, repository, hold (TDD)

**Files:** Create dưới src/main/java/dev/ticketpool/inventory/: app/{SeatKey,HoldStatus,Hold,HoldService,InventoryProperties}.java, app/ngoại lệ (xem Step 2), persistence/{SeatRepository,HoldRepository}.java. Test: src/test/java/dev/ticketpool/inventory/{TestcontainersConfig,InventoryIntegrationTest,HoldServiceTest}.java

- [ ] **Step 1: Hạ tầng test.** TestcontainersConfig.java (giống event-catalog):

```java
package dev.ticketpool.inventory;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer("postgres:17");
  }
}
```

InventoryIntegrationTest.java (lớp cơ sở; KHÔNG dùng @Transactional trên test, dữ liệu phải commit thật để các luồng thấy):

```java
package dev.ticketpool.inventory;

import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = "spring.datasource.hikari.maximum-pool-size=40")
@Import({TestcontainersConfig.class, FakeCatalogConfig.class})
abstract class InventoryIntegrationTest {

  @Autowired protected JdbcTemplate jdbc;

  @BeforeEach
  void cleanDatabase() {
    jdbc.execute("truncate table seat, hold");
  }

  /** Khu A: hàng 1, 2 mỗi hàng 10 ghế; khu B: hàng 1 có 8 ghế. Tổng 28 ghế, tất cả AVAILABLE. */
  protected UUID openEvent() {
    UUID eventId = UUID.randomUUID();
    jdbc.update("""
        insert into seat (event_id, section_code, row_label, seat_number, section_order, row_order, status)
        select ?::uuid, 'A', r::text, n, 1, r, 'AVAILABLE'
        from generate_series(1, 2) r, generate_series(1, 10) n
        """, eventId);
    jdbc.update("""
        insert into seat (event_id, section_code, row_label, seat_number, section_order, row_order, status)
        select ?::uuid, 'B', '1', n, 2, 1, 'AVAILABLE' from generate_series(1, 8) n
        """, eventId);
    return eventId;
  }

  protected String seatStatus(UUID eventId, String seatKey) {
    String[] p = seatKey.split(":");
    return jdbc.queryForObject(
        "select status from seat where event_id = ?::uuid and section_code = ? and row_label = ? and seat_number = ?",
        String.class, eventId, p[0], p[1], Integer.parseInt(p[2]));
  }

  protected UUID seatHoldId(UUID eventId, String seatKey) {
    String[] p = seatKey.split(":");
    return jdbc.queryForObject(
        "select hold_id from seat where event_id = ?::uuid and section_code = ? and row_label = ? and seat_number = ?",
        UUID.class, eventId, p[0], p[1], Integer.parseInt(p[2]));
  }

  /** Lùi thời gian hết hạn của hold về quá khứ: test không dùng sleep. */
  protected void expireHold(UUID holdId) {
    jdbc.update("update seat set hold_expires_at = now() - interval '1 second' where hold_id = ?::uuid and status = 'HELD'", holdId);
    jdbc.update("update hold set expires_at = now() - interval '1 second' where hold_id = ?::uuid", holdId);
  }

  protected int holdRows() {
    return jdbc.queryForObject("select count(*) from hold", Integer.class);
  }
}
```

FakeCatalogConfig.java (cần ở Task 6; tạo sớm để lớp cơ sở biên dịch — nội dung đầy đủ ở Task 6 Step 1; ở Task 2 để rỗng):
```java
package dev.ticketpool.inventory;

import org.springframework.boot.test.context.TestConfiguration;

@TestConfiguration(proxyBeanMethods = false)
class FakeCatalogConfig {}
```

- [ ] **Step 2: Viết test fail trước** HoldServiceTest.java (phần hold; Task 3 thêm confirm/release vào cùng file):

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldIdReusedException;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.HoldStatus;
import dev.ticketpool.inventory.app.InvalidSeatRequestException;
import dev.ticketpool.inventory.app.SeatAlreadyHeldException;
import dev.ticketpool.inventory.app.SeatNotFoundException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class HoldServiceTest extends InventoryIntegrationTest {

  @Autowired HoldService service;

  @Test
  void holdsAvailableSeats() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();

    Hold hold = service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    assertThat(hold.status()).isEqualTo(HoldStatus.ACTIVE);
    assertThat(hold.seatKeys()).containsExactly("A:1:1", "A:1:2");
    assertThat(hold.expiresAt()).isAfter(java.time.Instant.now());
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(seatHoldId(event, "A:1:2")).isEqualTo(holdId);
    assertThat(seatStatus(event, "A:1:3")).isEqualTo("AVAILABLE");
  }

  @Test
  void holdIsAllOrNothingAndLeavesNoHoldRowBehind() {
    UUID event = openEvent();
    service.hold(UUID.randomUUID(), event, "bob", List.of("A:1:2"));

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1", "A:1:2", "A:1:3")))
        .isInstanceOf(SeatAlreadyHeldException.class)
        .extracting("code").isEqualTo("SEAT_ALREADY_HELD");

    assertThat(seatStatus(event, "A:1:1")).as("ghế còn trống của người thua không được bị giữ").isEqualTo("AVAILABLE");
    assertThat(seatStatus(event, "A:1:3")).isEqualTo("AVAILABLE");
    assertThat(holdRows()).as("chỉ còn hold của bob").isEqualTo(1);
  }

  @Test
  void conflictReportsWhichSeatsAreUnavailable() {
    UUID event = openEvent();
    service.hold(UUID.randomUUID(), event, "bob", List.of("A:1:2"));

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1", "A:1:2")))
        .isInstanceOfSatisfying(SeatAlreadyHeldException.class,
            e -> assertThat(e.unavailableSeats()).containsExactly("A:1:2"));
  }

  @Test
  void unknownSeatIsNotFoundAndNothingIsHeld() {
    UUID event = openEvent();

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1", "A:9:9")))
        .isInstanceOf(SeatNotFoundException.class)
        .extracting("code").isEqualTo("SEAT_NOT_FOUND");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
  }

  @Test
  void rejectsDuplicateEmptyOversizedAndMalformedRequests() {
    UUID event = openEvent();

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of("A:1:1", "A:1:1")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of()))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a",
            List.of("A:1:1", "A:1:2", "A:1:3", "A:1:4", "A:1:5", "A:1:6", "A:1:7", "A:1:8", "A:1:9")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of("not-a-seat")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of("A:1:0")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThat(holdRows()).isZero();
  }

  @Test
  void expiredHoldCanBeTakenByAnotherCustomer() {
    UUID event = openEvent();
    UUID first = UUID.randomUUID();
    service.hold(first, event, "alice", List.of("A:1:1"));
    expireHold(first);

    UUID second = UUID.randomUUID();
    service.hold(second, event, "bob", List.of("A:1:1"));

    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(second);
  }

  @Test
  void retryWithSameHoldIdReturnsTheOriginalHold() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    Hold original = service.hold(holdId, event, "alice", List.of("A:1:2", "A:1:1"));

    Hold retry = service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    assertThat(retry).isEqualTo(original);
    assertThat(holdRows()).isEqualTo(1);
  }

  @Test
  void sameHoldIdWithDifferentSeatsIsRejected() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));

    assertThatThrownBy(() -> service.hold(holdId, event, "alice", List.of("A:1:2")))
        .isInstanceOf(HoldIdReusedException.class)
        .extracting("code").isEqualTo("HOLD_ID_REUSED");
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
  }
}
```

- [ ] **Step 3: Chạy, xác nhận fail:** mvn -q -B -pl services/seat-inventory test. Expected: lỗi biên dịch (chưa có lớp).

- [ ] **Step 4: Cài đặt app/ (kiểu và ngoại lệ).**

SeatKey.java:
```java
package dev.ticketpool.inventory.app;

public record SeatKey(String sectionCode, String rowLabel, int seatNumber) {

  public static SeatKey parse(String key) {
    String[] parts = key == null ? new String[0] : key.split(":", -1);
    if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank()) {
      throw new InvalidSeatRequestException("Malformed seat key: " + key);
    }
    int number;
    try {
      number = Integer.parseInt(parts[2]);
    } catch (NumberFormatException e) {
      throw new InvalidSeatRequestException("Malformed seat key: " + key);
    }
    if (number < 1) {
      throw new InvalidSeatRequestException("Seat number must be at least 1: " + key);
    }
    return new SeatKey(parts[0], parts[1], number);
  }

  public String value() {
    return sectionCode + ":" + rowLabel + ":" + seatNumber;
  }
}
```

HoldStatus.java, Hold.java:
```java
package dev.ticketpool.inventory.app;

public enum HoldStatus { ACTIVE, CONFIRMED, RELEASED }
```
```java
package dev.ticketpool.inventory.app;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record Hold(UUID holdId, UUID eventId, String owner, List<String> seatKeys, HoldStatus status, Instant expiresAt) {}
```

InventoryProperties.java:
```java
package dev.ticketpool.inventory.app;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("inventory")
public record InventoryProperties(String catalogUrl, Duration holdTtl, int maxSeatsPerHold, Duration catalogTimeout) {}
```

Ngoại lệ nghiệp vụ (mỗi lớp một file, cùng package app). Lớp cơ sở để web ánh xạ thống nhất:
```java
package dev.ticketpool.inventory.app;

public abstract class InventoryException extends RuntimeException {
  private final String code;

  protected InventoryException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String code() { return code; }
}
```
```java
package dev.ticketpool.inventory.app;

import java.util.List;

public class SeatAlreadyHeldException extends InventoryException {
  private final List<String> unavailableSeats;

  public SeatAlreadyHeldException(List<String> unavailableSeats) {
    super("SEAT_ALREADY_HELD", "One or more seats are not available");
    this.unavailableSeats = unavailableSeats;
  }

  public List<String> unavailableSeats() { return unavailableSeats; }
}
```
```java
package dev.ticketpool.inventory.app;

import java.util.List;

public class SeatNotFoundException extends InventoryException {
  private final List<String> missingSeats;

  public SeatNotFoundException(List<String> missingSeats) {
    super("SEAT_NOT_FOUND", "One or more seats do not exist for this event");
    this.missingSeats = missingSeats;
  }

  public List<String> missingSeats() { return missingSeats; }
}
```
```java
package dev.ticketpool.inventory.app;

public class InvalidSeatRequestException extends InventoryException {
  public InvalidSeatRequestException(String message) {
    super("INVALID_SEAT_REQUEST", message);
  }
}
```
```java
package dev.ticketpool.inventory.app;

public class HoldIdReusedException extends InventoryException {
  public HoldIdReusedException() {
    super("HOLD_ID_REUSED", "Hold id was already used for a different request");
  }
}
```
```java
package dev.ticketpool.inventory.app;

public class HoldExpiredException extends InventoryException {
  public HoldExpiredException() {
    super("HOLD_EXPIRED", "Hold is expired, released, or its seats were taken by someone else");
  }
}
```
```java
package dev.ticketpool.inventory.app;

public class HoldNotFoundException extends InventoryException {
  public HoldNotFoundException() {
    super("HOLD_NOT_FOUND", "Hold does not exist");
  }
}
```
```java
package dev.ticketpool.inventory.app;

public class HoldAlreadyConfirmedException extends InventoryException {
  public HoldAlreadyConfirmedException() {
    super("HOLD_ALREADY_CONFIRMED", "Hold is already confirmed and cannot be released");
  }
}
```

- [ ] **Step 5: Cài đặt persistence/.** SeatRepository.java (dùng mã jOOQ sinh ra; nếu cú pháp CTE/UPDATE FROM khác, sửa theo tài liệu jOOQ 3.21 và ghi vào ADR 0005; ngữ nghĩa SQL phải giữ nguyên như comment):

```java
package dev.ticketpool.inventory.persistence;

import static dev.ticketpool.inventory.jooq.Tables.SEAT;

import dev.ticketpool.inventory.app.SeatKey;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.jooq.CommonTableExpression;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.Record3;
import org.jooq.Row3;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;

@Repository
public class SeatRepository {

  public record SeatRow(String sectionCode, String rowLabel, int sectionOrder, int rowOrder, int seatNumber, String status) {}

  public record NewSeat(String sectionCode, String rowLabel, int sectionOrder, int rowOrder, int seatNumber) {}

  private final DSLContext dsl;

  public SeatRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  private static Field<java.time.OffsetDateTime> expiryIn(Duration ttl) {
    return DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(ttl.toSeconds()));
  }

  private static Field<Long> nextSeq() {
    return DSL.field("nextval('seat_change_seq')", SQLDataType.BIGINT);
  }

  private static List<Row3<String, String, Integer>> rows(List<SeatKey> keys) {
    return keys.stream().map(k -> DSL.row(k.sectionCode(), k.rowLabel(), k.seatNumber())).toList();
  }

  /** Số ghế mới được tạo; ghế đã có thì bỏ qua (mở bán idempotent). */
  public int insertAll(UUID eventId, List<NewSeat> seats) {
    int created = 0;
    for (NewSeat s : seats) {
      created += dsl.insertInto(SEAT)
          .columns(SEAT.EVENT_ID, SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER, SEAT.SECTION_ORDER, SEAT.ROW_ORDER, SEAT.STATUS)
          .values(eventId, s.sectionCode(), s.rowLabel(), s.seatNumber(), s.sectionOrder(), s.rowOrder(), "AVAILABLE")
          .onConflictDoNothing()
          .execute();
    }
    return created;
  }

  /**
   * Một câu lệnh: chọn ghế đủ điều kiện (AVAILABLE, hoặc HELD đã quá hạn) theo thứ tự cố định FOR UPDATE,
   * rồi đổi sang HELD. Trả số dòng bị ảnh hưởng; bên gọi so với số ghế yêu cầu.
   */
  public int hold(UUID eventId, List<SeatKey> keys, UUID holdId, Duration ttl) {
    CommonTableExpression<Record3<String, String, Integer>> picked = DSL.name("picked").as(
        DSL.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .from(SEAT)
            .where(SEAT.EVENT_ID.eq(eventId))
            .and(DSL.row(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER).in(rows(keys)))
            .and(SEAT.STATUS.eq("AVAILABLE")
                .or(SEAT.STATUS.eq("HELD").and(SEAT.HOLD_EXPIRES_AT.le(DSL.currentOffsetDateTime()))))
            .orderBy(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .forUpdate());
    return dsl.with(picked)
        .update(SEAT)
        .set(SEAT.STATUS, "HELD")
        .set(SEAT.HOLD_ID, holdId)
        .set(SEAT.HOLD_EXPIRES_AT, expiryIn(ttl))
        .set(SEAT.UPDATED_SEQ, nextSeq())
        .from(picked)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(SEAT.SECTION_CODE.eq(picked.field(SEAT.SECTION_CODE)))
        .and(SEAT.ROW_LABEL.eq(picked.field(SEAT.ROW_LABEL)))
        .and(SEAT.SEAT_NUMBER.eq(picked.field(SEAT.SEAT_NUMBER)))
        .execute();
  }

  /** HELD chưa hết hạn của đúng hold này sang SOLD. Số dòng phải bằng số ghế của hold. */
  public int confirm(UUID eventId, UUID holdId) {
    CommonTableExpression<Record3<String, String, Integer>> picked = DSL.name("picked").as(
        DSL.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .from(SEAT)
            .where(SEAT.EVENT_ID.eq(eventId))
            .and(SEAT.HOLD_ID.eq(holdId))
            .and(SEAT.STATUS.eq("HELD"))
            .and(SEAT.HOLD_EXPIRES_AT.gt(DSL.currentOffsetDateTime()))
            .orderBy(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .forUpdate());
    return dsl.with(picked)
        .update(SEAT)
        .set(SEAT.STATUS, "SOLD")
        .setNull(SEAT.HOLD_EXPIRES_AT)
        .set(SEAT.UPDATED_SEQ, nextSeq())
        .from(picked)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(SEAT.SECTION_CODE.eq(picked.field(SEAT.SECTION_CODE)))
        .and(SEAT.ROW_LABEL.eq(picked.field(SEAT.ROW_LABEL)))
        .and(SEAT.SEAT_NUMBER.eq(picked.field(SEAT.SEAT_NUMBER)))
        .execute();
  }

  /** Nhả các ghế còn HELD của đúng hold này (kể cả đã quá hạn nhưng chưa bị ai giữ lại). */
  public int release(UUID eventId, UUID holdId) {
    CommonTableExpression<Record3<String, String, Integer>> picked = DSL.name("picked").as(
        DSL.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .from(SEAT)
            .where(SEAT.EVENT_ID.eq(eventId))
            .and(SEAT.HOLD_ID.eq(holdId))
            .and(SEAT.STATUS.eq("HELD"))
            .orderBy(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
            .forUpdate());
    return dsl.with(picked)
        .update(SEAT)
        .set(SEAT.STATUS, "AVAILABLE")
        .setNull(SEAT.HOLD_ID)
        .setNull(SEAT.HOLD_EXPIRES_AT)
        .set(SEAT.UPDATED_SEQ, nextSeq())
        .from(picked)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(SEAT.SECTION_CODE.eq(picked.field(SEAT.SECTION_CODE)))
        .and(SEAT.ROW_LABEL.eq(picked.field(SEAT.ROW_LABEL)))
        .and(SEAT.SEAT_NUMBER.eq(picked.field(SEAT.SEAT_NUMBER)))
        .execute();
  }

  /** Các khóa không tồn tại cho sự kiện này (dùng sau khi hold thiếu dòng, để phân biệt "không có" và "đã bị giữ"). */
  public List<String> missing(UUID eventId, List<SeatKey> keys) {
    var existing = dsl.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
        .from(SEAT)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(DSL.row(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER).in(rows(keys)))
        .fetch(r -> new SeatKey(r.value1(), r.value2(), r.value3()));
    return keys.stream().filter(k -> !existing.contains(k)).map(SeatKey::value).toList();
  }

  /** Các ghế trong danh sách hiện không giữ được (SOLD hoặc HELD chưa hết hạn). */
  public List<String> unavailable(UUID eventId, List<SeatKey> keys) {
    return dsl.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
        .from(SEAT)
        .where(SEAT.EVENT_ID.eq(eventId))
        .and(DSL.row(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER).in(rows(keys)))
        .and(SEAT.STATUS.eq("SOLD")
            .or(SEAT.STATUS.eq("HELD").and(SEAT.HOLD_EXPIRES_AT.gt(DSL.currentOffsetDateTime()))))
        .orderBy(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SEAT_NUMBER)
        .fetch(r -> new SeatKey(r.value1(), r.value2(), r.value3()).value());
  }

  /** Trạng thái hiệu lực: HELD đã quá hạn tính là AVAILABLE. Sắp xếp theo section_order, row_order, seat_number. */
  public List<SeatRow> snapshot(UUID eventId) {
    Field<String> effective = DSL.case_()
        .when(SEAT.STATUS.eq("HELD").and(SEAT.HOLD_EXPIRES_AT.le(DSL.currentOffsetDateTime())), DSL.inline("AVAILABLE"))
        .else_(SEAT.STATUS);
    return dsl.select(SEAT.SECTION_CODE, SEAT.ROW_LABEL, SEAT.SECTION_ORDER, SEAT.ROW_ORDER, SEAT.SEAT_NUMBER, effective)
        .from(SEAT)
        .where(SEAT.EVENT_ID.eq(eventId))
        .orderBy(SEAT.SECTION_ORDER, SEAT.ROW_ORDER, SEAT.SEAT_NUMBER)
        .fetch(r -> new SeatRow(r.value1(), r.value2(), r.value3(), r.value4(), r.value5(), r.value6()));
  }

  public long version(UUID eventId) {
    Long max = dsl.select(DSL.max(SEAT.UPDATED_SEQ)).from(SEAT).where(SEAT.EVENT_ID.eq(eventId)).fetchOne(0, Long.class);
    return max == null ? 0 : max;
  }
}
```

HoldRepository.java:
```java
package dev.ticketpool.inventory.persistence;

import static dev.ticketpool.inventory.jooq.Tables.HOLD;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldStatus;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;

@Repository
public class HoldRepository {

  private final DSLContext dsl;

  public HoldRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  /** 1 nếu tạo mới, 0 nếu holdId đã tồn tại (gửi lại). seatKeys phải đã sắp xếp. */
  public int insertIfAbsent(UUID holdId, UUID eventId, String owner, List<String> sortedSeatKeys, Duration ttl) {
    Field<java.time.OffsetDateTime> expiry =
        DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(ttl.toSeconds()));
    return dsl.insertInto(HOLD)
        .columns(HOLD.HOLD_ID, HOLD.EVENT_ID, HOLD.OWNER, HOLD.SEAT_KEYS, HOLD.STATUS, HOLD.EXPIRES_AT)
        .values(DSL.val(holdId), DSL.val(eventId), DSL.val(owner), DSL.val(sortedSeatKeys.toArray(String[]::new)),
            DSL.val(HoldStatus.ACTIVE.name()), expiry)
        .onConflict(HOLD.HOLD_ID).doNothing()
        .execute();
  }

  public Optional<Hold> find(UUID holdId) {
    return dsl.selectFrom(HOLD).where(HOLD.HOLD_ID.eq(holdId)).fetchOptional(HoldRepository::toHold);
  }

  /** Khóa dòng hold để tuần tự hóa confirm/release của cùng một hold. */
  public Optional<Hold> findForUpdate(UUID holdId) {
    return dsl.selectFrom(HOLD).where(HOLD.HOLD_ID.eq(holdId)).forUpdate().fetchOptional(HoldRepository::toHold);
  }

  public void setStatus(UUID holdId, HoldStatus status) {
    dsl.update(HOLD).set(HOLD.STATUS, status.name()).where(HOLD.HOLD_ID.eq(holdId)).execute();
  }

  private static Hold toHold(org.jooq.Record r) {
    return new Hold(
        r.get(HOLD.HOLD_ID), r.get(HOLD.EVENT_ID), r.get(HOLD.OWNER),
        List.copyOf(Arrays.asList(r.get(HOLD.SEAT_KEYS))),
        HoldStatus.valueOf(r.get(HOLD.STATUS)), r.get(HOLD.EXPIRES_AT).toInstant());
  }
}
```

- [ ] **Step 6: HoldService.java (phần hold; Task 3 thêm confirm và release)**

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
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class HoldService {

  private final SeatRepository seats;
  private final HoldRepository holds;
  private final TransactionTemplate tx;
  private final InventoryProperties properties;

  public HoldService(SeatRepository seats, HoldRepository holds, TransactionTemplate tx, InventoryProperties properties) {
    this.seats = seats;
    this.holds = holds;
    this.tx = tx;
    this.properties = properties;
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
      return existing;
    }
    int updated = seats.hold(eventId, keys, holdId, properties.holdTtl());
    if (updated != keys.size()) {
      List<String> missing = seats.missing(eventId, keys);
      if (!missing.isEmpty()) {
        throw new SeatNotFoundException(missing);
      }
      throw new SeatAlreadyHeldException(seats.unavailable(eventId, keys));
    }
    return holds.find(holdId).orElseThrow();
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
Ngoại lệ ném trong tx.execute làm TransactionTemplate rollback toàn bộ (kể cả dòng hold vừa chèn) rồi ném lại nguyên ngoại lệ.

- [ ] **Step 7: Chạy** mvn -q -B -pl services/seat-inventory test. Expected: HoldServiceTest 8 test pass. Nếu mã jOOQ không biên dịch hay SQL sinh ra sai, sửa tối thiểu và ghi docs/adr/0005-phase3-deviations.md (tạo nếu chưa có). In SQL thật (logging org.jooq.tools.LoggerListener ở DEBUG hoặc dsl.renderInlined) và dán câu UPDATE đã render vào ADR 0005 để có bằng chứng về dạng CTE FOR UPDATE.
- [ ] **Step 8: Commit** git add services/seat-inventory && git commit -m "feat(seat-inventory): hold seats with atomic conditional update" (kèm graphify update .)

### Task 3: Confirm và release (TDD)

**Files:** Modify app/HoldService.java; Test: HoldServiceTest.java (thêm test)

- [ ] **Step 1: Thêm test fail trước** vào cuối HoldServiceTest.java (import thêm HoldAlreadyConfirmedException, HoldExpiredException, HoldNotFoundException):

```java
  @Test
  void confirmTurnsHeldSeatsIntoSold() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    Hold confirmed = service.confirm(holdId);

    assertThat(confirmed.status()).isEqualTo(HoldStatus.CONFIRMED);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("SOLD");
  }

  @Test
  void confirmIsIdempotent() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    Hold first = service.confirm(holdId);

    Hold replay = service.confirm(holdId);

    assertThat(replay).isEqualTo(first);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
  }

  @Test
  void confirmAfterExpiryIsRejectedAndNothingIsSold() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(holdId);

    assertThatThrownBy(() -> service.confirm(holdId))
        .isInstanceOf(HoldExpiredException.class)
        .extracting("code").isEqualTo("HOLD_EXPIRED");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
  }

  @Test
  void confirmAfterSomeoneElseReHeldTheSeatIsRejectedAndTheirHoldSurvives() {
    UUID event = openEvent();
    UUID aliceHold = UUID.randomUUID();
    UUID bobHold = UUID.randomUUID();
    service.hold(aliceHold, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(aliceHold);
    service.hold(bobHold, event, "bob", List.of("A:1:2"));

    assertThatThrownBy(() -> service.confirm(aliceHold)).isInstanceOf(HoldExpiredException.class);

    assertThat(seatHoldId(event, "A:1:2")).isEqualTo(bobHold);
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("HELD");
    assertThat(seatStatus(event, "A:1:1")).as("không bán ghế nào của hold đã hết hạn").isNotEqualTo("SOLD");
  }

  @Test
  void confirmUnknownHoldIsNotFound() {
    assertThatThrownBy(() -> service.confirm(UUID.randomUUID()))
        .isInstanceOf(HoldNotFoundException.class)
        .extracting("code").isEqualTo("HOLD_NOT_FOUND");
  }

  @Test
  void releaseFreesTheSeatsAndIsIdempotent() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    service.release(holdId);
    service.release(holdId);

    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
    UUID other = UUID.randomUUID();
    service.hold(other, event, "bob", List.of("A:1:1"));
    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(other);
  }

  @Test
  void releaseOfUnknownHoldIsANoOp() {
    service.release(UUID.randomUUID());
  }

  @Test
  void releaseDoesNotTouchSeatsThatAnotherHoldNowOwns() {
    UUID event = openEvent();
    UUID aliceHold = UUID.randomUUID();
    UUID bobHold = UUID.randomUUID();
    service.hold(aliceHold, event, "alice", List.of("A:1:1"));
    expireHold(aliceHold);
    service.hold(bobHold, event, "bob", List.of("A:1:1"));

    service.release(aliceHold);

    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(bobHold);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
  }

  @Test
  void releaseOfConfirmedHoldIsRejected() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    service.confirm(holdId);

    assertThatThrownBy(() -> service.release(holdId))
        .isInstanceOf(HoldAlreadyConfirmedException.class)
        .extracting("code").isEqualTo("HOLD_ALREADY_CONFIRMED");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
  }

  @Test
  void confirmAfterReleaseIsRejected() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    service.release(holdId);

    assertThatThrownBy(() -> service.confirm(holdId)).isInstanceOf(HoldExpiredException.class);
  }
```

- [ ] **Step 2:** mvn -q -B -pl services/seat-inventory test -Dtest=HoldServiceTest. Expected: lỗi biên dịch (chưa có confirm, release).

- [ ] **Step 3: Cài đặt** thêm vào HoldService.java:

```java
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
      seats.release(hold.eventId(), holdId);
      holds.setStatus(holdId, HoldStatus.RELEASED);
    });
  }
```
Lưu ý thứ tự khóa: confirm/release khóa dòng hold rồi mới tới ghế; hold chèn dòng hold rồi mới tới ghế. Cùng thứ tự nên không deadlock giữa hai loại thao tác.

- [ ] **Step 4:** chạy lại. Expected: HoldServiceTest 18 test pass (8 + 10).
- [ ] **Step 5: Commit** git add services/seat-inventory && git commit -m "feat(seat-inventory): confirm and release holds" (kèm graphify update .)

### Task 4: Đọc trạng thái ghế và version (TDD)

**Files:** Create app/{SeatSnapshot,SeatSnapshotService,EventNotOpenException}.java; Test: SeatSnapshotServiceTest.java

- [ ] **Step 1: Test fail trước**

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.inventory.app.EventNotOpenException;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.SeatSnapshot;
import dev.ticketpool.inventory.app.SeatSnapshotService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class SeatSnapshotServiceTest extends InventoryIntegrationTest {

  @Autowired SeatSnapshotService snapshots;
  @Autowired HoldService holds;

  @Test
  void rendersOneStatusCharacterPerSeatInLayoutOrder() {
    UUID event = openEvent();
    UUID h = UUID.randomUUID();
    holds.hold(h, event, "alice", List.of("A:1:2"));
    UUID sold = UUID.randomUUID();
    holds.hold(sold, event, "bob", List.of("B:1:8"));
    holds.confirm(sold);

    SeatSnapshot snapshot = snapshots.snapshot(event);

    assertThat(snapshot.eventId()).isEqualTo(event);
    assertThat(snapshot.sections()).extracting("code").containsExactly("A", "B");
    assertThat(snapshot.sections().get(0).rows().get(0).seats()).isEqualTo("AHAAAAAAAA");
    assertThat(snapshot.sections().get(0).rows().get(1).seats()).isEqualTo("AAAAAAAAAA");
    assertThat(snapshot.sections().get(1).rows().get(0).seats()).isEqualTo("AAAAAAAS");
  }

  @Test
  void expiredHoldShowsAsAvailable() {
    UUID event = openEvent();
    UUID h = UUID.randomUUID();
    holds.hold(h, event, "alice", List.of("A:1:1"));
    expireHold(h);

    assertThat(snapshots.snapshot(event).sections().get(0).rows().get(0).seats()).startsWith("A");
  }

  @Test
  void rowsFollowRowOrderNotAlphabeticalOrder() {
    UUID event = UUID.randomUUID();
    jdbc.update("""
        insert into seat (event_id, section_code, row_label, seat_number, section_order, row_order, status)
        select ?::uuid, 'A', lbl, 1, 1, ord, 'AVAILABLE'
        from (values ('2', 1), ('10', 2)) as t(lbl, ord)
        """, event);

    var rows = snapshots.snapshot(event).sections().get(0).rows();

    assertThat(rows).extracting("label").containsExactly("2", "10");
  }

  @Test
  void versionAdvancesOnEveryChangeWithoutAHotCounterRow() {
    UUID event = openEvent();
    long initial = snapshots.snapshot(event).version();
    UUID h = UUID.randomUUID();

    holds.hold(h, event, "alice", List.of("A:1:1"));
    long afterHold = snapshots.snapshot(event).version();
    holds.confirm(h);
    long afterConfirm = snapshots.snapshot(event).version();

    assertThat(afterHold).isGreaterThan(initial);
    assertThat(afterConfirm).isGreaterThan(afterHold);
    assertThat(jdbc.queryForObject("select count(*) from information_schema.tables where table_name in ('event_version','inventory_event')", Integer.class))
        .as("không có bảng bộ đếm theo sự kiện").isZero();
  }

  @Test
  void unopenedEventIsNotOpen() {
    assertThatThrownBy(() -> snapshots.snapshot(UUID.randomUUID()))
        .isInstanceOf(EventNotOpenException.class)
        .extracting("code").isEqualTo("EVENT_NOT_OPEN");
  }
}
```

- [ ] **Step 2:** chạy, Expected: lỗi biên dịch.

- [ ] **Step 3: Cài đặt** (app/):
```java
package dev.ticketpool.inventory.app;

import java.util.List;
import java.util.UUID;

public record SeatSnapshot(UUID eventId, long version, List<Section> sections) {
  public record Section(String code, List<Row> rows) {}

  /** seats: mỗi ký tự là một ghế theo số ghế tăng dần: A trống, H đang giữ, S đã bán. */
  public record Row(String label, String seats) {}
}
```
```java
package dev.ticketpool.inventory.app;

public class EventNotOpenException extends InventoryException {
  public EventNotOpenException() {
    super("EVENT_NOT_OPEN", "Sales are not open for this event");
  }
}
```
```java
package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.SeatRepository;
import dev.ticketpool.inventory.persistence.SeatRepository.SeatRow;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeatSnapshotService {

  private final SeatRepository seats;

  public SeatSnapshotService(SeatRepository seats) {
    this.seats = seats;
  }

  @Transactional(readOnly = true)
  public SeatSnapshot snapshot(UUID eventId) {
    long version = seats.version(eventId);
    List<SeatRow> rows = seats.snapshot(eventId);
    if (rows.isEmpty()) {
      throw new EventNotOpenException();
    }
    Map<String, Map<String, StringBuilder>> bySection = new LinkedHashMap<>();
    for (SeatRow r : rows) {
      bySection.computeIfAbsent(r.sectionCode(), k -> new LinkedHashMap<>())
          .computeIfAbsent(r.rowLabel(), k -> new StringBuilder())
          .append(switch (r.status()) {
            case "HELD" -> 'H';
            case "SOLD" -> 'S';
            default -> 'A';
          });
    }
    List<SeatSnapshot.Section> sections = new ArrayList<>();
    bySection.forEach((code, rowMap) -> {
      List<SeatSnapshot.Row> out = new ArrayList<>();
      rowMap.forEach((label, chars) -> out.add(new SeatSnapshot.Row(label, chars.toString())));
      sections.add(new SeatSnapshot.Section(code, out));
    });
    return new SeatSnapshot(eventId, version, sections);
  }
}
```
(LinkedHashMap giữ thứ tự chèn, mà truy vấn đã sắp xếp theo section_order, row_order, seat_number.)

- [ ] **Step 4:** chạy. Expected: SeatSnapshotServiceTest 5 test pass.
- [ ] **Step 5: Commit** git add services/seat-inventory && git commit -m "feat(seat-inventory): read seat snapshot with version" (kèm graphify update .)

### Task 5: Test đồng thời và chứng minh test có răng

Đây là lõi của dự án. Quy tắc: không @Transactional trên lớp test; dữ liệu mở bán commit thật trước khi các luồng bắt đầu; tất cả luồng bắt đầu cùng lúc bằng latch; pool Hikari tối thiểu bằng số luồng (đã đặt 40 ở lớp cơ sở).

**Files:** Test: src/test/java/dev/ticketpool/inventory/HoldConcurrencyTest.java; tạm thời sửa SeatRepository để chứng minh có răng

- [ ] **Step 1: Viết test**

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.SeatAlreadyHeldException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class HoldConcurrencyTest extends InventoryIntegrationTest {

  @Autowired HoldService service;

  record Attempt(UUID holdId, List<String> keys, Hold hold, Throwable error) {
    boolean won() { return hold != null; }
    boolean lostCleanly() { return error instanceof SeatAlreadyHeldException; }
  }

  private <T> List<T> runTogether(List<Callable<T>> tasks) throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(tasks.size());
    CountDownLatch ready = new CountDownLatch(tasks.size());
    CountDownLatch go = new CountDownLatch(1);
    List<Future<T>> futures = new ArrayList<>();
    for (Callable<T> task : tasks) {
      futures.add(pool.submit(() -> {
        ready.countDown();
        go.await();
        return task.call();
      }));
    }
    ready.await();
    go.countDown();
    List<T> results = new ArrayList<>();
    for (Future<T> f : futures) {
      results.add(f.get(60, TimeUnit.SECONDS));
    }
    pool.shutdown();
    return results;
  }

  private Callable<Attempt> attempt(UUID event, List<String> keys) {
    return () -> {
      UUID id = UUID.randomUUID();
      try {
        return new Attempt(id, keys, service.hold(id, event, "user", keys), null);
      } catch (Throwable t) {
        return new Attempt(id, keys, null, t);
      }
    };
  }

  private void assertNoUnexpectedErrors(List<Attempt> attempts) {
    assertThat(attempts).filteredOn(a -> a.error() != null && !a.lostCleanly())
        .as("mọi thất bại phải là SEAT_ALREADY_HELD, không có lỗi 5xx hay deadlock").isEmpty();
  }

  private Set<String> nonAvailableSeats(UUID event) {
    Set<String> out = new HashSet<>();
    jdbc.query("select section_code, row_label, seat_number from seat where event_id = ?::uuid and status <> 'AVAILABLE'",
        rs -> { out.add(rs.getString(1) + ":" + rs.getString(2) + ":" + rs.getInt(3)); }, event);
    return out;
  }

  @Test
  void exactlyOneOfManyConcurrentRequestsWinsTheSameSeat() throws Exception {
    UUID event = openEvent();
    List<Callable<Attempt>> tasks = new ArrayList<>();
    for (int i = 0; i < 32; i++) {
      tasks.add(attempt(event, List.of("A:1:1")));
    }

    List<Attempt> attempts = runTogether(tasks);

    assertNoUnexpectedErrors(attempts);
    List<Attempt> winners = attempts.stream().filter(Attempt::won).toList();
    assertThat(winners).hasSize(1);
    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(winners.get(0).holdId());
  }

  @Test
  void loserOfAnOverlapDoesNotKeepItsNonOverlappingSeats() throws Exception {
    UUID event = openEvent();
    List<Callable<Attempt>> tasks = List.of(
        attempt(event, List.of("A:1:1", "A:1:2", "A:1:3")),
        attempt(event, List.of("A:1:3", "A:1:4", "A:1:5")));

    List<Attempt> attempts = runTogether(tasks);

    assertNoUnexpectedErrors(attempts);
    assertThat(attempts.stream().filter(Attempt::won)).hasSize(1);
    Attempt loser = attempts.stream().filter(a -> !a.won()).findFirst().orElseThrow();
    for (String key : loser.keys()) {
      if (!key.equals("A:1:3")) {
        assertThat(seatStatus(event, key)).as("ghế riêng của người thua (%s) phải còn trống", key).isEqualTo("AVAILABLE");
      }
    }
  }

  @Test
  void overlappingGroupsRequestedInOppositeOrderNeverDeadlock() throws Exception {
    for (int round = 0; round < 15; round++) {
      UUID event = openEvent();
      List<Callable<Attempt>> tasks = new ArrayList<>();
      for (int i = 0; i < 12; i++) {
        List<String> keys = new ArrayList<>(List.of("A:1:1", "A:1:2", "A:1:3", "A:1:4"));
        if (i % 2 == 1) {
          Collections.reverse(keys);
        }
        tasks.add(attempt(event, keys.subList(i % 3, 4)));
      }

      List<Attempt> attempts = runTogether(tasks);

      assertNoUnexpectedErrors(attempts);
      Set<String> held = new HashSet<>();
      int expected = 0;
      for (Attempt a : attempts) {
        if (a.won()) {
          expected += a.keys().size();
          held.addAll(a.keys());
        }
      }
      assertThat(held).as("hai hold thắng không được chia sẻ ghế").hasSize(expected);
      assertThat(nonAvailableSeats(event)).isEqualTo(held);
    }
  }

  @Test
  void redeliveredHoldCommandsConvergeOnOneHold() throws Exception {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    List<Callable<Hold>> tasks = new ArrayList<>();
    for (int i = 0; i < 8; i++) {
      tasks.add(() -> service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2", "A:1:3")));
    }

    List<Hold> results = runTogether(tasks);

    assertThat(results).allSatisfy(h -> assertThat(h).isEqualTo(results.get(0)));
    assertThat(nonAvailableSeats(event)).hasSize(3);
    assertThat(holdRows()).isEqualTo(1);
  }

  @Test
  void randomMixOfHoldConfirmReleaseNeverSellsASeatTwice() throws Exception {
    UUID event = openEvent();
    Map<UUID, List<String>> confirmed = new ConcurrentHashMap<>();
    Map<UUID, List<String>> stillHeld = new ConcurrentHashMap<>();
    List<String> all = new ArrayList<>();
    for (int n = 1; n <= 10; n++) { all.add("A:1:" + n); all.add("A:2:" + n); }
    for (int n = 1; n <= 8; n++) { all.add("B:1:" + n); }

    List<Callable<Void>> workers = new ArrayList<>();
    for (int w = 0; w < 40; w++) {
      long seed = 1000 + w;
      workers.add(() -> {
        Random random = new Random(seed);
        for (int i = 0; i < 30; i++) {
          List<String> pool = new ArrayList<>(all);
          Collections.shuffle(pool, random);
          List<String> keys = new ArrayList<>(pool.subList(0, 1 + random.nextInt(4)));
          UUID id = UUID.randomUUID();
          try {
            service.hold(id, event, "u" + seed, keys);
          } catch (SeatAlreadyHeldException lost) {
            continue;
          }
          int roll = random.nextInt(4);
          if (roll <= 1) {
            service.confirm(id);
            confirmed.put(id, keys);
          } else if (roll == 2) {
            service.release(id);
          } else {
            stillHeld.put(id, keys);
          }
        }
        return null;
      });
    }

    runTogether(workers);

    List<String> sold = confirmed.values().stream().flatMap(List::stream).toList();
    List<String> held = stillHeld.values().stream().flatMap(List::stream).toList();
    assertThat(new HashSet<>(sold)).as("không ghế nào được bán cho hai hold").hasSameSizeAs(sold);
    assertThat(new HashSet<>(held)).hasSameSizeAs(held);
    Set<String> union = new HashSet<>(sold);
    union.addAll(held);
    assertThat(union).as("ghế bán và ghế giữ không giao nhau").hasSize(sold.size() + held.size());
    assertThat(nonAvailableSeats(event)).isEqualTo(union);
    for (String key : sold) {
      assertThat(seatStatus(event, key)).isEqualTo("SOLD");
    }
    for (String key : held) {
      assertThat(seatStatus(event, key)).isEqualTo("HELD");
    }
  }
}
```

- [ ] **Step 2:** mvn -q -B -pl services/seat-inventory test -Dtest=HoldConcurrencyTest. Expected: 5 test pass. Chạy lại ba lần liên tiếp để phát hiện test chập chờn (ghi kết quả).

- [ ] **Step 3: Chứng minh test có răng (bắt buộc).** Tạm thay thân SeatRepository.hold bằng cách "đọc rồi ghi" ngây thơ, KHÔNG commit:

```java
  public int hold(UUID eventId, List<SeatKey> keys, UUID holdId, Duration ttl) {
    int updated = 0;
    for (SeatKey k : keys) {
      String status = dsl.select(SEAT.STATUS).from(SEAT)
          .where(SEAT.EVENT_ID.eq(eventId), SEAT.SECTION_CODE.eq(k.sectionCode()), SEAT.ROW_LABEL.eq(k.rowLabel()), SEAT.SEAT_NUMBER.eq(k.seatNumber()))
          .fetchOne(SEAT.STATUS);
      if ("AVAILABLE".equals(status)) {
        updated += dsl.update(SEAT).set(SEAT.STATUS, "HELD").set(SEAT.HOLD_ID, holdId).set(SEAT.HOLD_EXPIRES_AT, expiryIn(ttl))
            .where(SEAT.EVENT_ID.eq(eventId), SEAT.SECTION_CODE.eq(k.sectionCode()), SEAT.ROW_LABEL.eq(k.rowLabel()), SEAT.SEAT_NUMBER.eq(k.seatNumber()))
            .execute();
      }
    }
    return updated;
  }
```
Chạy HoldConcurrencyTest. Expected: ít nhất exactlyOneOfManyConcurrentRequestsWinsTheSameSeat FAIL (nhiều người thắng) và/hoặc randomMix... FAIL. Ghi thông báo lỗi thật (số người thắng) vào báo cáo. Nếu mọi test vẫn pass với bản ngây thơ, test chưa đủ mạnh: tăng số luồng/vòng lặp cho tới khi bắt được, rồi chạy lại với bản đúng. Sau đó git checkout services/seat-inventory/src/main/java/dev/ticketpool/inventory/persistence/SeatRepository.java và chạy lại, Expected: 5 pass; git status sạch.
Chứng minh thêm bằng chứng cho thứ tự khóa: tạm bỏ .orderBy(...) khỏi CTE của hold (giữ forUpdate), chạy overlappingGroupsRequestedInOppositeOrderNeverDeadlock nhiều lần; nếu thấy deadlock/lỗi thì ghi lại (test có răng), nếu không thấy thì ghi nhận là chưa tái hiện được (không nói test có răng cho điểm này). Hoàn tác bằng git checkout.

- [ ] **Step 4: Commit** git add services/seat-inventory && git commit -m "test(seat-inventory): prove no double sale under concurrency" (kèm graphify update .)

### Task 6: Mở bán (OpenSaleService), CatalogClient, Pact consumer

**Files:** Create app/{CatalogClient,CatalogLayout,CatalogEventNotFoundException,CatalogUnavailableException,OpenSaleResult,OpenSaleService}.java, client/RestCatalogClient.java, config/ClientConfig.java; Modify src/test/.../FakeCatalogConfig.java; Test: OpenSaleServiceTest.java, CatalogClientPactTest.java; Create pacts/seat-inventory-event-catalog.json (sinh ra)

- [ ] **Step 1: Test double ở biên HTTP.** FakeCatalogConfig.java (thay bản rỗng):

```java
package dev.ticketpool.inventory;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.CatalogLayout;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration(proxyBeanMethods = false)
class FakeCatalogConfig {

  static class FakeCatalogClient implements CatalogClient {
    final Map<UUID, CatalogLayout> layouts = new ConcurrentHashMap<>();
    volatile String lastToken;

    @Override
    public CatalogLayout layout(UUID eventId, String bearerToken) {
      lastToken = bearerToken;
      CatalogLayout layout = layouts.get(eventId);
      if (layout == null) {
        throw new CatalogEventNotFoundException();
      }
      return layout;
    }
  }

  @Bean
  @Primary
  FakeCatalogClient fakeCatalogClient() {
    return new FakeCatalogClient();
  }
}
```

- [ ] **Step 2: Test fail trước** OpenSaleServiceTest.java:

```java
package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.CatalogLayout;
import dev.ticketpool.inventory.app.OpenSaleResult;
import dev.ticketpool.inventory.app.OpenSaleService;
import dev.ticketpool.inventory.app.SeatSnapshotService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OpenSaleServiceTest extends InventoryIntegrationTest {

  @Autowired OpenSaleService openSale;
  @Autowired SeatSnapshotService snapshots;
  @Autowired FakeCatalogConfig.FakeCatalogClient catalog;

  private static CatalogLayout layout() {
    return new CatalogLayout(List.of(
        new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 3), new CatalogLayout.Row("2", 3))),
        new CatalogLayout.Section("B", List.of(new CatalogLayout.Row("1", 2)))));
  }

  @Test
  void createsOneAvailableSeatPerLayoutSeatAndForwardsTheToken() {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, layout());

    OpenSaleResult result = openSale.open(event, "organizer-token");

    assertThat(result.seatsCreated()).isEqualTo(8);
    assertThat(result.seatsTotal()).isEqualTo(8);
    assertThat(catalog.lastToken).isEqualTo("organizer-token");
    var snapshot = snapshots.snapshot(event);
    assertThat(snapshot.sections()).extracting("code").containsExactly("A", "B");
    assertThat(snapshot.sections().get(0).rows().get(0).seats()).isEqualTo("AAA");
  }

  @Test
  void openingTwiceIsIdempotent() {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, layout());
    openSale.open(event, "t");

    OpenSaleResult again = openSale.open(event, "t");

    assertThat(again.seatsCreated()).isZero();
    assertThat(again.seatsTotal()).isEqualTo(8);
    assertThat(jdbc.queryForObject("select count(*) from seat where event_id = ?::uuid", Integer.class, event)).isEqualTo(8);
  }

  @Test
  void laterLayoutChangesDoNotAlterExistingSeats() {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, layout());
    openSale.open(event, "t");
    catalog.layouts.put(event, new CatalogLayout(List.of(new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 1))))));

    OpenSaleResult again = openSale.open(event, "t");

    assertThat(again.seatsTotal()).as("bản chụp không bị thu nhỏ").isEqualTo(8);
  }

  @Test
  void unknownOrUnpublishedEventIsNotOpened() {
    assertThatThrownBy(() -> openSale.open(UUID.randomUUID(), "t")).isInstanceOf(CatalogEventNotFoundException.class);
    assertThat(jdbc.queryForObject("select count(*) from seat", Integer.class)).isZero();
  }
}
```

- [ ] **Step 3: Cài đặt app/.**
```java
package dev.ticketpool.inventory.app;

import java.util.UUID;

/** Cổng ra tới event-catalog; cài đặt HTTP nằm ở package client. */
public interface CatalogClient {
  CatalogLayout layout(UUID eventId, String bearerToken);
}
```
```java
package dev.ticketpool.inventory.app;

import java.util.List;

public record CatalogLayout(List<Section> sections) {
  public record Section(String code, List<Row> rows) {}

  public record Row(String label, int seatCount) {}
}
```
```java
package dev.ticketpool.inventory.app;

public class CatalogEventNotFoundException extends InventoryException {
  public CatalogEventNotFoundException() {
    super("EVENT_NOT_FOUND", "Event does not exist or is not published");
  }
}
```
```java
package dev.ticketpool.inventory.app;

public class CatalogUnavailableException extends InventoryException {
  public CatalogUnavailableException(String message) {
    super("CATALOG_UNAVAILABLE", message);
  }
}
```
```java
package dev.ticketpool.inventory.app;

import java.util.UUID;

public record OpenSaleResult(UUID eventId, int seatsCreated, int seatsTotal) {}
```
```java
package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.SeatRepository;
import dev.ticketpool.inventory.persistence.SeatRepository.NewSeat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OpenSaleService {

  private final CatalogClient catalog;
  private final SeatRepository seats;
  private final TransactionTemplate tx;

  public OpenSaleService(CatalogClient catalog, SeatRepository seats, TransactionTemplate tx) {
    this.catalog = catalog;
    this.seats = seats;
    this.tx = tx;
  }

  public OpenSaleResult open(UUID eventId, String bearerToken) {
    CatalogLayout layout = catalog.layout(eventId, bearerToken);
    List<NewSeat> all = new ArrayList<>();
    int sectionOrder = 0;
    for (CatalogLayout.Section section : layout.sections()) {
      sectionOrder++;
      requireNoSeparator(section.code());
      int rowOrder = 0;
      for (CatalogLayout.Row row : section.rows()) {
        rowOrder++;
        requireNoSeparator(row.label());
        for (int n = 1; n <= row.seatCount(); n++) {
          all.add(new NewSeat(section.code(), row.label(), sectionOrder, rowOrder, n));
        }
      }
    }
    return tx.execute(status -> {
      int created = seats.insertAll(eventId, all);
      int total = seats.snapshot(eventId).size();
      return new OpenSaleResult(eventId, created, total);
    });
  }

  private static void requireNoSeparator(String value) {
    if (value.contains(":")) {
      throw new InvalidSeatRequestException("Layout code or label must not contain ':' : " + value);
    }
  }
}
```
Việc kiểm dấu ':' chạy xong cho toàn bộ layout trước khi mở giao dịch, nên layout lỗi không để lại ghế nào; khi mở bán, mọi ghế được chèn trong một giao dịch duy nhất. Thêm test OpenSaleServiceTest.rejectsLayoutWithSeparatorBeforeCreatingAnySeat: layout có section A hợp lệ rồi section "B:x"; kỳ vọng InvalidSeatRequestException và bảng seat rỗng.

- [ ] **Step 4: RestCatalogClient** (client/RestCatalogClient.java và config/ClientConfig.java):

```java
package dev.ticketpool.inventory.client;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.CatalogLayout;
import dev.ticketpool.inventory.app.CatalogUnavailableException;
import java.util.UUID;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

public class RestCatalogClient implements CatalogClient {

  private final RestClient http;

  public RestCatalogClient(RestClient http) {
    this.http = http;
  }

  @Override
  public CatalogLayout layout(UUID eventId, String bearerToken) {
    try {
      return http.get()
          .uri("/api/events/{id}/layout", eventId)
          .header("Authorization", "Bearer " + bearerToken)
          .retrieve()
          .onStatus(status -> status.value() == 404, (req, res) -> { throw new CatalogEventNotFoundException(); })
          .onStatus(HttpStatusCode::isError, (req, res) -> {
            throw new CatalogUnavailableException("Catalog answered " + res.getStatusCode().value());
          })
          .body(CatalogLayout.class);
    } catch (CatalogEventNotFoundException | CatalogUnavailableException e) {
      throw e;
    } catch (RestClientException e) {
      throw new CatalogUnavailableException("Catalog request failed: " + e.getMessage());
    }
  }
}
```
```java
package dev.ticketpool.inventory.config;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.InventoryProperties;
import dev.ticketpool.inventory.client.ClientConfigAccess;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class ClientConfig {

  @Bean
  CatalogClient catalogClient(InventoryProperties properties) {
    return ClientConfigAccess.create(properties.catalogUrl(), properties);
  }
}
```
(RestCatalogClient và cấu hình timeout là chỗ cần chỉnh nếu chữ ký của Boot 4 / Spring 7 khác; giữ ngữ nghĩa: timeout 2 giây, 404 thành CatalogEventNotFoundException, lỗi khác thành CatalogUnavailableException.) Cần Jackson đọc record CatalogLayout; nếu thiếu tham số tên, -parameters đã bật ở pom gốc.

- [ ] **Step 5: Pact consumer** CatalogClientPactTest.java (package dev.ticketpool.inventory.client; test không cần Spring):

```java
package dev.ticketpool.inventory.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import au.com.dius.pact.consumer.MockServer;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslWithProvider;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.InventoryProperties;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "event-catalog", pactVersion = PactSpecVersion.V4)
class CatalogClientPactTest {

  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String MISSING_ID = "00000000-0000-4000-8000-000000000000";
  private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";

  private static CatalogClient client(MockServer server) {
    return ClientConfigAccess.create(server.getUrl(),
        new InventoryProperties(server.getUrl(), Duration.ofMinutes(10), 8, Duration.ofSeconds(2)));
  }

  @Pact(consumer = "seat-inventory", provider = "event-catalog")
  V4Pact layoutOfPublishedEvent(PactDslWithProvider builder) {
    return builder
        .given("event " + EVENT_ID + " exists")
        .uponReceiving("seat-inventory asks for the layout of a published event")
        .path("/api/events/" + EVENT_ID + "/layout")
        .method("GET")
        .headers("Authorization", "Bearer token")
        .willRespondWith()
        .status(200)
        .body(new PactDslJsonBody()
            .stringMatcher("eventId", UUID_RE, EVENT_ID)
            .minArrayLike("sections", 1)
              .stringType("code", "A")
              .stringType("name", "Khu A")
              .minArrayLike("rows", 1)
                .stringType("label", "1")
                .integerType("seatCount", 12)
              .closeObject().closeArray()
            .closeObject().closeArray())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "seat-inventory", provider = "event-catalog")
  V4Pact layoutOfMissingEvent(PactDslWithProvider builder) {
    return builder
        .given("event " + MISSING_ID + " does not exist")
        .uponReceiving("seat-inventory asks for the layout of an event that does not exist")
        .path("/api/events/" + MISSING_ID + "/layout")
        .method("GET")
        .headers("Authorization", "Bearer token")
        .willRespondWith()
        .status(404)
        .headers(Map.of("Content-Type", "application/problem+json"))
        .body(new PactDslJsonBody().stringType("code", "EVENT_NOT_FOUND"))
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "layoutOfPublishedEvent")
  void readsTheLayoutOfAPublishedEvent(MockServer server) {
    var layout = client(server).layout(UUID.fromString(EVENT_ID), "token");

    assertThat(layout.sections()).isNotEmpty();
    assertThat(layout.sections().get(0).rows().get(0).seatCount()).isPositive();
  }

  @Test
  @PactTestFor(pactMethod = "layoutOfMissingEvent")
  void mapsAMissingEventToNotFound(MockServer server) {
    assertThatThrownBy(() -> client(server).layout(UUID.fromString(MISSING_ID), "token"))
        .isInstanceOf(CatalogEventNotFoundException.class);
  }
}
```
và ClientConfigAccess.java (cùng package client, mở lối cho test dựng client không qua Spring):
```java
package dev.ticketpool.inventory.client;

import dev.ticketpool.inventory.app.CatalogClient;
import dev.ticketpool.inventory.app.InventoryProperties;
import java.net.http.HttpClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public final class ClientConfigAccess {
  private ClientConfigAccess() {}

  public static CatalogClient create(String baseUrl, InventoryProperties properties) {
    HttpClient jdk = HttpClient.newBuilder().connectTimeout(properties.catalogTimeout()).build();
    JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
    factory.setReadTimeout(properties.catalogTimeout());
    return new RestCatalogClient(RestClient.builder().baseUrl(baseUrl).requestFactory(factory).build());
  }
}
```
ClientConfigAccess nằm trong src/main (public) và là nơi duy nhất dựng RestClient; ClientConfig (Step 4) và test đều dùng nó.

- [ ] **Step 6:** mvn -q -B -pl services/seat-inventory test. Expected: OpenSaleServiceTest 4 pass, CatalogClientPactTest 2 pass, file pacts/seat-inventory-event-catalog.json được tạo ở gốc repo (pact.rootDir=../../pacts). Nếu file chưa ra đúng chỗ, kiểm cấu hình pact.rootDir và ghi ADR 0005.
- [ ] **Step 7: Provider verification chạy lại ở catalog.** PactVerificationTest của event-catalog dùng @PactFolder("../../pacts") nên tự nạp pact mới (lọc theo @Provider("event-catalog")). Chạy mvn -q -B -pl services/event-catalog test -Dtest=PactVerificationTest. Expected: 6 interaction pass (4 cũ + 2 mới). Nếu pact mới cần state chưa có ("event e000...01 exists" và "event 0000...0000 does not exist" đã có), thêm state vào PactVerificationTest. Chứng minh có răng: tạm đổi tên trường seatCount trong RowLayout của catalog, thấy pact của seat-inventory FAIL, hoàn tác.
- [ ] **Step 8: Commit** git add services pacts && git commit -m "feat(seat-inventory): open sale from catalog layout, with pact" (kèm graphify update .)

### Task 7: Lớp web, bảo mật, ArchUnit

**Files:** Create config/SecurityConfig.java, web/{InventoryController,ProblemAdvice}.java; Modify FakeCatalogConfig.java (thêm failure); Test: InventoryApiTest.java, JwtRoleWiringTest.java, ArchitectureTest.java

- [ ] **Step 1: Thêm khả năng giả lập lỗi vào FakeCatalogClient** (FakeCatalogConfig.java): thêm trường volatile RuntimeException failure; và đầu phương thức layout: if (failure != null) throw failure;

- [ ] **Step 2: Test fail trước** InventoryApiTest.java:

```java
package dev.ticketpool.inventory;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ticketpool.inventory.app.CatalogLayout;
import dev.ticketpool.inventory.app.CatalogUnavailableException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@AutoConfigureMockMvc
class InventoryApiTest extends InventoryIntegrationTest {

  @Autowired MockMvc mvc;
  @Autowired FakeCatalogConfig.FakeCatalogClient catalog;

  @AfterEach
  void resetCatalog() {
    catalog.failure = null;
    catalog.layouts.clear();
  }

  private static RequestPostProcessor customer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_customer"));
  }

  private static RequestPostProcessor organizer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_organizer"));
  }

  @Test
  void anonymousRequestsAreUnauthorized() throws Exception {
    mvc.perform(get("/api/inventory/events/" + UUID.randomUUID() + "/seats")).andExpect(status().isUnauthorized());
    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open")).andExpect(status().isUnauthorized());
  }

  @Test
  void customerReadsTheSeatSnapshot() throws Exception {
    UUID event = openEvent();

    mvc.perform(get("/api/inventory/events/" + event + "/seats").with(customer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.eventId").value(event.toString()))
        .andExpect(jsonPath("$.sections[0].code").value("A"))
        .andExpect(jsonPath("$.sections[0].rows[0].seats").value("AAAAAAAAAA"))
        .andExpect(jsonPath("$.version").isNumber());
  }

  @Test
  void snapshotOfAnUnopenedEventReportsABusinessCode() throws Exception {
    mvc.perform(get("/api/inventory/events/" + UUID.randomUUID() + "/seats").with(customer()))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("EVENT_NOT_OPEN"));
  }

  @Test
  void malformedEventIdIsABadRequest() throws Exception {
    mvc.perform(get("/api/inventory/events/not-a-uuid/seats").with(customer())).andExpect(status().isBadRequest());
  }

  @Test
  void customerCannotOpenSales() throws Exception {
    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open").with(customer()))
        .andExpect(status().isForbidden());
  }

  @Test
  void organizerOpensSalesAndTheTokenIsForwardedToTheCatalog() throws Exception {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, new CatalogLayout(List.of(
        new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 4))))));

    mvc.perform(post("/api/inventory/events/" + event + "/open").with(organizer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.seatsCreated").value(4))
        .andExpect(jsonPath("$.seatsTotal").value(4));
    org.assertj.core.api.Assertions.assertThat(catalog.lastToken).isNotBlank();
  }

  @Test
  void openingAnEventTheCatalogDoesNotKnowIsNotFound() throws Exception {
    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open").with(organizer()))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
  }

  @Test
  void catalogOutageIsABadGatewayNotAnInternalError() throws Exception {
    catalog.failure = new CatalogUnavailableException("down");

    mvc.perform(post("/api/inventory/events/" + UUID.randomUUID() + "/open").with(organizer()))
        .andExpect(status().isBadGateway())
        .andExpect(jsonPath("$.code").value("CATALOG_UNAVAILABLE"));
  }
}
```

JwtRoleWiringTest.java (bài học giai đoạn 2: kiểm cả converter vai trò đi qua filter chain thật):

```java
package dev.ticketpool.inventory;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ticketpool.inventory.app.CatalogLayout;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
@Import(JwtRoleWiringTest.KeycloakLikeTokens.class)
class JwtRoleWiringTest extends InventoryIntegrationTest {

  @TestConfiguration(proxyBeanMethods = false)
  static class KeycloakLikeTokens {
    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> {
        var builder = Jwt.withTokenValue(token).header("alg", "none").subject("user")
            .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300));
        if (token.equals("organizer")) {
          builder.claim("realm_access", Map.of("roles", List.of("organizer")));
        } else if (token.equals("customer")) {
          builder.claim("realm_access", Map.of("roles", List.of("customer")));
        } else {
          builder.claim("scope", "none");
        }
        return builder.build();
      };
    }
  }

  @Autowired MockMvc mvc;
  @Autowired FakeCatalogConfig.FakeCatalogClient catalog;

  private String openUrl(UUID event) {
    return "/api/inventory/events/" + event + "/open";
  }

  @Test
  void keycloakOrganizerTokenCanOpenSales() throws Exception {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, new CatalogLayout(List.of(new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 2))))));

    mvc.perform(post(openUrl(event)).header("Authorization", "Bearer organizer")).andExpect(status().isOk());
  }

  @Test
  void keycloakCustomerTokenCannotOpenSales() throws Exception {
    mvc.perform(post(openUrl(UUID.randomUUID())).header("Authorization", "Bearer customer")).andExpect(status().isForbidden());
  }

  @Test
  void tokenWithoutRealmRolesCannotOpenSales() throws Exception {
    mvc.perform(post(openUrl(UUID.randomUUID())).header("Authorization", "Bearer plain")).andExpect(status().isForbidden());
  }
}
```

ArchitectureTest.java:

```java
package dev.ticketpool.inventory;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.inventory", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.inventory..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.booking..",
          "dev.ticketpool.payment..", "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule onlyPersistenceTouchesGeneratedJooqCode = noClasses()
      .that().resideOutsideOfPackages("..inventory.persistence..", "..inventory.jooq..")
      .should().dependOnClassesThat().resideInAPackage("..inventory.jooq..");

  @ArchTest
  static final ArchRule appIsFreeOfJooqWebAndHttp = noClasses()
      .that().resideInAPackage("..inventory.app..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "org.jooq..", "..inventory.web..", "..inventory.client..", "org.springframework.web..");

  @ArchTest
  static final ArchRule webUsesAppNotPersistence = noClasses()
      .that().resideInAPackage("..inventory.web..")
      .should().dependOnClassesThat().resideInAPackage("..inventory.persistence..");
}
```

- [ ] **Step 3: Chạy, xác nhận fail** (biên dịch lỗi vì thiếu SecurityConfig/controller): mvn -q -B -pl services/seat-inventory test -Dtest='InventoryApiTest,JwtRoleWiringTest,ArchitectureTest'.

- [ ] **Step 4: Cài đặt.** config/SecurityConfig.java (cùng mẫu catalog, đổi đường dẫn):

```java
package dev.ticketpool.inventory.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
class SecurityConfig {

  @Bean
  SecurityFilterChain chain(HttpSecurity http) throws Exception {
    return http
        .csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(a -> a
            .requestMatchers("/actuator/health/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/inventory/events/*/open").hasRole("organizer")
            .anyRequest().authenticated())
        .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(realmRoleConverter())))
        .build();
  }

  @SuppressWarnings("unchecked")
  static JwtAuthenticationConverter realmRoleConverter() {
    var converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(jwt -> {
      Map<String, Object> realmAccess = jwt.getClaim("realm_access");
      Collection<String> roles = realmAccess == null
          ? List.of()
          : (Collection<String>) realmAccess.getOrDefault("roles", List.of());
      return roles.stream().<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
    });
    return converter;
  }
}
```

web/InventoryController.java:
```java
package dev.ticketpool.inventory.web;

import dev.ticketpool.inventory.app.OpenSaleResult;
import dev.ticketpool.inventory.app.OpenSaleService;
import dev.ticketpool.inventory.app.SeatSnapshot;
import dev.ticketpool.inventory.app.SeatSnapshotService;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/events/{eventId}")
class InventoryController {

  private final SeatSnapshotService snapshots;
  private final OpenSaleService openSale;

  InventoryController(SeatSnapshotService snapshots, OpenSaleService openSale) {
    this.snapshots = snapshots;
    this.openSale = openSale;
  }

  @GetMapping("/seats")
  SeatSnapshot seats(@PathVariable UUID eventId) {
    return snapshots.snapshot(eventId);
  }

  @PostMapping("/open")
  OpenSaleResult open(@PathVariable UUID eventId, @AuthenticationPrincipal Jwt jwt) {
    return openSale.open(eventId, jwt.getTokenValue());
  }
}
```

web/ProblemAdvice.java:
```java
package dev.ticketpool.inventory.web;

import dev.ticketpool.inventory.app.InventoryException;
import dev.ticketpool.inventory.app.SeatAlreadyHeldException;
import dev.ticketpool.inventory.app.SeatNotFoundException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ProblemAdvice extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ProblemAdvice.class);

  private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.of(
      "SEAT_ALREADY_HELD", HttpStatus.CONFLICT,
      "SEAT_NOT_FOUND", HttpStatus.BAD_REQUEST,
      "INVALID_SEAT_REQUEST", HttpStatus.BAD_REQUEST,
      "HOLD_EXPIRED", HttpStatus.CONFLICT,
      "HOLD_NOT_FOUND", HttpStatus.NOT_FOUND,
      "HOLD_ID_REUSED", HttpStatus.CONFLICT,
      "HOLD_ALREADY_CONFIRMED", HttpStatus.CONFLICT,
      "EVENT_NOT_OPEN", HttpStatus.NOT_FOUND,
      "EVENT_NOT_FOUND", HttpStatus.NOT_FOUND,
      "CATALOG_UNAVAILABLE", HttpStatus.BAD_GATEWAY);

  @ExceptionHandler(InventoryException.class)
  ProblemDetail business(InventoryException e) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(STATUS_BY_CODE.getOrDefault(e.code(), HttpStatus.BAD_REQUEST), e.getMessage());
    pd.setProperty("code", e.code());
    if (e instanceof SeatAlreadyHeldException held) {
      pd.setProperty("seats", held.unavailableSeats());
    } else if (e instanceof SeatNotFoundException missing) {
      pd.setProperty("seats", missing.missingSeats());
    }
    return pd;
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    log.error("Unhandled exception", e);
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error");
    pd.setProperty("code", "INTERNAL_ERROR");
    return pd;
  }
}
```
(Mã HOLD_* và SEAT_* có trong bảng dù giai đoạn 3 chưa có endpoint ném chúng; giai đoạn 4 dùng lại. Nếu kiểm lại thấy mã mồ côi gây khó chịu, giữ vì ADR 0004 mục 6 đã chốt bảng này.)

- [ ] **Step 5:** chạy toàn bộ module. Expected: tất cả pass (HoldServiceTest 18, SeatSnapshotServiceTest 5, HoldConcurrencyTest 5, OpenSaleServiceTest 5, CatalogClientPactTest 2, InventoryApiTest 8, JwtRoleWiringTest 3, ArchitectureTest 4 = 50). Báo số thật từ surefire. Chứng minh ArchUnit có răng: tạm cho web/InventoryController import persistence.SeatRepository, thấy FAIL, gỡ ra.
- [ ] **Step 6: Commit** git add services/seat-inventory && git commit -m "feat(seat-inventory): secured read and open-sale API" (kèm graphify update .)

### Task 8: Image, Compose, route gateway, verify end-to-end

**Files:** Create services/seat-inventory/Dockerfile, scripts/verify-phase3.sh, docs/runbooks/reset-inventory.md; Modify deploy/compose/compose.yaml, services/gateway/src/main/resources/application.yaml

- [ ] **Step 1: Dockerfile**

```dockerfile
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY services/gateway/pom.xml services/gateway/pom.xml
COPY services/event-catalog/pom.xml services/event-catalog/pom.xml
COPY services/seat-inventory/pom.xml services/seat-inventory/pom.xml
COPY services/seat-inventory services/seat-inventory
RUN mvn -q -B -pl services/seat-inventory -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 app
USER app
WORKDIR /app
COPY --from=build /src/services/seat-inventory/target/seat-inventory-*.jar app.jar
ENV JAVA_OPTS="-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=75"
EXPOSE 8082
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
```
Bước build này chạy codegen jOOQ bằng DDLDatabase trong container maven không có Docker daemon: đây là phép thử rằng cách chọn ở Task 1 đúng.

- [ ] **Step 2: Compose.** Thêm service:

```yaml
  seat-inventory:
    build:
      context: ../..
      dockerfile: services/seat-inventory/Dockerfile
    profiles: [core, full]
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/inventory
      DB_USER: inventory
      DB_PASSWORD: inventory-dev
      CATALOG_URL: http://event-catalog:8081
      KEYCLOAK_ISSUER: http://localhost:8180/realms/ticketpool
      KEYCLOAK_JWKS: http://keycloak:8080/realms/ticketpool/protocol/openid-connect/certs
      JAVA_OPTS: -XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx128m -XX:MaxDirectMemorySize=64m
    depends_on:
      postgres: { condition: service_healthy }
      event-catalog: { condition: service_started }
    ports: ["127.0.0.1:8082:8082"]
    mem_limit: 512m
```
và trong service gateway thêm environment INVENTORY_URI: http://seat-inventory:8082 và depends_on seat-inventory: { condition: service_started }.

- [ ] **Step 3: Route gateway** (application.yaml của gateway, thêm route thứ hai cạnh event-catalog; tiền tố riêng nên không đụng /api/events/**):
```yaml
            - id: seat-inventory
              uri: ${INVENTORY_URI:http://localhost:8082}
              predicates:
                - Path=/api/inventory/**
```

- [ ] **Step 4: scripts/verify-phase3.sh**

```bash
#!/usr/bin/env bash
set -euo pipefail
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token
EVENT=e0000000-0000-4000-8000-000000000001
DRAFT=e0000000-0000-4000-8000-000000000003

token() {
  curl -s -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))'
}
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(String(eval(process.argv[1])))})' "$1"; }
fail() { echo "FAIL $1"; exit 1; }

ALICE="Authorization: Bearer $(token alice alice-dev)"
OLIVIA="Authorization: Bearer $(token olivia olivia-dev)"

[ "$(code $GW/api/inventory/events/$EVENT/seats)" = 401 ] || fail "anonymous seats should be 401"
[ "$(code -X POST -H "$ALICE" $GW/api/inventory/events/$EVENT/open)" = 403 ] || fail "customer open should be 403"
[ "$(code -X POST -H "$OLIVIA" $GW/api/inventory/events/$DRAFT/open)" = 404 ] || fail "draft event open should be 404"
[ "$(code -X POST -H "$OLIVIA" $GW/api/inventory/events/00000000-0000-4000-8000-000000000000/open)" = 404 ] || fail "unknown event open should be 404"

FIRST=$(curl -s -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open")
[ "$(echo "$FIRST" | json 'j.seatsTotal')" = 208 ] || fail "open should leave 208 seats, got: $FIRST"
SECOND=$(curl -s -X POST -H "$OLIVIA" "$GW/api/inventory/events/$EVENT/open")
[ "$(echo "$SECOND" | json 'j.seatsCreated')" = 0 ] || fail "second open should create 0 seats, got: $SECOND"

SNAP=$(curl -s -H "$ALICE" "$GW/api/inventory/events/$EVENT/seats")
[ "$(echo "$SNAP" | json 'j.sections.flatMap(s=>s.rows).reduce((n,r)=>n+r.seats.length,0)')" = 208 ] || fail "snapshot should describe 208 seats"
[ "$(echo "$SNAP" | json 'j.sections.map(s=>s.code).join(",")')" = "A,B,C" ] || fail "section order"
[ "$(echo "$SNAP" | json 'typeof j.version')" = number ] || fail "snapshot version"

echo "PASS phase 3 api"
```
(Chạy lại được nhiều lần: mở bán là idempotent.)

- [ ] **Step 5: docs/runbooks/reset-inventory.md**

```markdown
# Reset DB inventory

Dùng khi cần ghế về trạng thái chưa mở bán (e2e và demo dựa vào trạng thái này).

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -U postgres -c "DROP DATABASE inventory WITH (FORCE)" -c "CREATE DATABASE inventory OWNER inventory"
docker compose --env-file .env -f deploy/compose/compose.yaml restart seat-inventory
```
```

- [ ] **Step 6: Chạy**

```bash
docker build -f services/gateway/Dockerfile -t ticketpool/gateway:dev .
docker build -f services/event-catalog/Dockerfile -t ticketpool/event-catalog:dev .
docker build -f services/seat-inventory/Dockerfile -t ticketpool/seat-inventory:dev .
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
sleep 60
bash scripts/verify-phase1.sh && bash scripts/verify-phase3.sh
```
Expected: cả ba image build thành công (bằng chứng thêm module không làm hỏng image khác); PASS phase 1; PASS phase 3 api. Nếu phase 2 chạy trên DB catalog mới: reset theo docs/runbooks/reset-catalog.md rồi bash scripts/verify-phase2.sh phải vẫn PASS (route cũ không bị phá). Kiểm trực tiếp qua :8080 (không qua cổng 8082) và xác nhận GET http://localhost:8080/api/events/<id>/layout vẫn 200 (route catalog không bị route mới nuốt).
- [ ] **Step 7: Commit** git add services deploy scripts docs && git commit -m "build(seat-inventory): image, compose service, gateway route and verify script" (kèm graphify update .)

### Task 9: UI – màu trạng thái ghế và polling (TDD)

**Files:** Create web/src/api/inventory.ts, web/src/components/seatStatus.ts, web/src/components/seatStatus.test.ts, web/src/hooks/usePolling.ts, web/src/hooks/usePolling.test.tsx, web/src/components/SeatLegend.tsx; Modify web/src/api/types.ts, web/src/components/SeatMap.tsx, SeatMap.test.tsx, web/src/pages/EventDetailPage.tsx, web/src/index.css, docs/feature-map/web.md

- [ ] **Step 1: Kiểu và API.** Thêm vào types.ts:

```ts
export interface SeatSnapshot {
  eventId: string;
  version: number;
  sections: { code: string; rows: { label: string; seats: string }[] }[];
}
```
inventory.ts:
```ts
import { apiGet } from './client';
import type { SeatSnapshot } from './types';

export function createInventoryApi(baseUrl = '') {
  return {
    snapshot: (token: string, eventId: string, signal?: AbortSignal) =>
      apiGet<SeatSnapshot>(baseUrl + '/api/inventory/events/' + eventId + '/seats', token, signal),
  };
}

export const inventoryApi = createInventoryApi();
```

- [ ] **Step 2: Test fail trước** seatStatus.test.ts:

```ts
import { describe, expect, it } from 'vitest';
import type { SeatSnapshot } from '../api/types';
import { countStatuses, statusesFromSnapshot } from './seatStatus';

const snapshot: SeatSnapshot = {
  eventId: 'e1',
  version: 7,
  sections: [
    { code: 'A', rows: [{ label: '1', seats: 'AHS' }, { label: '2', seats: 'AA' }] },
    { code: 'B', rows: [{ label: '1', seats: 'S' }] },
  ],
};

describe('statusesFromSnapshot', () => {
  it('maps each character to the status of the seat with the matching key', () => {
    const statuses = statusesFromSnapshot(snapshot);

    expect(statuses['A:1:1']).toBe('available');
    expect(statuses['A:1:2']).toBe('held');
    expect(statuses['A:1:3']).toBe('sold');
    expect(statuses['A:2:2']).toBe('available');
    expect(statuses['B:1:1']).toBe('sold');
  });

  it('treats an unknown character as unknown rather than available', () => {
    const odd: SeatSnapshot = { eventId: 'e', version: 0, sections: [{ code: 'A', rows: [{ label: '1', seats: 'X' }] }] };

    expect(statusesFromSnapshot(odd)['A:1:1']).toBe('unknown');
  });
});

describe('countStatuses', () => {
  it('counts seats per status', () => {
    expect(countStatuses(statusesFromSnapshot(snapshot))).toEqual({ available: 3, held: 1, sold: 2, unknown: 0 });
  });
});
```

usePolling.test.tsx:
```tsx
import { act, renderHook } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { usePolling } from './usePolling';

describe('usePolling', () => {
  beforeEach(() => vi.useFakeTimers());
  afterEach(() => vi.useRealTimers());

  it('loads immediately and again on every interval', async () => {
    const load = vi.fn().mockResolvedValueOnce('one').mockResolvedValueOnce('two');
    const { result } = renderHook(() => usePolling(load, 1000));

    await act(async () => {});
    expect(result.current.data).toBe('one');

    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });
    expect(result.current.data).toBe('two');
    expect(load).toHaveBeenCalledTimes(2);
  });

  it('keeps the last data while a refresh fails and reports the error', async () => {
    const load = vi.fn().mockResolvedValueOnce('one').mockRejectedValueOnce(new Error('boom'));
    const { result } = renderHook(() => usePolling(load, 1000));
    await act(async () => {});

    await act(async () => { await vi.advanceTimersByTimeAsync(1000); });

    expect(result.current.data).toBe('one');
    expect(result.current.error).toBeInstanceOf(Error);
  });

  it('stops polling after unmount', async () => {
    const load = vi.fn().mockResolvedValue('x');
    const { unmount } = renderHook(() => usePolling(load, 1000));
    await act(async () => {});

    unmount();
    await vi.advanceTimersByTimeAsync(5000);

    expect(load).toHaveBeenCalledTimes(1);
  });
});
```

Thêm vào SeatMap.test.tsx hai test:
```tsx
  it('marks each seat with its status when statuses are given', () => {
    render(<SeatMap layout={layout} statuses={{ 'A:1:1': 'sold', 'A:1:2': 'held' }} />);

    expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('data-status', 'sold');
    expect(screen.getByLabelText('Ghế A:1:2')).toHaveAttribute('data-status', 'held');
    expect(screen.getByLabelText('Ghế A:1:3')).toHaveAttribute('data-status', 'unknown');
  });

  it('shows seats as unknown when no statuses are available', () => {
    render(<SeatMap layout={layout} />);

    expect(screen.getByLabelText('Ghế A:1:1')).toHaveAttribute('data-status', 'unknown');
  });
```

- [ ] **Step 3:** cd web && npx vitest run. Expected: FAIL (thiếu module).

- [ ] **Step 4: Cài đặt.** seatStatus.ts:
```ts
import type { SeatSnapshot } from '../api/types';
import { seatKey } from './seatKey';

export type SeatStatus = 'available' | 'held' | 'sold' | 'unknown';

const BY_CHAR: Record<string, SeatStatus> = { A: 'available', H: 'held', S: 'sold' };

export function statusesFromSnapshot(snapshot: SeatSnapshot): Record<string, SeatStatus> {
  const out: Record<string, SeatStatus> = {};
  for (const section of snapshot.sections) {
    for (const row of section.rows) {
      [...row.seats].forEach((ch, i) => {
        out[seatKey(section.code, row.label, i + 1)] = BY_CHAR[ch] ?? 'unknown';
      });
    }
  }
  return out;
}

export function countStatuses(statuses: Record<string, SeatStatus>): Record<SeatStatus, number> {
  const counts: Record<SeatStatus, number> = { available: 0, held: 0, sold: 0, unknown: 0 };
  for (const s of Object.values(statuses)) counts[s] += 1;
  return counts;
}
```

usePolling.ts (giữ dữ liệu cũ khi làm mới, không nhấp nháy):
```ts
import { useEffect, useRef, useState } from 'react';

export interface Polled<T> {
  data: T | undefined;
  error: unknown;
}

export function usePolling<T>(load: (signal: AbortSignal) => Promise<T>, intervalMs: number): Polled<T> {
  const [state, setState] = useState<Polled<T>>({ data: undefined, error: undefined });
  const loadRef = useRef(load);
  loadRef.current = load;

  useEffect(() => {
    const controller = new AbortController();
    const run = () => {
      loadRef.current(controller.signal).then(
        (data) => {
          if (!controller.signal.aborted) setState({ data, error: undefined });
        },
        (error: unknown) => {
          if (!controller.signal.aborted) setState((prev) => ({ data: prev.data, error }));
        },
      );
    };
    run();
    const timer = setInterval(run, intervalMs);
    return () => {
      controller.abort();
      clearInterval(timer);
    };
  }, [intervalMs]);

  return state;
}
```
(Nếu oxlint cảnh báo gán loadRef.current trong render, chuyển việc gán vào useEffect riêng không có deps; giữ lint sạch.)

SeatMap.tsx: thêm prop statuses?: Record<string, SeatStatus>; mỗi ghế có data-status={statuses?.[key] ?? 'unknown'} và className={'seat seat-' + status}. SeatLegend.tsx hiển thị bốn mục "Trống", "Đang giữ", "Đã bán" và (chỉ khi có ghế unknown) "Chưa rõ". CSS: .seat-available { background:#86efac } .seat-held { background:#fcd34d } .seat-sold { background:#94a3b8 } .seat-unknown { background:#cbd5e1 }.

EventDetailPage.tsx: lấy snapshot bằng usePolling((signal) => inventoryApi.snapshot(token, id, signal), 5000); nếu snapshot có thì statuses = statusesFromSnapshot(...) và hiển thị "<available> ghế trống"; nếu lỗi là ApiError 404 (EVENT_NOT_OPEN) và chưa có dữ liệu thì hiển thị "Chưa mở bán." và bản đồ trung tính; lỗi 401 vẫn đi qua useSessionGuard như hiện có; các lỗi khác hiển thị "Không cập nhật được trạng thái ghế." mà không xóa bản đồ. Giữ dòng "<N> ghế" như cũ (e2e giai đoạn 2 dựa vào đó).

- [ ] **Step 5:** npm run typecheck && npm run lint && npx vitest run && npm run build. Expected: sạch; số test tăng (báo số thật).
- [ ] **Step 6:** cập nhật docs/feature-map/web.md: dòng "Trạng thái ghế": [data-status="available|held|sold|unknown"], làm mới mỗi 5 giây, "Chưa mở bán." khi sự kiện chưa mở bán.
- [ ] **Step 7: Commit** git add web docs && git commit -m "feat(web): show live seat status on the seat map" (kèm graphify update .)

### Task 10: E2E trạng thái ghế (fixture hiển thị)

**Files:** Create scripts/demo-inventory.sh; Modify web/e2e/events.spec.ts

- [ ] **Step 1: scripts/demo-inventory.sh** (fixture cho kiểm thử hiển thị: ghi thẳng vào DB, KHÔNG dùng cho test HoldService vì không tạo dòng hold):

```bash
#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token
EVENT=e0000000-0000-4000-8000-000000000001

TOKEN=$(curl -s -d "client_id=ticketpool-cli&grant_type=password&username=olivia&password=olivia-dev" "$KC" \
  | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))')
curl -sf -X POST -H "Authorization: Bearer $TOKEN" "$GW/api/inventory/events/$EVENT/open" > /dev/null

docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -v ON_ERROR_STOP=1 -U postgres -d inventory <<SQL
update seat set status = 'AVAILABLE', hold_id = null, hold_expires_at = null where event_id = '$EVENT';
update seat set status = 'HELD', hold_id = gen_random_uuid(), hold_expires_at = now() + interval '1 hour'
  where event_id = '$EVENT' and section_code = 'A' and row_label = '1' and seat_number in (1, 2);
update seat set status = 'SOLD', hold_id = gen_random_uuid(), hold_expires_at = null
  where event_id = '$EVENT' and section_code = 'A' and row_label = '1' and seat_number = 3;
update seat set status = 'HELD', hold_id = gen_random_uuid(), hold_expires_at = now() - interval '1 minute'
  where event_id = '$EVENT' and section_code = 'A' and row_label = '1' and seat_number = 4;
SQL
echo "demo inventory ready: A:1:1-2 held, A:1:3 sold, A:1:4 held but expired (shows available)"
```

- [ ] **Step 2: Thêm test vào web/e2e/events.spec.ts** (import execFileSync từ node:child_process):

```ts
test('seat map shows held, sold and available seats, treating an expired hold as available', async ({ page }) => {
  execFileSync('bash', ['../scripts/demo-inventory.sh'], { stdio: 'inherit' });
  await loginAs(page, 'alice', 'alice-dev');

  await page.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ }).click();
  await expect(page.getByText('205 ghế trống')).toBeVisible();
  await expect(page.locator('[data-status="held"]')).toHaveCount(2);
  await expect(page.locator('[data-status="sold"]')).toHaveCount(1);
  await expect(page.locator('[data-seat="A:1:3"]')).toHaveAttribute('data-status', 'sold');
  await expect(page.locator('[data-seat="A:1:4"]')).toHaveAttribute('data-status', 'available');
});

test('an event that is not open for sale says so and shows a neutral map', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');

  await page.getByRole('link', { name: /Kịch Romeo và Juliet/ }).click();
  await expect(page.getByText('Chưa mở bán.')).toBeVisible();
  await expect(page.locator('[data-status="unknown"]')).toHaveCount(208);
});
```
(Sự kiện thứ hai chỉ giữ trạng thái "chưa mở bán" nếu DB inventory chưa bị mở cho nó; verify-phase3 và demo chỉ mở sự kiện đầu.)

- [ ] **Step 3: Chạy:** reset DB inventory (docs/runbooks/reset-inventory.md) và reset catalog nếu cần, rồi cd web && npm run e2e. Expected: 6 test pass (4 cũ + 2 mới). Chụp ảnh sơ đồ có ba trạng thái vào docs/evidence/phase3-seat-status.png (chụp bằng script tạm ngoài repo hoặc page.screenshot trong lần chạy riêng), đọc ảnh bằng công cụ Read và mô tả.
- [ ] **Step 4: Commit** git add scripts web docs && git commit -m "test(web): e2e for seat status display" (kèm graphify update .)

### Task 11: CI cho seat-inventory

**Files:** Create .github/workflows/seat-inventory.yml

- [ ] **Step 1:** (SHA đã ghim như các workflow trước)

```yaml
name: seat-inventory
on:
  push:
    branches: [main, master]
    paths: ['services/seat-inventory/**', 'pacts/**', 'pom.xml', '.github/workflows/seat-inventory.yml']
  pull_request:
    paths: ['services/seat-inventory/**', 'pacts/**', 'pom.xml', '.github/workflows/seat-inventory.yml']
permissions:
  contents: read
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@11d5960a326750d5838078e36cf38b85af677262 # v4
      - uses: actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3 # v4
        with: { distribution: temurin, java-version: '25', cache: maven }
      - run: mvn -B -pl services/seat-inventory -am verify
      - run: git status --porcelain -- pacts | tee /dev/stderr | (! grep .)
      - run: docker build -f services/seat-inventory/Dockerfile -t ticketpool/seat-inventory:ci .
      - uses: aquasecurity/trivy-action@915b19bbe73b92a6cf82a1bc12b087c9a19a5fe2 # v0.28.0
        with: { image-ref: 'ticketpool/seat-inventory:ci', severity: 'CRITICAL,HIGH', exit-code: '1', ignore-unfixed: true }
```
Bước git status --porcelain -- pacts bắt trường hợp test consumer sinh ra file pact khác với file đã commit. Thêm 'pacts/**' vào path filter của gateway.yml không cần (gateway không dùng pact). Event-catalog.yml đã lọc theo pacts/** nên provider verification chạy lại khi pact đổi.
- [ ] **Step 2:** actionlint: MSYS_NO_PATHCONV=1 docker run --rm -v "$PWD":/repo -w /repo rhysd/actionlint:latest. Expected: exit 0. CI chưa chạy thật trên GitHub: chưa kiểm chứng.
- [ ] **Step 3: Commit** git add .github && git commit -m "ci: add seat-inventory workflow"

### Task 12: Chốt giai đoạn

**Files:** Modify docs/runbooks/resource-baseline.md, MEMO.md, docs/adr/0005-phase3-deviations.md (tạo nếu chưa có)

- [ ] **Step 1: Chạy toàn bộ và ghi bằng chứng**

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"; export PATH="$JAVA_HOME/bin:$PATH"
mvn -B test
(cd web && npm run typecheck && npm run lint && npm test && npm run test:pact && npm run build)
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
sleep 60
bash scripts/verify-phase1.sh
bash scripts/verify-phase3.sh
(cd web && npm run e2e)
docker stats --no-stream
```
(verify-phase2 và e2e cần catalog/inventory ở trạng thái reset: làm theo hai runbook reset.) Báo số test thật từng bước.
- [ ] **Step 2: Số đo.** docker stats cho seat-inventory sau khởi động và sau ~300 request đọc snapshot qua gateway (vòng lặp curl). Đối chiếu mục tiêu đỉnh dưới ~80% của 512 MiB; nếu vượt, giảm heap hoặc tăng giới hạn dựa trên số đo và ghi nhãn measured, một mẫu, máy dev. Ghi vào docs/runbooks/resource-baseline.md.
- [ ] **Step 3: Số đo hiệu năng lõi (tùy chọn nhưng nên có, ghi rõ không đại diện production).** Chạy exactlyOneOfManyConcurrentRequestsWinsTheSameSeat và randomMix... và báo thời gian từ surefire; không rút kết luận về thông lượng (k6 là giai đoạn 6).
- [ ] **Step 4:** cập nhật MEMO.md: giai đoạn 3 xong; lệnh verify-phase3, hai runbook reset, demo-inventory.sh; các quyết định hoãn (job quét, sự kiện Kafka, cache Redis, phân quyền chủ hold, aud/azp); bước kế: giai đoạn 4 (booking + payment, thư viện outbox dùng chung ở task đầu, Kafka command HoldSeats gắn vào HoldService).
- [ ] **Step 5:** chạy graphify update . và commit graphify-out/. **Step 6: Commit** git add docs MEMO.md graphify-out && git commit -m "docs: record phase 3 baseline and memo"

---

## Self-review

- **Spec mục 12, giai đoạn 3** (seat-inventory: giữ ghế, chống bán trùng, test đồng thời): Task 2, 3 (hold/confirm/release), 5 (test đồng thời và chứng minh có răng), Task 4 (đọc trạng thái). Spec mục 4.2 (một UPDATE có điều kiện, so số dòng, rollback, Postgres là nguồn đúng, expires_at trong câu lệnh): Task 2 Step 5-6. Spec mục 4.3 (hết hạn không phụ thuộc job): hold, confirm, snapshot đều dùng điều kiện hold_expires_at so với now(). Spec mục 3 (jOOQ cho service có DB; không đọc DB của nhau; ArchUnit): Task 1, 7. Spec mục 6 (service tự kiểm JWT, vai trò): Task 7 gồm test converter qua filter chain thật. Spec mục 7 (Testcontainers thật, test đồng thời, Pact): Task 2-6. ADR 0002 (ghế sinh từ layout lúc mở bán): Task 6. ADR 0004: mọi mục 1-9 có task tương ứng.
- **Từ advisor:** (1) tạo ghế bằng open-sale, idempotent: Task 6; (2) không endpoint hold cho khách, holdId do bên gọi cấp, gửi lại trả kết quả ban đầu: Task 2 (retry test, concurrent redelivery test); (3) hoãn job quét cho tới khi có outbox: ADR 0004; (4) version bằng sequence, không hàng đếm nóng: Task 4 có test kiểm không có bảng bộ đếm; (5) hoãn Redis: ADR 0004; trùng khóa, khóa không tồn tại, vượt tối đa: Task 2 test; deadlock nhóm chồng lấn ngược thứ tự: Task 5; ghế riêng của người thua: Task 5; confirm sau hết hạn và sau khi bị người khác giữ lại: Task 3; một nguồn thời gian và test không sleep: expireHold; không @Transactional trên lớp test, latch, pool: Task 2 Step 1 và Task 5; chứng minh có răng: Task 5 Step 3; codegen không cần Docker và sửa Dockerfile hiện có: Task 1, 8; route gateway tiền tố riêng và kiểm qua :8080: Task 8; bộ nhớ 128m/512m: Task 8; graphify mỗi task: quy ước đầu kế hoạch.
- **Cố ý chưa làm:** job quét và sự kiện SeatsHeld/Released/Sold, Kafka và outbox (giai đoạn 4-5); phân quyền chủ hold, kiểm aud/azp, service credentials (giai đoạn 4); cache Redis (giai đoạn 6, theo số đo); SSE (giai đoạn 5); chọn ghế và nút "Giữ ghế" trên UI (giai đoạn 4, cùng booking); hạn chế đã biết của updated_seq (thứ tự cấp không bằng thứ tự commit) ghi trong ADR 0004.
- **Nhất quán tên:** SeatKey, Hold, HoldStatus, HoldService, SeatSnapshot(.Section/.Row), OpenSaleResult, CatalogClient, CatalogLayout(.Section/.Row), InventoryProperties khớp giữa app, persistence, web, test. Mã lỗi khớp ADR 0004 mục 6 và bảng STATUS_BY_CODE. JSON snapshot: eventId, version, sections[].{code, rows[].{label, seats}}; TS SeatSnapshot khớp.
- **Rủi ro chưa kiểm:** DDLDatabase đọc migration (Task 1 Step 5 có phương án dự phòng); cú pháp jOOQ WITH...UPDATE...FROM...FOR UPDATE và DSL.case_/make_interval; Pact JVM consumer với Boot 4; RestClient trong Boot 4; CI GitHub chưa chạy thật; thứ tự khóa chỉ được chứng minh nếu test deadlock tái hiện được khi bỏ ORDER BY (Task 5 Step 3 yêu cầu báo trung thực).
