package dev.ticketpool.realtime.web;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The golden stream frames (Task 2): ready, seats HELD, seats AVAILABLE with a reason, ping, resync OVERFLOW, each ending in a blank line. */
final class Golden {

  static final UUID EVENT = UUID.fromString("e0000000-0000-4000-8000-000000000001");

  private Golden() {}

  static String file() {
    try (InputStream in = Golden.class.getResourceAsStream("/contract/stream-frames.txt")) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
  }

  static List<String> frames() {
    List<String> frames = new ArrayList<>();
    String rest = file();
    int end;
    while ((end = rest.indexOf("\n\n")) >= 0) {
      frames.add(rest.substring(0, end + 2));
      rest = rest.substring(end + 2);
    }
    if (!rest.isEmpty()) {
      throw new IllegalStateException("the golden file does not end with a blank line");
    }
    return frames;
  }

  static String ready() {
    return frames().get(0);
  }

  static String held() {
    return frames().get(1);
  }

  static String released() {
    return frames().get(2);
  }

  static String ping() {
    return frames().get(3);
  }

  static String resyncOverflow() {
    return frames().get(4);
  }
}
