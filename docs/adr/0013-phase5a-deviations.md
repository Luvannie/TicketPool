# ADR 0013 – Phase 5a deviations and measured results

Status: in progress, started 2026-12-27 on branch `feat/phase5a-realtime` from HEAD `fd3c9d8`. One section per task of `docs/superpowers/plans/2026-12-27-phase5a-realtime.md`. Each section records what the implementer saw in this tree, where it differs from the plan, and why. Companion of ADR 0012 (design).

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

### Teeth (measured; each file restored, `git diff -- <file>` empty afterwards)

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

(not started)

## Task 4

(not started)

## Task 5

(not started)

## Task 6

(not started)

## Task 7

(not started)

## Task 8

(not started)

## Task 9

(not started)

## Task 10

(not started)

## Task 11

(not started)

## Task 12

(not started)

## Not verified

- The polling baseline is three samples and every column of it is phase-locked to the poll ticks (see above): it shows the order of magnitude and the worst case, not a median or a distribution.
- Memory figures are single samples of `docker stats`.
