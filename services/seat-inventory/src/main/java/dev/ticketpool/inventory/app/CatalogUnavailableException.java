package dev.ticketpool.inventory.app;

public class CatalogUnavailableException extends InventoryException {
  public CatalogUnavailableException(String message) {
    super("CATALOG_UNAVAILABLE", message);
  }
}
