# Giai đoạn 4b-1 – payment service Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (- [ ]) syntax for tracking.

**Goal:** dựng service mới `payment` (cổng 8083, DB `payment`) nhận lệnh `ChargePayment` và `RefundPayment` qua Kafka và trả lời **đúng một lần** (`PaymentSucceeded`, `PaymentFailed`, `PaymentRefunded`, `RefundFailed`), idempotent theo `bookingId`, với kết quả quyết định bởi `paymentToken` (`test_ok`, `test_declined`, `test_slow`, `test_refund_fails`, `test_random`) và hoàn tất bất đồng bộ cho `test_slow`; đồng thời nâng bộ xử lý lỗi Kafka (retry rồi DLT) từ seat-inventory lên `libs/messaging` để booking (4b-2) dùng lại.

**Architecture:** theo đúng ADR 0006 (hợp đồng thông điệp) và ADR 0008 (thiết kế 4b), **không có booking trong kế hoạch này**. Handler của payment chạy MỘT transaction: inbox, `PaymentService` (trả về giá trị `PaymentOutcome` kín, không ném lỗi nghiệp vụ), rồi `PaymentReplyPublisher` ghi outbox. Dòng `payment` là nguồn sự thật; một dòng `PENDING` (`test_slow`) được `PaymentCompleter` hoàn tất theo đồng hồ Postgres và trả lời cũng qua outbox. Service không có JWT: chỉ `/actuator/health` mở, mọi đường khác bị từ chối.

**Tech Stack:** Java 25, Spring Boot 4.2.1, spring-kafka 4.2.1 / kafka-clients 4.4.0, Jackson 3 (`tools.jackson`), jOOQ 3.21.10 (sinh mã từ migration bằng `DDLDatabase`), Flyway 12, Postgres 17, Kafka `apache/kafka:3.9.1` (không auto-create topic), Testcontainers 2.0.5, ArchUnit 1.5.1, Maven 3.9.9.

**Điều kiện đầu vào:** nhánh `feat/phase4b1-payment` (HEAD ban đầu `1ab501c`, cây sạch), ADR 0006, 0007, 0008 đã có trong `docs/adr/`. Kế hoạch này **không** gồm review đối kháng (người điều phối làm sau) và **không** gồm booking, UI, pact của message.

---

## Đọc trước khi làm

- **Ngôn ngữ:** văn xuôi tiếng Việt, định danh/code/lệnh tiếng Anh, như kế hoạch 4a. Code Java thụt 2 dấu cách cho thành viên lớp, 4 cho thân hàm và dòng nối (đúng các file hiện có, dù `.editorconfig` nói khác); XML và yaml 2 dấu cách; script shell LF.
- **Chạy lệnh:** hook của Claude Code chặn `mvn` và `docker` ở Bash/PowerShell thường. Chạy mọi lệnh `mvn`, `docker`, `docker compose` bằng công cụ MCP `mcp__plugin_context-mode_context-mode__ctx_execute` (language `shell`; nếu không chắc cwd, mở đầu bằng `cd /d/project/TicketPool`). Output dài **luôn** ghi ra file rồi chỉ in phần cuối (`mvnq.sh` ở Task 0 làm việc này). Mỗi lần gọi là một shell mới nên biến shell không sống qua các lần gọi: mỗi khối lệnh dưới đây tự khai báo biến nó cần ở dòng đầu.
- **Git Bash trên Windows** đổi đối số bắt đầu bằng `/` thành đường dẫn Windows: mọi lệnh `docker` có đối số kiểu đường dẫn (`-w /repo`, `/opt/kafka/...`) phải có `MSYS_NO_PATHCONV=1` (đã đo: thiếu thì `docker run -w /repo` báo working directory '`C:/Program Files/Git/repo`' is invalid).
- **Compose `down` cần profile:** mọi service có `profiles: [core, full]` nên `docker compose ... down` trơn là **không làm gì và vẫn trả exit 0** (đã đo); luôn viết `--profile core down`. `up -d <service>` thì tự bật profile của service được gọi tên.
- **Spring Boot 4 / Jackson 3:** package `tools.jackson.*` (không phải `com.fasterxml.jackson.databind`); MockMvc test dùng `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc`; Testcontainers 2.0.5 dùng `org.testcontainers.kafka.KafkaContainer` và `org.testcontainers.postgresql.PostgreSQLContainer`.
- **Giờ chỉ lấy từ Postgres** (`now()`). Một dòng outbox không gửi được sẽ chặn toàn bộ outbox của service (lỗi thật của 4a): mọi thứ phản chiếu từ đầu vào vào trả lời phải bị chặn độ dài.
- **Teeth:** mỗi bước "thử phá" ghi **kết quả đo thật**. Nếu đột biến KHÔNG làm test đỏ, ghi đúng như vậy vào ADR 0009 và đừng viết là đã chứng minh.
- **Commit:** Conventional Commits. Trước mỗi commit chạy `graphify update .` rồi `git add` cả `graphify-out`. Mỗi message kết thúc bằng dòng `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>` (cách một dòng trống). Không commit `.env`.
- **ADR 0009** (`docs/adr/0009-phase4b1-deviations.md`) được tạo ở Task 0; mỗi task **nối thêm** một mục `## Task N – ...` bằng `cat >>` với bằng chứng đo thật và mọi lệch so với ADR 0008. Số liệu trong ADR lấy từ output lệnh, không gõ tay.

## Bằng chứng đã kiểm trước khi viết kế hoạch (2026-12-22)

Toàn bộ mã trong kế hoạch này **đã được biên dịch và chạy** trong một bản sao tạm của repo (ngoài repo, JDK 25.0.5, Docker Desktop 29.8.2, Maven 3.9.9). Nhãn: **measured** = đã chạy và đọc kết quả; **inferred** = suy ra từ đọc mã/jar; **guess** = chưa kiểm.

- **measured** Mốc test trên HEAD sạch (`mvn -B test`, 3 phút 31 giây): messaging 22, gateway 4, event-catalog 36, seat-inventory 99.
- **measured** Sau Task 1: libs/messaging 25 (22 + 3), seat-inventory vẫn 99. Module payment: 79 test xanh **ba lần liên tiếp** trong bản sao (một lần `-pl services/payment -am test` đầy đủ và hai lần lọc `-Dtest='dev/ticketpool/payment/*Test'`, chạy sau khi đã bỏ 6 test trùng ý khỏi bản 85 test ban đầu; số từng lớp ở Task 5 Step 5, đối chiếu lại ở Task 8).
- **inferred** (đọc `javap` `KafkaAnnotationDrivenConfiguration`) Boot gắn `CommonErrorHandler` vào listener bằng `ObjectProvider.getIfUnique()`: hai bean `CommonErrorHandler` cùng tồn tại thì **không bean nào** được áp dụng, không báo lỗi. Vì vậy Task 1 phải xóa `KafkaErrorHandlingConfig` của seat-inventory trong **cùng bước** thêm bean vào thư viện.
- **measured** Reactor `-pl services/seat-inventory -am test` resolve được `messaging` dạng `test-jar` mà không cần `package`/`install` (Maven 3.9.9, `maven-jar-plugin 3.4.1`). Thiếu `<version>` của plugin thì Maven cảnh báo `'build.plugins.plugin.version' ... is missing`.
- **measured** Dockerfile: sau khi thêm module `services/payment` vào pom gốc, `docker build` của seat-inventory (chưa sửa Dockerfile) hỏng sau 12 giây với `Child module /src/services/payment of /src/pom.xml does not exist`. Sau khi thêm `COPY services/payment/pom.xml` vào cả ba Dockerfile cũ và Dockerfile của payment: cả 4 image build được (36 đến 62 giây mỗi image, từ ngữ cảnh sạch không có `target/`).
- **measured** Chạy thật trong Compose cô lập (project `spikecheck`, chỉ postgres, kafka, payment): payment lên trong 6,3 giây, `/actuator/health` 200, tự tạo 3 topic `payment.commands`, `payment.replies`, `payment.commands.DLT`; `scripts/verify-phase4b1.sh` in `PASS phase 4b-1 payment` hai lần liên tiếp (81 giây và 78 giây).
- **measured** Bộ nhớ payment (một mẫu, stack cô lập): 346,9 MiB sau khi khởi động 75 giây, 360,8 MiB (70,5% của 512 MiB) sau verify cộng 200 lệnh, outbox 275/275 đã gửi. Dưới ngưỡng 80% (409,6 MiB); Task 7 đo lại trong stack thật.
- **measured** Cổng 8083 **đang bị chiếm** trên máy dev này bởi container `ziptrip-group` của một dự án khác (`0.0.0.0:8083`); `docker compose up payment` báo `Bind for 0.0.0.0:8083 failed: port is already allocated`. Kế hoạch dùng biến `PAYMENT_HOST_PORT` (mặc định 8083) cho cổng host (Task 6, 7).
- **measured** actionlint 1.7.12 (`rhysd/actionlint`): exit 0 trên `payment.yml` và `seat-inventory.yml`; exit 1 với lỗi thật trên một workflow cố ý sai (`github.bogus`). Phải có `MSYS_NO_PATHCONV=1` và truyền đường dẫn file tường minh (thư mục mount không có `.git` thì báo "no project was found").
- **measured** Đường không phải health của payment trả **403** (không phải 401): không có entry point xác thực. `UserDetailsServiceAutoConfiguration` in cảnh báo mật khẩu sinh tự động nếu không khai báo `UserDetailsService` rỗng (xử lý bằng bean `noUsers`).
- **measured** Cảnh báo jOOQ "Version mismatch: Database version is older than what dialect POSTGRES supports" xuất hiện trong log payment và **cũng đã có** trong log seat-inventory (2 lần): không phải lỗi mới.
- **inferred** Cơ chế khiến nhiều context test cùng group Kafka không giành partition của nhau (Spring Framework 7 tạm dừng context cache không dùng) chưa được kiểm; bằng chứng duy nhất là bộ test xanh nhiều lần. Task 5 chạy ba lần.

## Cấu trúc file

| Đường dẫn | Việc | Trách nhiệm |
|---|---|---|
| `libs/messaging/pom.xml` | Modify | thêm `maven-jar-plugin` `test-jar` để service dùng lại `KafkaTestSupport` |
| `libs/messaging/.../MessagingConfiguration.java` | Modify | thêm bean `kafkaErrorHandler` (retry 1+2 cách 1 s, DLT `<topic>.DLT`, Malformed không retry) |
| `libs/messaging/src/test/.../KafkaTestSupport.java` | Move (từ seat-inventory) | Kafka thật dùng chung cho test |
| `libs/messaging/src/test/.../KafkaErrorHandlingTest.java`, `TestInfra.java` | Create, Modify | 3 test hành vi của handler lỗi; `TestInfra` dùng chung broker |
| `services/seat-inventory/.../messaging/KafkaErrorHandlingConfig.java` | **Delete** | đã lên thư viện |
| `services/seat-inventory/pom.xml`, `.../TestcontainersConfig.java`, `.../SeatCommandKafkaTest.java` | Modify | phụ thuộc test-jar, import `KafkaTestSupport` mới |
| `pom.xml` (gốc), `services/{gateway,event-catalog,seat-inventory}/Dockerfile` | Modify | thêm module `services/payment`; thêm `COPY services/payment/pom.xml` |
| `services/payment/pom.xml`, `Dockerfile`, `src/main/resources/{application.yaml,db/migration/V1__payment.sql,V2__messaging.sql}` | Create | module, image, cấu hình, schema |
| `payment/.../app/` | Create | `PaymentStatus, PaymentFailure, Bounded, Payment, ChargeRequest, PaymentOutcome, PaymentProperties, PaymentDecision, PaymentService, PaymentReplyPublisher, PaymentCompleter` (thuần, không jOOQ/Kafka) |
| `payment/.../persistence/PaymentRepository.java` | Create | jOOQ, khóa dòng, chuyển trạng thái |
| `payment/.../messaging/` | Create | `PaymentMessages, OutboxPaymentReplyPublisher, PaymentTopicsConfig, PaymentCommandHandler, PaymentCommandListener` |
| `payment/.../config/` | Create | `SecurityConfig, MessagingWiring, CompleterScheduler` |
| `payment/src/test/...` | Create | các lớp test (xem từng task) |
| `deploy/compose/compose.yaml`, `.github/workflows/payment.yml`, `scripts/verify-phase4b1.sh` | Modify, Create, Create | chạy và kiểm end-to-end |
| `docs/adr/0009-phase4b1-deviations.md`, `docs/architecture/phase-4b1-payment.md`, `docs/architecture/README.md`, `README.md`, `docs/runbooks/resource-baseline.md` | Create/Modify | bằng chứng và tài liệu |

**Lệch thứ tự so với đề bài (đã quyết, ghi vào ADR 0009 ở Task 4):** (1) nửa trả lời của messaging (`PaymentMessages`, `PaymentReplyPublisher`, `OutboxPaymentReplyPublisher`, topic, `MessagingWiring`) dựng ở **Task 4** vì completer cần cổng trả lời để test bằng dòng outbox thật; Task 5 thêm nửa nhận lệnh (`PaymentCommandHandler`, `PaymentCommandListener`). (2) Ba dòng `COPY services/payment/pom.xml` vào Dockerfile cũ nằm ở **Task 2** (cùng commit thêm module vào pom gốc, nếu không ba image cũ hỏng giữa chừng); Task 6 là cổng kiểm cuối.

---

### Task 0: Chuẩn bị và ADR 0009

**Files:** Create `docs/adr/0009-phase4b1-deviations.md`; script phụ `/tmp/tp-4b1/mvnq.sh` (ngoài repo)

- [ ] **Step 1: Cây sạch, đúng nhánh**

```bash
cd /d/project/TicketPool && git branch --show-current && git status --short && git log --oneline -1
```

Mong đợi: `feat/phase4b1-payment`; `git status --short` chỉ liệt kê đúng một dòng `?? docs/superpowers/plans/2026-12-22-phase4b1-payment.md` (file kế hoạch này, chưa theo dõi), hoặc không in gì nếu người điều phối đã commit nó; dòng log là `1ab501c docs(adr): design phase 4b payment and booking saga (ADR 0008)` (hoặc một commit mới hơn chỉ thêm file kế hoạch). Bất kỳ thay đổi nào khác: dừng và hỏi.

- [ ] **Step 2: Script bọc `mvn`** (output ra file, chỉ in kết luận). Tạo một lần:

```bash
mkdir -p /tmp/tp-4b1 && cat > /tmp/tp-4b1/mvnq.sh <<'EOF'
#!/usr/bin/env bash
# usage: mvnq.sh <logname> <mvn args...>
name=$1; shift
export JAVA_HOME="/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot"
cd /d/project/TicketPool
mvn -B "$@" > "/tmp/tp-4b1/$name.log" 2>&1; code=$?
echo "exit=$code"
grep -aE "Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$" "/tmp/tp-4b1/$name.log"
grep -aE "BUILD (SUCCESS|FAILURE)" "/tmp/tp-4b1/$name.log"
exit $code
EOF
ls "/c/Program Files/Eclipse Adoptium/jdk-25.0.5.10002-hotspot/bin/java.exe" && mvn -v | head -1
```

Mong đợi: đường dẫn `java.exe` in ra và `Apache Maven 3.9.9`. Từ đây mọi lệnh Maven là `bash /tmp/tp-4b1/mvnq.sh <tên> <đối số>`; log đầy đủ ở `/tmp/tp-4b1/<tên>.log` (đọc bằng `grep -a`, file có byte lạ).

- [ ] **Step 3: Mốc test** (khoảng 3,5 phút)

```bash
bash /tmp/tp-4b1/mvnq.sh base test
```

Mong đợi: bốn dòng `Tests run:` theo thứ tự reactor là `22` (messaging), `4` (gateway), `36` (event-catalog), `99` (seat-inventory), mọi `Failures: 0, Errors: 0`, `BUILD SUCCESS`. Số khác với bảng này thì **dừng và báo**: kế hoạch dựa trên mốc này.

- [ ] **Step 4: Môi trường** (Compose lõi, cổng 8083)

```bash
cd /d/project/TicketPool && docker compose --env-file .env -f deploy/compose/compose.yaml --profile core ps --format '{{.Name}} {{.Status}}'
docker ps --format '{{.Names}} {{.Ports}}' | grep -c ':8083->'
netstat -ano | grep -c ':8083 '
docker ps --format '{{.Names}} {{.Ports}}' | grep -c ':18083->'
```

Mong đợi dòng đầu: 7 container `ticketpool-*-1` (postgres, kafka, redis healthy). Ba số sau là số tiến trình giữ cổng: mong đợi **0**, **0**, **0**. Đo ngày 2026-12-22 trên máy này: **1**, **4**, 0 (container `ziptrip-group` của dự án khác giữ `0.0.0.0:8083`). **Nếu số thứ nhất hoặc thứ hai khác 0**: không dừng container của dự án khác; dùng cổng host 18083 cho toàn bộ kế hoạch này bằng `export PAYMENT_HOST_PORT=18083` (đặt lại ở đầu mỗi lần gọi shell cần `docker compose` hoặc `scripts/verify-phase4b1.sh`; compose.yaml và script đều đọc biến này, Task 6 và 7). Nếu số thứ ba khác 0 thì chọn một cổng khác còn trống. Ghi quyết định vào ADR 0009 (Step 6). Nếu dòng đầu không có container nào đang chạy (đã gặp khi viết kế hoạch: sáu container `Exited (255)` và seat-inventory khởi động lại liên tục vì postgres tắt), không sửa ở đây: Task 7 Step 2 bật cả stack lõi; chỉ ghi nhận hiện trạng.

Tạo một lần tệp nguồn chọn cổng, để mọi khối lệnh sau (mỗi lần gọi là một shell mới) chỉ cần `source` nó; tệp chỉ nhận ra container Docker của dự án khác, một tiến trình ngoài Docker giữ 8083 thì tự đặt `PAYMENT_HOST_PORT`:

```bash
cat > /tmp/tp-4b1/env.sh <<'EOF'
if docker ps --format '{{.Names}} {{.Ports}}' | grep -v '^ticketpool-' | grep -q ':8083->'; then export PAYMENT_HOST_PORT=18083; fi
EOF
source /tmp/tp-4b1/env.sh; echo "PAYMENT_HOST_PORT=${PAYMENT_HOST_PORT:-8083}"
```

Mong đợi trên máy này: `PAYMENT_HOST_PORT=18083`; trên máy không có ai giữ 8083: `PAYMENT_HOST_PORT=8083`.

- [ ] **Step 5: Tạo ADR 0009 (khung)**

```bash
cd /d/project/TicketPool && cat > docs/adr/0009-phase4b1-deviations.md <<'EOF'
# ADR 0009 – Phase 4b-1 deviations and measured results

Trạng thái: đang ghi dần theo từng task của kế hoạch `docs/superpowers/plans/2026-12-22-phase4b1-payment.md`. Mỗi mục: kết quả đo thật, lệch so với ADR 0008 và lý do. Nhãn: measured (đã chạy và đọc kết quả), inferred (suy ra từ mã), guess (chưa kiểm).
EOF
```

- [ ] **Step 6: Ghi mốc vào ADR 0009 bằng lệnh** (số lấy từ log, không gõ tay)

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 0 – Mốc test và môi trường ($(date +%F), JDK 25.0.5, mvn -B test)"; echo
echo 'Thứ tự reactor: libs/messaging, gateway, event-catalog, seat-inventory.'; echo
echo '```'; grep -aE "Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$" /tmp/tp-4b1/base.log | sed -E 's/^\[INFO\] //'; echo '```'; echo
echo "Container giữ cổng 8083 trước khi bắt đầu (rỗng là trống): $(docker ps --format '{{.Names}} {{.Ports}}' | grep ':8083->' | cut -d' ' -f1 | tr '\n' ' ')"
echo "Cổng host của payment dùng trong kế hoạch: ${PAYMENT_HOST_PORT:-8083}"
} >> docs/adr/0009-phase4b1-deviations.md && tail -14 docs/adr/0009-phase4b1-deviations.md
```

Mong đợi: khối bốn dòng đúng số ở Step 3 và hai dòng về cổng.

- [ ] **Step 7: Commit**

```bash
cd /d/project/TicketPool && graphify update . && git add docs/superpowers/plans/2026-12-22-phase4b1-payment.md docs/adr/0009-phase4b1-deviations.md graphify-out && git commit -m "docs: add the phase 4b-1 plan and start ADR 0009 with the test baseline

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>" && git status --short | wc -l
```

Mong đợi: commit tạo xong, `0` file còn lại (từ đây mọi bước kỳ vọng cây sạch). File kế hoạch nằm trong commit này vì không commit nào khác của kế hoạch thêm nó.


### Task 1: Nâng bộ xử lý lỗi Kafka lên libs/messaging

Mục tiêu: một bean `DefaultErrorHandler` duy nhất trong `MessagingConfiguration` (retry 1 lần đầu + 2 retry cách 1 s, rồi `<topic>.DLT`; `MalformedMessageException` không retry), thay `KafkaErrorHandlingConfig` của seat-inventory **không đổi hành vi** (seat-inventory vẫn 99 test xanh). Cùng task: chuyển `KafkaTestSupport` sang test-jar của thư viện để payment (và booking sau này) dùng lại.

**Files:** Modify `libs/messaging/pom.xml`, `libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java`, `libs/messaging/src/test/java/dev/ticketpool/messaging/TestInfra.java`, `services/seat-inventory/pom.xml`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/TestcontainersConfig.java`, `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SeatCommandKafkaTest.java`; Move `KafkaTestSupport.java`; Create `libs/messaging/src/test/java/dev/ticketpool/messaging/KafkaErrorHandlingTest.java`; Delete `services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/KafkaErrorHandlingConfig.java`

- [ ] **Step 1: Quyết định test-jar bằng số dòng** (ADR 0008 chỉ cho chuyển nếu payment phải chép hơn khoảng 80 dòng hạ tầng test Kafka)

```bash
cd /d/project/TicketPool/services/seat-inventory/src/test/java/dev/ticketpool/inventory && wc -l KafkaTestSupport.java TestcontainersConfig.java
```

Mong đợi: `81` và `23`, tổng 104, lớn hơn 80: chuyển `KafkaTestSupport` (không phụ thuộc Spring) sang test-jar của `libs/messaging`; `TestcontainersConfig` (phụ thuộc `@ServiceConnection` của Boot, 23 dòng) vẫn mỗi service một bản. Booking sẽ là bản chép thứ ba nếu không chuyển.

- [ ] **Step 2: Chuyển `KafkaTestSupport` và nối dây (chưa đổi hành vi)**

```bash
cd /d/project/TicketPool
SI=services/seat-inventory/src/test/java/dev/ticketpool/inventory
LT=libs/messaging/src/test/java/dev/ticketpool/messaging
git mv $SI/KafkaTestSupport.java $LT/KafkaTestSupport.java
sed -i 's/^package dev.ticketpool.inventory;/package dev.ticketpool.messaging;/' $LT/KafkaTestSupport.java
head -3 $LT/KafkaTestSupport.java
```

Mong đợi: dòng đầu `package dev.ticketpool.messaging;`. Rồi sửa năm file (các hunk dưới đây là diff so với HEAD; áp dụng đúng các dòng `+`/`-`):

`libs/messaging/pom.xml`: thêm `<build>` ngay trước `</project>`. **Phải ghim `<version>`** (không có thì Maven cảnh báo; 3.4.1 là bản mặc định của Maven 3.9.9 và đã có trong ~/.m2).

```diff
   </dependencies>
+
+  <build>
+    <plugins>
+      <plugin>
+        <groupId>org.apache.maven.plugins</groupId>
+        <artifactId>maven-jar-plugin</artifactId>
+        <version>3.4.1</version>
+        <executions>
+          <execution>
+            <goals><goal>test-jar</goal></goals>
+          </execution>
+        </executions>
+      </plugin>
+    </plugins>
+  </build>
 </project>
```

`libs/messaging/src/test/java/dev/ticketpool/messaging/TestInfra.java`: dùng broker của `KafkaTestSupport` (nó tự `start()` trong khối static) và tách `createTopic`:

```diff
-  static final KafkaContainer KAFKA =
-      new KafkaContainer("apache/kafka:3.9.1").withEnv("KAFKA_AUTO_CREATE_TOPICS_ENABLE", "false");
+  static final KafkaContainer KAFKA = KafkaTestSupport.KAFKA;
@@ static {
     POSTGRES.start();
-    KAFKA.start();
@@
   static String newTopic(int partitions) {
     String name = "t-" + UUID.randomUUID();
+    createTopic(name, partitions);
+    return name;
+  }
+
+  static void createTopic(String name, int partitions) {
     try (Admin admin = Admin.create(Map.of("bootstrap.servers", KAFKA.getBootstrapServers()))) {
       admin.createTopics(List.of(new NewTopic(name, partitions, (short) 1))).all().get();
     } catch (Exception e) {
       throw new IllegalStateException(e);
     }
-    return name;
   }
```

`services/seat-inventory/pom.xml`: thêm dòng sau ngay trước dòng `spring-boot-starter-webmvc-test`:

```xml
    <dependency><groupId>dev.ticketpool</groupId><artifactId>messaging</artifactId><version>${project.version}</version><type>test-jar</type><scope>test</scope></dependency>
```

`services/seat-inventory/.../TestcontainersConfig.java`: thêm `import dev.ticketpool.messaging.KafkaTestSupport;` ngay sau dòng `package` và dòng trống. `services/seat-inventory/.../SeatCommandKafkaTest.java`: thêm cùng import, giữa `import dev.ticketpool.inventory.app.SeatEventPublisher;` và `import java.nio.ByteBuffer;` (đúng thứ tự bảng chữ cái).

Chạy thư viện và seat-inventory (hành vi chưa đổi; `-am` bắt buộc để reactor resolve test-jar):

```bash
bash /tmp/tp-4b1/mvnq.sh t1a -pl services/seat-inventory -am test
```

Mong đợi (khoảng 3 phút): hai dòng `Tests run:`: **22** (libs/messaging) và **99** (seat-inventory), `BUILD SUCCESS`. Nếu reactor báo không resolve được `messaging:test-jar`: dừng và báo (phương án dự phòng là chép `KafkaTestSupport` vào payment, nhưng đã đo là không cần).

