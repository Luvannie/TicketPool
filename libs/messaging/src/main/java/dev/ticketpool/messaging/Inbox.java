package dev.ticketpool.messaging;

import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Khử trùng phía consumer: ghi messageId trong CÙNG transaction với xử lý (bảng processed_messages). */
public class Inbox {

  private final JdbcClient jdbc;

  public Inbox(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** true nếu đây là lần giao đầu tiên (đã ghi nhận); false nếu đã xử lý trước đó. */
  public boolean firstDelivery(UUID messageId, String consumer) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("Inbox.firstDelivery must run inside the handler's transaction");
    }
    int inserted = jdbc.sql("""
        insert into processed_messages (message_id, consumer) values (:messageId, :consumer)
        on conflict do nothing
        """)
        .param("messageId", messageId)
        .param("consumer", consumer)
        .update();
    return inserted == 1;
  }
}
