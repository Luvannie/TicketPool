package dev.ticketpool.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class InboxTest {

  private final Inbox inbox = new Inbox(TestInfra.JDBC);

  @BeforeEach
  void clean() {
    TestInfra.resetTables();
  }

  @Test
  void secondDeliveryOfTheSameMessageIsRecognised() {
    UUID id = UUID.randomUUID();

    boolean first = TestInfra.TX.execute(s -> inbox.firstDelivery(id, "c"));
    boolean second = TestInfra.TX.execute(s -> inbox.firstDelivery(id, "c"));

    assertThat(first).isTrue();
    assertThat(second).isFalse();
  }

  @Test
  void theSameMessageIsNewForAnotherConsumer() {
    UUID id = UUID.randomUUID();

    assertThat(deliver(id, "c1")).isTrue();
    assertThat(deliver(id, "c2")).isTrue();
  }

  @Test
  void rollbackForgetsTheMessageSoARedeliveryIsProcessed() {
    UUID id = UUID.randomUUID();

    assertThatThrownBy(() -> TestInfra.TX.executeWithoutResult(s -> {
      assertThat(inbox.firstDelivery(id, "c")).isTrue();
      throw new IllegalStateException("handling failed");
    })).isInstanceOf(IllegalStateException.class);

    assertThat(deliver(id, "c")).isTrue();
  }

  @Test
  void concurrentDuplicateWaitsForTheFirstAndThenSeesItAsDuplicate() throws Exception {
    UUID id = UUID.randomUUID();
    CountDownLatch firstInserted = new CountDownLatch(1);

    CompletableFuture<Boolean> first = CompletableFuture.supplyAsync(() -> TestInfra.TX.execute(s -> {
      boolean r = inbox.firstDelivery(id, "c");
      firstInserted.countDown();
      sleep(600);
      return r;
    }));
    assertThat(firstInserted.await(10, TimeUnit.SECONDS)).isTrue();
    CompletableFuture<Boolean> second = CompletableFuture.supplyAsync(() -> TestInfra.TX.execute(s -> inbox.firstDelivery(id, "c")));

    assertThat(first.get(10, TimeUnit.SECONDS)).isTrue();
    assertThat(second.get(10, TimeUnit.SECONDS)).isFalse();
  }

  @Test
  void usingTheInboxOutsideATransactionIsRefused() {
    assertThatThrownBy(() -> inbox.firstDelivery(UUID.randomUUID(), "c")).isInstanceOf(IllegalStateException.class);
  }

  private boolean deliver(UUID id, String consumer) {
    return Boolean.TRUE.equals(TestInfra.TX.execute(s -> inbox.firstDelivery(id, consumer)));
  }

  private static void sleep(long ms) {
    try {
      Thread.sleep(ms);
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    }
  }
}
