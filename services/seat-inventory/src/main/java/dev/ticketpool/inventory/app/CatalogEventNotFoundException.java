package dev.ticketpool.inventory.app;

public class CatalogEventNotFoundException extends InventoryException {
  public CatalogEventNotFoundException() {
    super("EVENT_NOT_FOUND", "Event does not exist or is not published");
  }
}
