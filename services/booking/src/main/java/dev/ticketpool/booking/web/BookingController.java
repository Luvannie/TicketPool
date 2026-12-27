package dev.ticketpool.booking.web;

import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingService;
import dev.ticketpool.booking.app.Caller;
import dev.ticketpool.booking.app.CreateBooking;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;

/**
 * Chỉ dịch dạng dây: owner là jwt.sub và contactEmail là claim email của Jwt đã xác thực (không bao giờ từ thân yêu cầu; Caller chặn độ
 * dài và ký tự của chúng ở MỌI đường), mọi quyết định (giới hạn, idempotency, quyền, hủy) ở BookingService. Idempotency-Key là required=false để thiếu khóa đi cùng đường 400 với khóa sai.
 */
@RestController
@RequestMapping(path = "/api/bookings", produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_PROBLEM_JSON_VALUE})
class BookingController {

  private static final String ADMIN = "ROLE_admin";

  private final BookingService service;

  BookingController(BookingService service) {
    this.service = service;
  }

  @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
  ResponseEntity<BookingView> create(@RequestHeader(name = "Idempotency-Key", required = false) String key, @RequestBody JsonNode body,
      @AuthenticationPrincipal Jwt jwt) {
    Caller caller = caller(jwt);
    CreateBookingRequest request = CreateBookingRequest.parse(body);
    Booking booking = service.create(new CreateBooking(caller.owner(), caller.email(), key, request.eventId(), request.seats(), request.paymentToken()));
    return ResponseEntity.accepted().location(URI.create("/api/bookings/" + booking.id())).body(BookingView.of(booking));
  }

  @GetMapping("/{id}")
  BookingView get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
    return BookingView.of(service.get(caller(jwt).owner(), isAdmin(authentication), id));
  }

  @PostMapping("/{id}/cancel")
  BookingView cancel(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt, Authentication authentication) {
    return BookingView.of(service.cancel(caller(jwt).owner(), isAdmin(authentication), id));
  }

  private static Caller caller(Jwt jwt) {
    return Caller.of(jwt.getSubject(), jwt.getClaim("email"));
  }

  private static boolean isAdmin(Authentication authentication) {
    return authentication.getAuthorities().stream().anyMatch(a -> ADMIN.equals(a.getAuthority()));
  }
}
