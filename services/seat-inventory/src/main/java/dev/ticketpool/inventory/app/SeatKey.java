package dev.ticketpool.inventory.app;

import java.util.regex.Pattern;

public record SeatKey(String sectionCode, String rowLabel, int seatNumber) {

  private static final Pattern CANONICAL_NUMBER = Pattern.compile("[1-9][0-9]*");

  public static SeatKey parse(String key) {
    String[] parts = key == null ? new String[0] : key.split(":", -1);
    if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank()) {
      throw new InvalidSeatRequestException("Malformed seat key: " + key);
    }
    if (!CANONICAL_NUMBER.matcher(parts[2]).matches()) {
      throw new InvalidSeatRequestException("Seat number must be a canonical positive integer: " + key);
    }
    int number;
    try {
      number = Integer.parseInt(parts[2]);
    } catch (NumberFormatException e) {
      throw new InvalidSeatRequestException("Seat number out of range: " + key);
    }
    return new SeatKey(parts[0], parts[1], number);
  }

  public String value() {
    return sectionCode + ":" + rowLabel + ":" + seatNumber;
  }
}
