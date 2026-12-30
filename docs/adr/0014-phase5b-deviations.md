# ADR 0014 – Phase 5b: deviations, measurements, limits

Status: implemented; review rounds 1 (backend and edge) and 2 done; CI on GitHub not yet run. Tasks 0 to 15 were followed by three adversarial reviews: see "Review round 1 (backend)", "Review round 1 (edge)", "Final gate after review round 1" and "Review round 2". The task sections below describe the code as it was when each task ended; where round 1 changed a number, a note says so. Design: ADR 0012 section 4 (D17 to D22). Plan: docs/superpowers/plans/2026-12-30-phase5b-notification.md.

## Deviations from ADR 0012 and the spec

V1 to V7 of the plan, each with what the implementation finally did.

### V1: the claim follows HoldRepository, not the deadline job

As the plan says. `NotificationRepository.lockNextDue` locks one due row with `FOR UPDATE SKIP LOCKED`; removing `skipLocked()` turns `aLockedRowIsSkippedNotWaitedFor` red (Task 3).

### V2: what a start and a restart lose (D18), result of Task 5

ADR 0012 D18 called the records produced during a restart before the first commit "lost by design". The plan found in the spring-kafka 4.2.1 bytecode that `assignmentCommitOption` defaults to `LATEST_ONLY_NO_TX`, which commits `position()` of every assigned partition without a committed offset when `auto-offset-reset=latest` and auto-commit is off. The loss is then avoidable without any setting. Task 5 test 2 is the arbiter. **Result (measured):**

- Test 2 `aBookingConfirmedWhileTheServiceIsDownIsMailedOnceEvenIfTheGroupNeverSawTraffic` is green: 2 of 2 runs of the committed test (logs n5 and n5full). The group has 3 committed offsets after the first start, so the second start resumes from them and takes the booking sent in between.
- With `AssignmentCommitOption.NEVER` both tests of the class are red, in `KafkaGroup.awaitCommitted` (`ConditionTimeout`, 60 s): the group never reaches 3 committed offsets. That shows the commit comes from the default option, but not yet a lost booking, because the test stops before it sends one. A throwaway probe (not committed) with `NEVER`, a 3 s wait after the assignment and then the same restart: the booking was lost 3 of 3 times (`ConditionTimeout` after 15 s). The same probe with the default option: kept 3 of 3.
- So the plan's claim holds: no setting is needed. The bytecode reading itself was not repeated here; what was measured is the effect (offsets present or absent, booking taken or lost).

What is still lost, with its evidence:

1. **A booking confirmed while the service is down, if the very first start was stopped between the partition assignment and the assignment callback (measured, 3 of 6).** A throwaway probe closed the application as soon as `getAssignedPartitions()` showed 3 partitions, with no wait for a commit, and then sent a booking and started again: 3 of 6 repetitions lost the booking, 3 of 6 kept it. In each of the 3 lost runs the log of the first start has no "partitions assigned" line (only "partitions revoked", "Consumer stopped"); in each of the 3 kept runs it has one. Cause (inferred): the consumer reports its assignment through `getAssignedPartitions()` before the rebalance callback runs, and that callback is what logs the line and commits the position; a stop in between commits nothing, and the next start has no offset and applies `latest`. The width of the window was not measured. This is why the test waits for the commit (`KafkaGroup.awaitCommitted`) and not for the assignment: the assignment alone is not proof of a commit.
2. **Records produced before the group's first assignment ever (measured as a rule, not as a rate).** Test 1 `theFirstStartDoesNotMailBookingsOfThePast` is green and shows by design that a record sitting in the topic before the first start is passed over. On a fresh stack a booking that confirms before notification got its partitions is lost the same way. The plan quotes "booking measured 0.2 to 1.0 s for a topic that appears late" (a figure of booking, not repeated here).
3. **The backlog, if the group's offsets expire (inferred, not tested).** The broker default is 7 days without a member; after that the group has no offset and `latest` applies again.

### V3: no outbox, no relay, no dead-letter topic (Task 4)

`config/MessagingWiring.java` declares `EnvelopeCodec`, `Inbox` and an own `DefaultErrorHandler` (1 s doubling to 30 s, for ever) and does not import the library's `MessagingConfiguration`. `ArchitectureTest.theOutboxHalfOfTheLibraryIsNotUsed` (Task 1) stays green with the new classes (module run n4full). Failed records are logged with coordinates only and skipped; nothing is copied to a `booking.events.DLT`.

### V4: the ticket code comes from a random id

As the plan says. Booking ids are version 4 UUIDs, so `TP-` and the first 8 hex digits are random. The code is a label, never a credential, and nothing checks that two bookings do not share one.

### V7: only `processed_messages` is copied from the library

As the plan says. `V2__messaging.sql` holds that table alone, and `MessagingSchemaDriftTest` compares it with the library (`varchar(90)` turns it red, Task 1).

### V8: an accepted mail was reported as a timeout (found in Task 7)

Not in the plan. A server that answered 250 to the end of the data and then never answered QUIT made the plan's `SmtpMailSender` return `Refused[SMTP_TIMEOUT]`, which the delivery job retries: a delivered mail could go out up to six times. Measured by a test added in Task 7 (red on the plan's code). Fixed locally with `closeFailedAfterSending` in `SmtpMailSender` (a `MailSendException` without any failed message is `Delivered`). Reasoning, bytecode evidence and tooth: Task 7 below. The controller should read that diff: it changes what the SMTP sender reports.

### V5: admin access is proven with stub tokens only (Task 8)

The realm has the role `admin` and no user with it (plan V5). The tests use a stub decoder (`Tokens`, "admin" is sub `root` with the role) behind the real `realmRoleConverter`. Measured: an admin reads any existing ticket and gets the usual 404 for a missing one. No real token with the role exists to try. Task 8 below.

### V6: the 404 of the ticket endpoint (Task 8)

The plan's V6 holds and is now compared where a client sees it: a token of someone else, a booking that does not exist, a booking the service heard of but never stored, a token without `sub`, an id that is not a UUID, an id of 4000 characters and an e-mail address as id give one answer, over the status line, every header but Date and the body, for GET and HEAD on a raw socket. Outside that rule: a blank id is a 400 (as in booking), and Tomcat and the firewall answer before the application for some paths (a table in Task 8). Task 8 below.

### V9: two findings of Task 8 that the plan did not foresee

(a) The `RequestRejectedException` handler of `ProblemAdvice` is unreachable from this controller: it reads no header, and the one header the application reads (`Accept`) is read first by the filter chain, which answers 400 itself. Kept as in the plan, untested. (b) Tomcat logs the first rejected header line of each process at INFO with its value; for a bad byte in `Authorization` that would be the sender's own token (inferred, not sent). Not fixed (one option: the level of `Http11Processor`). Both need the controller's decision. Task 8 below. **Decided in review round 1:** (a) deleted (F7); (b) measured with a bad `Authorization` and fixed (F8). Also not changed: `Accept: application/problem+json` only gets the ticket labelled as problem+json, and `GET /error` with a token is a 500 from Boot's own controller.

### V10: the plan's dead-letter check could not go red (Task 9)

The plan lists the topics of the test broker for a name ending in `.DLT` in a class that starts no listener, on a broker that does not create topics: the list is empty whatever the code does. Replaced by a check in `BookingEventsKafkaTest` that creates the topic and requires its end offsets to stay at 0 through the poison records (mutation shown red). Task 9 below.

### V11: the ticket panel sits after the "back" link, not before it (found in Task 13)

The plan renders `TicketPanel` above `presentation.next` (the link "Về danh sách sự kiện"). In a real browser a double click on "Thử lấy lại vé" then left the booking page. **Measured** with a throwaway Playwright probe on the dev server (scratchpad, not committed; 1 of 1 run): the text of `main` after the double click was the event list. **Inferred** cause (the pointer position was not recorded): the first click replaces the panel by a new one with the loading text and no retry button, the link below moves up under the pointer, and the second click follows it to `/`. The same probe on "Xem vé" stayed on the page (the section that replaces that button is taller, so the link moves down). jsdom has no layout, so no test of the plan could see this.

Fix, test first: the panel is rendered after the link, so no control follows it and none can move under a click on its buttons. `keeps the ticket panel last on the page, so no link can move under a double click on its buttons` (BookingPage.test.tsx) was red on the plan's placement (`expected <a href="/"> to be <button>`) and is green after the move. The probe after the move: the page stayed, "Đang lấy vé…" showed, 1 live request plus 1 aborted. The test checks the DOM order only, not pixels; a later layout that puts a control after the panel, or inside it below the retry button, is what it forbids.


### V12: a 500 of the gateway right after notification was recreated (Task 14)

Seen once while the script was run against a freshly recreated container; the script waits for the route now, the gateway is unchanged. Task 14 below.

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
| Task 4 (log n4full) | 62 | 63 (+ BookingEventHandler 14, BookingEventsKafka 2) | 538 |
| Task 5 (log n5full) | 62 | 65 (+ StartOffset 2) | 538 |
| Task 6 (log n6full) | 62 | 82 (+ TicketMail 2, NotificationProperties 1, Senders 4, DeliveryService 9, DeliveryScheduler 1) | 538 |
| Task 7 (log n7full) | 62 | 89 (+ SmtpMailSender 7) | 538 |
| Task 8 (log n8full) | 62 | 143 (+ TicketApi 12, TicketWire 40, Architecture +2) | 538 |
| Task 9 (log n9full) | 62 | 145 (+ Privacy 2) | 538 |
| Task 10 (log n10full, booking in the same run: 563) | 62 | 148 (+ BookingEventsPact 3) | 639 |

The limit of the plan is 100000 per line; the longest line comes from messaging's own tests, not from notification.

Web, Task 13 (vitest, measured): 662 tests in 31 files, 649 before; longest line of the log 131. Typecheck, lint and build exit 0.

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

### Task 4: consumer of booking.events

