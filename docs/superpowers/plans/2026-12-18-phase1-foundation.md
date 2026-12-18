# TicketPool Giai đoạn 1 – Khung dự án, Compose, Keycloak, Gateway, CI Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** Có monorepo chạy được: Compose profile core (Postgres, Redis, Kafka, Keycloak), service gateway kiểm JWT, CI cho gateway, và một lệnh verify chạy end-to-end.

**Architecture:** Mỗi service là một module Maven độc lập dưới services/, kế thừa một parent POM gốc chỉ khai báo phiên bản (BOM). Gateway là Spring Cloud Gateway (WebFlux) làm OAuth2 resource server với Keycloak. Hạ tầng dev chạy bằng Docker Compose; realm Keycloak nạp từ file JSON trong repo.

**Tech Stack:** Java 25, Spring Boot 4.2.1, Spring Cloud 2026.0.1, Maven, Docker Compose, Keycloak, Postgres, Redis, Kafka (KRaft), ArchUnit 1.5.1, GitHub Actions.

**Phiên bản đã kiểm trên Maven Central (2026-12-18):** Boot 4.2.1, Spring Cloud 2026.0.1, Testcontainers 2.0.5, ArchUnit 1.5.1, jOOQ 3.21.10. **Chưa kiểm:** Spring Cloud 2026.0.x có tương thích Boot 4.2.x hay không. Task 4 Step 5 là cổng kiểm; nếu context không lên thì dò bảng release train của Spring Cloud và hạ Boot về bản được hỗ trợ.

---

## File structure

- pom.xml – parent: dependencyManagement, plugin versions, Java 25.
- .gitignore, .editorconfig, .env.example
- deploy/compose/compose.yaml – hạ tầng, profile core.
- deploy/compose/postgres/init.sql – tạo DB + user riêng mỗi service.
- deploy/compose/keycloak/ticketpool-realm.json – realm, client, role, user mẫu.
- services/gateway/ – pom, GatewayApplication, SecurityConfig, test, Dockerfile.
- scripts/verify-phase1.sh – verify tái lập được.
- .github/workflows/gateway.yml

---

### Task 0: Cài JDK 25 (thủ công, một lần)

- [ ] **Step 1:** winget install EclipseAdoptium.Temurin.25.JDK, mở terminal mới.
- [ ] **Step 2:** java -version. Expected: openjdk version "25.x". Nếu vẫn ra 21, đặt JAVA_HOME về thư mục JDK 25 và đặt lên đầu PATH.
- [ ] **Step 3:** mvn -v. Expected: dòng "Java version: 25".

### Task 1: Parent POM và file gốc

**Files:** Create pom.xml, .gitignore, .editorconfig, .env.example

- [ ] **Step 1: Tạo pom.xml**

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
  <modelVersion>4.0.0</modelVersion>
  <groupId>dev.ticketpool</groupId>
  <artifactId>ticketpool-parent</artifactId>
  <version>0.1.0-SNAPSHOT</version>
  <packaging>pom</packaging>

  <properties>
    <java.version>25</java.version>
    <maven.compiler.release>25</maven.compiler.release>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    <spring-boot.version>4.2.1</spring-boot.version>
    <spring-cloud.version>2026.0.1</spring-cloud.version>
    <archunit.version>1.5.1</archunit.version>
  </properties>

  <modules>
    <module>services/gateway</module>
  </modules>

  <dependencyManagement>
    <dependencies>
      <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-dependencies</artifactId>
        <version>${spring-boot.version}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
      <dependency>
        <groupId>org.springframework.cloud</groupId>
        <artifactId>spring-cloud-dependencies</artifactId>
        <version>${spring-cloud.version}</version>
        <type>pom</type>
        <scope>import</scope>
      </dependency>
      <dependency>
        <groupId>com.tngtech.archunit</groupId>
        <artifactId>archunit-junit5</artifactId>
        <version>${archunit.version}</version>
        <scope>test</scope>
      </dependency>
    </dependencies>
  </dependencyManagement>

  <build>
    <pluginManagement>
      <plugins>
        <plugin>
          <groupId>org.springframework.boot</groupId>
          <artifactId>spring-boot-maven-plugin</artifactId>
          <version>${spring-boot.version}</version>
        </plugin>
      </plugins>
    </pluginManagement>
  </build>
