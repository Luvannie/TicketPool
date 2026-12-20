# ADR 0004 – Thiết kế seat-inventory (giai đoạn 3)

Trạng thái: chấp nhận, 2026-12-18. Bổ sung cho ADR 0002 (seat key).

## Quyết định

1. **Tạo ghế bằng "mở bán" do organizer kích hoạt.** POST /api/inventory/events/{eventId}/open: seat-inventory gọi REST event-catalog lấy layout, chuyển tiếp JWT của organizer. Không cần Kafka hay client credentials của service; 404 của catalog với sự kiện DRAFT làm luôn bước kiểm "đã publish". Ghế là **bản chụp** tại lúc mở bán (thay đổi layout sau đó không ảnh hưởng). Idempotent: khóa chính (event_id, section_code, row_label, seat_number) và ON CONFLICT DO NOTHING.
2. **Không có endpoint giữ ghế cho khách.** Saga do booking điều phối (giai đoạn 4). Giai đoạn 3 chỉ có HoldService (hold, confirm, release) kiểu có kiểu dữ liệu, kiểm bằng test tích hợp và test đồng thời, cộng endpoint đọc trạng thái ghế cho UI. Giai đoạn 4 gắn Kafka vào HoldService, không xóa lớp tương thích nào.
3. **holdId do bên gọi cấp; gửi lại cùng holdId và cùng tập ghế trả về hold ban đầu chỉ khi hold còn ACTIVE và chưa hết hạn (theo now() của Postgres), hoặc đã CONFIRMED (trả nguyên trạng, idempotent)**, không báo xung đột (Kafka giao at-least-once). Nếu hold đã RELEASED hoặc hết hạn thì ném HOLD_EXPIRED (409) để lệnh được giao lại biết hold đã chết, thay vì nhận "thành công" cho ghế không còn được giữ. Cùng holdId nhưng khác tập ghế hoặc khác sự kiện: HOLD_ID_REUSED. Bảng hold lưu tập seat_keys (đã sắp xếp) để so sánh.
4. **Một nguồn thời gian: now() của Postgres** ở hold, confirm và đọc. Test dời thời gian bằng cách lùi hold_expires_at trong DB, không dùng sleep.
5. **Khóa theo thứ tự cố định.** Câu UPDATE dùng CTE chọn ghế đủ điều kiện ORDER BY (section_code, row_label, seat_number) FOR UPDATE, nên hai nhóm ghế chồng lấn không deadlock. Hold và release/confirm khóa dòng hold trước rồi mới tới ghế. Nếu vẫn gặp 40P01 thì dịch thành SEAT_ALREADY_HELD.
6. **Mã lỗi nghiệp vụ:** SEAT_ALREADY_HELD (409), SEAT_NOT_FOUND (400), INVALID_SEAT_REQUEST (400: trùng khóa, rỗng, vượt tối đa 8 ghế, sai định dạng), HOLD_EXPIRED (409; cả hold hết hạn, đã bị người khác giữ lại, và đã nhả), HOLD_NOT_FOUND (404, chỉ khi confirm), HOLD_ID_REUSED (409), HOLD_ALREADY_CONFIRMED (409, khi release hold đã xác nhận), EVENT_NOT_OPEN (404, đọc trạng thái ghế của sự kiện chưa mở bán). Release hold không tồn tại là no-op (bù trừ có thể đến trước hoặc không có hold).
7. **Đọc trạng thái:** ghế HELD đã quá hạn hiển thị là AVAILABLE; job quét không ảnh hưởng tính đúng. Snapshot trả mỗi hàng một chuỗi ký tự (A, H, S) theo thứ tự ghế.
8. **Phiên bản snapshot (cho SSE giai đoạn 5):** mỗi dòng ghế có updated_seq lấy từ một sequence toàn cục (nextval khi đổi trạng thái), snapshot trả version = max(updated_seq) của sự kiện. Không có dòng "bộ đếm" mà mọi lần giữ ghế phải khóa. Hạn chế đã biết: sequence cấp số không theo thứ tự commit, nên giai đoạn 5 phải coi version là "tải lại khi nghi ngờ" (nhảy cóc hoặc lùi thì tải lại snapshot), không phải nhật ký đầy đủ.
9. **sinh code jOOQ từ DDL** (DDLDatabase, jooq-meta-extensions) đọc thẳng file migration Flyway, không cần Postgres khi build, nên docker build không cần Docker daemon. Nếu DDLDatabase không đọc được migration thì commit mã sinh ra.

## Hoãn có chủ ý (ghi lại để không quên)
- **Job quét hold hết hạn và sự kiện SeatsHeld/SeatsReleased/SeatsSold:** chỉ có ý nghĩa khi có outbox và Kafka (đầu giai đoạn 4). Giai đoạn 3 không dựng job không có gì để phát.
- **Cache đọc Redis:** chờ số đo k6 (giai đoạn 6) cho thấy cần; mặc định Postgres là nguồn đọc.
- **Phân quyền chủ hold, client credentials cho service, kiểm aud/azp:** giai đoạn 4, khi booking gọi HoldService.
- **Tách thư viện dùng chung (SecurityConfig, ProblemAdvice):** hiện đã lặp ở hai service; tách khi có service thứ ba.
