package dev.ticketpool.booking.app;

import dev.ticketpool.booking.app.BookingException.InvalidRequest;
import dev.ticketpool.booking.app.BookingException.Reason;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Giới hạn đầu vào của yêu cầu tạo booking (E9). Số ghế tối đa lấy từ booking.max-seats (đã bị chặn ở 8 bởi BookingProperties và bởi
 * check của V1); độ dài khóa, ghế và token là hằng vì chúng khớp cột (varchar 100, 100, 50) chứ không phải cấu hình. Ký tự điều khiển, NUL,
 * dấu ngắt dòng Unicode và nửa cặp surrogate bị từ chối (E9). Đo khi bỏ kiểm (ADR 0010 Task 5): chỉ NUL làm câu INSERT ném lỗi (500); các ký
 * tự điều khiển khác và surrogate lẻ được nhận (202). Nên phần lớn đây là chính sách, không phải DB buộc: không để dòng log, khóa ghế hay
 * dòng outbox (một dòng không gửi được chặn cả relay, ADR 0006 mục 6) mang chúng.
 */
public final class RequestLimits {

  public static final int MAX_SEAT_LENGTH = 100;
  public static final int MAX_KEY_LENGTH = 100;
  public static final int MAX_TOKEN_LENGTH = 50;

  private final int maxSeats;

  public RequestLimits(int maxSeats) {
    this.maxSeats = maxSeats;
  }

  /** Ném InvalidRequest (văn bản cố định) cho yêu cầu đầu tiên vi phạm; không đọc giá trị nào vào thông báo. */
  public void check(CreateBooking c) {
    String key = c.idempotencyKey();
    if (key == null) {
      throw new InvalidRequest(Reason.KEY_MISSING);
    }
    if (!usable(key, MAX_KEY_LENGTH)) {
      throw new InvalidRequest(Reason.KEY_VALUE);
    }
    List<String> seats = c.seats();
    if (seats.isEmpty() || seats.size() > maxSeats) {
      throw new InvalidRequest(Reason.SEAT_COUNT);
    }
    Set<String> seen = new HashSet<>();
    for (String seat : seats) {
      if (seat == null || !usable(seat, MAX_SEAT_LENGTH)) {
        throw new InvalidRequest(Reason.SEAT_VALUE);
      }
      if (!seen.add(seat)) {
        throw new InvalidRequest(Reason.SEAT_DUPLICATE);
      }
    }
    String token = c.paymentToken();
    if (token != null && (token.length() > MAX_TOKEN_LENGTH || !printable(token))) {
      throw new InvalidRequest(Reason.TOKEN_VALUE);
    }
  }

  /** Không rỗng, không toàn khoảng trắng, không dài hơn max (đếm đơn vị UTF-16, không ít hơn số ký tự mà varchar đếm) và in được. */
  private static boolean usable(String value, int max) {
    return !value.isBlank() && value.length() <= max && printable(value);
  }

  private static boolean printable(String value) {
    for (int i = 0; i < value.length(); ) {
      int codePoint = value.codePointAt(i);
      switch (Character.getType(codePoint)) {
        case Character.CONTROL, Character.SURROGATE, Character.LINE_SEPARATOR, Character.PARAGRAPH_SEPARATOR -> {
          return false;
        }
        default -> i += Character.charCount(codePoint);
      }
    }
    return true;
  }
}
