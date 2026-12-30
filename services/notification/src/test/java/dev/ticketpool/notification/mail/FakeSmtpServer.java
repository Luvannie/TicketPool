package dev.ticketpool.notification.mail;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class FakeSmtpServer implements AutoCloseable {

  public enum Mode { ACCEPT, REJECT_RECIPIENT, SILENT, QUIT_SILENT, DATA_UNCONFIRMED }

  public final List<String> mails = new CopyOnWriteArrayList<>();
  private final ServerSocket server;
  private final Mode mode;
  private final Duration acceptDelay;

  public FakeSmtpServer(Mode mode) throws IOException {
    this(mode, Duration.ZERO);
  }

  /** Takes the mail at once and answers the end of the data only after acceptDelay. */
  public FakeSmtpServer(Mode mode, Duration acceptDelay) throws IOException {
    this.mode = mode;
    this.acceptDelay = acceptDelay;
    this.server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    Thread.ofVirtual().start(() -> {
      while (!server.isClosed()) {
        try {
          Socket client = server.accept();
          Thread.ofVirtual().start(() -> talk(client));
        } catch (IOException closed) {
          return;
        }
      }
    });
  }

  public int port() {
    return server.getLocalPort();
  }

  private void talk(Socket client) {
    try (client; var in = new BufferedReader(new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
        var out = new PrintWriter(client.getOutputStream(), true, StandardCharsets.UTF_8)) {
      if (mode == Mode.SILENT) {
        in.readLine();
        return;
      }
      out.print("220 fake\r\n");
      out.flush();
      String line;
      while ((line = in.readLine()) != null) {
        String verb = line.length() < 4 ? line : line.substring(0, 4).toUpperCase();
        String answer = "250 ok";
        if (verb.equals("RCPT") && mode == Mode.REJECT_RECIPIENT) {
          answer = "550 no mailbox " + line.substring(line.indexOf('<'));
        } else if (verb.equals("DATA")) {
          out.print("354 go\r\n");
          out.flush();
          StringBuilder mail = new StringBuilder();
          while ((line = in.readLine()) != null && !line.equals(".")) {
            mail.append(line).append("\r\n");
          }
          mails.add(mail.toString());
          if (mode == Mode.DATA_UNCONFIRMED) {
            continue;
          }
          Thread.sleep(acceptDelay);
        } else if (verb.equals("QUIT")) {
          if (mode == Mode.QUIT_SILENT) {
            continue;
          }
          answer = "221 bye";
        }
        out.print(answer + "\r\n");
        out.flush();
      }
    } catch (IOException | InterruptedException clientLeft) {
      // the test looks at mails and at the result of send
    }
  }

  @Override
  public void close() throws IOException {
    server.close();
  }
}
