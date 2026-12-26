package dev.ticketpool.messaging;

import java.time.Clock;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Ghi thông điệp vào bảng outbox trong CÙNG transaction với thay đổi nghiệp vụ của bên gọi. */
public class OutboxWriter {

  /** traceId chỉ để đối chiếu log; độ dài tối đa của nó trong mọi envelope gửi đi (một traceId khổng lồ sao từ lệnh sẽ tạo dòng outbox không bao giờ gửi được). */
  public static final int TRACE_ID_MAX_CHARS = 100;

  private final JdbcClient jdbc;
  private final EnvelopeCodec codec;
  private final Clock clock;

  public OutboxWriter(JdbcClient jdbc, EnvelopeCodec codec, Clock clock) {
    this.jdbc = jdbc;
    this.codec = codec;
    this.clock = clock;
  }

  /** Trả messageId. Ném IllegalStateException nếu không có transaction đang chạy. */
  public UUID write(String topic, String type, String key, Object payload, String traceId) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("OutboxWriter.write must run inside the caller's transaction");
    }
    Envelope envelope = new Envelope(UUID.randomUUID(), type, key, clock.instant(),
        Text.truncate(traceId, TRACE_ID_MAX_CHARS), codec.toTree(payload));
    jdbc.sql("""
        insert into outbox (message_id, topic, message_key, type, envelope)
        values (:messageId, :topic, :key, :type, cast(:envelope as jsonb))
        """)
        .param("messageId", envelope.messageId())
        .param("topic", topic)
        .param("key", key)
        .param("type", type)
        .param("envelope", codec.write(envelope))
        .update();
    return envelope.messageId();
  }
}
