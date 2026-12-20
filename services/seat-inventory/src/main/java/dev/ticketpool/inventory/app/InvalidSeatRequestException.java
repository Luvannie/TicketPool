package dev.ticketpool.inventory.app;

public class InvalidSeatRequestException extends InventoryException {
  public InvalidSeatRequestException(String message) {
    super("INVALID_SEAT_REQUEST", message);
  }
}
