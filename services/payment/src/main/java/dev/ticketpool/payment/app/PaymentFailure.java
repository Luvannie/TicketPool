package dev.ticketpool.payment.app;

/** Mã lỗi nghiệp vụ và thông báo CỐ ĐỊNH: không bao giờ chứa dữ liệu client gửi (ADR 0006 mục 6). */
public enum PaymentFailure {
  CARD_DECLINED("The card was declined"),
  INVALID_PAYMENT_TOKEN("The payment token is not recognised"),
  INVALID_PAYMENT_REQUEST("The payment request is invalid"),
  PAYMENT_VOIDED("The payment was voided or refunded"),
  PAYMENT_ID_REUSED("The booking already has a payment with a different amount or currency"),
  REFUND_REJECTED("The refund was rejected");

  private final String message;

  PaymentFailure(String message) {
    this.message = message;
  }

  public String message() {
    return message;
  }
}
