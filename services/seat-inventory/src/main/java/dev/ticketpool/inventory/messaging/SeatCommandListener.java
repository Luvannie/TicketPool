package dev.ticketpool.inventory.messaging;

import dev.ticketpool.messaging.EnvelopeCodec;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class SeatCommandListener {

  private final SeatCommandHandler handler;
  private final EnvelopeCodec codec;

  SeatCommandListener(SeatCommandHandler handler, EnvelopeCodec codec) {
    this.handler = handler;
    this.codec = codec;
  }

  @KafkaListener(id = "seat-inventory-commands", topics = SeatMessages.COMMANDS, groupId = "seat-inventory")
  void onCommand(ConsumerRecord<String, String> record) {
    handler.handle(codec.read(record.value()));
  }
}
