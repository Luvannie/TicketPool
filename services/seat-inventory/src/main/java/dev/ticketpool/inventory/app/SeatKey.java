package dev.ticketpool.inventory.app;

public record SeatKey(String sectionCode, String rowLabel, int seatNumber) {

  public static SeatKey parse(String key) {
    String[] parts = key == null ? new String[0] : key.split(":", -1);
    if (parts.length != 3 || parts[0].isBlank() || parts[1].isBlank()) {
      throw new InvalidSeatRequestException("Malformed seat key: " + key);
    }
    int number;
    try {
      number = Integer.parseInt(parts[2]);
    } catch (NumberFormatException e) {
      throw new InvalidSeatRequestException("Malformed seat key: " + key);
    }
    if (number < 1) {
      throw new InvalidSeatRequestException("Seat number must be at least 1: " + key);
    }
    return new SeatKey(parts[0], parts[1], number);
  }

  public String value() {
    return sectionCode + ":" + rowLabel + ":" + seatNumber;
  }
}
