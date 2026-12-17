# TicketPool – Thiết kế hệ thống đặt vé sự kiện (microservice)

Ngày: 2026-12-17 · Trạng thái: thiết kế đã được người dùng duyệt từng phần (1, 2, 3), chờ duyệt bản spec tổng hợp.

## 1. Mục tiêu và phạm vi
- Dự án học microservice ở mức gần enterprise, phục vụ chuẩn bị tuyển dụng backend Java.
- Domain: bán vé sự kiện, **ghế có số cụ thể**, có sơ đồ ghế, nhiều người tranh cùng một ghế.
- Phạm vi: backend nhiều service, UI đầy đủ (React + TypeScript), hạ tầng chạy local (Docker Compose, kind), mã Terraform cho AWS (chỉ viết, không apply).
- Ngoài phạm vi: cổng thanh toán thật, ứng dụng di động, đa tiền tệ, hoàn tiền một phần.
- Dự án SimpleBank (migrate Go sang Java, modular monolith) bị **tạm dừng**; không thuộc spec này.

## 2. Quyết định công nghệ
| Hạng mục | Chọn |
|---|---|
| Ngôn ngữ / framework | Java 25 LTS, Spring Boot 4, virtual threads |
| Giao tiếp bất đồng bộ | Kafka (KRaft, 1 broker khi dev) |
| Dữ liệu | Postgres (database + user riêng cho mỗi service, dùng chung 1 instance khi dev), Redis |
| Định danh | Keycloak (OIDC, Authorization Code + PKCE) |
| Truy cập DB | **jOOQ** cho mọi service có DB, trừ `event-catalog` dùng **JPA/Hibernate** (mục tiêu học và tuyển dụng); Flyway cho migration |
| Resilience | Resilience4j |
| Quan sát | OpenTelemetry, Micrometer/Prometheus, Grafana, Loki, Tempo |
| UI | React + TypeScript (Vite), SSE cho realtime |
| Test | JUnit 5, Testcontainers, ArchUnit, **Pact** (consumer-driven, gồm UI React và Kafka message pact), Playwright, k6 |
| Đóng gói / triển khai | Docker, Helm, kind, Terraform (EKS, MSK, RDS, ElastiCache), GitHub Actions |

JVM trong container: `-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=75`, GC cấu hình qua `JAVA_OPTS`; chọn cuối cùng dựa trên số đo (pod nhỏ có thể hợp G1).
Máy dev có JDK 21; cần cài JDK 25. Phiên bản Spring Boot 4 và các thư viện phải được kiểm tra lại khi bắt đầu triển khai.

## 3. Kiến trúc
| Service | Vai trò | Dữ liệu |
|---|---|---|
| gateway | Spring Cloud Gateway: xác thực JWT, rate limit, định tuyến, kiểm tra token hàng chờ | Redis |
| event-catalog | Sự kiện, địa điểm, sơ đồ ghế | Postgres |
| seat-inventory | Trạng thái ghế, giữ ghế có hạn; lõi chống bán trùng | Postgres (nguồn đúng), Redis (cache đọc) |
| booking | Điều phối saga đặt vé | Postgres + outbox |
| payment | Cổng thanh toán giả, cấu hình tỉ lệ lỗi và độ trễ | Postgres + outbox |
| notification | Email và vé điện tử | Postgres |
| waiting-room | Hàng chờ ảo khi mở bán | Redis |
| realtime | Nghe Kafka, đẩy trạng thái ghế xuống trình duyệt qua SSE | Không có DB |

Nguyên tắc:
- Mỗi service sở hữu dữ liệu riêng; không join chéo, không đọc DB của nhau. Ép bằng ArchUnit và contract test.
- Giao tiếp qua Kafka (bất đồng bộ) hoặc REST/gRPC qua gateway.
- Saga kiểu **orchestration**, `booking` điều phối.

