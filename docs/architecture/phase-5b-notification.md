# Giai đoạn 5b: vé qua thư và trên trang đặt chỗ

Mục tiêu: khách có booking CONFIRMED nhận vé qua thư và mở được vé ngay trên trang đặt chỗ; một mail server hỏng không chạm tới booking hay consumer Kafka, và một thư bị từ chối không chặn thư của người khác (một server chậm thì có thể làm chúng chậm, mục 7). Service mới `notification` đọc `booking.events`, giữ một dòng cho mỗi booking đã xác nhận, gửi thư bằng một job riêng và trả vé qua REST. Thiết kế: [ADR 0012](../adr/0012-phase5-design.md), mục 4 (D17 đến D22). Mọi chỗ lệch kế hoạch và mọi số đo: [ADR 0014](../adr/0014-phase5b-deviations.md).

Nhãn: **measured** là đã chạy và đọc số; **inferred** là suy ra từ mã, tài liệu hoặc một số đo khác; **guess** là đoán. Câu không có nhãn mô tả mã hoặc cấu hình đã đọc, không phải một lần chạy. Các sơ đồ vẽ tay từ mã đã đọc. Cả hai sơ đồ của trang này được `mermaid.parse` của mermaid 11.17.2 đọc được (measured, trong jsdom); chưa render ra ảnh và chưa xem trên GitHub, nên chưa biết GitHub chạy phiên bản nào.

## 1. Khách thấy gì

- **Thư** "Vé TicketPool TP-xxxxxxxx" với mã vé và danh sách ghế. Mặc định của repo này **không gửi thư thật**: service chỉ ghi một dòng log. Thư thật chỉ đi khi đặt `NOTIFICATION_MAIL_SMTP_HOST`, và đích duy nhất đã thử là mailpit, một hộp thư giả chạy trong Compose.
- **Nút "Xem vé"** trên trang của một booking CONFIRMED: bấm thì hiện "Mã vé: TP-xxxxxxxx" và danh sách ghế. Vé đọc được ngay khi dòng của nó tồn tại, dù thư đang chờ, đã gửi hay đã hỏng. Chưa có vé thì trang hỏi lại mỗi 2 giây trong tối đa 30 giây rồi hiện "Chưa lấy được vé…" và nút "Thử lấy lại vé".

Mã vé là `TP-` cộng 8 ký tự hex đầu của booking id. Nó là nhãn để đọc cho người, không phải bằng chứng quyền vào cửa.

![Vé trên trang đặt chỗ: mã vé và ghế](../evidence/phase5b-ticket.png)

![Thư vé trong mailpit, địa chỉ demo ở example.test](../evidence/phase5b-mail.png)

## 2. Trạng thái của một thư

```mermaid
stateDiagram-v2
  [*] --> PENDING: "BookingConfirmed có địa chỉ dùng được"
  [*] --> NO_RECIPIENT: "không có địa chỉ, hoặc địa chỉ không dùng được"
  PENDING --> SENT: "mail server đã nhận"
  PENDING --> PENDING: "lần 1 đến 5 hỏng: thử lại sau 1 giây, 5 giây, 30 giây, 2 phút, 10 phút"
  PENDING --> FAILED: "lần 6 hỏng, hoặc tiến trình chết ở lần 6 (ATTEMPTS_EXHAUSTED)"
  SENT --> [*]
  FAILED --> [*]
  NO_RECIPIENT --> [*]
```

Lần thử được đếm **lúc nhận việc**, không phải lúc xong, nên một tiến trình chết giữa chừng vẫn tốn một lần thử và không dòng nào ở PENDING mãi mãi. Chỉ PENDING giữ địa chỉ; ràng buộc CHECK của bảng từ chối mọi trạng thái khác còn địa chỉ.

## 3. Luồng: từ bản ghi Kafka tới thư

