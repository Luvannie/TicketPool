package dev.ticketpool.payment;

import au.com.dius.pact.provider.MessageAndMetadata;
import au.com.dius.pact.provider.PactVerifyProvider;
import au.com.dius.pact.provider.junit5.MessageTestTarget;
import au.com.dius.pact.provider.junit5.PactVerificationContext;
import au.com.dius.pact.provider.junit5.PactVerificationInvocationContextProvider;
import au.com.dius.pact.provider.junitsupport.Provider;
import au.com.dius.pact.provider.junitsupport.loader.PactFolder;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.payment.messaging.PaymentCommandHandler;
import dev.ticketpool.payment.messaging.PaymentMessages;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.TestTemplate;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Các trả lời mà booking đọc (pacts/booking-payment.json), kiểm bằng PaymentCommandHandler thật: tin được so với pact là dòng outbox
 * mà mã sản xuất đã ghi. Mỗi ca đi đúng chuỗi lệnh dẫn tới trả lời đó rồi đọc dòng outbox CUỐI mang khóa là bookingId, kèm topic của dòng đó làm metadata
 * (pact nêu topic mà booking nghe; với một giá trị String thì pact-jvm không so topic).
 */
@Provider("payment")
@PactFolder("../../pacts")
class PaymentReplyPactVerificationTest extends PaymentIntegrationTest {

  @Autowired PaymentCommandHandler handler;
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

  @PactVerifyProvider("a PaymentSucceeded reply")
  MessageAndMetadata paymentSucceeded() {
    UUID booking = UUID.randomUUID();
    charge(booking, "test_ok");
    return lastReply(booking);
  }

  @PactVerifyProvider("a PaymentFailed reply")
  MessageAndMetadata paymentFailed() {
    UUID booking = UUID.randomUUID();
    charge(booking, "test_declined");
    return lastReply(booking);
  }

  /** Booking chưa từng tính tiền: payment ghi bia mộ và trả lời với paymentRef null, đúng ca mà pact không được đòi paymentRef. */
  @PactVerifyProvider("a PaymentRefunded reply")
  MessageAndMetadata paymentRefunded() {
    UUID booking = UUID.randomUUID();
    refund(booking);
    return lastReply(booking);
  }

  @PactVerifyProvider("a RefundFailed reply")
  MessageAndMetadata refundFailed() {
    UUID booking = UUID.randomUUID();
    charge(booking, "test_refund_fails");
    refund(booking);
    return lastReply(booking);
  }

  private void charge(UUID booking, String token) {
    send(PaymentMessages.CHARGE_PAYMENT, booking,
        Map.of("bookingId", booking, "amountMinor", 2500, "currency", "USD", "paymentToken", token));
  }

  private void refund(UUID booking) {
    send(PaymentMessages.REFUND_PAYMENT, booking, Map.of("bookingId", booking, "reason", "CANCELLED"));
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
