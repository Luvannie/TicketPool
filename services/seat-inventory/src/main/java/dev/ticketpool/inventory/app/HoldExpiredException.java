package dev.ticketpool.inventory.app;

public class HoldExpiredException extends InventoryException {
  public HoldExpiredException() {
    super("HOLD_EXPIRED", "Hold is expired, released, or its seats were taken by someone else");
  }
}
