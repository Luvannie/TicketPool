package dev.ticketpool.notification.web;

import dev.ticketpool.notification.app.TicketService;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(path = "/api/notifications", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_PROBLEM_JSON_VALUE})
class TicketController {

  private final TicketService tickets;

  TicketController(TicketService tickets) {
    this.tickets = tickets;
  }

  @GetMapping("/{bookingId}/ticket")
  TicketView ticket(@PathVariable UUID bookingId, @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
    boolean admin = authentication.getAuthorities().stream().anyMatch(authority -> "ROLE_admin".equals(authority.getAuthority()));
    return TicketView.of(tickets.find(bookingId, jwt.getSubject(), admin));
  }
}
