package dev.ticketpool.notification.web;

import dev.ticketpool.notification.app.TicketNotFoundException;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** Every body is fixed text plus a code; nothing the client or the database said is echoed or logged. */
@RestControllerAdvice
class ProblemAdvice extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ProblemAdvice.class);
  private static final int LOGGED_FRAMES = 3;

  /** A path id that is text but not a UUID is the same 404 as a ticket that does not exist. A blank one is a missing path variable and a 400 (TicketWireTest). */
  @ExceptionHandler({TicketNotFoundException.class, MethodArgumentTypeMismatchException.class})
  ResponseEntity<ProblemDetail> notFound() {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem(HttpStatus.NOT_FOUND, "TICKET_NOT_FOUND", "Ticket not found"));
  }

  @ExceptionHandler(RequestRejectedException.class)
  ResponseEntity<ProblemDetail> rejectedByTheFirewall() {
    log.warn("A request was rejected by the HTTP firewall");
    return ResponseEntity.badRequest().body(problem(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "Malformed request"));
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    HttpStatus known = HttpStatus.resolve(status.value());
    String code = status.value() == 400 ? "INVALID_REQUEST" : known == null ? "ERROR" : known.name();
    return ResponseEntity.status(status).headers(headers).body(problem(status, code, known == null ? "Error" : known.getReasonPhrase()));
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    String frames = Arrays.stream(e.getStackTrace()).limit(LOGGED_FRAMES).map(StackTraceElement::toString).collect(Collectors.joining(" <- "));
    log.error("Unhandled exception {} at {}", e.getClass().getName(), frames);
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Internal error");
  }

  private static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }
}
