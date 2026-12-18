# TicketPool Giai đoạn 2 – event-catalog và UI xem sự kiện, sơ đồ ghế Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** Người dùng đăng nhập Keycloak (PKCE) trên web React, xem danh sách sự kiện, mở một sự kiện và thấy sơ đồ ghế (chỉ bố cục, chưa có trạng thái ghế); organizer tạo được sự kiện qua API.

**Architecture:** Service event-catalog (Spring MVC + JPA/Hibernate + Flyway + Postgres) tự kiểm JWT, đứng sau gateway (route /api/events/**). Web (Vite + React + TypeScript) gọi gateway qua proxy dev của Vite, đăng nhập bằng oidc-client-ts. Catalog chỉ lưu **bố cục** (khu, hàng, số ghế mỗi hàng); trạng thái từng ghế thuộc seat-inventory (giai đoạn 3).

**Tech Stack:** Java 25, Spring Boot 4.2.1, Hibernate 7.4, Flyway 12, Postgres 17, Testcontainers 2.0.5, ArchUnit 1.5.1, Pact JVM 4.7.7, Node 24, Vite, React 19, TypeScript, oidc-client-ts, Vitest, Playwright, Pact JS.

**Điều kiện đầu vào:** nhánh feat/phase2-catalog-ui tách từ feat/phase1-foundation (giai đoạn 1 đã xong, đã qua ultrareview). JDK 25 ở /c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot (đặt JAVA_HOME và PATH trước khi chạy mvn). Lệnh compose luôn là: docker compose --env-file .env -f deploy/compose/compose.yaml --profile core ... Nếu hook chặn mvn qua Bash thì chạy qua ctx_execute.

**Phiên bản đã kiểm trên Maven Central/npm (2026-12-18):** artifact spring-boot-starter-webmvc, -data-jpa, -flyway, -validation, -webmvc-test, spring-boot-testcontainers (4.2.1), org.testcontainers:testcontainers-postgresql và testcontainers-junit-jupiter (2.0.5), flyway-database-postgresql (BOM: Flyway 12.11.0), au.com.dius.pact.provider:junit5 (4.7.7); npm: vite 8.4, react 19.3, typescript 7.1, oidc-client-ts 3.5, react-router 8.5, vitest 5.1, @pact-foundation/pact 17.1, @playwright/test 1.66.
**Chưa kiểm (rủi ro, người thực thi phải xử lý theo thông báo lỗi và ghi vào docs/adr/0003-phase2-deviations.md):** package import của test starter Boot 4 (ví dụ AutoConfigureMockMvc nằm ở org.springframework.boot.webmvc.test.autoconfigure), package của PostgreSQLContainer ở Testcontainers 2 (org.testcontainers.postgresql), tiền tố cấu hình route của Gateway (spring.cloud.gateway.server.webflux.routes), API PactV4 của Pact JS 17, và việc Pact JVM 4.7.7 chạy được với Boot 4 / Java 25.

**Quy ước seat key (hợp đồng cho giai đoạn 3):** ghế được định danh bằng chuỗi sectionCode:rowLabel:số (số từ 1 đến seatCount), ví dụ A:3:12. Catalog không lưu từng ghế.

---

## File structure

Backend – services/event-catalog/ (package dev.ticketpool.catalog):
- domain/ – thực thể JPA và repository: Venue, Section, SeatRow, Event, EventStatus, VenueRepository, SectionRepository, EventRepository.
- app/ – EventService, DTO (record), NotFoundException, InvalidReferenceException. Không phụ thuộc web.
- web/ – EventController, CreateEventRequest, ProblemAdvice. Chỉ gọi app/, không đụng domain/.
- config/ – SecurityConfig (JWT + role converter).
- src/main/resources/db/migration/V1__catalog.sql, db/seed/V1000__demo_data.sql (chỉ nạp qua cấu hình compose).
Gateway: route trong application.yaml.
Web – web/: src/{config.ts, auth/, api/, components/, pages/}, e2e/, vite.config.ts.
Khác: pacts/, docs/adr/0002-seat-key.md, docs/feature-map/web.md, scripts/verify-phase2.sh, .github/workflows/{event-catalog,web}.yml.

---

### Task 0: Chuẩn bị

- [ ] **Step 1:** git status phải sạch, nhánh là feat/phase2-catalog-ui. docker compose --env-file .env -f deploy/compose/compose.yaml --profile core ps phải thấy 5 container healthy/Up (nếu không: up -d --build, rồi bash scripts/verify-phase1.sh phải in PASS phase 1).
- [ ] **Step 2:** node -v phải là v24.x hoặc mới hơn; docker info chạy được.

### Task 1: Keycloak – tách client cho script và UI

Lý do: ticketpool-web phải bỏ directAccessGrants (UI chỉ dùng Authorization Code + PKCE); script verify cần client riêng.

**Files:** Modify deploy/compose/keycloak/ticketpool-realm.json, scripts/verify-phase1.sh

- [ ] **Step 1:** thay mảng clients trong ticketpool-realm.json bằng:

```json
  "clients": [
    {
      "clientId": "ticketpool-web",
      "publicClient": true,
      "standardFlowEnabled": true,
      "directAccessGrantsEnabled": false,
      "redirectUris": ["http://localhost:5173/*"],
      "webOrigins": ["http://localhost:5173"],
      "attributes": {
        "pkce.code.challenge.method": "S256",
        "post.logout.redirect.uris": "http://localhost:5173/*"
      }
    },
    {
      "clientId": "ticketpool-cli",
      "publicClient": true,
      "standardFlowEnabled": false,
      "directAccessGrantsEnabled": true
    }
  ],
```

- [ ] **Step 2:** trong scripts/verify-phase1.sh đổi client_id=ticketpool-web thành client_id=ticketpool-cli.
- [ ] **Step 3: Nạp lại realm** (Keycloak bỏ qua import khi realm đã tồn tại, nên xóa DB keycloak):

```bash
docker compose --env-file .env -f deploy/compose/compose.yaml stop keycloak
docker compose --env-file .env -f deploy/compose/compose.yaml exec -T postgres psql -U postgres -c "DROP DATABASE keycloak WITH (FORCE)" -c "CREATE DATABASE keycloak OWNER keycloak"
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d keycloak
```
Chờ ~60 giây.

- [ ] **Step 4: Kiểm chứng**

```bash
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token
curl -s -o /dev/null -w '%{http_code}\n' -d "client_id=ticketpool-cli&grant_type=password&username=alice&password=alice-dev" $KC
curl -s -o /dev/null -w '%{http_code}\n' -d "client_id=ticketpool-web&grant_type=password&username=alice&password=alice-dev" $KC
bash scripts/verify-phase1.sh
```
Expected: 200, rồi 400 (client web không còn cấp token bằng mật khẩu), rồi PASS phase 1.

- [ ] **Step 5: Commit** git add deploy/compose/keycloak scripts/verify-phase1.sh && git commit -m "build(keycloak): split cli client from web client"

### Task 2: Khung module event-catalog và schema (TDD)

**Files:** Create services/event-catalog/pom.xml, src/main/java/dev/ticketpool/catalog/EventCatalogApplication.java, src/main/resources/application.yaml, src/main/resources/db/migration/V1__catalog.sql; Modify pom.xml (thêm module)

- [ ] **Step 1: Thêm module** vào pom.xml gốc, sau dòng gateway: <module>services/event-catalog</module>

- [ ] **Step 2: Tạo services/event-catalog/pom.xml**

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
  <artifactId>event-catalog</artifactId>

  <properties>
    <pact.version>4.7.7</pact.version>
  </properties>

  <dependencies>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-data-jpa</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-flyway</artifactId></dependency>
    <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-database-postgresql</artifactId></dependency>
    <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><scope>runtime</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-validation</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-oauth2-resource-server</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-actuator</artifactId></dependency>

    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc-test</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-testcontainers</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-postgresql</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-junit-jupiter</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.springframework.security</groupId><artifactId>spring-security-test</artifactId><scope>test</scope></dependency>
    <dependency><groupId>com.tngtech.archunit</groupId><artifactId>archunit-junit5</artifactId><scope>test</scope></dependency>
    <dependency><groupId>au.com.dius.pact.provider</groupId><artifactId>junit5</artifactId><version>${pact.version}</version><scope>test</scope></dependency>
  </dependencies>

  <build>
    <plugins>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
```

- [ ] **Step 3: Tạo EventCatalogApplication.java**

```java
package dev.ticketpool.catalog;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class EventCatalogApplication {
  public static void main(String[] args) {
    SpringApplication.run(EventCatalogApplication.class, args);
  }
}
```

- [ ] **Step 4: Tạo application.yaml**

```yaml
server:
  port: 8081
spring:
  application:
    name: event-catalog
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/catalog}
    username: ${DB_USER:catalog}
    password: ${DB_PASSWORD}
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER:http://localhost:8180/realms/ticketpool}
          jwk-set-uri: ${KEYCLOAK_JWKS:http://localhost:8180/realms/ticketpool/protocol/openid-connect/certs}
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

(DB_PASSWORD không có giá trị mặc định: không để mật khẩu trong application.yaml. Test dùng Testcontainers nên không cần.)

- [ ] **Step 5: Tạo db/migration/V1__catalog.sql**

```sql
create table venue (
  id   uuid primary key,
  name varchar(200) not null
);

create table section (
  id         uuid primary key,
  venue_id   uuid not null references venue (id),
  code       varchar(20) not null,
  name       varchar(200) not null,
  sort_order int not null,
  unique (venue_id, code)
);

create table seat_row (
  id         uuid primary key,
  section_id uuid not null references section (id),
  label      varchar(20) not null,
  seat_count int not null check (seat_count between 1 and 100),
  sort_order int not null,
  unique (section_id, label)
);

create table event (
  id        uuid primary key,
  venue_id  uuid not null references venue (id),
  title     varchar(200) not null,
  starts_at timestamptz not null,
  status    varchar(20) not null check (status in ('DRAFT', 'PUBLISHED'))
);

create index event_status_starts_at on event (status, starts_at);
create index section_venue on section (venue_id);
create index seat_row_section on seat_row (section_id);
```

- [ ] **Step 6: Commit** (chưa build được vì chưa có thực thể; chỉ commit khung) git add pom.xml services/event-catalog && git commit -m "build(event-catalog): add module skeleton and schema"

### Task 3: Thực thể, repository, EventService (TDD)

**Files:** Create dưới services/event-catalog/src/main/java/dev/ticketpool/catalog/: domain/{EventStatus,Venue,Section,SeatRow,Event,VenueRepository,SectionRepository,EventRepository}.java, app/{EventService,NotFoundException,InvalidReferenceException,EventSummary,EventDetail,VenueRef,EventLayout,SectionLayout,RowLayout,PageResult,CreateEventCommand}.java. Test: src/test/java/dev/ticketpool/catalog/{TestcontainersConfig,IntegrationTest,EventServiceTest,QueryCountTest}.java

- [ ] **Step 1: Hạ tầng test** TestcontainersConfig.java:

```java
package dev.ticketpool.catalog;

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

IntegrationTest.java (lớp cơ sở, mọi test tích hợp kế thừa):

```java
package dev.ticketpool.catalog;

import dev.ticketpool.catalog.domain.Event;
import dev.ticketpool.catalog.domain.EventRepository;
import dev.ticketpool.catalog.domain.EventStatus;
import dev.ticketpool.catalog.domain.Section;
import dev.ticketpool.catalog.domain.SectionRepository;
import dev.ticketpool.catalog.domain.Venue;
import dev.ticketpool.catalog.domain.VenueRepository;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import(TestcontainersConfig.class)
abstract class IntegrationTest {

  @Autowired protected VenueRepository venues;
  @Autowired protected SectionRepository sections;
  @Autowired protected EventRepository events;
  @Autowired private EntityManagerFactory emf;

  @BeforeEach
  void cleanDatabase() {
    events.deleteAll();
    sections.deleteAll();
    venues.deleteAll();
  }

  protected Statistics statistics() {
    return emf.unwrap(SessionFactory.class).getStatistics();
  }

  /** Khu A: hàng 1 và 2 mỗi hàng 10 ghế; khu B: hàng 1 có 8 ghế (tổng 28 ghế). */
  protected Venue saveVenueWithLayout(String name) {
    Venue venue = venues.save(new Venue(name));
    Section a = new Section(venue, "A", "Khu A", 1);
    a.addRow("1", 10, 1);
    a.addRow("2", 10, 2);
    Section b = new Section(venue, "B", "Khu B", 2);
    b.addRow("1", 8, 1);
    sections.save(a);
    sections.save(b);
    return venue;
  }

  protected Event saveEvent(Venue venue, String title, Instant startsAt, EventStatus status) {
    return events.save(new Event(venue, title, startsAt, status));
  }
}
```

(Với test MockMvc ở Task 4, thêm @AutoConfigureMockMvc trên lớp test đó; nếu import không biên dịch được, tra package đúng của Boot 4 và ghi vào ADR 0003.)

- [ ] **Step 2: Viết test fail trước** EventServiceTest.java:

```java
package dev.ticketpool.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.catalog.app.CreateEventCommand;
import dev.ticketpool.catalog.app.EventLayout;
import dev.ticketpool.catalog.app.EventService;
import dev.ticketpool.catalog.app.InvalidReferenceException;
import dev.ticketpool.catalog.app.NotFoundException;
import dev.ticketpool.catalog.domain.EventStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class EventServiceTest extends IntegrationTest {

  @Autowired EventService service;

  @Test
  void listsOnlyPublishedEventsOrderedByStartTime() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    saveEvent(venue, "Muộn", Instant.parse("2027-05-01T19:00:00Z"), EventStatus.PUBLISHED);
    saveEvent(venue, "Sớm", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);
    saveEvent(venue, "Nháp", Instant.parse("2027-04-01T19:00:00Z"), EventStatus.DRAFT);

    var page = service.listPublished(0, 20);

    assertThat(page.items()).extracting("title").containsExactly("Sớm", "Muộn");
    assertThat(page.total()).isEqualTo(2);
  }

  @Test
  void draftEventIsNotFoundByPublicLookup() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var draft = saveEvent(venue, "Nháp", Instant.parse("2027-04-01T19:00:00Z"), EventStatus.DRAFT);

    assertThatThrownBy(() -> service.get(draft.getId()))
        .isInstanceOf(NotFoundException.class)
        .extracting("code").isEqualTo("EVENT_NOT_FOUND");
  }

  @Test
  void unknownEventIsNotFound() {
    assertThatThrownBy(() -> service.get(UUID.randomUUID()))
        .isInstanceOf(NotFoundException.class)
        .extracting("code").isEqualTo("EVENT_NOT_FOUND");
  }

  @Test
  void layoutListsSectionsAndRowsInOrder() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var event = saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);

    EventLayout layout = service.layout(event.getId());

    assertThat(layout.eventId()).isEqualTo(event.getId());
    assertThat(layout.sections()).extracting("code").containsExactly("A", "B");
    assertThat(layout.sections().get(0).rows()).extracting("label").containsExactly("1", "2");
    assertThat(layout.sections().get(0).rows()).extracting("seatCount").containsExactly(10, 10);
    assertThat(layout.sections().get(1).rows()).extracting("seatCount").isEqualTo(List.of(8));
  }

  @Test
  void createPublishesEventForExistingVenue() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");

    var created = service.create(new CreateEventCommand("Kịch", Instant.parse("2027-06-01T19:00:00Z"), venue.getId()));

    assertThat(service.get(created.id()).title()).isEqualTo("Kịch");
    assertThat(service.listPublished(0, 20).items()).extracting("title").containsExactly("Kịch");
  }

  @Test
  void createRejectsUnknownVenue() {
    assertThatThrownBy(() -> service.create(
            new CreateEventCommand("Kịch", Instant.parse("2027-06-01T19:00:00Z"), UUID.randomUUID())))
        .isInstanceOf(InvalidReferenceException.class)
        .extracting("code").isEqualTo("VENUE_NOT_FOUND");
  }
}
```

QueryCountTest.java (chứng cứ chống N+1 bằng thống kê Hibernate):

```java
package dev.ticketpool.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.catalog.app.EventService;
import dev.ticketpool.catalog.domain.EventStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class QueryCountTest extends IntegrationTest {

  @Autowired EventService service;

  @Test
  void listingEventsDoesNotQueryOncePerVenue() {
    for (int i = 0; i < 5; i++) {
      var venue = saveVenueWithLayout("Venue " + i);
      saveEvent(venue, "Event " + i, Instant.parse("2027-03-0" + (i + 1) + "T19:00:00Z"), EventStatus.PUBLISHED);
    }
    statistics().clear();

    var page = service.listPublished(0, 20);

    assertThat(page.items()).hasSize(5);
    assertThat(page.items()).allSatisfy(e -> assertThat(e.venueName()).startsWith("Venue"));
    assertThat(statistics().getPrepareStatementCount())
        .as("năm sự kiện ở năm địa điểm khác nhau phải cần tối đa 2 câu lệnh (danh sách + đếm)")
        .isLessThanOrEqualTo(2);
  }

  @Test
  void layoutNeedsAtMostTwoStatements() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var event = saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);
    statistics().clear();

    var layout = service.layout(event.getId());

    assertThat(layout.sections()).hasSize(2);
    assertThat(statistics().getPrepareStatementCount())
        .as("sự kiện + (khu join hàng) = 2 câu lệnh, không phụ thuộc số khu/hàng")
        .isLessThanOrEqualTo(2);
  }
}
```

- [ ] **Step 3: Chạy test, xác nhận fail (biên dịch lỗi vì chưa có lớp):** mvn -q -pl services/event-catalog test. Expected: COMPILATION ERROR.

- [ ] **Step 4: Cài đặt miền** (domain/):

EventStatus.java:
```java
package dev.ticketpool.catalog.domain;

