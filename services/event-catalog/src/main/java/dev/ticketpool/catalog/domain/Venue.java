package dev.ticketpool.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "venue")
public class Venue {

  @Id private UUID id;

  @Column(nullable = false)
  private String name;

  protected Venue() {}

  public Venue(String name) {
    this.id = UUID.randomUUID();
    this.name = name;
  }

  public UUID getId() { return id; }
  public String getName() { return name; }
}
