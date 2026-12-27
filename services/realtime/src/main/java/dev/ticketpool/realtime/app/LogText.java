package dev.ticketpool.realtime.app;

import dev.ticketpool.messaging.Text;
import java.util.regex.Pattern;

/** A string that came from outside, as one bounded log line: cut by Text.truncate, then control characters and Unicode line breaks become '?'. */
public final class LogText {

  private static final Pattern CONTROL_OR_LINE_BREAK = Pattern.compile("[\\p{Cc}\\p{Zl}\\p{Zp}]");

  private LogText() {}

  public static String oneLine(String value, int max) {
    return value == null ? "" : CONTROL_OR_LINE_BREAK.matcher(Text.truncate(value, max)).replaceAll("?");
  }
}
