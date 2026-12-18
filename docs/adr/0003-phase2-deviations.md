# ADR 0003: Phase 2 deviations from the plan

## Task 3: surefire JVM timezone

The host JVM default timezone is `Asia/Saigon`. The `postgres:17` Testcontainers image rejects it at connect time
(`FATAL: invalid value for parameter "TimeZone": "Asia/Saigon"`), so every Spring context failed to start.
Fix: `<argLine>-Duser.timezone=UTC</argLine>` on maven-surefire-plugin in services/event-catalog/pom.xml.
Production containers already run in UTC.

## Checked "unverified" items (no change needed)

- Boot 4.2.1 / Testcontainers 2.0.5 imports used by the Task 3 tests (`org.testcontainers.postgresql.PostgreSQLContainer`,
  `org.springframework.boot.testcontainers.service.connection.ServiceConnection`) compiled as written.
