package dev.ticketpool.inventory;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.inventory", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.inventory..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.booking..",
          "dev.ticketpool.payment..", "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule onlyPersistenceTouchesGeneratedJooqCode = noClasses()
      .that().resideOutsideOfPackages("..inventory.persistence..", "..inventory.jooq..")
      .should().dependOnClassesThat().resideInAPackage("..inventory.jooq..");

  @ArchTest
  static final ArchRule appIsFreeOfJooqWebAndHttp = noClasses()
      .that().resideInAPackage("..inventory.app..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "org.jooq..", "..inventory.web..", "..inventory.client..", "org.springframework.web..");

  @ArchTest
  static final ArchRule webUsesAppNotPersistence = noClasses()
      .that().resideInAPackage("..inventory.web..")
      .should().dependOnClassesThat().resideInAPackage("..inventory.persistence..");

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary = noClasses()
      .that().resideOutsideOfPackages("..inventory.messaging..", "..inventory.config..")
      .should().dependOnClassesThat().resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..", "dev.ticketpool.messaging..");

  @ArchTest
  static final ArchRule appDoesNotKnowAboutMessaging = noClasses()
      .that().resideInAPackage("..inventory.app..")
      .should().dependOnClassesThat().resideInAPackage("..inventory.messaging..");

  @ArchTest
  static final ArchRule messagingUsesAppOnly = noClasses()
      .that().resideInAPackage("..inventory.messaging..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "..inventory.persistence..", "..inventory.web..", "..inventory.client..", "..inventory.jooq..");
}
