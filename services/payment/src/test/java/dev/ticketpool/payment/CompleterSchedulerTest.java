package dev.ticketpool.payment;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import dev.ticketpool.payment.app.ChargeRequest;
import dev.ticketpool.payment.app.PaymentService;
import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Scheduler BẬT (context riêng): không ai gọi completeDue(), @Scheduled phải tự hoàn tất dòng đến hạn. */
@SpringBootTest(properties = {"payment.slow-latency=PT1S", "payment.completer.interval=PT0.1S"})
@Import(TestcontainersConfig.class)
class CompleterSchedulerTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired PaymentService service;

  @BeforeEach
  void cleanDatabase() {
    jdbc.execute("truncate table payment, outbox, processed_messages");
  }

  @Test
  void theScheduledCompleterRepliesToASlowChargeByItself() throws Exception {
    UUID id = UUID.randomUUID();
    service.charge(new ChargeRequest(id, 2500L, "USD", "test_slow", null));

    await().atMost(Duration.ofSeconds(20)).until(() ->
        jdbc.queryForObject("select count(*) from outbox where type = 'PaymentSucceeded' and message_key = ?", Integer.class, id.toString()) == 1);

    Thread.sleep(1_000);
    assertThat(jdbc.queryForObject("select count(*) from outbox where message_key = ?", Integer.class, id.toString())).isEqualTo(1);
    assertThat(jdbc.queryForObject("select status from payment where booking_id = ?::uuid", String.class, id)).isEqualTo("CHARGED");
  }
}
