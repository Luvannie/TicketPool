package dev.ticketpool.catalog.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SectionRepository extends JpaRepository<Section, UUID> {

  @Query("select distinct s from Section s left join fetch s.rows where s.venue.id = :venueId order by s.sortOrder")
  List<Section> findLayoutByVenueId(@Param("venueId") UUID venueId);
}