- [ ] **Step 3: Viết test trước (đỏ vì chưa có bean)**

Tạo `libs/messaging/src/test/java/dev/ticketpool/messaging/KafkaErrorHandlingTest.java` (đếm số lần listener được gọi, không chỉ kiểm DLT có bản ghi):

```java
package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntFunction;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.listener.ContainerProperties;
import org.springframework.kafka.listener.KafkaMessageListenerContainer;
import org.springframework.kafka.listener.MessageListener;

/** Kafka thật: handler lỗi dùng chung của mọi service (ADR 0006 mục 7, ADR 0008 mục 8). Đếm số lần listener được gọi. */
class KafkaErrorHandlingTest {

  private final List<KafkaMessageListenerContainer<String, String>> containers = new ArrayList<>();

  @AfterEach
  void stopContainers() {
    containers.forEach(KafkaMessageListenerContainer::stop);
  }

  /** Listener ghi nhận mỗi lần được gọi; behaviour(n) có thể ném lỗi ở lần gọi thứ n (từ 1). */
  private AtomicInteger listen(String topic, IntFunction<RuntimeException> behaviour) {
    AtomicInteger calls = new AtomicInteger();
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", TestInfra.KAFKA.getBootstrapServers());
    props.put("group.id", "test-" + UUID.randomUUID());
    props.put("auto.offset.reset", "earliest");
    props.put("enable.auto.commit", false);
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());
    ContainerProperties container = new ContainerProperties(topic);
    container.setMessageListener((MessageListener<String, String>) record -> {
      RuntimeException failure = behaviour.apply(calls.incrementAndGet());
      if (failure != null) {
        throw failure;
      }
    });
    var listener = new KafkaMessageListenerContainer<>(new DefaultKafkaConsumerFactory<String, String>(props), container);
    listener.setCommonErrorHandler(new MessagingConfiguration().kafkaErrorHandler(TestInfra.newTemplate()));
    listener.start();
    containers.add(listener);
    return calls;
  }

  private static String topicWithDeadLetter() {
    String topic = TestInfra.newTopic(1);
    TestInfra.createTopic(topic + ".DLT", 1);
    return topic;
  }

  private static void send(String topic, String key, String value) {
    TestInfra.newTemplate().send(topic, key, value).join();
  }

  @Test
  void aTechnicalFailureIsAttemptedThreeTimesThenDeadLettered() {
    String topic = topicWithDeadLetter();
    AtomicInteger calls = listen(topic, n -> new IllegalStateException("boom " + n));

    send(topic, "k-1", "payload-1");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(3));
    assertThat(dead).hasSize(1);
    assertThat(dead.get(0).key()).isEqualTo("k-1");
    assertThat(dead.get(0).value()).isEqualTo("payload-1");
    assertThat(calls).hasValue(3);
  }

  @Test
  void aMalformedMessageIsAttemptedOnceThenDeadLettered() {
    String topic = topicWithDeadLetter();
    AtomicInteger calls = listen(topic, n -> new MalformedMessageException("not an envelope"));

    send(topic, "k-2", "payload-2");

    List<ConsumerRecord<String, String>> dead = TestInfra.consume(topic + ".DLT", 1, Duration.ofSeconds(3));
    assertThat(dead).hasSize(1);
    assertThat(dead.get(0).value()).isEqualTo("payload-2");
    assertThat(calls).hasValue(1);
  }

  @Test
  void aFailureThatClearsOnTheSecondAttemptNeverReachesTheDeadLetterTopic() {
    String topic = topicWithDeadLetter();
    AtomicInteger calls = listen(topic, n -> n == 1 ? new IllegalStateException("first attempt fails") : null);

    send(topic, "k-3", "payload-3");

    await().atMost(Duration.ofSeconds(20)).until(() -> calls.get() >= 2);
    assertThat(TestInfra.consume(topic + ".DLT", 0, Duration.ofSeconds(4))).isEmpty();
    assertThat(calls).hasValue(2);
  }
}
```

```bash
bash /tmp/tp-4b1/mvnq.sh t1b -pl libs/messaging test -Dtest=KafkaErrorHandlingTest
```

Mong đợi: `exit=1`, `COMPILATION ERROR` với `cannot find symbol` `kafkaErrorHandler` (grep: `grep -a "cannot find symbol" /tmp/tp-4b1/t1b.log`).

- [ ] **Step 4: Thêm bean vào thư viện VÀ xóa bản của seat-inventory trong cùng bước** (Boot dùng `getIfUnique()`: hai bean thì không bean nào được áp dụng, lỗi im lặng)

`libs/messaging/.../MessagingConfiguration.java`: thêm import (đúng thứ tự bảng chữ cái giữa các import hiện có) `org.apache.kafka.common.TopicPartition`, `org.springframework.kafka.listener.DeadLetterPublishingRecoverer`, `org.springframework.kafka.listener.DefaultErrorHandler`, `org.springframework.util.backoff.FixedBackOff`, rồi thêm bean ngay sau dòng `public class MessagingConfiguration {`:

```java
  /**
   * Lỗi kỹ thuật: retry chặn tại chỗ (1 lần đầu + 2 retry, cách 1 s) rồi sang <topic>.DLT (ADR 0006 mục 7).
   * Thông điệp hỏng: thẳng DLT. Lỗi nghiệp vụ không bao giờ đến đây (handler đã biến thành trả lời).
   * Boot gắn handler này vào listener bằng ObjectProvider.getIfUnique(): service KHÔNG được khai báo thêm
   * một CommonErrorHandler thứ hai, nếu không không handler nào được áp dụng.
   */
  @Bean
  DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> template) {
    DeadLetterPublishingRecoverer recoverer =
        new DeadLetterPublishingRecoverer(template, (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));
    DefaultErrorHandler handler = new DefaultErrorHandler(recoverer, new FixedBackOff(1000L, 2L));
    handler.addNotRetryableExceptions(MalformedMessageException.class);
    handler.setCommitRecovered(true);
    return handler;
  }
```

```bash
cd /d/project/TicketPool && git rm -q services/seat-inventory/src/main/java/dev/ticketpool/inventory/messaging/KafkaErrorHandlingConfig.java
grep -rn "KafkaErrorHandlingConfig" services libs --include=*.java | wc -l
```

Mong đợi: `0` (không còn tham chiếu).

- [ ] **Step 5: Chạy lại: thư viện và seat-inventory**

```bash
bash /tmp/tp-4b1/mvnq.sh t1c -pl services/seat-inventory -am test
```

Mong đợi (khoảng 3 phút): **25** (libs/messaging: 22 + 3 mới) và **99** (seat-inventory), `BUILD SUCCESS`. Lần chạy này chứng minh handler trong thư viện thay đúng handler cũ: `SeatCommandKafkaTest` có hai test retry/DLT.

- [ ] **Step 6: Thử phá (teeth), ghi kết quả đo thật.** Sao lưu file rồi đột biến từng cái, nhớ khôi phục và kiểm bằng `diff`:

```bash
cd /d/project/TicketPool
MC=libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java
cp $MC /tmp/tp-4b1/MC.good
# (a) hết retry
sed -i 's/new FixedBackOff(1000L, 2L)/new FixedBackOff(1000L, 0L)/' $MC
bash /tmp/tp-4b1/mvnq.sh t1d -pl libs/messaging test -Dtest=KafkaErrorHandlingTest
grep -aE "KafkaErrorHandlingTest\.[a-zA-Z]+:" /tmp/tp-4b1/t1d.log | cut -c1-200
# (c) cùng đột biến (a), chạy hai test retry của seat-inventory
bash /tmp/tp-4b1/mvnq.sh t1e -pl services/seat-inventory -am test -Dtest='SeatCommandKafkaTest#aTechnicalFailure*' -Dsurefire.failIfNoSpecifiedTests=false
grep -aE "SeatCommandKafkaTest\.[a-zA-Z]+:" /tmp/tp-4b1/t1e.log | cut -c1-200
cp /tmp/tp-4b1/MC.good $MC
# (b) Malformed bị retry
sed -i '/addNotRetryableExceptions/d' $MC
bash /tmp/tp-4b1/mvnq.sh t1f -pl libs/messaging test -Dtest=KafkaErrorHandlingTest
grep -aE "KafkaErrorHandlingTest\.[a-zA-Z]+:" /tmp/tp-4b1/t1f.log | cut -c1-200
cp /tmp/tp-4b1/MC.good $MC && diff /tmp/tp-4b1/MC.good $MC && echo RESTORED
```

Kết quả đo trong bản sao (2026-12-22): (a) `aTechnicalFailureIsAttemptedThreeTimesThenDeadLettered` FAIL và `aFailureThatClearsOnTheSecondAttemptNeverReachesTheDeadLetterTopic` ERROR (await quá hạn); (c) cả `aTechnicalFailureIsRetriedAndRolledBackSoTheReplyAppearsOnce` và `aTechnicalFailureThatNeverClearsEndsInTheDeadLetterTopicWithNoSideEffects` của seat-inventory FAIL; (b) `aMalformedMessageIsAttemptedOnceThenDeadLettered` FAIL (gọi 3 lần thay vì 1). Nếu kết quả của bạn khác (đột biến KHÔNG làm test đỏ) thì ghi đúng như vậy vào ADR ở Step 7. Lệnh cuối phải in `RESTORED`.

- [ ] **Step 7: Ghi ADR 0009** (sửa các câu "measured" cho khớp output thật của bạn trước khi chạy)

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 1 – Handler lỗi Kafka lên libs/messaging"; echo
echo "- Quyết định test-jar (ADR 0008 mục 8 cho chuyển nếu phải chép hơn 80 dòng): KafkaTestSupport $(wc -l < libs/messaging/src/test/java/dev/ticketpool/messaging/KafkaTestSupport.java) dòng + TestcontainersConfig $(wc -l < services/seat-inventory/src/test/java/dev/ticketpool/inventory/TestcontainersConfig.java) dòng. Chuyển KafkaTestSupport sang test-jar; TestcontainersConfig vẫn mỗi service một bản."
echo "- Reactor resolve test-jar với -am, không cần package hoặc install (measured). maven-jar-plugin phải ghim version 3.4.1, nếu không Maven cảnh báo."
echo "- Sau khi seat-inventory dùng handler của thư viện: $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/t1c.log | sed -E 's/^\[INFO\] //' | tr '\n' ';') (libs; seat-inventory)."
echo "- Teeth (measured): FixedBackOff(1000, 0) làm đỏ aTechnicalFailureIsAttemptedThreeTimesThenDeadLettered và aFailureThatClears...; bỏ addNotRetryableExceptions làm đỏ aMalformedMessageIsAttemptedOnceThenDeadLettered (gọi 3 lần thay vì 1; inferred: test cũ của seat-inventory chỉ kiểm DLT có bản ghi nên không bắt được lỗi này); với FixedBackOff(1000, 0) hai test retry của SeatCommandKafkaTest cũng đỏ."
echo "- Boot áp dụng CommonErrorHandler bằng getIfUnique() (inferred từ javap): thêm bean ở thư viện mà không xóa KafkaErrorHandlingConfig thì không handler nào được áp dụng, không báo lỗi. Hai thay đổi nằm trong cùng commit."
} >> docs/adr/0009-phase4b1-deviations.md && tail -8 docs/adr/0009-phase4b1-deviations.md | cut -c1-160
```

- [ ] **Step 8: Commit**

```bash
cd /d/project/TicketPool && graphify update . && git add -A libs services docs/adr graphify-out && git status --short | head -20 && git commit -m "refactor(messaging): lift the Kafka error handler into libs/messaging

Retry 1+2 at 1 s then <topic>.DLT, Malformed not retried; seat-inventory
now uses the library bean. KafkaTestSupport moves to a libs test-jar so
payment and booking reuse it.

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

Mong đợi: danh sách có `KafkaTestSupport.java` dạng rename, `KafkaErrorHandlingConfig.java` dạng delete, `KafkaErrorHandlingTest.java` mới; commit thành công.


### Task 2: Khung module payment

Mục tiêu: module `services/payment` khởi động được trên Postgres thật, `/actuator/health` trả 200 không cần token, mọi đường khác bị từ chối, schema `payment` + bảng outbox/inbox được Flyway áp dụng, ArchUnit chạy. Chưa có logic.

**Files:** Modify `pom.xml` (gốc), `services/{gateway,event-catalog,seat-inventory}/Dockerfile`; Create `services/payment/pom.xml`, `services/payment/Dockerfile` (Task 6), `services/payment/src/main/resources/application.yaml`, `.../db/migration/V1__payment.sql`, `.../db/migration/V2__messaging.sql`, `services/payment/src/main/java/dev/ticketpool/payment/PaymentApplication.java`, `.../config/SecurityConfig.java`, `services/payment/src/test/java/dev/ticketpool/payment/{TestcontainersConfig,PaymentIntegrationTest,SecurityTest,ArchitectureTest,MessagingSchemaDriftTest}.java`

- [ ] **Step 1: Viết test trước** (chúng đỏ vì module chưa tồn tại)

Thư mục: `mkdir -p services/payment/src/test/java/dev/ticketpool/payment services/payment/src/main/java/dev/ticketpool/payment/config services/payment/src/main/resources/db/migration`.

`services/payment/src/test/java/dev/ticketpool/payment/TestcontainersConfig.java`:

```java
package dev.ticketpool.payment;

import dev.ticketpool.messaging.KafkaTestSupport;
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

`services/payment/src/test/java/dev/ticketpool/payment/PaymentIntegrationTest.java` (nền cho mọi test tích hợp: scheduler tắt, `test_slow` chỉ 1 s, bảng được dọn trước mỗi test):

```java
package dev.ticketpool.payment;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Độ trễ test_slow ngắn (1 s) và scheduler tắt: test gọi PaymentCompleter.completeDue() tay để kiểm soát thời điểm. */
@SpringBootTest(properties = {
    "spring.datasource.hikari.maximum-pool-size=40",
    "payment.completer.enabled=false",
    "payment.slow-latency=PT1S"})
@Import(TestcontainersConfig.class)
abstract class PaymentIntegrationTest {

  @Autowired protected JdbcTemplate jdbc;

  @BeforeEach
  void cleanDatabase() {
    jdbc.execute("truncate table payment, outbox, processed_messages");
  }
}
```

`services/payment/src/test/java/dev/ticketpool/payment/SecurityTest.java` (đã đo: đường lạ trả **403**, không phải 401, vì không có entry point xác thực; `noDefaultUserExists` canh việc Boot không sinh user mặc định với mật khẩu ngẫu nhiên):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.test.web.servlet.MockMvc;

/** Payment không có REST nghiệp vụ. Health mở; mọi đường khác bị từ chối (403: không có cơ chế đăng nhập nào được cấu hình). */
@AutoConfigureMockMvc
class SecurityTest extends PaymentIntegrationTest {

  @Autowired MockMvc mvc;
  @Autowired UserDetailsService users;

  @Test
  void healthIsOpenWithoutCredentials() throws Exception {
    mvc.perform(get("/actuator/health")).andExpect(status().isOk());
  }

  @Test
  void everyOtherPathIsDenied() throws Exception {
    mvc.perform(get("/")).andExpect(status().isForbidden());
    mvc.perform(get("/payments")).andExpect(status().isForbidden());
    mvc.perform(post("/payments")).andExpect(status().isForbidden());
    mvc.perform(get("/actuator/env")).andExpect(status().isForbidden());
  }

  @Test
  void noDefaultUserExists() {
    assertThatThrownBy(() -> users.loadUserByUsername("user")).isInstanceOf(UsernameNotFoundException.class);
  }
}
```

`services/payment/src/test/java/dev/ticketpool/payment/ArchitectureTest.java` (ba luật; Task 3 và Task 4 thêm mỗi task một luật vì ArchUnit báo lỗi khi tập lớp của luật rỗng):

```java
package dev.ticketpool.payment;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.payment", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.payment..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.inventory..",
          "dev.ticketpool.booking..", "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule onlyPersistenceTouchesGeneratedJooqCode = noClasses()
      .that().resideOutsideOfPackages("..payment.persistence..", "..payment.jooq..")
      .should().dependOnClassesThat().resideInAPackage("..payment.jooq..");

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary = noClasses()
      .that().resideOutsideOfPackages("..payment.messaging..", "..payment.config..")
      .should().dependOnClassesThat().resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..", "dev.ticketpool.messaging..");
}
```

Hai file còn lại là bản sao có sửa hai dòng của test cùng tên ở seat-inventory (cùng DDL tham chiếu của thư viện) và bản sao nguyên văn của migration `V2__messaging.sql`:

```bash
cd /d/project/TicketPool
SI=services/seat-inventory/src
PT=services/payment/src
sed -e 's/^package dev.ticketpool.inventory;/package dev.ticketpool.payment;/' -e 's/InventoryIntegrationTest/PaymentIntegrationTest/' \
  $SI/test/java/dev/ticketpool/inventory/MessagingSchemaDriftTest.java > $PT/test/java/dev/ticketpool/payment/MessagingSchemaDriftTest.java
cp $SI/main/resources/db/migration/V2__messaging.sql $PT/main/resources/db/migration/V2__messaging.sql
grep -c -i inventory $PT/test/java/dev/ticketpool/payment/MessagingSchemaDriftTest.java
cmp $SI/main/resources/db/migration/V2__messaging.sql $PT/main/resources/db/migration/V2__messaging.sql && echo identical
```

Mong đợi: `0` (không còn chữ inventory) và `identical`.

- [ ] **Step 2: Chạy, thấy đỏ**

```bash
bash /tmp/tp-4b1/mvnq.sh t2a -pl services/payment -am test -Dtest='SecurityTest,ArchitectureTest,MessagingSchemaDriftTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Mong đợi: `exit=1`, lỗi Maven "Could not find the selected project in the reactor: services/payment".

- [ ] **Step 3: Module, cấu hình, schema, lớp khởi động**

Thêm module vào `pom.xml` gốc, ngay sau `<module>services/seat-inventory</module>`:

```xml
    <module>services/payment</module>
```

`services/payment/pom.xml` (không có oauth2/restclient/pact: payment không gọi ai và không có JWT; jOOQ sinh mã từ migration bằng `DDLDatabase` như seat-inventory):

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
  <artifactId>payment</artifactId>

  <properties>
    <jooq.version>3.21.10</jooq.version>
  </properties>

  <dependencies>
    <dependency><groupId>dev.ticketpool</groupId><artifactId>messaging</artifactId><version>${project.version}</version></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-kafka</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-jooq</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-flyway</artifactId></dependency>
    <dependency><groupId>org.flywaydb</groupId><artifactId>flyway-database-postgresql</artifactId></dependency>
    <dependency><groupId>org.postgresql</groupId><artifactId>postgresql</artifactId><scope>runtime</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-security</artifactId></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-actuator</artifactId></dependency>

    <dependency><groupId>dev.ticketpool</groupId><artifactId>messaging</artifactId><version>${project.version}</version><type>test-jar</type><scope>test</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-starter-webmvc-test</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.springframework.boot</groupId><artifactId>spring-boot-testcontainers</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-postgresql</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-junit-jupiter</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.testcontainers</groupId><artifactId>testcontainers-kafka</artifactId><scope>test</scope></dependency>
    <dependency><groupId>org.awaitility</groupId><artifactId>awaitility</artifactId><scope>test</scope></dependency>
    <dependency><groupId>com.tngtech.archunit</groupId><artifactId>archunit-junit5</artifactId><scope>test</scope></dependency>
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
                  <packageName>dev.ticketpool.payment.jooq</packageName>
                  <directory>target/generated-sources/jooq</directory>
                </target>
              </generator>
            </configuration>
          </execution>
        </executions>
      </plugin>
      <plugin>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-maven-plugin</artifactId>
      </plugin>
    </plugins>
  </build>
</project>
```

`services/payment/src/main/resources/application.yaml` (cùng thiết lập Kafka/Flyway với seat-inventory, `group-id: payment`, `spring.kafka.admin.fail-fast: true` cộng `restart: on-failure` ở compose vì broker không auto-create topic):

```yaml
server:
  port: 8083
spring:
  application:
    name: payment
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/payment}
    username: ${DB_USER:payment}
    password: ${DB_PASSWORD}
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
      group-id: payment
      auto-offset-reset: earliest
      enable-auto-commit: false
      max-poll-records: 20
      properties:
        fetch.max.bytes: 1048576
        max.partition.fetch.bytes: 262144
    admin:
      fail-fast: true
      operation-timeout: 5s
    listener:
      ack-mode: record
messaging:
  relay:
    batch-size: 100
    poll-interval: 300ms
    ack-timeout: 5s
payment:
  default-latency: PT0S
  slow-latency: PT15S
  random-failure-rate: 0.3
  completer:
    interval: PT0.5S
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

`services/payment/src/main/resources/db/migration/V1__payment.sql` (đúng cột ADR 0008 mục 4, cộng `trace_id` để trả lời bất đồng bộ vẫn mang traceId của lệnh gốc; `amount_minor` và `currency` cho phép NULL vì Refund đến trước Charge để lại "bia mộ" chưa biết số tiền):

```sql
create table payment (
  booking_id    uuid         primary key,
  status        varchar(10)  not null check (status in ('PENDING', 'CHARGED', 'DECLINED', 'VOIDED', 'REFUNDED')),
  amount_minor  bigint       check (amount_minor > 0),
  currency      varchar(3),
  payment_token varchar(50),
  payment_ref   varchar(20),
  failure_code  varchar(40),
  trace_id      varchar(100),
  complete_at   timestamptz,
  created_at    timestamptz  not null default now(),
  updated_at    timestamptz  not null default now(),
  check ((amount_minor is null and currency is null) or (amount_minor is not null and currency is not null)),
  check (status not in ('CHARGED', 'REFUNDED') or payment_ref is not null),
  check (status <> 'DECLINED' or failure_code is not null),
  check (status <> 'PENDING' or (amount_minor is not null and complete_at is not null))
);

create index payment_due on payment (complete_at) where status = 'PENDING';
```

`services/payment/src/main/java/dev/ticketpool/payment/PaymentApplication.java`:

```java
package dev.ticketpool.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class PaymentApplication {
  public static void main(String[] args) {
    SpringApplication.run(PaymentApplication.class, args);
  }
}
```

`services/payment/src/main/java/dev/ticketpool/payment/config/SecurityConfig.java` (không JWT; bean `noUsers` chặn Boot sinh user mặc định):

```java
package dev.ticketpool.payment.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/** Payment không có REST nghiệp vụ: chỉ health được mở, mọi đường khác bị từ chối. Không có JWT vì không có gì để bảo vệ. */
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
            .anyRequest().denyAll())
        .build();
  }

  /** Không có người dùng nào: tắt user mặc định "user" với mật khẩu sinh ngẫu nhiên mà Boot ghi vào log. */
  @Bean
  UserDetailsService noUsers() {
    return new InMemoryUserDetailsManager();
  }
}
```

- [ ] **Step 4: Dockerfile cũ** (cùng commit thêm module, nếu không ba image cũ hỏng: đã đo `Child module /src/services/payment of /src/pom.xml does not exist` sau 12 giây)

```bash
cd /d/project/TicketPool
for s in gateway event-catalog seat-inventory; do
  sed -i 's#^COPY services/seat-inventory/pom.xml services/seat-inventory/pom.xml$#&\nCOPY services/payment/pom.xml services/payment/pom.xml#' services/$s/Dockerfile
