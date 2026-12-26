package dev.ticketpool.payment;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import dev.ticketpool.messaging.Text;

@AnalyzeClasses(packages = "dev.ticketpool.payment", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  /** Text là hàm cắt chuỗi thuần của thư viện; mọi chỗ cắt chuỗi của payment phải dùng nó (ADR 0009, sau review đối kháng), nên đây là chỗ duy nhất app được chạm vào thư viện. */
  private static final DescribedPredicate<JavaClass> MESSAGING_LIBRARY_EXCEPT_TEXT =
      resideInAnyPackage("dev.ticketpool.messaging..").and(not(equivalentTo(Text.class))).as("the messaging library except Text");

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
      .should().dependOnClassesThat(
          resideInAnyPackage("org.jooq..", "org.springframework.kafka..", "org.apache.kafka..", "..payment.messaging..")
              .or(MESSAGING_LIBRARY_EXCEPT_TEXT));

  @ArchTest
  static final ArchRule messagingUsesAppOnly = noClasses()
      .that().resideInAPackage("..payment.messaging..")
      .should().dependOnClassesThat().resideInAnyPackage("..payment.persistence..", "..payment.jooq..");

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary = noClasses()
      .that().resideOutsideOfPackages("..payment.messaging..", "..payment.config..")
      .should().dependOnClassesThat(resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..").or(MESSAGING_LIBRARY_EXCEPT_TEXT));
}