```mermaid
sequenceDiagram
  participant K as "Kafka booking.events"
  participant L as "BookingEventListener"
  participant D as "Postgres notify"
  participant J as "DeliveryScheduler (mỗi 0,5 giây)"
  participant M as "MailSender (log hoặc SMTP)"
  K->>L: "BookingConfirmed"
  L->>D: "giao dịch 1: processed_messages + dòng notification"
  Note over L,D: "commit rồi mới commit offset, trùng messageId hoặc trùng booking thì không đổi gì"
  J->>D: "giao dịch 2: khóa một dòng đến hạn (SKIP LOCKED), attempts + 1, lease 6 phút"
  J->>M: "gửi, không giao dịch, không giữ kết nối DB"
  M-->>J: "Delivered hoặc Refused(mã lỗi)"
  Note over J,D: "CHẾT Ở ĐÂY: thư đã đi mà dòng vẫn PENDING. Lease hết hạn thì gửi lại cùng thư, cùng Message-ID"
  J->>D: "giao dịch 3: SENT, hoặc hẹn lần sau, hoặc FAILED, rời PENDING thì xóa địa chỉ"
```

Vé đi đường khác và không chờ thư: trình duyệt gọi `GET /api/notifications/{bookingId}/ticket` qua gateway, `notification` tự kiểm JWT lần nữa rồi đọc chính dòng đó.

## 4. Vì sao làm vậy

- **Lease thay cho khóa giữ suốt lúc gửi.** Một cuộc nói chuyện SMTP có thể lâu nhiều giây; giữ giao dịch suốt lúc đó là giữ một kết nối DB và một khóa hàng. Lease là một mốc thời gian trong dòng: hết hạn thì ai cũng nhận lại được. Cái giá là at-least-once (mục 7).
- **Lease 6 phút, lâu hơn mọi lần gửi tới một server im lặng.** Lần gửi dài nhất = kết nối 5 giây + ghi 5 giây + 10 lần đọc x 30 giây = 310 giây; service không khởi động nếu lease ngắn hơn. Timeout đọc là 30 giây vì một server khỏe có thể nhận thư rồi mới trả lời chậm: với 5 giây, nó nhận tới 6 bản và dòng thành FAILED (measured, ADR 0014 F2).
- **Tắt service thì gửi nốt thư đang gửi và không nhận thêm dòng nào.** Pha tắt của Spring là 320 giây (đủ cho lần gửi dài nhất 310 giây và 10 giây để ghi kết quả; service từ chối khởi động nếu pha ngắn hơn), `stop_grace_period` của Compose là 345 giây. Con số 345 là ngân sách chứ không phải trần: bình thường service tắt trong vài giây (measured với server mất 1,5 giây mỗi thư: 1 đến 2 giây), nhưng khi database ngừng trả lời thì mỗi pha chờ tới 320 giây của riêng nó và listener Kafka không bị giữ ở 10 giây. Measured với pha thu nhỏ còn 15 giây: listener bị khóa mất 15,0 giây; job, listener và một request cùng bị khóa mất 50,2 giây. Ở 320 giây đó là tới khoảng 965 giây (inferred, chưa chạy ở độ dài này), nên Docker giết container lúc 345 giây. Cả hai lần chạy thu nhỏ không mất bản ghi nào: instance sau nhận lại.
- **Mỗi lượt nhận một dòng.** Nhận cả lô thì lease của dòng cuối hết hạn trong lúc các thư đầu đang gửi.
- **Kết quả có hàng rào.** Một lỗi chỉ được ghi bởi đúng lần thử đã gây ra nó; một lần gửi xong thì được ghi dù của lần thử nào, vì thư đã đi.
- **Không outbox, không dead-letter topic.** Service không gửi thông điệp Kafka nào, và một DLT sẽ là một nơi nữa chứa địa chỉ. Bản ghi hỏng thì log tọa độ (partition, offset) rồi bỏ qua; database không trả lời thì thử lại mãi, vì bỏ qua là mất vé. Đây là chỗ lệch có chủ ý so với spec 4.5 (ADR 0014, V3).
- **Vé của người khác và vé không tồn tại là cùng một 404.** Nếu khác nhau thì endpoint thành chỗ dò booking id. Chủ booking và role `admin` đọc được vé.
- **Vé không phụ thuộc thư.** Thư FAILED không lấy đi vé của khách.

## 5. Địa chỉ nằm ở đâu và khi nào mất

