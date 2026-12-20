package dev.ticketpool.inventory.app;

import dev.ticketpool.inventory.persistence.SeatRepository;
import dev.ticketpool.inventory.persistence.SeatRepository.SeatRow;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SeatSnapshotService {

  private final SeatRepository seats;

  public SeatSnapshotService(SeatRepository seats) {
    this.seats = seats;
  }

  @Transactional(readOnly = true)
  public SeatSnapshot snapshot(UUID eventId) {
    long version = seats.version(eventId);
    List<SeatRow> rows = seats.snapshot(eventId);
    if (rows.isEmpty()) {
      throw new EventNotOpenException();
    }
    Map<String, Map<String, StringBuilder>> bySection = new LinkedHashMap<>();
    for (SeatRow r : rows) {
      bySection.computeIfAbsent(r.sectionCode(), k -> new LinkedHashMap<>())
          .computeIfAbsent(r.rowLabel(), k -> new StringBuilder())
          .append(switch (r.status()) {
            case "HELD" -> 'H';
            case "SOLD" -> 'S';
            default -> 'A';
          });
    }
    List<SeatSnapshot.Section> sections = new ArrayList<>();
    bySection.forEach((code, rowMap) -> {
      List<SeatSnapshot.Row> out = new ArrayList<>();
      rowMap.forEach((label, chars) -> out.add(new SeatSnapshot.Row(label, chars.toString())));
      sections.add(new SeatSnapshot.Section(code, out));
    });
    return new SeatSnapshot(eventId, version, sections);
  }
}
