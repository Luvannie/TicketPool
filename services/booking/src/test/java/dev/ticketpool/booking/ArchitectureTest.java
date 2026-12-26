package dev.ticketpool.booking;

import static com.tngtech.archunit.base.DescribedPredicate.not;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.belongToAnyOf;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.equivalentTo;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAPackage;
import static com.tngtech.archunit.core.domain.JavaClass.Predicates.resideInAnyPackage;
import static com.tngtech.archunit.core.domain.JavaCall.Predicates.target;
import static com.tngtech.archunit.core.domain.properties.HasName.Predicates.name;
import static com.tngtech.archunit.core.domain.properties.HasOwner.Predicates.With.owner;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;
import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingEvent;
import dev.ticketpool.booking.app.BookingState;
import dev.ticketpool.booking.app.Command;
import dev.ticketpool.booking.app.DeadlineRule;
import dev.ticketpool.booking.app.Outcome;
import dev.ticketpool.booking.app.Saga;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.app.SagaTimeouts;
import dev.ticketpool.booking.app.Transition;
import dev.ticketpool.messaging.Text;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.InstantSource;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@AnalyzeClasses(packages = "dev.ticketpool.booking", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

  /** Text là hàm cắt chuỗi thuần của thư viện; mọi chỗ cắt chuỗi của booking phải dùng nó (ADR 0009, sau review đối kháng), nên đây là chỗ duy nhất app được chạm vào thư viện. */
  private static final DescribedPredicate<JavaClass> MESSAGING_LIBRARY_EXCEPT_TEXT =
      resideInAnyPackage("dev.ticketpool.messaging..").and(not(equivalentTo(Text.class))).as("the messaging library except Text");

  @ArchTest
  static final ArchRule doesNotDependOnOtherServices = noClasses()
      .that().resideInAPackage("dev.ticketpool.booking..")
      .should().dependOnClassesThat().resideInAnyPackage(
          "dev.ticketpool.gateway..", "dev.ticketpool.catalog..", "dev.ticketpool.inventory..",
          "dev.ticketpool.payment..", "dev.ticketpool.notification..", "dev.ticketpool.waitingroom..",
          "dev.ticketpool.realtime..");

  @ArchTest
  static final ArchRule onlyPersistenceTouchesGeneratedJooqCode = noClasses()
      .that().resideOutsideOfPackages("..booking.persistence..", "..booking.jooq..")
      .should().dependOnClassesThat().resideInAPackage("..booking.jooq..");

  @ArchTest
  static final ArchRule appIsFreeOfJooqKafkaAndMessaging = noClasses()
      .that().resideInAPackage("..booking.app..")
      .should().dependOnClassesThat(
          resideInAnyPackage("org.jooq..", "org.springframework.kafka..", "org.apache.kafka..", "..booking.messaging..")
              .or(MESSAGING_LIBRARY_EXCEPT_TEXT));

  /** Các kiểu của saga (kể cả lớp lồng): hàm thuần, chỉ biết JDK và nhau; các lớp dịch vụ của app sau này không thuộc tập này. */
  private static final DescribedPredicate<JavaClass> SAGA_TYPES = belongToAnyOf(Saga.class, SagaInput.class, SagaTimeouts.class,
      Transition.class, Booking.class, BookingState.class, BookingEvent.class, Command.class, DeadlineRule.class, Outcome.class)
      .as("are saga types");

  /** Mảng (values(), tham số `Command...`) được xét theo kiểu phần tử. */
  private static final DescribedPredicate<JavaClass> JDK_CORE_OR_SAGA_TYPES = new DescribedPredicate<>(
      "are the plain JDK core (java.lang, java.util, java.time) or saga types, arrays judged by their element type") {
    @Override
    public boolean test(JavaClass target) {
      return resideInAnyPackage("java.lang..", "java.util", "java.time..").or(SAGA_TYPES).test(target.getBaseComponentType());
    }
  };

  @ArchTest
  static final ArchRule sagaTypesKnowOnlyTheJdkCoreAndEachOther = classes()
      .that(SAGA_TYPES)
      .should().onlyDependOnClassesThat(JDK_CORE_OR_SAGA_TYPES);

  @ArchTest
  static final ArchRule sagaTypesNeverReadTheClockOrRandomness = noClasses()
      .that(SAGA_TYPES)
      .should().callMethodWhere(target(name("now")).and(target(owner(resideInAPackage("java.time..")))))
      .orShould().callMethod(System.class, "currentTimeMillis")
      .orShould().callMethod(System.class, "nanoTime")
      .orShould().callMethod(UUID.class, "randomUUID")
      .orShould().dependOnClassesThat(belongToAnyOf(Clock.class, InstantSource.class, Random.class, SecureRandom.class, ThreadLocalRandom.class));

  @ArchTest
  static final ArchRule messagingUsesAppOnly = noClasses()
      .that().resideInAPackage("..booking.messaging..")
      .should().dependOnClassesThat().resideInAnyPackage("..booking.persistence..", "..booking.jooq..")
      .allowEmptyShould(true);

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary = noClasses()
      .that().resideOutsideOfPackages("..booking.messaging..", "..booking.config..")
      .should().dependOnClassesThat(resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..").or(MESSAGING_LIBRARY_EXCEPT_TEXT));

  @ArchTest
  static final ArchRule webDoesNotTouchPersistence = noClasses()
      .that().resideInAPackage("..booking.web..")
      .should().dependOnClassesThat().resideInAPackage("..booking.persistence..")
      .allowEmptyShould(true);
}
