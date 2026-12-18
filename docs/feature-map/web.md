# Feature map – web

| Tính năng | Đường đi | Mục tiêu DOM / chứng cứ |
|---|---|---|
| Đăng nhập | / → nút "Đăng nhập" → Keycloak → /callback → / | role=button name="Đăng nhập"; Keycloak #username #password #kc-login |
| Đăng xuất | nút "Đăng xuất (<user>)" | quay về trạng thái ẩn danh |
| Danh sách sự kiện | / (cần đăng nhập) | heading "Sự kiện"; link theo tên sự kiện; chỉ sự kiện PUBLISHED |
| Chi tiết + sơ đồ ghế | /events/:id | heading tên sự kiện; "N ghế"; [data-seat="<section>:<row>:<n>"] |

Kiểm chứng: web/e2e/events.spec.ts (Playwright), web/src/components/SeatMap.test.tsx (Vitest).
