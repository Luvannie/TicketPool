package dev.ticketpool.realtime.messaging;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Facts as seat-inventory writes them: an envelope whose key is the event id and whose payload has eventId, seats, version and, for a release, reason. */
public final class FactJson {

  private static final EnvelopeCodec CODEC = new EnvelopeCodec();

  private FactJson() {}

  public static String fact(String type, UUID eventId, List<String> seats, long version, String reason) {
    Map<String, Object> payload = new LinkedHashMap<>();
    payload.put("eventId", eventId.toString());
    payload.put("seats", seats);
    payload.put("version", version);
    if (reason != null) {
      payload.put("reason", reason);
    }
    return CODEC.write(new Envelope(UUID.randomUUID(), type, eventId.toString(), Instant.now(), null, CODEC.toTree(payload)));
  }
}
