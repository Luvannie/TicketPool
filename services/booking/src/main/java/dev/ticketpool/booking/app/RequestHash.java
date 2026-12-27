package dev.ticketpool.booking.app;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

/**
 * Hash của yêu cầu để phân biệt "gửi lại" với "dùng lại khóa cho việc khác" (E10): SHA-256 hex của eventId, ghế đã sắp xếp và token, mỗi phần
 * cách nhau bằng dấu xuống dòng. Ghế dùng dấu xuống dòng làm dấu tách (kế hoạch ghi dấu phẩy): dấu phẩy là ký tự hợp lệ của một khóa ghế nên
 * ["a,b"] và ["a","b"] sẽ trùng hash, còn xuống dòng thì RequestLimits đã loại khỏi mọi khóa ghế và token. Token vắng và token rỗng là một.
 */
public final class RequestHash {

  private RequestHash() {}

  public static String of(UUID eventId, List<String> seats, String paymentToken) {
    List<String> sorted = new ArrayList<>(seats);
    Collections.sort(sorted);
    String canonical = eventId + "\n" + String.join("\n", sorted) + "\n" + (paymentToken == null ? "" : paymentToken);
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(canonical.getBytes(StandardCharsets.UTF_8)));
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException("Every JDK has SHA-256", e);
    }
  }
}
