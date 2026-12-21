package dev.ticketpool.messaging;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.springframework.kafka.core.KafkaTemplate;

/** Gửi đồng bộ qua KafkaTemplate. Từ chối khởi động nếu producer không idempotent hoặc acks khác all. */
public class KafkaOutboxPublisher implements OutboxPublisher {

  private final KafkaTemplate<String, String> kafka;
  private final Duration ackTimeout;

  public KafkaOutboxPublisher(KafkaTemplate<String, String> kafka, Duration ackTimeout) {
    Map<String, Object> config = kafka.getProducerFactory().getConfigurationProperties();
    if (!"true".equals(String.valueOf(config.get("enable.idempotence")))) {
      throw new IllegalStateException("Outbox relay needs enable.idempotence=true, got " + config.get("enable.idempotence"));
    }
    String acks = String.valueOf(config.get("acks"));
    if (!acks.equals("all") && !acks.equals("-1")) {
      throw new IllegalStateException("Outbox relay needs acks=all, got " + acks);
    }
    this.kafka = kafka;
    this.ackTimeout = ackTimeout;
  }

  @Override
  public void publish(String topic, String key, String value) {
    try {
      kafka.send(topic, key, value).get(ackTimeout.toMillis(), TimeUnit.MILLISECONDS);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new PublishFailedException("Interrupted while publishing to " + topic, e);
    } catch (ExecutionException | TimeoutException | RuntimeException e) {
      throw new PublishFailedException("Broker did not ack " + topic + "/" + key, e);
    }
  }
}
