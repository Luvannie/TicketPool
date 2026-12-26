# ADR 0010 – Phase 4b-2 deviations and measured results

Trạng thái: đang ghi dần (Task 0 ghi 2026-12-27); ghi theo từng task của kế hoạch `docs/superpowers/plans/2026-12-26-phase4b2-booking.md`. Mỗi mục: kết quả đo thật, lệch so với kế hoạch và ADR 0008, lý do. Nhãn: measured (đã chạy trong cây làm việc này và đọc kết quả), inferred (suy ra từ mã), guess (chưa kiểm), plan (not re-run here) (nội dung chép từ kế hoạch hoặc từ ba spike của người viết kế hoạch, chạy trong bản sao tạm `/tmp/tp-4b2/scratch`, chưa chạy lại trong cây này).

## Task 0 – Mốc test, môi trường (2026-12-27, JDK 25.0.5.1, HEAD 0e50a30, nhánh feat/phase4b2-booking)

### Helper môi trường (ngoài repo)

- `/tmp/tp-4b2/mvnq.sh`, `bg.sh`, `env.sh` ghi bằng công cụ ghi file (không bằng heredoc của `ctx_execute`). `grep -c "mvn.cmd"` trên cả ba file ra 0, 0, 0 (measured).
- `mvnq.sh` và `bg.sh` giống hệt `/tmp/tp-4b1/` sau `sed 's#/tmp/tp-4b1#/tmp/tp-4b2#g'` (measured: `diff` rỗng). `env.sh` hơn bản 4b-1 đúng một dòng (`:8084->` cho `BOOKING_HOST_PORT=18084`) (measured).
- Container không phải `ticketpool-*` đang giữ cổng host (measured, `docker ps`): `ziptrip-group` giữ 8083 và 9083, `ziptrip-trip` giữ 8084. Sau `source /tmp/tp-4b2/env.sh`: `PAYMENT_HOST_PORT=18083`, `BOOKING_HOST_PORT=18084` (measured).
- Chạy nền: `ctx_execute` với `background: true` chạy `bash /tmp/tp-4b2/bg.sh t0 ...` tới `t0.done` (measured: lệnh gọi khởi động trả về ngay với `started in background`, process vẫn chạy và `t0.done` xuất hiện sau 409 s; không dùng `nohup`, `&`).

### Mốc test (step 3; measured, `bash /tmp/tp-4b2/bg.sh t0 -pl libs/messaging,services/gateway,services/event-catalog,services/seat-inventory,services/payment test`)

```
exit=0
Tests run: 62, Failures: 0, Errors: 0, Skipped: 0   libs/messaging
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0    gateway
Tests run: 36, Failures: 0, Errors: 0, Skipped: 0   event-catalog
Tests run: 101, Failures: 0, Errors: 0, Skipped: 0  seat-inventory
Tests run: 90, Failures: 0, Errors: 0, Skipped: 0   payment
BUILD SUCCESS
```

- Tổng 293 (62 + 4 + 36 + 101 + 90), đúng số kế hoạch kỳ vọng từ ADR 0009; không lệch (measured).
- Thời gian (measured, `/tmp/tp-4b2/t0.log`): `Total time:  06:46 min`; reactor: messaging 01:22, gateway 10.752 s, event-catalog 25.591 s, seat-inventory 02:14, payment 02:33. Từ lúc bắt đầu tới `t0.done` 409 s (gồm khởi động Maven).
- Dòng log dài nhất của `t0.log`: 538 ký tự (measured, `awk`); giới hạn 100000. `t0.log` dài 197053 byte.

### Tồn kho cho Task 9 (step 4; measured, chỉ đọc)

`docker exec ticketpool-postgres-1 psql -U postgres -d inventory -At -c "select status, count(*) from seat group by 1 order by 1"` ra `AVAILABLE|208` và không có trạng thái khác. 208 ≥ 10 nên Task 9 không cần `docs/runbooks/reset-inventory.md` trước. Mỗi lần verify bán 1 ghế vĩnh viễn (E21): 208 ghế đủ cho nhiều lần chạy.

### Lệch so với kế hoạch (Task 0)

- Bảng "Danh sách task" (dòng 64) ghi Task 0 gồm "chạy lại hai spike nhỏ trên cây làm việc", nhưng năm bước của Task 0 không nêu spike nào cần chạy lại và kế hoạch không nói đó là hai spike nào. Làm theo năm bước; không chạy spike nào ở Task 0 (measured: không có tệp spike nào được tạo). Nếu người điều phối muốn chạy lại spike A hoặc B trên cây làm việc, cần nêu rõ là spike nào.
- Bằng chứng ba spike (`/tmp/tp-4b2/spikes.md`, ngoài repo) được chép vào cuối file này theo dòng 17 của kế hoạch; step 5 không nhắc việc đó. Đó là nội dung của người viết kế hoạch, nhãn plan (not re-run here).

## Task 1 – Khung module booking và đóng gói cho CI (2026-12-27)

### Test đỏ trước (measured)

- Đỏ A, trước khi module có trong pom gốc: `bash /tmp/tp-4b2/mvnq.sh t1reda -pl services/booking -am test` ra `exit=1` với `Could not find the selected project in the reactor: services/booking` (đỏ vì module chưa có, đúng lý do kế hoạch nêu).
- Đỏ B, module đã vào pom gốc, có pom và test, chưa có mã, migration, `application.yaml`: `-Dtest=SecurityTest,BookingSchemaTest,JwtRoleWiringTest,MessagingSchemaDriftTest,ArchitectureTest` ra `Tests run: 10, Failures: 6, Errors: 4`: bốn lớp test Spring lỗi `Unable to find a @SpringBootConfiguration by searching packages upwards from the test`; sáu luật ArchUnit đỏ `verifyNoEmptyShouldIfEnabled` vì chưa có lớp nào trong `dev.ticketpool.booking`.
- Xanh lần đầu có mã, trước khi sửa hai chỗ dưới đây: `Tests run: 21, Failures: 4`. Ba luật ArchUnit (`appIsFreeOfJooqKafkaAndMessaging`, `messagingUsesAppOnly`, `webDoesNotTouchPersistence`) đỏ vì `failed to check any classes` (gói `app`, `messaging`, `web` chưa có lớp); và `BookingSchemaTest.aFailedBookingNeedsAFailureCode` đỏ vì tôi viết `contains("outcome IS DISTINCT FROM 'FAILED'")` trong khi Postgres in `(outcome)::text IS DISTINCT FROM 'FAILED'::text` (lỗi của test, sửa thành `contains("IS DISTINCT FROM 'FAILED'")`).

### Số đo (measured, `bash /tmp/tp-4b2/bg.sh t1 -pl services/booking -am test`)

```
exit=0
Tests run: 62, Failures: 0, Errors: 0, Skipped: 0   libs/messaging
Tests run: 21, Failures: 0, Errors: 0, Skipped: 0   booking
BUILD SUCCESS
```

