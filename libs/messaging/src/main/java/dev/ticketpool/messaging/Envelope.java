package dev.ticketpool.messaging;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.annotation.JsonDeserialize;

/** Bao thư của mọi thông điệp Kafka (ADR 0006 mục 1). Là value của bản ghi, dạng JSON. traceId nhận mọi giá trị JSON (xem LenientTextDeserializer). */
public record Envelope(UUID messageId, String type, String key, Instant occurredAt,
    @JsonDeserialize(using = LenientTextDeserializer.class) String traceId, JsonNode payload) {}