done
grep -c 'COPY services/payment/pom.xml services/payment/pom.xml' services/gateway/Dockerfile services/event-catalog/Dockerfile services/seat-inventory/Dockerfile
```

Mong đợi: ba dòng kết thúc bằng `:1`. (Gateway và event-catalog không COPY mã nguồn thư viện; chỉ cần pom vì pom gốc liệt kê module. Cổng kiểm cuối là Task 6: build cả bốn image từ worktree sạch.)

- [ ] **Step 5: Chạy lại, thấy xanh**

```bash
bash /tmp/tp-4b1/mvnq.sh t2b -pl services/payment -am test -Dtest='SecurityTest,ArchitectureTest,MessagingSchemaDriftTest' -Dsurefire.failIfNoSpecifiedTests=false
grep -aE "Flyway|Migrating schema|Successfully applied" /tmp/tp-4b1/t2b.log | cut -c1-160 | head -5
```

Mong đợi: `Tests run: 7` (SecurityTest 3, ArchitectureTest 3, MessagingSchemaDriftTest 1), `BUILD SUCCESS`, và các dòng Flyway nói đã áp dụng 2 migration (`V1__payment`, `V2__messaging`). Nếu `SecurityTest` đỏ vì status khác 403, sửa test theo giá trị đo được và ghi vào ADR (đây là giá trị đã đo 403).

- [ ] **Step 6: ADR và commit**

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 2 – Khung module payment"; echo
echo "- Bổ sung so với ADR 0008 mục 4 (cần cho đúng ADR 0006 mục 1): cột trace_id varchar(100) (completer trả lời bất đồng bộ phải chép traceId của lệnh); amount_minor và currency cho phép NULL (bia mộ do Refund-trước-Charge chưa biết số tiền), ràng buộc cả hai cùng NULL hoặc cùng có giá trị."
echo "- Non-health path trả 403 (measured), không phải 401. UserDetailsService rỗng (bean noUsers) để Boot không sinh user mặc định (measured: thiếu thì log cảnh báo mật khẩu sinh tự động)."
echo "- Thêm module vào pom gốc làm hỏng build 3 image cũ cho đến khi thêm COPY services/payment/pom.xml (measured, 12 s: Child module /src/services/payment of /src/pom.xml does not exist). Ba dòng COPY nằm trong cùng commit này; Task 6 build cả 4 image từ worktree sạch."
echo "- Kết quả Step 5: $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/t2b.log | sed -E 's/^\[INFO\] //')"
} >> docs/adr/0009-phase4b1-deviations.md
graphify update . && git add -A pom.xml services docs/adr graphify-out && git commit -m "feat(payment): add the payment module skeleton with schema and security

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

Mong đợi: commit thành công; `git status --short` rỗng.


### Task 3: Miền thanh toán: quyết định, repository, service

Mục tiêu: `PaymentService` thực hiện từng dòng của hai bảng Charge/Refund trong ADR 0008 mục 4, trả về giá trị `PaymentOutcome` kín (không ném lỗi nghiệp vụ, không ghi outbox), chỉ dùng đồng hồ Postgres, xác thực đầu vào không phản chiếu lại đầu vào; hai ChargePayment đồng thời cho cùng `bookingId` cho đúng một dòng và một kết quả cuối.

**Files:** Create dưới `services/payment/src/main/java/dev/ticketpool/payment/`: `app/{PaymentStatus,PaymentFailure,Bounded,Payment,ChargeRequest,PaymentOutcome,PaymentProperties,PaymentDecision,PaymentService}.java`, `persistence/PaymentRepository.java`; dưới `src/test/java/dev/ticketpool/payment/`: `PaymentDecisionTest`, `PaymentServiceTest`, `PaymentConcurrencyTest`. Modify `ArchitectureTest.java`.

Quyết định thiết kế đã chốt (ADR 0008 im lặng, ghi vào ADR 0009 ở Step 8):
- **Thứ tự kiểm tra của Charge:** hợp lệ hóa đầu vào (sai: `INVALID_PAYMENT_REQUEST`, **không** tạo dòng); chèn `PENDING` (`ON CONFLICT DO NOTHING`) rồi khóa dòng (`FOR UPDATE`); nếu dòng đã có số tiền khác hoặc tiền tệ khác thì `PAYMENT_ID_REUSED` **trước** mọi trạng thái; sau đó theo trạng thái. Bia mộ (Refund trước Charge) không có số tiền nên bỏ qua kiểm tra này và Charge nhận `PAYMENT_VOIDED`.
- Token lạ nhưng hợp lệ (tối đa 50 ký tự, không ký tự điều khiển) tạo dòng và đi qua quyết định thường: `DECLINED` với `failure_code = INVALID_PAYMENT_TOKEN` (gửi lại vẫn ra đúng trả lời đó). Token dài hơn 50 hoặc có ký tự điều khiển: `INVALID_PAYMENT_REQUEST` (cột `payment_token varchar(50)` không chứa được; để lọt thì thành lỗi kỹ thuật, DLT không trả lời, đúng lỗi 4a).
- `reason` của Refund **không bao giờ** bị từ chối, lưu hay phản chiếu, chỉ được log cắt còn 50 ký tự (từ chối sẽ làm kẹt tiền).
- `traceId` được bỏ ký tự điều khiển và cắt còn 100 ký tự trước khi vào DB (seat-inventory có cùng lỗ hổng tiềm ẩn; ghi nhận, không sửa ở đây).

- [ ] **Step 1: Viết ba lớp test trước**

`services/payment/src/test/java/dev/ticketpool/payment/PaymentDecisionTest.java` (thuần, không Docker):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.PaymentDecision;
import dev.ticketpool.payment.app.PaymentFailure;
import dev.ticketpool.payment.app.PaymentProperties;
import java.time.Duration;
import java.util.random.RandomGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class PaymentDecisionTest {

  private static final PaymentProperties PROPERTIES = new PaymentProperties(Duration.ZERO, Duration.ofSeconds(15), 0.3);

  private static PaymentDecision decisionDrawing(double draw) {
    return new PaymentDecision(PROPERTIES, new RandomGenerator() {
      @Override
      public long nextLong() {
        return 0;
      }

      @Override
      public double nextDouble() {
        return draw;
      }
    });
  }

  @ParameterizedTest
  @NullAndEmptySource
  @ValueSource(strings = {"test_ok", "test_slow", "test_refund_fails"})
  void approvedTokens(String token) {
    assertThat(decisionDrawing(0).verdict(token).approved()).isTrue();
  }

  @ParameterizedTest
  @CsvSource({"test_declined,CARD_DECLINED", "tok_whatever,INVALID_PAYMENT_TOKEN", "TEST_OK,INVALID_PAYMENT_TOKEN"})
  void declinedTokens(String token, PaymentFailure expected) {
    PaymentDecision.Verdict verdict = decisionDrawing(0).verdict(token);
    assertThat(verdict.approved()).isFalse();
    assertThat(verdict.failure()).isEqualTo(expected);
  }

  @Test
  void testRandomDeclinesOnlyWhenTheDrawIsBelowTheFailureRate() {
    assertThat(decisionDrawing(0.29).verdict("test_random").failure()).isEqualTo(PaymentFailure.CARD_DECLINED);
    assertThat(decisionDrawing(0.30).verdict("test_random").approved()).isTrue();
  }

  @Test
  void onlyTestSlowUsesTheSlowLatency() {
    PaymentDecision decision = decisionDrawing(0);
    assertThat(decision.latency("test_slow")).isEqualTo(Duration.ofSeconds(15));
    assertThat(decision.latency("test_ok")).isEqualTo(Duration.ZERO);
    assertThat(decision.latency(null)).isEqualTo(Duration.ZERO);
    assertThat(decision.latency("tok_whatever")).isEqualTo(Duration.ZERO);
  }

  @Test
  void onlyTestRefundFailsRejectsRefunds() {
    PaymentDecision decision = decisionDrawing(0);
    assertThat(decision.refundRejected("test_refund_fails")).isTrue();
    assertThat(decision.refundRejected("test_ok")).isFalse();
    assertThat(decision.refundRejected(null)).isFalse();
  }
}
```

`services/payment/src/test/java/dev/ticketpool/payment/PaymentServiceTest.java` (mỗi dòng của hai bảng là một test có tên; trạng thái đầu được dựng bằng chính các lệnh của service):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentService;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

/** Mỗi dòng của hai bảng trong ADR 0008 mục 4 là một test; trạng thái đầu được dựng bằng chính các lệnh của service. */
class PaymentServiceTest extends PaymentIntegrationTest {

  enum Given { NONE, PENDING, CHARGED, DECLINED, TOMBSTONE, VOIDED_FROM_PENDING, REFUNDED }

  record ChargeRow(String name, Given given, Long amount, String currency, String token, String outcome, String status) {
    @Override
    public String toString() {
      return name;
    }
  }

  record RefundRow(String name, Given given, String givenToken, String outcome, String status, boolean carriesRef) {
    @Override
    public String toString() {
      return name;
    }
  }