- booking 21 test: SecurityTest 3, BookingSchemaTest 7, JwtRoleWiringTest 4, MessagingSchemaDriftTest 1, ArchitectureTest 6.
- Thời gian: `Total time:  01:47 min` (messaging 01:21, booking 25.223 s); 109 s từ lúc bắt đầu tới `t1.done`. Dòng log dài nhất của `t1.log`: 538 ký tự (giới hạn 100000; cùng số với baseline Task 0). Dòng dài nhất của mọi lần chạy Maven trong Task 0 và Task 1 (measured, `awk` trên `t0`, `t1reda`, `t1redb`, `t1green1`, `t1`, `t1teeth-a`, `t1teeth-a-after`, `t1teeth-role`, `t1b`): 538, 185, 757, 669, 538, 306, 306, 306, 538; lớn nhất 757 (lần đỏ B, do trace lỗi), mọi giá trị dưới 100000.
- jOOQ `DDLDatabase` sinh đủ ba bảng từ V1 và V2: `tables/Booking.java`, `tables/Outbox.java`, `tables/ProcessedMessages.java` cùng ba `tables/records/*Record.java` (measured: `find target/generated-sources/jooq -name '*.java'` ra 11 tệp, gồm `DefaultCatalog`, `DefaultSchema`, `Indexes`, `Keys`, `Tables`).
- `V1__booking.sql` giống tệp đã chạy trong spike (`/tmp/tp-4b2/booking-v1.sql`) từng byte (measured: `cmp` không in gì, exit 0) và giống khối SQL của kế hoạch sau khi bỏ chú thích và khoảng trắng (measured: so bằng script, 1166 ký tự mỗi bên). `V2__messaging.sql` giống V2 của payment (measured: `cmp`).
- `actionlint` cho `.github/workflows/booking.yml`: `docker run --rm -v "$PWD:/repo" -w /repo rhysd/actionlint:latest .github/workflows/booking.yml` exit 0, không in gì (measured). Đối chứng: một workflow cố ý sai (`github.evnt`, `shell: nosuchshell`, khóa `bogus`) cho exit 1 và ba lỗi (measured). Ảnh `rhysd/actionlint:latest` có sẵn trước task này, không phải do task này kéo về, nên không xóa.

- Chạy lại toàn bộ `-pl services/booking -am test` sau khi cả hai răng đã khôi phục (measured, `t1b`): libs/messaging 62, booking 21, 0 lỗi, BUILD SUCCESS, `Total time:  01:47 min`, dòng log dài nhất 538 ký tự.

### Răng (a): bỏ `unique (owner, idempotency_key)` khỏi V1 (measured)

Đã `git add` V1 trước khi đột biến để `git diff` có nghĩa. Xóa đúng dòng `  unique (owner, idempotency_key),` rồi `-Dtest=BookingSchemaTest`: `Tests run: 7, Failures: 1`; chỉ `BookingSchemaTest.idempotencyKeyIsUniquePerOwner` đỏ, với thông báo `[the insert must be rejected by a constraint]` (không có lỗi cú pháp SQL; sáu test kia xanh). Khôi phục bằng `git checkout -- <V1>`: `git diff` của tệp rỗng, và chạy lại `BookingSchemaTest` ra `Tests run: 7, Failures: 0`, BUILD SUCCESS. Răng làm đỏ đúng test có tên, như dự đoán.

### Cổng kiểm image từ cây sạch đã commit (measured)

Cây nguồn: `git archive HEAD | tar -x -C /tmp/tp-4b2/gate` trên commit `b52cffe` (cây làm việc sạch lúc đó, `git status --short` rỗng). `MSYS_NO_PATHCONV=1 docker build --progress=plain -f services/<x>/Dockerfile -t ticketpool/<x>:gate4b2 .`, mỗi service một lệnh chạy riêng tuần tự (`/tmp/tp-4b2/gate.sh <x>`):

| service | exit | giây (cả lệnh build) | bước `RUN mvn ... package` |
|---|---|---|---|
| gateway | 0 | 33 | 29.4 s, không cache |
| event-catalog | 0 | 42 | 39.5 s, không cache |
| seat-inventory | 0 | 50 | 47.0 s, không cache |
| payment | 0 | 40 | 37.8 s, không cache |
| booking | 0 | 54 | 37.7 s, không cache |

- Cả năm exit 0. Bước `RUN mvn` của mỗi image thật sự chạy (log BuildKit ghi `DONE <giây>`, không `CACHED`); các bước tải `COPY` phía trước phần lớn có cache. Tổng thời gian build bốn image cũ cộng booking: 33 + 42 + 50 + 40 + 54 = 219 s.
- `docker run --rm --entrypoint ls ticketpool/booking:gate4b2 -la /app` ra `app.jar` 59439231 byte. Image không được khởi động (chỉ build): chưa kiểm `booking` chạy trong container (Task 8 và 9).
- Sau đó `docker rmi` đúng năm tag `ticketpool/<x>:gate4b2`; `docker images | grep gate4b2` ra 0. Không prune, không đụng `ziptrip-*`; stack lõi vẫn 8 container `ticketpool-*` đang chạy. Ổ C còn 8.6 GB trống trước và sau (measured, `df -h /c`).
- Log BuildKit không có dòng kéo ảnh nền (measured: `grep -a -c -i -E 'pulling|extracting'` ra 0 trên cả năm `gate-<x>.log`); hai ảnh nền `maven:3.9-eclipse-temurin-25` và `eclipse-temurin:25-jre` lấy từ cache cục bộ (inferred). Build trên runner CI sạch sẽ lâu hơn số đo ở đây (guess).

### Răng (b): bỏ dòng `COPY services/booking/pom.xml` khỏi Dockerfile của gateway (measured, chỉ trong `/tmp/tp-4b2/gate`)

`sed` xóa đúng dòng đó khỏi `/tmp/tp-4b2/gate/services/gateway/Dockerfile` rồi `docker build --progress=plain`: exit 1, và câu lỗi thật của Maven trong container:

```
[ERROR] Some problems were encountered while processing the POMs:
[ERROR] Child module /src/services/booking of /src/pom.xml does not exist @
[ERROR] The build could not read 1 project -> [Help 1]
```

Đúng như kế hoạch dự đoán (`Child module ... does not exist`). Đây là đo trực tiếp trên cây sạch của repo này; 4b-1 chỉ có kể lại từ bản sao tạm. Cây làm việc không bị đụng (`git status --short` rỗng); không image nào được tạo từ lần build hỏng.

### Hai commit cho một task

Cổng image cần cây đã commit nên Task 1 có hai SHA: `b52cffe` là cây đã build (mã, test, ADR chưa có mục cổng image); commit cuối là kết quả `git commit --amend` chỉ thêm mục cổng image, răng (b) và mục này vào ADR cùng `graphify-out`. SHA cuối không thể ghi trong chính ADR; báo cáo của task ghi nó, cùng kết quả `git diff --stat b52cffe <SHA cuối>` (chỉ được liệt kê `docs/adr/0010-phase4b2-deviations.md` và `graphify-out/*`).

### Lệch so với kế hoạch (Task 1)

