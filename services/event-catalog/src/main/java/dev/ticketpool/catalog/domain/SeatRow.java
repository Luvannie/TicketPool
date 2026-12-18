package dev.ticketpool.catalog.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "seat_row")
public class SeatRow {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "section_id")
  private Section section;

  @Column(nullable = false)
  private String label;

  @Column(name = "seat_count", nullable = false)
  private int seatCount;

  @Column(name = "sort_order", nullable = false)
  private int sortOrder;

  protected SeatRow() {}

  SeatRow(Section section, String label, int seatCount, int sortOrder) {
    this.id = UUID.randomUUID();
    this.section = section;
    this.label = label;
    this.seatCount = seatCount;
    this.sortOrder = sortOrder;
  }

  public String getLabel() { return label; }
  public int getSeatCount() { return seatCount; }
  public int getSortOrder() { return sortOrder; }
}
