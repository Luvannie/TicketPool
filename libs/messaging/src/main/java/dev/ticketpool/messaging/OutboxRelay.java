package dev.ticketpool.messaging;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Đúng MỘT relay hoạt động mỗi service: mỗi lô là một transaction mở đầu bằng advisory lock mức transaction.
 * Gửi tuần tự theo id, chờ ack từng bản ghi, đánh dấu đã gửi những bản ghi được ack trước lỗi đầu tiên.
 */
public class OutboxRelay {

  /** Hằng số khóa advisory; mỗi service có database riêng nên cùng giá trị không va nhau. */
  public static final long LOCK_KEY = 7_411_001L;

  private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

  private record Row(long id, String topic, String key, String envelope) {}

  private final JdbcClient jdbc;
  private final TransactionTemplate tx;
  private final OutboxPublisher publisher;
  private final int batchSize;

  public OutboxRelay(JdbcClient jdbc, TransactionTemplate tx, OutboxPublisher publisher, int batchSize) {
    this.jdbc = jdbc;
    this.tx = tx;
    this.publisher = publisher;
    this.batchSize = batchSize;
  }

  /** Số bản ghi đã gửi và đánh dấu trong nhịp này; 0 nếu không có gì hoặc relay khác đang giữ khóa. */
  public int relayOnce() {
    Integer sent = tx.execute(status -> {
      boolean locked = jdbc.sql("select pg_try_advisory_xact_lock(:key)").param("key", LOCK_KEY)
          .query(Boolean.class).single();
      if (!locked) {
        return 0;
      }
      List<Row> rows = jdbc.sql("""
          select id, topic, message_key, envelope::text as envelope
          from outbox where sent_at is null order by id limit :batch
          """)
          .param("batch", batchSize)
          .query((rs, i) -> new Row(rs.getLong("id"), rs.getString("topic"), rs.getString("message_key"), rs.getString("envelope")))
          .list();
      List<Long> acked = new ArrayList<>();
      for (Row row : rows) {
        try {
          publisher.publish(row.topic(), row.key(), row.envelope());
          acked.add(row.id());
        } catch (RuntimeException e) {
          log.warn("Outbox publish failed at id {} ({}); stopping this batch", row.id(), e.getMessage());
          break;
        }
      }
      if (!acked.isEmpty()) {
        jdbc.sql("update outbox set sent_at = now() where id in (:ids)").param("ids", acked).update();
      }
      return acked.size();
    });
    return sent == null ? 0 : sent;
  }
}
