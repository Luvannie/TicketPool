package dev.ticketpool.booking;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import dev.ticketpool.booking.app.BookingEvent;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/** What notification reads (pacts/notification-booking-events.json), checked against the outbox row the real BookingOutbox writes. */
@Provider("booking-events")
@PactFolder("../../pacts")
class BookingEventsPactVerificationTest extends BookingIntegrationTest {

  @Autowired BookingOutbox outbox;
  @Autowired BookingRepository repo;

  @BeforeEach
  void target(PactVerificationContext context) {
    context.setTarget(new MessageTestTarget());
  }

  @TestTemplate
  @ExtendWith(PactVerificationInvocationContextProvider.class)
  void verify(PactVerificationContext context) {
    context.verifyInteraction();
  }

  @PactVerifyProvider("a BookingConfirmed event with a contact address")
  MessageAndMetadata confirmedWithAddress() {
    return emitted("alice@example.test", new BookingEvent.Confirmed());
  }

  @PactVerifyProvider("a BookingConfirmed event without a contact address")
  MessageAndMetadata confirmedWithoutAddress() {
    return emitted(null, new BookingEvent.Confirmed());
  }

  @PactVerifyProvider("a BookingFailed event")
  MessageAndMetadata failed() {
    return emitted("alice@example.test", new BookingEvent.Failed("CARD_DECLINED"));
  }

  private MessageAndMetadata emitted(String email, BookingEvent event) {
    UUID id = UUID.randomUUID();
    NewBooking booking = new NewBooking(id, "alice", "key-" + UUID.randomUUID(), "d".repeat(64), UUID.randomUUID(), List.of("A:1:1"), "test_ok",
        2500L, "USD", email, "trace-pact");
    tx.executeWithoutResult(status -> outbox.emit(((InsertResult.Created) repo.insert(booking)).locked(), event));
    Map<String, Object> row = jdbc.queryForMap(
        "select topic, envelope::text as envelope from outbox where message_key = ? order by id desc limit 1", id.toString());
    return new MessageAndMetadata(((String) row.get("envelope")).getBytes(StandardCharsets.UTF_8), Map.of("topic", row.get("topic")));
  }
}