</project>
```

- [ ] **Step 2: Tạo .gitignore**

```
target/
.env
*.iml
.idea/
.vscode/
node_modules/
```

- [ ] **Step 3: Tạo .env.example (giá trị giả)**

```
POSTGRES_PASSWORD=change-me-local-only
KEYCLOAK_ADMIN=admin
KEYCLOAK_ADMIN_PASSWORD=change-me-local-only
```

- [ ] **Step 4: Tạo .editorconfig**

```
root = true
[*]
charset = utf-8
end_of_line = lf
indent_style = space
indent_size = 2
insert_final_newline = true
[*.java]
indent_size = 4
```

- [ ] **Step 5: Commit**

```bash
git add pom.xml .gitignore .editorconfig .env.example
git commit -m "build: add parent pom and repo base files"
```

(Module services/gateway chưa tồn tại tới Task 4; chưa chạy mvn ở gốc trước đó.)

### Task 2: Compose hạ tầng profile core

**Files:** Create deploy/compose/compose.yaml, deploy/compose/postgres/init.sql

- [ ] **Step 1: Tạo deploy/compose/postgres/init.sql** (mật khẩu chỉ cho dev local)

```sql
CREATE USER catalog   WITH PASSWORD 'catalog-dev';
CREATE USER inventory WITH PASSWORD 'inventory-dev';
CREATE USER booking   WITH PASSWORD 'booking-dev';
CREATE USER payment   WITH PASSWORD 'payment-dev';
CREATE USER notify    WITH PASSWORD 'notify-dev';
CREATE USER keycloak  WITH PASSWORD 'keycloak-dev';
CREATE DATABASE catalog   OWNER catalog;
CREATE DATABASE inventory OWNER inventory;
CREATE DATABASE booking   OWNER booking;
CREATE DATABASE payment   OWNER payment;
CREATE DATABASE notify    OWNER notify;
CREATE DATABASE keycloak  OWNER keycloak;
```

- [ ] **Step 2: Tạo deploy/compose/compose.yaml** (Keycloak đã gồm KC_HOSTNAME để issuer cố định là localhost:8180; xem Task 7)

```yaml
name: ticketpool
services:
  postgres:
    image: postgres:17
    profiles: [core, full]
    environment:
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:?copy .env.example to .env}
    volumes:
      - ./postgres/init.sql:/docker-entrypoint-initdb.d/init.sql:ro
      - pgdata:/var/lib/postgresql/data
    ports: ["5432:5432"]
    mem_limit: 384m
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U postgres"]
      interval: 5s
      retries: 10

  redis:
    image: redis:7
    profiles: [core, full]
    ports: ["6379:6379"]
    mem_limit: 128m
    healthcheck:
      test: ["CMD", "redis-cli", "ping"]
      interval: 5s
      retries: 10

  kafka:
    image: apache/kafka:3.9.0
    profiles: [core, full]
    environment:
      KAFKA_NODE_ID: 1
      KAFKA_PROCESS_ROLES: broker,controller
      KAFKA_LISTENERS: PLAINTEXT://:9092,CONTROLLER://:9093
      KAFKA_ADVERTISED_LISTENERS: PLAINTEXT://localhost:9092
      KAFKA_CONTROLLER_LISTENER_NAMES: CONTROLLER
      KAFKA_LISTENER_SECURITY_PROTOCOL_MAP: CONTROLLER:PLAINTEXT,PLAINTEXT:PLAINTEXT
      KAFKA_CONTROLLER_QUORUM_VOTERS: 1@localhost:9093
      KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_REPLICATION_FACTOR: 1
      KAFKA_TRANSACTION_STATE_LOG_MIN_ISR: 1
      KAFKA_HEAP_OPTS: -Xms256m -Xmx512m
    ports: ["9092:9092"]
    mem_limit: 768m
    healthcheck:
      test: ["CMD-SHELL", "/opt/kafka/bin/kafka-broker-api-versions.sh --bootstrap-server localhost:9092 >/dev/null 2>&1"]
      interval: 10s
      retries: 10

  keycloak:
    image: quay.io/keycloak/keycloak:26.0
    profiles: [core, full]
    command: ["start-dev", "--import-realm"]
    environment:
      KC_BOOTSTRAP_ADMIN_USERNAME: ${KEYCLOAK_ADMIN:?}
      KC_BOOTSTRAP_ADMIN_PASSWORD: ${KEYCLOAK_ADMIN_PASSWORD:?}
      KC_DB: postgres
      KC_DB_URL: jdbc:postgresql://postgres:5432/keycloak
      KC_DB_USERNAME: keycloak
      KC_DB_PASSWORD: keycloak-dev
      KC_HEALTH_ENABLED: "true"
      KC_HOSTNAME: http://localhost:8180
      KC_HOSTNAME_BACKCHANNEL_DYNAMIC: "true"
    volumes:
      - ./keycloak/ticketpool-realm.json:/opt/keycloak/data/import/ticketpool-realm.json:ro
    depends_on:
      postgres: { condition: service_healthy }
    ports: ["8180:8080"]
    mem_limit: 900m

