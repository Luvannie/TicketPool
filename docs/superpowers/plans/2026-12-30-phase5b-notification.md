# Phase 5b – Notification Service Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** a customer whose booking is CONFIRMED gets the ticket by e-mail and can open it from the booking page; a failing mail server never touches the booking, the consumer or anybody else's mail.

**Architecture:** new module `services/notification` (Spring MVC, jOOQ, Flyway, Postgres `notify`) consumes `booking.events` and stores one row per confirmed booking behind an inbox. A scheduled job claims one due row at a time with a lease, sends outside any transaction through a `MailSender` port, and records the result. `GET /api/notifications/{bookingId}/ticket` serves the ticket to its owner or an admin, through the gateway, to a button on the CONFIRMED booking screen.

**Tech Stack:** Java 25, Spring Boot 4.2.1, spring-kafka 4.2.1, jOOQ 3.21.10, Flyway, Jackson 3, `spring-boot-starter-mail` (new, version from the Boot BOM), Testcontainers 2.0.5, ArchUnit 1.5.1, Pact JVM 4.7.7; React 19, vitest 5, Playwright.

**Status:** written 2026-12-30 on `feat/phase5b-notification` (base `ba9f53a`). **Checked while planning, in a scratch copy outside the repo:** every Java, SQL, pom and web block compiles in its final form. One full run of the notification module: 102 tests green on the code of this file; gateway 15; the pact on both sides; web typecheck, lint and 657 tests. Mutations run and red: Task 3 `skipLocked` and `onConflict`, Task 4 lenient address and `onConflict`, Task 5 `NEVER`, Task 6 lease rule and zero lease, Task 8 owner filter, FAILED filter and multipart, Task 9 `logServerErrorDetail`. **Not run:** every other mutation, the red steps in task order, compose.yaml, the Docker image, mailpit, Playwright, gitleaks and `verify-phase5b.sh` (only `bash -n`). Design record: ADR 0012 section 4 (D17 to D22); the controller decisions C1 to C11 override it. 5b only; 5c is not planned here.

## Deviations found while planning

| # | ADR or brief says | Code says (read) | Consequence |
|---|---|---|---|
| V1 | D19: job with `FOR UPDATE SKIP LOCKED` "like the booking deadline job" | booking does not use it: `services/booking/.../persistence/BookingRepository.java:134` (`dueIds`) reads ids without a lock and rows are locked one by one later. The only `skipLocked()` is `services/seat-inventory/.../HoldRepository.java:55` | the claim query follows `HoldRepository`; the lease protocol (C3) is new |
| V2 | D18: records produced during a restart before the first commit are "lost by design" | spring-kafka 4.2.1 bytecode: `ContainerProperties.assignmentCommitOption` defaults to `LATEST_ONLY_NO_TX`; with `latest` and no auto-commit, `collectAndCommitIfNecessary` commits `position()` of every assigned partition that has no committed offset | the loss is avoidable without any setting. Task 5 test 2 is the arbiter: green in the scratch run, and red (the booking is lost) with `AssignmentCommitOption.NEVER`. ADR 0014 records it |
| V3 | F17: the library brings the inbox | `libs/messaging/.../MessagingConfiguration.java:26-60` has seven beans and no conditional: importing it also creates the outbox relay (needs table `outbox`) and an error handler (line 28) that copies the whole record, address included, to `<topic>.DLT` | notification declares `EnvelopeCodec`, `Inbox` and its own error handler: no outbox, no relay, no DLT. This departs on purpose from spec 4.5 ("mỗi service dùng transactional outbox", "DLQ cho lỗi vĩnh viễn") and ADR 0006 section 7: the service sends no Kafka message, and a DLT would be a second store of addresses |
| V4 | C4: are booking ids time-ordered? | `services/booking/.../app/BookingService.java:39`: `UUID.randomUUID()` (version 4) | the first 8 hex are random, so `TP-` + 8 hex stands. It is a label, never a credential |
| V5 | D20: "the owner or an admin" | `deploy/compose/keycloak/ticketpool-realm.json:5` defines role `admin`; its two users (lines 28 to 35) are customer and organizer | admin access is proven with stub tokens only |
| V6 | D20 leaves 403 or 404 open | booking answers a non-owner with a 404 equal byte for byte to "no such booking" (`services/booking/.../AccessTest.java:77`) | the ticket endpoint does the same (`TICKET_NOT_FOUND`), so it is no oracle for booking ids |
| V7 | D17: inbox DDL from the library | the library `schema.sql` holds `outbox` (line 4) and `processed_messages` (line 17); each service copies it into `V2__messaging.sql` | `V2` copies only `processed_messages`; the drift test compares only that table |

## Decisions the implementer needs

1. **States:** `PENDING -> SENT | FAILED`, and `NO_RECIPIENT` (terminal from birth) for a null, blank or unusable address (C1). Five delays 1 s, 5 s, 30 s, 2 min, 10 min = **six attempts**, then FAILED.
2. **Attempts are counted at the claim.** A row whose sixth attempt crashed has `attempts = 6` and an expired lease: the next claim turns it into FAILED `ATTEMPTS_EXHAUSTED`, never a seventh send and never a row that stays PENDING with an address in it.
3. **Lease protocol (C3):** (a) short transaction: lock one due row (`FOR UPDATE SKIP LOCKED`), set `lease_until` and `attempts + 1`, commit; (b) send with no transaction; (c) short transaction: record the result; (d) an expired lease makes the row due again. One row per claim: with a batch the last leases would expire while the first mails are being sent.
4. **Fencing:** a failure is recorded only while `state = 'PENDING' and attempts = <my attempt>`. A success is recorded while `state = 'PENDING'` whatever the attempt: the mail is out, so any later attempt must stop.
5. **Honest limit (goes into ADR 0014 and the architecture page):** a crash or a database failure between send and (c) sends the same mail again after the lease. The inbox does not cover this; SMTP has no transaction. At-least-once, not exactly-once.
6. **Errors in the consumer:** malformed record, unknown type or data-integrity error: one bounded WARN with coordinates only, then skip. Database unavailable: retry for ever (1 s doubling to 30 s), because skipping would lose a ticket and no other record could be stored either. Anything else is a bug in our code: ERROR with coordinates, skip, so one record cannot stop a partition.
7. **No exception text leaves the service.** SMTP and Postgres messages can contain the address (`550 no mailbox <...>`, `Failing row contains (...)`). `MailSender.send` returns a value with a fixed `FailureCode`; logs carry class names and codes. pgjdbc also gets `logServerErrorDetail=false`.
8. **The ticket is readable as soon as the row exists**, whatever the mail state (C2).
9. **Mail senders:** `LoggingMailSender` (default) or `SmtpMailSender` (when `smtp-host` has text), always wrapped by `FailingMailSender`. The choice is a has-text check in one bean method: Compose passes an empty string, which `@ConditionalOnProperty` would count as present. `JavaMailSenderImpl` is not a bean, so no mail health indicator can turn `/actuator/health` DOWN.
10. **Log fingerprint of the recipient:** SHA-256 over a random per-process salt and the address, 8 hex. Nothing to configure or leak; scripts correlate by booking id.
11. **mailpit** (D21; measured by the controller: 36 813 742 bytes, 7.0 MiB idle in two samples, runs as root by default): Compose profile `mail` only. Notification uses it only when `NOTIFICATION_MAIL_SMTP_HOST=mailpit` is set; empty by default.

## Spec sentences served

| Spec (`2026-12-17-ticketpool-design.md`) | Task |
|---|---|
| 3: "notification: Email và vé điện tử, Postgres" | 1, 3, 6, 8 |
| 3: each service owns its data, enforced by ArchUnit and contract tests | 1, 8, 10 |
| 3: jOOQ generated from the Flyway migrations | 1, 3 |
| 4.4: "CONFIRMED → gửi email vé" | 4, 6, 7 |
| 4.5: `processed_messages` written in the same transaction as the work | 3, 4 |
| 4.5: outbox and DLQ | not served, see V3 |
| 5: `ProblemDetail` with a business code, no internal detail in a 500 | 8, 9 |
| 6: each service checks the JWT itself; a customer sees only their own booking | 8, 11 |
| 6: gitleaks, Trivy | 1, 15, 16 |
| 7: Testcontainers without a DB mock, message pact, Playwright | 3 to 6, 10, 13 |

## File structure

Java paths that start with a package name are relative to `services/notification/src/main/java/dev/ticketpool/notification/` (main) or `services/notification/src/test/java/dev/ticketpool/notification/` (tests).

| File | Task | Responsibility |
|---|---|---|
| `services/notification/{pom.xml,Dockerfile}`, `.github/workflows/notification.yml` | 1 | build, image, CI |
| `NotificationApplication.java`, `services/notification/src/main/resources/application.yaml`, `config/SecurityConfig.java` | 1 | boot, configuration, JWT |
| `app/{EmailAddress,Ticket,ConfirmedBooking,DeliveryState,FailureCode,SendResult,DeliveryPolicy}.java` | 2 | pure domain |
| `db/migration/V1__notification.sql`, `V2__messaging.sql`, `persistence/NotificationRepository.java` | 1, 3 | tables, every SQL statement |
| `messaging/{BookingEvents,BookingEventHandler,BookingEventListener,EventNotProcessedException}.java`, `config/MessagingWiring.java` | 4 | Kafka boundary |
| `app/{NotificationProperties,TicketMail,MailSender,DeliveryService}.java`, `mail/{LoggingMailSender,FailingMailSender,MailSenderConfig}.java`, `config/DeliveryScheduler.java` | 6 | delivery job, senders |
| `mail/SmtpMailSender.java` | 7 | SMTP |
| `app/{TicketService,TicketNotFoundException}.java`, `web/{TicketController,TicketView,ProblemAdvice}.java` | 8 | REST |
| `pacts/notification-booking-events.json`, booking `BookingEventsPactVerificationTest.java` | 10 | contract |
| gateway `application.yaml` and tests, `deploy/compose/compose.yaml` | 11, 12 | route, stack |
| `web/src/api/notifications.ts`, `web/src/booking/{useTicket.ts,TicketPanel.tsx,text.ts}`, `web/src/pages/BookingPage.tsx`, `web/e2e/booking.spec.ts` | 13 | ticket on the booking page |
| `scripts/verify-phase5b.sh` | 14 | evidence on the real stack |
| ADR 0014, `docs/architecture/phase-5b-notification.md`, READMEs, feature map, resource baseline | 0, 15 | documents |

## Conventions for every task

- Work in `/d/project/TicketPool`. Maven runs through the existing wrapper, which sets `JAVA_HOME` and prints the exit code and test counts: `bash /tmp/tp-4b2/mvnq.sh <log> <args>` (full log in `/tmp/tp-4b2/<log>.log`). If a hook blocks mvn or docker in Bash, run the same line through `ctx_execute` (language shell). For a run over 9 minutes use `bash /tmp/tp-4b2/bg.sh <log> <args> &` and poll `/tmp/tp-4b2/<log>.done`.
- Every shell call that uses `$MOD` starts with: `MOD="-pl services/notification -am -Dsurefire.failIfNoSpecifiedTests=false"`.
- **Red first**, for the stated reason. A missing class is a red compile error: record it as such.
- **Teeth:** apply the named mutation, see the named test go red, restore the file. If a mutation stays green, write that into ADR 0014 instead of claiming proof.
- After each full module run `awk '{ if (length($0) > m) m = length($0) } END { print m }' /tmp/tp-4b2/<log>.log` stays below 100000.
- Before each commit that changes code run `graphify update .` and stage `graphify-out`. Before exploring code use `graphify def|callers|outline` rather than grep. No `--no-verify`.
- Never print env, PATH, tokens or passwords (the machine PATH contains a secret). Mask with sed before printing scripts that contain dev passwords.
- Never touch ziptrip-* containers, never docker compose down -v, never prune volumes.
- Commit author is the repo's configured noreply identity; never put a real e-mail address anywhere (tests use `example.test`).
- UI and mail text is Vietnamese; log and problem text is English.

---

### Task 0: ADR 0014 skeleton and baseline

**Files:** Create `docs/adr/0014-phase5b-deviations.md`

- [ ] **Step 1: Read the baseline** (read-only)

```bash
cd /d/project/TicketPool && git status --short && git rev-parse --short HEAD
docker ps --filter name=ticketpool- --format '{{.Names}} {{.Status}}'
docker stats --no-stream --format '{{.Name}} {{.MemUsage}} {{.MemPerc}}' | grep ticketpool-
docker exec ticketpool-postgres-1 psql -U postgres -At -c "select datname from pg_database where datname = 'notify'"
grep -c "COPY .*pom.xml" services/*/Dockerfile
```

Expected: only this plan untracked; the core containers up; `notify`; every Dockerfile counts 8.

- [ ] **Step 2: Write the skeleton** and paste the outputs of Step 1 under "Measured numbers"

```markdown
# ADR 0014 – Phase 5b: deviations, measurements, limits

Status: in progress. Design: ADR 0012 section 4 (D17 to D22). Plan: docs/superpowers/plans/2026-12-30-phase5b-notification.md.

## Deviations from ADR 0012 and the spec

V1 to V7 of the plan, each with what the implementation finally did.

## Measured numbers

Baseline of Task 0, then test counts, memory and timings per task.

## Tasks

One heading per task: what was red and why, the teeth and their real result, what differed from the plan.

## Known limits

- A crash between send and mark sends one mail twice (at-least-once). The inbox does not cover it.

## Review rounds

## Not verified
```

- [ ] **Step 3: Commit**

```bash
git add docs/adr/0014-phase5b-deviations.md docs/superpowers/plans/2026-12-30-phase5b-notification.md
git commit -m "docs(phase5b): add the plan, the ADR 0014 skeleton and the baseline" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 1: Module skeleton

**Files:**
- Create: `services/notification/pom.xml`, `services/notification/Dockerfile`, `NotificationApplication.java`, `config/SecurityConfig.java`, `services/notification/src/main/resources/application.yaml`, `services/notification/src/main/resources/db/migration/V2__messaging.sql`, `.github/workflows/notification.yml`
- Modify: `pom.xml` (modules), `services/{gateway,event-catalog,seat-inventory,payment,booking,realtime}/Dockerfile`
- Test: `ArchitectureTest.java`, `TestcontainersConfig.java`, `NotificationIntegrationTest.java`, `SecurityTest.java`, `MessagingSchemaDriftTest.java`, `services/notification/src/test/resources/logback-test.xml`

- [ ] **Step 1: List the module, see the Dockerfile gate go red.** In `pom.xml` after `<module>services/realtime</module>` add `<module>services/notification</module>`. Run `bash scripts/check-dockerfile-modules.sh; echo "exit=$?"`. Expected: the six Dockerfiles named as missing the line `COPY services/notification/pom.xml services/notification/pom.xml`, `exit=1`.

- [ ] **Step 2: Fix the six Dockerfiles, add the seventh**

```bash
mkdir -p services/notification/src/main/resources/db/migration services/notification/src/test/resources
for f in gateway event-catalog seat-inventory payment booking realtime; do
  sed -i 's#^COPY services/realtime/pom.xml services/realtime/pom.xml#&\nCOPY services/notification/pom.xml services/notification/pom.xml#' services/$f/Dockerfile
done
sed -e 's#^COPY services/realtime services/realtime#COPY services/notification services/notification#' \
    -e 's#-pl services/realtime #-pl services/notification #' \
    -e 's#/src/services/realtime/target/realtime-#/src/services/notification/target/notification-#' \
    -e 's#EXPOSE 8085#EXPOSE 8086#' services/realtime/Dockerfile > services/notification/Dockerfile
bash scripts/check-dockerfile-modules.sh; echo "exit=$?"
grep -n "notification\|EXPOSE\|realtime" services/notification/Dockerfile
```

Expected: `exit=0`. In the new file `realtime` appears only in its `pom.xml` COPY line; `notification` in its pom line, its source COPY, the `mvn` line and the jar COPY; `EXPOSE 8086`.

- [ ] **Step 3: Create the pom from booking's**

```bash
sed -e 's#<artifactId>booking</artifactId>#<artifactId>notification</artifactId>#' \
    -e 's#dev.ticketpool.booking.jooq#dev.ticketpool.notification.jooq#' \
    -e 's#^\( *\)<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-actuator</artifactId></dependency>#&\n\1<dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-mail</artifactId></dependency>#' \
    services/booking/pom.xml > services/notification/pom.xml
grep -n "booking" services/notification/pom.xml; grep -n "starter-mail\|notification" services/notification/pom.xml
cp services/booking/src/test/resources/logback-test.xml services/notification/src/test/resources/logback-test.xml
```

Expected: no `booking` line; three lines from the second grep (artifactId, starter-mail, jOOQ package).

- [ ] **Step 4: Write the tests**

`TestcontainersConfig.java`:

```java
package dev.ticketpool.notification;

import dev.ticketpool.messaging.KafkaTestSupport;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfig {

  @Bean
  @ServiceConnection
  PostgreSQLContainer postgres() {
    return new PostgreSQLContainer("postgres:17");
  }

  @Bean
  DynamicPropertyRegistrar kafkaBootstrap() {
    return registry -> registry.add("spring.kafka.bootstrap-servers", KafkaTestSupport::bootstrapServers);
  }

  /** booking owns this topic; the main code of notification must not declare it. */
  @Bean
  KafkaAdmin.NewTopics topicOfBooking() {
    return new KafkaAdmin.NewTopics(TopicBuilder.name("booking.events").partitions(3).replicas(1).build());
  }
}
```

`NotificationIntegrationTest.java`:

```java
package dev.ticketpool.notification;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Job and listener are OFF: a cached context would otherwise take rows, or records of the shared group, from another test. */
@SpringBootTest(properties = {"notification.delivery.enabled=false", "spring.kafka.listener.auto-startup=false"})
@Import(TestcontainersConfig.class)
public abstract class NotificationIntegrationTest {

  @Autowired protected JdbcTemplate jdbc;
  @Autowired protected PlatformTransactionManager tm;
  protected TransactionTemplate tx;

  @BeforeEach
  void cleanDatabase() {
    tx = new TransactionTemplate(tm);
    jdbc.execute("truncate table processed_messages");
  }
}
```

`SecurityTest.java`:

```java
package dev.ticketpool.notification;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@AutoConfigureMockMvc
class SecurityTest extends NotificationIntegrationTest {

  @Autowired MockMvc mvc;

  @Test
  void healthIsOpenWithoutAToken() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void aTicketRequiresAToken() throws Exception {
    mvc.perform(get("/api/notifications/" + UUID.randomUUID() + "/ticket")).andExpect(status().isUnauthorized());
  }
}
```

`MessagingSchemaDriftTest.java`:

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** V2 must match the inbox table of libs/messaging. notification has no outbox, so only processed_messages is compared. */
class MessagingSchemaDriftTest extends NotificationIntegrationTest {

  private List<Map<String, Object>> inboxColumns(String schema) {
    return jdbc.queryForList("""
        select column_name, data_type, is_nullable, character_maximum_length
        from information_schema.columns where table_schema = ? and table_name = 'processed_messages' order by ordinal_position
        """, schema);
  }

  @Test
  void theInboxTableMatchesTheLibraryAndThereIsNoOutbox() throws IOException {
    String ddl;
    try (var in = getClass().getResourceAsStream("/dev/ticketpool/messaging/schema.sql")) {
      ddl = new String(in.readAllBytes());
    }
    jdbc.execute("drop schema if exists libref cascade");
    jdbc.execute("create schema libref");
    tx.executeWithoutResult(status -> {
      jdbc.execute("set local search_path to libref");
      jdbc.execute(ddl);
    });

    assertThat(inboxColumns("libref")).isNotEmpty();
    assertThat(inboxColumns("public")).isEqualTo(inboxColumns("libref"));
    assertThat(jdbc.queryForObject("select to_regclass('public.outbox') is null", Boolean.class)).isTrue();
    jdbc.execute("drop schema libref cascade");
  }
}
```

`ArchitectureTest.java` (Task 8 adds the layer rules once the packages exist: ArchUnit fails a rule with no subject):

```java
package dev.ticketpool.notification;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.notification", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.notification..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.inventory..", "dev.ticketpool.payment..",
          "dev.ticketpool.booking..", "dev.ticketpool.realtime..", "dev.ticketpool.waitingroom..");

  /** The relay needs an outbox table and its error handler would copy addresses to a dead-letter topic (ADR 0014, V3). */
  @ArchTest
  static final ArchRule theOutboxHalfOfTheLibraryIsNotUsed = noClasses()
      .that().resideInAPackage("dev.ticketpool.notification..")
      .should().dependOnClassesThat().haveNameMatching(
          "dev\\.ticketpool\\.messaging\\.(MessagingConfiguration|Outbox.*|KafkaOutboxPublisher|DegradingDeadLetterRecoverer)");
}
```

Run `bash /tmp/tp-4b2/mvnq.sh n1 $MOD test`. Expected: BUILD FAILURE (no migration for jOOQ to read, main classes missing).

- [ ] **Step 5: Write the main files**

`V2__messaging.sql`:

```sql
create table processed_messages (
  message_id   uuid         not null,
  consumer     varchar(100) not null,
  processed_at timestamptz  not null default now(),
  primary key (message_id, consumer)
);
```

Compare it with `libs/messaging/src/main/resources/dev/ticketpool/messaging/schema.sql`; if the library differs, the library wins (the drift test decides).

`NotificationApplication.java`:

```java
package dev.ticketpool.notification;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class NotificationApplication {
  public static void main(String[] args) {
    SpringApplication.run(NotificationApplication.class, args);
  }
}
```

`config/SecurityConfig.java`:

