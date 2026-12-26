package dev.ticketpool.booking.app;

import dev.ticketpool.booking.app.BookingException.InvalidToken;

/**
 * Người gọi như token đã xác thực nói: owner là jwt.sub, email là claim email (E11). Cả hai chui vào cột (owner varchar(100) not null,
 * contact_email varchar(254)) và email còn vào dòng outbox, nên chúng bị chặn ở biên như mọi đầu vào khác. Một sub vắng, trắng, dài hơn
 * 100 ký tự hoặc có ký tự điều khiển thì token không dùng được cho API này (InvalidToken, 401): booking không thể thuộc về ai. Một email
 * không dùng được (không phải chuỗi, trắng, dài hơn 254 ký tự, có ký tự điều khiển) chỉ là không có email: booking vẫn được tạo.
 */
public record Caller(String owner, String email) {

  public static final int MAX_OWNER_LENGTH = 100;
  public static final int MAX_EMAIL_LENGTH = 254;

  public static Caller of(String subject, Object emailClaim) {
    if (subject == null || !RequestLimits.usable(subject, MAX_OWNER_LENGTH)) {
      throw new InvalidToken();
    }
    String email = emailClaim instanceof String claim && RequestLimits.usable(claim, MAX_EMAIL_LENGTH) ? claim : null;
    return new Caller(subject, email);
  }
}