- `logback-test.xml`: kế hoạch bảo "chép từ payment", nhưng payment không có tệp này (measured: `find` chỉ thấy `libs/messaging/src/test/resources/logback-test.xml`); payment và seat-inventory nhận cấu hình qua test-jar của `libs/messaging`. Booking chép tệp của `libs/messaging` (root INFO, `org.apache.kafka` WARN, `org.testcontainers` INFO) vào `services/booking/src/test/resources/` để ràng buộc không phụ thuộc thư viện. Hệ quả (measured, `t1.log`): logback in ba dòng `|-WARN` (một dòng `Resource [logback-test.xml] occurs multiple times on the classpath`, rồi hai dòng `occurs at` cho `libs/messaging/target/test-classes` và `services/booking/target/test-classes`); vô hại, cấu hình giống nhau. Log cũng có dòng `Found resource [logback-test.xml] at [file:/D:/project/TicketPool/services/booking/target/test-classes/logback-test.xml]`, tức là bản của booking là bản được nạp (measured, `grep -a logback-test.xml /tmp/tp-4b2/t1.log`). Không có lệch về độ dài dòng log.
- `ArchitectureTest`: năm luật của payment chép (đổi tên gói), thêm `webDoesNotTouchPersistence` (sáu luật); `doesNotDependOnOtherServices` cấm `dev.ticketpool.payment..` thay vì `dev.ticketpool.booking..`. Ba luật có `that()` rơi vào gói chưa có lớp (`app`, `messaging`, `web`) mặc định đỏ ("failed to check any classes", measured ở trên) nên mang `.allowEmptyShould(true)`. **Ba luật này đang rỗng (không kiểm gì) cho tới khi Task 2 (`app`), Task 4 (`messaging`), Task 5 (`web`) thêm lớp đầu tiên vào gói tương ứng; khi đó phải xóa `.allowEmptyShould(true)` của luật đó** để một lần đổi tên gói không làm luật rỗng trở lại âm thầm (inferred từ hành vi mặc định của ArchUnit; chưa có test nào giữ điều này).
- Thêm `JwtRoleWiringTest` (4 test, không có trong danh sách của kế hoạch): `jwt()` của spring-security-test bỏ qua `realmRoleConverter` nên ba test của kế hoạch không chứng minh được claim `realm_access.roles` thành `ROLE_*` cũng như luật `POST /api/bookings` cần `customer`. Test mới dùng `JwtDecoder` giả trả claim kiểu Keycloak (cùng mẫu `JwtRoleWiringTest` của seat-inventory): token `customer` đi qua luật tạo (không 401, không 403), `organizer` và token không có vai nhận 403 ở `POST`, token `organizer` đọc `GET /api/bookings/{id}` nhận 404 (E12: `GET` chỉ cần `authenticated()`). Răng riêng (measured, ngoài hai răng của kế hoạch): xóa dòng `.requestMatchers(HttpMethod.POST, "/api/bookings").hasRole("customer")` khỏi `SecurityConfig` rồi `-Dtest=JwtRoleWiringTest` ra `Tests run: 4, Failures: 2`: `keycloakOrganizerTokenCannotCreateABooking` và `tokenWithoutRealmRolesCannotCreateABooking` đỏ (`expected: 403`); hai test còn lại xanh như dự đoán. Khôi phục bằng `git checkout --` (diff rỗng).
- Thêm `BookingSchemaTest.aFinishedBookingHasNoDeadlineAndNoAttention` (test thứ bảy; kế hoạch liệt kê sáu): ràng buộc "trạng thái cuối không còn `deadline_at` và `attention`" có trong V1 và đã thử ở spike D nhưng không có test nào trong danh sách.
- `BookingSchemaTest` chặt hơn spike D như kế hoạch dòng 47 đòi: mỗi hàng sai chỉ vi phạm một ràng buộc; test đọc tên ràng buộc từ lỗi Postgres, tra `pg_get_constraintdef` trong `pg_constraint` và khẳng định SQLState (`23505` cho unique, `23514` cho check) và một đoạn định nghĩa; mỗi hàng sai có một hàng đúng chỉ khác ở đúng điểm đó. Không khẳng định tên tự sinh kiểu `booking_check1` vì thứ tự đánh số phụ thuộc vị trí khai báo. Giới hạn: Postgres chỉ báo ràng buộc đầu tiên bị vi phạm; "đúng một ràng buộc" được bảo đảm nhờ hàng đúng tương ứng, không nhờ Postgres liệt kê hết.
- `BookingIntegrationTest` (lớp cơ sở, không có trong danh sách file của Task 1 nhưng cần cho mọi test Spring): `@SpringBootTest` + `TestcontainersConfig`, `truncate table booking, outbox, processed_messages` trước mỗi test. Không chép `spring.datasource.hikari.maximum-pool-size=40` và `payment.completer.enabled=false` của payment (chưa có test đồng thời, chưa có job); Task 3 và Task 6 thêm khi cần.
- `application.yaml`: có các khóa `booking.*` của kế hoạch nhưng chưa có lớp `BookingProperties` nào đọc chúng (Task 1 không liệt kê lớp đó); Spring bỏ qua khóa chưa gắn. Khóa `booking.deadline.enabled` chưa có nghĩa cho tới Task 6.
- `SecurityConfig` dựa trên bản của seat-inventory (resource server JWT, `realmRoleConverter` chép nguyên, bản thứ ba) chứ không phải bản của payment; không chép bean `UserDetailsService noUsers` của payment vì seat-inventory cũng không có và có `JwtDecoder` thì Boot tự lui bản người dùng mặc định (measured: `t1.log` có 0 dòng `generated security password`). `pom.xml` giữ `spring-boot-starter-security` của payment và thêm `spring-boot-starter-oauth2-resource-server`: có chồng chéo, không sửa. 
- `SecurityTest.aValidTokenPassesSecurity` khẳng định đúng 404 (kế hoạch cho phép 404 hoặc 200): chưa có controller; Task 5 vẫn trả 404 cho id không có nên test còn đúng.
- `booking.yml`: `paths` có cả `.github/workflows/booking.yml` (bảng file của kế hoạch có, đoạn văn Task 1 thiếu) và `pacts/**`; giữ bước `git status --porcelain -- pacts`. Hai SHA action và Trivy 0.77.0 giữ nguyên từ `seat-inventory.yml` (measured: `diff` với `seat-inventory.yml` chỉ khác tên service).

## Task 2 – Saga là hàm thuần và bảng mọi cặp (2026-12-27)

### Test đỏ trước (measured)

- Các kiểu dữ liệu (`BookingState`, `Outcome`, `SagaInput`, `Command`, `BookingEvent`, `DeadlineRule`, `Transition`, `Booking`, `SagaTimeouts`) được viết trước test, theo quy tắc "đặt tên data shape trước"; chỉ `Saga` chưa có. Vì vậy đỏ chỉ chứng minh thiếu `Saga`, không phải thiếu cả mười lớp.
- Đỏ (`bash /tmp/tp-4b2/bg.sh t2red -pl services/booking -am test -Dtest='Saga*' -Dsurefire.failIfNoSpecifiedTests=false`): `BUILD FAILURE`, lỗi biên dịch test, bảy lỗi `cannot find symbol ... variable Saga` (`grep symbol: | sort | uniq -c` ra đúng một dòng: 7 lần `variable Saga`). Không có lỗi nào khác.
- Xanh lần đầu sau khi viết `Saga` (`t2a`): `Tests run: 146, Failures: 0`; không có vòng sửa mã nào giữa đỏ và xanh.

