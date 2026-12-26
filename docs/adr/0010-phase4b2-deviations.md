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

## Task 3 – BookingRepository, LockedBooking và cổng outbox duy nhất (2026-12-27)

### Test đỏ trước (measured)

- **`BookingProperties` (đỏ về hành vi).** Viết bản không kiểm gì rồi `BookingPropertiesTest`: `Tests run: 24, Failures: 18` (mười tám ca "giá trị sai phải làm service không khởi động" đỏ vì context vẫn lên; sáu ca còn lại xanh: yaml thật bind đúng và năm giá trị sát biên được nhận). Sau khi thêm kiểm trong hàm dựng: `Tests run: 24, Failures: 0`. Lần chạy đầu không biên dịch được vì `ConfigDataApplicationContextInitializer` nằm ở `org.springframework.boot.test.context` trong Boot 4.2.1 (tìm bằng `unzip -l spring-boot-test-4.2.1.jar`), không ở `org.springframework.boot.context.config`.
- **Phần còn lại (đỏ biên dịch).** Các kiểu dữ liệu `LockedBooking`, `BookingOutbox`, `BookingMessages` viết trước test; `BookingRepository` (và hai kiểu lồng `NewBooking`, `InsertResult`) và `SagaRunner` chưa có. `mvn ... -Dtest='Booking*Test,SagaRunner*Test,ArchitectureTest'` ra `COMPILATION ERROR`, các dòng `symbol: class` chỉ nêu bốn tên: `NewBooking`, `BookingRepository`, `SagaRunner`, `InsertResult` (Maven in mỗi lỗi hai lần nên không báo số lượng). **Không có đỏ về hành vi riêng cho `OutboxBookingOutbox` và `SagaRunner`** (test của chúng biên dịch dựa vào `BookingOutbox` đã viết sẵn); thay vào đó là các đột biến c, g1, g2, g3, g4, g6 bên dưới (không có g5).
- Xanh lần đầu sau khi viết mã (tập con tám lớp test): `Tests run: 93, Failures: 0`, không có vòng sửa mã nào giữa đỏ và xanh. Vì vậy mọi tin tưởng vào các test mới đến từ bảng răng, không từ việc chúng từng đỏ.

### Số đo (measured, `bash /tmp/tp-4b2/bg.sh t3full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git status --short` và `git diff --stat` đều rỗng; một lần chạy `t3full1` trước các đột biến ra cùng các con số)

```
exit=0
Tests run: 62,  Failures: 0, Errors: 0, Skipped: 0   libs/messaging
Tests run: 248, Failures: 0, Errors: 0, Skipped: 0   booking
BUILD SUCCESS   Total time: 01:57 min (messaging 01:21, booking 35.1 s)
```

- booking 248 = 170 của Task 2 + 78: `BookingPropertiesTest` 24, `BookingRepositoryTest` 25, `BookingOutboxTest` 10, `SagaRunnerTest` 7, `SagaRunnerLoggingTest` 5, `BookingConcurrencyTest` 2, `ArchitectureTest` 8 thành 13 (+5). Các module khác (gateway, event-catalog, seat-inventory, payment) không chạy lại: Task này không chạm file nào của chúng (`git diff --stat` chỉ có `services/booking`, ADR và `graphify-out`).
- Dòng log dài nhất của lần chạy đủ `t3full2`: 538 ký tự (`t3full1`: cũng 538; giới hạn 100000). Dài nhất trong các log đột biến: 5075 ký tự, ở đột biến g2 (mã đột biến in nguyên bản ghi đầu vào của một mã 5000 ký tự; mã thật không làm vậy); a: 321, b: 275, c: 435, d: 903, các đột biến y: dưới 250.
- Đối chứng cho bean topic của `TestcontainersConfig` (E18): trong log `t3full2`, `grep -ac "Outbox publish failed"` ra 3, không dòng nào nêu `seat-inventory.commands`, `payment.commands` hay một topic thiếu: hai dòng đến từ test của chính `libs/messaging` ("ack lost after the broker stored the record", "broker down", lỗi được tiêm), một dòng `Interrupted while publishing to booking.events` đúng lúc `BookingRepositoryTest` bắt đầu (relay của context đã cache bị dừng giữa lô; **inferred**: `OutboxRelayLoop.stop()` ngắt luồng khi context khác được dựng; bản ghi giữ nguyên chưa gửi, chỉ log WARN). Lần chạy `t3full1` có hai dòng đầu và không có dòng thứ ba.

### Răng (measured; mỗi đột biến chạy xong khôi phục tệp, `git diff --stat` rỗng và `git status --short | grep -v '^[AM]  '` rỗng sau mỗi lô; mọi tệp mới đã `git add` trước khi đột biến)

