package dev.ticketpool.messaging;

/** Cắt chuỗi theo ký tự UTF-16 mà không tách đôi một cặp surrogate (nửa cặp làm jsonb của Postgres từ chối). */
final class Text {

  private Text() {}

  static String truncate(String value, int max) {
    if (value == null || value.length() <= max) {
      return value;
    }
    int end = Character.isHighSurrogate(value.charAt(max - 1)) ? max - 1 : max;
    return value.substring(0, end);
  }
}