### Số đo (measured, `bash /tmp/tp-4b2/bg.sh t2g -pl services/booking -am test`, trên cây đã sửa lỗ hổng bên dưới)

```
exit=0
Tests run: 62,  Failures: 0, Errors: 0, Skipped: 0   libs/messaging
Tests run: 170, Failures: 0, Errors: 0, Skipped: 0   booking
BUILD SUCCESS   Total time: 01:52 min (messaging 01:22, booking 29.5 s)
```

- booking 170 = SagaTableTest 137 + SagaInvariantsTest 10 + ArchitectureTest 8 + BookingSchemaTest 7 + JwtRoleWiringTest 4 + SecurityTest 3 + MessagingSchemaDriftTest 1. Task 1 để lại 21; Task 2 thêm 147 test của saga và 2 luật ArchUnit (6 thành 8): 21 + 147 + 2 = 170.
- SagaTableTest 137 = 112 (`everyPairHasExactlyTheExpectedResult`, một ca mỗi cặp) + 24 (`theRetryCapAndTheThreeRefundOutcomesBehaveAsTheTableSays`: CONFIRMING × Deadline ở attempts 4, 5, và 5 kèm attention; mỗi outcome EXPIRED, CANCELLED, FAILED(PAYMENT_TIMEOUT) × {PaymentRefunded, RefundFailed, Deadline} ở attempts 0, 4, 5) + 1 (`theTableCoversEveryPairExactlyOnce`). Kế hoạch ghi "112 + 2 + 6 ca xanh"; tôi không tái tạo được cách đếm đó (guess: 112 cặp, hai test còn lại, sáu ca `attempts` 4 và 5), nên báo số thật. SagaInvariantsTest có 10 test (kế hoạch nêu 6 tên; tôi thêm `anEventDescribesTheTerminalStateThatWasEntered`, `aNewBookingStartsPendingAndAsksSeatInventoryForTheHold`, `theWalkVisitsWhatTheInvariantsNeed` và `anIgnoredStepChangesNothing`).
- Dòng log dài nhất: 538 ký tự ở `t2g.log` (giới hạn 100000). Dài nhất của mọi lần chạy Maven trong Task 2 (measured, `awk` trên 38 log: lần đỏ, các lần xanh, và mọi log răng): 538; lớn nhất ngoài các lần chạy đủ là 517 (một log răng ArchUnit).

### Hình dạng `Transition`: ba chỗ kế hoạch không chạy được hoặc để ngỏ, sửa nhỏ nhất

1. **`Transition.ignored()` không biên dịch.** `Transition` là record có thành phần `boolean ignored`, nên `ignored()` đã là hàm truy cập; thêm `static Transition ignored()` cùng chữ ký bị từ chối (measured, javac 25 trên một bản thu nhỏ: `error: invalid accessor method in record T ... return type of accessor method ignored() must match the type of record component ignored`). Sửa: `static Transition ignored(Booking b)` (overload khác tham số, hợp lệ), sao chép `state`, `outcome`, `failureCode`, `attempts`, `attention`, `holdExpiresAt` từ booking, để "trạng thái, attempts, outcome không đổi" của kế hoạch là khẳng định kiểm được từng trường.
2. **Thêm `DeadlineRule.UNCHANGED`.** Bước bị bỏ qua không được xóa hạn: `CONFIRMING × SeatsConfirmFailed(OTHER)` bị bỏ qua mà booking vẫn phải được job thử lại theo `deadline_at` cũ; `NONE` nghĩa là xóa hạn. `UNCHANGED` chỉ hợp lệ khi `ignored = true` (hàm dựng của `Transition` ném lỗi nếu lệch).
3. **Thêm `Instant holdExpiresAt` vào `Transition`.** Hợp đồng của kế hoạch là `apply(LockedBooking, Transition)`, mà `SeatsHeld.expiresAt` (E17) và `PAYMENT_WINDOW` (E20) cần giá trị đó và `Transition` kế hoạch liệt kê không có chỗ mang nó. Giá trị là giá trị MỚI của cột `hold_expires_at`: của đầu vào khi là `SeatsHeld`, còn lại giữ của booking. **Việc cho Task 3 (inferred từ ngữ nghĩa của Postgres, chưa chạy ở đây):** trong một câu `UPDATE ... SET hold_expires_at = ..., deadline_at = LEAST(now() + ..., hold_expires_at - margin)`, vế phải thấy giá trị CŨ của cột (NULL lúc PENDING), và `LEAST` bỏ qua NULL, nên biên `margin` sẽ biến mất âm thầm; `apply` phải dùng tham số ràng buộc `t.holdExpiresAt()`, không dùng tên cột. Ghi ở đây vì không có test của Task 2 nào bắt được lỗi này.

### Các quyết định khác về mã (không có trong kế hoạch, hoặc kế hoạch để ngỏ)