  static Stream<ChargeRow> chargeRows() {
    return Stream.of(
        new ChargeRow("no row, test_ok", Given.NONE, 2500L, "USD", "test_ok", "Succeeded", "CHARGED"),
        new ChargeRow("no row, empty token means test_ok", Given.NONE, 2500L, "USD", "", "Succeeded", "CHARGED"),
        new ChargeRow("no row, test_declined", Given.NONE, 2500L, "USD", "test_declined", "Failed:CARD_DECLINED", "DECLINED"),
        new ChargeRow("no row, unknown token", Given.NONE, 2500L, "USD", "tok_x", "Failed:INVALID_PAYMENT_TOKEN", "DECLINED"),
        new ChargeRow("no row, test_refund_fails still charges", Given.NONE, 2500L, "USD", "test_refund_fails", "Succeeded", "CHARGED"),
        new ChargeRow("no row, test_slow waits", Given.NONE, 2500L, "USD", "test_slow", "Pending", "PENDING"),
        new ChargeRow("PENDING again", Given.PENDING, 2500L, "USD", "test_slow", "Pending", "PENDING"),
        new ChargeRow("CHARGED again", Given.CHARGED, 2500L, "USD", "test_ok", "Succeeded", "CHARGED"),
        new ChargeRow("DECLINED again with another token", Given.DECLINED, 2500L, "USD", "test_ok", "Failed:CARD_DECLINED", "DECLINED"),
        new ChargeRow("tombstone", Given.TOMBSTONE, 2500L, "USD", "test_ok", "Failed:PAYMENT_VOIDED", "VOIDED"),
        new ChargeRow("voided while pending", Given.VOIDED_FROM_PENDING, 2500L, "USD", "test_slow", "Failed:PAYMENT_VOIDED", "VOIDED"),
        new ChargeRow("refunded", Given.REFUNDED, 2500L, "USD", "test_ok", "Failed:PAYMENT_VOIDED", "REFUNDED"),
        new ChargeRow("other amount", Given.CHARGED, 2600L, "USD", "test_ok", "Failed:PAYMENT_ID_REUSED", "CHARGED"),
        new ChargeRow("other currency", Given.CHARGED, 2500L, "EUR", "test_ok", "Failed:PAYMENT_ID_REUSED", "CHARGED"),
        new ChargeRow("other amount beats voided", Given.VOIDED_FROM_PENDING, 2600L, "USD", "test_slow", "Failed:PAYMENT_ID_REUSED", "VOIDED"),
        new ChargeRow("amount zero", Given.NONE, 0L, "USD", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("amount negative", Given.NONE, -5L, "USD", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("amount missing", Given.NONE, null, "USD", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("currency lowercase", Given.NONE, 2500L, "usd", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("currency two letters", Given.NONE, 2500L, "US", "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("currency missing", Given.NONE, 2500L, null, "test_ok", "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("token of 51 characters", Given.NONE, 2500L, "USD", "t".repeat(51), "Failed:INVALID_PAYMENT_REQUEST", "NONE"),
        new ChargeRow("token with a NUL character", Given.NONE, 2500L, "USD", "tok\u0000x", "Failed:INVALID_PAYMENT_REQUEST", "NONE"));
  }

  static Stream<RefundRow> refundRows() {
    return Stream.of(
        new RefundRow("no row leaves a tombstone", Given.NONE, "test_ok", "Refunded", "VOIDED", false),
        new RefundRow("PENDING is voided", Given.PENDING, "test_slow", "Refunded", "VOIDED", false),
        new RefundRow("CHARGED is refunded", Given.CHARGED, "test_ok", "Refunded", "REFUNDED", true),
        new RefundRow("CHARGED with test_refund_fails is rejected", Given.CHARGED, "test_refund_fails", "RefundFailed:REFUND_REJECTED", "CHARGED", false),
        new RefundRow("DECLINED is unchanged", Given.DECLINED, "test_declined", "Refunded", "DECLINED", false),
        new RefundRow("VOIDED is unchanged", Given.TOMBSTONE, "test_ok", "Refunded", "VOIDED", false),
        new RefundRow("REFUNDED again", Given.REFUNDED, "test_ok", "Refunded", "REFUNDED", true));
  }

  @Autowired PaymentService service;

  private static ChargeRequest charge(UUID id, Long amount, String currency, String token) {
    return new ChargeRequest(id, amount, currency, token, "trace-1");
  }

  private void given(Given state, UUID id, String token) {
    switch (state) {
      case NONE -> { }
      case PENDING -> service.charge(charge(id, 2500L, "USD", "test_slow"));
      case CHARGED -> service.charge(charge(id, 2500L, "USD", token));
      case DECLINED -> service.charge(charge(id, 2500L, "USD", "test_declined"));
      case TOMBSTONE -> service.refund(id, "CANCELLED");
      case VOIDED_FROM_PENDING -> {
        service.charge(charge(id, 2500L, "USD", "test_slow"));
        service.refund(id, "CANCELLED");
      }
      case REFUNDED -> {
        service.charge(charge(id, 2500L, "USD", token));
        service.refund(id, "CANCELLED");
      }
    }
  }

  private static String key(PaymentOutcome outcome) {
    return switch (outcome) {
      case Succeeded s -> "Succeeded";
      case Failed f -> "Failed:" + f.failure();
      case Refunded r -> "Refunded";
      case RefundFailed f -> "RefundFailed:" + f.failure();
      case Pending p -> "Pending";
    };
  }

  private String column(UUID id, String column) {
    List<String> values = jdbc.queryForList("select " + column + " from payment where booking_id = ?::uuid", String.class, id);
    return values.isEmpty() ? "NONE" : String.valueOf(values.get(0));
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("chargeRows")
  void chargeFollowsTheTable(ChargeRow row) {
    UUID id = UUID.randomUUID();
    given(row.given(), id, "test_ok");

    PaymentOutcome outcome = service.charge(charge(id, row.amount(), row.currency(), row.token()));

    assertThat(key(outcome)).isEqualTo(row.outcome());
    assertThat(column(id, "status")).isEqualTo(row.status());
    assertThat(outcome.bookingId()).isEqualTo(id);
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("refundRows")
  void refundFollowsTheTable(RefundRow row) {
    UUID id = UUID.randomUUID();
    given(row.given(), id, row.givenToken());

    PaymentOutcome outcome = service.refund(id, "CANCELLED");

    assertThat(key(outcome)).isEqualTo(row.outcome());
    assertThat(column(id, "status")).isEqualTo(row.status());
    if (outcome instanceof Refunded refunded) {
      assertThat(refunded.paymentRef() != null).isEqualTo(row.carriesRef());
      if (row.carriesRef()) {
        assertThat(refunded.paymentRef()).isEqualTo(column(id, "payment_ref"));
      }
    }
  }

  @Test
  void aRepeatedChargeReturnsTheSamePaymentRefAndChargesOnce() {
    UUID id = UUID.randomUUID();

    Succeeded first = (Succeeded) service.charge(charge(id, 2500L, "USD", "test_ok"));
    Succeeded second = (Succeeded) service.charge(charge(id, 2500L, "USD", "test_ok"));

    assertThat(first.paymentRef()).matches("pay_[0-9a-f]{12}");
    assertThat(second.paymentRef()).isEqualTo(first.paymentRef());
    assertThat(column(id, "payment_ref")).isEqualTo(first.paymentRef());
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isEqualTo(1);
  }

  @Test
  void aTraceIdThatTheDatabaseCouldNotStoreIsBoundedBeforeItIsWritten() {
    UUID id = UUID.randomUUID();

    PaymentOutcome outcome = service.charge(new ChargeRequest(id, 2500L, "USD", "test_ok", "t\u0000" + "x".repeat(1_000_000)));

    assertThat(outcome).isInstanceOf(Succeeded.class);
    assertThat(column(id, "trace_id")).hasSize(100).doesNotContain("\u0000");
  }
}
```

`services/payment/src/test/java/dev/ticketpool/payment/PaymentConcurrencyTest.java` (Postgres thật, hai luồng thật, không `@Transactional`, 25 vòng mỗi test, mỗi vòng một `bookingId` mới):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentFailure;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentService;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Postgres thật, hai luồng thật, không @Transactional. Mỗi vòng dùng một bookingId mới. */
class PaymentConcurrencyTest extends PaymentIntegrationTest {

  private static final int ROUNDS = 25;

  @Autowired PaymentService service;

  private static PaymentOutcome[] race(ExecutorService pool, Callable<PaymentOutcome> a, Callable<PaymentOutcome> b) throws Exception {
    CyclicBarrier start = new CyclicBarrier(2);
    Future<PaymentOutcome> first = pool.submit(() -> {
      start.await();
      return a.call();
    });
    Future<PaymentOutcome> second = pool.submit(() -> {
      start.await();
      return b.call();
    });
    return new PaymentOutcome[] {first.get(30, TimeUnit.SECONDS), second.get(30, TimeUnit.SECONDS)};
  }

  @Test
  void twoSimultaneousChargesForOneBookingProduceOneRowAndOneTerminalOutcome() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < ROUNDS; round++) {
        UUID id = UUID.randomUUID();
        Callable<PaymentOutcome> charge = () -> service.charge(new ChargeRequest(id, 2500L, "USD", "test_ok", null));

        PaymentOutcome[] outcomes = race(pool, charge, charge);

        assertThat(outcomes[0]).isInstanceOf(Succeeded.class).isEqualTo(outcomes[1]);
        assertThat(jdbc.queryForObject("select count(*) from payment where booking_id = ?::uuid", Integer.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, id))
            .isEqualTo(((Succeeded) outcomes[0]).paymentRef());
      }
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void aChargeRacingARefundEndsInOneConsistentState() throws Exception {
    ExecutorService pool = Executors.newFixedThreadPool(2);
    try {
      for (int round = 0; round < ROUNDS; round++) {
        UUID id = UUID.randomUUID();

        PaymentOutcome[] outcomes = race(pool,
            () -> service.charge(new ChargeRequest(id, 2500L, "USD", "test_ok", null)),
            () -> service.refund(id, "CANCELLED"));

        String status = jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, id);
        Refunded refund = (Refunded) outcomes[1];
        if (outcomes[0] instanceof Succeeded charged) {
          assertThat(status).as("the charge won, then the refund returned the money").isEqualTo("REFUNDED");
          assertThat(refund.paymentRef()).isEqualTo(charged.paymentRef());
        } else {
          assertThat(outcomes[0]).isEqualTo(new Failed(id, PaymentFailure.PAYMENT_VOIDED));
          assertThat(status).as("the refund won, the charge found the tombstone").isEqualTo("VOIDED");
          assertThat(refund.paymentRef()).isNull();
        }
      }
    } finally {
      pool.shutdownNow();
    }
  }
}
```

- [ ] **Step 2: Chạy, thấy đỏ**

```bash
bash /tmp/tp-4b1/mvnq.sh t3a -pl services/payment -am test -Dtest='PaymentDecisionTest,PaymentServiceTest,PaymentConcurrencyTest' -Dsurefire.failIfNoSpecifiedTests=false
grep -ac "cannot find symbol" /tmp/tp-4b1/t3a.log
```

Mong đợi: `exit=1`, `COMPILATION ERROR`, số dòng `cannot find symbol` lớn hơn 0.

- [ ] **Step 3: Kiểu dữ liệu của miền** (đặt tên data shape trước, mọi thứ sau tự hiển nhiên)

Tạo các file trong `services/payment/src/main/java/dev/ticketpool/payment/app/` (`mkdir -p` cho `app` và `persistence` trước). `PaymentFailure` giữ thông báo cố định nên không bao giờ phản chiếu đầu vào; `Bounded` là chỗ duy nhất bỏ ký tự điều khiển và cắt độ dài:

`PaymentStatus.java`:

```java
package dev.ticketpool.payment.app;

public enum PaymentStatus {
  PENDING, CHARGED, DECLINED, VOIDED, REFUNDED
}
```

`PaymentFailure.java`:

```java
package dev.ticketpool.payment.app;

/** Mã lỗi nghiệp vụ và thông báo CỐ ĐỊNH: không bao giờ chứa dữ liệu client gửi (ADR 0006 mục 6). */
public enum PaymentFailure {
  CARD_DECLINED("The card was declined"),
  INVALID_PAYMENT_TOKEN("The payment token is not recognised"),
  INVALID_PAYMENT_REQUEST("The payment request is invalid"),
  PAYMENT_VOIDED("The payment was voided or refunded"),
  PAYMENT_ID_REUSED("The booking already has a payment with a different amount or currency"),
  REFUND_REJECTED("The refund was rejected");

  private final String message;

  PaymentFailure(String message) {
    this.message = message;
  }

  public String message() {
    return message;
  }
}
```

`Bounded.java`:

```java
package dev.ticketpool.payment.app;

/** Chuỗi do client gửi mà service ghi vào DB, log hoặc trả lời phải bị chặn kích thước và sạch ký tự điều khiển (kể cả NUL). */
public final class Bounded {

  public static final int TRACE_ID_MAX = 100;

  private Bounded() {}

  public static String text(String value, int max) {
    if (value == null) {
      return null;
    }
    StringBuilder out = new StringBuilder(Math.min(value.length(), max));
    for (int i = 0; i < value.length() && out.length() < max; i++) {
      char c = value.charAt(i);
      if (!Character.isISOControl(c)) {
        out.append(c);
      }
    }
    return out.toString();
  }
}
```

`Payment.java` (một dòng bảng `payment`):

```java
package dev.ticketpool.payment.app;

import java.util.UUID;

/** Một dòng bảng payment. amountMinor và currency null ở "bia mộ" (Refund đến trước Charge). */
public record Payment(UUID bookingId, PaymentStatus status, Long amountMinor, String currency, String paymentToken,
    String paymentRef, String failureCode, String traceId) {}
```

`ChargeRequest.java` (đầu vào của service; `traceId` bị chặn ngay trong constructor):

```java
package dev.ticketpool.payment.app;

import java.util.Objects;
import java.util.UUID;

/** Đầu vào chưa kiểm của ChargePayment. traceId bị chặn ngay tại đây để mọi đường đi (cột DB, trả lời) đều an toàn. */
public record ChargeRequest(UUID bookingId, Long amountMinor, String currency, String paymentToken, String traceId) {

  public ChargeRequest {
    Objects.requireNonNull(bookingId, "bookingId");
    traceId = Bounded.text(traceId, Bounded.TRACE_ID_MAX);
  }
}
```

`PaymentOutcome.java` (kết quả kín; `Pending` nghĩa là chưa trả lời, completer sẽ trả sau):

```java
package dev.ticketpool.payment.app;

import java.util.UUID;

/** Kết quả nghiệp vụ của một lệnh. Lỗi nghiệp vụ là giá trị trả về, không phải exception (xem ADR 0009 về NESTED). */
public sealed interface PaymentOutcome {

  UUID bookingId();

  record Succeeded(UUID bookingId, String paymentRef) implements PaymentOutcome {}

  record Failed(UUID bookingId, PaymentFailure failure) implements PaymentOutcome {}

  /** paymentRef null khi chưa từng tính tiền (bia mộ, đã bị từ chối, đã hủy lúc PENDING). */
  record Refunded(UUID bookingId, String paymentRef) implements PaymentOutcome {}

  record RefundFailed(UUID bookingId, PaymentFailure failure) implements PaymentOutcome {}

  /** Dòng đang PENDING: chưa có trả lời lúc này, PaymentCompleter sẽ trả khi đến hạn. */
  record Pending(UUID bookingId) implements PaymentOutcome {}
}
```

`PaymentProperties.java` (`payment.default-latency`, `payment.slow-latency`, `payment.random-failure-rate`; đã có mặc định trong `application.yaml`):

```java
package dev.ticketpool.payment.app;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** defaultLatency: độ trễ của mọi token trừ test_slow (slowLatency). randomFailureRate: xác suất test_random bị từ chối. */
@ConfigurationProperties("payment")
public record PaymentProperties(Duration defaultLatency, Duration slowLatency, double randomFailureRate) {}
```

- [ ] **Step 4: Quyết định theo token** (`RandomGenerator` tiêm được để test cố định phép rút)

```java
package dev.ticketpool.payment.app;

import java.time.Duration;
import java.util.random.RandomGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/** Token thanh toán giả (ADR 0008 mục 3) thành quyết định. Một hàm duy nhất cho đường trực tiếp và PaymentCompleter. */
@Component
public class PaymentDecision {

  public static final String TEST_OK = "test_ok";
  public static final String TEST_DECLINED = "test_declined";
  public static final String TEST_SLOW = "test_slow";
  public static final String TEST_REFUND_FAILS = "test_refund_fails";
  public static final String TEST_RANDOM = "test_random";

  public record Verdict(boolean approved, PaymentFailure failure) {
    static final Verdict APPROVED = new Verdict(true, null);

    static Verdict declined(PaymentFailure failure) {
      return new Verdict(false, failure);
    }
  }

  private final PaymentProperties properties;
  private final RandomGenerator random;

  @Autowired
  public PaymentDecision(PaymentProperties properties) {
    this(properties, RandomGenerator.getDefault());
  }

  public PaymentDecision(PaymentProperties properties, RandomGenerator random) {
    this.properties = properties;
    this.random = random;
  }

  /** Token thiếu hoặc rỗng nghĩa là test_ok. */
  public static String tokenOrDefault(String token) {
    return token == null || token.isBlank() ? TEST_OK : token;
  }

  public Duration latency(String token) {
    return TEST_SLOW.equals(tokenOrDefault(token)) ? properties.slowLatency() : properties.defaultLatency();
  }

  public Verdict verdict(String token) {
    return switch (tokenOrDefault(token)) {
      case TEST_OK, TEST_SLOW, TEST_REFUND_FAILS -> Verdict.APPROVED;
      case TEST_DECLINED -> Verdict.declined(PaymentFailure.CARD_DECLINED);
      case TEST_RANDOM -> random.nextDouble() < properties.randomFailureRate()
          ? Verdict.declined(PaymentFailure.CARD_DECLINED)
          : Verdict.APPROVED;
      default -> Verdict.declined(PaymentFailure.INVALID_PAYMENT_TOKEN);
    };
  }

  /** Chỉ token test_refund_fails từ chối hoàn tiền. */
  public boolean refundRejected(String token) {
    return TEST_REFUND_FAILS.equals(token);
  }
}
```

- [ ] **Step 5: Repository** (jOOQ; mọi chuyển trạng thái có `where` theo `booking_id`; giờ chỉ từ `now()` của Postgres; độ trễ truyền dưới dạng giây thập phân để `PT0.5S` hoạt động)

```java
package dev.ticketpool.payment.persistence;

import static dev.ticketpool.payment.jooq.Tables.PAYMENT;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.Payment;
import dev.ticketpool.payment.app.PaymentStatus;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.stereotype.Repository;

/** Mọi thời điểm lấy từ đồng hồ Postgres (now()), không bao giờ từ JVM. */
@Repository
public class PaymentRepository {

  private final DSLContext dsl;

  public PaymentRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  /** 1 nếu tạo dòng PENDING mới, 0 nếu bookingId đã có dòng (gửi lại hoặc đua với giao dịch khác). */
  public int insertPending(ChargeRequest request, String token, Duration latency) {
    Field<OffsetDateTime> completeAt =
        DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(latency.toNanos() / 1e9));
    return dsl.insertInto(PAYMENT)
        .set(PAYMENT.BOOKING_ID, request.bookingId())
        .set(PAYMENT.STATUS, PaymentStatus.PENDING.name())
        .set(PAYMENT.AMOUNT_MINOR, request.amountMinor())
        .set(PAYMENT.CURRENCY, request.currency())
        .set(PAYMENT.PAYMENT_TOKEN, token)
        .set(PAYMENT.TRACE_ID, request.traceId())
        .set(PAYMENT.COMPLETE_AT, completeAt)
        .onConflict(PAYMENT.BOOKING_ID).doNothing()
        .execute();
  }

  /** Bia mộ: Refund đến trước Charge. Không có số tiền; Charge đến sau thấy VOIDED. */
  public int insertVoided(UUID bookingId) {
    return dsl.insertInto(PAYMENT)
        .set(PAYMENT.BOOKING_ID, bookingId)
        .set(PAYMENT.STATUS, PaymentStatus.VOIDED.name())
        .onConflict(PAYMENT.BOOKING_ID).doNothing()
        .execute();
  }

  public Optional<Payment> lock(UUID bookingId) {
    return dsl.selectFrom(PAYMENT).where(PAYMENT.BOOKING_ID.eq(bookingId)).forUpdate()
        .fetchOptional(PaymentRepository::toPayment);
  }

  /** Dòng PENDING đã đến hạn, khóa bằng FOR UPDATE. Điều kiện status là thứ ngăn completer tính tiền dòng đã VOIDED. */
  public List<Payment> lockDuePending(int limit) {
    return dsl.selectFrom(PAYMENT)
        .where(PAYMENT.STATUS.eq(PaymentStatus.PENDING.name()))
        .and(PAYMENT.COMPLETE_AT.le(DSL.currentOffsetDateTime()))
        .orderBy(PAYMENT.COMPLETE_AT)
        .limit(limit)
        .forUpdate()
        .fetch(PaymentRepository::toPayment);
  }

  public void markCharged(UUID bookingId, String paymentRef) {
    transition(bookingId, PaymentStatus.CHARGED, paymentRef, null);
  }

  public void markDeclined(UUID bookingId, String failureCode) {
    transition(bookingId, PaymentStatus.DECLINED, null, failureCode);
  }

  public void markVoided(UUID bookingId) {
    transition(bookingId, PaymentStatus.VOIDED, null, null);
  }

  public void markRefunded(UUID bookingId) {
    transition(bookingId, PaymentStatus.REFUNDED, null, null);
  }

  private void transition(UUID bookingId, PaymentStatus status, String paymentRef, String failureCode) {
    var step = dsl.update(PAYMENT)
        .set(PAYMENT.STATUS, status.name())
        .set(PAYMENT.UPDATED_AT, DSL.currentOffsetDateTime());
    if (paymentRef != null) {
      step = step.set(PAYMENT.PAYMENT_REF, paymentRef);
    }
    if (failureCode != null) {
      step = step.set(PAYMENT.FAILURE_CODE, failureCode);
    }
    step.where(PAYMENT.BOOKING_ID.eq(bookingId)).execute();
  }

  private static Payment toPayment(org.jooq.Record r) {
    return new Payment(
        r.get(PAYMENT.BOOKING_ID), PaymentStatus.valueOf(r.get(PAYMENT.STATUS)), r.get(PAYMENT.AMOUNT_MINOR),
        r.get(PAYMENT.CURRENCY), r.get(PAYMENT.PAYMENT_TOKEN), r.get(PAYMENT.PAYMENT_REF),
        r.get(PAYMENT.FAILURE_CODE), r.get(PAYMENT.TRACE_ID));
  }
}
```

- [ ] **Step 6: Service**

```java
package dev.ticketpool.payment.app;

import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.persistence.PaymentRepository;
import java.time.Duration;
import java.util.UUID;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Bảng quyết định của ADR 0008 mục 4. Kết quả nghiệp vụ là giá trị trả về (PaymentOutcome), không ném exception, nên
 * transaction của handler không bao giờ rollback-only vì lỗi nghiệp vụ. Mọi đầu vào mà DB không lưu được bị từ chối
 * trước khi chạm DB (độ dài, ký tự điều khiển). Service không ghi outbox: người gọi ghi trả lời.
 * Transaction REQUIRED: gọi từ handler thì tham gia transaction của handler; gọi trần thì tự có transaction.
 */
@Service
public class PaymentService {

  static final int MAX_TOKEN_LENGTH = 50;
  static final int MAX_REASON_LENGTH = 50;
  private static final Pattern CURRENCY = Pattern.compile("[A-Z]{3}");
  private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

  private final PaymentRepository payments;
  private final PaymentDecision decision;
  private final TransactionTemplate tx;

  public PaymentService(PaymentRepository payments, PaymentDecision decision, PlatformTransactionManager transactionManager) {
    this.payments = payments;
    this.decision = decision;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public PaymentOutcome charge(ChargeRequest request) {
    if (!isValid(request)) {
      return new Failed(request.bookingId(), PaymentFailure.INVALID_PAYMENT_REQUEST);
    }
    String token = PaymentDecision.tokenOrDefault(request.paymentToken());
    Duration latency = decision.latency(token);
    return tx.execute(status -> {
      boolean created = payments.insertPending(request, token, latency) == 1;
      Payment row = payments.lock(request.bookingId()).orElseThrow();
      return onCharge(row, request, created && latency.isZero());
    });
  }

  private PaymentOutcome onCharge(Payment row, ChargeRequest request, boolean decideNow) {
    UUID id = row.bookingId();
    if (row.amountMinor() != null
        && !(row.amountMinor().equals(request.amountMinor()) && row.currency().equals(request.currency()))) {
      return new Failed(id, PaymentFailure.PAYMENT_ID_REUSED);
    }
    return switch (row.status()) {
      case PENDING -> decideNow ? complete(row) : new Pending(id);
      case CHARGED -> new Succeeded(id, row.paymentRef());
      case DECLINED -> new Failed(id, PaymentFailure.valueOf(row.failureCode()));
      case VOIDED, REFUNDED -> new Failed(id, PaymentFailure.PAYMENT_VOIDED);
    };
  }

  public PaymentOutcome refund(UUID bookingId, String reason) {
    log.info("Refund requested for booking {} (reason: {})", bookingId, Bounded.text(reason, MAX_REASON_LENGTH));
    return tx.execute(status -> {
      boolean tombstone = payments.insertVoided(bookingId) == 1;
      Payment row = payments.lock(bookingId).orElseThrow();
      if (tombstone) {
        return new Refunded(bookingId, null);
      }
      return switch (row.status()) {
        case PENDING -> {
          payments.markVoided(bookingId);
          yield new Refunded(bookingId, null);
        }
        case CHARGED -> {
          if (decision.refundRejected(row.paymentToken())) {
            yield new RefundFailed(bookingId, PaymentFailure.REFUND_REJECTED);
          }
          payments.markRefunded(bookingId);
          yield new Refunded(bookingId, row.paymentRef());
        }
        case REFUNDED -> new Refunded(bookingId, row.paymentRef());
        case DECLINED, VOIDED -> new Refunded(bookingId, null);
      };
    });
  }

  /** Quyết định cho một dòng PENDING đã khóa. Dùng chung cho đường trực tiếp (độ trễ 0) và PaymentCompleter. */
  PaymentOutcome complete(Payment row) {
    PaymentDecision.Verdict verdict = decision.verdict(row.paymentToken());
    if (verdict.approved()) {
      String paymentRef = "pay_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
      payments.markCharged(row.bookingId(), paymentRef);
      return new Succeeded(row.bookingId(), paymentRef);
    }
    payments.markDeclined(row.bookingId(), verdict.failure().name());
    return new Failed(row.bookingId(), verdict.failure());
  }

  private static boolean isValid(ChargeRequest request) {
    String token = request.paymentToken();
    return request.amountMinor() != null && request.amountMinor() > 0
        && request.currency() != null && CURRENCY.matcher(request.currency()).matches()
        && (token == null || (token.length() <= MAX_TOKEN_LENGTH && token.chars().noneMatch(Character::isISOControl)));
  }
}
```

Thêm luật ArchUnit để `app` không bao giờ dính jOOQ, Kafka hay thư viện messaging: trong `ArchitectureTest.java` chèn trước luật `onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary`:

```java
  @ArchTest
  static final ArchRule appIsFreeOfJooqKafkaAndMessaging = noClasses()
      .that().resideInAPackage("..payment.app..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "org.jooq..", "org.springframework.kafka..", "org.apache.kafka..", "dev.ticketpool.messaging..", "..payment.messaging..");

```

- [ ] **Step 7: Chạy, thấy xanh**

```bash
bash /tmp/tp-4b1/mvnq.sh t3b -pl services/payment -am test -Dtest='PaymentDecisionTest,PaymentServiceTest,PaymentConcurrencyTest,ArchitectureTest,SecurityTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Mong đợi: `Tests run: 52` (Decision 11, Service 32, Concurrency 2, Architecture 4, Security 3), `BUILD SUCCESS`.

- [ ] **Step 8: Thử phá: bỏ `ON CONFLICT DO NOTHING` của `insertPending`** (dòng 41 của `PaymentRepository.java`)

```bash
cd /d/project/TicketPool
R=services/payment/src/main/java/dev/ticketpool/payment/persistence/PaymentRepository.java
cp $R /tmp/tp-4b1/PR.good && sed -n '41p' $R
sed -i '41{/onConflict/d}' $R
bash /tmp/tp-4b1/mvnq.sh t3c -pl services/payment -am test -Dtest=PaymentConcurrencyTest -Dsurefire.failIfNoSpecifiedTests=false
grep -a "DuplicateKeyException" /tmp/tp-4b1/t3c.log | head -1 | cut -c1-160
cp /tmp/tp-4b1/PR.good $R && diff /tmp/tp-4b1/PR.good $R && echo RESTORED
```

Kết quả đo trong bản sao: `Tests run: 2, Failures: 0, Errors: 2` với `DuplicateKeyException` (hai luồng cùng chèn, luồng thua ném lỗi thay vì chờ). Ghi kết quả thật của bạn vào ADR.

- [ ] **Step 9: ADR và commit**

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 3 – Miền thanh toán"; echo
echo "- Kết quả: $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/t3b.log | sed -E 's/^\[INFO\] //')"
echo "- ADR 0008 mục 4 không nói thứ tự kiểm tra. Đã chốt: hợp lệ hóa, chèn PENDING ON CONFLICT DO NOTHING, khóa dòng, kiểm số tiền/tiền tệ (PAYMENT_ID_REUSED) trước mọi trạng thái, rồi theo trạng thái. Bia mộ không có số tiền nên Charge muộn nhận PAYMENT_VOIDED; VOIDED từ PENDING cộng số tiền khác nhận PAYMENT_ID_REUSED (có test)."
echo "- INVALID_PAYMENT_REQUEST không tạo dòng. Token lạ hợp lệ tạo dòng DECLINED với failure_code INVALID_PAYMENT_TOKEN, nên gửi lại ra đúng trả lời đó. Token quá 50 ký tự hoặc có ký tự điều khiển là INVALID_PAYMENT_REQUEST vì cột varchar(50) không chứa được."
echo "- reason của Refund không bao giờ bị từ chối hay lưu, chỉ log cắt 50 ký tự. traceId bị bỏ ký tự điều khiển và cắt 100 ký tự trước khi vào DB; seat-inventory có cùng lỗ hổng tiềm ẩn (traceId và Unknown command type <type> được phản chiếu), ghi nhận, không sửa ở 4b-1."
echo "- Teeth (measured): bỏ ON CONFLICT DO NOTHING của insertPending làm cả hai test PaymentConcurrencyTest lỗi DuplicateKeyException."
} >> docs/adr/0009-phase4b1-deviations.md
graphify update . && git add -A services docs/adr graphify-out && git commit -m "feat(payment): add the payment domain with idempotent charge and refund

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```


### Task 4: Nửa trả lời của messaging và PaymentCompleter

Mục tiêu: (1) mọi `PaymentOutcome` thành đúng một dòng outbox trên `payment.replies` (key là `bookingId`, `Pending` không sinh dòng, thông báo lỗi cắt 200 ký tự, `traceId` bị chặn); (2) `PaymentCompleter` hoàn tất dòng `PENDING` đã đến hạn bằng cùng hàm quyết định của đường trực tiếp, trong một transaction `FOR UPDATE`, và trả lời qua cùng cổng; (3) `@Scheduled` thật sự chạy (4a có một mục UNVERIFIED về lịch này). **Lệch thứ tự so với đề bài:** nửa trả lời nằm ở đây, không ở Task 5, vì completer cần cổng trả lời và test của nó phải đọc dòng outbox thật.

**Files:** Create dưới `services/payment/src/main/java/dev/ticketpool/payment/`: `app/PaymentReplyPublisher.java`, `app/PaymentCompleter.java`, `config/CompleterScheduler.java`, `config/MessagingWiring.java`, `messaging/{PaymentMessages,OutboxPaymentReplyPublisher,PaymentTopicsConfig}.java`; test `{ReplyPublisherTest,PaymentCompleterTest,CompleterSchedulerTest}.java`; Modify `ArchitectureTest.java`.

- [ ] **Step 1: Viết test trước**

`ReplyPublisherTest.java` (mỗi loại kết quả thành đúng loại trả lời; `traceId` khổng lồ hoặc có NUL bị chặn; thông báo cắt 200):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.payment.app.PaymentFailure;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import dev.ticketpool.payment.messaging.PaymentMessages;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

class ReplyPublisherTest extends PaymentIntegrationTest {

  @Autowired PaymentReplyPublisher replies;
  @Autowired PlatformTransactionManager tm;

  private void publish(PaymentOutcome outcome, String traceId) {
    new TransactionTemplate(tm).executeWithoutResult(status -> replies.publish(outcome, traceId));
  }

  private Map<String, Object> only() {
    return jdbc.queryForMap("select type, message_key, topic, envelope->>'traceId' as trace_id, envelope->'payload'->>'code' as code, "
        + "envelope->'payload'->>'paymentRef' as ref from outbox");
  }

  @Test
  void everyOutcomeBecomesItsReplyTypeWithTheBookingIdAsKey() {
    UUID id = UUID.randomUUID();
    record Row(PaymentOutcome outcome, String type, String code, String ref) {}
    List<Row> rows = List.of(
        new Row(new Succeeded(id, "pay_0123456789ab"), "PaymentSucceeded", null, "pay_0123456789ab"),
        new Row(new Failed(id, PaymentFailure.CARD_DECLINED), "PaymentFailed", "CARD_DECLINED", null),
        new Row(new Refunded(id, "pay_0123456789ab"), "PaymentRefunded", null, "pay_0123456789ab"),
        new Row(new Refunded(id, null), "PaymentRefunded", null, null),
        new Row(new RefundFailed(id, PaymentFailure.REFUND_REJECTED), "RefundFailed", "REFUND_REJECTED", null));
    for (Row row : rows) {
      jdbc.execute("truncate table outbox");

      publish(row.outcome(), "trace-9");

      Map<String, Object> written = only();
      assertThat(written).containsEntry("type", row.type()).containsEntry("message_key", id.toString())
          .containsEntry("topic", "payment.replies").containsEntry("trace_id", "trace-9")
          .containsEntry("code", row.code()).containsEntry("ref", row.ref());
    }
  }

  @Test
  void aPendingOutcomeWritesNothing() {
    publish(new Pending(UUID.randomUUID()), "trace-9");

    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }

  @Test
  void aHugeOrNulTraceIdIsBoundedBeforeItReachesTheOutbox() {
    publish(new Succeeded(UUID.randomUUID(), "pay_0123456789ab"), "t\u0000" + "x".repeat(1_000_000));

    assertThat((String) only().get("trace_id")).hasSize(100).doesNotContain("\u0000");
  }

  @Test
  void aReplyMessageIsCutToTwoHundredCharacters() {
    UUID id = UUID.randomUUID();

    PaymentMessages.Failure failure = PaymentMessages.failure(id, "CODE", "x".repeat(5_000));

    assertThat(failure.message()).hasSize(200);
    assertThat(PaymentMessages.failure(id, PaymentFailure.CARD_DECLINED).message()).isEqualTo("The card was declined");
  }
}
```

`PaymentCompleterTest.java` (scheduler tắt; test gọi `completeDue()` tay; `test_slow` ở đây là 1 s):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentCompleter;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentService;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Scheduler tắt trong bộ test này; test gọi completeDue() tay. test_slow dùng độ trễ PT1S của PaymentIntegrationTest. */
class PaymentCompleterTest extends PaymentIntegrationTest {

  @Autowired PaymentService service;
  @Autowired PaymentCompleter completer;

  private UUID slowCharge() {
    UUID id = UUID.randomUUID();
    PaymentOutcome outcome = service.charge(new ChargeRequest(id, 2500L, "USD", "test_slow", "trace-slow"));
    assertThat(outcome).isEqualTo(new Pending(id));
    return id;
  }

  private String status(UUID id) {
    return jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, id);
  }

  private boolean due(UUID id) {
    return Boolean.TRUE.equals(jdbc.queryForObject("select complete_at <= now() from payment where booking_id = ?::uuid", Boolean.class, id));
  }

  private List<String> replyTypes() {
    return jdbc.queryForList("select type from outbox where topic = 'payment.replies' order by id", String.class);
  }

  @Test
  void aSlowChargeCompletesOnlyAfterItsLatencyAndRepliesOnce() {
    UUID id = slowCharge();

    assertThat(completer.completeDue()).isZero();
    assertThat(status(id)).isEqualTo("PENDING");
    assertThat(replyTypes()).isEmpty();

    await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100)).until(() -> completer.completeDue() == 1);

    String paymentRef = jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, id);
    assertThat(status(id)).isEqualTo("CHARGED");
    assertThat(replyTypes()).containsExactly("PaymentSucceeded");
    assertThat(jdbc.queryForObject("select envelope->'payload'->>'paymentRef' from outbox where topic = 'payment.replies'", String.class))
        .isEqualTo(paymentRef);
    assertThat(jdbc.queryForObject("select envelope->>'traceId' from outbox where topic = 'payment.replies'", String.class))
        .as("the asynchronous reply keeps the traceId of the command").isEqualTo("trace-slow");
    assertThat(completer.completeDue()).isZero();
    assertThat(replyTypes()).hasSize(1);
  }

  @Test
  void aRefundWhilePendingVoidsTheRowAndTheCompleterNeverChargesIt() {
    UUID id = slowCharge();
    assertThat(service.refund(id, "CANCELLED")).isInstanceOf(PaymentOutcome.Refunded.class);
    await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100)).until(() -> due(id));

    assertThat(completer.completeDue()).isZero();

    assertThat(status(id)).isEqualTo("VOIDED");
    assertThat(jdbc.queryForObject("select payment_ref from payment where booking_id = ?::uuid", String.class, id)).isNull();
    assertThat(replyTypes()).isEmpty();
  }
}
```

`CompleterSchedulerTest.java` (context riêng với scheduler BẬT và chu kỳ 0,1 s; không ai gọi `completeDue()`):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentService;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Scheduler BẬT (context riêng): không ai gọi completeDue(), @Scheduled phải tự hoàn tất dòng đến hạn. */
@SpringBootTest(properties = {"payment.slow-latency=PT1S", "payment.completer.interval=PT0.1S"})
@Import(TestcontainersConfig.class)
class CompleterSchedulerTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired PaymentService service;

  @BeforeEach
  void cleanDatabase() {
    jdbc.execute("truncate table payment, outbox, processed_messages");
  }

  @Test
  void theScheduledCompleterRepliesToASlowChargeByItself() throws Exception {
    UUID id = UUID.randomUUID();
    service.charge(new ChargeRequest(id, 2500L, "USD", "test_slow", null));

    await().atMost(Duration.ofSeconds(20)).until(() ->
        jdbc.queryForObject("select count(*) from outbox where type = 'PaymentSucceeded' and message_key = ?", Integer.class, id.toString()) == 1);

    Thread.sleep(1_000);
    assertThat(jdbc.queryForObject("select count(*) from outbox where message_key = ?", Integer.class, id.toString())).isEqualTo(1);
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, id)).isEqualTo("CHARGED");
  }
}
```

- [ ] **Step 2: Chạy, thấy đỏ**

```bash
bash /tmp/tp-4b1/mvnq.sh t4a -pl services/payment -am test -Dtest='ReplyPublisherTest,PaymentCompleterTest,CompleterSchedulerTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Mong đợi: `exit=1`, `COMPILATION ERROR` (chưa có `PaymentReplyPublisher`, `PaymentCompleter`).

- [ ] **Step 3: Hợp đồng thông điệp, cổng trả lời, topic, nối dây**

`messaging/PaymentMessages.java` (tên topic/type cố định; `amountMinor` là `Long` để thiếu trường thành null chứ không thành 0; **một** chỗ cắt thông báo 200 ký tự):

```java
package dev.ticketpool.payment.messaging;

import dev.ticketpool.payment.app.PaymentFailure;
import java.util.UUID;

/** Hợp đồng thông điệp của payment (ADR 0006 mục 4, ADR 0008 mục 3 và 4). Tên topic và type là chuỗi cố định. */
public final class PaymentMessages {

  public static final String COMMANDS = "payment.commands";
  public static final String REPLIES = "payment.replies";
  public static final String COMMANDS_DLT = COMMANDS + ".DLT";

  public static final String CHARGE_PAYMENT = "ChargePayment";
  public static final String REFUND_PAYMENT = "RefundPayment";

  public static final String PAYMENT_SUCCEEDED = "PaymentSucceeded";
  public static final String PAYMENT_FAILED = "PaymentFailed";
  public static final String PAYMENT_REFUNDED = "PaymentRefunded";
  public static final String REFUND_FAILED = "RefundFailed";

  public static final int MAX_REPLY_MESSAGE_LENGTH = 200;

  private PaymentMessages() {}

  /** amountMinor là Long để thiếu trường thành null (lỗi nghiệp vụ INVALID_PAYMENT_REQUEST), không thành 0. */
  public record ChargePayment(UUID bookingId, Long amountMinor, String currency, String paymentToken) {}

  public record RefundPayment(UUID bookingId, String reason) {}

  public record PaymentSucceededReply(UUID bookingId, String paymentRef) {}

  /** paymentRef null khi chưa từng tính tiền. */
  public record PaymentRefundedReply(UUID bookingId, String paymentRef) {}

  /** Dùng chung cho PaymentFailed và RefundFailed. */
  public record Failure(UUID bookingId, String code, String message) {}

  public static Failure failure(UUID bookingId, PaymentFailure failure) {
    return failure(bookingId, failure.name(), failure.message());
  }

  /** Cắt thông báo còn 200 ký tự: một dòng outbox không gửi được sẽ chặn cả relay (ADR 0006 mục 6). */
  public static Failure failure(UUID bookingId, String code, String message) {
    String bounded = message != null && message.length() > MAX_REPLY_MESSAGE_LENGTH
        ? message.substring(0, MAX_REPLY_MESSAGE_LENGTH)
        : message;
    return new Failure(bookingId, code, bounded);
  }
}
```

`app/PaymentReplyPublisher.java` (cổng ra, đặt ở `app` để miền không biết Kafka):

```java
package dev.ticketpool.payment.app;

/**
 * Cổng ra trả lời. Một lớp cài đặt duy nhất (messaging.OutboxPaymentReplyPublisher) ghi outbox trong CÙNG transaction
 * với bên gọi: handler (đường trực tiếp) và PaymentCompleter (đường bất đồng bộ) dùng chung, nên traceId được chặn và
 * thông báo lỗi được cắt ở đúng một chỗ. Pending không sinh trả lời.
 */
public interface PaymentReplyPublisher {

  void publish(PaymentOutcome outcome, String traceId);
}
```

`messaging/OutboxPaymentReplyPublisher.java` (cài đặt duy nhất; ghi outbox trong CÙNG transaction với bên gọi):

```java
package dev.ticketpool.payment.messaging;

import dev.ticketpool.messaging.OutboxWriter;
import dev.ticketpool.payment.app.Bounded;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentOutcome.Failed;
import dev.ticketpool.payment.app.PaymentOutcome.Pending;
import dev.ticketpool.payment.app.PaymentOutcome.RefundFailed;
import dev.ticketpool.payment.app.PaymentOutcome.Refunded;
import dev.ticketpool.payment.app.PaymentOutcome.Succeeded;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import org.springframework.stereotype.Component;

/** Ghi trả lời vào outbox, key = bookingId. Mỗi lệnh sinh đúng một trả lời, trừ Pending (completer sẽ trả sau). */
@Component
class OutboxPaymentReplyPublisher implements PaymentReplyPublisher {

  private final OutboxWriter outbox;

  OutboxPaymentReplyPublisher(OutboxWriter outbox) {
    this.outbox = outbox;
  }

  @Override
  public void publish(PaymentOutcome outcome, String traceId) {
    String trace = Bounded.text(traceId, Bounded.TRACE_ID_MAX);
    switch (outcome) {
      case Succeeded o -> write(o, PaymentMessages.PAYMENT_SUCCEEDED,
          new PaymentMessages.PaymentSucceededReply(o.bookingId(), o.paymentRef()), trace);
      case Failed o -> write(o, PaymentMessages.PAYMENT_FAILED, PaymentMessages.failure(o.bookingId(), o.failure()), trace);
      case Refunded o -> write(o, PaymentMessages.PAYMENT_REFUNDED,
          new PaymentMessages.PaymentRefundedReply(o.bookingId(), o.paymentRef()), trace);
      case RefundFailed o -> write(o, PaymentMessages.REFUND_FAILED, PaymentMessages.failure(o.bookingId(), o.failure()), trace);
      case Pending o -> { }
    }
  }

  private void write(PaymentOutcome outcome, String type, Object payload, String traceId) {
    outbox.write(PaymentMessages.REPLIES, type, outcome.bookingId().toString(), payload, traceId);
  }
}
```

`messaging/PaymentTopicsConfig.java` (topic khai báo tường minh, RF 1; broker không auto-create):

```java
package dev.ticketpool.payment.messaging;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Topic do payment sở hữu, khai báo tường minh, RF 1 (một broker). Broker không auto-create. */
@Configuration(proxyBeanMethods = false)
class PaymentTopicsConfig {

  @Bean
  NewTopic paymentCommandsTopic() {
    return TopicBuilder.name(PaymentMessages.COMMANDS).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic paymentRepliesTopic() {
    return TopicBuilder.name(PaymentMessages.REPLIES).partitions(3).replicas(1).build();
  }

  @Bean
  NewTopic paymentCommandsDeadLetterTopic() {
    return TopicBuilder.name(PaymentMessages.COMMANDS_DLT).partitions(1).replicas(1).build();
  }
}
```

`config/MessagingWiring.java` (nạp outbox, relay, inbox, bộ xử lý lỗi của thư viện; cần sẵn `JdbcClient`, `KafkaTemplate`, `PlatformTransactionManager` do Boot cấu hình):

```java
package dev.ticketpool.payment.config;

import dev.ticketpool.messaging.MessagingConfiguration;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;

@Configuration(proxyBeanMethods = false)
@Import(MessagingConfiguration.class)
class MessagingWiring {}
```

- [ ] **Step 4: Completer và lịch**

`app/PaymentCompleter.java` (mỗi nhịp một transaction: khóa lô dòng, quyết định bằng đúng hàm của `PaymentService`, trả lời; Refund khóa cùng dòng nên hai bên loại trừ nhau):

```java
package dev.ticketpool.payment.app;

import dev.ticketpool.payment.persistence.PaymentRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Hoàn tất các dòng PENDING đã đến hạn. Mỗi nhịp là MỘT transaction: khóa lô dòng (FOR UPDATE, chỉ dòng còn PENDING),
 * quyết định bằng đúng hàm của đường trực tiếp (PaymentService.complete) và ghi trả lời vào outbox. Refund khóa cùng
 * dòng nên hai bên loại trừ nhau: dòng đã VOIDED không bao giờ bị tính tiền.
 */
@Service
public class PaymentCompleter {

  public static final int BATCH = 50;

  private final PaymentRepository payments;
  private final PaymentService service;
  private final PaymentReplyPublisher replies;
  private final TransactionTemplate tx;

  public PaymentCompleter(PaymentRepository payments, PaymentService service, PaymentReplyPublisher replies,
      PlatformTransactionManager transactionManager) {
    this.payments = payments;
    this.service = service;
    this.replies = replies;
    this.tx = new TransactionTemplate(transactionManager);
  }

  /** Số dòng đã hoàn tất trong nhịp này (tối đa BATCH). */
  public int completeDue() {
    Integer completed = tx.execute(status -> {
      List<Payment> due = payments.lockDuePending(BATCH);
      for (Payment row : due) {
        replies.publish(service.complete(row), row.traceId());
      }
      return due.size();
    });
    return completed == null ? 0 : completed;
  }
}
```

`config/CompleterScheduler.java` (chu kỳ ISO-8601 `payment.completer.interval`, mặc định `PT0.5S`; lặp lại ngay nếu lô đầy; tắt được bằng `payment.completer.enabled=false` cho test):

```java
package dev.ticketpool.payment.config;

import dev.ticketpool.payment.app.PaymentCompleter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration(proxyBeanMethods = false)
@EnableScheduling
@ConditionalOnProperty(name = "payment.completer.enabled", havingValue = "true", matchIfMissing = true)
class CompleterScheduler {

  private final PaymentCompleter completer;

  CompleterScheduler(PaymentCompleter completer) {
    this.completer = completer;
  }

  @Scheduled(fixedDelayString = "${payment.completer.interval:PT0.5S}")
  void tick() {
    while (completer.completeDue() >= PaymentCompleter.BATCH) {
      // còn dòng đến hạn: hoàn tất tiếp ngay
    }
  }
}
```

Thêm luật ArchUnit: `messaging` chỉ dùng `app`, không chạm `persistence` hay jOOQ. Trong `ArchitectureTest.java` chèn trước luật `onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary`:

```java
  @ArchTest
  static final ArchRule messagingUsesAppOnly = noClasses()
      .that().resideInAPackage("..payment.messaging..")
      .should().dependOnClassesThat().resideInAnyPackage("..payment.persistence..", "..payment.jooq..");

```

- [ ] **Step 5: Chạy, thấy xanh**

```bash
bash /tmp/tp-4b1/mvnq.sh t4b -pl services/payment -am test -Dtest='ReplyPublisherTest,PaymentCompleterTest,CompleterSchedulerTest,ArchitectureTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Mong đợi: `Tests run: 12` (ReplyPublisher 4, Completer 2, Scheduler 1, Architecture 5), `BUILD SUCCESS`.

- [ ] **Step 6: Thử phá: bỏ điều kiện `status = PENDING` của `lockDuePending`** (dòng 62 của `PaymentRepository.java`; VOIDED **không** xóa `complete_at` nên điều kiện này là thứ duy nhất ngăn tính tiền dòng đã hoàn)

```bash
cd /d/project/TicketPool
R=services/payment/src/main/java/dev/ticketpool/payment/persistence/PaymentRepository.java
cp $R /tmp/tp-4b1/PR.good && sed -n '62p' $R
sed -i '62{/PAYMENT.STATUS.eq(PaymentStatus.PENDING.name())/s/.*/        .where(DSL.trueCondition())/}' $R
bash /tmp/tp-4b1/mvnq.sh t4c -pl services/payment -am test -Dtest=PaymentCompleterTest -Dsurefire.failIfNoSpecifiedTests=false
grep -aE "PaymentCompleterTest\.[a-zA-Z]+:[0-9]+" /tmp/tp-4b1/t4c.log | cut -c1-160
cp /tmp/tp-4b1/PR.good $R && diff /tmp/tp-4b1/PR.good $R && echo RESTORED
```

Dòng 62 in ra phải là `.where(PAYMENT.STATUS.eq(PaymentStatus.PENDING.name()))` (nếu khác, dừng: file không khớp kế hoạch). Kết quả đo trong bản sao: `Tests run: 2, Failures: 2`: `aRefundWhilePendingVoidsTheRowAndTheCompleterNeverChargesIt` (completer trả 1 thay vì 0) **và** `aSlowChargeCompletesOnlyAfterItsLatencyAndRepliesOnce` đều đỏ (dự đoán ban đầu chỉ test hoàn tiền đỏ; đo cho thấy cả hai). Ghi kết quả thật của bạn.

- [ ] **Step 7: ADR và commit**

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 4 – Nửa trả lời và completer"; echo
echo "- Kết quả: $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/t4b.log | sed -E 's/^\[INFO\] //')"
echo "- Lệch thứ tự so với đề bài: PaymentMessages, PaymentReplyPublisher, OutboxPaymentReplyPublisher, PaymentTopicsConfig và MessagingWiring nằm ở Task 4, vì completer cần cổng trả lời và test của nó đọc dòng outbox thật. Task 5 chỉ thêm nửa nhận lệnh."
echo "- Cổng PaymentReplyPublisher nằm ở app và chỉ có một cài đặt: chỗ duy nhất cắt thông báo 200 ký tự và chặn traceId, dùng chung cho handler và completer (ArchUnit giữ app không biết Kafka, jOOQ hay thư viện messaging)."
echo "- VOIDED không xóa complete_at, nên điều kiện status = PENDING trong lockDuePending là bảo vệ duy nhất; completer dùng FOR UPDATE thường như ADR 0008, không SKIP LOCKED (READ COMMITTED tính lại điều kiện sau khi chờ khóa)."
echo "- Teeth (measured): bỏ điều kiện status làm đỏ cả hai test của PaymentCompleterTest (dự đoán chỉ test hoàn tiền đỏ)."
echo "- @Scheduled được chứng minh bằng CompleterSchedulerTest (context riêng, completer.enabled=true, interval PT0.1S, không ai gọi completeDue)."
} >> docs/adr/0009-phase4b1-deviations.md
graphify update . && git add -A services docs/adr graphify-out && git commit -m "feat(payment): add reply publishing and the asynchronous payment completer

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```


### Task 5: Nửa nhận lệnh: handler, listener, test Kafka thật

Mục tiêu: `ChargePayment` và `RefundPayment` đi từ Kafka vào `PaymentService` và ra đúng một trả lời; lệnh trùng `messageId` không trả lời lần hai; lệnh không hiểu được đi thẳng `payment.commands.DLT` không trả lời; lỗi kỹ thuật rollback toàn bộ rồi retry, hết retry sang DLT không để lại tác dụng phụ; lỗi nghiệp vụ **không bao giờ** sang DLT.

**Savepoint `NESTED` của ADR 0007 có áp dụng không? Không.** Ở seat-inventory, `HoldService` ném lỗi nghiệp vụ nên phải chạy trong savepoint để transaction ngoài (inbox + trả lời) vẫn commit được. Ở payment, `PaymentService` **trả** kết quả (`PaymentOutcome`) thay vì ném; duy nhất một xung đột DB là `INSERT ... ON CONFLICT DO NOTHING`, không làm transaction Postgres rơi vào trạng thái aborted; mọi giá trị DB không chứa được (token quá 50 ký tự, ký tự điều khiển, `traceId` khổng lồ) bị chặn **trước** khi chạm DB, nên không có `DataIntegrityViolation` nào biến thành DLT-không-trả-lời (lỗi review số 2 của 4a). Bằng chứng: `aBusinessFailureCommitsTheFailureReplyAndTheInboxRow` và hai test `aTechnicalFailure...` dưới đây.

**Files:** Create `services/payment/src/main/java/dev/ticketpool/payment/messaging/{PaymentCommandHandler,PaymentCommandListener}.java`; test `services/payment/src/test/java/dev/ticketpool/payment/{PaymentCommandHandlerTest,PaymentCommandKafkaTest}.java`.

- [ ] **Step 1: Viết test trước**

`PaymentCommandHandlerTest.java` (gọi thẳng `handler.handle`; `@MockitoSpyBean` cho cổng trả lời để ép lỗi kỹ thuật sau khi service đã ghi dòng; ghi chú giới hạn đã biết về `messageId` tái sử dụng: ghi lại, không sửa):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.payment.app.PaymentCompleter;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import dev.ticketpool.payment.messaging.PaymentCommandHandler;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

class PaymentCommandHandlerTest extends PaymentIntegrationTest {

  @Autowired PaymentCommandHandler handler;
  @Autowired EnvelopeCodec codec;
  @Autowired PaymentCompleter completer;
  @MockitoSpyBean PaymentReplyPublisher replies;

  private Envelope command(UUID messageId, String type, UUID bookingId, Map<String, Object> payload) {
    return new Envelope(messageId, type, bookingId.toString(), Instant.now(), "trace-1", codec.toTree(payload));
  }

  private Envelope charge(UUID messageId, UUID bookingId, Object amount, String currency, String token) {
    Map<String, Object> payload = new HashMap<>(Map.of("bookingId", bookingId, "currency", currency));
    payload.put("amountMinor", amount);
    if (token != null) {
      payload.put("paymentToken", token);
    }
    return command(messageId, "ChargePayment", bookingId, payload);
  }

  private List<String> replyTypes(UUID bookingId) {
    return jdbc.queryForList("select type from outbox where topic = 'payment.replies' and message_key = ? order by id",
        String.class, bookingId.toString());
  }

  private String replyField(UUID bookingId, String field) {
    return jdbc.queryForObject("select envelope->'payload'->>? from outbox where topic = 'payment.replies' and message_key = ? "
        + "order by id desc limit 1", String.class, field, bookingId.toString());
  }

  private int inboxRows() {
    return jdbc.queryForObject("select count(*) from processed_messages", Integer.class);
  }

  @Test
  void aChargeYieldsOneSucceededReplyThatKeepsTheTraceId() {
    UUID booking = UUID.randomUUID();

    handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_ok"));

    assertThat(replyTypes(booking)).containsExactly("PaymentSucceeded");
    assertThat(replyField(booking, "paymentRef")).matches("pay_[0-9a-f]{12}");
    assertThat(jdbc.queryForObject("select envelope->>'traceId' from outbox", String.class)).isEqualTo("trace-1");
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void aBusinessFailureCommitsTheFailureReplyAndTheInboxRow() {
    UUID booking = UUID.randomUUID();

    handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_declined"));

    assertThat(replyTypes(booking)).containsExactly("PaymentFailed");
    assertThat(replyField(booking, "code")).isEqualTo("CARD_DECLINED");
    assertThat(inboxRows()).isEqualTo(1);
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, booking)).isEqualTo("DECLINED");
  }

  @Test
  void redeliveringTheSameMessageYieldsNoSecondReply() {
    UUID booking = UUID.randomUUID();
    Envelope cmd = charge(UUID.randomUUID(), booking, 2500, "USD", "test_ok");

    handler.handle(cmd);
    handler.handle(cmd);

    assertThat(replyTypes(booking)).hasSize(1);
    assertThat(inboxRows()).isEqualTo(1);
  }

  @Test
  void aSlowChargeRepliesNothingUntilTheCompleterRuns() {
    UUID booking = UUID.randomUUID();

    handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_slow"));

    assertThat(replyTypes(booking)).isEmpty();
    assertThat(inboxRows()).isEqualTo(1);
    await().atMost(Duration.ofSeconds(10)).pollInterval(Duration.ofMillis(100)).until(() -> completer.completeDue() == 1);
    assertThat(replyTypes(booking)).containsExactly("PaymentSucceeded");
  }

  @Test
  void aTechnicalFailureRollsBackTheInboxRowThePaymentRowAndTheReply() {
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("boom")).when(replies).publish(any(), any());

    assertThatThrownBy(() -> handler.handle(charge(UUID.randomUUID(), booking, 2500, "USD", "test_ok")))
        .isInstanceOf(IllegalStateException.class);

    assertThat(inboxRows()).isZero();
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
  }

  @Test
  void malformedCommandsAreRejectedWithoutATraceInTheInbox() {
    UUID booking = UUID.randomUUID();
    Envelope noBookingId = command(UUID.randomUUID(), "ChargePayment", booking, Map.of("amountMinor", 2500, "currency", "USD"));
    Envelope wrongKey = new Envelope(UUID.randomUUID(), "RefundPayment", UUID.randomUUID().toString(), Instant.now(), null,
        codec.toTree(Map.of("bookingId", booking)));
    Envelope unknownType = command(UUID.randomUUID(), "Bogus", booking, Map.of("bookingId", booking));

    for (Envelope bad : List.of(noBookingId, wrongKey, unknownType)) {
      assertThatThrownBy(() -> handler.handle(bad)).isInstanceOf(MalformedMessageException.class);
    }

    assertThat(inboxRows()).isZero();
    assertThat(replyTypes(booking)).isEmpty();
  }

  /** Giới hạn đã biết (ADR 0006 mục 6, ADR 0007), được ghi lại chứ không sửa: khóa inbox là (message_id, consumer). */
  @Test
  void reusingAMessageIdForAnotherBookingIsIgnoredWithoutAReply() {
    UUID messageId = UUID.randomUUID();
    UUID first = UUID.randomUUID();
    UUID second = UUID.randomUUID();

    handler.handle(charge(messageId, first, 2500, "USD", "test_ok"));
    handler.handle(charge(messageId, second, 2500, "USD", "test_ok"));

    assertThat(replyTypes(first)).containsExactly("PaymentSucceeded");
    assertThat(replyTypes(second)).isEmpty();
    assertThat(jdbc.queryForObject("select count(*) from payment where booking_id = ?::uuid", Integer.class, second)).isZero();
  }
}
```

`PaymentCommandKafkaTest.java` (Kafka thật, JSON thô để đổi tên trường làm test đỏ; token ~1 MB là bản của lỗi 4a "dòng outbox không gửi được chặn mọi thứ"):

```java
package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import dev.ticketpool.messaging.KafkaTestSupport;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.apache.kafka.clients.admin.TopicDescription;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Kafka thật, Postgres thật. Payload dựng bằng JSON thô để đổi tên trường làm test đỏ (ADR 0006 mục 10). */
class PaymentCommandKafkaTest extends PaymentIntegrationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  @MockitoSpyBean PaymentReplyPublisher publisher;

  @AfterEach
  void resetSpy() {
    reset(publisher);
  }

  private static String envelope(UUID messageId, String type, UUID bookingId, String payload) {
    return """
        {"messageId":"%s","type":"%s","key":"%s","occurredAt":"2026-12-22T10:00:00Z","traceId":"trace-1","payload":%s}
        """.formatted(messageId, type, bookingId, payload);
  }

  private static String chargePayload(UUID bookingId, String amountJson, String currency, String token) {
    String tokenPart = token == null ? "" : ",\"paymentToken\":\"" + token + "\"";
    return "{\"bookingId\":\"" + bookingId + "\",\"amountMinor\":" + amountJson + ",\"currency\":\"" + currency + "\"" + tokenPart + "}";
  }

  private static String refundPayload(UUID bookingId) {
    return "{\"bookingId\":\"" + bookingId + "\",\"reason\":\"CANCELLED\"}";
  }

  private static void send(UUID bookingId, String type, String payload) {
    KafkaTestSupport.send("payment.commands", bookingId.toString(), envelope(UUID.randomUUID(), type, bookingId, payload));
  }

  private static JsonNode parse(ConsumerRecord<String, String> record) {
    return JSON.readTree(record.value());
  }

  private static List<String> types(List<ConsumerRecord<String, String>> records) {
    return records.stream().map(r -> parse(r).get("type").asString()).toList();
  }

  private static String codeOf(ConsumerRecord<String, String> record) {
    return parse(record).get("payload").get("code").asString();
  }

  private List<ConsumerRecord<String, String>> replies(UUID bookingId, int atLeast) {
    return KafkaTestSupport.consumeKey("payment.replies", bookingId.toString(), atLeast, Duration.ofSeconds(1));
  }

  private static List<ConsumerRecord<String, String>> deadLetters(UUID bookingId, Duration quiet) {
    return KafkaTestSupport.consumeKey("payment.commands.DLT", bookingId.toString(), 0, quiet);
  }

  private void awaitInboxRows(int expected) {
    await().atMost(Duration.ofSeconds(10)).until(() -> jdbc.queryForObject("select count(*) from processed_messages", Integer.class) == expected);
  }

  @Test
  void aChargeCommandYieldsOnePaymentSucceededReplyThatKeepsTheTraceId() {
    UUID booking = UUID.randomUUID();

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> reply = replies(booking, 1);
    assertThat(reply).hasSize(1);
    JsonNode env = parse(reply.get(0));
    assertThat(env.get("type").asString()).isEqualTo("PaymentSucceeded");
    assertThat(env.get("traceId").asString()).isEqualTo("trace-1");
    assertThat(env.get("payload").get("bookingId").asString()).isEqualTo(booking.toString());
    assertThat(env.get("payload").get("paymentRef").asString()).matches("pay_[0-9a-f]{12}");
  }

  @Test
  void theLifecycleOfOneBookingChargeRefundRefundAgainThenALateCharge() {
    UUID booking = UUID.randomUUID();

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));
    send(booking, "RefundPayment", refundPayload(booking));
    send(booking, "RefundPayment", refundPayload(booking));
    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> all = replies(booking, 4);
    assertThat(types(all)).containsExactly("PaymentSucceeded", "PaymentRefunded", "PaymentRefunded", "PaymentFailed");
    String ref = parse(all.get(0)).get("payload").get("paymentRef").asString();
    assertThat(parse(all.get(1)).get("payload").get("paymentRef").asString()).isEqualTo(ref);
    assertThat(parse(all.get(2)).get("payload").get("paymentRef").asString()).isEqualTo(ref);
    assertThat(codeOf(all.get(3))).isEqualTo("PAYMENT_VOIDED");
  }

  @Test
  void aRefundBeforeAnyChargeRepliesRefundedAndTheChargeThatFollowsIsVoided() {
    UUID booking = UUID.randomUUID();

    send(booking, "RefundPayment", refundPayload(booking));
    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    List<ConsumerRecord<String, String>> all = replies(booking, 2);
    assertThat(types(all)).containsExactly("PaymentRefunded", "PaymentFailed");
    assertThat(codeOf(all.get(1))).isEqualTo("PAYMENT_VOIDED");
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, booking)).isEqualTo("VOIDED");
  }

  @Test
  void aRejectedRefundIsARefundFailedReplyAndTheMoneyStaysCharged() {
    UUID booking = UUID.randomUUID();

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_refund_fails"));
    send(booking, "RefundPayment", refundPayload(booking));

    List<ConsumerRecord<String, String>> all = replies(booking, 2);
    assertThat(types(all)).containsExactly("PaymentSucceeded", "RefundFailed");
    assertThat(codeOf(all.get(1))).isEqualTo("REFUND_REJECTED");
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, booking)).isEqualTo("CHARGED");
  }

  @Test
  void theSameMessageDeliveredTwiceProducesOneReply() {
    UUID booking = UUID.randomUUID();
    String cmd = envelope(UUID.randomUUID(), "ChargePayment", booking, chargePayload(booking, "2500", "USD", "test_ok"));

    KafkaTestSupport.send("payment.commands", booking.toString(), cmd);
    KafkaTestSupport.send("payment.commands", booking.toString(), cmd);

    assertThat(replies(booking, 1)).hasSize(1);
    awaitInboxRows(1);
  }

  /** Quy tắc nghiệp vụ (ADR 0006 mục 7): lỗi nghiệp vụ là trả lời, không bao giờ sang DLT. Quiet 6 s dài hơn toàn bộ backoff (2 x 1 s). */
  @Test
  void everyBusinessFailureIsOneReplyAndNeverReachesTheDeadLetterTopic() {
    UUID declined = UUID.randomUUID();
    UUID unknown = UUID.randomUUID();
    UUID invalid = UUID.randomUUID();
    UUID nulToken = UUID.randomUUID();
    UUID voided = UUID.randomUUID();
    UUID reused = UUID.randomUUID();
    send(declined, "ChargePayment", chargePayload(declined, "2500", "USD", "test_declined"));
    send(unknown, "ChargePayment", chargePayload(unknown, "2500", "USD", "tok_made_up"));
    send(invalid, "ChargePayment", chargePayload(invalid, "-123456789", "usd", "test_ok"));
    send(nulToken, "ChargePayment", chargePayload(nulToken, "2500", "USD", "tok\\u0000x"));
    send(voided, "RefundPayment", refundPayload(voided));
    send(voided, "ChargePayment", chargePayload(voided, "2500", "USD", "test_ok"));
    send(reused, "ChargePayment", chargePayload(reused, "2500", "USD", "test_ok"));
    send(reused, "ChargePayment", chargePayload(reused, "2600", "USD", "test_ok"));

    assertThat(codeOf(replies(declined, 1).get(0))).isEqualTo("CARD_DECLINED");
    assertThat(codeOf(replies(unknown, 1).get(0))).isEqualTo("INVALID_PAYMENT_TOKEN");
    assertThat(codeOf(replies(invalid, 1).get(0))).isEqualTo("INVALID_PAYMENT_REQUEST");
    assertThat(replies(invalid, 1).get(0).value()).doesNotContain("123456789").doesNotContain("usd");
    assertThat(codeOf(replies(nulToken, 1).get(0))).isEqualTo("INVALID_PAYMENT_REQUEST");
    assertThat(types(replies(voided, 2))).containsExactly("PaymentRefunded", "PaymentFailed");
    List<ConsumerRecord<String, String>> reusedReplies = replies(reused, 2);
    assertThat(types(reusedReplies)).containsExactly("PaymentSucceeded", "PaymentFailed");
    assertThat(codeOf(reusedReplies.get(1))).isEqualTo("PAYMENT_ID_REUSED");

    for (UUID booking : List.of(declined, unknown, invalid, nulToken, voided, reused)) {
      assertThat(deadLetters(booking, Duration.ofSeconds(6))).as("DLT records for booking %s", booking).isEmpty();
    }
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(8);
  }

  /** Một paymentToken ~1 MB (lệnh vẫn lọt broker) không được phản chiếu vào trả lời: dòng outbox không gửi được sẽ chặn relay mãi mãi (ADR 0006 mục 6). */
  @Test
  void anOversizedTokenYieldsOneSmallReplyThatIsSentAndDoesNotBlockTheOutbox() {
    UUID huge = UUID.randomUUID();
    send(huge, "ChargePayment", chargePayload(huge, "2500", "USD", "x".repeat(1_048_000)));

    List<ConsumerRecord<String, String>> hugeReply = replies(huge, 1);
    assertThat(types(hugeReply)).containsExactly("PaymentFailed");
    assertThat(codeOf(hugeReply.get(0))).isEqualTo("INVALID_PAYMENT_REQUEST");
    assertThat(hugeReply.get(0).value().length()).isLessThan(2_000);

    UUID next = UUID.randomUUID();
    send(next, "ChargePayment", chargePayload(next, "2500", "USD", "test_ok"));
    assertThat(types(replies(next, 1))).containsExactly("PaymentSucceeded");
    await().atMost(Duration.ofSeconds(10)).until(() ->
        jdbc.queryForObject("select count(*) from outbox where sent_at is null", Integer.class) == 0);
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isEqualTo(2);
  }

  @Test
  void commandsThatCannotBeUnderstoodGoStraightToTheDeadLetterTopicWithNoReplyAndDoNotBlockTheNextOne() {
    UUID notJson = UUID.randomUUID();
    UUID noBookingId = UUID.randomUUID();
    UUID wrongAmountType = UUID.randomUUID();
    UUID unknownType = UUID.randomUUID();
    UUID good = UUID.randomUUID();

    KafkaTestSupport.send("payment.commands", notJson.toString(), "this is not json");
    KafkaTestSupport.send("payment.commands", noBookingId.toString(), envelope(UUID.randomUUID(), "ChargePayment", noBookingId,
        "{\"amountMinor\":2500,\"currency\":\"USD\"}"));
    send(wrongAmountType, "ChargePayment", chargePayload(wrongAmountType, "\"abc\"", "USD", "test_ok"));
    send(unknownType, "Bogus", "{\"bookingId\":\"" + unknownType + "\"}");
    send(good, "ChargePayment", chargePayload(good, "2500", "USD", "test_ok"));

    assertThat(types(replies(good, 1))).containsExactly("PaymentSucceeded");
    for (UUID bad : List.of(notJson, noBookingId, wrongAmountType, unknownType)) {
      assertThat(KafkaTestSupport.consumeKey("payment.commands.DLT", bad.toString(), 1, Duration.ZERO)).as("DLT for %s", bad).hasSize(1);
      assertThat(replies(bad, 0)).as("reply for %s", bad).isEmpty();
    }
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(1);
  }

  @Test
  void aTechnicalFailureIsRetriedAndRolledBackSoTheReplyAppearsOnce() {
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("boom 1")).doThrow(new IllegalStateException("boom 2")).doCallRealMethod()
        .when(publisher).publish(any(), any());

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    assertThat(types(replies(booking, 1))).containsExactly("PaymentSucceeded");
    verify(publisher, times(3)).publish(any(), any());
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isEqualTo(1);
    assertThat(jdbc.queryForObject("select count(*) from payment where booking_id = ?::uuid", Integer.class, booking)).isEqualTo(1);
  }

  @Test
  void aTechnicalFailureThatNeverClearsEndsInTheDeadLetterTopicWithNoSideEffects() {
    UUID booking = UUID.randomUUID();
    doThrow(new IllegalStateException("always")).when(publisher).publish(any(), any());

    send(booking, "ChargePayment", chargePayload(booking, "2500", "USD", "test_ok"));

    assertThat(KafkaTestSupport.consumeKey("payment.commands.DLT", booking.toString(), 1, Duration.ZERO)).hasSize(1);
    assertThat(jdbc.queryForObject("select count(*) from payment", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from processed_messages", Integer.class)).isZero();
    assertThat(jdbc.queryForObject("select count(*) from outbox", Integer.class)).isZero();
    verify(publisher, times(3)).publish(any(), any());
  }

  @Test
  void topicsAreDeclaredWithReplicationFactorOneAndNothingAutoCreates() throws Exception {
    try (var admin = KafkaTestSupport.admin()) {
      var described = admin.describeTopics(List.of("payment.commands", "payment.replies", "payment.commands.DLT")).allTopicNames().get();
      for (TopicDescription d : described.values()) {
        assertThat(d.partitions().get(0).replicas()).as(d.name()).hasSize(1);
      }
      assertThat(described.get("payment.commands").partitions()).hasSize(3);
      assertThat(described.get("payment.replies").partitions()).hasSize(3);
      assertThat(described.get("payment.commands.DLT").partitions()).hasSize(1);
    }
  }
}
```

- [ ] **Step 2: Chạy, thấy đỏ**

```bash
bash /tmp/tp-4b1/mvnq.sh t5a -pl services/payment -am test -Dtest='PaymentCommandHandlerTest,PaymentCommandKafkaTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Mong đợi: `exit=1`, `COMPILATION ERROR` (chưa có `PaymentCommandHandler`).

- [ ] **Step 3: Handler và listener**

`messaging/PaymentCommandHandler.java` (một transaction: inbox, service, trả lời; thông báo của exception **không** chứa dữ liệu từ client):

```java
package dev.ticketpool.payment.messaging;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.payment.app.Bounded;
import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentOutcome;
import dev.ticketpool.payment.app.PaymentReplyPublisher;
import dev.ticketpool.payment.app.PaymentService;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Xử lý một lệnh trong MỘT transaction: dòng inbox, PaymentService và trả lời. Lỗi nghiệp vụ là giá trị
 * PaymentOutcome nên transaction VẪN commit (không cần savepoint NESTED như seat-inventory); lỗi kỹ thuật bay ra
 * ngoài, rollback tất cả (kể cả dòng inbox) để consumer retry rồi DLT. Message của exception không chứa dữ liệu client.
 */
@Component
public class PaymentCommandHandler {

  static final String CONSUMER = PaymentMessages.COMMANDS;

  private static final Logger log = LoggerFactory.getLogger(PaymentCommandHandler.class);

  private final PaymentService payments;
  private final Inbox inbox;
  private final EnvelopeCodec codec;
  private final PaymentReplyPublisher replies;
  private final TransactionTemplate tx;

  PaymentCommandHandler(PaymentService payments, Inbox inbox, EnvelopeCodec codec, PaymentReplyPublisher replies,
      PlatformTransactionManager transactionManager) {
    this.payments = payments;
    this.inbox = inbox;
    this.codec = codec;
    this.replies = replies;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public void handle(Envelope envelope) {
    tx.executeWithoutResult(status -> {
      if (!inbox.firstDelivery(envelope.messageId(), CONSUMER)) {
        log.info("Duplicate delivery of {} {} ignored", Bounded.text(envelope.type(), 50), envelope.messageId());
        return;
      }
      switch (envelope.type()) {
        case PaymentMessages.CHARGE_PAYMENT -> charge(envelope);
        case PaymentMessages.REFUND_PAYMENT -> refund(envelope);
        default -> throw new MalformedMessageException("Unknown command type");
      }
    });
  }

  private void charge(Envelope envelope) {
    PaymentMessages.ChargePayment cmd = codec.payload(envelope, PaymentMessages.ChargePayment.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    PaymentOutcome outcome = payments.charge(
        new ChargeRequest(bookingId, cmd.amountMinor(), cmd.currency(), cmd.paymentToken(), envelope.traceId()));
    replies.publish(outcome, envelope.traceId());
  }

  private void refund(Envelope envelope) {
    PaymentMessages.RefundPayment cmd = codec.payload(envelope, PaymentMessages.RefundPayment.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    replies.publish(payments.refund(bookingId, cmd.reason()), envelope.traceId());
  }

  private static UUID requireBookingId(Envelope envelope, UUID bookingId) {
    if (bookingId == null || !bookingId.toString().equals(envelope.key())) {
      throw new MalformedMessageException("Envelope key must equal the bookingId in the payload");
    }
    return bookingId;
  }
}
```

`messaging/PaymentCommandListener.java` (`groupId = "payment"`, id cố định):

```java
package dev.ticketpool.payment.messaging;

import dev.ticketpool.messaging.EnvelopeCodec;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PaymentCommandListener {

  private final PaymentCommandHandler handler;
  private final EnvelopeCodec codec;

  PaymentCommandListener(PaymentCommandHandler handler, EnvelopeCodec codec) {
    this.handler = handler;
    this.codec = codec;
  }

  @KafkaListener(id = "payment-commands", topics = PaymentMessages.COMMANDS, groupId = "payment")
  void onCommand(ConsumerRecord<String, String> record) {
    handler.handle(codec.read(record.value()));
  }
}
```

- [ ] **Step 4: Chạy, thấy xanh**

```bash
bash /tmp/tp-4b1/mvnq.sh t5b -pl services/payment -am test -Dtest='PaymentCommandHandlerTest,PaymentCommandKafkaTest' -Dsurefire.failIfNoSpecifiedTests=false
```

Mong đợi: `Tests run: 18` (Handler 7, Kafka 11), `BUILD SUCCESS`.

- [ ] **Step 5: Toàn module, ba lần (độ ổn định)**

```bash
bash /tmp/tp-4b1/mvnq.sh t5c -pl services/payment -am test
bash /tmp/tp-4b1/mvnq.sh t5d -pl services/payment -am test -Dtest='dev/ticketpool/payment/*Test' -Dsurefire.failIfNoSpecifiedTests=false
bash /tmp/tp-4b1/mvnq.sh t5e -pl services/payment -am test -Dtest='dev/ticketpool/payment/*Test' -Dsurefire.failIfNoSpecifiedTests=false
grep -aE "Tests run:.*in dev.ticketpool.payment" /tmp/tp-4b1/t5c.log | sed -E 's/.*Tests run: ([0-9]+), Failures: ([0-9]+), Errors: ([0-9]+).*in dev.ticketpool.payment.(.*)/\4 run=\1 fail=\2 err=\3/'
```

Mong đợi: lần đầu hai dòng `Tests run:` (libs/messaging `25`, payment `79`), hai lần sau chỉ payment `79`; mọi lần `BUILD SUCCESS`. Bảng theo lớp: CompleterSchedulerTest 1, MessagingSchemaDriftTest 1, PaymentCommandHandlerTest 7, PaymentCommandKafkaTest 11, PaymentCompleterTest 2, PaymentConcurrencyTest 2, PaymentDecisionTest 11, PaymentServiceTest 32, ReplyPublisherTest 4, SecurityTest 3, ArchitectureTest 5. Một lần đỏ ngẫu nhiên là **phát hiện về độ ổn định**: ghi vào ADR và điều tra (nghi ngờ đầu tiên: nhiều context test cùng group Kafka `payment` giành partition của nhau), không chạy lại cho đến khi xanh rồi tuyên bố xong.

- [ ] **Step 6: Thử phá: bỏ giới hạn 50 ký tự của token** (bản của lỗi 4a)

```bash
cd /d/project/TicketPool
S=services/payment/src/main/java/dev/ticketpool/payment/app/PaymentService.java
cp $S /tmp/tp-4b1/PS.good && grep -c "token.length() <= MAX_TOKEN_LENGTH && " $S
sed -i 's/token.length() <= MAX_TOKEN_LENGTH && //' $S
bash /tmp/tp-4b1/mvnq.sh t5f -pl services/payment -am test -Dtest='PaymentCommandKafkaTest#anOversizedToken*+everyBusinessFailure*' -Dsurefire.failIfNoSpecifiedTests=false
grep -aE "PaymentCommandKafkaTest\.[a-zA-Z]+:[0-9]+" /tmp/tp-4b1/t5f.log | cut -c1-200
cp /tmp/tp-4b1/PS.good $S && diff /tmp/tp-4b1/PS.good $S && echo RESTORED
```

Dòng `grep -c` đầu phải in `1`. Kết quả đo trong bản sao: `Tests run: 2, Failures: 1`: `anOversizedTokenYieldsOneSmallReplyThatIsSentAndDoesNotBlockTheOutbox` đỏ ở khẳng định đầu tiên (trả lời không bao giờ tới vì lệnh sang DLT), `everyBusinessFailure...` vẫn xanh (không dùng token lớn). Test chạy ~30 s vì `consumeKey` chờ.

- [ ] **Step 7: ADR và commit**

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 5 – Nửa nhận lệnh"; echo
echo "- Kết quả toàn module (lần 1): $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/t5c.log | sed -E 's/^\[INFO\] //' | tr '\n' ';') lần 2: $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/t5d.log | sed -E 's/^\[INFO\] //' | tail -1); lần 3: $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/t5e.log | sed -E 's/^\[INFO\] //' | tail -1)"
echo "- Savepoint NESTED của ADR 0007 KHÔNG áp dụng cho payment: PaymentService trả PaymentOutcome thay vì ném lỗi nghiệp vụ; xung đột DB duy nhất là ON CONFLICT DO NOTHING (không làm aborted transaction Postgres); mọi giá trị DB không chứa được bị chặn trước khi chạm DB nên không có DataIntegrityViolation nào thành DLT không trả lời (lỗi review số 2 của 4a)."
echo "- Teeth (measured): bỏ giới hạn 50 ký tự của token làm đỏ test token ~1 MB (không có trả lời; lệnh sang DLT)."
echo "- Giới hạn đã biết, ghi nhận và không sửa: (1) khóa inbox là (message_id, consumer) nên tái sử dụng messageId cho booking khác bị bỏ qua không trả lời (có test ghi lại hành vi); (2) amountMinor sai kiểu JSON (chuỗi không phải số) là MalformedMessageException: sang DLT, không trả lời (có test); (3) thông điệp hỏng gần 1 MB có thể làm DLT publish thất bại vì header exception cộng giá trị gốc vượt max.request.size (inferred từ cách DeadLetterPublishingRecoverer thêm header, chưa đo; rủi ro nằm ở handler của thư viện, dùng chung với seat-inventory)."
echo "- Cơ chế vì sao nhiều context test cùng group Kafka không giành partition của nhau chưa được kiểm (inferred: Spring Framework 7 tạm dừng context cache không dùng); bằng chứng duy nhất là bộ test xanh nhiều lần."
} >> docs/adr/0009-phase4b1-deviations.md
graphify update . && git add -A services docs/adr graphify-out && git commit -m "feat(payment): consume payment commands with inbox, replies and dead-lettering

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```


### Task 6: Đóng gói: Dockerfile, compose, workflow

Mục tiêu: payment chạy được trong Compose (`127.0.0.1:<cổng>:8083`, `mem_limit: 512m`, cùng `JAVA_OPTS` với seat-inventory), CI riêng, và **cả bốn image build được từ một checkout sạch** (cổng kiểm của bài học 4a: quên `COPY` pom của module mới làm hỏng image của mọi service).

**Files:** Create `services/payment/Dockerfile`, `.github/workflows/payment.yml`; Modify `deploy/compose/compose.yaml`, `docs/adr/0009-phase4b1-deviations.md`. (Ba Dockerfile cũ đã sửa ở Task 2.)

- [ ] **Step 1: Dockerfile** (giống seat-inventory: build nhiều tầng, user không phải root, `apt-get upgrade` để Trivy không báo lỗi HIGH đã có bản vá; `COPY` pom của đủ bốn module vì pom gốc liệt kê cả bốn)

```dockerfile
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /src
COPY pom.xml .
COPY libs/messaging/pom.xml libs/messaging/pom.xml
COPY services/gateway/pom.xml services/gateway/pom.xml
COPY services/event-catalog/pom.xml services/event-catalog/pom.xml
COPY services/seat-inventory/pom.xml services/seat-inventory/pom.xml
COPY services/payment/pom.xml services/payment/pom.xml
COPY libs/messaging libs/messaging
COPY services/payment services/payment
RUN mvn -q -B -pl services/payment -am package -DskipTests

