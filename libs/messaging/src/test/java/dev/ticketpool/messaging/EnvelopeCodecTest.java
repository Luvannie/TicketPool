package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class EnvelopeCodecTest {

  private final EnvelopeCodec codec = new EnvelopeCodec();

  record Sample(String name, int count) {}

  record Money(Long amountMinor) {}

  private Envelope envelopeWith(String payloadJson) {
    return codec.read("""
        {"messageId":"%s","type":"T","key":"k","occurredAt":"2026-12-20T10:00:00Z","traceId":null,"payload":%s}
        """.formatted(UUID.randomUUID(), payloadJson));
  }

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

  private Envelope envelopeWithTrace(String traceJson) {
    return codec.read("""
        {"messageId":"%s","type":"T","key":"k","occurredAt":"2026-12-20T10:00:00Z","traceId":%s,"payload":{"n":1}}
        """.formatted(UUID.randomUUID(), traceJson));
  }

  /** traceId chỉ để đối chiếu log: sai kiểu không được làm hỏng cả lệnh (từng là MalformedMessageException cho object và mảng, ở mọi service). */
  @ParameterizedTest
  @CsvSource(delimiter = '|', nullValues = "NULL", value = {
      "\"abc\"|abc", "{\"a\":1}|{\"a\":1}", "[1,2]|[1,2]", "[]|[]", "5|5", "1.5|1.5", "true|true", "null|NULL"})
  void aTraceIdOfAnyJsonTypeIsReadAsText(String json, String expected) {
    assertThat(envelopeWithTrace(json).traceId()).isEqualTo(expected);
  }

  @Test
  void aTraceIdThatIsAbsentIsNullAndAHugeObjectIsCutToOneHundredCharacters() {
    Envelope absent = codec.read("{\"messageId\":\"" + UUID.randomUUID() + "\",\"type\":\"T\",\"key\":\"k\",\"payload\":{\"n\":1}}");

    assertThat(absent.traceId()).isNull();
    assertThat(envelopeWithTrace("{\"a\":\"" + "x".repeat(10_000) + "\"}").traceId()).hasSize(100).startsWith("{\"a\":\"xxx");
  }

  @Test
  void malformedInputIsReportedAsMalformedMessage() {
    assertThatThrownBy(() -> codec.read("not json")).isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> codec.read("{\"type\":\"T\"}")).isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> codec.read("{\"messageId\":\"" + UUID.randomUUID() + "\",\"type\":\"T\",\"key\":\"k\"}"))
        .isInstanceOf(MalformedMessageException.class);
  }

  /** Số nguyên không bị làm tròn hay đọc từ chuỗi: 10.5 từng thành 10, "100" thành 100, 1e3 thành 1000 (ADR 0006 mục 1: tiền là số nguyên ở đơn vị nhỏ nhất). */
  @ParameterizedTest
  @ValueSource(strings = {"10.5", "100.99", "\"100\"", "1e3", "10.0", "true", "[1]", "{\"a\":1}", "1e19", "9223372036854775808"})
  void anIntegerFieldRejectsAnythingThatIsNotAnIntegerLiteral(String json) {
    Envelope money = envelopeWith("{\"amountMinor\":" + json + "}");
    Envelope count = envelopeWith("{\"name\":\"x\",\"count\":" + json + "}");

    assertThatThrownBy(() -> codec.payload(money, Money.class)).isInstanceOf(MalformedMessageException.class);
    assertThatThrownBy(() -> codec.payload(count, Sample.class)).isInstanceOf(MalformedMessageException.class);
  }

  @ParameterizedTest
  @ValueSource(strings = {"2500", "0", "-5", "9223372036854775807"})
  void anIntegerFieldStillAcceptsIntegerLiterals(String json) {
    assertThat(codec.payload(envelopeWith("{\"amountMinor\":" + json + "}"), Money.class).amountMinor()).isEqualTo(Long.parseLong(json));
  }

  @Test
  void anAbsentOrNullIntegerFieldIsStillNullAndTextFieldsKeepTheirScalarCoercion() {
    assertThat(codec.payload(envelopeWith("{}"), Money.class).amountMinor()).isNull();
    assertThat(codec.payload(envelopeWith("{\"amountMinor\":null}"), Money.class).amountMinor()).isNull();
    assertThat(codec.payload(envelopeWith("{\"name\":5,\"count\":1}"), Sample.class)).isEqualTo(new Sample("5", 1));
  }

  @Test
  void payloadOfTheWrongShapeIsMalformed() {
    Envelope env = new Envelope(UUID.randomUUID(), "T", "k", Instant.now(), null, codec.toTree(Map.of("count", "not-a-number")));

    assertThatThrownBy(() -> codec.payload(env, Sample.class)).isInstanceOf(MalformedMessageException.class);
  }
}
