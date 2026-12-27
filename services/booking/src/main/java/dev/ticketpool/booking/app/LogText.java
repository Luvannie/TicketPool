package dev.ticketpool.booking.app;

import dev.ticketpool.messaging.Text;
import java.util.regex.Pattern;

/**
 * Chuỗi từ ngoài (thông báo ngoại lệ, mã trong thông điệp) trước khi vào một dòng log: cắt (Text.truncate), rồi đổi ký tự điều khiển và dấu
 * ngắt dòng Unicode thành '?', để một giá trị của client không kéo dài hay làm giả dòng log. Chỗ DUY NHẤT làm việc này.
 */
public final class LogText {

  private static final Pattern CONTROL_OR_LINE_BREAK = Pattern.compile("[\\p{Cc}\\p{Zl}\\p{Zp}]");

  private LogText() {}

  /** Chuỗi rỗng nếu value là null. */
  public static String oneLine(String value, int max) {
    return value == null ? "" : CONTROL_OR_LINE_BREAK.matcher(Text.truncate(value, max)).replaceAll("?");
  }
}