- **`Booking` và `Transition` mang các ràng buộc check của V1 trong hàm dựng** (`REFUNDING` có `outcome` và chỉ khi đó; `FAILED` hay `outcome = FAILED` phải có `failureCode`; trạng thái cuối không có `attention`; trạng thái cuối không có hạn; `attempts` không âm). Saga không thể sinh ra một `Transition` mà dòng SQL sẽ từ chối. Hệ quả cho Task 3: mọi dòng đọc từ DB đi qua hàm dựng của `Booking`; V1 có cùng các ràng buộc nên chúng không ném (inferred từ so khớp hai danh sách ràng buộc; chưa có test đọc dòng thật, đó là việc của Task 3). `SagaTimeouts.maxAttempts` không âm là ràng buộc duy nhất của nó: **không có gì buộc nó ≤ 5 của check `attempts between 0 and 5` của V1** (inferred; `BookingProperties` của Task 3 nên kiểm).
- `Saga.create()` trả `Transition` (PENDING, `[HoldSeats]`, `HOLD_REPLY`, attempts 0). `Saga.step` rẽ theo trạng thái rồi theo đầu vào, mọi nhánh còn lại `default -> Transition.ignored(b)`, nên thêm một `SagaInput` mới không làm `Saga` hỏng biên dịch mà làm `theTableCoversEveryPairExactlyOnce` đỏ (đúng răng (c) kế hoạch nêu). `CONFIRMING × SeatsConfirmFailed` rẽ theo mã bằng guard (`HOLD_EXPIRED`, `HOLD_NOT_FOUND`; hai mã này và `HOLD_ALREADY_CONFIRMED`, `SEAT_ALREADY_HELD`, `CARD_DECLINED`, `REFUND_REJECTED` có thật trong mã seat-inventory và payment: measured bằng `grep` trên cây này).
- Một hàm `resend` dùng chung cho CONFIRMING và REFUNDING (trần E5 và E6 nằm một chỗ). Quá trần: giữ `attempts`, `attention = true`, `DeadlineRule.NONE`, không lệnh.
- **`CONFIRMED × PaymentSucceeded` bị bỏ qua**, đúng bảng của kế hoạch và ADR 0008 mục 5 ("Trong REFUNDING, CONFIRMING, CONFIRMED thì bỏ qua"). Câu mô tả `aTerminalStateIsNeverLeft` của kế hoạch liệt kê CONFIRMED cùng FAILED, EXPIRED, CANCELLED; đọc theo bảng thì CONFIRMED không bao giờ ra lệnh (hoàn tiền một vé đã bán là mất tiền). Test khẳng định rõ điều này (răng M8 bên dưới).
- Saga không ghi log và không đọc `Booking.due`: ghi INFO/WARN/ERROR của E6, E8 và `attention` thuộc người gọi (`SagaRunner`, Task 3). `Transition.ignored` không mang lý do, nên người gọi phân loại WARN theo (trạng thái, kiểu đầu vào).
- Test: thêm `SagaSamples` (lớp phụ trợ của test, không có trong danh sách file của kế hoạch): mười bốn đầu vào mẫu, `booking(...)`, `everyPreState()` (58 trạng thái trước bước hợp lệ: ba outcome của REFUNDING, attempts 0/1/4/5, attention bật tắt, cộng các trạng thái cuối) và `applied(booking, transition)` (áp một bước như SQL của `apply`). Bảng mong đợi là 18 hàng `Transition` đầy đủ viết tay (so cả đối tượng, không chọn trường) và 94 cặp bị bỏ qua cũng liệt kê tay theo trạng thái, với kết quả mong đợi viết bằng `new Transition(true, ...)` thô, không gọi `Transition.ignored`; `theTableCoversEveryPairExactlyOnce` khẳng định 18, 94, 112, rằng hai danh sách không giao nhau mà hợp lại đúng bằng tích trạng thái × đầu vào, và rằng lớp của các đầu vào mẫu đúng bằng `SagaInput.class.getPermittedSubclasses()`. Tính chất kiểm trên hai nguồn: 58 booking trước bước × 14 đầu vào = 812 bước (đầy đủ) và một lượt đi seed cố định 20261227, 10.000 bước (30% chọn `Deadline`, 70% chọn đều trong mười bốn đầu vào; chạm trạng thái cuối thì bắt đầu lại từ `Saga.create()`); `theWalkVisitsWhatTheInvariantsNeed` khẳng định lượt đi đã vào cả tám trạng thái, cả ba outcome của REFUNDING, chạm trần ở cả CONFIRMING và REFUNDING, và có một booking rời `attention` (kết quả: xanh, measured). Số lần chạm trần cụ thể không đo.
- `everyTransitionClearsAttention` hiểu là "mọi lần ĐỔI trạng thái xóa attention, và chỉ bước chạm trần mới đặt nó" (trần là hàng đặt `attention = true`).
- Surefire 3.2.5 không hiện nhãn `@ParameterizedTest(name = "{0}")` trong báo cáo (chỉ `[3]`); mọi khẳng định của hai test có tham số mang `.as("%s", row.name())` để thông báo lỗi nêu `PENDING x Deadline`.

### Lỗ hổng của chính test này, đo trước khi sửa (measured)

Bản test ở commit đầu của Task 2 (đã thay bằng `git commit --amend`, chưa push) dựng kết quả mong đợi của 94 cặp bị bỏ qua bằng chính `Transition.ignored(before)`, và `base(state)` luôn có `attempts = 0`, `attention = false`; mọi tính chất của `SagaInvariantsTest` bỏ qua các bước `ignored`. Hệ quả: ba đột biến trong `Transition.ignored(Booking)` đều **xanh cả 146 test** (`gap1`, `gap2`, `gap3`: `Tests run: 146, Failures: 0`): `b.attempts()` thành `0`, `b.attention()` thành `false`, `b.holdExpiresAt()` thành `null`. Tức là "bước bị bỏ qua không đổi gì" (điều kế hoạch đòi) chưa được kiểm, dù bản nháp ADR của tôi đã viết là có. Sửa: (1) kết quả mong đợi của 94 cặp viết thô trong `SagaTableTest`; (2) thêm `SagaInvariantsTest.anIgnoredStepChangesNothing` trên các bước bị bỏ qua của 58 trạng thái trước bước (có attempts 1/4/5, attention bật, outcome, failureCode, hold), khẳng định từng trường bằng của booking cùng `UNCHANGED`, không lệnh, không sự kiện, và rằng nguồn dữ liệu có đủ các loại trạng thái đó. Kết quả sau sửa ở bảng răng (T1, T2, T3).

### Răng (measured, chạy trên cây cuối sau khi sửa lỗ hổng; đã `git add` mọi tệp mới trước khi đột biến; mỗi đột biến chạy xong khôi phục tệp và `git diff --stat` rồi `git status --short | grep -v '^[AM]  '` đều rỗng)

| # | Đột biến (tạm thời) | Lệnh | Kết quả | Như dự đoán |
|---|---|---|---|---|
| M1 (a) | xóa dòng `case Deadline _ -> failWith(b, HOLD_TIMEOUT, ...)` khỏi `pending()` | `-Dtest='Saga*'` | 1 đỏ trên 147: `SagaTableTest.everyPairHasExactlyTheExpectedResult` ca `[PENDING x Deadline]`; chín test tính chất khác xanh | có |
| M2 (b) | `attempts < max` thành `attempts <= max` trong `resend` | `-Dtest='Saga*'` | 10 đỏ trên 147: tám ca của `theRetryCapAndTheThreeRefundOutcomesBehaveAsTheTableSays` ở attempts = 5 (CONFIRMING × Deadline hai lần, REFUNDING × {RefundFailed, Deadline} × ba outcome sáu lần), `attemptsNeverExceedTheCap`, `everyTransitionClearsAttention` | có |
| M3 (c) | thêm `record Probe() implements SagaInput {}` | `-Dtest='Saga*'` | 1 đỏ: `theTableCoversEveryPairExactlyOnce`; `Saga` vẫn biên dịch | có |
| M8 | `CONFIRMED` đi chung nhánh với FAILED, EXPIRED, CANCELLED (hoàn tiền một booking đã xác nhận) | `-Dtest='Saga*'` | 2 đỏ: `everyPairHasExactlyTheExpectedResult` `[CONFIRMED x PaymentSucceeded]` và `aTerminalStateIsNeverLeft` | có (răng thêm) |
| T1 | `Transition.ignored` mất `attempts` | `-Dtest='Saga*'` | 1 đỏ: `anIgnoredStepChangesNothing` `[PENDING attempts=1 ... x SeatsConfirmed]`; 112 ca của bảng xanh (chỉ test tính chất bắt được) | có (răng thêm) |
| T2 | `Transition.ignored` mất `attention` | `-Dtest='Saga*'` | 1 đỏ: `anIgnoredStepChangesNothing` `[PENDING attempts=0 attention=true x SeatsConfirmed]` | có (răng thêm) |
| T3 | `Transition.ignored` mất `holdExpiresAt` | `-Dtest='Saga*'` | 85 đỏ trên 147 (không tách theo test) | có (răng thêm) |
| M4 | `app/Probe.java` với trường `org.jooq.DSLContext` | `-Dtest=ArchitectureTest` | 1 đỏ trên 8: `appIsFreeOfJooqKafkaAndMessaging` | có |
| M5 | `app/Probe.java` với trường `org.apache.kafka.clients.producer.ProducerRecord` | `-Dtest=ArchitectureTest` | 2 đỏ: `appIsFreeOfJooqKafkaAndMessaging` và `onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary` | có |
| M6 | `Saga` gọi `java.time.Instant.now()` | `-Dtest=ArchitectureTest` | 1 đỏ: `sagaTypesNeverReadTheClockOrRandomness` | có |
| M6b | `Saga` gọi `UUID.randomUUID()` | `-Dtest=ArchitectureTest` | 1 đỏ: `sagaTypesNeverReadTheClockOrRandomness` (`java.util` được phép nên chỉ luật gọi hàm bắt) | có |
| M7 | `@org.springframework.stereotype.Component` trên `Saga` | `-Dtest=ArchitectureTest` | 1 đỏ: `sagaTypesKnowOnlyTheJdkCoreAndEachOther` | có |
| M9 | `Saga` giữ `java.util.logging.Logger` | `-Dtest=ArchitectureTest` | 1 đỏ: `sagaTypesKnowOnlyTheJdkCoreAndEachOther` (`java.util` không có `..` nên không cho gói con) | có |
| P1 | `app/Probe.java` (kiểu không thuộc saga) và `Saga` tạo `new Probe()` | `-Dtest=ArchitectureTest` | 1 đỏ: `sagaTypesKnowOnlyTheJdkCoreAndEachOther` (bản đầu của luật cho phép cả gói `app` nên bỏ sót) | có (răng thêm) |

