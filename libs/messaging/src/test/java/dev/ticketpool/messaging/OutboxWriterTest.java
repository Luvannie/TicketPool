package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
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
