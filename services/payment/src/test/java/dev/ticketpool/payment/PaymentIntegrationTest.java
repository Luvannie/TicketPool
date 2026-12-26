package dev.ticketpool.payment;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

/** Độ trễ test_slow ngắn (1 s) và scheduler tắt: test gọi PaymentCompleter.completeDue() tay để kiểm soát thời điểm. */
@SpringBootTest(properties = {
    "spring.datasource.hikari.maximum-pool-size=40",
    "payment.completer.enabled=false",
    "payment.slow-latency=PT1S"})
@Import(TestcontainersConfig.class)
abstract class PaymentIntegrationTest {

  @Autowired protected JdbcTemplate jdbc;

  @BeforeEach
  void cleanDatabase() {
    jdbc.execute("truncate table payment, outbox, processed_messages");
  }
}
