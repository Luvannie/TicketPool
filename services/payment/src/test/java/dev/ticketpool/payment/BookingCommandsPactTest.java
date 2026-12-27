package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.dsl.PactDslJsonBody;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.payment.messaging.PaymentMessages;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Ba lệnh của booking mà payment đọc (E19), chỉ liệt kê trường PaymentCommandHandler ĐỌC. File pacts/payment-booking.json do test này ghi; booking
 * verify nó bằng dòng outbox thật. Mọi ví dụ là hằng cố định: ví dụ sinh ngẫu nhiên làm file pact đổi sau mỗi lần chạy và bước CI
 * "git status --porcelain -- pacts" đỏ. amountMinor là integerType: EnvelopeCodec từ chối số thực và chuỗi ở trường số nguyên (ADR 0009 F1), nên
 * một provider ghi 2500.0 phải làm pact đỏ. Thông điệp được giải mã bằng EnvelopeCodec và record thật của handler, theo thứ tự của handler (BookingRef
 * rồi ChargePayment); khóa của bao thư phải bằng bookingId (requireBookingId, private), nên test này kiểm cùng điều đó.
 */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "booking", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class BookingCommandsPactTest {

  private static final String UUID_RE = "[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}";
  private static final UUID BOOKING_ID = UUID.fromString("b0000000-0000-4000-8000-000000000001");
  private static final String MESSAGE_ID = "c0000000-0000-4000-8000-000000000001";
  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  private static PactDslJsonBody command(String type) {
    return new PactDslJsonBody()
        .stringMatcher("messageId", UUID_RE, MESSAGE_ID)
        .stringValue("type", type)
        .stringMatcher("key", UUID_RE, BOOKING_ID.toString())
        .object("payload")
        .stringMatcher("bookingId", UUID_RE, BOOKING_ID.toString());
  }

  private static PactDslJsonBody charge(String type) {
    return command(type)
        .integerType("amountMinor", 2500L)
        .stringMatcher("currency", "[A-Z]{3}", "USD");
  }

  private static Map<String, Object> topic() {
    return Map.of("topic", PaymentMessages.COMMANDS);
  }

  private static Envelope consume(List<V4Interaction.AsynchronousMessage> messages, String type) {
    assertThat(messages).hasSize(1);
    V4Interaction.AsynchronousMessage message = messages.get(0);
    assertThat(message.getMetadata().get("topic")).isEqualTo(PaymentMessages.COMMANDS);
    Envelope envelope = CODEC.read(message.contentsAsString());
    assertThat(envelope.type()).isEqualTo(type);
    assertThat(envelope.key()).isEqualTo(BOOKING_ID.toString());
    assertThat(CODEC.payload(envelope, PaymentMessages.BookingRef.class).bookingId()).isEqualTo(BOOKING_ID);
    return envelope;
  }

  @Pact(consumer = "payment", provider = "booking")
  V4Pact chargeWithToken(MessagePactBuilder builder) {
    return builder.expectsToReceive("a ChargePayment command with a payment token")
        .withMetadata(topic())
        .withContent(charge(PaymentMessages.CHARGE_PAYMENT).stringType("paymentToken", "test_ok").closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "payment", provider = "booking")
  V4Pact chargeWithoutToken(MessagePactBuilder builder) {
    return builder.expectsToReceive("a ChargePayment command without a payment token")
        .withMetadata(topic())
        .withContent(charge(PaymentMessages.CHARGE_PAYMENT).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "payment", provider = "booking")
  V4Pact refundPayment(MessagePactBuilder builder) {
    return builder.expectsToReceive("a RefundPayment command")
        .withMetadata(topic())
        .withContent(command(PaymentMessages.REFUND_PAYMENT).stringType("reason", "EXPIRED_HOLD").closeObject())
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "chargeWithToken")
  void chargeWithATokenCarriesAmountCurrencyAndToken(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = consume(messages, PaymentMessages.CHARGE_PAYMENT);

    PaymentMessages.ChargePayment command = CODEC.payload(envelope, PaymentMessages.ChargePayment.class);

    assertThat(command.bookingId()).isEqualTo(BOOKING_ID);
    assertThat(command.amountMinor()).isEqualTo(2500L);
    assertThat(command.currency()).isEqualTo("USD");
    assertThat(command.paymentToken()).isEqualTo("test_ok");
  }

  @Test
  @PactTestFor(pactMethod = "chargeWithoutToken")
  void chargeWithoutATokenLeavesItNullSoPaymentAppliesItsDefault(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = consume(messages, PaymentMessages.CHARGE_PAYMENT);

    PaymentMessages.ChargePayment command = CODEC.payload(envelope, PaymentMessages.ChargePayment.class);

    assertThat(command.bookingId()).isEqualTo(BOOKING_ID);
    assertThat(command.amountMinor()).isEqualTo(2500L);
    assertThat(command.currency()).isEqualTo("USD");
    assertThat(command.paymentToken()).isNull();
  }

  @Test
  @PactTestFor(pactMethod = "refundPayment")
  void refundCarriesItsReason(List<V4Interaction.AsynchronousMessage> messages) {
    Envelope envelope = consume(messages, PaymentMessages.REFUND_PAYMENT);

    PaymentMessages.RefundPayment command = CODEC.payload(envelope, PaymentMessages.RefundPayment.class);

    assertThat(command.bookingId()).isEqualTo(BOOKING_ID);
    assertThat(command.reason()).isEqualTo("EXPIRED_HOLD");
  }
}
