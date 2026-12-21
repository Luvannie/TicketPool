package dev.ticketpool.messaging;

import java.time.Instant;
import java.util.UUID;
import tools.jackson.databind.JsonNode;

/** Bao thư của mọi thông điệp Kafka (ADR 0006 mục 1). Là value của bản ghi, dạng JSON. */
public record Envelope(UUID messageId, String type, String key, Instant occurredAt, String traceId, JsonNode payload) {}