- **Red, measured:** compile error, package `dev.ticketpool.notification.messaging` does not exist (`BookingEventHandlerTest`). Log n4red.
- **Green, measured:** 16 tests (`BookingEventHandlerTest` 14, `BookingEventsKafkaTest` 2) at the first run after the implementation; notification module 63.
- **Log of the retry test, read once (measured):** one WARN `booking.events record waits for the database partition=2 offset=0 error=BadSqlGrammarException`, then spring-kafka's INFO `Record in retry and not yet recovered` with no text after it, then the rebalance lines of the container stopping. `grep -c "zz-"` and `grep -c "example.test"` over the whole log of the run: 0 and 0. The four poison records give four WARN lines with partition, offset and `MalformedMessageException` only.
- **Teeth, 9 of 9 red, each restored byte-identical (checked by comparing the file after the run); mutation 3 needed a second form to reach the address assertion:**
  1. first `catch` throws `EventNotProcessedException` instead of the WARN -> `poisonRecordsAre...PartitionMovesOn`: red as a `ConditionTimeout` in `awaitRow` (60 s; the partition stops on the first bad record), not as an assertion.
  2. `DataAccessException` branch without its `throw` -> `aDatabaseFailureIsRetried...`: `ConditionTimeout` in `awaitRow` (60 s; the record is skipped, the row never appears). Differs from the plan's "swap the branch for the WARN branch": a multi-catch of `DataAccessException` with `DataIntegrityViolationException` would not be allowed by Java (inferred, not tried), so the mutation removes the `throw`.
  3. `e.getMessage()` and `record.value()` added to the WARN (the plan's mutation) -> `poisonRecordsAre...`: assertion failure at line 48, the length check `hasSizeLessThan(400)` (the whole envelope makes the WARN longer than 400). The address assertion on line 49 was not reached, so this run does not prove it. A second mutation, a separate `log.warn("probe {}", record.value())` before the original WARN (log n4m3b), leaves lines 47 and 48 green and goes red at line 49, `doesNotContain(secret)` (measured).
  4. `firstDelivery(...)` replaced by `true` -> `theSameMessageTwiceIsOneRow` and also `anotherMessageForTheSameBookingIsANoOp` (both on `processed_messages`, which stays empty).
  5. `@JsonDeserialize(using = LenientTextDeserializer.class)` removed -> case [7] (`{"a":1}`) of `anUnusableAddress...`, as an error (`MalformedMessageException: Payload of BookingConfirmed does not match`), the other six cases stay green.
  6. `.onConflict(...).doNothing()` removed -> `anotherMessageForTheSameBookingIsANoOp`, an error (`DuplicateKeyException`).
  7. "BookingFailed" removed from the ignored case -> one case of `theOtherThreeEventsAreIgnored`, an error (`MalformedMessageException: Unknown event type`).
  8. `isISOControl` condition removed -> `aRecordWithoutTheFieldsOfATicketIsMalformedAndLeavesNothing` (assertion, line 90: the seat `"A:1:1\r\n"` is accepted).
  9. event id passed as booking id to `Ticket` -> 9 errors, `EmptyResultDataAccessException` in `column(...)` (`aConfirmedBookingBecomes...`, the 7 `anUnusableAddress...` cases and `anotherMessage...`): the row is stored under the wrong id, so the lookup by booking id finds none.
- **Differences from the plan:** the plan's code is transcribed as written; its tests are kept except the two changed above (`theStateOfTheMailDoesNotMatter`, `aDatabaseFailureIsA500WithoutDetail`); one comment in `ProblemAdvice` was reworded (blank id). The ADR 0013 claim "406 before any state change" holds here for media types the endpoint cannot produce, not for `q=0` (table). Admin access is shown with the stub token "admin" (sub `root`) only (V5); a real Keycloak token and the gateway are Tasks 11 and 14.

### Task 5: what a start and a restart lose (D18)

- **Red:** none, as the plan says: the tests describe existing behaviour and need Task 4's code.
- **Green, measured:** 2 tests in 25 s (log n5), 13 s in the full run; notification module 65 (log n5full).
- **Teeth, 2 of 2 red, each restored byte-identical; the first is not red at the line the plan names:**
  1. `auto-offset-reset: earliest` -> both tests red in `KafkaGroup.awaitCommitted` (`ConditionTimeout`, 60 s), not at `containsExactly(fresh)`. Inferred: with `earliest` the container does not commit at the assignment (the option only acts for `latest`), and only the partition that held a record gets a commit, so the group never shows 3 offsets. To see the assertion itself a throwaway probe (not committed) replaced the commit wait by a 3 s sleep: red at `containsExactly(fresh)` with both `old` and `fresh` stored, as the plan says.
  2. `AssignmentCommitOption.NEVER` (bean from the plan) -> both tests red in `awaitCommitted` (`ConditionTimeout`), as the plan says. The lost booking itself was shown with a probe, see V2 above (3 of 3 lost).
- The probes are the source of the V2 numbers; their file was deleted and is not in the commit. They were not run against the shipped test file, only against a copy with the waits replaced.
- **Differences from the plan:** the wording of "what is still lost" in V2 above is from measurements: the window between assignment and callback (3 of 6) is measured, the topic that appears late and the offset expiry are not re-measured.

### Task 6: delivery job, logging sender, failure on demand

- **Red, measured:** compile errors ("cannot find symbol", `package dev.ticketpool.notification.app.NotificationProperties does not exist`) in `TestProperties`, `DeliveryServiceTest`, `DeliverySchedulerTest` (log n6red).
- **Green, measured:** the plan's code compiled as written. First green run of the six classes (TicketMail, NotificationProperties, Senders, DeliveryService, DeliveryScheduler, StartOffset): 19 tests (log n6). Notification module 82 (log n6full); the whole log has 0 hits for `zz-`, `example.test` and `alice@`.
- **Differences from the plan:** (a) the one test the plan names for "no transaction" was strengthened, below; (b) two tests were added (the lease is the configured time counted from the claim; a slow attempt that fails after its lease expired changes nothing) and `DeliverySchedulerTest` got an assertion that the real bean never sends inside a transaction (with a proxy the unit test cannot see); (c) the delay after each failure is checked in the six-failures test; (d) the log tests also refuse the exception text (`cannot mail`); (e) `DeliverySchedulerTest` also scans every meter name and tag value of the context for the address; (f) this commit stages this file, which the plan's `git add` does not list.

**Does the send run with no transaction and no connection held? (care point 1).** The plan's test reads `TransactionSynchronizationManager.isActualTransactionActive()` inside the sender. That flag belongs to the sending thread and to Spring. It was shown, not assumed, to miss two cases (mutations, see below): a plain connection taken from the pool for the duration of the send (flag false, pool shows 1 active) and a send handed to another thread while the claim transaction waits (flag false on that thread, pool 1, Postgres 1 open transaction). The shipped test `aDueMailIsSentOnceWithNoTransactionAndNoConnectionHeld` therefore records four values inside the sender: the Spring flag; `HikariPoolMXBean.getActiveConnections()` (read before any query); the number of other sessions of this database in state `idle in transaction` (`pg_stat_activity`); and the row as another session sees it (`PENDING:1:true`: attempt counted and lease set, so the claim was committed before the send). The last two run on a second thread on purpose: a `JdbcTemplate` call on the sending thread joins that thread's transaction if there is one, and the first version of this test (same thread) showed `openTransactions=0` and a committed-looking claim in the very mutation it was meant to catch. A proxy (`@Transactional` on `runDue` or on the job) cannot be seen by a test that calls `new DeliveryService(...)`; `DeliverySchedulerTest` records the flag in the real bean's sender (a `@Primary` wrapper around the real `mailSender`) and goes red in both proxy mutations. The fencing test also proves that no row lock is held during a send: it expires the lease of a row that is mid-send, with `lock_timeout = 5s`, and would fail on a lock.

**Lease arithmetic and fencing (care point 2).** The lease is `now() + lease` on the Postgres clock, taken in the claim transaction (`now()` is the transaction start, so the time between transaction start and the first byte of the send is already spent; the claim transaction is short). Measured: inside the send the row has between lease - 5 s and lease left (`theLeaseIsTheConfiguredTimeCountedFromTheClaim`, `Duration.ZERO` turns 5 tests red). `NotificationProperties` refuses a lease not longer than `connect + write + 10 x read` (60 s for 5 s each, the lease is 2 min; since review round 1 the read timeout is 30 s, the longest send 310 s and the lease 6 min). That formula bounds a server that goes silent. It does not bound every send, see Task 7. A failure is recorded only for the attempt that made it: `aSlowAttemptThatFailsAfterItsLeaseExpiredChangesNothing` holds attempt 1 mid-send, expires its lease, starts attempt 2, then lets attempt 1 report a timeout: the row stays `PENDING:2`, `last_error` empty, the lease of attempt 2 intact, a third claim finds nothing, and attempt 2 ends `SENT:2`. Dropping the attempt fence of `scheduleRetry` turns exactly this test red.

**Nothing of the address or of an exception text leaves the service (care point 3).** Logged: booking id, attempt, the `FailureCode` name, a class name. Stored in `last_error`: a `FailureCode` name. Metrics: this task adds none; the real job's own `tasks.scheduled.execution` is among the meters of the test context and a scan of every name and tag value for the address found nothing (measured, one run, about 60 meter names; the scan has no tooth of its own, a mutation that puts the address into a tag was not run). Two tests run a sender that throws with the address in its message (`cannot mail zz-delivery@...`) and look at the captured log for the address and for the message.

**Teeth, 20 of 20 red, each restored (checked by comparing the file after the run); one of them re-run, see the two `e.getMessage()` rows:**

| Mutation | Went red |
|---|---|
| send inside the claim transaction (plan) | `aDueMail...NoTransactionAndNoConnectionHeld` on all four values, `aCrashBetween...`, the fencing test (`lock_timeout`) |
| plain connection held during the send, no transaction | the same test, **only** `poolActive=1`; `springTx=false`, so the plan's check alone stays green |
| claim transaction open, send on another thread | the same test on `poolActive`, `openTransactions`, `committedClaim`; `springTx=false` |
| `Duration.ZERO` for the lease (plan) | `aCrashBetween...`, `aDueMail...` (`lease_until > now()` false), the fencing test, `theLease...`, `twoInstances...` |
| `GiveUp` branch of the claim sends instead (plan) | `aCrashInTheLastAttemptEndsInFailedWithoutAnotherSend` |
| `e.getMessage()` logged **instead of** the class name in `DeliveryService.send` (plan) | `anUnexpectedExceptionIsAFailureWithoutItsText`, but on its first link `contains("IllegalStateException")` (the log shows "to contain"), so this run did **not** prove the address check; found on review |
| class name kept and `e.getMessage()` added | the same test on `doesNotContain("zz-delivery")` (measured, log n6t-M11b): this run is the proof |
| `deliverNext` stops after a refusal (plan) | `aMailThatFailsDoesNotHoldBackTheNextOne` (and the fencing test, through the return value) |
| `LEASE_UNTIL` condition removed from `lockNextDue` (plan) | `aCrashBetween...`, the fencing test, `twoInstances...` |
| `maxAttempts() = size() + 2` (plan) | `sixFailures...` (an error), `aCrashInTheLastAttempt...` |
| attempt fence removed from `scheduleRetry` | the fencing test |
| constant 1 s delay for every retry | `sixFailures...` ("the delay after failure 2") |
| `@Transactional` on `deliverDue`, and on `DeliveryService.runDue` | `DeliverySchedulerTest` (a send saw a transaction) |
| catch removed in `DeliveryScheduler` (plan) | `DeliverySchedulerTest` (an error: the line "delivery run failed" never appears) |
| `HtmlUtils.htmlEscape` removed (plan); `<li>` items left out (plan) | `aSeatNameIsTextInTheHtmlPart`; `bothPartsCarryTheCodeAndEverySeat` |
| `<= 0` to `< 0` in `NotificationProperties` (plan) | `theLeaseMustOutliveOneSmtpConversation` |
| `% everyNth == 1` (plan); constant salt (plan); the address in the log of `LoggingMailSender` (plan) | `theFailModesDoWhatTheySay`; `theFingerprintIsStable...`; `theLoggingSenderNamesTheBookingAndNotTheAddress` |

- **Two mutation runs hung, and what that showed (measured).** With "send inside the claim transaction" the first run did not end: the fencing test's `expireLease` waited for ever on the row lock held by the sender's open transaction (stopped after 4 min 45 s). With a `lock_timeout` in `expireLease` the test failed at once, but the thread held in its sender never got its latch released, and the next test's `truncate table notification` waited for that thread's lock for ever (stopped after 9 min; I ended the two forked test JVMs of that run). Both held-sender tests now release their latches in `finally`, and the next mutation run ended normally. A `-Dsurefire.timeout=300` added as a safety net did not stop the second run; why was not investigated.
- The plan's mutation "log `mail.to().value()`" was applied to the fingerprint line of `LoggingMailSender`, the only place that line exists.

**Limits seen while reading the code (not changed, not part of the plan):**

- The job logs one WARN line per interval for as long as a database failure lasts (inferred: the interval is 0.5 s, so about 7 200 lines an hour; the test saw one line, it stops waiting at the first). Each line is a class name only. A "log once per outage" rule would be a change of the plan's test.
- The job runs on Spring's default scheduler, which has one thread (inferred from the Boot default `spring.task.scheduling.pool.size=1`, not measured): one slow send delays every other mail of that instance.

### Task 7: SMTP sender

- **Red, measured:** the five SMTP tests (the plan's four and the QUIT test below) were red for the stated reason, log n7red: the configuration still built the logging sender, so the server saw no mail and the failure cases came back as `Delivered`.
- **Green, measured:** the plan's `SmtpMailSender` compiled as written. Its first run left one test red, the one I added (next paragraph). Notification module 89 (log n7full; 0 hits for `zz-`, `example.test`, `alice@` and `no mailbox` in the whole log; longest line 538).

**Deviation from the plan: a mail the server had accepted came back as a timeout (measured).** A server that answers 250 to the end of the data and then never answers QUIT made the plan's code return `Refused[SMTP_TIMEOUT]` while the server held the mail (test `aServerThatTookTheMailAndNeverAnswersQuitHasDeliveredIt`, red on the plan's code). `JavaMailSenderImpl.doSend` closes the transport in a `finally` and reports a failure of that close as a `MailSendException`; the plan's `codeOf` then found the `SocketTimeoutException` in its causes. A refusal is retried (inferred from `DeliveryPolicy.onResult`, not run end to end against the SMTP sender): up to six copies of a mail that was delivered at once. Fix: `closeFailedAfterSending`, 3 lines, treats a `MailSendException` without any failed message as `Delivered` (it logs a WARN with the class name). Basis, read from the bytecode of `spring-context-support` 7.1.1 (`javap -c`): `doSend` builds a `MailSendException` at five places; four carry the map of failed messages (connection failed, message failures, close failure after message failures, the final one) and only "Failed to close server connection after message sending" carries none. A closed port and a rejected recipient still come back as `SMTP_UNREACHABLE` and `SMTP_REJECTED` with the fix (their tests stay green). Tooth: the branch replaced by `return false` turns exactly that test red.

**Tests added to the plan's (Task 7):** two modes of `FakeSmtpServer` (`QUIT_SILENT`, `DATA_UNCONFIRMED`); `aServerThatTookTheMailButNeverConfirms...`, which pins the limit below (the server has the mail and the sender sees `SMTP_TIMEOUT`); `eachTimeoutIsSetFromItsOwnProperty`, which sets three different values (1111, 2222, 3333 ms), because `TestProperties.smtp` uses 500 ms for all three and a swap would be invisible; a class-level `@Timeout(20 s, SEPARATE_THREAD)` so that a missing timeout is a red test and not a hang; `doesNotContain("no mailbox")` in the rejection test. The only main code written for a test is the package-private `javaMailProperties()`.

**Timeouts (care point 4).** Connect, read and write are set from three separate properties (5 s each by default; since review round 1 the read timeout is 30 s). What is shown, and how:

| | evidence |
|---|---|
| read | measured: a server that never speaks gives `SMTP_TIMEOUT` in under 5 s (test); the same for a server that never confirms the end of the data (a server that never answers QUIT is `Delivered`, see the deviation). Without the property three behavioural tests and the wiring test are red |
| connect | measured with a throwaway probe (not committed): 192.0.2.1 port 25 (documentation range, never routed) with 500 ms gives `SMTP_TIMEOUT` after 518 ms; a plain `Socket.connect` to it with no timeout fails after 21 044 ms on this machine. Only the wiring test guards it, because no portable test can make a connect hang |
| write | inferred from the Jakarta Mail documentation (timer per write call); never exercised, no test can make a write of a small mail block. Only the wiring test guards it |

**What a drip-feeding server can still do.** The read timeout is per read, not per conversation, and so is the write timeout; the connect timeout covers the connect only. A server that sends one byte just under the read timeout resets it for ever. **Measured with a throwaway probe (not committed):** a fake server answering one byte every 300 ms against a 500 ms read timeout gave `Delivered` after 17 573 ms, against 6 s for the lease formula of those settings (`connect + write + 10 x read`). With the defaults (5 s timeouts, formula 60 s, lease 2 min) a server dripping a byte every 4.9 s would hold the conversation for about 59 bytes x 4.9 s = 4.8 minutes (inferred, scaled from the measurement, not run; longer replies make it longer); since review round 1 a byte every 29.9 s would hold it for about 29 minutes against a lease of 6 (inferred the same way). Consequences (inferred): (1) the lease can expire in the middle of a send; a second instance then claims the row and sends the same mail, and the first, when it finishes, records `SENT` (a success wins whatever the attempt) or has its failure ignored by the attempt fence: at-least-once again, not a lost mail, with one exception: if the send that outlives its lease is attempt six, the second claim sees six attempts and an expired lease and ends the row as `FAILED:ATTEMPTS_EXHAUSTED`, the late `markSent` then matches no PENDING row (`recorded=false`), and a mail that was delivered is stored as FAILED (inferred from `onClaim` and `markSent`; plan decision 2 working as designed; not run); (2) with one instance the job's single scheduler thread (Boot default, not measured) is stuck for the whole time, so no mail of any customer leaves meanwhile. Only the SMTP server named in the configuration can do it (an operator-set host, mailpit on the Compose network in this repo), not a user. The formula therefore bounds a server that goes silent, not every server. Not built: an overall deadline for a send would need the socket closed from another thread, which `JavaMailSenderImpl` does not expose; it would mean using the Jakarta Mail transport directly. DNS resolution of the host is not covered by the connect timeout and is not counted in the lease formula (inferred: the name is resolved when the address is built, before `connect` is called with its timeout; not measured).

**Recorded as the plan asks:** a permanent 5xx (`SMTP_REJECTED`) is retried like any other failure: six attempts over 12 min 36 s (1 s + 5 s + 30 s + 2 min + 10 min), one policy for every code. No TLS and no SMTP login: the only SMTP server of this repo is mailpit on the Compose network. The sender was run against a fake server in the test only, not against mailpit (Tasks 12 and 14).

**Teeth, 10 of 10 red, each restored (checked by comparing the file after the run):**

| Mutation | Went red |
|---|---|
| `mail.smtp.timeout` removed (plan) | the silent-server test, the QUIT test, the unconfirmed-data test (each by the 20 s timeout) and the wiring test |
| `e.getMessage()` logged (plan) | `aRejectedRecipientIsACodeAndTheAnswerOfTheServerIsNotLogged` |
| `Message-ID` line removed (plan) | `aMailArrivesWithOneRecipient...` |
| `codeOf` ends with `INTERNAL` (plan) | `aClosedPortIsUnreachable` |
| `smtpHost() != null` instead of `hasText` (plan) | `anEmptyHostSelectsTheLoggingSender` |
| the check for `SendFailedException` removed | `aRejectedRecipient...` |
| close failure treated as a failure (the deviation) | `aServerThatTookTheMailAndNeverAnswersQuitHasDeliveredIt` |
| connect and write timeouts swapped; write timeout removed; connect timeout removed | `eachTimeoutIsSetFromItsOwnProperty`, each of the three |

### Task 8: GET /api/notifications/{bookingId}/ticket

- **Red, measured (log n8red):** everything compiles (the tests use only classes of Tasks 1 to 7). 31 of 37 red: TicketApiTest 11 of 12, TicketWireTest 20 of 21; green at baseline: the two 401 tests and the 4 ArchUnit rules (no class of the domain touches a transport and nothing outside persistence touches jOOQ, so the two new rules are pins, not reds). The reason is the plan's: no controller, so Spring Boot's own 404 (a JSON with `timestamp`, `status`, `error` and the request `path`) and no `code`.
- **Green, measured:** the plan's six main classes and the two ArchUnit rules compiled as written and were green on the first run (log n8a, 37 of 37 with my additions at that point). After the measured pins below: TicketApiTest 12, TicketWireTest 40, ArchitectureTest 4; notification module 143, messaging 62 (log n8full), 0 hits for `example.test`, `alice@` and `no mailbox`, longest line 538.
- **Tests added to the plan's (controller's brief: prove it on a real port).** `RawHttp` (a raw socket, copied from realtime and trimmed) gives the exact head, so the plan's JDK client (which normalises) is kept for the plan's tests only. `TicketWireTest` (new class, 40 cases): (1) the 404 of someone else's ticket, an unknown booking, a token without `sub`, a booking the service heard of but never stored (a `BookingFailed` event, row count read back as 0), not an id, an id of 4000 characters and an e-mail address as id is **one answer, compared over the status line, every header but Date, and the body**, for GET and for HEAD (different ids in one comparison also catch an echo of the path; the body of GET holds neither id nor `zz-`); (2) five Accept values the endpoint cannot serve give the same 406 for own, foreign, missing, not-an-id and admin, with no ticket; (3) OPTIONS and an OPTIONS preflight are identical for every id and need a token; (4) the 401 does not depend on the id; (5) 406, 404 (not an id) and 405 are answered while the table is renamed away, a valid id is then a 500 (shows the controller is never reached by the first three); (6) multipart (3 content types), a form POST with a bad escape (0, 100 000, 1 500 000 bytes, and a 1.5 MB parameter name) and the same body on PUT, PATCH and DELETE: 405, no stack trace, no ERROR line, no line over 1000 characters, no echo of the parameter in the log; (7) paths refused before the application (below). `TicketApiTest` keeps the plan's tests with these changes: `theStateOfTheMailDoesNotMatter` now covers PENDING, PENDING with a lease, SENT, FAILED and NO_RECIPIENT, reads `state` back before each GET (so a failed `giveUp` cannot pass) and compares the 200 body of the same row before and after each change; `aDatabaseFailureIsA500WithoutDetail` also refuses `zz-`, `alice` in the body and `zz-` in the log; new `noAnswerShowsTheAddressTheOwnerOrTheSubject` scans status line, headers and body of 6 tokens times 4 requests, plus no token and an address as id, for the address, `example.test`, `alice`, `bob`, `olivia` and `root`, and requires that 200, 401, 404, 405 and 406 all occur (so it cannot pass on one kind of answer).
- **Measured on the wire (RawHttp, real Tomcat). First measured with a throwaway probe test (not committed; logs n8probe and n8probe2); the rows without † are pinned in `TicketWireTest` (log n8b), the rows with † were seen in the probe only and no committed test asserts them:**