```java
package dev.ticketpool.notification.config;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
            .anyRequest().authenticated())
        .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(realmRoleConverter())))
        .build();
  }

  /** A realm_access claim of the wrong shape means no roles, not an error: the token's signature was already checked. */
  static JwtAuthenticationConverter realmRoleConverter() {
    var converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(jwt -> {
      Object realmAccess = jwt.getClaim("realm_access");
      if (!(realmAccess instanceof Map<?, ?> access) || !(access.get("roles") instanceof Collection<?> roles)) {
        return List.of();
      }
      return roles.stream().filter(String.class::isInstance).<GrantedAuthority>map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toList();
    });
    return converter;
  }
}
```

`application.yaml` (complete; the `notification` block is read from Task 6 on):

```yaml
server:
  port: 8086
spring:
  application:
    name: notification
  servlet:
    multipart:
      enabled: false
  mvc:
    formcontent:
      filter:
        enabled: false
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/notify}
    username: ${DB_USER:notify}
    password: ${DB_PASSWORD}
    hikari:
      data-source-properties:
        logServerErrorDetail: "false"
  kafka:
    bootstrap-servers: ${KAFKA_BOOTSTRAP_SERVERS:localhost:9092}
    consumer:
      group-id: notification
      auto-offset-reset: latest
      enable-auto-commit: false
      max-poll-records: 20
      properties:
        fetch.max.bytes: 1048576
        max.partition.fetch.bytes: 262144
    listener:
      ack-mode: record
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${KEYCLOAK_ISSUER:http://localhost:8180/realms/ticketpool}
          jwk-set-uri: ${KEYCLOAK_JWKS:http://localhost:8180/realms/ticketpool/protocol/openid-connect/certs}
notification:
  delivery:
    enabled: true
    interval: PT0.5S
    lease: PT2M
    backoff: ${NOTIFICATION_DELIVERY_BACKOFF:1s,5s,30s,2m,10m}
  mail:
    from: no-reply@ticketpool.example.test
    fail-mode: ${NOTIFICATION_MAIL_FAIL_MODE:NONE}
    fail-every-nth: ${NOTIFICATION_MAIL_FAIL_EVERY_NTH:3}
    smtp-host: ${NOTIFICATION_MAIL_SMTP_HOST:}
    smtp-port: ${NOTIFICATION_MAIL_SMTP_PORT:1025}
    connect-timeout: 5s
    read-timeout: 5s
    write-timeout: 5s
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

- [ ] **Step 6: Run** `bash /tmp/tp-4b2/mvnq.sh n1 $MOD test`. Expected: `exit=0`, BUILD SUCCESS; notification 5 tests (Architecture 2, Security 2, Drift 1), messaging 62.

- [ ] **Step 7: CI workflow**

```bash
sed 's/realtime/notification/g' .github/workflows/realtime.yml > .github/workflows/notification.yml
grep -n "realtime" .github/workflows/notification.yml; grep -n "notification" .github/workflows/notification.yml
```

Expected: nothing from the first grep; then the name, the path filters, the mvn, docker build and trivy lines.

- [ ] **Step 8: Teeth.** Delete the notification COPY line from `services/booking/Dockerfile`: the script exits 1 and names it. Add `@org.springframework.context.annotation.Import(dev.ticketpool.messaging.MessagingConfiguration.class)` to `SecurityConfig`: `theOutboxHalfOfTheLibraryIsNotUsed` red. Change `varchar(100)` to `varchar(90)` in `V2`: the drift test red. `anyRequest().permitAll()`: `aTicketRequiresAToken` red. Delete the health matcher: `healthIsOpen...` red. Add a class `dev.ticketpool.booking.Stray` to the module and use it in `SecurityConfig`: `doesNotDependOnOtherServices` red. Restore all.

- [ ] **Step 9: Commit**

```bash
graphify update .
git add pom.xml services .github/workflows/notification.yml graphify-out
git commit -m "feat(notification): add the module skeleton, CI and the inbox table" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 2: The pure domain

**Files:**
- Create: `app/EmailAddress.java`, `app/Ticket.java`, `app/ConfirmedBooking.java`, `app/DeliveryState.java`, `app/FailureCode.java`, `app/SendResult.java`, `app/DeliveryPolicy.java`
- Test: `app/EmailAddressTest.java`, `app/TicketTest.java`, `app/DeliveryPolicyTest.java`

- [ ] **Step 1: Write the failing tests**

`app/EmailAddressTest.java`:

```java
package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EmailAddressTest {

  @ParameterizedTest
  @ValueSource(strings = {"alice@example.test", "a.b+tag@mail.example.test", "o'neil@example.test"})
  void anOrdinaryAddressIsUsable(String raw) {
    assertThat(EmailAddress.parse(raw)).map(EmailAddress::value).contains(raw);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "   ", "alice", "alice@", "@example.test", "alice@localhost", "alice@@example.test",
      "alice@example.test ", "al ice@example.test", "alice@example.test,bob@example.test", "Alice <alice@example.test>",
      "alice@example.test\n", "alice@example.test\r\nBcc: bob@example.test", "alice\0@example.test", "alice@exa_mple.test"})
  void anythingElseIsNoRecipient(String raw) {
    assertThat(EmailAddress.parse(raw)).isEmpty();
  }

  @Test
  void theColumnLengthIsTheLimit() {
    String longest = "a".repeat(64) + "@" + ("d".repeat(60) + ".").repeat(3) + "exampl";
    assertThat(longest).hasSize(EmailAddress.MAX_LENGTH);
    assertThat(EmailAddress.parse(longest)).isPresent();
    assertThat(EmailAddress.parse(longest + "e")).isEmpty();
  }

  @Test
  void theAddressIsNeverPrinted() {
    EmailAddress address = new EmailAddress("alice@example.test");
    assertThat(address.toString()).doesNotContain("alice").doesNotContain("example");
    assertThatThrownBy(() -> new EmailAddress("alice@")).hasMessageNotContaining("alice");
    assertThat(address.domain()).isEqualTo("example.test");
  }
}
```

`app/TicketTest.java`:

```java
package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TicketTest {

  @Test
  void theCodeIsTheFirstEightHexOfTheBookingIdInUpperCase() {
    UUID bookingId = UUID.fromString("ab12cd3e-0000-4000-8000-000000000001");
    assertThat(new Ticket(bookingId, UUID.randomUUID(), List.of("A:1:1")).code()).isEqualTo("TP-AB12CD3E");
  }
}
```

`app/DeliveryPolicyTest.java`:

```java
package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.app.DeliveryPolicy.Attempt;
import dev.ticketpool.notification.app.DeliveryPolicy.GiveUp;
import dev.ticketpool.notification.app.DeliveryPolicy.RetryAfter;
import dev.ticketpool.notification.app.DeliveryPolicy.Sent;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DeliveryPolicyTest {

  private static final DeliveryPolicy POLICY = new DeliveryPolicy(List.of(
      Duration.ofSeconds(1), Duration.ofSeconds(5), Duration.ofSeconds(30), Duration.ofMinutes(2), Duration.ofMinutes(10)));
  private static final SendResult TIMEOUT = new SendResult.Refused(FailureCode.SMTP_TIMEOUT);

  @Test
  void aBookingWithAnAddressStartsPendingAndOneWithoutEndsAtOnceAsNoRecipient() {
    assertThat(DeliveryPolicy.initial(Optional.of(new EmailAddress("alice@example.test")))).isEqualTo(DeliveryState.PENDING);
    assertThat(DeliveryPolicy.initial(Optional.empty())).isEqualTo(DeliveryState.NO_RECIPIENT);
  }

  @ParameterizedTest(name = "failure of attempt {0} waits {1} s")
  @CsvSource({"1,1", "2,5", "3,30", "4,120", "5,600"})
  void theFirstFiveFailuresWaitTheirOwnDelay(int attempt, long seconds) {
    assertThat(POLICY.onResult(attempt, TIMEOUT)).isEqualTo(new RetryAfter(Duration.ofSeconds(seconds), FailureCode.SMTP_TIMEOUT));
  }

  @Test
  void theSixthFailureIsTheLast() {
    assertThat(POLICY.maxAttempts()).isEqualTo(6);
    assertThat(POLICY.onResult(6, TIMEOUT)).isEqualTo(new GiveUp(FailureCode.SMTP_TIMEOUT));
  }

  @ParameterizedTest
  @ValueSource(ints = {1, 6})
  void aDeliveredMailIsSentOnAnyAttempt(int attempt) {
    assertThat(POLICY.onResult(attempt, new SendResult.Delivered())).isEqualTo(new Sent());
  }

  @Test
  void aClaimNumbersTheAttemptAndNeverAllowsASeventh() {
    assertThat(POLICY.onClaim(0)).isEqualTo(new Attempt(1));
    assertThat(POLICY.onClaim(5)).isEqualTo(new Attempt(6));
    assertThat(POLICY.onClaim(6)).isEqualTo(new GiveUp(FailureCode.ATTEMPTS_EXHAUSTED));
  }

  @Test
  void aDelayMustBePositive() {
    assertThatThrownBy(() -> new DeliveryPolicy(List.of(Duration.ZERO))).isInstanceOf(IllegalArgumentException.class);
  }
}
```

- [ ] **Step 2: See them fail.** `bash /tmp/tp-4b2/mvnq.sh n2 $MOD test -Dtest='EmailAddressTest,TicketTest,DeliveryPolicyTest'`. Expected: BUILD FAILURE, "cannot find symbol".

- [ ] **Step 3: Implement**

`app/EmailAddress.java`:

```java
package dev.ticketpool.notification.app;

import java.util.Optional;
import java.util.regex.Pattern;

/** One plain ASCII address: no whitespace, list, display name or control character, so it cannot add a mail header. */
public record EmailAddress(String value) {

  public static final int MAX_LENGTH = 254;

  private static final String LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?";
  private static final Pattern VALID =
      Pattern.compile("[A-Za-z0-9.!#$%&'*+/=?^_{|}~-]{1,64}@" + LABEL + "(?:\\." + LABEL + ")+");

  public EmailAddress {
    if (!usable(value)) {
      throw new IllegalArgumentException("Not a usable e-mail address");
    }
  }

  public static Optional<EmailAddress> parse(String raw) {
    return usable(raw) ? Optional.of(new EmailAddress(raw)) : Optional.empty();
  }

  public String domain() {
    return value.substring(value.lastIndexOf('@') + 1);
  }

  @Override
  public String toString() {
    return "EmailAddress[hidden]";
  }

  private static boolean usable(String raw) {
    return raw != null && raw.length() <= MAX_LENGTH && VALID.matcher(raw).matches();
  }
}
```

`app/Ticket.java`:

```java
package dev.ticketpool.notification.app;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

public record Ticket(UUID bookingId, UUID eventId, List<String> seats) {

  /** A label for people. It grants nothing: access is decided by owner or admin. */
  public String code() {
    return "TP-" + bookingId.toString().substring(0, 8).toUpperCase(Locale.ROOT);
  }
}
```

`app/ConfirmedBooking.java`:

```java
package dev.ticketpool.notification.app;

import java.util.Optional;

public record ConfirmedBooking(Ticket ticket, String owner, Optional<EmailAddress> recipient) {}
```

`app/DeliveryState.java`:

```java
package dev.ticketpool.notification.app;

public enum DeliveryState { PENDING, SENT, FAILED, NO_RECIPIENT }
```

`app/FailureCode.java`:

```java
package dev.ticketpool.notification.app;

/** All that is stored or logged about a failed mail. Never the text of an exception: it can hold the address. */
public enum FailureCode { INJECTED, SMTP_UNREACHABLE, SMTP_TIMEOUT, SMTP_REJECTED, INTERNAL, ATTEMPTS_EXHAUSTED }
```

`app/SendResult.java`:

```java
package dev.ticketpool.notification.app;

public sealed interface SendResult {

  record Delivered() implements SendResult {}

  record Refused(FailureCode code) implements SendResult {}
}
```

`app/DeliveryPolicy.java`:

```java
package dev.ticketpool.notification.app;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

/** The state machine of one mail. Pure: it returns durations, the database clock turns them into times. N delays give N + 1 attempts. */
public record DeliveryPolicy(List<Duration> backoff) {

  public sealed interface ClaimDecision permits Attempt, GiveUp {}

  public sealed interface ResultDecision permits Sent, RetryAfter, GiveUp {}

  public record Attempt(int number) implements ClaimDecision {}

  public record Sent() implements ResultDecision {}

  public record RetryAfter(Duration delay, FailureCode code) implements ResultDecision {}

  public record GiveUp(FailureCode code) implements ClaimDecision, ResultDecision {}

  public DeliveryPolicy {
    backoff = List.copyOf(backoff);
    if (backoff.stream().anyMatch(delay -> !delay.isPositive())) {
      throw new IllegalArgumentException("Every backoff delay must be positive");
    }
  }

  public static DeliveryState initial(Optional<EmailAddress> recipient) {
    return recipient.isPresent() ? DeliveryState.PENDING : DeliveryState.NO_RECIPIENT;
  }

  public int maxAttempts() {
    return backoff.size() + 1;
  }

  public ClaimDecision onClaim(int attemptsMade) {
    return attemptsMade < maxAttempts() ? new Attempt(attemptsMade + 1) : new GiveUp(FailureCode.ATTEMPTS_EXHAUSTED);
  }

  public ResultDecision onResult(int attempt, SendResult result) {
    return switch (result) {
      case SendResult.Delivered _ -> new Sent();
      case SendResult.Refused(FailureCode code) ->
          attempt < maxAttempts() ? new RetryAfter(backoff.get(attempt - 1), code) : new GiveUp(code);
    };
  }
}
```

- [ ] **Step 4: Run** the command of Step 2. Expected: `exit=0`, all green.
- [ ] **Step 5: Teeth.** `matches()` to `find()` in `EmailAddress`: the `\r\nBcc` case red. `attemptsMade < maxAttempts()` to `<=`: `aClaimNumbers...` red. `backoff.get(attempt - 1)` to `backoff.get(0)`: four CSV rows red. `toString` deleted: `theAddressIsNeverPrinted` red. `MAX_LENGTH = 255`: the length test red. The apostrophe removed from the pattern: `anOrdinaryAddressIsUsable` red. `toUpperCase` removed: `TicketTest` red. `initial` always PENDING: its test red. `onResult` with `attempt <= maxAttempts()`: `theSixthFailureIsTheLast` red. `Delivered` accepted only while `attempt < maxAttempts()`: `aDeliveredMail...` red for 6. The positive-delay check removed: `aDelayMustBePositive` red. Restore.
- [ ] **Step 6: Commit**

```bash
graphify update . && git add services/notification graphify-out
git commit -m "feat(notification): add the delivery state machine, the ticket and the recipient address" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 3: Table and repository

**Files:**
- Create: `services/notification/src/main/resources/db/migration/V1__notification.sql`, `persistence/NotificationRepository.java`
- Modify: `NotificationIntegrationTest.java`
- Test: `NotificationRepositoryTest.java`

- [ ] **Step 1: Write the failing test.** In `NotificationIntegrationTest` change the truncate to `truncate table notification, processed_messages`, import `java.util.List`, `java.util.Optional`, `java.util.UUID`, `dev.ticketpool.notification.app.ConfirmedBooking`, `.EmailAddress`, `.Ticket`, and add:

```java
  protected static ConfirmedBooking booking(UUID bookingId, String email) {
    return new ConfirmedBooking(new Ticket(bookingId, UUID.randomUUID(), List.of("A:1:1", "A:1:2")), "alice",
        Optional.ofNullable(email).map(EmailAddress::new));
  }

  protected String column(UUID bookingId, String expression) {
    return jdbc.queryForObject("select (" + expression + ")::text from notification where booking_id = ?", String.class, bookingId);
  }
```

`NotificationRepositoryTest.java`:

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.persistence.NotificationRepository;
import dev.ticketpool.notification.persistence.NotificationRepository.DueNotification;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

class NotificationRepositoryTest extends NotificationIntegrationTest {

  private static final Duration LEASE = Duration.ofMinutes(2);

  @Autowired NotificationRepository repo;

  private Optional<DueNotification> lockNext() {
    return tx.execute(status -> repo.lockNextDue());
  }

  private UUID pending() {
    UUID id = UUID.randomUUID();
    repo.insert(booking(id, "alice@example.test"));
    return id;
  }

  @Test
  void aPendingRowIsDueAtOnceAndKeepsTheAddressOnlyWhilePending() {
    UUID id = pending();
    assertThat(lockNext()).hasValueSatisfying(due -> {
      assertThat(due.ticket().bookingId()).isEqualTo(id);
      assertThat(due.ticket().seats()).containsExactly("A:1:1", "A:1:2");
      assertThat(due.recipient().value()).isEqualTo("alice@example.test");
      assertThat(due.attempts()).isZero();
    });

    assertThat(repo.markSent(id)).isTrue();

    assertThat(column(id, "state")).isEqualTo("SENT");
    assertThat(column(id, "contact_email is null")).isEqualTo("true");
    assertThat(lockNext()).isEmpty();
  }

  @Test
  void aBookingWithoutAnAddressIsNoRecipientAndNeverDueButHasItsTicket() {
    UUID id = UUID.randomUUID();
    assertThat(repo.insert(booking(id, null))).isTrue();
    assertThat(column(id, "state")).isEqualTo("NO_RECIPIENT");
    assertThat(lockNext()).isEmpty();
    assertThat(repo.findTicket(id)).isPresent();
  }

  @Test
  void aSecondInsertForTheSameBookingChangesNothing() {
    UUID id = pending();
    String before = column(id, "notification");
    assertThat(repo.insert(booking(id, "bob@example.test"))).isFalse();
    assertThat(column(id, "notification")).isEqualTo(before);
  }

  @Test
  void aLeasedRowIsDueAgainOnlyAfterTheLeaseExpires() {
    UUID id = pending();
    repo.lease(id, 1, LEASE);
    assertThat(lockNext()).isEmpty();
    jdbc.update("update notification set lease_until = now() - interval '1 second' where booking_id = ?", id);
    assertThat(lockNext()).map(DueNotification::attempts).contains(1);
  }

  @Test
  void aRetryIsDueOnlyAfterItsDelay() {
    UUID id = pending();
    repo.lease(id, 1, LEASE);
    assertThat(repo.scheduleRetry(id, 1, Duration.ofMinutes(1), FailureCode.SMTP_TIMEOUT)).isTrue();
    assertThat(lockNext()).isEmpty();
    assertThat(column(id, "last_error")).isEqualTo("SMTP_TIMEOUT");
    assertThat(column(id, "lease_until is null")).isEqualTo("true");
    assertThat(column(id, "next_attempt_at between now() + interval '50 seconds' and now() + interval '61 seconds'")).isEqualTo("true");
  }

  @Test
  void aLateFailureOfAnOlderAttemptIsIgnoredButALateSuccessWins() {
    UUID id = pending();
    repo.lease(id, 2, LEASE);
    assertThat(repo.scheduleRetry(id, 1, Duration.ofSeconds(1), FailureCode.SMTP_TIMEOUT)).isFalse();
    assertThat(repo.giveUp(id, 1, FailureCode.SMTP_TIMEOUT)).isFalse();
    assertThat(repo.markSent(id)).isTrue();
    assertThat(repo.giveUp(id, 2, FailureCode.SMTP_TIMEOUT)).isFalse();
    assertThat(column(id, "state")).isEqualTo("SENT");
  }

  @Test
  void aFailedRowDropsTheAddressAndKeepsOnlyTheCode() {
    UUID id = pending();
    repo.lease(id, 6, LEASE);
    assertThat(repo.giveUp(id, 6, FailureCode.SMTP_REJECTED)).isTrue();
    assertThat(column(id, "state || ':' || last_error")).isEqualTo("FAILED:SMTP_REJECTED");
    assertThat(column(id, "contact_email is null")).isEqualTo("true");
  }

  @Test
  void theDatabaseRefusesAnAddressOutsidePending() {
    UUID id = pending();
    repo.markSent(id);
    assertThatThrownBy(() -> jdbc.update("update notification set contact_email = 'alice@example.test' where booking_id = ?", id))
        .isInstanceOf(DataIntegrityViolationException.class);
  }

  @Test
  void aLockedRowIsSkippedNotWaitedFor() {
    UUID first = pending();
    UUID second = pending();
    tx.executeWithoutResult(status -> {
      UUID held = repo.lockNextDue().orElseThrow().ticket().bookingId();
      UUID other = CompletableFuture.supplyAsync(() -> lockNext().orElseThrow().ticket().bookingId())
          .orTimeout(5, TimeUnit.SECONDS).join();
      assertThat(other).isNotEqualTo(held).isIn(first, second);
    });
  }
}
```

- [ ] **Step 2: See it fail.** `bash /tmp/tp-4b2/mvnq.sh n3 $MOD test -Dtest=NotificationRepositoryTest`. Expected: compile error, `NotificationRepository` missing.

- [ ] **Step 3: Implement**

`V1__notification.sql`:

```sql
create table notification (
  booking_id      uuid         primary key,
  event_id        uuid         not null,
  owner           varchar(100) not null,
  seats           text[]       not null check (cardinality(seats) between 1 and 8),
  state           varchar(12)  not null check (state in ('PENDING','SENT','FAILED','NO_RECIPIENT')),
  contact_email   varchar(254),
  attempts        int          not null default 0 check (attempts >= 0),
  next_attempt_at timestamptz,
  lease_until     timestamptz,
  last_error      varchar(40),
  created_at      timestamptz  not null default now(),
  updated_at      timestamptz  not null default now(),
  check ((state = 'PENDING') = (contact_email is not null)),
  check ((state = 'PENDING') = (next_attempt_at is not null)),
  check (state = 'PENDING' or lease_until is null),
  check (state <> 'FAILED' or last_error is not null)
);

create index notification_due on notification (next_attempt_at) where state = 'PENDING';
```

