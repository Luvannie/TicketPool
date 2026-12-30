package dev.ticketpool.notification;

import dev.ticketpool.notification.app.ConfirmedBooking;
import dev.ticketpool.notification.app.EmailAddress;
import dev.ticketpool.notification.app.Ticket;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Job and listener are OFF: a cached context would otherwise take rows, or records of the shared group, from another test. */
@SpringBootTest(properties = {"notification.delivery.enabled=false", "spring.kafka.listener.auto-startup=false"})
@Import(TestcontainersConfig.class)
public abstract class NotificationIntegrationTest {

  @Autowired protected JdbcTemplate jdbc;
  @Autowired protected PlatformTransactionManager tm;
  protected TransactionTemplate tx;

  @BeforeEach
  void cleanDatabase() {
    tx = new TransactionTemplate(tm);
    jdbc.execute("truncate table notification, processed_messages");
  }

  protected static ConfirmedBooking booking(UUID bookingId, String email) {
    return new ConfirmedBooking(new Ticket(bookingId, UUID.randomUUID(), List.of("A:1:1", "A:1:2")), "alice",
        Optional.ofNullable(email).map(EmailAddress::new));
  }

  protected String column(UUID bookingId, String expression) {
    return jdbc.queryForObject("select (" + expression + ")::text from notification where booking_id = ?", String.class, bookingId);
  }
}
