package dev.ticketpool.booking.messaging;

import dev.ticketpool.messaging.EnvelopeCodec;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** MỘT listener cho cả hai topic trả lời (E15): spike B đo 0,2 đến 1,0 s để nhận partition của topic chưa có lúc khởi động. */
@Component
class ReplyListener {

  private final ReplyHandler handler;
  private final EnvelopeCodec codec;

  ReplyListener(ReplyHandler handler, EnvelopeCodec codec) {
    this.handler = handler;
    this.codec = codec;
  }

  @KafkaListener(id = "booking-replies", topics = {BookingMessages.SEAT_REPLIES, BookingMessages.PAYMENT_REPLIES}, groupId = "booking")
  void onReply(ConsumerRecord<String, String> record) {
    handler.handle(record.topic(), codec.read(record.value()));
  }
}
