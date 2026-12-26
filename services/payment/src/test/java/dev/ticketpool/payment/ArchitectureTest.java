package dev.ticketpool.payment;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.payment", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.payment..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.inventory..",
          "dev.ticketpool.booking..", "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule onlyPersistenceTouchesGeneratedJooqCode = noClasses()
      .that().resideOutsideOfPackages("..payment.persistence..", "..payment.jooq..")
      .should().dependOnClassesThat().resideInAPackage("..payment.jooq..");

  @ArchTest
  static final ArchRule appIsFreeOfJooqKafkaAndMessaging = noClasses()
      .that().resideInAPackage("..payment.app..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "org.jooq..", "org.springframework.kafka..", "org.apache.kafka..", "dev.ticketpool.messaging..", "..payment.messaging..");

  @ArchTest
  static final ArchRule messagingUsesAppOnly = noClasses()
      .that().resideInAPackage("..payment.messaging..")
      .should().dependOnClassesThat().resideInAnyPackage("..payment.persistence..", "..payment.jooq..");

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary = noClasses()
      .that().resideOutsideOfPackages("..payment.messaging..", "..payment.config..")
      .should().dependOnClassesThat().resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..", "dev.ticketpool.messaging..");
}
