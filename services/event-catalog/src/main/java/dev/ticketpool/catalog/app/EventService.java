package dev.ticketpool.catalog.app;

import dev.ticketpool.catalog.domain.Event;
import dev.ticketpool.catalog.domain.EventRepository;
import dev.ticketpool.catalog.domain.EventStatus;
import dev.ticketpool.catalog.domain.SeatRow;
import dev.ticketpool.catalog.domain.Section;
import dev.ticketpool.catalog.domain.SectionRepository;
import dev.ticketpool.catalog.domain.VenueRepository;
import java.util.Comparator;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class EventService {

  private final EventRepository events;
  private final SectionRepository sections;
  private final VenueRepository venues;

  public EventService(EventRepository events, SectionRepository sections, VenueRepository venues) {
    this.events = events;
    this.sections = sections;
    this.venues = venues;
  }

  public PageResult<EventSummary> listPublished(int page, int size) {
    Page<Event> result = events.findByStatus(
        EventStatus.PUBLISHED, PageRequest.of(page, size, Sort.by("startsAt").ascending().and(Sort.by("id"))));
    return new PageResult<>(
        result.map(e -> new EventSummary(e.getId(), e.getTitle(), e.getStartsAt(), e.getVenue().getName())).getContent(),
        page, size, result.getTotalElements());
  }

  public EventDetail get(UUID id) {
    return toDetail(published(id));
  }

  public EventLayout layout(UUID id) {
    Event event = published(id);
    var layoutSections = sections.findLayoutByVenueId(event.getVenue().getId()).stream()
        .sorted(Comparator.comparingInt(Section::getSortOrder))
        .map(s -> new SectionLayout(s.getCode(), s.getName(), s.getRows().stream()
            .sorted(Comparator.comparingInt(SeatRow::getSortOrder))
            .map(r -> new RowLayout(r.getLabel(), r.getSeatCount()))
            .toList()))
        .toList();
    return new EventLayout(event.getId(), layoutSections);
  }

  @Transactional
  public EventDetail create(CreateEventCommand command) {
    var venue = venues.findById(command.venueId())
        .orElseThrow(() -> new InvalidReferenceException("VENUE_NOT_FOUND", "Venue does not exist"));
    return toDetail(events.save(new Event(venue, command.title(), command.startsAt(), EventStatus.PUBLISHED)));
  }

  private Event published(UUID id) {
    return events.findByIdAndStatus(id, EventStatus.PUBLISHED)
        .orElseThrow(() -> new NotFoundException("EVENT_NOT_FOUND", "Event does not exist"));
  }

  private static EventDetail toDetail(Event e) {
    return new EventDetail(e.getId(), e.getTitle(), e.getStartsAt(),
        new VenueRef(e.getVenue().getId(), e.getVenue().getName()));
  }
}
