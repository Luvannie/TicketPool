package dev.ticketpool.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "event")
public class Event {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "venue_id")
  private Venue venue;

  @Column(nullable = false)
  private String title;

  @Column(name = "starts_at", nullable = false)
  private Instant startsAt;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private EventStatus status;

  protected Event() {}

  public Event(Venue venue, String title, Instant startsAt, EventStatus status) {
    this.id = UUID.randomUUID();
    this.venue = venue;
    this.title = title;
    this.startsAt = startsAt;
    this.status = status;
  }

  public UUID getId() { return id; }
  public Venue getVenue() { return venue; }
  public String getTitle() { return title; }
  public Instant getStartsAt() { return startsAt; }
  public EventStatus getStatus() { return status; }
}
