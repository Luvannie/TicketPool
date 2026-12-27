package dev.ticketpool.realtime.web;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

/**
 * The application with a 300 ms heartbeat, a queue of 3, 5 streams in all and 2 per user, and a container async timeout of 1 s (a stream must
 * outlive it). Every test class that carries it shares one Spring context.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Import(StubTokens.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
    "spring.kafka.bootstrap-servers=localhost:1",
    "realtime.heartbeat=300ms",
    "realtime.queue-capacity=3",
    "realtime.max-streams=5",
    "realtime.max-streams-per-user=2",
    "spring.mvc.async.request-timeout=1s"})
@interface SmallStreams {}
