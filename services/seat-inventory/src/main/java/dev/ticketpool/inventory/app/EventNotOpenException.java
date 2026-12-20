package dev.ticketpool.inventory.app;

public class EventNotOpenException extends InventoryException {
  public EventNotOpenException() {
    super("EVENT_NOT_OPEN", "Sales are not open for this event");
  }
}
