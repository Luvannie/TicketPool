package dev.ticketpool.notification.app;

import java.util.Optional;
import java.util.regex.Pattern;

/** One plain ASCII address: no whitespace, list, display name or control character, so it cannot add a mail header. */
public record EmailAddress(String value) {

  public static final int MAX_LENGTH = 254;

  private static final String LABEL = "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?";
  private static final Pattern VALID =
      Pattern.compile("[A-Za-z0-9.!#$%&'*+/=?^_{|}~-]{1,64}@" + LABEL + "(?:\\." + LABEL + ")+");

  public EmailAddress {
    if (!usable(value)) {
      throw new IllegalArgumentException("Not a usable e-mail address");
    }
  }

  public static Optional<EmailAddress> parse(String raw) {
    return usable(raw) ? Optional.of(new EmailAddress(raw)) : Optional.empty();
  }

  public String domain() {
    return value.substring(value.lastIndexOf('@') + 1);
  }

  @Override
  public String toString() {
    return "EmailAddress[hidden]";
  }

  private static boolean usable(String raw) {
    return raw != null && raw.length() <= MAX_LENGTH && VALID.matcher(raw).matches();
  }
}
