package dev.ticketpool.inventory;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.beans.factory.annotation.Autowired;

/** Migration của service phải khớp DDL tham chiếu trong libs/messaging (cột, kiểu, nullable). */
class MessagingSchemaDriftTest extends InventoryIntegrationTest {

  @Autowired PlatformTransactionManager tm;

  private List<Map<String, Object>> columns(String schema) {
    return jdbc.queryForList("""
        select table_name, column_name, data_type, is_nullable, is_identity
        from information_schema.columns
        where table_schema = ? and table_name in ('outbox', 'processed_messages')
        order by table_name, ordinal_position
        """, schema);
  }

  @Test
  void serviceMigrationMatchesTheLibraryReferenceDdl() throws IOException {
    String ddl;
    try (var in = getClass().getResourceAsStream("/dev/ticketpool/messaging/schema.sql")) {
      ddl = new String(in.readAllBytes());
    }
    jdbc.execute("drop schema if exists libref cascade");
    jdbc.execute("create schema libref");
    new TransactionTemplate(tm).executeWithoutResult(status -> {
      jdbc.execute("set local search_path to libref");
      jdbc.execute(ddl);
    });

    assertThat(columns("libref")).isNotEmpty();
    assertThat(columns("public")).isEqualTo(columns("libref"));
    jdbc.execute("drop schema libref cascade");
  }
}
