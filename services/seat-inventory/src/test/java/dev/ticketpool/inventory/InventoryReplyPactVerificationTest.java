package dev.ticketpool.inventory;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import dev.ticketpool.inventory.messaging.SeatCommandHandler;
import dev.ticketpool.inventory.messaging.SeatMessages;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Các trả lời mà booking đọc (pacts/booking-seat-inventory.json), kiểm bằng SeatCommandHandler thật: tin được so với pact là dòng
 * outbox mà mã sản xuất đã ghi, không phải tin dựng tay. Mỗi ca tự đi đúng chuỗi lệnh dẫn tới trả lời đó rồi đọc dòng outbox CUỐI mang khóa là bookingId
 * (trả lời; seat-inventory.facts cũng nhận một dòng SeatsHeld nhưng khóa là eventId, nên không lẫn và không cần lọc theo type). Topic của dòng đó đi
 * kèm làm metadata: pact nêu topic mà booking nghe, và pact-jvm 4.7.7 so topic này với metadata của pact (đo, ADR 0013 Task 9: đổi topic trong pacts/booking-seat-inventory.json làm cả sáu ca đỏ).
 */
@Provider("seat-inventory")
@PactFolder("../../pacts")
class InventoryReplyPactVerificationTest extends InventoryIntegrationTest {

  @Autowired SeatCommandHandler handler;
  @Autowired EnvelopeCodec codec;

  @BeforeEach
  void target(PactVerificationContext context) {
    context.setTarget(new MessageTestTarget());
  }

  @TestTemplate
  @ExtendWith(PactVerificationInvocationContextProvider.class)
  void verify(PactVerificationContext context) {
    context.verifyInteraction();
  }

  @PactVerifyProvider("a SeatsHeld reply")
  MessageAndMetadata seatsHeld() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    hold(booking, event, "A:1:1", "A:1:2");
    return lastReply(booking);
  }

  @PactVerifyProvider("a SeatsHoldFailed reply")
  MessageAndMetadata seatsHoldFailed() {
    UUID event = openEvent();
    hold(UUID.randomUUID(), event, "A:1:1");
    UUID booking = UUID.randomUUID();
    hold(booking, event, "A:1:1");
    return lastReply(booking);
  }

  @PactVerifyProvider("a SeatsConfirmed reply")
  MessageAndMetadata seatsConfirmed() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    hold(booking, event, "A:1:1");
    send(SeatMessages.CONFIRM_SEATS, booking, Map.of("bookingId", booking));
    return lastReply(booking);
  }

  @PactVerifyProvider("a SeatsConfirmFailed reply")
  MessageAndMetadata seatsConfirmFailed() {
    UUID booking = UUID.randomUUID();
    send(SeatMessages.CONFIRM_SEATS, booking, Map.of("bookingId", booking));
    return lastReply(booking);
  }

  @PactVerifyProvider("a SeatsReleased reply")
  MessageAndMetadata seatsReleased() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    hold(booking, event, "A:1:1");
    send(SeatMessages.RELEASE_SEATS, booking, Map.of("bookingId", booking));
    return lastReply(booking);
  }

  @PactVerifyProvider("a SeatsReleaseFailed reply")
  MessageAndMetadata seatsReleaseFailed() {
    UUID event = openEvent();
    UUID booking = UUID.randomUUID();
    hold(booking, event, "A:1:1");
    send(SeatMessages.CONFIRM_SEATS, booking, Map.of("bookingId", booking));
    send(SeatMessages.RELEASE_SEATS, booking, Map.of("bookingId", booking));
    return lastReply(booking);
  }

  private void hold(UUID booking, UUID event, String... seats) {
    send(SeatMessages.HOLD_SEATS, booking,
        Map.of("bookingId", booking, "eventId", event, "owner", "alice", "seats", List.of(seats)));
  }

  private void send(String type, UUID booking, Map<String, Object> payload) {
    handler.handle(new Envelope(UUID.randomUUID(), type, booking.toString(), Instant.now(), "trace-pact", codec.toTree(payload)));
  }

  private MessageAndMetadata lastReply(UUID booking) {
    Map<String, Object> row = jdbc.queryForMap(
        "select topic, envelope::text as envelope from outbox where message_key = ? order by id desc limit 1", booking.toString());
    return new MessageAndMetadata(((String) row.get("envelope")).getBytes(StandardCharsets.UTF_8), Map.of("topic", row.get("topic")));
  }
}