Các đột biến ArchUnit không dùng `import` suông: javac xóa import không dùng khỏi bytecode nên ArchUnit không thấy (inferred, luật của ngôn ngữ; không đo). M4, M5, M9 dùng một trường có kiểu thật, M6 và M6b một lời gọi thật, M7 một chú thích thật, P1 một lời gọi `new`.

### ArchUnit: luật `app` nay kiểm lớp thật (yêu cầu của người điều phối)

- `.allowEmptyShould(true)` bị xóa khỏi `appIsFreeOfJooqKafkaAndMessaging` (và chỉ khỏi luật đó); `messagingUsesAppOnly` và `webDoesNotTouchPersistence` giữ nguyên, **vẫn rỗng** cho tới Task 4 (`messaging`) và Task 5 (`web`). Gói `app` có 10 lớp cấp trên cộng các lớp lồng; chạy đủ: `ArchitectureTest` 8 test xanh.
- Bằng chứng luật thật sự kiểm: M4 (một trường `org.jooq.DSLContext` trong lớp mới `app/Probe`) làm đúng luật đó đỏ, kèm thông báo vi phạm; M5 (Kafka) làm nó đỏ cùng luật Kafka chung. Probe bị xóa sau mỗi lần; `git status` sạch. Chưa chạy lại luật này với `app` rỗng và không có `allowEmptyShould` (Task 1 đã đo "failed to check any classes" cho trường hợp đó).
- Hai luật mới cho saga (kế hoạch: "ArchUnit cho `app` cộng test riêng"): `sagaTypesKnowOnlyTheJdkCoreAndEachOther` (mỗi kiểu của saga chỉ phụ thuộc `java.lang..`, `java.util` không gói con, `java.time..`, hoặc một kiểu trong tập saga; **không phải** cả gói `app`, để `SagaRunner` và `BookingProperties` của Task 3 không lọt vào qua luật; mảng như `values()` hay tham số `Command...` xét theo kiểu phần tử: bản đầu không làm vậy và đỏ 16 vi phạm trên `values()`, `$values()`, `Command[]`, measured) và `sagaTypesNeverReadTheClockOrRandomness` (không gọi `*.now()` của `java.time..`, `System.currentTimeMillis/nanoTime`, `UUID.randomUUID`; không phụ thuộc `Clock`, `InstantSource`, `Random`, `SecureRandom`, `ThreadLocalRandom`). Phạm vi là mười kiểu của saga (và lớp lồng) liệt kê tay trong `SAGA_TYPES`, vì `BookingService`, `ReplyService`... của các task sau nằm cùng gói và cần Spring. **Giới hạn (inferred):** một kiểu thuần mới thêm vào `app` không được luật phủ cho tới khi ai đó thêm nó vào `SAGA_TYPES`; `java.lang..` rộng (gồm `java.lang.Thread`, `Math.random`): không có luật cấm chúng, chỉ có bốn lời gọi và năm kiểu kể trên.

### Chưa kiểm

- Saga chưa chạy với DB, Kafka hay Spring; mọi thứ ở trên là test thuần và ArchUnit trên bytecode. `apply`, `SagaRunner` và cách xử lý `Transition` là việc của Task 3.
- `due` và `DeadlineRule` chưa được dùng bởi mã nào ngoài test; việc `PAYMENT_WINDOW` ra đúng `LEAST(...)` là của SQL ở Task 3 (E20 chưa có test).
- Thời lượng task (M, 30 phút theo kế hoạch) không đo.

## Chưa kiểm khi viết kế hoạch (chép từ mục cuối của kế hoạch; nhãn plan (not re-run here) cho tới khi một mục Task ở trên đo lại)

1. Mọi mã Java của booking, mọi đoạn Java và SQL trong file này ngoài hai thứ đã chạy trong bản sao tạm (mẫu Pact ở spike A, schema V1 ở trên): **plan**, chưa biên dịch trong cây làm việc. Không có "measured" nào về hành vi của booking.
2. Message Pact trên Linux CI và bước `git status -- pacts` ở đó; hai consumer cùng một provider `booking` trong một `@PactFolder`; răng của bản provider dùng handler thật (spike A chỉ thấy răng ở bản dựng tay).
3. Spike B dùng `KafkaMessageListenerContainer` thuần, một broker, ba lần; chưa đo qua autoconfig Boot, khi broker khởi động lại, hay khi nhiều consumer cùng group đang rebalance. Task 4 có test Boot thật cho "topic đến muộn".
4. Gateway chuyển tiếp header `Authorization` xuống `booking` như xuống seat-inventory (inferred từ các script cũ PASS); route `/api/bookings/**` chưa chạy.
5. Bộ nhớ của booking (inferred 75 đến 80 phần trăm, chưa đo); tổng stack lõi sau booking (ADR 0008: khoảng 2,8 GB, inferred).
6. Hình dạng snapshot dùng cho chọn ghế ở Task 9 đọc từ `SeatSnapshot.java` (`A`, `H`, `S`), chưa chạy; số ghế AVAILABLE hiện có trên stack: Task 0 đo.
7. Thời lượng task (30 đến 45 phút) là ước tính, chưa đo; Task 7 đã tách thành 7a và 7b, nhưng 7a (hai module cũ, hai provider, CI) vẫn có thể sát 45 phút.
8. Hàng đợi: `RefundFailed` gửi lại tức thì (E6) làm cạn trần trong vài giây: ghi nhận, không sửa; throughput của job hạn và relay của booking không đo.
9. Đường đọc của `admin` chỉ có unit test (realm không có user admin); contactEmail thiếu (E11) chỉ có unit test.
10. Không chạy `mvn` toàn reactor trong lần viết kế hoạch này; số mốc 293 test là của ADR 0009, Task 0 đo lại.
11. Không có giới hạn kích thước thân request ở booking (ADR 0008 không đòi; Task 5 chỉ giới hạn từng trường). Một thân JSON rất lớn được Spring đọc hết trước khi từ chối: ghi vào ADR 0010, chưa đo.
12. Mã trạng thái gateway trả khi upstream từ chối kết nối (Task 8, `BookingRouteSecurityTest`) chưa đo; test chỉ khẳng định "không phải 401/403".

