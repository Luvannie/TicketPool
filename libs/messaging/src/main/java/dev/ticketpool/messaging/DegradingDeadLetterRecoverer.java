package dev.ticketpool.messaging;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.errors.RecordTooLargeException;
import org.apache.kafka.common.header.Header;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaOperations;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.ListenerExecutionFailedException;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.kafka.support.SendResult;
import tools.jackson.databind.json.JsonMapper;

/**
 * Đẩy bản ghi lỗi sang &lt;topic&gt;.DLT. Bản ghi gốc cộng header exception (stack trace cỡ 9 KB) có thể vượt
 * max.request.size dù broker đã nhận bản gốc; khi đó, và chỉ khi đó, đẩy bản thu gọn (cùng key, giá trị nhỏ, header nhỏ,
 * không stack trace) để partition đi tiếp thay vì bị giao lại mãi. Mọi lỗi đẩy khác, và lỗi của chính bản thu gọn,
 * vẫn ném ra để bản ghi được thử lại: sự cố broker thật không bị nuốt.
 * Mỗi bản ghi đã vào DLT (bản đầy đủ hoặc thu gọn) để lại đúng một dòng WARN, ghi sau khi đẩy thành công: toạ độ, khóa,
 * loại và thông báo của exception, không bao giờ giá trị. Không có dòng này thì lệnh mất đi trong im lặng.
 */
final class DegradingDeadLetterRecoverer extends DeadLetterPublishingRecoverer {

  static final int KEY_MAX_CHARS = 100;
  static final int VALUE_PREFIX_CHARS = 500;
  static final int EXCEPTION_MESSAGE_MAX_CHARS = 200;
  static final int HEADER_MAX_BYTES = 500;

  private static final Logger log = LoggerFactory.getLogger(DegradingDeadLetterRecoverer.class);
  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final List<String> KEPT_HEADERS = List.of(KafkaHeaders.DLT_ORIGINAL_TOPIC, KafkaHeaders.DLT_ORIGINAL_PARTITION,
      KafkaHeaders.DLT_ORIGINAL_OFFSET, KafkaHeaders.DLT_EXCEPTION_FQCN, KafkaHeaders.DLT_EXCEPTION_CAUSE_FQCN);

  private record Degraded(boolean degraded, String originalTopic, int originalPartition, long originalOffset,
      int originalKeySize, int originalValueSize, String valuePrefix) {}

  DegradingDeadLetterRecoverer(KafkaOperations<?, ?> template) {
    super(template, (record, ex) -> new TopicPartition(record.topic() + ".DLT", -1));
  }

  @Override
  public void accept(ConsumerRecord<?, ?> record, Consumer<?, ?> consumer, Exception exception) {
    super.accept(record, consumer, exception);
    Throwable cause = exception instanceof ListenerExecutionFailedException && exception.getCause() != null ? exception.getCause() : exception;
    log.warn("Dead-lettered {}-{}@{} key={} to {}.DLT: {}: {}", record.topic(), record.partition(), record.offset(),
        oneLine(String.valueOf(record.key()), KEY_MAX_CHARS), record.topic(), cause.getClass().getName(),
        oneLine(cause.getMessage(), EXCEPTION_MESSAGE_MAX_CHARS));
  }

  /** Dữ liệu client trong log: cắt không tách cặp surrogate và không xuống dòng, để một bản ghi là đúng một dòng. */
  private static String oneLine(String value, int max) {
    if (value == null) {
      return null;
    }
    StringBuilder out = new StringBuilder(Math.min(value.length(), max + 1));
    for (int i = 0; i < value.length() && out.length() <= max; i++) {
      char c = value.charAt(i);
      out.append(Character.isISOControl(c) ? ' ' : c);
    }
    return Text.truncate(out.toString(), max);
  }

  @Override
  protected void publish(ProducerRecord<Object, Object> out, KafkaOperations<Object, Object> template, ConsumerRecord<?, ?> in) {
    try {
      publishFull(out, template, in);
    } catch (RuntimeException failure) {
      RecordTooLargeException tooLarge = recordTooLarge(failure);
      if (tooLarge == null) {
        throw failure;
      }
      log.info("Dead-letter record of {}-{}@{} is too large for {} ({}); publishing a degraded record",
          in.topic(), in.partition(), in.offset(), out.topic(), tooLarge.getMessage());
      super.publish(degraded(out, in), template, in);
    }
  }

  private void publishFull(ProducerRecord<Object, Object> out, KafkaOperations<Object, Object> template, ConsumerRecord<?, ?> in) {
    CompletableFuture<SendResult<Object, Object>> sent = null;
    try {
      sent = template.send(out);
    } catch (RuntimeException e) {
      if (recordTooLarge(e) != null) {
        throw e;
      }
      log.error("Dead-letter publication to {} failed for {}-{}@{}", out.topic(), in.topic(), in.partition(), in.offset(), e);
    }
    verifySendResult(template, out, sent, in);
  }

  private static RecordTooLargeException recordTooLarge(Throwable failure) {
    for (Throwable t = failure; t != null; t = t.getCause()) {
      if (t instanceof RecordTooLargeException tooLarge) {
        return tooLarge;
      }
    }
    return null;
  }

  private static ProducerRecord<Object, Object> degraded(ProducerRecord<Object, Object> out, ConsumerRecord<?, ?> in) {
    RecordHeaders headers = new RecordHeaders();
    for (String name : KEPT_HEADERS) {
      Header header = out.headers().lastHeader(name);
      if (header != null && header.value() != null) {
        headers.add(name, Arrays.copyOf(header.value(), Math.min(header.value().length, HEADER_MAX_BYTES)));
      }
    }
    Header message = out.headers().lastHeader(KafkaHeaders.DLT_EXCEPTION_MESSAGE);
    if (message != null) {
      headers.add(KafkaHeaders.DLT_EXCEPTION_MESSAGE,
          Text.truncate(new String(message.value(), UTF_8), EXCEPTION_MESSAGE_MAX_CHARS).getBytes(UTF_8));
    }
    Object key = out.key() instanceof String text ? Text.truncate(text, KEY_MAX_CHARS) : out.key();
    return new ProducerRecord<>(out.topic(), out.partition(), key, body(in), headers);
  }

  private static String body(ConsumerRecord<?, ?> in) {
    String prefix = in.value() instanceof String value ? Text.truncate(value, VALUE_PREFIX_CHARS) : null;
    return JSON.writeValueAsString(new Degraded(true, in.topic(), in.partition(), in.offset(),
        Math.max(in.serializedKeySize(), 0), Math.max(in.serializedValueSize(), 0), prefix));
  }
}
