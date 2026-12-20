package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EnvelopeCodecTest {

  private final EnvelopeCodec codec = new EnvelopeCodec();

  record Sample(String name, int count) {}

  @Test
  void roundTripKeepsEveryField() {
    UUID id = UUID.randomUUID();
    Envelope in = new Envelope(id, "HoldSeats", "b-1", Instant.parse("2026-12-20T10:00:00Z"), "abc", codec.toTree(new Sample("x", 2)));

    String json = codec.write(in);
    Envelope out = codec.read(json);

    assertThat(out.messageId()).isEqualTo(id);
    assertThat(out.type()).isEqualTo("HoldSeats");
    assertThat(out.key()).isEqualTo("b-1");
    assertThat(out.occurredAt()).isEqualTo(Instant.parse("2026-12-20T10:00:00Z"));
    assertThat(out.traceId()).isEqualTo("abc");
    assertThat(codec.payload(out, Sample.class)).isEqualTo(new Sample("x", 2));
    assertThat(json).contains("\"occurredAt\":\"2026-12-20T10:00:00Z\"");
  }

  @Test
  void unknownEnvelopeAndPayloadFieldsAreIgnored() {
    String json = """
        {"messageId":"%s","type":"T","key":"k","occurredAt":"2026-12-20T10:00:00Z","traceId":null,"extra":1,
         "payload":{"name":"x","count":3,"future":true}}
        """.formatted(UUID.randomUUID());

    Envelope env = codec.read(json);

    assertThat(codec.payload(env, Sample.class)).isEqualTo(new Sample("x", 3));
  }

  @Test
  void malformedInputIsReportedAsMalformedMessage() {
    assertThatThrownBy(() -> codec.read("not json")).isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> codec.read("{\"type\":\"T\"}")).isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> codec.read("{\"messageId\":\"" + UUID.randomUUID() + "\",\"type\":\"T\",\"key\":\"k\"}"))
        .isInstanceOf(MalformedMessageException.class);
  }

  @Test
  void payloadOfTheWrongShapeIsMalformed() {
    Envelope env = new Envelope(UUID.randomUUID(), "T", "k", Instant.now(), null, codec.toTree(Map.of("count", "not-a-number")));

    assertThatThrownBy(() -> codec.payload(env, Sample.class)).isInstanceOf(MalformedMessageException.class);
  }
}
