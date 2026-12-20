package dev.ticketpool.inventory.app;

import java.util.List;

public class SeatNotFoundException extends InventoryException {
  private final List<String> missingSeats;

  public SeatNotFoundException(List<String> missingSeats) {
    super("SEAT_NOT_FOUND", "One or more seats do not exist for this event");
    this.missingSeats = missingSeats;
  }

  public List<String> missingSeats() { return missingSeats; }
}