Trong service này địa chỉ chỉ nằm ở một cột, chỉ khi dòng còn PENDING, và bị xóa trong cùng câu lệnh đưa dòng sang SENT hoặc FAILED. Nó vẫn nằm trong bảng của booking và trong topic `booking.events` (ADR 0010); giai đoạn này không đổi điều đó.

| Đường địa chỉ có thể lọt ra | Được chặn và chứng minh bởi |
|---|---|
| chính bức thư (lối ra duy nhất có chủ ý) | `PrivacyTest` (đối chứng dương), `SmtpMailSenderTest` |
| chữ trong lỗi của mail server | `SmtpMailSenderTest`, `DeliveryServiceTest`, `PrivacyTest` |
| log của listener và error handler Kafka | `BookingEventsKafkaTest` |
| bản sao dead-letter | `ArchitectureTest.theOutboxHalfOfTheLibraryIsNotUsed`, và offset của `booking.events.DLT` ở 0 trong `BookingEventsKafkaTest` |
| lỗi Postgres ("Failing row contains") | `PrivacyTest.aDatabaseErrorDoesNotQuoteTheRow` |
| JSON của vé, thân lỗi, header | `PrivacyTest`, `TicketApiTest` |
| tên và nhãn của metric | `PrivacyTest` (một lần quét ở cuối luồng) |
| dòng sau khi gửi | `PrivacyTest`, ràng buộc CHECK của bảng |
| màn hình web | `TicketPanel.test.tsx`, `web/e2e/booking.spec.ts` |
| log của container thật | `scripts/verify-phase5b.sh`, mục 7 |

Log dùng một dấu vân tay của người nhận (SHA-256 với muối ngẫu nhiên của từng tiến trình, 8 hex). Ở DEBUG, jOOQ ghi giá trị bind và thư viện mail ghi người nhận, đều có địa chỉ (measured). `application.yaml` ghim cả hai ở INFO nên bật root=DEBUG vẫn không lộ địa chỉ (`PrivacyTest`). **Đừng bật riêng `org.jooq` hay `org.eclipse.angus.mail` ở DEBUG** trên môi trường dùng chung. Tomcat từng ghi nguyên dòng header bị từ chối, kể cả token của người gọi; logger đó nay ở WARN (`RejectedHeaderTest`).

Các ghim này được chứng minh ở root=DEBUG, **không phải** ở root=TRACE. Reviewer thấy ở TRACE (measured bởi reviewer, chưa chạy lại ở đây): `org.apache.coyote.http11.Http11InputBuffer` in token của người gọi (image thật với `LOGGING_LEVEL_ROOT=TRACE`, 3 trên 3 request), còn `org.postgresql.core.v3.QueryExecutorImpl` và `HandlerMethod` của `org.springframework.messaging` in địa chỉ và owner (JVM của test, root=TRACE). Cùng image đó không in token, địa chỉ hay owner nào ở root=DEBUG, kể cả `org.apache.coyote=DEBUG`. **Đừng bao giờ bật TRACE** trên service đang xử lý token hay địa chỉ thật. Cũng vì `Http11Processor` ở WARN, một header bị từ chối nay nhận 400 mà **không để lại dòng log nào** (measured bởi reviewer trên container thật): ai gỡ lỗi một request sai định dạng cần biết rằng log im lặng là do ghim này, không phải request không đến, và nâng logger đó lên INFO sẽ in giá trị header, kể cả token.

## 6. Chứng cứ

**Số test** (measured, cổng cuối sau vòng review 1, 2026-12-31, code của commit f6c857a). `mvn -B test` toàn reactor: BUILD SUCCESS trong 11 phút 31 giây; messaging 62, gateway 15, event-catalog 36, seat-inventory 114, payment 97, booking 563, realtime 240, notification 160 (tổng 1287, cộng tay); dòng log dài nhất 827 ký tự. Web: `typecheck`, `lint` và `build` exit 0; vitest 31 file, 664 test; `test:pact` 2 file, 12 test; Playwright 14 test trên stack thật trong 50,4 giây. Trivy 0.77.0 trên image notification chạy ở cổng của Task 15 và ở reviewer (commit bfb96fc): 0 lỗ hổng CRITICAL hoặc HIGH có bản vá; **không chạy lại** sau vòng review 1, vì không `pom.xml` nào đổi từ hai commit đó và CI chạy Trivy (ADR 0014, "Not verified"). Test dùng Postgres và Kafka thật qua Testcontainers, không mock database.

