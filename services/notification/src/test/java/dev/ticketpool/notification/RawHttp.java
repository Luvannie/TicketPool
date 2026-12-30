package dev.ticketpool.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

/** One request on a raw socket to the real port: the exact bytes go out and the exact bytes come back, nothing is normalised by a client. */
final class RawHttp {

  record Reply(int status, String head, String body) {

    String header(String name) {
      for (String line : head.split("\r\n")) {
        if (line.toLowerCase().startsWith(name.toLowerCase() + ":")) {
          return line.substring(name.length() + 1).trim();
        }
      }
      return "";
    }

    /** Everything the client can see except the clock: status line, every header but Date, a blank line, the body. */
    String withoutDate() {
      return head.lines().filter(line -> !line.toLowerCase().startsWith("date:")).collect(Collectors.joining("\r\n")) + "\r\n\r\n" + body;
    }
  }

  private RawHttp() {}

  static Reply send(int port, String method, String path, String... headers) {
    return send(port, method, path, List.of(headers), null);
  }

  static Reply send(int port, String method, String path, List<String> headers, byte[] body) {
    long end = System.nanoTime() + Duration.ofSeconds(15).toNanos();
    byte[] raw;
    try (Socket socket = new Socket("127.0.0.1", port)) {
      socket.setSoTimeout(15_000);
      StringBuilder request = new StringBuilder(method).append(' ').append(path).append(" HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n");
      headers.forEach(header -> request.append(header).append("\r\n"));
      if (body != null) {
        request.append("Content-Length: ").append(body.length).append("\r\n");
      }
      request.append("\r\n");
      try {
        OutputStream out = socket.getOutputStream();
        out.write(request.toString().getBytes(StandardCharsets.ISO_8859_1));
        if (body != null) {
          out.write(body);
        }
        out.flush();
      } catch (IOException answeredEarly) {
        // the server may answer and close before it has read the whole request; what it sent is read below
      }
      var received = new ByteArrayOutputStream();
      try {
        byte[] buffer = new byte[8192];
        int n;
        while (System.nanoTime() < end && (n = socket.getInputStream().read(buffer)) > 0) {
          received.write(buffer, 0, n);
        }
      } catch (IOException resetOrTimeout) {
        // keep what arrived
      }
      raw = received.toByteArray();
    } catch (IOException e) {
      throw new IllegalStateException(e);
    }
    String text = new String(raw, StandardCharsets.ISO_8859_1);
    int split = text.indexOf("\r\n\r\n");
    String head = split < 0 ? text : text.substring(0, split);
    assertThat(head).as("an HTTP response arrived").startsWith("HTTP/1.1 ");
    return new Reply(Integer.parseInt(head.substring(9, 12)), head, split < 0 ? "" : text.substring(split + 4));
  }
}
