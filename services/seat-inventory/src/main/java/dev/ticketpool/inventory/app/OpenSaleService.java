package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.SeatRepository;
import dev.ticketpool.inventory.persistence.SeatRepository.NewSeat;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class OpenSaleService {

  private static final Logger log = LoggerFactory.getLogger(OpenSaleService.class);

  private final CatalogClient catalog;
  private final SeatRepository seats;
  private final TransactionTemplate tx;

  public OpenSaleService(CatalogClient catalog, SeatRepository seats, TransactionTemplate tx) {
    this.catalog = catalog;
    this.seats = seats;
    this.tx = tx;
  }

  public OpenSaleResult open(UUID eventId, String bearerToken) {
    CatalogLayout layout = requireWellFormed(eventId, catalog.layout(eventId, bearerToken));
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

  /** Phản hồi sai cấu trúc của catalog là lỗi bad gateway, không phải lỗi của người gọi hay NPE. */
  private static CatalogLayout requireWellFormed(UUID eventId, CatalogLayout layout) {
    String problem = layout == null ? "no layout" : problemWith(layout);
    if (problem != null) {
      log.warn("Catalog returned a malformed layout for event {}: {}", eventId, problem);
      throw new CatalogUnavailableException("Catalog is unavailable");
    }
    return layout;
  }

  private static String problemWith(CatalogLayout layout) {
    if (layout.sections() == null) {
      return "sections missing";
    }
    for (CatalogLayout.Section section : layout.sections()) {
      if (section == null || section.code() == null || section.code().isBlank() || section.rows() == null) {
        return "section, code or rows missing";
      }
      for (CatalogLayout.Row row : section.rows()) {
        if (row == null || row.label() == null || row.label().isBlank()) {
          return "row or label missing in section " + section.code();
        }
        if (row.seatCount() < 0) {
          return "negative seatCount in " + section.code() + ":" + row.label();
        }
      }
    }
    return null;
  }

  private static void requireNoSeparator(String value) {
    if (value.contains(":")) {
      throw new InvalidSeatRequestException("Layout code or label must not contain ':' : " + value);
    }
  }
}
