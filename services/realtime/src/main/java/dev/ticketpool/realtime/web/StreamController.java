package dev.ticketpool.realtime.web;

import dev.ticketpool.realtime.app.LogText;
import dev.ticketpool.realtime.app.StreamEvent;
import dev.ticketpool.realtime.app.StreamEvent.CloseReason;
import dev.ticketpool.realtime.app.StreamHub;
import dev.ticketpool.realtime.app.StreamLimits;
import dev.ticketpool.realtime.app.Subscription;
import jakarta.servlet.ServletException;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyEmitter;

@RestController
class StreamController {

  /** The reasons a client can be told (D2); a stream that ended because the client left or because of a failure ends without a frame. */
  private static final Set<CloseReason> ON_THE_WIRE = EnumSet.of(CloseReason.OVERFLOW, CloseReason.RESTART, CloseReason.TOKEN_EXPIRED, CloseReason.SHUTDOWN);
  private static final MediaType EVENT_STREAM = new MediaType("text", "event-stream", StandardCharsets.UTF_8);
  private static final int LOGGED_MESSAGE_MAX = 200;
  /** A servlet async timeout of zero or less means none: the stream ends by its own rules (token expiry, close, overflow), not by the container clock. */
  private static final long NEVER_TIMES_OUT = 0L;

  private static final Logger log = LoggerFactory.getLogger(StreamController.class);

  private final StreamHub hub;
  private final StreamLimits limits;

  StreamController(StreamHub hub, StreamLimits limits) {
    this.hub = hub;
    this.limits = limits;
  }

  @GetMapping(path = "/api/realtime/events/{eventId}/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
  ResponseEntity<ResponseBodyEmitter> stream(HttpMethod method, @PathVariable String eventId, @AuthenticationPrincipal Jwt jwt) throws IOException, ServletException {
    if (!HttpMethod.GET.equals(method)) {
      throw new HttpRequestMethodNotSupportedException(method.name(), List.of(HttpMethod.GET.name()));
    }
    UUID event = parse(eventId);
    if (jwt.getSubject() == null || jwt.getExpiresAt() == null) {
      throw new UnusableTokenException();
    }
    Subscription subscription = hub.subscribe(event, jwt.getSubject(), jwt.getExpiresAt());
    ResponseBodyEmitter emitter = new ResponseBodyEmitter(NEVER_TIMES_OUT);
    try {
      emitter.send(SseFrames.frame(new StreamEvent.Ready((int) Math.ceil(limits.heartbeat().toMillis() / 1000.0))));
      emitter.onCompletion(() -> subscription.close(CloseReason.CLIENT));
      emitter.onError(failure -> subscription.close(failure instanceof IOException ? CloseReason.CLIENT : CloseReason.ERROR));
      log.info("stream opened id={} event={} open={}", subscription.id(), event, hub.openCount());
      Thread.ofVirtual().name("stream-" + subscription.id()).start(() -> drain(subscription, emitter));
    } catch (IOException | RuntimeException e) {
      subscription.close(CloseReason.ERROR);
      throw e;
    }
    return ResponseEntity.ok().contentType(EVENT_STREAM).cacheControl(CacheControl.noStore()).header("X-Accel-Buffering", "no").body(emitter);
  }

  private void drain(Subscription subscription, ResponseBodyEmitter emitter) {
    CloseReason reason = CloseReason.ERROR;
    boolean endResponse = true;
    try {
      while (true) {
        StreamEvent event = subscription.next(limits.heartbeat()).orElseGet(StreamEvent.Ping::new);
        if (event instanceof StreamEvent.Resync resync) {
          if (ON_THE_WIRE.contains(resync.reason())) {
            emitter.send(SseFrames.frame(resync));
          }
          return;
        }
        emitter.send(SseFrames.frame(event));
      }
    } catch (IOException gone) {
      reason = CloseReason.CLIENT;
      endResponse = false;
    } catch (InterruptedException interrupted) {
      Thread.currentThread().interrupt();
    } catch (RuntimeException failure) {
      if (subscription.closedBy().isEmpty()) {
        log.error("stream failed id={} event={}: {}: {}", subscription.id(), subscription.eventId(), failure.getClass().getSimpleName(),
            LogText.oneLine(failure.getMessage(), LOGGED_MESSAGE_MAX));
      }
    } finally {
      subscription.close(reason);
      if (endResponse) {
        emitter.complete();
      }
    }
  }

  private static UUID parse(String text) {
    try {
      UUID id = UUID.fromString(text);
      if (id.toString().equalsIgnoreCase(text)) {
        return id;
      }
    } catch (IllegalArgumentException notAnId) {
      // falls through: the text is the caller's and is not repeated
    }
    throw new InvalidEventIdException();
  }
}
