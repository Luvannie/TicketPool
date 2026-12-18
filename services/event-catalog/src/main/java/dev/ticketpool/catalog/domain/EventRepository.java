package dev.ticketpool.catalog.domain;

import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRepository extends JpaRepository<Event, UUID> {

  @EntityGraph(attributePaths = "venue")
  Page<Event> findByStatus(EventStatus status, Pageable pageable);

  @EntityGraph(attributePaths = "venue")
  Optional<Event> findByIdAndStatus(UUID id, EventStatus status);
}
