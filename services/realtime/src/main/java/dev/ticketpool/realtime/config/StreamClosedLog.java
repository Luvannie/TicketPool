package dev.ticketpool.realtime.config;

import dev.ticketpool.realtime.app.LogText;
import dev.ticketpool.realtime.app.StreamClosed;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** The hub's close callback: one INFO line and one counter per stream. It may run on the Kafka thread, so it never throws. */
final class StreamClosedLog implements Consumer<StreamClosed> {

  private static final Logger log = LoggerFactory.getLogger(StreamClosedLog.class);
  private static final int MESSAGE_MAX = 200;

  private final MeterRegistry meters;

  StreamClosedLog(MeterRegistry meters) {
    this.meters = meters;
  }

  @Override
  public void accept(StreamClosed closed) {
    try {
      log.info("stream closed id={} event={} reason={} seconds={} sent={} open={}",
          closed.id(), closed.eventId(), closed.reason(), closed.seconds(), closed.sent(), closed.open());
      meters.counter("realtime.streams.closed", "reason", closed.reason().name()).increment();
    } catch (RuntimeException e) {
      log.warn("could not record a closed stream: {}: {}", e.getClass().getSimpleName(), LogText.oneLine(e.getMessage(), MESSAGE_MAX));
    }
  }
}