volumes:
  pgdata:
```

- [ ] **Step 3: Chạy hạ tầng (không Keycloak)**

```bash
cp .env.example .env
docker compose -f deploy/compose/compose.yaml --profile core up -d postgres redis kafka
docker compose -f deploy/compose/compose.yaml ps
```
Expected: ba container healthy.

- [ ] **Step 4: Commit** git add deploy/compose && git commit -m "build(compose): add core infrastructure profile"

### Task 3: Realm Keycloak

**Files:** Create deploy/compose/keycloak/ticketpool-realm.json

- [ ] **Step 1: Tạo realm** (client SPA public dùng PKCE, ba role, user mẫu mật khẩu dev)

```json
{
  "realm": "ticketpool",
  "enabled": true,
  "registrationAllowed": false,
  "roles": { "realm": [ {"name": "customer"}, {"name": "organizer"}, {"name": "admin"} ] },
  "clients": [
    {
      "clientId": "ticketpool-web",
      "publicClient": true,
      "standardFlowEnabled": true,
      "directAccessGrantsEnabled": true,
      "redirectUris": ["http://localhost:5173/*"],
      "webOrigins": ["http://localhost:5173"],
      "attributes": { "pkce.code.challenge.method": "S256" }
    }
  ],
  "users": [
    {
      "username": "alice", "enabled": true, "email": "alice@example.test",
      "credentials": [ {"type": "password", "value": "alice-dev", "temporary": false} ],
      "realmRoles": ["customer"]
    },
    {
      "username": "olivia", "enabled": true, "email": "olivia@example.test",
      "credentials": [ {"type": "password", "value": "olivia-dev", "temporary": false} ],
      "realmRoles": ["organizer"]
    }
  ]
}
```

directAccessGrantsEnabled chỉ để script verify lấy token; tắt khi làm UI thật (giai đoạn 2).

- [ ] **Step 2: Bật Keycloak và lấy token**

```bash
docker compose -f deploy/compose/compose.yaml --profile core up -d keycloak
curl -s -d "client_id=ticketpool-web&grant_type=password&username=alice&password=alice-dev" \
  http://localhost:8180/realms/ticketpool/protocol/openid-connect/token | head -c 120