### Truy cập dữ liệu
- jOOQ sinh code từ migration Flyway; chạy ở mọi service có DB trừ `event-catalog`.
- `event-catalog` dùng JPA/Hibernate cho dữ liệu có quan hệ (sự kiện, địa điểm, khu, hàng). Chỉ lưu **bố cục** (khu, hàng, số ghế mỗi hàng), không map từng ghế thành entity; trạng thái từng ghế thuộc `seat-inventory`.
- Có test cố ý phát hiện N+1 bằng thống kê Hibernate, để bài học có chứng cứ.
- Thư viện outbox viết bằng `JdbcClient` thuần để dùng được ở cả hai nơi.

## 4. Nghiệp vụ cốt lõi
### 4.1 Trạng thái ghế
`AVAILABLE` → `HELD(hold_id, expires_at)` → `SOLD`. `HELD` quay về `AVAILABLE` khi hết hạn hoặc bị nhả.

### 4.2 Chống bán trùng
Giữ ghế là **một câu `UPDATE` có điều kiện** duy nhất: chỉ đổi ghế `AVAILABLE`, hoặc `HELD` đã quá `expires_at`. So số dòng bị ảnh hưởng với số ghế yêu cầu; thiếu thì rollback cả nhóm. Postgres là nguồn đúng duy nhất; Redis chỉ là cache đọc cho sơ đồ ghế. Nếu k6 cho thấy Postgres là nút thắt thì mới cân nhắc đường nhanh bằng Redis, có số đo làm căn cứ.

### 4.3 Hết hạn giữ ghế
Tính đúng đắn không phụ thuộc job nền, vì điều kiện `expires_at` nằm trong câu lệnh giữ ghế. Một job quét định kỳ (`SKIP LOCKED`, an toàn khi chạy nhiều bản) đưa ghế quá hạn về `AVAILABLE` và phát `SeatsReleased` để UI cập nhật.

### 4.4 Saga đặt vé
`POST /bookings` (kèm `Idempotency-Key`) → `PENDING` → `HoldSeats` → `SEATS_HELD` → `ChargePayment` → `PAYMENT_PENDING` → `PaymentSucceeded` → `ConfirmSeats` → `SOLD` → `CONFIRMED` → gửi email vé.

Bù trừ:
- Giữ ghế thất bại → `FAILED`.
- Thanh toán thất bại → `ReleaseSeats` → `FAILED`.
- Thanh toán thành công nhưng hold đã hết hạn: `ConfirmSeats` bị từ chối (điều kiện `hold_id` và `expires_at`) → `RefundPayment` → `EXPIRED`.
- Người dùng hủy → `ReleaseSeats` → `CANCELLED`.
- Booking kẹt ở `PAYMENT_PENDING` quá hạn tự bù trừ; job đối soát đưa booking kẹt về trạng thái cuối hợp lệ.

### 4.5 Độ tin cậy thông điệp
- Mỗi service dùng transactional outbox; **relay tự viết** (vòng lặp `SELECT … FOR UPDATE SKIP LOCKED` theo lô, gửi Kafka, đánh dấu đã gửi) đẩy sang Kafka (at-least-once). Debezium/CDC là bài tập nâng cao sau, không thuộc phạm vi đầu.
- Consumer idempotent: bảng `processed_messages` ghi `messageId` trong cùng transaction với xử lý.
- Khóa partition theo `eventId` hoặc `bookingId`; retry topic cho lỗi tạm, DLQ cho lỗi vĩnh viễn.

### 4.6 Hàng chờ mở bán
`waiting-room` cấp token theo lô; `gateway` chỉ cho `/bookings` đi qua nếu token hợp lệ, để tải vào hệ thống theo tốc độ định sẵn.

### 4.7 Realtime
`realtime` đẩy `SeatsHeld`, `SeatsReleased`, `SeatsSold` qua SSE. Khi kết nối, client nhận snapshot kèm số phiên bản rồi nhận thay đổi; nếu số phiên bản bị nhảy, client tải lại snapshot.

## 5. Resilience và xử lý lỗi
- Lời gọi đồng bộ giữa service: timeout, retry có giới hạn + jitter, circuit breaker, bulkhead riêng cho luồng thanh toán.
- Lỗi theo `ProblemDetail` (RFC 7807) kèm `traceId` và mã nghiệp vụ (`SEAT_ALREADY_HELD`, `HOLD_EXPIRED`...). Lỗi 500 không lộ chi tiết nội bộ.
- Tắt êm: ngừng nhận thông điệp, xử lý nốt việc dở, rồi thoát.

