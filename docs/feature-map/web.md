# Feature map – web

| Tính năng | Đường đi | Mục tiêu DOM / chứng cứ |
|---|---|---|
| Đăng nhập | / → nút "Đăng nhập" → Keycloak → /callback → / | role=button name="Đăng nhập"; Keycloak #username #password #kc-login |
| Đăng xuất | nút "Đăng xuất (<user>)" | quay về trạng thái ẩn danh |
| Danh sách sự kiện | / (cần đăng nhập) | heading "Sự kiện"; link theo tên sự kiện; chỉ sự kiện PUBLISHED |
| Chi tiết + sơ đồ ghế | /events/:id | heading tên sự kiện; "N ghế"; [data-seat="<section>:<row>:<n>"] |
| Trạng thái ghế | /events/:id | [data-status="available\|held\|sold\|unknown"], làm mới mỗi 5 giây; "N ghế trống"; "Chưa mở bán." khi sự kiện chưa mở bán; "Không cập nhật được trạng thái ghế." khi làm mới lỗi (bản đồ giữ nguyên) |

Kiểm chứng: web/e2e/events.spec.ts (Playwright), web/src/components/SeatMap.test.tsx, seatStatus.test.ts, usePolling.test.tsx, pages/EventDetailPage.test.tsx (Vitest); ảnh docs/evidence/phase3-seat-status.png.
