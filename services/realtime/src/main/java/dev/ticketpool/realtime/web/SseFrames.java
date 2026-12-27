package dev.ticketpool.realtime.web;

import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.SeatStatus;
import dev.ticketpool.realtime.app.StreamEvent;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

final class SseFrames {

  private static final JsonMapper MAPPER = JsonMapper.builder().build();

  private SseFrames() {}

  static String frame(StreamEvent event) {
    return switch (event) {
      case StreamEvent.Ready ready -> frame("ready", MAPPER.createObjectNode().put("heartbeatSeconds", ready.heartbeatSeconds()));
      case StreamEvent.Seats seats -> frame("seats", seatsData(seats.change()));
      case StreamEvent.Ping ping -> frame("ping", MAPPER.createObjectNode());
      case StreamEvent.Resync resync -> frame("resync", MAPPER.createObjectNode().put("reason", resync.reason().name()));
    };
  }

  private static ObjectNode seatsData(SeatChange change) {
    ObjectNode data = MAPPER.createObjectNode();
    data.put("eventId", change.eventId().toString());
    data.put("status", change.status().name());
    ArrayNode seats = data.putArray("seats");
    change.seats().forEach(seats::add);
    data.put("version", change.version());
    if (change.status() == SeatStatus.AVAILABLE && change.reason() != null) {
      data.put("reason", change.reason());
    }
    return data;
  }

  private static String frame(String name, ObjectNode data) {
    return "event: " + name + "\ndata: " + MAPPER.writeValueAsString(data) + "\n\n";
  }
}
