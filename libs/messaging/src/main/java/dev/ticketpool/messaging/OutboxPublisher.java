package dev.ticketpool.messaging;

/** Gửi một bản ghi và CHỈ trả về khi broker đã ack. Ném PublishFailedException nếu không. */
@FunctionalInterface
public interface OutboxPublisher {

  void publish(String topic, String key, String value);

  class PublishFailedException extends RuntimeException {
    public PublishFailedException(String message, Throwable cause) {
      super(message, cause);
    }
  }
}