**Sau vòng review 2** (measured, 2026-12-31): năm điểm LOW và một thông báo sai (ADR 0014, "Review round 2"). Module notification 165 test (160 trước đó), messaging 62; web 31 file, 666 test; `test-verify-phase5b-stub.sh` 15 case; image notification build lại từ chối khởi động khi pha tắt ngắn hơn lần gửi dài nhất cộng 10 giây hoặc khi một timeout nhỏ hơn 1 ms, và `verify-phase5b.sh` trên container mới qua 7 mục. **Không chạy lại** cả reactor, Playwright và Trivy (CI chạy); các số ở mục này vẫn là của cổng cuối sau vòng review 1.

**Sau vòng review 1** (measured, 2026-12-31): `docker stop` image mới giữa lúc còn hàng đợi, 3 lần: không dòng nào còn lease, không thư nào gửi hai lần (trước đó 3 trên 3 lần có một thư gửi hai lần). Review lần hai (trang web, cách script kết thúc, tài liệu) sửa thêm sáu điểm nhỏ. Bảng: ADR 0014, "Review round 1 (backend)", "Review round 1 (edge)" và "Final gate after review round 1"; số test ở trên là của cây sau cả hai.

**Trên stack thật** (measured). `scripts/verify-phase5b.sh` chạy qua gateway với token Keycloak thật; ba lần liên tiếp và lần của cổng cuối đều exit 0, mỗi lần khoảng 70 giây (74 giây ở cổng sau vòng review 1):

| Mục | Kết quả |
|---|---|
| 1 | không token 401; không có vé 404 `TICKET_NOT_FOUND`; `Accept: text/html` 406 |
| 2 | booking thật CONFIRMED: vé đúng mã và ghế, dòng SENT sau 1 lần gửi, địa chỉ đã xóa, đúng một lần gửi |
| 3 | người khác đọc vé đó: 404 giống từng byte thân trả lời của "không có vé" |
| 4 | `BookingConfirmed` thứ hai với `messageId` khác: dòng không đổi, không gửi thêm |
| 5 | người nhận luôn hỏng: 6 lần thử, FAILED, địa chỉ đã xóa |
| 6 | mail server hỏng hoàn toàn: booking thật vẫn CONFIRMED, thư FAILED sau 6 lần, vé vẫn đọc được |
| 7 | log của cả ba đời container: có đủ các booking của lần chạy, không địa chỉ, không token, dòng dài nhất 385 ký tự (con số mà mục 7 in ra; đã đọc ở lần chạy thật của reviewer, của test KILL và của cổng cuối; chưa tra đó là dòng nào) |

Mục 5 và 6 chạy với khoảng chờ 1 giây; lịch mặc định 1 giây đến 10 phút chỉ được kiểm trong test đơn vị. Một lần chạy với mailpit cho đúng một thư trong hộp. Script tạo lại riêng container notification và trả nó về mặc định ở mọi lối ra (EXIT, INT, TERM, HUP). Lần chạy trước bị `kill -9` (container tắt, hoặc còn ở backoff ngắn hay fail-mode ALWAYS) thì lần này trả lại **trước khi bán ghế**, với một dòng INFO; "mặc định" là giá trị mà `docker compose config` cho hai biến đó, nên backoff đặt trong `.env` không bị coi là lệch; postgres hoặc kafka không chạy thì script dừng ngay với một dòng FAIL và không đụng container; hai lần chạy cùng lúc thì lần thứ hai bị khóa từ chối ngay. `scripts/test-verify-phase5b-interrupt.sh` ngắt script thật bằng TERM, INT, HUP và `kill -9` rồi kiểm điều đó trên stack thật (measured); `scripts/test-verify-phase5b-stub.sh` chạy cùng script với docker giả, 15 case (9 của vòng review 1, thêm 6 của vòng 2: stack tắt, backoff trong `.env`, lần trả lại ở đầu thất bại, tín hiệu giữa lúc trả lại, `TMPDIR` chưa có, `TMPDIR` không tạo được), kể cả hai lần chạy cùng lúc và khóa của một lần chạy đã chết (measured, chỉ với docker giả: khóa, stack tắt và backoff trong `.env` chưa bị thử trên stack thật, ngoài việc lần chạy sau `kill -9` đã chạy xong).

