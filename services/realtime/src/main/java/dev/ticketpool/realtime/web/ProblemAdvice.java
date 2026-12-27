package dev.ticketpool.realtime.web;

import dev.ticketpool.realtime.app.CapacityExceededException;
import dev.ticketpool.realtime.app.LogText;
import dev.ticketpool.realtime.app.NotReadyException;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * application/problem+json with a code, as the other services. Every body is fixed text plus a code: the standard Spring MVC errors carry the caller's
 * values in their messages (a path, a method, a content type), so handleExceptionInternal is replaced once for all of them. A 401 and a 403 have no body.
 */
@RestControllerAdvice
class ProblemAdvice extends ResponseEntityExceptionHandler {

  static final String RETRY_AFTER_SECONDS = "5";

  private static final Logger log = LoggerFactory.getLogger(ProblemAdvice.class);
  private static final int LOGGED_MESSAGE_MAX = 200;
  private static final int LOGGED_FRAMES = 2;

  @ExceptionHandler(InvalidEventIdException.class)
  ResponseEntity<ProblemDetail> invalidEventId(InvalidEventIdException e) {
    return ResponseEntity.badRequest().body(problem(HttpStatus.BAD_REQUEST, "INVALID_EVENT_ID", "The event id is not a UUID"));
  }

  @ExceptionHandler(NotReadyException.class)
  ResponseEntity<ProblemDetail> notReady(NotReadyException e) {
    return unavailable("NOT_READY", "The service is not reading seat changes yet");
  }

  @ExceptionHandler(CapacityExceededException.class)
  ResponseEntity<ProblemDetail> capacity(CapacityExceededException e) {
    return unavailable("STREAM_CAPACITY", "Too many open streams");
  }

  @ExceptionHandler(UnusableTokenException.class)
  ResponseEntity<Void> unusableToken(UnusableTokenException e) {
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED).header(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"").build();
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    HttpStatus known = HttpStatus.resolve(status.value());
    String code = known == null ? "ERROR" : known.name();
    String detail = known == null ? "Error" : known.getReasonPhrase();
    return ResponseEntity.status(status).headers(headers).body(problem(status, code, detail));
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<ProblemDetail> unexpected(Exception e) {
    log.error("unhandled {}: {} at {}", e.getClass().getSimpleName(), LogText.oneLine(e.getMessage(), LOGGED_MESSAGE_MAX), topFrames(e));
    return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Internal error"));
  }

  private static ResponseEntity<ProblemDetail> unavailable(String code, String detail) {
    return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).header(HttpHeaders.RETRY_AFTER, RETRY_AFTER_SECONDS)
        .body(problem(HttpStatus.SERVICE_UNAVAILABLE, code, detail));
  }

  /** The first frames of the stack trace on one line; never the whole Throwable, whose message can carry the caller's input. */
  private static String topFrames(Exception e) {
    return Arrays.stream(e.getStackTrace()).limit(LOGGED_FRAMES).map(StackTraceElement::toString).collect(Collectors.joining(" <- "));
  }

  private static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setProperty("code", code);
    return problem;
  }
}
