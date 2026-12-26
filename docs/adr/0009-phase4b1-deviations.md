# ADR 0009 – Phase 4b-1 deviations and measured results

Trạng thái: đang ghi dần theo từng task của kế hoạch `docs/superpowers/plans/2026-12-22-phase4b1-payment.md`. Mỗi mục: kết quả đo thật, lệch so với ADR 0008 và lý do. Nhãn: measured (đã chạy và đọc kết quả), inferred (suy ra từ mã), guess (chưa kiểm).

## Task 0 – Mốc test và môi trường (2026-12-26, JDK 25.0.5, mvn -B test)

Thứ tự reactor: libs/messaging, gateway, event-catalog, seat-inventory.

```
Tests run: 22, Failures: 0, Errors: 0, Skipped: 0
Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
Tests run: 36, Failures: 0, Errors: 0, Skipped: 0
Tests run: 99, Failures: 0, Errors: 0, Skipped: 0
```

Container giữ cổng 8083 trước khi bắt đầu (rỗng là trống): ziptrip-group 
Cổng host của payment dùng trong kế hoạch: 18083

### Đo thêm và lệch so với kế hoạch (Task 0)

- Thời gian reactor của lần chạy mốc: Total time:  03:00 min; kế hoạch ghi 3 phút 31 giây trên HEAD sạch.
- Step 4, cổng: số container Docker giữ ':8083->' là 1, số dòng `netstat -ano` chứa ':8083 ' là 3, số container giữ ':18083->' là 0, số dòng `netstat -ano` chứa ':18083 ' là 0. Kế hoạch ghi 1 và 4 cho hai số đầu ngày 2026-12-22; hai số đầu vẫn khác 0 nên dùng cổng host 18083 như kế hoạch dặn, không đụng container của dự án khác.
- Step 4, dòng đầu: kế hoạch mong 7 container ticketpool-* đang chạy; `compose ps` (không `-a`) liệt kê 1 container. Trạng thái các container ticketpool-* theo `docker ps -a`:

```
ticketpool-seat-inventory-1 | Restarting (1) 15 seconds ago
ticketpool-event-catalog-1 | Exited (255) 47 hours ago
ticketpool-kafka-1 | Exited (255) 47 hours ago
ticketpool-gateway-1 | Exited (255) 47 hours ago
ticketpool-keycloak-1 | Exited (255) 47 hours ago
ticketpool-postgres-1 | Exited (255) 47 hours ago
ticketpool-redis-1 | Exited (255) 47 hours ago
```

  `docker inspect` ticketpool-seat-inventory-1 lúc ghi: RestartCount=131, State.Status=restarting. Đúng hiện trạng kế hoạch đã cảnh báo (measured: seat-inventory ở trạng thái restarting; inferred: nguyên nhân là postgres tắt, chưa đọc log của container); không sửa ở Task 0, Task 7 Step 2 bật cả stack lõi.
- Step 4 chạy trước Step 3 (hai bước độc lập). Lần đo đầu, trước lần chạy mốc test: số container giữ ':8083->' là 1, số dòng `netstat -ano` chứa ':8083 ' là 3, số container giữ ':18083->' là 0, ticketpool-seat-inventory-1 'Up 4 seconds'. Các số trong mục này được đo lại sau lần chạy mốc test (ba số cổng không đổi). RestartCount của ticketpool-seat-inventory-1: 128 giữa lần chạy mốc, 131 lúc ghi mục này.
- Step 6: khối lệnh trong kế hoạch không `source /tmp/tp-4b1/env.sh` mà mỗi lần gọi là một shell mới, nên chạy nguyên văn sẽ ghi cổng 8083 thay vì 18083. Đã thêm `source` ở đầu khối lệnh.
- Step 2: công cụ `ctx_execute` tự đổi `mvn -B` thành `mvn.cmd -B` bên trong heredoc (đo: file sinh ra có dòng `mvn.cmd -B`). `mvnq.sh` và `env.sh` được ghi bằng công cụ ghi file với đúng nội dung của kế hoạch (`mvn -B`). Mọi tệp sau này có `mvn` mà tạo bằng heredoc qua `ctx_execute` phải kiểm lại nội dung.

## Task 1 – Handler lỗi Kafka lên libs/messaging

