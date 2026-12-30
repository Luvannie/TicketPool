# Kiến trúc TicketPool theo từng giai đoạn

Đọc theo thứ tự. Mỗi file thêm một lớp lên file trước và chỉ vẽ phần mới.

| File | Nội dung | Câu hỏi nó trả lời |
|---|---|---|
| [phase-1-foundation.md](phase-1-foundation.md) | Hạ tầng, đăng nhập, cổng vào | Request đi vào hệ thống bằng cách nào, ai kiểm token? |
| [phase-2-catalog-ui.md](phase-2-catalog-ui.md) | event-catalog và UI React | Dữ liệu sự kiện và sơ đồ ghế đi từ DB tới màn hình ra sao? |
| [phase-3-seat-inventory.md](phase-3-seat-inventory.md) | seat-inventory | Làm sao một ghế không bao giờ bán hai lần? |
| [phase-4a-messaging.md](phase-4a-messaging.md) | libs/messaging và seat-inventory qua Kafka | Làm sao lệnh đến đúng một lần, trả lời đúng một lần? |
| [phase-4b1-payment.md](phase-4b1-payment.md) | payment qua Kafka | Làm sao một booking không bị tính tiền hai lần, kể cả khi hoàn tiền đến trước? |
| [phase-4b2-booking.md](phase-4b2-booking.md) | booking qua REST và Kafka | Làm sao một lần đặt vé đi từ giữ ghế tới xác nhận, và bù trừ đúng khi một bước hỏng, hết hạn hoặc bị hủy? |
| [phase-4c-ui.md](phase-4c-ui.md) | giao diện giữ ghế và thanh toán trong web | Làm sao người dùng chọn ghế, đặt, theo dõi và hủy một booking, và luôn thấy một trạng thái cuối rõ ràng, kể cả khi tải lại trang hay gửi lại yêu cầu? |
| [phase-5a-realtime.md](phase-5a-realtime.md) | realtime: fact ghế từ Kafka tới trình duyệt qua SSE | Làm sao một ghế đổi ở trình duyệt này hiện ở trình duyệt khác trong chưa tới một giây, và sơ đồ ghế vẫn chạy khi luồng đứt, hết hạn token hay server tắt? |
| [phase-5b-notification.md](phase-5b-notification.md) | notification: vé qua thư và trên trang đặt chỗ | Làm sao một mail server hỏng không chạm tới booking, và service gửi thư xóa địa chỉ của khách khi nào? |

## Hệ thống sau giai đoạn 5b

```mermaid
flowchart LR
  user(["Người dùng"]) --> web["Web React :5173"]
  web -- "OIDC PKCE" --> kc["Keycloak :8180"]
  web -- "Bearer JWT: events, inventory, bookings (tạo, poll, hủy), luồng SSE của sơ đồ ghế" --> gw["Gateway :8080"]
  gw -- "/api/events/**" --> cat["event-catalog :8081"]
  gw -- "/api/inventory/**" --> inv["seat-inventory :8082"]
  inv -- "REST + JWT của organizer" --> cat
  cat --> pgc[("Postgres: catalog")]
  inv --> pgi[("Postgres inventory:<br/>seat, hold, outbox, processed_messages")]
  inv <-->|"commands, replies, facts"| kafka[("Kafka")]
  pay["payment :8083"] <-->|"commands, replies"| kafka
  pay --> pgp[("Postgres payment:<br/>payment, outbox, processed_messages")]
  gw -- "/api/bookings/**" --> bk["booking :8084"]
  bk <-->|"commands, replies, events"| kafka
  bk --> pgb[("Postgres booking:<br/>booking, outbox, processed_messages")]
  gw -- "/api/realtime/** (SSE, không đệm)" --> rt["realtime :8085"]
  kafka -- "seat-inventory.facts, không group" --> rt
  rt -. "kiểm chữ ký lần nữa" .-> kc
  gw -- "/api/notifications/**" --> nt["notification :8086"]
  kafka -- "booking.events, group notification" --> nt
  nt --> pgn[("Postgres notify:<br/>notification, processed_messages")]
  nt -. "thư vé: mặc định chỉ ghi log, SMTP khi được cấu hình" .-> mail["mail server"]
  nt -. "kiểm chữ ký lần nữa" .-> kc
  bk -. "kiểm chữ ký" .-> kc
  gw -. "kiểm chữ ký" .-> kc
  cat -. "kiểm chữ ký" .-> kc
  inv -. "kiểm chữ ký" .-> kc
  redis[("Redis")]:::idle
  classDef idle stroke-dasharray: 5 5,color:#888
```

