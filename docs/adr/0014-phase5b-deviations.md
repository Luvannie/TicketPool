# ADR 0014 – Phase 5b: deviations, measurements, limits

Status: in progress. Design: ADR 0012 section 4 (D17 to D22). Plan: docs/superpowers/plans/2026-12-30-phase5b-notification.md.

## Deviations from ADR 0012 and the spec

V1 to V7 of the plan, each with what the implementation finally did.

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

### V8: an accepted mail was reported as a timeout (found in Task 7)

Not in the plan. A server that answered 250 to the end of the data and then never answered QUIT made the plan's `SmtpMailSender` return `Refused[SMTP_TIMEOUT]`, which the delivery job retries: a delivered mail could go out up to six times. Measured by a test added in Task 7 (red on the plan's code). Fixed locally with `closeFailedAfterSending` in `SmtpMailSender` (a `MailSendException` without any failed message is `Delivered`). Reasoning, bytecode evidence and tooth: Task 7 below. The controller should read that diff: it changes what the SMTP sender reports.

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
- **Differences from the plan:** none in the code. The commit holds the Task 4 files and `graphify-out` only, as the plan says.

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

**Lease arithmetic and fencing (care point 2).** The lease is `now() + lease` on the Postgres clock, taken in the claim transaction (`now()` is the transaction start, so the time between transaction start and the first byte of the send is already spent; the claim transaction is short). Measured: inside the send the row has between lease - 5 s and lease left (`theLeaseIsTheConfiguredTimeCountedFromTheClaim`, `Duration.ZERO` turns 5 tests red). `NotificationProperties` refuses a lease not longer than `connect + write + 10 x read` (60 s for 5 s each, the lease is 2 min). That formula bounds a server that goes silent. It does not bound every send, see Task 7. A failure is recorded only for the attempt that made it: `aSlowAttemptThatFailsAfterItsLeaseExpiredChangesNothing` holds attempt 1 mid-send, expires its lease, starts attempt 2, then lets attempt 1 report a timeout: the row stays `PENDING:2`, `last_error` empty, the lease of attempt 2 intact, a third claim finds nothing, and attempt 2 ends `SENT:2`. Dropping the attempt fence of `scheduleRetry` turns exactly this test red.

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

**Timeouts (care point 4).** Connect, read and write are set from three separate properties (5 s each by default). What is shown, and how:

| | evidence |
|---|---|
| read | measured: a server that never speaks gives `SMTP_TIMEOUT` in under 5 s (test); the same for a server that never confirms the end of the data (a server that never answers QUIT is `Delivered`, see the deviation). Without the property three behavioural tests and the wiring test are red |
| connect | measured with a throwaway probe (not committed): 192.0.2.1 port 25 (documentation range, never routed) with 500 ms gives `SMTP_TIMEOUT` after 518 ms; a plain `Socket.connect` to it with no timeout fails after 21 044 ms on this machine. Only the wiring test guards it, because no portable test can make a connect hang |
| write | inferred from the Jakarta Mail documentation (timer per write call); never exercised, no test can make a write of a small mail block. Only the wiring test guards it |

**What a drip-feeding server can still do.** The read timeout is per read, not per conversation, and so is the write timeout; the connect timeout covers the connect only. A server that sends one byte just under the read timeout resets it for ever. **Measured with a throwaway probe (not committed):** a fake server answering one byte every 300 ms against a 500 ms read timeout gave `Delivered` after 17 573 ms, against 6 s for the lease formula of those settings (`connect + write + 10 x read`). With the defaults (5 s timeouts, formula 60 s, lease 2 min) a server dripping a byte every 4.9 s would hold the conversation for about 59 bytes x 4.9 s = 4.8 minutes (inferred, scaled from the measurement, not run; longer replies make it longer). Consequences (inferred): (1) the lease can expire in the middle of a send; a second instance then claims the row and sends the same mail, and the first, when it finishes, records `SENT` (a success wins whatever the attempt) or has its failure ignored by the attempt fence: at-least-once again, not a lost mail, with one exception: if the send that outlives its lease is attempt six, the second claim sees six attempts and an expired lease and ends the row as `FAILED:ATTEMPTS_EXHAUSTED`, the late `markSent` then matches no PENDING row (`recorded=false`), and a mail that was delivered is stored as FAILED (inferred from `onClaim` and `markSent`; plan decision 2 working as designed; not run); (2) with one instance the job's single scheduler thread (Boot default, not measured) is stuck for the whole time, so no mail of any customer leaves meanwhile. Only the SMTP server named in the configuration can do it (an operator-set host, mailpit on the Compose network in this repo), not a user. The formula therefore bounds a server that goes silent, not every server. Not built: an overall deadline for a send would need the socket closed from another thread, which `JavaMailSenderImpl` does not expose; it would mean using the Jakarta Mail transport directly. DNS resolution of the host is not covered by the connect timeout and is not counted in the lease formula (inferred: the name is resolved when the address is built, before `connect` is called with its timeout; not measured).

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

## Known limits

- A crash between send and mark sends one mail twice (at-least-once). The inbox does not cover it. Two more ways to the same result: a reply to the end of the data that is lost or late (measured with a server that has the mail and never answers: the sender sees `SMTP_TIMEOUT` and the next attempt sends again), and a send that outlives its lease (a drip-feeding server, Task 7: measured 17.6 s against a 6 s formula).
- A confirmed booking can still be lost in three cases, see V2 above: the first start stopped between assignment and its callback (measured, 3 of 6 in a probe), a booking confirmed before the group's first assignment (by design, test 1), the group's offsets expired (inferred, not tested).

## Review rounds

## Not verified

- Tasks 6 and 7: the write timeout was never exercised; the SMTP sender never ran against mailpit or a real relay (a fake server in the test only); the meter scan and the "no `JavaMailSender` bean, so no mail health indicator" claim (plan decision 9) have no test of their own.

- Tasks 0 to 5 only: the `docker build` of the new notification image and of the six edited Dockerfiles (only `scripts/check-dockerfile-modules.sh` ran), and the new workflow `.github/workflows/notification.yml` with its trivy step (a `sed` copy of realtime's, never run on GitHub).