FROM eclipse-temurin:25-jre
RUN apt-get update && apt-get -y upgrade && rm -rf /var/lib/apt/lists/* /usr/bin/pebble \
 && useradd --system --uid 10001 app
USER app
WORKDIR /app
COPY --from=build /src/services/payment/target/payment-*.jar app.jar
ENV JAVA_OPTS="-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=75"
EXPOSE 8083
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
```

- [ ] **Step 2: Compose.** Chèn khối sau vào `deploy/compose/compose.yaml` ngay trước dòng `  gateway:` (sau khối `seat-inventory`). Payment không có JWT nên không phụ thuộc Keycloak, và không gateway nào trỏ tới nó ở 4b-1. Cổng host đọc biến `PAYMENT_HOST_PORT` (mặc định 8083; máy dev này có container khác giữ 8083, xem Task 0):

```yaml
  payment:
    build:
      context: ../..
      dockerfile: services/payment/Dockerfile
    profiles: [core, full]
    environment:
      DB_URL: jdbc:postgresql://postgres:5432/payment
      DB_USER: payment
      DB_PASSWORD: payment-dev
      KAFKA_BOOTSTRAP_SERVERS: kafka:19092
      JAVA_OPTS: -XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx128m -XX:MaxDirectMemorySize=64m
    restart: on-failure
    depends_on:
      postgres: { condition: service_healthy }
      kafka: { condition: service_healthy }
    ports: ["127.0.0.1:${PAYMENT_HOST_PORT:-8083}:8083"]
    mem_limit: 512m
```

```bash
cd /d/project/TicketPool && docker compose --env-file .env -f deploy/compose/compose.yaml config -q && echo CONFIG_OK
docker compose --env-file .env -f deploy/compose/compose.yaml --profile core config --services | sort | tr '\n' ' '
```

Mong đợi: `CONFIG_OK` rồi danh sách có `payment` (cùng event-catalog, gateway, kafka, keycloak, postgres, redis, seat-inventory).

- [ ] **Step 3: Workflow.** Mô phỏng `seat-inventory.yml`: cùng SHA đã ghim của `actions/checkout` và `actions/setup-java` (chép nguyên từ file đó), không có bước `pacts` (payment không có pact ở 4b-1), `paths` có `libs/**` vì thư viện chia sẻ:

```yaml
name: payment
on:
  push:
    branches: [main, master]
    paths: ['services/payment/**', 'libs/**', 'pom.xml', '.github/workflows/payment.yml']
  pull_request:
    paths: ['services/payment/**', 'libs/**', 'pom.xml', '.github/workflows/payment.yml']
permissions:
  contents: read
jobs:
  build:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@11d5960a326750d5838078e36cf38b85af677262 # v4
      - uses: actions/setup-java@cf277c60eb25467037889841efdb72551f06f6c3 # v4
        with: { distribution: temurin, java-version: '25', cache: maven }
      - run: mvn -B -pl services/payment -am verify
      - run: docker build -f services/payment/Dockerfile -t ticketpool/payment:ci .
      - name: trivy image scan
        run: docker run --rm -v /var/run/docker.sock:/var/run/docker.sock ghcr.io/aquasecurity/trivy:0.77.0 image --severity CRITICAL,HIGH --exit-code 1 --ignore-unfixed ticketpool/payment:ci
```

- [ ] **Step 4: actionlint** (cần `MSYS_NO_PATHCONV=1` và đường dẫn file tường minh; không có `.git` trong thư mục mount thì actionlint báo "no project was found")

```bash
cd /d/project/TicketPool
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W):/repo" -w /repo rhysd/actionlint:latest .github/workflows/payment.yml .github/workflows/seat-inventory.yml .github/workflows/gateway.yml .github/workflows/event-catalog.yml; echo "positive_exit=$?"
printf 'name: x\non: push\njobs:\n  b:\n    runs-on: ubuntu-latest\n    steps:\n      - run: echo ${{ github.bogus }}\n' > .github/workflows/zz-bad.yml
MSYS_NO_PATHCONV=1 docker run --rm -v "$(pwd -W):/repo" -w /repo rhysd/actionlint:latest .github/workflows/zz-bad.yml | head -2 | cut -c1-120
rm .github/workflows/zz-bad.yml && git status --short
```

Mong đợi: `positive_exit=0` không có dòng lỗi; file cố ý sai bị báo `property "bogus" is not defined` (đó là bằng chứng actionlint có răng); `git status` chỉ còn Dockerfile, compose và workflow mới. Đã đo trong bản sao: actionlint 1.7.12, exit 0 cho workflow thật, exit 1 cho file sai.

- [ ] **Step 5: Các workflow cũ vẫn chạy khi thư viện hoặc pom gốc đổi** (Task 1 sửa `libs/**`, Task 2 sửa `pom.xml` gốc và ba Dockerfile)

```bash
cd /d/project/TicketPool && for f in gateway event-catalog seat-inventory payment; do echo "$f libs=$(grep -c "'libs/\*\*'" .github/workflows/$f.yml) pom=$(grep -c "'pom.xml'" .github/workflows/$f.yml)"; done
```

Mong đợi: mỗi dòng `libs=2 pom=2` (một lần cho `push`, một lần cho `pull_request`). Workflow cũ chỉ kích hoạt theo `paths`; Dockerfile của chúng nằm trong `services/<tên>/` nên đã được phủ. Không thêm `services/payment/**` vào workflow nào khác.

- [ ] **Step 6: Commit**

```bash
cd /d/project/TicketPool && graphify update . && git add services/payment/Dockerfile .github/workflows/payment.yml deploy/compose/compose.yaml graphify-out && git commit -m "build(payment): add Dockerfile, compose service and CI workflow

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

- [ ] **Step 7: Cổng kiểm: bốn image từ checkout sạch** (đã commit, không có `target/`, không có file chưa theo dõi; mỗi image 36 đến 62 giây đo trong bản sao)

```bash
cd /d/project/TicketPool && git worktree add --detach /tmp/tp-4b1/wt HEAD
cd /tmp/tp-4b1/wt
for s in gateway event-catalog seat-inventory payment; do
  s0=$(date +%s); docker build -f services/$s/Dockerfile -t ticketpool/$s:gate . > /tmp/tp-4b1/img-$s.log 2>&1; echo "$s exit=$? $(( $(date +%s) - s0 ))s"
done
docker images --format '{{.Repository}}:{{.Tag}} {{.Size}}' | grep ':gate'
```

Mong đợi: bốn dòng `exit=0` và bốn image `ticketpool/<tên>:gate` (khoảng 480 MB mỗi cái). Lỗi `Child module /src/services/payment ... does not exist` nghĩa là một Dockerfile thiếu dòng `COPY services/payment/pom.xml`: sửa ở Task 2 rồi commit lại. Dọn:

```bash
cd /d/project/TicketPool && docker rmi ticketpool/gateway:gate ticketpool/event-catalog:gate ticketpool/seat-inventory:gate ticketpool/payment:gate >/dev/null
git worktree remove --force /tmp/tp-4b1/wt && git worktree list | wc -l && git status --short | wc -l
```

Mong đợi: `1` (chỉ còn worktree chính) và `0`.

- [ ] **Step 8: ADR và commit**

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 6 – Đóng gói"; echo
echo "- Cổng kiểm bốn image từ worktree sạch của HEAD (exit và thời gian in ở Step 7; log ở /tmp/tp-4b1/img-<tên>.log): gateway, event-catalog, seat-inventory, payment đều build được. payment dùng EXPOSE 8083, JAVA_OPTS giống seat-inventory."
echo "- Lệch so với ADR 0008: cổng host của payment đọc biến PAYMENT_HOST_PORT (mặc định 8083) vì máy dev có container khác (ziptrip-group) giữ 0.0.0.0:8083 (measured). Không ảnh hưởng cổng trong container."
echo "- payment.yml không có bước pacts (payment không có pact ở 4b-1). actionlint 1.7.12: exit 0 cho workflow thật, báo lỗi cho file cố ý sai (measured). Workflow chưa chạy trên GitHub (UNVERIFIED, như các giai đoạn trước)."
echo "- compose: payment không phụ thuộc Keycloak hay event-catalog; depends_on postgres và kafka healthy, restart on-failure (Kafka không auto-create topic nên payment có thể thử lại khi broker chưa sẵn sàng)."
} >> docs/adr/0009-phase4b1-deviations.md
graphify update . && git add docs/adr graphify-out && git commit -m "docs(adr): record the payment packaging gate

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```


### Task 7: verify-phase4b1.sh và đo bộ nhớ

Mục tiêu: một script chạy lại được kiểm payment end-to-end qua Kafka thật trong Compose, in `PASS phase 4b-1 payment`; rồi đo bộ nhớ payment theo đúng phương pháp của dòng 4a trong `docs/runbooks/resource-baseline.md` và áp quy tắc 80% (409,6 MiB của 512 MiB).

**Files:** Create `scripts/verify-phase4b1.sh`; Modify `docs/runbooks/resource-baseline.md`, `docs/adr/0009-phase4b1-deviations.md`

Script mô phỏng `scripts/verify-phase4a.sh` (console producer/consumer chạy bằng `docker compose exec`, `env MSYS_NO_PATHCONV=1`, node để dựng/đọc JSON) với ba khác biệt đã đo: (1) gửi **cả lô** lệnh trong một lần chạy producer (thứ tự cùng key được giữ), vì mỗi lần chạy JVM của công cụ console tốn nhiều giây; (2) đọc `payment.replies` một hoặc hai lần cho cả lô; (3) kiểm "H còn PENDING và chưa có dòng outbox" bằng `psql` **trước** lần đọc Kafka chậm, vì `test_slow` mặc định 15 s và lần đọc kéo dài hơn thế (bản đầu của script đỏ đúng vì chuyện này, đo được: H đã được tính tiền khi đọc xong). Các kịch bản: A vòng đời đầy đủ (tính tiền, gửi lại, hoàn tiền, hoàn tiền lại, tính tiền muộn); B thẻ bị từ chối và gửi lại; C token lạ; D số tiền âm không bị phản chiếu và không tạo dòng; E `test_refund_fails`; F hoàn tiền trước tính tiền; G khác số tiền; H `test_slow` hoàn tất bởi completer; I `test_slow` rồi hoàn tiền khi còn `PENDING` (completer không bao giờ tính tiền); J lệnh thiếu `bookingId` vào DLT đúng một bản ghi; ngoài ra `/actuator/health` 200 và đường lạ 403. Không kiểm `test_random` (ngẫu nhiên, đã có test đơn vị với bộ sinh cố định) và từng dòng bảng idempotency (đã có `PaymentServiceTest`).

- [ ] **Step 1: Tạo script** `scripts/verify-phase4b1.sh` (phải là LF: `.gitattributes` của repo chỉ có quy tắc cho `pacts/*.json`, không ép `*.sh`, nên kiểm bằng lệnh ngay dưới; script bash có CRLF sẽ hỏng ở `set -euo pipefail`):

```bash
#!/usr/bin/env bash
# Kiểm giai đoạn 4b-1 end-to-end qua Kafka thật trong Compose: gửi lệnh bằng console producer, đọc payment.replies
# và payment.commands.DLT, kiểm bảng payment bằng psql, kiểm /actuator/health. Mỗi lần chạy dùng bookingId mới nên chạy lại được.
# Không kiểm: token test_random (ngẫu nhiên) và các bảng idempotency đã có test tích hợp từng dòng (PaymentServiceTest).
# Cổng host của payment mặc định 8083; đổi bằng PAYMENT_HOST_PORT khi cổng bị chiếm (cùng biến được compose.yaml đọc).
set -euo pipefail
cd "$(dirname "$0")/.."
PAYMENT=http://localhost:${PAYMENT_HOST_PORT:-8083}
# env MSYS_NO_PATHCONV=1: Git Bash trên Windows đổi /opt/... thành đường dẫn Windows; chỉ tắt cho docker, vì curl cần /dev/null được dịch
COMPOSE="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml"
KAFKA_BIN="$COMPOSE exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin"
BROKER=localhost:19092
PSQL="$COMPOSE exec -T postgres psql -U postgres -d payment -At"
SLOW_WAIT_SECONDS=${SLOW_WAIT_SECONDS:-30}
SETTLE_SECONDS=${SETTLE_SECONDS:-5}

fail() { echo "FAIL $1"; exit 1; }
uuid() { node -e 'console.log(crypto.randomUUID())'; }

envelope() { # type bookingId payloadJson
  node -e 'const [type,key,payload]=process.argv.slice(1);console.log(JSON.stringify({messageId:crypto.randomUUID(),type,key,occurredAt:new Date().toISOString(),traceId:"verify4b1",payload:JSON.parse(payload)}))' "$@"
}
charge() { # bookingId amountMinor currency token -> một dòng key#envelope
  printf '%s#%s\n' "$1" "$(envelope ChargePayment "$1" "{\"bookingId\":\"$1\",\"amountMinor\":$2,\"currency\":\"$3\",\"paymentToken\":\"$4\"}")"
}
refund() { # bookingId -> một dòng key#envelope
  printf '%s#%s\n' "$1" "$(envelope RefundPayment "$1" "{\"bookingId\":\"$1\",\"reason\":\"verify\"}")"
}
send() { # đọc các dòng key#envelope từ stdin, gửi trong MỘT lần chạy producer (thứ tự cùng key được giữ)
  $KAFKA_BIN/kafka-console-producer.sh --bootstrap-server $BROKER --topic payment.commands \
    --property parse.key=true --property key.separator='#' >/dev/null
}
read_topic() { # topic -> mỗi dòng "key<TAB>envelopeJson", từ đầu topic
  $KAFKA_BIN/kafka-console-consumer.sh --bootstrap-server $BROKER --topic "$1" \
    --from-beginning --timeout-ms 6000 --property print.key=true 2>/dev/null | tr -d '\r'
}
# replies_of bookingId -> "Type[:code]" mỗi dòng một trả lời, theo thứ tự trong topic, từ bản đọc $REPLIES
replies_of() {
  printf '%s\n' "$REPLIES" | awk -F'\t' -v k="$1" '$1==k{print $2}' \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{for(const l of s.split("\n").filter(Boolean)){const e=JSON.parse(l);console.log(e.type+(e.payload.code?":"+e.payload.code:""))}})'
}
# refs_of bookingId -> các paymentRef khác nhau (khác null) trong trả lời của booking, mỗi dòng một giá trị
refs_of() {
  printf '%s\n' "$REPLIES" | awk -F'\t' -v k="$1" '$1==k{print $2}' \
    | node -e 'let s="";process.stdin.on("data",d=>s+=d).on("end",()=>{const r=new Set();for(const l of s.split("\n").filter(Boolean)){const p=JSON.parse(l).payload;if(p.paymentRef)r.add(p.paymentRef)}console.log([...r].join("\n"))})'
}
joined() { tr '\n' ' ' | sed 's/ $//'; }
expect_replies() { # bookingId "Type Type:code ..."
  [ "$(replies_of "$1" | joined)" = "$2" ] || fail "booking $1 expected replies [$2], got [$(replies_of "$1" | joined)]"
}
dlt_end() { $KAFKA_BIN/kafka-get-offsets.sh --bootstrap-server $BROKER --topic payment.commands.DLT | awk -F: '{n+=$3} END{print n+0}'; }
status_of() { $PSQL -c "select status from payment where booking_id='$1'"; }

[ "$(curl -s -o /dev/null -w '%{http_code}' $PAYMENT/actuator/health)" = 200 ] || fail "payment /actuator/health should answer 200 on $PAYMENT"
[ "$(curl -s -o /dev/null -w '%{http_code}' $PAYMENT/payments)" = 403 ] || fail "every other path should be denied with 403"

DLT0=$(dlt_end)
A=$(uuid); B=$(uuid); C=$(uuid); D=$(uuid); E=$(uuid); F=$(uuid); G=$(uuid); H=$(uuid); I=$(uuid)
{
  # A: vòng đời đầy đủ: tính tiền, gửi lại, hoàn tiền, hoàn tiền lại, rồi tính tiền muộn
  charge "$A" 2500 USD test_ok; charge "$A" 2500 USD test_ok; refund "$A"; refund "$A"; charge "$A" 2500 USD test_ok
  # B: thẻ bị từ chối, gửi lại vẫn bị từ chối, hoàn tiền một khoản chưa từng tính là thành công không kèm paymentRef
  charge "$B" 2500 USD test_declined; charge "$B" 2500 USD test_ok; refund "$B"
  # C: token lạ; D: số tiền âm không được phản chiếu lại
  charge "$C" 2500 USD tok_made_up
  charge "$D" -123456789 USD test_ok
  # E: hoàn tiền bị từ chối, tiền vẫn ở trạng thái CHARGED
  charge "$E" 2500 USD test_refund_fails; refund "$E"
  # F: hoàn tiền trước khi tính tiền để lại bia mộ, lệnh tính tiền đến sau bị PAYMENT_VOIDED
  refund "$F"; charge "$F" 2500 USD test_ok
  # G: cùng booking nhưng khác số tiền
  charge "$G" 2500 USD test_ok; charge "$G" 2600 USD test_ok
  # H: test_slow, chưa có trả lời cho đến khi PaymentCompleter hoàn tất; I: test_slow rồi hoàn tiền khi còn PENDING
  charge "$H" 2500 USD test_slow
  charge "$I" 2500 USD test_slow; refund "$I"
} | send
sleep "$SETTLE_SECONDS"
# H còn PENDING và chưa có dòng outbox nào: kiểm bằng psql NGAY, trước lần đọc Kafka chậm, để không đua với độ trễ 15 s của test_slow
[ "$(status_of "$H")" = PENDING ] || fail "booking H should be PENDING right after a test_slow charge, got $(status_of "$H")"
[ "$($PSQL -c "select count(*) from outbox where message_key='$H'")" = 0 ] || fail "booking H must have no reply before the completer runs"
REPLIES=$(read_topic payment.replies)

expect_replies "$A" "PaymentSucceeded PaymentSucceeded PaymentRefunded PaymentRefunded PaymentFailed:PAYMENT_VOIDED"
[ "$(refs_of "$A" | wc -l | tr -d ' ')" = 1 ] || fail "booking A should carry one single paymentRef in every reply, got: $(refs_of "$A" | joined)"
[ "$(status_of "$A")" = REFUNDED ] || fail "booking A should end REFUNDED, got $(status_of "$A")"
expect_replies "$B" "PaymentFailed:CARD_DECLINED PaymentFailed:CARD_DECLINED PaymentRefunded"
[ -z "$(refs_of "$B")" ] || fail "booking B was never charged, so no reply may carry a paymentRef"
[ "$(status_of "$B")" = DECLINED ] || fail "booking B should end DECLINED"
expect_replies "$C" "PaymentFailed:INVALID_PAYMENT_TOKEN"
expect_replies "$D" "PaymentFailed:INVALID_PAYMENT_REQUEST"
printf '%s\n' "$REPLIES" | awk -F'\t' -v k="$D" '$1==k' | grep -q 123456789 && fail "the INVALID_PAYMENT_REQUEST reply must not echo the amount"
[ -z "$(status_of "$D")" ] || fail "an invalid request must not create a payment row"
expect_replies "$E" "PaymentSucceeded RefundFailed:REFUND_REJECTED"
[ "$(status_of "$E")" = CHARGED ] || fail "booking E should stay CHARGED after a rejected refund"
expect_replies "$F" "PaymentRefunded PaymentFailed:PAYMENT_VOIDED"
[ "$(status_of "$F")" = VOIDED ] || fail "booking F should end VOIDED"
expect_replies "$G" "PaymentSucceeded PaymentFailed:PAYMENT_ID_REUSED"
expect_replies "$I" "PaymentRefunded"
[ "$(status_of "$I")" = VOIDED ] || fail "booking I should be VOIDED by the refund while PENDING"
[ "$(dlt_end)" = "$DLT0" ] || fail "business outcomes must not reach the DLT (end offset $DLT0 -> $(dlt_end))"

# H: chờ PaymentCompleter (@Scheduled) hoàn tất, không ai gửi thêm lệnh nào
for _ in $(seq 1 "$SLOW_WAIT_SECONDS"); do
  [ "$(status_of "$H")" = CHARGED ] && break
  sleep 1
done
[ "$(status_of "$H")" = CHARGED ] || fail "the completer did not charge booking H within ${SLOW_WAIT_SECONDS}s"
sleep "$SETTLE_SECONDS"
REPLIES=$(read_topic payment.replies)
expect_replies "$H" "PaymentSucceeded"
expect_replies "$I" "PaymentRefunded"
[ "$(status_of "$I")" = VOIDED ] || fail "the completer must never charge booking I after its refund"

# J: lệnh không hiểu được đi thẳng vào DLT, không trả lời, không chặn lệnh sau
J=$(uuid); K=$(uuid)
{
  printf '%s#%s\n' "$J" "$(envelope ChargePayment "$J" '{"amountMinor":2500,"currency":"USD"}')"
  charge "$K" 2500 USD test_ok
} | send
sleep "$SETTLE_SECONDS"
REPLIES=$(read_topic payment.replies)
expect_replies "$K" "PaymentSucceeded"
expect_replies "$J" ""
[ "$(dlt_end)" = $((DLT0 + 1)) ] || fail "the command without a bookingId should add exactly one DLT record (end offset $DLT0 -> $(dlt_end))"

echo "PASS phase 4b-1 payment"
```

```bash
cd /d/project/TicketPool && bash -n scripts/verify-phase4b1.sh && echo SYNTAX_OK && file scripts/verify-phase4b1.sh | grep -c CRLF
```

Mong đợi: `SYNTAX_OK` rồi `0` (không có CRLF).

- [ ] **Step 2: Bật stack lõi với image mới** (mỗi khối Docker hoặc verify trong Task 7 và 8 mở đầu bằng `source /tmp/tp-4b1/env.sh` vì mỗi lần gọi là một shell mới; tệp đó đặt `PAYMENT_HOST_PORT` khi cổng 8083 bị dự án khác giữ). Bật **cả** profile lõi và build lại **mọi** image, không chỉ payment: seat-inventory đã đổi ở Task 1 (error handler lấy từ thư viện), nên `verify-phase4a` ở Task 8 chỉ có nghĩa nếu chạy trên image seat-inventory mới; và nếu stack đang tắt (đã gặp khi viết kế hoạch), mọi thứ còn lại cũng cần lên. `up -d` giữ nguyên volume (dữ liệu Postgres không mất).

```bash
cd /d/project/TicketPool
source /tmp/tp-4b1/env.sh
DC="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml --profile core"
$DC up -d --build 2>&1 | tail -12
sleep 120
$DC ps --format '{{.Name}} {{.Status}}' | sort
curl -s -o /dev/null -w 'health=%{http_code}\n' http://localhost:${PAYMENT_HOST_PORT:-8083}/actuator/health
$DC exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin/kafka-topics.sh --bootstrap-server localhost:19092 --list | grep -c '^payment\.'
$DC logs payment 2>&1 | grep -aE "Started PaymentApplication" | cut -c1-200
```

Mong đợi: tám container `Up` (postgres, kafka, redis, keycloak, event-catalog, seat-inventory, gateway, payment; seat-inventory được tạo lại từ image mới, các service có healthcheck ghi `healthy` sau khi khởi động xong, nếu còn `starting` thì chờ thêm rồi chạy lại riêng dòng `ps`), `health=200`, `3` topic (`payment.commands`, `payment.commands.DLT`, `payment.replies`), và dòng `Started PaymentApplication in ... seconds` (đo trong stack cô lập: 6,3 giây). Nếu `payment` khởi động lại liên tục: đọc `$DC logs payment` (nguyên nhân thường gặp: broker chưa sẵn sàng, `spring.kafka.admin.fail-fast: true` cộng `restart: on-failure` sẽ thử lại).

- [ ] **Step 3: Chạy script hai lần** (khoảng 80 giây mỗi lần; chạy lại được vì mỗi lần dùng bookingId mới)

```bash
cd /d/project/TicketPool && source /tmp/tp-4b1/env.sh && for i in 1 2; do s0=$(date +%s); bash scripts/verify-phase4b1.sh 2>&1 | tail -3; echo "run $i $(( $(date +%s) - s0 ))s"; done
```

Mong đợi: hai lần `PASS phase 4b-1 payment`. Một dòng `FAIL ...` nói rõ booking nào, kỳ vọng nào: sửa **code hoặc script có lỗi thật**, không nới kỳ vọng. Teeth của script không đo được riêng (không có cách rẻ để làm nó đỏ có chủ ý ngoài việc phá code payment, đã phủ bằng test Java); mỗi `expect_replies` so khớp chính xác chuỗi trả lời theo thứ tự nên đổi hành vi sẽ in `FAIL` (inferred).

- [ ] **Step 4: Đo bộ nhớ payment** (phương pháp của dòng 4a: restart, chờ 75 s, `docker stats --no-stream`; verify; 200 lệnh `RefundPayment` cho booking mới; chờ 20 s; outbox `sent = total`; stats lần hai; một mẫu cho mỗi hàng, nói rõ trong tài liệu). Khối lệnh ghi thẳng một mục vào runbook, số lấy từ output:

```bash
cd /d/project/TicketPool
source /tmp/tp-4b1/env.sh
DC="env MSYS_NO_PATHCONV=1 docker compose --env-file .env -f deploy/compose/compose.yaml --profile core"
$DC restart payment >/dev/null 2>&1; sleep 75
A=$(docker stats --no-stream --format '{{.MemUsage}}' ticketpool-payment-1 | cut -d/ -f1 | tr -d ' ')
bash scripts/verify-phase4b1.sh | tail -1
node -e 'const id=()=>crypto.randomUUID();for(let i=0;i<200;i++){const b=id();console.log(b+"#"+JSON.stringify({messageId:id(),type:"RefundPayment",key:b,occurredAt:new Date().toISOString(),traceId:"load",payload:{bookingId:b,reason:"load"}}))}' \
  | $DC exec -T -e KAFKA_HEAP_OPTS=-Xmx64m kafka /opt/kafka/bin/kafka-console-producer.sh --bootstrap-server localhost:19092 --topic payment.commands --property parse.key=true --property key.separator='#' >/dev/null
sleep 20
SENT=$($DC exec -T postgres psql -U postgres -d payment -At -c "select count(*) filter (where sent_at is not null) || '/' || count(*) from outbox")
B=$(docker stats --no-stream --format '{{.MemUsage}}' ticketpool-payment-1 | cut -d/ -f1 | tr -d ' ')
P=$(docker stats --no-stream --format '{{.MemPerc}}' ticketpool-payment-1)
echo "after start=$A after load=$B percent=$P outbox sent/total=$SENT"
{
echo; echo "## payment (phase 4b-1)"; echo
echo "Measured $(date +%F), one sample per row, same dev machine (16 GB, Docker Desktop). Config: -Xmx128m, -XX:MaxDirectMemorySize=64m, limit 512m, Kafka client active (consumer, producer, admin, outbox relay, completer). Method: docker compose restart payment, wait 75 s, docker stats --no-stream (after start); then scripts/verify-phase4b1.sh, 200 RefundPayment commands for new bookings sent through the commands topic, wait 20 s (outbox sent/total = $SENT), docker stats --no-stream again."
echo; echo "| Container | after start (75 s) | after verify + load | limit | peak / limit |"; echo "|---|---|---|---|---|"
echo "| payment | $A | $B | 512 MiB | $P (measured) |"
echo; echo "- The 80% rule (409.6 MiB of 512 MiB) is judged on the peak column. Single sample, dev machine; not a production figure."
} >> docs/runbooks/resource-baseline.md
tail -8 docs/runbooks/resource-baseline.md | cut -c1-200
```

Mong đợi: một dòng `after start=... after load=... percent=... outbox sent/total=N/N` (hai số trong `N/N` bằng nhau) và mục mới ở cuối runbook. Đo trong stack cô lập: `346.9MiB` sau khi khởi động, `360.8MiB` (70,46%) sau tải, `275/275`. **Nếu `percent` vượt 80%** (hơn 409,6 MiB): không tuyên bố đạt. Giảm từng đòn bẩy một, đo lại sau mỗi đòn (cùng phương pháp), theo thứ tự `-XX:MaxDirectMemorySize`, `spring.kafka.consumer.properties.fetch.max.bytes`, `-Xss`, `messaging.relay.batch-size` ở `JAVA_OPTS`/`application.yaml` của payment; ghi từng lần đo vào ADR; nếu hết đòn mà vẫn vượt thì nói thẳng, kèm con số.

- [ ] **Step 5: ADR và commit**

```bash
cd /d/project/TicketPool && {
echo; echo "## Task 7 – verify-phase4b1.sh và bộ nhớ"; echo
echo "- verify-phase4b1.sh: hai lần liên tiếp in PASS phase 4b-1 payment trên stack thật (thời gian ở Step 3)."
echo "- Lỗi đo được khi viết script trong bản sao: kiểm 'H chưa có trả lời' sau lần đọc Kafka chậm bị đỏ vì test_slow mặc định 15 s ngắn hơn thời gian đọc; chuyển sang kiểm bằng psql ngay sau khi chờ. Không có test nào bị nới."
echo "- Bộ nhớ payment: xem mục 'payment (phase 4b-1)' trong docs/runbooks/resource-baseline.md. $(tail -5 docs/runbooks/resource-baseline.md | grep -a '^| payment' | cut -c1-120)"
echo "- Chưa kiểm: test_random không có kịch bản end-to-end (có test đơn vị với bộ sinh cố định); độ trễ test_slow mặc định 15 s làm script chờ tới khoảng 30 s (SLOW_WAIT_SECONDS)."
} >> docs/adr/0009-phase4b1-deviations.md
graphify update . && git add scripts/verify-phase4b1.sh docs/runbooks/resource-baseline.md docs/adr graphify-out && git commit -m "test(payment): add verify-phase4b1 and record payment memory

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```


### Task 8: Tổng kết: tài liệu, kiểm toàn bộ

Mục tiêu: người đọc repo thấy payment trong sơ đồ hệ thống, README đúng số thật, ADR 0009 kết luận từng lệch và giới hạn; và **bằng chứng cuối**: toàn bộ test mọi module, bốn script verify, đồ thị cập nhật, cây làm việc sạch. Không có tính năng mới ở task này.

**Files:** Create `docs/architecture/phase-4b1-payment.md`; Modify `docs/architecture/README.md`, `README.md`, `docs/adr/0009-phase4b1-deviations.md`. Không sửa `docs/feature-map/web.md` (nó chỉ liệt kê tính năng của UI web; payment chưa có đường đi nào từ người dùng).

- [ ] **Step 1: Trang kiến trúc** `docs/architecture/phase-4b1-payment.md` (cùng phong cách `phase-4a-messaging.md`; các sơ đồ Mermaid **chưa render thử**, nói rõ trong trang):

````markdown
# Giai đoạn 4b-1: payment service

Mục tiêu: service `payment` nhận lệnh `ChargePayment`, `RefundPayment` qua Kafka và trả lời **đúng một lần**, idempotent theo `bookingId`, kể cả khi lệnh bị giao lại, đến sai thứ tự (hoàn tiền trước tính tiền) hoặc hai lệnh cùng booking đến đồng thời. Kết quả do `paymentToken` quyết định, không có bộ xử lý thẻ thật. Booking (4b-2) chưa tồn tại: lệnh trong test và trong `scripts/verify-phase4b1.sh` do script gửi tay. Hợp đồng ở docs/adr/0006 và docs/adr/0008; lệch so với kế hoạch và số đo thật ở docs/adr/0009.

Các sơ đồ vẽ tay từ mã và cấu hình đã đọc. Chúng **chưa được render thử** (không có mermaid-cli); nhãn đặt trong dấu nháy để tránh ký tự làm hỏng cú pháp.

## Vị trí trong hệ thống

```mermaid
flowchart LR
  booking["Booking: giai đoạn 4b-2"]:::later -- "payment.commands" --> k[("Kafka")]
  k -- "commands" --> pay["payment :8083"]
  pay -- "replies" --> k
  k -. "replies" .-> booking
  pay --> pg[("Postgres payment:<br/>payment, outbox, processed_messages")]
  classDef later stroke-dasharray: 5 5,color:#888
```

| Topic | Key | Partition | Ai ghi | Ai đọc |
|---|---|---|---|---|
| payment.commands | bookingId | 3 | booking (4b-2) | payment, group `payment` |
| payment.replies | bookingId | 3 | payment | booking (4b-2) |
| payment.commands.DLT | giữ key gốc | 1 | spring-kafka | không ai, đọc tay |

Lệnh: `ChargePayment{bookingId, amountMinor, currency, paymentToken?}`, `RefundPayment{bookingId, reason?}`. Trả lời (đúng một cho mỗi lệnh, trừ khi chưa hoàn tất): `PaymentSucceeded{paymentRef}`, `PaymentFailed{code, message}`, `PaymentRefunded{paymentRef?}`, `RefundFailed{code, message}`; mọi trả lời mang `traceId` của lệnh. Mã lỗi: `CARD_DECLINED`, `INVALID_PAYMENT_TOKEN`, `INVALID_PAYMENT_REQUEST`, `PAYMENT_VOIDED`, `PAYMENT_ID_REUSED`, `REFUND_REJECTED`.

| paymentToken | Kết quả |
|---|---|
| bỏ trống, `test_ok` | tính tiền ngay, `PaymentSucceeded` |
| `test_declined` | `PaymentFailed` `CARD_DECLINED` |
| `test_slow` | dòng `PENDING`, hoàn tất sau `payment.slow-latency` (mặc định 15 s) bởi `PaymentCompleter` |
| `test_refund_fails` | tính tiền được, nhưng hoàn tiền trả `RefundFailed` `REFUND_REJECTED` |
| `test_random` | từ chối với xác suất `payment.random-failure-rate` (0,3) |
| token khác (tối đa 50 ký tự) | `PaymentFailed` `INVALID_PAYMENT_TOKEN` |

## Một lệnh Charge đi qua hệ thống

```mermaid
sequenceDiagram
  participant K as "Kafka commands"
  participant H as "PaymentCommandHandler"
  participant S as "PaymentService"
  participant DB as "Postgres"
  participant C as "PaymentCompleter"
  participant R as "OutboxRelay"
  participant KR as "Kafka replies"
  K->>H: "ChargePayment, key là bookingId"
  H->>DB: "BEGIN, INSERT processed_messages ON CONFLICT DO NOTHING"
  alt "đã có, tức là giao lại"
    H->>DB: "COMMIT, bỏ qua, không trả lời lần hai"
  else "lần đầu"
    H->>S: "charge(request)"
    S->>DB: "INSERT payment PENDING ON CONFLICT DO NOTHING, rồi SELECT FOR UPDATE"
    alt "test_ok, test_declined hoặc token lạ"
      S->>DB: "UPDATE CHARGED hoặc DECLINED"
      H->>DB: "INSERT outbox PaymentSucceeded hoặc PaymentFailed, COMMIT"
    else "test_slow"
      H->>DB: "COMMIT, chưa có trả lời"
      loop "mỗi 500 ms"
        C->>DB: "SELECT PENDING đã đến hạn FOR UPDATE"
      end
      C->>DB: "UPDATE CHARGED, INSERT outbox PaymentSucceeded, COMMIT"
    end
  end
  R->>DB: "đọc outbox chưa gửi"
  R->>KR: "PaymentSucceeded hoặc PaymentFailed"
```

## Vòng đời một dòng payment

```mermaid
stateDiagram-v2
  [*] --> CHARGED: "Charge, token duyệt, độ trễ 0"
  [*] --> DECLINED: "Charge, token bị từ chối"
  [*] --> PENDING: "Charge test_slow"
  [*] --> VOIDED: "Refund đến trước Charge (bia mộ)"
  PENDING --> CHARGED: "completer, đến hạn"
  PENDING --> DECLINED: "completer, quyết định từ chối"
  PENDING --> VOIDED: "Refund khi còn PENDING"
  CHARGED --> REFUNDED: "Refund"
```

Nhánh còn lại: Charge gặp `VOIDED` hoặc `REFUNDED` trả `PAYMENT_VOIDED`; Charge khác số tiền hoặc tiền tệ trả `PAYMENT_ID_REUSED` (kiểm trước mọi trạng thái); Refund gặp `REFUNDED` trả lại `paymentRef` đã lưu, gặp `DECLINED` hoặc `VOIDED` trả `PaymentRefunded` không kèm ref; `test_refund_fails` giữ `CHARGED` và trả `RefundFailed`.

## Vì sao đúng một lần và vì sao không tính tiền hai lần

- **Hai lệnh cùng booking đồng thời:** cả hai chèn `ON CONFLICT DO NOTHING` rồi `SELECT ... FOR UPDATE` cùng một dòng, nên tuần tự hóa tại dòng; kết quả giống nhau, một `paymentRef` (`PaymentConcurrencyTest`, 25 vòng, Postgres thật).
- **Refund trong lúc completer chạy:** cả hai khóa cùng dòng; completer chỉ chọn dòng còn `status = PENDING`, nên dòng đã `VOIDED` không bao giờ bị tính tiền (đã đo: bỏ điều kiện đó làm đỏ `PaymentCompleterTest`).
- **Lỗi nghiệp vụ là trả lời đã commit**, không bao giờ vào DLT; lỗi kỹ thuật rollback cả inbox, dòng payment và outbox rồi thử lại (tối đa 3 lần cách nhau 1 giây, cấu hình dùng chung với seat-inventory trong `libs/messaging`), hết thì `payment.commands.DLT`.
- Giờ chỉ lấy từ Postgres (`now()`); đầu vào Postgres không chứa được bị chặn **trước** khi chạm DB (token quá 50 ký tự, ký tự điều khiển, `traceId` khổng lồ), vì một dòng outbox không gửi được sẽ chặn cả relay.

## Giới hạn đã biết

- Không có bộ xử lý thẻ thật; không có xác thực trên Kafka (payment không có JWT, chỉ `/actuator/health` mở).
- Khóa inbox là `(message_id, consumer)`: dùng lại `messageId` cho booking khác bị bỏ qua không trả lời (ADR 0006, có test ghi lại).
- `amountMinor` sai kiểu JSON là thông điệp hỏng: sang DLT, không trả lời. Một dòng outbox không gửi được vẫn chặn relay (không có DLQ cho outbox).
- Một completer duy nhất mỗi instance; `FOR UPDATE` thường (không `SKIP LOCKED`) đúng ADR 0008: nhiều instance sẽ chờ nhau, không tính tiền hai lần. Throughput của completer và relay chưa đo.

## Chứng cứ (đo thật, chi tiết ở docs/adr/0009-phase4b1-deviations.md)

- 79 test của module payment, Postgres và Kafka thật qua Testcontainers, ArchUnit giữ `app` không biết Kafka, jOOQ hay `libs/messaging`.
- Thử phá, mỗi lần đo rồi hoàn lại: bỏ `ON CONFLICT DO NOTHING` làm hai test đồng thời lỗi `DuplicateKeyException`; bỏ điều kiện `status = PENDING` của completer làm cả hai test completer đỏ; bỏ giới hạn 50 ký tự của token làm test token ~1 MB đỏ (lệnh sang DLT, không có trả lời).
- `scripts/verify-phase4b1.sh` chạy trên stack Compose thật (Kafka thật): vòng đời đầy đủ, từ chối, token lạ, số tiền âm không bị phản chiếu, hoàn tiền trước tính tiền, khác số tiền, `test_slow` hoàn tất bởi completer, hoàn tiền khi còn `PENDING`, và lệnh hỏng vào DLT đúng một bản ghi.

## Khởi động và bộ nhớ

Giới hạn container 512 MiB, `-Xmx128m`, `-XX:MaxDirectMemorySize=64m`, cùng `JAVA_OPTS` với seat-inventory. Số đo và phương pháp (một mẫu cho mỗi hàng): mục `payment (phase 4b-1)` trong docs/runbooks/resource-baseline.md.

## Bản đồ tới code

| Muốn hiểu | Mở |
|---|---|
| Quyết định kết quả theo token | services/payment/src/main/java/dev/ticketpool/payment/app/PaymentDecision.java |
| Idempotent theo booking, thứ tự kiểm tra | services/payment/src/main/java/dev/ticketpool/payment/app/PaymentService.java |
| Dòng payment, khóa dòng, bia mộ | services/payment/src/main/java/dev/ticketpool/payment/persistence/PaymentRepository.java, resources/db/migration/V1__payment.sql |
| Hoàn tất bất đồng bộ | services/payment/src/main/java/dev/ticketpool/payment/app/PaymentCompleter.java, config/CompleterScheduler.java |
| Nhận lệnh: inbox, trả lời, DLT | services/payment/src/main/java/dev/ticketpool/payment/messaging/PaymentCommandHandler.java, PaymentCommandListener.java |
| Trả lời qua outbox | services/payment/src/main/java/dev/ticketpool/payment/messaging/OutboxPaymentReplyPublisher.java |
| Retry, DLT, lệnh hỏng | libs/messaging/src/main/java/dev/ticketpool/messaging/MessagingConfiguration.java |
````

- [ ] **Step 2: `docs/architecture/README.md`**: thêm hàng vào bảng, đổi sơ đồ hệ thống và bản đồ code (mỗi khối `diff` là chỗ sửa, các dòng không có dấu +/- giữ nguyên làm mốc tìm):

```diff
 | [phase-4a-messaging.md](phase-4a-messaging.md) | libs/messaging và seat-inventory qua Kafka | Làm sao lệnh đến đúng một lần, trả lời đúng một lần? |
+| [phase-4b1-payment.md](phase-4b1-payment.md) | payment qua Kafka | Làm sao một booking không bị tính tiền hai lần, kể cả khi hoàn tiền đến trước? |
 
-## Hệ thống sau giai đoạn 4a
+## Hệ thống sau giai đoạn 4b-1
```

```diff
   inv <-->|"commands, replies, facts"| kafka[("Kafka")]
-  booking["booking: giai đoạn 4b"]:::idle -.-> kafka
+  pay["payment :8083"] <-->|"commands, replies"| kafka
+  pay --> pgp[("Postgres payment:<br/>payment, outbox, processed_messages")]
+  booking["booking: giai đoạn 4b-2"]:::idle -.-> kafka
```

```diff
-Nét đứt: Redis đã chạy trong Compose nhưng chưa service nào dùng; booking (giai đoạn 4b) chưa tồn tại. Kafka chỉ có seat-inventory dùng. Sơ đồ chưa được render thử.
+Nét đứt: Redis đã chạy trong Compose nhưng chưa service nào dùng; booking (giai đoạn 4b-2) chưa tồn tại. Kafka có seat-inventory và payment dùng; payment không có JWT và không nằm sau gateway. Sơ đồ chưa được render thử.
```

```diff
 | Outbox, relay, inbox | libs/messaging/src/main/java/dev/ticketpool/messaging/ |
+| Thanh toán idempotent theo booking | services/payment/.../app/PaymentService.java và persistence/PaymentRepository.java |
-| Lý do từng quyết định | docs/adr/ (0002 seat key, 0003 và 0005 lệch kế hoạch, 0004 thiết kế seat-inventory, 0006 hợp đồng thông điệp, 0007 lệch kế hoạch 4a) |
+| Lý do từng quyết định | docs/adr/ (0002 seat key, 0003 và 0005 lệch kế hoạch, 0004 thiết kế seat-inventory, 0006 hợp đồng thông điệp, 0007 lệch kế hoạch 4a, 0008 thiết kế 4b, 0009 lệch kế hoạch 4b-1) |
```

- [ ] **Step 3: `README.md`** (các dòng dài chỉ ghi đoạn cần thay: tìm đúng chuỗi trước dấu `→` và thay bằng chuỗi sau; mỗi chuỗi tìm phải khớp đúng một lần):

```diff
 [![seat-inventory](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/seat-inventory.yml)
+[![payment](https://github.com/Luvannie/TicketPool/actions/workflows/payment.yml/badge.svg)](https://github.com/Luvannie/TicketPool/actions/workflows/payment.yml)
```

```diff
-| 4b | payment and booking: saga with compensation, headless | next |
+| 4b-1 | payment service: charge and refund over Kafka, idempotent, asynchronous completion | done |
+| 4b-2 | booking service and the saga with compensation, headless | next |
```

Dòng số test (số 96 cũ đã lỗi thời từ trước: mốc đo ở Task 0 là 99; số payment lấy từ Step 5 của Task 5):

```diff
-- Real Postgres and Kafka via Testcontainers: 22 tests in libs/messaging, 96 in seat-inventory (gateway 4, event-catalog 36).
+- Real Postgres and Kafka via Testcontainers: 25 tests in libs/messaging, 99 in seat-inventory, 79 in payment (gateway 4, event-catalog 36).
```

Mục mới ngay **trước** dòng `## Run it`:

```markdown
## Payment over Kafka

payment takes `ChargePayment` and `RefundPayment` from Kafka and answers each exactly once; the outcome comes from a test token, there is no real processor. Design: [ADR 0008](docs/adr/0008-phase4b-payment-and-booking-design.md); page with diagrams: [docs/architecture/phase-4b1-payment.md](docs/architecture/phase-4b1-payment.md).

- One row per booking is the source of truth. Two simultaneous charges for one booking serialize on that row (`INSERT ... ON CONFLICT DO NOTHING`, then `SELECT ... FOR UPDATE`) and give one result; a refund that arrives before the charge leaves a tombstone, so the late charge fails with `PAYMENT_VOIDED`.
- `test_slow` is completed later by a scheduled completer on the database clock; a refund that lands first voids the row and the completer never charges it (removing the status guard turns the test red, measured).
- The Kafka error handler (retry, then `<topic>.DLT`, malformed messages straight to the DLT) now lives in `libs/messaging`, shared by seat-inventory and payment.
- Deviations and measured numbers: [ADR 0009](docs/adr/0009-phase4b1-deviations.md).
```

```diff
 bash scripts/verify-phase4a.sh  # hold, conflict, release and expiry through real Kafka (about 160 s)
+bash scripts/verify-phase4b1.sh # payment: charge, refund, async completion and DLT through real Kafka (about 80 s)
```

Phần "Limits": hai chuỗi trong cùng một đoạn.

```text
Tìm:  No payment or booking flow yet (phase 4b). Only seat-inventory uses Kafka; Redis is unused.
Thay: No booking flow yet (phase 4b-2); payment decides outcomes from test tokens and never talks to a real processor. Only seat-inventory and payment use Kafka; Redis is unused.

Tìm:  See ADR 0006, ADR 0007 and ADR 0005.
Thay: See ADR 0005, ADR 0006, ADR 0007, ADR 0008 and ADR 0009.
```

Phần tiếng Việt:

```text
Tìm:  có sweeper nhả hold hết hạn), giao diện React
Thay: có sweeper nhả hold hết hạn), payment (nhận lệnh thanh toán qua Kafka, idempotent theo booking, hoàn tất bất đồng bộ), giao diện React

Tìm:  - **Chưa có:** booking, payment (giai đoạn 4b), realtime, Kubernetes (xem bảng Status).
Thay: - **Chưa có:** booking (giai đoạn 4b-2), realtime, Kubernetes (xem bảng Status).
```

Con số bộ nhớ của payment lấy **từ runbook** (đã đo ở Task 7), không gõ tay:

```bash
cd /d/project/TicketPool
PCT=$(grep -a '^| payment |' docs/runbooks/resource-baseline.md | tail -1 | awk -F'|' '{gsub(/ |\(measured\)/,"",$6); print $6}')
echo "PCT=$PCT"
sed -i "s/seat-inventory sits at 78.3% of its memory limit, 8.5 MiB under the 80% target (one sample)\./seat-inventory sits at 78.3% of its memory limit, 8.5 MiB under the 80% target, and payment at ${PCT} (one sample each)./" README.md
sed -i "s/seat-inventory dùng 78.3% giới hạn bộ nhớ (một mẫu)\./seat-inventory dùng 78.3% và payment dùng ${PCT} giới hạn bộ nhớ (mỗi service một mẫu)./" README.md
grep -c "payment at ${PCT}\|payment dùng ${PCT}" README.md
grep -n "payment at\|payment dùng" README.md | cut -c1-80
```

Mong đợi: `PCT=` là một phần trăm có dấu `%` (không rỗng), lệnh `grep -c` đầu in `2`, rồi hai dòng khớp. Nếu `PCT=` rỗng: Task 7 chưa ghi hàng `| payment |` vào runbook, quay lại Task 7. Nếu `PCT` lớn hơn 80%, README vẫn ghi đúng con số, và ADR 0009 phải nói rõ là vượt (Step 5).

- [ ] **Step 4: Kiểm liên kết và con số trong tài liệu**

```bash
cd /d/project/TicketPool
for f in README.md docs/architecture/README.md docs/architecture/phase-4b1-payment.md; do
  d=$(dirname $f)
  grep -o '](\([^)#h][^)#]*\)' $f | sed 's/^](//' | sort -u | while read -r p; do [ -e "$d/$p" ] || echo "BROKEN in $f: $p"; done
done; echo LINKS_CHECKED
grep -rn "No payment or booking flow yet\|giai đoạn 4b)" README.md docs/architecture/README.md | cut -c1-120; echo STALE_CHECKED
grep -c 'payment' README.md
```

Mong đợi: không có dòng `BROKEN`, không có dòng nào giữa `LINKS_CHECKED` và `STALE_CHECKED` (trừ `docs/architecture/phase-4a-messaging.md` không nằm trong danh sách kiểm, nơi `giai đoạn 4b` là mô tả đúng của lúc đó), và `grep -c` cuối khác 0.

- [ ] **Step 5: Kiểm toàn bộ** (chạy mvn bằng cùng công cụ như Task 0; mỗi lệnh chờ tới khi xong, không để chạy nền; kết quả của bước này là đầu vào của ADR ở Step 6)

```bash
cd /d/project/TicketPool
bash /tmp/tp-4b1/mvnq.sh final test
grep -aE "Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$" /tmp/tp-4b1/final.log | sed -E 's/^\[INFO\] //'
```

Mong đợi: năm dòng theo thứ tự reactor: `Tests run: 25` (libs/messaging), `4` (gateway), `36` (event-catalog), `99` (seat-inventory), `79` (payment), mỗi dòng `Failures: 0, Errors: 0`, rồi `BUILD SUCCESS` (khoảng 4 đến 5 phút trên máy này: mốc đầu 3 phút 31 giây cho bốn module). Đủ 243 test. Ghi số khác nếu repo có thay đổi ngoài kế hoạch, nhưng một test đỏ là dừng.

Bốn script verify chạy trên stack Compose thật, theo thứ tự (stack phải đang chạy bằng image mới của **mọi** service, xem Task 7 Step 2, nếu không `verify-phase4a` không kiểm gì về việc seat-inventory đã đổi error handler; nếu `verify-phase3` báo ghế đã mở bán từ lần chạy trước, làm theo docs/runbooks/reset-inventory.md rồi chạy lại):

```bash
cd /d/project/TicketPool
source /tmp/tp-4b1/env.sh
for s in phase1 phase3 phase4a phase4b1; do s0=$(date +%s); bash scripts/verify-$s.sh > /tmp/tp-4b1/v-$s.log 2>&1; echo "$s exit=$? $(( $(date +%s) - s0 ))s: $(tail -1 /tmp/tp-4b1/v-$s.log)"; done
```

Mong đợi: bốn dòng `exit=0` kết thúc bằng `PASS phase 1`, `PASS phase 3 api`, `PASS phase 4a messaging`, `PASS phase 4b-1 payment` (khoảng 160 s cho 4a và 80 s cho 4b-1).

- [ ] **Step 6: ADR 0009 kết luận**

```bash
cd /d/project/TicketPool && {
echo; echo "## Kết luận phase 4b-1 ($(date +%F))"; echo
echo "- Bộ test cuối (mvn -B test, từng module): $(grep -aE 'Tests run: [0-9]+, Failures: [0-9]+, Errors: [0-9]+, Skipped: [0-9]+$' /tmp/tp-4b1/final.log | sed -E 's/^\[INFO\] Tests run: ([0-9]+), .*/\1/' | tr '\n' ' ') (thứ tự: libs/messaging, gateway, event-catalog, seat-inventory, payment; mốc đầu: 22 4 36 99)."
echo "- Lệch so với ADR 0008 (đã ghi ở từng Task, tóm tắt ở đây): (1) cột trace_id varchar(100) để completer trả lời đúng traceId (ADR 0006 mục 1); (2) amount_minor và currency cho phép NULL cho bia mộ Refund-trước-Charge, kiểm PAYMENT_ID_REUSED chạy trước mọi trạng thái và bị bỏ qua với bia mộ không số tiền; (3) INVALID_PAYMENT_REQUEST không tạo dòng, token lạ hợp lệ tạo dòng DECLINED với failure_code INVALID_PAYMENT_TOKEN, token quá 50 ký tự hoặc có ký tự điều khiển bị từ chối trước khi chạm DB; (4) reason của Refund không bao giờ bị lưu hay phản chiếu; (5) VOIDED không xóa complete_at, điều kiện status = PENDING trong lockDuePending là bảo vệ duy nhất; (6) slow-latency mặc định 15 s nên verify chờ 20 đến 30 s; (7) cổng host đọc PAYMENT_HOST_PORT vì cổng 8083 của máy dev bị container khác giữ; (8) thứ tự task: nửa trả lời nằm ở Task 4 và các COPY pom của Dockerfile nằm ở Task 2, không phải Task 5 và 6 như đề bài."
echo "- Kafka error handler nằm trong libs/messaging (Task 1): KafkaErrorHandlingTest (3 test mới) kiểm bean dùng chung; seat-inventory giữ nguyên các test Kafka của nó, dùng bean chung và không còn KafkaErrorHandlingConfig riêng; KafkaTestSupport chuyển sang test-jar của libs/messaging."
echo "- Chưa kiểm hoặc đã biết nhưng không sửa: (a) workflow payment.yml chưa chạy trên GitHub, chỉ qua actionlint; (b) thông điệp hỏng gần 1 MB có thể làm DLT publish thất bại (inferred, lỗi tiềm ẩn của thư viện dùng chung, seat-inventory cũng có); (c) traceId và Unknown command type được phản chiếu ở seat-inventory không bị chặn kích thước như ở payment; (d) khóa inbox (message_id, consumer) nên tái dùng messageId cho booking khác bị bỏ qua không trả lời; (e) amountMinor sai kiểu sang DLT không trả lời; (f) throughput của completer và relay chưa đo; (g) test_random chỉ có test đơn vị, không có kịch bản end-to-end; (h) cơ chế vì sao nhiều context test cùng group Kafka không giành partition là giả thuyết (Spring Framework 7 tạm dừng context không dùng), chưa kiểm riêng."
echo "- Script verify ở Step 5 của Task 8 (dòng cuối của từng log): $(for s in phase1 phase3 phase4a phase4b1; do printf '%s; ' "$(tail -n1 /tmp/tp-4b1/v-$s.log)"; done)"
} >> docs/adr/0009-phase4b1-deviations.md
tail -8 docs/adr/0009-phase4b1-deviations.md | cut -c1-200
```

Dòng đầu của mục phải in năm số khớp Step 5. Nếu mục bộ nhớ vượt 80%, thêm một dòng nói thẳng con số và các đòn bẩy đã thử (xem Task 7).

- [ ] **Step 7: Commit tài liệu**

```bash
cd /d/project/TicketPool && graphify update . && git add docs README.md graphify-out && git commit -m "docs: document phase 4b-1 payment and close ADR 0009

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"
```

- [ ] **Step 8: Trạng thái cuối**

```bash
cd /d/project/TicketPool && git status --short | wc -l && git log --oneline main..HEAD | cat && docker compose --env-file .env -f deploy/compose/compose.yaml --profile core ps --format '{{.Name}} {{.Status}}' | sort
```

Mong đợi: `0` (cây sạch, không có file thừa), danh sách commit của nhánh (mỗi task một commit, cộng các commit ADR), và mọi container của stack `Up` (payment kèm `healthy` hoặc `Up`).

- [ ] **Step 9: Mở PR** (đảo ngược được, nhưng là hành động nhìn ra ngoài: **chỉ chạy khi người dùng đã cho phép đẩy nhánh**; nếu `gh` chưa đăng nhập thì dừng và nói người dùng chạy `gh auth login`):

```bash
cd /d/project/TicketPool && git push -u origin feat/phase4b1-payment
cat > /tmp/tp-4b1/pr.md <<'EOF'
## Why
Goal: a payment service that answers charge and refund commands over Kafka exactly once and never charges a booking twice, so booking (4b-2) can build the saga on a proven participant (ADR 0008).

