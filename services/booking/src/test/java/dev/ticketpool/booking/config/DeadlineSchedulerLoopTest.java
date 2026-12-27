package dev.ticketpool.booking.config;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import dev.ticketpool.booking.app.DeadlineService;
import org.junit.jupiter.api.Test;

/** Vòng lặp của tick(): thuần, không Spring. Lô đầy thì chạy tiếp ngay (còn dòng đến hạn), lô thiếu hoặc rỗng thì dừng đến nhịp sau. */
class DeadlineSchedulerLoopTest {

  private DeadlineService jobTaking(Integer first, Integer... then) {
    DeadlineService service = mock(DeadlineService.class);
    when(service.batch()).thenReturn(50);
    when(service.runOnce()).thenReturn(first, then);
    return service;
  }

  @Test
  void aFullBatchRunsAgainAtOnceAndAShortBatchEndsTheTick() {
    DeadlineService service = jobTaking(50, 50, 20);

    new DeadlineScheduler(service).tick();

    verify(service, times(3)).runOnce();
  }

  @Test
  void anEmptySweepEndsTheTickAfterOneRun() {
    DeadlineService service = jobTaking(0);

    new DeadlineScheduler(service).tick();

    verify(service, times(1)).runOnce();
  }
}
