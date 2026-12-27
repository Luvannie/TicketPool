package dev.ticketpool.realtime.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.realtime.app.SeatChange;
import dev.ticketpool.realtime.app.SeatStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FactMapperTest {

  private static final String EVENT_ID = "e0000000-0000-4000-8000-000000000001";
  private static final String MESSAGE_ID = "c0000000-0000-4000-8000-000000000001";

  private final EnvelopeCodec codec = new EnvelopeCodec();
  private final FactMapper mapper = new FactMapper();

  private Envelope envelope(String type, String payloadJson) {
    return codec.read("""
        {"type":"%s","payload":%s,"traceId":null,"messageId":"%s","occurredAt":"2026-12-27T07:53:56.493046977Z","key":"%s"}
        """.formatted(type, payloadJson, MESSAGE_ID, EVENT_ID));
  }

  private static String payload(String seatsJson, String eventIdJson, String versionJson, String extra) {
    return "{\"seats\":" + seatsJson + ",\"eventId\":" + eventIdJson + ",\"version\":" + versionJson + extra + "}";
  }

  private static String payload(String seatsJson) {
    return payload(seatsJson, "\"" + EVENT_ID + "\"", "5921", "");
  }

  private static SeatChange change(SeatStatus status, long version, String reason, String... seats) {
    return new SeatChange(UUID.fromString(EVENT_ID), status, List.of(seats), version, reason);
  }

  @Test
  void mapsSeatsHeldToHeldWithVersionAndNoReason() {
    assertThat(mapper.toChange(envelope("SeatsHeld", payload("[\"C:4:16\"]"))))
        .contains(change(SeatStatus.HELD, 5921, null, "C:4:16"));
  }

  @Test
  void mapsSeatsSoldToSold() {
    assertThat(mapper.toChange(envelope("SeatsSold", payload("[\"C:4:16\"]", "\"" + EVENT_ID + "\"", "5922", ""))))
        .contains(change(SeatStatus.SOLD, 5922, null, "C:4:16"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"RELEASED", "EXPIRED"})
  void mapsSeatsReleasedToAvailableAndKeepsReasonReleasedOrExpired(String reason) {
    String json = payload("[\"C:4:15\"]", "\"" + EVENT_ID + "\"", "6342", ",\"reason\":\"" + reason + "\"");

    assertThat(mapper.toChange(envelope("SeatsReleased", json))).contains(change(SeatStatus.AVAILABLE, 6342, reason, "C:4:15"));
  }

  @Test
  void aFactWithSeveralSeatsKeepsThemInOrder() {
    assertThat(mapper.toChange(envelope("SeatsHeld", payload("[\"A:1:2\",\"A:1:1\",\"B:2:7\"]"))))
        .contains(change(SeatStatus.HELD, 5921, null, "A:1:2", "A:1:1", "B:2:7"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"SeatsHoldFailed", "SeatsConfirmed", "HoldSeats", "seatsheld", "SeatsHeld ", "Other"})
  void ignoresUnknownTypeAndReturnsEmpty(String type) {
    assertThat(mapper.toChange(envelope(type, payload("[\"A:1:1\"]")))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "\"A:1:1\"", "{\"0\":\"A:1:1\"}", "7", "true"})
  void ignoresMissingOrNonArraySeats(String seatsJson) {
    assertThat(mapper.toChange(envelope("SeatsHeld", payload(seatsJson)))).isEmpty();
  }

  @Test
  void ignoresAPayloadWithoutSeats() {
    String json = "{\"eventId\":\"" + EVENT_ID + "\",\"version\":5921}";

    assertThat(mapper.toChange(envelope("SeatsHeld", json))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"[]", "[null]", "[7]", "[\"A:1:1\",{\"a\":1}]", "[[\"A:1:1\"]]", "[true]"})
  void ignoresAnEmptySeatListOrASeatThatIsNotText(String seatsJson) {
    assertThat(mapper.toChange(envelope("SeatsHeld", payload(seatsJson)))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "\"\"", "\"not-a-uuid\"", "\"1-1-1-1-1\"", "\"e0000000-0000-4000-8000-00000000000\"",
      "\"e0000000-0000-4000-8000-0000000000012\"", "\"E0000000-0000-4000-8000-000000000001\"", "7", "[\"e0000000-0000-4000-8000-000000000001\"]"})
  void ignoresNonUuidEventId(String eventIdJson) {
    assertThat(mapper.toChange(envelope("SeatsHeld", payload("[\"A:1:1\"]", eventIdJson, "5921", "")))).isEmpty();
  }

  @Test
  void ignoresAPayloadWithoutEventId() {
    String json = "{\"seats\":[\"A:1:1\"],\"version\":5921}";

    assertThat(mapper.toChange(envelope("SeatsHeld", json))).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"null", "\"5921\"", "5921.5", "5921.0", "true", "[1]", "99999999999999999999"})
  void ignoresAVersionThatIsNotAnIntegerLiteral(String versionJson) {
    assertThat(mapper.toChange(envelope("SeatsHeld", payload("[\"A:1:1\"]", "\"" + EVENT_ID + "\"", versionJson, "")))).isEmpty();
  }

  @Test
  void ignoresAPayloadWithoutVersion() {
    String json = "{\"seats\":[\"A:1:1\"],\"eventId\":\"" + EVENT_ID + "\"}";

    assertThat(mapper.toChange(envelope("SeatsHeld", json))).isEmpty();
  }

  @Test
  void ignoresMoreThan100SeatsOrASeatKeyLongerThan100() {
    String hundredAndOne = IntStream.range(0, 101).mapToObj(i -> "\"S:1:" + i + "\"").toList().toString();
    String longKey = "[\"" + "k".repeat(101) + "\"]";

    assertThat(mapper.toChange(envelope("SeatsHeld", payload(hundredAndOne)))).isEmpty();
    assertThat(mapper.toChange(envelope("SeatsHeld", payload(longKey)))).isEmpty();
  }

  @Test
  void acceptsExactly100SeatsAndAKeyOfExactly100Characters() {
    String hundred = IntStream.range(0, 100).mapToObj(i -> "\"S:1:" + i + "\"").toList().toString();
    String boundaryKey = "[\"" + "k".repeat(100) + "\"]";

    assertThat(mapper.toChange(envelope("SeatsHeld", payload(hundred)))).hasValueSatisfying(c -> assertThat(c.seats()).hasSize(100));
    assertThat(mapper.toChange(envelope("SeatsHeld", payload(boundaryKey)))).hasValueSatisfying(c -> assertThat(c.seats().getFirst()).hasSize(100));
  }

  @Test
  void neverThrowsOnANullPayload() {
    UUID id = UUID.fromString(MESSAGE_ID);
    Instant at = Instant.parse("2026-12-27T07:53:56Z");

    assertThat(mapper.toChange(null)).isEmpty();
    assertThat(mapper.toChange(new Envelope(id, "SeatsHeld", EVENT_ID, at, null, null))).isEmpty();
    assertThat(mapper.toChange(new Envelope(id, null, EVENT_ID, at, null, codec.toTree(Map.of())))).isEmpty();
    assertThat(mapper.toChange(envelope("SeatsHeld", "[]"))).isEmpty();
    assertThat(mapper.toChange(envelope("SeatsHeld", "\"text\""))).isEmpty();
    assertThat(mapper.toChange(envelope("SeatsHeld", "5"))).isEmpty();
    assertThat(mapper.toChange(envelope("SeatsHeld", "{}"))).isEmpty();
  }

  @Test
  void unknownExtraFieldsAreIgnored() {
    Envelope env = codec.read("""
        {"type":"SeatsHeld","extra":1,"payload":{"seats":["C:4:16"],"eventId":"%s","version":5921,"future":{"a":[1]}},
         "traceId":null,"messageId":"%s","occurredAt":"2026-12-27T07:53:56Z","key":"%s"}
        """.formatted(EVENT_ID, MESSAGE_ID, EVENT_ID));

    assertThat(mapper.toChange(env)).contains(change(SeatStatus.HELD, 5921, null, "C:4:16"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"", ",\"reason\":null", ",\"reason\":\"CANCELLED\"", ",\"reason\":7", ",\"reason\":\"released\""})
  void aReleaseWithoutAKnownReasonStillBecomesAvailableWithNoReason(String reasonJson) {
    String json = payload("[\"C:4:15\"]", "\"" + EVENT_ID + "\"", "6342", reasonJson);

    assertThat(mapper.toChange(envelope("SeatsReleased", json))).contains(change(SeatStatus.AVAILABLE, 6342, null, "C:4:15"));
  }

  @Test
  void aStrayReasonOnAHeldOrSoldFactIsDropped() {
    String json = payload("[\"C:4:16\"]", "\"" + EVENT_ID + "\"", "5921", ",\"reason\":\"RELEASED\"");

    assertThat(mapper.toChange(envelope("SeatsHeld", json))).contains(change(SeatStatus.HELD, 5921, null, "C:4:16"));
    assertThat(mapper.toChange(envelope("SeatsSold", json))).contains(change(SeatStatus.SOLD, 5921, null, "C:4:16"));
  }
}