- Quyết định test-jar (ADR 0008 mục 8 cho chuyển nếu phải chép hơn 80 dòng; measured ở Step 1, trước khi sửa import): KafkaTestSupport 81 dòng + TestcontainersConfig 23 dòng = 104 dòng. Chuyển KafkaTestSupport sang test-jar của libs/messaging; TestcontainersConfig vẫn mỗi service một bản.
- Lệch so với kế hoạch (Step 7): khối lệnh ADR của kế hoạch đếm `wc -l` của TestcontainersConfig sau khi đã thêm dòng import, nên ra 24 thay vì 23 của Step 1 (measured: 23 ở HEAD, 24 trong cây làm việc). Số ghi ở trên lấy từ HEAD.
- Step 2 (chưa đổi hành vi, test-jar nối dây xong): `-pl services/seat-inventory -am test` ra 22 (libs/messaging) và 99 (seat-inventory), BUILD SUCCESS (measured). Reactor resolve được messaging:test-jar mà không cần package hoặc install (measured). maven-jar-plugin ghim version 3.4.1; log không có cảnh báo thiếu version cho plugin này (measured). Log có cảnh báo thiếu version của maven-surefire-plugin ở dòng 82 của services/seat-inventory/pom.xml: cảnh báo đó đã có ở lần chạy mốc trên HEAD (measured: /tmp/tp-4b1/base.log chứa cùng cảnh báo ở dòng 81; dòng dependency task này thêm vào pom đẩy nó xuống dòng 82), không do task này tạo ra.
- Step 3 (đỏ trước khi có bean): `-pl libs/messaging test -Dtest=KafkaErrorHandlingTest` exit=1, BUILD FAILURE, COMPILATION ERROR cannot find symbol tại KafkaErrorHandlingTest.java:[51,64], tức lời gọi kafkaErrorHandler (measured).
- Step 4: thêm bean kafkaErrorHandler vào MessagingConfiguration và `git rm` KafkaErrorHandlingConfig trong cùng bước; grep KafkaErrorHandlingConfig trong services và libs ra 0 tham chiếu (measured). Bean đặt sau dòng khai báo lớp, cách một dòng trống ở hai phía cho khớp kiểu file hiện có.
- Sau khi seat-inventory dùng handler của thư viện: Tests run: 25, Failures: 0, Errors: 0, Skipped: 0;Tests run: 99, Failures: 0, Errors: 0, Skipped: 0; (libs/messaging 25 = 22 + 3 mới; seat-inventory 99), BUILD SUCCESS (measured). Gateway và event-catalog không chạy lại ở task này: chỉ seat-inventory phụ thuộc libs/messaging (measured bằng grep artifactId messaging trong các pom).
- Teeth, cả ba đột biến làm test đỏ như dự đoán; file đã khôi phục và diff với bản sao lưu in RESTORED (measured):
  - (a) FixedBackOff(1000L, 2L) thành (1000L, 0L), `-pl libs/messaging test -Dtest=KafkaErrorHandlingTest`: Tests run: 3, Failures: 1, Errors: 1. aTechnicalFailureIsAttemptedThreeTimesThenDeadLettered FAIL (AtomicInteger(1), mong 3 lần gọi); aFailureThatClearsOnTheSecondAttemptNeverReachesTheDeadLetterTopic ERROR (ConditionTimeoutException sau 20 giây).
  - (c) cùng đột biến (a), `-pl services/seat-inventory -am test -Dtest='SeatCommandKafkaTest#aTechnicalFailure*'`: Tests run: 2, Failures: 2, Errors: 0. Cả aTechnicalFailureIsRetriedAndRolledBackSoTheReplyAppearsOnce (SeatCommandKafkaTest.java:157, mong 1 trả lời, có 0) và aTechnicalFailureThatNeverClearsEndsInTheDeadLetterTopicWithNoSideEffects (SeatCommandKafkaTest.java:178, Mockito TooFewActualInvocations) FAIL.
  - (b) bỏ dòng addNotRetryableExceptions, `-pl libs/messaging test -Dtest=KafkaErrorHandlingTest`: Tests run: 3, Failures: 1, Errors: 0. aMalformedMessageIsAttemptedOnceThenDeadLettered FAIL (AtomicInteger(3), mong 1: listener bị gọi 3 lần thay vì 1). Inferred: test cũ aMalformedMessageGoesStraightToTheDeadLetterTopicAndDoesNotBlockTheNextOne của seat-inventory chỉ kiểm DLT có đúng một bản ghi và thông điệp tốt phía sau vẫn được trả lời (đã đọc mã test), không đếm số lần gọi, nên không bắt được lỗi này; không chạy đột biến (b) trên seat-inventory để kiểm.
- Kiểm thêm sau commit ccecf26 (measured): `-pl services/seat-inventory -am package -DskipTests` (lệnh build của Dockerfile seat-inventory) exit=0, BUILD SUCCESS, libs/messaging/target có messaging-0.1.0-SNAPSHOT-tests.jar. Chưa chạy `docker build` của seat-inventory trong cây này (Task 2 và Task 6 là cổng kiểm đó).
- Boot áp dụng CommonErrorHandler bằng getIfUnique() (inferred từ javap ở kế hoạch, không kiểm lại ở task này): thêm bean ở thư viện mà không xóa KafkaErrorHandlingConfig thì không handler nào được áp dụng, không báo lỗi. Hai thay đổi nằm trong cùng commit.

