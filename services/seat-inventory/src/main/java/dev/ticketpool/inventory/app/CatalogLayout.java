package dev.ticketpool.inventory.app;

import java.util.List;

public record CatalogLayout(List<Section> sections) {
  public record Section(String code, List<Row> rows) {}

  public record Row(String label, int seatCount) {}
}
