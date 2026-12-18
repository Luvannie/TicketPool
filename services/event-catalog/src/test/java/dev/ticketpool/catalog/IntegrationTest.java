package dev.ticketpool.catalog;

import dev.ticketpool.catalog.domain.Event;
import dev.ticketpool.catalog.domain.EventRepository;
import dev.ticketpool.catalog.domain.EventStatus;
import dev.ticketpool.catalog.domain.Section;
import dev.ticketpool.catalog.domain.SectionRepository;
import dev.ticketpool.catalog.domain.Venue;
import dev.ticketpool.catalog.domain.VenueRepository;
import jakarta.persistence.EntityManagerFactory;
import java.time.Instant;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@Import(TestcontainersConfig.class)
abstract class IntegrationTest {

  @Autowired protected VenueRepository venues;
  @Autowired protected SectionRepository sections;
  @Autowired protected EventRepository events;
  @Autowired private EntityManagerFactory emf;

  @BeforeEach
  void cleanDatabase() {
    events.deleteAll();
    sections.deleteAll();
    venues.deleteAll();
  }

  protected Statistics statistics() {
    return emf.unwrap(SessionFactory.class).getStatistics();
  }

  /** Khu A: hàng 1 và 2 mỗi hàng 10 ghế; khu B: hàng 1 có 8 ghế (tổng 28 ghế). */
  protected Venue saveVenueWithLayout(String name) {
    Venue venue = venues.save(new Venue(name));
    Section a = new Section(venue, "A", "Khu A", 1);
    a.addRow("1", 10, 1);
    a.addRow("2", 10, 2);
    Section b = new Section(venue, "B", "Khu B", 2);
    b.addRow("1", 8, 1);
    sections.save(a);
    sections.save(b);
    return venue;
  }

  protected Event saveEvent(Venue venue, String title, Instant startsAt, EventStatus status) {
    return events.save(new Event(venue, title, startsAt, status));
  }
}
