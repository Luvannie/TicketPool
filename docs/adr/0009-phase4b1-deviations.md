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