| # | Đột biến (tạm thời) | Lớp test chạy | Kết quả | Như dự đoán |
|---|---|---|---|---|
| a | bỏ `.forUpdate()` khỏi `lock` | `BookingConcurrencyTest,BookingRepositoryTest` | 2 đỏ trên 27: `twoTransactionsLockingOneBookingSerialize` (`expected: 2 but was: 1`, đúng "attempts = 1" của kế hoạch) và `lockHoldsTheRowAgainstOtherConnectionsUntilTheTransactionEnds` | có |
| b | `config/Probe.java` có trường `OutboxWriter` | `ArchitectureTest` | 1 đỏ trên 13: `onlyOutboxBookingOutboxTouchesTheOutboxWriter` (đặt ở `config` để luật `app` của Task 1 không đỏ cùng) | có |
| c | `OutboxBookingOutbox` ghi thẳng bằng JDBC với `messageId = UUID.nameUUIDFromBytes(bookingId + type)` | `BookingOutboxTest` | 2 đỏ trên 10: `sendingTheSameCommandTwiceUsesTwoDifferentMessageIds` (`duplicate key ... outbox_message_id_key`) và `sendAndEmitWithoutATransactionAreRejected` (hệ quả phụ: mã đột biến bỏ qua kiểm transaction của `OutboxWriter`) | có, nhưng đột biến khác lời kế hoạch (xem Lệch 12) |
| d | `insert` bỏ `ON CONFLICT`, bắt `RuntimeException` rồi đọc lại | `BookingConcurrencyTest,BookingRepositoryTest` | 3 lỗi trên 27: `eightSimultaneousInsertsWithOneKeyMakeOneRow`, `insertWithTheSameOwnerAndKeyReturnsExistingWithoutADuplicateKeyError`, `aSecondInsertInsideTheSameTransactionAlsoReturnsExisting`; nguyên nhân `current transaction is aborted` sau `duplicate key ... booking_owner_idempotency_key_key` | có |
| e | `PAYMENT_WINDOW` lấy margin từ cột `hold_expires_at` thay cho giá trị ràng buộc | `BookingRepositoryTest` | 4 đỏ trên 25: `paymentWindowUsesTheHoldExpiryTheSeatsHeldCarriesEvenWhenTheColumnIsStillNull`, `paymentWindowIgnoresAnOlderHoldExpiryThatIsStillInTheColumn`, và hai ca 60 s, 10 s của `paymentWindowIsTheEarlierOfTimeoutAndHoldExpiryMinusMargin`; ca 600 s **xanh** (đúng như dự đoán: `LEAST` bỏ NULL nên timeout thắng) | có |
| f | bỏ `@Transactional(MANDATORY)` khỏi `lock` | `BookingRepositoryTest` | 1 đỏ: `lockInsertAndApplyRefuseToRunWithoutATransaction` | có |
| k | `apply` ghi `hold_expires_at` không `coalesce` với cột | `BookingRepositoryTest` | 1 lỗi: `aTransitionWithNoHoldExpiryKeepsTheOneInTheColumn` (cột thành NULL) | có |
| l | `postpone` bỏ điều kiện `deadline_at <= now()` và `not attention` | `BookingRepositoryTest` | 1 lỗi: `postponeLeavesARowThatWasMovedOnInTheMeantimeAlone` (`DataIntegrityViolation`: check V1 của trạng thái cuối) | có |
| m | `dueIds` bỏ `not attention` | `BookingRepositoryTest` | 1 đỏ: `dueIdsReturnsOnlyDueNonAttentionRowsOldestFirstUpToTheLimit` | có |
| n | `CONFIRM_REPLY` đọc `holdReplyTimeout` | `BookingRepositoryTest` | 1 đỏ: `applyWritesTheDeadlineFromThePostgresClock` (ca nào trong ba: không đọc từ output) | có |
| g1 | `PaymentFailed` trong CONFIRMING ghi INFO | `SagaRunnerLoggingTest` | 1 đỏ: `everyIgnoredPairIsLoggedOnceAndTenOfThemAreWarnings` | có |
| g2 | log in cả `input.toString()` | `SagaRunnerLoggingTest` | 2 đỏ: `aCodeIsCutToOneHundredCharactersAndControlCharactersAreFlattenedAndTheInputIsNotPrintedWhole`, `aCodeCutThroughASurrogatePairKeepsNeitherHalf` | có |
| g3 | bỏ bước đổi ký tự điều khiển thành `?` | `SagaRunnerLoggingTest` | 1 đỏ: cùng test đầu của g2 | có |
| g4 | bỏ log ERROR khi `attention` | `SagaRunnerLoggingTest,SagaRunnerTest` | 2 đỏ: `aStepThatRaisesAttentionLogsOneErrorWithIdsAndStateAndSendsNoCommand`, `aStepAtTheRetryCapRaisesAttentionSendsNothingAndLogsAnError` | có |
| g6 | `emit` sự kiện trước `send` lệnh | `SagaRunnerTest` | 1 đỏ: `aTerminalStepWritesTheEventAndTheCommandsTogether` | có (răng thêm) |
| h1 | `app/Probe` có trường `Optional<LockedBooking>` | `ArchitectureTest` | 1 đỏ: `noFieldHoldsALockedBooking` (tham số kiểu bị bắt, không chỉ trường trần) | có |
| h2 | `abstract class Probe implements LockedBooking` | `ArchitectureTest` | 1 đỏ: `onlyTheRepositoryImplementsLockedBooking` | có |
| h3 | `default void sendRaw(UUID, Command)` trong `BookingOutbox` | `ArchitectureTest` | 1 đỏ: `everyBookingOutboxMethodTakesALockedBookingFirst` | có |
| h4 | `messaging/Probe` có trường `BookingRepository` | `ArchitectureTest` | 1 đỏ: `messagingUsesAppOnly` (luật này không còn `allowEmptyShould`, và có đỏ thật khi gói `messaging` vi phạm) | có |
| y | bỏ chỗ chừa `INSERT_CREATED` khỏi `noFieldHoldsALockedBooking` | `ArchitectureTest` | 1 đỏ trên 13: `noFieldHoldsALockedBooking`, đúng một vi phạm `BookingRepository$InsertResult$Created.locked holds a LockedBooking` | có (chạy sau lượt xem xét, để Lệch 1 là measured) |
| y2 | `app/Probe` có `LockedBooking forged = () -> null;` | `ArchitectureTest` | lỗi biên dịch: `LockedBooking is not a functional interface` (lambda không giả được bằng chứng khóa) | có |
| y3 | `app/Probe` có lớp ẩn danh `new LockedBooking() {...}` | `ArchitectureTest` | 1 đỏ trên 13: `onlyTheRepositoryImplementsLockedBooking` | có |

Không phải răng, đo cho E18: bỏ bean `KafkaAdmin.NewTopics` khỏi `TestcontainersConfig` rồi chạy `BookingOutboxTest,SagaRunnerTest`: `Tests run: 17, Failures: 0`, và log có đúng một dòng `Outbox publish failed at id 2 (Broker did not ack seat-inventory.commands/...); stopping this batch`. Tức là thiếu topic không làm test đỏ mà làm relay thất bại ngầm; con số "chặn tối đa 5 s mỗi lần gửi và giữ transaction của relay" suy từ `max.block.ms: 5000` (**inferred**, chưa đo thời gian).

### Việc Task 2 để lại cho Task 3 (cả ba đã làm)

