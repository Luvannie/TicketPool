package dev.ticketpool.booking.pact;

import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.core.model.V4Interaction;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.messaging.BookingMessages;
import dev.ticketpool.booking.messaging.ReplyHandler;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Chung cho hai test consumer: dựng bao thư của một trả lời (chỉ các trường booking ĐỌC, E19) và đọc lại thông điệp mà pact sinh ra
 * bằng đường sản xuất của booking. Mọi ví dụ là hằng cố định: ví dụ sinh ngẫu nhiên làm file pact đổi sau mỗi lần chạy và bước CI
 * "git status --porcelain -- pacts" đỏ.
 */
final class ReplyPacts {

  static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  static final String INSTANT_RE = "\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}:\\d{2}(\\.\\d{1,9})?Z";
  static final UUID BOOKING_ID = UUID.fromString("b0000000-0000-4000-8000-000000000001");

  private static final String MESSAGE_ID = "c0000000-0000-4000-8000-000000000001";
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  private ReplyPacts() {}

  /** Bao thư của một trả lời, con trỏ đang nằm trong "payload" với bookingId đã có: người gọi thêm trường rồi gọi closeObject(). */
  static PactDslJsonBody reply(String type) {
    return new PactDslJsonBody()
        .stringMatcher("messageId", UUID_RE, MESSAGE_ID)
        .stringValue("type", type)
        .stringMatcher("key", UUID_RE, BOOKING_ID.toString())
        .object("payload")
        .stringMatcher("bookingId", UUID_RE, BOOKING_ID.toString());
  }

  static Map<String, Object> topic(String topic) {
    return Map.of("topic", topic);
  }

  /**
   * Booking xử lý đúng một thông điệp của interaction: giải mã bằng EnvelopeCodec thật, kiểm bookingId và key như
   * ReplyHandler.requireBookingId (private, nên đọc cùng record BookingRef), rồi ánh xạ bằng ReplyHandler.toInput.
   */
  static SagaInput consume(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(messages).hasSize(1);
    V4Interaction.AsynchronousMessage message = messages.get(0);
    String topic = (String) message.getMetadata().get("topic");
    Envelope envelope = CODEC.read(message.contentsAsString());
    UUID bookingId = CODEC.payload(envelope, BookingMessages.BookingRef.class).bookingId();
    assertThat(bookingId).isEqualTo(BOOKING_ID);
    assertThat(envelope.key()).isEqualTo(bookingId.toString());
    return ReplyHandler.toInput(topic, envelope);
  }
}