public enum EventStatus { DRAFT, PUBLISHED }
```

Venue.java:
```java
package dev.ticketpool.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "venue")
public class Venue {

  @Id private UUID id;

  @Column(nullable = false)
  private String name;

  protected Venue() {}

  public Venue(String name) {
    this.id = UUID.randomUUID();
    this.name = name;
  }

  public UUID getId() { return id; }
  public String getName() { return name; }
}
```

SeatRow.java:
```java
package dev.ticketpool.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "seat_row")
public class SeatRow {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "section_id")
  private Section section;

  @Column(nullable = false)
  private String label;

  @Column(name = "seat_count", nullable = false)
  private int seatCount;

  @Column(name = "sort_order", nullable = false)
  private int sortOrder;

  protected SeatRow() {}

  SeatRow(Section section, String label, int seatCount, int sortOrder) {
    this.id = UUID.randomUUID();
    this.section = section;
    this.label = label;
    this.seatCount = seatCount;
    this.sortOrder = sortOrder;
  }

  public String getLabel() { return label; }
  public int getSeatCount() { return seatCount; }
  public int getSortOrder() { return sortOrder; }
}
```

Section.java:
```java
package dev.ticketpool.catalog.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "section")
public class Section {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "venue_id")
  private Venue venue;

  @Column(nullable = false)
  private String code;

  @Column(nullable = false)
  private String name;

  @Column(name = "sort_order", nullable = false)
  private int sortOrder;

  @OneToMany(mappedBy = "section", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<SeatRow> rows = new ArrayList<>();

  protected Section() {}

  public Section(Venue venue, String code, String name, int sortOrder) {
    this.id = UUID.randomUUID();
    this.venue = venue;
    this.code = code;
    this.name = name;
    this.sortOrder = sortOrder;
  }

  public Section addRow(String label, int seatCount, int sortOrder) {
    rows.add(new SeatRow(this, label, seatCount, sortOrder));
    return this;
  }

  public String getCode() { return code; }
  public String getName() { return name; }
  public int getSortOrder() { return sortOrder; }
  public List<SeatRow> getRows() { return rows; }
}
```

Event.java:
```java
package dev.ticketpool.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "event")
public class Event {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "venue_id")
  private Venue venue;

  @Column(nullable = false)
  private String title;

  @Column(name = "starts_at", nullable = false)
  private Instant startsAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private EventStatus status;

  protected Event() {}

  public Event(Venue venue, String title, Instant startsAt, EventStatus status) {
    this.id = UUID.randomUUID();
    this.venue = venue;
    this.title = title;
    this.startsAt = startsAt;
    this.status = status;
  }

  public UUID getId() { return id; }
  public Venue getVenue() { return venue; }
  public String getTitle() { return title; }
  public Instant getStartsAt() { return startsAt; }
  public EventStatus getStatus() { return status; }
}
```

Repository:
```java
package dev.ticketpool.catalog.domain;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VenueRepository extends JpaRepository<Venue, UUID> {}
```
```java
package dev.ticketpool.catalog.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SectionRepository extends JpaRepository<Section, UUID> {

  @Query("select distinct s from Section s left join fetch s.rows where s.venue.id = :venueId order by s.sortOrder")
  List<Section> findLayoutByVenueId(@Param("venueId") UUID venueId);
}
```
```java
package dev.ticketpool.catalog.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, UUID> {

  @EntityGraph(attributePaths = "venue")
  Page<Event> findByStatus(EventStatus status, Pageable pageable);

  @EntityGraph(attributePaths = "venue")
  Optional<Event> findByIdAndStatus(UUID id, EventStatus status);
}
```

- [ ] **Step 5: Cài đặt tầng app** (app/): các record và ngoại lệ:

```java
package dev.ticketpool.catalog.app;