1. **`apply` ghi `hold_expires_at` từ giá trị ràng buộc.** `hold_expires_at = coalesce(:holdExpiresAt, hold_expires_at)` (giữ cột chỉ khi transition không mang giá trị); `PAYMENT_WINDOW` là `least(now() + payment-timeout, :holdExpiresAt - payment-margin)` cũng từ giá trị đó. Nhánh `PAYMENT_WINDOW` ném `IllegalArgumentException` khi transition không mang giá trị: nếu không `least` bỏ NULL và margin biến mất lần nữa. Test: `paymentWindowUsesTheHoldExpiryTheSeatsHeldCarriesEvenWhenTheColumnIsStillNull` (`SeatsHeld` lên dòng PENDING có cột NULL: hạn phải là `expiresAt - margin`), `paymentWindowIgnoresAnOlderHoldExpiryThatIsStillInTheColumn` (cột còn giá trị cũ), ba ca 600/60/10 s, `aPaymentWindowWithoutAHoldExpiryIsRejectedInsteadOfLosingTheMargin`, `aTransitionWithNoHoldExpiryKeepsTheOneInTheColumn`. So sánh trong CÙNG transaction với `apply` bằng đẳng thức SQL chính xác (`now()` là hằng trong transaction), không bằng khoảng. Đột biến e chứng minh test thấy lỗi đó. Ca hold hết sau 10 s cho hạn nằm ở quá khứ (`Booking.due()` true), đúng E20.
2. **`BookingProperties` kiểm khi khởi động** (hàm dựng của record, vì pom không có validation starter): `max-attempts` 1 đến 5, `max-seats` 1 đến 8, `unit-price-minor` ≥ 1, `currency` ba chữ in hoa, mọi timeout và `deadline.interval`, `deadline.retry-delay` dương, `deadline.batch` ≥ 1, `payment-margin` không âm (0 được nhận: một margin bằng 0 hợp lệ). Thông báo nêu tên khóa. Kiểm bằng `ApplicationContextRunner` (không DB, không Kafka): 18 giá trị bị từ chối, 5 giá trị sát biên được nhận, và yaml thật bind ra đúng các giá trị của kế hoạch. Phần vượt quá yêu cầu của người điều phối (`max-seats`, `unit-price-minor`, `currency`, `batch`, `margin`) là các giới hạn của V1, chọn vì chúng cũng chỉ lộ ra lúc chạy.
3. **`SagaRunner` sở hữu log.** INFO cho cặp bị bỏ qua (ADR 0008), WARN cho `SeatsReleaseFailed` ở mọi trạng thái và `SeatsConfirmFailed`, `PaymentFailed` trong CONFIRMING (E8; `SeatsConfirmFailed` bị bỏ qua trong CONFIRMING đã hàm ý mã lạ nên không cần hằng của `Saga`; ở mọi trạng thái khác nó ghi INFO, kể cả khi mã lạ: đó là cách tôi hiểu E8 và mục (3) của đề bài), ERROR khi một bước đặt `attention` (E6; bảng của kế hoạch ghi "log ERROR" nhưng đề bài của người điều phối không nêu). `everyIgnoredPairIsLoggedOnceAndTenOfThemAreWarnings` đi hết 8 trạng thái × 14 đầu vào mẫu: 94 cặp bị bỏ qua đều ghi đúng một dòng, và tập WARN là đúng mười cặp liệt kê tay (8 `SeatsReleaseFailed` + `CONFIRMING x SeatsConfirmFailed(OTHER)` + `CONFIRMING x PaymentFailed(CARD_DECLINED)`). Log chỉ có id, trạng thái, `getSimpleName()` của đầu vào, và mã cắt còn 100 ký tự bằng `Text.truncate` rồi đổi ký tự điều khiển Unicode (`\p{Cc}`, `\p{Zl}`, `\p{Zp}`) thành `?` để một mã từ thông điệp ngoài không giả được dòng log (thêm so với đề bài). Test bắt log bằng `ListAppender` như `PaymentCompleterIsolationTest`.
4. **`allowEmptyShould`.** Gói `messaging` có lớp đầu tiên ở Task này (`BookingMessages`, `OutboxBookingOutbox`) và `messagingUsesAppOnly` vẫn xanh khi bỏ `.allowEmptyShould(true)` (measured: `ArchitectureTest` 13 test xanh); đột biến h4 cho thấy nó đỏ thật khi `messaging` chạm `persistence`. `webDoesNotTouchPersistence` vẫn rỗng cho tới Task 5.

### Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)

