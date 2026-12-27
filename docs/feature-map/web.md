# Feature map – web

| Tính năng | Đường đi | Mục tiêu DOM / chứng cứ |
|---|---|---|
| Đăng nhập | / → nút "Đăng nhập" → Keycloak → /callback → / | role=button name="Đăng nhập"; Keycloak #username #password #kc-login |
| Đăng xuất | nút "Đăng xuất (<user>)" | quay về trạng thái ẩn danh |
| Danh sách sự kiện | / (cần đăng nhập) | heading "Sự kiện"; link theo tên sự kiện; chỉ sự kiện PUBLISHED |
| Chi tiết + sơ đồ ghế | /events/:id | heading tên sự kiện; "N ghế"; [data-seat="<section>:<row>:<n>"] |
| Trạng thái ghế | /events/:id | [data-status="available\|held\|sold\|unknown"], làm mới mỗi 5 giây; "N ghế trống"; "Chưa mở bán." khi sự kiện chưa mở bán; "Không cập nhật được trạng thái ghế." khi làm mới lỗi (bản đồ giữ nguyên) |
| Chọn ghế | /events/:id → bấm ghế còn trống | nút [data-seat] 24×24 px có viền, aria-pressed (ghế không trống bị disabled); tối đa 8; một vùng role=status "Đã chọn N/8 ghế" |
| Đặt ghế | /events/:id → chọn chế độ thanh toán thử nghiệm → "Giữ ghế" | form "Đặt ghế"; radio theo nhãn của paymentModeLabels (web/src/booking/text.ts); POST /api/bookings rồi chuyển sang /bookings/:id; khi chưa biết kết quả (lỗi mạng, 5xx, 408) panel hiện lại đúng ghế và chế độ đã gửi, khóa chúng và chỉ còn nút "Gửi lại đúng yêu cầu vừa rồi" (cả sau khi tải lại); trang sự kiện hiện liên kết "Xem đơn đặt chỗ" nếu booking đã tạo mà người dùng chưa mở |
| Theo dõi booking | /bookings/:id (tải lại hoặc dán đường dẫn vẫn mở đúng booking) | h1 theo trạng thái (stateText); role=status; role=alert cho FAILED, EXPIRED, 404; poll 1 đến 10 giây, giãn 1, 2, 4, 8, 10 giây khi lỗi, dừng ở trạng thái cuối; 4xx cố định (400, 403…) dừng và hiện "Không mở được đơn đặt chỗ" với nút "Thử lại"; REFUNDING luôn nói "đang hoàn lại" |
| Đếm ngược thanh toán | /bookings/:id khi PAYMENT_PENDING | "Thời gian còn lại để hoàn tất thanh toán: m:ss" (tới paymentDeadline), ngoài vùng live |
| Hủy booking | /bookings/:id khi PENDING hoặc PAYMENT_PENDING | "Hủy đặt chỗ" → hỏi "Hủy đặt chỗ này? Ghế của bạn sẽ được nhả." → "Giữ đặt chỗ" (nhận focus) hoặc "Có, hủy đặt chỗ" |

Kiểm chứng: web/e2e/events.spec.ts và web/e2e/booking.spec.ts (Playwright, chạy tay với stack thật), web/src/components/SeatMap.test.tsx, seatStatus.test.ts, usePolling.test.tsx, useAsync.test.tsx, pages/EventDetailPage.test.tsx, pages/BookingPage.test.tsx và web/src/booking/*.test.* (Vitest); web/src/api/booking.pact.test.ts (Pact); ảnh docs/evidence/phase3-seat-status.png, phase4c-confirmed.png, phase4c-declined.png, phase4c-payment-pending.png. Mô tả đầy đủ: docs/architecture/phase-4c-ui.md.