Nét đứt: Redis đã chạy trong Compose nhưng chưa service nào dùng. Kafka có seat-inventory, payment và booking dùng; payment không có JWT và không nằm sau gateway; booking kiểm JWT như seat-inventory và nằm sau gateway. Giai đoạn 4c không thêm service: web gọi booking qua gateway (POST tạo, GET poll, POST hủy), và Compose không có service web (giao diện chạy bằng npm run dev). Giai đoạn 5a thêm `realtime`: không database, không consumer group (mỗi instance thấy mọi fact), nằm sau gateway và tự kiểm JWT lần nữa; web mở một luồng SSE cho sơ đồ ghế và quay về polling 5 giây khi luồng không dùng được. Giai đoạn 5b thêm `notification`: database riêng, consumer group riêng, không outbox (nó không gửi thông điệp nào), nằm sau gateway và tự kiểm JWT. Sơ đồ chưa được render thử.

## Bản đồ nhanh tới code

| Muốn hiểu | Mở |
|---|---|
| Route và kiểm token ở cổng | services/gateway/src/main/resources/application.yaml, services/gateway/.../SecurityConfig.java |
| Tầng của một service Spring | web → app → domain/persistence (ArchitectureTest trong từng service ép quy tắc này) |
| Sơ đồ ghế trên UI | web/src/components/SeatMap.tsx, seatKey.ts, seatStatus.ts |
| Chọn ghế, đặt, theo dõi và hủy một booking trên UI | web/src/booking/ (presentBooking.ts, useCreateBooking.ts, useBookingFeed.ts, idempotencyKeys.ts, text.ts), web/src/pages/BookingPage.tsx, EventDetailPage.tsx |
| Fact ghế thành luồng SSE (server) | services/realtime/.../messaging/FactMapper.java, FactConsumer.java, app/StreamHub.java, Subscription.java, web/StreamController.java, SseFrames.java |
| Sơ đồ ghế trực tiếp và đường lùi polling (web) | web/src/realtime/ (sseParser.ts, seatStream.ts, reconnect.ts, seatState.ts, useSeatStream.ts, useSeatMap.ts, text.ts), web/src/pages/EventDetailPage.tsx |
| Sự kiện booking thành vé và thư | services/notification/.../messaging/BookingEventListener.java, BookingEventHandler.java, app/DeliveryPolicy.java, DeliveryService.java, persistence/NotificationRepository.java, web/TicketController.java; web/src/booking/TicketPanel.tsx, useTicket.ts |
| Chống bán trùng | services/seat-inventory/.../persistence/SeatRepository.java và HoldService.java |
| Outbox, relay, inbox | libs/messaging/src/main/java/dev/ticketpool/messaging/ |
| Thanh toán idempotent theo booking | services/payment/.../app/PaymentService.java và persistence/PaymentRepository.java |
| Saga của booking: hàm thuần, bảng mọi cặp | services/booking/.../app/Saga.java và Transition.java |
| Một đường ghi outbox của booking | services/booking/.../persistence/BookingRepository.java, app/LockedBooking.java, messaging/OutboxBookingOutbox.java |
| REST và idempotency của booking | services/booking/.../web/BookingController.java, app/BookingService.java, app/RequestHash.java |
| Lý do từng quyết định | docs/adr/ (0002 seat key, 0003 và 0005 lệch kế hoạch, 0004 thiết kế seat-inventory, 0006 hợp đồng thông điệp, 0007 lệch kế hoạch 4a, 0008 thiết kế 4b, 0009 lệch kế hoạch 4b-1, 0010 lệch kế hoạch 4b-2, 0011 lệch kế hoạch 4c, 0012 thiết kế giai đoạn 5, 0013 lệch kế hoạch 5a, 0014 lệch kế hoạch 5b) |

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
