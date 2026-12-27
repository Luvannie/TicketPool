package dev.ticketpool.booking;

import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.AppenderBase;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * Lớp lỗi mà MockMvc không thấy: yêu cầu đi qua Tomcat THẬT (cổng ngẫu nhiên, socket thô) và chuỗi lọc bảo mật THẬT trước khi API kịp từ chối.
 * Bộ giải mã JWT là bản giả của test (BookingRestTest.Tokens: chuỗi cố định thành Jwt); giải mã JWT không phải đối tượng được kiểm. Hai
 * khẳng định chung cho mọi ca: không dòng ERROR nào (nên không "Unhandled exception" và không "Servlet.service() threw exception") và không
 * dòng log nào dài từ 1000 ký tự (giới hạn của CI là 100000; một dòng 1,5 MB đã làm treo lượt CI của 4b-1).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "booking.deadline.enabled=false")
@Import(BookingRestTest.Tokens.class)
class WireEdgeTest extends BookingIntegrationTest {

  private static final int LINE_LIMIT = 1000;
  private static final String MARK = BookingRestTest.MARK;

  private static final class Capture extends AppenderBase<ILoggingEvent> {
    final List<ILoggingEvent> events = new CopyOnWriteArrayList<>();

    @Override
    protected void append(ILoggingEvent event) {
      events.add(event);
    }
  }

  private record Reply(int status, String head, String body) {
    String header(String name) {
      for (String line : head.split("\r\n")) {
        if (line.toLowerCase().startsWith(name.toLowerCase() + ":")) {
          return line.substring(name.length() + 1).trim();
        }
      }
      return "";
    }
  }

  @Value("${local.server.port}") int port;

  private final Logger root = (Logger) LoggerFactory.getLogger(Logger.ROOT_LOGGER_NAME);
  private Capture captured;

  @BeforeEach
  void startCapturing() {
    captured = new Capture();
    captured.start();
    root.addAppender(captured);
  }

  @AfterEach
  void stopCapturing() {
    root.detachAppender(captured);
  }