## What changed
- New services/payment: one row per booking (UNIQUE booking_id), ChargePayment and RefundPayment over Kafka, outbox replies, inbox, asynchronous completion of test_slow by a scheduled completer.
- Kafka error handler (retry then DLT, malformed straight to DLT) lifted from seat-inventory into libs/messaging; KafkaTestSupport shared as a test-jar.
- Dockerfile, Compose service (127.0.0.1:8083, 512m), CI workflow, scripts/verify-phase4b1.sh, docs (architecture page, README, ADR 0009).

## Scope
No booking, no gateway route, no JWT on Kafka, no real card processor. Nothing outside payment, libs/messaging, seat-inventory (shares the lifted handler), compose and docs.

## Tradeoffs
- Business failures are committed replies, never DLT. Unstorable values are rejected before the DB so no transaction aborts into a silent DLT.
- Completer uses plain FOR UPDATE (no SKIP LOCKED) as ADR 0008 chose: instances wait for each other, never double-charge.

## Blast Radius
seat-inventory now takes its error handler from libs/messaging (same behaviour; its Kafka tests are unchanged and green). Root pom and three Dockerfiles gained the payment module.

## Verification
mvn -B test all green: 25 libs, 4 gateway, 36 event-catalog, 99 seat-inventory, 79 payment (measured, ADR 0009). verify-phase1, 3, 4a and 4b1 PASS on the real stack. Teeth measured for the three core guards. payment.yml checked with actionlint only; first GitHub run is unverified. Deviations and limits: docs/adr/0009-phase4b1-deviations.md.

