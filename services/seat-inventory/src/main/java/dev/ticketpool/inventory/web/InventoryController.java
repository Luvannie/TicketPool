package dev.ticketpool.inventory.web;

import dev.ticketpool.inventory.app.OpenSaleResult;
import dev.ticketpool.inventory.app.OpenSaleService;
import dev.ticketpool.inventory.app.SeatSnapshot;
import dev.ticketpool.inventory.app.SeatSnapshotService;
import java.util.UUID;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/inventory/events/{eventId}")
class InventoryController {

  private final SeatSnapshotService snapshots;
  private final OpenSaleService openSale;

  InventoryController(SeatSnapshotService snapshots, OpenSaleService openSale) {
    this.snapshots = snapshots;
    this.openSale = openSale;
  }

  @GetMapping("/seats")
  SeatSnapshot seats(@PathVariable UUID eventId) {
    return snapshots.snapshot(eventId);
  }

  @PostMapping("/open")
  OpenSaleResult open(@PathVariable UUID eventId, @AuthenticationPrincipal Jwt jwt) {
    return openSale.open(eventId, jwt.getTokenValue());
  }
}