import java.time.Instant;
import java.util.UUID;

public record EventSummary(UUID id, String title, Instant startsAt, String venueName) {}
```
```java
package dev.ticketpool.catalog.app;

import java.time.Instant;
import java.util.UUID;

public record EventDetail(UUID id, String title, Instant startsAt, VenueRef venue) {}
```
```java
package dev.ticketpool.catalog.app;

import java.util.UUID;

public record VenueRef(UUID id, String name) {}
```
```java
package dev.ticketpool.catalog.app;

import java.util.List;
import java.util.UUID;

public record EventLayout(UUID eventId, List<SectionLayout> sections) {}
```
```java
package dev.ticketpool.catalog.app;

import java.util.List;

public record SectionLayout(String code, String name, List<RowLayout> rows) {}
```
```java
package dev.ticketpool.catalog.app;

public record RowLayout(String label, int seatCount) {}
```
```java
package dev.ticketpool.catalog.app;

import java.util.List;

public record PageResult<T>(List<T> items, int page, int size, long total) {}
```
```java
package dev.ticketpool.catalog.app;

import java.time.Instant;
import java.util.UUID;

public record CreateEventCommand(String title, Instant startsAt, UUID venueId) {}
```
```java
package dev.ticketpool.catalog.app;

public class NotFoundException extends RuntimeException {
  private final String code;

  public NotFoundException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String code() { return code; }
}
```
```java
package dev.ticketpool.catalog.app;

public class InvalidReferenceException extends RuntimeException {
  private final String code;

  public InvalidReferenceException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String code() { return code; }
}
```

EventService.java:
```java
package dev.ticketpool.catalog.app;

import dev.ticketpool.catalog.domain.Event;
import dev.ticketpool.catalog.domain.EventRepository;
import dev.ticketpool.catalog.domain.EventStatus;
import dev.ticketpool.catalog.domain.SeatRow;
import dev.ticketpool.catalog.domain.Section;
import dev.ticketpool.catalog.domain.SectionRepository;
import dev.ticketpool.catalog.domain.VenueRepository;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EventService {

  private final EventRepository events;
  private final SectionRepository sections;
  private final VenueRepository venues;

  public EventService(EventRepository events, SectionRepository sections, VenueRepository venues) {
    this.events = events;
    this.sections = sections;
    this.venues = venues;
  }

  public PageResult<EventSummary> listPublished(int page, int size) {
    Page<Event> result = events.findByStatus(
        EventStatus.PUBLISHED, PageRequest.of(page, size, Sort.by("startsAt").ascending().and(Sort.by("id"))));
    return new PageResult<>(
        result.map(e -> new EventSummary(e.getId(), e.getTitle(), e.getStartsAt(), e.getVenue().getName())).getContent(),
        page, size, result.getTotalElements());
  }

  public EventDetail get(UUID id) {
    return toDetail(published(id));
  }

  public EventLayout layout(UUID id) {
    Event event = published(id);
    var layoutSections = sections.findLayoutByVenueId(event.getVenue().getId()).stream()
        .sorted(Comparator.comparingInt(Section::getSortOrder))
        .map(s -> new SectionLayout(s.getCode(), s.getName(), s.getRows().stream()
            .sorted(Comparator.comparingInt(SeatRow::getSortOrder))
            .map(r -> new RowLayout(r.getLabel(), r.getSeatCount()))
            .toList()))
        .toList();
    return new EventLayout(event.getId(), layoutSections);
  }

  @Transactional
  public EventDetail create(CreateEventCommand command) {
    var venue = venues.findById(command.venueId())
        .orElseThrow(() -> new InvalidReferenceException("VENUE_NOT_FOUND", "Venue does not exist"));
    return toDetail(events.save(new Event(venue, command.title(), command.startsAt(), EventStatus.PUBLISHED)));
  }

  private Event published(UUID id) {
    return events.findByIdAndStatus(id, EventStatus.PUBLISHED)
        .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Event does not exist"));
  }

  private static EventDetail toDetail(Event e) {
    return new EventDetail(e.getId(), e.getTitle(), e.getStartsAt(),
        new VenueRef(e.getVenue().getId(), e.getVenue().getName()));
  }
}
```

- [ ] **Step 6: Chạy test** mvn -q -pl services/event-catalog test (Docker phải chạy). Expected: 8 test pass (6 + 2). Nếu biên dịch lỗi do package import của Boot 4 hoặc Testcontainers 2, sửa theo thông báo và ghi vào docs/adr/0003-phase2-deviations.md.

- [ ] **Step 7: Chứng minh test N+1 có răng:** tạm bỏ dòng @EntityGraph(attributePaths = "venue") khỏi findByStatus, chạy mvn -q -pl services/event-catalog test -Dtest=QueryCountTest. Expected: listingEventsDoesNotQueryOncePerVenue FAIL (số câu lệnh > 2). Khôi phục @EntityGraph, chạy lại, PASS. Ghi số câu lệnh khi hỏng vào báo cáo (measured).

- [ ] **Step 8: Commit** git add services/event-catalog && git commit -m "feat(event-catalog): add catalog domain, service and query-count guard"

### Task 4: Bảo mật, controller, ProblemDetail (TDD)

**Files:** Create config/SecurityConfig.java, web/{EventController,CreateEventRequest,ProblemAdvice}.java; Test: src/test/java/dev/ticketpool/catalog/{EventApiTest,config/RealmRoleConverterTest}.java

- [ ] **Step 1: Viết test fail trước** EventApiTest.java:

```java
package dev.ticketpool.catalog;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.ticketpool.catalog.domain.EventStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@AutoConfigureMockMvc
class EventApiTest extends IntegrationTest {

  @Autowired MockMvc mvc;

  private static RequestPostProcessor customer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_customer"));
  }

  private static RequestPostProcessor organizer() {
    return jwt().authorities(new SimpleGrantedAuthority("ROLE_organizer"));
  }

  @Test
  void anonymousRequestIsUnauthorized() throws Exception {
    mvc.perform(get("/api/events")).andExpect(status().isUnauthorized());
  }

  @Test
  void healthIsPublic() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void customerListsPublishedEvents() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);

    mvc.perform(get("/api/events").with(customer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.items[0].title").value("Hòa nhạc"))
        .andExpect(jsonPath("$.items[0].venueName").value("Nhà hát Lớn"))
        .andExpect(jsonPath("$.total").value(1));
  }

  @Test
  void oversizedPageIsRejected() throws Exception {
    mvc.perform(get("/api/events").param("size", "1000").with(customer()))
        .andExpect(status().isBadRequest());
  }

  @Test
  void unknownEventReturnsProblemDetailWithBusinessCode() throws Exception {
    mvc.perform(get("/api/events/" + UUID.randomUUID()).with(customer()))
        .andExpect(status().isNotFound())
        .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
        .andExpect(jsonPath("$.code").value("EVENT_NOT_FOUND"));
  }

  @Test
  void layoutReturnsSectionsAndRows() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var event = saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);

    mvc.perform(get("/api/events/" + event.getId() + "/layout").with(customer()))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.sections[0].code").value("A"))
        .andExpect(jsonPath("$.sections[0].rows[0].seatCount").value(10))
        .andExpect(jsonPath("$.sections[1].rows[0].seatCount").value(8));
  }

  @Test
  void customerCannotCreateEvents() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    mvc.perform(post("/api/events").with(customer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("Kịch", "2027-06-01T19:00:00Z", venue.getId())))
        .andExpect(status().isForbidden());
  }

  @Test
  void organizerCreatesEvent() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    mvc.perform(post("/api/events").with(organizer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("Kịch", "2027-06-01T19:00:00Z", venue.getId())))
        .andExpect(status().isCreated())
        .andExpect(header().exists("Location"))
        .andExpect(jsonPath("$.title").value("Kịch"));
  }

  @Test
  void blankTitleIsRejected() throws Exception {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    mvc.perform(post("/api/events").with(organizer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("", "2027-06-01T19:00:00Z", venue.getId())))
        .andExpect(status().isBadRequest());
  }

  @Test
  void unknownVenueIsRejectedWithBusinessCode() throws Exception {
    mvc.perform(post("/api/events").with(organizer()).contentType(MediaType.APPLICATION_JSON)
            .content(body("Kịch", "2027-06-01T19:00:00Z", UUID.randomUUID())))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.code").value("VENUE_NOT_FOUND"));
  }

  private static String body(String title, String startsAt, UUID venueId) {
    return "{\"title\":\"" + title + "\",\"startsAt\":\"" + startsAt + "\",\"venueId\":\"" + venueId + "\"}";
  }
}
```

Test cho converter vai trò config/RealmRoleConverterTest.java (package dev.ticketpool.catalog.config):

```java
package dev.ticketpool.catalog.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;

class RealmRoleConverterTest {

  private static Jwt jwtWith(Map<String, Object> claims) {
    return Jwt.withTokenValue("t").header("alg", "none").subject("alice").claims(c -> c.putAll(claims)).build();
  }

  @Test
  void mapsKeycloakRealmRolesToSpringAuthorities() {
    var jwt = jwtWith(Map.of("realm_access", Map.of("roles", List.of("customer", "organizer"))));

    var auth = SecurityConfig.realmRoleConverter().convert(jwt);

    assertThat(auth.getAuthorities()).extracting("authority")
        .containsExactlyInAnyOrder("ROLE_customer", "ROLE_organizer");
  }

  @Test
  void tokenWithoutRealmAccessHasNoRoles() {
    var auth = SecurityConfig.realmRoleConverter().convert(jwtWith(Map.of("sub", "alice")));

    assertThat(auth.getAuthorities()).isEmpty();
  }
}
```

- [ ] **Step 2: Chạy, xác nhận fail:** mvn -q -pl services/event-catalog test -Dtest='EventApiTest,RealmRoleConverterTest'. Expected: lỗi biên dịch (chưa có SecurityConfig, controller).

- [ ] **Step 3: Cài đặt.** config/SecurityConfig.java:

```java
package dev.ticketpool.catalog.config;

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
            .requestMatchers(HttpMethod.POST, "/api/events").hasRole("organizer")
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

