package dev.ticketpool.inventory.app;

public abstract class InventoryException extends RuntimeException {
  private final String code;

  protected InventoryException(String code, String message) {
    super(message);
    this.code = code;
  }

  public String code() { return code; }
}
