package dev.ticketpool.inventory.app;

public class HoldNotFoundException extends InventoryException {
  public HoldNotFoundException() {
    super("HOLD_NOT_FOUND", "Hold does not exist");
  }
}