web/CreateEventRequest.java:
```java
package dev.ticketpool.catalog.web;

import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

record CreateEventRequest(
    @NotBlank @Size(max = 200) String title,
    @NotNull @Future Instant startsAt,
    @NotNull UUID venueId) {}
```

web/EventController.java:
```java
package dev.ticketpool.catalog.web;

import dev.ticketpool.catalog.app.CreateEventCommand;
import dev.ticketpool.catalog.app.EventDetail;
import dev.ticketpool.catalog.app.EventLayout;
import dev.ticketpool.catalog.app.EventService;
import dev.ticketpool.catalog.app.EventSummary;
import dev.ticketpool.catalog.app.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
class EventController {

  private final EventService service;

  EventController(EventService service) {
    this.service = service;
  }

  @GetMapping
  PageResult<EventSummary> list(
      @RequestParam(defaultValue = "0") @Min(0) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return service.listPublished(page, size);
  }

  @GetMapping("/{id}")
  EventDetail get(@PathVariable UUID id) {
    return service.get(id);
  }

  @GetMapping("/{id}/layout")
  EventLayout layout(@PathVariable UUID id) {
    return service.layout(id);
  }

  @PostMapping
  ResponseEntity<EventDetail> create(@Valid @RequestBody CreateEventRequest request) {
    EventDetail created = service.create(
        new CreateEventCommand(request.title(), request.startsAt(), request.venueId()));
    return ResponseEntity.created(URI.create("/api/events/" + created.id())).body(created);
  }
}
```

web/ProblemAdvice.java:
```java
package dev.ticketpool.catalog.web;

import dev.ticketpool.catalog.app.InvalidReferenceException;
import dev.ticketpool.catalog.app.NotFoundException;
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

  @ExceptionHandler(NotFoundException.class)
  ProblemDetail notFound(NotFoundException e) {
    return problem(HttpStatus.NOT_FOUND, e.getMessage(), e.code());
  }

  @ExceptionHandler(InvalidReferenceException.class)
  ProblemDetail invalidReference(InvalidReferenceException e) {
    return problem(HttpStatus.BAD_REQUEST, e.getMessage(), e.code());
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    log.error("Unhandled exception", e);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error", "INTERNAL_ERROR");
  }

  private static ProblemDetail problem(HttpStatus status, String detail, String code) {
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
    pd.setProperty("code", code);
    return pd;
  }
}
```

(Không có bản đồ lỗi cho AccessDeniedException vì quyền kiểm bằng URL ở filter chain, không bằng @PreAuthorize; nếu sau này dùng @PreAuthorize phải thêm handler cho nó trước handler Exception. traceId trong ProblemDetail để giai đoạn 6 khi có OpenTelemetry.)

- [ ] **Step 4: Chạy toàn bộ test event-catalog:** mvn -q -pl services/event-catalog test. Expected: tất cả pass (6 + 2 + 10 + 2 = 20). Báo số thật từ surefire.
- [ ] **Step 5: Commit** git add services/event-catalog && git commit -m "feat(event-catalog): add secured REST API with problem details"

### Task 5: ArchUnit cho event-catalog

**Files:** Create services/event-catalog/src/test/java/dev/ticketpool/catalog/ArchitectureTest.java

- [ ] **Step 1:**

```java
package dev.ticketpool.catalog;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.catalog", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.catalog..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.inventory..",
          "dev.ticketpool.booking..", "dev.ticketpool.payment..",
          "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule webUsesAppNotEntities = noClasses()
      .that().resideInAPackage("..catalog.web..")
      .should().dependOnClassesThat().resideInAPackage("..catalog.domain..");

  @ArchTest
  static final ArchRule appDoesNotKnowWeb = noClasses()
      .that().resideInAPackage("..catalog.app..")
      .should().dependOnClassesThat().resideInAnyPackage("..catalog.web..", "org.springframework.web..");
}
```

- [ ] **Step 2:** mvn -q -pl services/event-catalog test -Dtest=ArchitectureTest. Expected: 3 test pass. Chứng minh có răng: tạm thêm import dev.ticketpool.catalog.domain.Event vào EventController, chạy lại, thấy webUsesAppNotEntities FAIL, rồi gỡ.
- [ ] **Step 3: Commit** git add services/event-catalog && git commit -m "test(event-catalog): enforce layer and service boundaries"

### Task 6: Dữ liệu demo, Dockerfile, Compose, route gateway

**Files:** Create services/event-catalog/src/main/resources/db/seed/V1000__demo_data.sql, services/event-catalog/Dockerfile; Modify services/gateway/Dockerfile, services/gateway/src/main/resources/application.yaml, services/gateway/src/test/java/dev/ticketpool/gateway/SecurityTest.java, deploy/compose/compose.yaml, scripts/verify-phase1.sh

- [ ] **Step 1: Seed** V1000__demo_data.sql (không nằm trong db/migration nên chỉ nạp khi cấu hình spring.flyway.locations có db/seed):

```sql
insert into venue (id, name) values ('11111111-1111-4111-8111-111111111111', 'Nhà hát Lớn');

insert into section (id, venue_id, code, name, sort_order) values
  ('a0000000-0000-4000-8000-00000000000a', '11111111-1111-4111-8111-111111111111', 'A', 'Khu A', 1),
  ('a0000000-0000-4000-8000-00000000000b', '11111111-1111-4111-8111-111111111111', 'B', 'Khu B', 2),
  ('a0000000-0000-4000-8000-00000000000c', '11111111-1111-4111-8111-111111111111', 'C', 'Ban công', 3);

insert into seat_row (id, section_id, label, seat_count, sort_order)
select gen_random_uuid(), s.id, g::text, 12, g
from section s cross join generate_series(1, 6) g
where s.code in ('A', 'B') and s.venue_id = '11111111-1111-4111-8111-111111111111';

insert into seat_row (id, section_id, label, seat_count, sort_order)
select gen_random_uuid(), s.id, g::text, 16, g
from section s cross join generate_series(1, 4) g
where s.code = 'C' and s.venue_id = '11111111-1111-4111-8111-111111111111';

insert into event (id, venue_id, title, starts_at, status) values
  ('e0000000-0000-4000-8000-000000000001', '11111111-1111-4111-8111-111111111111', 'Hòa nhạc Mùa Xuân', '2027-03-15T19:30:00Z', 'PUBLISHED'),
  ('e0000000-0000-4000-8000-000000000002', '11111111-1111-4111-8111-111111111111', 'Kịch Romeo và Juliet', '2027-04-02T19:00:00Z', 'PUBLISHED'),
  ('e0000000-0000-4000-8000-000000000003', '11111111-1111-4111-8111-111111111111', 'Đêm nhạc Giáng sinh (nháp)', '2027-12-24T19:00:00Z', 'DRAFT');
```
Tổng ghế: khu A 72 + khu B 72 + ban công 64 = 208.

- [ ] **Step 2: Dockerfile cho cả hai service.** Vì root pom liệt kê cả hai module, mỗi Dockerfile phải COPY pom của mọi module (nếu thiếu, Maven báo child module không tồn tại). services/event-catalog/Dockerfile:

```dockerfile
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY services/gateway/pom.xml services/gateway/pom.xml
COPY services/event-catalog/pom.xml services/event-catalog/pom.xml
COPY services/event-catalog services/event-catalog
RUN mvn -q -B -pl services/event-catalog -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 app
USER app
WORKDIR /app
COPY --from=build /src/services/event-catalog/target/event-catalog-*.jar app.jar
ENV JAVA_OPTS="-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=75"
EXPOSE 8081
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
```
Sửa services/gateway/Dockerfile cho tương ứng: thay phần COPY bằng
```dockerfile
COPY pom.xml .
COPY services/gateway/pom.xml services/gateway/pom.xml
COPY services/event-catalog/pom.xml services/event-catalog/pom.xml
COPY services/gateway services/gateway
```

- [ ] **Step 3: Route gateway.** Thêm vào services/gateway/src/main/resources/application.yaml (dưới khóa spring:):

```yaml
  cloud:
    gateway:
      server:
        webflux:
          routes:
            - id: event-catalog
              uri: ${CATALOG_URI:http://localhost:8081}
              predicates:
                - Path=/api/events/**
```
(Nếu tiền tố cấu hình không có hiệu lực ở Spring Cloud 2026.0.1, tra tài liệu của starter spring-cloud-starter-gateway-server-webflux và ghi vào ADR 0003.)

Sửa SecurityTest.java của gateway: trong apiWithValidJwtPassesSecurity đổi đường dẫn /api/events thành /api/unrouted (đường dẫn không có route nên vẫn 404; /api/events giờ là route thật nên sẽ cho 5xx khi upstream không chạy). Trong apiWithoutTokenIsUnauthorized cũng đổi sang /api/unrouted cho nhất quán.

- [ ] **Step 4: Compose.** Thêm service vào deploy/compose/compose.yaml:

```yaml
  event-catalog:
    build:
      context: ../..
      dockerfile: services/event-catalog/Dockerfile
    profiles: [core, full]
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/catalog
      DB_USER: catalog
      DB_PASSWORD: catalog-dev
      SPRING_FLYWAY_LOCATIONS: classpath:db/migration,classpath:db/seed
      KEYCLOAK_ISSUER: http://localhost:8180/realms/ticketpool
      KEYCLOAK_JWKS: http://keycloak:8080/realms/ticketpool/protocol/openid-connect/certs
      JAVA_OPTS: -XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx256m -XX:MaxDirectMemorySize=64m
    depends_on:
      postgres: { condition: service_healthy }
    ports: ["127.0.0.1:8081:8081"]
    mem_limit: 512m
```
và trong service gateway thêm vào environment CATALOG_URI: http://event-catalog:8081 và vào depends_on event-catalog: { condition: service_started }.

Sửa scripts/verify-phase1.sh: mọi /api/events thành /api/unrouted (kỳ vọng vẫn 401 khi ẩn danh, 404 khi có token).

