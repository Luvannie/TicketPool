package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.SeatRepository;
import dev.ticketpool.inventory.persistence.SeatRepository.NewSeat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OpenSaleService {

  private final CatalogClient catalog;
  private final SeatRepository seats;
  private final TransactionTemplate tx;

  public OpenSaleService(CatalogClient catalog, SeatRepository seats, TransactionTemplate tx) {
    this.catalog = catalog;
    this.seats = seats;
    this.tx = tx;
  }

  public OpenSaleResult open(UUID eventId, String bearerToken) {
    CatalogLayout layout = catalog.layout(eventId, bearerToken);
    List<NewSeat> all = new ArrayList<>();
    int sectionOrder = 0;
    for (CatalogLayout.Section section : layout.sections()) {
      sectionOrder++;
      requireNoSeparator(section.code());
      int rowOrder = 0;
      for (CatalogLayout.Row row : section.rows()) {
        rowOrder++;
        requireNoSeparator(row.label());
        for (int n = 1; n <= row.seatCount(); n++) {
          all.add(new NewSeat(section.code(), row.label(), sectionOrder, rowOrder, n));
        }
      }
    }
    return tx.execute(status -> {
      int created = seats.insertAll(eventId, all);
      int total = seats.snapshot(eventId).size();
      return new OpenSaleResult(eventId, created, total);
    });
  }

  private static void requireNoSeparator(String value) {
    if (value.contains(":")) {
      throw new InvalidSeatRequestException("Layout code or label must not contain ':' : " + value);
    }
  }
}
