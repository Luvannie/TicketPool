package dev.ticketpool.notification.messaging;

import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;

/** Never logs a value or an exception text: both can hold an address. Only a database failure is worth a retry. */
@Component
class BookingEventListener {

  private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);

  private final BookingEventHandler handler;
  private final EnvelopeCodec codec;

  BookingEventListener(BookingEventHandler handler, EnvelopeCodec codec) {
    this.handler = handler;
    this.codec = codec;
  }

  @KafkaListener(id = "notification-events", topics = BookingEvents.TOPIC, groupId = "notification")
  void onEvent(ConsumerRecord<String, String> record) {
    try {
      if (record.value() == null) {
        throw new MalformedMessageException("No value");
      }
      handler.handle(codec.read(record.value()));
    } catch (MalformedMessageException | DataIntegrityViolationException e) {
      log.warn("booking.events record skipped partition={} offset={} error={}", record.partition(), record.offset(), e.getClass().getSimpleName());
    } catch (DataAccessException | TransactionException e) {
      log.warn("booking.events record waits for the database partition={} offset={} error={}", record.partition(), record.offset(), e.getClass().getSimpleName());
      throw new EventNotProcessedException(e);
    } catch (RuntimeException e) {
      log.error("booking.events record skipped after a bug partition={} offset={} error={}", record.partition(), record.offset(), e.getClass().getSimpleName());
    }
  }
}
