package dev.ticketpool.booking.app;

/** Tên quy tắc hạn; thời lượng và đồng hồ nằm ở nơi áp dụng (SQL), không ở saga. UNCHANGED chỉ dành cho bước bị bỏ qua. */
public enum DeadlineRule {
  NONE, UNCHANGED, HOLD_REPLY, PAYMENT_WINDOW, CONFIRM_REPLY, REFUND_REPLY
}
