package dev.ticketpool.inventory.app;

public class HoldIdReusedException extends InventoryException {
  public HoldIdReusedException() {
    super("HOLD_ID_REUSED", "Hold id was already used for a different request");
  }
}