- [ ] **Step 5: Chạy**

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"; export PATH="$JAVA_HOME/bin:$PATH"
mvn -q -B test
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
sleep 45 && bash scripts/verify-phase1.sh
```
Expected: toàn bộ test của hai module pass; PASS phase 1.

- [ ] **Step 6: Commit** git add -A services deploy scripts && git commit -m "build(event-catalog): seed data, image, compose service and gateway route"

### Task 7: Script verify giai đoạn 2 (API qua gateway)

**Files:** Create scripts/verify-phase2.sh

- [ ] **Step 1:** tạo script (dùng node để đọc JSON vì máy không chắc có jq):

```bash
#!/usr/bin/env bash
set -euo pipefail
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token

token() {
  curl -s -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$2" "$KC" \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>process.stdout.write(JSON.parse(s).access_token))'
}
code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const j=JSON.parse(s);process.stdout.write(String(eval(process.argv[1])))})' "$1"; }
fail() { echo "FAIL $1"; exit 1; }

ALICE=$(token alice alice-dev)
OLIVIA=$(token olivia olivia-dev)
A="Authorization: Bearer $ALICE"
O="Authorization: Bearer $OLIVIA"

[ "$(code $GW/api/events)" = 401 ] || fail "anonymous list should be 401"

LIST=$(curl -s -H "$A" "$GW/api/events")
[ "$(echo "$LIST" | json 'j.total')" = 2 ] || fail "expected 2 published events, got: $LIST"
ID=$(echo "$LIST" | json 'j.items[0].id')
[ "$(echo "$LIST" | json 'j.items[0].title')" = "Hòa nhạc Mùa Xuân" ] || fail "first event title"

[ "$(code -H "$A" $GW/api/events/$ID)" = 200 ] || fail "detail"
LAYOUT=$(curl -s -H "$A" "$GW/api/events/$ID/layout")
SEATS=$(echo "$LAYOUT" | json 'j.sections.flatMap(s=>s.rows).reduce((n,r)=>n+r.seatCount,0)')
[ "$SEATS" = 208 ] || fail "expected 208 seats, got $SEATS"

[ "$(code -H "$A" $GW/api/events/00000000-0000-4000-8000-000000000000)" = 404 ] || fail "unknown event should be 404"

VENUE=$(curl -s -H "$A" "$GW/api/events/$ID" | json 'j.venue.id')
BODY="{\"title\":\"Kịch mới\",\"startsAt\":\"2027-09-01T19:00:00Z\",\"venueId\":\"$VENUE\"}"
[ "$(code -X POST -H "$A" -H 'Content-Type: application/json' -d "$BODY" $GW/api/events)" = 403 ] || fail "customer create should be 403"
[ "$(code -X POST -H "$O" -H 'Content-Type: application/json' -d "$BODY" $GW/api/events)" = 201 ] || fail "organizer create should be 201"

echo "PASS phase 2 api"
```
Lưu ý: script tạo thêm một sự kiện mỗi lần chạy nên chỉ chạy được lần đầu trên dữ liệu seed (total = 2). Để chạy lại: xóa DB catalog (docker compose ... exec -T postgres psql -U postgres -c "DROP DATABASE catalog WITH (FORCE)" -c "CREATE DATABASE catalog OWNER catalog") rồi restart event-catalog. Ghi cách này vào docs/runbooks/reset-catalog.md.

- [ ] **Step 2:** bash scripts/verify-phase2.sh. Expected: PASS phase 2 api. Kết quả roles qua Keycloak (olivia là organizer) chứng minh converter ROLE_ hoạt động với token thật.
- [ ] **Step 3: Commit** git add scripts docs/runbooks && git commit -m "test: add phase 2 API verify script"

### Task 8: ADR hợp đồng seat key

**Files:** Create docs/adr/0002-seat-key.md

- [ ] **Step 1:**

```markdown
# ADR 0002 – Định danh ghế (seat key)

Trạng thái: chấp nhận, 2026-12-18.

## Bối cảnh
event-catalog chỉ lưu bố cục (khu, hàng, số ghế mỗi hàng). seat-inventory (giai đoạn 3) cần một định danh ổn định cho từng ghế của từng sự kiện, và UI cần cùng định danh đó để tô trạng thái.

## Quyết định
Seat key = sectionCode:rowLabel:số, số từ 1 đến seatCount (ví dụ A:3:12). Với một sự kiện, ghế được xác định bởi cặp (eventId, seat key). seat-inventory sinh các dòng ghế từ layout của sự kiện khi sự kiện được mở bán.

## Hệ quả
- Đổi mã khu hoặc nhãn hàng sau khi mở bán là thay đổi phá vỡ; layout của sự kiện đã publish được coi là bất biến (kiểm ở giai đoạn 3).
- Không có bảng ghế trong catalog nên không cần đồng bộ hàng nghìn dòng giữa hai service.
```

- [ ] **Step 2: Commit** git add docs/adr && git commit -m "docs(adr): define seat key contract"

### Task 9: Khung web (Vite + React + TypeScript)

**Files:** Create web/ (toàn bộ). Lệnh làm việc trong thư mục web/.

- [ ] **Step 1: Scaffold** (từ gốc repo):

```bash
npm create vite@latest web -- --template react-ts
cd web && npm install
npm install oidc-client-ts react-router
npm install -D vitest jsdom @testing-library/react @testing-library/jest-dom @testing-library/user-event @types/node @playwright/test @pact-foundation/pact
```
Xóa phần mẫu của Vite: src/App.css, src/assets/, nội dung index.css (giữ file rỗng hoặc CSS ở Task 12), public/vite.svg và các tham chiếu tới chúng. Ghi các phiên bản đã cài (từ package.json) vào docs/adr/0003-phase2-deviations.md nếu khác bảng phiên bản ở đầu kế hoạch.

- [ ] **Step 2: web/vite.config.ts**

```ts
import { defineConfig } from 'vitest/config';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    strictPort: true,
    proxy: { '/api': 'http://localhost:8080' },
  },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
    include: ['src/**/*.test.{ts,tsx}'],
    exclude: ['src/**/*.pact.test.ts', 'e2e/**', 'node_modules/**'],
  },
});
```

- [ ] **Step 3: web/vitest.pact.config.ts** (chạy riêng các test hợp đồng)

```ts
import { defineConfig } from 'vitest/config';

export default defineConfig({
  test: { environment: 'node', include: ['src/**/*.pact.test.ts'] },
});
```

- [ ] **Step 4: web/src/test/setup.ts**

```ts
import '@testing-library/jest-dom/vitest';
```

- [ ] **Step 5: scripts trong web/package.json** (thay mục "scripts"):

```json
  "scripts": {
    "dev": "vite",
    "typecheck": "tsc -b --noEmit",
    "build": "tsc -b && vite build",
    "test": "vitest run",
    "test:pact": "vitest run --config vitest.pact.config.ts",
    "e2e": "playwright test"
  },