1. **`InsertResult.Created(LockedBooking)` làm luật `noFieldHoldsALockedBooking` của kế hoạch đỏ** (thành phần record là trường; measured bằng đột biến y: bỏ chỗ chừa thì luật đỏ đúng một vi phạm, `Created.locked`). Luật chừa đúng một lớp, `BookingRepository$InsertResult$Created`, và xét `getAllInvolvedRawTypes()` nên `Optional<LockedBooking>` cũng bị bắt (đột biến h1; `List<LockedBooking>` không chạy riêng, **inferred** cùng cơ chế).
2. **`LockedBooking` có hai phương thức trừu tượng** (`id()`, `booking()`), không một như kế hoạch: với một phương thức, `() -> booking` là một lambda hợp lệ, và ArchUnit không coi lambda là lớp cài đặt (**inferred**, không thử với một phương thức), nên `onlyTheRepositoryImplementsLockedBooking` sẽ xanh trong khi bất kỳ ai cũng giả được bằng chứng khóa. Với hai phương thức, lambda không biên dịch (measured, đột biến y2) và một lớp ẩn danh trong mã chính bị luật bắt (measured, y3; h2 dùng lớp trừu tượng).
3. **`Existing` mang `requestHash`**: `Existing(Booking booking, String requestHash)`. `Booking` không có hash (và là kiểu của saga, không đổi), mà Task 5 cần hash để phân biệt 202 và 422 (E10).
4. **`NewBooking` và `InsertResult` là kiểu lồng của `BookingRepository`** (kế hoạch liệt kê API nhưng không nói kiểu ở file nào; danh sách file của Task 3 không có file riêng cho chúng).
5. **`SagaRunner.start(LockedBooking)`** (thêm): `SagaRunner.run` nhận một `SagaInput`, còn bước tạo không có đầu vào; để "chỗ duy nhất gọi `outbox.send`" đúng, `start` gửi lệnh của `Saga.create()` (HoldSeats). `insert` lấy trạng thái, attempts và hạn `HOLD_REPLY` từ chính `Saga.create()`. **Task 5:** `Created(locked)` thì gọi `runner.start(locked)`; `Existing(b, hash)` thì so hash.
6. **`lock`, `insert`, `apply` và `SagaRunner.run`, `start` là `MANDATORY`** (thêm; test `lockInsertAndApplyRefuseToRunWithoutATransaction`, `runAndStartRefuseToRunWithoutATransaction`): `FOR UPDATE` ngoài transaction nhả khóa ngay nên `LockedBooking` thành lời nói dối. `find`, `dueIds`, `postpone` không bắt buộc.
7. **`postpone` có điều kiện `deadline_at <= now() and not attention`** (kế hoạch không nêu): một dòng đã sang trạng thái cuối giữa lúc lỗi và lúc lùi hạn không được có hạn (check V1: đột biến l ra `DataIntegrityViolation`), và một dòng đã có hạn mới thì không bị đẩy.
8. **`"amountMinor":2500` không so được bằng chuỗi:** cột là `jsonb`, nên chuỗi lưu là dạng chuẩn hóa của Postgres (**inferred**: tôi không in ra `envelope::text` ở cây này). Test dùng `jsonb_typeof(...) = 'number'`, `->> 'amountMinor' = '2500'` (`2500.0` sẽ ra `2500.0`) và `doesNotContain("2500.0")` trên `envelope::text`. Token `null` đi ra là JSON `null` (payment áp `test_ok`), và `contactEmail` `null` của `BookingConfirmed` cũng là JSON `null` (đều có test).
9. **Topic cho test (E18).** `TestcontainersConfig` tạo năm topic bằng `KafkaAdmin.NewTopics`: bốn topic của hai service kia như E18 cộng `booking.events` (kế hoạch giao nó cho `BookingTopicsConfig` của Task 4 mà Task 3 chưa có; relay chạy trong mọi context test và gửi tới đó). **Task 4:** khi `BookingTopicsConfig` khai báo `booking.events` thì bỏ nó khỏi `TestcontainersConfig`.
10. **`bookingDoesNotUseOtherServicesMessageClasses` không thêm.** Luật đầu của file (`doesNotDependOnOtherServices`) đã liệt kê cả `dev.ticketpool.inventory..` và `dev.ticketpool.payment..` (đọc ở file; **inferred** là phủ cả hai, không có probe vì không module nào trong hai module đó nằm trên classpath của booking).
11. **Luật cặp `outboxBookingOutboxIsTheClassThatWritesTheOutbox`** (thêm): `onlyOutboxBookingOutboxTouchesTheOutboxWriter` chừa lớp theo tên, nên đổi tên lớp làm nó đúng một cách rỗng; luật cặp đỏ khi đó.
12. **Răng c khác lời kế hoạch.** Kế hoạch: "cho `OutboxBookingOutbox` nhận `messageId` từ ngoài và dùng lại". `OutboxWriter.write` không có tham số messageId (tự sinh `UUID.randomUUID()`), nên một lớp chỉ đi qua nó không thể tái dùng messageId; đột biến phải bỏ qua `OutboxWriter` và ghi bằng JDBC với id suy từ `(bookingId, type)`. Test đỏ (xem bảng), và đột biến cũng làm `sendAndEmitWithoutATransactionAreRejected` đỏ vì bỏ qua kiểm transaction. Hệ quả: "messageId mới cho mỗi thông điệp" đúng theo cấu trúc chỉ khi không ai ghi outbox ngoài `OutboxWriter`, đó là việc của luật `onlyOutboxBookingOutboxTouchesTheOutboxWriter` và của luật `app`/`web` (không lớp nào ngoài `OutboxBookingOutbox` chạm `OutboxWriter`; nhưng `JdbcClient` hay `JdbcTemplate` vẫn có thể ghi bảng `outbox` bằng SQL: **không có luật cấm điều đó** (inferred; ghi nhận, chưa sửa)).
13. **`sendWithoutATransactionIsRejected` của kế hoạch đổi tên thành `sendAndEmitWithoutATransactionAreRejected`** (phủ cả `emit`; lấy `LockedBooking` trong một transaction rồi gọi ngoài transaction). Tìm theo tên cũ sẽ không thấy.
14. **`MessagingWiring` không đổi.** Kế hoạch liệt kê nó là "sửa"; `BookingOutbox`, `BookingRepository`, `SagaRunner` và `BookingProperties` (qua `@ConfigurationPropertiesScan` đã có ở `BookingApplication`) đều lên context mà không cần dòng nào ở đó (measured: 248 test xanh).
15. **Test dùng chung.** `BookingIntegrationTest` có thêm `tm`, `tx` (`TransactionTemplate`) và `Seed`/`seed` (đặt dòng bằng SQL, hold và deadline là biểu thức SQL của test). `BookingRepositoryTest` có `@TestPropertySource` với năm thời lượng khác nhau (31, 32, 33, 121 s, margin 29 s) để một quy tắc hạn đọc nhầm khóa làm test đỏ (đột biến n); hệ quả là lớp này có context riêng và một container Postgres riêng.

### Giới hạn đã biết (ghi theo yêu cầu của kế hoạch và các điều tôi thấy)

- Không gì chặn một `LockedBooking` của transaction cũ bị truyền sang transaction mới; `OutboxWriter` chỉ kiểm là có một transaction đang chạy (plan; `MANDATORY` của `SagaRunner` có cùng giới hạn).
- Mỗi `LockedBooking` chỉ chạy **một** `SagaRunner.run`: `booking()` là ảnh chụp sau khi khóa và không theo kịp bước trước trong cùng transaction. Không có luật hay guard ép điều này (guess: chưa có chỗ nào trong Task 4 đến 6 cần hai bước trên một khóa).
- Mọi hạn dùng `now()` của Postgres, tức là thời điểm BẮT ĐẦU transaction (inferred từ ngữ nghĩa Postgres; các so sánh `deadline_at = now() + ...` của test dựa vào chính điều này). Một transaction giữ lâu thì ghi hạn sớm hơn thời điểm ghi thật.
- Chưa có cách chặn một lệnh SQL khác ghi bảng `outbox` (mục 12).