```
Expected: JSON bắt đầu bằng {"access_token":". (Keycloak cần 30-60 giây để lên.)

- [ ] **Step 3: Commit** git add deploy/compose/keycloak && git commit -m "build(keycloak): import ticketpool realm"

### Task 4: Service gateway (TDD)

**Files:** Create services/gateway/pom.xml, src/main/java/dev/ticketpool/gateway/GatewayApplication.java, SecurityConfig.java, src/main/resources/application.yaml, src/test/java/dev/ticketpool/gateway/SecurityTest.java

- [ ] **Step 1: Tạo services/gateway/pom.xml**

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
  <artifactId>gateway</artifactId>

  <dependencies>
    <dependency>
      <groupId>org.springframework.cloud</groupId>
      <artifactId>spring-cloud-starter-gateway-server-webflux</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-actuator</artifactId>
    </dependency>
    <dependency>
      <groupId>org.springframework.boot</groupId>
      <artifactId>spring-boot-starter-webflux-test</artifactId>
      <scope>test</scope>
    </dependency>
    <dependency>
      <groupId>org.springframework.security</groupId>
      <artifactId>spring-security-test</artifactId>
      <scope>test</scope>
    </dependency>
    <dependency>
      <groupId>com.tngtech.archunit</groupId>
      <artifactId>archunit-junit5</artifactId>
      <scope>test</scope>
    </dependency>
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

- [ ] **Step 2: Viết test fail trước** SecurityTest.java

```java
package dev.ticketpool.gateway;

import static org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers.mockJwt;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.test.web.reactive.server.SecurityMockServerConfigurers;
import org.springframework.test.web.reactive.server.WebTestClient;