```
Nếu cấu hình tsconfig do template sinh ra không chấp nhận tsc -b --noEmit, dùng đúng lệnh mà template dùng cho build và ghi lại.

- [ ] **Step 6: Kiểm:** cd web && npm run typecheck && npm run build. Expected: thành công.
- [ ] **Step 7: Commit** git add web && git commit -m "build(web): scaffold vite react typescript app"
(Đảm bảo web/node_modules và web/dist không vào git: .gitignore gốc đã có node_modules/; thêm dist/ và web/test-results/, web/playwright-report/ vào .gitignore.)

### Task 10: SeatMap và seatKey (TDD, thuần giao diện)

**Files:** Create web/src/api/types.ts, web/src/components/SeatMap.tsx, web/src/components/SeatMap.test.tsx

- [ ] **Step 1: web/src/api/types.ts**

```ts
export interface EventSummary {
  id: string;
  title: string;
  startsAt: string;
  venueName: string;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface EventDetail {
  id: string;
  title: string;
  startsAt: string;
  venue: { id: string; name: string };
}

export interface RowLayout {
  label: string;
  seatCount: number;
}

export interface SectionLayout {
  code: string;
  name: string;
  rows: RowLayout[];
}

export interface EventLayout {
  eventId: string;
  sections: SectionLayout[];
}
```

- [ ] **Step 2: Viết test fail trước** SeatMap.test.tsx:

```tsx
import { render, screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import type { EventLayout } from '../api/types';
import { SeatMap, seatKey } from './SeatMap';

const layout: EventLayout = {
  eventId: 'e1',
  sections: [
    { code: 'A', name: 'Khu A', rows: [{ label: '1', seatCount: 3 }, { label: '2', seatCount: 2 }] },
    { code: 'B', name: 'Khu B', rows: [{ label: '1', seatCount: 4 }] },
  ],
};

describe('seatKey', () => {
  it('joins section code, row label and seat number', () => {
    expect(seatKey('A', '3', 12)).toBe('A:3:12');
  });
});

describe('SeatMap', () => {
  it('renders one seat per seat in the layout, labelled by seat key', () => {
    render(<SeatMap layout={layout} />);

    expect(screen.getAllByLabelText(/^Ghế /)).toHaveLength(9);
    expect(screen.getByLabelText('Ghế A:1:1')).toBeInTheDocument();
    expect(screen.getByLabelText('Ghế A:2:2')).toBeInTheDocument();
    expect(screen.getByLabelText('Ghế B:1:4')).toBeInTheDocument();
    expect(screen.queryByLabelText('Ghế A:2:3')).not.toBeInTheDocument();
  });

  it('groups seats under their section heading', () => {
    render(<SeatMap layout={layout} />);

    const sectionB = screen.getByRole('region', { name: 'Khu B' });
    expect(within(sectionB).getAllByLabelText(/^Ghế /)).toHaveLength(4);
  });
});
```

- [ ] **Step 3:** cd web && npx vitest run src/components. Expected: FAIL (không tìm thấy ./SeatMap).

- [ ] **Step 4: Cài đặt** SeatMap.tsx:

```tsx
import type { EventLayout } from '../api/types';

export function seatKey(sectionCode: string, rowLabel: string, seatNumber: number): string {
  return sectionCode + ':' + rowLabel + ':' + seatNumber;
}

export function SeatMap({ layout }: { layout: EventLayout }) {
  return (
    <div className="seat-map">
      {layout.sections.map((section) => (
        <section key={section.code} aria-label={section.name} className="seat-section">
          <h3>{section.name}</h3>
          {section.rows.map((row) => (
            <div key={row.label} className="seat-row">
              <span className="row-label">{row.label}</span>
              {Array.from({ length: row.seatCount }, (_, i) => {
                const key = seatKey(section.code, row.label, i + 1);
                return <span key={key} className="seat" data-seat={key} aria-label={'Ghế ' + key} />;
              })}
            </div>
          ))}
        </section>
      ))}
    </div>
  );
}
```

- [ ] **Step 5:** chạy lại, Expected: 3 test pass. Thêm CSS tối thiểu vào src/index.css (.seat { display:inline-block; width:18px; height:18px; margin:2px; border-radius:4px; background:#cbd5e1 }, .seat-row { display:flex; align-items:center }, .row-label { width:2rem }).
- [ ] **Step 6: Commit** git add web && git commit -m "feat(web): add seat map component"

### Task 11: Đăng nhập OIDC (Authorization Code + PKCE)

**Files:** Create web/src/config.ts, web/src/auth/{userManager.ts,AuthContext.tsx,CallbackPage.tsx}

- [ ] **Step 1: web/src/config.ts**

```ts
export const config = {
  authority: import.meta.env.VITE_OIDC_AUTHORITY ?? 'http://localhost:8180/realms/ticketpool',
  clientId: 'ticketpool-web',
};
```

- [ ] **Step 2: web/src/auth/userManager.ts** (oidc-client-ts mặc định dùng PKCE S256 với response_type=code)

```ts
import { UserManager, WebStorageStateStore } from 'oidc-client-ts';
import { config } from '../config';

export const userManager = new UserManager({
  authority: config.authority,
  client_id: config.clientId,
  redirect_uri: window.location.origin + '/callback',
  post_logout_redirect_uri: window.location.origin,
  response_type: 'code',
  scope: 'openid profile',
  userStore: new WebStorageStateStore({ store: window.sessionStorage }),
});
```

- [ ] **Step 3: web/src/auth/AuthContext.tsx**

```tsx
import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import type { User } from 'oidc-client-ts';
import { userManager } from './userManager';

interface AuthState {
  /** undefined: đang kiểm tra; null: chưa đăng nhập */
  user: User | null | undefined;
  login: () => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthState | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<User | null | undefined>(undefined);

  useEffect(() => {
    let active = true;
    userManager.getUser().then((u) => {
      if (active) setUser(u && !u.expired ? u : null);
    });
    const onLoaded = (u: User) => setUser(u);
    const onGone = () => setUser(null);
    userManager.events.addUserLoaded(onLoaded);
    userManager.events.addUserUnloaded(onGone);
    userManager.events.addAccessTokenExpired(onGone);
    return () => {
      active = false;
      userManager.events.removeUserLoaded(onLoaded);
      userManager.events.removeUserUnloaded(onGone);
      userManager.events.removeAccessTokenExpired(onGone);
    };
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      user,
      login: () => userManager.signinRedirect({ state: window.location.pathname }),
      logout: () => userManager.signoutRedirect(),
    }),
    [user],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthState {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
```

- [ ] **Step 4: web/src/auth/CallbackPage.tsx** (cờ useRef để StrictMode không gọi signinCallback hai lần: lần hai sẽ lỗi vì state đã bị dùng)

```tsx
import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router';
import { userManager } from './userManager';

export function CallbackPage() {
  const navigate = useNavigate();
  const started = useRef(false);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    if (started.current) return;
    started.current = true;
    userManager
      .signinCallback()
      .then((user) => navigate(typeof user?.state === 'string' ? user.state : '/', { replace: true }))
      .catch((e: unknown) => setError(e instanceof Error ? e.message : 'Đăng nhập thất bại'));
  }, [navigate]);

  return error ? <p role="alert">{error}</p> : <p>Đang đăng nhập…</p>;
}
```

- [ ] **Step 5:** cd web && npm run typecheck. Expected: không lỗi (chưa nối vào App; nối ở Task 13).
- [ ] **Step 6: Commit** git add web && git commit -m "feat(web): add OIDC login with PKCE"

### Task 12: Client API, danh sách sự kiện, trang chi tiết (TDD phần hiển thị)

**Files:** Create web/src/api/{client.ts,events.ts}, web/src/hooks/useAsync.ts, web/src/pages/{EventListPage.tsx,EventDetailPage.tsx}, web/src/pages/EventListView.test.tsx

- [ ] **Step 1: web/src/api/client.ts**

```ts
export class ApiError extends Error {
  constructor(
    readonly status: number,
    readonly body: { code?: string; detail?: string } | null,
  ) {
    super('API error ' + status + (body?.code ? ' ' + body.code : ''));
  }
}

export async function apiGet<T>(url: string, token: string, signal?: AbortSignal): Promise<T> {
  const response = await fetch(url, {
    headers: { Authorization: 'Bearer ' + token, Accept: 'application/json' },
    signal,
  });
  if (!response.ok) {
    throw new ApiError(response.status, await response.json().catch(() => null));
  }
  return (await response.json()) as T;
}
```

- [ ] **Step 2: web/src/api/events.ts** (nhận baseUrl để test hợp đồng trỏ vào mock server)

```ts
import { apiGet } from './client';
import type { EventDetail, EventLayout, EventSummary, Page } from './types';

export function createEventsApi(baseUrl = '') {
  return {
    list: (token: string, page = 0, size = 20, signal?: AbortSignal) =>
      apiGet<Page<EventSummary>>(baseUrl + '/api/events?page=' + page + '&size=' + size, token, signal),
    get: (token: string, id: string, signal?: AbortSignal) =>
      apiGet<EventDetail>(baseUrl + '/api/events/' + id, token, signal),
    layout: (token: string, id: string, signal?: AbortSignal) =>
      apiGet<EventLayout>(baseUrl + '/api/events/' + id + '/layout', token, signal),
  };
}

export const eventsApi = createEventsApi();
```

- [ ] **Step 3: web/src/hooks/useAsync.ts**

```ts
import { useEffect, useState } from 'react';

export type AsyncState<T> =
  | { status: 'loading' }
  | { status: 'error'; error: unknown }
  | { status: 'ready'; data: T };

export function useAsync<T>(load: (signal: AbortSignal) => Promise<T>, deps: unknown[]): AsyncState<T> {
  const [state, setState] = useState<AsyncState<T>>({ status: 'loading' });
  useEffect(() => {
    const controller = new AbortController();
    setState({ status: 'loading' });
    load(controller.signal).then(
      (data) => setState({ status: 'ready', data }),
      (error: unknown) => {
        if (!controller.signal.aborted) setState({ status: 'error', error });
      },
    );
    return () => controller.abort();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, deps);
  return state;
}
```

- [ ] **Step 4: Viết test fail trước** EventListView.test.tsx:

```tsx
import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router';
import { describe, expect, it } from 'vitest';
import type { EventSummary } from '../api/types';
import { EventListView } from './EventListPage';

const events: EventSummary[] = [
  { id: 'e1', title: 'Hòa nhạc Mùa Xuân', startsAt: '2027-03-15T19:30:00Z', venueName: 'Nhà hát Lớn' },
  { id: 'e2', title: 'Kịch Romeo và Juliet', startsAt: '2027-04-02T19:00:00Z', venueName: 'Nhà hát Lớn' },
];

describe('EventListView', () => {
  it('links each event to its detail page', () => {
    render(<MemoryRouter><EventListView events={events} /></MemoryRouter>);

    expect(screen.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ })).toHaveAttribute('href', '/events/e1');
    expect(screen.getByRole('link', { name: /Kịch Romeo và Juliet/ })).toHaveAttribute('href', '/events/e2');
  });

  it('shows the venue name for each event', () => {
    render(<MemoryRouter><EventListView events={events} /></MemoryRouter>);

    expect(screen.getAllByText('Nhà hát Lớn')).toHaveLength(2);
  });

  it('says so when there are no events', () => {
    render(<MemoryRouter><EventListView events={[]} /></MemoryRouter>);

    expect(screen.getByText('Chưa có sự kiện nào.')).toBeInTheDocument();
  });
});
```

- [ ] **Step 5:** npx vitest run src/pages. Expected: FAIL (chưa có EventListPage).

- [ ] **Step 6: Cài đặt** EventListPage.tsx:

```tsx
import { Link } from 'react-router';
import { eventsApi } from '../api/events';
import type { EventSummary } from '../api/types';
import { useAuth } from '../auth/AuthContext';
import { useAsync } from '../hooks/useAsync';

const dateFormat = new Intl.DateTimeFormat('vi-VN', { dateStyle: 'long', timeStyle: 'short' });

export function EventListView({ events }: { events: EventSummary[] }) {
  if (events.length === 0) return <p>Chưa có sự kiện nào.</p>;
  return (
    <ul className="event-list">
      {events.map((e) => (
        <li key={e.id}>
          <Link to={'/events/' + e.id}>{e.title}</Link>
          <div>{dateFormat.format(new Date(e.startsAt))}</div>
          <div>{e.venueName}</div>
        </li>
      ))}
    </ul>
  );
}

export function EventListPage() {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const state = useAsync((signal) => eventsApi.list(token, 0, 20, signal), [token]);

  return (
    <>
      <h1>Sự kiện</h1>
      {state.status === 'loading' && <p>Đang tải…</p>}
      {state.status === 'error' && <p role="alert">Không tải được danh sách sự kiện.</p>}
      {state.status === 'ready' && <EventListView events={state.data.items} />}
    </>
  );
}
```

EventDetailPage.tsx:
```tsx
import { useParams } from 'react-router';
import { eventsApi } from '../api/events';
import { ApiError } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { SeatMap } from '../components/SeatMap';
import { useAsync } from '../hooks/useAsync';

export function EventDetailPage() {
  const { id = '' } = useParams();
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const state = useAsync(
    async (signal) => {
      const [event, layout] = await Promise.all([
        eventsApi.get(token, id, signal),
        eventsApi.layout(token, id, signal),
      ]);
      return { event, layout };
    },
    [token, id],
  );

  if (state.status === 'loading') return <p>Đang tải…</p>;
  if (state.status === 'error') {
    const notFound = state.error instanceof ApiError && state.error.status === 404;
    return <p role="alert">{notFound ? 'Không tìm thấy sự kiện.' : 'Không tải được sự kiện.'}</p>;
  }

  const { event, layout } = state.data;
  const seatTotal = layout.sections.reduce((n, s) => n + s.rows.reduce((m, r) => m + r.seatCount, 0), 0);
  return (
    <>
      <h1>{event.title}</h1>
      <p>{event.venue.name}</p>
      <p>{seatTotal} ghế</p>
      <SeatMap layout={layout} />
    </>
  );
}
```

- [ ] **Step 7:** npx vitest run. Expected: 6 test pass (3 SeatMap + 3 EventListView).
- [ ] **Step 8: Commit** git add web && git commit -m "feat(web): add event list and detail pages"

### Task 13: Nối App, định tuyến, đăng nhập; chạy thật trên trình duyệt

**Files:** Create web/src/App.tsx; Modify web/src/main.tsx

- [ ] **Step 1: web/src/App.tsx**

```tsx
import { BrowserRouter, Link, Route, Routes } from 'react-router';
import { AuthProvider, useAuth } from './auth/AuthContext';
import { CallbackPage } from './auth/CallbackPage';
import { EventDetailPage } from './pages/EventDetailPage';
import { EventListPage } from './pages/EventListPage';

function Shell() {
  const { user, login, logout } = useAuth();

  return (
    <>
      <header className="app-header">
        <Link to="/">TicketPool</Link>
        {user ? (
          <button onClick={() => void logout()}>Đăng xuất ({user.profile.preferred_username})</button>
        ) : (
          <button onClick={() => void login()}>Đăng nhập</button>
        )}
      </header>
      <main>
        <Routes>
          <Route path="/callback" element={<CallbackPage />} />
          <Route path="*" element={<Protected />} />
        </Routes>
      </main>
    </>
  );
}

function Protected() {
  const { user } = useAuth();
  if (user === undefined) return <p>Đang kiểm tra phiên…</p>;
  if (user === null) return <p>Vui lòng đăng nhập để xem sự kiện.</p>;
  return (
    <Routes>
      <Route path="/" element={<EventListPage />} />
      <Route path="/events/:id" element={<EventDetailPage />} />
      <Route path="*" element={<p>Không tìm thấy trang.</p>} />
    </Routes>
  );
}

export function App() {
  return (
    <BrowserRouter>
      <AuthProvider>
        <Shell />
      </AuthProvider>
    </BrowserRouter>
  );
}
```

- [ ] **Step 2: web/src/main.tsx**

```tsx
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import './index.css';
import { App } from './App';

createRoot(document.getElementById('root')!).render(
  <StrictMode>
    <App />
  </StrictMode>,
);
```

- [ ] **Step 3: Kiểm:** cd web && npm run typecheck && npm test && npm run build. Expected: thành công.
- [ ] **Step 4: Chạy thật (bằng chứng):** stack compose đang chạy; cd web && npm run dev (nền). Dùng Playwright hoặc trình duyệt thật (claude-in-chrome nếu có) để: mở http://localhost:5173, bấm Đăng nhập, đăng nhập alice/alice-dev, thấy danh sách có "Hòa nhạc Mùa Xuân", mở sự kiện, thấy "208 ghế". Chụp ảnh lưu docs/evidence/phase2-event-detail.png. Nếu Keycloak chặn redirect hoặc CORS, ghi nguyên nhân và sửa tối thiểu.
- [ ] **Step 5: Commit** git add web docs/evidence && git commit -m "feat(web): wire routing and login into the app"

### Task 14: E2E Playwright và Feature Map

**Files:** Create web/playwright.config.ts, web/e2e/events.spec.ts, docs/feature-map/web.md

- [ ] **Step 1: web/playwright.config.ts**

```ts
import { defineConfig, devices } from '@playwright/test';

export default defineConfig({
  testDir: './e2e',
  timeout: 60_000,
  use: { baseURL: 'http://localhost:5173', screenshot: 'only-on-failure', trace: 'retain-on-failure' },
  projects: [{ name: 'chromium', use: { ...devices['Desktop Chrome'] } }],
  webServer: {
    command: 'npm run dev',
    url: 'http://localhost:5173',
    reuseExistingServer: true,
  },
});
```

- [ ] **Step 2: web/e2e/events.spec.ts**

```ts
import { expect, test, type Page } from '@playwright/test';

async function loginAs(page: Page, username: string, password: string) {
  await page.goto('/');
  await page.getByRole('button', { name: 'Đăng nhập' }).click();
  await page.locator('#username').fill(username);
  await page.locator('#password').fill(password);
  await page.locator('#kc-login').click();
  await expect(page.getByRole('heading', { name: 'Sự kiện' })).toBeVisible();
}

test('anonymous visitor is asked to sign in', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByText('Vui lòng đăng nhập để xem sự kiện.')).toBeVisible();
});

