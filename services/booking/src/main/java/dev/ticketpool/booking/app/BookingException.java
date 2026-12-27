package dev.ticketpool.booking.app;

/**
 * Lỗi nghiệp vụ của REST, mỗi lỗi một mã (ADR 0008 mục 5, E9, E13). Thông báo chỉ là một văn bản CỐ ĐỊNH: lý do từ chối là enum nên
 * một giá trị client không có đường nào vào thông báo (nó sẽ bị phản chiếu ra thân trả lời và vào log). Không ghi dấu vết ngăn xếp: đây
 * là đầu vào sai của client, không phải lỗi của service.
 */
public abstract sealed class BookingException extends RuntimeException {

  /** Vì sao một yêu cầu bị từ chối, bằng văn bản cố định; mọi con số lấy từ RequestLimits. */
  public enum Reason {
    MALFORMED("The request is malformed"),
    BODY_NOT_OBJECT("The request body must be a JSON object"),
    EVENT_ID("eventId must be a UUID string"),
    SEATS_SHAPE("seats must be a JSON array of strings"),
    TOKEN_SHAPE("paymentToken must be a string"),
    SEAT_COUNT("The number of seats is outside the allowed range of one booking"),
    SEAT_VALUE("Each seat must be 1 to " + RequestLimits.MAX_SEAT_LENGTH + " printable characters"),
    SEAT_DUPLICATE("A seat appears more than once"),
    TOKEN_VALUE("paymentToken must be at most " + RequestLimits.MAX_TOKEN_LENGTH + " printable characters"),
    KEY_MISSING("The Idempotency-Key header is required"),
    KEY_VALUE("Idempotency-Key must be 1 to " + RequestLimits.MAX_KEY_LENGTH + " printable characters");

    private final String text;

    Reason(String text) {
      this.text = text;
    }

    public String text() {
      return text;
    }
  }

  private BookingException(String message) {
    super(message, null, false, false);
  }

  public abstract String code();

  /** 400: đầu vào vi phạm giới hạn hoặc sai dạng. */
  public static final class InvalidRequest extends BookingException {

    private final Reason reason;

    public InvalidRequest(Reason reason) {
      super(reason.text());
      this.reason = reason;
    }

    public Reason reason() {
      return reason;
    }

    @Override
    public String code() {
      return "INVALID_BOOKING_REQUEST";
    }
  }

  /** 401: token đúng chữ ký nhưng danh tính trong nó (sub) không dùng được cho API này; xem Caller. */
  public static final class InvalidToken extends BookingException {

    public InvalidToken() {
      super("The token cannot be used for this API");
    }

    @Override
    public String code() {
      return "INVALID_TOKEN";
    }
  }

  /** 422: cùng Idempotency-Key, thân khác. */
  public static final class KeyReused extends BookingException {

    public KeyReused() {
      super("This Idempotency-Key was already used with a different request body");
    }

    @Override
    public String code() {
      return "IDEMPOTENCY_KEY_REUSED";
    }
  }

  /** 404: không có booking, hoặc của người khác; hai trường hợp không phân biệt được (ADR 0008 mục 3.4). */
  public static final class NotFound extends BookingException {

    public NotFound() {
      super("No such booking");
    }

    @Override
    public String code() {
      return "BOOKING_NOT_FOUND";
    }
  }

  /** 409: ghế đã hoặc sắp bán, hoặc booking đã kết thúc theo đường khác (E13). */
  public static final class NotCancellable extends BookingException {

    public NotCancellable() {
      super("This booking can no longer be cancelled");
    }

    @Override
    public String code() {
      return "BOOKING_NOT_CANCELLABLE";
    }
  }
}
