package dev.ticketpool.payment.app;

import dev.ticketpool.messaging.Text;

/** Chuỗi do client gửi mà service ghi vào DB, log hoặc trả lời phải bị chặn kích thước và sạch ký tự điều khiển (kể cả NUL). */
public final class Bounded {

  public static final int TRACE_ID_MAX = 100;

  private Bounded() {}

  /** Bỏ ký tự điều khiển rồi cắt bằng Text.truncate (không tách cặp surrogate). Chỉ đọc đủ ký tự để biết có phải cắt hay không. */
  public static String text(String value, int max) {
    if (value == null) {
      return null;
    }
    StringBuilder out = new StringBuilder(Math.min(value.length(), max + 1));
    for (int i = 0; i < value.length() && out.length() <= max; i++) {
      char c = value.charAt(i);
      if (!Character.isISOControl(c)) {
        out.append(c);
      }
    }
    return Text.truncate(out.toString(), max);
  }
}
