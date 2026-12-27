package dev.ticketpool.realtime;

import static org.assertj.core.api.Assertions.assertThat;

import dev.ticketpool.messaging.OutboxRelay;
import dev.ticketpool.messaging.OutboxWriter;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;

@SpringBootTest(properties = "spring.kafka.bootstrap-servers=localhost:1")
class NoDatabaseTest {

  @Autowired
  ApplicationContext context;

  @Test
  void contextStartsWithoutADataSourceAndWithoutTheOutbox() {
    assertThat(context.getBeanNamesForType(DataSource.class)).isEmpty();
    assertThat(context.getBeanNamesForType(OutboxWriter.class)).isEmpty();
    assertThat(context.getBeanNamesForType(OutboxRelay.class)).isEmpty();
  }
}
