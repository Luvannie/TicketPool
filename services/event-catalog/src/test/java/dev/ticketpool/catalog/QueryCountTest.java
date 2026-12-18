package dev.ticketpool.catalog;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.catalog.app.EventService;
import dev.ticketpool.catalog.domain.EventStatus;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class QueryCountTest extends IntegrationTest {

  @Autowired EventService service;

  @Test
  void listingEventsDoesNotQueryOncePerVenue() {
    for (int i = 0; i < 5; i++) {
      var venue = saveVenueWithLayout("Venue " + i);
      saveEvent(venue, "Event " + i, Instant.parse("2027-03-0" + (i + 1) + "T19:00:00Z"), EventStatus.PUBLISHED);
    }
    statistics().clear();

    var page = service.listPublished(0, 20);

    assertThat(page.items()).hasSize(5);
    assertThat(page.items()).allSatisfy(e -> assertThat(e.venueName()).startsWith("Venue"));
    assertThat(statistics().getPrepareStatementCount())
        .as("năm sự kiện ở năm địa điểm khác nhau phải cần tối đa 2 câu lệnh (danh sách + đếm)")
        .isLessThanOrEqualTo(2);
  }

  @Test
  void layoutNeedsAtMostTwoStatements() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var event = saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);
    statistics().clear();

    var layout = service.layout(event.getId());

    assertThat(layout.sections()).hasSize(2);
    assertThat(statistics().getPrepareStatementCount())
        .as("sự kiện + (khu join hàng) = 2 câu lệnh, không phụ thuộc số khu/hàng")
        .isLessThanOrEqualTo(2);
  }
}