## 6. Bảo mật
- Keycloak cấp JWT; gateway kiểm tra chữ ký + rate limit; **mỗi service tự kiểm tra lại JWT** (zero trust).
- Vai trò `customer`, `organizer`, `admin`; khách chỉ xem booking của mình.
- Service-to-service dùng client credentials riêng; K8s có NetworkPolicy.
- Secret không nằm trong repo: `.env.example` giá trị giả; K8s dùng External Secrets. CI chạy gitleaks, Trivy, sinh SBOM.

## 7. Chiến lược test
- Integration: Testcontainers (Postgres, Kafka, Redis thật), không mock DB.
- Đồng thời: nhiều luồng giữ chung ghế hoặc nhóm ghế chồng lấn; đúng một người thắng, không bán trùng.
- Saga: từng nhánh bù trừ, gồm ca hold hết hạn sau khi thanh toán; `payment` giả cấu hình được lỗi.
- Contract test bằng Pact giữa các cặp service, gồm UI React (Pact JS) và message pact cho Kafka. Giai đoạn đầu chia sẻ file pact trong monorepo; sau đó thêm Pact Broker (Docker, profile `full`) và `can-i-deploy`; ArchUnit ép ranh giới.
- E2E: Playwright trên Compose profile `core`.
- Tải: k6 ở mức rút gọn cho máy 16 GB; đo p95/p99, số lần bán trùng (phải bằng 0), tốc độ phục hồi. Số tuyệt đối trên máy dev không đại diện production và phải được ghi rõ như vậy.

## 8. Quan sát
OpenTelemetry trace xuyên service và Kafka (propagate qua header), Micrometer/Prometheus, log JSON có `traceId`. Dashboard Grafana: tỉ lệ giữ ghế thành công, độ trễ saga, lag consumer, số message DLQ. Nằm trong Compose profile `full`.

## 9. Triển khai
- Dockerfile nhiều tầng, user không phải root.
- Một Helm chart dùng chung, values riêng từng service; probe Actuator, HPA, requests/limits; Flyway chạy bằng `Job`.
- kind để chạy toàn bộ cục bộ. Terraform chỉ được kiểm bằng `validate`/`fmt`; `apply` do người dùng quyết định và chịu chi phí.
- CI theo từng service (GitHub Actions, chỉ build thư mục thay đổi): build, test, ArchUnit, quét bảo mật, build image. Push `main` đẩy ECR qua OIDC. Deploy EKS là job riêng, cần người duyệt.

## 10. Ngân sách tài nguyên (máy 16 GB, ước lượng chưa đo)
WSL2 giới hạn khoảng 11 GB. Heap mỗi service 256-384 MB (8 service khoảng 3 GB); Kafka ~0,8 GB; Keycloak ~0,8 GB; Postgres ~0,3 GB; Redis ~0,1 GB; stack quan sát ~1,5 GB. Compose có profile `core` và `full`. kind không chạy cùng lúc với Compose. Cần đo thật khi chạy và điều chỉnh.

## 11. Cấu trúc repo (monorepo)
```
services/<service>/    # mỗi service một module Maven độc lập
web/                   # React + TypeScript
deploy/{compose,helm,terraform}/
docs/{adr,superpowers/specs,runbooks}/
```

## 12. Thứ tự triển khai
1. Khung dự án, Compose, CI, Keycloak, gateway.
2. event-catalog và UI xem sự kiện, sơ đồ ghế.
3. seat-inventory: giữ ghế, chống bán trùng, test đồng thời.
4. booking và payment: saga, outbox, bù trừ.
5. realtime, notification, waiting-room.
6. Quan sát, test tải, chỉnh hiệu năng bằng số đo.
7. Helm, kind, Terraform.

## 13. Câu hỏi còn mở
Không còn. Cần kiểm tra khi bắt đầu triển khai: phiên bản jOOQ, Pact, Resilience4j và các thư viện khác tương thích Spring Boot 4 và Java 25.