`persistence/NotificationRepository.java`:

```java
package dev.ticketpool.notification.persistence;

import static dev.ticketpool.notification.jooq.Tables.NOTIFICATION;

import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.DeliveryPolicy;
import dev.ticketpool.notification.app.DeliveryState;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.Ticket;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Every time comes from the Postgres clock. Leaving PENDING always drops the address (the table checks it too). */
@Repository
public class NotificationRepository {

  public record DueNotification(Ticket ticket, EmailAddress recipient, int attempts) {}

  public record OwnedTicket(String owner, Ticket ticket) {}

  private static final Field<OffsetDateTime> NO_TIME = DSL.inline((OffsetDateTime) null, SQLDataType.TIMESTAMPWITHTIMEZONE);

  private final DSLContext dsl;

  public NotificationRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  /** false when the booking already has a row: another message for it is a no-op, not an error. */
  public boolean insert(ConfirmedBooking booking) {
    Ticket ticket = booking.ticket();
    DeliveryState state = DeliveryPolicy.initial(booking.recipient());
    return dsl.insertInto(NOTIFICATION)
        .set(NOTIFICATION.BOOKING_ID, ticket.bookingId())
        .set(NOTIFICATION.EVENT_ID, ticket.eventId())
        .set(NOTIFICATION.OWNER, booking.owner())
        .set(NOTIFICATION.SEATS, ticket.seats().toArray(String[]::new))
        .set(NOTIFICATION.STATE, state.name())
        .set(NOTIFICATION.CONTACT_EMAIL, booking.recipient().map(EmailAddress::value).orElse(null))
        .set(NOTIFICATION.NEXT_ATTEMPT_AT, state == DeliveryState.PENDING ? DSL.currentOffsetDateTime() : NO_TIME)
        .onConflict(NOTIFICATION.BOOKING_ID).doNothing()
        .execute() == 1;
  }

  /** The oldest due row that nobody else has locked. The caller's transaction must also lease it or end it. */
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<DueNotification> lockNextDue() {
    return dsl.select(NOTIFICATION.BOOKING_ID, NOTIFICATION.EVENT_ID, NOTIFICATION.SEATS, NOTIFICATION.CONTACT_EMAIL, NOTIFICATION.ATTEMPTS)
        .from(NOTIFICATION)
        .where(NOTIFICATION.STATE.eq(DeliveryState.PENDING.name()))
        .and(NOTIFICATION.NEXT_ATTEMPT_AT.le(DSL.currentOffsetDateTime()))
        .and(NOTIFICATION.LEASE_UNTIL.isNull().or(NOTIFICATION.LEASE_UNTIL.le(DSL.currentOffsetDateTime())))
        .orderBy(NOTIFICATION.NEXT_ATTEMPT_AT, NOTIFICATION.BOOKING_ID)
        .limit(1)
        .forUpdate().skipLocked()
        .fetchOptional(r -> new DueNotification(ticket(r), new EmailAddress(r.get(NOTIFICATION.CONTACT_EMAIL)), r.get(NOTIFICATION.ATTEMPTS)));
  }

  public void lease(UUID bookingId, int attempt, Duration lease) {
    dsl.update(NOTIFICATION)
        .set(NOTIFICATION.ATTEMPTS, attempt)
        .set(NOTIFICATION.LEASE_UNTIL, after(lease))
        .set(NOTIFICATION.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(pending(bookingId))
        .execute();
  }

  /** Not fenced by the attempt: the mail is out, so a newer attempt must stop. */
  public boolean markSent(UUID bookingId) {
    return end(pending(bookingId), DeliveryState.SENT, null);
  }

  public boolean scheduleRetry(UUID bookingId, int attempt, Duration delay, FailureCode code) {
    return dsl.update(NOTIFICATION)
        .set(NOTIFICATION.NEXT_ATTEMPT_AT, after(delay))
        .set(NOTIFICATION.LEASE_UNTIL, NO_TIME)
        .set(NOTIFICATION.LAST_ERROR, code.name())
        .set(NOTIFICATION.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(pending(bookingId)).and(NOTIFICATION.ATTEMPTS.eq(attempt))
        .execute() == 1;
  }

  public boolean giveUp(UUID bookingId, int attempt, FailureCode code) {
    return end(pending(bookingId).and(NOTIFICATION.ATTEMPTS.eq(attempt)), DeliveryState.FAILED, code);
  }

  public Optional<OwnedTicket> findTicket(UUID bookingId) {
    return dsl.select(NOTIFICATION.BOOKING_ID, NOTIFICATION.EVENT_ID, NOTIFICATION.SEATS, NOTIFICATION.OWNER)
        .from(NOTIFICATION)
        .where(NOTIFICATION.BOOKING_ID.eq(bookingId))
        .fetchOptional(r -> new OwnedTicket(r.get(NOTIFICATION.OWNER), ticket(r)));
  }

  private boolean end(Condition row, DeliveryState state, FailureCode code) {
    return dsl.update(NOTIFICATION)
        .set(NOTIFICATION.STATE, state.name())
        .set(NOTIFICATION.CONTACT_EMAIL, DSL.inline((String) null, SQLDataType.VARCHAR))
        .set(NOTIFICATION.NEXT_ATTEMPT_AT, NO_TIME)
        .set(NOTIFICATION.LEASE_UNTIL, NO_TIME)
        .set(NOTIFICATION.LAST_ERROR, code == null ? null : code.name())
        .set(NOTIFICATION.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(row)
        .execute() == 1;
  }

  private static Condition pending(UUID bookingId) {
    return NOTIFICATION.BOOKING_ID.eq(bookingId).and(NOTIFICATION.STATE.eq(DeliveryState.PENDING.name()));
  }

  private static Ticket ticket(org.jooq.Record r) {
    return new Ticket(r.get(NOTIFICATION.BOOKING_ID), r.get(NOTIFICATION.EVENT_ID), List.of(r.get(NOTIFICATION.SEATS)));
  }

  private static Field<OffsetDateTime> after(Duration duration) {
    return DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(duration.toNanos() / 1e9));
  }
}
```

- [ ] **Step 4: Run** Step 2's command. Expected: `exit=0`, 9 tests green.
- [ ] **Step 5: Teeth.** Remove `.skipLocked()`: `aLockedRowIsSkipped...` red after 5 s. Remove `.and(NOTIFICATION.ATTEMPTS.eq(attempt))` from `giveUp`: the late-failure test red. Remove the `LEASE_UNTIL` condition from `lockNextDue`: the lease test red. `.onConflict(...).doNothing()` removed: `aSecondInsert...` red (C8). `CONTACT_EMAIL` no longer cleared in `end`: `aPendingRow...` and `aFailedRow...` red on the check constraint. The first `check` of `V1` deleted: `theDatabaseRefuses...` red. `after(delay)` replaced by `after(Duration.ZERO)` in `scheduleRetry`: the retry test red. `insert` always writes PENDING: `aBookingWithoutAnAddress...` red. Restore.
- [ ] **Step 6: Commit**

```bash
graphify update . && git add services/notification graphify-out
git commit -m "feat(notification): add the notification table with leases and its repository" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 4: Consumer of booking.events

**Files:**
- Create: `messaging/BookingEvents.java`, `messaging/BookingEventHandler.java`, `messaging/BookingEventListener.java`, `messaging/EventNotProcessedException.java`, `config/MessagingWiring.java`
- Test: `EventJson.java`, `KafkaGroup.java`, `BookingEventHandlerTest.java`, `BookingEventsKafkaTest.java`

- [ ] **Step 1: Write the test helpers**

`EventJson.java`:

```java
package dev.ticketpool.notification;

import java.util.UUID;

/** Raw JSON as booking writes it (ADR 0006), not built from this module's records, so a renamed field is noticed. */
final class EventJson {

  static final String TOPIC = "booking.events";

  private EventJson() {}

  static String confirmed(UUID messageId, UUID bookingId, String emailJson) {
    return envelope(messageId, "BookingConfirmed", bookingId, """
        "bookingId":"%s","eventId":"%s","owner":"alice","seats":["A:1:1","A:1:2"],"contactEmail":%s"""
        .formatted(bookingId, UUID.randomUUID(), emailJson));
  }

  static String envelope(UUID messageId, String type, UUID bookingId, String payloadFields) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-30T08:00:00Z","traceId":"trace-test","payload":{%s}}"""
        .formatted(messageId, type, bookingId, payloadFields);
  }
}
```

`KafkaGroup.java`:

```java
package dev.ticketpool.notification;

import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.Map;
import org.apache.kafka.clients.admin.Admin;

final class KafkaGroup {

  private KafkaGroup() {}

  /** With auto-offset-reset=latest a record sent before the position is fixed is lost, so tests wait for all three commits. */
  static void awaitCommitted(String bootstrapServers) {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", bootstrapServers))) {
      await().atMost(Duration.ofSeconds(60)).ignoreExceptions().until(() ->
          admin.listConsumerGroupOffsets("notification").partitionsToOffsetAndMetadata().get().size() == 3);
    }
  }
}
```

- [ ] **Step 2: Write the failing tests**

`BookingEventHandlerTest.java`:

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.notification.messaging.BookingEventHandler;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class BookingEventHandlerTest extends NotificationIntegrationTest {

  private static final String EVENT = "\"eventId\":\"" + UUID.randomUUID() + "\"";

  @Autowired BookingEventHandler handler;
  @Autowired EnvelopeCodec codec;

  private void handle(String json) {
    handler.handle(codec.read(json));
  }

  private int count(String table) {
    return jdbc.queryForObject("select count(*) from " + table, Integer.class);
  }

  @Test
  void aConfirmedBookingBecomesAPendingRow() {
    UUID id = UUID.randomUUID();
    handle(EventJson.confirmed(UUID.randomUUID(), id, "\"alice@example.test\""));
    assertThat(column(id, "state || ':' || owner || ':' || array_to_string(seats, ',')")).isEqualTo("PENDING:alice:A:1:1,A:1:2");
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "\"\"", "\"  \"", "\"not an address\"", "\"a@example.test\\r\\nBcc: b@example.test\"", "42", "{\"a\":1}"})
  void anUnusableAddressIsNoRecipientAndNotAPoisonRecord(String emailJson) {
    UUID id = UUID.randomUUID();
    handle(EventJson.confirmed(UUID.randomUUID(), id, emailJson));
    assertThat(column(id, "state")).isEqualTo("NO_RECIPIENT");
  }

  @Test
  void theSameMessageTwiceIsOneRow() {
    UUID id = UUID.randomUUID();
    String json = EventJson.confirmed(UUID.randomUUID(), id, "\"alice@example.test\"");
    handle(json);
    handle(json);
    assertThat(count("notification")).isEqualTo(1);
    assertThat(count("processed_messages")).isEqualTo(1);
  }

  @Test
  void anotherMessageForTheSameBookingIsANoOp() {
    UUID id = UUID.randomUUID();
    handle(EventJson.confirmed(UUID.randomUUID(), id, "\"alice@example.test\""));
    String before = column(id, "notification");
    handle(EventJson.confirmed(UUID.randomUUID(), id, "\"bob@example.test\""));
    assertThat(column(id, "notification")).isEqualTo(before);
    assertThat(count("processed_messages")).isEqualTo(2);
  }

  @ParameterizedTest
  @ValueSource(strings = {"BookingFailed", "BookingExpired", "BookingCancelled"})
  void theOtherThreeEventsAreIgnored(String type) {
    UUID id = UUID.randomUUID();
    handle(EventJson.envelope(UUID.randomUUID(), type, id, "\"bookingId\":\"" + id + "\",\"code\":\"CARD_DECLINED\""));
    assertThat(count("notification")).isZero();
    assertThat(count("processed_messages")).isZero();
  }

  @Test
  void aRecordWithoutTheFieldsOfATicketIsMalformedAndLeavesNothing() {
    UUID id = UUID.randomUUID();
    String booking = "\"bookingId\":\"" + id + "\",";
    String seats = ",\"seats\":[\"A:1:1\"]";
    for (String payload : new String[] {
        EVENT + ",\"owner\":\"alice\"" + seats,
        "\"bookingId\":\"" + UUID.randomUUID() + "\"," + EVENT + ",\"owner\":\"alice\"" + seats,
        booking + "\"owner\":\"alice\"" + seats,
        booking + EVENT + seats,
        booking + EVENT + ",\"owner\":\"" + "o".repeat(101) + "\"" + seats,
        booking + EVENT + ",\"owner\":\"alice\"",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[]",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[null]",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[\"A:1:1\\r\\n\"]",
        booking + EVENT + ",\"owner\":\"alice\",\"seats\":[\"1\",\"2\",\"3\",\"4\",\"5\",\"6\",\"7\",\"8\",\"9\"]"}) {
      assertThatThrownBy(() -> handle(EventJson.envelope(UUID.randomUUID(), "BookingConfirmed", id, payload)))
          .as(payload).isInstanceOf(MalformedMessageException.class);
    }
    assertThatThrownBy(() -> handle(EventJson.envelope(UUID.randomUUID(), "Bogus", id, booking + EVENT)))
        .isInstanceOf(MalformedMessageException.class);
    assertThat(count("notification")).isZero();
    assertThat(count("processed_messages")).isZero();
  }
}
```

`BookingEventsKafkaTest.java`:

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.messaging.KafkaTestSupport;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

/** The only class that starts the listener on the shared broker; its context is closed afterwards so the group is free. */
@TestPropertySource(properties = "spring.kafka.listener.auto-startup=true")
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class BookingEventsKafkaTest extends NotificationIntegrationTest {

  @BeforeEach
  void listening() {
    KafkaGroup.awaitCommitted(KafkaTestSupport.bootstrapServers());
  }

  private void awaitRow(UUID id) {
    await().atMost(Duration.ofSeconds(60)).until(() ->
        jdbc.queryForObject("select count(*) from notification where booking_id = ?", Integer.class, id) == 1);
  }

  /** All records share one key, so one partition: the good one arrives only if every bad one before it was passed. */
  @Test
  void poisonRecordsAreLoggedShortAndSkippedAndThePartitionMovesOn(CapturedOutput output) {
    UUID good = UUID.randomUUID();
    String key = good.toString();
    String secret = "zz-poison@example.test";
    KafkaTestSupport.send(EventJson.TOPIC, key, "not json " + secret);
    KafkaTestSupport.send(EventJson.TOPIC, key, null);
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.envelope(UUID.randomUUID(), "Bogus", good, "\"contactEmail\":\"" + secret + "\""));
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.envelope(UUID.randomUUID(), "BookingConfirmed", good, "\"contactEmail\":\"" + secret + "\""));
    KafkaTestSupport.send(EventJson.TOPIC, key, EventJson.confirmed(UUID.randomUUID(), good, "\"alice@example.test\""));

    awaitRow(good);

    assertThat(output.getOut().lines().filter(line -> line.contains("booking.events record skipped"))).hasSize(4)
        .allSatisfy(line -> assertThat(line).hasSizeLessThan(400).contains("partition=", "offset="));
    assertThat(output.getAll()).doesNotContain(secret);
  }

  /** A missing table stands for any database outage: the record must wait, not be skipped. */
  @Test
  void aDatabaseFailureIsRetriedUntilItEndsAndNothingIsLost(CapturedOutput output) {
    UUID id = UUID.randomUUID();
    jdbc.execute("alter table notification rename to notification_away");
    try {
      KafkaTestSupport.send(EventJson.TOPIC, id.toString(), EventJson.confirmed(UUID.randomUUID(), id, "\"zz-retry@example.test\""));
      await().atMost(Duration.ofSeconds(30)).until(() -> output.getAll().contains("record waits for the database"));
    } finally {
      jdbc.execute("alter table notification_away rename to notification");
    }
    awaitRow(id);
    assertThat(output.getAll()).doesNotContain("zz-retry");
  }
}
```

- [ ] **Step 3: See them fail.** `bash /tmp/tp-4b2/mvnq.sh n4 $MOD test -Dtest='BookingEventHandlerTest,BookingEventsKafkaTest'`. Expected: compile error, `BookingEventHandler` missing.

- [ ] **Step 4: Implement**

`messaging/BookingEvents.java`:

```java
package dev.ticketpool.notification.messaging;

import dev.ticketpool.messaging.LenientTextDeserializer;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.Ticket;
import java.util.List;
import java.util.UUID;
import tools.jackson.databind.annotation.JsonDeserialize;

/** The fields of booking.events this service reads. */
final class BookingEvents {

  static final String TOPIC = "booking.events";
  private static final int MAX_TEXT = 100;
  private static final int MAX_SEATS = 8;

  private BookingEvents() {}

  /** contactEmail never makes a record malformed: whatever is no address means no recipient, and the ticket still exists. */
  record BookingConfirmed(UUID bookingId, UUID eventId, String owner, List<String> seats,
      @JsonDeserialize(using = LenientTextDeserializer.class) String contactEmail) {

    ConfirmedBooking toBooking(String key) {
      if (bookingId == null || !bookingId.toString().equals(key) || eventId == null || !printable(owner)
          || seats == null || seats.isEmpty() || seats.size() > MAX_SEATS || !seats.stream().allMatch(BookingEvents::printable)) {
        throw new MalformedMessageException("BookingConfirmed lacks a field of the ticket");
      }
      return new ConfirmedBooking(new Ticket(bookingId, eventId, List.copyOf(seats)), owner, EmailAddress.parse(contactEmail));
    }
  }

  private static boolean printable(String text) {
    return text != null && !text.isBlank() && text.length() <= MAX_TEXT && text.chars().noneMatch(Character::isISOControl);
  }
}
```

`messaging/BookingEventHandler.java`:

```java
package dev.ticketpool.notification.messaging;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.persistence.NotificationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class BookingEventHandler {

  private static final String CONSUMER = "notification";

  private final EnvelopeCodec codec;
  private final Inbox inbox;
  private final NotificationRepository repo;
  private final TransactionTemplate tx;

  public BookingEventHandler(EnvelopeCodec codec, Inbox inbox, NotificationRepository repo, PlatformTransactionManager tm) {
    this.codec = codec;
    this.inbox = inbox;
    this.repo = repo;
    this.tx = new TransactionTemplate(tm);
  }

  public void handle(Envelope envelope) {
    switch (envelope.type()) {
      case "BookingConfirmed" -> store(envelope);
      case "BookingFailed", "BookingExpired", "BookingCancelled" -> { }
      default -> throw new MalformedMessageException("Unknown event type");
    }
  }

  private void store(Envelope envelope) {
    ConfirmedBooking booking = codec.payload(envelope, BookingEvents.BookingConfirmed.class).toBooking(envelope.key());
    tx.executeWithoutResult(status -> {
      if (inbox.firstDelivery(envelope.messageId(), CONSUMER)) {
        repo.insert(booking);
      }
    });
  }
}
```

`messaging/EventNotProcessedException.java`:

```java
package dev.ticketpool.notification.messaging;

/** Carries only a class name and has no cause: spring-kafka logs whatever is thrown, and a database message can quote the row. */
class EventNotProcessedException extends RuntimeException {

  EventNotProcessedException(RuntimeException failure) {
    super("booking.events record not processed: " + failure.getClass().getSimpleName());
  }
}
```

`messaging/BookingEventListener.java`:

```java
package dev.ticketpool.notification.messaging;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

/** Never logs a value or an exception text: both can hold an address. Only a database failure is worth a retry. */
@Component
class BookingEventListener {

  private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);

  private final BookingEventHandler handler;
  private final EnvelopeCodec codec;

  BookingEventListener(BookingEventHandler handler, EnvelopeCodec codec) {
    this.handler = handler;
    this.codec = codec;
  }

  @KafkaListener(id = "notification-events", topics = BookingEvents.TOPIC, groupId = "notification")
  void onEvent(ConsumerRecord<String, String> record) {
    try {
      if (record.value() == null) {
        throw new MalformedMessageException("No value");
      }
      handler.handle(codec.read(record.value()));
    } catch (MalformedMessageException | DataIntegrityViolationException e) {
      log.warn("booking.events record skipped partition={} offset={} error={}", record.partition(), record.offset(), e.getClass().getSimpleName());
    } catch (DataAccessException | TransactionException e) {
      log.warn("booking.events record waits for the database partition={} offset={} error={}", record.partition(), record.offset(), e.getClass().getSimpleName());
      throw new EventNotProcessedException(e);
    } catch (RuntimeException e) {
      log.error("booking.events record skipped after a bug partition={} offset={} error={}", record.partition(), record.offset(), e.getClass().getSimpleName());
    }
  }
}
```

`config/MessagingWiring.java`:

```java
package dev.ticketpool.notification.config;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** The inbox half of libs/messaging. Its MessagingConfiguration is not imported: no outbox, and no dead-letter copy of an address. */
@Configuration(proxyBeanMethods = false)
class MessagingWiring {

  @Bean
  EnvelopeCodec envelopeCodec() {
    return new EnvelopeCodec();
  }

  @Bean
  Inbox inbox(JdbcClient jdbc) {
    return new Inbox(jdbc);
  }

