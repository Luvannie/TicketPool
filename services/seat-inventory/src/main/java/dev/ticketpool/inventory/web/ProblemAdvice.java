package dev.ticketpool.inventory.web;

import dev.ticketpool.inventory.app.CatalogUnavailableException;
import dev.ticketpool.inventory.app.InventoryException;
import dev.ticketpool.inventory.app.SeatAlreadyHeldException;
import dev.ticketpool.inventory.app.SeatNotFoundException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@RestControllerAdvice
class ProblemAdvice extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ProblemAdvice.class);

  private static final Map<String, HttpStatus> STATUS_BY_CODE = Map.of(
      "SEAT_ALREADY_HELD", HttpStatus.CONFLICT,
      "SEAT_NOT_FOUND", HttpStatus.BAD_REQUEST,
      "INVALID_SEAT_REQUEST", HttpStatus.BAD_REQUEST,
      "HOLD_EXPIRED", HttpStatus.CONFLICT,
      "HOLD_NOT_FOUND", HttpStatus.NOT_FOUND,
      "HOLD_ID_REUSED", HttpStatus.CONFLICT,
      "HOLD_ALREADY_CONFIRMED", HttpStatus.CONFLICT,
      "EVENT_NOT_OPEN", HttpStatus.NOT_FOUND,
      "EVENT_NOT_FOUND", HttpStatus.NOT_FOUND,
      "CATALOG_UNAVAILABLE", HttpStatus.BAD_GATEWAY);

  @ExceptionHandler(InventoryException.class)
  ProblemDetail business(InventoryException e) {
    String detail = e.getMessage();
    if (e instanceof CatalogUnavailableException) {
      log.warn("Catalog unavailable: {}", e.getMessage());
      detail = "Catalog is unavailable";
    }
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(STATUS_BY_CODE.getOrDefault(e.code(), HttpStatus.BAD_REQUEST), detail);
    pd.setProperty("code", e.code());
    if (e instanceof SeatAlreadyHeldException held) {
      pd.setProperty("seats", held.unavailableSeats());
    } else if (e instanceof SeatNotFoundException missing) {
      pd.setProperty("seats", missing.missingSeats());
    }
    return pd;
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    log.error("Unhandled exception", e);
    ProblemDetail pd = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal error");
    pd.setProperty("code", "INTERNAL_ERROR");
    return pd;
  }
}
