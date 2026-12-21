package dev.ticketpool.messaging;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Đọc và ghi envelope bằng Jackson 3. Bỏ qua trường lạ (ADR 0006 mục 1: thêm trường là tương thích). */
public final class EnvelopeCodec {

  private final JsonMapper mapper;

  public EnvelopeCodec() {
    this(JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build());
  }

  public EnvelopeCodec(JsonMapper mapper) {
    this.mapper = mapper;
  }

  public String write(Envelope envelope) {
    try {
      return mapper.writeValueAsString(envelope);
    } catch (JacksonException e) {
      throw new IllegalStateException("Cannot serialize envelope " + envelope.messageId(), e);
    }
  }

  public Envelope read(String json) {
    Envelope envelope;
    try {
      envelope = mapper.readValue(json, Envelope.class);
    } catch (JacksonException e) {
      throw new MalformedMessageException("Not a valid envelope", e);
    }
    if (envelope == null || envelope.messageId() == null || isBlank(envelope.type()) || isBlank(envelope.key())
        || envelope.payload() == null || envelope.payload().isNull()) {
      throw new MalformedMessageException("Envelope is missing messageId, type, key or payload");
    }
    return envelope;
  }

  public JsonNode toTree(Object payload) {
    return mapper.valueToTree(payload);
  }

  public <T> T payload(Envelope envelope, Class<T> type) {
    try {
      return mapper.treeToValue(envelope.payload(), type);
    } catch (JacksonException e) {
      throw new MalformedMessageException("Payload of " + envelope.type() + " does not match " + type.getSimpleName(), e);
    }
  }

  private static boolean isBlank(String s) {
    return s == null || s.isBlank();
  }
}
