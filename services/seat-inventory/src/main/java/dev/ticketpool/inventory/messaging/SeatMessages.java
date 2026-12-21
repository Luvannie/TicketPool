package dev.ticketpool.inventory.messaging;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Hợp đồng thông điệp của seat-inventory (ADR 0006 mục 3). Tên topic và type là chuỗi cố định, không đổi tùy tiện. */
public final class SeatMessages {

  public static final String COMMANDS = "seat-inventory.commands";
  public static final String REPLIES = "seat-inventory.replies";
  public static final String FACTS = "seat-inventory.facts";
  public static final String COMMANDS_DLT = COMMANDS + ".DLT";

  public static final String HOLD_SEATS = "HoldSeats";
  public static final String CONFIRM_SEATS = "ConfirmSeats";
  public static final String RELEASE_SEATS = "ReleaseSeats";

  public static final String SEATS_HELD = "SeatsHeld";
  public static final String SEATS_HOLD_FAILED = "SeatsHoldFailed";
  public static final String SEATS_CONFIRMED = "SeatsConfirmed";
  public static final String SEATS_CONFIRM_FAILED = "SeatsConfirmFailed";
  public static final String SEATS_RELEASED = "SeatsReleased";
  public static final String SEATS_RELEASE_FAILED = "SeatsReleaseFailed";

  public static final String SEATS_SOLD = "SeatsSold";

  private SeatMessages() {}

  public record HoldSeats(UUID bookingId, UUID eventId, String owner, List<String> seats) {}

  public record ConfirmSeats(UUID bookingId) {}

  public record ReleaseSeats(UUID bookingId) {}

  public record SeatsHeldReply(UUID bookingId, UUID eventId, List<String> seats, Instant expiresAt) {}

  public record SeatsConfirmedReply(UUID bookingId, UUID eventId, List<String> seats) {}

  public record SeatsReleasedReply(UUID bookingId) {}

  /** Dùng chung cho SeatsHoldFailed, SeatsConfirmFailed, SeatsReleaseFailed. */
  public record Failure(UUID bookingId, String code, String message) {}

  public record SeatFact(UUID eventId, List<String> seats, long version) {}

  public record SeatReleasedFact(UUID eventId, List<String> seats, long version, String reason) {}
}
