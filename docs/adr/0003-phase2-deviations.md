# ADR 0003: Phase 2 deviations from the plan

## Task 3: surefire JVM timezone

The host JVM default timezone is `Asia/Saigon`. The `postgres:17` Testcontainers image rejects it at connect time
(`FATAL: invalid value for parameter "TimeZone": "Asia/Saigon"`), so every Spring context failed to start.
Fix: `<argLine>-Duser.timezone=UTC</argLine>` property in the root pom.xml (applies to every service; moved up from services/event-catalog/pom.xml).
Production containers already run in UTC.

## Task 4: compiler -parameters

The parent pom does not use spring-boot-starter-parent, so javac does not emit parameter names and
`@PathVariable UUID id` / `@RequestParam int page` fail with 500 ("parameter name information not available").
Fix: `<maven.compiler.parameters>true</maven.compiler.parameters>` property in the root pom.xml (moved up from services/event-catalog/pom.xml).

## Task 4: FACTOR_BEARER authority

Spring Security 7 adds `FACTOR_BEARER` (FactorGrantedAuthority) to bearer-authenticated JWT authentications. The plan's
`RealmRoleConverterTest` asserted the full authority set; it now filters to `ROLE_*` authorities (the converter itself is as in the plan).

## Checked "unverified" items (no change needed)

- `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` (spring-boot-starter-webmvc-test 4.2.1) compiled and worked as in the plan.
- Boot 4.2.1 / Testcontainers 2.0.5 imports used by the Task 3 tests (`org.testcontainers.postgresql.PostgreSQLContainer`,
  `org.springframework.boot.testcontainers.service.connection.ServiceConnection`) compiled as written.
