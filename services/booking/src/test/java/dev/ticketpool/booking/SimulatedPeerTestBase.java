package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import dev.ticketpool.booking.app.DeadlineService;
import dev.ticketpool.booking.app.SagaRunner;
import dev.ticketpool.messaging.KafkaTestSupport;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.json.JsonMapper;

/**
 * Chỗ chung của các test SIMULATED: Boot thật, Postgres và Kafka thật, nhưng seat-inventory và payment là PeerSimulator (GIẢ). Dùng chung
 * context với các test REST (không thêm thuộc tính hay chú thích); đồng hồ do test điều khiển (deadline_at đặt bằng SQL rồi runOnce()),
 * không chờ hạn thật. Thứ tự lệnh khẳng định theo id của dòng outbox, không theo thứ tự đến của hai topic.
 */
abstract class SimulatedPeerTestBase extends BookingRestTest {

  protected static final String HELD = "\"expiresAt\":\"2099-01-01T00:00:00Z\"";

  @Autowired protected DeadlineService deadlines;

  protected PeerSimulator peers;
  private final Logger runnerLog = (Logger) LoggerFactory.getLogger(SagaRunner.class);
  protected final ListAppender<ILoggingEvent> logged = new ListAppender<>();

  @BeforeEach
  void startThePeers() {
    peers = new PeerSimulator();
    logged.start();
    runnerLog.addAppender(logged);
  }

  @AfterEach
  void stopThePeers() {
    runnerLog.detachAppender(logged);
    peers.close();
  }

  /** POST thật qua REST, rồi cho peer trả lời booking này. */
  protected UUID book(String idempotencyKey) throws Exception {
    UUID id = UUID.fromString(json(create("alice", idempotencyKey, body("A:1:1", "A:1:2")).andExpect(status().isAccepted()).andReturn()).get("id").asString());
    peers.watch(id);
    return id;
  }

  protected void awaitState(UUID id, String state) {
    await().atMost(Duration.ofSeconds(30)).pollInterval(Duration.ofMillis(100))
        .alias("booking " + id + " reaches " + state)
        .until(() -> state.equals(jdbc.queryForObject("select state from booking where id = ?", String.class, id)));
  }

  protected void forceDue(UUID id) {
    jdbc.update("update booking set deadline_at = now() - interval '1 second' where id = ?", id);
  }

  /** topic/type của mọi dòng outbox của booking, theo thứ tự ghi. */
  protected List<String> sent(UUID id) {
    return jdbc.queryForList("select topic || '/' || type from outbox where message_key = ? order by id", String.class, id.toString());
  }

  protected int sentCount(UUID id, String type) {
    return jdbc.queryForObject("select count(*) from outbox where message_key = ? and type = ?", Integer.class, id.toString(), type);
  }

  protected int distinctMessageIds(UUID id, String type) {
    return jdbc.queryForObject("select count(distinct message_id) from outbox where message_key = ? and type = ?", Integer.class, id.toString(), type);
  }

  /** Kiểu của các sự kiện booking.events trên broker THẬT cho booking này (chờ yên ba giây để bắt bản thừa). */
  protected List<String> eventTypesOnTheBroker(UUID id, int atLeast) {
    JsonMapper mapper = JsonMapper.builder().build();
    return KafkaTestSupport.consumeKey("booking.events", id.toString(), atLeast, Duration.ofSeconds(3)).stream()
        .map(r -> mapper.readTree(r.value()).get("type").asString()).toList();
  }

  protected List<String> errorsAbout(UUID id) {
    return logged.list.stream().filter(e -> e.getLevel().isGreaterOrEqual(Level.ERROR)).map(ILoggingEvent::getFormattedMessage)
        .filter(m -> m.contains(id.toString())).toList();
  }

  protected void assertNothingMoreIsSent(UUID id, String type, int expected) {
    await().during(Duration.ofSeconds(2)).atMost(Duration.ofSeconds(10)).untilAsserted(() -> {
      assertThat(sentCount(id, type)).as("%s rows in the outbox", type).isEqualTo(expected);
      assertThat(peers.commands(id, type)).as("%s seen by the peer", type).hasSize(expected);
    });
  }
}