  private Reply send(String method, String path, List<String> headers, byte[] body) {
    byte[] raw;
    try (Socket socket = new Socket("127.0.0.1", port)) {
      socket.setSoTimeout(20_000);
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
        // the server may answer and close before it has read the whole body; what it sent is read below
      }
      var received = new ByteArrayOutputStream();
      try {
        byte[] buffer = new byte[8192];
        int n;
        while ((n = socket.getInputStream().read(buffer)) > 0) {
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

  private Reply send(String method, String path, String... headers) {
    return send(method, path, List.of(headers), null);
  }

  private static byte[] utf8(String text) {
    return text.getBytes(StandardCharsets.UTF_8);
  }

  private static String bearer(String token) {
    return "Authorization: Bearer " + token;
  }

  /** Ký tự theo mã, để nguồn không chứa ký tự điều khiển. */
  private static String chars(int... codes) {
    StringBuilder text = new StringBuilder();
    for (int code : codes) {
      text.append((char) code);
    }
    return text.toString();
  }

  private int longestLogLine() {
    int longest = 0;
    for (ILoggingEvent event : List.copyOf(captured.events)) {
      String text = event.getFormattedMessage() + "\n" + (event.getThrowableProxy() == null ? "" : ThrowableProxyUtil.asString(event.getThrowableProxy()));
      longest = Math.max(longest, text.lines().mapToInt(String::length).max().orElse(0));
    }
    return longest;
  }

  private List<String> errorLines() {
    List<String> errors = new ArrayList<>();
    for (ILoggingEvent event : List.copyOf(captured.events)) {
      if (event.getLevel().isGreaterOrEqual(Level.ERROR)) {
        String message = event.getFormattedMessage();
        errors.add(event.getLoggerName() + ": " + message.substring(0, Math.min(200, message.length())));
      }
    }
    return errors;
  }

  private void assertQuietLog() {
    assertThat(errorLines()).as("no ERROR line").isEmpty();
    int longest = longestLogLine();
    assertThat(longest < LINE_LIMIT).as("longest log line is %d characters; the limit is %d", longest, LINE_LIMIT).isTrue();
  }

  private void assertNothingWritten() {
    assertThat(bookings()).as("bookings written").isZero();
    assertThat(outboxRows()).as("outbox rows written").isZero();
  }

  private static void assertProblem(Reply reply, int status, String code) {
    assertThat(reply.status()).as(reply.head()).isEqualTo(status);
    assertThat(reply.header("Content-Type")).startsWith("application/problem+json");
    assertThat(reply.body()).contains("\"status\":" + status).contains("\"code\":\"" + code + "\"").doesNotContain(MARK);
  }

  private int bookings() {
    return jdbc.queryForObject("select count(*) from booking", Integer.class);
  }

  private int outboxRows() {
    return jdbc.queryForObject("select count(*) from outbox", Integer.class);
  }

  /**
   * Boot monta bộ giải multipart khi spring.servlet.multipart.enabled không tắt, và DispatcherServlet giải nó TRƯỚC khi chọn bộ xử lý:
   * một Content-Type multipart không có boundary hợp lệ là MultipartException, tới ProblemAdvice là 500 kèm stack trace, kể cả với yêu cầu
   * vô danh tới /actuator/health. API không có upload nên không cần bộ giải này. Ca "boundary=" rỗng: Content-Type không phân tích được nên
   * actuator từ chối 415 (problem+json) thay vì trả health; vẫn là từ chối sạch, không phải lỗi.
   */
  @ParameterizedTest(name = "{0} -> health {1}")
  @CsvSource(delimiter = '|', value = {"multipart/form-data|200", "multipart/mixed|200", "multipart/form-data; boundary=|415"})
  void aMultipartContentTypeIsNeverParsedAndEveryRouteAnswersWithoutAnError(String contentType, int healthStatus) {
    String id = UUID.randomUUID().toString();
    String alice = bearer("alice");
    String type = "Content-Type: " + contentType;

    Reply health = send("GET", "/actuator/health", type);
    Reply read = send("GET", "/api/bookings/" + id, alice, type);
    Reply create = send("POST", "/api/bookings", List.of(alice, type, "Idempotency-Key: wire-1"), utf8("x"));
    Reply cancel = send("POST", "/api/bookings/" + id + "/cancel", List.of(alice, type), utf8("x"));

    assertThat(health.status()).as(health.head()).isEqualTo(healthStatus);
    assertProblem(read, 404, "BOOKING_NOT_FOUND");
    assertProblem(create, 415, "UNSUPPORTED_MEDIA_TYPE");
    assertProblem(cancel, 404, "BOOKING_NOT_FOUND");
    assertQuietLog();
    assertNothingWritten();
  }

  /**
   * Spring đọc thân form qua bộ phân tích tham số của Tomcat TRƯỚC khi kiểm kiểu nội dung (ServletServerHttpRequest.getBody): %-escape hỏng
   * là InvalidParameterException, tới ProblemAdvice là 500, và thông báo của nó mang cả giá trị (và tên) tham số vào log.
   */
  @ParameterizedTest(name = "form with a bad escape, {0} bytes of value")
  @ValueSource(ints = {0, 100_000, 1_500_000})
  void aFormBodyWithABadEscapeIsRefusedAndNeverEchoedIntoTheLog(int size) {
    Reply reply = send("POST", "/api/bookings", List.of(bearer("alice"), "Idempotency-Key: wire-2", "Content-Type: application/x-www-form-urlencoded"),
        utf8("a=%zz" + "x".repeat(size)));

    assertProblem(reply, 415, "UNSUPPORTED_MEDIA_TYPE");
    assertQuietLog();
    assertNothingWritten();
  }

  @Test
  void aFormBodyWithAHugeParameterNameAndABadEscapeIsRefusedAndNeverEchoedIntoTheLog() {
    Reply reply = send("POST", "/api/bookings", List.of(bearer("alice"), "Idempotency-Key: wire-3", "Content-Type: application/x-www-form-urlencoded"),
        utf8("n".repeat(1_500_000) + "=%zz"));

    assertProblem(reply, 415, "UNSUPPORTED_MEDIA_TYPE");
    assertQuietLog();
    assertNothingWritten();
  }

  @Test
  void aWellFormedFormBodyIsRefusedAs415Too() {
    Reply reply = send("POST", "/api/bookings", List.of(bearer("alice"), "Idempotency-Key: wire-4", "Content-Type: application/x-www-form-urlencoded"), utf8("a=b"));

    assertProblem(reply, 415, "UNSUPPORTED_MEDIA_TYPE");
    assertQuietLog();
    assertNothingWritten();
  }

  /** ADR 0010 Lệch 7 nói {id} không phải UUID là 404; đo trên dây: "abc" là 404 (MethodArgumentTypeMismatchException), còn id chỉ có dấu cách là 400 (cơ chế là inferred: một biến đường dẫn rỗng sau chuyển đổi). */
  @Test
  void aPathIdThatIsNotAUuidIs404ButABlankOneIs400() {
    Reply word = send("GET", "/api/bookings/abc", bearer("alice"));
    Reply blank = send("GET", "/api/bookings/%20", bearer("alice"));

    assertProblem(word, 404, "BOOKING_NOT_FOUND");
    assertProblem(blank, 400, "INVALID_BOOKING_REQUEST");
    assertQuietLog();
  }

  /**
   * ADR 0010 ghi 400 của ký tự điều khiển trong tiêu đề là "từ StrictHttpFirewall (inferred)". Trên dây Tomcat từ chối trước (text/html, không
   * problem+json, không mã); chỉ ký tự C1 (UTF-8 C4 91 đọc theo ISO-8859-1 là U+00C4 U+0091) lọt qua Tomcat tới StrictHttpFirewall và ProblemAdvice.
   */
  @Test
  void aControlCharacterInAHeaderIsRefusedByTomcatAsHtmlExceptAC1OneWhichComesFromTheApplication() {
    Reply token = send("GET", "/api/bookings/" + UUID.randomUUID(), bearer(MARK + chars(1)));
    Reply deleteInKey = send("POST", "/api/bookings", List.of(bearer("alice"), "Idempotency-Key: " + MARK + chars(127), "Content-Type: application/json"), utf8("{}"));
    Reply c1InKey = send("POST", "/api/bookings", List.of(bearer("alice"), "Idempotency-Key: " + MARK + chars(0xC4, 0x91), "Content-Type: application/json"), utf8("{}"));

    for (Reply fromTomcat : List.of(token, deleteInKey)) {
      assertThat(fromTomcat.status()).as(fromTomcat.head()).isEqualTo(400);
      assertThat(fromTomcat.header("Content-Type")).startsWith("text/html");
      assertThat(fromTomcat.head() + fromTomcat.body()).doesNotContain(MARK);
    }
    assertProblem(c1InKey, 400, "INVALID_BOOKING_REQUEST");
    assertQuietLog();
  }

  /**
   * FormContentFilter của Boot chạy TRƯỚC chuỗi bảo mật và giải thân form của PUT, PATCH, DELETE: %-escape hỏng ném ngoại lệ ra khỏi chuỗi lọc,
   * Tomcat ghi stack trace (ERROR) cho cả yêu cầu vô danh và client nhận 401 của lượt ERROR dispatch. API không có route nào đọc thân form.
   */
  @ParameterizedTest(name = "{0}")
  @ValueSource(strings = {"PUT", "PATCH", "DELETE"})
  void aFormBodyWithABadEscapeOnPutPatchOrDeleteIsAnswered405AndNeverLogged(String method) {
    String form = "a=%zz" + "x".repeat(100_000);
    String type = "Content-Type: application/x-www-form-urlencoded";

    Reply anonymous = send(method, "/actuator/health", List.of(type), utf8(form));
    Reply alice = send(method, "/api/bookings/" + UUID.randomUUID(), List.of(bearer("alice"), type), utf8(form));

    assertProblem(anonymous, 405, "METHOD_NOT_ALLOWED");
    assertProblem(alice, 405, "METHOD_NOT_ALLOWED");
    assertQuietLog();
  }
}
