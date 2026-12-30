package dev.ticketpool.notification.persistence;

import static dev.ticketpool.notification.jooq.Tables.NOTIFICATION;

import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.DeliveryPolicy;
import dev.ticketpool.notification.app.DeliveryState;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.FailureCode;
import dev.ticketpool.notification.app.Ticket;
import java.sql.SQLException;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.Field;
import org.jooq.exception.DataAccessException;
import org.jooq.impl.DSL;
import org.jooq.impl.SQLDataType;
import org.springframework.jdbc.UncategorizedSQLException;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Every time comes from the Postgres clock. Leaving PENDING always drops the address (the table checks it too). */
@Repository
public class NotificationRepository {

  public record DueNotification(Ticket ticket, EmailAddress recipient, int attempts) {}

  public record OwnedTicket(String owner, Ticket ticket) {}

  private static final Field<OffsetDateTime> NO_TIME = DSL.inline((OffsetDateTime) null, SQLDataType.TIMESTAMPWITHTIMEZONE);

  private final DSLContext dsl;

  public NotificationRepository(DSLContext dsl) {
    this.dsl = dsl;
  }

  /**
   * false when the booking already has a row: another message for it is a no-op, not an error. A state Spring has no translation for (25006, XX000)
   * leaves jOOQ as its own exception; the listener knows database failures only by Spring's type.
   */
  public boolean insert(ConfirmedBooking booking) {
    Ticket ticket = booking.ticket();
    DeliveryState state = DeliveryPolicy.initial(booking.recipient());
    try {
      return dsl.insertInto(NOTIFICATION)
          .set(NOTIFICATION.BOOKING_ID, ticket.bookingId())
          .set(NOTIFICATION.EVENT_ID, ticket.eventId())
          .set(NOTIFICATION.OWNER, booking.owner())
          .set(NOTIFICATION.SEATS, ticket.seats().toArray(String[]::new))
          .set(NOTIFICATION.STATE, state.name())
          .set(NOTIFICATION.CONTACT_EMAIL, booking.recipient().map(EmailAddress::value).orElse(null))
          .set(NOTIFICATION.NEXT_ATTEMPT_AT, state == DeliveryState.PENDING ? DSL.currentOffsetDateTime() : NO_TIME)
          .onConflict(NOTIFICATION.BOOKING_ID).doNothing()
          .execute() == 1;
    } catch (DataAccessException e) {
      if (e.getCause() instanceof SQLException cause) {
        throw new UncategorizedSQLException("insert notification", null, cause);
      }
      throw e;
    }
  }

  /** The oldest due row that nobody else has locked. The caller's transaction must also lease it or end it. */
  @Transactional(propagation = Propagation.MANDATORY)
  public Optional<DueNotification> lockNextDue() {
    return dsl.select(NOTIFICATION.BOOKING_ID, NOTIFICATION.EVENT_ID, NOTIFICATION.SEATS, NOTIFICATION.CONTACT_EMAIL, NOTIFICATION.ATTEMPTS)
        .from(NOTIFICATION)
        .where(NOTIFICATION.STATE.eq(DeliveryState.PENDING.name()))
        .and(NOTIFICATION.NEXT_ATTEMPT_AT.le(DSL.currentOffsetDateTime()))
        .and(NOTIFICATION.LEASE_UNTIL.isNull().or(NOTIFICATION.LEASE_UNTIL.le(DSL.currentOffsetDateTime())))
        .orderBy(NOTIFICATION.NEXT_ATTEMPT_AT, NOTIFICATION.BOOKING_ID)
        .limit(1)
        .forUpdate().skipLocked()
        .fetchOptional(r -> new DueNotification(ticket(r), new EmailAddress(r.get(NOTIFICATION.CONTACT_EMAIL)), r.get(NOTIFICATION.ATTEMPTS)));
  }

  public void lease(UUID bookingId, int attempt, Duration lease) {
    dsl.update(NOTIFICATION)
        .set(NOTIFICATION.ATTEMPTS, attempt)
        .set(NOTIFICATION.LEASE_UNTIL, after(lease))
        .set(NOTIFICATION.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(pending(bookingId))
        .execute();
  }

  /** Not fenced by the attempt: the mail is out, so a newer attempt must stop. */
  public boolean markSent(UUID bookingId) {
    return end(pending(bookingId), DeliveryState.SENT, null);
  }

  public boolean scheduleRetry(UUID bookingId, int attempt, Duration delay, FailureCode code) {
    return dsl.update(NOTIFICATION)
        .set(NOTIFICATION.NEXT_ATTEMPT_AT, after(delay))
        .set(NOTIFICATION.LEASE_UNTIL, NO_TIME)
        .set(NOTIFICATION.LAST_ERROR, code.name())
        .set(NOTIFICATION.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(pending(bookingId)).and(NOTIFICATION.ATTEMPTS.eq(attempt))
        .execute() == 1;
  }

  public boolean giveUp(UUID bookingId, int attempt, FailureCode code) {
    return end(pending(bookingId).and(NOTIFICATION.ATTEMPTS.eq(attempt)), DeliveryState.FAILED, code);
  }

  public Optional<OwnedTicket> findTicket(UUID bookingId) {
    return dsl.select(NOTIFICATION.BOOKING_ID, NOTIFICATION.EVENT_ID, NOTIFICATION.SEATS, NOTIFICATION.OWNER)
        .from(NOTIFICATION)
        .where(NOTIFICATION.BOOKING_ID.eq(bookingId))
        .fetchOptional(r -> new OwnedTicket(r.get(NOTIFICATION.OWNER), ticket(r)));
  }

  private boolean end(Condition row, DeliveryState state, FailureCode code) {
    return dsl.update(NOTIFICATION)
        .set(NOTIFICATION.STATE, state.name())
        .set(NOTIFICATION.CONTACT_EMAIL, DSL.inline((String) null, SQLDataType.VARCHAR))
        .set(NOTIFICATION.NEXT_ATTEMPT_AT, NO_TIME)
        .set(NOTIFICATION.LEASE_UNTIL, NO_TIME)
        .set(NOTIFICATION.LAST_ERROR, code == null ? null : code.name())
        .set(NOTIFICATION.UPDATED_AT, DSL.currentOffsetDateTime())
        .where(row)
        .execute() == 1;
  }

  private static Condition pending(UUID bookingId) {
    return NOTIFICATION.BOOKING_ID.eq(bookingId).and(NOTIFICATION.STATE.eq(DeliveryState.PENDING.name()));
  }

  private static Ticket ticket(org.jooq.Record r) {
    return new Ticket(r.get(NOTIFICATION.BOOKING_ID), r.get(NOTIFICATION.EVENT_ID), List.of(r.get(NOTIFICATION.SEATS)));
  }

  private static Field<OffsetDateTime> after(Duration duration) {
    return DSL.field("now() + make_interval(secs => {0})", SQLDataType.TIMESTAMPWITHTIMEZONE, DSL.val(duration.toNanos() / 1e9));
  }
}