test('customer browses events and sees the seat map', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');

  await expect(page.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ })).toBeVisible();
  await expect(page.getByText('Đêm nhạc Giáng sinh (nháp)')).toHaveCount(0);

  await page.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ }).click();
  await expect(page.getByRole('heading', { name: 'Hòa nhạc Mùa Xuân' })).toBeVisible();
  await expect(page.getByText('208 ghế')).toBeVisible();
  await expect(page.locator('[data-seat]')).toHaveCount(208);
  await expect(page.locator('[data-seat="A:1:1"]')).toHaveCount(1);
});

test('signing out returns to the anonymous state', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');
  await page.getByRole('button', { name: /Đăng xuất/ }).click();
  await expect(page.getByRole('button', { name: 'Đăng nhập' })).toBeVisible();
});
```

- [ ] **Step 3: Chạy:** cd web && npx playwright install chromium && npm run e2e. Expected: 3 test pass với stack compose đang chạy và dữ liệu seed. Lưu output vào báo cáo (measured). Nếu logout không quay về URL của app (post_logout_redirect_uri), sửa realm ở Task 1 cho đúng thay vì nới điều kiện test.

- [ ] **Step 4: docs/feature-map/web.md** (Feature Map theo CLAUDE.md §2):

```markdown
# Feature map – web

| Tính năng | Đường đi | Mục tiêu DOM / chứng cứ |
|---|---|---|
| Đăng nhập | / → nút "Đăng nhập" → Keycloak → /callback → / | role=button name="Đăng nhập"; Keycloak #username #password #kc-login |
| Đăng xuất | nút "Đăng xuất (<user>)" | quay về trạng thái ẩn danh |
| Danh sách sự kiện | / (cần đăng nhập) | heading "Sự kiện"; link theo tên sự kiện; chỉ sự kiện PUBLISHED |
| Chi tiết + sơ đồ ghế | /events/:id | heading tên sự kiện; "N ghế"; [data-seat="<section>:<row>:<n>"] |

Kiểm chứng: web/e2e/events.spec.ts (Playwright), web/src/components/SeatMap.test.tsx (Vitest).
```

- [ ] **Step 5: Commit** git add web docs/feature-map && git commit -m "test(web): add playwright e2e and feature map"

### Task 15: CI cho event-catalog và web

**Files:** Create .github/workflows/event-catalog.yml, .github/workflows/web.yml

- [ ] **Step 1: event-catalog.yml**

```yaml
name: event-catalog
on:
  push:
    branches: [main, master]
    paths: ['services/event-catalog/**', 'pacts/**', 'pom.xml', '.github/workflows/event-catalog.yml']
  pull_request:
    paths: ['services/event-catalog/**', 'pacts/**', 'pom.xml', '.github/workflows/event-catalog.yml']
permissions:
  contents: read
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@11d5960a326750d5838078e36cf38b85af677262 # v4
      - uses: actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3 # v4
        with: { distribution: temurin, java-version: '25', cache: maven }
      - run: mvn -B -pl services/event-catalog -am verify
      - run: docker build -f services/event-catalog/Dockerfile -t ticketpool/event-catalog:ci .
      - uses: aquasecurity/trivy-action@915b19bbe73b92a6cf82a1bc12b087c9a19a5fe2 # v0.28.0
        with: { image-ref: 'ticketpool/event-catalog:ci', severity: 'CRITICAL,HIGH', exit-code: '1', ignore-unfixed: true }
```
(Testcontainers cần Docker; runner ubuntu-latest có sẵn.) Đồng bộ danh sách branch với gateway.yml nếu workflow đó khác.

- [ ] **Step 2: web.yml** (SHA actions/setup-node v4 đã tra: 49933ea5288caeca8642d1e84afbd3f7d6820020)

```yaml
name: web
on:
  push:
    branches: [main, master]
    paths: ['web/**', 'pacts/**', '.github/workflows/web.yml']
  pull_request:
    paths: ['web/**', 'pacts/**', '.github/workflows/web.yml']
permissions:
  contents: read
jobs:
  build:
    runs-on: ubuntu-latest
    defaults:
      run:
        working-directory: web
    steps:
      - uses: actions/checkout@11d5960a326750d5838078e36cf38b85af677262 # v4
      - uses: actions/setup-node@49933ea5288caeca8642d1e84afbd3f7d6820020 # v4
        with: { node-version: '24', cache: npm, cache-dependency-path: web/package-lock.json }
      - run: npm ci
      - run: npm run typecheck
      - run: npm test
      - run: npm run test:pact
      - run: git diff --exit-code -- ../pacts
      - run: npm run build
```
Bước git diff --exit-code ../pacts bắt tình huống đổi hợp đồng mà quên commit file pact. Nếu file pact có trường không tất định (ví dụ thời gian), bỏ bước này và ghi lý do vào ADR 0003, đừng nới thành "luôn pass".

- [ ] **Step 3:** actionlint: MSYS_NO_PATHCONV=1 docker run --rm -v "$PWD":/repo -w /repo rhysd/actionlint:latest. Expected: exit 0 (CI chưa chạy thật trên GitHub, không được coi là đã kiểm chứng).
- [ ] **Step 4: Commit** git add .github && git commit -m "ci: add event-catalog and web workflows"

### Task 16: Hợp đồng Pact (consumer web, provider event-catalog)

Rủi ro cao nhất của giai đoạn: Pact JVM 4.7.7 và Pact JS 17 chưa kiểm với Boot 4 / Java 25. Nếu provider verification không chạy được sau khi đã thử sửa hợp lý, báo BLOCKED kèm lỗi, không thay bằng stub.

**Files:** Create web/src/api/events.pact.test.ts, pacts/ticketpool-web-event-catalog.json (sinh ra), services/event-catalog/src/test/java/dev/ticketpool/catalog/PactVerificationTest.java

- [ ] **Step 1: Consumer** web/src/api/events.pact.test.ts:

```ts
import path from 'node:path';
import { MatchersV3, PactV4 } from '@pact-foundation/pact';
import { describe, expect, it } from 'vitest';
import { ApiError } from './client';
import { createEventsApi } from './events';

const { eachLike, integer, like, regex, string } = MatchersV3;

const UUID = '[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}';
const EVENT_ID = 'e0000000-0000-4000-8000-000000000001';
const MISSING_ID = '00000000-0000-4000-8000-000000000000';
const AUTH = { Authorization: 'Bearer token' };

const pact = new PactV4({
  consumer: 'ticketpool-web',
  provider: 'event-catalog',
  dir: path.resolve(import.meta.dirname, '../../../pacts'),
});

