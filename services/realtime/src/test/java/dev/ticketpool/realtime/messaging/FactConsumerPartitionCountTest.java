package dev.ticketpool.realtime.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.common.KafkaException;
import org.apache.kafka.common.Node;
import org.apache.kafka.common.PartitionInfo;
import org.apache.kafka.common.errors.TimeoutException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * The partition check of the supervisor asks the broker every 30 s. What it must do with the answers is decided here, without a
 * broker: an answer with another count is a change, no answer and no topic say nothing about the topic, and any other failure
 * is not hidden. A broker that is slow once must not restart the reader and close every stream with RESTART.
 */
@Timeout(30)
class FactConsumerPartitionCountTest {

  private static final String TOPIC = "seat-inventory.facts";

  private static PartitionInfo partition(int number) {
    Node node = new Node(1, "kafka", 9092);
    return new PartitionInfo(TOPIC, number, node, new Node[] {node}, new Node[] {node});
  }

  @SuppressWarnings("unchecked")
  private static Consumer<String, String> broker(Function<Duration, Map<String, List<PartitionInfo>>> listTopics) {
    return (Consumer<String, String>) Proxy.newProxyInstance(
        FactConsumerPartitionCountTest.class.getClassLoader(),
        new Class<?>[] {Consumer.class},
        (proxy, method, args) -> {
          if (method.getName().equals("listTopics") && args != null && args.length == 1) {
            return listTopics.apply((Duration) args[0]);
          }
          throw new UnsupportedOperationException(method.getName());
        });
  }

  @Test
  void countsThePartitionsTheBrokerReports() {
    Consumer<String, String> probe = broker(wait -> Map.of(TOPIC, List.of(partition(0), partition(1), partition(2), partition(3)), "other", List.of(partition(0))));

    assertThat(FactConsumer.partitionCount(probe, TOPIC)).isEqualTo(4);
  }

  @Test
  void saysZeroWhenTheTopicIsNotThere() {
    Consumer<String, String> probe = broker(wait -> Map.of("other", List.of(partition(0))));

    assertThat(FactConsumer.partitionCount(probe, TOPIC)).isZero();
  }

  @Test
  void saysZeroWhenTheBrokerDoesNotAnswerInTime() {
    Consumer<String, String> probe = broker(wait -> {
      throw new TimeoutException("no answer in " + wait);
    });

    assertThat(FactConsumer.partitionCount(probe, TOPIC)).isZero();
  }

  @Test
  void doesNotHideAnotherFailure() {
    Consumer<String, String> probe = broker(wait -> {
      throw new KafkaException("broken");
    });

    assertThatThrownBy(() -> FactConsumer.partitionCount(probe, TOPIC)).isInstanceOf(KafkaException.class);
  }
}
