package dev.ticketpool.booking.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.classic.spi.ThrowableProxyUtil;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Bộ bắt mọi ngoại lệ của ProblemAdvice ghi MỘT dòng ERROR có giới hạn: tên lớp, thông báo cắt 200 ký tự (ký tự điều khiển và dấu ngắt dòng
 * thành '?'), ba khung stack đầu; không bao giờ đối tượng Throwable, vì thông báo của ngoại lệ có thể mang nguyên đầu vào của client (một
 * thân form 1,5 MB đã thành một dòng log 1,5 MB). Không context, không DB: một controller chỉ biết ném, cùng ProblemAdvice thật.
 */
class ProblemAdviceLoggingTest {

  private static final String FIXED_DETAIL = "Internal error";

  private final Logger adviceLog = (Logger) LoggerFactory.getLogger(ProblemAdvice.class);
  private final ListAppender<ILoggingEvent> logged = new ListAppender<>();

  @RestController
  static class Throwing {
    private final RuntimeException toThrow;

    Throwing(RuntimeException toThrow) {
      this.toThrow = toThrow;
    }

    @GetMapping("/boom")
    String boom() {
      throw toThrow;
    }
  }

  @BeforeEach
  void attach() {
    logged.start();
    adviceLog.addAppender(logged);
  }

  @AfterEach
  void detach() {
    adviceLog.detachAppender(logged);
  }

  private ResultActions requestThatThrows(RuntimeException exception) throws Exception {
    MockMvc mvc = MockMvcBuilders.standaloneSetup(new Throwing(exception)).setControllerAdvice(new ProblemAdvice()).build();
    return mvc.perform(MockMvcRequestBuilders.get("/boom"));
  }

  private static int longestLine(ILoggingEvent event) {
    String text = event.getFormattedMessage() + "\n" + (event.getThrowableProxy() == null ? "" : ThrowableProxyUtil.asString(event.getThrowableProxy()));
    return text.lines().mapToInt(String::length).max().orElse(0);
  }

  @Test
  void aMegabyteMessageGivesTheFixedBodyAndOneShortLogLineWithoutTheThrowable() throws Exception {
    requestThatThrows(new IllegalStateException("x".repeat(1_000_000)))
        .andExpect(status().isInternalServerError())
        .andExpect(jsonPath("$.detail").value(FIXED_DETAIL))
        .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"));

    assertThat(logged.list).hasSize(1);
    ILoggingEvent event = logged.list.get(0);
    assertThat(event.getLevel()).isEqualTo(Level.ERROR);
    assertThat(event.getThrowableProxy()).as("the Throwable object is never logged").isNull();
    assertThat(longestLine(event)).as("longest line of the event").isLessThan(1000);
    assertThat(event.getFormattedMessage()).startsWith("Unhandled exception java.lang.IllegalStateException: " + "x".repeat(200) + " at ")
        .doesNotContain("x".repeat(201));
  }

  @Test
  void theLineNamesTheFirstThreeFramesAndNoMore() throws Exception {
    requestThatThrows(new IllegalStateException("boom")).andExpect(status().isInternalServerError());

    String message = logged.list.get(0).getFormattedMessage();
    String frames = message.substring(message.indexOf(" at ") + " at ".length());
    assertThat(frames.split(" <- ")).hasSize(3);
    assertThat(frames).as("the exception was built in this method, so its stack starts here").startsWith("dev.ticketpool.booking.web.ProblemAdviceLoggingTest.theLineNamesTheFirstThreeFramesAndNoMore(");
  }

  @Test
  void controlCharactersAndLineSeparatorsInTheMessageCannotForgeALogLine() throws Exception {
    String hostile = "first" + (char) 10 + "ERROR forged" + (char) 13 + (char) 0 + (char) 0x2028 + (char) 0x2029 + (char) 0x85 + "end";

    requestThatThrows(new IllegalStateException(hostile)).andExpect(status().isInternalServerError());

    assertThat(logged.list).hasSize(1);
    assertThat(logged.list.get(0).getFormattedMessage()).contains("first?ERROR forged?????end")
        .doesNotContain(String.valueOf((char) 10)).doesNotContain(String.valueOf((char) 13)).doesNotContain(String.valueOf((char) 0))
        .doesNotContain(String.valueOf((char) 0x2028)).doesNotContain(String.valueOf((char) 0x2029)).doesNotContain(String.valueOf((char) 0x85));
  }

  @Test
  void anExceptionWithoutAMessageIsLoggedAndAnswered() throws Exception {
    requestThatThrows(new IllegalStateException()).andExpect(status().isInternalServerError()).andExpect(jsonPath("$.detail").value(FIXED_DETAIL));

    assertThat(logged.list).hasSize(1);
    assertThat(logged.list.get(0).getFormattedMessage()).startsWith("Unhandled exception java.lang.IllegalStateException: ");
  }
}
