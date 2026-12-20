package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.inventory.app.Hold;
import dev.ticketpool.inventory.app.HoldAlreadyConfirmedException;
import dev.ticketpool.inventory.app.HoldExpiredException;
import dev.ticketpool.inventory.app.HoldNotFoundException;
import dev.ticketpool.inventory.app.HoldIdReusedException;
import dev.ticketpool.inventory.app.HoldService;
import dev.ticketpool.inventory.app.HoldStatus;
import dev.ticketpool.inventory.app.InvalidSeatRequestException;
import dev.ticketpool.inventory.app.SeatAlreadyHeldException;
import dev.ticketpool.inventory.app.SeatNotFoundException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class HoldServiceTest extends InventoryIntegrationTest {

  @Autowired HoldService service;

  @Test
  void holdsAvailableSeats() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();

    Hold hold = service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    assertThat(hold.status()).isEqualTo(HoldStatus.ACTIVE);
    assertThat(hold.seatKeys()).containsExactly("A:1:1", "A:1:2");
    assertThat(hold.expiresAt()).isAfter(java.time.Instant.now());
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
    assertThat(seatHoldId(event, "A:1:2")).isEqualTo(holdId);
    assertThat(seatStatus(event, "A:1:3")).isEqualTo("AVAILABLE");
  }

  @Test
  void holdIsAllOrNothingAndLeavesNoHoldRowBehind() {
    UUID event = openEvent();
    service.hold(UUID.randomUUID(), event, "bob", List.of("A:1:2"));

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1", "A:1:2", "A:1:3")))
        .isInstanceOf(SeatAlreadyHeldException.class)
        .extracting("code").isEqualTo("SEAT_ALREADY_HELD");

    assertThat(seatStatus(event, "A:1:1")).as("ghế còn trống của người thua không được bị giữ").isEqualTo("AVAILABLE");
    assertThat(seatStatus(event, "A:1:3")).isEqualTo("AVAILABLE");
    assertThat(holdRows()).as("chỉ còn hold của bob").isEqualTo(1);
  }

  @Test
  void conflictReportsWhichSeatsAreUnavailable() {
    UUID event = openEvent();
    service.hold(UUID.randomUUID(), event, "bob", List.of("A:1:2"));

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1", "A:1:2")))
        .isInstanceOfSatisfying(SeatAlreadyHeldException.class,
            e -> assertThat(e.unavailableSeats()).containsExactly("A:1:2"));
  }

  @Test
  void unknownSeatIsNotFoundAndNothingIsHeld() {
    UUID event = openEvent();

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "alice", List.of("A:1:1", "A:9:9")))
        .isInstanceOf(SeatNotFoundException.class)
        .extracting("code").isEqualTo("SEAT_NOT_FOUND");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
  }

  @Test
  void rejectsDuplicateEmptyOversizedAndMalformedRequests() {
    UUID event = openEvent();

    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of("A:1:1", "A:1:1")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of()))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a",
            List.of("A:1:1", "A:1:2", "A:1:3", "A:1:4", "A:1:5", "A:1:6", "A:1:7", "A:1:8", "A:1:9")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of("not-a-seat")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", List.of("A:1:0")))
        .isInstanceOf(InvalidSeatRequestException.class);
    assertThat(holdRows()).isZero();
  }

  @Test
  void expiredHoldCanBeTakenByAnotherCustomer() {
    UUID event = openEvent();
    UUID first = UUID.randomUUID();
    service.hold(first, event, "alice", List.of("A:1:1"));
    expireHold(first);

    UUID second = UUID.randomUUID();
    service.hold(second, event, "bob", List.of("A:1:1"));

    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(second);
  }

  @Test
  void retryWithSameHoldIdReturnsTheOriginalHold() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    Hold original = service.hold(holdId, event, "alice", List.of("A:1:2", "A:1:1"));

    Hold retry = service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    assertThat(retry).isEqualTo(original);
    assertThat(holdRows()).isEqualTo(1);
  }

  @Test
  void rejectsNonCanonicalSeatNumbersSoDuplicatesCannotHideBehindThem() {
    UUID event = openEvent();

    for (List<String> keys : List.of(List.of("A:1:1", "A:1:01"), List.of("A:1:1", "A:1:+1"), List.of("A:1:+1"),
        List.of("A:1:001"), List.of("A:1:-1"), List.of("A:1:1 "), List.of("A:1:" + (char) 0x663))) {
      assertThatThrownBy(() -> service.hold(UUID.randomUUID(), event, "a", keys))
          .as(keys.toString())
          .isInstanceOf(InvalidSeatRequestException.class)
          .extracting("code").isEqualTo("INVALID_SEAT_REQUEST");
    }
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(holdRows()).isZero();
  }

  @Test
  void retryOfAReleasedHoldLearnsItIsDeadAndHoldsNothing() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    service.release(holdId);

    assertThatThrownBy(() -> service.hold(holdId, event, "alice", List.of("A:1:1")))
        .isInstanceOf(HoldExpiredException.class)
        .extracting("code").isEqualTo("HOLD_EXPIRED");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
  }

  @Test
  void retryOfAnExpiredHoldLearnsItIsDead() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    expireHold(holdId);

    assertThatThrownBy(() -> service.hold(holdId, event, "alice", List.of("A:1:1")))
        .isInstanceOf(HoldExpiredException.class);
  }

  @Test
  void retryOfAConfirmedHoldReturnsItAsIs() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    Hold confirmed = service.confirm(holdId);

    assertThat(service.hold(holdId, event, "alice", List.of("A:1:1"))).isEqualTo(confirmed);
  }

  @Test
  void sameHoldIdWithDifferentSeatsIsRejected() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));

    assertThatThrownBy(() -> service.hold(holdId, event, "alice", List.of("A:1:2")))
        .isInstanceOf(HoldIdReusedException.class)
        .extracting("code").isEqualTo("HOLD_ID_REUSED");
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
  }

  @Test
  void confirmTurnsHeldSeatsIntoSold() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    Hold confirmed = service.confirm(holdId);

    assertThat(confirmed.status()).isEqualTo(HoldStatus.CONFIRMED);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("SOLD");
  }

  @Test
  void confirmIsIdempotent() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    Hold first = service.confirm(holdId);

    Hold replay = service.confirm(holdId);

    assertThat(replay).isEqualTo(first);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
  }

  @Test
  void confirmAfterExpiryIsRejectedAndNothingIsSold() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(holdId);

    assertThatThrownBy(() -> service.confirm(holdId))
        .isInstanceOf(HoldExpiredException.class)
        .extracting("code").isEqualTo("HOLD_EXPIRED");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
  }

  @Test
  void confirmAfterSomeoneElseReHeldTheSeatIsRejectedAndTheirHoldSurvives() {
    UUID event = openEvent();
    UUID aliceHold = UUID.randomUUID();
    UUID bobHold = UUID.randomUUID();
    service.hold(aliceHold, event, "alice", List.of("A:1:1", "A:1:2"));
    expireHold(aliceHold);
    service.hold(bobHold, event, "bob", List.of("A:1:2"));

    assertThatThrownBy(() -> service.confirm(aliceHold)).isInstanceOf(HoldExpiredException.class);

    assertThat(seatHoldId(event, "A:1:2")).isEqualTo(bobHold);
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("HELD");
    assertThat(seatStatus(event, "A:1:1")).as("không bán ghế nào của hold đã hết hạn").isNotEqualTo("SOLD");
  }

  @Test
  void confirmUnknownHoldIsNotFound() {
    assertThatThrownBy(() -> service.confirm(UUID.randomUUID()))
        .isInstanceOf(HoldNotFoundException.class)
        .extracting("code").isEqualTo("HOLD_NOT_FOUND");
  }

  @Test
  void releaseFreesTheSeatsAndIsIdempotent() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1", "A:1:2"));

    service.release(holdId);
    service.release(holdId);

    assertThat(seatStatus(event, "A:1:1")).isEqualTo("AVAILABLE");
    assertThat(seatStatus(event, "A:1:2")).isEqualTo("AVAILABLE");
    UUID other = UUID.randomUUID();
    service.hold(other, event, "bob", List.of("A:1:1"));
    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(other);
  }

  @Test
  void releaseOfUnknownHoldIsANoOp() {
    service.release(UUID.randomUUID());
  }

  @Test
  void releaseDoesNotTouchSeatsThatAnotherHoldNowOwns() {
    UUID event = openEvent();
    UUID aliceHold = UUID.randomUUID();
    UUID bobHold = UUID.randomUUID();
    service.hold(aliceHold, event, "alice", List.of("A:1:1"));
    expireHold(aliceHold);
    service.hold(bobHold, event, "bob", List.of("A:1:1"));

    service.release(aliceHold);

    assertThat(seatHoldId(event, "A:1:1")).isEqualTo(bobHold);
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("HELD");
  }

  @Test
  void releaseOfConfirmedHoldIsRejected() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    service.confirm(holdId);

    assertThatThrownBy(() -> service.release(holdId))
        .isInstanceOf(HoldAlreadyConfirmedException.class)
        .extracting("code").isEqualTo("HOLD_ALREADY_CONFIRMED");
    assertThat(seatStatus(event, "A:1:1")).isEqualTo("SOLD");
  }

  @Test
  void confirmAfterReleaseIsRejected() {
    UUID event = openEvent();
    UUID holdId = UUID.randomUUID();
    service.hold(holdId, event, "alice", List.of("A:1:1"));
    service.release(holdId);

    assertThatThrownBy(() -> service.confirm(holdId)).isInstanceOf(HoldExpiredException.class);
  }
}
