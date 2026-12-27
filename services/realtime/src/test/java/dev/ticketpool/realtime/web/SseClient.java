package dev.ticketpool.realtime.web;

import java.io.BufferedInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * A real HTTP/1.1 client on a real port that hands out each frame as it arrives (the reader thread stamps the arrival time), so
 * "the first event arrives while the connection is open" is measured on the wire and not on a buffered body.
 */
final class SseClient implements AutoCloseable {

  record Frame(String text, long arrivedNanos) {
    String event() {
      return text.lines().filter(l -> l.startsWith("event: ")).findFirst().orElseThrow().substring(7);
    }

    String data() {
      return text.lines().filter(l -> l.startsWith("data: ")).findFirst().orElseThrow().substring(6);
    }
  }

  private static final HttpClient HTTP = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

  final HttpResponse<InputStream> response;
  final long openedNanos;
  private final LinkedBlockingQueue<Frame> frames = new LinkedBlockingQueue<>();
  private final CountDownLatch ended = new CountDownLatch(1);
  private final List<Frame> seen = new ArrayList<>();
  private volatile byte[] leftover = new byte[0];

  private SseClient(HttpResponse<InputStream> response) {
    this.response = response;
    this.openedNanos = System.nanoTime();
    Thread.ofPlatform().daemon().name("sse-client-reader").start(this::read);
  }

  static SseClient open(int port, String path, String token, String... headers) throws IOException, InterruptedException {
    HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).GET();
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    for (int i = 0; i < headers.length; i += 2) {
      request.header(headers[i], headers[i + 1]);
    }
    return new SseClient(HTTP.send(request.build(), HttpResponse.BodyHandlers.ofInputStream()));
  }

  static SseClient open(int port, java.util.UUID event, String token, String... headers) throws IOException, InterruptedException {
    return open(port, "/api/realtime/events/" + event + "/stream", token, headers);
  }

  int status() {
    return response.statusCode();
  }

  String header(String name) {
    return response.headers().firstValue(name).orElse("");
  }

  private void read() {
    ByteArrayOutputStream buffer = new ByteArrayOutputStream();
    try (InputStream in = new BufferedInputStream(response.body())) {
      int b;
      while ((b = in.read()) >= 0) {
        buffer.write(b);
        byte[] bytes = buffer.toByteArray();
        int n = bytes.length;
        if (n >= 2 && bytes[n - 1] == '\n' && bytes[n - 2] == '\n') {
          frames.add(new Frame(new String(bytes, StandardCharsets.UTF_8), System.nanoTime()));
          buffer.reset();
        }
      }
    } catch (IOException closedOrReset) {
      // the end of the stream is what the tests look at
    } finally {
      leftover = buffer.toByteArray();
      ended.countDown();
    }
  }

  /** The next frame, or null when none arrives within the timeout. */
  Frame next(Duration timeout) throws InterruptedException {
    Frame frame = frames.poll(timeout.toNanos(), TimeUnit.NANOSECONDS);
    if (frame != null) {
      seen.add(frame);
    }
    return frame;
  }

  Frame require(Duration timeout) throws InterruptedException {
    Frame frame = next(timeout);
    if (frame == null) {
      throw new AssertionError("no frame within " + timeout + "; frames so far: " + seen.stream().map(Frame::event).toList());
    }
    return frame;
  }

  /** True when the server closed the stream. */
  boolean awaitEnd(Duration timeout) throws InterruptedException {
    return ended.await(timeout.toNanos(), TimeUnit.NANOSECONDS);
  }

  /** Bytes after the last complete frame (empty when the stream ended on a frame boundary). Valid after awaitEnd. */
  byte[] leftover() {
    return leftover;
  }

  List<Frame> drain() {
    List<Frame> rest = new ArrayList<>();
    frames.drainTo(rest);
    seen.addAll(rest);
    return rest;
  }

  List<Frame> seen() {
    return List.copyOf(seen);
  }

  @Override
  public void close() {
    try {
      response.body().close();
    } catch (IOException ignored) {
      // closing a stream the server already ended
    }
  }
}