**Hợp đồng.** Message pact `pacts/notification-booking-events.json` (consumer `notification`, provider `booking-events`, 3 tương tác) do `BookingEventsPactTest` sinh ra và được booking kiểm bằng outbox thật của nó.

**Bộ nhớ** (measured, `docker stats`, giới hạn 512 MiB, ngưỡng của repo 80% = 409.6 MiB): notification 350.4 đến 364.3 MiB trong mọi mẫu của Task 12, 13 và 14; sau cổng cuối của Task 15 368.1 MiB (71.88%), sau cổng cuối của vòng review 1 365.1 MiB (71.31%); mẫu cao nhất đã đọc là 383.1 MiB (74.8%), ngay trước vòng review 1; image sau review 339.9 đến 375.5 MiB. mailpit 7.0 đến 9.0 MiB (giới hạn 64 MiB). Một thư không phải là tải: chưa đo bộ nhớ khi có nhiều thư. Bảng: [resource-baseline.md](../runbooks/resource-baseline.md), mục "notification (phase 5b)".

**Răng.** Mỗi quy tắc chính có một đột biến cố ý làm test được nêu chuyển đỏ; ADR 0014 liệt kê từng cái, kể cả những đột biến ban đầu vẫn xanh.

## 7. Giới hạn trung thực

1. **At-least-once, không phải exactly-once.** Chết giữa gửi và đánh dấu thì khách nhận hai thư giống nhau, cùng `Message-ID` (test mô phỏng; reviewer đã thấy trên container thật khi Docker giết nó giữa lúc gửi). Tắt bình thường không còn gây ra việc đó, trừ khi lần gửi đang dở dài hơn 320 giây hoặc database ngừng trả lời tới mức việc tắt vượt 345 giây của Docker (mục 4). Hai đường khác cho cùng kết quả: câu trả lời của mail server bị mất hoặc đến muộn hơn 30 giây (measured trong test với timeout ngắn: hết giờ sau khi gửi xong nội dung là kết quả không biết được), và một lần gửi dài hơn lease (measured: một server nhỏ giọt giữ 17,6 giây so với 6 giây của công thức; việc hai instance cùng gửi khi đó là inferred).
2. **Booking xác nhận trước lần khởi động đầu tiên của group không có thư và không có vé** (measured: 50 booking cũ, 0 dòng). Trang của chúng hiện "Chưa lấy được vé…" (inferred từ mã của trang).
3. **Một booking xác nhận lúc service đang tắt bị mất** nếu lần khởi động đầu tiên của group từng bị dừng giữa lúc nhận partition và lúc callback chạy (measured: 3 trên 6 lần trong một phép thử cố ý). Tương tự nếu group vắng mặt quá 7 ngày và offset hết hạn (inferred, mặc định của broker).
4. **Từ chối vĩnh viễn (5xx) vẫn được thử lại** đủ sáu lần, khoảng 12 phút 36 giây với cấu hình mặc định (tổng của năm khoảng chờ).
5. **Không TLS, không đăng nhập SMTP.** Chưa chạy với mail server thật nào; chỉ với server giả trong test và mailpit.
6. **Thư FAILED không được gửi lại bằng tay**: không có nút, không có endpoint. Khách vẫn đọc vé trên trang.
7. **Một mail server nhỏ giọt có thể giữ job lâu hơn lease**: timeout đọc tính cho từng lần đọc. Job có một luồng nên một thư chậm làm chậm mọi thư của instance đó: một server im lặng giữ luồng khoảng 30 giây mỗi thư (inferred). Thư của một tiến trình bị giết chờ tới 6 phút mới được gửi lại.
8. **Chỉ chạy một instance** trên stack thật; hai instance chỉ có trong một test.
9. **Chưa có thời hạn lưu** cho các dòng `notification` và `processed_messages`: chúng chỉ tăng.
10. **Role `admin`** chỉ được thử bằng token giả trong test: realm dev không có người dùng nào mang role đó.
11. **Gateway trả 500, không phải 502 hay 503, khi không nối được tới notification**, và ghi stack trace (measured một lần: "Connection refused" ngay sau khi tạo lại container; nguyên nhân inferred: gateway còn giữ địa chỉ cũ; ADR 0014 V12). Trang đặt chỗ coi 5xx là "chưa có" và hỏi lại tới 30 giây.
12. **`verify-phase5b.sh` bật chế độ hỏng cho cả service** trong mục 6: booking của người khác xác nhận đúng lúc đó cũng mất thư. Chỉ chạy trên stack dev. Một khóa theo tên container cho phép một lần chạy tại một thời điểm.
13. **Thêm partition cho `booking.events` khi notification đang chạy làm mất vé** của các bản ghi vào partition mới trước khi consumer thấy nó (measured bởi reviewer; mặc định tới 5 phút). Topic có 3 partition và hiện không gì thêm; tăng số trong `BookingTopicsConfig` của booking thì sẽ thêm khi booking khởi động (inferred). Thứ tự an toàn (inferred, chưa chạy): [add-booking-events-partitions.md](../runbooks/add-booking-events-partitions.md).
14. **Các service khác vẫn ghi nguyên dòng header bị từ chối vào log**, kể cả token (measured với realtime và booking; inferred với payment, seat-inventory, event-catalog và gateway). Không sửa trong PR này.

