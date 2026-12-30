package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** V2 must match the inbox table of libs/messaging. notification has no outbox, so only processed_messages is compared. */
class MessagingSchemaDriftTest extends NotificationIntegrationTest {

  private List<Map<String, Object>> inboxColumns(String schema) {
    return jdbc.queryForList("""
        select column_name, data_type, is_nullable, character_maximum_length
        from information_schema.columns where table_schema = ? and table_name = 'processed_messages' order by ordinal_position
        """, schema);
  }

  @Test
  void theInboxTableMatchesTheLibraryAndThereIsNoOutbox() throws IOException {
    String ddl;
    try (var in = getClass().getResourceAsStream("/dev/ticketpool/messaging/schema.sql")) {
      ddl = new String(in.readAllBytes());
    }
    jdbc.execute("drop schema if exists libref cascade");
    jdbc.execute("create schema libref");
    tx.executeWithoutResult(status -> {
      jdbc.execute("set local search_path to libref");
      jdbc.execute(ddl);
    });

    assertThat(inboxColumns("libref")).isNotEmpty();
    assertThat(inboxColumns("public")).isEqualTo(inboxColumns("libref"));
    assertThat(jdbc.queryForObject("select to_regclass('public.outbox') is null", Boolean.class)).isTrue();
    jdbc.execute("drop schema libref cascade");
  }
}