Cập nhật của Task 0 cho hai mục trên (measured, xem mục Task 0 ở trên): mục 10: mốc toàn reactor trên cây làm việc là 293 test (62, 4, 36, 101, 90), 0 lỗi; mục 6: số ghế AVAILABLE hiện có là 208 (chưa kiểm hình dạng snapshot `SeatSnapshot.java`, việc của Task 9). Các mục còn lại giữ nhãn plan (not re-run here).

## Bằng chứng spike của kế hoạch (chép từ `/tmp/tp-4b2/spikes.md`; do người viết kế hoạch đo trong bản sao tạm `/tmp/tp-4b2/scratch` hoặc đọc từ stack đang chạy; không đo lại trong cây này)

Mọi nhãn `measured-*` trong mục này thuộc người viết kế hoạch; với ADR này tất cả đều là plan (not re-run here).

Nhãn gốc: measured-in-scratch (đã chạy trong bản sao tạm), measured-live (lệnh chỉ đọc trên stack Compose đang chạy của người điều phối), read-in-repo (đọc file ở HEAD, chưa chạy), inferred, guess.

### Spike B – consumer của topic do service khác khai báo, topic chưa tồn tại lúc khởi động

Mã: /tmp/tp-4b2/scratch/libs/messaging/src/test/java/dev/ticketpool/messaging/SpikeTopicOrderTest.java (KafkaMessageListenerContainer, spring-kafka 4.2.1, kafka-clients 4.4.0, broker Testcontainers apache/kafka:3.9.1 với KAFKA_AUTO_CREATE_TOPICS_ENABLE=false; mỗi probe một group.id riêng). Lệnh: bash /tmp/tp-4b2/mvnq2.sh b1 -pl libs/messaging test -Dtest=SpikeTopicOrderTest (b1, b2, b3 cùng lệnh; b3 đặt SPIKE_DELAY_MS=90000).
Mốc: container listener start trên topic chưa có; tạo topic (3 partition, RF 1) sau một khoảng chờ; đo từ lúc tạo topic đến lúc onPartitionsAssigned có partition của topic đó.

| Lần | Chờ trước khi tạo topic | default (không đổi gì) | metadata.max.age.ms=5000 | một container hai topic (một có sẵn, một chưa có), default | missingTopicsFatal=true |
|---|---|---|---|---|---|
| b1 | 17,2 s | 712 ms | 622 ms | 802 ms | start() ném IllegalStateException sau 539 ms |
| b2 | 16,0 s | 989 ms | 211 ms | 816 ms | start() ném sau 370 ms |
| b3 | 96,4 s | 215 ms | 353 ms | 320 ms | start() ném sau 374 ms |

Thêm (measured-in-scratch): container khởi động SAU khi topic đã có (missingTopicsFatal=true): gán partition sau 48 ms, 55 ms, 46 ms kể từ start().
Kết luận (measured-in-scratch, 3 lần, một broker): với cấu hình mặc định, consumer đã subscribe một topic chưa tồn tại nhận partition trong 0,2 đến 1,0 s sau khi topic được tạo, kể cả sau 96 s chờ; không phải 5 phút của metadata.max.age.ms. Không cần missing-topics-fatal, không cần chỉnh metadata.max.age.ms, không cần depends_on service_healthy. Giữ restart: on-failure như payment cho trường hợp broker chưa sẵn sàng (admin.fail-fast: true làm context chết nếu không tới được broker).
Chưa đo: Boot autoconfig của @KafkaListener (spike dùng container thuần), broker khởi động lại giữa chừng, nhiều consumer cùng group đang rebalance.

### Spike C – sự kiện từ repo và stack