  /** Retries for ever, 1 s doubling to 30 s: only a database failure gets here (BookingEventListener). */
  @Bean
  CommonErrorHandler errorHandler() {
    ExponentialBackOff backOff = new ExponentialBackOff(1000, 2);
    backOff.setMaxInterval(30_000);
    return new DefaultErrorHandler(backOff);
  }
}
```

- [ ] **Step 5: Run** Step 3's command. Expected: `exit=0`, all green. Read the log of the retry test once: the lines spring-kafka writes hold topic, partition, offset and class names only.
- [ ] **Step 6: Teeth.** Replace the WARN of the first `catch` by `throw new EventNotProcessedException(e)`: the poison test red (the partition stops). Swap the `DataAccessException` branch for the WARN branch: the retry test red. Put `e.getMessage()` plus `record.value()` into the WARN: the poison test red on the address. Replace `firstDelivery(...)` by `true`: `theSameMessageTwiceIsOneRow` red. Remove `@JsonDeserialize(using = LenientTextDeserializer.class)`: the `{"a":1}` case of `anUnusableAddress...` red (C1). Remove `.onConflict(...).doNothing()` in the repository: `anotherMessage...` red (C8). Remove "BookingFailed" from the ignored case: one case of `theOtherThreeEvents...` red. Remove the `isISOControl` condition: `aRecordWithoutTheFields...` red. Pass the event id as booking id to `Ticket`: `aConfirmedBookingBecomes...` red. Restore.
- [ ] **Step 7: Commit**

```bash
graphify update . && git add services/notification graphify-out
git commit -m "feat(notification): store one row per confirmed booking from booking.events" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 5: What a start and a restart lose (D18)

**Files:** Test: `StartOffsetTest.java`

- [ ] **Step 1: Write the tests** (they describe existing behaviour; test 2 is the arbiter of V2)

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.testcontainers.kafka.KafkaContainer;

/** Its own broker per test: on the shared one the group already has offsets. The application is the real one. */
class StartOffsetTest extends NotificationIntegrationTest {

  private KafkaContainer broker;

  @BeforeEach
  void startBroker() throws Exception {
    broker = new KafkaContainer("apache/kafka:3.9.1").withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");
    broker.start();
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", broker.getBootstrapServers()))) {
      admin.createTopics(List.of(new NewTopic(EventJson.TOPIC, 3, (short) 1))).all().get();
    }
  }

  @AfterEach
  void stopBroker() {
    broker.stop();
  }

  private ConfigurableApplicationContext start() throws Exception {
    HikariDataSource db = jdbc.getDataSource().unwrap(HikariDataSource.class);
    ConfigurableApplicationContext app = new SpringApplicationBuilder(NotificationApplication.class).run(
        "--server.port=0", "--notification.delivery.enabled=false", "--spring.kafka.bootstrap-servers=" + broker.getBootstrapServers(),
        "--spring.datasource.url=" + db.getJdbcUrl(), "--spring.datasource.username=" + db.getUsername(), "--spring.datasource.password=" + db.getPassword());
    var container = app.getBean(KafkaListenerEndpointRegistry.class).getListenerContainer("notification-events");
    await().atMost(Duration.ofSeconds(60)).until(() -> container.getAssignedPartitions() != null && container.getAssignedPartitions().size() == 3);
    return app;
  }

  private void sendConfirmed(UUID bookingId, UUID key) throws Exception {
    Map<String, Object> props = Map.of("bootstrap.servers", broker.getBootstrapServers(),
        "key.serializer", StringSerializer.class.getName(), "value.serializer", StringSerializer.class.getName());
    try (KafkaProducer<String, String> producer = new KafkaProducer<>(props)) {
      producer.send(new ProducerRecord<>(EventJson.TOPIC, key.toString(), EventJson.confirmed(UUID.randomUUID(), bookingId, "\"alice@example.test\""))).get();
    }
  }

  private List<UUID> bookings() {
    return jdbc.queryForList("select booking_id from notification", UUID.class);
  }

  /** The old and the fresh record share a record key, so a partition: once the fresh one is stored, the old one was passed over. */
  @Test
  void theFirstStartDoesNotMailBookingsOfThePast() throws Exception {
    UUID old = UUID.randomUUID();
    UUID fresh = UUID.randomUUID();
    sendConfirmed(old, old);
    try (var app = start()) {
      KafkaGroup.awaitCommitted(broker.getBootstrapServers());
      sendConfirmed(fresh, old);
      await().atMost(Duration.ofSeconds(30)).until(() -> bookings().contains(fresh));
      assertThat(bookings()).containsExactly(fresh);
    }
  }

  @Test
  void aBookingConfirmedWhileTheServiceIsDownIsMailedOnceEvenIfTheGroupNeverSawTraffic() throws Exception {
    try (var app = start()) {
      KafkaGroup.awaitCommitted(broker.getBootstrapServers());
    }
    UUID missed = UUID.randomUUID();
    sendConfirmed(missed, missed);
    try (var app = start()) {
      await().atMost(Duration.ofSeconds(30)).until(() -> !bookings().isEmpty());
      assertThat(bookings()).containsExactly(missed);
    }
  }
}
```

- [ ] **Step 2: Run** `bash /tmp/tp-4b2/mvnq.sh n5 $MOD test -Dtest=StartOffsetTest`. Expected: both green. Test 2 was green while planning; if it is red now, stop and report, because V2 then no longer holds.
- [ ] **Step 3: Teeth.** Test 1: set `auto-offset-reset: earliest`: red (`old` is stored). Test 2: add the bean below to `MessagingWiring`: both tests red in `awaitCommitted`, because no offset is ever committed at the start. Restore both.

```java
  @Bean
  org.springframework.kafka.config.ContainerCustomizer<Object, Object, org.springframework.kafka.listener.ConcurrentMessageListenerContainer<Object, Object>> neverCommitOnAssignment() {
    return container -> container.getContainerProperties().setAssignmentCommitOption(
        org.springframework.kafka.listener.ContainerProperties.AssignmentCommitOption.NEVER);
  }
```

- [ ] **Step 4: Record in ADR 0014** under V2: the result, and what is still lost: a booking confirmed while the service is down **if the very first start was stopped between the assignment and its commit** (measured while planning: a version of test 2 that closed the application as soon as the assignment was visible passed once and lost the booking in the next run; the log has no "partitions assigned" line for that start); records produced before the group's first assignment ever (a fresh stack where a booking confirms before notification got its partitions; booking measured 0.2 to 1.0 s for a topic that appears late), and the backlog if the group's offsets expire (broker default: 7 days with no member).
- [ ] **Step 5: Commit**

```bash
graphify update . && git add services/notification docs/adr/0014-phase5b-deviations.md graphify-out
git commit -m "test(notification): pin what the first start and a restart do with earlier bookings" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 6: Delivery job, logging sender, failure on demand

**Files:**
- Create: `app/NotificationProperties.java`, `app/TicketMail.java`, `app/MailSender.java`, `app/DeliveryService.java`, `mail/LoggingMailSender.java`, `mail/FailingMailSender.java`, `mail/MailSenderConfig.java`, `config/DeliveryScheduler.java`
- Modify: `StartOffsetTest.java`
- Test: `app/TicketMailTest.java`, `app/NotificationPropertiesTest.java`, `mail/SendersTest.java`, `DeliveryServiceTest.java`, `DeliverySchedulerTest.java`, `TestProperties.java`

- [ ] **Step 1: Write the failing tests**

`TestProperties.java`:

```java
package dev.ticketpool.notification;

import dev.ticketpool.notification.app.NotificationProperties;
import dev.ticketpool.notification.app.NotificationProperties.FailMode;
import java.time.Duration;
import java.util.List;

public final class TestProperties {

  private TestProperties() {}

  public static NotificationProperties delivery(Duration lease, Duration connect, Duration read) {
    return new NotificationProperties(
        new NotificationProperties.Delivery(false, Duration.ofMillis(500), lease, List.of(Duration.ofSeconds(1), Duration.ofSeconds(5),
            Duration.ofSeconds(30), Duration.ofMinutes(2), Duration.ofMinutes(10))),
        new NotificationProperties.Mail("no-reply@ticketpool.example.test", FailMode.NONE, 3, "", 1025, connect, read, read));
  }

  public static NotificationProperties defaults() {
    return delivery(Duration.ofMinutes(2), Duration.ofSeconds(5), Duration.ofSeconds(5));
  }

  /** Short timeouts, so a silent server is noticed in a test. */
  public static NotificationProperties smtp(String host, int port) {
    NotificationProperties base = defaults();
    return new NotificationProperties(base.delivery(), new NotificationProperties.Mail(base.mail().from(), FailMode.NONE, 3, host, port,
        Duration.ofMillis(500), Duration.ofMillis(500), Duration.ofMillis(500)));
  }
}
```

`app/NotificationPropertiesTest.java`:

```java
package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.TestProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class NotificationPropertiesTest {

  /** A lease shorter than one send would let a second instance send the same mail while the first is still busy. */
  @Test
  void theLeaseMustOutliveOneSmtpConversation() {
    Duration five = Duration.ofSeconds(5);
    assertThatCode(() -> TestProperties.delivery(Duration.ofSeconds(61), five, five)).doesNotThrowAnyException();
    assertThatThrownBy(() -> TestProperties.delivery(Duration.ofSeconds(60), five, five)).isInstanceOf(IllegalArgumentException.class);
  }
}
```

`app/TicketMailTest.java`:

```java
package dev.ticketpool.notification.app;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class TicketMailTest {

  private static final EmailAddress TO = new EmailAddress("alice@example.test");

  @Test
  void bothPartsCarryTheCodeAndEverySeat() {
    Ticket ticket = new Ticket(UUID.fromString("ab12cd3e-0000-4000-8000-000000000001"), UUID.randomUUID(), List.of("A:1:1", "A:1:2"));
    TicketMail mail = TicketMail.of(ticket, TO);
    assertThat(mail.subject()).isEqualTo("Vé TicketPool TP-AB12CD3E");
    assertThat(mail.text()).contains("TP-AB12CD3E", "A:1:1", "A:1:2");
    assertThat(mail.html()).contains("TP-AB12CD3E", "<li>A:1:1</li>", "<li>A:1:2</li>");
    assertThat(mail.toString()).doesNotContain("alice@");
  }

  @Test
  void aSeatNameIsTextInTheHtmlPart() {
    TicketMail mail = TicketMail.of(new Ticket(UUID.randomUUID(), UUID.randomUUID(), List.of("<script>x</script>")), TO);
    assertThat(mail.html()).doesNotContain("<script>").contains("&lt;script&gt;");
  }
}
```

`mail/SendersTest.java`:

```java
package dev.ticketpool.notification.mail;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.notification.TestProperties;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties.FailMode;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.Ticket;
import dev.ticketpool.notification.app.TicketMail;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class SendersTest {

  private static final SendResult OK = new SendResult.Delivered();
  private static final SendResult INJECTED = new SendResult.Refused(FailureCode.INJECTED);

  private static TicketMail mail(String to) {
    return TicketMail.of(new Ticket(UUID.randomUUID(), UUID.randomUUID(), List.of("A:1:1")), new EmailAddress(to));
  }

  @Test
  void theLoggingSenderNamesTheBookingAndNotTheAddress(CapturedOutput output) {
    TicketMail mail = mail("zz-log@example.test");
    assertThat(new LoggingMailSender().send(mail)).isEqualTo(OK);
    assertThat(output.getAll()).contains("ticket mail logged bookingId=" + mail.bookingId()).doesNotContain("zz-log").doesNotContain("example.test");
  }

  @Test
  void theFingerprintIsStableInOneProcessAndDiffersInAnother() {
    EmailAddress address = new EmailAddress("alice@example.test");
    LoggingMailSender one = new LoggingMailSender();
    assertThat(one.fingerprint(address)).matches("[0-9a-f]{8}").isEqualTo(one.fingerprint(address));
    assertThat(new LoggingMailSender().fingerprint(address)).isNotEqualTo(one.fingerprint(address));
  }

  @Test
  void theFailModesDoWhatTheySay() {
    MailSender always = new FailingMailSender(mail -> OK, FailMode.ALWAYS, 3);
    MailSender third = new FailingMailSender(mail -> OK, FailMode.EVERY_NTH, 3);
    MailSender none = new FailingMailSender(mail -> OK, FailMode.NONE, 3);
    assertThat(always.send(mail("alice@example.test"))).isEqualTo(INJECTED);
    assertThat(IntStream.range(0, 6).mapToObj(i -> third.send(mail("alice@example.test")))).containsExactly(OK, OK, INJECTED, OK, OK, INJECTED);
    assertThat(none.send(mail("alice@example.test"))).isEqualTo(OK);
    assertThat(none.send(mail("alice@fail.example.test"))).isEqualTo(INJECTED);
  }

  /** Compose passes an empty string when mail is off. */
  @Test
  void anEmptyHostSelectsTheLoggingSender() {
    assertThat(((FailingMailSender) new MailSenderConfig().mailSender(TestProperties.defaults())).delegate()).isInstanceOf(LoggingMailSender.class);
  }
}
```

`DeliveryServiceTest.java`:

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.notification.app.DeliveryService;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.persistence.NotificationRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(OutputCaptureExtension.class)
class DeliveryServiceTest extends NotificationIntegrationTest {

  private static final SendResult OK = new SendResult.Delivered();
  private static final SendResult TIMEOUT = new SendResult.Refused(FailureCode.SMTP_TIMEOUT);

  @Autowired NotificationRepository repo;

  private final List<UUID> sent = new CopyOnWriteArrayList<>();

  private DeliveryService service(MailSender sender) {
    return new DeliveryService(repo, TestProperties.defaults(), mail -> {
      sent.add(mail.bookingId());
      return sender.send(mail);
    }, tm);
  }

  private UUID pending() {
    UUID id = UUID.randomUUID();
    repo.insert(booking(id, "zz-delivery@example.test"));
    return id;
  }

  private void makeDue(UUID id) {
    jdbc.update("update notification set next_attempt_at = now(), lease_until = null where booking_id = ?", id);
  }

  private void expireLease(UUID id) {
    jdbc.update("update notification set lease_until = now() - interval '1 second' where booking_id = ?", id);
  }

  @Test
  void aDueMailIsSentOnceOutsideAnyTransaction() {
    UUID id = pending();
    List<Boolean> inTransaction = new ArrayList<>();
    service(mail -> {
      inTransaction.add(TransactionSynchronizationManager.isActualTransactionActive());
      return OK;
    }).runDue();
    assertThat(sent).containsExactly(id);
    assertThat(inTransaction).containsExactly(false);
    assertThat(column(id, "state || ':' || attempts")).isEqualTo("SENT:1");
  }

  @Test
  void sixFailuresEndInFailedAndThereIsNoSeventh() {
    UUID id = pending();
    DeliveryService failing = service(mail -> TIMEOUT);
    for (int attempt = 1; attempt <= 6; attempt++) {
      assertThat(column(id, "state")).isEqualTo("PENDING");
      failing.runDue();
      assertThat(sent).hasSize(attempt);
      if (attempt < 6) {
        makeDue(id);
      }
    }
    assertThat(column(id, "state || ':' || attempts || ':' || last_error")).isEqualTo("FAILED:6:SMTP_TIMEOUT");
    assertThat(failing.deliverNext()).isFalse();
    assertThat(sent).hasSize(6);
  }

  @Test
  void aMailThatFailsDoesNotHoldBackTheNextOne() {
    UUID bad = pending();
    UUID good = pending();
    service(mail -> mail.bookingId().equals(bad) ? TIMEOUT : OK).runDue();
    assertThat(column(bad, "state")).isEqualTo("PENDING");
    assertThat(column(good, "state")).isEqualTo("SENT");
  }

  /** The documented limit: the mail left, the process died before the mark, the lease expires, the mail leaves again. */
  @Test
  void aCrashBetweenSendAndMarkSendsTwice() {
    UUID id = pending();
    assertThatThrownBy(() -> service(mail -> {
      throw new AssertionError("the process died here");
    }).runDue()).isInstanceOf(AssertionError.class);
    assertThat(service(mail -> OK).deliverNext()).as("the lease protects the row").isFalse();
    expireLease(id);
    service(mail -> OK).runDue();
    assertThat(sent).containsExactly(id, id);
    assertThat(column(id, "state || ':' || attempts")).isEqualTo("SENT:2");
  }

  @Test
  void aCrashInTheLastAttemptEndsInFailedWithoutAnotherSend() {
    UUID id = pending();
    jdbc.update("update notification set attempts = 6 where booking_id = ?", id);
    expireLease(id);
    service(mail -> OK).runDue();
    assertThat(sent).isEmpty();
    assertThat(column(id, "state || ':' || last_error")).isEqualTo("FAILED:ATTEMPTS_EXHAUSTED");
    assertThat(column(id, "contact_email is null")).isEqualTo("true");
  }

  @Test
  void anUnexpectedExceptionIsAFailureWithoutItsText(CapturedOutput output) {
    UUID id = pending();
    service(mail -> {
      throw new IllegalStateException("cannot mail " + mail.to().value());
    }).runDue();
    assertThat(column(id, "state || ':' || last_error")).isEqualTo("PENDING:INTERNAL");
    assertThat(output.getAll()).contains("IllegalStateException").doesNotContain("zz-delivery");
  }

  /** The first instance is held in the middle of its send while the second one works through everything that is due. */
  @Test
  void twoInstancesNeverSendTheSameMail() throws Exception {
    List<UUID> all = Stream.generate(this::pending).limit(5).toList();
    CountDownLatch sending = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    CompletableFuture<Void> first = CompletableFuture.runAsync(service(mail -> {
      sending.countDown();
      try {
        release.await();
      } catch (InterruptedException e) {
        throw new IllegalStateException(e);
      }
      return OK;
    })::runDue);
    assertThat(sending.await(10, TimeUnit.SECONDS)).isTrue();

    service(mail -> OK).runDue();

    assertThat(sent).containsExactlyInAnyOrderElementsOf(all);
    release.countDown();
    first.get(10, TimeUnit.SECONDS);
    assertThat(sent).hasSize(5);
    assertThat(jdbc.queryForObject("select count(*) from notification where state = 'SENT'", Integer.class)).isEqualTo(5);
  }
}
```

`DeliverySchedulerTest.java`:

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.notification.persistence.NotificationRepository;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = {"notification.delivery.enabled=true", "notification.delivery.interval=PT0.1S"})
@ExtendWith(OutputCaptureExtension.class)
@DirtiesContext
class DeliverySchedulerTest extends NotificationIntegrationTest {

  @Autowired NotificationRepository repo;

  @Test
  void theJobRunsByItselfAndSurvivesADatabaseFailure(CapturedOutput output) {
    jdbc.execute("alter table notification rename to notification_away");
    try {
      await().atMost(Duration.ofSeconds(20)).until(() -> output.getAll().contains("delivery run failed"));
    } finally {
      jdbc.execute("alter table notification_away rename to notification");
    }
    UUID id = UUID.randomUUID();
    repo.insert(booking(id, "alice@example.test"));
    await().atMost(Duration.ofSeconds(20)).until(() -> "SENT".equals(column(id, "state")));
    assertThat(output.getAll()).contains("ticket mail logged bookingId=" + id);
  }
}
```

- [ ] **Step 2: See them fail.** `bash /tmp/tp-4b2/mvnq.sh n6 $MOD test -Dtest='TicketMailTest,NotificationPropertiesTest,SendersTest,DeliveryServiceTest,DeliverySchedulerTest,StartOffsetTest'`. Expected: compile errors for the new classes.

- [ ] **Step 3: Implement**

`app/NotificationProperties.java`:

```java
package dev.ticketpool.notification.app;

import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("notification")
public record NotificationProperties(Delivery delivery, Mail mail) {

  /** Greeting, EHLO, MAIL, RCPT, DATA, end of data, QUIT, with room to spare: each may use the whole read timeout. */
  private static final int READS_PER_MAIL = 10;

  public enum FailMode { NONE, ALWAYS, EVERY_NTH }

  public record Delivery(boolean enabled, Duration interval, Duration lease, List<Duration> backoff) {}

  public record Mail(String from, FailMode failMode, int failEveryNth, String smtpHost, int smtpPort,
      Duration connectTimeout, Duration readTimeout, Duration writeTimeout) {}

  public NotificationProperties {
    Duration longestSend = mail.connectTimeout().plus(mail.writeTimeout()).plus(mail.readTimeout().multipliedBy(READS_PER_MAIL));
    if (delivery.lease().compareTo(longestSend) <= 0) {
      throw new IllegalArgumentException("notification.delivery.lease must be longer than one SMTP conversation: " + longestSend);
    }
    if (mail.failEveryNth() < 1) {
      throw new IllegalArgumentException("notification.mail.fail-every-nth must be at least 1");
    }
  }
}
```

`app/TicketMail.java`:

```java
package dev.ticketpool.notification.app;

import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.web.util.HtmlUtils;

public record TicketMail(UUID bookingId, EmailAddress to, String subject, String text, String html) {

  public static TicketMail of(Ticket ticket, EmailAddress to) {
    String items = ticket.seats().stream().map(seat -> "<li>" + HtmlUtils.htmlEscape(seat) + "</li>").collect(Collectors.joining());
    return new TicketMail(ticket.bookingId(), to, "Vé TicketPool " + ticket.code(),
        """
        Đơn đặt chỗ của bạn đã được xác nhận.

        Mã vé: %s
        Ghế: %s
        """.formatted(ticket.code(), String.join(", ", ticket.seats())),
        """
        <!doctype html>
        <html lang="vi"><body>
        <p>Đơn đặt chỗ của bạn đã được xác nhận.</p>
        <p>Mã vé: <strong>%s</strong></p>
        <p>Ghế:</p><ul>%s</ul>
        </body></html>
        """.formatted(ticket.code(), items));
  }
}
```

`app/MailSender.java`:

```java
package dev.ticketpool.notification.app;

@FunctionalInterface
public interface MailSender {

  SendResult send(TicketMail mail);
}
```

