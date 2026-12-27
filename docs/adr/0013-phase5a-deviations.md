# ADR 0013 – Phase 5a deviations and measured results

Status: complete for review (Tasks 0 to 12), 2026-12-27, on branch `feat/phase5a-realtime` from HEAD `fd3c9d8`. **The memory gate is not met at 1000 streams and met at 800**: no run passed the 80% rule with 1000 streams admitted; a6 and a7 passed with 800 admitted and 200 refused, with three configuration differences from the plan (Task 12, deviation 2) that the controller has to confirm; the first decision is the gateway `-Xmx176m`, which the brief did not list. One section per task of `docs/superpowers/plans/2026-12-27-phase5a-realtime.md`. Each section records what the implementer saw in this tree, where it differs from the plan, and why. Companion of ADR 0012 (design).

**Labels.** **measured** = run in this working tree and read in a command output; **read** = read in the tree, not run; **inferred** = follows from the above; **guess** = unverified; **plan (not re-run)** = copied from the plan, whose author measured it in a scratch project.

## Task 0

Baselines taken 2026-12-27 on branch `feat/phase5a-realtime`, HEAD `fd3c9d867e52e67fe1619f82a2aea13fb5819919`, `git status --short` empty before and after (measured).

### Ports and containers (measured, `docker ps`)

- Nine ticketpool containers up: booking (host 18084), gateway (8080), seat-inventory (8082), event-catalog (8081), payment (18083), kafka (9092), keycloak (8180), postgres (5432), redis (6379). Eleven `ziptrip-*` containers are up; three of them hold 8085 (activity), 8086 (expense) and 8087 (notification), which are the in-container ports of realtime, notification and waiting-room: only the host mapping needs the override (D14).
- Host ports 18085, 18086, 18087: no container maps them and `netstat -ano` lists no listener on them (measured). F14 holds.

### Memory baseline (measured, one `docker stats --no-stream` sample, the Task 12 "before")

| Container | Memory | Of limit |
|---|---|---|
| booking | 368.1 MiB | 71.90 % of 512 MiB |
| gateway | 279.8 MiB | 54.66 % of 512 MiB |
| seat-inventory | 378.7 MiB | 73.96 % of 512 MiB |
| event-catalog | 306.2 MiB | 59.81 % of 512 MiB |
| payment | 310.9 MiB | 60.71 % of 512 MiB |
| kafka | 404.8 MiB | 52.71 % of 768 MiB |
| keycloak | 516.7 MiB | 57.41 % of 900 MiB |
| postgres | 137.7 MiB | 35.86 % of 384 MiB |
| redis | 8.719 MiB | 6.81 % of 128 MiB |

Sum of the nine: 2711.6 MiB (plan F15 sample: 2707.6 MiB; the gateway reads 279.8 MiB here against 277.6 MiB there, booking 368.1 against 369.9). The Task 12 gate compares realtime and gateway against the gateway and booking figures above, one sample each, so a difference of a few MiB is noise.

### Disk (measured, `df -h`)

C: 476G size, 469G used, **7.8G free, 99 %** (Docker lives here, F16: no image build in Task 1). D: 164G free, 46 %.

### Polling baseline (measured, n = 3, F7 repeated in this tree)

Method: a scratch Node script outside the repo (Playwright from `web/node_modules`, headless Chromium, the Vite dev server started and stopped by pid): alice signed in through the UI, the event page open with 208 seats; a `MutationObserver` on the chosen seat button records `Date.now()` at every change of `data-status`; alice's token from the `ticketpool-cli` direct grant; `POST /api/bookings` with `paymentToken` `test_slow` for the last available seat, the time `tPost` taken when the 202 answer arrived; then `POST /api/bookings/{id}/cancel` (200 each time, nothing sold). Same browser page and same machine for both clocks.

| Sample | Seat | POST answer | POST answer to `held` on the map | Cancel to `available` on the map |
|---|---|---|---|---|
| 1 | C:4:16 | 202 | 4968 ms | 4984 ms |
| 2 | C:4:16 | 202 | 2968 ms | 4989 ms |
| 3 | C:4:16 | 202 | 2974 ms | 4992 ms |

- **held: 2968, 2974, 4968 ms** (measured, n = 3; min 2968, median 2974, max 4968). **These are not three draws from the uniform delay.** The script is phase-locked to the poll ticks (inferred from the script timing and the three values; no tick times were logged): sample 1 posts right after the page-load fetch, so the next tick is about 5 s away (4968); samples 2 and 3 post 2000 ms after the tick that showed the previous release (the script sleeps 2000 ms), so the next tick is about 3 s away (2968, 2974). The median is an artefact of the script. F7 (planning session: 4679, 2904, 2944) probably has the same shape, so the two sets agreeing says nothing about a distribution (inferred, not checked: the planning script is not in the tree).
- **Usable baseline:** "0 to 5 s plus one fetch" (inferred from `usePolling` at a fixed 5 s, F7), and worst case about 5 s seen in this tree (4968 ms, measured, n = 1 at that phase). Task 10 must compare its p95 against 0 to 5 s with randomised POST times, not against 2974 ms. A randomised baseline needs more than the 3 bookings Task 0 allows; Task 10 may take it.
- The cancel column has the same lock: the script cancels right after it sees `held`, i.e. right after a tick, so the next tick is about 5 s away every time (4984 to 4992 ms). It shows the worst case of the 5 s poll, not its median.
- The `transitions` field of the script (not in the table) repeats entries in samples 2 and 3 because the observers of the earlier samples stayed attached to the same button and pushed into the new array: a defect of the scratch script, not of the product. The times above use the first entry of the array only.
- Bookings created in this task: 3 (alice, `test_slow`, each cancelled at once; seat C:4:16 each time; no seat was sold). The 15 s `test_slow` payment delay was never reached: each booking was cancelled about 3 to 5 s after its POST, so no booking got as far as paying.
- Vite was started by the script (pid recorded) and killed by pid; `curl http://localhost:5173/` answers 000 afterwards (measured).

### Counts (measured)

`grep -c "COPY .*pom.xml" services/*/Dockerfile`: booking 7, event-catalog 7, gateway 7, payment 7, seat-inventory 7 (F13 holds). `ls services`: booking, event-catalog, gateway, payment, seat-inventory (no `realtime` yet).

### Deviations from the plan

- `/tmp/tp-4b2` (with `env.sh`, `bg.sh`, `mvnq.sh`) already existed before this task, so Task 0 did not need to create it (measured, `ls`). `/tmp/tp-4b2/env.sh` exports `PAYMENT_HOST_PORT=18083` and `BOOKING_HOST_PORT=18084` when a non-ticketpool container holds 8083 or 8084; it has no `REALTIME_HOST_PORT` line yet (Task 6 adds the Compose variable and must extend the script).
- The plan wrote "at most 3 samples (3 bookings)" and "the hold lasts up to 15 s"; nothing differed.

## Task 1

Module skeleton, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 0 commit. Test counts (measured, full run `mvn -B -pl services/realtime -am test`, BUILD SUCCESS): **messaging 62, realtime 11** (`ArchitectureTest` 10 including four non-vacuity rules, `NoDatabaseTest` 1). Longest line of that log: **538 characters** (measured; the limit is 100000). Longest line over the other Maven runs of this task (red, tooth, probe, `dependency:tree` and `package` runs): 1653 (the `NoDatabaseTest` mutation, which prints a context failure); the `package` and `dependency:tree` logs: 185.

### Red runs (measured)

- **COPY gate.** After the root pom listed `services/realtime` and before any Dockerfile edit: `bash scripts/check-dockerfile-modules.sh` exit 1, naming exactly booking, event-catalog, gateway, payment and seat-inventory. After the edits: exit 0, and `grep -c "COPY .*pom.xml" services/*/Dockerfile` gives 8 for all six Dockerfiles (each of the five old ones gained exactly one line; `git diff --stat` of the five: 1 insertion each).
- **Java tests, no main class yet** (pom, `logback-test.xml` and the two tests only): 11 tests run, 10 failures and 1 error. The ten ArchUnit failures are all "failed to check any classes" (20 occurrences of that message in the log, two per failure: detail and summary; ArchUnit 1.5.1 fails a rule that selects nothing by default), the error is `NoDatabaseTest`: "Unable to find a @SpringBootConfiguration". The red reason is an empty module, not a missing class: neither test names a main class, so there was no compile error. After the main classes: 11 tests, 0 failures.

### Teeth (measured; each file was restored from a saved copy; for the tracked files `git diff -- <file>` was empty afterwards, for the untracked provider test (the `wrong-topic` row) and the untracked pact the restore was checked by the later green runs and by `cmp` against a saved copy)

| Mutation | Result |
|---|---|
| `COPY services/realtime/pom.xml ...` deleted from `services/booking/Dockerfile` | gate exit 1, "services/booking/Dockerfile: missing line: COPY services/realtime/pom.xml services/realtime/pom.xml" |
| **As the plan wrote it:** `import org.apache.kafka.clients.consumer.KafkaConsumer;` added to `app/SeatStatus.java` | **10 tests, 0 failures: the rule stays green.** An unused import leaves no trace in the class file and ArchUnit reads class files. The plan's tooth does not turn `appIsFreeOfKafkaServletWebAndJackson` red. |
| The same import plus a field `private static KafkaConsumer<String, String> probe;` in `SeatStatus` | 2 failures: `appIsFreeOfKafkaServletWebAndJackson` and `onlyMessagingAndConfigTouchKafka` |
| a class in `app` calling `Instant.now()` and `UUID.randomUUID()` | `appNeverReadsClockOrRandomness` red (run together with the first `OutboxWriter` probe of an earlier run: 3 failures, exactly these three rules, before the web rule was narrowed) |
| a class in `web` with a field of `dev.ticketpool.messaging.OutboxWriter` (run alone, after the web rule was narrowed, see 4) | 2 failures: `libraryUseIsLimitedToEnvelopeCodecAndText` and `webDoesNotTouchMessaging`, no other rule |
| a class in `web` with a field of `dev.ticketpool.realtime.messaging.RealtimeMessages` (a field, because a string constant is inlined and leaves no trace in the class file) | 1 failure: `webDoesNotTouchMessaging` |
| a class in `web` calling `dev.ticketpool.messaging.Text.truncate(...)` | 10 tests, 0 failures (allowed: D11 and D12 have `ProblemAdvice` cut its log text with `Text`) |
| a class in `app` that takes an `InstantSource` and calls `instant()` | 10 tests, 0 failures (allowed, as D7 needs for `StreamHub`) |
| `@Import(MessagingConfiguration.class)` on `RealtimeApplication` (a mutation the plan does not name) | `NoDatabaseTest` error: `UnsatisfiedDependencyException` creating bean `outboxWriter` |

The probe classes were untracked scratch files, deleted afterwards; `git status` shows nothing but the staged Task 1 files.

### Deviations from the plan and findings

1. **Plan gap: the non-vacuity pairs cannot be green with only `RealtimeApplication`.** The plan asks that every rule be paired with a rule showing its packages contain classes, but Task 1 lists no class in `app`, `messaging` or `web`, and an empty package fails (measured above). I pulled forward the three smallest plan-named files: `app/SeatStatus` (complete, as in the plan table), `messaging/RealtimeMessages` (the four constants of the table) and `web/SseFrames`, **an empty shell with a private constructor** (Task 2 adds `frame(StreamEvent)`; its `SseFramesTest` will therefore fail to compile on a missing method, not on a missing class). Rejected: `package-info.java` and `allowEmptyShould(true)`, which would make the rules pass without checking anything. The pairs are `moduleHasClasses`, `appHasClasses`, `messagingHasClasses` and `webHasClasses` (a tautology that fails on an empty selection). Task 2 must keep these three files and fill them in rather than create them.
2. **Plan error: `pact.version` is not in the parent pom.** It is a property of booking's pom; `services/realtime/pom.xml` declares `<pact.version>4.7.7</pact.version>` itself.
3. **Plan gap: `src/test/resources/logback-test.xml`** copied from booking so non-Spring tests do not log at DEBUG.
4. **Clock rule differs from booking's.** Booking's rule for the saga types also bans a dependency on `InstantSource`; D7 has `StreamHub` take one, so `appNeverReadsClockOrRandomness` bans `now()` on `java.time`, `InstantSource.system()`, `Clock`, `System.currentTimeMillis`, `System.nanoTime`, `UUID.randomUUID`, `Math.random` and the Random classes, and allows an injected `InstantSource` (measured in the table). Package patterns are written in full (`dev.ticketpool.realtime.messaging..` for ours, `dev.ticketpool.messaging..` for the library), because a bare `..messaging..` matches both. The other-services list names `booking` where booking's own list names `realtime`. `webDoesNotTouchMessaging` forbids the realtime `messaging` package and the library except `Text` (D10 means our own layer; `ProblemAdvice` in `web` needs `Text`, as booking's rules allow it); the first version of the rule banned the whole library and was corrected before the commit.
5. **`NoDatabaseTest` cannot be red for the reason the plan gives** ("autoconfiguration wants a DataSource"). `dependency:tree` of `realtime` (measured) shows `spring-jdbc 7.1.1` through the library and **no** `spring-boot-jdbc`, HikariCP, Postgres, Flyway or jOOQ; Boot 4 keeps the DataSource autoconfiguration in `spring-boot-jdbc`, so there is none to run (inferred from the tree and from the green run). The test therefore asserts the three things that matter (no `DataSource`, `OutboxWriter` or `OutboxRelay` bean) and has teeth only through the `MessagingConfiguration` import in the table.
6. **`application.yaml`** is not a copy of booking's: no `group-id` (D4), no `auto-offset-reset`, no producer, admin or listener block, no datasource, no `messaging.relay`; kept: issuer and JWKS pair, `enable-auto-commit: false` and the two fetch limits of the plan, port 8085, `server.shutdown: graceful`, `spring.threads.virtual.enabled: true`, health-only exposure with probes. **Also kept from booking, not in the plan's list:** `spring.servlet.multipart.enabled: false` and `spring.mvc.formcontent.filter.enabled: false` (the 4b-2 500-with-stack-trace lesson, F19). Consequence for Task 5: its multipart test will not be red for a missing property; its tooth is to remove those two lines. No `realtime.*` properties yet: each arrives with the class that binds it.
7. **Health is 401 until Task 5.** The jar built by `mvn -pl services/realtime -am package -DskipTests` was started on port 18085 (8085 is held by `ziptrip-activity`, F14), twice, and stopped by pid each time (afterwards no listener on 18085: `curl` answers 000 and `netstat` shows none). First run: `Started RealtimeApplication in 2.576 seconds`, no "generated security password" line in the log. Second run, HTTP codes with `curl -w '%{http_code}'`: `/actuator/health` 401, `/actuator/health/liveness` 401, `/actuator/health/readiness` 401, `/actuator/env` 401, a stream path without token 401 (all measured). The plan puts `SecurityConfig` in Task 5; it must permit `/actuator/health/**` (as booking does) before any health probe can work. `deploy/compose/compose.yaml` has health checks only for postgres, redis and kafka (measured, grep): no JVM service has one today, so nothing breaks yet; whether realtime gets one is a Task 6 decision.
8. **Plan error that affects Tasks 4 and 5: `Text.cut` does not exist.** The library method is `Text.truncate(String value, int max)` (read, `libs/messaging/.../Text.java`). D10, D11 and D12 name `Text.cut`.
9. **`Dockerfile`** is booking's with the names changed (verified with `diff`: only the four `booking` lines and `EXPOSE 8085`); `JAVA_OPTS` is still `-XX:+UseZGC -XX:+UseCompactObjectHeaders -XX:MaxRAMPercentage=75`. D7 asks for `-Xmx128m` and `MaxDirectMemorySize=64m`; that is not in Task 1's list, so Task 6 (Compose) or Task 5 has to set it (open).
10. **Workflow.** `.github/workflows/realtime.yml` differs from `booking.yml` only in names, in `scripts/check-dockerfile-modules.sh` added to both `paths` lists and in the gate step, which comes **after** `actions/checkout` (the plan says "first step", but the script is not on the runner before checkout). Same action SHAs as booking. The root `pom.xml` is in its paths, so adding a module later triggers the gate.
11. **Gate script.** Matches the whole line after stripping CR, reads the module list from `pom.xml`, exit 2 when it finds no module or no Dockerfile (a broken parse cannot pass silently). Committed with mode 100755 (`git ls-tree HEAD` shows `100755`, measured).
12. **Duplicate `org.json.JSONObject` warning** at the start of the Spring tests (android-json and org.json on the test classpath): logs of earlier runs in `/tmp/tp-4b2` (for example `b4c-prov-others.log`) show it too, so it is not new (which module produced those logs was not checked).

### Not verified in Task 1

- The `realtime` image: no `docker build` was run (rule of the task), so the new Dockerfile and the `COPY` order in the five old ones are checked only by the gate script and by their resemblance to booking's (inferred: same shape).
- The new workflow has not run; its YAML is checked only by `diff` against `booking.yml`.
- The Pact dependencies and the messaging `test-jar` are declared and resolved (the build is green) but nothing in Task 1 uses them.

## Task 2

Fact mapping and SSE frames, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 1 commit. Test counts (measured, full run `mvn -B -pl services/realtime -am test`, BUILD SUCCESS): **messaging 62, realtime 73** (`ArchitectureTest` 10, `FactMapperTest` 51, `NoDatabaseTest` 1, `SseFramesTest` 11; the parameterised tests count once per argument). Longest line of that log: **538 characters** (measured; limit 100000). Longest line over all thirteen Maven runs of this task (red, first green, ten mutation runs, final): **957** (the `MAX_SEATS + 1` mutation, whose assertion prints the 101-seat list).

### Red run (measured)

Both tests and the golden file were written before any main class. `mvn -B -pl services/realtime -am test`: messaging 62 tests green, then `BUILD FAILURE` in `realtime` at test compilation: 12 "cannot find symbol" errors for `FactMapper`, `SeatChange`, `StreamEvent` and `SseFrames.frame`. The red reason is a missing class and method, as the plan expects. After the classes: 73 tests, 0 failures, first run.

### Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; the runs used `-Dtest=<class> -Dsurefire.failIfNoSpecifiedTests=false`)

| Mutation | Result |
|---|---|
| **Plan:** `SeatsSold` mapped to `HELD` in `FactMapper` | 2 failures: `mapsSeatsSoldToSold` and `aStrayReasonOnAHeldOrSoldFactIsDropped` |
| **Plan:** frames end with `\r\n\r\n` instead of `\n\n` in `SseFrames` | 9 failures of 11, among them `framesMatchTheGoldenFileByteForByte` and `dataIsOneLineEvenWhenASeatKeyContainsANewline` |
| canonical check of the event id removed (`return Optional.of(id)`) | 1 failure, `ignoresNonUuidEventId`, argument 7 of 9: the upper-case form of the real id (read from the log). the other eight arguments (among them `1-1-1-1-1` and the short and long forms) stay rejected by the length test and the parser, which this mutation leaves in place |
| seat limit `> MAX_SEATS + 1` | 1 failure, `ignoresMoreThan100SeatsOrASeatKeyLongerThan100` (line of the 101-seat assertion) |
| key limit `> MAX_SEAT_KEY_LENGTH + 1` | 1 failure, the same test (line of the long-key assertion) |
| `reason` kept for HELD and SOLD (`status == AVAILABLE` test removed in the mapper) | 1 failure, `aStrayReasonOnAHeldOrSoldFactIsDropped` |
| `isIntegralNumber()` test removed from the version check (`canConvertToLong()` kept) | 1 failure, `ignoresAVersionThatIsNotAnIntegerLiteral`, argument 4 of 7: `5921.0`. So Jackson 3 `canConvertToLong()` is true for a float with an integral value (measured), and `isIntegralNumber()` is what keeps the strict integer rule |
| `reason` written for any status in `SseFrames` (`status == AVAILABLE` test removed) | 1 failure, `noReasonFieldOnHeldOrSold` |
| `isString()` test removed from the seat element check | red: `ignoresAnEmptySeatListOrASeatThatIsNotText` fails with `JsonNode 'BooleanNode' method stringValue() cannot convert value true to java.lang.String` |

The last row is a finding about Jackson 3 (measured): `JsonNode.stringValue()` **throws** on a node that is not a string, so every accessor in `FactMapper` sits behind an `isString()` or `isIntegralNumber()` test; that is what keeps "never throws" true.

Harness note: my first mutation harness restored a file by a reverse edit; for the "reason kept" row the reverse string matched twice, the restore failed, and `FactMapper.java` stayed mutated for the next run (the version row), whose first result therefore carried a second failure that belonged to the earlier mutation. I reset the file from the index (`git checkout -- <file>`, the Task 2 files were staged), made the harness restore from a saved copy of the file, re-ran the "reason kept" and the `isString()` rows on a clean file and re-ran the version row (a separate run, the one in the table). `git diff --stat` after every run was empty for the file just mutated.

### Decisions where the plan is silent, and deviations