@SpringBootTest(properties = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:1/jwks")
class SecurityTest {

  @Autowired ApplicationContext context;

  private WebTestClient client() {
    return WebTestClient.bindToApplicationContext(context)
        .apply(SecurityMockServerConfigurers.springSecurity())
        .configureClient().build();
  }

  @Test
  void healthIsPublic() {
    client().get().uri("/actuator/health").exchange().expectStatus().isOk();
  }

  @Test
  void apiWithoutTokenIsUnauthorized() {
    client().get().uri("/api/events").exchange().expectStatus().isUnauthorized();
  }

  @Test
  void apiWithValidJwtPassesSecurity() {
    client().mutateWith(mockJwt()).get().uri("/api/events").exchange().expectStatus().isNotFound();
  }
}
```

Chưa có route /api/** nên qua được bảo mật nghĩa là 404, không phải 401/403.

- [ ] **Step 3: Chạy test, xác nhận fail**

```bash
mvn -q -pl services/gateway test
```
Expected: ERROR do chưa có GatewayApplication (không tìm thấy @SpringBootConfiguration).

- [ ] **Step 4: Cài đặt tối thiểu**

GatewayApplication.java:
```java
package dev.ticketpool.gateway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GatewayApplication {
  public static void main(String[] args) {
    SpringApplication.run(GatewayApplication.class, args);
  }
}
```

SecurityConfig.java:
```java
package dev.ticketpool.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

@Configuration
@EnableWebFluxSecurity
class SecurityConfig {

  @Bean
  SecurityWebFilterChain chain(ServerHttpSecurity http) {
    return http
        .csrf(ServerHttpSecurity.CsrfSpec::disable)
        .authorizeExchange(x -> x
            .pathMatchers("/actuator/health/**").permitAll()
            .anyExchange().authenticated())
        .oauth2ResourceServer(o -> o.jwt(j -> {}))
        .build();
  }
}
```

application.yaml (issuer để trống mặc định; chỉ jwk-set-uri được dùng, nên gateway không phụ thuộc Keycloak lúc khởi động):
```yaml
server:
  port: 8080
spring:
  application:
    name: gateway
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
        include: health,prometheus
  endpoint:
    health:
      probes:
        enabled: true
```

Khi có cả issuer-uri và jwk-set-uri, Spring dùng jwk-set-uri để lấy khóa (không gọi discovery lúc khởi động) và dùng issuer-uri để kiểm claim iss.

- [ ] **Step 5: Chạy lại test (cổng kiểm tương thích Boot 4.2.1 + Spring Cloud 2026.0.1)**

```bash
mvn -q -pl services/gateway test
```
Expected: Tests run: 3, Failures: 0. Nếu lỗi do bản Spring Cloud không khớp Boot, tên starter, hoặc import test, sửa theo stacktrace và ghi quyết định vào docs/adr/0001-versions.md.

- [ ] **Step 6: Commit** git add services/gateway && git commit -m "feat(gateway): secure routes with JWT resource server"

### Task 5: ArchUnit ép ranh giới service

**Files:** Create services/gateway/src/test/java/dev/ticketpool/gateway/ArchitectureTest.java

- [ ] **Step 1: Viết test**

```java
package dev.ticketpool.gateway;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.gateway", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.gateway..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.catalog..", "dev.ticketpool.inventory..",
          "dev.ticketpool.booking..", "dev.ticketpool.payment..",
          "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");
}
```

- [ ] **Step 2:** mvn -q -pl services/gateway test. Expected: PASS. Rồi thêm tạm một class trong gateway import dev.ticketpool.booking.X để thấy test fail, sau đó gỡ ra (chứng minh test có răng). Nếu không thể import vì package không tồn tại, bỏ qua bước thử ngược và ghi rõ là chưa chứng minh được.
- [ ] **Step 3: Commit** git add services/gateway && git commit -m "test(gateway): enforce service boundaries with ArchUnit"

### Task 6: Dockerfile cho gateway

**Files:** Create services/gateway/Dockerfile

- [ ] **Step 1: Tạo Dockerfile nhiều tầng, user không phải root**

```dockerfile
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY services/gateway services/gateway
RUN mvn -q -B -pl services/gateway -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN useradd --system --uid 10001 app
USER app
WORKDIR /app
COPY --from=build /src/services/gateway/target/gateway-*.jar app.jar
ENV JAVA_OPTS="-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=75"
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
```

(Chưa tối ưu cache dependency; làm sau khi có nhiều service.)

- [ ] **Step 2:** docker build -f services/gateway/Dockerfile -t ticketpool/gateway:dev . Expected: build thành công.
- [ ] **Step 3: Commit** git add services/gateway/Dockerfile && git commit -m "build(gateway): add multi-stage Dockerfile"

### Task 7: Thêm gateway vào Compose

**Files:** Modify deploy/compose/compose.yaml

- [ ] **Step 1:** thêm service vào services:

```yaml
  gateway:
    build:
      context: ../..
      dockerfile: services/gateway/Dockerfile
    profiles: [core, full]
    environment:
      KEYCLOAK_ISSUER: http://localhost:8180/realms/ticketpool
      KEYCLOAK_JWKS: http://keycloak:8080/realms/ticketpool/protocol/openid-connect/certs
      JAVA_OPTS: -XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx256m
    depends_on:
      keycloak: { condition: service_started }
    ports: ["8080:8080"]
    mem_limit: 384m
```

Lý do: token lấy qua localhost:8180 mang iss là http://localhost:8180/realms/ticketpool, nên gateway phải kiểm iss đúng giá trị đó, còn khóa công khai lấy qua mạng nội bộ keycloak:8080. KC_HOSTNAME ở Task 2 giữ issuer cố định.

- [ ] **Step 2: Commit** git commit -am "build(compose): run gateway in core profile"

### Task 8: Script verify end-to-end

**Files:** Create scripts/verify-phase1.sh

- [ ] **Step 1: Tạo script**

```bash
#!/usr/bin/env bash
set -euo pipefail
GW=http://localhost:8080
KC=http://localhost:8180/realms/ticketpool/protocol/openid-connect/token

