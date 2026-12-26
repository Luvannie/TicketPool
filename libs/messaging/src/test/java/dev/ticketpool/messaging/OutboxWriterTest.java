package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OutboxWriterTest {

  private final EnvelopeCodec codec = new EnvelopeCodec();
  private final OutboxWriter writer = new OutboxWriter(TestInfra.JDBC, codec, Clock.systemUTC());

  @BeforeEach
  void clean() {
    TestInfra.resetTables();
  }

  private int outboxRows() {
    return TestInfra.JDBC.sql("select count(*) from outbox").query(Integer.class).single();
  }

  @Test
  void committedWriteStoresTheFullEnvelope() {
    UUID id = TestInfra.TX.execute(s -> writer.write("topic-a", "SeatsHeld", "b-1", Map.of("n", 1), "trace-1"));

    String json = TestInfra.JDBC.sql("select envelope::text from outbox where message_id = :id").param("id", id)
        .query(String.class).single();
    Envelope env = codec.read(json);
    assertThat(env.messageId()).isEqualTo(id);
    assertThat(env.type()).isEqualTo("SeatsHeld");
    assertThat(env.key()).isEqualTo("b-1");
    assertThat(env.traceId()).isEqualTo("trace-1");
    assertThat(env.payload().get("n").asInt()).isEqualTo(1);
    assertThat(TestInfra.JDBC.sql("select topic from outbox").query(String.class).single()).isEqualTo("topic-a");
    assertThat(TestInfra.JDBC.sql("select sent_at is null from outbox").query(Boolean.class).single()).isTrue();
  }

  private UUID write(String traceId) {
    return TestInfra.TX.execute(s -> writer.write("topic-a", "Evt", "b-1", Map.of("n", 1), traceId));
  }

  private String storedTraceId(UUID id) {
    return TestInfra.JDBC.sql("select envelope->>'traceId' from outbox where message_id = :id").param("id", id)
        .query(String.class).single();
  }

  @Test
  void aHugeTraceIdIsCutToExactlyOneHundredCharacters() {
    UUID id = write("t".repeat(2_000_000));

    assertThat(storedTraceId(id)).isEqualTo("t".repeat(100));
  }

  @Test
  void aTraceIdOfAtMostOneHundredCharactersIsStoredUnchangedAndNullStaysNull() {
    String uuid = UUID.randomUUID().toString();
    String exactlyOneHundred = "x".repeat(100);

    assertThat(storedTraceId(write(uuid))).isEqualTo(uuid);
    assertThat(storedTraceId(write(exactlyOneHundred))).isEqualTo(exactlyOneHundred);
    assertThat(TestInfra.JDBC.sql("select jsonb_typeof(envelope->'traceId') from outbox where message_id = :id")
        .param("id", write(null)).query(String.class).single()).isEqualTo("null");
  }

  @Test
  void aCutThroughASurrogatePairDropsTheWholePairInsteadOfStoringABrokenCharacter() {
    UUID id = write("a".repeat(99) + "\uD83D\uDE00" + "b".repeat(50));

    assertThat(storedTraceId(id)).isEqualTo("a".repeat(99));
  }

  @Test
  void aHugeTraceIdDoesNotMakeARowTheRelayCanNeverSendOrBlockTheNextOne() {
    String topic = TestInfra.newTopic(1);
    TestInfra.TX.executeWithoutResult(s -> writer.write(topic, "Reply", "b-1", Map.of("n", 1), "t".repeat(2_000_000)));
    TestInfra.TX.executeWithoutResult(s -> writer.write(topic, "Reply", "b-2", Map.of("n", 2), "trace-2"));
    OutboxRelay relay = new OutboxRelay(TestInfra.JDBC, TestInfra.TX,
        new KafkaOutboxPublisher(TestInfra.newTemplate(), Duration.ofSeconds(5)), 100);

    int sent = relay.relayOnce() + relay.relayOnce() + relay.relayOnce();

    assertThat(sent).isEqualTo(2);
    assertThat(outboxRows()).isEqualTo(2);
    assertThat(TestInfra.JDBC.sql("select count(*) from outbox where sent_at is null").query(Integer.class).single()).isZero();
    assertThat(TestInfra.consume(topic, 2, Duration.ZERO)).hasSize(2);
  }

  @Test
  void rolledBackTransactionLeavesNoMessage() {
    assertThatThrownBy(() -> TestInfra.TX.executeWithoutResult(s -> {
      writer.write("topic-a", "SeatsHeld", "b-1", Map.of("n", 1), null);
      throw new IllegalStateException("business step failed after the write");
    })).isInstanceOf(IllegalStateException.class);

    assertThat(outboxRows()).isZero();
  }

  @Test
  void writeOutsideATransactionIsRefused() {
    assertThatThrownBy(() -> writer.write("topic-a", "SeatsHeld", "b-1", Map.of(), null))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("transaction");
    assertThat(outboxRows()).isZero();
  }
}
