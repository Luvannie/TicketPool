package dev.ticketpool.booking;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.app.Command;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.persistence.BookingRepository;
import dev.ticketpool.booking.persistence.BookingRepository.InsertResult;
import dev.ticketpool.booking.persistence.BookingRepository.NewBooking;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Các lệnh mà seat-inventory và payment đọc (pacts/seat-inventory-booking.json và pacts/payment-booking.json, cùng provider "booking" trong một
 * thư mục), kiểm bằng BookingOutbox thật: tin được so với pact là dòng outbox mà OutboxWriter đã ghi, không phải tin dựng tay. Mỗi ca tạo một
 * booking bằng repo.insert trong một transaction, gửi đúng lệnh đó với LockedBooking của nó, rồi đọc dòng outbox CUỐI mang khóa là bookingId, kèm
 * topic của dòng đó làm metadata (pact nêu topic mà bên nhận nghe; với một giá trị String thì pact-jvm không so topic). Lớp này nằm ở package gốc
 * vì BookingIntegrationTest là package-private.
 */
@Provider("booking")
@PactFolder("../../pacts")
class BookingCommandPactVerificationTest extends BookingIntegrationTest {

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

  @PactVerifyProvider("a HoldSeats command")
  MessageAndMetadata holdSeats() {
    return sent("test_ok", List.of("A:1:1", "A:1:2"), b -> outbox.send(b, new Command.HoldSeats()));
  }

  @PactVerifyProvider("a ConfirmSeats command")
  MessageAndMetadata confirmSeats() {
    return sent("test_ok", List.of("A:1:1"), b -> outbox.send(b, new Command.ConfirmSeats()));
  }

  @PactVerifyProvider("a ReleaseSeats command")
  MessageAndMetadata releaseSeats() {
    return sent("test_ok", List.of("A:1:1"), b -> outbox.send(b, new Command.ReleaseSeats()));
  }

  @PactVerifyProvider("a ChargePayment command with a payment token")
  MessageAndMetadata chargeWithToken() {
    return sent("test_ok", List.of("A:1:1"), b -> outbox.send(b, new Command.ChargePayment()));
  }

  @PactVerifyProvider("a ChargePayment command without a payment token")
  MessageAndMetadata chargeWithoutToken() {
    return sent(null, List.of("A:1:1"), b -> outbox.send(b, new Command.ChargePayment()));
  }

  @PactVerifyProvider("a RefundPayment command")
  MessageAndMetadata refundPayment() {
    return sent("test_ok", List.of("A:1:1"), b -> outbox.send(b, new Command.RefundPayment("EXPIRED_HOLD")));
  }

  private MessageAndMetadata sent(String paymentToken, List<String> seats, Consumer<LockedBooking> send) {
    UUID id = UUID.randomUUID();
    NewBooking booking = new NewBooking(id, "alice", "key-" + UUID.randomUUID(), "d".repeat(64), UUID.randomUUID(), seats, paymentToken,
        2500L * seats.size(), "USD", "alice@example.test", "trace-pact");
    tx.executeWithoutResult(status -> send.accept(((InsertResult.Created) repo.insert(booking)).locked()));
    Map<String, Object> row = jdbc.queryForMap(
        "select topic, envelope::text as envelope from outbox where message_key = ? order by id desc limit 1", id.toString());
    return new MessageAndMetadata(((String) row.get("envelope")).getBytes(StandardCharsets.UTF_8), Map.of("topic", row.get("topic")));
  }
}
