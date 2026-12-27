package dev.ticketpool.booking.pact;

import static dev.ticketpool.booking.pact.ReplyPacts.consume;
import static dev.ticketpool.booking.pact.ReplyPacts.reply;
import static dev.ticketpool.booking.pact.ReplyPacts.topic;
import static org.assertj.core.api.Assertions.assertThat;

import au.com.dius.pact.consumer.MessagePactBuilder;
import au.com.dius.pact.consumer.junit5.PactConsumerTestExt;
import au.com.dius.pact.consumer.junit5.PactTestFor;
import au.com.dius.pact.consumer.junit5.ProviderType;
import au.com.dius.pact.core.model.PactSpecVersion;
import au.com.dius.pact.core.model.V4Interaction;
import au.com.dius.pact.core.model.V4Pact;
import au.com.dius.pact.core.model.annotations.Pact;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.messaging.BookingMessages;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

/** Bốn trả lời của payment mà booking đọc (E19). PaymentRefunded không liệt kê paymentRef vì có thể null. File pacts/booking-payment.json do test này ghi. */
@ExtendWith(PactConsumerTestExt.class)
@PactTestFor(providerName = "payment", providerType = ProviderType.ASYNCH, pactVersion = PactSpecVersion.V4)
class PaymentReplyPactTest {

  private static final String TOPIC = BookingMessages.PAYMENT_REPLIES;

  @Pact(consumer = "booking", provider = "payment")
  V4Pact paymentSucceeded(MessagePactBuilder builder) {
    return builder.expectsToReceive("a PaymentSucceeded reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.PAYMENT_SUCCEEDED).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "payment")
  V4Pact paymentFailed(MessagePactBuilder builder) {
    return builder.expectsToReceive("a PaymentFailed reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.PAYMENT_FAILED).stringType("code", "CARD_DECLINED").closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "payment")
  V4Pact paymentRefunded(MessagePactBuilder builder) {
    return builder.expectsToReceive("a PaymentRefunded reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.PAYMENT_REFUNDED).closeObject())
        .toPact(V4Pact.class);
  }

  @Pact(consumer = "booking", provider = "payment")
  V4Pact refundFailed(MessagePactBuilder builder) {
    return builder.expectsToReceive("a RefundFailed reply")
        .withMetadata(topic(TOPIC))
        .withContent(reply(BookingMessages.REFUND_FAILED).stringType("code", "REFUND_REJECTED").closeObject())
        .toPact(V4Pact.class);
  }

  @Test
  @PactTestFor(pactMethod = "paymentSucceeded")
  void paymentSucceededNeedsNoMoreThanTheBookingId(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.PaymentSucceeded());
  }

  @Test
  @PactTestFor(pactMethod = "paymentFailed")
  void paymentFailedCarriesItsCode(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.PaymentFailed("CARD_DECLINED"));
  }

  @Test
  @PactTestFor(pactMethod = "paymentRefunded")
  void paymentRefundedNeedsNoMoreThanTheBookingId(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.PaymentRefunded());
  }

  @Test
  @PactTestFor(pactMethod = "refundFailed")
  void refundFailedCarriesItsCode(List<V4Interaction.AsynchronousMessage> messages) {
    assertThat(consume(messages)).isEqualTo(new SagaInput.RefundFailed("REFUND_REJECTED"));
  }
}