`app/DeliveryService.java`:

```java
package dev.ticketpool.notification.app;

import dev.ticketpool.notification.app.DeliveryPolicy.Attempt;
import dev.ticketpool.notification.app.DeliveryPolicy.GiveUp;
import dev.ticketpool.notification.app.DeliveryPolicy.RetryAfter;
import dev.ticketpool.notification.app.DeliveryPolicy.Sent;
import dev.ticketpool.notification.persistence.NotificationRepository;
import dev.ticketpool.notification.persistence.NotificationRepository.DueNotification;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Claim in one transaction, send in none, record in another. A crash between send and record sends the mail again after the lease. */
@Service
public class DeliveryService {

  private static final Logger log = LoggerFactory.getLogger(DeliveryService.class);

  private record Claimed(DueNotification due, int attempt) {}

  private final NotificationRepository repo;
  private final DeliveryPolicy policy;
  private final Duration lease;
  private final MailSender sender;
  private final TransactionTemplate tx;

  public DeliveryService(NotificationRepository repo, NotificationProperties properties, MailSender sender, PlatformTransactionManager tm) {
    this.repo = repo;
    this.policy = new DeliveryPolicy(properties.delivery().backoff());
    this.lease = properties.delivery().lease();
    this.sender = sender;
    this.tx = new TransactionTemplate(tm);
  }

  public void runDue() {
    while (deliverNext()) {
      // one row per turn
    }
  }

  /** false when nothing is due. */
  public boolean deliverNext() {
    Optional<Claimed> claimed = tx.execute(status -> claim());
    claimed.ifPresent(this::deliver);
    return claimed.isPresent();
  }

  private Optional<Claimed> claim() {
    while (true) {
      Optional<DueNotification> next = repo.lockNextDue();
      if (next.isEmpty()) {
        return Optional.empty();
      }
      DueNotification due = next.get();
      UUID id = due.ticket().bookingId();
      switch (policy.onClaim(due.attempts())) {
        case Attempt(int number) -> {
          repo.lease(id, number, lease);
          return Optional.of(new Claimed(due, number));
        }
        case GiveUp(FailureCode code) -> {
          repo.giveUp(id, due.attempts(), code);
          log.warn("ticket mail given up bookingId={} attempts={} code={}", id, due.attempts(), code);
        }
      }
    }
  }

  private void deliver(Claimed claimed) {
    UUID id = claimed.due().ticket().bookingId();
    int attempt = claimed.attempt();
    SendResult result = send(TicketMail.of(claimed.due().ticket(), claimed.due().recipient()));
    boolean recorded = Boolean.TRUE.equals(tx.execute(status -> switch (policy.onResult(attempt, result)) {
      case Sent _ -> repo.markSent(id);
      case RetryAfter(Duration delay, FailureCode code) -> repo.scheduleRetry(id, attempt, delay, code);
      case GiveUp(FailureCode code) -> repo.giveUp(id, attempt, code);
    }));
    log.info("ticket mail bookingId={} attempt={} result={} recorded={}", id, attempt, result, recorded);
  }

  private SendResult send(TicketMail mail) {
    try {
      return sender.send(mail);
    } catch (RuntimeException e) {
      log.error("ticket mail failed unexpectedly bookingId={} error={}", mail.bookingId(), e.getClass().getName());
      return new SendResult.Refused(FailureCode.INTERNAL);
    }
  }
}
```

`mail/LoggingMailSender.java`:

```java
package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.TicketMail;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The default: no mail leaves. The salt lives only in this process, so the fingerprint cannot be matched to an address later. */
final class LoggingMailSender implements MailSender {

  private static final Logger log = LoggerFactory.getLogger(LoggingMailSender.class);

  private final byte[] salt = new SecureRandom().generateSeed(16);

  @Override
  public SendResult send(TicketMail mail) {
    log.info("ticket mail logged bookingId={} recipient={}", mail.bookingId(), fingerprint(mail.to()));
    return new SendResult.Delivered();
  }

  String fingerprint(EmailAddress address) {
    try {
      MessageDigest digest = MessageDigest.getInstance("SHA-256");
      digest.update(salt);
      return HexFormat.of().formatHex(digest.digest(address.value().getBytes(StandardCharsets.UTF_8)), 0, 4);
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
```

`mail/FailingMailSender.java`:

```java
package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties.FailMode;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.TicketMail;
import java.util.concurrent.atomic.AtomicLong;

/** Fails on demand, for tests, demos and scripts: by mode, or always for a recipient at fail.example.test. */
final class FailingMailSender implements MailSender {

  static final String FAILING_DOMAIN = "fail.example.test";

  private final MailSender delegate;
  private final FailMode mode;
  private final int everyNth;
  private final AtomicLong sends = new AtomicLong();

  FailingMailSender(MailSender delegate, FailMode mode, int everyNth) {
    this.delegate = delegate;
    this.mode = mode;
    this.everyNth = everyNth;
  }

  MailSender delegate() {
    return delegate;
  }

  @Override
  public SendResult send(TicketMail mail) {
    boolean fails = FAILING_DOMAIN.equalsIgnoreCase(mail.to().domain()) || switch (mode) {
      case NONE -> false;
      case ALWAYS -> true;
      case EVERY_NTH -> sends.incrementAndGet() % everyNth == 0;
    };
    return fails ? new SendResult.Refused(FailureCode.INJECTED) : delegate.send(mail);
  }
}
```

`mail/MailSenderConfig.java`:

```java
package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class MailSenderConfig {

  @Bean
  public MailSender mailSender(NotificationProperties properties) {
    NotificationProperties.Mail mail = properties.mail();
    return new FailingMailSender(new LoggingMailSender(), mail.failMode(), mail.failEveryNth());
  }
}
```

`config/DeliveryScheduler.java`:

```java
package dev.ticketpool.notification.config;

import dev.ticketpool.notification.app.DeliveryService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty("notification.delivery.enabled")
class DeliveryScheduler {

  private static final Logger log = LoggerFactory.getLogger(DeliveryScheduler.class);

  private final DeliveryService delivery;

  DeliveryScheduler(DeliveryService delivery) {
    this.delivery = delivery;
  }

  @Scheduled(fixedDelayString = "${notification.delivery.interval}")
  void deliverDue() {
    try {
      delivery.runDue();
    } catch (RuntimeException e) {
      log.warn("delivery run failed error={}", e.getClass().getSimpleName());
    }
  }
}
```

- [ ] **Step 4: Let the D18 tests count mails, not only rows.** In `StartOffsetTest`: change `--notification.delivery.enabled=false` to `true`; add `@ExtendWith(OutputCaptureExtension.class)` (imports as in `DeliverySchedulerTest`), a `CapturedOutput output` parameter to both tests, this helper, and its calls:

```java
  private static long mails(CapturedOutput output, UUID bookingId) {
    return output.getOut().lines().filter(line -> line.contains("ticket mail logged bookingId=" + bookingId)).count();
  }
```

End of test 1, inside the `try`:

```java
      await().atMost(Duration.ofSeconds(20)).until(() -> "SENT".equals(column(fresh, "state")));
      assertThat(mails(output, old)).isZero();
```

End of test 2, inside the `try`:

```java
      await().atMost(Duration.ofSeconds(20)).until(() -> "SENT".equals(column(missed, "state")));
      assertThat(mails(output, missed)).isEqualTo(1);
```

- [ ] **Step 5: Run** Step 2's command. Expected: `exit=0`, all green.
- [ ] **Step 6: Teeth.** Send inside the claim transaction (move `deliver` into `tx.execute`): the no-transaction test red. `Duration.ZERO` instead of `lease` in `repo.lease(...)`: the two-instance test and `aCrashBetweenSendAndMark...` red (do not delete the call: the job would then loop for ever). `while (true)` claim branch `GiveUp` replaced by a send: `aCrashInTheLastAttempt...` red. `HtmlUtils.htmlEscape` removed: the script test red. The `catch` of `DeliveryScheduler` removed: the scheduler test red (on the missing log line). `<= 0` to `< 0` in `NotificationProperties`: the lease test red. `% everyNth == 1`: the fail-mode test red. A constant salt: the fingerprint test red. Log `mail.to().value()` in `LoggingMailSender`: its test red. `<li>` items left out: `bothParts...` red. Log `e.getMessage()` in `DeliveryService.send`: the unexpected-exception test red. `deliverNext` returning false after a refusal: `aMailThatFails...` red. The `LEASE_UNTIL` condition removed from `lockNextDue`: `aCrashBetweenSendAndMark...` red. `maxAttempts()` returning `size() + 2`: `sixFailures...` red. Restore.
- [ ] **Step 7: Commit**

```bash
graphify update . && git add services/notification graphify-out
git commit -m "feat(notification): deliver ticket mails with leases, retries and a failure switch" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 7: SMTP sender

**Files:**
- Create: `mail/SmtpMailSender.java`
- Modify: `mail/MailSenderConfig.java`
- Test: `mail/FakeSmtpServer.java`, `mail/SmtpMailSenderTest.java`

- [ ] **Step 1: Write the failing tests**

`mail/FakeSmtpServer.java`:

```java
package dev.ticketpool.notification.mail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class FakeSmtpServer implements AutoCloseable {

  public enum Mode { ACCEPT, REJECT_RECIPIENT, SILENT }

  public final List<String> mails = new CopyOnWriteArrayList<>();
  private final ServerSocket server;
  private final Mode mode;

  public FakeSmtpServer(Mode mode) throws IOException {
    this.mode = mode;
    this.server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    Thread.ofVirtual().start(() -> {
      while (!server.isClosed()) {
        try {
          Socket client = server.accept();
          Thread.ofVirtual().start(() -> talk(client));
        } catch (IOException closed) {
          return;
        }
      }
    });
  }

  public int port() {
    return server.getLocalPort();
  }

  private void talk(Socket client) {
    try (client; var in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
        var out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8)) {
      if (mode == Mode.SILENT) {
        in.readLine();
        return;
      }
      out.print("220 fake\r\n");
      out.flush();
      String line;
      while ((line = in.readLine()) != null) {
        String verb = line.length() < 4 ? line : line.substring(0, 4).toUpperCase();
        String answer = "250 ok";
        if (verb.equals("RCPT") && mode == Mode.REJECT_RECIPIENT) {
          answer = "550 no mailbox " + line.substring(line.indexOf('<'));
        } else if (verb.equals("DATA")) {
          out.print("354 go\r\n");
          out.flush();
          StringBuilder mail = new StringBuilder();
          while ((line = in.readLine()) != null && !line.equals(".")) {
            mail.append(line).append("\r\n");
          }
          mails.add(mail.toString());
        } else if (verb.equals("QUIT")) {
          answer = "221 bye";
        }
        out.print(answer + "\r\n");
        out.flush();
      }
    } catch (IOException clientLeft) {
      // the test looks at mails and at the result of send
    }
  }

  @Override
  public void close() throws IOException {
    server.close();
  }
}
```

`mail/SmtpMailSenderTest.java`:

```java
package dev.ticketpool.notification.mail;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.notification.TestProperties;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.Ticket;
import dev.ticketpool.notification.app.TicketMail;
import dev.ticketpool.notification.mail.FakeSmtpServer.Mode;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class SmtpMailSenderTest {

  private static final TicketMail MAIL = TicketMail.of(
      new Ticket(UUID.fromString("ab12cd3e-0000-4000-8000-000000000001"), UUID.randomUUID(), List.of("A:1:1")), new EmailAddress("zz-smtp@example.test"));

  private static MailSender sender(int port) {
    return new MailSenderConfig().mailSender(TestProperties.smtp("127.0.0.1", port));
  }

  private static SendResult refused(FailureCode code) {
    return new SendResult.Refused(code);
  }

  @Test
  void aMailArrivesWithOneRecipientBothPartsAndAMessageIdMadeOfTheBooking() throws Exception {
    try (var server = new FakeSmtpServer(Mode.ACCEPT)) {
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(new SendResult.Delivered());

      assertThat(server.mails).hasSize(1);
      var received = new MimeMessage(Session.getInstance(new Properties()), new ByteArrayInputStream(server.mails.getFirst().getBytes(StandardCharsets.UTF_8)));
      assertThat(received.getAllRecipients()).hasSize(1);
      assertThat(received.getSubject()).isEqualTo("Vé TicketPool TP-AB12CD3E");
      assertThat(received.getMessageID()).isEqualTo("<" + MAIL.bookingId() + "@ticketpool.example.test>");
      assertThat(received.getContentType()).startsWith("multipart/");
      var raw = new ByteArrayOutputStream();
      received.writeTo(raw);
      assertThat(raw.toString(StandardCharsets.UTF_8)).contains("text/plain").contains("text/html");
    }
  }

  /** The server's answer quotes the address; neither the result nor the log may. */
  @Test
  void aRejectedRecipientIsACodeAndTheAnswerOfTheServerIsNotLogged(CapturedOutput output) throws Exception {
    try (var server = new FakeSmtpServer(Mode.REJECT_RECIPIENT)) {
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(refused(FailureCode.SMTP_REJECTED));
    }
    assertThat(output.getAll()).doesNotContain("zz-smtp");
  }

  @Test
  void aServerThatNeverAnswersIsATimeoutAndNotAHang() throws Exception {
    try (var server = new FakeSmtpServer(Mode.SILENT)) {
      long started = System.nanoTime();
      assertThat(sender(server.port()).send(MAIL)).isEqualTo(refused(FailureCode.SMTP_TIMEOUT));
      assertThat((System.nanoTime() - started) / 1_000_000).isLessThan(5_000);
    }
  }

  @Test
  void aClosedPortIsUnreachable() throws Exception {
    int port;
    try (var server = new FakeSmtpServer(Mode.ACCEPT)) {
      port = server.port();
    }
    assertThat(sender(port).send(MAIL)).isEqualTo(refused(FailureCode.SMTP_UNREACHABLE));
  }
}
```

- [ ] **Step 2: See them fail.** `bash /tmp/tp-4b2/mvnq.sh n7 $MOD test -Dtest='SmtpMailSenderTest,SendersTest'`. Expected: the four SMTP tests red: the configuration still builds the logging sender (no mail on the server, `Delivered` instead of a refusal).

- [ ] **Step 3: Implement**

`mail/SmtpMailSender.java`:

```java
package dev.ticketpool.notification.mail;

import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.MailSender;
import dev.ticketpool.notification.app.NotificationProperties;
import dev.ticketpool.notification.app.SendResult;
import dev.ticketpool.notification.app.TicketMail;
import jakarta.mail.MessagingException;
import jakarta.mail.SendFailedException;
import jakarta.mail.internet.MimeMessage;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Properties;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.mail.MailException;
import org.springframework.mail.MailSendException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;

/** The JavaMailSenderImpl stays inside: as a bean it would bring a health indicator that ties our health to the mail server's. */
final class SmtpMailSender implements MailSender {

  private static final Logger log = LoggerFactory.getLogger(SmtpMailSender.class);

  private final JavaMailSenderImpl smtp = new JavaMailSenderImpl();
  private final String from;

  SmtpMailSender(NotificationProperties.Mail mail) {
    from = mail.from();
    smtp.setHost(mail.smtpHost());
    smtp.setPort(mail.smtpPort());
    Properties properties = smtp.getJavaMailProperties();
    properties.setProperty("mail.smtp.connectiontimeout", Long.toString(mail.connectTimeout().toMillis()));
    properties.setProperty("mail.smtp.timeout", Long.toString(mail.readTimeout().toMillis()));
    properties.setProperty("mail.smtp.writetimeout", Long.toString(mail.writeTimeout().toMillis()));
  }

  @Override
  public SendResult send(TicketMail mail) {
    try {
      smtp.send(message(mail));
      return new SendResult.Delivered();
    } catch (MailException | MessagingException e) {
      FailureCode code = codeOf(e);
      log.warn("smtp send failed bookingId={} code={} error={}", mail.bookingId(), code, e.getClass().getSimpleName());
      return new SendResult.Refused(code);
    }
  }

  /** The same Message-ID on every attempt lets a mailbox recognise the rare second copy. */
  private MimeMessage message(TicketMail mail) throws MessagingException {
    MimeMessage message = smtp.createMimeMessage();
    MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
    helper.setFrom(from);
    helper.setTo(mail.to().value());
    helper.setSubject(mail.subject());
    helper.setText(mail.text(), mail.html());
    message.setHeader("Message-ID", "<" + mail.bookingId() + "@" + from.substring(from.indexOf('@') + 1) + ">");
    return message;
  }

  private static FailureCode codeOf(Throwable failure) {
    if (causes(failure).anyMatch(SocketTimeoutException.class::isInstance)) {
      return FailureCode.SMTP_TIMEOUT;
    }
    if (causes(failure).anyMatch(SendFailedException.class::isInstance)) {
      return FailureCode.SMTP_REJECTED;
    }
    return failure instanceof MailSendException ? FailureCode.SMTP_UNREACHABLE : FailureCode.INTERNAL;
  }

  /** Spring keeps the failures of single messages beside the cause, not in it. */
  private static Stream<Throwable> causes(Throwable failure) {
    if (failure == null) {
      return Stream.empty();
    }
    Stream<Throwable> beside = failure instanceof MailSendException send && send.getMessageExceptions() != null
        ? Arrays.stream(send.getMessageExceptions()).flatMap(SmtpMailSender::causes) : Stream.empty();
    return Stream.concat(Stream.of(failure), Stream.concat(beside, causes(failure.getCause())));
  }
}
```

In `mail/MailSenderConfig.java` replace the return statement (import `org.springframework.util.StringUtils`):

```java
    MailSender sender = StringUtils.hasText(mail.smtpHost()) ? new SmtpMailSender(mail) : new LoggingMailSender();
    return new FailingMailSender(sender, mail.failMode(), mail.failEveryNth());
```

- [ ] **Step 4: Run** Step 2's command. Expected: `exit=0`. Then the module: `bash /tmp/tp-4b2/mvnq.sh n7full $MOD test`, all green.
- [ ] **Step 5: Teeth.** Remove `mail.smtp.timeout`: the silent-server test red (it hangs until its own limit: add `-Dsurefire.timeout=120` for this run). Log `e.getMessage()`: the rejection test red. Remove the `Message-ID` line: the first test red. `codeOf` returning INTERNAL at the end: `aClosedPort...` red. `mail.smtpHost() != null` instead of `hasText`: `anEmptyHost...` red. Restore.
- [ ] **Step 6: Record in ADR 0014:** a permanent 5xx is retried like any other failure (six attempts, about 13 minutes), one policy for all codes; no TLS and no SMTP login, the only SMTP server of this repo is mailpit on the Compose network.
- [ ] **Step 7: Commit**

```bash
graphify update . && git add services/notification docs/adr/0014-phase5b-deviations.md graphify-out
git commit -m "feat(notification): send ticket mails over SMTP with explicit timeouts" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 8: GET /api/notifications/{bookingId}/ticket

**Files:**
- Create: `app/TicketService.java`, `app/TicketNotFoundException.java`, `web/TicketController.java`, `web/TicketView.java`, `web/ProblemAdvice.java`
- Modify: `ArchitectureTest.java`
- Test: `Tokens.java`, `HttpTest.java`, `TicketApiTest.java`