🤖 Generated with [Claude Code](https://claude.com/claude-code)
EOF
wc -l /tmp/tp-4b1/pr.md
gh pr create --base main --head feat/phase4b1-payment --title "feat(payment): payment service over Kafka (phase 4b-1)" --body-file /tmp/tp-4b1/pr.md
gh pr checks --watch --interval 30 | tail -15
```

Mong đợi: `wc -l` không quá 40; PR mở ở trạng thái ready; các check CI (gateway, event-catalog, seat-inventory, payment, web) xanh. **Check payment đỏ hoặc thiếu là phát hiện thật**: đọc log, sửa bằng commit mới (không amend), ghi vào ADR 0009. Số trong body PR phải bằng số của Step 5: nếu khác, sửa body trước khi mở.

---

## Tự rà soát

### 1. Phủ ADR 0008 (mỗi yêu cầu có task và bằng chứng)

| Yêu cầu ADR 0008 | Task | Bằng chứng |
|---|---|---|
| Mục 1: 4b-1 gồm payment, error handler lên libs, Compose, CI, verify | 1 đến 7 | các commit của Task 1, 2 đến 5, 6, 7 |
| Mục 2: đo bộ nhớ payment, dưới 80% của 512 MiB | 7 | Step 4 và mục `payment (phase 4b-1)` của runbook |
| Mục 3.2: sáu token và hành vi | 3 | `PaymentDecisionTest` (`approvedTokens`, `declinedTokens`, `testRandom...`, `onlyTestSlow...`, `onlyTestRefundFails...`) |
| Mục 4: không REST, chỉ health mở, mọi đường khác bị từ chối, cổng 8083 | 2, 6 | `SecurityTest` (3), `EXPOSE 8083`, khối compose |
| Mục 4: bảng `payment`, migration V2 outbox/inbox, test lệch DDL | 2 | `MessagingSchemaDriftTest`, `cmp` của V2 với seat-inventory |
| Mục 4: topic 3/3/1, RF 1, không auto-create, group `payment`, key là bookingId | 4, 5 | `topicsAreDeclaredWithReplicationFactorOneAndNothingAutoCreates` |
| Mục 4: hoàn tất bất đồng bộ, đồng hồ Postgres, scheduler 500 ms, `FOR UPDATE` | 4 | `PaymentCompleterTest` (2), `CompleterSchedulerTest` (1) |
| Mục 4: bảng idempotent của Charge (sáu hàng) và Refund (bốn hàng) | 3, 5 | `chargeFollowsTheTable`, `refundFollowsTheTable` (mỗi test nhiều ca), `PaymentConcurrencyTest` (2), vòng đời trong `PaymentCommandKafkaTest` |
| Mục 4: đầu vào sai là `INVALID_PAYMENT_REQUEST`, không phản chiếu, message cắt 200 | 3, 4, 5 | `aReplyMessageIsCutToTwoHundredCharacters`, `anOversizedToken...`, `aHugeOrNulTraceId...` |
| Mục 4: thiếu hoặc sai `bookingId` vào DLT | 5 | `malformedCommands...`, `commandsThatCannotBeUnderstood...` |
| Mục 4: `reason` của Refund chỉ để log | 3 | (inferred từ mã) `reason` không tham gia rẽ nhánh và không được lưu |
| Mục 6, 7, 5: topic của service khác, Pact, booking | 4b-2 | ngoài phạm vi; payment tự khai báo topic của nó |
| Mục 8: handler lên libs, `KafkaTestSupport` lên test-jar, 99 test seat-inventory vẫn xanh | 1 | `KafkaErrorHandlingTest` (3), seat-inventory 99 trước và sau (measured), teeth đo ở Task 1 |
| Mục 9: `verify-phase4b1.sh` gửi lệnh qua Kafka thật, đọc trả lời theo bảng mục 4 | 7 | script, chạy hai lần liên tiếp |

### 2. Quét từ cấm và placeholder

Đã quét toàn file bằng `grep` các từ viết tắt "chưa điền" của kỹ năng writing-plans, các cụm tham chiếu mơ hồ kiểu "xem phần trước", dấu mốc của bản nháp (chữ cái in hoa đánh dấu task chưa viết, cặp @ kép dùng làm chỗ chèn, biến mẫu chưa thay) và khối code rỗng: **0 khớp**. `${PCT}` ở Task 8 là biến shell có thật (đặt ở dòng ngay trên), không phải chỗ chờ điền.

### 3. Đường dẫn

Mọi đường dẫn trong dấu backtick bắt đầu bằng `services/`, `libs/`, `docs/`, `scripts/`, `deploy/`, `.github/` đã được đối chiếu với repo (file sửa phải có sẵn) hoặc với bản sao đã chạy (file tạo mới): ngoại lệ duy nhất là hai file mà chính kế hoạch tạo (`docs/adr/0009-phase4b1-deviations.md` ở Task 0 và `docs/architecture/phase-4b1-payment.md` ở Task 8). Các số dòng dùng làm mốc cho `sed` (dòng 41 và 62 của `PaymentRepository.java`) được in ra ngay trước khi đột biến, nên lệch sẽ lộ ngay.

### 4. Tên nhất quán giữa các task (đã khớp với mã đã biên dịch)

- `PaymentOutcome`: `Succeeded`, `Failed`, `Refunded`, `RefundFailed`, `Pending` (sealed). `PaymentService`: `charge(ChargeRequest)`, `refund(UUID, String)` (public), `complete(Payment)` (package-private, chỉ completer và test gọi).
- `PaymentRepository`: `insertPending`, `insertVoided`, `lock`, `lockDuePending`, `markCharged`, `markDeclined`, `markVoided`, `markRefunded`.
- `PaymentReplyPublisher.publish(PaymentOutcome, String)` (cổng ở `app`), cài đặt duy nhất `OutboxPaymentReplyPublisher` (ở `messaging`). `PaymentCompleter.completeDue()` và hằng `BATCH` (50). `PaymentDecision`: `verdict`, `latency`, `refundRejected`, `tokenOrDefault`. `Bounded.text(String, int)` và `Bounded.TRACE_ID_MAX`.
- Hằng và tên topic nằm ở `PaymentMessages`; test, ArchUnit và hai script đều lấy tên topic từ đó hoặc từ chuỗi `payment.commands`, `payment.replies`, `payment.commands.DLT` viết thẳng (không có tên topic thứ ba).
- Số test: Task 2 là 7, Task 3 là 52, Task 4 là 12, Task 5 là 18 (7 handler + 11 Kafka) và 79 cho cả module; libs/messaging 22 rồi 25; seat-inventory 99 trước và sau.

### 5. Chưa được kiểm trong bản sao (đọc kỹ trước khi tin)

- Chưa chạy: cả chuỗi lệnh git (`git mv`, commit, `graphify update`, `git worktree`, `gh`) và các lệnh ghi vào repo thật; bản sao là thư mục ngoài repo nên kế hoạch được chạy trên đó với đường dẫn đổi, không phải trên repo.
- Chưa chạy trên stack Compose thật của dự án (đã có bảy container của người dùng): `verify-phase4b1.sh` và phép đo bộ nhớ chỉ chạy trong một project Compose cô lập, đã dọn sạch. Task 7 là nơi chạy thật; số bộ nhớ ở đó có thể khác.
- Chưa chạy trên GitHub: workflow `payment.yml` (chỉ qua actionlint).
- Task 8: các sửa tài liệu, `sed` của README và phép kiểm liên kết được kiểm bằng cách khớp chuỗi tìm trên README thật (mỗi chuỗi khớp đúng một lần), chưa áp vào repo; số bộ nhớ trong README lấy từ runbook lúc chạy.
- Phỏng đoán chưa kiểm: cơ chế khiến nhiều context test cùng group Kafka `payment` không giành partition của nhau (Spring Framework 7 tạm dừng context không dùng); bằng chứng duy nhất là bộ 79 test xanh ba lần liên tiếp.