### Chuyển giao cho Task sau

- **Task 4 (`ReplyHandler.toInput`):** (1) `SeatsHeld.expiresAt` thiếu thì `SagaInput.SeatsHeld(null)` đi vào `PAYMENT_WINDOW` và `apply` ném `IllegalArgumentException` (rollback, retry, DLT): nên coi là thông điệp hỏng ngay ở `toInput`. (2) Mã trả lời `null` làm `Booking`/`Transition` ném `IllegalArgumentException` (`FAILED` cần `failureCode`); mã dài hơn 40 ký tự vượt `failure_code varchar(40)` (inferred: lỗi SQL "value too long", chưa chạy): handler phải chặn độ dài hoặc từ chối. (3) Khóa inbox `consumer` = tên topic (E15). (4) Bỏ `booking.events` khỏi `TestcontainersConfig` (mục 9).
- **Task 5:** `runner.start(locked)` sau `Created`; `Existing(booking, requestHash)` (mục 3, 5).
- **Task 6 (`DeadlineService`):** `repo.lock(id)` rồi kiểm `booking().due()` và `!attention`; `due` được SQL tính tại lúc khóa. Lỗi một dòng: rollback rồi `repo.postpone(id, retry-delay)` ở transaction riêng (đã có test).

### Chưa kiểm

- Chưa có Kafka `@KafkaListener` nào của booking (Task 4); relay thật gửi tới broker thật chỉ được thấy qua log (`Outbox publish failed` khi thiếu topic), chưa có test nào nhận lại bản ghi từ Kafka.
- Hai thread của `BookingConcurrencyTest` chạy trên một container Postgres: cường độ tranh chấp ở quy mô thật chưa đo. `eightSimultaneousInsertsWithOneKeyMakeOneRow` chạy một lần mỗi lượt test (không lặp); răng d cho thấy nó đỏ, không cho thấy nó ổn định qua nhiều lần chạy.
- Luật `everyBookingOutboxMethodTakesALockedBookingFirst` chỉ xét giao diện `BookingOutbox`, không xét phương thức public thêm trong `OutboxBookingOutbox`.
- Thời lượng task (L, 40 đến 45 phút theo kế hoạch) không đo.

## Task 4 – Nhận trả lời: listener, handler, topic và sự kiện cuối (2026-12-27)

Việc Task 3 để lại, cả ba đã làm: (1) `ReplyHandler.toInput` từ chối `SeatsHeld` thiếu, null hoặc sai dạng `expiresAt`; (2) mã lỗi của năm kiểu trả lời lỗi: null hoặc trống là thông điệp hỏng, dài hơn 40 ký tự thì cắt bằng `Text.truncate`; (3) `booking.events` đã chuyển từ `TestcontainersConfig` sang `BookingTopicsConfig`, bốn topic của hai service kia vẫn ở `TestcontainersConfig` (E18). Cùng với E3, E15 và E19 của kế hoạch.

### Test đỏ trước (measured)

- **Đỏ biên dịch** (`bash /tmp/tp-4b2/bg.sh t4red1 -pl services/booking -am test -Dtest='Reply*Test'`, exit=1): ba lớp test viết trước mã; các dòng `symbol:` chỉ nêu `ReplyHandler` (17 dòng `variable`, 4 dòng `class`) và `ReplyService` (2 dòng `class`); Maven in mỗi lỗi hai lần nên không báo số lượng.
- **Đỏ về hành vi cho hai việc Task 3 để lại** (`t4v1`): viết `toInput` lần đầu KHÔNG có các kiểm (`Instant.parse` thẳng trên trường, mã chuyển nguyên), chạy `Reply*Test`: `Tests run: 89, Failures: 36, Errors: 2`. Chia ra: `ReplyMappingTest` 63 test, 34 đỏ (12 trên 14 ca `expiresAt`: hai ca object và mảng đã bị bộ giải mã từ chối vì trường là `String`; cộng mã trống, mã dài, NUL, cắt giữa cặp surrogate); `ReplyHandlerTest` 22 test, 1 đỏ và 2 lỗi: `aFailureCodeWithANulCharacterIsMalformedAndLeavesNoTrace` nhận `DataIntegrityViolationException` từ câu UPDATE thay cho `MalformedMessageException`, và hai lỗi của `anOverlongFailureCodeIsCutSoTheStepStillCommitsAndTheEventCarriesTheCutCode` với nguyên nhân `PSQLException: ERROR: value too long for type character varying(40)`; `ReplyKafkaTest` 4 test, 1 đỏ là LỖI CỦA TEST TÔI, không phải của mã chính (khẳng định `"type":"ChargePayment"` trên văn bản ra từ jsonb, vốn có dấu cách sau dấu hai chấm; sửa bằng cách đọc JSON). Thêm các kiểm vào `toInput` (`t4v2`): `Tests run: 89, Failures: 0, Errors: 0`.
- Đây là bằng chứng cho phần "chuyện gì xảy ra nếu không có kiểm" của mục (2): một mã 41 ký tự làm UPDATE `failure_code` ném lỗi, transaction hủy, và (từ cấu hình `FixedBackOff(1000, 2)` đọc ở `MessagingConfiguration`, **inferred**) ba lần thử rồi DLT.

### Số đo (measured, `bash /tmp/tp-4b2/bg.sh t4full2 -pl services/booking -am test`, chạy SAU mọi đột biến và sau khi `git diff` rỗng; `t4full1` trước các đột biến ra cùng các con số trừ một test thêm sau đó: booking 337, không 338)

```
exit=0
Tests run: 62,  Failures: 0, Errors: 0, Skipped: 0   libs/messaging
Tests run: 338, Failures: 0, Errors: 0, Skipped: 0   booking
BUILD SUCCESS
```