- [ ] **Step 1: Write the failing tests** (real port: MockMvc does not run Tomcat or the filter chain's error dispatch)

`Tokens.java`:

```java
package dev.ticketpool.notification;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/** Fixed words instead of signed tokens. "root" is the only admin: the realm has the role but no user with it. */
@TestConfiguration(proxyBeanMethods = false)
public class Tokens {

  @Bean
  @Primary
  JwtDecoder jwtDecoder() {
    return token -> switch (token) {
      case "alice", "bob" -> jwt(token, token, "customer");
      case "olivia" -> jwt(token, token, "organizer");
      case "admin" -> jwt(token, "root", "admin");
      case "no-subject" -> jwt(token, null, "customer");
      default -> throw new BadJwtException("unknown test token");
    };
  }

  private static Jwt jwt(String token, String subject, String role) {
    Jwt.Builder builder = Jwt.withTokenValue(token).header("alg", "none").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(300))
        .claim("realm_access", Map.of("roles", List.of(role)));
    return subject == null ? builder.build() : builder.subject(subject).build();
  }
}
```

`HttpTest.java`:

```java
package dev.ticketpool.notification;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties = {"notification.delivery.enabled=false", "spring.kafka.listener.auto-startup=false"})
@Import(Tokens.class)
abstract class HttpTest extends NotificationIntegrationTest {

  private static final HttpClient HTTP = HttpClient.newHttpClient();

  @Value("${local.server.port}") int port;

  HttpResponse<String> send(String method, String path, String token, String... headers) throws Exception {
    HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).method(method, HttpRequest.BodyPublishers.noBody());
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    if (headers.length > 0) {
      request.headers(headers);
    }
    return HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }
}
```

`TicketApiTest.java`:

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.persistence.NotificationRepository;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@ExtendWith(OutputCaptureExtension.class)
class TicketApiTest extends HttpTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @Autowired NotificationRepository repo;

  private UUID id;

  @BeforeEach
  void aliceHasATicket() {
    id = UUID.randomUUID();
    repo.insert(booking(id, "zz-api@example.test"));
  }

  private HttpResponse<String> ticket(String token, Object bookingId, String... headers) throws Exception {
    return send("GET", "/api/notifications/" + bookingId + "/ticket", token, headers);
  }

  private static void assertProblem(HttpResponse<String> response, int status, String code) {
    assertThat(response.statusCode()).as(response.body()).isEqualTo(status);
    assertThat(response.headers().firstValue("Content-Type").orElse("")).startsWith("application/problem+json");
    assertThat(JSON.readTree(response.body()).get("code").asString()).isEqualTo(code);
  }

  @Test
  void theOwnerReadsExactlyFourFields() throws Exception {
    HttpResponse<String> response = ticket("alice", id);
    assertThat(response.statusCode()).isEqualTo(200);
    JsonNode body = JSON.readTree(response.body());
    assertThat(body.propertyNames()).containsExactlyInAnyOrder("bookingId", "eventId", "ticketCode", "seats");
    assertThat(body.get("ticketCode").asString()).isEqualTo("TP-" + id.toString().substring(0, 8).toUpperCase());
    assertThat(body.get("seats").toString()).isEqualTo("[\"A:1:1\",\"A:1:2\"]");
  }

  @Test
  void theStateOfTheMailDoesNotMatter() throws Exception {
    repo.lease(id, 6, Duration.ofMinutes(2));
    repo.giveUp(id, 6, FailureCode.SMTP_TIMEOUT);
    assertThat(ticket("alice", id).statusCode()).isEqualTo(200);

    UUID noRecipient = UUID.randomUUID();
    repo.insert(booking(noRecipient, null));
    assertThat(ticket("alice", noRecipient).statusCode()).isEqualTo(200);
  }

  @Test
  void anAdminReadsAnyTicket() throws Exception {
    assertThat(ticket("admin", id).statusCode()).isEqualTo(200);
  }

  /** Same status, same body: nobody learns from the answer that a booking exists. */
  @Test
  void aMissingTicketSomeoneElsesAndANonIdAreTheSame404() throws Exception {
    HttpResponse<String> missing = ticket("alice", UUID.randomUUID());
    assertProblem(missing, 404, "TICKET_NOT_FOUND");
    for (HttpResponse<String> other : List.of(ticket("bob", id), ticket("olivia", id), ticket("no-subject", id), ticket("alice", "abc"),
        ticket("alice", "x".repeat(4000)))) {
      assertProblem(other, 404, "TICKET_NOT_FOUND");
      assertThat(other.body()).isEqualTo(missing.body());
    }
  }

  @Test
  void noTokenAndABadTokenAre401() throws Exception {
    assertThat(ticket(null, id).statusCode()).isEqualTo(401);
    assertThat(ticket("nobody", id).statusCode()).isEqualTo(401);
  }

  @Test
  void anAcceptHeaderWeCannotServeIs406WithoutATicket() throws Exception {
    HttpResponse<String> response = ticket("alice", id, "Accept", "text/html");
    assertThat(response.statusCode()).isEqualTo(406);
    assertThat(response.body()).doesNotContain("A:1:1");
  }

  @ParameterizedTest
  @ValueSource(strings = {"POST", "PUT", "DELETE"})
  void anotherMethodIs405(String method) throws Exception {
    assertProblem(send(method, "/api/notifications/" + id + "/ticket", "alice"), 405, "METHOD_NOT_ALLOWED");
  }

  @Test
  void aMultipartContentTypeIsNotParsedAndNothingIsLoggedAsAnError(CapturedOutput output) throws Exception {
    assertThat(ticket("alice", id, "Content-Type", "multipart/form-data").statusCode()).isEqualTo(200);
    assertProblem(ticket("alice", UUID.randomUUID(), "Content-Type", "multipart/mixed"), 404, "TICKET_NOT_FOUND");
    ticket("alice", "y".repeat(6000));
    assertThat(output.getAll()).doesNotContain("ERROR");
    assertThat(output.getAll().lines().mapToInt(String::length).max().orElse(0)).isLessThan(1000);
  }

  @Test
  void aDatabaseFailureIsA500WithoutDetail(CapturedOutput output) throws Exception {
    jdbc.execute("alter table notification rename to notification_away");
    HttpResponse<String> response;
    try {
      response = ticket("alice", id);
    } finally {
      jdbc.execute("alter table notification_away rename to notification");
    }
    assertProblem(response, 500, "INTERNAL_ERROR");
    assertThat(response.body()).doesNotContain("notification\"").doesNotContain("select");
    assertThat(output.getAll()).contains("Unhandled exception").doesNotContain("select ");
  }
}
```

- [ ] **Step 2: See them fail.** `bash /tmp/tp-4b2/mvnq.sh n8 $MOD test -Dtest='TicketApiTest,ArchitectureTest'`. Expected: compiles; the 401 test is green, the others red (404 without the code, no controller yet).

- [ ] **Step 3: Implement**

`app/TicketNotFoundException.java`:

```java
package dev.ticketpool.notification.app;

public class TicketNotFoundException extends RuntimeException {

  public TicketNotFoundException() {
    super("No such ticket");
  }
}
```

`app/TicketService.java`:

```java
package dev.ticketpool.notification.app;

import dev.ticketpool.notification.persistence.NotificationRepository;
import dev.ticketpool.notification.persistence.NotificationRepository.OwnedTicket;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class TicketService {

  private final NotificationRepository repo;

  public TicketService(NotificationRepository repo) {
    this.repo = repo;
  }

  /** The state of the mail plays no part. Someone else's ticket is the same answer as none. */
  public Ticket find(UUID bookingId, String caller, boolean admin) {
    return repo.findTicket(bookingId).filter(owned -> admin || owned.owner().equals(caller)).map(OwnedTicket::ticket)
        .orElseThrow(TicketNotFoundException::new);
  }
}
```

`web/TicketView.java`:

```java
package dev.ticketpool.notification.web;

import dev.ticketpool.notification.app.Ticket;
import java.util.List;
import java.util.UUID;

record TicketView(UUID bookingId, UUID eventId, String ticketCode, List<String> seats) {

  static TicketView of(Ticket ticket) {
    return new TicketView(ticket.bookingId(), ticket.eventId(), ticket.code(), ticket.seats());
  }
}
```

`web/TicketController.java`:

```java
package dev.ticketpool.notification.web;

import dev.ticketpool.notification.app.TicketService;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/notifications", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_PROBLEM_JSON_VALUE})
class TicketController {

  private final TicketService tickets;

  TicketController(TicketService tickets) {
    this.tickets = tickets;
  }

  @GetMapping("/{bookingId}/ticket")
  TicketView ticket(@PathVariable UUID bookingId, @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
    boolean admin = authentication.getAuthorities().stream().anyMatch(authority -> "ROLE_admin".equals(authority.getAuthority()));
    return TicketView.of(tickets.find(bookingId, jwt.getSubject(), admin));
  }
}
```

`web/ProblemAdvice.java`:

```java
package dev.ticketpool.notification.web;

import dev.ticketpool.notification.app.TicketNotFoundException;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Every body is fixed text plus a code; nothing the client or the database said is echoed or logged. */
@RestControllerAdvice
class ProblemAdvice extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ProblemAdvice.class);
  private static final int LOGGED_FRAMES = 3;

  /** A path id that is not a UUID is the same 404 as a ticket that does not exist. */
  @ExceptionHandler({TicketNotFoundException.class, MethodArgumentTypeMismatchException.class})
  ResponseEntity<ProblemDetail> notFound() {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Ticket not found"));
  }

  @ExceptionHandler(RequestRejectedException.class)
  ResponseEntity<ProblemDetail> rejectedByTheFirewall() {
    log.warn("A request was rejected by the HTTP firewall");
    return ResponseEntity.badRequest().body(problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Malformed request"));
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    HttpStatus known = HttpStatus.resolve(status.value());
    String code = status.value() == 400 ? "INVALID_REQUEST" : known == null ? "ERROR" : known.name();
    return ResponseEntity.status(status).headers(headers).body(problem(status, code, known == null ? "Error" : known.getReasonPhrase()));
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    String frames = Arrays.stream(e.getStackTrace()).limit(LOGGED_FRAMES).map(StackTraceElement::toString).collect(Collectors.joining(" <- "));
    log.error("Unhandled exception {} at {}", e.getClass().getName(), frames);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Internal error");
  }

  private static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }
}
```

Add the layer rules to `ArchitectureTest.java`:

```java
  @ArchTest
  static final ArchRule theDomainKnowsNoTransport = noClasses()
      .that().resideInAPackage("dev.ticketpool.notification.app..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "org.springframework.kafka..", "org.apache.kafka..", "org.springframework.mail..", "jakarta..", "tools.jackson..", "org.jooq..",
          "dev.ticketpool.notification.web..", "dev.ticketpool.notification.messaging..", "dev.ticketpool.notification.mail..");

  @ArchTest
  static final ArchRule onlyPersistenceTouchesJooq = noClasses()
      .that().resideOutsideOfPackages("dev.ticketpool.notification.persistence..", "dev.ticketpool.notification.jooq..")
      .should().dependOnClassesThat().resideInAnyPackage("org.jooq..", "dev.ticketpool.notification.jooq..");
```

- [ ] **Step 4: Run** Step 2's command. Expected: `exit=0`, all green.
- [ ] **Step 5: Teeth.** Drop the `filter` in `TicketService`: the 404 test red (IDOR). Remove `spring.servlet.multipart.enabled` from `application.yaml`: the multipart test red. Log `e.getMessage()` in `unexpected`: the 500 test red. Import `org.jooq.DSLContext` and use it in `TicketService`: both layer rules red. `findTicket` with `state <> 'FAILED'`: `theStateOfTheMail...` red (C2). Drop `admin ||`: `anAdminReadsAnyTicket` red. Remove the `handleExceptionInternal` override: the 405 test red (no code). Add a field `state` to `TicketView`: `exactlyFourFields` red. Map 406 to 200 in the override: the 406 test red. `anyRequest().permitAll()`: the 401 test red. Restore.
- [ ] **Step 6: Commit**

```bash
graphify update . && git add services/notification graphify-out
git commit -m "feat(notification): serve the ticket to its owner" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 9: The address leaves by mail and by nothing else (C6)

**Files:** Test: `PrivacyTest.java`

| Path an address could take | Proven by |
|---|---|
| exception text of the SMTP server | `SmtpMailSenderTest`, and step 1 below through the whole chain |
| exception text of any sender | `DeliveryServiceTest.anUnexpectedException...` |
| Kafka error handler and listener logs | both tests of `BookingEventsKafkaTest` |
| dead-letter copy | `theOutboxHalfOfTheLibraryIsNotUsed` and the topic list below |
| Postgres error text ("Failing row contains") | below |
| `ProblemDetail`, ticket JSON | below |
| metric names and tags | below |
| the row after the mail | below and the table check |
| web DOM | Task 13 |

- [ ] **Step 1: Write the test**

```java
package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.KafkaTestSupport;
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.DeliveryService;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.Ticket;
import dev.ticketpool.notification.mail.FakeSmtpServer;
import dev.ticketpool.notification.mail.MailSenderConfig;
import dev.ticketpool.notification.messaging.BookingEventHandler;
import dev.ticketpool.notification.persistence.NotificationRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class PrivacyTest extends HttpTest {

  private static final String SECRET = "zz-privacy";
  private static final String ADDRESS = SECRET + "@example.test";

  @Autowired BookingEventHandler handler;
  @Autowired EnvelopeCodec codec;
  @Autowired NotificationRepository repo;
  @Autowired MeterRegistry meters;

  @Test
  void aBookingGoesThroughEveryPathAndTheAddressStaysOut(CapturedOutput output) throws Exception {
    UUID refused = UUID.randomUUID();
    UUID mailed = UUID.randomUUID();
    handler.handle(codec.read(EventJson.confirmed(UUID.randomUUID(), refused, "\"" + ADDRESS + "\"")));
    try (var server = new FakeSmtpServer(FakeSmtpServer.Mode.REJECT_RECIPIENT)) {
      new DeliveryService(repo, TestProperties.defaults(), new MailSenderConfig().mailSender(TestProperties.smtp("127.0.0.1", server.port())), tm).runDue();
    }
    assertThat(column(refused, "last_error")).isEqualTo("SMTP_REJECTED");
    handler.handle(codec.read(EventJson.confirmed(UUID.randomUUID(), mailed, "\"" + ADDRESS + "\"")));
    new DeliveryService(repo, TestProperties.defaults(), new MailSenderConfig().mailSender(TestProperties.defaults()), tm).runDue();
    assertThat(column(mailed, "notification")).contains("SENT").doesNotContain(SECRET);

    Stream<String> bodies = Stream.of(
        send("GET", "/api/notifications/" + refused + "/ticket", "alice").body(),
        send("GET", "/api/notifications/" + refused + "/ticket", "bob").body(),
        send("GET", "/api/notifications/" + refused + "/ticket", "alice", "Accept", "text/html").body(),
        send("GET", "/api/notifications/" + ADDRESS + "/ticket", "alice").body(),
        send("GET", "/actuator/health", null).body());
    assertThat(bodies).noneMatch(body -> body.contains(SECRET));

    assertThat(meters.getMeters().stream().map(meter -> meter.getId().toString()).collect(Collectors.joining())).isNotEmpty().doesNotContain(SECRET);
    try (var admin = KafkaTestSupport.admin()) {
      assertThat(admin.listTopics().names().get()).noneMatch(topic -> topic.endsWith(".DLT"));
    }
    assertThat(output.getAll()).doesNotContain(SECRET);
  }

  /** Postgres quotes the whole row in the detail of a failed check; pgjdbc must not put it into the exception. */
  @Test
  void aDatabaseErrorDoesNotQuoteTheRow() {
    ConfirmedBooking tooManySeats = new ConfirmedBooking(new Ticket(UUID.randomUUID(), UUID.randomUUID(), List.of("1", "2", "3", "4", "5", "6", "7", "8", "9")),
        "alice", Optional.of(new EmailAddress(ADDRESS)));
    Throwable failure = catchThrowable(() -> repo.insert(tooManySeats));
    assertThat(failure).isNotNull();
    assertThat(Stream.iterate(failure, t -> t != null, Throwable::getCause).map(Throwable::toString)).noneMatch(text -> text.contains(SECRET));
  }
}
```

- [ ] **Step 2: Run** `bash /tmp/tp-4b2/mvnq.sh n9 $MOD test -Dtest=PrivacyTest`. Expected: green. A red line names a real leak: fix the source, not the test.
- [ ] **Step 3: Teeth.** Remove `logServerErrorDetail` from `application.yaml`: `aDatabaseErrorDoesNotQuoteTheRow` red. Log `mail.to().value()` in `DeliveryService`: the first test red. Restore.
- [ ] **Step 4: Record in ADR 0014 under "Known limits":** jOOQ logs bind values at DEBUG (`org.jooq.tools.LoggerListener`): never raise that logger in a shared environment; the address stays in `booking`'s table and in the topic `booking.events` (ADR 0010), which phase 5b does not change.
- [ ] **Step 5: Commit**

```bash
graphify update . && git add services/notification docs/adr/0014-phase5b-deviations.md graphify-out
git commit -m "test(notification): follow one address through every path out of the service" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 10: Message pact booking to notification

**Files:**
- Test: `messaging/BookingEventsPactTest.java` (consumer), `services/booking/src/test/java/dev/ticketpool/booking/BookingEventsPactVerificationTest.java` (provider)
- Generated: `pacts/notification-booking-events.json`

The provider name is new, `booking-events`: the existing verification class loads every pact of provider `booking` in the same folder. Three interactions, because one cannot say "string or null".

- [ ] **Step 1: Write the consumer test**

```java
package dev.ticketpool.notification.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.dsl.PactDslJsonRootValue;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.EmailAddress;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Writes pacts/notification-booking-events.json. Every example is a constant: a random one would change the file on every run. */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "booking-events", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class BookingEventsPactTest {

  private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  private static final String BOOKING_ID = "b0000000-0000-4000-8000-000000000001";
  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String MESSAGE_ID = "c0000000-0000-4000-8000-000000000001";
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  private static PactDslJsonBody event(String type) {
    return new PactDslJsonBody()
        .stringMatcher("messageId", UUID_RE, MESSAGE_ID)
        .stringValue("type", type)
        .stringMatcher("key", UUID_RE, BOOKING_ID)
        .object("payload")
        .stringMatcher("bookingId", UUID_RE, BOOKING_ID);
  }

  private static PactDslJsonBody confirmed() {
    return event("BookingConfirmed")
        .stringMatcher("eventId", UUID_RE, EVENT_ID)
        .stringType("owner", "alice")
        .minArrayLike("seats", 1, PactDslJsonRootValue.stringType("A:1:1"), 1);
  }

  private static V4Pact pact(MessagePactBuilder builder, String description, PactDslJsonBody payload) {
    return builder.expectsToReceive(description).withMetadata(Map.of("topic", BookingEvents.TOPIC)).withContent(payload.closeObject()).toPact(V4Pact.class);
  }

  private static Envelope envelope(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(messages).hasSize(1);
    assertThat(messages.getFirst().getMetadata().get("topic")).isEqualTo(BookingEvents.TOPIC);
    return CODEC.read(messages.getFirst().contentsAsString());
  }

  private static ConfirmedBooking read(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = envelope(messages);
    return CODEC.payload(envelope, BookingEvents.BookingConfirmed.class).toBooking(envelope.key());
  }

  @Pact(consumer = "notification", provider = "booking-events")
  V4Pact withAddress(MessagePactBuilder builder) {
    return pact(builder, "a BookingConfirmed event with a contact address", confirmed().stringType("contactEmail", "alice@example.test"));
  }

  @Pact(consumer = "notification", provider = "booking-events")
  V4Pact withoutAddress(MessagePactBuilder builder) {
    return pact(builder, "a BookingConfirmed event without a contact address", confirmed().nullValue("contactEmail"));
  }

  @Pact(consumer = "notification", provider = "booking-events")
  V4Pact failed(MessagePactBuilder builder) {
    return pact(builder, "a BookingFailed event", event("BookingFailed"));
  }

  @Test
  @PactTestFor(pactMethod = "withAddress")
  void aConfirmedBookingWithAnAddressHasARecipient(List<V4Interaction.AsynchronousMessage> messages) {
    ConfirmedBooking booking = read(messages);
    assertThat(booking.owner()).isEqualTo("alice");
    assertThat(booking.ticket().bookingId()).hasToString(BOOKING_ID);
    assertThat(booking.ticket().eventId()).hasToString(EVENT_ID);
    assertThat(booking.ticket().seats()).containsExactly("A:1:1");
    assertThat(booking.recipient()).map(EmailAddress::value).contains("alice@example.test");
  }

  @Test
  @PactTestFor(pactMethod = "withoutAddress")
  void aConfirmedBookingWithoutAnAddressHasNone(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(read(messages).recipient()).isEmpty();
  }

  /** The handler gets no inbox and no repository here: touching either would throw. */
  @Test
  @PactTestFor(pactMethod = "failed")
  void aFailedBookingIsIgnored(List<V4Interaction.AsynchronousMessage> messages) {
    assertThatCode(() -> new BookingEventHandler(CODEC, null, null, null).handle(envelope(messages))).doesNotThrowAnyException();
  }
}
```

- [ ] **Step 2: Generate the file.** `bash /tmp/tp-4b2/mvnq.sh n10a $MOD test -Dtest=BookingEventsPactTest && git status --short pacts`. Expected: `exit=0`; `?? pacts/notification-booking-events.json` with 3 interactions.

- [ ] **Step 3: Write the provider test**

```java
package dev.ticketpool.booking;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import dev.ticketpool.booking.app.BookingEvent;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** What notification reads (pacts/notification-booking-events.json), checked against the outbox row the real BookingOutbox writes. */
@Provider("booking-events")
@PactFolder("../../pacts")
class BookingEventsPactVerificationTest extends BookingIntegrationTest {

  @Autowired BookingOutbox outbox;
  @Autowired BookingRepository repo;

  @BeforeEach
  void target(PactVerificationContext context) {
    context.setTarget(new MessageTestTarget());
  }

  @TestTemplate
  @ExtendWith(PactVerificationInvocationContextProvider.class)
  void verify(PactVerificationContext context) {
    context.verifyInteraction();
  }

  @PactVerifyProvider("a BookingConfirmed event with a contact address")
  MessageAndMetadata confirmedWithAddress() {
    return emitted("alice@example.test", new BookingEvent.Confirmed());
  }

  @PactVerifyProvider("a BookingConfirmed event without a contact address")
  MessageAndMetadata confirmedWithoutAddress() {
    return emitted(null, new BookingEvent.Confirmed());
  }

  @PactVerifyProvider("a BookingFailed event")
  MessageAndMetadata failed() {
    return emitted("alice@example.test", new BookingEvent.Failed("CARD_DECLINED"));
  }

  private MessageAndMetadata emitted(String email, BookingEvent event) {
    UUID id = UUID.randomUUID();
    NewBooking booking = new NewBooking(id, "alice", "key-" + UUID.randomUUID(), "d".repeat(64), UUID.randomUUID(), List.of("A:1:1"), "test_ok",
        2500L, "USD", email, "trace-pact");
    tx.executeWithoutResult(status -> outbox.emit(((InsertResult.Created) repo.insert(booking)).locked(), event));
    Map<String, Object> row = jdbc.queryForMap(
        "select topic, envelope::text as envelope from outbox where message_key = ? order by id desc limit 1", id.toString());
    return new MessageAndMetadata(((String) row.get("envelope")).getBytes(StandardCharsets.UTF_8), Map.of("topic", row.get("topic")));
  }
}
```

- [ ] **Step 4: Verify.** `bash /tmp/tp-4b2/mvnq.sh n10b -pl services/notification,services/booking -am -Dsurefire.failIfNoSpecifiedTests=false test -Dtest='BookingEventsPactTest,BookingEventsPactVerificationTest,BookingCommandPactVerificationTest'`. Maven builds booking before notification, so the file of Step 2 must exist first (otherwise `NoPactsFound`). Expected: `exit=0`; 3 consumer tests, 3 verified events, the 6 commands as before. Run it a second time: `git diff --stat pacts` is empty after staging (the file is regenerated byte for byte).
- [ ] **Step 5: Teeth.** Rename `owner` to `ownerId` in booking's `BookingConfirmed` payload record: the provider test red, naming `owner`. Delete the generated file and run only the provider test: red (no pact found). Rename `seats` in `BookingEvents.BookingConfirmed`: the first consumer test red. `EmailAddress.parse("x@example.test")` instead of the field: the second red. Remove "BookingFailed" from the ignored case: the third red. Restore.
- [ ] **Step 6: Commit**

```bash
graphify update . && git add services/notification services/booking pacts/notification-booking-events.json graphify-out
git commit -m "test(contract): pin the booking events that notification reads" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 11: Gateway route

