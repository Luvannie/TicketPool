package dev.ticketpool.catalog;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "dev.ticketpool.catalog", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.catalog..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.inventory..",
          "dev.ticketpool.booking..", "dev.ticketpool.payment..",
          "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule webUsesAppNotEntities = noClasses()
      .that().resideInAPackage("..catalog.web..")
      .should().dependOnClassesThat().resideInAPackage("..catalog.domain..");

  @ArchTest
  static final ArchRule appDoesNotKnowWeb = noClasses()
      .that().resideInAPackage("..catalog.app..")
      .should().dependOnClassesThat().resideInAnyPackage("..catalog.web..", "org.springframework.web..");
}
