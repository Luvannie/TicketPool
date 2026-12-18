package dev.ticketpool.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.catalog.app.CreateEventCommand;
import dev.ticketpool.catalog.app.EventLayout;
import dev.ticketpool.catalog.app.EventService;
import dev.ticketpool.catalog.app.InvalidReferenceException;
import dev.ticketpool.catalog.app.NotFoundException;
import dev.ticketpool.catalog.domain.EventStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class EventServiceTest extends IntegrationTest {

  @Autowired EventService service;

  @Test
  void listsOnlyPublishedEventsOrderedByStartTime() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    saveEvent(venue, "Muộn", Instant.parse("2027-05-01T19:00:00Z"), EventStatus.PUBLISHED);
    saveEvent(venue, "Sớm", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);
    saveEvent(venue, "Nháp", Instant.parse("2027-04-01T19:00:00Z"), EventStatus.DRAFT);

    var page = service.listPublished(0, 20);

    assertThat(page.items()).extracting("title").containsExactly("Sớm", "Muộn");
    assertThat(page.total()).isEqualTo(2);
  }

  @Test
  void draftEventIsNotFoundByPublicLookup() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var draft = saveEvent(venue, "Nháp", Instant.parse("2027-04-01T19:00:00Z"), EventStatus.DRAFT);

    assertThatThrownBy(() -> service.get(draft.getId()))
        .isInstanceOf(NotFoundException.class)
        .extracting("code").isEqualTo("EVENT_NOT_FOUND");
  }

  @Test
  void draftEventLayoutIsNotFound() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var draft = saveEvent(venue, "Nháp", Instant.parse("2027-04-01T19:00:00Z"), EventStatus.DRAFT);

    assertThatThrownBy(() -> service.layout(draft.getId()))
        .isInstanceOf(NotFoundException.class)
        .extracting("code").isEqualTo("EVENT_NOT_FOUND");
  }

  @Test
  void unknownEventIsNotFound() {
    assertThatThrownBy(() -> service.get(UUID.randomUUID()))
        .isInstanceOf(NotFoundException.class)
        .extracting("code").isEqualTo("EVENT_NOT_FOUND");
  }

  @Test
  void layoutListsSectionsAndRowsInOrder() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");
    var event = saveEvent(venue, "Hòa nhạc", Instant.parse("2027-03-01T19:00:00Z"), EventStatus.PUBLISHED);

    EventLayout layout = service.layout(event.getId());

    assertThat(layout.eventId()).isEqualTo(event.getId());
    assertThat(layout.sections()).extracting("code").containsExactly("A", "B");
    assertThat(layout.sections().get(0).rows()).extracting("label").containsExactly("1", "2");
    assertThat(layout.sections().get(0).rows()).extracting("seatCount").containsExactly(10, 10);
    assertThat(layout.sections().get(1).rows()).extracting("seatCount").isEqualTo(List.of(8));
  }

  @Test
  void createPublishesEventForExistingVenue() {
    var venue = saveVenueWithLayout("Nhà hát Lớn");

    var created = service.create(new CreateEventCommand("Kịch", Instant.parse("2027-06-01T19:00:00Z"), venue.getId()));

    assertThat(service.get(created.id()).title()).isEqualTo("Kịch");
    assertThat(service.listPublished(0, 20).items()).extracting("title").containsExactly("Kịch");
  }

  @Test
  void createRejectsUnknownVenue() {
    assertThatThrownBy(() -> service.create(
            new CreateEventCommand("Kịch", Instant.parse("2027-06-01T19:00:00Z"), UUID.randomUUID())))
        .isInstanceOf(InvalidReferenceException.class)
        .extracting("code").isEqualTo("VENUE_NOT_FOUND");
  }
}