**Files:**
- Modify: `services/gateway/src/main/resources/application.yaml`, `services/gateway/src/test/java/dev/ticketpool/gateway/RoutesTest.java`
- Test: `services/gateway/src/test/java/dev/ticketpool/gateway/NotificationRouteSecurityTest.java`

- [ ] **Step 1: Write the failing tests.** Add to `RoutesTest`:

```java
  @Test
  void routesIncludeNotificationBehindTheApiPrefix() {
    RouteDefinition notification = locator.getRouteDefinitions().collectList().block().stream()
        .filter(r -> r.getId().equals("notification")).findFirst().orElseThrow();
    assertThat(notification.getPredicates()).singleElement().satisfies(p -> {
      assertThat(p.getName()).isEqualTo("Path");
      assertThat(p.getArgs().values()).containsExactly("/api/notifications/**");
    });
    assertThat(notification.getUri()).hasPort(8086);
    assertThat(notification.getFilters()).isEmpty();
  }
```

`NotificationRouteSecurityTest.java`:

```java
package dev.ticketpool.gateway;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = {
    "NOTIFICATION_URI=http://localhost:1",
    "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks"})
class NotificationRouteSecurityTest {

  private static final String TICKET = "/api/notifications/b0000000-0000-4000-8000-000000000001/ticket";

  @Autowired ApplicationContext context;

  private WebTestClient client() {
    return WebTestClient.bindToApplicationContext(context)
        .apply(SecurityMockServerConfigurers.springSecurity())
        .configureClient().responseTimeout(Duration.ofSeconds(30)).build();
  }

  @Test
  void aTicketWithoutTokenIsUnauthorized() {
    client().get().uri(TICKET).exchange().expectStatus().isUnauthorized();
  }

  /** 5xx: the token passed and the gateway tried the upstream, where nothing listens. A missing route would be 404. */
  @Test
  void aTicketWithAValidJwtIsForwardedToTheUpstream() {
    client().mutateWith(mockJwt()).get().uri(TICKET).exchange().expectStatus().is5xxServerError();
  }
}
```

- [ ] **Step 2: See them fail.** `bash /tmp/tp-4b2/mvnq.sh n11 -pl services/gateway test`. Expected: the route test (`NoSuchElementException`) and the forwarding test (404) red.
- [ ] **Step 3: Add the route** after `realtime`:

```yaml
            - id: notification
              uri: ${NOTIFICATION_URI:http://localhost:8086}
              predicates:
                - Path=/api/notifications/**
```

- [ ] **Step 4: Run** Step 2's command. Expected: `exit=0`, gateway 15 tests (12 before).
- [ ] **Step 5: Teeth.** Change the path to `/api/notification/**`: both new tests of Step 2 red. `anyExchange().permitAll()` in the gateway's security: the 401 test red. Restore.
- [ ] **Step 6: Commit**

```bash
graphify update . && git add services/gateway graphify-out
git commit -m "feat(gateway): route /api/notifications to the notification service" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 12: Compose, the first start and mailpit

**Files:** Modify: `deploy/compose/compose.yaml`, `docs/adr/0014-phase5b-deviations.md`

The first start happens **once per stack**: only then does "zero rows after the start" say anything about D18. Do Steps 1 to 4 in order, before anybody books.

- [ ] **Step 1: Edit compose.yaml.** After the `realtime` service. Copy the `DB_PASSWORD` line in the style of `booking` with the value `deploy/compose/postgres/init.sql` gives the user `notify`; do not print it.

```yaml
  notification:
    build:
      context: ../..
      dockerfile: services/notification/Dockerfile
    profiles: [core, full]
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/notify
      DB_USER: notify
      DB_PASSWORD: notify-dev
      KAFKA_BOOTSTRAP_SERVERS: kafka:19092
      KEYCLOAK_ISSUER: http://localhost:8180/realms/ticketpool
      KEYCLOAK_JWKS: http://keycloak:8080/realms/ticketpool/protocol/openid-connect/certs
      NOTIFICATION_DELIVERY_BACKOFF: ${NOTIFICATION_DELIVERY_BACKOFF:-1s,5s,30s,2m,10m}
      NOTIFICATION_MAIL_FAIL_MODE: ${NOTIFICATION_MAIL_FAIL_MODE:-NONE}
      NOTIFICATION_MAIL_SMTP_HOST: ${NOTIFICATION_MAIL_SMTP_HOST:-}
      JAVA_OPTS: -XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx128m -XX:MaxDirectMemorySize=64m
    restart: on-failure
    depends_on:
      postgres: { condition: service_healthy }
      kafka: { condition: service_healthy }
      booking: { condition: service_started }
    ports: ["127.0.0.1:${NOTIFICATION_HOST_PORT:-8086}:8086"]
    mem_limit: 512m
    healthcheck:
      test:
        - CMD
        - bash
        - -c
        - exec 3<>/dev/tcp/127.0.0.1/8086 && printf 'GET /actuator/health/readiness HTTP/1.0\r\n\r\n' >&3 && head -n1 <&3 | grep -q ' 200 '
      interval: 10s
      timeout: 5s
      retries: 6
      start_period: 40s

  mailpit:
    image: axllent/mailpit:v1.35.1@sha256:1f1a10999bb1ff72519f4d2693b1e08d878dd90f3beeb6abb5ecf1889f960721
    profiles: [mail]
    user: "65534:65534"
    ports: ["127.0.0.1:${MAILPIT_HOST_PORT:-18025}:8025"]
    mem_limit: 64m
```

In `gateway`: `NOTIFICATION_URI: http://notification:8086` after `REALTIME_URI`, and `notification: { condition: service_started }` in `depends_on`.

- [ ] **Step 2: Check the file and count the past**

```bash
cd /d/project/TicketPool
COMPOSE="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml"
$COMPOSE --profile core config --services | sort | tr '\n' ' '; echo
$COMPOSE --profile mail config --services | tr '\n' ' '; echo
$COMPOSE exec -T kafka /opt/kafka/bin/kafka-get-offsets.sh --bootstrap-server localhost:19092 --topic booking.events
$COMPOSE exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:19092 --list | grep -c '^notification$'
```

Expected: `notification` in the first list and not `mailpit`; `mailpit` in the second; three offsets with a sum above 0 (old bookings exist, otherwise Step 4 proves nothing: record the sum); `0`.

- [ ] **Step 3: Build and start only the two services**

```bash
df -h /c | tail -1
$COMPOSE --profile core up -d --no-deps --build notification gateway
for i in $(seq 1 30); do s=$(docker inspect -f '{{.State.Health.Status}}' ticketpool-notification-1); [ "$s" = healthy ] && break; sleep 3; done; echo "$s"
```

Expected: at least 5 GB free before; `healthy`.

- [ ] **Step 4: Record the first start in ADR 0014 (D18)**

```bash
$COMPOSE exec -T postgres psql -U postgres -d notify -At -c "select count(*) from notification"
$COMPOSE exec -T kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:19092 --describe --group notification
```

Expected: `0`; three partitions with CURRENT-OFFSET equal to LOG-END-OFFSET although the group has seen no record (V2 on the real stack).

- [ ] **Step 5: Memory.** After 75 s and again after Task 13: `docker stats --no-stream --format '{{.Name}} {{.MemUsage}} {{.MemPerc}}' ticketpool-notification-1 ticketpool-gateway-1 ticketpool-booking-1`. Rule: at most 80 % (409.6 MiB) for notification. Above it, lower `-Xmx` to 96m, recreate, measure again; ADR 0014 gets every sample.

- [ ] **Step 6: mailpit, by hand, once**

```bash
docker buildx imagetools inspect axllent/mailpit:v1.35.1 --format '{{.Manifest.Digest}}'
export NOTIFICATION_MAIL_SMTP_HOST=mailpit
$COMPOSE --profile core --profile mail up -d --no-deps mailpit notification
docker exec ticketpool-mailpit-1 id -u
docker port ticketpool-mailpit-1
curl -s -o /dev/null -w '%{http_code}\n' http://127.0.0.1:18025/api/v1/messages
```

Expected: the digest of compose.yaml (if not: stop, the tag moved; report it); `65534`; only `8025/tcp -> 127.0.0.1:18025` (SMTP is not published); `200`. That user 65534 can also **store** a mail is proven by Task 14 with mail on. If the container exits or cannot store the mail, stop and report with `docker logs ticketpool-mailpit-1`. Then return to the default:

```bash
unset NOTIFICATION_MAIL_SMTP_HOST
$COMPOSE --profile core up -d --no-deps notification
$COMPOSE --profile mail rm -sf mailpit
```

- [ ] **Step 7: Commit**

```bash
graphify update . && git add deploy/compose/compose.yaml docs/adr/0014-phase5b-deviations.md graphify-out
git commit -m "feat(compose): run notification in core and mailpit in its own profile" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 13: "Xem vé" on the booking page

**Files:**
- Create: `web/src/api/notifications.ts`, `web/src/booking/useTicket.ts`, `web/src/booking/TicketPanel.tsx`
- Modify: `web/src/api/types.ts`, `web/src/booking/text.ts`, `web/src/pages/BookingPage.tsx`, `web/e2e/booking.spec.ts`, `docs/feature-map/web.md`
- Test: `web/src/booking/TicketPanel.test.tsx`, `web/src/pages/BookingPage.test.tsx`

Behaviour (C2): nothing is fetched before the click. A 404 means "not yet": ask again every 2 s, for 30 s at most, then a final message with a retry button. A 401 goes to the existing session guard. The panel uses `aria-live` and adds no `role=status` or `role=alert`, because the page allows one of each (`expectLiveRegions`).

- [ ] **Step 1: Write the failing tests**

`web/src/booking/TicketPanel.test.tsx`:

```tsx
import { act, fireEvent, render, screen } from '@testing-library/react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { BOOKING_ID, EVENT_ID } from './fixtures';
import { createSession } from './testing';
import { ticketText } from './text';
import { TicketPanel } from './TicketPanel';

const TICKET = JSON.stringify({ bookingId: BOOKING_ID, eventId: EVENT_ID, ticketCode: 'TP-A04A11F9', seats: ['C:4:13', 'C:4:14'] });
const NOT_YET = '{"detail":"Ticket not found","status":404,"title":"Not Found","code":"TICKET_NOT_FOUND"}';

function serve(...replies: { status: number; body: string }[]) {
  const fetchMock = vi.fn((_url: string, _init?: RequestInit) => {
    const reply = replies.length > 1 ? replies.shift()! : replies[0];
    return Promise.resolve(new Response(reply.body, { status: reply.status }));
  });
  vi.stubGlobal('fetch', fetchMock);
  return fetchMock;
}

const advance = (ms: number) =>
  act(async () => {
    await vi.advanceTimersByTimeAsync(ms);
  });

async function open() {
  const { session, Wrapper } = createSession();
  render(<TicketPanel bookingId={BOOKING_ID} />, { wrapper: Wrapper });
  fireEvent.click(screen.getByRole('button', { name: ticketText.open }));
  await advance(0);
  return session;
}