describe('event-catalog contract', () => {
  it('lists published events', async () => {
    await pact
      .addInteraction()
      .given('published events exist')
      .uponReceiving('a request for the first page of events')
      .withRequest('GET', '/api/events', (b) => {
        b.query({ page: '0', size: '20' });
        b.headers(AUTH);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody({
          items: eachLike({
            id: regex(UUID, EVENT_ID),
            title: string('Hòa nhạc Mùa Xuân'),
            startsAt: string('2027-03-15T19:30:00Z'),
            venueName: string('Nhà hát Lớn'),
          }),
          page: integer(0),
          size: integer(20),
          total: integer(1),
        });
      })
      .executeTest(async (mockServer) => {
        const page = await createEventsApi(mockServer.url).list('token');
        expect(page.items.length).toBeGreaterThan(0);
        expect(page.items[0].title).toBeTruthy();
      });
  });

  it('gets one event', async () => {
    await pact
      .addInteraction()
      .given('event ' + EVENT_ID + ' exists')
      .uponReceiving('a request for one event')
      .withRequest('GET', '/api/events/' + EVENT_ID, (b) => {
        b.headers(AUTH);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody({
          id: regex(UUID, EVENT_ID),
          title: string('Hòa nhạc Mùa Xuân'),
          startsAt: string('2027-03-15T19:30:00Z'),
          venue: { id: regex(UUID, '11111111-1111-4111-8111-111111111111'), name: string('Nhà hát Lớn') },
        });
      })
      .executeTest(async (mockServer) => {
        const event = await createEventsApi(mockServer.url).get('token', EVENT_ID);
        expect(event.venue.name).toBeTruthy();
      });
  });

  it('gets the layout of one event', async () => {
    await pact
      .addInteraction()
      .given('event ' + EVENT_ID + ' exists')
      .uponReceiving('a request for the layout of one event')
      .withRequest('GET', '/api/events/' + EVENT_ID + '/layout', (b) => {
        b.headers(AUTH);
      })
      .willRespondWith(200, (b) => {
        b.jsonBody({
          eventId: regex(UUID, EVENT_ID),
          sections: eachLike({
            code: string('A'),
            name: string('Khu A'),
            rows: eachLike({ label: string('1'), seatCount: integer(12) }),
          }),
        });
      })
      .executeTest(async (mockServer) => {
        const layout = await createEventsApi(mockServer.url).layout('token', EVENT_ID);
        expect(layout.sections[0].rows[0].seatCount).toBeGreaterThan(0);
      });
  });

  it('reports a missing event with a business code', async () => {
    await pact
      .addInteraction()
      .given('event ' + MISSING_ID + ' does not exist')
      .uponReceiving('a request for an event that does not exist')
      .withRequest('GET', '/api/events/' + MISSING_ID, (b) => {
        b.headers(AUTH);
      })
      .willRespondWith(404, (b) => {
        b.jsonBody({ code: like('EVENT_NOT_FOUND') });
      })
      .executeTest(async (mockServer) => {
        const error = await createEventsApi(mockServer.url)
          .get('token', MISSING_ID)
          .catch((e: unknown) => e);
        expect(error).toBeInstanceOf(ApiError);
        expect((error as ApiError).status).toBe(404);
        expect((error as ApiError).body?.code).toBe('EVENT_NOT_FOUND');
      });
  });
});
```
Nếu API PactV4 của phiên bản đã cài khác (tên phương thức, chữ ký callback), sửa theo tài liệu của đúng phiên bản và ghi vào ADR 0003; giữ nguyên bốn tương tác.

- [ ] **Step 2: Sinh pact:** cd web && npm run test:pact. Expected: 4 test pass; file pacts/ticketpool-web-event-catalog.json được tạo ở gốc repo. Commit file này (hợp đồng nằm trong repo, theo spec mục 7).

- [ ] **Step 3: Provider** PactVerificationTest.java:

```java
package dev.ticketpool.catalog;

import au.com.dius.pact.provider.junit5.HttpTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.State;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

@Provider("event-catalog")
@PactFolder("../../pacts")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import({TestcontainersConfig.class, PactVerificationTest.AcceptAnyToken.class})
class PactVerificationTest {

  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String VENUE_ID = "11111111-1111-4111-8111-111111111111";

  @TestConfiguration(proxyBeanMethods = false)
  static class AcceptAnyToken {
    @Bean
    @Primary
    JwtDecoder jwtDecoder() {
      return token -> Jwt.withTokenValue(token).header("alg", "none").subject("pact")
          .claim("realm_access", Map.of("roles", List.of("customer")))
          .issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300)).build();
    }
  }

  @LocalServerPort int port;
  @Autowired JdbcTemplate jdbc;

  @BeforeEach
  void target(PactVerificationContext context) {
    context.setTarget(new HttpTestTarget("localhost", port));
  }

  @TestTemplate
  @ExtendWith(PactVerificationInvocationContextProvider.class)
  void verify(PactVerificationContext context) {
    context.verifyInteraction();
  }

  private void reset() {
    jdbc.update("delete from event");
    jdbc.update("delete from seat_row");
    jdbc.update("delete from section");
    jdbc.update("delete from venue");
  }

  private void seedEvent() {
    reset();
    jdbc.update("insert into venue (id, name) values (?::uuid, 'Nhà hát Lớn')", VENUE_ID);
    jdbc.update("insert into section (id, venue_id, code, name, sort_order) values (gen_random_uuid(), ?::uuid, 'A', 'Khu A', 1)", VENUE_ID);
    jdbc.update("insert into seat_row (id, section_id, label, seat_count, sort_order) select gen_random_uuid(), id, '1', 12, 1 from section");
    jdbc.update("insert into event (id, venue_id, title, starts_at, status) values (?::uuid, ?::uuid, 'Hòa nhạc Mùa Xuân', '2027-03-15T19:30:00Z', 'PUBLISHED')", EVENT_ID, VENUE_ID);
  }

  @State("published events exist")
  void publishedEventsExist() {
    seedEvent();
  }

  @State("event " + EVENT_ID + " exists")
  void eventExists() {
    seedEvent();
  }

  @State("event 00000000-0000-4000-8000-000000000000 does not exist")
  void eventDoesNotExist() {
    reset();
  }
}
```

- [ ] **Step 4:** mvn -q -pl services/event-catalog test -Dtest=PactVerificationTest. Expected: 4 interaction PASS. Chứng minh có răng: tạm đổi seatCount trong layout response (ví dụ sửa tên trường RowLayout thành count), chạy lại, thấy verify FAIL, rồi hoàn tác.
- [ ] **Step 5: Commit** git add web pacts services/event-catalog && git commit -m "test: add pact contract between web and event-catalog"

### Task 17: Chốt giai đoạn

**Files:** Modify docs/runbooks/resource-baseline.md, MEMO.md

- [ ] **Step 1: Chạy toàn bộ và ghi bằng chứng**

```bash
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"; export PATH="$JAVA_HOME/bin:$PATH"
mvn -B test
(cd web && npm run typecheck && npm test && npm run test:pact && npm run build)
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --build
sleep 60 && bash scripts/verify-phase1.sh
(cd web && npm run e2e)
docker stats --no-stream
```
(verify-phase2.sh chỉ chạy được lần đầu trên dữ liệu seed; chạy nó trước e2e trên DB mới, hoặc reset catalog theo docs/runbooks/reset-catalog.md rồi chạy bash scripts/verify-phase2.sh.)

- [ ] **Step 2:** cập nhật docs/runbooks/resource-baseline.md với số đo docker stats mới (thêm event-catalog), ghi rõ ngày, máy, số mẫu.
- [ ] **Step 3:** cập nhật MEMO.md: giai đoạn 2 xong, lệnh chạy web (npm run dev), e2e, reset catalog; bước kế tiếp: kế hoạch giai đoạn 3 (seat-inventory).
- [ ] **Step 4: Commit** git add docs MEMO.md && git commit -m "docs: record phase 2 baseline and memo"

---

## Self-review

- **Spec mục 12, giai đoạn 2** (event-catalog và UI xem sự kiện, sơ đồ ghế): Task 2-8 (service, JPA, Flyway, API, bảo mật), Task 9-14 (UI, OIDC PKCE, sơ đồ ghế, Playwright). Spec mục 3 (JPA ở catalog, chỉ lưu bố cục, test N+1 bằng thống kê Hibernate): Task 3 Step 2 và 7. Spec mục 6 (service tự kiểm JWT, vai trò): Task 4, Task 7 (token thật qua Keycloak). Spec mục 7 (Pact gồm UI React, file pact trong monorepo, ArchUnit, Playwright E2E, Testcontainers): Task 16, 5, 14, 3. Spec mục 5 (ProblemDetail với mã nghiệp vụ): Task 4; traceId chờ giai đoạn 6. Spec mục 11 (cấu trúc repo): web/, services/, docs/adr. Spec mục 9 (CI theo service, non-root image): Task 6, 15.
- **Cố ý chưa làm:** trạng thái ghế và realtime (giai đoạn 3, 5); đặt vé (giai đoạn 4); Pact Broker và can-i-deploy (sau); traceId, metrics, Prometheus (giai đoạn 6); nginx phục vụ bản build của web (giai đoạn 7, trước đó web chạy bằng Vite dev server); phân trang trên UI (API đã hỗ trợ, UI lấy trang đầu 20 sự kiện); UI tạo sự kiện cho organizer (chỉ có API); phân quyền theo từng sự kiện.
- **Nhất quán tên:** EventSummary/EventDetail/EventLayout/SectionLayout/RowLayout/PageResult khớp giữa Java (app/) và types.ts; JSON: items,page,size,total; venueName; venue.{id,name}; sections[].{code,name,rows[].{label,seatCount}}. Mã lỗi EVENT_NOT_FOUND, VENUE_NOT_FOUND khớp giữa service, advice, test, pact. Seed id e0000000-...-01 khớp giữa seed SQL, pact, provider state, verify script (script lấy id từ API nên không phụ thuộc).
- **Rủi ro chưa kiểm:** package import test của Boot 4 và Testcontainers 2; tiền tố cấu hình route của Gateway; API PactV4 17.x; Pact JVM 4.7.7 với Boot 4/Java 25; bước git diff pacts trong CI; react-router 8 và TypeScript 7 (template Vite quyết định cấu hình tsc); vai trò realm_access có trong access token Keycloak mặc định (Task 7 kiểm bằng token thật).
