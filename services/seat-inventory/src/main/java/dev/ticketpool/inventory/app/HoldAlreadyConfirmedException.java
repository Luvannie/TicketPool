package dev.ticketpool.inventory.app;

public class HoldAlreadyConfirmedException extends InventoryException {
  public HoldAlreadyConfirmedException() {
    super("HOLD_ALREADY_CONFIRMED", "Hold is already confirmed and cannot be released");
  }
}