- booking 338 = 248 của Task 3 + 90: `ReplyMappingTest` 63 (không Spring, không DB), `ReplyHandlerTest` 22, `ReplyKafkaTest` 5. `t4full1` (337) chạy trước khi thêm `aReplyForAnUnknownBookingOverKafkaIsConsumedAndNeverReachesTheDeadLetterTopic`. Gateway, event-catalog, seat-inventory, payment không chạy lại: Task này không chạm file nào của chúng.
- **Dòng log dài nhất:** 538 ký tự ở `t4full2` (và `t4full1`); 327 ở ba lần chạy `ReplyKafkaTest`; cao nhất trong mọi log của Task này là 1028 (`t4v1` và đột biến i3, hai lần cùng in một ngoại lệ có câu SQL). Giới hạn 100000.
- **`ReplyKafkaTest` ba lần liên tiếp** (`t4k1`, `t4k2`, `t4k3`, mỗi lần một Maven, không chạy song song): cả ba `Tests run: 5, Failures: 0, Errors: 0`, 27,79 s, 27,48 s, 27,74 s.
- **Topic xuất hiện muộn** (`aTopicThatAppearsAfterTheContextStartsIsPickedUp`, broker riêng không auto-create, context thứ hai là `BookingApplication` thật): từ lúc tạo `payment.replies` đến lúc listener được gán partition của nó: 456, 408, 406 ms (ba lần chạy riêng `t4k1` đến `t4k3`) và 507, 558, 509 ms (`t4v1`, `t4full1`, `t4full2`); từ lúc tạo topic đến lúc booking đổi trạng thái sau khi nhận trả lời: 1348, 1297, 1402 ms (ba lần riêng) và 1060, 1117, 1064 ms (cùng ba lần kia). Đây là một broker, một máy: cùng bậc với 0,2 đến 1,0 s của spike B (plan (not re-run here)), cộng thời gian xử lý của trả lời. Không phải 5 phút.
- Log của lần chạy đủ: bản ghi `Dead-lettered` của booking có đúng bốn dòng, đúng bốn thông điệp hỏng của `aMalformedReplyGoesToItsDeadLetterTopicAndTheNextOneStillRuns` (ba ở `seat-inventory.replies.DLT`, một ở `payment.replies.DLT`); `grep -c SECRET` ra 0 (mã `SECRET-CODE-IN-A-REPLY` của test thông điệp-cho-booking-không-có không vào log); không dòng `Outbox publish failed` nào nêu một topic thiếu (hai dòng, nội dung "ack lost after the broker stored the record" và "broker down", là lỗi được tiêm của test `libs/messaging` như ở Task 3: **inferred** từ văn bản, không truy nguồn).

### Răng (measured; mỗi đột biến chạy xong khôi phục tệp bằng `git checkout` từ index, `git diff --stat` của tệp đó rỗng; mọi tệp mới đã `git add` trước khi đột biến; không có đột biến d)

| # | Đột biến (tạm thời) | Lớp test chạy | Kết quả | Như dự đoán |
|---|---|---|---|---|
| a | bỏ lời gọi `inbox.firstDelivery` khỏi `ReplyHandler` | `ReplyHandlerTest` | 14 đỏ trên 22: `aDuplicateDeliveryIsIgnoredAndDoesNotSendTwice` (tên trong kế hoạch) và 13 test khác khẳng định dòng inbox: chín ca `eachReplyAdvancesTheSagaAndWritesTheNextCommand` (`EmptyResultDataAccess: expected 1, actual 0`), `anIgnoredPairIsConsumedAndLoggedAndChangesNothing`, `aReplyForAnUnknownBookingIsConsumedWithoutAnError`, hai ca `anOverlongFailureCode...` | có |
| b | `ReplyService` ném `IllegalStateException` khi không có dòng | `ReplyHandlerTest,ReplyKafkaTest` | 2 đỏ trên 27: `aReplyForAnUnknownBookingIsConsumedWithoutAnError` và `aReplyForAnUnknownBookingOverKafkaIsConsumedAndNeverReachesTheDeadLetterTopic`; log của lần chạy có `Dead-lettered seat-inventory.replies-0@1 key=<id> to seat-inventory.replies.DLT: java.lang.IllegalStateException: no booking <id>`: đúng "trả lời cũ bị đẩy sang DLT" của kế hoạch (số lần thử không đếm, **inferred** là ba từ cấu hình) | có |
| c | `OutboxBookingOutbox.emit` ghi bằng `TransactionTemplate` `REQUIRES_NEW` (không dùng `@Transactional`; lý do **inferred**, tôi không chạy bản dùng chú thích: spy đứng trong proxy AOP nên cú ném của nó xảy ra bên trong transaction mới và hoàn tác chính transaction đó, khiến test xanh vì lý do sai) | `ReplyHandlerTest,BookingOutboxTest` | 3 đỏ trên 32: `aTechnicalFailureRollsBackTheInboxRowAndTheStateChange` (tên trong kế hoạch) và hai test của Task 3 (`anEventGoesToBookingEventsInTheSameTransaction`, `sendAndEmitWithoutATransactionAreRejected`) | có |
| e | `requireBookingId` bỏ so sánh key với bookingId | `ReplyHandlerTest` | 1 đỏ: `aKeyThatIsNotTheBookingIdIsMalformed` | có |
| f | `toInput` bỏ qua topic (thử cả hai bảng ánh xạ) | `ReplyMappingTest` | 10 đỏ: 4 ca `aPaymentTypeOnTheSeatTopicIsMalformed`, 6 ca `aSeatTypeOnThePaymentTopicIsMalformed` | có |
| g | bỏ bean `seat-inventory.replies.DLT` khỏi `BookingTopicsConfig` | `ReplyKafkaTest` | 2 lỗi trên 5: `theThreeTopicsBookingOwnsAreDeclared` và `aMalformedReplyGoesToItsDeadLetterTopicAndTheNextOneStillRuns` | có |
| h | `ReplyListener` chỉ nghe `seat-inventory.replies` | `ReplyKafkaTest` | 3 đỏ trên 5: `aReplyOnEachTopicAdvancesTheBooking`, `aTopicThatAppearsAfterTheContextStartsIsPickedUp`, `aMalformedReplyGoesToItsDeadLetterTopicAndTheNextOneStillRuns` | có |
| i1 | bỏ kiểm `expiresAt == null` | `ReplyMappingTest` | 3 đỏ: ba ca của `aSeatsHeldWithoutAnIsoInstantInExpiresAtIsMalformed` (thiếu trường, null, tên trường sai) | có |
| i2 | bỏ `try/catch` quanh `Instant.parse` | `ReplyMappingTest` | 10 đỏ: 9 ca của `aSeatsHeldWithoutAnIsoInstantInExpiresAtIsMalformed` và `theMessageOfARejectedExpiresAtDoesNotCarryTheTextThatWasSentAndHasNoCause` | có |
| i3 | bỏ `Text.truncate` | `ReplyMappingTest,ReplyHandlerTest` | 18 đỏ trên 85: `aCodeLongerThanFortyCharactersIsCutToFortyAndAShorterOneIsKept` (5), `aCutThroughASurrogatePairKeepsNeitherHalf` (5), `aCodeWithANulCharacterIsMalformedButOneBeyondTheCutIsNot` (5), `aCodeThatIsBlankOnlyAfterTheCut...` (1), `anOverlongFailureCodeIsCutSoTheStepStillCommitsAndTheEventCarriesTheCutCode` (2, trên Postgres) | có |
| i4 | bỏ kiểm mã null hoặc trống | `ReplyMappingTest,ReplyHandlerTest` | 6 đỏ: `aFailureReplyWithoutATextCodeIsMalformed` (5) và `aCodeThatIsBlankOnlyAfterTheCut...` (1) | có |
| i5 | bỏ kiểm NUL | `ReplyMappingTest,ReplyHandlerTest` | 6 đỏ: `aCodeWithANulCharacterIsMalformedButOneBeyondTheCutIsNot` (5) và `aFailureCodeWithANulCharacterIsMalformedAndLeavesNoTrace` (1, trên Postgres) | có |