| Request (valid token of the owner unless noted) | Answer |
|---|---|
| `/api/notifications/%20/ticket`, `%20%20` | **400** problem+json `INVALID_REQUEST` (the converter turns a blank id into null, a missing path variable). Same as booking; the plan comment said "a path id that is not a UUID is a 404", so the comment now says "text that is not a UUID". Not changed: a blank id is no booking, so it is no oracle |
| `abc`; † `1-1-1-1-1` and 7000 characters | 404 `TICKET_NOT_FOUND` (the same answer as a missing ticket) |
| † the owner's id with a trailing space (`%20`), or in upper case | **200**: the UUID converter trims and ignores case. Harmless (it is still the owner's ticket) |
| `%2F`, `%2f`, `%2Fticket`, `%5C`, `%00`, `%zz` in the path; a `DEL` in `Accept`; † a bad `Content-Length` | **400** `text/html` from Tomcat (fixed 435 bytes), not problem+json, nothing echoed |
| `//`, `;`, `/../`, `%2e%2e` in the path | **401** with no body and only `WWW-Authenticate`, **even with a valid token** (measured). Cause inferred: StrictHttpFirewall rejects the request and, on the error dispatch, `anyRequest().authenticated()` finds no authentication (not read: whether the bearer filter skips error dispatches). Consistent with mutation 10: with `permitAll` the same paths answer 400. Same for every caller |
| a request line of 9000 or 100 000 characters | **414** `text/html`, fixed 437 bytes, with or without a token, no echo |
| `Accept` with the C1 character U+0091 | **400**, empty body, from the filter chain (no `Content-Type`: it is not `ProblemAdvice`) |
| † `Accept-Language`, `Content-Type`, `Origin`, `If-None-Match`, `X-Custom`, `Cookie`, `User-Agent` with the same character | not rejected: 200, 404, 405 or 406 as without it |
| `Accept: garbage` | 406, empty body (like realtime, ADR 0013), same for every id |
| `Accept: application/json;q=0`; † `*/*;q=0` | **200**: `q=0` is not honoured (same limit as realtime, ADR 0013 item (a)) |
| `Accept: application/problem+json` only, owner | **200** with the ticket labelled `application/problem+json` (the controller lists that type so that errors can reach such a client); a foreign id gets the usual 404. Not changed (the plan's design) |
| HEAD, owner | 200, `Content-Length` equal to the length of the GET body (154 in the probe), no body; † HEAD of a missing ticket: 404, no `Content-Length` |
| OPTIONS | 200 `Allow: GET,HEAD,OPTIONS`; † with an `Origin` and `Access-Control-Request-Method` the `Allow` is `GET, HEAD, PATCH, POST, PUT, DELETE, OPTIONS, TRACE` (no CORS is configured; not explained; the test pins only that the preflight is identical for every id and 401 without a token); the plain OPTIONS answer is pinned |
| † `GET /error` with a token | **500** `{"timestamp":...,"status":999,"error":"None"}` from Boot's `BasicErrorController`: no stack trace, no echo, reachable by any authenticated caller. Not changed (not part of the ticket endpoint; I did not check the other services) |

- **`RequestRejectedException` handler of the plan is not reached by anything I could send.** It exists in booking because the controller reads `Idempotency-Key`; this controller reads no header, and the one header the application does read, `Accept`, is read first by the filter chain, which answers 400 itself (row above). It is kept as the plan has it and it is **not tested**. A test controller that reads a header would reach it; deleting it is the alternative (the controller decides). Deleted in review round 1 (F7).
- **A log line that echoes a client header (measured, not fixed).** Tomcat logs the first rejected header line of each process at INFO with its name and value: `Http11Processor -- Error parsing HTTP request header` and `IllegalArgumentException: The HTTP header line [Accept:zz-wire<DEL>] does not conform to RFC 9112` (the single `zz-` hit in log n8full), then DEBUG for later ones. A client that puts a bad byte into its own `Authorization` header would put its own token into the log once per process (inferred from the message format; a bad `Authorization` was not sent). Up to about 8 KB per line (the header limit). One option, not done here: `logging.level.org.apache.coyote.http11.Http11Processor: WARN`. Done in review round 1 (F8), after a bad `Authorization` was sent and its value read in the log.
- **Teeth, 16 of 16 red, each restored (checked by comparing the file after the run; logs n8m1 to n8m16; each run is the three classes, 56 tests). Not all are assertion failures: in mutation 7 the three 405 cases are errors, a `NullPointerException` on the missing `code` inside `assertProblem`. In mutation 3 the failing link of the chained assertion is `doesNotContain("select ")` (read in log n8m3):**

| Mutation | Went red |
|---|---|
| 1 the owner `filter` dropped in `TicketService` (plan) | 4: the plan's 404 test, `noTicketForAnyReason...` for GET and HEAD (at "bob, someone else's ticket"), the produces pin (foreign gets 200) |
| 2 `spring.servlet.multipart.enabled` removed (plan) | 4: the plan's multipart test (line 136) and the three content types of `aMultipartContentType...` (health answers 500) |
| 3 `e.getMessage()` added to the ERROR line of `unexpected` (plan) | `aDatabaseFailureIsA500WithoutDetail` at the log assertion (line 154), not at the body |
| 4 a `DSLContext` field in `TicketService` (plan) | `theDomainKnowsNoTransport` and `onlyPersistenceTouchesJooq` |
| 5 `state <> 'FAILED'` in `findTicket` (plan) | `theStateOfTheMailDoesNotMatter` at the FAILED step (line 84) |
| 6 `admin ||` dropped (plan) | `anAdminReadsAnyTicket` and `theOwnerAndAnAdmin...` |
| 7 the `handleExceptionInternal` override off (plan) | 5: `anotherMethodIs405` x3 (errors: no `code` in the body) and `aBlankIdIs400...` x2; the other 405 tests stay green because they check the status only |
| 8 a `state` field in `TicketView` (plan) | `theOwnerReadsExactlyFourFields` |
| 9 406 mapped to 200 in the override (plan) | 8: the plan's 406 test, the five Accept values of `anAcceptThatCannotBeServed...`, the database-down test and the leak scan |
| 10 `anyRequest().permitAll()` (plan) | 12, among them `noTokenAndABadTokenAre401` |
| 11 a response header only for the not-an-id 404 (not in the plan) | `noTicketForAnyReason...` GET and HEAD at "alice, not an id": **the plan's own 404 test compares status and body and stays green** |
| 12 `state <> 'SENT'` in `findTicket` (not in the plan) | `theStateOfTheMailDoesNotMatter` at the SENT step (line 74) |
| 13 `spring.mvc.formcontent.filter.enabled` removed (not in the plan) | the PUT, PATCH and DELETE cases (the answer is 401, as in realtime) |
| 14 `produces` removed from the controller (not in the plan) | 7: the five Accept values (an owner now gets 406 and everybody else 404, because the lookup runs first: the existence oracle), the database-down test (500, not 406) and the produces pin. **The plan's `anAcceptHeaderWeCannotServeIs406WithoutATicket` stays green**: Spring still answers 406 when the converter cannot write the ticket |
| 15 the request path in `ProblemDetail.instance` (not in the plan) | the plan's 404 test, the byte-for-byte test (GET only: HEAD has no body to differ) and the leak scan |
| 16 a header `X-Owner: alice` on the 404 (not in the plan) | `noAnswerShowsTheAddressTheOwnerOrTheSubject` only (the byte-for-byte test cannot see it: it is the same for every id, which is why the scan exists) |

- **Differences from the plan:** the 405 test of the plan checks the code; the wire cases of the plan's multipart test run on the real port with the 3 content types; the ADR 0013 claim "406 before any state change" holds here for media types the endpoint cannot produce, not for `q=0` (table). Admin access is shown with the stub token "admin" (sub `root`) only (V5); a real Keycloak token and the gateway are Tasks 11 and 14.

### Task 9: the address leaves by mail and by nothing else (C6)

- **Red:** none, as the plan says (a test of behaviour that exists). First run green, log n9: PrivacyTest 2 and BookingEventsKafkaTest 2. Module run n9full: messaging 62, notification 145, longest line 538, 0 hits for `example.test`, `alice@` and `no mailbox`; the one `zz-` hit is Tomcat's header-line log of Task 8 (above).
- **Differences from the plan's test, and why:**
  1. **A positive control for "leaves by mail".** A first booking goes through `FakeSmtpServer(ACCEPT)`: before the delivery its row holds the address, the server holds exactly one mail that contains it, and afterwards the row is `SENT` with no address. Without it the test would stay green if no mail ever left.
  2. **Status of every answer is asserted** (200, 200, 404, 406, 404, 200 for owner with a refused mail, owner with a sent mail, someone else, an Accept of text/html, the address as id, health). The plan's body scan alone would pass on six 401s. Headers are scanned too.
  3. **Two more controls:** the log must contain the booking id of the mailed booking (the capture saw the flow), and the database-error test requires `check constraint` in the exception chain (the failure is the one the test is about).
  4. **The plan's `.DLT` topic list is not in PrivacyTest.** That class starts no listener and the test broker has `KAFKA_AUTO_CREATE_TOPICS_ENABLE=false` (KafkaTestSupport), so the list is empty whatever the code does: it could not go red. Replaced by a check in `BookingEventsKafkaTest.poisonRecords...`: the test creates `booking.events.DLT` (3 partitions), runs the four poison records and a good one through the real listener, and requires the end offsets of the topic to sum to 0 (`Admin.listOffsets`; an unknown topic would throw, so 0 cannot mean "no topic"). The structural proof stays `ArchitectureTest.theOutboxHalfOfTheLibraryIsNotUsed`.
- **Where each path is proven (all green in n9full):**

| Path an address could take | Proven by |
|---|---|
| the mail itself (the one intended exit) | `aBookingGoesThroughEveryPath...` (positive control), `SmtpMailSenderTest` |
| exception text of the SMTP server, of any sender | `SmtpMailSenderTest`, `DeliveryServiceTest.anUnexpectedException...`, and the first PrivacyTest through the whole chain (a refused recipient, log scanned) |
| Kafka error handler and listener logs | both tests of `BookingEventsKafkaTest` |
| dead-letter copy | `theOutboxHalfOfTheLibraryIsNotUsed` and the offsets of `booking.events.DLT` in the poison test |
| Postgres error text ("Failing row contains") | `aDatabaseErrorDoesNotQuoteTheRow` |
| ticket JSON, error bodies, headers | PrivacyTest (six answers), `TicketApiTest.noAnswerShows...` (24 answers and two more) |
| metric names and tags | PrivacyTest (one scan at the end of the flow: a meter created later is not seen) |
| the row after the mail | PrivacyTest (`SENT:true` and the whole row as text) and the table check |
| web DOM | Task 13 |

- **Teeth, 4 of 4 red at the intended assertion, each restored (checked by comparing the files after the run; logs n9m1 to n9m4). In mutations 2 and 4 the `contains(booking id)` link of line 97 passed and the failing link is `doesNotContain("zz-privacy")` (read in the logs):**

| Mutation | Went red |
|---|---|
| 1 `logServerErrorDetail` removed from `application.yaml` (plan) | `aDatabaseErrorDoesNotQuoteTheRow` at the secret assertion (line 109), after the `check constraint` control passed |
| 2 `log.info("sending to {}", mail.to().value())` in `DeliveryService.send` (plan) | the first test at the log assertion (line 97) |
| 3 `BookingEventListener` rethrows after its WARN and `MessagingWiring.errorHandler` is a `DefaultErrorHandler(DeadLetterPublishingRecoverer -> <topic>.DLT, FixedBackOff(0, 0))` (what the library's configuration does; two files, not in the plan) | the poison test at the DLT assertion (line 81); the retry test also fails (a `ConditionTimeout`: the record is dead-lettered instead of retried) |
| 4 `<logger name="org.jooq" level="DEBUG"/>` in `logback-test.xml` (not in the plan) | the first test at the log assertion (line 97): **jOOQ writes the address into the log at DEBUG (measured)**, which is the limit recorded below |

- **Timing of the dead-letter check.** The default `DeadLetterPublishingRecoverer` of spring-kafka 4.2.1 sets `failIfSendResultIsError` to `true` in its constructor (`javap -c -p`: `iconst_1; putfield`). Inferred, not read: that flag makes it wait for the send result, so a copy is written before the next record is consumed and the offsets check is not a race for this recoverer. A recoverer configured not to wait could be missed. Mutation 3 was red in the one run made.

### Task 10: message pact booking -> notification

- **Red:** no red step on the consumer side: the test describes code that exists since Task 4. The provider test without the generated file is red with `NoPactsFound` (tooth 2), which is why the consumer test runs first.
- **Green, measured:** 3 consumer tests, 3 verified events (new provider name `booking-events`), the 6 command interactions as before (log n10b). A second run (n10b2) leaves `git diff --stat pacts` empty. On Windows the pact library writes CRLF, which git normalises, so "byte for byte" means after normalisation; `git status` shows the files as modified until they are checked out again.
- Full run of both modules (n10full): messaging 62, booking 563, notification 148. The rows the provider test leaves in `outbox` disturb no other booking test.
- **Teeth, 5 of 5 red, each restored (`git diff` empty afterwards; logs n10m1 to n10m5):**
  1. `owner` -> `ownerId` in booking's `BookingConfirmed` -> the provider test, both BookingConfirmed interactions: "$.payload Actual map is missing the following keys: owner".
  2. pact file deleted, provider test alone -> `NoPactsFound` (error).
  3. `seats` renamed in `BookingEvents.BookingConfirmed` -> the first consumer test, and also the second (errors, `MalformedMessageException`).
  4. `EmailAddress.parse("x@example.test")` -> the second consumer test, and also the first (it compares the address).
  5. "BookingFailed" removed from the ignored case -> the third consumer test only.
- **Limit:** the provider test calls the real `BookingOutbox` with a hand-made booking; that the saga emits the event at the right moment is booking's own `ReplyHandlerTest`.

### Task 11: gateway route

- **Red, measured (log n11):** `routesIncludeNotificationBehindTheApiPrefix` (`NoSuchElementException`) and `aTicketWithAValidJwtIsForwardedToTheUpstream` (404 instead of 5xx). `aTicketWithoutTokenIsUnauthorized` is green before the route exists: the security rule covers every path.
- **Green, measured (log n11g, again after the teeth in n11full):** gateway 15 tests (12 before), longest log line 358.
- **Teeth, 2 of 2 red, each restored:** path `/api/notification/**` -> the two tests of the red step; `anyExchange().permitAll()` -> `aTicketWithoutTokenIsUnauthorized` (500 instead of 401) and the matching tests for booking, realtime and `SecurityTest`.

### Task 12: Compose, the first start and mailpit

All numbers measured on 2026-12-30 on the live core stack unless labelled otherwise.

- **Compose:** as in the plan. No `user:` or `read_only:` on notification, because no other service of ours has one: non-root comes from `USER app` in the image (`id -u` in the container: 10001). Only mailpit needs `user:` (its image runs as root by default). `mailpit` is not in the `core` list of `config --services`.
- **Before the first start:** `booking.events` end offsets 96, 109, 117 (sum 322, earliest offsets 0, so every old record is still there); the booking outbox holds 50 `BookingConfirmed`, all sent; the group `notification` does not exist; the database `notify` has no table.
- **First start (D18, V2 on the real stack):** `up -d --no-deps notification gateway` at 18:51:58Z; application started after 5.5 s, "partitions assigned" for all three partitions 3.4 s later, healthy, no restart. The group shows CURRENT-OFFSET 96, 109, 117, equal to the end offsets, without having seen a record. **0 rows in `notification` and 0 in `processed_messages`**, counted after the offsets were committed and again two minutes after the start; the end offsets had not moved. None of the 50 old confirmed bookings was mailed.
- **Only these two containers changed:** the other nine `ticketpool-` containers kept their ids and uptime.
- **Images:** notification 484 920 255 bytes (485 MB; booking 484 MB), gateway 479 232 048 bytes. 11 GB free on C: before and after.

Memory (`docker stats`, limit 512 MiB, ceiling 80 % = 409.6 MiB; every sample taken):

| Moment | notification | gateway | booking |
|---|---|---|---|
| before (gateway up for 4 h, old image), 3 samples | - | 264.9, 264.9, 264.9 | 353.2, 353.3, 353.3 |
| 94 to 119 s after the first start, no mail, 3 samples | 351.9, 354.8, 355.4 | 295.9, 295.9, 295.9 | 355.3, 355.3, 355.3 |
| mailpit on, new container after 75 s, before the mail, 1 sample | 354.3 | 295.9 | - |
| after one booking and one mail, 3 samples | 364.0, 364.0, 364.3 | 310.2, 310.2, 310.2 | - |
| back to the default sender, seconds after the recreation, 1 sample | 355.1 | 310.1 | 356.1 |

Highest: notification 364.3 MiB (71.2 %), gateway 310.2 MiB (60.6 %). Both are below 80 %, so no `-Xmx` was lowered and D27's remedies were not used. The gateway rows compare a process of 4 hours with a fresh one, so the 31 MiB between them are not the cost of the route. One mail is no load; the sample after Task 13 is in Task 13 below.

- **mailpit, controller's measurement:** 36 813 742 bytes, 7.0 MiB idle, digest `sha256:1f1a1099...`. **Own measurement:** the tag still resolves to the digest of compose.yaml; user 65534; only `8025/tcp -> 127.0.0.1:18025` published; API 200; 7.1 MiB before the mail, 8.9 to 9.0 MiB after it (limit 64 MiB). mailpit warns at the start that its API has no login: that is acceptable only because the port is bound to 127.0.0.1.
- **One real booking, not in the plan** (needed for the memory after a mail; it sold seat C:4:15 of the demo event for good), after the zero-row count, with real Keycloak tokens through the gateway: CONFIRMED after 2.3 s, row SENT with `attempts=1` and the address gone after 2.9 s (both as seen by a script that polls every 0.5 s or slower), 1 message in mailpit, so user 65534 can store a mail. Ticket: owner 200 without an address, no token 401, another user 404 `TICKET_NOT_FOUND`, unknown id 404 `TICKET_NOT_FOUND`. The log of the service has no WARN or ERROR except jOOQ's version notice (jOOQ 3.21 against Postgres 17), and no `example.test`.
- **Left as the default:** notification recreated with the empty SMTP host (logging sender), healthy, lag 0; mailpit removed.

### Task 13: "Xem vé" on the booking page

- **Red, measured:** `TicketPanel.test.tsx` did not resolve `./TicketPanel`; 3 tests of `BookingPage.test.tsx` red with `TypeError ... (reading 'open')`, because `ticketText` did not exist. That includes "offers no ticket on a failed booking", so that red proves nothing about the failed-booking rule: its tooth (3 below) does.
- **Green, measured (logs t13-*.log in the scratchpad):** typecheck, lint, build exit 0; vitest **662 tests in 31 files** (649 before). The plan counted 657 (+8). Mine is +13: the plan's 6 panel and 2 page tests, plus 3 panel tests (unmount cancels and stops, double click on "Xem vé", double click on retry) and 2 page tests (the ticket of *this* booking is asked on click and nothing before it, no live region added; the panel is last on the page, V11). A test run writes no line over 131 characters; the Playwright log's longest line is 564.
- **No older test said "no button on a confirmed booking"**: nothing was adjusted. `has no cancel control in CONFIRMED` looks for the cancel button only.
- **Teeth, 13 of 13 red, each restored (`git diff --exit-code` of the file after the restore, from the staged green version):**
  1. `timedOut` removed from `stopWhen` -> "stops after 30 seconds..."
  2. a 404 made final -> "waits for a ticket that is not there yet" and "stops after 30 seconds..."
  3. panel for every state -> "offers no ticket on a failed booking"
  4. panel for no state -> "offers the ticket on a confirmed booking only" and the click test
  5. `useState(1)` -> "asks for nothing before the click" (and 10 more, the panel is open from the start)
  6. focus effect removed -> "shows the code and every seat, moves the focus..."
  7. `useSessionGuard` removed -> "hands a 401 to the session guard..."
  8. `JSON.stringify(ticket)` rendered -> "never renders a field it does not know..."
  9. (mine) `signal` dropped in `notifications.ts` -> "cancels the request and stops asking when the panel goes away"
  10. (mine) "Xem vé" always rendered and counting up -> "sends one request for a double click on "Xem vé"". (Inferred, not run:) `setAttempt((n) => n + 1)` in the plan's structure would stay green, because the button is gone after the first click.
  11. (mine) the retry button always rendered -> "sends one request for a double click on the retry button" (the test clicks whichever button of that name is on screen for the second click)
  12. (mine) the panel gets `current.eventId` -> "opens the ticket of this booking on click..."
  13. (mine) the panel before the link -> the "last on the page" test (the red step of V11)
- **Playwright against the live stack (notification in core, logging sender).** Run 1, `booking.spec.ts` with `E2E_SCREENSHOTS=1`: 3 of 3. Run 2, the tooth: 1 test, red after 33 s. Run 3, the whole suite on the final code: **14 of 14 in 50.2 s**. Three runs in all, no reset needed: `booking.spec.ts` runs `demo-inventory.sh` before each run, and the seats of the demo event read AVAILABLE 203, HELD 3, SOLD 2 before run 3 and AVAILABLE 204, HELD 3, SOLD 1 after it (inferred: the later specs of run 3 call `demo-inventory.sh` again, which sets the seat of the run-3 booking, C:4:16, back to AVAILABLE). `docs/evidence/phase5b-ticket.png` is 13 226 bytes, taken by run 3; the other pictures that the run rewrote were restored with `git checkout docs/evidence`.
- **Tooth 14, e2e, not as in the plan.** The plan stops `ticketpool-notification-1`. I did not: this session may stop only programs it started unless the user asks for another to be stopped, and a step of the plan is not the user asking. The controller needs the user's approval to run the original. Instead the ticket URL was pointed at `/ticket-missing` for one run of the first test: red after 33 s on `getByText('TP-0D7E8367')`. The page at the failure still said "Đang lấy vé…", not "Chưa lấy được vé": the assertion's 30 s and the panel's 30 s cap both start at the click, so the e2e can never show the final message. The container-stop variant was not run.
- **The final message in a real browser, measured once with the same probe (dev server, mutated URL):** 33 s after the double click: 16 requests started, 15 answered 404, 1 aborted; "Chưa lấy được vé" and "Thử lấy lại vé" visible; 10 s later still 16. A double click on retry started 2 requests (1 answered, 1 aborted) and the page stayed (after V11).
- **One click, two requests in dev (measured):** with the real URL one double click on "Xem vé" started 2 GETs: 1 answered 200, 1 aborted (`net::ERR_ABORTED`). The aborted one is React StrictMode in `main.tsx` running the effect twice in dev, as for every hook of the app (inferred). **Measured on `vite preview` (the production build, same probe, same booking, 1 run): one double click on "Xem vé" started 1 GET, answered 200, 0 aborted.** The e2e runs on the dev server and therefore does not count requests; the vitest tests do, without StrictMode.
- **The page holds no address (measured):** the response type has no e-mail field, the unit test feeds a response that has one and the DOM shows none, the e2e checks that `main` has no "@" once the ticket is shown (and the probe: false). The notification log of the last 20 minutes holds 1 WARN or ERROR line (jOOQ's version notice) and no `example.test`.
- **Memory after Task 13 (measured, the sample that Task 12 left open):** `docker stats`, three samples 4 s apart, about 20 s after the last test of run 3: notification 362.5, 360.5, 360.5 MiB (70.8, 70.4, 70.4 % of 512), gateway 285.8 (55.8 %) three times, booking 357.8 (69.9 %) three times. Under the 80 % rule (409.6 MiB).
- **Not verified:** a 401 in a real browser (vitest only; the existing events e2e covers the guard for another page); a narrow screen; a screen reader on the `aria-live` region; the container-stop tooth.

### Task 14: scripts/verify-phase5b.sh on the real stack

All numbers measured on 2026-12-31 (local time) on the live core stack, unless labelled otherwise.

- **Result:** the committed script passed four times on the default configuration, 7 of 7 checks and exit 0 each: once, then (after `verify-phase4b.sh` and `verify-phase5a.sh`) three runs in a row (70, 69 and 66 s). Before the last edit of the script (a readiness wait at the start, below) four more complete runs were green as well (three of them in a row). `verify-phase4b.sh` (5 cases) and `verify-phase5a.sh` (10 checks) still pass after it, exit 0. Each default run lasts 64 to 76 s and sells two seats.
- **With mailpit:** one complete run, 7 checks, "one mail in mailpit". mailpit held exactly one mail, from `ticketpool.example.test` to `example.test` (`docs/evidence/phase5b-mail.png`, 22 999 bytes). mailpit 8.6 MiB and notification 350.4 MiB (one sample) right after the run. Afterwards notification was put back on the logging sender and mailpit removed.
- **What differs from the plan's script:**
  1. INT and TERM are trapped, not only EXIT; cleanup ignores a second signal, tries the restore twice, and reads the environment of the container back before it says OK. A failed restore is exit 1.
  2. The restore also runs when the container is found off its defaults although this run did not change it, so a run that was killed with `kill -9` is repaired by the next one. (Round 1, edge, E-2: that held only for a container off its defaults, and only after the next run had sold a seat; a container left stopped was not repaired. Both are repaired at the start of the run now.)
  3. The synthetic rows are deleted after the restore, once every record this run produced has been stored. The plan deleted them first, so a record still unread would have come back as a row.
  4. The script refuses checks 5 and 6 while any mail is PENDING: with a 1 s backoff and `ALWAYS` it would drive other people's mails to FAILED for good. The table does not have to be empty.
  5. No body of an answer is printed, only the status and the problem code. The start time comes from the clock of the container. The demo event is opened first, as in the 5a script.
  6. The log check requires the booking ids of all three container lives in the collected log. The container is stopped before its log is read, so the lines of the shutdown are in it.
  7. Checks 5 and 6 also count six attempts in the log.
  8. The container name can be overridden (`NOTIFICATION_CONTAINER`).
- **Interrupted in the failure phase** (`scripts/test-verify-phase5b-interrupt.sh`, a file the plan does not list): the test waits until the container runs with `ALWAYS`, sends the signal, and requires exit 130, a healthy container on its defaults and no synthetic row. TERM and INT both pass. It sends INT to the script alone; Ctrl-C in a terminal, which also reaches the docker client, was not tried.
- **Teeth, 4 of 4 red, each restored:**

| Mutation or state | Result |
|---|---|
| restore branch replaced by `if false` | the interrupt test: "TERM: backoff is not the default", exit 1 |
| container left on `ALWAYS` by that mutation, not yet healthy | FAIL "is not healthy", exit 1; the container was back on its defaults afterwards (point 2) |
| container recreated with `NOTIFICATION_MAIL_FAIL_MODE=ALWAYS`, healthy | check 2: "mail row of ... is [PENDING:3:INJECTED:false], expected SENT:1:-:true", exit 1 |
| `NOTIFICATION_CONTAINER` naming a container that does not exist | FAIL "is not healthy", exit 1 |

  The last one replaces the plan's "stop `ticketpool-notification-1`". The address, token and line-length checks of the log have no tooth of their own here; the address checks of the module do (Task 9).
- **V12, found here: the gateway answered 500 right after notification was recreated.** Measured once: mailpit and notification were started together, notification was healthy, and the first ticket request got a 500 with `Connection refused: notification/172.25.0.10:8086` in the gateway log. Inferred: the gateway still held the old address of the name, which no longer belonged to notification (the address of the new container was not read). How long it lasts was not measured; the same request answered within the script's 30 s limit in every later run. The script now waits for the route. Two things are not changed: an upstream that refuses connections is a 500 of the gateway, not a 502 or 503, and it is logged at ERROR with a stack trace. The booking page asks again after a 404 and after a 5xx as well (read in `useTicket.ts`: only a client error other than 404 is final), every 2 s for up to 30 s, so a customer who clicks in that window waits for the ticket and does not see an error.
- **Side effects of a run:** two real bookings of the demo user, three synthetic records in `booking.events` (they stay in the topic; their addresses end in `example.test`), and their ids in `processed_messages`.

### Task 15: documents and the final gate

Measured on 2026-12-31 (local time), code of commit 29e6783.

| Gate | Result |
|---|---|
| `mvn -B test`, whole reactor | exit 0, BUILD SUCCESS, 11 min 25 s; messaging 62, gateway 15, event-catalog 36, seat-inventory 114, payment 97, booking 563, realtime 240, notification 148 (1275, added by hand); 0 failures, 0 skipped; longest log line 639 |
| `scripts/check-dockerfile-modules.sh` | exit 0 |
| web `typecheck`, `lint`, `build` | exit 0 each |
| web `test`, `test:pact` | 31 files and 662 tests; 2 files and 12 tests |
| Playwright, one full run | 14 of 14 in 50.1 s |
| `verify-phase4b.sh`, `verify-phase5a.sh`, `verify-phase5b.sh` | exit 0 each (5 cases, 10 checks, 7 checks) |
| Trivy 0.77.0 on the notification image (CRITICAL and HIGH, fixable only) | exit 0, 0 in the OS packages and 0 in `app.jar` |
| `pacts` after the run | no content change: `git diff --exit-code pacts` is 0. `git status` lists six files as modified, because the library writes CRLF on Windows; they were checked out again |

- **Differences from the plan:** the plan expected notification 102 and web 657; the tasks added tests, so the numbers are 148 and 662. `test:pact` was added to the gate. The reactor ran alone, not beside the live scripts, so that neither disturbs the other. The plan's status "accepted after the review rounds" is not used, because those rounds are Task 16.
- **Memory** of all eleven containers at the end: `docs/runbooks/resource-baseline.md`, section "notification (phase 5b)". notification 368.1 MiB (71.88%), its highest sample so far.

## Known limits

- A crash between send and mark sends one mail twice (at-least-once); an ordinary stop no longer does (F1), unless the send in flight takes longer than the 320 s shutdown phase, the database stalls so that the stop outlasts the 345 s of Docker (FX-3), or the process is killed. The inbox does not cover it. Two more ways to the same result: a reply to the end of the data that is lost or late (measured with a server that has the mail and never answers: the sender sees `SMTP_TIMEOUT` and the next attempt sends again; a timeout after the end of the data is an unknown outcome, and since F2 the server has 30 s instead of 5 to avoid it), and a send that outlives its lease (a drip-feeding server, Task 7: measured 17.6 s against a 6 s formula).
- A confirmed booking can still be lost in three cases, see V2 above: the first start stopped between assignment and its callback (measured, 3 of 6 in a probe), a booking confirmed before the group's first assignment (by design, test 1), the group's offsets expired (inferred, not tested).
- Task 8, each in the table of its section: a blank path id is a 400 and any other non-id a 404; `//`, `;` and dot segments answer a bare 401 even with a valid token and Tomcat answers its own HTML 400 or 414 for an encoded slash and a long request line (nothing is echoed, and the answer does not depend on the caller); `Accept` with `q=0`, or only `application/problem+json`, still gets the ticket; `GET /error` with a token is a 500 from Boot's own controller.
- Task 9 and F5: at DEBUG jOOQ logs bind values (`org.jooq.tools.LoggerListener`) and the mail library the recipient (`org.eclipse.angus.mail.smtp`), both measured. `application.yaml` pins both to INFO, so root=DEBUG shows no address. Never raise these two loggers by name in a shared environment.
- FX-5 (review round 2): the pins of F5 and F8 (jOOQ, the mail library, `Http11Processor`) are proven at root=DEBUG and **not at root=TRACE**. The reviewer saw at TRACE (their probes, not repeated here): in the shipped image with `LOGGING_LEVEL_ROOT=TRACE`, `org.apache.coyote.http11.Http11InputBuffer` printed the bearer token for 3 of 3 requests; in a test JVM with root=TRACE, `org.postgresql.core.v3.QueryExecutorImpl` and the `HandlerMethod` logging of `org.springframework.messaging` printed the address and the owner. The same image printed none at root=DEBUG, nor at `org.apache.coyote=DEBUG`. So **TRACE must never be enabled, for the root or for those loggers, on a service that handles real tokens or addresses.** Pinning the three loggers as well was not tried; the page promises root=DEBUG only. Also: with `Http11Processor` at WARN (F8) a rejected header gets a 400 and leaves **no log line at all** (measured by the reviewer on the live container). An operator who debugs a malformed request has to know that the silence is the pin and not a request that never came; raising that logger to INFO prints the header value, the token included.
- F8: booking, payment, seat-inventory, event-catalog, realtime and gateway still log a rejected header line with its value; they were not changed in this PR. Measured for realtime and booking (one raw request each to the live stack with a made-up token and a DEL byte: 400, and one log line with the value in each); inferred for the others.
- F4: adding a partition to `booking.events` loses the records written to it before the consumer discovers it (`auto-offset-reset: latest`; measured by the reviewer with `metadata.max.age.ms` at 10 s, the default is 5 min). The topic has 3 partitions and nothing adds one today; raising the number in booking's `BookingTopicsConfig` would, at booking's next start (`KafkaAdmin`, read in the bytecode, not run). The order that avoids it (inferred, not run) is in `docs/runbooks/add-booking-events-partitions.md`.
- The costs of the 30 s read timeout (inferred): a mail server that accepts the connection and says nothing holds the only delivery thread for about 30 s per mail instead of 5, and a mail whose process was killed waits up to 6 minutes for its lease instead of 2. The address also stays in booking's table and in the topic `booking.events` (ADR 0010), which phase 5b does not change; this service only avoids being one more place.

- Review round 1 (edge): the lock of `verify-phase5b.sh` is not proof against a pid reused by another process or two runs that take over the same dead lock in one instant; a signal other than INT, TERM and HUP (USR1, ALRM and PIPE measured on the stub) ends the script with a wrong "OK" line (E-5, E-4).
- Tasks 14 and 15: the gateway answers 500 while it cannot connect to notification (V12). A FAILED mail cannot be sent again by hand, and no row of `notification` or `processed_messages` is ever deleted. `verify-phase5b.sh` makes every mail fail during its check 6, so a booking somebody else confirms in those seconds loses its mail too.

## Review round 1 (backend)

An adversarial review of commit bfb96fc; only findings reproduced by a run were taken. Every fix has a test that was red before it and red again with only the fix reverted, except F4 (documentation) and F7 (a deletion). BUSINESS means a customer can notice it.

| Id | Severity | Proven by | Fix, or reason not fixed | Commit |
|---|---|---|---|---|
| F1 (B1) | BUSINESS | reviewer: `docker stop` of the image during a backlog, 3 of 3 runs: exit 137, one row left leased, one mail sent twice after the restart. Test `DeliveryShutdownTest`: red with 1 row still leased | the delivery loop stops claiming when the context closes and the mail in flight finishes; numbers below the table | 8c80d26 |
| F2 (B2) | BUSINESS | a server that accepts after 6 s got a copy per attempt (reviewer: 6 copies, row FAILED). Test `DeliveryServiceTest.aServerThatNeedsSixSecondsToAcceptGetsOneCopy`, on the timeouts of `application.yaml`: red with 2 copies after two attempts | read timeout 5 s to 30 s, lease 2 to 6 min. The startup check still refuses a bad pair: with the lease back at 2 min the context does not start ("must be longer than one SMTP conversation: PT5M10S") | b35fef5 |
| F3 (B3) | BUSINESS, low likelihood | the insert failing with SQLSTATE 25006, 25P03, XX000 or XX001: record skipped, ticket and mail lost. Test `BookingEventsKafkaTest.aDatabaseFailureSpringCannotNameIsRetriedToo`: 4 of 4 red | `NotificationRepository.insert` hands jOOQ's own exception on as `UncategorizedSQLException`, which the listener already retries. Deviation, see below | b341253 |
| F4 (B4) | BUSINESS, latent | reviewer: a record on a new partition was lost, a later one kept | not fixed in code: nothing adds partitions today. Known limits and a runbook | this document |
| F5 (S1) | LOW, privacy | `PrivacyTest.anOperatorWhoRaisesTheRootLoggerToDebugStillSeesNoAddress`: red with two lines of jOOQ and one of the mail library | both loggers pinned to INFO; removing either pin alone is red | 6e4e51b |
| F6 (L1) | LOW | `a..b@`, `.a@` and `a.@` were usable for us and refused by the mail library: INTERNAL, retried for 12.5 min. `EmailAddressTest`: 3 red | the local part is dot-separated atoms, so they are NO_RECIPIENT. The limit of 64 characters had no test (removing it stayed green); it has one now | 73aed6e |
| F7 (V9 a) | cleanup | no request reaches the `RequestRejectedException` handler | deleted; the 56 tests of the ticket endpoint and the architecture rules stay green | 0e0c2ae |
| F8 (V9 b) | privacy | `RejectedHeaderTest`: a token with a DEL byte was in the log, printed by `org.apache.coyote.http11.Http11Processor` at INFO | that logger is at WARN. The test starts its own server, because only the first refusal of a connector is printed at INFO. The other services: Known limits | d0194b3 |

- **The numbers of a stop (F1).** Longest send = connect 5 s + write 5 s + 10 reads x 30 s = 310 s. Spring waits for the running job in one shutdown phase, so `spring.lifecycle.timeout-per-shutdown-phase` is 320 s (the longest send and 10 s to record it); compose waits 345 s (`stop_grace_period`) = 320 s + 10 s for the Kafka listener to stop (`ContainerProperties.DEFAULT_SHUTDOWN_TIMEOUT` of spring-kafka 4.2.1, read and not measured) + 15 s spare. An idle service stops at once. The phase is checked when the application starts (FX-4, review round 2: it refuses to start when the longest send plus 10 s is longer than the phase); nothing checks the compose number. **The 345 s are a budget, not a ceiling (FX-3, review round 2).** Each shutdown phase waits up to its own 320 s, and the Kafka listener is not held to 10 s. Measured by the reviewer with the phase scaled to 15 s (`FixesStopProbe`, one run each): a listener blocked on a locked table closed after 15.0 s, the whole phase and not 10 s; job, listener and one HTTP request blocked together took 50.2 s, about three phases. At 320 s that is up to about 965 s (inferred; never run at that length), and Docker kills the container at 345 s. It needs a database that stops answering. In both scaled runs nothing was lost: the next instance recovered the record. If Docker kills the process in the middle of a send, the result is the at-least-once of the first Known limit. A hard bound would be a JDBC `socketTimeout`, which was not added.
- **F1 on the real image (measured):** the reviewer's `docker stop` script on the image of d0194b3, default grace period of 10 s, 1.5 s per mail, 40 rows, 3 runs: exit 143 after 1 to 2 s, no row leased, 4 mails to 4 bookings after the restart, none twice. The container of the live stack has `StopTimeout` 345.
- **F3 differs from the finding.** It asked for `org.jooq.exception.DataAccessException` in the listener's retry branch. That was tried: `ArchitectureTest.onlyPersistenceTouchesJooq` goes red. The rule was kept and the exception is translated in persistence, only when its cause is a `SQLException`, so an error of jOOQ itself is still a bug and not retried for ever. The risk is a record whose own content raises a state Spring cannot name: it would now block its partition. None is known: in the reviewer's run of 13 odd payloads (lone surrogates, NUL, huge and nested seats) each was stored or refused as malformed, and 22021 and 23514 are still skipped.
- **F6 and stored rows.** `lockNextDue` builds an `EmailAddress` from the stored text, so a PENDING row with such an address would now fail every run of the job and block it. None can exist: the live table held no PENDING row when the new image was started (26 SENT, 11 FAILED), and the service has not been released.
- **Gate after the round (measured):** `mvn -pl services/notification -am test`: messaging 62, notification 160 (148 before), 0 failures. `scripts/verify-phase5b.sh` on the rebuilt container: 7 of 7, 63 s. notification memory: 339.9 MiB after the start, 354.3, 354.5 and 356.3 MiB after the script, 375.5 MiB (73.34%) three minutes later; rule 409.6 MiB. The container it replaced read 383.1 MiB (74.8%), the highest sample so far.

## Review round 1 (edge)

A second adversarial review of commit bfb96fc, on the web page, on how `verify-phase5b.sh` ends and on the documents; only findings reproduced by a run were taken. All six are LOW. The reviewer reproduced E-3, E-4, E-5 and the "next run" half of E-2 with a fake `docker` and `curl` (not on the live stack); the first half of E-2 (`kill -9` leaves the container stopped, exit 143) it also saw live. They are tested here the same way: `scripts/test-verify-phase5b-stub.sh` runs the real script against `scripts/stub/fake.mjs`, so `kill -9`, a hangup and two runs at once touch nothing on the dev stack. Every fix has a test that was red before it; E-1 is a documentation fix whose check is the Mermaid parser. "Teeth" below: the fix reverted (or mutated) and the named case red again, then restored.

| Id | Proven by | Fix | Commit |
|---|---|---|---|
| E-1 | `mermaid.parse` (11.17.2, in jsdom; the reviewer also got an error on 13.0.0) of the second diagram of `docs/architecture/phase-5b-notification.md`: "Parse error on line 9". A `;` ends a statement in Mermaid even inside a quoted label, and two labels had one | both labels use a comma; the page says what was checked (parsed by 11.17.2, not rendered, not viewed on GitHub). The same diagram said "lease 2 phút": now 6 | f6c857a |
| E-2 | stub `killstop`: after `kill -9` during the first stop the container is stopped and the next run ended "is not healthy: start the core profile first", exit 1. Stub `killalways`: the next run sold a seat on the failing configuration and failed check 2 | at the start, after the lock and the SMTP host, a container that exists but is not running, or is off its default backoff or fail mode, is recreated on its defaults first, with one INFO line; `cleanup` uses the same predicate. Both cases now require exit 0 and that the first recreate of the next run happens before any booking was sold | 5463055 |
| E-3 | stub `smtp`: container on ALWAYS, not healthy, real mail on (`mailpit`): the run failed and the cleanup recreated it with no SMTP host (`smtp=[]`) | the host is read and exported before the first failure; a container that does not exist still ends "is not healthy" (checked with `NOTIFICATION_CONTAINER` naming none) | b9a0111 |
| E-4 | stub `hup`: a hangup in check 6 printed "OK 5 checks, defaults restored" with exit 129 | HUP is trapped with INT and TERM; it ends with `FAIL interrupted` and exit 129 | a2ee684 |
| E-5 | stub `twice`, `held`, `stale`, `nopid`: a second run was not refused (exit 0 with a live holder; no message) | a `mkdir` lock named after the container in `$TMPDIR`, with the pid inside, taken before the first trap; a second run prints one FAIL line and exits 1 without touching anything; a lock whose pid is gone, or has no pid, is removed with an INFO line | 32c9a68 |
| E-6 | vitest: a late answer after the 30 s give-up, retry button focused: `activeElement` is `<body>` (the reviewer's `TicketEdge` E1, adapted) | `TicketPanel` focuses the heading when the ticket arrives and the focus is on `<body>`, the pattern of `BookingPage` for the cancel control | e06201f |

- **Teeth, each restored.** E-6: with the fix reverted "moves the focus to the ticket when the retry button that had it is gone" is red; with the focus unconditional (no check on `<body>`) "leaves the focus where the customer put it" is red. E-4: reverted script, `hup` red ("the last line is [OK 5 checks, ...]"). E-3: reverted script, `smtp` red ("lost its SMTP host"). E-5: the four cases were red against the script before the lock existed (the lock was not reverted afterwards: it is additive); a script that never releases the lock: `clean` and `stale` red; one that treats every lock as dead: `held` and `twice` red. E-2: the cases were red against the script before the repair (both exit 1, one after a sale); with the startup repair switched off (`if false`) `killstop` and `killalways` are red again; with the predicate cut to "off its defaults" (no "not running") `killstop` is red and `killalways` stays green, as it should.
- **E-2 on the real stack (measured, 2026-12-31).** `scripts/test-verify-phase5b-interrupt.sh KILL` sends `kill -9` to the script alone the moment `docker inspect` first shows the container stopped (during the stop of the first recreate, after check 4), and fails if the container is then running on its defaults. It was stopped, on its default backoff; the next run printed the INFO line, restored it, passed 7 checks in 82 s, and ended with the container healthy on its defaults, no synthetic row and no lock file left in `$TMPDIR` (inferred: the killed run could not remove its own lock, so the next run took it over). Task 14 point 2 above claimed that a killed run is repaired by the next one; that held only for a container off its defaults, and only after the next run had sold a seat. `HUP` was run on the real stack too: exit 129, last line FAIL interrupted, container on its defaults.
- **What E-5 does not do.** The pid check cannot tell a live run from an unrelated process that took over a dead run's pid, and then the run is refused until the directory is removed (the message says so). Two runs that both find the same dead lock in the same instant can both take it over; closing that needs more than `mkdir`. Other signals the script does not trap end with the same wrong "OK" line as HUP did: measured on the stub for USR1, ALRM and PIPE (exit 158, 142, 141, last line "OK 5 checks, defaults restored"); QUIT is ignored by bash and the run goes on. Two more limits: the lock lives in `${TMPDIR:-/tmp}`, so two runs with different `TMPDIR` do not exclude each other (in the shell of this round `TMPDIR` was set, to the Windows temp directory); and a rerun started at once after a `kill -9`, while the orphaned `compose stop` of the killed run is still working, was not tried (the stub waits for `stop end`, the live test sleeps 8 s): the rerun could pass its startup check and lose the container mid-run, then fail and restore it in its cleanup (inferred), possibly after selling a seat.
- **E-6 limits.** jsdom only: that the focus falls to `<body>` when a focused button is removed is what jsdom does and what browsers do (inferred for browsers). The second test ("leaves the focus where the customer put it") is green with and without the fix; it exists to stop an over-eager fix, as the mutation above shows.
- **"385" of the architecture page** is the longest log line that check 7 of `verify-phase5b.sh` prints ("longest line 385"). The page has quoted it since Task 15 (no log of that gate was found to check it against); the reviewer's full live run printed 385, and so did the second run of the live KILL test and the run of the final gate here (both measured). Which line it is was not looked up. The final run of this gate printed 385 too, so the page keeps the number and now says where it comes from.
- **The same Mermaid defect is in another page.** `docs/architecture/phase-5a-realtime.md` line 38 (a `;` in a label of its second diagram) does not parse in 11.17.2 either; every other diagram of the repository's pages and of README.md parses (measured: 39 diagrams in 13 files by the same parser, 38 of which parse). It belongs to phase 5a and was not changed here.

## Final gate after review round 1

Measured on 2026-12-31 (local time), on the tree of commit f6c857a (the commits after it change documents only). The reactor ran alone, with no script, web test or browser beside it; the rest ran one after another.

| Gate | Result |
|---|---|
| `mvn -B test`, whole reactor | exit 0, BUILD SUCCESS, 11 min 31 s; messaging 62, gateway 15, event-catalog 36, seat-inventory 114, payment 97, booking 563, realtime 240, notification 160 (1287, added by hand); 0 failures, 0 errors, 0 skipped; longest log line 827 |
| web `typecheck`, `lint`, `build` | exit 0 each |
| web `test`, `test:pact` | 31 files and 664 tests (662 before; E-6 added 2); 2 files and 12 tests |
| Playwright, one full run | 14 of 14 in 50.4 s |
| `verify-phase4b.sh`, `verify-phase5a.sh`, `verify-phase5b.sh` | exit 0 each (25 s, 36 s, 74 s; 5b: 7 checks, "longest line 385") |
| `check-dockerfile-modules.sh` | exit 0 |
| `scripts/test-verify-phase5b-stub.sh` | 9 of 9 cases PASS, 146 s, no docker involved |
| `scripts/test-verify-phase5b-interrupt.sh TERM INT HUP` | PASS for each (exit 130, 130, 129), 167 s on the live container; `KILL` passed earlier on the same script (E-2) |
| `pacts` | the six files showed as modified (CRLF written by the library; `git diff --ignore-cr-at-eol pacts` is empty); checked out again, `git status --short pacts` empty |
| longest line of each log | reactor 827, web test 131, test:pact 161, build 77, typecheck 21, lint 16, Playwright 561, 4b 168, 5a 209, 5b 117, interrupt 114, stub 15: all far under 100 000 |
| Trivy | **not run** (see Not verified) |

- **Differences from the plan of this task:** the reactor counts are as expected (notification 160, total 1287). Trivy was not run, on instruction (a database of about 1 GB per run with no cache; CI runs it).
- **Memory of all eleven containers at the end** (one `docker stats`, 2 min 51 s after the last recreate of notification, after the reactor, Playwright, the three verify scripts, three interrupt runs): `docs/runbooks/resource-baseline.md`. notification 365.1 MiB (71.31%); the highest of the eleven is seat-inventory at 73.68%; kafka 543.4 MiB of 768 MiB (70.76%). Kafka read 79.8% of 768 MiB (about 612.9 MiB) in an earlier sample that was reported to this round and is in no table; it is under the 80% rule, 0.2 points under, and this sample is 9 points lower, so one sample says little about where kafka sits.

## Review round 2

A third adversarial review, of the tree at df3599a (diff bfb96fc..df3599a): five LOW findings (FX-1 to FX-5) and one misleading message. No lost, duplicated or wrong mail or ticket was produced on the shipped configuration. Every finding with code has a test that was red before it, and the teeth were run (below). FX-3 and FX-5 are documentation.

| Id | Severity | Proven by | Fix, or reason not fixed | Commit |
|---|---|---|---|---|
| FX-1 | LOW, introduced by E-2 | reviewer, stub: a stopped stack (container not running, postgres and kafka down) ended after 363 s with 3 recreates and "could not be restored", where the script of bfb96fc ended after 2 s; a `NOTIFICATION_DELIVERY_BACKOFF` in `.env` made a healthy container be recreated 3 times, 0 checks, exit 1. Here: stub cases `stackdown`, `dotenv` and `restorefail` red on the script of df3599a (the script recreated the container; exit 1 with "off its defaults (backoff 2s,2s)"; 3 restores where 1 was expected) | postgres and kafka must run (`compose ps --status running`) before anything touches the container, else one FAIL line with the old "start the core profile first" text and nothing recreated or deleted; "defaults" are what `docker compose config` resolves for the two variables with the script's overrides removed, so a backoff in `.env` is a default; the cleanup does not repeat a restore that the start already failed, and does nothing before the stack and the defaults are known; the hint no longer repeats the failed command | 2957123 |
| FX-2 | LOW, introduced by E-6 | reviewer, vitest `TicketFocusFixes` F1: no retry button was ever shown and the ticket still took the focus from `<body>`. Here: two new tests in `TicketPanel.test.tsx`, red on the code of e06201f (a click on blank page while loading, and after the give-up) | the retry button is a component whose layout cleanup records that it was removed while it had the focus; only that makes the ticket take it | 328b2c0 |
| FX-3 | LOW, introduced by F1 | reviewer, `FixesStopProbe` with the phase scaled to 15 s: a blocked listener took 15.0 s, job + listener + one request blocked took 50.2 s | documentation: 320 s and 345 s are budgets, not ceilings (compose comment, this ADR, the page); the number stays | 01712dc |
| FX-4 | LOW, the zero case pre-existing | reviewer: `read-timeout` 0 with a silent server started, sent nothing for 70 s, and `docker stop -t 20` ended after 21 s with exit 137 and the row still leased; read 60 s with lease 11 min started although the longest send (610 s) exceeds the 320 s phase. Here: `NotificationPropertiesTest.aTimeoutBelowOneMillisecondIsRefused` (3 cases) and `ShutdownBudgetTest` (2 of 3) red. The reviewer's scaled run for the second case (phase 3 s, send 8 s): the configuration was accepted, and after the close the server had the mail while the row was still leased | `Mail` refuses a connect, read or write timeout below 1 ms; `ShutdownBudget` refuses to start when the longest send plus 10 s is longer than `spring.lifecycle.timeout-per-shutdown-phase` (Spring's `LifecycleProperties`, default 30 s). The lease rule is unchanged | 6a0cf2d |
| FX-5 | LOW, pre-existing | reviewer, `FixesLogProbe` and `image-debug.sh` at root=TRACE | documentation: the pins hold at root=DEBUG, not at TRACE; never TRACE on real tokens or addresses; a rejected header leaves no log line. The three loggers were not pinned | dda61ef |
| minor | message | reviewer, stub `notmp`: with a `TMPDIR` that does not exist the script said three times that it removed the lock of a run that is gone | the directory is made; if it cannot be, one FAIL line that names it. Stub cases `notmp` and `notmpbad` were red before | fa8d280 |

- **FX-4 deviates from the wording of the decision.** "Refuse when the longest send plus 10 s is not below the phase" would refuse the shipped configuration: 310 s + 10 s = 320 s = the phase. The check refuses only when the sum is **longer** than the phase, so the shipped 320 s is the smallest phase it accepts (`aPhaseOfExactlyTheLongestSendPlusTenSecondsIsEnough`; 319999 ms is refused). The 10 s are the margin that application.yaml has always left over the longest send. The check is in `config/ShutdownBudget` and applies whether or not the job is enabled. `DeliveryShutdownTest` started its second application with the shipped timeouts and a phase of 2.5 s, which the check refuses: it now uses timeouts of 0.5 s, 2 s and 0.5 s (longest send 21 s), a phase of 32 s and a backlog of 40 mails at 1 s. Its test of the shipped numbers (`aShutdownPhaseOutlivesTheLongestSend`) was deleted: every integration context now fails to start if they are wrong.
- **Teeth, each restored (file compared with its copy afterwards).** FX-1: the core check replaced by `true` -> `stackdown` red; the defaults hard-coded to `1s,5s,30s,2m,10m` -> `dotenv` red; the `RESTORE_FAILED` guard of the cleanup removed -> `restorefail` red (3 restores); `RESTORE_FAILED` set at once -> `interrupted_restore` red (that case guards a signal during the restore of the start, and is green on the script of df3599a). FX-2: the flag never set -> "moves the focus to the ticket when the retry button that had it is gone" red; the focus unconditional -> the two new tests and "leaves the focus where the customer put it" red. FX-4: each of the three timeout checks removed -> its own case of `aTimeoutBelowOneMillisecondIsRefused` red; equality refused -> the 320 s case red; margin 0 -> the 319999 ms case red; the F1 tooth (`while (deliverNext())`, the job keeps claiming) -> `DeliveryShutdownTest` red on the retuned settings ("rows still leased by the stopped instance", expected 0 but was 1). TMPDIR: red before the fix, as the table says; the untested guard I first added against a lock that vanishes between two lines was removed again.
- **Measured after the round (2026-12-31).** `mvn -pl services/notification -am test` on the tree of 6a0cf2d (main code unchanged since): messaging 62, notification 165 (160, plus 3 timeout cases and 3 `ShutdownBudgetTest`, minus the deleted test), 0 failures, longest log line 827, 0 hits for `example.test`, `alice@` and `zz-`. Web: 31 files and 666 tests (664 before; FX-2 added 2), longest log line 131; `typecheck` and `lint` exit 0. `scripts/test-verify-phase5b-stub.sh`: 15 of 15 cases PASS in 196.6 s (9 before; stackdown, dotenv, restorefail, interrupted_restore, notmp, notmpbad added), no docker involved. The notification image was rebuilt and only that container recreated (`up -d --no-deps --build notification`): healthy, started in 5.0 s. **The shipped image refuses the three settings** (throwaway Postgres on its own network, no connection to the live stack): `SPRING_LIFECYCLE_TIMEOUTPERSHUTDOWNPHASE=20s` exits 1 with "timeout-per-shutdown-phase is PT20S, shorter than the longest SMTP conversation plus PT10S: PT5M20S"; `NOTIFICATION_MAIL_READTIMEOUT=0s` and `NOTIFICATION_MAIL_WRITETIMEOUT=500us` exit 1 naming the property; 320 s starts. `scripts/verify-phase5b.sh` on the rebuilt container, one run: exit 0, 7 checks, 78 s, longest line 385, the container healthy on its defaults, no lock file in the temp directory. One `docker stats` sample of notification right after that run (a process seconds old, because the script's last step recreates the container): 336 MiB of 512 (65.63%), under the 409.6 MiB rule.
- **Limits that remain.** `scripts/test-verify-phase5b-interrupt.sh` still compares the container with the shipped default backoff (`1s,5s,30s,2m,10m`), so a backoff in `.env` makes that test fail (not changed, not run again); `verify-phase5b.sh` itself no longer does. The stack-down and the `.env` case were tested on the stub only: the real `docker compose config` and `ps --status running --services` answered as the stub assumes when run by hand (measured, 0.4 s each), but the script was not run against a stopped real stack, because that would mean stopping the live one. The 10 s margin and the 30 s Spring default are inputs of the new check; a drip-feeding SMTP server is still not bounded by it (Task 7).
- **Not run on purpose:** the whole reactor, Playwright, Trivy and the interrupt test (CI runs the first three; GitHub Actions is degraded and has not started on this branch).

## Not verified

- Tasks 6 and 7: the write timeout was never exercised; the SMTP sender ran against mailpit only (one mail in Task 12, one in Task 14), never against a real relay; the meter scan and the "no `JavaMailSender` bean, so no mail health indicator" claim (plan decision 9) have no test of their own.

- The `docker build` of five of the six Dockerfiles edited in Task 1 (booking, event-catalog, payment, realtime, seat-inventory: only `scripts/check-dockerfile-modules.sh` ran; notification and gateway were built in Task 12), and the new workflow `.github/workflows/notification.yml` (a `sed` copy of realtime's, never run on GitHub; the same Trivy scan ran here in Task 15, on the image built in Task 12).

- Task 8: stub tokens decide the caller (`alice`, `bob`, `olivia`, `admin` with sub `root`, `no-subject`); the tests use no real Keycloak token and no gateway (Task 12 once and `verify-phase5b.sh` on every run try owner, non-owner, missing booking and no token with real tokens through the gateway), so a real token without `sub` and the 401 of a `//` path through the gateway are untested. The `RequestRejectedException` handler has no test. (Round 1 deleted that handler and sent an `Authorization` with a bad byte: F7, F8.)

- Task 9: the address was followed with a marker through the code paths of the notification module only. Not covered: booking's own logs and table, the Kafka broker's log and log segments (they hold the record), Docker and CI logs, the web DOM beyond Task 13 (its unit test feeds one unknown field, its e2e and one probe look for "@" in `main` once, nothing else was searched), a real relay (Task 14 searched the whole log of a run with mailpit, three container lives, for anything shaped like an address: none). The meter scan is one look at the end of one flow.

- Task 14: Ctrl-C typed in a terminal (the test signals the script alone); the cause of the 500 of V12 and how long it lasts; a crash of the real container between send and record. (`kill -9` of the script: shown with a real kill in round 1, E-2.)

- Review round 1: a stop during a send longer than 10 s (the three runs had 1.5 s per mail); the 320 s and 345 s budgets at full length (only phases scaled to 3 s and 15 s ran, by the reviewer, see FX-3 and FX-4); a send that overruns them; the runbook for new partitions; the header log of payment, seat-inventory, event-catalog and gateway; a real relay that takes more than 5 s to accept. The new image was not scanned with Trivy (the whole reactor, the web tests and Playwright were run again in the final gate after the edge round).

- Task 15 and E-1: the diagrams were parsed, not rendered: the page of this phase by mermaid 11.17.2 (`mermaid.parse` in jsdom), and 38 of the 39 diagrams of the repository's pages the same way; none was drawn, and none was looked at on GitHub, whose Mermaid version is unknown. Memory under many mails was not measured.

- Review round 1 (edge) and the final gate: **Trivy** was not run on the final tree. Both runs on record (Task 15 at 29e6783, the reviewer at bfb96fc) found 0 fixable CRITICAL or HIGH; `git diff 29e6783..HEAD -- pom.xml '**/pom.xml'` and `git diff bfb96fc..HEAD -- pom.xml '**/pom.xml'` are both empty, so no Maven dependency changed, and no Dockerfile changed since 29e6783 (the only deploy change is two lines of `compose.yaml`). That does not cover the OS packages of the base image if its tag moved when the image was rebuilt in round 1 (not checked), and the rebuilt image itself was not scanned; CI runs Trivy and has not run. **GitHub CI** has not run on this branch at all. Not tried: Ctrl-C typed in a terminal against the lock and the repair; a `kill -9` between the removal of the container and the creation of the new one (the orphaned `docker compose up` is expected to finish the job; if it does not, the next run says "is not healthy: start the core profile first", which is true); the scripts on Linux or macOS (`kill -0` on a pid and `mkdir` locks are the same there, inferred; Git Bash on Windows only was run); E-6 in a real browser; the 5a page's diagram (see E-1); E-3 with a real mailpit (the stub only knows the host name "mailpit", and the live runs of this round used the logging sender); the web has no pact for the ticket response, and a 200 without `seats` throws while rendering (the reviewer's probe, jsdom; the server always sends `seats`, so only a future change could trigger it).

- Review round 2: **FX-2 in jsdom only**, as E-6 (a real browser was not used; that a browser leaves the focus on the page when it removes a focused node is inferred, and the order of React's layout cleanup before the removal of the node is what the green test shows in jsdom). **FX-1 on the stub only**: a stopped real stack, and a real `.env` with a backoff, were not tried (that would stop the live stack or edit `.env`). **The 320 s and 345 s at full length**, and the `FixesStopProbe` figures (15.0 s, 50.2 s) are the reviewer's, with a phase scaled to 15 s; 965 s is inferred. **The whole reactor, Playwright and Trivy were not run again** after round 2 (CI does; GitHub Actions has not started on this branch), and neither was `scripts/test-verify-phase5b-interrupt.sh`. Still not proven from the reviewer's list: a lock directory that cannot be removed, `NOTIFICATION_CONTAINER` naming another existing container, two runs taking over the same dead lock, the 6 minute wait after a crash, the runbook for new partitions end to end, and Jakarta Mail compared at `RCPT` rather than at the API.
