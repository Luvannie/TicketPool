package dev.ticketpool.inventory.messaging;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.InventoryException;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.Inbox;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.messaging.OutboxWriter;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Xử lý một lệnh trong MỘT transaction: dòng inbox, thay đổi ghế (HoldService chạy trong savepoint) và trả lời.
 * Lỗi nghiệp vụ (InventoryException) thành trả lời lỗi và transaction VẪN commit; lỗi kỹ thuật bay ra ngoài,
 * rollback tất cả (kể cả dòng inbox) để consumer retry rồi DLT.
 */
@Component
public class SeatCommandHandler {

  static final String CONSUMER = SeatMessages.COMMANDS;
  static final int MAX_REPLY_MESSAGE_LENGTH = 200;

  private static final Logger log = LoggerFactory.getLogger(SeatCommandHandler.class);

  private final HoldService holds;
  private final Inbox inbox;
  private final OutboxWriter outbox;
  private final EnvelopeCodec codec;
  private final TransactionTemplate tx;

  SeatCommandHandler(HoldService holds, Inbox inbox, OutboxWriter outbox, EnvelopeCodec codec,
      PlatformTransactionManager transactionManager) {
    this.holds = holds;
    this.inbox = inbox;
    this.outbox = outbox;
    this.codec = codec;
    this.tx = new TransactionTemplate(transactionManager);
  }

  public void handle(Envelope envelope) {
    tx.executeWithoutResult(status -> {
      if (!inbox.firstDelivery(envelope.messageId(), CONSUMER)) {
        log.info("Duplicate delivery of {} {} ignored", envelope.type(), envelope.messageId());
        return;
      }
      switch (envelope.type()) {
        case SeatMessages.HOLD_SEATS -> hold(envelope);
        case SeatMessages.CONFIRM_SEATS -> confirm(envelope);
        case SeatMessages.RELEASE_SEATS -> release(envelope);
        default -> throw new MalformedMessageException("Unknown command type " + envelope.type());
      }
    });
  }

  private void hold(Envelope envelope) {
    SeatMessages.HoldSeats cmd = codec.payload(envelope, SeatMessages.HoldSeats.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    if (cmd.eventId() == null || cmd.owner() == null) {
      throw new MalformedMessageException("HoldSeats needs eventId and owner");
    }
    try {
      Hold hold = holds.hold(bookingId, cmd.eventId(), cmd.owner(), cmd.seats());
      reply(envelope, bookingId, SeatMessages.SEATS_HELD,
          new SeatMessages.SeatsHeldReply(bookingId, hold.eventId(), hold.seatKeys(), hold.expiresAt()));
    } catch (InventoryException e) {
      reply(envelope, bookingId, SeatMessages.SEATS_HOLD_FAILED, failure(bookingId, e));
    }
  }

  private void confirm(Envelope envelope) {
    SeatMessages.ConfirmSeats cmd = codec.payload(envelope, SeatMessages.ConfirmSeats.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    try {
      Hold hold = holds.confirm(bookingId);
      reply(envelope, bookingId, SeatMessages.SEATS_CONFIRMED,
          new SeatMessages.SeatsConfirmedReply(bookingId, hold.eventId(), hold.seatKeys()));
    } catch (InventoryException e) {
      reply(envelope, bookingId, SeatMessages.SEATS_CONFIRM_FAILED, failure(bookingId, e));
    }
  }

  private void release(Envelope envelope) {
    SeatMessages.ReleaseSeats cmd = codec.payload(envelope, SeatMessages.ReleaseSeats.class);
    UUID bookingId = requireBookingId(envelope, cmd.bookingId());
    try {
      holds.release(bookingId);
      reply(envelope, bookingId, SeatMessages.SEATS_RELEASED, new SeatMessages.SeatsReleasedReply(bookingId));
    } catch (InventoryException e) {
      reply(envelope, bookingId, SeatMessages.SEATS_RELEASE_FAILED, failure(bookingId, e));
    }
  }

  /** Thông báo lỗi có thể chứa giá trị do client gửi; cắt ngắn để dòng outbox luôn gửi được. */
  private static SeatMessages.Failure failure(UUID bookingId, InventoryException e) {
    String message = e.getMessage();
    if (message != null && message.length() > MAX_REPLY_MESSAGE_LENGTH) {
      message = message.substring(0, MAX_REPLY_MESSAGE_LENGTH);
    }
    return new SeatMessages.Failure(bookingId, e.code(), message);
  }

  private void reply(Envelope command, UUID bookingId, String type, Object payload) {
    outbox.write(SeatMessages.REPLIES, type, bookingId.toString(), payload, command.traceId());
  }

  private static UUID requireBookingId(Envelope envelope, UUID bookingId) {
    if (bookingId == null || !bookingId.toString().equals(envelope.key())) {
      throw new MalformedMessageException("Envelope key must equal the bookingId in the payload");
    }
    return bookingId;
  }
}
