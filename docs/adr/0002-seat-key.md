# ADR 0002 – Định danh ghế (seat key)

Trạng thái: chấp nhận, 2026-12-18.

## Bối cảnh
event-catalog chỉ lưu bố cục (khu, hàng, số ghế mỗi hàng). seat-inventory (giai đoạn 3) cần một định danh ổn định cho từng ghế của từng sự kiện, và UI cần cùng định danh đó để tô trạng thái.

## Quyết định
Seat key = sectionCode:rowLabel:số, số từ 1 đến seatCount (ví dụ A:3:12). Với một sự kiện, ghế được xác định bởi cặp (eventId, seat key). seat-inventory sinh các dòng ghế từ layout của sự kiện khi sự kiện được mở bán.

## Hệ quả
- Đổi mã khu hoặc nhãn hàng sau khi mở bán là thay đổi phá vỡ; layout của sự kiện đã publish được coi là bất biến (kiểm ở giai đoạn 3).
- Không có bảng ghế trong catalog nên không cần đồng bộ hàng nghìn dòng giữa hai service.
