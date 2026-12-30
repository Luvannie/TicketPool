package dev.ticketpool.notification.messaging;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.persistence.NotificationRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
public class BookingEventHandler {

  private static final String CONSUMER = "notification";

  private final EnvelopeCodec codec;
  private final Inbox inbox;
  private final NotificationRepository repo;
  private final TransactionTemplate tx;

  public BookingEventHandler(EnvelopeCodec codec, Inbox inbox, NotificationRepository repo, PlatformTransactionManager tm) {
    this.codec = codec;
    this.inbox = inbox;
    this.repo = repo;
    this.tx = new TransactionTemplate(tm);
  }

  public void handle(Envelope envelope) {
    switch (envelope.type()) {
      case "BookingConfirmed" -> store(envelope);
      case "BookingFailed", "BookingExpired", "BookingCancelled" -> { }
      default -> throw new MalformedMessageException("Unknown event type");
    }
  }

  private void store(Envelope envelope) {
    ConfirmedBooking booking = codec.payload(envelope, BookingEvents.BookingConfirmed.class).toBooking(envelope.key());
    tx.executeWithoutResult(status -> {
      if (inbox.firstDelivery(envelope.messageId(), CONSUMER)) {
        repo.insert(booking);
      }
    });
  }
}
