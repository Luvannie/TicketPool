package dev.ticketpool.catalog.web;

import dev.ticketpool.catalog.app.CreateEventCommand;
import dev.ticketpool.catalog.app.EventDetail;
import dev.ticketpool.catalog.app.EventLayout;
import dev.ticketpool.catalog.app.EventService;
import dev.ticketpool.catalog.app.EventSummary;
import dev.ticketpool.catalog.app.PageResult;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
class EventController {

  private final EventService service;

  EventController(EventService service) {
    this.service = service;
  }

  @GetMapping
  PageResult<EventSummary> list(
      // 10000 pages x max 100 per page = 1M rows; keeps page*size far below Integer.MAX_VALUE (Spring Data offset limit).
      @RequestParam(defaultValue = "0") @Min(0) @Max(10000) int page,
      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
    return service.listPublished(page, size);
  }

  @GetMapping("/{id}")
  EventDetail get(@PathVariable UUID id) {
    return service.get(id);
  }

  @GetMapping("/{id}/layout")
  EventLayout layout(@PathVariable UUID id) {
    return service.layout(id);
  }

  @PostMapping
  ResponseEntity<EventDetail> create(@Valid @RequestBody CreateEventRequest request) {
    EventDetail created = service.create(
        new CreateEventCommand(request.title(), request.startsAt(), request.venueId()));
    return ResponseEntity.created(URI.create("/api/events/" + created.id())).body(created);
  }
}