## Task 2 – Khung module payment

- Bổ sung so với ADR 0008 mục 4 (cần cho đúng ADR 0006 mục 1): cột trace_id varchar(100) (completer trả lời bất đồng bộ phải chép traceId của lệnh); amount_minor và currency cho phép NULL (bia mộ do Refund-trước-Charge chưa biết số tiền), ràng buộc cả hai cùng NULL hoặc cùng có giá trị.
- Non-health path trả 403 (measured), không phải 401. UserDetailsService rỗng (bean noUsers) để Boot không sinh user mặc định (kế hoạch ghi đã đo trong bản sao tạm là thiếu bean này thì Boot log cảnh báo mật khẩu sinh tự động; không chạy lại ở task này, chỉ đo được là có bean thì log Step 5 không có dòng đó).
- Thêm module vào pom gốc làm hỏng build 3 image cũ cho đến khi thêm COPY services/payment/pom.xml (thông báo Child module /src/services/payment of /src/pom.xml does not exist là của bản sao tạm trong kế hoạch, không chạy lại ở task này). Ba dòng COPY nằm trong cùng commit này (measured ở Step 4: grep -c ra 1 trên mỗi Dockerfile của gateway, event-catalog, seat-inventory; chưa chạy docker build ở task này); Task 6 build cả 4 image từ worktree sạch.
- Đỏ trước khi có module (Step 2, measured trong cây này): Could not find the selected project in the reactor: services/payment
- Kết quả Step 5: Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
- Từng lớp (measured, Step 5): MessagingSchemaDriftTest 1 (Failures 0, Errors 0); SecurityTest 3 (Failures 0, Errors 0); ArchitectureTest 3 (Failures 0, Errors 0)
- Flyway trong log Step 5 (measured): 2 dòng 'Successfully applied 2 migrations to schema public, now at version v2' (mỗi context test một lần), cả hai migration V1 payment và V2 messaging; số dòng 'generated security password' trong log: 0.
- Step 1 đến 5 chạy đúng như kế hoạch viết; số đo khớp kế hoạch (7 test, 403). Step 6 lệch một chỗ: khối ADR của kế hoạch ghi "measured" cho hai khẳng định mà kế hoạch chỉ đo trong bản sao tạm (ba image cũ hỏng khi thêm module; cảnh báo mật khẩu sinh tự động khi thiếu bean noUsers). Đã đổi nhãn thành "không chạy lại ở task này", bỏ số giây không đo ở đây, và thêm các dòng bằng chứng lấy từ log Step 2 và Step 5. Task 2 không có bước teeth nên không có đột biến nào được chạy; chưa chạy docker build cho ba Dockerfile đã sửa (cổng kiểm là Task 6).

## Task 3 – Miền thanh toán

