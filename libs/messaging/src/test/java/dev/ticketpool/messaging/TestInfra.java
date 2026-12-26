package dev.ticketpool.messaging;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import javax.sql.DataSource;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/** Postgres và Kafka thật, một lần cho cả JVM test. Không mock DB, không embedded Kafka. */
final class TestInfra {

  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17");
  static final KafkaContainer KAFKA = KafkaTestSupport.KAFKA;
  static final HikariDataSource DATA_SOURCE;
  static final JdbcClient JDBC;
  static final TransactionTemplate TX;

  static {
    POSTGRES.start();
    HikariConfig config = new HikariConfig();
    config.setJdbcUrl(POSTGRES.getJdbcUrl());
    config.setUsername(POSTGRES.getUsername());
    config.setPassword(POSTGRES.getPassword());
    config.setMaximumPoolSize(10);
    DATA_SOURCE = new HikariDataSource(config);
    JDBC = JdbcClient.create(DATA_SOURCE);
    TX = new TransactionTemplate(new DataSourceTransactionManager(DATA_SOURCE));
    try (var in = TestInfra.class.getResourceAsStream("/dev/ticketpool/messaging/schema.sql")) {
      JdbcClient.create(DATA_SOURCE).sql(new String(in.readAllBytes())).update();
    } catch (java.io.IOException e) {
      throw new IllegalStateException(e);
    }
  }

  private TestInfra() {}

  static DataSource dataSource() {
    return DATA_SOURCE;
  }

  static void resetTables() {
    JDBC.sql("truncate table outbox, processed_messages").update();
  }

  static String newTopic(int partitions) {
    String name = "t-" + UUID.randomUUID();
    createTopic(name, partitions);
    return name;
  }

  static void createTopic(String name, int partitions) {
    try (Admin admin = Admin.create(Map.of("bootstrap.servers", KAFKA.getBootstrapServers()))) {
      admin.createTopics(List.of(new NewTopic(name, partitions, (short) 1))).all().get();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  static KafkaTemplate<String, String> newTemplate() {
    return newTemplate(true);
  }

  static KafkaTemplate<String, String> newTemplate(boolean idempotent) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", KAFKA.getBootstrapServers());
    props.put("enable.idempotence", idempotent);
    props.put("acks", idempotent ? "all" : "1");
    props.put("max.block.ms", 3000);
    props.put("request.timeout.ms", 3000);
    props.put("delivery.timeout.ms", 6000);
    props.put("key.serializer", StringSerializer.class.getName());
    props.put("value.serializer", StringSerializer.class.getName());
    return new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(props));
  }

  /** Đọc từ đầu topic: chờ đến khi có ít nhất atLeast bản ghi, rồi đọc thêm quiet để bắt bản trùng. */
  static List<ConsumerRecord<String, String>> consume(String topic, int atLeast, Duration quiet) {
    Map<String, Object> props = new HashMap<>();
    props.put("bootstrap.servers", KAFKA.getBootstrapServers());
    props.put("group.id", "test-" + UUID.randomUUID());
    props.put("auto.offset.reset", "earliest");
    props.put("enable.auto.commit", false);
    props.put("key.deserializer", StringDeserializer.class.getName());
    props.put("value.deserializer", StringDeserializer.class.getName());
    List<ConsumerRecord<String, String>> out = new ArrayList<>();
    try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(props)) {
      consumer.subscribe(List.of(topic));
      long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
      while (out.size() < atLeast && System.nanoTime() < deadline) {
        consumer.poll(Duration.ofMillis(200)).forEach(out::add);
      }
      long quietEnd = System.nanoTime() + quiet.toNanos();
      while (System.nanoTime() < quietEnd) {
        consumer.poll(Duration.ofMillis(200)).forEach(out::add);
      }
    }
    return out;
  }
}
