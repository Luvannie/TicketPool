package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.HoldRepository;
import dev.ticketpool.inventory.persistence.SeatRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.CannotAcquireLockException;
import org.springframework.dao.DeadlockLoserDataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class HoldService {

  static final int MAX_SEAT_KEY_LENGTH = 100;
  static final int MAX_OWNER_LENGTH = 100;

  private final SeatRepository seats;
  private final HoldRepository holds;
  private final TransactionTemplate tx;
  private final InventoryProperties properties;
  private final SeatEventPublisher events;

  public HoldService(SeatRepository seats, HoldRepository holds, PlatformTransactionManager transactionManager,
      InventoryProperties properties, SeatEventPublisher events) {
    this.seats = seats;
    this.holds = holds;
    this.tx = new TransactionTemplate(transactionManager);
    // NESTED: gọi từ handler của consumer thì chạy trong savepoint, lỗi nghiệp vụ không làm transaction ngoài rollback-only;
    // gọi không có transaction ngoài (REST, test) thì hành xử như REQUIRED.
    this.tx.setPropagationBehavior(TransactionDefinition.PROPAGATION_NESTED);
    this.properties = properties;
    this.events = events;
  }

  public Hold hold(UUID holdId, UUID eventId, String owner, List<String> seatKeys) {
    List<SeatKey> keys = validate(owner, seatKeys);
    List<String> sorted = keys.stream().map(SeatKey::value).sorted().toList();
    try {
      return tx.execute(status -> doHold(holdId, eventId, owner, keys, sorted));
    } catch (DeadlockLoserDataAccessException | CannotAcquireLockException e) {
      throw new SeatAlreadyHeldException(sorted);
    }
  }

  private Hold doHold(UUID holdId, UUID eventId, String owner, List<SeatKey> keys, List<String> sorted) {
    int inserted = holds.insertIfAbsent(holdId, eventId, owner, sorted, properties.holdTtl());
    if (inserted == 0) {
      Hold existing = holds.find(holdId).orElseThrow();
      if (!existing.eventId().equals(eventId) || !existing.seatKeys().equals(sorted)) {
        throw new HoldIdReusedException();
      }
      if (existing.status() == HoldStatus.RELEASED
          || (existing.status() == HoldStatus.ACTIVE && holds.isExpired(holdId))) {
        throw new HoldExpiredException();
      }
      return existing;
    }
    int updated = seats.hold(eventId, keys, holdId, properties.holdTtl());
    if (updated != keys.size()) {
      List<String> missing = seats.missing(eventId, keys);
      if (!missing.isEmpty()) {
        throw new SeatNotFoundException(missing);
      }
      throw new SeatAlreadyHeldException(seats.unavailable(eventId, keys, holdId));
    }
    events.seatsHeld(eventId, sorted, seats.version(eventId));
    return holds.find(holdId).orElseThrow();
  }

  public Hold confirm(UUID holdId) {
    try {
      return tx.execute(status -> {
        Hold hold = holds.findForUpdate(holdId).orElseThrow(HoldNotFoundException::new);
        if (hold.status() == HoldStatus.CONFIRMED) {
          return hold;
        }
        if (hold.status() == HoldStatus.RELEASED) {
          throw new HoldExpiredException();
        }
        int sold = seats.confirm(hold.eventId(), holdId);
        if (sold != hold.seatKeys().size()) {
          throw new HoldExpiredException();
        }
        holds.setStatus(holdId, HoldStatus.CONFIRMED);
        events.seatsSold(hold.eventId(), hold.seatKeys(), seats.version(hold.eventId()));
        return holds.find(holdId).orElseThrow();
      });
    } catch (DeadlockLoserDataAccessException | CannotAcquireLockException e) {
      throw new HoldExpiredException();
    }
  }

  public void release(UUID holdId) {
    tx.executeWithoutResult(status -> {
      Hold hold = holds.findForUpdate(holdId).orElse(null);
      if (hold == null || hold.status() == HoldStatus.RELEASED) {
        return;
      }
      if (hold.status() == HoldStatus.CONFIRMED) {
        throw new HoldAlreadyConfirmedException();
      }
      List<String> freed = seats.release(hold.eventId(), holdId);
      holds.setStatus(holdId, HoldStatus.RELEASED);
      if (!freed.isEmpty()) {
        events.seatsReleased(hold.eventId(), freed, seats.version(hold.eventId()), SeatEventPublisher.ReleaseReason.RELEASED);
      }
    });
  }

  /** Kiểm tra độ dài chạy trước SeatKey.parse: thông báo lỗi của parse phản chiếu khoá, mà trả lời lỗi đi qua outbox có giới hạn kích thước. */
  private List<SeatKey> validate(String owner, List<String> seatKeys) {
    if (owner == null || owner.length() > MAX_OWNER_LENGTH || owner.indexOf('\0') >= 0) {
      throw new InvalidSeatRequestException("Owner must be at most " + MAX_OWNER_LENGTH + " characters without NUL");
    }
    if (seatKeys == null || seatKeys.isEmpty()) {
      throw new InvalidSeatRequestException("At least one seat is required");
    }
    if (seatKeys.size() > properties.maxSeatsPerHold()) {
      throw new InvalidSeatRequestException("At most " + properties.maxSeatsPerHold() + " seats per hold");
    }
    if (new HashSet<>(seatKeys).size() != seatKeys.size()) {
      throw new InvalidSeatRequestException("Duplicate seats in request");
    }
    List<SeatKey> keys = new ArrayList<>();
    for (String k : seatKeys) {
      if (k != null && (k.length() > MAX_SEAT_KEY_LENGTH || k.indexOf('\0') >= 0)) {
        throw new InvalidSeatRequestException("Seat key must be at most " + MAX_SEAT_KEY_LENGTH + " characters without NUL");
      }
      keys.add(SeatKey.parse(k));
    }
    return Collections.unmodifiableList(keys);
  }
}