1. **Plan: the fact must be an object with `seats`, `eventId`; nothing said about `version`, an empty `seats`, or the `reason`.** Chosen and pinned by tests: an **empty `seats` array, a seat that is not text, and a missing or non-integer `version` (text, 5921.0, 5921.5, boolean, array, above `long`) make the whole fact ignored**; a `SeatsReleased` with a **missing or unknown `reason` still becomes AVAILABLE with `reason` null** (a release is not lost over a label); a `reason` on a Held or Sold fact is dropped. The version rule is strict although `version` is informational (D3): `SeatChange.version` is a primitive `long`, a missing value would have to be invented, and an ignored fact is logged by the consumer (Task 4) where an invented 0 would not be.
2. **Event id: only the canonical lower-case 36-character form is accepted** (`UUID.fromString` alone accepts `1-1-1-1-1`); an upper-case id is ignored. Seat-inventory writes `UUID.toString()`, so this matches the only producer (read, `SeatMessages.SeatFact`).
3. **`CloseReason` is nested in `StreamEvent`** (the plan lists it under `StreamEvent.java` and names no file for it): `StreamEvent.CloseReason`. `Ping` is a record with no components.
4. **`SeatChange` copies its seat list** (`List.copyOf`) and refuses null `eventId` and `status`: one instance is shared by every subscriber of an event, across threads. It does **not** check "reason only when AVAILABLE": the mapper never builds one and the writer drops it (tested), so the rule lives in the two places that matter.
5. **`SseFrames` stays package-private** (Task 1 shell) with a static `frame(StreamEvent)`; the test lives in package `web`. The data object is an insertion-ordered `ObjectNode`, so the golden order is the order of the `put` calls; I did not try a `Map` (not measured whether Jackson 3 would sort it). `reason` is written only when the status is AVAILABLE and the reason is not null.
6. **`SseFrames.frame` writes the enum name for every `CloseReason`, including `CLIENT` and `ERROR`**, which are not wire values (D2 lists OVERFLOW, RESTART, TOKEN_EXPIRED, SHUTDOWN, and only those four are pinned by test). Task 5 must not send the other two; nothing enforces it yet.
7. **Golden file** `services/realtime/src/test/resources/contract/stream-frames.txt`: LF only, every frame ends in a blank line including the last (the file ends `}\n\n`, measured with `od -c`), five frames, event id `e0000000-0000-4000-8000-000000000001` (the dev event of the repo), field `eventId`, no `"key"` field. **`.gitattributes` has no rule for it** (it covers `pacts/*.json` and `*.sh` only; the file is outside this task's list, so I did not edit it): `core.autocrlf` is `false` on this machine (measured), but a Windows clone with `autocrlf=true` would check the file out with CRLF and `framesMatchTheGoldenFileByteForByte` would go red there (inferred, not run). A line `services/realtime/src/test/resources/contract/*.txt text eol=lf` would close it; the Task 7 web test reads the same file.
8. **Test envelopes** are built from format strings (`"key":"%s"` with the id as an argument), so no UUID sits behind a `key` in the source text (the gitleaks rule). gitleaks is not installed here, so the rule itself was not run on these files (not verified).
9. **`FactMapper`** is a public final class with a no-argument constructor and an instance method `toChange`, as the plan's table reads; it takes only what the envelope carries (`type` and `payload`); the envelope `key` is not used.

### Not verified in Task 2

- gitleaks on the new test files (not installed).
- A checkout with `autocrlf=true` (see 7).

## Task 3

Subscription and StreamHub, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 2 commit. Test counts (measured, full run `mvn -B -pl services/realtime -am test`, BUILD SUCCESS): **messaging 62, realtime 129** (`ArchitectureTest` 10, `FactMapperTest` 51, `NoDatabaseTest` 1, `SseFramesTest` 11, `SubscriptionTest` 17, `StreamHubTest` 19, `StreamHubStressTest` 20 repetitions of one test). Longest line of that log: **538 characters**; longest over every other Maven run of this task (red, greens, about forty mutation runs, 40 stress invocations): 538 (measured; limit 100000). The stress invocations alone: 221.

### Red run (measured)

Tests first (`SubscriptionTest`, `StreamHubTest`, `StreamHubStressTest`, `MutableClock`), no main class: `mvn -B -pl services/realtime -am test`: messaging 62 green, then `BUILD FAILURE` at test compilation, 200 "cannot find symbol" lines (each error is printed twice) for `Subscription`, `StreamHub`, `StreamLimits`, `StreamClosed`, `CapacityExceededException` and `NotReadyException`. A missing class is the red reason, as the plan expects. After the classes: 127 tests (before the two additions below), 0 failures, first run.

### Design as built

- **`Subscription`**: one `ReentrantLock` with one `Condition`, an `ArrayDeque` bounded at the queue capacity, and the close reason. `offer` takes the lock for a few instructions, never waits: queued, or false with the reason set to OVERFLOW. `close` sets the reason once and wakes the reader. `next(Duration)` returns queued deltas first, then **one** `Resync(reason)` for any close, then empty at once. The close callback runs **after** the lock is released, on whichever thread closed it.
- **Expiry**: `next` checks the clock (an `InstantSource`) at the start of every pass and waits `min(remaining timeout, expiresAt - now)`; a busy stream expires too, its queued deltas first. Durations are compared before `toNanos()` so `Instant.MAX` cannot overflow (tested).
- **`StreamHub`**: one lock guards the ready flag, the two caps and the registry, so the ready check, both cap checks and the registration are one step. `publish` takes no lock: it reads a `ConcurrentHashMap` of `CopyOnWriteArraySet` per event. `setReady(false)` flips the flag and takes its snapshot under the lock and closes with RESTART outside it. `closeAll` and the close callback of the hub also run outside every lock. The hub starts **not ready**.
- Stream ids are a counter formatted `%08x` (the ArchUnit rule bans randomness in `app`); `StreamLimits` refuses non-positive values and has `defaults()` (1000, 10, 64, 15 s).

### Deviations from the plan, and decisions where it is silent

1. **D7 says `ArrayBlockingQueue` (64); I used a lock-guarded `ArrayDeque`.** The plan's own test needs a Resync after three queued deltas in a subscription of capacity three (a fourth slot that is not a delta), and a reader blocked in `next` for 15 s must wake when the stream is closed; an `ArrayBlockingQueue` does neither without a sentinel item and an extra slot. Behaviour as D7 states it: bounded at the capacity, FIFO, the producer never waits for a reader.
2. **`StreamClosed` is not in the plan's file list** although the hub constructor takes a `Consumer<StreamClosed>`: new `app/StreamClosed.java`, `record StreamClosed(String id, UUID eventId, CloseReason reason, long seconds, long sent, int open)`. It carries no user key (D11: no `sub` in logs; a test pins that the record text holds neither user key). `sent` is the number of events handed out by `next` **when the close happened**, so it undercounts deltas still queued and counts the Resync only when it was already read.
3. **`next(Duration)` declares `InterruptedException`** (the plan's signature has none): it blocks.
4. **A package-private `StreamHub.watchers(UUID)`** exists only for tests (see the teeth: without it nothing observable showed whether closed subscriptions were removed from the per-event index).
5. **Plan D3/D7 do not say what `closeAll(reason)` does to later subscribers: nothing.** It closes the registered ones and does not stop new ones. **For Task 5: shutdown should call `closeAll(SHUTDOWN)` and then `setReady(false)`** (the second call also closes a subscriber that slipped in between, with RESTART, and refuses the next). There is no shutdown latch; I did not add one (not in the plan, not tested).
6. **Task 4 note:** `setReady(false)` already closes everything with RESTART, so the plan's "`closeAll(RESTART)` + `setReady(false)` before every re-position" is one call too many (harmless).
7. **Protocol for the Task 5 drain loop (found by the stress test, see below).** `Ready` is not queued by the hub (it would use a slot of the capacity): the controller writes `ready` after `subscribe` and before the first `next`. In the loop an **empty result is only a timeout**: write `ping` and call `next` again. **Do not stop on "empty and `closedBy()` present"**: a close can land right after a timed-out `next`, and stopping then loses the queued deltas and the Resync. Stop when `next` **returns** a `Resync`, and write its frame only when the reason is OVERFLOW, RESTART, TOKEN_EXPIRED or SHUTDOWN (a `Resync(CLIENT)` or `Resync(ERROR)` ends the loop without a frame, item 8); that way the client is told why the stream ends. `next` has one reader per subscription (the drain thread); `offer` and `close` may come from any thread. The close callback runs on the closing thread: on the Kafka thread for an OVERFLOW during `publish`, on the drain thread for an expiry, so it must be short (logging and counters only) and **must not throw**: an exception from the `StreamClosed` consumer aborts the `publish` loop (later subscribers miss that delta without a trace) and aborts `closeAll` and `setReady(false)` part-way (streams stay open). The hub does not guard against it.
8. **`Resync(CLIENT)` and `Resync(ERROR)` exist** (every close yields its Resync from `next`) but are not wire values (see Task 2, 6): the controller must not write them. In the stress test, a Resync read for a close made by the reader itself is expected.
9. **Test classes carry `@Timeout`** (30 s unit, 90 s per stress repetition) after a run hung (see teeth).

### Stress test (`StreamHubStressTest`, 20 repetitions per run, each on a new hub)

Cap limits 40 streams, 6 per user, queue 16. Phase 1, exact: 30 threads of one user race for the per-user cap (exactly 6 get in), then 120 attempts of 12 users race for the total cap (exactly 40 get in, no user above 6), all behind a start latch. Phase 2, chaos: one publisher per event (as Kafka gives one partition per key), 30 µs between publishes, versions 1, 2, 3 and so on; 8 workers cycling 40 subscribe, read (fast or slow), close, overflow; a toggler running `setReady(false)`, a thread running `closeAll(SHUTDOWN)`, a watcher sampling `openCount()`. One witness subscriber is registered before the publishers start and never reads. Asserted: per subscription the versions are consecutive (no gap before the Resync); the first version is at most "last version started when `subscribe` returned" plus 1; one Resync, last, and `next` after it empty at once; its reason equals `closedBy()`; OVERFLOW only with at least a full queue read; the witness holds exactly versions 1 to 16 then Resync OVERFLOW; every subscription that was open before a `setReady(false)` is closed when it returns; `subscribe` is refused right after it; a subscription that `subscribe` returned while the hub was fully not ready is already closed; `openCount` stays within 0 to 40; at the end `closeAll` leaves `openCount` 0 and no subscription in the event index; the close callback fired exactly once per subscription with the reason of `closedBy()` and `open` below the cap; and a user that was churned can open exactly 6 streams again, a seventh is refused.
Mix per repetition (measured once on the final test, with a temporary print that is not committed, 20 repetitions): 76 to 189 subscriptions opened (the other cycles of the 8 workers met a not-ready window and were refused); CLIENT 60 to 149, OVERFLOW 2 to 36, RESTART 0 to 8, SHUTDOWN 0 to 7; 900 to 11400 deltas per event. An earlier version of the test (without the 2 ms not-ready hold) gave 172 to 364 subscriptions, CLIENT 125 to 278, OVERFLOW 34 to 81, RESTART 3 to 13, SHUTDOWN 0 to 13. The first version (no pause between publishes) gave 71 to 84 % OVERFLOW and 0 to 6 RESTART per repetition (measured the same way), so most subscriptions never lived; the 30 µs pause fixed that.

**Runs in a row (measured):** after the final change, `mvn -B -pl services/realtime -am test -Dtest=StreamHubStressTest` **twice 20 invocations, each its own JVM and each 20 repetitions: 40 of 40 BUILD SUCCESS, 800 repetitions, 0 failures** (log lines at most 221 characters). **An earlier set of 20 invocations had one failure in 400 repetitions** (`empty after close before the Resync was read`): the test itself assumed that an empty `next` followed by a present `closedBy()` meant the Resync had been read; a close can land between the two. That is the hazard of item 7, not a hub defect. I removed the assertion and added `anEmptyNextIsOnlyATimeoutSoACloseRightAfterItStillDeliversTheResync`; the two sets above ran after it.

### Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards; runs with `-Dtest=... -Dsurefire.failIfNoSpecifiedTests=false`; the stress rows are the final test, the others of the final unit tests)

| Mutation | Result |
|---|---|
| **Plan:** `offer` blocks until there is room | red: `aSlowSubscriberDoesNotBlockOrDelayTheOthers` "execution timed out after 10000 ms"; also two timeouts of 30 s (`anOverflowFreesTheSlotToo`, `aFullQueueClosesTheConnection...`). **First attempt hung for more than 500 s** (no `@Timeout` yet, a test thread blocked for ever): I killed my own Maven JVM and surefire fork by PID (two processes) and added the timeouts. The 2 mutation runs that overlapped with the hung JVM were run again. |
| **Plan:** per-user check dropped | red: `capsReturnCapacityExceededForTotalAndPerUser`; stress 20 of 20 repetitions red (30 racers of one user all get in; run on the earlier version of the stress test, whose first phase is unchanged) |
| `close` does not wake the reader | red: `closeWakesANextThatIsBlockedForLong` (5 s join) |
| close callback of `Subscription` inside its lock | red: `theCloseCallbackRunsOutsideTheSubscriptionLock` |
| close callback of the hub inside the hub lock | red: `theCloseCallbackRunsOutsideTheHubLock` |
| wait not capped by `expiresAt` | red: `theWaitIsCappedByExpiresAt...` "timed out after 10000 ms" |
| expiry test shifted by an hour | 4 failures and 1 error in `SubscriptionTest` and `StreamHubTest` (the error is `Instant` overflow of `Instant.MAX` + 1 hour in my mutation, not in the product) |
| event index keyed by one constant (all events share subscribers) | 3 failures: `deltasArriveInOrderAndOnlyForTheirEvent`, `publishingForAnEventNobodyWatchesChangesNothing`, `closedSubscriptionsAreForgottenByTheEventIndex` |
| `setReady(false)` does not close | red: `setReadyFalseClosesAllWithRestartAndRefusesNewOnes` |
| closed subscriptions never leave the event index | **first attempt: BUILD SUCCESS, 38 tests, nothing red** (the leak is not observable through the public API). Added `watchers(UUID)`, `closedSubscriptionsAreForgottenByTheEventIndex` and an end-of-run check in the stress test: now red in both (stress 20 of 20) |
| per-user count never decremented | **first attempt: only 2 unit errors, the stress test stayed green** (it reused a fresh user at the end). The end check now reuses users that were churned: stress 20 of 20 red (errors) |
| `offer` drops the oldest delta instead of closing (silent gap) | stress 20 of 20 red (through the witness) |
| `offer` silently drops every 97th delta | stress 20 of 20 red ("gap 387 to 389" and "first version 389 after subscribe saw 387" are from the first run of this mutation; the run on the final test was also 20 of 20) |
| close guard removed (callback fires more than once) | stress 17 of 20 red (callbacks per subscription) |
| caps checked, lock released and taken again, then registered (check-then-act) | stress 20 of 20 red (a user with 7 open streams against 6) |
| **extra (not in the plan): ready check before the hub lock** | stress **1 of 20** red (earlier version of the test: 2 of 20): the window is a few nanoseconds, so this tooth is probabilistic |
| the same plus a 300 µs pause before the lock | stress 7 of 20 red (earlier version: 11 of 20) |

So the stress test **does** catch the ready race, but only in a minority of repetitions with the plain mutation; the unit test `setReadyFalseClosesAllWithRestartAndRefusesNewOnes` cannot see it at all (single thread). I cannot claim the race is proven absent; I can claim the hub holds the lock across check and registration (read) and that 800 repetitions of the stress test found nothing.

### Not verified in Task 3

- The hub under the real Kafka thread and real servlet threads (Tasks 4 and 5); virtual-thread behaviour of `ReentrantLock` and `awaitNanos` (inferred to park without pinning on JDK 25, not run).
- The cost of `publish` with 1000 subscribers on one event (one short lock per offer, linear in the subscribers): not measured.
- Memory per `Subscription` (F10 stays with Task 12).
- gitleaks on the new test files (not installed).
- The stress test has only run on this machine. It keeps four threads spinning (three publishers and the `openCount` watcher) next to the workers, so its first run on a small CI runner (two cores) is the real test of its timing; it uses only bounded waits and `@Timeout(90)` per repetition, so a slow runner should fail it loudly, not hang it.

## Task 4

Kafka fact consumer, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 3 commit. Test counts (measured, full run `mvn -B -pl services/realtime -am test`, BUILD SUCCESS): **messaging 62, realtime 139** (`ArchitectureTest` 10, `FactConsumerKafkaTest` 9, `FactMapperTest` 51, `KafkaConsumerConfigTest` 1, `NoDatabaseTest` 1, `SseFramesTest` 11, `StreamHubStressTest` 20 repetitions, `StreamHubTest` 19, `SubscriptionTest` 17). Longest line of that log: **538 characters**; longest over the 29 Maven logs of this task (probes, red runs, greens, 13 mutation logs, repeat runs; the second full run, after the last edit, also gave 538): **569** (measured with awk; some mutation logs hold bytes that awk reports as invalid multibyte, so those counts may be bytes; the limit is 100000). Before the last round of edits (the advisor review: container liveness, group assertion, fetch limits) the Kafka tests ran green three times in a row (10 of 10 each: `FactConsumerKafkaTest` 8, `KafkaConsumerConfigTest` 1, `NoDatabaseTest` 1); after it, `FactConsumerKafkaTest` ran green once alone (9 of 9) and once in the full run above. Not repeated three times after the last edit.

### The "no group.id" claim and the fallback decision (measured)

A throwaway test (deleted before the commit) ran a spring-kafka 4.2.1 `KafkaMessageListenerContainer` with manual partitions `TopicPartitionOffset(topic, partition, absolute end offset)`, `DefaultKafkaConsumerFactory` with **no `group.id`**, `enable.auto.commit=false`, `auto.offset.reset=none`, on the Testcontainers broker, three partitions, three records before the start and three after:

| Probe | Result |
|---|---|
| Container, `AckMode.MANUAL` | starts; reads exactly the 3 new records, none of the 3 old ones; `Admin.listConsumerGroups()` is empty; the error handler was never called |
| Container, default `AckMode` (BATCH) | the same: starts, 3 new records, no group, no error handler call, no exception |
| `container.getAssignedPartitions()` | lists all 3 partitions **0 ms after `start()`**: it is not a signal that the consumer is positioned |
| `consumer.partitionsFor(missingTopic, 5 s)` | returns an empty list in **11 ms** (no exception, no 5 s wait) |
| Topic deleted and recreated with a shorter log, `auto.offset.reset=none` | `OffsetOutOfRangeException` reaches `CommonErrorHandler.handleOtherException`, **3395 calls** counted in the 2 s the probe slept after the first call (a tight loop until the container is stopped; the time to the first call was not logged) |
| The same with `auto.offset.reset=latest` | **silent loss**: the container read `[live-before-delete, new1, new2]` and `new0` never arrived, no error handler call |

**Decision: the spring-kafka container stays; the plan's fallback (a plain `KafkaConsumer` loop) is not used**, because the container accepted a missing `group.id` (the condition the plan names). Nothing in the container refused to start.

No image was pulled: `Pulling docker image` appears in none of the 29 logs (measured, grep); `apache/kafka:3.9.1` was already local.

### Red run (measured)

Tests first (`FactConsumerKafkaTest`, `KafkaConsumerConfigTest`, `FactJson`) and no `FactConsumer`: `BUILD FAILURE` at test compilation, 24 "cannot find symbol" lines for `FactConsumer` (a missing class is the red reason, as the plan expects). **Honest note:** I had written a first `FactConsumer` before the tests while probing; for the red run I moved that file out of the tree and moved it back afterwards, so the red run is real but the code was not written after it.

### Design as built

- **`FactConsumer`** (`messaging`, `SmartLifecycle`, phase 0): `start()` returns at once and starts one supervisor thread (`fact-consumer`). Cycle: (1) one probe consumer for the life of the supervisor; `partitionsFor(topic, 5 s)` until the topic exists (empty list: one INFO line on attempt 1 and on every 15th, wait `retry`); (2) `endOffsets` of every partition, resolved **before** the container starts; (3) a `KafkaMessageListenerContainer` with those absolute offsets, no `group.id`, `AckMode.MANUAL`, then `hub.setReady(true)`; (4) wait for the first failure the container reports, **checking once a second that the container is still running** (a container that dies without calling the error handler is reported as a failure too); (5) `hub.setReady(false)` (closes every stream with RESTART), stop the container from the supervisor thread, wait `retry`, go to 1. `stop()` interrupts the supervisor and joins it (15 s); it also ends with `setReady(false)`.
- **Consumer properties** are forced in one place (`FactConsumer.consumerProperties`), so tests and production use the same code: `group.id` removed, `enable.auto.commit=false`, `auto.offset.reset=none`, `allow.auto.create.topics=false`, String deserializers.
- **Escalation**: the container's `CommonErrorHandler` (`handleOne` and `handleOtherException`) completes one future; the supervisor owns the stop. `ListenerExecutionFailedException` is unwrapped so the log line names the real cause. **A container that dies without calling the handler** (spring-kafka's consumer thread logs "Stopping container due to an Error" for an `Error` and ends; measured, `AssertionError` thrown out of the hub's close callback) is caught by the one-second liveness check (`isRunning()` false) and goes down the same path. Before that check existed the same test was red: the supervisor waited for ever, the hub stayed ready and the bystander stream stayed open (ConditionTimeout 20 s). The realistic trigger is an `OutOfMemoryError` under the planned `-Xmx128m` (inferred; not run).
- **Per record**: decode with `EnvelopeCodec` and map with `FactMapper` inside a `catch (RuntimeException)`: a failure logs one line (`skipped a record of <topic>-<partition>@<offset>: <class>: <message cut to 200> [caused by <class>]`, no stack trace) and goes on. **`hub.publish` is outside that guard**: a failing publish is not a poison record; it escalates and repositions.
- **Counter** `realtime.facts.consumed{type}` (D11) is registered here, after a record mapped and before it is published. Task 5 must not register it again.
- **`KafkaConsumerConfig`** wires `FactConsumer` from Boot's `KafkaProperties.buildConsumerProperties()` and `RealtimeMessages.FACTS`, retry 2 s (a constant: no property yet).

### Deviations from the plan, and decisions where it is silent

1. **Start offsets are absolute and resolved before the container starts**, not `SeekPosition.END` (a seek to the end is lazy: ready could be set before the position is fixed). **Ready is set right after `container.start()`**, because the probe above shows no signal of "positioned" (`getAssignedPartitions()` is full at 0 ms). Why that is safe (inferred, not provable by a test): every record at an offset at or after the fixed start is read, so a fact committed after a stream registered is delivered; a delay between ready and the first poll only delays a delta. The plan's "ready when all partitions are positioned" therefore means "the start offsets are fixed and the container started".
2. **`auto.offset.reset=none`** (plan: silent). `latest` is a silent gap (measured above). Out-of-range offsets now reposition.
3. **`hub.closeAll(RESTART)` + `setReady(false)` is one call** (`setReady(false)`), as Task 3 note 6 said.
4. **The consumer catches `RuntimeException`** around decode and map, not only `MalformedMessageException`: a record with a null value (a tombstone) throws `IllegalArgumentException: argument "content" is null` from Jackson (measured in the log of the poison test).
5. **"A 1 MB value"** is 1 000 000 characters: a value of 1 048 576 bytes plus the record overhead is over the producer's default `max.request.size` (inferred from the limit, not run).
6. **Files outside the Task 4 list, and why:**
   - `config/KafkaConsumerConfig` also declares the `InstantSource` bean and a **`StreamHub` bean** (`StreamLimits.defaults()`, a no-op close callback). **Plan gap:** neither Task 4 nor Task 5 lists a class that creates the hub, and the consumer bean cannot exist without one. Task 5 replaces the callback with the D11 logging and metrics (it must not throw, Task 3 note 7) and binds `RealtimeProperties`.
   - `NoDatabaseTest` now has `properties = "spring.kafka.bootstrap-servers=localhost:1"`. Without it the context's `FactConsumer` would connect to `localhost:9092`, which on this machine is the controller's live Kafka. The test also shows that the context starts in about 1 s (1.011 s, measured) with a dead broker; closing the context (the supervisor interrupted while its probe waits) happens at JVM exit and is not timed.
   - New test classes the plan does not list: `KafkaConsumerConfigTest` (the Spring wiring: bean to hub from the real topic name) and `FactJson` (builds facts from parts, no UUID in a `"key"` literal).
7. **`everyInstanceSeesEveryFact`** sends events 0, 1 and 2 to partitions 0, 1 and 2 explicitly: three random keys can all hash to one partition. It also checks the `realtime.facts.consumed` count (30 per consumer).
8. **`startsAtTheEnd...` asserts on the counter, not only on the hub**: the hub drops a fact that has no subscriber and a test can only subscribe after ready, so with a seek to the beginning the 5 old records could pass before the subscription exists and the test would stay green.
9. **`noConsumerGroup...` was wrong in its first version.** It compared the set of groups before and after; under the group mutation it stayed green (8 tests, nothing red) because an earlier test of the same class on the same broker had already created the mutant's group before the snapshot was taken. A first rewrite asked every group for its committed offsets and required none on this test's topic, which dropped the plan's literal check; it now asserts both, while the consumer runs and after it stopped: `listConsumerGroups()` is empty (safe because nothing else in this module's tests creates a group; a later test that does must filter), and no group holds an offset of this test's topic.
10. **`aTopicThatAppears...`** uses its own `apache/kafka:3.9.1` broker (auto-create off) and the real topic name; the other tests share the JVM broker of `KafkaTestSupport` with one topic per test. Retry is 200 ms in the tests, 2 s in `KafkaConsumerConfig`. Measured over 15 runs (this test ran in 15 Maven runs of this task): the consumer was ready **124 to 148 ms** after the topic was created and the first fact reached the hub **286 to 326 ms** after it was created. ADR 0010 measured 0.2 to 1.0 s for booking. With the production 2 s retry the wait is up to about 2 s (inferred from the loop, not measured).
11. **`repositioningClosesStreamsWithRestartAndMarksNotReady`** uses the real trigger (topic deleted and recreated on the shared broker, unique topic name), not a test hook. It asserts the old stream closes with RESTART, `subscribe` throws `NotReadyException` right after (the retry is 1 s in that test, so the window is open), and that the consumer reads again afterwards. A fact produced between the recreation and the new end offsets is skipped by design (the log shows `[0@1, 1@0, 2@0]` after the reposition: the recreated topic already held that fact).
12. **`aFailingPublishIsNotAPoisonRecord...` and `aContainerThatDiesWithoutTellingTheErrorHandler...`** are tests the plan does not list. The first follows from keeping `publish` outside the guard: a hub whose close callback throws once makes `publish` throw; the consumer must reposition, not log a skipped record. The second throws an `Error` the same way and checks that the consumer repositions and delivers again (item above, liveness check).
13. **The test consumers get the production fetch limits** (`fetch.max.bytes` 1048576, `max.partition.fetch.bytes` 262144, as `application.yaml`), so the 1 000 000-character poison record meets them.
14. **`-Dtest=A+B` runs nothing** (BUILD SUCCESS, no tests, 17 s): `+` joins methods, not classes. Use a comma. I lost one run to it.

### Teeth (measured; the mutated file was restored each time and `git diff -- <file>` was empty afterwards, bytes 0)

| Mutation | Result |
|---|---|
| **Plan:** `endOffsets` replaced by `beginningOffsets` | 2 red: `startsAtTheEndAndIgnoresOldRecords` (the counter) and `repositioning...` |
| **Plan, first attempt:** group id set and `AckMode.BATCH` | **8 tests, 0 failures: the tooth did not bite** (item 9). After the rewrite: red `noConsumerGroupAndNoCommittedOffsetsAreCreated` (first at the offsets check, then, with the broad check placed first, at `[groups on the broker while the consumer runs]`). A direct probe confirmed the mutant really commits: group `realtime-mutant`, simple, state Empty, committed offset 3 |
| **Plan:** guard around decode and map removed | red `aPoisonRecordIsSkippedAndTheNextOneIsDelivered` (the good fact never arrives) |
| **Advisor:** `auto.offset.reset` `latest` | red `repositioning...` (ConditionTimeout 20 s) |
| `hub.setReady(false)` removed from the supervisor's `finally` | 3 red: `notReadyUntilPositionedThenReady`, `repositioning...`, `aFailingPublish...` |
| `hub.publish` moved inside the guard | red `aFailingPublishIsNotAPoisonRecordItRepositionsTheConsumer` (ConditionTimeout) |
| `handleOtherException` does nothing | red `repositioning...` |
| `setReady(true)` before the topic is found | red `aTopicThatAppearsAfterTheContextStartsIsPickedUpAndOnlyThenReady` |
| the one-second liveness check disabled (`if (false && !next.isRunning())`) | red `aContainerThatDiesWithoutTellingTheErrorHandlerRepositionsTheConsumer` (ConditionTimeout 20 s); the same test was red before the check was written |
| `KafkaConsumerConfig` reads `seat-inventory.fact` | red `KafkaConsumerConfigTest` (ConditionTimeout 30 s) |

### Findings that are not fixed (for the controller)

- **Log flood while the topic is deleted (measured).** When the facts topic was deleted under a running consumer, kafka-clients' `FetchCollector` logged **517 WARN lines in 346 ms** ("Received unknown topic or partition error in fetch"), a tight loop. They are not our lines and each is about 250 characters, but the rate is unbounded for as long as the topic is missing. Not fixed: the options are a `logging.level` override for that class in `application.yaml` (a Task 1 file), or a periodic topic check in the supervisor. Deleting the facts topic under a running service is an operator action, not a normal path.
- **A recreated topic that is longer than the old position gives no error (guess, not run).** The offset is then valid and the consumer silently skips the head of the new log. Likewise a topic whose partition count grows is not noticed (inferred from the code: the partitions are fixed at start; measured by reviewer B and fixed in J4, see "Sửa sau phản biện 5a (Java)").
- **A running consumer on a broker that goes away** printed three `NetworkClient` WARN lines in one run (the first version of the late-topic test closed its broker before the consumer); recovery after a real broker restart was **not tested**.

### Notes for Task 5

- The `StreamHub` bean is in `KafkaConsumerConfig` with a no-op callback; move it, bind the limits, add the D11 callback.
- Any `@SpringBootTest` now starts a `FactConsumer`: point `spring.kafka.bootstrap-servers` at a dead port (as `NoDatabaseTest`) or at `KafkaTestSupport.bootstrapServers()` (as `KafkaConsumerConfigTest`), never leave the default (the controller's broker). A hub that is never ready answers 503 `NOT_READY`: that path needs no broker.
- `FactConsumer.PHASE = 0`: it stops after the web server (**read**, `javap -c` on the Boot 4.2.1 `spring-boot-web-server` jar: `WebServerGracefulShutdownLifecycle.getPhase()` returns 2147482623 = `Integer.MAX_VALUE` - 1024, the servlet `WebServerStartStopLifecycle` 2147481599 = `Integer.MAX_VALUE` - 2048; higher phases stop first). `StreamShutdown` needs a phase **above 2147482623** to run before the graceful phase, and so it also runs before `FactConsumer`. It must stop **before** the consumer and do `closeAll(SHUTDOWN)` then `setReady(false)`; `FactConsumer.stop()` ends with `setReady(false)`, which would otherwise close the streams with RESTART instead of SHUTDOWN.
- The counter `realtime.facts.consumed{type}` exists; `realtime.streams.open` and `realtime.streams.closed{reason}` do not yet.

### Not verified in Task 4

- Any read of the real `seat-inventory.facts` on the controller's Kafka (forbidden for tests; the controller's Kafka shows only the groups booking, seat-inventory and payment after my runs, measured with `kafka-consumer-groups --list`, so no group of ours exists there).
- Test order on CI (Linux): in the full run the dead-port context of `NoDatabaseTest` ran after `FactConsumerKafkaTest`; its supervisor logs one WARN per 15 failures, and the log assertions filter on this test's own topic or message, but another order was not run.
- Behaviour on a broker restart, topic expansion and the production 2 s retry (above).
- C: free space is 7.1G (99 percent) after the Task 4 runs, against 7.8G in Task 0 (measured, `df -h`); I did not find which of Maven, Testcontainers or Docker used the difference.

## Task 5

Stream endpoint, security, errors, shutdown, logging, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 4 commit. Test counts (measured, full run `mvn -B -pl services/realtime -am test`, BUILD SUCCESS, the last full run, started after the last code and test edit; only this ADR text and the commit message changed after it): **messaging 62, realtime 218** (`ArchitectureTest` 10, `FactConsumerKafkaTest` 9, `FactMapperTest` 51, `KafkaConsumerConfigTest` 1, `NoDatabaseTest` 1, `SseFramesTest` 11, `StreamHubStressTest` 20, `StreamHubTest` 19, `SubscriptionTest` 17 as before; new: `StreamClosedLogTest` 2, `FailureTest` 2, `ProblemEdgeTest` 26, `ShutdownTest` 2, `StreamAuthTest` 12, `StreamClosingTest` 6, `StreamEndpointTest` 17, `StreamLogTest` 2, `WireEdgeTest` 10 = 79 new, 139 + 79 = 218). Longest line of that log: **538 characters** (awk; limit 100000). Over the 41 Maven logs of this task: **569** in the 37 logs that are neither a scratch probe nor mutation `m11` (the 569 is from an earlier full run), **1 000 000** in the `m11` log (a deliberate mutation that logs the whole Throwable of a 1 MB message), and **1679** in the three scratch probe logs (my own print of latency samples; the probe tests are deleted) (measured). Three further runs of the six timing-sensitive classes (`StreamEndpointTest`, `StreamClosingTest`, `StreamAuthTest`, `StreamLogTest`, `FailureTest`, `ShutdownTest`, 41 tests each) were 3 of 3 green, longest line 456 (measured).

### Red runs (measured)

**Honest note on the order:** the main classes and the tests were written in one pass, and the red runs below were then produced by taking main classes away; they are not a log of tests written strictly before code. After the controller existed I added: the CLIENT/ERROR no-frame test (2 cases, `m8`), the clock-skew test, the ERROR-line check in `ShutdownTest`, the deadline in `RawHttp` (after the hung `m4` run), the `Bearer` and `?` check on every line in `StreamLogTest` (after review), and I deleted the `IOException` handler (`m19`). `ShutdownTest` was never red for its stated reason before the code existed (its first red was the port clash, item 2 below); only `m3` shows the real reason.

1. **Compile red:** `StreamClosedLogTest` against a tree without the Task 5 `config` classes (they already existed: I moved them to scratch and reverted `KafkaConsumerConfig` with `git checkout`, then restored them from scratch): BUILD FAILURE, three `cannot find symbol: class StreamClosedLog`. The other new test classes compile (they use only existing main classes and test helpers).
2. **Runtime red, configuration without controller** (`StreamClosedLog`, `StreamConfig`, `RealtimeProperties`, `SecurityConfig` present): 76 tests, **62 failures and 4 errors**. Every stream request answered `HTTP/1.1 404` (no controller), `ProblemEdgeTest` 25 of 26 (23 failures, 2 errors), `StreamEndpointTest` 14 of 15, `WireEdgeTest` 10 of 10, `StreamAuthTest` 6 of 11 (the 401 cases already pass: the security chain exists), `ShutdownTest` 2 errors. Two of the reds were bugs of my tests, fixed: a 100 000-character path gives `HTTP/1.1 414` from Tomcat before the application (the test now uses 4 000 characters), and `ShutdownTest` passed `server.port=0` as a default property that `application.yaml` (port 8085, held on this machine by `ziptrip-activity`) overrides: "Port 8085 is already in use" (it now passes `--server.port=0` as an argument).
3. **Runtime red, controller with the default emitter** (`new ResponseBodyEmitter()`): 76 tests, 2 failures and 1 error. (a) `aStreamOutlivesTheContainerAsyncTimeout`: "the stream is still open after 3 s with a 1 s async timeout: expecting value to be false but was true", the red the plan wants. (b) `FailureTest` writer test: `close(ERROR)` was called twice on the subscription (code: the catch and the `finally` both closed); fixed by one `close` in `finally`. (c) `StreamLogTest`: my test token `user:NAME` has a colon, which Spring's bearer-token pattern refuses (no `stream opened` line at all); the stub token is now `user-NAME`.
   After `new ResponseBodyEmitter(0L)`: 6 of 6 green in `StreamClosingTest`.

### Open questions of the plan, resolved by tests

- **(a) Emitter timeout:** the constructor argument. `new ResponseBodyEmitter(0L)` (a servlet async timeout of zero or less means none) keeps the stream open past `spring.mvc.async.request-timeout=1s`; the default constructor ends it at that timeout (3 above, and tooth `m7`). No change to `spring.mvc.async.request-timeout` in `application.yaml`.
- **(b) `send(String)`:** with `Content-Type: text/event-stream;charset=UTF-8` set on the `ResponseEntity`, `ResponseBodyEmitter.send(String)` writes the text as is. Pinned on the wire by `framesOnTheSocketEqualTheGoldenFileByteForByte` and by `aSeatKeyWithNonAsciiCharactersTravelsAsUtf8` (a seat key with Vietnamese letters). The Spring 7.1.1 `-sources` jar is not in the local repository, so I read the public API with `javap` (`ResponseBodyEmitter(Long)`, `send(Object)`, `onCompletion`, `onError`; `AsyncRequestNotUsableException extends IOException`) and settled both by tests, not by source.

### Behaviour as built

- **`StreamController`** (`GET /api/realtime/events/{eventId}/stream`, `produces = text/event-stream`): parse the id, refuse a token without `sub` or `exp`, `hub.subscribe`, create the emitter, queue the `ready` frame (it is sent when the response starts), register the completion and error callbacks, log `stream opened`, start one virtual thread, return `ResponseEntity` with `Content-Type: text/event-stream;charset=UTF-8`, `Cache-Control: no-store`, `X-Accel-Buffering: no`. The drain loop is the Task 3 contract: an empty `next` is a timeout and sends `ping`; a `Resync` ends the loop and its frame is written only for OVERFLOW, RESTART, TOKEN_EXPIRED and SHUTDOWN; an `IOException` is a client that left (`close(CLIENT)`, no `completeWithError`); any other `RuntimeException` is logged once (`stream failed id= event=`, flat and cut to 200) unless the subscription was already closed; `finally` always closes the subscription (reason ERROR if nobody did) and completes the response unless the client is gone.
- **`ProblemAdvice`** (extends `ResponseEntityExceptionHandler`, as booking's): 400 `INVALID_EVENT_ID`, 503 `NOT_READY` and `STREAM_CAPACITY` (both `Retry-After: 5`), 401 for a token without subject or expiry (`WWW-Authenticate: Bearer error="invalid_token"`, empty body), every standard MVC error with fixed text and `code` = status name, and the catch-all (no `IOException` handler: see `m19`): one ERROR line (class simple name, message flattened and cut to 200, two stack frames), no Throwable, 500 `INTERNAL_ERROR`.
- **`SecurityConfig`**: resource server with the default decoder (issuer and signature), stateless, `/actuator/health/**` open, everything else authenticated, no role.
- **`StreamConfig`** (new, not in the plan): `InstantSource`, `StreamLimits` from `RealtimeProperties` (`realtime.max-streams` 1000, `realtime.max-streams-per-user` 10, `realtime.queue-capacity` 64, `realtime.heartbeat` 15s), the `StreamHub` with the `StreamClosedLog` callback and the gauge `realtime.streams.open`, and `StreamShutdown`. `KafkaConsumerConfig` keeps only `FactConsumer` (the Task 4 handoff 1). `StreamClosedLog` writes `stream closed id= event= reason= seconds= sent= open=`, counts `realtime.streams.closed{reason}` and swallows any `RuntimeException` (one WARN line, flat) because it runs on the Kafka thread for an overflow.
- **`StreamShutdown`**: `SmartLifecycle`, phase `DEFAULT_PHASE - 512` = 2147483135 (the graceful phase is 2147482623, Task 4), `stop()` = `closeAll(SHUTDOWN)` then `setReady(false)`; `isRunning()` is true after `start()` (a lifecycle that is not running is never stopped). `ShutdownTest` compares its phase with the phase of the real `webServerGracefulShutdown` bean, not with a literal.
- **Test harness** (`StreamIT`): real Tomcat on a random port, the real filter chain, the hub as a Mockito spy, **`@MockitoBean FactConsumer`** so the test owns `hub.setReady(true)`: a consumer pointed at `localhost:1` calls `setReady(false)` after each failed 5 s probe (inferred from `FactConsumer.supervise`; the flapping itself was not measured). `localhost:1` stays as a safety net in every context. `ShutdownTest` uses the real consumer on the Testcontainers broker (two contexts of its own). Clients are a JDK `HttpClient` (HTTP/1.1, `ofInputStream`, a reader thread stamps each frame's arrival) and a raw socket for the edge cases. After every test the clients and the hub's streams are closed and the test's log must hold **no ERROR line and no line of 1000 characters or more**.

### Measured numbers (one machine, loopback, heartbeat 300 ms, one subscriber; not production figures)

- request to `ready` frame on the client: 5 to 8 ms in 11 of 12 samples, **378 ms** for the first (cold JVM).
- `hub.publish` to arrival on the socket, 300 deltas, in-process: p50 0.78 ms, p95 1.25 ms, max 5.0 ms. This is the realtime service only; Kafka's relay latency (F5, p50 180 ms) and the gateway are not in it.
- **client close to freed slot: 568 to 606 ms in 12 of 12 samples (heartbeat 300 ms), i.e. two heartbeats, not one.** The plan's test name "within one heartbeat" is wrong for this implementation: the first ping written after the client's FIN is accepted by the kernel and the second fails (inferred; the second-write mechanism was not isolated). At the default heartbeat of 15 s that is about 30 s (inferred) during which a dead connection holds a slot of the per-user cap of 10. The test is renamed `...WithinTwoHeartbeats...` and bounds the time at 1200 ms, which is four heartbeats: twice the measured 568 to 606 ms, left wide for a slow CI machine (the margin is a guess; no CI run).

### Teeth (measured; each file restored from the text read before the mutation, `git diff --stat` of the file empty afterwards; run with `-Dtest=<class>`)

| Mutation | Result |
|---|---|
| **Plan:** log the `Authorization` header on open (`m1`) | red `StreamLogTest.logsOpenAndCloseWithoutTokenSubOrQuery` |
| **Plan:** `StreamShutdown` phase 0, after the web server (`m3`) | 2 red, both `ShutdownTest`: the phase test ("a higher phase stops first") and the behavioural one ("no frame within PT10S; frames so far: [ready]"): the streams never heard SHUTDOWN while the graceful phase waited |
| **Plan:** remove `produces` (`m4`) | 6 red, `anAcceptThatTheStreamCannotSatisfyIs406BeforeAnyStreamStarts` for all six values: the request answered `HTTP/1.1 200` and a stream opened. **First attempt hung for 5 minutes:** my raw-socket client read until EOF with a 20 s socket timeout, and a stream that pings every 300 ms never lets a read time out. I killed my own Maven JVM and surefire fork by PID (two processes), gave `RawHttp.send` an overall deadline, and re-ran |
| **Plan:** ignore the `IOException` of a closed socket (`m2`) | **6 of 6 green: the plan's tooth does not turn the disconnect test red.** Removing only the `onCompletion`/`onError` callbacks (`m2b`) is also green. Removing both (`m2c`) is red (`aClientDisconnect...`, the slot never frees). So two independent paths free the slot (the failed write and the container's callbacks) and each alone is enough; the test is red only for the pair |
| `multipart` switch removed from `application.yaml` (`m5`) | 3 red (the three content types): `GET /actuator/health` answers `HTTP/1.1 500` |
| `formcontent` switch removed (`m6`) | 3 red (PUT, PATCH, DELETE with a bad-escape form body): the anonymous request to `/actuator/health` answers `HTTP/1.1 401` instead of 405, and Tomcat logs `Servlet.service() for servlet [dispatcherServlet] ... threw exception` at ERROR (12 such lines in that run): the ERROR dispatch of 4b-2. The first run of this mutation had a looser assertion (`isIn(401, 405)` for the anonymous request) and failed only on the request with a token; I tightened it and re-ran |
| default emitter timeout (`m7`) | red `aStreamOutlivesTheContainerAsyncTimeout` |
| resync frame written for every reason (`m8`) | 2 red, `aStreamClosedForAReasonTheClientCannotActOnEndsWithoutAFrame` for CLIENT and ERROR |
| token checks removed (`m9`) | 2 red, `aTokenWithoutASubjectOrAnExpiry...`: `HTTP/1.1 500` (the hub's `requireNonNull`) |
| `/actuator/**` permitted (`m10`) | red `healthLivenessAndReadinessAreOpenAndNothingElseOfActuatorIs` |
| catch-all logs the Throwable (`m11`) | red `catchAllLogsOneBoundedLineAndAnswers500WithoutDetail` ("no Throwable in the log"); the log of that run has a 1 000 000-character line |
| `LogText` without the control-character replacement (`m12`; re-run as `m12b` after the class moved to `app`) | `m12`: 2 red, both `FailureTest` tests; `m12b`: 3 red, both `FailureTest` tests and `StreamClosedLogTest.aFailureInsideItNeverReachesTheCaller` (a newline in an exception message splits the log line) |
| `StreamClosedLog` without its catch (`m13`, re-run as `m13b` after the change) | red `aFailureInsideItNeverReachesTheCaller` both times |
| no `ping` when `next` times out (`m14`) | 3 of 6 red in `StreamClosingTest`: `aStreamOutlivesTheContainerAsyncTimeout` ("pings during the 3 s"), `heartbeatPingArrivesWithinTheConfiguredInterval` ("no frame within PT5S; frames so far: [ready]") and, as an error, the disconnect test (ConditionTimeout: the slot was not freed within 5 s; inferred: without a ping nothing ever writes to the dead socket) |
| `Cache-Control` header removed (`m15`) | red `theHeadersTellProxiesNotToBufferOrCacheAndAppearOnce` |
| `/api/realtime/**` permitted (`m16`) | red `noTokenIs401WithEmptyBody` |
| user key constant instead of `sub` (`m17`) | 1 failure and 1 error (`perUserCapIs503`, `overCapIs503StreamCapacity`) |
| **`m19`: the `IOException` handler of `ProblemAdvice` removed** | **27 of 27 green** (`StreamClosingTest`, `StreamEndpointTest`, `StreamLogTest`, `FailureTest`): **no tooth, so the handler is deleted.** A probe with the handler removed (300 connections reset right after the request line, then 2.5 s) left 0 open streams and 0 ERROR lines (the probe test is deleted). Not shown: that any reset reached a write before the response was committed (`ready` is buffered by the emitter and written when the handler returns). The handler was also wrong in itself: a `void` handler that takes the response counts as handled, so an `IOException` before commit would have become an empty 200 |
| a non-stream line that logs `?q=1` (`m20`) | red `logsOpenAndCloseWithoutTokenSubOrQuery` at the new check on every line of the test; before the check only the lines that start with `stream ` were searched for `Bearer` and `?` |
| decoder without validators (`m18`) | 2 red: `anExpiredTokenIs401`, `aTokenOfAnotherIssuerIs401` (a token signed by another key stays 401, as the signature check is not a validator) |

### Deviations from the plan, and decisions where it is silent

1. **Files outside the plan's list, and why:** `config/StreamConfig` (nothing in the plan creates the hub), `config/StreamClosedLog` (the D11 callback), `app/LogText` (see 2), `web/InvalidEventIdException`, `web/UnusableTokenException`, and the test helpers `StreamIT`, `SseClient`, `RawHttp`, `Golden`, `StubTokens`, `SmallStreams`, plus the test classes `StreamClosingTest`, `WireEdgeTest`, `FailureTest`, `StreamClosedLogTest`. `KafkaConsumerConfig` lost its `InstantSource` and `StreamHub` beans. `application.yaml` is unchanged: the defaults of `realtime.*` live in `RealtimeProperties`.
2. **`Text.truncate` does not flatten newlines** (read; proven by `m12`). Booking has `app/LogText.oneLine`; realtime now has `app/LogText` (public; cut, then `\p{Cc}`, `\p{Zl}`, `\p{Zp}` become `?`), used by `web` and `config`; a second copy of the regex in `StreamClosedLog` was removed. `ArchitectureTest` accepts it in `app` (`Text` is allowed), and `FactConsumer` can use it later. **Finding for Task 4's code (not changed, outside this task):** `FactConsumer.describe` logs `Text.truncate(e.getMessage(), 200)` without flattening, so a Kafka exception message that holds a newline would split a log line (inferred from reading; not run).
3. **"An Accept of only `text/event-stream` cannot receive problem+json" (plan D12) did not reproduce on Spring 7.1.1.** With `Accept: text/event-stream` only, the 503 and the 400 still answer `Content-Type: application/problem+json` with their body (measured, `notReadyStaysA503WhenTheAcceptCannotCarryTheProblemBody` and a probe). The 406 answers carry a problem+json body `NOT_ACCEPTABLE` and an `Accept: text/event-stream` response header, except `Accept: garbage`, which gets 406 with an empty body (measured). The `produces` restriction still matters: it is what makes the 406 come **before** `subscribe` (`verify(hub, never()).subscribe` and `m4`).
4. **Plan: "force an exception in the writer ... answers 500" is impossible once `ready` is committed.** Two tests instead: before the first byte (the hub's `subscribe` throws a 1 MB message with a newline and a forged "stream closed" text): 500 `INTERNAL_ERROR`, no detail, exactly one ERROR line under 500 characters, no newline, no Throwable; after the first byte (a mocked `Subscription` whose `next` throws): `ready` arrives, the response ends with nothing after it, `close(ERROR)` once, one `stream failed id=deadbeef` ERROR line from `StreamController`, none from `ProblemAdvice`.
5. **Token without `sub` or `exp`: 401** (plan silent): the hub would throw `NullPointerException` (`m9`: 500), and a stream without an expiry could not be closed "at `exp`". Keycloak tokens always have both (F11).
6. **Clock skew (finding for Tasks 7 and 8, measured):** the default decoder tolerates 60 s. A token that expired 30 s ago opens (200, `ready`) and the stream then ends at once with `resync TOKEN_EXPIRED` (`aTokenThatExpiredWithinTheDecoderClockSkew...`). A client that reconnects at once with the same token would loop; D8's "reconnect at once with the renewed token" must not reuse a token that is past its `exp`.
7. **Event id:** canonical form only (the text must equal `UUID.toString()` ignoring case); upper case is accepted and is the same event (test); `1-1-1-1-1`, a blank, a 37-character form and a non-hex digit are 400 `INVALID_EVENT_ID` and never echoed. An unknown but well-formed event id opens a stream that never receives anything: realtime has no list of events.
8. **`Retry-After: 5`** on both 503 answers (the plan states it for `STREAM_CAPACITY` and for the not-ready test; one constant).
9. **`sent` in the close line** counts the events returned by `next` (deltas and the resync), not pings (Task 3 item 2; seen as `sent=2` after 3 s of pings and one delta).
10. **Health:** `/actuator/health`, `.../liveness` and `.../readiness` answer 200 without a token (`UP`); `/actuator`, `/actuator/env`, `/actuator/metrics`, `/actuator/info` answer 401 without a token; `/actuator/env` with a valid token answers 404 (not exposed) (measured). This closes the Task 1 finding (health 401).
11. **Real decoder tests (`StreamAuthTest`)** serve a JWKS from a JDK `HttpServer` and sign with Nimbus; every negative case has a positive control with the same key set, the key pair for the forged token reuses the `kid`, and the number of JWKS requests is asserted positive. The expiry is 10 minutes in the past (the decoder's skew is 60 s, see 6).
12. **Plan test names renamed or split** (the plan wrote them as single tests; the new names are in `ProblemEdgeTest`, `StreamEndpointTest`, `StreamAuthTest`, `StreamClosingTest`, `WireEdgeTest`): `aTokenSignedByAnotherKeyIs401AndAnExpiredTokenIs401` is two tests (`aTokenSignedByAnotherKeyIs401`, `anExpiredTokenIs401`) plus `aTokenOfAnotherIssuerIs401`; `acceptOnlyApplicationXmlIs406BeforeAnyStreamStarts` is `anAcceptThatTheStreamCannotSatisfyIs406BeforeAnyStreamStarts` (6 values, with `verify(hub, never()).subscribe`); `acceptTextEventStreamPlusProblemJsonStreams` and `acceptOnlyTextEventStreamStillStreams` are one parameterised `anAcceptThatTheStreamCanSatisfyStreams` (4 values) plus `noAcceptHeaderStreamsToo`; `multipartAndFormBodiesNeverGive500WithAStackTrace` is four tests in `WireEdgeTest` (multipart with 3 content types, form bad escape with 3 sizes, huge parameter name, PUT/PATCH/DELETE) that pin exact statuses; `aClientDisconnectFreesItsSlotWithinOneHeartbeat...` is `...WithinTwoHeartbeats...`; `catchAllLogsOneBoundedLine...` is the pre-commit test plus `aFailureInTheWriterAfterTheStreamStarted...` (item 4). `aDeltaPublishedAfterReadyArrivesWithinAHundredMs` sends one warm-up delta that is not timed, then times five, each under 100 ms (the 100 ms is the plan's bound; the measured p95 is 1.25 ms, so there is room for CI). `StreamLogTest` now checks `Bearer`, the token, the sub, the query and `?` on **every** line of the test (the first version looked only at the lines that start with `stream `; it passes today because no other line of that test holds a `?`).
13. **D7's JVM flags** (`-Xmx128m`, `MaxDirectMemorySize=64m`) and the `Dockerfile` are untouched: Task 6.

### Not verified in Task 5

- The stream through the gateway, through the Vite proxy and in a browser (Tasks 6, 8, 10). No `docker` command and no image build ran in this task.
- A client that stops reading (a stalled socket): the overflow test uses a client that keeps reading and is outrun. With a stalled socket the drain thread can block in `send` after the hub has freed the slot, and shutdown may wait for it. Not run.
- CI timing of the overflow test, the 100 ms delta test and the disconnect bound (no CI run; the six timing-sensitive classes passed in 5 of 5 runs here: two full runs and three class-only repeats).
- Memory and CPU per stream (F10, Task 12); behaviour with 1000 open streams. The only caps tested are 5 and 2.
- A real Keycloak token (the JWKS is the test's own).
- The failure path where `emitter.send` throws an `IllegalStateException` after the container completed the response (the `closedBy` rule makes it quiet; no test forces it), the interrupt path of the drain thread, and a control character in a header (rejected by Tomcat before the application, seen in booking's tests, not repeated here).
- The `Text.truncate` newline finding of 2 in `FactConsumer` (inferred).
- That the two heartbeats of the disconnect measurement come from the kernel accepting the first write (inferred).
- gitleaks on the new test files (not installed). The test sources hold no UUID next to a `"key"` literal; event ids appear only in paths and in `eventId` fields.
- C: has **6.0G free (99 percent)** after the Task 5 runs, against 7.1G at the end of Task 4 (measured with `df -h`); I did not find what used the difference (Maven target directories, Testcontainers and the surefire temp files are the candidates).

## Task 6

Gateway route and Compose service, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 5 commit. Test counts (measured, `mvn -B -pl services/gateway test`, final run after every mutation was undone, BUILD SUCCESS): **gateway 12** (`ArchitectureTest` 1, `BookingRouteSecurityTest` 2, `RealtimeRouteSecurityTest` 2, `RealtimeStreamingTest` 2, `RoutesTest` 2, `SecurityTest` 3; the module had 7 before, by counting the files, not run). The realtime and messaging modules were not touched and not re-run. Longest line of the Maven logs of this task: **350** (the seven gateway runs: 349, 306, 350, 350, 350, 306, 350); longest line of `docker logs`: realtime 255, gateway 265 (measured; limit 100000).

### Red run (measured)

Tests first, route not yet configured: 12 tests, **4 failures**. `RoutesTest.routesIncludeRealtimeBehindTheApiPrefix` (the route list is "event-catalog, seat-inventory, booking", "realtime" missing); `RealtimeRouteSecurityTest` mock-JWT test (404 where a 5xx from the dead upstream is expected); both `RealtimeStreamingTest` tests (first run: "Expecting actual not to be null", an empty 404 body read as no frame; I then made `open()` assert the status, and the red reads "[the route answers the stream request] expected: 200 but was: 404"). **The no-token test was never red:** `anyExchange().authenticated()` already answers 401 for any path, route or not, so the plan's "both security tests red" holds for one of them only. The test stays as the pin that the new route is not a hole.

### Teeth (measured; the changed files were staged first, so `git diff` proves the restore; `git status` shows only the intended files afterwards)

| Mutation | Result |
|---|---|
| **Plan:** route path `/api/realtime/x/**` | 4 red: `RoutesTest` (line of the predicate-argument assertion), the mock-JWT security test (404), both streaming tests (404). `git diff --stat` of `application.yaml` empty after |
| **Plan:** a `GlobalFilter` (order -2, so it runs before `NettyWriteResponseFilter` at -1) whose response decorator joins the body (`DataBufferUtils.join`) in both `writeWith` and `writeAndFlushWith` | 2 red, the two streaming tests and nothing else. `theFirstEventArrives...` failed at the **chunked** assertion (a joined body leaves with a Content-Length), not at the timing one; `aClientThatLeaves...` failed because the upstream never saw its client go within 5 s |
| the same filter, but collecting the buffers and re-emitting them as several (the response stays chunked) | 2 red; the first frame arrived at **3024 ms** against the 500 ms limit. So the timing assertion has teeth on its own, which the first mutation did not show |

The filter was a temporary class in `src/main`, deleted afterwards; `find services/gateway/target/classes -name 'Aggregating*'` finds nothing after the final run.

### Built (measured unless marked)

- **Route** `realtime`: `Path=/api/realtime/**` to `${REALTIME_URI:http://localhost:8085}`, no filters, no timeout; `SecurityConfig` untouched.
- **`RealtimeStreamingTest`:** the plan says "through the route with a mock JWT". A mock JWT (`mockJwt()`) works only on a mock server, which also hides the chunked framing, so the test runs the gateway on a **real port** (`RANDOM_PORT`) with a `ReactiveJwtDecoder` stub (a `@TestConfiguration` bean that accepts any bearer text), a JDK `HttpClient` forced to HTTP/1.1, and a JDK `HttpServer` upstream (loopback only, `sendResponseHeaders(200, 0)`, `ready` at once, 15 frames 200 ms apart, flush after each). One untimed warm-up request comes first (Task 5 measured 378 ms for the first request of a cold JVM). It asserts: 200, `Content-Type` starts with `text/event-stream`, `Transfer-Encoding: chunked` and no `Content-Length`, 16 frames in order, the first frame under 500 ms, the last about 3 s after the first, frames 2 to 8 paced 1 to 2 s apart, and that the upstream received the `Authorization` and `Accept` headers unchanged (the token must reach realtime, which verifies it again, D5).
- **Extra test, not in the plan:** `aClientThatLeavesClosesTheUpstreamStreamToo`: the client reads `ready` and closes; the upstream, which writes every 200 ms, must see its connection fail within 5 s. It passed first time (the gateway passes the client's departure upstream) and went red under both aggregating mutations.
- **Compose:** service `realtime` (profiles core and full, image built from `services/realtime/Dockerfile`, `KAFKA_BOOTSTRAP_SERVERS=kafka:19092`, the issuer and JWKS pair as booking, `restart: on-failure`, `depends_on kafka healthy`, host port `127.0.0.1:${REALTIME_HOST_PORT:-8085}:8085`, `mem_limit: 512m`); gateway gets `REALTIME_URI: http://realtime:8085` and `depends_on realtime: service_started` (not `service_healthy`: the web falls back to polling, so a sick realtime must not keep the gateway from starting). `docker compose ... config --quiet` exits 0 for profile core and for profile full (not plain `config`, which prints the interpolated passwords); the resolved service shows published port 18085, memory 536870912 and the gateway variable.
- **JVM flags (D7; closes Task 1 item 9 and Task 5 item 13):** set in Compose, as every other service does: `JAVA_OPTS: -XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx128m -XX:MaxDirectMemorySize=64m`. The `Dockerfile` keeps its default `JAVA_OPTS` (booking's). `/proc/1/cmdline` of the running container reads exactly that flag list (measured); the gateway container shows `-Xmx256m -XX:MaxDirectMemorySize=64m` as before.
- **Health check.** The plan asks for none; the controller asked for one on `/actuator/health/readiness`. the realtime image has **no curl and no wget** (measured: `docker exec ticketpool-realtime-1 sh -c 'command -v ...'` prints `/usr/bin/bash`, `/usr/bin/head`, `/usr/bin/grep` and nothing for curl and wget; `readlink -f /bin/sh` is `/usr/bin/dash`). The base image's own install layer adds fontconfig, ca-certificates, p11-kit, tzdata and locales (`docker history`), and `grep -ci curl` on that history gives 0. The check is therefore `bash -c` with `/dev/tcp/127.0.0.1/8085`, an HTTP/1.0 request (no Host line, because a colon-space inside the plain YAML scalar would not parse) and `head -n1 | grep -q ' 200 '`; it is written as `CMD`, not `CMD-SHELL`, because `sh` is dash (measured above) and dash has no `/dev/tcp` (inferred from what I know of dash, not tried). Interval 10 s, timeout 5 s, 6 retries, start period 40 s. Proof it checks something: inside the running container the same probe against readiness exits 0, against `/actuator/env` exits 1 (the status line is `HTTP/1.1 401`); `docker inspect` reports `healthy` 13 s after the start, restart count 0.
- **Healthy is not stream-ready (inferred, not tested).** Nothing in the realtime sources touches the readiness state (`grep` for `ReadinessState|AvailabilityChangeEvent|HealthIndicator|AvailabilityState` in `src/main`: 0 matches), so `healthy` says the web server is up, not that the Kafka consumer is positioned; a stream opened in that window answers 503 `NOT_READY` (Task 5, tested there). The live check below opened its stream about 2 minutes after the start and never saw that window.

### Controller action: build and recreate (measured)

- `docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --no-deps --build realtime gateway`, run verbatim from a script (the exit code is written to a file; `bg.sh` writes "finished" even on failure) through `ctx_execute`, `/tmp/tp-4b2/env.sh` sourced (it holds `REALTIME_HOST_PORT=18085`, as the controller said). Exit 0 after **77 s** for both images (the poll interval was 15 s, so 62 to 77 s). No hook rewrote or blocked it.
- **Disk, `df -h /c`:** 5.8G free before (at the start and again just before the build), **5.1G** after; the lowest value seen while polling every 15 s was 5.1G. The 2.5G floor was never close. `docker system df` before the build: build cache 26.3 GB of which 21.47 GB reclaimable (not mine, not touched).
- **Containers.** Before: 9 ticketpool containers, after: 10. **Eight containers other than the gateway were running before, not seven as the brief says** (booking, event-catalog, kafka, keycloak, payment, postgres, redis, seat-inventory); for each, id, `StartedAt`, restart count (0) and `OOMKilled` (false) are identical before and after (`diff` of two `docker inspect` listings shows only the gateway's new id and start time and the new realtime line). Uptimes after: booking 7 h, event-catalog 21 h, payment 21 h, seat-inventory 10 h, kafka, keycloak, postgres and redis 23 h. Booking answers `GET http://localhost:18084/actuator/health` with 200 `UP`. No `ziptrip-*` container was touched.

### Live check through the gateway (measured, one run; event id masked)

The script that produced this was run three times: the first two stopped on Windows path errors in the scratch script (node and curl given `/tmp/...` paths) before any stream was opened or any booking was posted; the figures below are from the third run, the only one that created a booking (exactly one).

- No token: **401**; a bearer text that is not a JWT: **401**.
- Alice's token by the password grant of `scripts/verify-phase4b.sh` (read from the script inside the shell, not printed). The snapshot gave the last available seat of the last rows, C:4:16; `curl -N` on `GET /api/realtime/events/<eventId>/stream` with `Accept: text/event-stream, application/problem+json;q=0.9`: **200**, headers `transfer-encoding: chunked`, `Content-Type: text/event-stream;charset=UTF-8`, `Cache-Control: no-store`, `X-Accel-Buffering: no`, no `Content-Length`.
- **One** booking (the only one of this task): `POST /api/bookings`, seat C:4:16, `paymentToken test_declined`, **202** (the answer took 531 ms). Frames seen on the stream, in ms after the POST answer (the `ready` frame arrived before the POST was sent):

```
-809  event: ready
-762  data: {"heartbeatSeconds":15}
 329  event: seats
 373  data: {"eventId":"<eventId>","status":"HELD","seats":["C:4:16"],"version":7409}
 888  event: seats
 930  data: {"eventId":"<eventId>","status":"AVAILABLE","seats":["C:4:16"],"version":7410,"reason":"RELEASED"}
```

  The timestamps are per line (the first line of a frame is stamped a few tens of ms before its data line). The snapshot afterwards shows C:4:16 as `A` again: the booking was declined and nothing was sold. These numbers say the frames pass through the gateway as the facts come out of the relay (F5: p50 180 ms); they are not the Task 10 latency measurement.
- **Logs** (counts only, never the text): the realtime and gateway container logs hold 0 occurrences of the token, 0 of `eyJ`, 0 of `Bearer`. Realtime logged one `stream opened id=00000001 ... open=1` and one `stream closed id=00000001 ... reason=CLIENT seconds=61 sent=2 open=0`, no ERROR line in either container log at the end of the task (measured: `grep -c ' ERROR '` gives 0 for realtime and 0 for the gateway; realtime has 0 WARN lines, the gateway 3, all Hibernate Validator HV000271 deprecation notes printed at start-up about the route properties `routes`, `filters` and `predicates`; whether the old gateway printed them too was not checked). The consumer log shows `groupId=null` and positions `[0@0, 1@413, 2@0]` (the end of each partition at start).
- **docker stats --no-stream** (one sample each): realtime **333.3 MiB (65.1 %)** with one stream open, 333.4 to 334.1 MiB (65.1 to 65.3 %) with none, 5 minutes after the start; gateway **389.2 MiB (76.0 %)** about two minutes after the recreate (13:02:16 to 13:04) and 389.6 MiB (76.1 %) five minutes after; booking 372.6 to 372.9 MiB (72.8 %). For comparison the gateway read 275.8 MiB (53.9 %) just before the recreate (it had run 10 hours). Split by `memory.stat` inside the containers: gateway anon 199.4 MiB plus file 187.2 MiB (of which shmem 186.0 MiB), realtime anon 199.2 MiB plus file 143.2 MiB (shmem 120.0 MiB). ZGC keeps its heap in shared memory, so shmem tracks the **committed** heap; my reading is that a fresh gateway JVM has committed more heap than a settled one (inferred; not tested, for example by sampling again after ZGC's uncommit delay or under load). **For Task 12:** the gateway is 4 points under the 80 % rule (409.6 MiB) before a single stream, and realtime is at 65 % with an empty hub; both need the 1000-stream sample, not these.

### Task 5 concerns, as seen through the gateway

1. **A disconnect frees its slot only after about two heartbeats, and the gateway does not change that (measured, n = 1).** The client (curl, ended by its own `--max-time`) left 40 s after the open; realtime logged `reason=CLIENT` **21.5 s later** (22.0 s raw; the Docker clock read at most 0.5 s ahead of the host's at the open, an upper bound that includes the connect time, which I subtracted), heartbeat 15 s. The stream's `seconds=61` (the close was logged 61.7 s after the open) fits pings at about 16.7, 31.7, 46.7 and 61.7 s (the 15 s wait restarts after each delta, and the last delta came about 1.7 s after the open) with the ping at 46.7 s accepted by the socket and the one at 61.7 s failing (inferred). So a stream that dies without a clean close holds a slot of the per-user cap of 10 for 15 to 30 s here. The new streaming test shows the gateway does pass the departure upstream (a 200 ms writer sees it within 5 s), so the delay is the heartbeat, not the proxy. Task 8's reconnect loop must expect up to 10 stale slots per user after a burst of drops.
2. **Clock skew (60 s): not re-measured through the gateway** (needs an expired real token; not run). The gateway's default decoder very likely has the same 60 s tolerance (inferred from the Spring Security defaults; neither read in the source nor run here: only realtime's skew was measured, in Task 5). The requirement for Task 7 is recorded in its section.
3. **Plan wording errors found in Task 6:** "both security tests red" (one cannot be); "through the route with a mock JWT ... chunked" (a mock server cannot show chunked; real port, stub decoder); "add a filter that aggregates the response body" needs order below -1 and an override of `writeAndFlushWith` as well as `writeWith`, and one mutation does not exercise both assertions (see the teeth table); D14 and Task 6 name no health check and the base image cannot run `curl`.

### Not verified in Task 6

- A cold `docker compose up` of the whole stack (start order, `depends_on`): only a `--no-deps` recreate of two services ran.
- The 503 `NOT_READY` window after a start, and the stream with Kafka down or restarted.
- Anything with more than one stream through the gateway (Task 12); the gateway's behaviour at 1000 streams (F9 is a spike, not this image).
- An expired or near-expiry token through the gateway; a stream held past the token's `exp` (Task 5 tests it against realtime directly).
- A browser, the Vite proxy, `verify-phase4b.sh` and the other verify scripts (the controller runs them).
- The Trivy and CI paths of the new Dockerfile; the `realtime.yml` workflow has not run.
- That the gateway's higher memory figure is the committed ZGC heap (inferred above).
- Credentials: the dev password of alice sits in plain text in `scripts/verify-phase4b.sh` (a committed dev value). One of my earlier orientation prints of that script echoed a line that contained it; I did not repeat it afterwards and no token was ever printed.

## Task 7

Requirement carried from Tasks 5 and 6 (written by Task 6): the reconnect after `resync TOKEN_EXPIRED` must never reuse a token whose `exp` has passed. Realtime accepts a token up to 60 s past its `exp` (the decoder skew, measured in Task 5) and then ends the stream at once with `TOKEN_EXPIRED`; the gateway very likely accepts it too (inferred, not measured), so a client that reconnects with the same token loops with no pause. Reconnect only with a token whose `exp` is still in the future (wait for the renewed one), and test it (Task 7 `reconnect`/`seatStream`, Task 8 `aTokenExpiredResyncReconnectsAtOnce...`).

Web SSE reader, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 6 commit. Web only: `web/src/realtime/{sseParser,seatStream,reconnect}.ts`, their tests, `frames.fixture.ts`, `streamLayer.test.ts`, and the `paths` of `.github/workflows/web.yml`. No component, `usePolling`, auth, `package.json` or lock file touched (`git diff --stat` on both is empty, measured).

**Counts (measured, `npx vitest run` in `web/`):** before any edit **22 files, 496 tests** (the baseline Task 0 did not record for the web); after **26 files, 546 tests, 0 failed** (4 new files, 50 new tests: `sseParser.test.ts` 9, `seatStream.test.ts` 29, `reconnect.test.ts` 10, `streamLayer.test.ts` 2). `npm run typecheck`, `npm run lint` and `npm run build` exit 0 (measured; oxlint prints nothing when clean). `npm run test:pact` was not run (nothing it covers changed). No Maven or Docker run in this task. Longest line of the full `vitest` log: **131 characters** (awk, measured; limit 100000).

### Red run (measured)

Order: stub modules with the plan's signatures first (a parser that ignores input, a reader that answers `{ kind: 'error' }`, a backoff that returns 0), then the tests, then the code. So the reds are for behaviour, not for a missing import. Against the stubs: 4 files, 50 tests, **48 failed, 2 passed**; the two that passed are the `streamLayer` tests (they only read import lines, which the stubs already satisfy). With the code: 50 of 50 green on the first run (measured); the teeth below are what shows the tests can fail.

### Teeth (measured; the new files were `git add`ed first, because `git diff` of an untracked file is always empty; after every mutation the file was written back from the text read before and `git diff --stat` on it was empty)

| Mutation | Red tests |
|---|---|
| **Plan:** drop the `Authorization` header | `sendsBearerAndTheD12AcceptHeaderAndNoTokenInTheUrl` (1) |
| **Plan:** remove the CR handling | `handlesCrLf`, `yieldsExactlyTheGoldenFramesWhenTheBytesAreCutAtEveryPossibleOffset` (2) |
| `TextDecoder` without `{ stream: true }` | `decodesALetterThatTheNetworkCutInTheMiddleOfItsBytes` (1; the golden file is ASCII and stays green: only a non-ASCII frame cut inside a letter shows it) |
| the watchdog is not re-armed by a chunk | `aByteBeforeTheDeadlineExtendsIt` (1) |
| no cancel of the reader or body on any end | 12: the four resync reasons, `neverRejects`, stale, the five 401/503/406/500 cases that have a body, abort (the bare 401 and 403 have no body to release and stay green) |
| no abort of the internal controller | `aConnectThatNeverAnswersIsStaleAndIsAbortedOnTheWire`, `abortingTheSignalEndsItWithoutAnError` (2) |
| the watchdog is armed after the fetch, not before | `aConnectThatNeverAnswersIsStaleAndIsAbortedOnTheWire` (1) |
| frames after the end are still delivered | `deliversNothingThatSitsBehindTheResyncInTheSameChunk`, `deliversNothingAfterTheCallerAbortedInsideOnFrame` (2) |
| abort ends as `error` | 3 (`abortingTheSignal...`, `aResponseThatArrivesAfterTheAbortIsLetGo`, `deliversNothingAfterTheCallerAborted...`) |
| a response that arrives after the end is not cancelled | `aResponseThatArrivesAfterTheAbortIsLetGo` (1) |
| a mid-stream read error ends as `closed` | `endsWithErrorWhenTheStreamErrorsMidway`, `neverRejects` (2) |
| stale ends as `closed` | 3 stale tests |
| the token in the URL | `sendsBearerAndTheD12AcceptHeaderAndNoTokenInTheUrl` (1) |
| a block without data counts as a frame | `aBlockWithoutDataIsNotAFrameAndItsEventNameDoesNotLeakIntoTheNextOne` (1) |
| the unterminated tail of a chunk is dropped | 6 (golden at every offset, the multi-byte test, character split, CRLF, comments, multi-line data) |
| `afterStream` treats every stream as stable (reset on every `ready`) | 3, among them `aStreamThatKeepsDroppingNeverHoldsMoreServerSlotsThanThePerUserCap` |
| `mayOpenStream` ignores the spent token | `doesNotOpenAgainWithTheTokenTheServerJustEnded...`, `neverSendsTheTokenTheServerJustEndedAStreamWith` (2) |
| `mayOpenStream` mixes seconds and milliseconds | 30: 27 of the 29 reader tests (every token is refused as expired; `aSignalThatIsAlreadyAbortedOpensNothing` and `neverSendsATokenThatIsPastItsExpiry` stay green) and 3 of the 4 `mayOpenStream` tests (`doesNotOpenWithoutAnExpiryOrAToken` stays green) |
| the reader skips the token check | `neverSendsATokenThatIsPastItsExpiry`, `neverSendsTheTokenTheServerJustEndedAStreamWith` (2) |
| jitter not clamped | `isNeverBelowOneSecondNorAboveTheCapPlusJitterWhateverTheInput` (1) |
| `seatStream.ts` imports `useSessionGuard` | both `streamLayer` tests (2) |

Every mutation turned at least one named test red; none was green (21 mutations, measured).

### Requirements carried from Tasks 5 and 6, and where they are enforced

- **(a) never reconnect with a token past its `exp`.** `openSeatStream` refuses at the door: `mayOpenStream` (in `reconnect.ts`) needs `expires_at` more than `TOKEN_MIN_LIFE_MS` (5 s) ahead, treats a missing or NaN `expires_at` as "do not connect", reads `expires_at` in **seconds** (the oidc-client-ts unit) against `Date.now()` in ms, and does not accept `spentToken`, the token the last `resync TOKEN_EXPIRED` ended. The second condition is there because a client clock that runs behind the server's still calls the old token valid (Task 5 item 6: a token that had expired 30 s earlier opened a stream, measured; the 60 s tolerance is the decoder default); tests: `opensOnlyWithATokenThatIsStillAheadOfItsExpiry`, `readsExpiresAtAsSecondsNotMilliseconds`, `doesNotOpenWithoutAnExpiryOrAToken`, `doesNotOpenAgainWithTheTokenTheServerJustEnded...`, and the two `neverSends...` tests on the reader. The refused call sends nothing and resolves `{ kind: 'expired' }`.
- **(b) the reconnect backoff must not churn slots.** `afterStream(attempt, livedMs, random)` returns the delay and the next attempt count; the count starts over only after a stream that stayed up `STABLE_STREAM_MS` (30 s). `aStreamThatKeepsDroppingNeverHoldsMoreServerSlotsThanThePerUserCap` simulates one hour of streams that live 0.2, 2, 10 and 29 s, each slot held 30 s after the drop (**a model**: the 21.5 s of Task 6 is one sample, 30 s is two heartbeats, inferred), with jitter 0 and 1: at most 9 slots at any moment (the test bounds it below the cap of 10); the same model with "reset on every `ready`" (D8 as written) reaches 10 or more (asserted in the same test). I did not print the exact maxima.
- **(c) 401, 403, 503, 406 are "not live" and never sign out.** `seatStream.ts` reads the status and nothing else (it does not read the body, so a bare and a problem+json answer are the same) and returns `{ kind: 'http', status }`; `endsWithHttpStatusFor` runs 401 and 403 bare, 401, 503 NOT_READY, 503 STREAM_CAPACITY, 406 and 500 as problem+json (the five with a body also show the body was cancelled). `streamLayer.test.ts` fails if `sseParser.ts`, `seatStream.ts` or `reconnect.ts` import anything but each other, or if any of them or `useSeatStream.ts` (when it exists) mentions `useSessionGuard`, `signOutLocally`, `api/client` or `ApiError`. Task 8 may need to relax the second list for `useSeatStream.ts` only if it truly needs one of those names, which it should not.
- **(d) the golden file is the contract.** `frames.fixture.ts` reads `services/realtime/src/test/resources/contract/stream-frames.txt` with `node:fs` through `path.resolve(import.meta.dirname, '../../../services/...')` (works under vitest, measured; the `new URL(..., import.meta.url)` form was avoided on advice, not tried). The five expected frames are written out by hand in the fixture (`goldenFrames`), so no test compares the parser with itself. The parser yields them for the whole text, one character at a time, **every two-way split** (empty first and empty last chunk included), and for the CRLF form of the file at the same splits; `openSeatStream` yields them with the **bytes** cut at every offset and one byte at a time, and for the CRLF form one byte at a time (the every-offset CRLF proof is at parser level only). The byte-level proof belongs to the reader, because the parser takes strings and the cut inside a UTF-8 letter happens in the decoder.

### Deviations from the plan, and decisions where it is silent

1. **`openSeatStream` has three more options and `StreamEnd` a sixth kind** (`{ kind: 'expired' }`): `expiresAtSeconds`, `spentToken?` and `now?`; plus exports `STREAM_ACCEPT`, `STALE_AFTER_MS` (40 000, D3) and `ResyncReason` (`OVERFLOW | RESTART | TOKEN_EXPIRED | SHUTDOWN | UNKNOWN`; a resync with a body that is not JSON, has no `reason` or an unknown one gives `UNKNOWN` and still ends the stream). Reason: requirement (a) as a structure, not as a hook rule.
2. **`reconnect.ts` exports more than `reconnectDelayMs`:** `afterStream`, `STABLE_STREAM_MS`, `mayOpenStream`, `StreamToken`, `TOKEN_MIN_LIFE_MS`. The jitter formula is not in the plan: `round(base * (1 + 0.2 * clamp(random(), 0, 1)))`, so a NaN or out-of-range `random` cannot make the delay shorter than 1 s or longer than 36 s; NaN and negative attempts count as 0.
3. **The plan's `onFrame` is given every frame, the `resync` frame included**, and the stream then ends with `{ kind: 'resync' }`; nothing after it in the same chunk is delivered. A caller that wants only the deltas ignores `resync` in `onFrame`.
4. **Abort ends as `{ kind: 'closed' }`** (the plan's type has no `aborted`); the promise never rejects. A caller that aborted must look at its own signal before it reconnects, because `closed` is also what a server close looks like. An already aborted signal opens nothing.
5. **The parser splits on LF and removes one trailing CR.** A CR alone is not a line end (the SSE standard allows it; the Spring writer and Tomcat never send it, and the golden file has none). So a CR and an LF in two chunks need no special case.
6. **The watchdog is armed before the `fetch`** (a connect that never answers also ends as `stale`) and re-armed by every chunk, pings included (a heartbeat resets it; a frame is not needed).
7. **Test names:** the plan names are used as written; `endsWithResyncOnAResyncFrame` runs once per reason (4 tests), `endsWithHttpStatusFor401And503And406` is `endsWithHttpStatusFor %i (%s)` for 7 cases, and `acceptsAFrameSplitAtEveryCharacterBoundary` also loops over every two-way split. Extra tests the plan does not list: `aResyncWithoutAReadableReasonStillEndsTheStream`, `deliversNothingThatSitsBehindTheResyncInTheSameChunk`, `neverRejects`, `aByteBeforeTheDeadlineExtendsIt`, `aConnectThatNeverAnswersIsStaleAndIsAbortedOnTheWire`, `aSignalThatIsAlreadyAbortedOpensNothing`, `aResponseThatArrivesAfterTheAbortIsLetGo`, `deliversNothingAfterTheCallerAbortedInsideOnFrame`, `decodesALetterThatTheNetworkCutInTheMiddleOfItsBytes`, the parser's `aFrameIsDeliveredAtItsBlankLine...`, `aBlockWithoutData...` and `anUnterminatedFrame...`, the whole `afterStream` and `mayOpenStream` groups, and `streamLayer.test.ts`.
8. **The four new test files run in the `node` environment** (`// @vitest-environment node`): they need no DOM, and the fake responses are real `Response` and `ReadableStream` objects of Node.
9. **`web.yml`:** `services/realtime/src/test/resources/contract/**` added to the `paths` of both `push` and `pull_request` (the plan asked for it). The workflow has not run.

### Handoff to Task 8 (requirements the hook must meet; nothing here is built yet)

1. **Do not reset the backoff on `ready`** (D8 says "reset on a good `ready`"). Call `afterStream(attempt, livedMs, Math.random)` when a stream ends and wait the delay it returns; `livedMs` is the time since the `ready` frame arrived, and 0 when no `ready` came: the watchdog starts before the `fetch` and fires at 40 s, longer than the 30 s of `STABLE_STREAM_MS`, so a connect that hangs and never reaches `ready` would otherwise count as stable and reset the backoff every time. Reason: see (b). A `resync TOKEN_EXPIRED` after a long stream is the case D8 wants "at once": that stream lived minutes, so `afterStream` gives attempt 0 and 1 s plus jitter; the hook may skip the delay for that one reason, but only when it has a token that `mayOpenStream` accepts.
2. **Pass the user's current `access_token` and `expires_at`** and remember `spentToken`: set it from a `resync` with reason `TOKEN_EXPIRED`. On `{ kind: 'expired' }` do not retry on a timer: wait until the token changes. Keep the current token and `expires_at` in a ref: a token change only wakes a loop that is waiting after `expired` or `TOKEN_EXPIRED`, and never restarts a live stream (an effect that depends on the token would close and reopen a healthy stream at every silent renewal, spend a server slot each time and fail `tokenRenewalDoesNotOpenASecondStream`). `AuthProvider` sets the user to null on `addAccessTokenExpired` (read in `AuthContext.tsx`, not run), so if the silent renewal fails the page is signed out anyway.
3. `openSeatStream` does not read `Retry-After` (the 503 answers carry 5 s); the first backoff steps are 1 and 2 s.
4. A stream that the client ends (abort, stale, error) keeps its server slot for up to about two heartbeats (Task 5 and 6). Unmounting or switching events inside that window costs a slot of the 10; the hook should abort once, not per render.
5. The fixture and golden file say nothing about `reason` for unknown values: a server that adds a fifth `resync` reason arrives as `UNKNOWN`; the hook should treat `UNKNOWN` like `RESTART` (reconnect with backoff, new snapshot).

### Not verified in Task 7

- A real browser: `fetch` with a `ReadableStream` body, `TextDecoder` and `AbortController` were exercised only through Node's `Response` and `ReadableStream` under vitest, never against the live stream, the Vite proxy or Chromium. That a cancelled reader really closes the socket in Chromium is not shown (Task 10).
- That the bytes the Java writer sends are the golden file: the Java tests (Tasks 2 and 5) assert that; this task reads the file only.
- `npm run test:pact` and the `web.yml` workflow (not run). `streamLayer.test.ts` is a text check on import lines; a dynamic `import()` or a re-export would pass it.
- The slot-hold model of the simulation (30 s after the drop) is not a measurement.

## Task 8

Seat state, `useSeatMap`, `EventDetailPage`, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 7 commit. Web only. New: `web/src/realtime/{seatState,useSeatStream,useSeatMap,text}.ts`, `seatState.test.ts`, `useSeatMap.test.tsx`, `streamHarness.fixture.tsx` (test support), `web/src/pages/EventDetailPage.realtime.test.tsx`. Changed: `web/src/pages/EventDetailPage.tsx`, `EventDetailPage.test.tsx` (selectors only, see deviation 1), `web/src/api/types.ts` (`SeatDelta`), `web/src/realtime/streamLayer.test.ts`. `BookingPage`, `useBookingFeed`, `SeatMap`, `usePolling`, the selection reducer, `package.json` and the lock file are untouched (`git diff --stat` on the two package files is empty, measured).

**Counts (measured, `npx vitest run` in `web/`):** before any edit **26 files, 546 tests**; after **29 files, 604 tests, 0 failed** (3 new files, 58 new tests: `seatState.test.ts` 27, `useSeatMap.test.tsx` 24, `EventDetailPage.realtime.test.tsx` 7; the 4 existing files of `src/pages` keep their 86 tests, measured after the selector change and before the new page file was added). `npm run typecheck`, `npm run lint` and `npm run build` exit 0 (measured). `npm run test:pact` not run (nothing it covers changed). No Maven, no Docker command, no image build. Longest line of the full `vitest` log: **131 characters** (awk, measured; limit 100000).

### Red runs (measured)

**Honest note on the order.** `seatState` followed the plan: the test file first, red because `./seatState` did not exist (a missing module, "Cannot find module"), then the code, 27 of 27 green. `useSeatStream`, `useSeatMap` and the page edit were written **before** their tests, in one pass; the tests then passed after one round of fixes (the 4 failures of the first run of the hook file were bugs of my tests: no heartbeat in the fake server so the 40 s watchdog ended the stream, and `createSession('t1', undefined)` took the default of 300 s). A review of the page file then found that `aSnapshotAnswered401WhileLiveStillSignsTheUserOut` had the same missing-heartbeat bug (the stream was already ended when the 401 came, so it did not test "while live"); it now sends a heartbeat every 10 s and checks the live text before answering. The red evidence for those is (a) the stub run below and (b) the mutations.

1. **Stub run:** `useSeatMap` replaced by the old behaviour (`usePolling` every 5 s, `mode` always `polling`), the two new test files run: **26 failed, 3 passed of 29**. The 3 that pass are the ones that hold for polling alone (`pollsEveryFiveSecondsWhileTheStreamIsDown`, `theSnapshotKeepsReportingItsOwnErrorsSoTheCallerCanSignOut`, the page's `a401OnTheStreamNeverSignsTheUserOut`). The file was restored (`git diff --stat` empty).
2. **The existing page tests with the new status element:** `npx vitest run src/pages src/booking src/hooks` with the page edited and the tests not: **9 failed, 452 passed** (461). All 9 are in `EventDetailPage.test.tsx`; 6 fail with "Found multiple elements with the role \"status\"" and 3 with "expected [ ... ] to have a length of 1 but got 2" (`getAllByRole('status')`).

### Behaviour as built

- **`seatState` (pure).** `SeatState = { statuses | undefined, received, issued, buffer, requests, stale }`. `beginSnapshot` returns an opaque request id (`mark`) and remembers how many deltas had arrived; `applyDelta` applies a delta to the known map at once and, while a request is in flight, keeps it (cap **500**; the 501st empties the buffer, forgets the requests and sets `stale`); `applySnapshot(state, statuses, mark)` takes the answer as the base and replays the deltas that arrived after that request was issued, in arrival order; an answer whose request is no longer known (an older one after a newer one was applied, or one issued before an overflow) returns the **same state object**; `abandonSnapshot` forgets a failed request; `markStale` gives up the replay; `parseSeatDelta` reads the `seats` frame data (`null` for anything that is not the contract). `version` is carried and never read. A delta never creates a map: with no snapshot yet it is kept (if a request is in flight) and `statuses` stays `undefined`; a seat the snapshot does not know is ignored (`Object.hasOwn`, so `constructor` or `__proto__` cannot enter and `countStatuses` cannot be inflated); a delta that changes nothing returns the same map object (no render, no prune).
- **`useSeatStream(eventId, token, handlers)`** returns nothing. One loop per mount (effect on `[eventId]` only; the token and its `expires_at` are read from a ref, so a silent renewal never touches a live stream). It begins with `await Promise.resolve()` and then reads the signal, so the first effect of a StrictMode double mount never sends a request. It calls `openSeatStream` with the token **captured when the stream was opened**; on `{ kind: 'expired' }` it waits for a change of the token (a version counter, so a renewal that lands between the check and the wait is not lost) and never on a timer; after any other end it calls `afterStream(attempt, millisecondsSinceReady or 0, Math.random)` and sleeps its delay, except after `resync TOKEN_EXPIRED`, where it reopens at once and remembers the token that stream used as `spentToken`. Handlers: `onReady`, `onDelta`, `onUnreadable` (a `seats` frame that does not parse), `onEnd('rejoin' | 'down')`. A delta whose `eventId` is not the page's event (case-insensitive) is dropped. Nothing in the file mentions the sign-out path (`streamLayer.test.ts` reads the text).
- **`useSeatMap(eventId)`** returns `{ statuses, mode, error, refresh }`. The snapshot comes from `inventoryApi.snapshot` through `usePolling` with a **number** as interval: **5 s** while `mode` is `polling`, **60 s** while `live`. On `ready` it calls `refresh()` at once; a snapshot makes the mode `live` only if it was **issued after a `ready` of a stream that is still up** (the mount-time GET never counts). `mode` starts as `polling`. `resync TOKEN_EXPIRED` after `live` moves to an internal `rejoining` phase that is reported as `live`: a 3 s timer runs and is cleared only when a snapshot after the next `ready` makes it `live` again, otherwise `polling`; every other end, including a failed reconnect inside the 3 s, is `polling` at once. `error` is the polling error: the 401 of a **snapshot** reaches `useSessionGuard` in the page as before; the stream layer never sees it.
- **`EventDetailPage`**: `useSeatMap(id)` replaces `usePolling` and the `statuses` memo; `useSessionGuard(seatsState)` is fed by `seats.error` as before; the prune effect, `pruningSuspended`, the selection, the panel and the created-booking link are unchanged. One `<p role="status">{realtimeText[seats.mode]}</p>` sits under the free-seat count; its text is a function of `mode` alone. `web/src/realtime/text.ts` holds exactly the two strings of the plan.

### Teeth (measured; every new file was `git add`ed first, each file written back from the text read before the mutation, `git diff --stat` on it empty afterwards; run on the files named)

| Mutation | Result |
|---|---|
| **Plan:** `applyDelta` drops a delta whose version is lower than the last | red `versionIsNeverUsedToDrop` (1). My first try compared the version with the delta **count** and did **not** turn that test red (4 other tests went red for another reason); I redid it with a real "last version" field and only then did the named test go red |
| **Plan:** remove the replay | 4 red, among them `aDeltaBeforeTheSnapshotIsReplayedAfterIt` and `aDeltaOlderThanTheSnapshotIs...` |
| **Plan:** the stream hook signs the user out on a 401 (`useAuth` + `signOutLocally`) | 4 red: `a401OnTheStreamNeverSignsTheUserOut` in the hook file **and** in the page file, `theSnapshotKeepsReportingItsOwnErrorsSoTheCallerCanSignOut`, and `streamLayer.test.ts` `neverReachesTheSignOutPath...` |
| the stream effect depends on the token | 3 red: `tokenRenewalDoesNotOpenASecondStream`, `aRenewedTokenThatCameBefore...`, `aTokenExpiredResyncReconnectsAtOnce...` |
| spent token = the token in the ref when the stream ends | 2 red (`aRenewedTokenThatCameBeforeTheSpentOneEndedIsNotTreatedAsSpent`, `aTokenExpiredResyncReconnectsAtOnce...`) |
| `spentToken` not passed to the reader | 2 red (`aTokenExpiredResyncWithoutARenewedTokenWaitsAndFallsBackAfterThreeSeconds`: 4 streams instead of 1; `aFailedReconnectDuringTheGraceTime...`) |
| no abort in the effect cleanup | 3 red: both `underStrictMode...` tests and `unmountingClosesTheStream...` |
| no `await Promise.resolve()` before the first open | 1 red: the **hook** `underStrictMode...` test (the page one stays green: there the double mount happens while the token is still empty, so no request is sent either way) |
| snapshot interval stays 5 s while live | red `becomesLiveAfterReadyAndTheFirstSnapshot` |
| any applied snapshot makes it live | 9 red, among them `aSnapshotIssuedBeforeReadyDoesNotMakeItLive` |
| a `TOKEN_EXPIRED` end handled as any other end | 4 red (`aTokenExpiredResyncReconnectsAtOnceAndNeverShowsThePollingText`, the page's `aTokenExpiredResyncKeepsTheSelectionAndTheLiveText`, ...) |
| a delta of another event applied | red `ignoresADeltaOfAnotherEvent` |
| no snapshot request on `ready` | 21 red |
| the 3 s timer never fires | red `aTokenExpiredResyncWithoutARenewedToken...` |
| unreadable frame / `stale` do not ask for a snapshot | red `anUnreadableSeatsFrameAsksForANewSnapshot` / red `aFloodOfDeltas...` |
| key looked up with `in` | red `ignoresKeysThatOnlyExistOnObjectPrototypes` |
| `abandonSnapshot` does nothing / `markStale` keeps the requests / no cap on the buffer / a delta buffered with no request in flight | red `aFailedRequestStopsHoldingDeltasBack` / 2 red / 2 red (`theBufferIsCappedAt500...`) / red `withNoRequestInFlightNothingIsBuffered` |
| an answer nobody asked for is applied (`applySnapshot` takes position 0 when the request is unknown) | 4 red in `seatState.test.ts` (`aLateAnswerOfAnOlderRequestIsIgnoredOnceANewerOneWasApplied`, `aSnapshotThatNobodyAskedForIsIgnored`, 2 more); the same edit run on `useSeatMap.test.tsx`: 2 red (`anOlderAnswerThatArrivesAfterANewerOneIsIgnored`, the flood test) |
| **Controller requirement:** the back-off is measured from the request, not from `ready` | red `theBackOffCountsFromReadyNotFromTheRequest` (a stream that never says `ready` goes stale after 40 s; the third stream must come after 2 s, the mutation opens it after 1 s) |
| the hook hides the snapshot error from the caller | 9 red, among them the page's `aSnapshotAnswered401WhileLiveStillSignsTheUserOut` and the existing "drops the session when the seat poll answers 401" |
| the page prunes while a request is running | red `aSeatsHeldDeltaForTheUsersOwnSeatsDuringSubmit...` |
| the status element is remounted when the map changes | red `showsTheLiveAndPollingStatusText` |

Every one of the 26 distinct mutations turned at least one named test red in its final form (measured); two needed a second attempt: the version mutation (row 1) and "no `await Promise.resolve()`", which was **green** on its first run because the hook-level StrictMode test then used `renderHook` (deviation 11) and went red after the probe rewrite.

### Live check (optional, measured, one run, one machine)

`npm run dev` on 5173 (my own process, stopped by its task id afterwards; port 5173 answered nothing after), the core stack as the controller left it (realtime `readiness` 200 on host port 18085, the gateway answers 401 on the stream path without a token), a throwaway Playwright script in `web/` (deleted afterwards): signed in as the dev user, opened the first event, took the token from `sessionStorage` inside the page (never printed), and sent 3 bookings with `test_declined` on the **last available seat** of the event (not `A:1:1` to `A:1:4`: the script checked the key does not start with `A:1:`). Numbers:

- from the click on the event link: first available seat on screen **2171 ms**, the live text **2175 ms**; **1 stream request** (HTTP 200) although `main.tsx` is under StrictMode and Vite runs the dev build, so the double mount sent one request, not two; **3 snapshot GETs** when live (inferred: two from `usePolling`'s own StrictMode double run, one after `ready`) and still **3 after the three bookings** (about 15 s later); two `role="status"` elements on the page.
- per booking (3 samples): POST answered 202 after 242, 34, 31 ms; first `data-status` change of that seat (HELD) **585, 232, 406 ms after the POST was sent** (343, 198, 375 ms after it was answered); **snapshot GETs between the POST and the first change: 0, 0, 0**; the seat then went back to `available` (declined). The plan's polling baseline was 2904, 2944, 4679 ms from the POST answer (F7, Task 0); these are not the same sample and n is 3 on both sides, so this shows the order of magnitude (0.2 to 0.6 s against 3 to 5 s), not a distribution.
- Artefact of my script: its MutationObserver of the first booking stayed installed, so the second and third `changes` arrays repeat each status; the first-change timestamps are those of the first entry.
- Not seen: a `resync TOKEN_EXPIRED` (it needs about 5 minutes), the 60 s check poll, the polling text on a cut stream, a second tab.

### Deviations from the plan, and decisions where it is silent

1. **Plan contradiction: "every existing `EventDetailPage` test unchanged and green" and "one always-mounted `role=status` element" cannot both hold.** The 4c tests find the panel's status region with `screen.getByRole('status')` (11 lines) and `getAllByRole('status')).toHaveLength(1)` (3 lines); a second status element breaks all of them (9 tests red, measured, above). I did not put the text into `SelectionSummary`'s region: that region changes on every seat click, so its text would be announced again each time, and it is absent when the event is not open. The 14 lines now read `panelStatus()` and `panelStatuses()`, two helpers at the top of `EventDetailPage.test.tsx` that drop the element whose text is one of the two realtime strings (`panelStatus()` also asserts that exactly one is left, `panelStatuses()` length 1 is the old "one region"). Nothing else in those assertions changed (`git diff -U0`: 22 insertions, 14 deletions; the 14 deleted lines are the 14 query lines). The 4 existing files of `src/pages` (86 tests) pass with them, and so does the full run.
2. **`usePolling` gets a number, not the function interval of D8.** The timer effect depends on `fixedMs`, which is `null` for a function, so a function interval is asked again only before the next tick: an armed 5 s timer would run on after the stream became live and one armed 60 s timer after a cut (read in `usePolling.ts`; the 60 s case is what `becomesLiveAfterReadyAndTheFirstSnapshot` pins, and it goes red with the 5 s constant). With a number, a change of mode re-arms the timer.
3. **Snapshots are applied inside the load function, not from `polled.data`.** The ordering rule (`usePolling` drops an older answer after a newer one was applied) is the same one `seatState` enforces with its request list, and doing it there keeps the request id and the replay position exact at the instant of the answer, without a render in between. Pinned at state level and by `anOlderAnswerThatArrivesAfterANewerOneIsIgnored`.
4. **`SeatState` has a list of requests, not one `mark`**, because the slow poll and the `ready` refresh can be in flight together; `mark` is an opaque request id, not a position. Extra exports: `abandonSnapshot`, `markStale`, `parseSeatDelta`, `emptySeatState`, `BUFFER_LIMIT`.
5. **`useSeatStream` does not return `{ live, onDelta }`**; it takes handlers and returns nothing. The mode logic lives in `useSeatMap`, where the snapshot is.
6. **Initial mode is `polling`, as the plan says.** So "Mất kết nối trực tiếp, đang làm mới mỗi 5 giây." shows from the first render of the page until `ready` and the first snapshot. In the live run above that was a few milliseconds after the seats appeared (inferred from 2171 and 2175 ms; the text itself was not sampled); on a slow connection it is as long as the connect (inferred). A reader of the page can see a false "lost" notice at every load; a neutral initial state would fix it and costs one more mode. **A stronger case (inferred from the code, not run):** when the event is not open the stream connects but the snapshot answers 404 `EVENT_NOT_OPEN`, so `mode` never becomes `live` and the page says "Mất kết nối trực tiếp…" for as long as the sale is closed, although the connection is fine. Not done: the plan fixes the two strings and the two modes. Reported for the controller.
7. **`resync TOKEN_EXPIRED` is "live" for 3 s** through the `rejoining` phase that is not a third value of `mode`. The grace is cleared by "ready and a snapshot", not by `ready`, so a snapshot that fails after the new `ready` falls back to polling after the 3 s instead of hiding missed deltas for up to 60 s.
8. **Unreadable `seats` frame, buffer overflow:** both give up the replay and ask for a new snapshot (plan: overflow only). A frame the client cannot read may be a change it missed (D3).
9. **`streamLayer.test.ts` lost its `existsSync` skip** for `useSeatStream.ts` now that the file exists: a rename to `.tsx` would have made the check silently skip. `useSeatMap.ts` is not in the list: it does import `inventoryApi`, which is the polling path.
10. **A new test file for the page** (`EventDetailPage.realtime.test.tsx`) instead of new tests in the existing file: the existing file mocks a user without `expires_at`, which makes the reader refuse every token (`expired`), so none of its tests ever opens a stream, and adding `expires_at` there would make every one of them open one. The new file mocks a user with `expires_at` in seconds.
11. **`renderHook` does not double effects under a `StrictMode` wrapper** (measured: a plain effect ran once with `renderHook`, twice with `render` of a component, 3 probes). My first hook-level StrictMode test used `renderHook` and stayed green under both StrictMode mutations; it now renders a probe component. The page-level test stays too.
12. **`POLL_INTERVAL_MS` moved** from the page into the hook (not exported with the other two constants).
13. **Side effect of D8's 60 s interval (inferred from the code, not run):** a failed check poll while live sets `error`, the page shows "Không cập nhật được trạng thái ghế." and it stays up to 60 s beside "Đang cập nhật trực tiếp.", where 4c cleared it at the next 5 s poll.

### Handoff to Task 10 and Task 12

- The page has **two** `role="status"` elements; the realtime one is found by its text (`trực tiếp`). Seat elements keep `data-seat` and `data-status`; nothing else was added to the DOM. In the dev build under StrictMode the page sends one stream request (above).
- `docs/feature-map/web.md` (CLAUDE.md section 2) was not updated: it is outside this task's file list. Open for Task 12.
- The token-expiry rejoin and the 60 s check poll have only been run with fake clocks.

### Not verified in Task 8

- `npm run e2e` (Task 10), `npm run test:pact`, the `web.yml` workflow: not run.
- A real `TOKEN_EXPIRED` rejoin in Chromium (about 5 minutes of wall clock), the slow poll at 60 s, the polling text after a real cut, and the number of server slots held after leaving the page: not run or not measured.
- Screen-reader behaviour of the two live regions: not tested.
- `useSeatMap` for an `eventId` that changes inside one mount: not supported by design (state is per mount); the page mounts it per event with `key={id}`.
- The realtime image the stack runs is the one the controller built; I did not check that it contains the Task 5 code beyond what the stream answered (`ready` and deltas arrived).

## Task 8b

A truthful connection status, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 9 commit. Not in the plan: the controller added it after the Task 8 report (its deviations 6 and 13). Web only. Changed: `web/src/realtime/useSeatMap.ts`, `useSeatStream.ts`, `web/src/pages/EventDetailPage.tsx` (one expression), tests (`useSeatMap.test.tsx`, `EventDetailPage.realtime.test.tsx`, `EventDetailPage.test.tsx` one line, `streamHarness.fixture.tsx`). `text.ts`, `seatState.ts`, `package.json` and the lock file are untouched (`git diff --stat` empty, measured).

**Counts (measured, `npx vitest run` in `web/`):** before any edit **29 files, 604 tests**; after **29 files, 623 tests, 0 failed** (+19: 16 in `useSeatMap.test.tsx`, 3 in `EventDetailPage.realtime.test.tsx`). `npm run typecheck`, `npm run lint` and `npm run build` exit 0 (measured). Longest line of the full `vitest` log: **131 characters** (awk, measured; limit 100000), same as before. Not run: `npm run e2e`, `npm run test:pact`, any browser or live stack (nothing in this task needed the stack).

### What was wrong, and the rule now

1. The first mode was `polling`, so a page that was only opening its stream said "Mất kết nối trực tiếp, đang làm mới mỗi 5 giây." (Task 8 deviation 6).
2. With the sale closed the stream connects but the snapshot answers 404, so the same sentence stayed for as long as the sale was closed (deviation 6, second paragraph).
3. A failed 60 s check poll left "Không cập nhật được trạng thái ghế." beside the live text for up to 60 s (deviation 13).

`SeatMapMode` is now `'connecting' | 'live' | 'polling'`; the page renders an empty, still mounted `<p role="status">` for `connecting` and the two plan strings for the others (no key was added to `text.ts`; its exact content is pinned by a test).

- **`connecting`** is the first phase. It ends with the first outcome: the polling sentence appears at once when a stream ends (http, error, stale, closed, resync) or is refused, and after `CONNECT_GRACE_MS` = **4000 ms** (one exported constant, guess) when no `ready` was seen. A `ready` makes the timer a no-op (the timer reads the ready counter when it fires); a slow snapshot after `ready` stays neutral for as long as it takes. `live` still needs `ready` and the first successful snapshot issued after it.
- **Polling never stops being the safety net:** the snapshot interval is 5 s in every phase except `live` and `rejoining` (60 s). The first version of the condition was `phase === 'polling'`, which would have polled `connecting` at 60 s; a mutation pins it (below).
- **404:** the mode is `connecting` whenever the snapshot error is a 404 and the stream is not live. With the stream up the phase alone already does it (nothing moves it out of `connecting`); the 404 clause matters when the stream is down or came back while the sale is closed. It reads the status only, not the `EVENT_NOT_OPEN` code: any 404 of the snapshot means the connection works. The page's own "Chưa mở bán." and the booking panel are unchanged (the page diff is the one ternary).
- **Stale check-poll error:** `useSeatStream` gets a handler `onAlive`, called for a `ping` and for a readable `seats` frame of this event. While the phase is `live` it records the current poll error as answered; `useSeatMap` returns `error` as `undefined` while `polled.error` is that same object. A later failure is another object and shows again. A 401 is never answered, so the page's sign-out path (`useSessionGuard` on `seats.error`) is unaffected. `usePolling` is untouched.

### Red runs (measured)

The new and changed tests were run against the old code first: **18 failed, 56 passed** (74 tests in `useSeatMap.test.tsx`, `EventDetailPage.realtime.test.tsx`, `EventDetailPage.test.tsx`). Reasons: 11 hook tests "expected 'polling' to be 'connecting'" (the initial mode; among them `saysNothingWhileTheStreamConnects`, `aConnectThatHasNotSaidReadyWithinTheGraceTimeSaysPolling`, `readyEndsTheGraceTimeSoASlowSnapshotStaysNeutral`, `whileTheSnapshotAnswersNotFoundTheStreamIsUpSoItSaysNothingAndKeepsPollingEveryFiveSeconds`, `aNotFoundSnapshotSaysNothingEvenWhenTheStreamIsRefused`, `aFrameWhileNotLiveKeepsTheError`; the constant `CONNECT_GRACE_MS` did not exist yet, so the grace tests failed on their first assertion); 3 hook tests "expected Error: API error 500 to be undefined" (`aPingAfterAFailedCheckPollClearsItBecauseAFrameProvesTheDataPath`, the seats-frame twin, `aSecondFailedCheckPollShowsItsErrorAgainAfterTheFirstWasCleared`); 4 page tests (the realtime element was not empty while connecting, the sale-closed page said "polling", the refresh notice stayed after a ping). 4 new tests passed on the old code on purpose (guards for behaviour that must not change, each killed by a mutation below): `aLateReadyAndTheFirstSnapshotStillMakeItLiveAfterThePollingText`, `aStreamRefusedBeforeReadySaysPollingAtOnce`, `aFailedCheckPollKeepsItsErrorWhenNoFrameArrives`, `aFrameNeverClearsAnUnauthorizedErrorBecauseTheCallerSignsOutOnIt`. `aStreamThatCameBackWhileTheEventIsNotOpenSaysNothing` was added after the code was green (it came from the mutation result for the 404 clause, see below), so it has no red run on the old code.

### Teeth (measured; each mutation applied to the file named, then `src/realtime/useSeatMap.test.tsx` and `src/pages/EventDetailPage.realtime.test.tsx` run (49 tests, 50 once `aStreamThatCameBackWhileTheEventIsNotOpenSaysNothing` was added; `EventDetailPage.test.tsx` was not part of the mutation runs), the file written back from the text read before the mutation and compared equal afterwards)

| Mutation | Result |
|---|---|
| initial phase `polling` | 12 red: 6 of the connecting tests, 3 of the older tests that expected `polling` before `ready`, `aFrameWhileNotLiveKeepsTheError`, and 2 page tests (`showsTheLiveAndPollingStatusText`, the connecting page test) |
| snapshot interval 60 s outside `polling` (old condition) | 3 red: `whileTheSnapshotAnswersNotFound...KeepsPollingEveryFiveSeconds`, `aSnapshotThatFailsAfterReady...`, `a401OnTheStreamNeverSignsTheUserOut` |
| no connect timer | 4 red: `aConnectThatHasNotSaidReady...`, `aLateReadyAndTheFirstSnapshot...`, `aTokenThatCannotOpenAStream...`, `doesNotOpenAStreamWithoutAnExpiry...` |
| timer ignores `ready` | 1 red: `readyEndsTheGraceTimeSoASlowSnapshotStaysNeutral` |
| no 404 clause | 2 red: `aNotFoundSnapshotSaysNothingEvenWhenTheStreamIsRefused`, `aStreamThatCameBackWhileTheEventIsNotOpenSaysNothing`. **`whileTheSnapshotAnswersNotFoundTheStreamIsUp...` stays green**: with the stream up the phase does the work and the clause is not needed there. The first run of this mutation (before the reconnect test existed) turned only the refused-stream test red |
| a stream end sets `connecting` instead of `polling` | 11 red, among them `aStreamRefusedBeforeReadySaysPollingAtOnce`, `aStreamThatFailsBeforeReadySaysPollingAtOnce`, `aStreamCutFallsBack...` |
| no dismissal of the check-poll error | 4 red: the ping, seats and second-failure hook tests and the page `aPingClearsTheRefreshNotice...` |
| dismissal without the `live` check | 1 red: `aFrameWhileNotLiveKeepsTheError` |
| dismissal without the 401 check | 1 red: `aFrameNeverClearsAnUnauthorizedError...` (hook level; `aSnapshotAnswered401WhileLiveStillSignsTheUserOut` was not in the red list because it sends no frame after the 401 and so cannot reach this mutation; inferred: the guard acts on the first render that carries the error, before any later frame) |
| `ping` is not a sign of life | 3 red (ping hook test, second-failure test, page ping test) |
| a readable `seats` frame is not a sign of life | 1 red: `aSeatsFrameAfterAFailedCheckPollClearsIt...` |
| every error hidden while live | 7 red, among them `aFailedCheckPollKeepsItsErrorWhenNoFrameArrives` and the page `aSnapshotAnswered401WhileLiveStillSignsTheUserOut` |
| `useSeatStream` calls `onEnd` for `expired` | 6 red: `aTokenThatCannotOpenAStream...`, `aTokenExpiredResyncWithoutARenewedToken...`, `aFailedReconnectDuringTheGraceTime...`, 3 page tests |
| the page unmounts the element while connecting | 3 red (`showsTheLiveAndPollingStatusText`, the connecting and sale-closed page tests) |
| the page prints the polling text while connecting | the same 3 red |

All 15 mutations turned at least one named test red. The mutation list of Task 8 is unchanged and was not rerun one by one; the full suite is green.

### Deviations from the brief and decisions where it was silent

1. **`expired` is not an immediate failure.** The brief lists `expired` among the ends that show the polling sentence. `useSeatStream` does not report it as an end: the token is still empty at the first render of the page, and the same `expired` answer is what the reader gives for the spent token during the 3 s `TOKEN_EXPIRED` grace, so reporting it would bring defect 1 back and break that grace (the mutation above: 6 red). A token that cannot open a stream is covered by the 4 s timer instead: neutral for 4 s, then the polling sentence (`aTokenThatCannotOpenAStreamSaysPollingOnlyAfterTheGraceTime`).
2. **A snapshot that fails (not 404) after `ready` is neutral, not polling.** The Task 8 test `aSnapshotThatFailsAfterReadyLeavesItPollingUntilAnAnswerComes` pinned `polling` for that case; by the brief the sentence appears only after a stream failure or a missing `ready`, so the test is renamed `...LeavesItNotLiveUntilAnAnswerComes` and now expects `connecting`. The page's refresh notice still says the snapshot failed and polling continues at 5 s. This is a judgement call: the other reading (keep `polling` there) costs one more transition.
3. **Existing assertions that encoded the defect, changed** (every other existing test is untouched and green): `becomesLiveAfterReadyAndTheFirstSnapshot` and `aSnapshotIssuedBeforeReadyDoesNotMakeItLive` (`polling` before `ready` became `connecting`); `showsTheLiveAndPollingStatusText` (the first status is empty, the same node then goes live and then polling); the page helper `realtimeStatus()` is now "the first `role=status` region" because the element cannot be found by its text while it is empty; `panelStatuses()` in `EventDetailPage.test.tsx` also drops empty-text regions (one line: the `''` entry).
4. **`onAlive` excludes `ready`, `resync`, an unreadable `seats` frame, a frame of another event and the `rejoining` phase.** The brief says "any frame (seats, ping)"; those other frames either end the stream, do not prove a readable data path, or arrive when the stream is not the live one.
5. **Test support:** `createBackend()` gets `snapshotStatus` and `snapshotCode` (what an unheld snapshot request answers).

### Consequences and what was not verified

- While live and a check poll fails, the notice now stays until the next frame: at most one heartbeat (15 s) on a healthy stream instead of up to 60 s (inferred from the heartbeat setting; not run against a real stream). If the check poll keeps failing every 60 s the notice flashes for up to 15 s each time.
- `CONNECT_GRACE_MS` = 4 s is a guess: Task 8's live run showed the first seat on screen after 2171 ms from the click and live 4 ms later, which includes the page load; the time from request to `ready` was not measured on its own. Too short shows the polling sentence on a slow link that then goes live (one flicker); too long delays the truth.
- Task 10 (Playwright) must not look for the realtime element by text while connecting: it is the first `role=status` region, empty until `ready` and the first snapshot.
- No browser run of the neutral state, no screen-reader check of the empty live region, no run against the live stack.

## Task 9

Message pact seat-inventory to realtime, 2026-12-27, branch `feat/phase5a-realtime` on top of the Task 8 commit. Files: `services/realtime/src/test/java/dev/ticketpool/realtime/pact/SeatFactsPactTest.java` (consumer `realtime`, provider `seat-inventory-facts`), `services/seat-inventory/src/test/java/dev/ticketpool/inventory/SeatFactsPactVerificationTest.java`, generated `pacts/realtime-seat-inventory-facts.json` (4 interactions). No main code, no existing test and no other pact was edited.

### Counts (measured)

Full run, twice (`bash /tmp/tp-4b2/bg.sh <name> -pl services/realtime,services/seat-inventory -am test`, both BUILD SUCCESS, 05:03 and 05:05 min): **messaging 62, seat-inventory 114, realtime 222** (`SeatFactsPactVerificationTest` 4 in seat-inventory, `SeatFactsPactTest` 4 and `ArchitectureTest` 10 in realtime). The totals before this task were not read from a log in this task (inferred: 110 and 218). Longest log line: **538** (first run) and **569** (second); over all 22 Maven runs of this task the maximum is **569** (limit 100000).

### Existing provider verifications do not see the new pact (measured)

Selection `-pl services/seat-inventory,services/booking,services/payment,services/event-catalog -am test -Dtest=InventoryReplyPactVerificationTest,BookingCommandPactVerificationTest,BookingWebPactVerificationTest,PaymentReplyPactVerificationTest,PactVerificationTest -Dsurefire.failIfNoSpecifiedTests=false`:

| Class (module) | Before (no new pact) | New pact present, no new provider class | New pact and new provider class |
|---|---|---|---|
| `PactVerificationTest` (event-catalog) | 6 | 6 | 6 |
| `InventoryReplyPactVerificationTest` (seat-inventory) | 6 | 6 | 6 |
| `PaymentReplyPactVerificationTest` (payment) | 4 | 4 | 4 |
| `BookingCommandPactVerificationTest` (booking) | 6 | 6 | 6 |
| `BookingWebPactVerificationTest` (booking) | 8 | 8 | 8 |
| `SeatFactsPactVerificationTest` (seat-inventory) | - | - | 4 |

All three runs BUILD SUCCESS, 0 failures, 0 errors, 0 skipped; longest line 332 in each. The provider name `seat-inventory-facts` is what keeps them apart (ADR 0011 Task 6 measured the collision for a shared name).

### Red and green (measured)

- **Consumer**: no natural red. `FactMapper` and `EnvelopeCodec` exist since Task 2, so the first run of `-pl services/realtime -am test -Dtest=SeatFactsPactTest` was green (4 tests) and wrote the pact. The proof that the test bites is the three mutations below.
- **Provider red**: the class with the target and the template but no `@PactVerifyProvider` method: `Tests run: 4, Failures: 4`, each with `No annotated methods were found for interaction 'a SeatsSold fact'. You need to provide a method annotated with @PactVerifyProvider(...)`. Green after the four methods: 4 tests.
- **Facts come from the real code paths**: `HoldService.hold` (SeatsHeld, two seats), `hold` then `confirm` (SeatsSold, two seats), `hold` then `release` (SeatsReleased RELEASED, one seat), `hold`, `expireHold`, `ExpirySweeper.sweepOnce()` (SeatsReleased EXPIRED, two seats); every one reaches the outbox through the real `OutboxSeatEventPublisher`. The case reads the last outbox row with that `message_key` and that `type` and returns its `envelope` text and its `topic`. No JSON is built by hand. The multi-seat rows pass the pact's `min 1` array matcher (measured, green).

### Teeth (measured; each file restored from a saved copy, `git diff -- <file>` empty afterwards)

Provider (`-pl services/seat-inventory -am test -Dtest=SeatFactsPactVerificationTest`):

| Mutation | Result |
|---|---|
| **Plan:** `SeatMessages.SeatFact` component `version` renamed `ver` | 2 of 4 red: SeatsHeld and SeatsSold, `body: $.payload Actual map is missing the following keys: version`. The two releases stay green because they use `SeatReleasedFact` (the plan's single mutation proves half of the contract) |
| `SeatReleasedFact.version` renamed `ver` | 2 of 4 red: both SeatsReleased interactions |
| `SeatReleasedFact.reason` renamed `why` | 2 of 4 red: both SeatsReleased interactions |
| `SeatMessages.FACTS` changed to `seat-inventory.fact` | 4 of 4 red: `metadata: Expected 'seat-inventory.fact' (String) to be equal to 'seat-inventory.facts' (String)` |
| the case returns metadata topic `wrong-topic` | 4 of 4 red: `metadata: Expected 'wrong-topic' ... to be equal to 'seat-inventory.facts'` |
| the topic inside `pacts/realtime-seat-inventory-facts.json` edited to `seat-inventory.other` (file restored by copy, `cmp` equal) | 4 of 4 red |

Consumer (`-pl services/realtime -am test -Dtest=SeatFactsPactTest`; one `cmp` of the pact file against the first generation after all three runs: identical):

| Mutation in `FactMapper` | Result |
|---|---|
| **Plan:** the mapper reads `ver` instead of `version` | 4 of 4 red (inferred: the mapper finds no integer `version` and drops each fact) |
| `SeatsSold` mapped to `HELD` | 1 of 4 red: the SeatsSold case |
| the reason of a release dropped (`return null`) | 2 of 4 red: the RELEASED and EXPIRED cases |

### Finding: the existing comment on topics is wrong in this tree (measured)

`InventoryReplyPactVerificationTest` says pact-jvm does not compare a plain String `topic` (its Javadoc: "measured: six cases stayed green when the topic in the pact was changed"; I found no such measurement in the ADRs). Here pact-jvm 4.7.7 does: the rows above (a topic edited in the new pact, a topic returned by the provider, a renamed constant) all turn the cases red with a `metadata:` mismatch. I also edited `pacts/booking-seat-inventory.json` (topic `seat-inventory.replies` to `seat-inventory.other`) and ran `InventoryReplyPactVerificationTest`: **6 of 6 red**, `"topic" with value "seat-inventory.replies" (FAILED)`; `git checkout -- pacts/booking-seat-inventory.json` restored it (md5 equal before and after). So the topic of every message pact is pinned, and my first draft of `SeatFactsPactVerificationTest`, which asserted the literal topic itself, was redundant; I removed the assertion and the class comment says what pact-jvm does. I did **not** edit the existing test or its comment (outside this task); the old measurement may have been taken with a different setup (guess).

### Byte-for-byte regeneration (measured)

A = first generation, B = delete only `pacts/realtime-seat-inventory-facts.json` then run `-Dtest=SeatFactsPactTest`, C = run again over the existing file: `cmp` A=B and A=C equal, md5 `0a8dd8e09b09c78709b4ddd109013443`, 9576 bytes, 4 interactions (`grep -c '"description"'`), 0 matches for `eyJ` and for `@`. The one carriage return in the file is the final `\r\n` that pact-jvm writes on Windows; `pacts/*.json text eol=lf` turns it into LF on `git add` (the Linux CI writes LF). The file was rewritten by the runs B and C and by both full runs, and `cmp` against A was equal after the second full run too; with the file staged after the first full run, `git status --porcelain -- pacts` showed `A  pacts/realtime-seat-inventory-facts.json` and no second column for it.
Not what the plan predicts: after the first full run `git status --porcelain -- pacts` listed **two** paths, the new file and ` M pacts/seat-inventory-booking.json`. The second is the known Windows false positive (rewritten by seat-inventory's own consumer test with a final CRLF): `git diff --exit-code -- pacts` exits 0 (with the CRLF warning), and I restored it with `git checkout -- pacts/seat-inventory-booking.json`.

### Deviations from the plan, and decisions where it is silent

1. **The combined command cannot be the first one.** The reactor order of `-pl services/realtime,services/seat-inventory -am` is messaging, seat-inventory, realtime (read in the log). With no pact file the provider class fails first: `SeatFactsPactVerificationTest.verify` `NoPactsFoundException: No Pact files were found to verify`, 1 error (measured, `-Dtest=SeatFactsPactVerificationTest` with the file deleted). The first generation therefore ran as `-pl services/realtime -am test -Dtest=SeatFactsPactTest`; in CI and after this commit the file is committed, so the combined order is harmless.
2. **The envelope in the pact carries `messageId`** (regex, fixed example) besides `type`, `key` and the payload of D13: `EnvelopeCodec.read` rejects an envelope without it, so it is part of what realtime needs.
3. **Matchers.** `type` and `reason` are exact values (a type matcher on `reason` would make the RELEASED and EXPIRED interactions indistinguishable); `version` is `integer` with the fixed examples 5921, 5922, 6342, 6343; `eventId`, `key`, `messageId` are lower-case UUID regexes with fixed examples (`e0000000-0000-4000-8000-000000000001`, the Task 2 id); `seats` is an array with `min 1` of strings (`FactMapper` drops an empty list). The pact lists no `occurredAt` and no `traceId`: realtime does not read them.
4. **Descriptions say "fact"**, not "reply" ("a SeatsHeld fact", "a SeatsReleased fact with reason RELEASED", and so on), so no `@PactVerifyProvider` description of this task can collide with the six "a Seats... reply" methods of `InventoryReplyPactVerificationTest`.
5. **The provider case drives `HoldService` and `ExpirySweeper`**, not `OutboxSeatEventPublisher` directly as the plan words it: the publisher is reached through the code that production calls (more real, same outbox row).
6. **Gitleaks.** The envelope `key` field of the generated pact holds the fixed Task 2 event id (four interactions), as the committed pacts hold their fixed ids; no test source writes a UUID behind a `key` and no Java constant of the new tests has `KEY` in its name. The gitleaks run was not done: Task 2 above records that gitleaks is not installed here (read, not re-checked in this task: my lookup for it was denied), so the rule was not run (not verified).

### Not verified in Task 9

- gitleaks on the new pact and the two test files (not run; see deviation 6).
- A real Kafka record: the pact and the provider check the outbox row's envelope, not what the relay puts on the topic (the relay is the existing, unchanged `libs/messaging` code; Task 4's `FactConsumerKafkaTest` covers the consumer end).
- The Linux CI run of `realtime.yml` and `seat-inventory.yml` with the new pact (no push).
- Whether the totals before this task were 110 (seat-inventory) and 218 (realtime): inferred from 114 - 4 and 222 - 4.

## Task 10

Playwright flows, 2026-12-27, branch `feat/phase5a-realtime` on top of `6a64615`. Web only: new `web/e2e/realtime.spec.ts`, new `docs/evidence/phase5a-live.png` (37 421 bytes, measured by `ls -l`), this section. `git diff` of `web/src` is empty, `web/package.json` and the lock file are untouched (measured: `git status --short` showed only the two new files before this ADR edit). No Java file changed, so there is no Maven run in this task and no Java test count to report.

**Counts (measured).** Full suite `npx playwright test --reporter=list`, no grep, three runs back to back on the final spec: **13 passed, 0 failed, "Running 13 tests using 1 worker"** each (10 existing plus the 3 below), 36.7 s, 36.7 s, 38.9 s. Web gates: `npm run typecheck`, `npm run lint`, `npm run build` exit 0; `npm test` **29 files, 623 tests passed**; `npm run test:pact` **2 files, 12 tests passed**; one-off `npx tsc --noEmit --ignoreConfig --strict --module esnext --moduleResolution bundler --target es2023 --lib es2023,dom --skipLibCheck --types node --verbatimModuleSyntax --erasableSyntaxOnly --noUnusedLocals --noUnusedParameters e2e/support.ts e2e/booking.spec.ts e2e/events.spec.ts e2e/realtime.spec.ts`: exit 0, no output (the teeth of that check were shown in ADR 0011 Task 7 and not repeated). Longest log line (awk, limit 100000): vitest 131, pact 161, build 77 characters; the realtime container log of the 30 minutes that held every run of this task: 217 characters over 100 lines (measured).

### What the spec does

Three tests, one file, one worker. A is the actor, B the watcher; both are alice, in two separate browser contexts (`browser.newContext({ baseURL })`; the base URL is read from the project because it was not verified that `newContext` inherits it).

1. **`a seat held and released in one browser reaches a second browser through the stream, with no snapshot request in between`** (flows 1 and 2). B opens the concert and waits for the live text (first `role=status` region, `realtimeText.live`, 10 s). Per sample, with a different seat each time (the last `SAMPLES` seats that B shows as available): B installs a `MutationObserver` that stamps `Date.now()` in the page when the seat reaches the wanted `data-status` (no `expect` polling, whose retry steps would blur a 400 ms figure); A picks the seat, chooses `test_slow` and clicks the submit button; B must show `held`; A waits for the "payment pending" heading, opens the cancel question and confirms; B must show `available`. Asserted per sample: B issued **0** snapshot GETs from the pick to the hold and **0** from the hold to the release (`page.on('request')`, GET on `/api/inventory/events/*/seats`; the two windows are contiguous), the hold and the release each appear within **N = 1700 ms of A's click**, B still says live, B had no `pageerror`. Each sample is printed as one `realtime-latency {...}` JSON line (from the click and from the answer of the POST, for hold and release).
2. **`the stream request carries the token in a header and nothing in the URL`** (flow 4; no booking; takes the screenshot). Every request to `/api/realtime/` has the path `/api/realtime/events/<uuid>/stream`, an empty query string and an `Authorization` header that starts with `Bearer ` (a boolean is asserted, never the header text, so a failure cannot print a token).
3. **`when the stream cannot connect the map still follows another browser by polling and says so (a cut in mid-stream is covered by the vitest stream tests)`** (flow 3). `page.route('**/api/realtime/**', abort)` on B before sign-in; B shows the polling text; A books; B must show `held` within **5000 + 1500 ms of the answer of the booking POST**, must have issued at least one snapshot GET in that time (the update came from polling) and must still say polling; then A cancels and the CANCELLED heading appears. A mid-stream cut cannot be made with `page.route` (it intercepts at request time); it is covered by the vitest tests of Tasks 7 and 8 (`seatStream.test.ts`, `useSeatMap.test.tsx`, `streamLayer.test.ts`).

Cleanup: a `finally` closes both contexts and, if a booking is still open, tries the cancel clicks once (errors of the cleanup are swallowed so that the first failure stays the one reported). The spec does not call `demo-inventory.sh` (F18); the existing specs still do, as before.

### Latency (measured, same host, ms, UI path through the gateway)

Calibration run: `E2E_LATENCY_SAMPLES=10 npx playwright test e2e/realtime.spec.ts -g "held and released"` (passed; the test took 24.2 s, the run 26.0 s). p95 is nearest-rank, which for n = 10 is the maximum.

| Column (n = 10) | min | median | p95 | max |
|---|---|---|---|---|
| hold, from A's click | 451 | 566 | 587 | 587 |
| hold, from the POST answer | 340 | 501 | 524 | 524 |
| release, from the cancel click | 331 | 346 | 649 | 649 |
| release, from the cancel POST answer | 245 | 293 | 589 | 589 |

Samples (hold from click / hold from answer / release from click / release from answer, ms): 580/510/649/589, 451/340/631/579, 544/475/349/293, 535/473/348/295, 587/520/345/275, 586/524/332/280, 555/488/331/245, 566/506/346/277, 568/501/347/293, 567/501/344/296. B's snapshot GETs in all 20 windows: 0. The two slowest releases are the first two samples (649 and 631 against about 345 for the other eight; a warm-up effect is a guess).

**N.** Plan rule: p95 plus 1000 ms, rounded up. The larger p95 is the release one (649): 649 + 1000 = 1649, rounded up to the next 100: **N = 1700 ms**, one constant for both phases, measured from the click (an upper bound that includes the POST round trip; in the calibration run the figures from the answer are 48 to 111 ms lower). Seven more unmutated samples: one from the smoke run that came before the calibration (hold from click 1027, release 616) and six from the three full runs after it (hold from click 436, 511, 312, 526, 484, 268; release from click 346, 346, 325, 344, 366, 451). **Over all 17 unmutated samples: hold from click min 268, median 544, max 1027; release from click min 325, median 346, max 649; 0 snapshot GETs in 34 windows.** The 1027 is the first booking of the smoke run: 414 ms of it is the booking POST round trip (click to answer, measured: 1027 against 613 from the answer) and 613 ms is the stream part; that it was a cold start is a guess. It leaves 673 ms to N. The floor stated by the plan (relay p50 180 ms, p99 303 ms, F5) is consistent with the 213 to 613 ms seen from the POST answer (the booking saga adds its own hops: inferred).

**Against the polling baseline (Task 0, measured, n = 3, phase-locked):** held after 2968, 2974, 4968 ms from the POST answer; the stream gave a median of 475 ms and a maximum of 613 ms from the answer over the 17 samples. The randomised polling baseline that Task 0 said Task 10 might take was **not** taken (booking budget below; the fallback test only asserts the bound).

### Teeth (measured; each mutation applied with an exact-string edit, the file restored with `git checkout --`, and `git diff -- <file>` empty afterwards: "diff lines: 0" was printed after every restore)

| Mutation | Test run | Result |
|---|---|---|
| `useSeatStream.ts`: stream path `/stream` to `/streams` (stands in for "the spec is red before Task 8", which cannot be reproduced now that Task 8 is deployed) | latency test, 1 sample | **red at the live-text wait** (`toHaveText` on the first status region): expected "Đang cập nhật trực tiếp.", received the polling sentence for 10 s. 0 bookings created (count 205 before and after) |
| `useSeatMap.ts`: `LIVE_POLL_INTERVAL_MS` 60 000 to 1000 (a snapshot GET every second while live) | latency test, 1 sample, run twice | **red both times on the zero-GET assertion**: hold window 0, **release window 1**. The second run used a version of the assertion that also summed both windows, which I then removed because the two windows are contiguous and the sum adds nothing. The **hold window alone stayed green in both runs**: it lasts about 0.9 s (inferred from the sample figures), shorter than the 1 s poll, so it can miss; the release window caught it. A mutation with a period longer than the windows would pass |
| `useSeatMap.ts`: `POLL_INTERVAL_MS` 5000 to 60 000 (plan: poll only every 60 s while not live) | fallback test, 1 sample | **red**: "seat ... never became held in 11700 ms", thrown by the watcher (its in-page timeout fired before the 6500 ms assertion could, because a 60 s poll shows nothing within 11.7 s) |
| `useSeatStream.ts`: `?access_token=x` appended to the stream URL (not in the plan) | no-token test | **red** on the assertion that no request has a query string: one request with `"search": "?access_token=x"` (the value is a dummy, not a token) |

All four turned a named test red. The **1700 ms bound was exercised by no mutation** (no run came near it; it is an arithmetic bound on measured numbers).

### Deviations from the plan and the brief, and decisions where it was silent

1. **The sample count is a parameter, default 2** (`E2E_LATENCY_SAMPLES`; 10 for the calibration). The plan's 10 samples per run would make the suite create about 14 bookings per run, and the live-stack budget of this task was 40 over all runs, three full suites included. Every run asserts every sample against N and against zero GETs, so a default of 2 still gates; 2 samples are not a distribution. Bookings created (read-only `select count(*) from booking`, measured): **205 before, 238 after = 33**: smoke run 2, calibration 10, teeth 3 (zero-GET twice, fallback once), three full runs 3 x 6 = 18 (the 3 existing bookings, 2 latency samples, 1 fallback).
2. **The release is measured on the booking of the hold** (the sample ends with the cancel), not on a separate booking: flow 2 costs no extra booking. The plan wrote "API cancel"; the spec cancels **through the UI** (the cancel question and confirm button of the booking page, as the existing booking spec does), so the spec never reads or handles a token. The release time starts at the cancel click and at the answer of the cancel POST.
3. **A runs without a stream** (its realtime requests are aborted) and **B is loaded once per test, not once per sample.** Reason: Task 5 measured that a disconnected client holds its slot of the per-user cap (10) for about two heartbeats (about 30 s at 15 s); every test uses alice, and a reload per sample on both sides would approach the cap and turn a flake into a 503 and a polling page. Effect measured in the realtime log of this task: 50 streams opened, 50 closed (all `reason=CLIENT`), **peak `open=7`**, the maximum of the whole 30 minute window and reached in each of the three back-to-back full runs (opens logged at 14:55:24, 14:56:13 and 14:56:57 UTC), 0 `STREAM_CAPACITY`, 0 ERROR or WARN lines, 0 occurrences of `eyJ` or `Bearer` in the realtime log and 0 of `eyJ`, `Bearer`, `access_token` in the gateway log (same window). A peak of 7 of 10 is not a wide margin if more specs open event pages for alice.
4. **Instead of a reload per sample, a guard:** a sample starts only if B's last snapshot response is at most 40 s old; otherwise it first waits for the next one (`waitForResponse`, up to 60 s). The ticks of the slow poll are 60 s apart (read in `usePolling`: the timer re-arms after every tick), so a sample (about 2.4 s each in the calibration: 24.2 s for 10; the 2-sample test takes 7 to 9 s with its set-up) that starts within 40 s of a snapshot cannot contain the next tick (inferred from the code, not observed). **The waiting branch of the guard never ran in any run** (every latency test lasted under 40 s): it matters only above about 15 samples per run (inferred). It is unexercised code in the spec.
5. **N is asserted from A's click**, the plan's "from A's click to the change"; the figure from the POST answer (the F7 baseline convention) is printed next to it. B's timestamp is taken in the page; A's click and the answer are stamped in Node; both clocks are the one host clock. The answer is stamped when Node sees the end of the response, a few ms late (inferred), so the "from answer" columns are a few ms too small; the "from click" columns have no such error.
6. **The plan's "red before Task 8" is not reproducible** (Task 8 is in the tree and deployed); the wrong-path mutation is the red run (table above).
7. **The plan's whole-suite command** `--grep-invert "treating an expired hold"` was not used: the brief asked for the whole suite with no grep, and that test passed in all three runs (`demo-inventory.sh` resets every seat to AVAILABLE, so earlier bookings do not leak into the next run).
8. **Flow 3 asserts more than the plan:** at least one snapshot GET of B in the window (the update came from polling, not from a stream that survived the abort) and the polling text still showing at the end.
9. **Screenshot:** one image, `docs/evidence/phase5a-live.png`, taken only when `E2E_SCREENSHOTS=1`, by running the no-token test alone (a full run with the flag would also rewrite the three `phase4c-*.png`). I looked at it with the Read tool before committing: the `main` area of the event page, heading "Hòa nhạc Mùa Xuân", "208 ghế", "205 ghế trống", the sentence **"Đang cập nhật trực tiếp."**, the legend, sections Khu A, Khu B and Ban công with the demo state (two held seats and one sold seat in row 1 of A) and the payment panel with the submit button disabled. No token, e-mail address or user name is visible. The state is the `demo-inventory.sh` one left by the preceding spec.

### Per-test times (measured, list reporter, three full runs)

| Test | run 1 | run 2 | run 3 |
|---|---|---|---|
| booking: gateway timeout, no second booking | 3.1 s | 3.1 s | 3.2 s |
| booking: declined card frees the seat | 2.5 s | 2.5 s | 2.7 s |
| booking: cancel while payment pending | 4.5 s | 5.1 s | 4.4 s |
| events: anonymous visitor | 306 ms | 267 ms | 285 ms |
| events: browse and seat map | 1.1 s | 828 ms | 949 ms |
| events: seat size and contrast | 1.1 s | 843 ms | 911 ms |
| events: 401 ends the session | 876 ms | 870 ms | 856 ms |
| events: sign out | 800 ms | 1.0 s | 867 ms |
| events: held, sold, expired hold | 2.1 s | 2.0 s | 2.1 s |
| events: not open for sale | 913 ms | 864 ms | 1.1 s |
| realtime: held and released (2 samples) | 7.4 s | 7.6 s | 8.0 s |
| realtime: token in header only | 900 ms | 1.1 s | 987 ms |
| realtime: polling fallback | 7.6 s | 7.5 s | 9.3 s |
| **suite** | **36.7 s** | **36.7 s** | **38.9 s** |

### Not verified

- The fallback delay itself: the test passed in 4 of 4 runs (the first smoke run and the three full runs) under 6500 ms, but the value is not printed, so the margin to 6500 ms is unknown. From the 5 s polling interval plus the saga (about 0.5 s from the answer, measured above) I expect 5.5 to 5.7 s at worst (inferred).
- A `TOKEN_EXPIRED` reconnect inside a sample: every run is far below the 300 s token life, so the path was never hit; a snapshot GET caused by it inside a window would fail the zero-GET assertion.
- The waiting branch of the guard (item 4), the 1700 ms bound (no mutation), and the clean-up path of the `finally` blocks beyond one observation: the red fallback run created a booking, and a read-only count by state of the newest 33 bookings of the booking table (created 14:50:27 to 14:57:07 UTC, which are exactly the 33 of this task) gave **27 CANCELLED, 3 CONFIRMED, 3 FAILED**, no `attention` flag; the 3 CONFIRMED and 3 FAILED are the first two existing booking tests of the three full runs, so the booking of the red run ended CANCELLED (the cleanup worked once, n = 1; the cleanup does not wait for the cancel answer before closing the context, so a slower cancel could be lost: inferred). The inventory afterwards held 204 AVAILABLE, 3 HELD, 1 SOLD, i.e. the `demo-inventory.sh` state (measured, counts only).
- Linux CI, or any browser other than headless Chromium of the project config: the spec ran only here, against the Task 6 images.
- The 1027 ms first-sample outlier has one observation.

## Task 11

`scripts/verify-phase5a.sh`, 2026-12-27, branch `feat/phase5a-realtime` on top of `5ebdb98`. One new file (318 lines, mode 100755, LF, no `mvn.cmd` in it: `grep -c` gives 0) and this section. **No Java and no web file changed, so no Maven run and no npm run happened and there are no test counts and no Maven log line to report** (measured: `git status` shows only the script and this ADR). Bookings created on the live stack in this task: **12** (read-only `select count(*) from booking`: 238 before the first full run, 250 after the last mutation run; two scratch probes before the script existed opened 12 streams, and the booking-less development copy of the script (the script without its section 4) ran four times, with 11 streams each, two of those runs being the extra mutation runs m11 and m12 below; none of them created a booking, the count was 250 after the last). Split of the 12: two clean runs of the script, 4 of `verify-phase4b.sh` (cases 1, 2, 3 and 5; `verify-phase3.sh` creates none), 6 mutation runs that got past the booking step. State of the newest 12 booking rows afterwards: 9 CANCELLED, 1 CONFIRMED (case 1 of 4b), 2 FAILED (4b cases 2 and 3), none pending (measured).

### Two clean runs back to back (measured)

Run 1 took 36 s by the script clock (wall 35.7 s); run 2 started about 4 s after run 1 ended (inferred from the two `since` stamps, 15:17:37Z and 15:18:17Z) and took 35 s (wall 34.9 s). Both exit 0, 10 PASS lines and the final PASS each. Run 2, verbatim (seat, ms and ids are real values of that run; no token or password is printed anywhere):

```
PASS no token 401, Accept application/xml 406 (code NOT_ACCEPTABLE)
PASS stream cap: the first 10 streams of olivia 200 with ready, number 11 503 STREAM_CAPACITY with Retry-After 5
PASS alice's stream: 200 text/event-stream, first frame ready after 753 ms
PASS frame seats HELD for C:4:16 arrived 233 ms after the booking answer (polled every 0.2 s: an upper bound), frame number 2
PASS frame seats AVAILABLE reason RELEASED for C:4:16 arrived 688 ms after the cancel answer, frame number 3 after HELD 2; booking <id> CANCELLED, seat AVAILABLE in the snapshot
PASS frame ping number 4 arrived 14897 ms after the last seats frame (heartbeat 15 s)
PASS no background process left: 11 curl streams killed by pid, kill -0 finds none, no running job
PASS olivia's 10 streams left the server 7 s after the last check (log 'stream closed'), so the script can run again at once
PASS no token, eyJ or Bearer in 3919 bytes of stream output, in 22 realtime log lines (11 opened) and in the gateway log since 2026-12-27T15:18:17Z
PASS the longest line of the realtime container log is 255 characters (limit 2000)
PASS phase 5a realtime (10 checks, 1 booking created and cancelled, 35s)
```

Run 1, verbatim (same seat C:4:16):

```
PASS no token 401, Accept application/xml 406 (code NOT_ACCEPTABLE)
PASS stream cap: the first 10 streams of olivia 200 with ready, number 11 503 STREAM_CAPACITY with Retry-After 5
PASS alice's stream: 200 text/event-stream, first frame ready after 748 ms
PASS frame seats HELD for C:4:16 arrived 700 ms after the booking answer (polled every 0.2 s: an upper bound), frame number 2
PASS frame seats AVAILABLE reason RELEASED for C:4:16 arrived 235 ms after the cancel answer, frame number 3 after HELD 2; booking <id> CANCELLED, seat AVAILABLE in the snapshot
PASS frame ping number 4 arrived 15264 ms after the last seats frame (heartbeat 15 s)
PASS no background process left: 11 curl streams killed by pid, kill -0 finds none, no running job
PASS olivia's 10 streams left the server 8 s after the last check (log 'stream closed'), so the script can run again at once
PASS no token, eyJ or Bearer in 3919 bytes of stream output, in 22 realtime log lines (11 opened) and in the gateway log since 2026-12-27T15:17:37Z
PASS the longest line of the realtime container log is 255 characters (limit 2000)
PASS phase 5a realtime (10 checks, 1 booking created and cancelled, 36s)
```

Over the 8 runs of the script that reached each check (2 clean, 6 mutation runs; the mutated expectation does not change what arrives): first frame `ready` 395 to 807 ms (n = 8); HELD from the booking answer 233, 291, 646, 673, 680, 695, 700 ms (n = 7; these are not strict upper bounds: the loop sleeps 0.2 s and starts a node process per poll, which makes a figure too large, and the start time is stamped after another node process has parsed the booking id, which makes it a little too small; the error is a few hundred ms at most, small against the 3 s limit); AVAILABLE from the cancel answer 235, 655, 677, 688, 691, 692 ms (n = 6, same caveat, with the cancel answer stamped right after `call`); first `ping` 14 741 to 15 264 ms after the last `seats` frame (n = 5), i.e. the heartbeat timer restarts after every delta, as Task 6 inferred. The container clock read one second behind the host clock in the one comparison I made (`docker exec ... date` 15:11:07Z against the host 15:11:08Z; n = 1), which is why the script takes the `--since` time from the container.

### The other scripts after phase 5a changed the gateway (measured)

- `bash scripts/verify-phase3.sh`: exit 0, `PASS phase 3 api`.
- `bash scripts/verify-phase4b.sh` (`/tmp/tp-4b2/env.sh` sourced): exit 0 in 25.6 s, cases 1 to 5 and `PASS phase 4b booking` (seats C:4:16 to C:4:12; case 1 sold C:4:16 and that booking stays CONFIRMED). No reset was needed before it. Phase 5a did not break either script.
- `bash scripts/demo-inventory.sh` ran once at the end, with no booking pending: the event went from 203 AVAILABLE, 3 HELD, 2 SOLD to 204, 3, 1 (counts of the inventory `seat` table, read only). C:4:16 is AVAILABLE again while the 4b booking that bought it stays CONFIRMED: the mismatch that `docs/runbooks/reset-inventory.md` already describes. No other reset.

### Teeth (measured; the script was `git add`ed first, each mutation is one exact-string edit, the file was restored with `git checkout --`, and `git diff --quiet` plus `git diff --stat` were empty after every restore; after every run the Windows process list held 0 curl processes; every mutated run exited 1 with the FAIL line as its last line. m11 and m12 ran on the booking-less copy of the script, a scratch file outside the repo, because the booking budget was spent)

| # | Mutation | Result (the FAIL line, shortened) | Bookings |
|---|---|---|---|
| m1 | anonymous check expects 402 instead of 401 | `FAIL anonymous GET of the stream through http://localhost:8080 did not answer 401 within 20s (last answer 401: )` after 21 s, 0 checks passed (the text still says 401 because only the condition was mutated) | 0 |
| m2 | `expect 406` becomes `expect 405` | `FAIL GET of the stream with Accept: application/xml answered 406, expected 405` | 0 |
| m3 | the first alice frame must be named `rdy` | `FAIL alice's stream is not 200 with a first frame ready within 3 s (status [200], frames [ready], err [])` after 2 PASS lines | 0 |
| m4 | the script believes the cap is 9 (`STREAM_CAP_PER_USER` default 9: it opens 9 streams and expects 503 on the 10th) | `FAIL stream number 10 of olivia answered 200, expected 503` (the brief's example for this mutation (12 streams, a cap of 5) is hard to read; this is the same idea with a cap that is wrong the other way) | 0 |
| m5 | the HELD frame must have status `HELDX` | `FAIL no frame seats HELD for seat C:4:15 within 3 s of the booking answer (frames [ready,seats])`; the trap cancelled the booking (`INFO cleanup: booking ... is CANCELLED`) | 1 |
| m6 | the AVAILABLE frame must have reason `EXPIRED` | `FAIL no frame seats AVAILABLE with reason RELEASED for seat C:4:15 within 5 s of the cancel answer (frames [ready,seats,seats])` (the text keeps RELEASED, only the condition was mutated); booking CANCELLED | 1 |
| m7 | the heartbeat frame must be named `pong` | `FAIL no frame ping within 20 s of the last seats frame (frames [ready,seats,seats,ping])` after 5 PASS lines | 1 |
| m8 | the leak needle `eyJ` becomes `ready` (present in every stream file) | `FAIL 11 stream output files contain a token, eyJ or Bearer` after 8 PASS lines (the 11 files are alice's and the ten of olivia) | 1 |
| m9 | the final `kill` of the stream pids removed | `FAIL 1 of 11 background curl processes are still alive 5 s after kill, running jobs: 1`; the trap killed it afterwards (0 curl processes) | 1 |
| m10 | the needle `eyJ` becomes `stream opened` (absent from the stream files, present in the realtime log) | `FAIL 11 lines of the realtime log contain a token, eyJ or Bearer` (the file check stays green, so this one shows the log scan has teeth) | 1 |
| m11 | the line limit `-lt 2000` becomes `-lt 200` (the longest line is 255), booking-less copy | `FAIL the longest line of the realtime container log is 255 characters, the limit is 2000 (7 checks passed before)` (the text keeps 2000, only the condition was mutated) | 0 |
| m12 | `SLOT_WAIT_SECONDS=1` (an existing override) instead of 45, booking-less copy | `FAIL only 0 of 10 streams of olivia left the server within 1s (5 checks passed before)`; the trap then waited 1 s only | 0 |

Not shown red by any mutation, so only the PASS evidence stands: the code `STREAM_CAPACITY` and the `Retry-After: 5` of the 11th stream (m4 turned the 503 check red through the status only), the `text/event-stream` Content-Type of alice's stream, the order "AVAILABLE frame after HELD frame", the state CANCELLED and the seat back to `A` in the snapshot, the `RT_OPENED` control that the log window holds at least 11 `stream opened` lines, the exactly-10 count of `stream opened` for olivia's random event id (it is what shows the 11th stream was refused before it opened), the gateway log scan (`GW_HITS`) and the `ERR` trap path (no run hit an unexpected command failure). **The gateway scan was vacuous in the two clean runs:** `docker logs --since/--until` over their two windows gave 0 gateway lines each (measured afterwards; the gateway log holds 39 lines in all, start-up lines, nothing per request at INFO), so only the realtime log and the stream files carry evidence there. The check "first 10 streams are 200 with ready" did go red once for real: the first development run, caused by a bug of mine (an extra `at` argument to `sse_at`, fixed before the first full run). The booking budget was spent: 12 of 12.

### Deviations from the plan and the brief, and decisions where they were silent

1. **Commit subject.** The brief says `test(verify): add verify-phase5a.sh`; the plan says `test(realtime): add verify-phase5a.sh`. The brief was followed.
2. **`test_slow` and a cancel instead of the plan's `test_declined`.** The brief asks for one `test_slow` booking by alice on the last available seat of the snapshot, cancelled through the API (the release frame then comes from the cancel, not from a decline), at most one booking per run. A `test_slow` booking would be charged after 15 s and sell its seat, so the EXIT trap cancels a booking that is not CANCELLED (shown by m5 and m6: both ended CANCELLED).
3. **The over-cap check is always on** (the plan has it only with `CAP_TEST=1` and a lowered cap). It uses olivia (an organizer; any authenticated caller may open a stream, so alice's slots stay free), a random event id per run (realtime accepts any well-formed id, Task 5 item 7, so `event=<id>` in the log identifies exactly these 10 streams), 10 streams that must be 200 with a first frame `ready`, then the 11th: 503, code `STREAM_CAPACITY`, `Retry-After: 5`. The streams are killed by pid at once, so their slots free while the booking steps run. `STREAM_CAP_PER_USER` (default 10) exists so the mutation m4 can be one edit; it is not meant to be changed in normal use.
4. **The heartbeat is checked on alice's stream, from her last `seats` frame, with a 20 s limit** (the plan: within 20 s, from the open). Each delta restarts the 15 s timer (Task 6 item 1), so a stream that carries a hold and a release shows its first ping about 15 s after the release; measured 14 741 to 15 264 ms. The plan's hard curl limit of 25 s would have been too short; the alice stream has 60 s, the olivia streams 40 s, as a safety net against a leaked process (the pids are killed anyway).
5. **The script waits until the 10 olivia streams have left the server** (log lines `stream closed` for the run's random event id, at most 45 s) so a second run finds her slots free. Probe before the script existed (measured): 10 olivia streams opened at 15:07:59.9, killed about 3 s later, logged `stream closed ... reason=CLIENT` at 15:08:29.9 to 15:08:30.07, i.e. 30 s after they opened (two heartbeats) and about 26 s after the kill; two alice probe streams killed about 2 s after they opened closed 30.0 s after they opened. In the 5 runs that reached the check (the two clean runs, m8, m10 and the booking-less development copy) the wait after the last check was 7 to 11 s (8, 7, 8, 7 and 11) because the booking steps and the ping wait overlap it. The one alice stream of a run is **not** waited for: its slot stays taken for about 30 s (one of her 10).
6. **On any failure the trap does the same wait** (after cancelling the booking), then prints the one FAIL line last. So a failed run takes up to 45 s longer than the failing check; the INFO line before it says so. The mutation runs lasted 3 s (m2) to 37 s.
7. **The log checks**: realtime log and gateway log since the container clock's start time (`docker exec <container> date`), both searched for the two tokens, `eyJ` and `Bearer`; the realtime scan has a positive control (at least 11 `stream opened` lines in the window, or an empty window would pass). The gateway log is an addition to the brief. The stream files (headers, bodies and curl errors of the 11 streams) are scanned for the same four needles. Only counts are printed on a hit, never the lines.
8. **Mid-check for background processes** (step 6): every pid (11) is killed, then `kill -0` on each and `jobs -rp` must show nothing within 5 s. In the Git Bash used here `kill` on the pid of a background native curl worked in every run (the probes too), and `jobs -rp` inside `$(...)` showed the running job in m9.
9. **Files.** All temp files live in one `mktemp -d` directory the script enters and removes; curl output uses relative names, node reads frames from stdin (`< file`), so no path is handed to a native program. This follows the path errors Task 6 saw; in my own probe an absolute `/tmp/...` argument to curl was translated and worked, so the precaution may be unnecessary here (guess). Frames are parsed by node (complete frames only; a half frame at the end is ignored).
10. **The plan's step 6** (first delta within 3 s of the booking answer, timestamps printed) is the HELD check; the figure is printed in the PASS line. **Plan step 7** (cap only with `CAP_TEST=1`) is deviation 3. **Total time** under the plan's 90 s: 36 s and 35 s for the two clean runs (measured).
11. **Comments** are Vietnamese, output strings English, as in `verify-phase4b.sh`; the dev password of alice and olivia appears in the script in the same form as in `verify-phase4b.sh` (`token alice <dev password>`), a committed dev value (redacted here in Task 12), and the script never prints it or a token.
12. **`POST /open` of the demo event by olivia** is called once per run, as `verify-phase4b.sh` does (idempotent; no booking).

### Not verified in Task 11

- Linux, CI or any shell but the Git Bash of this machine (the script uses GNU `date +%s%3N`, `jobs -rp`, `docker exec ... date` in the realtime image). The plan does not put this script in CI.
- Behaviour with Keycloak, Docker, the gateway or realtime down or slow (the failure texts for those exist; none was provoked), and the `ERR` trap path.
- The clean run under load: the 3 s, 5 s and 20 s limits held in every run that reached them (HELD at most 700 ms, AVAILABLE at most 692 ms, ping at most 15 264 ms after the last delta), but all 10 ran on an idle stack.
- That a per-run wait of 45 s is always enough: the measured release is exactly two heartbeats (30 s) after the open of a stream that never receives a delta.
- Concurrency with another client of alice's or olivia's account (a Playwright run at the same moment would take slots of the per-user cap).
- Whether an `Accept: application/xml` request that is wrongly accepted would be caught within the 5 s of its `--max-time` (the 406 check was only shown red with a wrong expected number, m2).

## Task 12

Memory gate, docs, final gate, 2026-12-27, branch `feat/phase5a-realtime` on top of `5a7f964` (Tasks 0 to 11 and 8b). One commit for this task. **Status of the memory gate: not met at 1000 streams, met at 800. It failed on the committed Task 6 configuration and on four more attempts (all with 600 to 1000 streams admitted), and passed on two runs of the configuration committed here (a6 and a7, 800 admitted and 200 refused); the margins are 8 to 16 MiB, below the run-to-run noise of about 40 MiB seen on the gateway. The configuration differs from the plan in three places, flagged in the findings below for the controller to confirm or revert.**

**Files of this task.** New: `scripts/sse-connections.mjs`, `docs/architecture/phase-5a-realtime.md`. Changed: `deploy/compose/compose.yaml` (the levers), `docs/runbooks/resource-baseline.md` (new section), `docs/architecture/README.md`, `README.md`, `docs/feature-map/web.md`, this ADR, `services/seat-inventory/.../InventoryReplyPactVerificationTest.java` (one Javadoc sentence), `web/src/pages/BookingPage.test.tsx` (one line, a flaky test, see below; outside the task's list), `graphify-out`. `web/package.json` and the lock file are unchanged (`git diff --stat origin/main -- web/package.json web/package-lock.json` prints nothing, measured).

### The method and its scratch files (measured, all outside the repo)

`/tmp/tp-4b2/gate.sh LABEL OVERRIDE` ran the same steps for every attempt: record restart count and OOMKilled of both containers; `docker compose --env-file .env -f deploy/compose/compose.yaml -f <override> --profile core up -d --no-deps --force-recreate realtime gateway` (no image build); wait 75 s; one `docker stats --no-stream` call over all containers (sample at 0 streams); `node scripts/sse-connections.mjs 100 60` with a sample 30 s after its `holding` line and one 10 s after its end; wait for the server to drop the streams; `node scripts/sse-connections.mjs 1000 60` with samples 30 s into the hold and 10 s after the end; then restart count, OOMKilled, `OutOfMemoryError` and ERROR line counts and the longest line of both container logs. The override file (`/tmp/tp-4b2/realtime-gate*.override.yaml`) raises `REALTIME_MAXSTREAMSPERUSER` to 1000 (and in a1 to a3 also `REALTIME_MAXSTREAMS`); the property names bind in the no-dash form (`REALTIME_MAXSTREAMSPERUSER`), proven by 100 of 100 and 1000 of 1000 connected. `-f` got a Windows path from `cygpath -m` because `MSYS_NO_PATHCONV=1` stops the translation. `scripts/sse-connections.mjs` before the first attempt: 12 streams against the per-user cap of 10 gave `connected=10 failed=2`, statuses `{"200":10,"503":2}`, problem code `STREAM_CAPACITY` twice, exit 1 (it reports failures; measured).

### Attempts (measured; one sample per cell; limit 409.6 MiB = 80% of 512 MiB)

| Attempt | Change for realtime | Change for gateway | What the lever was | Connected of 1000 requested | Verdict |
|---|---|---|---|---|---|
| a1 | HEAD: `-Xmx128m`, cap 1000 (raised for the test) | HEAD: `-Xmx256m` | none: baseline of the committed Task 6 configuration | 686 (314 never answered) | FAIL: realtime out of Java heap at about 690 streams (686 of 1000 connected, 314 never answered, 6 `OutOfMemoryError` lines); gateway 447.8 at 1000 streams |
| a2 | `-Xmx128m` to `-Xmx192m` | unchanged | realtime heap | 1000 | FAIL: realtime 419.5 and 423.5 (over 409.6); gateway over the line from 100 streams on (413.1) |
| a3 | `-XX:SoftMaxHeapSize=160m` added (`-Xmx192m`) | `-XX:SoftMaxHeapSize=128m` added | ZGC soft max heap on both | 1000 | FAIL: realtime unchanged (419.7, 424.0); gateway 433.7 and 436.3 |
| a4 | soft max removed again (no effect in a2 vs a3), `REALTIME_MAXSTREAMS=600` | unchanged (soft max 128m) | realtime cap | 600 + 400 answered 503 STREAM_CAPACITY | FAIL: realtime 417.4 and 419.8 although only 600 streams were admitted; gateway 440.0 and 435.8 |
| a5 | `REALTIME_MAXSTREAMS` back to the default 1000, `-Xmx192m` (a2 flags), plus `-Xlog:gc,gc+heap` on both (diagnostic, see below) | `-Xmx256m` + soft max 128m + `-Xlog:gc,gc+heap` | diagnostic run of the candidate | 1000 | FAIL by 3.0 MiB: realtime 412.6 in the last sample (408.5 in the one before); gateway passes (393.7, 387.2) |
| a6 | `-Xmx176m`, `REALTIME_MAXSTREAMS=800` (override file outside the repo) | `-Xmx176m` + soft max 128m (override file) | experiment: lower heap on both, capacity sized for it | 800 + 200 answered 503 STREAM_CAPACITY | PASS (experiment): realtime max 399.6, gateway max 400.3 |
| a7 | `-Xmx176m`, `REALTIME_MAXSTREAMS=800` (committed `compose.yaml`, per-user cap raised by the override only) | `-Xmx176m` + soft max 128m (committed) | the committed configuration, no `-Xlog` | 800 + 200 answered 503 STREAM_CAPACITY | PASS: realtime max 393.9, gateway max 401.5 |

**realtime, MiB (percent of 512 MiB)**

| Attempt | 0 streams (75 s after recreate) | 100 streams, 30 s into the hold | 1000 requested, 30 s into the hold | 1000 requested, 10 s after the end |
|---|---|---|---|---|
| a1 | 310.7 (60.7%) | 322.4 (63.0%) | 368.6 (72.0%) | 376.6 (73.6%) |
| a2 | 333.4 (65.1%) | 344.7 (67.3%) | 419.5 (81.9%) | 423.5 (82.7%) |
| a3 | 345.6 (67.5%) | 354.4 (69.2%) | 419.7 (82.0%) | 424.0 (82.8%) |
| a4 | 340.7 (66.5%) | 350.2 (68.4%) | 417.4 (81.5%) | 419.8 (82.0%) |
| a5 | 335.7 (65.6%) | 345.8 (67.5%) | 408.5 (79.8%) | 412.6 (80.6%) |
| a6 | 351.6 (68.7%) | 367.0 (71.7%) | 396.4 (77.4%) | 399.6 (78.0%) |
| a7 | 335.3 (65.5%) | 346.5 (67.7%) | 390.7 (76.3%) | 393.9 (76.9%) |

**gateway, MiB (percent of 512 MiB)**

| Attempt | 0 streams (75 s after recreate) | 100 streams, 30 s into the hold | 1000 requested, 30 s into the hold | 1000 requested, 10 s after the end |
|---|---|---|---|---|
| a1 | 357.1 (69.7%) | 403.2 (78.8%) | 447.8 (87.5%) | 446.9 (87.3%) |
| a2 | 367.1 (71.7%) | 413.1 (80.7%) | 439.8 (85.9%) | 454.0 (88.7%) |
| a3 | 293.8 (57.4%) | 331.3 (64.7%) | 433.7 (84.7%) | 436.3 (85.2%) |
| a4 | 301.7 (58.9%) | 348.9 (68.1%) | 440.0 (85.9%) | 435.8 (85.1%) |
| a5 | 282.7 (55.2%) | 332.4 (64.9%) | 393.7 (76.9%) | 387.2 (75.6%) |
| a6 | 299.4 (58.5%) | 337.2 (65.9%) | 400.3 (78.2%) | 394.7 (77.1%) |
| a7 | 289.5 (56.5%) | 355.0 (69.3%) | 388.0 (75.8%) | 401.5 (78.4%) |

**Per-stream cost, (memory at the 1000 sample minus memory at 0 streams) / 1000, measured, single samples** (a1 had 686 streams, a4 600, a6 and a7 800 admitted):

| Attempt | realtime (1000 sample minus 0 sample) / 1000 | gateway (same) |
|---|---|---|
| a1 | 57.9 MiB / 1000 = 59 KiB | 90.7 MiB / 1000 = 93 KiB |
| a2 | 86.1 MiB / 1000 = 88 KiB | 72.7 MiB / 1000 = 74 KiB |
| a3 | 74.1 MiB / 1000 = 76 KiB | 139.9 MiB / 1000 = 143 KiB |
| a4 | 76.7 MiB / 1000 = 79 KiB | 138.3 MiB / 1000 = 142 KiB |
| a5 | 72.8 MiB / 1000 = 75 KiB | 111.0 MiB / 1000 = 114 KiB |
| a6 | 44.8 MiB / 1000 = 46 KiB | 100.9 MiB / 1000 = 103 KiB |
| a7 | 55.4 MiB / 1000 = 57 KiB | 98.5 MiB / 1000 = 101 KiB |

`RestartCount` 0 and `OOMKilled` false for both containers after every attempt. `OutOfMemoryError` lines in the container logs: 6 in the realtime log of a1, 0 everywhere else; ERROR lines 0; longest log line of the realtime container 255 and of the gateway 265 characters in every attempt (also with GC logging on in a5 and a6).

### Findings of the memory gate

1. **Brief error.** The controller note says the gateway needs an explicit `-Xmx256m` as its first lever. `compose.yaml` already had `-Xmx256m -XX:MaxDirectMemorySize=64m` for the gateway at the start of this task (read; Task 6 had seen it in the running container), and the 389.6 MiB of the note was taken with it. a1 is the measurement of that lever (gateway 447.8 MiB at 1000 streams). The next lever of the brief, the ZGC soft max heap, was a3.
2. **The committed Task 6 configuration cannot hold its own default cap.** a1: with `-Xmx128m` realtime threw `java.lang.OutOfMemoryError: Java heap space` at about 690 open streams (686 of 1000 connected, 314 requests never answered). The count of 6 `OutOfMemoryError` lines is in `/tmp/tp-4b2/gate-a1.log` (measured); which threads they came from (the Tomcat acceptor and the fact-consumer threads) is from my reading of that container log during the run, and the log itself was not kept (the next recreate removed the container; read, not re-checkable). The acceptor most likely stopped (inferred: an uncaught error ends a thread) and the consumer thread too; the process was not restarted (restart count 0), so a container health check that only probes readiness would not have seen it at once (not run: the container's health status after the failure was not read). Container memory at that moment read 368.6 to 376.6 MiB, under the line, so the 80% rule alone would not have caught it. **D7's `-Xmx128m` with a cap of 1000 is not a safe pair.**
3. **What the GC log says (a5, `-Xlog:gc,gc+heap`, measured).** realtime: heap capacity 152 MiB at 0 and 100 streams, 192 MiB (= `-Xmx`) at 1000; used after collections 22 to 48 MiB shortly after start and mostly 164 to 168 MiB during the 1000-stream hold (minimum 144; the heap also filled to 192 MiB between collections). So about (166 - 48) MiB / 1000 = 118 KiB of live heap per stream (inferred from two points of one log; no profiler was run; the Tomcat connection buffers, the request and security objects of each stream and its virtual thread are the candidates). gateway: heap capacity 120 MiB at 0 and 100 streams, 168 MiB at 1000; used after collections 110 to 140 MiB at 1000 streams.
4. **Soft max heap (a3, a4, a5).** On the gateway it lowers the 0 and 100 stream figures by 60 to 80 MiB (357.1 / 403.2 and 367.1 / 413.1 without it, 282.7 to 301.7 / 331.3 to 348.9 with it) and does not bound the 1000-stream figure (433.7 in a3, 393.7 in a5, the same flags). On realtime it had no measured effect (a2 against a3: 419.5 and 419.7). It stays on the gateway only.
5. **Noise.** The same gateway flags read 433.7 (a3) and 393.7 (a5) at the 1000 sample; a6 and a7 (same flags, a6 with GC logging and through the override) read 400.3 and 388.0 there, and 337.2 and 355.0 at 100 streams. A pass is a pass of the rule on that run, not a bound.
6. **The cap alone does not lower realtime (a4).** At cap 600 the figure was 417.4 and 419.8, as with 1000 admitted streams at the same heap; the heap grows to its limit during the connection burst, so the figure follows `-Xmx`. Passing needed both a lower heap and a lower cap: live data of about 48 + 800 x 0.118 = 142 MiB (inferred) fits `-Xmx176m`; 1000 streams (about 166 MiB live, measured in a5) does not leave enough room under a heap small enough to meet the line.
7. **Slot drain is two heartbeats (measured, a4 log).** All 100 streams of the 100-stream run logged `stream closed ... reason=CLIENT` within 26 ms of each other, 29.9 s after the clients left (lifetimes of 89 and 90 s). This agrees with Task 5 and 6. The scratch script's "server open=" value (the `open=` of the last log line) is wrong while many threads log at once (95 and 92 during a 100-stream hold, 32 and 1 after the drain wait) and is not used for any conclusion; the stream counts come from the client script (`summary` lines) and the `stream opened` / `stream closed` counts. The `STREAM_CAPACITY-ish 503 lines` figure of a5 to a7 in the scratch logs counts GC log lines that contain the word "capacity", not HTTP answers; ignore it.

8. **Against the Task 0 baseline (measured, single samples).** With no stream, a7: realtime 335.3 MiB and gateway 289.5 MiB, against the Task 0 gateway 279.8 MiB (+9.7 MiB, the heap flag differs) and booking 368.1 MiB; the sum of all ticketpool containers read 3092.1 MiB with realtime running (Task 0: 2711.6 MiB for nine, without realtime), 3167.6 MiB at the 1000 sample and 3184.0 MiB 10 s after it (`gate-a7.log`). After the final recreate from `compose.yaml` alone, 75 s after the start and with no stream (the same point as a7's first sample, same flags), realtime read **359.2 MiB**, 23.9 MiB above a7's 335.3 and more than the 15.7 MiB margin that realtime had at the 1000 sample; the gateway read 292.5 MiB against 289.5. So an idle start of the committed configuration moves by more than the margin from run to run; this does not say the 1000-sample figure would exceed 409.6 (not measured again), only that the margin is not a bound.

### Decisions where the brief or the plan was silent, and deviations

1. **One lever per attempt, read per container.** Both containers failed together, so an attempt may change one setting of each (the JVMs share nothing but the load). a2: realtime heap. a3: soft max on both. a4: realtime soft max removed (no effect) and the cap lowered to 600 (a revert plus one lever on realtime). a5: cap back to the default, no lever (diagnostic run with GC logging, which also served as the measurement of the candidate). a6: realtime heap 176 MiB together with the cap 800 (one coupled capacity lever), gateway heap 176 MiB. a7: the committed file, no logging.
2. **Three differences between the committed configuration and what the plan, ADR 0012 and the brief name; the controller should confirm or revert each (one line each in `compose.yaml`):** (a) realtime `-Xmx176m` instead of D7's `-Xmx128m` (finding 2: 128 does not hold 1000 streams) together with (b) `REALTIME_MAXSTREAMS=800` instead of D7's 1000 (finding 6); the Spring default in `RealtimeProperties` stays 1000 and the per-user cap stays 10; (c) gateway `-Xmx176m` instead of `-Xmx256m`, in addition to `-XX:SoftMaxHeapSize=128m`. The brief lists only `-Xmx256m` and the soft max for the gateway and says to stop and report instead of raising `mem_limit`; lowering `-Xmx` is the first remedy of ADR 0012 D27 and an environment setting, so I applied it after the two listed levers had failed (a3 and a4) or were noisy (a5), measured it once as an experiment (a6) and once as the committed file (a7). `mem_limit` was not changed.
3. **The 1000-stream target of D7 is not met.** One realtime instance admits 800 streams; the 801st gets 503 `STREAM_CAPACITY` and the web polls. Reaching 1000 under the 80% rule needs a smaller per-stream cost (a code change and an image rebuild, which this task may not do) or a higher memory limit (D27: 640 MiB; not allowed without the controller). a6 and a7 had 800 streams admitted and 200 refused, so the gateway never carried 1000 streams in a passing run (it is the cap of the one realtime instance behind it).
4. **Disk.** `df -h /c`: C: 2.8G free at the start of the memory gate (the brief says about 5 GB; Task 6 recorded 5.8G before and 5.1G after its build, Task 5 6.0G), 2.7G after the final recreate (from my notes of that moment), **2.5G** at the end of the web checks (measured, `df -h /c` at 16:38 UTC); 100% used throughout. No image was built, nothing was pruned or freed; the floor of 2.5G that Task 6 quoted was reached at the end.
5. **`scripts/sse-connections.mjs`** (new, 167 lines, no dependency): token by the password grant of `ticketpool-cli` from `SSE_USER` and `SSE_PASSWORD` (or a ready `SSE_TOKEN`), never printed; the script holds no password: the scratch `gate.sh` passes it in the environment, outside the repo; counts a stream as connected only on a 200 and a `ready` frame; failures by status, problem code or network error code; prints a `holding` line when every connection has settled (the anchor of the 30 s sample), a `released` line and one `summary` JSON line; warns when the token has less than the hold plus 30 s left; exit 0 only if every stream connected. The hold is counted from the `holding` line, not from the start of the ramp. Ramp 50 per 100 ms (2.0 to 2.3 s for 1000 in the runs).
6. **Javadoc of `InventoryReplyPactVerificationTest`:** the false sentence ("with a String value pact-jvm does not compare the topic (measured: six cases stayed green when the topic in the pact changed)") now reads that pact-jvm 4.7.7 compares it and that changing the topic in `pacts/booking-seat-inventory.json` turned all six cases red (Task 9). One sentence changed; the class was not run again on its own (the full reactor ran it: seat-inventory 114 tests green).
7. **`docs/feature-map/web.md`** (open since Task 8): the seat status row (live through the stream, polling fallback, 60 s check poll), a new row for the connection status region (first `role="status"`, empty while connecting, the two strings, the 4 s and 3 s rules), the selection row (two status regions on the page), and the verification list (`realtime.spec.ts`, the new vitest files, `phase5a-live.png`).
8. **Docs.** `docs/architecture/phase-5a-realtime.md` is in Vietnamese like its siblings and says on its first lines that the mermaid diagrams (a flowchart, a sequence diagram and a state diagram) were drawn by hand and not rendered (no mermaid-cli; C: is full). README sections keep each part's own language (the new section in English, the Vietnamese summary at the bottom updated).
9. **A flaky phase 4c test found by the final gate, fixed outside the task's file list.** `src/pages/BookingPage.test.tsx` "shows its own screen for a 401 without an alert, and signs the session out with the raw error" failed in 2 of the 4 full `npm test` runs I made before touching it (1 failed, 622 passed) and in 0 of 6 runs of that file alone. Cause (read in `useSessionGuard.ts`): `signOutLocally` is called from a `useEffect`, after the render that shows the headline the test waits for, so under the load of 29 parallel files the assertion `expect(signOutLocally).toHaveBeenCalled()` can run first. A sibling test in the same file (line 554) already waits with `vi.waitFor`. Fix: the same one-line `await vi.waitFor(...)` at line 282. After it: 8 consecutive full runs, 29 files, 623 tests, 0 failed (measured). No product code changed. The test itself has no deterministic mutation (it is a race), so the evidence is the before and after counts.

### Final gate (measured, 2026-12-27)

- **`mvn -B test`, whole reactor** (`/tmp/tp-4b2/bg.sh final test`, background, polled `.done`): BUILD SUCCESS, total time 10:57 min. Tests: **messaging 62, gateway 12, event-catalog 36, seat-inventory 114, payment 97, booking 560, realtime 222** (total 1103, summed by hand; the brief's expected figures were messaging 62, gateway 12, event-catalog 36, seat-inventory 114, payment 97, booking 560, realtime 222: equal). Longest line of the Maven log: **639** characters (limit 100000).
- **Web (`web/`)**: `npm run typecheck`, `npm run lint` exit 0 (run again after the one-line test fix, exit 0); `npm test`: **29 files, 623 tests** (see item 9 for the flake); `npm run test:pact`: **2 files, 12 tests**; `npm run build` exit 0 (139 modules transformed, JS 359.37 kB, CSS 1.48 kB). Longest lines: test 173, pact 161, build 77 characters.
- **Playwright, the full suite once** (`npx playwright test --reporter=list`, after `demo-inventory.sh`): **13 passed in 40.9 s**, no retries, no flaky mark; longest line 564 characters. The realtime latency line of that run (2 samples, ms): hold from the click 400 and 495, from the POST answer 324 and 402; release from the click 629 and 351, from the cancel answer 559 and 277; snapshot GETs in the windows 0 and 0 (the 1700 ms bound held).
- **`scripts/verify-phase5a.sh`** on the committed configuration (after the recreate from `compose.yaml` alone): exit 0, 10 PASS, 36 s: no token 401 and `Accept: application/xml` 406; **10 streams of olivia 200, the 11th 503 `STREAM_CAPACITY` with `Retry-After: 5` (the per-user cap is back to 10)**; alice's stream 200 with `ready` after 471 ms; HELD for C:4:16 298 ms after the booking answer; AVAILABLE with `reason RELEASED` 751 ms after the cancel answer; `ping` 15141 ms after the last `seats` frame; no stray processes; slots freed after 6 s; no token, `eyJ` or `Bearer` in the stream output, the realtime log (21 lines, 11 opened) or the gateway log; longest realtime log line 255.
- **`scripts/verify-phase4b.sh`** (`env.sh` sourced): exit 0, cases 1 to 5 PASS, longest line 168. It sold C:4:16 (that booking stays CONFIRMED); `demo-inventory.sh` ran after it and before the Playwright suite (authorised), so C:4:16 is AVAILABLE again while that booking stays CONFIRMED (the mismatch of `docs/runbooks/reset-inventory.md`).
- **Bundle grep** (`grep -cF` on `web/dist/assets/index-BNVKmESz.js`, 359 379 bytes, the build of the final tree): positive controls present (1 line each): `tp.idem.v1`, `/api/bookings`, `Idempotency-Key`, `SEAT_ALREADY_HELD`, `test_declined`, "Giữ ghế", `/api/realtime/events/`, "Đang cập nhật trực tiếp.", "Mất kết nối trực tiếp", `text/event-stream` (`paymentToken` 2); **0 lines** for the 18 negative strings of 4c (the four sample ids, the dev event id, `createSession`, `testing-library`, `vitest`, `data-testid`, `PENDING_WIRE`, `CONFIRMED_WIRE`, `bookingView`, `04:08:17`, `03:58:16`, `jest-dom`, `vi.fn`, `holdExpiresAt`, `HoldCountdown`) and for the realtime fixtures `goldenFrames`, `frames.fixture`, `streamHarness`, `stream-frames`, `createBackend`, `MutableClock`, `StubTokens`.
- **Pacts.** After the Maven run `git status --porcelain -- pacts` listed four modified files (`booking-payment`, `booking-seat-inventory`, `payment-booking`, `seat-inventory-booking`) and `git diff --exit-code -- pacts` exited 0: the Windows CRLF false positive of earlier tasks; `git checkout -- pacts` cleared it (0 lines afterwards, and still 0 after the web pact run and the Playwright suite). `pacts/realtime-seat-inventory-facts.json` was regenerated by `SeatFactsPactTest` in that run and shows no change.
- **Live-stack bookings of this task: about 11 (inferred, not counted in the database)**: verify-phase5a 1, verify-phase4b 4 (cases 1, 2, 3 and 5 create one each), Playwright about 6 (three in `booking.spec.ts`, two in the latency test, one or none in the polling test); the memory gate created none; budget 25.

### The committed configuration, proven (measured)

After a7 the stack was recreated from `deploy/compose/compose.yaml` alone (`up -d --no-deps --force-recreate realtime gateway`, no override): `docker inspect` shows realtime `JAVA_OPTS=-XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx176m -XX:MaxDirectMemorySize=64m` with `REALTIME_MAXSTREAMS=800` and **no** `REALTIME_MAXSTREAMSPERUSER`; gateway `JAVA_OPTS=-XX:+UseZGC -XX:+UseCompactObjectHeaders -Xmx176m -XX:SoftMaxHeapSize=128m -XX:MaxDirectMemorySize=64m`; both `running`, realtime `healthy`, restarts 0, OOMKilled false. 75 s after that start, no stream: realtime 359.2 MiB (70.16%), gateway 292.5 MiB (57.13%). The per-user cap of 10 is shown by verify-phase5a check 2 above. The other eight ticketpool containers were not touched (the Compose command named only `realtime` and `gateway`); no `ziptrip-*` container was touched; no `down`, `-v`, prune or image build ran.

### The plan's final gate item by item, and the scan of the diff (measured unless marked)

| Plan item (line 318 of the plan) | Result in this task |
|---|---|
| `mvn -B -pl services/realtime,services/gateway,services/seat-inventory -am verify` BUILD SUCCESS with counts | **Not run as written (deviation).** The brief asked for the whole reactor with `mvn -B test` (BUILD SUCCESS, counts above). Whatever the poms bind to `package` or `verify` was not run in this task; I did not read the poms to see what that is (C: has 2.5G free, so no second Maven run) |
| `bash scripts/check-dockerfile-modules.sh` exit 0 | exit 0, no output |
| web typecheck, lint, test, build exit 0 with counts | done, counts above (one flaky test fixed, item 9) |
| `git diff --stat main -- web/package.json web/package-lock.json` empty | empty against `origin/main` (this clone has no local `main`: `fatal: bad revision 'main'`) |
| `git status --porcelain -- pacts` empty after a second test run | After the one Maven run four pact files were listed (CRLF false positive, `git diff --exit-code -- pacts` exit 0); `git checkout -- pacts` cleared them and the list stayed empty after the web pact run and the Playwright suite. **No second Maven run was made** |
| the realtime spec and the old suite green | Playwright 13 of 13 |
| `verify-phase5a.sh` all PASS and `verify-phase4b.sh` still PASS | both exit 0 |
| longest log line under 100000 for every run | Maven 639, web 173 / 161 / 77, Playwright 564, verify-phase5a 209, verify-phase4b 168, check-dockerfile-modules 0 (no output); container logs 255 and 265 |
| `graphify update .` | run before the commit and again before the amend |
| `git diff main \| grep -iE "password\|secret\|token="` shows only test tokens | see the scan below |
| no personal path, e-mail address or UUID-as-key in the diff | see the scan below (UUID-valued `"key"` found) |

**Scan of the diff against `origin/main`** (staged tree, `graphify-out` excluded, 11060 added lines; `grep`, not gitleaks):

- **password, secret, `token=`, `eyJ`, `Bearer`, api key, private key:** every hit read: prose, `SSE_PASSWORD` placeholders and the `password` field of the password grant in the scripts, the test constant `Bearer stub-token-for-the-route-test`, the `alg: none` JWT header used as a bad-token test case, and `?access_token=x` in a negative test. No real token.
- **The dev password of the realm export** (a committed dev value): extracted from the `token alice <value>` call of `verify-phase4b.sh` (the first attempt at this check printed nothing because its pattern missed that form, so it checked nothing); `git grep -cF` at HEAD finds it in 18 files, among them `README.md` (one hit, also on `origin/main`), `scripts/verify-phase5a.sh` and `web/e2e/realtime.spec.ts` (new on this branch, in the same form as `verify-phase4b.sh` and `events.spec.ts` on main) and this ADR (one mention in Task 10, now redacted). It is not in the architecture page, the runbook, the feature map or `scripts/sse-connections.mjs`.
- **E-mail addresses:** one, the address of the commit trailer, in the plan file. **Personal paths** (the Windows and MSYS home-directory prefixes, the login name, the user temp directory): 0 (scanned with those patterns before this line was written).
- **`mvn.cmd`:** 2 lines, both prose (this ADR's Task 10 section and the plan); none in a script.
- **Tracked files over 300 KB:** 3, all in `graphify-out`: `graph.json` 8 743 401 bytes, `.graphify_partition_cache.json` 420 383, `graph.html` 389 144.
- **UUID-valued JSON keys, found and not fixed:** 12 lines of the form `"key": "e0000000-0000-4000-8000-000000000001"` in `pacts/realtime-seat-inventory-facts.json` and 2 in `services/realtime/src/test/resources/contract/stream-frames.txt`. Both files came with earlier tasks (the pact with Task 9, the frames file with Task 2) and Task 12 did not change them; the value is a fixed pattern UUID used as the Kafka message key. The pacts on `origin/main` have the same shape (`booking-payment` 4 lines, `booking-seat-inventory` 6, `payment-booking` 3, `seat-inventory-booking` 3) and `.gitleaksignore` has no entry for any of them (its three entries are a Java and two TypeScript fixtures), so I infer that gitleaks does not flag them. **gitleaks was not run** (not installed here; the workflow has not run on this branch). Changing the pact key would change a contract, so it is the controller's call.

### Not verified in Task 12

- The plan's `mvn -B ... verify` (only `test` ran), a second Maven run for the pacts check, and gitleaks (see the table and the scan above).
- Any stream count above 800 on the committed configuration, a second realtime instance, and any run with seat changes flowing during the hold (the held streams only received heartbeats).
- A third and later samples of the committed configuration: a6 and a7 are two runs of the same flags; the gateway read 337.2 and 355.0 at 100 streams and 400.3 and 388.0 at the 1000 sample, so the margin is not a bound.
- The live heap per stream (118 KiB) comes from two points of one GC log; no heap profile, no Tomcat connector counters, and no run isolating the Tomcat buffers, Spring Security objects or the virtual threads.
- Whether a container health check would notice the realtime failure of a1 (the health status after the failure was not read).
- The ZGC uncommit delay as the reason the gateway keeps its burst heap (inferred from the JDK default of 300 s; not tested).
- Linux CI: the `realtime.yml` workflow and the Trivy image scan have not run on GitHub; the final gate ran on Windows with Docker Desktop only. gitleaks is not installed here (the scan below uses `grep`).
- The diagrams in `docs/architecture/phase-5a-realtime.md` (not rendered) and the Vietnamese wording of the new pages (not reviewed by a native reader).
- `REALTIME_MAXSTREAMS=800` and `-Xmx176m` are not covered by an automated check: nothing fails if someone changes the Compose file back to 1000 streams and 128 MiB of heap (the failure shows only under the load of the memory gate, which is a manual procedure).

## Sửa sau phản biện 5a (Java)

Fix J, 2026-12-28, branch `feat/phase5a-realtime` on top of `94ca79c`. Two adversarial reviewers proved defects in the phase 5a PR; this section is the Java and documentation side of reviewer B (`review-5a-B.md` F1 to F8; reviewer A's two findings are web findings and are not touched here). Not a plan task. One commit per defect, red test first (the reason for each red is quoted), then the fix, then a deliberate mutation of the fix that must turn the named test red (each file was staged first, so `git diff` proves the restore: bytes 0 every time). Labels as elsewhere: **measured** = seen in a command output of this tree.

| Fix | Review finding | Commit | Named test (all on a real port or real Kafka) |
|---|---|---|---|
| J1 | B-F4 HEAD holds a slot | `4651887` | `StreamMethodTest` |
| J2 | B-F5 stalled writer outlives its slot | `fda45dc` | `StalledClientTest`, `IdleStreamTest` |
| J3 | B-F2 log forging in `FactConsumer` | `37e4a5a` | `FactConsumerKafkaTest` (3 new) |
| J4 | B-F3 partitions added after the start | `7783352` | `FactConsumerKafkaTest` (1 new) |
| J5 | B-F6, B-F7, B-F8 | `82e63d4` | documentation only |
| J6 | B-F1 gitleaks | `b66d8e1` | `.gitleaksignore` |

### J1: only GET opens a stream (B-F4)

- **Defect.** The `@GetMapping` also answers HEAD and the handler subscribed before any method check. Tomcat swallows the body of a HEAD answer, so no write ever failed when the client left and the slot stayed until the token's `exp`. The reviewer measured 299 s on the live stack with one HEAD.
- **Red (measured, `StreamMethodTest` before the guard).** `HEAD 1 answered: HTTP/1.1 200 ... Content-Type: text/event-stream;charset=UTF-8 ... open streams in the hub: 1` (expected 405) and `tenHeadRequestsLeaveTheWholePerUserCapFreeAndGetStillStreams`: 503 on the first GET, because the ten HEADs had taken the whole per-user cap. Four tests went red in that run only because my expectation was wrong: I guessed `Allow: GET,HEAD,OPTIONS` for POST, PUT, PATCH and DELETE and the answer is **`Allow: GET`** (measured); I corrected the expectation before the fix, so those four and the OPTIONS test are pins that were green at baseline, not reds.
- **Fix.** The handler takes the `HttpMethod` and, before it parses the id or subscribes, throws `HttpRequestMethodNotSupportedException(method, [GET])`: the advice already turns it into the same 405 problem+json `METHOD_NOT_ALLOWED` with `Allow: GET` as for DELETE. No second mapping: one place decides. The security chain still answers 401 first for a HEAD without a token.
- **Green (measured).** Ten HEAD requests: 405, `Allow: GET`, no `event-stream` content type, 0 slots held 1.5 s after (five heartbeats of 300 ms), `verify(hub, never()).subscribe`, no `stream opened` line; after ten HEADs the two GET streams of the same user (cap 2) open with 200 and `ready`. 7 of 7; the regression set (`ProblemEdgeTest`, `StreamEndpointTest`, `WireEdgeTest`, `StreamAuthTest`, `StreamClosingTest`, `ArchitectureTest`, `StreamMethodTest`) 88 of 88.
- **Teeth (measured).** Guard replaced by `false && ...`: 2 red (`headIsRefused...` and `tenHeadRequests...`).
- **OPTIONS and the other methods.** OPTIONS answers 200 with `Allow: GET,HEAD,OPTIONS`, no event-stream, never subscribes (measured, pinned). So OPTIONS still advertises HEAD (Spring adds it for every GET mapping) while HEAD answers 405: a small inconsistency, listed as a known limit on the architecture page; ADR 0013 said nothing about either method before (grep).

### J2: a client that stops reading loses its thread and connection within 10 s (B-F5)

- **Defect.** The hub frees the slot when the queue overflows, but the drain thread stays in the socket write and so does the connection; the per-user cap bounded slots, not threads or sockets.
- **Mechanism chosen.** Tomcat applies `connectionTimeout` to a blocked socket write: `server.tomcat.connection-timeout: 10s` in `application.yaml`, with `keep-alive-timeout: 60s` set explicitly (otherwise keep-alive inherits the 10 s and the gateway's pooled connections would be cut after 10 s idle; the old effective value was the 60 s default). The write that times out throws an `IOException`, so the drain loop's existing `catch (IOException)` ends the thread and Tomcat closes the connection (the mechanism is inferred from the code; the outcome below is measured). Not used (reasoned, not tried): completing the emitter from the close callback (it runs on the Kafka thread and could block it behind one stalled client; inferred) and interrupting the writer (Tomcat's blocking write loop does not act on an interrupt the way a deadline does; inferred).
- **Baseline (measured, `StalledClientTest` with a 120 s bound and no timeout in the yaml).** Three rounds, per-user cap 2, six raw sockets with a 1 KB receive buffer that are never read, deltas of 100 seats published until the hub reports 0 slots each round: precondition (stream threads still alive 1 s after the last slot was freed) true; threads 0 and connections 0 only **60 227 ms** after the last slot was freed: Tomcat's default 60 s. That fits the reviewer's "still alive 40 s later": the bound was 60 s, not unbounded.
- **Red (measured, bound 20 s, no fix).** `STALLED|rounds=3 clients=6 threads=6 connections=6 afterFreedMs=20250`: `stream threads 20250 ms after the last slot was freed expected: 0L but was: 6L`.
- **Green (measured).** `threads=0 connections=0 afterFreedMs=9996` and `9997` in two runs; after the bound every one of the six client sockets reads to the end (EOF or reset), so the server closed the connections; no ERROR line in the log (`StreamIT` fails any). The contract in the test is **20 s** (10.0 s measured plus margin); stream threads are the `stream-*` virtual threads of a `HotSpotDiagnosticMXBean.dumpThreads` dump, connections are `AbstractProtocol.getConnectionCount()` of the test's own context relative to a baseline taken first, and the test never reads from the stalled sockets before the bound (reading would unblock the writer).
- **Property names (measured).** `theConnectorRunsWithTheTimeoutsOfApplicationYaml`: the connector reports `connectionTimeout` 10 000 ms and `keepAliveTimeout` 60 000 ms, so both Boot 4.2.1 names are right.
- **Idle streams are not cut (measured).** `IdleStreamTest`: `connection-timeout=1s`, `heartbeat=3s`: the stream is silent for three times the timeout, then the ping and the next delta arrive. A pin: it has no mutation that turns it red. The live check below covers the real values.
- **Teeth (measured).** No `connection-timeout` line: 2 red (stalled test `threads=6 connections=6 afterFreedMs=20207`, and the connector test); no `keep-alive-timeout` line: 1 red (connector test: keep-alive inherits 10 000) while the stalled test stays green (10 240 ms).
- **Limits (stated, not hidden).** The timeout is per blocked write, not a total: a reader that frees the buffer a little every few seconds keeps the stream; and for up to 10 s after the hub frees a slot the thread and connection of a stalled client still exist, so instantaneous threads can exceed the per-user cap for that long. `connection-timeout` is also the time Tomcat waits for the request line and headers of a new connection (inferred from the Tomcat connector documentation; not measured here), so it cuts that wait from the 60 s default to 10 s too; the gateway sends the request at once, and a client that opens a socket and sends nothing is dropped after 10 s instead of 60 s. The precondition assert (threads alive 1 s after the last slot is free) is what keeps the test from passing vacuously where a kernel buffers everything.
- **Send buffer pinned in the test (added after the advisor's review of this fix; `test(realtime)` commit after `339f203`).** The first version of `StalledClientTest` relied on the operating system's own socket buffers: about 72 deltas of 10 KB, roughly 700 KB per socket, were enough on this Windows host to block every writer, but a Linux kernel may size a loopback send buffer to several MB (inferred, not run on Linux), take every frame and block no writer, which would turn the precondition red or the 20 s bound red for a reason unrelated to the timeout. The test now has a nested `@TestConfiguration` with a `TomcatConnectorCustomizer` that sets `socket.txBufSize` to 16384 on its own context only; `connection-timeout` still comes from `application.yaml`. Measured here: with 16384 the hub freed both slots of each round after **67** deltas (`published=[67, 67, 67]`), with the same property at 4194304 after **489** (`published=[489, 489, 489]`), so the property is applied by the connector (and the test is still green with the large buffer here, only slower to fill). Green with 16384: 2 of 2, `threads=0 connections=0 afterFreedMs=10242` alone and `9999` in the full run. Mutation repeated with the pinned buffer (`connection-timeout` removed from the yaml): 2 red (`threads=6 connections=6 afterFreedMs=20236`, and the connector test), yaml restored, `git diff` of `src/main` empty (0 bytes). Full module run after the change: BUILD SUCCESS, messaging 62, realtime 236, longest log line 571.

### J3: wire text in log lines goes through `LogText.oneLine` (B-F2)

- **Defect.** `FactConsumer.onRecord` logged `Text.truncate(envelope.type(), 200)`, which cuts but does not flatten, so CR and LF in a forged envelope type printed a forged line.
- **Red (measured).** `aForgedEnvelopeTypeIsLoggedOnOneLineWithoutItsLineBreaks`: the skipped-record line holds LF and CR and `FORGED LINE level=ERROR admin logged in` appears as a line of its own in the Maven log. `aFailureMessageWithLineBreaksIsLoggedOnOneLine` (a close callback that throws a message with line breaks, reaching `describe()`): red the same way. `aMalformedRecordIsLoggedOnOneLineWhateverItsParserMessageHolds` was **green at baseline**: the codec wraps the parser error in `MalformedMessageException("Not a valid envelope")` and the line prints only the cause's class name, so no Jackson message reaches the log on that path (where the reviewer's second newline event came from I did not establish; I did not re-run the probe); it is a pin.
- **Fix.** `LogText.oneLine` for the type and inside `describe()` (the one place every failure line of the consumer comes through); the `Text` import is gone. Control characters and Unicode line breaks become `?`, so the pinned line reads `type SeatsHeld?FORGED LINE level=ERROR admin logged in??more`.
- **Log calls reviewed (14 calls in 6 files of main code).** Only the two above lacked `LogText`. The others print config (the topic), numbers (partition, offset, counters), a parsed UUID, an enum or the `LogText.oneLine` of an exception message (`ProblemAdvice`, `StreamController`, `StreamClosedLog`); the metric tag `type` is only reached for the three known types. Nothing else changed.
- **Teeth (measured).** The type path back to `Text.truncate`: 1 red (`aForged...:253`); `describe()` back to `Text.truncate`: 1 red (`aFailureMessageWithLineBreaks...:317`). `FactConsumerKafkaTest` 12 of 12 (was 9), `ArchitectureTest` 10 of 10.

### J4: a topic that gains partitions closes the streams (B-F3)

- **Defect.** The consumer fixed its partition list at start; a fact on a partition added later was never read and the streams stayed open, against ADR 0012 D3 ("each of those closes the stream"). This is also the "partition growth is not noticed (inferred)" of Task 4's findings: now measured and fixed.
- **Red (measured).** `partitionsAddedAfterTheStartCloseTheStreamsWithRestartAndAreReadAfterTheReposition`: createPartitions 3 to 6, then `ConditionTimeout` after 20 s waiting for the old stream to close. (The package-private constructor with the check interval existed but was unused at that point, so this red is behavioural.)
- **A first version stayed red (measured, the advisor's trap).** `probe.partitionsFor` answers from the consumer's own metadata once it has the topic and never showed the growth; `awaitStart` used the same call and would also have repositioned on the old count. Both now use `probe.listTopics(5 s).get(topic)`, which asks the broker every time (one metadata request per check, for all topics: small here, larger on a big cluster).
- **Fix (+32, -4 lines in `FactConsumer`, under the 40 line limit).** The supervisor's one-second liveness loop also checks, at most every 30 s (a package-private constructor lets the test use 500 ms), that the broker reports the partition count it started with; a different non-zero count is an `IllegalStateException` and takes the usual loss path: `setReady(false)` closes every stream with RESTART and reading begins again from the end of all partitions. A metadata timeout is not a verdict and is asked again at the next check (Kafka's `InterruptException` is not caught, so `stop()` still ends the thread).
- **Green (measured).** The old stream closes with RESTART (log line: `positioning again: IllegalStateException: <topic> has 6 partitions, it had 3 when reading began`); a fact on the new partition 5 and one on partition 4 are delivered; and **2.5 s (five checks) after the reposition the new stream is still open**, which excludes a restart loop. `FactConsumerKafkaTest` 13 of 13 with `KafkaConsumerConfigTest` and `ArchitectureTest`: 24 of 24.
- **Teeth (measured).** Check disabled (`false && ...`): red (ConditionTimeout); `listTopics` replaced by `partitionsFor`: red the same way.
- **Limit.** Facts on a new partition between the growth and the detection (up to 30 s, plus up to 5 s of metadata wait) are not read. The stream is closed with RESTART at detection, so the client re-snapshots: the invariant is "a gap closes the stream", not "no gap". A recreated topic that is longer than the old position is still not noticed (Task 4 finding, guess, not run).

### J5: documentation (B-F6, B-F7, B-F8)

Edited: `docs/architecture/phase-5a-realtime.md` (limits 11 to 15, the 405 sentence, the consumer and cap rows, the diagram edge) and this section. ADR 0012 and the plan are not edited (the plan belongs to the controller; ADR 0012's text stays as the design record, corrected here).

- **(a) `Accept` with `q=0` is not honoured (B-F6, measured by the reviewer on a real port; two of the values again by me through the gateway).** `Accept: text/event-stream;q=0` through the gateway with a valid token: **200 `text/event-stream;charset=UTF-8`** (measured); `text/event-stream;q=abc`: **406** with no body (measured; the reviewer also saw `*/*;q=0`, `text/event-stream, */*;q=0` and `text/*;q=0, application/json` answered 200 and `q=2` answered 406). Spring's `produces` ignores a zero quality. **Correction to ADR 0012 D12** ("406 for an `Accept` the endpoint cannot satisfy before any state change"): true for media types the endpoint cannot produce (six values measured in Task 5), not true when the only acceptable type is excluded by `q=0`, and a malformed `q` gives 406 without the problem body. Known limit, not fixed: the repository's client never sends `q=0`, and the stream that opens is bounded by every other rule.
- **(b) The service port, not the gateway (B-F7).** On `127.0.0.1:18085` (the old image; the same Boot defaults as before this fix, re-measured below on the rebuilt one): `GET /error` with a valid token answers **500** `{"status":999,"error":"None"}`; booking does the same (reviewer); through the gateway `GET /error` answers **404** (measured). A forged `Host: evil.example.test` with a malformed bearer on the service port: 401 with `WWW-Authenticate: Bearer error="invalid_token", ... resource_metadata="http://evil.example.test/.well-known/oauth-protected-resource"` (measured). **Through the gateway** the same forged `Host` gets the gateway's own 401: no token: `WWW-Authenticate: Bearer`; malformed bearer: `Bearer error="invalid_token", error_description=..., error_uri=...` with **no `resource_metadata`**, on the realtime path and on the booking path, and a forged `X-Forwarded-Host` is not reflected either (all measured). The gateway rejects an invalid token itself before forwarding, so a reflected `Host` cannot reach a client through it. What the gateway sends upstream as `Host` I could not measure from outside (a valid request produces no 401 to read): its routes have no filter and no preserve-host setting (read, `services/gateway/src/main/resources/application.yaml`), so it is Spring Cloud Gateway's default, the host of `REALTIME_URI` (inferred). Known limits of the internal port; not fixed.
- **(c) State diagram (B-F8).** `useSeatMap` never sets phase `connecting` after the first outcome (`setPhase` is called with `live`, `rejoining` and `polling` only, read at `web/src/realtime/useSeatMap.ts`); the edge `polling --> connecting` is replaced by `polling --> live`: after a backoff the stream opens while the text stays "polling" until `ready` and a snapshot arrive.

### J6: gitleaks (B-F1, CI)

`.gitleaksignore` keeps its three lines and comments and gets one comment line and the fingerprint `fd3c9d867e52e67fe1619f82a2aea13fb5819919:docs/adr/0012-phase5-design.md:generic-api-key:50`. The line (`git show fd3c9d8:docs/adr/0012-phase5-design.md | sed -n 50p`) is the decision-table row D1: running prose in which a script name follows the word "token"; it is not a secret. gitleaks is not installed here. I rebuilt a reproduction of the default `generic-api-key` rule from the current default config (downloaded as data into the scratch directory; regex, entropy 3.5, the rule's 1446 stopwords and allowlists) and checked it first: it flags line 50 (entropy 3.73) and each of the three existing fingerprints (measured). Over the 494 lines added by the J1 to J6 commits (everything but `graphify-out`) it gives **0 hits**, and 0 again over the 524 lines of the whole fix once the text of this section was complete (the two `.gitleaksignore` lines included). The comment does not quote the flagged sentence, so the ignore file itself does not add a finding.

### Live check (the one authorised controller action; measured, one run)

- **Disk, `df -h /c`:** 6.3G free before, 6.7G after (the lowest value seen while polling every 15 s was 6822 MiB by `df -BM`): the 3 GB stop line was never near. The command was exactly `docker compose --env-file .env -f deploy/compose/compose.yaml --profile core up -d --no-deps --build realtime` (with `/tmp/tp-4b2/env.sh` sourced), about 75 s, exit 0; image `33bb407c21e1` replaced by `b4e49176...`; only `ticketpool-realtime-1` was recreated (the other nine containers kept their uptimes: gateway 2 h, booking 12 h, seat-inventory 15 h, event-catalog and payment 26 h, kafka, keycloak, postgres and redis 29 h).
- **Ten HEAD requests through the gateway with alice's real token** (never printed): ten times `405 Method Not Allowed` with `Allow: GET`; the realtime log since then: `stream opened` 0, `stream closed` 0, so **0 open streams**. The rebuilt service answers the same on its own port: HEAD `405`, `Allow: GET`, `application/problem+json`; DELETE the same; OPTIONS `200`, `Allow: GET,HEAD,OPTIONS`.
- **A GET stream held 45 s through the gateway:** `200`, `text/event-stream;charset=UTF-8`, `Cache-Control: no-store`, `ready` first, then two `ping` frames (the stream was silent for 15 s between frames, longer than the 10 s connection timeout, so the timeout does not cut an idle stream behind the gateway), no `eyJ` or `Bearer` in the output. After curl left, realtime logged `stream closed ... reason=CLIENT seconds=60 sent=0 open=0` (the slot of a client that just disappears is freed after about two heartbeats, as documented).
- **`scripts/verify-phase5a.sh` (authorised):** exit 0, 36 s, one booking created and cancelled, longest output line 209. The ten PASS lines: no token 401 and `Accept: application/xml` 406; stream cap (10 streams 200 with `ready`, the 11th 503 `STREAM_CAPACITY` with `Retry-After: 5`); alice's stream 200 `text/event-stream`, `ready` after 690 ms; `seats` HELD for the booked seat 608 ms after the booking answer; `seats` AVAILABLE `RELEASED` 679 ms after the cancel answer and after the HELD frame; `ping` 14 800 ms after the last `seats` frame; no background process left (11 curl streams killed by pid); olivia's 10 streams left the server 8 s after the last check; no token, `eyJ` or `Bearer` in 3921 bytes of stream output, in 21 realtime log lines (11 opened) and in the gateway log; longest realtime log line 255 (limit 2000). Plus the closing line `PASS phase 5a realtime (10 checks, 1 booking created and cancelled, 36s)`. (The `eyJ` in the output file is the text of that PASS line.) Bookings made on the live stack by this task: 1.
- **`docker stats --no-stream`, one sample, about 15 s after the script ended (script end 18:24:46, sample about 18:25:01):** realtime **376 MiB (73.44 %)**, gateway **259.4 MiB (50.67 %)**, each under the 409.6 MiB (80 %) rule. This is one sample with a few streams recently closed, not a re-run of the Task 12 memory gate (800 streams).
- **Re-measured on the rebuilt image** (J5 b): `GET /error` on the service port still 500 `{"status":999,"error":"None"}`; a forged `Host` on the service port still comes back in `resource_metadata`; through the gateway `Accept: text/event-stream;q=0` 200 and `q=abc` 406 as before. None of J1 to J4 touches those paths, and they are unchanged (measured).
- **Realtime container log after all of the above:** 318 lines, 0 ERROR, 12 WARN, 0 lines with a token or `eyJ`, longest line 255, restart count 0, `OOMKilled` false. The 12 WARN lines are Spring's own `PageNotFound` logger: `Request method 'HEAD' is not supported` 11 times (the ten gateway HEADs and my one direct HEAD) and the same for DELETE once. A side effect of J1 worth knowing: every refused method is one WARN line (fixed text plus the method token, at most one header line long); only a caller with a valid token reaches it, as with DELETE before.

### Counts and logs (measured)

`mvn -B -pl services/realtime -am test` on the final tree: **BUILD SUCCESS, messaging 62, realtime 236** (222 before, plus `StreamMethodTest` 7, `StalledClientTest` 2, `IdleStreamTest` 1 and 4 new in `FactConsumerKafkaTest`, 9 to 13); `ArchitectureTest` 10 of 10. The longest line of that log is **538** characters (limit 100000); of the other Maven logs of this work, 306 to 571. The log of the full run holds 14 ERROR lines (the final run after the send-buffer change again 14); I read all of them in both logs: after replacing times and generated ids, the 14 lines of the run after J2 and of the run after J6 are identical (`diff` empty). They are Kafka producer failures (`LoggingProducerListener` 8, `DegradingDeadLetterRecoverer` 1, `DefaultErrorHandler` 1: the outage and oversized-record tests of the messaging module), two lines of the fact consumer container being stopped by the test that makes it fail (`KafkaMessageListenerContainer`), and the two lines of the forged-message tests (`stream failed` and `ProblemAdvice`, which carry the forged text on one line). That each belongs to a test that provokes it is inferred from the logger and the message text; I did not map each to its test method. The gateway module was not touched and its tests were not run; web files, tests and `package.json` are unchanged. Seven deliberate mutations in all (J1 1, J2 2, J3 2, J4 2): every one turned its named test red and every file was restored (`git diff` bytes 0).

### Not verified in Fix J

- Linux CI: no run. `StalledClientTest` now pins the server send buffer to 16 KB (see above), so it should not depend on how much a kernel buffers by default, but whether Linux honours `socket.txBufSize` the same way and whether the 1 KB receive buffer of the raw clients holds there is inferred, not run (the test would fail on its precondition, not pass vacuously, if it did not).
- A reader that trickles (one frame per few seconds) and so never trips the per-write timeout: reasoned, not run.
- Partition growth on the live broker (the shared Kafka is the controller's; only Testcontainers saw it), and a metadata timeout during the check (the skip path is read, not forced).
- That a client behind the gateway that stops reading is closed after 10 s: the test is against Tomcat directly; the gateway's buffering between the browser and realtime was not exercised with a stalled browser.
- HEAD and OPTIONS on paths other than the stream path (unchanged Spring behaviour; not re-tested); TRACE and other exotic methods.
- gitleaks itself (only the reproduction above), the Linux CI of the new tests, and the Vietnamese wording of the new architecture-page lines (not reviewed by a native reader).
- Reviewer A's two findings (six tabs of one browser starve the origin's connections, which that report calls blocking, and the unreadable-frame repair) are web changes and are not part of this fix.

## Sửa sau phản biện 5a (web)

Fix W, 2026-12-28, branch `feat/phase5a-realtime` on top of `5792c26`. Reviewer A (`review-5a-A.md`) proved two web defects and reported two more things; this is the web side. One commit per fix, each with a named test seen red for the right reason before the change, and a deliberate mutation of the fix that turns that test red again (every mutation was restored; `git diff` empty after each). No Java, no `web/package.json` or lock change (`git diff origin/main --stat -- web/package.json web/package-lock.json` prints nothing, measured), no new string: the two strings of the plan stay the only ones, a hidden tab shows no text.

| Fix | Review finding | Commit | Named test |
|---|---|---|---|
| W1 | A-F1 (blocking): every open tab of one profile holds a stream, so the sixth tab starves the origin's 6 HTTP/1.1 connections | `dc07510` | `useSeatMap.visibility.test.tsx` (15 tests); page test `aTabOpenedInTheBackgroundHoldsNoStreamAndSaysNothingUntilItIsShown`; e2e `eight tabs of one browser profile hold one stream while one of them is visible, and a booking is answered at once` |
| W2 | A-F2: an unreadable frame whose repair snapshot then fails leaves the map stale until the 60 s check | `44b3ca4` | `seatState.test.ts` `describe('seatState: a repair that fails')` (5), `useSeatMap.test.tsx` `describe('useSeatMap: a repair that fails')` (3) |
| W3 | the flaky shipped e2e (test 1 failed once in two full runs) | `9a237dd` | not fixed: cause not established (see below); the connect steps now say what the page did with its stream request |
| W4 | the notice "own seats no longer free" after an accepted booking (not proven by the reviewer) | `75ca7d5` | `theUsersOwnSeatsStayInTheSelectionWithoutANoticeWhileTheBookingPageIsStillLoading` (page) and `stays true once the answer was accepted` (hook) |

### W1: a tab holds a stream only while it is visible

**Mechanism.** `useSeatMap` reads `document.visibilityState` (state `visible`, listener on `visibilitychange`) and passes `open = visible` to `useSeatStream`; the phase shown is derived (`visible ? stored : 'paused'`) so a late `setPhase` of an aborted stream cannot show anything while hidden. Hidden: the loop effect is torn down (the fetch is aborted; the server frees the slot when it notices, see the finding under W3), no text (`mode` is the neutral `connecting`), the poll runs every 60 s (`SLOW_POLL_INTERVAL_MS`, formerly `LIVE_POLL_INTERVAL_MS`; it is also the live interval). Shown: phase `connecting`, one snapshot at once, one new stream. The back-off attempt and the spent token live in a ref (`LoopMemory`, reset only when `eventId` changes) so a hide/show cannot reset the back-off or re-send a token the server already rejected. A snapshot answered after a hide/show cannot make the page live (`session.current = 0` on hide). The listener does not refresh at subscribe (a catch-up call there masked a mutation of the initial state); the initial value comes from `pageIsVisible()`.

**Red first (measured).** The new unit file on the old code: 15 tests, 12 failed, 3 passed (the 3 are guards of behaviour that must hold before and after). The new e2e test on the shipped web code, full suite: 13 existing passed, the new test failed at the first background tab (`toBeEmpty()`: it said "Đang cập nhật trực tiếp.", so it held a stream).

**Teeth (measured, all restored).**

| Mutation | Result |
|---|---|
| gate removed (`true` instead of `visible` for `open`) | 11 unit tests red; page test red; e2e red at the hidden-tab `toBeEmpty()` (no booking spent) |
| no snapshot when the tab is shown | 3 red |
| no `session.current = 0` on hide | 1 red (`aSnapshotThatWasAskedForBeforeTheTabWasHiddenDoesNotMakeItLiveWhenItAnswersAfterTheTabCameBack`) |
| hidden poll every 5 s instead of 60 s | 2 red |
| initial `visible` always true | 3 red (this one stayed green while a catch-up call at subscribe masked it; the call was removed) |
| fresh loop memory on every effect run (attempt and spent token as locals) | 2 red |
| the paused phase says "polling" | 3 red |

**What the e2e measured.** Eight pages of one browser context (one profile): one stream open while one tab is visible (4 tabs opened in the background send no stream request at all), peak 2 concurrent stream requests during a switch, a real booking from the front tab answered in at most 5 s while the other 7 pages are hidden. The server logged 5 `stream opened` lines in that test while the browser's own peak was 2 (each show opens a new stream, the old one is aborted).

**Headless Chromium cannot hide a page (measured).** Every page reported `visible` / `hidden=false` after `bringToFront()`, with focus emulation off, and through CDP. The e2e therefore hides a tab by overriding `document.visibilityState` and `document.hidden` in an init script and dispatching `visibilitychange`. It proves the page logic given the browser's own signal; it does not prove that a real Chrome sends that signal in the way the spec says (inferred from the Page Visibility spec, not run).

### W2: a repair that fails is asked for again

`seatState` marks a request as a `repair` when the state was stale (or another repair is in flight) at `beginSnapshot`; `abandonSnapshot` of the last failing repair sets `stale` again, so the next valid `ping` or `seats` frame triggers another snapshot instead of leaving the error and the old map for 60 s. While the map is stale a `ping` asks for a snapshot and does not clear the error.

**Red first (measured, old code).** 4 failed (2 in `seatState`, 2 in `useSeatMap`); the buffer-overflow variant was first written without a request in flight (nothing was buffered, so it failed for the wrong reason) and was rewritten with `holdSnapshots`; it is red under the first mutation below.

**Teeth (measured, restored).**

| Mutation | Result |
|---|---|
| `stale` is never set again | 4 red |
| a repair does not inherit `repair` from the one in flight | 1 red |
| `stale` set again while another repair is still in flight | 1 red |
| no snapshot on `ping` while stale | 2 red |
| the error is dismissed while the repair is in flight (the `return` dropped) | 1 red |

### W3: the flaky shipped e2e: not reproduced, cause not established

Reviewer A's full runs failed test 1 of `realtime.spec.ts` in one of two: the status element stayed empty and then showed the polling sentence; no `stream opened` line was in the saved realtime log. The reviewer's failing run was `realtime.spec.ts` alone, and its saved log ends two seconds before the test did (so "no line" may only mean the request had not arrived yet; inferred from the file times).

**What the page does (measured by holding the request with a route that never answers).** Status empty, then the polling sentence at 4053 ms: that is `CONNECT_GRACE_MS` (4000) firing with no `ready` and no stream end. A 401, a 503 or a network error would have shown the polling sentence at once (inferred from the hook). So the failing run had a stream request that was pending, never sent (a token that could not be opened, `expired`), or late. Which of the three is not known.

**Runs (measured).** 50 passes of the connect step of that test (22 + 6 + 12 + 10, below) and 1 full suite, 0 failures; the first block is the 22-iteration table (the 20-run table the task asked for), the others are summarised under it. Each run recorded the stream requests the page sent, their status, the time from page load to `live`, and the server's `stream opened` lines.

Block 1: 22 iterations, each `events.spec.ts` followed by the connect step in its own Playwright invocation, 36 s apart, warm Vite (the watcher is the second browser of the test; `open=` is the count printed on the watcher's own `stream opened` line; the column before it counts the `stream opened` lines of the whole iteration, which includes the pages `events.spec.ts` opened for the same user):

| Run | Stream requests sent | Status | Time to live (ms) | `stream opened` lines in the iteration | `open=` on the watcher's line |
|---|---|---|---|---|---|
| P1 | 1 | 200 | 184 | 3 | 10 |
| P2 | 1 | 200 | 148 | 3 | 5 |
| P3 | 1 | 200 | 174 | 3 | 5 |
| P4 | 1 | 200 | 203 | 3 | 5 |
| P5 | 1 | 200 | 164 | 3 | 5 |
| P6 | 1 | 200 | 160 | 3 | 5 |
| P7 | 1 | 200 | 207 | 3 | 5 |
| P8 | 1 | 200 | 157 | 3 | 5 |
| P9 | 1 | 200 | 178 | 4 | 5 |
| P10 | 1 | 200 | 145 | 3 | 5 |
| P11 | 1 | 200 | 153 | 4 | 5 |
| P12 | 1 | 200 | 202 | 3 | 5 |
| P13 | 1 | 200 | 148 | 3 | 5 |
| P14 | 1 | 200 | 162 | 3 | 5 |
| P15 | 1 | 200 | 151 | 3 | 5 |
| P16 | 1 | 200 | 172 | 3 | 5 |
| P17 | 1 | 200 | 154 | 3 | 5 |
| P18 | 1 | 200 | 157 | 4 | 5 |
| P19 | 1 | 200 | 140 | 3 | 5 |
| P20 | 1 | 200 | 178 | 3 | 5 |
| P21 | 1 | 200 | 153 | 4 | 5 |
| P22 | 1 | 200 | 146 | 3 | 5 |

Time to live: min 140, median 158.5, max 207 ms. Server side of the block: 110 `stream opened` lines and 115 `stream closed` lines, every close `reason=CLIENT seconds=30`. P1 shows `open=10`: the per-user cap of 10 was reached and the watcher was still accepted (it is the 10th); no 503 happened in any run.

Other loops, same tracker: 6 runs of a copy of test 1 including its booking (paced 30 s): 6/6 live in 138 to 179 ms, booking POST 71 to 85 ms; 12 runs with Vite stopped so that Playwright cold-started it each time: 12/12 live in 134 to 216 ms; 10 runs under CPU saturation (24 busy node loops on 16 cores for 170 s; 3 iterations ran while loaded, 65 to 70 s each): 10/10 live, slowest 813 ms (L2), 377 ms (L1), the rest 139 to 177 ms; 1 full suite on the shipped code: tests 1 to 13 passed (test 1 in 8.2 s, test 3 in 8.7 s). Hypotheses tried and not reproduced: the per-user slot cap, a cold Vite, CPU starvation, the predecessor spec.

**What changed.** `test(web): record the stream request in the realtime e2e connect steps` (`9a237dd`): `recordStream(page)` counts the page's stream requests, statuses and how each ended; `expectLive(watcher)` replaces the plain `toHaveText` in the connect steps of the first two tests of `realtime.spec.ts`, with the same assertion and the same 10 s timeout, and fails with `{"shown": ..., "stream": {requests, statuses, ended}}`. No assertion or timeout was weakened. The next occurrence will name its cause. Teeth: with the stream loop disabled the connect step fails with `the realtime element did not say live within 10000 ms: {"shown":"Mất kết nối trực tiếp, đang làm mới mỗi 5 giây.","stream":{"requests":0,"statuses":[],"ended":[]}}`.

**A finding on the way (measured).** When no fact flows, a stream whose client has gone is freed by the server after about 30 s, two heartbeat writes: in the 22-run block every closed line says `seconds=30` although the watcher page was gone within a few seconds of its test ending (inferred from the test length). In the full suite, where booking facts make the server write, the streams close 1 to 15 s after open (3 full runs below). The 10 s bound of the Java fix section is for a client that stalls inside a write, not for one that has gone away.

### W4: the notice for the user's own seats

**What is proven.** After an accepted POST the hook cleared its suspension in the same tick as `navigate`; the router applies a navigation as a transition (read in `node_modules/react-router`: the `MemoryRouter` state update runs inside `startTransition`), the clearing update is not one, so the old page commits once more with pruning enabled; the prune effect then removes the user's own seats, which the HELD delta of the booking has already made unavailable, with the notice "không còn trống". A render and effect trace (temporary, removed) showed it: `suspended=true` while the delta arrived, then a render with `suspended=false` and the seats still selected whose effect ran (so it was committed), then a render with the selection empty and the `lost` notice.

**What is not.** With a booking route that is ready at once, the render with the notice is produced (trace) but no notice was observed in the DOM (first test, a `MutationObserver` that read `body.textContent` in its callback: green on the old code, so it proved nothing and was removed; a notice added and removed inside one flush would be missed, so that the transition commits first is inferred, not shown). It is visible deterministically only when the route is slow to be ready (a `lazy` route that has not resolved: the old page stays on screen). The real `BookingPage` route is not lazy, so the reviewer's one occurrence in 5 bookings is a race between the transition's commit and the prune render; that this is the interleaving the reviewer saw is inferred, not reproduced in a browser.

**Fix.** `useCreateBooking` keeps `pruningSuspended` true from an accepted answer until the component is gone (`leaving` state set before `navigate`; `state` stays `idle`, `unresolved` stays cleared). The 4xx path, the rotating key and the unresolved panel are unchanged. One existing assertion changed on purpose: the hook test that ended with `pruningSuspended` false after a successful submit now says the opposite in its own test (`stays true once the answer was accepted`).

**Red first (measured, old code).** Both new tests failed: the hook test at `pruningSuspended` (`expected false to be true`), the page test with the screen showing "Chưa chọn ghế nào. Ghế A:1:1, A:1:2 không còn trống nên đã được bỏ khỏi lựa chọn của bạn.".

**Teeth (measured, restored).** `leaving` dropped from `pruningSuspended`: 2 red; `setLeaving(true)` removed: 2 red; `setLeaving(false)` right after `navigate`: 2 red.

### Gates (measured, final tree, 2026-12-28)

- `npm run typecheck`, `npm run lint` (oxlint, no warning), `npm run build` (139 modules, JS 360.09 kB, CSS 1.48 kB) exit 0. `npm test`: **30 files, 649 tests** (before this fix: 29 files, 623; +15 visibility, +1 page W1, +5 `seatState`, +3 `useSeatMap`, +1 page W4, +1 hook W4). `npm run test:pact`: 2 files, 12 tests.
- The one-off `tsc` over `e2e/support.ts`, `booking.spec.ts`, `events.spec.ts`, `realtime.spec.ts` (the command of the 4c ADR): exit 0, no output.
- Bundle `dist/assets/index-D5l1Bgsj.js` (360090 bytes), `grep -cF`: present (1 line each, 2 for `bookings/` and `paymentToken`): `tp.idem.v1`, `/api/bookings`, `Idempotency-Key`, `SEAT_ALREADY_HELD`, `test_declined`, "Giữ ghế", "Đang cập nhật trực tiếp", `visibilitychange`. Absent (0): `a04a11f9`, `ee6949e5`, `3aedf436`, `5b0f4d1e`, the dev event id, `createSession`, `testing-library`, `vitest`, `data-testid`, `PENDING_WIRE`, `CONFIRMED_WIRE`, `bookingView`, `04:08:17`, `03:58:16`, `jest-dom`, `vi.fn`, `streamHarness`, `createBackend`, `pingFrame`, the test string "trang đặt chỗ". `MutationObserver` returns 1 line: it is Vite's modulepreload polyfill (`link[rel="modulepreload"]` on the same line, read with `grep -o`), not test code.
- Full Playwright suite, `npx playwright test --reporter=list`, three runs in a row on the final spec, each **14 passed, 0 failed**, 1 worker: 46.2 s, 50.4 s, 44.4 s. Per test:

| # | Spec | Test | Run 1 | Run 2 | Run 3 |
|---|---|---|---|---|---|
| 1 | booking | a gateway timeout after the booking was created cannot lead to a se... | 3.7s | 3.0s | 2.9s |
| 2 | booking | a declined card ends in "Đặt chỗ không thành công" and frees the seat | 2.5s | 2.5s | 2.4s |
| 3 | booking | cancelling while waiting for payment ends in "Đã hủy đặt chỗ", surv... | 4.3s | 5.0s | 4.2s |
| 4 | events | anonymous visitor is asked to sign in | 267ms | 231ms | 251ms |
| 5 | events | customer browses events and sees the seat map | 899ms | 767ms | 934ms |
| 6 | events | every seat button is at least 24 px square and has a boundary that ... | 814ms | 933ms | 897ms |
| 7 | events | a 401 from the API ends the session and offers sign-in again | 928ms | 876ms | 805ms |
| 8 | events | signing out returns to the anonymous state | 960ms | 906ms | 732ms |
| 9 | events | seat map shows held, sold and available seats, treating an expired ... | 2.0s | 2.0s | 1.9s |
| 10 | events | an event that is not open for sale says so and shows a neutral map | 817ms | 879ms | 766ms |
| 11 | realtime | a seat held and released in one browser reaches a second browser th... | 8.4s | 8.4s | 9.2s |
| 12 | realtime | the stream request carries the token in a header and nothing in the... | 1.0s | 911ms | 866ms |
| 13 | realtime | when the stream cannot connect the map still follows another browse... | 8.6s | 8.5s | 7.3s |
| 14 | realtime | eight tabs of one browser profile hold one stream while one of them... | 7.4s | 12.6s | 8.2s |

- Longest line (`awk '{ if (length($0) > m) m = length($0) } END { print m }'`): Playwright output 564, 558, 564 characters; the realtime container log of each run's window 216, 216, 216 (35, 37, 35 lines); the gateway container logged no line in the three windows. Stream lines of the three runs: 18 `stream opened` per run, peak `open=7`, closes 1 to 15 s after open, plus one stream per run that closed at exactly 30 s (three in all: the 30 s stream of run 1 closed inside the window of run 2, and the one of run 3 closed after the window of run 3; 17, 19 and 17 `stream closed` lines in the windows).
- Live bookings spent in this fix: 35 of the budget of 40, counted from the booking steps of the specs (14 before the final gate, 7 per full run: 3 in `booking.spec.ts`, 2 in the first realtime test, 1 in the polling test, 1 in the eight-tab test).

### Deviations from the plan (and why)

- The e2e hides tabs by overriding `visibilityState` (headless Chromium cannot hide a page, measured above); `loginAgain` was added to `web/e2e/support.ts` because a second tab of one context finds the Keycloak session cookie and shows no form (the user is in `sessionStorage`, so each tab signs in again by SSO).
- `LIVE_POLL_INTERVAL_MS` became `SLOW_POLL_INTERVAL_MS`: the same 60 s serves a live and a hidden tab.
- The task asked for the test itself and its connect step at least 20 times. The connect step ran 22 times (and 12 + 10 more) as a scratch spec `zz-probe-connect.spec.ts`, and test 1 itself only 6 times as a scratch copy with a tracker, because each run of it spends a booking of the budget of 40. Both scratch specs were deleted before the final tree and never committed.
- W3 is not a fix: no defect was found in the product or the test, and the commit only makes the next failure explain itself.
- W4 uses a separate `leaving` flag instead of changing what `state` reports after success, so the existing tests that pin `state` idle after a 202 stay as they were.

### Remaining limits and not verified

- More than about 5 windows of one profile that are visible at the same time still hold one stream each and can use up the 6 connections of one origin over HTTP/1.1. Not mitigated; a production front that speaks HTTP/2 would not have the limit (inferred, not run; dev uses plain HTTP on `localhost`).
- Switching tabs quickly can reach the per-user cap of 10 streams: an aborted stream is freed after about 30 s when no fact flows (measured above), so a user who flips between tabs more than ten times in that time gets 503 `STREAM_CAPACITY` on the next show and sees the polling sentence until the web retry (back-off 1 to 30 s, inferred from the hook) finds a free slot. Not run in a browser.
- `leaving` is reset by a remount, and the page that owns the hook is keyed by the event id (`<EventScreen key={id}>`), so changing event resets it. If the navigation to the booking is superseded (browser back during the transition), `leaving` stays true and pruning stays off for that page instance until it remounts: inferred from the code, not run.
- Whether a real Chrome sends `visibilitychange` as the spec says (the e2e dispatches it itself).
- The cause of the flaky run of W3 (see above); whether the reviewer's one occurrence of the own-seat notice is the interleaving of the page test (inferred, not reproduced in a browser).
- Linux CI of the new tests; the Vietnamese wording is unchanged (no new string).

## Sửa sau phản biện 5a (vòng ba)

Reviewer C read d2a5f3e with one question: can a user see a wrong seat map without a correcting path, or is there a security hole, after the fixes of the first two reviews. 40-minute box, 7 of 8 live bookings, peak 11 open streams of one user. **Result: ISSUES, low only; no business-logic or security defect was proved.**

**Proved and fixed here**
1. **Doc false (README):** it still called the 6-connections-per-origin limit "a guess that was not tested". Rewritten with the measurement and the remaining limit (about 5 visible windows of one profile). The sentence that the new workflow had not run on GitHub is replaced by the CI result below.
2. **Test gap (found by a mutation in the reviewer's copy):** changing the `catch` of `FactConsumer.partitionCount` from `return 0` to `throw noAnswer` left all 13 tests of `FactConsumerKafkaTest` green. The consequence (a slow broker once makes the supervisor restart the reader and close every stream with RESTART at each 30 s check) was inferred from the code, not run. Fix: `partitionsOf` and `partitionCount` are package-private static (the topic is a parameter) and `FactConsumerPartitionCountTest` (4 tests, a `java.lang.reflect.Proxy` over `Consumer`, no broker) fixes what each answer means: other count, no topic, no answer in time, and any other failure is not hidden. **Teeth (measured):** with `throw noAnswer` the test `saysZeroWhenTheBrokerDoesNotAnswerInTime` is red ("Timeout no answer in PT5S", 1 error in 4); restored, 4 of 4 green; the module run is messaging 62 and realtime 240 (236 + 4 new), BUILD SUCCESS, longest log line 538.

**Proved, documented only**
3. **Published port 18085:** a client that drops keeps its slot 74 to 75 s (10 of 10 streams, log `reason=CLIENT seconds=74/75`); through the gateway the same close took 30 s in 12 of 12. Cause inferred, not shown: Docker's host-to-container port proxy. The port is bound to 127.0.0.1 and the production path is the gateway, so the 30 s of the ADR stands for it. Written into the architecture page.

**Measured, no finding** (reviewer C, all real runs)
- 34 raw request variants on the stream path: HEAD (with or without trailing slash, Accept, HTTP/1.0, Connection: close), TRACE, POST/PUT/DELETE/PATCH, odd method tokens and every method-override header give 405, 404 or 401; the 10 GET-like variants opened a stream and all 10 closed. No way to hold a slot that nobody releases.
- The 10 s connection timeout: an idle stream through the gateway for 75 s got pings at 15, 30, 45, 60 and 75 s; a partial request line was closed at 10.2 s, headers finished at 11 s at 10.3 s, headers finished at 9 s worked, one byte per 8 s was answered 200 after 32 s (the timeout is per read, not total).
- 20 visibility flips in 2.5 s opened 10 streams (8 got 200, 2 got 503); the page said polling, was live again after 35.8 s, and ended on the REST snapshot with 0 mismatches. Hidden for 335 s (longer than the 300 s token): 0 stream requests while hidden, silent renewal worked, a held seat showed as available for at most the 60 s poll (35 s in, available; 65 s in, sold), and on return the page was live after 112 ms with 205 s of token left.
- Two browsers (alice, olivia): hold on the other map at +525 ms, sold at +1131 ms, available 501 ms after a cancel, 0 snapshot requests, equal to the REST snapshot at the end. Two parallel POSTs of alice with different keys: one PAYMENT_PENDING, one FAILED `SEAT_ALREADY_HELD` (text does not blame the user).
- Security: frames carry only `eventId, status, seats, version, reason`; Kafka records add `messageId` and `occurredAt`; no booking id, user id, e-mail or payment data. Anonymous calls get 401 with an empty body (a 1 GB declared body answered in 0.27 s, unread). One user at the cap of 10 does not lock out another (hub reached `open=11`). A 45-minute scan of the realtime, gateway and booking logs found no token, bearer, password, subject id or e-mail; the built bundle (360090 bytes) has no token, dev password or e-mail; the Compose service is non-root, bound to 127.0.0.1, healthy.
- `scripts/verify-phase5a.sh` once: exit 0, 10 PASS.

**CI (measured, PR 7, commit c7667c0):** all eight workflows green on Linux: web, secrets (gitleaks), gateway, event-catalog, payment, booking, seat-inventory and realtime (tests, `check-dockerfile-modules.sh`, Docker build, Trivy image scan). The ignore fingerprint of the ADR 0012 prose line works with the real gitleaks.

**Not proven**
- Real Chrome with throttled timers and real tab hiding (the test overrides `visibilityState`, as `realtime.spec.ts` does).
- The return after a server RESTART or NOT_READY (needs a realtime restart; the 503 capacity path uses the same branch, inferred).
- A stalled reader behind the gateway; two different customers on one seat (the realm has one customer; olivia is an organizer and gets 403 on `POST /api/bookings`); the 800 total cap; the shipped Playwright suite on CI.

## Not verified

- The polling baseline is three samples and every column of it is phase-locked to the poll ticks (see above): it shows the order of magnitude and the worst case, not a median or a distribution.
- Memory figures are single samples of `docker stats`.
- The memory gate of Task 12 passed on two runs of one configuration with margins of 8 to 16 MiB, which is less than the 40 MiB run-to-run difference seen on the gateway; and the plan's 1000 streams per instance is not met (800). See Task 12.
- Until PR 7 no Linux CI, Trivy or gitleaks run had happened in this work (Windows with Docker Desktop only; the secret scan of Task 12 was a `grep`). PR 7 then ran all eight workflows green, including `realtime.yml` (tests, Docker build, Trivy) and `secrets`; the Linux behaviour of `StalledClientTest` is therefore measured, and the four lines below this one stay as they were.
- The mermaid diagrams of `docs/architecture/phase-5a-realtime.md` were drawn by hand and never rendered.
