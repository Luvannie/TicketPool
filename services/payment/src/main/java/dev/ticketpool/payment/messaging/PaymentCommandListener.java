package dev.ticketpool.payment.messaging;

import dev.ticketpool.messaging.EnvelopeCodec;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PaymentCommandListener {

  private final PaymentCommandHandler handler;
  private final EnvelopeCodec codec;

  PaymentCommandListener(PaymentCommandHandler handler, EnvelopeCodec codec) {
    this.handler = handler;
    this.codec = codec;
  }

  @KafkaListener(id = "payment-commands", topics = PaymentMessages.COMMANDS, groupId = "payment")
  void onCommand(ConsumerRecord<String, String> record) {
    handler.handle(codec.read(record.value()));
  }
}
