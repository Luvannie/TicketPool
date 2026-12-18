package dev.ticketpool.catalog.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "section")
public class Section {

  @Id private UUID id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "venue_id")
  private Venue venue;

  @Column(nullable = false)
  private String code;

  @Column(nullable = false)
  private String name;

  @Column(name = "sort_order", nullable = false)
  private int sortOrder;

  @OneToMany(mappedBy = "section", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<SeatRow> rows = new ArrayList<>();

  protected Section() {}

  public Section(Venue venue, String code, String name, int sortOrder) {
    this.id = UUID.randomUUID();
    this.venue = venue;
    this.code = code;
    this.name = name;
    this.sortOrder = sortOrder;
  }

  public Section addRow(String label, int seatCount, int sortOrder) {
    rows.add(new SeatRow(this, label, seatCount, sortOrder));
    return this;
  }

  public String getCode() { return code; }
  public String getName() { return name; }
  public int getSortOrder() { return sortOrder; }
  public List<SeatRow> getRows() { return rows; }
}
