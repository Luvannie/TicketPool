package dev.ticketpool.realtime;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import dev.ticketpool.messaging.Envelope;
import dev.ticketpool.messaging.EnvelopeCodec;
import dev.ticketpool.messaging.MalformedMessageException;
import dev.ticketpool.messaging.Text;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.InstantSource;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@AnalyzeClasses(packages = "dev.ticketpool.realtime", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  private static ArchRule packageHasClasses(String pattern) {
    return classes().that().resideInAPackage(pattern).should().resideInAPackage(pattern).as("the package " + pattern + " contains classes");
  }

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.realtime..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.inventory..",
          "dev.ticketpool.payment..", "dev.ticketpool.booking..", "dev.ticketpool.notification..",
          "dev.ticketpool.waitingroom..");

  @ArchTest
  static final ArchRule moduleHasClasses = packageHasClasses("dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule appIsFreeOfKafkaServletWebAndJackson = noClasses()
      .that().resideInAPackage("dev.ticketpool.realtime.app..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "org.springframework.kafka..", "org.apache.kafka..", "jakarta.servlet..", "org.springframework.web..",
          "tools.jackson..", "com.fasterxml.jackson..");

  @ArchTest
  static final ArchRule appHasClasses = packageHasClasses("dev.ticketpool.realtime.app..");

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafka = noClasses()
      .that().resideOutsideOfPackages("dev.ticketpool.realtime.messaging..", "dev.ticketpool.realtime.config..")
      .should().dependOnClassesThat().resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..");

  @ArchTest
  static final ArchRule messagingHasClasses = packageHasClasses("dev.ticketpool.realtime.messaging..");

  @ArchTest
  static final ArchRule libraryUseIsLimitedToEnvelopeCodecAndText = noClasses()
      .that().resideInAPackage("dev.ticketpool.realtime..")
      .should().dependOnClassesThat(resideInAPackage("dev.ticketpool.messaging..")
          .and(not(belongToAnyOf(Envelope.class, EnvelopeCodec.class, MalformedMessageException.class, Text.class))));

  @ArchTest
  static final ArchRule webDoesNotTouchMessaging = noClasses()
      .that().resideInAPackage("dev.ticketpool.realtime.web..")
      .should().dependOnClassesThat(resideInAPackage("dev.ticketpool.realtime.messaging..")
          .or(resideInAPackage("dev.ticketpool.messaging..").and(not(belongToAnyOf(Text.class)))));

  @ArchTest
  static final ArchRule webHasClasses = packageHasClasses("dev.ticketpool.realtime.web..");

  @ArchTest
  static final ArchRule appNeverReadsClockOrRandomness = noClasses()
      .that().resideInAPackage("dev.ticketpool.realtime.app..")
      .should().callMethodWhere(target(name("now")).and(target(owner(resideInAPackage("java.time..")))))
      .orShould().callMethod(InstantSource.class, "system")
      .orShould().callMethod(System.class, "currentTimeMillis")
      .orShould().callMethod(System.class, "nanoTime")
      .orShould().callMethod(UUID.class, "randomUUID")
      .orShould().callMethod(Math.class, "random")
      .orShould().dependOnClassesThat(belongToAnyOf(Clock.class, Random.class, SecureRandom.class, ThreadLocalRandom.class));
}
