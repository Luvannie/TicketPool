package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.test.annotation.DirtiesContext;

/**
 * Job BẬT (context riêng, đóng sau lớp để không sống tiếp trong cache và quét dòng của test khác): không ai gọi runOnce(), @Scheduled phải
 * tự đưa một booking PENDING đã quá hạn sang FAILED(HOLD_TIMEOUT).
 */
@SpringBootTest(properties = {"booking.deadline.enabled=true", "booking.deadline.interval=PT0.2S"})
@DirtiesContext
class DeadlineSchedulerWiringTest extends BookingIntegrationTest {

  @Autowired ApplicationContext context;

  @Test
  void theScheduledJobFailsAnOverdueHoldByItself() {
    assertThat(context.containsBean("deadlineScheduler")).isTrue();
    UUID id = seed(new Seed().state("PENDING").deadline("now() - interval '1 second'"));

    await().atMost(Duration.ofSeconds(20)).until(() -> "FAILED".equals(jdbc.queryForObject("select state from booking where id = ?", String.class, id)));

    assertThat(jdbc.queryForObject("select failure_code from booking where id = ?", String.class, id)).isEqualTo("HOLD_TIMEOUT");
    assertThat(jdbc.queryForObject("select count(*) from outbox where message_key = ? and type = 'ReleaseSeats'", Integer.class, id.toString()))
        .as("released once, not once per sweep").isEqualTo(1);
  }
}
