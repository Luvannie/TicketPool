package dev.ticketpool.messaging;

/** Thông điệp không đọc được hoặc thiếu trường bắt buộc: retry vô ích, đi thẳng DLT. */
public class MalformedMessageException extends RuntimeException {

  public MalformedMessageException(String message) {
    super(message);
  }

  public MalformedMessageException(String message, Throwable cause) {
    super(message, cause);
  }
}