- Đỏ trước khi có mã (Step 2, measured trong cây này): exit=1, BUILD FAILURE, 1 khối COMPILATION ERROR, 92 dòng `cannot find symbol`.
- Kết quả Step 7 (measured): Tests run: 52, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS. Từng lớp: PaymentConcurrencyTest 2 (Failures 0, Errors 0); PaymentDecisionTest 11 (Failures 0, Errors 0); PaymentServiceTest 32 (Failures 0, Errors 0); SecurityTest 3 (Failures 0, Errors 0); ArchitectureTest 4 (Failures 0, Errors 0). Khớp số kế hoạch viết (Decision 11, Service 32, Concurrency 2, Architecture 4, Security 3 = 52); không lệch.
- Kiểm thêm ngoài kế hoạch (measured): cả module payment, `-pl services/payment -am test -Dtest='dev/ticketpool/payment/*Test'`: Tests run: 53, Failures: 0, Errors: 0, Skipped: 0, BUILD SUCCESS. 53 = 52 của Step 7 + MessagingSchemaDriftTest 1 (không nằm trong bộ lọc của Step 7), nên các bean mới của miền không làm hỏng test của Task 2.
- ADR 0008 mục 4 có đủ hai bảng Charge (6 dòng) và Refund (4 dòng) nhưng không nói thứ tự kiểm tra khi nhiều dòng cùng khớp (ví dụ dòng VOIDED cộng số tiền khác). Thứ tự dưới đây là quyết định của kế hoạch, không phải của ADR 0008: hợp lệ hóa đầu vào, chèn PENDING bằng ON CONFLICT DO NOTHING, khóa dòng, kiểm số tiền và tiền tệ (PAYMENT_ID_REUSED) trước mọi trạng thái, rồi theo trạng thái. Bia mộ không có số tiền nên Charge muộn nhận PAYMENT_VOIDED; dòng VOIDED từ PENDING cộng số tiền khác nhận PAYMENT_ID_REUSED (test "other amount beats voided").
- Đối chiếu bảng ADR 0008 với test (inferred, đọc ADR 0008 mục 4 và đọc chargeRows/refundRows, không có script): mọi dòng của hai bảng có ít nhất một test có tên; dòng Charge-VOIDED-hoặc-REFUNDED có 3 test, dòng Refund-DECLINED-VOIDED-REFUNDED có 3 test. File surefire TEST-dev.ticketpool.payment.PaymentServiceTest.xml (measured) có 32 testcase: 23 chargeFollowsTheTable, 7 refundFollowsTheTable, 2 test riêng.
- INVALID_PAYMENT_REQUEST không tạo dòng (cột status = NONE ở 8 dòng không hợp lệ, đếm từ mã test). Token lạ hợp lệ tạo dòng DECLINED với failure_code INVALID_PAYMENT_TOKEN nên gửi lại ra đúng trả lời đó. Token quá 50 ký tự hoặc có ký tự điều khiển là INVALID_PAYMENT_REQUEST vì cột varchar(50) không chứa được (lý do từ kế hoạch; test xác nhận hành vi, không xác nhận lý do). ADR 0008 nói token quá dài là INVALID_PAYMENT_REQUEST nhưng không nói về token lạ hay ký tự điều khiển.
- ADR 0008 ghi reason của Refund là chuỗi mở, tối đa 50 ký tự, chỉ để log. Kế hoạch hiểu là không bao giờ từ chối hay lưu reason, chỉ log cắt 50 ký tự (đọc mã PaymentService.refund; không có test cho log). traceId bị bỏ ký tự điều khiển và cắt 100 ký tự trước khi vào DB (test aTraceIdThatTheDatabaseCouldNotStoreIsBoundedBeforeItIsWritten xanh ở Step 7, measured; đầu vào của test là "t" + NUL + 1.000.000 ký tự "x", đếm từ mã test).
- Lỗ hổng tiềm ẩn của seat-inventory (inferred từ đọc mã, không chạy): SeatCommandHandler.java:109 truyền command.traceId() vào outbox.write; OutboxWriter.java:26 đặt nó vào Envelope (ghi vào cột outbox.envelope jsonb) không chặn độ dài hay ký tự điều khiển. SeatCommandHandler.java:56 ghép envelope.type() vào thông báo MalformedMessageException ("Unknown command type " + type). rg MalformedMessageException trong libs và seat-inventory/src/main chỉ ra các chỗ ném và dòng addNotRetryableExceptions của MessagingConfiguration: không có catch nào đổi nó thành trả lời, nên thông báo đi theo đường lỗi (không retry, DLT) chứ không vào trả lời; kế hoạch viết "được phản chiếu", ở đây chỉ xác nhận được đường lỗi đó. Ghi nhận, không sửa ở 4b-1.
- Teeth (measured): bỏ dòng ON CONFLICT DO NOTHING (dòng 41 của PaymentRepository.java, đúng dòng kế hoạch nêu) rồi chạy `-pl services/payment -am test -Dtest=PaymentConcurrencyTest`: Tests run: 2, Failures: 0, Errors: 2, Skipped: 0, BUILD FAILURE. Dòng [ERROR] theo từng test: cả twoSimultaneousChargesForOneBookingProduceOneRowAndOneTerminalOutcome lẫn aChargeRacingARefundEndsInOneConsistentState đều lỗi DuplicateKeyException ("org.springframework.dao.DuplicateKeyException: jOOQ; SQL [insert into "paym...") khi chèn vào bảng payment: hai luồng cùng chèn, luồng thua ném lỗi thay vì chờ. Đột biến làm test đỏ như kế hoạch dự đoán. File đã khôi phục, diff với bản sao lưu in RESTORED. Chỉ chạy lớp PaymentConcurrencyTest dưới đột biến; không đo các lớp khác có bắt được lỗi này hay không.
- Chưa kiểm ở task này: PaymentRepository.lockDuePending không có test nào chạy (completer thuộc Task 4); việc cắt reason khi log không có test; libs/messaging và seat-inventory không chạy lại (bộ lọc -Dtest loại test của messaging, và task này không sửa hai module đó); đột biến chỉ chạy trên PaymentConcurrencyTest.
- Lệch so với kế hoạch: mã và số lượng test không lệch; Step 1 đến 8 chạy đúng như viết, mã chép từ các khối mã của kế hoạch bằng script (không gõ lại tay). Step 9 khác chữ so với khối ADR của kế hoạch: viết lại để mọi số lấy từ output lệnh, đổi nhãn khẳng định về seat-inventory thành inferred, thêm lần chạy cả module (53 test) và đối chiếu bảng ADR 0008. Commit mã 90958d0 dùng đúng thông điệp của kế hoạch; phần ADR này nằm trong một commit docs riêng ngay sau đó.
