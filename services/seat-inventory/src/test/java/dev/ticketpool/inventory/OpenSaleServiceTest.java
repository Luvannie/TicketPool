package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import dev.ticketpool.inventory.app.CatalogEventNotFoundException;
import dev.ticketpool.inventory.app.CatalogLayout;
import dev.ticketpool.inventory.app.CatalogUnavailableException;
import dev.ticketpool.inventory.app.InvalidSeatRequestException;
import dev.ticketpool.inventory.app.OpenSaleResult;
import dev.ticketpool.inventory.app.OpenSaleService;
import dev.ticketpool.inventory.app.SeatSnapshotService;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class OpenSaleServiceTest extends InventoryIntegrationTest {

  @Autowired OpenSaleService openSale;
  @Autowired SeatSnapshotService snapshots;
  @Autowired FakeCatalogConfig.FakeCatalogClient catalog;

  private static CatalogLayout layout() {
    return new CatalogLayout(List.of(
        new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 3), new CatalogLayout.Row("2", 3))),
        new CatalogLayout.Section("B", List.of(new CatalogLayout.Row("1", 2)))));
  }

  @Test
  void createsOneAvailableSeatPerLayoutSeatAndForwardsTheToken() {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, layout());

    OpenSaleResult result = openSale.open(event, "organizer-token");

    assertThat(result.seatsCreated()).isEqualTo(8);
    assertThat(result.seatsTotal()).isEqualTo(8);
    assertThat(catalog.lastToken).isEqualTo("organizer-token");
    var snapshot = snapshots.snapshot(event);
    assertThat(snapshot.sections()).extracting("code").containsExactly("A", "B");
    assertThat(snapshot.sections().get(0).rows().get(0).seats()).isEqualTo("AAA");
  }

  @Test
  void openingTwiceIsIdempotent() {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, layout());
    openSale.open(event, "t");

    OpenSaleResult again = openSale.open(event, "t");

    assertThat(again.seatsCreated()).isZero();
    assertThat(again.seatsTotal()).isEqualTo(8);
    assertThat(jdbc.queryForObject("select count(*) from seat where event_id = ?::uuid", Integer.class, event)).isEqualTo(8);
  }

  @Test
  void laterLayoutChangesDoNotAlterExistingSeats() {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, layout());
    openSale.open(event, "t");
    catalog.layouts.put(event, new CatalogLayout(List.of(new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 1))))));

    OpenSaleResult again = openSale.open(event, "t");

    assertThat(again.seatsTotal()).as("bản chụp không bị thu nhỏ").isEqualTo(8);
  }

  @Test
  void unknownOrUnpublishedEventIsNotOpened() {
    assertThatThrownBy(() -> openSale.open(UUID.randomUUID(), "t")).isInstanceOf(CatalogEventNotFoundException.class);
    assertThat(jdbc.queryForObject("select count(*) from seat", Integer.class)).isZero();
  }

  @Test
  void malformedCatalogLayoutsAreABadGatewayAndCreateNothing() {
    List<CatalogLayout.Row> rowsWithNull = java.util.Arrays.asList(new CatalogLayout.Row("1", 2), null);
    List<CatalogLayout.Section> sectionsWithNull = java.util.Arrays.asList(new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 1))), null);
    List<CatalogLayout> bad = List.of(
        new CatalogLayout(null),
        new CatalogLayout(sectionsWithNull),
        new CatalogLayout(List.of(new CatalogLayout.Section("A", null))),
        new CatalogLayout(List.of(new CatalogLayout.Section("A", rowsWithNull))),
        new CatalogLayout(List.of(new CatalogLayout.Section(null, List.of(new CatalogLayout.Row("1", 1))))),
        new CatalogLayout(List.of(new CatalogLayout.Section(" ", List.of(new CatalogLayout.Row("1", 1))))),
        new CatalogLayout(List.of(new CatalogLayout.Section("A", List.of(new CatalogLayout.Row(null, 1))))),
        new CatalogLayout(List.of(new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", -1))))));
    for (CatalogLayout layout : bad) {
      UUID event = UUID.randomUUID();
      catalog.layouts.put(event, layout);

      assertThatThrownBy(() -> openSale.open(event, "t"))
          .as(layout.toString())
          .isInstanceOf(CatalogUnavailableException.class)
          .hasMessage("Catalog is unavailable");
    }
    assertThat(jdbc.queryForObject("select count(*) from seat", Integer.class)).isZero();
  }

  @Test
  void rejectsLayoutWithSeparatorBeforeCreatingAnySeat() {
    UUID event = UUID.randomUUID();
    catalog.layouts.put(event, new CatalogLayout(List.of(
        new CatalogLayout.Section("A", List.of(new CatalogLayout.Row("1", 3))),
        new CatalogLayout.Section("B:x", List.of(new CatalogLayout.Row("1", 3))))));

    assertThatThrownBy(() -> openSale.open(event, "t")).isInstanceOf(InvalidSeatRequestException.class);
    assertThat(jdbc.queryForObject("select count(*) from seat", Integer.class)).isZero();
  }
}