code() { curl -s -o /dev/null -w '%{http_code}' "$@"; }

[ "$(code $GW/actuator/health)" = 200 ] || { echo "FAIL health"; exit 1; }
[ "$(code $GW/api/events)" = 401 ] || { echo "FAIL anonymous should be 401"; exit 1; }

TOKEN=$(curl -s -d "client_id=ticketpool-web&grant_type=password&username=alice&password=alice-dev" $KC \
  | sed -E 's/.*"access_token":"([^"]+)".*/\1/')
[ "$(code -H "Authorization: Bearer $TOKEN" $GW/api/events)" = 404 ] || { echo "FAIL token should pass security (404)"; exit 1; }
echo "PASS phase 1"
```

- [ ] **Step 2: Chạy toàn bộ**

```bash
docker compose -f deploy/compose/compose.yaml --profile core up -d --build
sleep 60 && bash scripts/verify-phase1.sh
```
Expected: PASS phase 1.

- [ ] **Step 3: Đo tài nguyên (measured):** docker stats --no-stream, ghi tổng RAM vào docs/runbooks/resource-baseline.md để đối chiếu ngân sách trong spec mục 10.
- [ ] **Step 4: Commit** git add scripts docs/runbooks && git commit -m "test: add phase 1 end-to-end verify script"

### Task 9: CI cho gateway

**Files:** Create .github/workflows/gateway.yml

- [ ] **Step 1: Tạo workflow (chỉ chạy khi thư mục liên quan đổi)**

```yaml
name: gateway
on:
  push:
    branches: [main]
    paths: ['services/gateway/**', 'pom.xml', '.github/workflows/gateway.yml']
  pull_request:
    paths: ['services/gateway/**', 'pom.xml', '.github/workflows/gateway.yml']
permissions:
  contents: read
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v4
      - uses: actions/setup-java@v4
        with: { distribution: temurin, java-version: '25', cache: maven }
      - run: mvn -B -pl services/gateway -am verify
      - uses: gitleaks/gitleaks-action@v2
        env: { GITHUB_TOKEN: '${{ secrets.GITHUB_TOKEN }}' }
      - run: docker build -f services/gateway/Dockerfile -t ticketpool/gateway:ci .
      - uses: aquasecurity/trivy-action@0.28.0
        with: { image-ref: 'ticketpool/gateway:ci', severity: 'CRITICAL,HIGH', exit-code: '1', ignore-unfixed: true }
```

- [ ] **Step 2: Kiểm cú pháp:** docker run --rm -v "$PWD":/repo -w /repo rhysd/actionlint:latest. Expected: không lỗi. CI thật chỉ chạy được sau khi push lên GitHub: **chưa kiểm chứng**.
- [ ] **Step 3: Commit** git add .github && git commit -m "ci(gateway): build, scan and image check"

---

## Self-review

- **Spec mục 12, giai đoạn 1** (khung, Compose, CI, Keycloak, gateway): Task 1, 2, 3, 4, 7, 9. Ranh giới service bằng ArchUnit (mục 3): Task 5. Dockerfile non-root + cờ JVM (mục 9, 2): Task 6. Secret không trong repo, gitleaks/Trivy (mục 6): Task 1, 9. Ngân sách RAM (mục 10): Task 8 Step 3.
- **Cố ý chưa làm:** rate limit và kiểm token hàng chờ ở gateway (cần Redis và waiting-room, giai đoạn 5), SBOM, ECR/EKS (giai đoạn 7), Pact (từ giai đoạn 2). Spec liệt rate limit cho gateway; nếu muốn sớm, thêm Task 10 dùng RequestRateLimiter với Redis.
- **Rủi ro chưa kiểm:** tương thích Spring Cloud 2026.0.1 với Boot 4.2.1; tên artifact spring-boot-starter-webflux-test; tag image Keycloak/Kafka; CI GitHub chưa chạy thật.
