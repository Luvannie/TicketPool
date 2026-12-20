package dev.ticketpool.inventory.app;

import java.util.List;

public class SeatAlreadyHeldException extends InventoryException {
  private final List<String> unavailableSeats;

  public SeatAlreadyHeldException(List<String> unavailableSeats) {
    super("SEAT_ALREADY_HELD", "One or more seats are not available");
    this.unavailableSeats = unavailableSeats;
  }

  public List<String> unavailableSeats() { return unavailableSeats; }
}