describe('TicketPanel', () => {
  beforeEach(() => {
    vi.useFakeTimers();
  });
  afterEach(() => {
    vi.useRealTimers();
    vi.unstubAllGlobals();
  });

  it('asks for nothing before the click', async () => {
    const fetchMock = serve({ status: 200, body: TICKET });
    render(<TicketPanel bookingId={BOOKING_ID} />, { wrapper: createSession().Wrapper });
    await advance(10_000);
    expect(fetchMock).not.toHaveBeenCalled();
  });

  it('shows the code and every seat, moves the focus to the ticket and stops asking', async () => {
    const fetchMock = serve({ status: 200, body: TICKET });
    await open();
    expect(screen.getByRole('heading', { name: ticketText.heading })).toHaveFocus();
    expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
    expect(screen.getAllByRole('listitem').map((item) => item.textContent)).toEqual(['C:4:13', 'C:4:14']);
    expect(fetchMock.mock.calls[0][0]).toBe('/api/notifications/' + BOOKING_ID + '/ticket');
    await advance(60_000);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('waits for a ticket that is not there yet', async () => {
    serve({ status: 404, body: NOT_YET }, { status: 503, body: '' }, { status: 200, body: TICKET });
    await open();
    expect(screen.getByText(ticketText.loading)).toBeInTheDocument();
    await advance(4_000);
    expect(screen.getByText('TP-A04A11F9')).toBeInTheDocument();
  });

  it('stops after 30 seconds, says so, and asks again only on retry', async () => {
    const fetchMock = serve({ status: 404, body: NOT_YET });
    await open();
    await advance(30_000);
    expect(screen.getByText(ticketText.unavailable)).toBeInTheDocument();
    const asked = fetchMock.mock.calls.length;
    expect(asked).toBeLessThanOrEqual(16);
    await advance(60_000);
    expect(fetchMock).toHaveBeenCalledTimes(asked);
    fireEvent.click(screen.getByRole('button', { name: ticketText.retry }));
    await advance(0);
    expect(fetchMock).toHaveBeenCalledTimes(asked + 1);
    expect(screen.getByText(ticketText.loading)).toBeInTheDocument();
  });

  it('hands a 401 to the session guard and stops asking', async () => {
    const fetchMock = serve({ status: 401, body: '' });
    const session = await open();
    expect(session.signOutLocally).toHaveBeenCalled();
    await advance(10_000);
    expect(fetchMock).toHaveBeenCalledTimes(1);
  });

  it('never renders a field it does not know, such as an address', async () => {
    serve({ status: 200, body: TICKET.replace('{', '{"contactEmail":"zz-dom@example.test",') });
    await open();
    expect(document.body.textContent).toContain('TP-A04A11F9');
    expect(document.body.innerHTML).not.toContain('zz-dom');
  });
});
```

Add to `web/src/pages/BookingPage.test.tsx` (import `ticketText`; `FAILED_WIRE`, `CONFIRMED_WIRE`, `serve`, `renderPage`, `headline` exist there), inside the top-level `describe`:

```tsx
  it('offers the ticket on a confirmed booking only', async () => {
    serve({ get: [CONFIRMED_WIRE] });
    renderPage();
    await headline(stateText.CONFIRMED.headline);
    expect(screen.getByRole('button', { name: ticketText.open })).toBeInTheDocument();
  });

  it('offers no ticket on a failed booking', async () => {
    serve({ get: [FAILED_WIRE] });
    renderPage();
    await headline(stateText.FAILED.headline);
    expect(screen.queryByRole('button', { name: ticketText.open })).toBeNull();
  });
```

- [ ] **Step 2: See them fail.** In `web/`: `npx vitest run src/booking/TicketPanel.test.tsx src/pages/BookingPage.test.tsx`. Expected: the panel file fails to resolve `./TicketPanel`; the confirmed-booking test red.

- [ ] **Step 3: Implement**

`web/src/api/types.ts`, append:

```ts
export interface TicketView {
  bookingId: string;
  eventId: string;
  ticketCode: string;
  seats: string[];
}
```

`web/src/api/notifications.ts`:

```ts
import { apiGet } from './client';
import type { TicketView } from './types';

export const notificationApi = {
  ticket: (token: string, bookingId: string, signal?: AbortSignal): Promise<TicketView> =>
    apiGet<TicketView>('/api/notifications/' + encodeURIComponent(bookingId) + '/ticket', token, signal),
};
```

`web/src/booking/text.ts`, append:

```ts
export const ticketText = {
  open: 'Xem vé',
  heading: 'Vé của bạn',
  loading: 'Đang lấy vé…',
  code: 'Mã vé:',
  seats: 'Ghế:',
  unavailable: 'Chưa lấy được vé. Đơn đặt chỗ của bạn vẫn được giữ nguyên, hãy thử lại sau ít phút.',
  retry: 'Thử lấy lại vé',
} as const;
```

`web/src/booking/useTicket.ts`:

```ts
import { useCallback, useEffect, useState } from 'react';
import { ApiError } from '../api/client';
import { notificationApi } from '../api/notifications';
import type { TicketView } from '../api/types';
import { useAuth } from '../auth/useAuth';
import { usePolling } from '../hooks/usePolling';
import { useSessionGuard } from '../hooks/useSessionGuard';

const TICKET_POLL_MS = 2_000;
const TICKET_WAIT_MS = 30_000;

/** The ticket appears shortly after the booking is confirmed, so a 404 is "not yet" here, not an end. */
const isFinal = (error: unknown) => error instanceof ApiError && error.status < 500 && error.status !== 404;

export function useTicket(bookingId: string): { ticket: TicketView | undefined; gaveUp: boolean } {
  const { user } = useAuth();
  const token = user?.access_token ?? '';
  const [timedOut, setTimedOut] = useState(false);
  useEffect(() => {
    const timer = setTimeout(() => setTimedOut(true), TICKET_WAIT_MS);
    return () => clearTimeout(timer);
  }, []);

  const load = useCallback((signal: AbortSignal) => notificationApi.ticket(token, bookingId, signal), [token, bookingId]);
  const { data, error } = usePolling(load, TICKET_POLL_MS, bookingId, {
    stopWhen: (polled) => polled.data !== undefined || timedOut || isFinal(polled.error),
  });
  useSessionGuard(error === undefined ? { status: 'loading' } : { status: 'error', error });

  return { ticket: data, gaveUp: data === undefined && (timedOut || isFinal(error)) };
}
```

`web/src/booking/TicketPanel.tsx`:

```tsx
import { useEffect, useRef, useState } from 'react';
import { ticketText } from './text';
import { useTicket } from './useTicket';

export function TicketPanel({ bookingId }: { bookingId: string }) {
  const [attempt, setAttempt] = useState(0);
  if (attempt === 0) {
    return (
      <button type="button" onClick={() => setAttempt(1)}>
        {ticketText.open}
      </button>
    );
  }
  return <TicketDetails key={attempt} bookingId={bookingId} onRetry={() => setAttempt(attempt + 1)} />;
}

function TicketDetails({ bookingId, onRetry }: { bookingId: string; onRetry: () => void }) {
  const { ticket, gaveUp } = useTicket(bookingId);
  const headingRef = useRef<HTMLHeadingElement>(null);
  useEffect(() => {
    headingRef.current?.focus();
  }, []);

  return (
    <section>
      <h2 ref={headingRef} tabIndex={-1}>
        {ticketText.heading}
      </h2>
      <div aria-live="polite">
        {ticket ? (
          <>
            <p>
              {ticketText.code} <strong>{ticket.ticketCode}</strong>
            </p>
            <p>{ticketText.seats}</p>
            <ul>
              {ticket.seats.map((seat) => (
                <li key={seat}>{seat}</li>
              ))}
            </ul>
          </>
        ) : (
          <p>{gaveUp ? ticketText.unavailable : ticketText.loading}</p>
        )}
      </div>
      {gaveUp && (
        <button type="button" onClick={onRetry}>
          {ticketText.retry}
        </button>
      )}
    </section>
  );
}
```

`web/src/pages/BookingPage.tsx`: import `TicketPanel` and add above `{presentation.next && (`:

```tsx
        {current.state === 'CONFIRMED' && <TicketPanel bookingId={current.id} />}
```

- [ ] **Step 4: Run** Step 2's command, then `npm run typecheck && npm run lint && npm test && npm run build`. Expected: all exit 0; 657 tests (649 before, 8 new). An older `BookingPage` test that says "no button on a confirmed booking" is a deliberate change: name it in ADR 0014 when you adjust it.
- [ ] **Step 5: Teeth.** Remove `timedOut` from `stopWhen`: the 30-second test red. Make a 404 final: the "not there yet" test red. Render the panel for every state: the failed-booking test red. Render it for none: the confirmed-booking test red. Start with `useState(1)`: "asks for nothing" red. Remove the focus effect: the first ticket test red. Remove `useSessionGuard`: the 401 test red. Render `JSON.stringify(ticket)`: the address test red. Restore.

- [ ] **Step 6: Extend the first e2e test.** In `web/e2e/booking.spec.ts` import `ticketText` and add after the line with `saveEvidence(page, 'phase4c-confirmed.png')`:

```ts
  await page.getByRole('button', { name: ticketText.open, exact: true }).click();
  await expect(page.getByText('TP-' + bookingId.slice(0, 8).toUpperCase(), { exact: true })).toBeVisible({ timeout: OUTCOME_TIMEOUT_MS });
  await expect(page.locator('main').getByRole('listitem')).toHaveText([seat]);
  await expect(page.locator('main')).not.toContainText('@');
  await saveEvidence(page, 'phase5b-ticket.png');
```

Run in `web/` against the stack of Task 12: `E2E_SCREENSHOTS=1 npx playwright test e2e/booking.spec.ts`. Expected: all pass, `docs/evidence/phase5b-ticket.png` under 200 KB. `git checkout docs/evidence` for any other picture that changed. Teeth: stop the container (`docker stop ticketpool-notification-1`), rerun the first test: red after 30 s with the "Chưa lấy được vé" screen; start it again.

- [ ] **Step 7: Feature map.** Add a row to the table of `docs/feature-map/web.md` in its column order: the ticket on a confirmed booking, `/bookings/:id`, button "Xem vé", heading "Vé của bạn", data from `GET /api/notifications/{bookingId}/ticket`, 30 s limit and the retry button.
- [ ] **Step 8: Commit**

```bash
graphify update . && git add web docs/feature-map/web.md docs/evidence/phase5b-ticket.png docs/adr/0014-phase5b-deviations.md graphify-out
git commit -m "feat(web): show the ticket of a confirmed booking" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 14: scripts/verify-phase5b.sh

**Files:** Create: `scripts/verify-phase5b.sh`

- [ ] **Step 1: Write the script**

```bash
#!/usr/bin/env bash
# Kiểm giai đoạn 5b (notification) trên stack Compose thật, qua gateway và token Keycloak thật. Mỗi mục một dòng PASS; sai thì một dòng FAIL cuối cùng.
#   1. vé: không token 401, không có vé 404 TICKET_NOT_FOUND, Accept text/html 406
#   2. booking thật test_ok thành CONFIRMED: vé đúng mã và ghế, dòng SENT với 1 lần gửi, địa chỉ đã xóa, đúng một dòng log gửi (có mailpit: đúng một thư)
#   3. olivia đọc vé của alice: 404 giống hệt "không có vé"
#   4. BookingConfirmed thứ hai cho cùng booking với messageId khác: dòng không đổi, không gửi thêm
#   5. người nhận fail.example.test: 6 lần thử rồi FAILED INJECTED, địa chỉ đã xóa
#   6. mail server hỏng hoàn toàn (fail-mode ALWAYS): booking thật vẫn CONFIRMED, thư FAILED, vé vẫn đọc được
#   7. log của notification từ lúc bắt đầu: không địa chỉ, không token, không dòng nào dài từ 2000 ký tự
# Mỗi lần chạy BÁN HAI ghế (mục 2 và 6). Mục 5 và 6 tạo lại container notification với backoff 1 giây; khi thoát container được trả về cấu hình ban đầu.
# Không chứng minh: gửi trùng khi tiến trình chết giữa gửi và đánh dấu (DeliveryServiceTest), lần khởi động đầu của group (ADR 0014, Task 12).
set -Eeuo pipefail
cd "$(dirname "$0")/.."
GW=${GATEWAY:-http://localhost:8080}
KC=${KEYCLOAK_TOKEN_URL:-http://localhost:8180/realms/ticketpool/protocol/openid-connect/token}
MAILPIT=http://127.0.0.1:${MAILPIT_HOST_PORT:-18025}
EVENT=e0000000-0000-4000-8000-000000000001
COMPOSE="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml"
BOX=ticketpool-notification-1
START=$(date -u +%Y-%m-%dT%H:%M:%SZ)
LOGS=$(mktemp)
FAIL_MSG=""
CHECKS=0
RECREATED=0

fail() { FAIL_MSG=$1; exit 1; }
pass() { CHECKS=$((CHECKS + 1)); echo "PASS $1"; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }
clip() { printf '%s' "$1" | tr -d '\r\n' | cut -c1-200; }
json() { node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{let r="";try{const j=JSON.parse(s),a=process.argv.slice(2);r=String(eval(process.argv[1]))}catch(e){}process.stdout.write(r)})' "$@"; }
sql() { $COMPOSE exec -T postgres psql -U postgres -d notify -At -c "$1" | tr -d '\r'; }
call() {
  local out
  out=$(curl -s --connect-timeout 5 --max-time 30 -w '\n%{http_code}' "$@" 2>/dev/null) || true
  CODE=${out##*$'\n'}
  BODY=${out%$'\n'*}
}
expect() { [ "$CODE" = "$1" ] || fail "$2 answered $CODE, expected $1: $(clip "$BODY")"; }
poll() { # SECONDS COMMAND...
  local end=$((SECONDS + $1)); shift
  while ! "$@"; do [ "$SECONDS" -lt "$end" ] || return 1; sleep 0.5; done
}
token() {
  curl -s --connect-timeout 5 --max-time 20 -d "client_id=ticketpool-cli&grant_type=password&username=$1&password=$1-dev" "$KC" | json 'j.access_token||""'
}
collect_logs() { docker logs --since "$START" "$BOX" >> "$LOGS" 2>&1 || true; }
healthy() { [ "$(docker inspect -f '{{.State.Health.Status}}' "$BOX")" = healthy ]; }
recreate() { # the log of a container dies with it, so it is kept first
  collect_logs
  $COMPOSE --profile core up -d --no-deps --no-build --force-recreate notification > /dev/null 2>&1 || return 1
  poll 120 healthy
}
finish() {
  local code=$?
  trap - EXIT
  sql "delete from notification where owner = 'verify-5b'" > /dev/null 2>&1 || true
  if [ "$RECREATED" = 1 ]; then
    unset NOTIFICATION_DELIVERY_BACKOFF NOTIFICATION_MAIL_FAIL_MODE
    recreate || { echo "WARN notification was not restored: run docker compose up -d --no-deps notification"; code=1; }
  fi
  rm -f "$LOGS"
  if [ "$code" = 0 ]; then echo "OK $CHECKS checks"; else echo "FAIL ${FAIL_MSG:-unexpected error}"; fi
  exit "$code"
}
trap finish EXIT

produce() { # RECORD_KEY JSON
  printf '%s#%s\n' "$1" "$2" | $COMPOSE exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin/kafka-console-producer.sh \
    --bootstrap-server localhost:19092 --topic booking.events --property parse.key=true --property key.separator='#' > /dev/null
}
confirmed() { # BOOKING_ID OWNER EMAIL_JSON
  node -e 'const [id,owner,email]=process.argv.slice(1);console.log(JSON.stringify({messageId:crypto.randomUUID(),type:"BookingConfirmed",key:id,occurredAt:new Date().toISOString(),traceId:"verify-5b",payload:{bookingId:id,eventId:"'"$EVENT"'",owner,seats:["Z:9:9"],contactEmail:JSON.parse(email)}}))' "$1" "$2" "$3"
}
row() { sql "select state || ':' || attempts || ':' || coalesce(last_error, '-') || ':' || (contact_email is null) from notification where booking_id = '$1'"; }
row_is() { [ "$(row "$1")" = "$2" ]; }
sends() { docker logs --since "$START" "$BOX" 2>&1 | grep -c "ticket mail bookingId=$1 " || true; }
ticket() { call -H "Authorization: Bearer $1" "$GW/api/notifications/$2/ticket"; }
ticket_ready() { ticket "$ALICE" "$1"; [ "$CODE" = 200 ]; }
booking_ended() {
  call -H "Authorization: Bearer $ALICE" "$GW/api/bookings/$1"
  STATE=$(printf '%s' "$BODY" | json 'j.state')
  case "$STATE" in CONFIRMED | FAILED | EXPIRED | CANCELLED) return 0 ;; *) return 1 ;; esac
}
book() { # sells the last free seat; sets ID and SEAT
  call -H "Authorization: Bearer $ALICE" "$GW/api/inventory/events/$EVENT/seats"
  expect 200 "seat snapshot"
  SEAT=$(printf '%s' "$BODY" | json 'const f=[];for(const s of j.sections)for(const r of s.rows)for(let n=1;n<=r.seats.length;n++)if(r.seats[n-1]==="A")f.push(s.code+":"+r.label+":"+n);f.at(-1)||""')
  [ -n "$SEAT" ] || fail "no free seat: run scripts/demo-inventory.sh"
  call -X POST -H "Authorization: Bearer $ALICE" -H 'Content-Type: application/json' -H "Idempotency-Key: $(uuid)" \
    -d "{\"eventId\":\"$EVENT\",\"seats\":[\"$SEAT\"],\"paymentToken\":\"test_ok\"}" "$GW/api/bookings"
  expect 202 "POST booking"
  ID=$(printf '%s' "$BODY" | json 'j.id')
  poll 60 booking_ended "$ID" || fail "booking $ID did not end in 60 s"
  [ "$STATE" = CONFIRMED ] || fail "booking $ID ended as $STATE"
}

healthy || fail "$BOX is not healthy: start the core profile first"
ALICE=$(token alice); [ -n "$ALICE" ] || fail "no token for alice"
OLIVIA=$(token olivia); [ -n "$OLIVIA" ] || fail "no token for olivia"
SMTP=$(docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' "$BOX" | sed -n 's/^NOTIFICATION_MAIL_SMTP_HOST=//p')

[ -z "$SMTP" ] || export NOTIFICATION_MAIL_SMTP_HOST=$SMTP # a recreate must not switch mail off

NONE=$(uuid)
call "$GW/api/notifications/$NONE/ticket"; expect 401 "ticket without token"
ticket "$ALICE" "$NONE"; expect 404 "missing ticket"
MISSING=$BODY
[ "$(printf '%s' "$MISSING" | json 'j.code')" = TICKET_NOT_FOUND ] || fail "wrong code: $(clip "$MISSING")"
call -H "Authorization: Bearer $ALICE" -H 'Accept: text/html' "$GW/api/notifications/$NONE/ticket"; expect 406 "ticket as html"
pass "1 ticket endpoint: 401, 404 TICKET_NOT_FOUND, 406"

book
FIRST=$ID
poll 15 ticket_ready "$FIRST" || fail "no ticket for $FIRST after 15 s: $CODE"
WANT="TP-$(printf '%s' "$FIRST" | cut -c1-8 | tr a-f A-F) $SEAT"
[ "$(printf '%s' "$BODY" | json 'j.ticketCode+" "+j.seats.join(",")')" = "$WANT" ] || fail "ticket is not [$WANT]: $(clip "$BODY")"
poll 30 row_is "$FIRST" "SENT:1:-:true" || fail "mail row of $FIRST is [$(row "$FIRST")]"
[ "$(sends "$FIRST")" = 1 ] || fail "expected one send for $FIRST"
if [ -n "$SMTP" ]; then
  FOUND=$(curl -s --max-time 10 "$MAILPIT/api/v1/messages?limit=200" | json 'j.messages.filter(m=>m.Subject.includes(a[0])).length' "${WANT%% *}")
  [ "$FOUND" = 1 ] || fail "mailpit has [$FOUND] mails for this ticket"
  pass "2 booking $FIRST: ticket served, one mail in mailpit, address dropped"
else
  pass "2 booking $FIRST: ticket served, one mail logged (mailpit is off), address dropped"
fi

ticket "$OLIVIA" "$FIRST"; expect 404 "someone else's ticket"
[ "$BODY" = "$MISSING" ] || fail "someone else's ticket differs from a missing one: $(clip "$BODY")"
pass "3 someone else's ticket is the same 404 as none"

MARKER=$(uuid)
BEFORE=$(sql "select n::text from notification n where booking_id = '$FIRST'")
produce "$FIRST" "$(confirmed "$FIRST" verify-5b '"second@example.test"')"
produce "$FIRST" "$(confirmed "$MARKER" verify-5b null)"
poll 30 row_is "$MARKER" "NO_RECIPIENT:0:-:true" || fail "the marker record was not stored: [$(row "$MARKER")]"
[ "$(sql "select n::text from notification n where booking_id = '$FIRST'")" = "$BEFORE" ] || fail "a second message changed the row"
[ "$(sends "$FIRST")" = 1 ] || fail "a second message sent a second mail"
pass "4 a second BookingConfirmed for the same booking changes nothing"

RECREATED=1
export NOTIFICATION_DELIVERY_BACKOFF=1s,1s,1s,1s,1s
recreate || fail "notification did not come back with the short backoff"
BAD=$(uuid)
produce "$BAD" "$(confirmed "$BAD" verify-5b '"someone@fail.example.test"')"
poll 60 row_is "$BAD" "FAILED:6:INJECTED:true" || fail "failing recipient ended as [$(row "$BAD")]"
pass "5 a recipient that always fails: six attempts, FAILED, address dropped"

export NOTIFICATION_MAIL_FAIL_MODE=ALWAYS
recreate || fail "notification did not come back with fail-mode ALWAYS"
ALICE=$(token alice)
book
poll 60 row_is "$ID" "FAILED:6:INJECTED:true" || fail "mail row of $ID is [$(row "$ID")]"
booking_ended "$ID"
[ "$STATE" = CONFIRMED ] || fail "booking $ID is $STATE after its mail failed"
ticket "$ALICE" "$ID"; expect 200 "ticket of a booking whose mail failed"
pass "6 mail down: booking $ID stays CONFIRMED and its ticket is readable"

collect_logs
[ -s "$LOGS" ] || fail "no log collected"
! grep -qE '[A-Za-z0-9._%+-]+@([a-z0-9-]+\.)+[a-z]+' "$LOGS" || fail "the log contains an address"
! grep -qE 'eyJ|Bearer ' "$LOGS" || fail "the log contains a token"
LONGEST=$(awk '{ if (length($0) > m) m = length($0) } END { print m + 0 }' "$LOGS")
[ "$LONGEST" -lt 2000 ] || fail "longest log line: $LONGEST"
pass "7 log: no address, no token, longest line $LONGEST"
```

- [ ] **Step 2: Run it twice, default configuration.** `bash -n scripts/verify-phase5b.sh && time bash scripts/verify-phase5b.sh; echo "exit=$?"`. Expected: 7 PASS, `OK 7 checks`, `exit=0`, both times. Afterwards `docker inspect -f '{{range .Config.Env}}{{println .}}{{end}}' ticketpool-notification-1 | grep -c '^NOTIFICATION_MAIL_FAIL_MODE=NONE$'` prints 1.
- [ ] **Step 3: Run it once with mailpit** (this also proves that user 65534 can store a mail)

```bash
export NOTIFICATION_MAIL_SMTP_HOST=mailpit
$COMPOSE --profile core --profile mail up -d --no-deps mailpit notification
bash scripts/verify-phase5b.sh; echo "exit=$?"
unset NOTIFICATION_MAIL_SMTP_HOST
$COMPOSE --profile core up -d --no-deps notification && $COMPOSE --profile mail rm -sf mailpit
```

(`COMPOSE` as in Task 12.) Expected: check 2 says "one mail in mailpit". Take one screenshot of the mail in the UI (`http://127.0.0.1:18025`), under 200 KB, as `docs/evidence/phase5b-mail.png`; the demo address in it ends in `example.test`, otherwise crop it out.
- [ ] **Step 4: Teeth.** Run with `NOTIFICATION_MAIL_FAIL_MODE=ALWAYS` exported and the container recreated: check 2 FAILs with the row it found, exit 1. Stop `ticketpool-notification-1` and run: FAIL "is not healthy", exit 1. Restore both.
- [ ] **Step 5: Older scripts still pass:** `bash scripts/verify-phase4b.sh` and `bash scripts/verify-phase5a.sh`, exit 0.
- [ ] **Step 6: Commit**

```bash
graphify update . && git add scripts/verify-phase5b.sh docs/evidence/phase5b-mail.png docs/adr/0014-phase5b-deviations.md graphify-out
git commit -m "test(phase5b): verify tickets and mail failures on the real stack" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 15: Documents and the final gate

**Files:**
- Create: `docs/architecture/phase-5b-notification.md`
- Modify: `README.md`, `docs/architecture/README.md`, `docs/runbooks/resource-baseline.md`, `docs/adr/0014-phase5b-deviations.md`

- [ ] **Step 1: Run the final gate** and paste counts, times and exit codes into ADR 0014

```bash
bash /tmp/tp-4b2/bg.sh final5b test &     # whole reactor, about 11 minutes in phase 5a; poll /tmp/tp-4b2/final5b.done
bash scripts/check-dockerfile-modules.sh; echo "exit=$?"
(cd web && npm run typecheck && npm run lint && npm test && npm run build && npx playwright test)
bash scripts/verify-phase4b.sh && bash scripts/verify-phase5a.sh && bash scripts/verify-phase5b.sh
docker run --rm -v /var/run/docker.sock:/var/run/docker.sock ghcr.io/aquasecurity/trivy:0.77.0 image --severity CRITICAL,HIGH --exit-code 1 --ignore-unfixed "$(docker inspect -f '{{.Config.Image}}' ticketpool-notification-1)"
git status --short pacts
```

Expected: BUILD SUCCESS (messaging 62, gateway 15, event-catalog 36, seat-inventory 114, payment 97, booking 563, realtime 240, notification 102); web and Playwright (14) green; three scripts exit 0; Trivy exit 0; no pact change.

- [ ] **Step 2: Write `docs/architecture/phase-5b-notification.md`** in Vietnamese, with the section order of `phase-5a-realtime.md`:
  1. what the customer sees (mail and "Xem vé"), with `docs/evidence/phase5b-ticket.png`;
  2. a Mermaid `stateDiagram-v2` of PENDING, SENT, FAILED, NO_RECIPIENT with the six attempts and delays;
  3. a Mermaid `sequenceDiagram`: Kafka record, transaction 1 (inbox and row), claim, send, mark, with the crash point between send and mark drawn;
  4. why: the lease instead of a lock held during SMTP, no outbox and no DLT (V3), the same 404 for everybody else's ticket, the ticket independent of the mail;
  5. where the address lives and when it goes, with the table of Task 9;
  6. evidence: counts, script output, memory samples of Task 12, each labelled measured or inferred;
  7. honest limits: at-least-once; bookings before the group's first start get no mail and no ticket (the page says "Chưa lấy được vé" for them); group offsets expire after 7 days without a member; a permanent rejection is retried; no TLS or SMTP login; a FAILED mail is not sent again by hand; one instance run, two only in a test; retention of rows is undefined;
  8. the map from question to file.
- [ ] **Step 3: README.** Add the CI badge after realtime's; split the status row into `| 5b | notification: ticket by e-mail with retries and a lease, ticket on the booking page | done |` and `| 5c-7 | waiting room and rate limit, observability, k6, Kubernetes | planned |`; add `gw -- /api/notifications/** --> nt[notification]` and `kafka -- booking.events --> nt` to the diagram using the node names there; add a section "Ticket by e-mail" (what changes for the customer, the three decisions, evidence, limits); add the command line `bash scripts/verify-phase5b.sh  # notification: ticket, one mail, duplicates, mail failure (sells two seats, recreates the notification container)` and the two mailpit commands of Task 14; update the test totals from Step 1; in the Vietnamese part move notification from "Chưa có" to "Hiện có".
- [ ] **Step 4: Other documents.** `docs/architecture/README.md`: page row, diagram "Hệ thống sau giai đoạn 5b", the row "Sự kiện booking thành vé và thư" with its files, port 8086. `docs/runbooks/resource-baseline.md`: a section "notification (phase 5b)" with every sample and the mailpit figures (36 813 742 bytes, 7.0 MiB idle, two samples). ADR 0014: finish V1 to V7, "Known limits", "Not verified"; status "accepted after the review rounds".
- [ ] **Step 5: Check the documents.** Every relative link opens (`grep -o '](\([^)h][^)]*\))' <file>` and `ls` each); no address other than `example.test`: `git diff origin/main --unified=0 | grep -E '^\+' | grep -oE '[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[a-z]+' | sort | uniq -c` shows only `example.test` addresses and the noreply trailer.
- [ ] **Step 6: Commit**

```bash
graphify update . && git add README.md docs graphify-out
git commit -m "docs(phase5b): describe notification, its evidence and its limits" -m "Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

---

### Task 16: Review gates before the merge

**Files:** Modify: `docs/adr/0014-phase5b-deviations.md` and whatever a proven finding needs

- [ ] **Step 1: Adversarial review.** Two fresh reviewers with this plan, ADR 0012 section 4, ADR 0014 and `git diff origin/main...HEAD`. They report and do not edit; **a finding counts only with a run that shows it** (failing test, script, output). Surfaces:

| # | Surface | Try |
|---|---|---|
| A1 | Mail header injection | CR, LF, NUL, folded lines, commas, encoded words in `contactEmail`; seats with CR/LF; what `FakeSmtpServer` really receives |
| A2 | Ticket IDOR | another customer, organizer, token without `sub`, `owner` equal to the string "null", differences between the 404s in headers and time |
| A3 | Replay and duplicates | same messageId on another partition, new messageId for the same booking, two instances storing the same booking at the same moment |
| A4 | Poison records | deep JSON, 200 KB seat list, huge numbers, wrong types in every field, a lone surrogate in `owner` (does Postgres refuse it, and is it then skipped or retried for ever?) |
| A5 | Mail failure storm | 500 PENDING rows and a silent SMTP server: does the consumer still store, does the ticket still answer, how long is the job busy |
| A6 | Address in logs, metrics, errors | `logging.level.root=DEBUG` in a test, the Kafka client's own logs, thread names, heap of `toString()` calls |
| A7 | Two instances | kill one between send and mark; clock differences; a lease shorter than a slow drip-feeding server (the read timeout is per read) |
| A8 | First start and restart | no committed offset, topic missing at the start, a rebalance during the first poll |
| B1 | Web | double click, unmount during polling, token refresh during the 30 s, several live regions |
| B2 | Script | Ctrl-C in check 5 or 6: is the container restored? |

- [ ] **Step 2: Fix proven findings,** each with a red test first and its own commit; run the affected module again. A finding without a run goes to "Not verified".
- [ ] **Step 3: Record** every round in ADR 0014 "Review rounds": finding, proof, fix or reason for not fixing, commit.
- [ ] **Step 4: Final state.** `git status --short` is empty; Step 1 of Task 15 again for every module touched since; `git log --format='%an %s' origin/main..HEAD | cut -c1-120` shows the usual author and one topic per commit. Opening and merging the PR belongs to the controller.