## 8. Bản đồ từ câu hỏi tới file

| Muốn hiểu | Mở |
|---|---|
| Bản ghi Kafka thành một dòng | [BookingEventListener.java](../../services/notification/src/main/java/dev/ticketpool/notification/messaging/BookingEventListener.java), [BookingEventHandler.java](../../services/notification/src/main/java/dev/ticketpool/notification/messaging/BookingEventHandler.java) |
| Vì sao không có outbox và DLT | [MessagingWiring.java](../../services/notification/src/main/java/dev/ticketpool/notification/config/MessagingWiring.java) |
| Số lần thử, khoảng chờ, khi nào bỏ cuộc | [DeliveryPolicy.java](../../services/notification/src/main/java/dev/ticketpool/notification/app/DeliveryPolicy.java), [application.yaml](../../services/notification/src/main/resources/application.yaml) |
| Nhận việc, gửi, ghi kết quả | [DeliveryService.java](../../services/notification/src/main/java/dev/ticketpool/notification/app/DeliveryService.java), [NotificationRepository.java](../../services/notification/src/main/java/dev/ticketpool/notification/persistence/NotificationRepository.java) |
| Bảng và các ràng buộc | [V1__notification.sql](../../services/notification/src/main/resources/db/migration/V1__notification.sql) |
| Gửi SMTP, chỉ ghi log, hỏng theo yêu cầu | [SmtpMailSender.java](../../services/notification/src/main/java/dev/ticketpool/notification/mail/SmtpMailSender.java), [LoggingMailSender.java](../../services/notification/src/main/java/dev/ticketpool/notification/mail/LoggingMailSender.java), [FailingMailSender.java](../../services/notification/src/main/java/dev/ticketpool/notification/mail/FailingMailSender.java) |
| Ai đọc được vé, và các câu trả lời lỗi | [TicketService.java](../../services/notification/src/main/java/dev/ticketpool/notification/app/TicketService.java), [ProblemAdvice.java](../../services/notification/src/main/java/dev/ticketpool/notification/web/ProblemAdvice.java) |
| Nút "Xem vé" | [TicketPanel.tsx](../../web/src/booking/TicketPanel.tsx), [useTicket.ts](../../web/src/booking/useTicket.ts) |
| Hợp đồng với booking | [notification-booking-events.json](../../pacts/notification-booking-events.json) |
| Kiểm chứng trên stack thật | [verify-phase5b.sh](../../scripts/verify-phase5b.sh), [test-verify-phase5b-interrupt.sh](../../scripts/test-verify-phase5b-interrupt.sh), [test-verify-phase5b-stub.sh](../../scripts/test-verify-phase5b-stub.sh) |