Mọi đột biến làm đỏ đúng test được dự đoán; không đột biến nào xanh.

### Các chỗ kế hoạch không chạy được hoặc để ngỏ; sửa nhỏ nhất (đánh số để Task sau và Task 10 tham chiếu)

1. **Giải mã và kiểm TRƯỚC transaction.** Kế hoạch ghi thứ tự: inbox, kiểm key, `apply`. `handle` gọi `toInput` và kiểm bookingId rồi mới mở transaction (inbox, `ReplyService.apply`): thông điệp hỏng không chạm DB, và log "Duplicate delivery" chỉ in kiểu đã khớp một hằng nên không có chuỗi nào từ ngoài vào log. Hành vi nhìn từ ngoài giống nhau (test khẳng định không có dòng inbox sau thông điệp hỏng, `aKeyThatIsNotTheBookingIdIsMalformed`).
2. **`toInput` là `public static` và dùng một `EnvelopeCodec` riêng của lớp**, không nhận bean: Task 7a và 7b gọi nó từ test pact không có Spring. `EnvelopeCodec` không có trạng thái và service không tùy biến nó; nếu một ngày bean được tùy biến thì hai bản sẽ lệch (**guess**: chưa có gì chặn).
3. **Record dây và hằng của trả lời nằm ở `BookingMessages`** (`SeatsHeldReply`, `FailureReply`, `BookingRef`; không có trong danh sách file của Task 4, nhưng bảng cấu trúc file của kế hoạch giao record dây cho file đó). Chỉ ba record cho mười kiểu: các kiểu còn lại chỉ cần `bookingId`. `expiresAt` là `String`, không `Instant`: bộ giải mã `Instant` của Jackson nhận số epoch và chuỗi số, thứ mà mục (1) cấm; `paymentRef` không được đọc (E19).
4. **Mục (2) làm thêm hai điều ngoài đề bài**: mã chỉ còn khoảng trắng SAU khi cắt (40 dấu cách rồi một chữ) bị từ chối, và mã có ký tự NUL bị từ chối. NUL không lưu được vào varchar hay jsonb; đo ở `t4v1`: không có kiểm này, UPDATE ném `DataIntegrityViolationException` (cùng đường hủy transaction như mã dài; từ đó đến DLT là **inferred**). Cặp ranh giới: NUL nằm sau ký tự thứ 40 thì bị cắt đi và được nhận (test `aCodeWithANulCharacterIsMalformedButOneBeyondTheCutIsNot`).
5. **`repo.insert` chỉ tạo PENDING**, nên `ReplyHandlerTest` đặt dòng bằng `seed(...)` (SQL thẳng) cho mọi trạng thái, không `repo.insert` như kế hoạch viết.
6. **`aDuplicateDeliveryIsIgnoredAndDoesNotSendTwice` dùng `PaymentSucceeded` trên booking FAILED, không `SeatsHeld`**: lần giao thứ hai của `SeatsHeld` bị saga bỏ qua (PAYMENT_PENDING nhận SeatsHeld là cặp bị bỏ qua), nên vẫn một dòng outbox dù không có inbox và đột biến a sẽ xanh. `PaymentSucceeded` muộn thì mỗi lần giao đều sinh một `RefundPayment(LATE_PAYMENT)`. Đột biến a đỏ trên test này (bảng trên).
7. **`aTopicThatAppearsAfterTheContextStartsIsPickedUp` dùng broker Kafka riêng và context thứ hai**: `KafkaTestSupport.KAFKA` là một broker cho cả JVM và `TestcontainersConfig` đã tạo `payment.replies` trên đó, nên "context lên khi payment.replies chưa có" không dựng được trên broker dùng chung. Test dựng `KafkaContainer` `apache/kafka:3.9.1` không auto-create, tạo trước ba topic ngoại còn lại, chạy `BookingApplication` thật bằng `SpringApplicationBuilder` (tham số dòng lệnh, vì `.properties()` thua `application.yaml`) trỏ vào CÙNG Postgres của context test, chờ listener có partition của `seat-inventory.replies`, khẳng định `payment.replies` chưa tồn tại và chưa được gán, rồi tạo topic, gửi trả lời và chờ booking đổi trạng thái (tối đa 15 s). Hệ quả: mỗi lần chạy tốn thêm một container Kafka (bộ nhớ không đo; thời gian lớp `ReplyKafkaTest` 27,5 đến 27,8 s ở ba lần chạy riêng, gồm cả lúc khởi động broker và Postgres dùng chung, và 14,1 đến 15,8 s ở các lần chạy đủ), và relay của hai context cùng đọc bảng outbox (**inferred**: không ảnh hưởng khẳng định vì trả lời chỉ đi vào broker thứ hai, nên chỉ context thứ hai tiến được booking).
8. **Hai test thêm** so với danh sách của kế hoạch: `aReplyForAnUnknownBookingOverKafkaIsConsumedAndNeverReachesTheDeadLetterTopic` (E3 qua Kafka thật; đột biến b làm nó đỏ) và cả lớp `ReplyMappingTest` (hàm thuần, 63 ca, không Spring). `aMalformedReplyGoesToItsDeadLetterTopicAndTheNextOneStillRuns` phủ bốn dạng hỏng (không phải JSON, kiểu lạ, kiểu của topic kia đặt nhầm topic theo hai hướng) cho cả hai DLT.
9. **`TestcontainersConfig`**: bean đổi tên `topicsOfThePeers` (không còn `...AndOfBooking`), chỉ còn bốn topic của hai service kia, một partition mỗi cái như trước để test "trả lời tốt đến sau trên cùng partition" thật sự dùng chung partition với bản ghi hỏng. `booking.events` (3 partition) và hai DLT (1 partition) do `BookingTopicsConfig` khai báo; `theThreeTopicsBookingOwnsAreDeclared` khẳng định cả số partition, RF 1, và rằng tập bean `NewTopic` của context chỉ có đúng ba tên đó (booking không khai báo hai topic trả lời của service kia).
10. **Một byte NUL thật lọt vào `ReplyHandler.java`.** Tôi gõ `'\0'` trong một chuỗi mẫu JavaScript nên công cụ ghi file ghi ký tự NUL thật thay cho hai ký tự gạch chéo-không. `javac` vẫn biên dịch (ký tự NUL trong ngoặc đơn là một literal ký tự hợp lệ), mọi test xanh (`t4v2`, `t4v3`, `t4full1`) và chỉ công cụ sửa file của tôi từ chối tệp ("File has NUL bytes") ở lượt đột biến đầu. Sửa: ghi lại tệp với `'\0'` (octal escape của Java), quét mọi tệp đã sửa bằng `grep -P '\x00'` (không còn), rồi chạy lại các đột biến và toàn bộ bộ test sau đó (`t4full2`). Chưa có cổng tự động nào bắt lỗi loại này (**guess**: một bước kiểm byte NUL trong CI sẽ bắt được; chưa làm, ngoài phạm vi của Task).
11. **Số partition của `booking.events` trong test đổi từ 1 sang 3.** Hệ quả ở bất kỳ test nào sau này đọc `booking.events` theo thứ tự toàn cục: chỉ thứ tự theo khóa (bookingId) còn được bảo đảm.

