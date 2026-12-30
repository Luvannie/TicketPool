package dev.ticketpool.notification;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.notification", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.notification..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.inventory..", "dev.ticketpool.payment..",
          "dev.ticketpool.booking..", "dev.ticketpool.realtime..", "dev.ticketpool.waitingroom..");

  /** The relay needs an outbox table and its error handler would copy addresses to a dead-letter topic (ADR 0014, V3). */
  @ArchTest
  static final ArchRule theOutboxHalfOfTheLibraryIsNotUsed = noClasses()
      .that().resideInAPackage("dev.ticketpool.notification..")
      .should().dependOnClassesThat().haveNameMatching(
          "dev\\.ticketpool\\.messaging\\.(MessagingConfiguration|Outbox.*|KafkaOutboxPublisher|DegradingDeadLetterRecoverer)");
}