C1 (read-in-repo): seat-inventory là resource server JWT (SecurityConfig.java: realm_access.roles thành ROLE_*; /actuator/health/** mở; POST /api/inventory/events/*/open cần organizer; còn lại authenticated). Payment không có JWT (SecurityConfig.java: chỉ /actuator/health/**, còn lại denyAll). Gateway (WebFlux) yêu cầu JWT cho mọi đường trừ /actuator/health/**; route trong application.yaml: Path=/api/events/** tới event-catalog, Path=/api/inventory/** tới seat-inventory; KHÔNG có filter nào (không StripPrefix, không TokenRelay), nên đường dẫn đầy đủ tới service và header Authorization đi tiếp (inferred từ việc verify-phase3/4a gọi seat-inventory qua gateway bằng Bearer và PASS ở ADR 0009).
C2 (read-in-repo): seat-inventory application.yaml: inventory.hold-ttl PT10M, max-seats-per-hold 8, sweeper.interval PT5S; SeatTopicsConfig: seat-inventory.commands (3), .replies (3), .facts (3), .commands.DLT (1), RF 1; group seat-inventory. Payment: payment.commands (3), payment.replies (3), payment.commands.DLT (1), group payment, slow-latency PT15S. DegradingDeadLetterRecoverer: đích DLT = topic gốc + ".DLT" với partition -1 (producer tự chọn), nên DLT một partition dùng được. measured-live: kafka-topics --list trên ticketpool-kafka-1 có đúng payment.commands, payment.commands.DLT, payment.replies, seat-inventory.commands, seat-inventory.commands.DLT, seat-inventory.facts, seat-inventory.replies (và __consumer_offsets): CHƯA có seat-inventory.replies.DLT, payment.replies.DLT, booking.events.
C3 (read-in-repo + measured-live): deploy/compose/postgres/init.sql (commit 1e1a44b, commit compose đầu tiên) tạo user và DB catalog, inventory, booking, payment, notify, keycloak. measured-live (docker exec, chỉ đọc): pg_database có booking (chủ booking), payment, ...; pg_roles có booking; DB booking có 0 bảng. Kiểm mật khẩu đúng cách: pg_hba của image là trust cho 127.0.0.1 và ::1 nên kết nối loopback không chứng minh gì; kết nối qua địa chỉ container 172.25.0.2 (scram-sha-256): user booking với mật khẩu của init.sql vào được (current_user = booking), mật khẩu sai bị "password authentication failed" (đối chứng). Vậy DB và user booking ĐÃ có trên volume ticketpool_pgdata hiện tại, đến bằng cùng đường với payment (init.sql chạy lần đầu của volume, ADR 0009 Task 7); không cần bước cấp phát, Flyway của booking tạo bảng ở lần chạy đầu. Trên volume mới, init.sql cấp phát như cũ.
C4 (measured-live): cổng host: docker ps cho ziptrip-group giữ 0.0.0.0:8083 và 9083, ziptrip-trip giữ 0.0.0.0:8084; netstat -ano cũng thấy 8083 và 8084 LISTENING. Payment của dự án này ở 127.0.0.1:18083. Booking cần BOOKING_HOST_PORT (mặc định 8084, trên máy này dùng 18084).
C5 (read-in-repo): Keycloak realm: client ticketpool-cli public, directAccessGrantsEnabled true; user alice (customer, email alice@example.test), olivia (organizer); realm role admin có nhưng không có user admin. Script verify lấy token bằng cùng hàm token() của verify-phase3.sh (password grant, mật khẩu dev nằm sẵn trong scripts/ của repo); token sống 300 s (ADR 0008 mục 3.3).
C6 (read-in-repo): compose.yaml: app container không có healthcheck (chỉ postgres, redis, kafka có); seat-inventory và payment: restart: on-failure; depends_on postgres và kafka service_healthy; mem_limit 512m; JAVA_OPTS -XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx128m -XX:MaxDirectMemorySize=64m; cổng host payment lấy từ biến PAYMENT_HOST_PORT (mặc định 8083).

### Spike A – message Pact của pact-jvm 4.7.7 trên Boot 4.2.1 / Jackson 3 (measured-in-scratch)

Cách làm: bản sao tạm, thêm vào services/seat-inventory (đã có au.com.dius.pact.consumer:junit5 4.7.7 từ CatalogClientPactTest) phụ thuộc test au.com.dius.pact.provider:junit5 4.7.7 (đã dùng ở services/event-catalog). Đọc jar (jar tf): consumer-4.7.7.jar có au/com/dius/pact/consumer/MessagePactBuilder; consumer junit5 có ProviderType (ASYNCH); provider junit5 có MessageTestTarget. Mã spike: /tmp/tp-4b2/scratch/services/seat-inventory/src/test/java/dev/ticketpool/inventory/SpikeMessagePactConsumerTest.java và SpikeMessagePactProviderTest.java.

1. Consumer (a1, a4, a5): @ExtendWith(PactConsumerTestExt) + @PactTestFor(providerName, providerType = ProviderType.ASYNCH, pactVersion = V4); @Pact(consumer, provider) V4Pact m(MessagePactBuilder b) { return b.expectsToReceive("...").withMetadata(Map.of("topic", ...)).withContent(PactDslJsonBody).toPact(V4Pact.class); }; test nhận List<V4Interaction.AsynchronousMessage>, đọc contentsAsString() và giải mã bằng EnvelopeCodec THẬT của libs/messaging (Jackson 3) và record thật. Kết quả: BUILD SUCCESS, Tests run: 3, Failures: 0. Lỗi biên dịch gặp và cách tránh: PactDslJsonBody.object(...).closeObject() trả DslPart, nên các trường dùng stringMatcher phải đặt TRƯỚC khi gọi closeArray hoặc closeObject; dựng payload lồng bằng chuỗi gọi liền một mạch, không tách hàm trả DslPart.
2. Pact ghi vào ../../pacts (thuộc tính pact.rootDir của surefire trong pom seat-inventory, đã có): một file ghi cả 3 interaction, type "Asynchronous/Messages", pactSpecification 4.0, không có timestamp, không CRLF (grep -c CR = 0; .gitattributes có pacts/*.json text eol=lf). Chạy consumer test hai lần liên tiếp (a4 rồi a5) và cmp hai file: IDENTICAL. Nghĩa là bước CI "git status --porcelain -- pacts" sẽ sạch nếu pact đã commit đúng (trên Windows; Linux chưa chạy trong spike: unverified: Task 7 sẽ thấy ở lần CI đầu).
3. Provider (a2, a3, a6): @Provider("...") + @PactFolder("../../pacts") + @TestTemplate @ExtendWith(PactVerificationInvocationContextProvider) verify(ctx) { ctx.verifyInteraction(); } + @BeforeEach setTarget(new MessageTestTarget()) + method @PactVerifyProvider("<description>") String ... (import au.com.dius.pact.provider.PactVerifyProvider). Phiên bản thật (a6): lớp test extends InventoryIntegrationTest (SpringBootTest + Testcontainers Postgres), gọi SeatCommandHandler.handle(envelope HoldSeats) rồi đọc `select envelope::text from outbox where topic='seat-inventory.replies' and message_key=?`: tin nhắn được kiểm là dòng outbox do mã sản xuất ghi. Kết quả: Tests run: 3, Failures: 0 (SeatsHeld, SeatsHoldFailed bằng cách giữ ghế hai lần, và một tin có số nguyên). Lớp test phải nằm trong package dev.ticketpool.inventory vì InventoryIntegrationTest là package-private.
4. Răng (a3, bản provider dựng tay): đổi tên trường expiresAt thành expires trong tin của provider làm provider test đỏ: "body: $.payload Actual map is missing the following keys: expiresAt". Răng của bản provider dùng outbox thật chưa chạy: unverified: Task 7 (teeth step đổi tên một trường của record SeatsHeldReply).
5. Matcher: stringMatcher(regex) cho UUID và thời gian ISO; stringType cho mã; integerType("amountMinor", 2500) sinh số nguyên JSON 2500 và EnvelopeCodec (từ chối số thực và chuỗi) giải mã được thành Long; eachLike("seats", PactDslJsonRootValue.stringType("A:1:1")) cho mảng chuỗi độ dài bất kỳ: provider trả 3 ghế, ví dụ có 1 ghế, vẫn PASS. Pact chỉ liệt kê trường consumer ĐỌC; provider thêm trường khác không làm đỏ (thêm eventId và seats vào SeatsHeld của provider trong a6, pact của consumer không có chúng: PASS).
Kết luận (measured-in-scratch): message Pact dùng được hai chiều trên stack này, không cần phương án JSON thô. Chưa đo: chạy trên Linux CI; hai pact cùng provider "booking" từ hai consumer trong một @PactFolder (Task 7 thấy).

### Spike D (ngoài đề bài) – schema booking V1 (measured-in-scratch)
Module tạm services/booking-spike (bản sao payment, V1 thay bằng schema của kế hoạch): bash /tmp/tp-4b2/mvnq2.sh s3 -pl services/booking-spike -am test -Dtest=NoSuchTest -Dsurefire.failIfNoSpecifiedTests=false → BUILD SUCCESS, jOOQ DDLDatabase sinh tables/Booking.java, Outbox.java, ProcessedMessages.java (SEATS là String[]). Lần đầu dùng goal generate-sources hỏng vì reactor không resolve messaging:jar ở phase đó (đã ghi nguyên nhân; dùng phase test như ADR 0009).
SpikeBookingSchemaTest (Testcontainers Postgres 17): áp V1, 8 insert vi phạm ràng buộc đều bị từ chối, 3 insert hợp lệ vào được; explain của truy vấn job: Seq Scan trên 3 dòng.
