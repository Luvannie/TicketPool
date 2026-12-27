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
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.methods;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noFields;

import com.tngtech.archunit.base.DescribedPredicate;
import com.tngtech.archunit.core.domain.JavaCall;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaField;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;
import dev.ticketpool.booking.app.Booking;
import dev.ticketpool.booking.app.BookingEvent;
import dev.ticketpool.booking.app.BookingOutbox;
import dev.ticketpool.booking.app.BookingState;
import dev.ticketpool.booking.app.Command;
import dev.ticketpool.booking.app.DeadlineRule;
import dev.ticketpool.booking.app.LockedBooking;
import dev.ticketpool.booking.app.Outcome;
import dev.ticketpool.booking.app.Saga;
import dev.ticketpool.booking.app.SagaInput;
import dev.ticketpool.booking.app.SagaRunner;
import dev.ticketpool.booking.app.SagaTimeouts;
import dev.ticketpool.booking.app.Transition;
import dev.ticketpool.messaging.OutboxWriter;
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
      .should().dependOnClassesThat().resideInAnyPackage("..booking.persistence..", "..booking.jooq..");

  @ArchTest
  static final ArchRule onlyMessagingAndConfigTouchKafkaAndTheMessagingLibrary = noClasses()
      .that().resideOutsideOfPackages("..booking.messaging..", "..booking.config..")
      .should().dependOnClassesThat(resideInAnyPackage("org.springframework.kafka..", "org.apache.kafka..").or(MESSAGING_LIBRARY_EXCEPT_TEXT));

  @ArchTest
  static final ArchRule webDoesNotTouchPersistence = noClasses()
      .that().resideInAPackage("..booking.web..")
      .should().dependOnClassesThat().resideInAPackage("..booking.persistence..");

  /** Controller mỏng: mọi quyết định ở BookingService, nên web không chạm cổng outbox, bằng chứng khóa hay bộ chạy saga (OutboxWriter đã bị luật bên dưới chặn). */
  @ArchTest
  static final ArchRule webDoesNotWriteTheOutboxOrRunTheSaga = noClasses()
      .that().resideInAPackage("..booking.web..")
      .should().dependOnClassesThat().belongToAnyOf(BookingOutbox.class, LockedBooking.class, SagaRunner.class, Saga.class);

  private static final String OUTBOX_BOOKING_OUTBOX = "dev.ticketpool.booking.messaging.OutboxBookingOutbox";
  private static final String LOCKED_IMPLEMENTATION = "dev.ticketpool.booking.persistence.BookingRepository$Locked";
  /** Kết quả của insert mang LockedBooking ra khỏi repository: đây là chỗ DUY NHẤT một record được giữ nó như một thành phần. */
  private static final String INSERT_CREATED = "dev.ticketpool.booking.persistence.BookingRepository$InsertResult$Created";

  /** Lệnh và sự kiện chỉ đi qua cổng BookingOutbox (nhận LockedBooking); không ai khác được ghi outbox. */
  @ArchTest
  static final ArchRule onlyOutboxBookingOutboxTouchesTheOutboxWriter = noClasses()
      .that().doNotHaveFullyQualifiedName(OUTBOX_BOOKING_OUTBOX)
      .should().dependOnClassesThat().belongToAnyOf(OutboxWriter.class);

  /** Cặp của luật trên: nếu lớp được đổi tên thì luật trên đúng một cách rỗng, luật này đỏ. */
  @ArchTest
  static final ArchRule outboxBookingOutboxIsTheClassThatWritesTheOutbox = classes()
      .that().haveFullyQualifiedName(OUTBOX_BOOKING_OUTBOX)
      .should().dependOnClassesThat().belongToAnyOf(OutboxWriter.class);

  /** Lambda không cài được LockedBooking (hai phương thức trừu tượng), nên chỉ lớp lồng Locked của repository còn là cách tạo nó. */
  @ArchTest
  static final ArchRule onlyTheRepositoryImplementsLockedBooking = classes()
      .that().implement(LockedBooking.class)
      .should().haveFullyQualifiedName(LOCKED_IMPLEMENTATION);

  private static final ArchCondition<JavaField> HOLD_A_LOCKED_BOOKING = new ArchCondition<>("hold a LockedBooking, directly or as a type argument") {
    @Override
    public void check(JavaField field, ConditionEvents events) {
      boolean holds = field.getAllInvolvedRawTypes().stream().anyMatch(type -> type.isAssignableTo(LockedBooking.class));
      events.add(new SimpleConditionEvent(field, holds, field.getFullName() + (holds ? " holds" : " does not hold") + " a LockedBooking"));
    }
  };

  /** Một LockedBooking sống trong một transaction: giữ nó làm trường là giữ một khóa đã hết hạn (kể cả trong Optional hoặc List). */
  @ArchTest
  static final ArchRule noFieldHoldsALockedBooking = noFields()
      .that().areDeclaredInClassesThat().doNotHaveFullyQualifiedName(INSERT_CREATED)
      .should(HOLD_A_LOCKED_BOOKING);

  @ArchTest
  static final ArchRule everyBookingOutboxMethodTakesALockedBookingFirst = methods()
      .that().areDeclaredIn(BookingOutbox.class).and().arePublic()
      .should(new ArchCondition<JavaMethod>("take a LockedBooking as their first parameter") {
        @Override
        public void check(JavaMethod method, ConditionEvents events) {
          var parameters = method.getRawParameterTypes();
          boolean ok = !parameters.isEmpty() && parameters.get(0).isEquivalentTo(LockedBooking.class);
          events.add(new SimpleConditionEvent(method, ok, method.getFullName() + (ok ? " takes" : " does not take") + " a LockedBooking first"));
        }
      });
}
