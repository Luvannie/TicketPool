package dev.ticketpool.booking.web;

import dev.ticketpool.booking.app.BookingException;
import dev.ticketpool.booking.app.BookingException.Reason;
import dev.ticketpool.booking.app.LogText;
import dev.ticketpool.messaging.Text;
import java.util.Arrays;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.web.firewall.RequestRejectedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * application/problem+json với trường code như seat-inventory. MỌI thân lỗi là văn bản cố định cộng mã: các lỗi tiêu chuẩn của Spring MVC
 * (thân hỏng, 404, 405, 415...) có thông báo chứa giá trị client (kiểu nội dung, tên phương thức, đường dẫn) nên handleExceptionInternal
 * bị thay MỘT lần cho tất cả. Spring 7.1.1 không điền instance cho ProblemDetail trả từ bộ xử lý lỗi (đo: bỏ dòng setInstance không làm
 * test nào đỏ), nên không đặt; AccessTest so từng byte thân 404 của các đường khác nhau để bắt một bản Spring sau này điền đường dẫn.
 */
@RestControllerAdvice
class ProblemAdvice extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ProblemAdvice.class);
  private static final int DETAIL_MAX = 200;
  private static final int LOGGED_MESSAGE_MAX = 200;
  private static final int LOGGED_FRAMES = 3;

  @ExceptionHandler(BookingException.class)
  ResponseEntity<ProblemDetail> booking(BookingException e) {
    HttpStatus status = switch (e) {
      case BookingException.InvalidRequest _ -> HttpStatus.BAD_REQUEST;
      case BookingException.InvalidToken _ -> HttpStatus.UNAUTHORIZED;
      case BookingException.KeyReused _ -> HttpStatus.UNPROCESSABLE_CONTENT;
      case BookingException.NotFound _ -> HttpStatus.NOT_FOUND;
      case BookingException.NotCancellable _ -> HttpStatus.CONFLICT;
    };
    ResponseEntity.BodyBuilder response = ResponseEntity.status(status);
    if (status == HttpStatus.UNAUTHORIZED) {
      response.header(HttpHeaders.WWW_AUTHENTICATE, "Bearer error=\"invalid_token\"");
    }
    return response.body(problem(status, e.code(), e.getMessage()));
  }

  /**
   * Spring Security kiểm giá trị tiêu đề LÚC ĐỌC (ký tự điều khiển trong Idempotency-Key): ngoại lệ nổi lên trong controller, nơi bộ bắt mọi
   * ngoại lệ bên dưới sẽ biến nó thành 500 và ghi thông báo của nó (cắt 200 ký tự, đã làm phẳng) vào log. Thông báo của nó mang giá trị đó nên
   * handler này không log và không trả nó.
   */
  @ExceptionHandler(RequestRejectedException.class)
  ResponseEntity<ProblemDetail> rejectedByTheFirewall(RequestRejectedException e) {
    log.warn("A request was rejected by the HTTP firewall");
    return booking(new BookingException.InvalidRequest(Reason.MALFORMED));
  }

  /**
   * Mã trong đường dẫn có chữ nhưng không phải UUID ("abc"): cùng 404 với booking không tồn tại, không phản chiếu giá trị. Mã chỉ có dấu cách ("%20") không
   * tới đây mà là 400 INVALID_BOOKING_REQUEST (đo trên HTTP thật: WireEdgeTest.aPathIdThatIsNotAUuidIs404ButABlankOneIs400).
   */
  @ExceptionHandler(MethodArgumentTypeMismatchException.class)
  ResponseEntity<ProblemDetail> notAnId(MethodArgumentTypeMismatchException e) {
    return booking(new BookingException.NotFound());
  }

  @Override
  protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    HttpStatus known = HttpStatus.resolve(status.value());
    String code = status.value() == 400 ? "INVALID_BOOKING_REQUEST" : known == null ? "ERROR" : known.name();
    String detail = ex instanceof HttpMessageNotReadableException ? Reason.BODY_NOT_OBJECT.text()
        : status.value() == 400 ? Reason.MALFORMED.text()
        : known == null ? "Error" : known.getReasonPhrase();
    return ResponseEntity.status(status).headers(headers).body(problem(status, code, detail));
  }

  @ExceptionHandler(Exception.class)
  ProblemDetail unexpected(Exception e) {
    log.error("Unhandled exception {}: {} at {}", e.getClass().getName(), LogText.oneLine(e.getMessage(), LOGGED_MESSAGE_MAX), topFrames(e));
    return problem(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", "Internal error");
  }

  /** Ba khung đầu của stack trace trên một dòng; không bao giờ cả Throwable, vì thông báo của nó có thể mang nguyên đầu vào của client. */
  private static String topFrames(Exception e) {
    return Arrays.stream(e.getStackTrace()).limit(LOGGED_FRAMES).map(StackTraceElement::toString).collect(Collectors.joining(" <- "));
  }

  private static ProblemDetail problem(HttpStatusCode status, String code, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, Text.truncate(detail, DETAIL_MAX));
    problem.setProperty("code", code);
    return problem;
  }
}