### Chưa kiểm (Task 4)

- **Thời điểm ngoài khoảng.** `Instant.parse` nhận cả năm rất lớn (ví dụ năm 999999999) và các dạng có độ lệch múi giờ; cột `timestamptz` không nhận mọi giá trị đó. Không có test: **inferred** một `expiresAt` như vậy làm UPDATE ném lỗi và đi qua ba lần thử rồi DLT, cùng đường với mã dài trước khi sửa. Seat-inventory ghi `Instant` thật nên không thể gặp trong luồng bình thường.
- **Bản ghi không có value (tombstone).** `ReplyListener` gọi `codec.read(record.value())`; **inferred** một `null` ở đó ném `IllegalArgumentException` của Jackson, không phải `MalformedMessageException`, nên đi qua ba lần thử rồi DLT (payment có cùng hình dạng). Không test.
- **Thông báo của thư viện.** `EnvelopeCodec.read/payload` gắn `JacksonException` làm nguyên nhân, và thông báo của Jackson có thể trích một đoạn của giá trị sai (ví dụ UUID không hợp lệ). Mã của Task 4 không gắn nguyên nhân khi nó tự ném (đã khẳng định bằng `hasNoCause()` cho `expiresAt` và kiểu lạ). Đo cho đúng MỘT ca: `aMalformedReplyGoesToItsDeadLetterTopicAndTheNextOneStillRuns` gửi `this is not json`; log của `t4full2` có bốn dòng `Dead-lettered ...` (đọc không cắt) chỉ mang tên lớp và thông báo của ngoại lệ ngoài cùng (`Not a valid envelope`, `Unknown reply type for this topic`), và `grep -acE "Unrecognized token|this is not json|StreamReadException|JsonParseException"` ra 0: không có đoạn payload nào trong log (**measured**, một ca; các thông báo Jackson khác, như UUID sai, không thử). Bản ghi vào DLT thì mang giá trị gốc và header ngoại lệ (stack trace và chuỗi nguyên nhân) theo thiết kế của `DegradingDeadLetterRecoverer` (đọc ở file; nội dung header không đo): DLT là chỗ để xem bản ghi hỏng, không phải log. Không sửa thư viện.
- **Nhiều context cùng group `booking`.** Mọi context test đang sống đều có một listener cùng group. Bằng chứng duy nhất (measured): bộ test xanh ở `t4full1`, `t4full2`, ba lần `ReplyKafkaTest` và các lần chạy lẻ. Cơ chế (tạm dừng context cache không dùng của Spring Framework 7, như ADR 0009 ghi) vẫn là **inferred**. Nếu một test Kafka hết giờ chỉ khi chạy đủ bộ, hãy tìm dòng INFO `Reply ... for unknown booking` của context khác trước khi tăng thời gian chờ: E3 làm context sai nuốt trả lời một cách im lặng.
- Không có thông điệp thật của seat-inventory hay payment đi qua listener (Task 7a viết pact và verify bằng handler thật của hai service kia).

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
