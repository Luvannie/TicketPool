# Kiến trúc TicketPool theo từng giai đoạn

Đọc theo thứ tự. Mỗi file thêm một lớp lên file trước và chỉ vẽ phần mới.

| File | Nội dung | Câu hỏi nó trả lời |
|---|---|---|
| [phase-1-foundation.md](phase-1-foundation.md) | Hạ tầng, đăng nhập, cổng vào | Request đi vào hệ thống bằng cách nào, ai kiểm token? |
| [phase-2-catalog-ui.md](phase-2-catalog-ui.md) | event-catalog và UI React | Dữ liệu sự kiện và sơ đồ ghế đi từ DB tới màn hình ra sao? |
| [phase-3-seat-inventory.md](phase-3-seat-inventory.md) | seat-inventory | Làm sao một ghế không bao giờ bán hai lần? |
| [phase-4a-messaging.md](phase-4a-messaging.md) | libs/messaging và seat-inventory qua Kafka | Làm sao lệnh đến đúng một lần, trả lời đúng một lần? |
| [phase-4b1-payment.md](phase-4b1-payment.md) | payment qua Kafka | Làm sao một booking không bị tính tiền hai lần, kể cả khi hoàn tiền đến trước? |

## Hệ thống sau giai đoạn 4b-1

```mermaid
flowchart LR
  user(["Người dùng"]) --> web["Web React :5173"]
  web -- "OIDC PKCE" --> kc["Keycloak :8180"]
  web -- "Bearer JWT" --> gw["Gateway :8080"]
  gw -- "/api/events/**" --> cat["event-catalog :8081"]
  gw -- "/api/inventory/**" --> inv["seat-inventory :8082"]
  inv -- "REST + JWT của organizer" --> cat
  cat --> pgc[("Postgres: catalog")]
  inv --> pgi[("Postgres inventory:<br/>seat, hold, outbox, processed_messages")]
  inv <-->|"commands, replies, facts"| kafka[("Kafka")]
  pay["payment :8083"] <-->|"commands, replies"| kafka
  pay --> pgp[("Postgres payment:<br/>payment, outbox, processed_messages")]
  booking["booking: giai đoạn 4b-2"]:::idle -.-> kafka
  gw -. "kiểm chữ ký" .-> kc
  cat -. "kiểm chữ ký" .-> kc
  inv -. "kiểm chữ ký" .-> kc
  redis[("Redis")]:::idle
  classDef idle stroke-dasharray: 5 5,color:#888
```

Nét đứt: Redis đã chạy trong Compose nhưng chưa service nào dùng; booking (giai đoạn 4b-2) chưa tồn tại. Kafka có seat-inventory và payment dùng; payment không có JWT và không nằm sau gateway. Sơ đồ chưa được render thử.

## Bản đồ nhanh tới code

| Muốn hiểu | Mở |
|---|---|
| Route và kiểm token ở cổng | services/gateway/src/main/resources/application.yaml, services/gateway/.../SecurityConfig.java |
| Tầng của một service Spring | web → app → domain/persistence (ArchitectureTest trong từng service ép quy tắc này) |
| Sơ đồ ghế trên UI | web/src/components/SeatMap.tsx, seatKey.ts, seatStatus.ts |
| Chống bán trùng | services/seat-inventory/.../persistence/SeatRepository.java và HoldService.java |
| Outbox, relay, inbox | libs/messaging/src/main/java/dev/ticketpool/messaging/ |
| Thanh toán idempotent theo booking | services/payment/.../app/PaymentService.java và persistence/PaymentRepository.java |
| Lý do từng quyết định | docs/adr/ (0002 seat key, 0003 và 0005 lệch kế hoạch, 0004 thiết kế seat-inventory, 0006 hợp đồng thông điệp, 0007 lệch kế hoạch 4a, 0008 thiết kế 4b, 0009 lệch kế hoạch 4b-1) |

## Cách tự khám phá bằng graphify

Đồ thị nằm ở graphify-out/. Mở graphify-out/graph.html trong trình duyệt để xem tương tác (nút = lớp, hàm, file; cụm màu = nhóm gắn bó). Hỏi từ terminal:

```bash
graphify query "request đi từ gateway tới seat-inventory thế nào"
graphify path "HoldService" "SeatRepository"
graphify explain "SeatRepository"
graphify callers hold --depth 2
graphify outline services/seat-inventory/src/main/java/dev/ticketpool/inventory/app/HoldService.java
```

Lưu ý: tên cụm trong đồ thị là tên tự đặt theo hub (chưa gán nhãn bằng LLM), và đồ thị chỉ thấy quan hệ trong code và tài liệu, không thấy luồng HTTP giữa các service. Luồng HTTP vẽ tay trong các file này từ cấu hình đã đọc.
