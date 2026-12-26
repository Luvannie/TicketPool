package dev.ticketpool.messaging;

/** Cắt chuỗi theo ký tự UTF-16 mà không tách đôi một cặp surrogate (nửa cặp bị ghi thành '?'). Mọi chỗ cắt chuỗi của mọi service dùng hàm này. */
public final class Text {

  private Text() {}

  public static String truncate(String value, int max) {
    if (value == null || value.length() <= max) {
      return value;
    }
    int end = Character.isHighSurrogate(value.charAt(max - 1)) ? max - 1 : max;
    return value.substring(0, end);
  }
}
