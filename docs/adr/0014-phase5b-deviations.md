# ADR 0014 – Phase 5b: deviations, measurements, limits

Status: in progress. Design: ADR 0012 section 4 (D17 to D22). Plan: docs/superpowers/plans/2026-12-30-phase5b-notification.md.

## Deviations from ADR 0012 and the spec

V1 to V7 of the plan, each with what the implementation finally did.

## Measured numbers

Baseline of Task 0, then test counts, memory and timings per task.

### Baseline (Task 0, measured 2026-12-30, branch feat/phase5b-notification at 42ac76d, core profile up)

Working tree clean (the plan is already committed in b73069d).

`docker ps --filter name=ticketpool-`: payment, realtime (healthy), booking, gateway, seat-inventory, event-catalog, kafka (healthy), keycloak, postgres (healthy), redis (healthy); all up about an hour. No notification container yet.

`docker stats --no-stream` (one sample, MemUsage / limit):

| Container | Memory | Limit |
|---|---|---|
| payment | 348.1 MiB | 512 MiB |
| realtime | 271.2 MiB | 512 MiB |
| booking | 354.8 MiB | 512 MiB |
| gateway | 258 MiB | 512 MiB |
| seat-inventory | 359.1 MiB | 512 MiB |
| event-catalog | 323.4 MiB | 512 MiB |
| kafka | 523.2 MiB | 768 MiB |
| keycloak | 536.3 MiB | 900 MiB |
| postgres | 130.3 MiB | 384 MiB |
| redis | 10.4 MiB | 128 MiB |

Database `notify` exists in the running Postgres. `grep -c "COPY .*pom.xml" services/*/Dockerfile`: 8 in each of booking, event-catalog, gateway, payment, realtime, seat-inventory.

### Test counts (measured, `mvnq` output; `-pl services/notification -am`)

| After | messaging | notification | longest log line |
|---|---|---|---|
| Task 1 (log n1b) | 62 | 5 (Architecture 2, Security 2, Drift 1) | 538 |
| Task 2 (log n2b) | 62 | 38 (+ EmailAddress 21, Ticket 1, DeliveryPolicy 11) | 538 |
| Task 3 (log n3b) | 62 | 47 (+ NotificationRepository 9) | 538 |

The limit of the plan is 100000 per line; the longest line comes from messaging's own tests, not from notification.

## Tasks

One heading per task: what was red and why, the teeth and their real result, what differed from the plan.

### Task 0

The plan file was already committed in b73069d, so the commit holds only this file (subject without "the plan"). Baseline above.

### Task 1: module skeleton

- **Red, measured:** with `src/main` moved aside the run failed, but not where the plan says. jOOQ codegen did not fail on a missing migration directory: it generated nothing (log: "Tables fetched: 0"). The failures were runtime: `SecurityTest` and `MessagingSchemaDriftTest` "Unable to find a @SpringBootConfiguration", and both `ArchitectureTest` rules failed with ArchUnit's empty-subject check (`verifyNoEmptyShouldIfEnabled`). The Dockerfile gate was red before the fix as the plan says: six files named, exit 1.
- **Green, measured:** messaging 62, notification 5.
- **Teeth, all red as the plan says, each restored and byte-identical afterwards:** booking Dockerfile line deleted -> `check-dockerfile-modules.sh` exit 1 and names the file; `@Import(MessagingConfiguration)` -> `theOutboxHalfOfTheLibraryIsNotUsed`; `varchar(90)` -> `MessagingSchemaDriftTest`; `anyRequest().permitAll()` -> `aTicketRequiresAToken`; health matcher deleted -> `healthIsOpenWithoutAToken`.
- **Stray-class mutation: the first attempt stayed green, for a reason in the mutation, not in the test.** `static final String X = "x"` in `dev.ticketpool.booking.Stray`, read from `SecurityConfig`, is a compile-time constant: javac inlines it, so the bytecode has no reference to `Stray` and ArchUnit has nothing to see. With a real dependency (`new dev.ticketpool.booking.Stray()`) `doesNotDependOnOtherServices` goes red. A rule that checks bytecode cannot see an inlined constant; this is a known limit of the check, not a hole worth closing in this phase.

### Task 2: pure domain

- **Red, measured:** compile errors ("cannot find symbol") in `DeliveryPolicyTest`.
- **Green, measured:** 33 tests (EmailAddress 21, Ticket 1, DeliveryPolicy 11); notification module 38.
- **Teeth, 11 of 11 red, each restored:** `find()` instead of `matches()` -> 6 cases of `anythingElseIsNoRecipient` (including `\r\nBcc`); `<=` in `onClaim` -> `aClaimNumbers...`; `backoff.get(0)` -> 4 CSV rows; `toString` deleted -> `theAddressIsNeverPrinted`; `MAX_LENGTH = 255` -> `theColumnLengthIsTheLimit`; apostrophe removed -> `anOrdinaryAddressIsUsable` row 3; `toUpperCase` removed -> `TicketTest`; `initial` always PENDING -> its test; `<=` in `onResult` -> `theSixthFailureIsTheLast` (an ERROR, `ArrayIndexOutOfBoundsException: Index 5 out of bounds for length 5` from `backoff.get(5)`, not an assertion failure); Delivered refused on the last attempt -> `aDeliveredMailIsSentOnAnyAttempt` row 2; positive-delay check removed -> `aDelayMustBePositive`.

### Task 3: table and repository

- **Red, measured:** compile error, package `dev.ticketpool.notification.persistence` does not exist.
- **Green, measured:** 9 tests; notification module 47.
- **Teeth, 8 of 8 red, each restored:** `.skipLocked()` removed -> `aLockedRowIsSkippedNotWaitedFor` (an ERROR: `TimeoutException` after 6.2 s, the 5 s `orTimeout`); `giveUp` unfenced -> `aLateFailureOfAnOlderAttemptIsIgnoredButALateSuccessWins`; lease condition removed from `lockNextDue` -> `aLeasedRowIsDueAgainOnlyAfterTheLeaseExpires`; `onConflict().doNothing()` removed -> `aSecondInsertForTheSameBookingChangesNothing` (an ERROR: `DuplicateKeyException`, `notification_pkey` violated); `CONTACT_EMAIL` no longer cleared in `end` -> four tests, `violates check constraint "notification_check"` (`aPendingRow...`, `aLateFailure...`, `theDatabaseRefuses...`, `aFailedRow...`); first check of V1 deleted -> `theDatabaseRefusesAnAddressOutsidePending`; `after(Duration.ZERO)` in `scheduleRetry` -> `aRetryIsDueOnlyAfterItsDelay`; `insert` always PENDING -> `aBookingWithoutAnAddress...` (an ERROR: `violates check constraint "notification_check"`).
- The mutation of `insert` needs a longer anchor than the plan's text: `.set(NOTIFICATION.STATE, state.name())` occurs in `insert` and in `end`. The first try matched twice and was not run; the second used the preceding `SEATS` line.

## Known limits

- A crash between send and mark sends one mail twice (at-least-once). The inbox does not cover it.

## Review rounds

## Not verified

- Tasks 0 to 3 only: the `docker build` of the new notification image and of the six edited Dockerfiles (only `scripts/check-dockerfile-modules.sh` ran), and the new workflow `.github/workflows/notification.yml` with its trivy step (a `sed` copy of realtime's, never run on GitHub).
