# ADR 0005: Phase 3 deviations from the plan

## Task 2: hold

### Rendered hold statement (evidence for the CTE FOR UPDATE form)

The jOOQ syntax in the plan (`WITH picked AS (... ORDER BY ... FOR UPDATE) UPDATE seat ... FROM picked`, `DSL.case_`, `make_interval` via plain SQL) compiled unchanged. Rendered by jOOQ for two seats (inlined):

```sql
with "picked" as (
  select "seat"."section_code", "seat"."row_label", "seat"."seat_number" from "seat"
  where ("seat"."event_id" = cast('...' as uuid)
    and ("seat"."section_code", "seat"."row_label", "seat"."seat_number") in (('A', '1', 1), ('A', '1', 2))
    and ("seat"."status" = 'AVAILABLE'
      or ("seat"."status" = 'HELD' and "seat"."hold_expires_at" <= cast(current_timestamp as timestamp with time zone))))
  order by "seat"."section_code", "seat"."row_label", "seat"."seat_number" for update)
update "seat" set "status" = 'HELD', "hold_id" = cast('...' as uuid),
  "hold_expires_at" = now() + make_interval(secs => 600), "updated_seq" = nextval('seat_change_seq')
from "picked"
where ("seat"."event_id" = cast('...' as uuid)
  and "seat"."section_code" = "picked"."section_code" and "seat"."row_label" = "picked"."row_label"
  and "seat"."seat_number" = "picked"."seat_number")
```

### SeatRepository.unavailable takes holdId

The plan's `unavailable(eventId, keys)` runs after `hold()` inside the same transaction, so seats the failed hold had just taken (the free ones) were reported as unavailable and `conflictReportsWhichSeatsAreUnavailable` failed (expected [A:1:2], got [A:1:1, A:1:2]). Fix: `unavailable(eventId, keys, holdId)` excludes rows with `hold_id = holdId`. The transaction still rolls back, so nothing stays held.

## Task 5: concurrency tests

No deviation: HoldConcurrencyTest is the plan's code unchanged (5 tests, all green, three consecutive runs).

### Teeth evidence

- Naive read-then-write `SeatRepository.hold` (the plan's snippet, temporary): 4 of 5 tests fail. `exactlyOneOfManyConcurrentRequestsWinsTheSameSeat`: expected 1 winner, was 32. `loserOfAnOverlapDoesNotKeepItsNonOverlappingSeats`: expected size 1, was 2. `overlappingGroupsRequestedInOppositeOrderNeverDeadlock`: expected size 5, was 4. `randomMix...`: ExecutionException (HoldExpiredException from confirm, because a seat was taken twice). Reverted; green again.
- `ORDER BY` removed from the hold CTE (temporary): the two overlapping-group tests still pass in 3 of 3 runs. This was NOT reproduced as a failure, so the test does not demonstrate teeth for lock ordering. Probable causes: `HoldService.hold` maps `DeadlockLoserDataAccessException` to `SeatAlreadyHeldException` (a deadlock victim looks like a clean loser, so `assertNoUnexpectedErrors` cannot see it), and `SELECT ... FOR UPDATE` on a primary-key range tends to lock in index order even without an explicit `ORDER BY`. The `ORDER BY` stays as defence in depth; its necessity is unproven by tests.

## Task 6: open sale, CatalogClient, Pact

No code deviation: every snippet in the plan (OpenSaleService, RestCatalogClient with the Boot 4 RestClient builder and JdkClientHttpRequestFactory, ClientConfigAccess, Pact JVM 4.7.7 consumer DSL with PactSpecVersion.V4) compiled and passed unchanged. The only addition is the plan-mandated test `rejectsLayoutWithSeparatorBeforeCreatingAnySeat`.

- Risk "jOOQ batch insert idempotency": `SeatRepository.insertAll` (Task 2) runs one `INSERT ... ON CONFLICT DO NOTHING` per seat inside the open-sale transaction instead of a jOOQ batch, so the returned count is exact (0 on re-open) and re-opening or racing opens converge. Covered by `openingTwiceIsIdempotent`. Not changed.
- Pact file: `pacts/seat-inventory-event-catalog.json` is written to the repo root through `pact.rootDir=../../pacts` (surefire property, no ADR-worthy change). Re-running the consumer test twice leaves its md5 unchanged (e8b1947a4ca46d78ef04a34c5e8129cd).
- Provider verification: `PactVerificationTest` (@PactFolder) picked the new pact up with no new provider states; 6 interactions pass (4 existing + 2 new).
- Teeth evidence: temporarily renaming `RowLayout.seatCount` in event-catalog made both layout interactions fail (seat-inventory: "Actual map is missing the following keys: seatCount"; ticketpool-web: matching body FAILED). Reverted.

## Task 7: web layer, security, ArchUnit

No code deviation: SecurityConfig, InventoryController, ProblemAdvice and the three test classes are the plan's code unchanged. Reconciliation with Task 6: `FakeCatalogClient` already had `layouts` and `lastToken`, and `CatalogUnavailableException` / `CatalogEventNotFoundException` (code EVENT_NOT_FOUND) exist in `app`; only the `failure` field was added, as the plan says. Red run first: 12 of 15 new tests failed (404 instead of 200/403/400, 403 instead of 401); the ArchUnit web rule failed on an empty `should` until `web` existed.

### Teeth evidence

- `web/InventoryController` given a `SeatRepository` field (an import alone is not in bytecode, so a field is needed): `ArchitectureTest.webUsesAppNotPersistence` FAILED ("was violated (1 times)"). Reverted.
- `SecurityConfig` using a default `JwtAuthenticationConverter` instead of `realmRoleConverter()`: `JwtRoleWiringTest.keycloakOrganizerTokenCanOpenSales` FAILED (expected 200, was 403). Reverted.
- The wiring tests assert HTTP status only, so Spring Security 7's extra FACTOR_BEARER authority does not affect them.

## Task 8: image, compose, gateway route, verify

No deviation: Dockerfile, compose service, gateway route and verify-phase3.sh are the plan's text. The route prefix matches the existing config (`spring.cloud.gateway.server.webflux.routes`).

- jOOQ codegen with DDLDatabase inside the maven build container (no DB, no Docker daemon): worked, `mvn package -DskipTests` step took 44 s, image built.
- Measured with `docker stats --no-stream` about 60 s after `up -d` (core profile): seat-inventory 343.2 MiB / 512 MiB (67%); event-catalog 367.9 MiB; gateway 381.7 MiB. Single sample, taken while JVMs were still warming up.
- verify-phase1, verify-phase3 (run twice, idempotent) and verify-phase2 all PASS through :8080; GET /api/events/{id}/layout with an alice token returns 200 next to the new /api/inventory route.

## Task 9: UI seat status and polling

- `usePolling`: `loadRef.current = load` moved from the render body into an effect without deps (the plan's own fallback for the lint rule); oxlint is clean either way.
- EventDetailPage was prose in the plan. Design: polling runs in parallel with the existing layout load. 404 is read as "not open" only when the body code is `EVENT_NOT_OPEN` and no snapshot has been received; any other 404, or a 404 after data arrived, shows "Không cập nhật được trạng thái ghế.". A 401 from the poll is fed to `useSessionGuard` through a synthetic error state. A "<N> ghế trống" line is added next to the kept "<N> ghế" line. The failure notice is `role="status"`, not `alert`, because it is transient and the map stays usable.
- Extra tests beyond the plan: `EventDetailPage.test.tsx` (6 tests: colours + both lines, refresh on poll, 404 EVENT_NOT_OPEN, 401 drops session, failed refresh keeps map, first-poll failure keeps neutral map).
- Browser evidence: no UI or API path creates holds yet (hold endpoints are not in this phase's plan so far), so 3 HELD and 4 SOLD seats (event e0000000-...-0001, section A row 1, seats 3-9) were set by SQL in the inventory DB for the screenshot, then reset to AVAILABLE. A throwaway Playwright spec took the screenshot and was deleted; the existing 4 e2e tests pass.

## Tasks 10-11: demo fixture, e2e, CI

- Pinned action SHAs in the plan match the existing workflows (checkout, setup-java, trivy-action); no change.
- Before e2e the catalog DB (phase 2 verify had added an event) and the inventory DB were reset per the runbooks. The seed title in the second new test ("Kịch Romeo và Juliet") matches the seed, no selector fix needed.
- e2e: 6 passed on two consecutive runs (demo-inventory.sh is re-runnable). docs/evidence/phase3-seat-status.png from Task 9 is kept; no new screenshot taken.
- actionlint (rhysd/actionlint:latest via Docker) exit 0. The workflow has not run on GitHub: unverified.

## Task 12: close-out

No code deviation. Full verification on 2026-12-20 (JDK 25, all measured): `mvn -B test` BUILD SUCCESS with gateway 4, event-catalog 36, seat-inventory 50 tests, 0 failures. Web: typecheck, lint, vitest (8 files, 27 tests), test:pact (4 tests), build all exit 0. verify-phase1, verify-phase2 (fresh catalog) and verify-phase3 PASS; e2e 6 passed after both DB resets.

- The lock ordering in `SeatRepository.hold` (`ORDER BY` before `FOR UPDATE`) is still NOT proven by the tests: see Task 5, removing it did not fail any test. Keep it as defence in depth; do not cite the concurrency suite as evidence that it is required.
- seat-inventory peaked at 71.9% of its 512 MiB limit after 300 snapshot reads (measured, one sample), under the 80% target; no heap or limit change. Numbers are in docs/runbooks/resource-baseline.md.
- The GitHub workflow for seat-inventory has still never run on GitHub.

## Adversarial review fixes (post phase 3)

Fixed, each with a failing test first (red run: 5 new tests failed for the stated reason, then green; seat-inventory 50 -> 56 tests):

1. `SeatKey.parse` accepted `+1` and `01`, so `["A:1:1","A:1:01"]` passed duplicate detection and failed later as a misleading 409. Now only canonical decimal (`[1-9][0-9]*`) is accepted; everything else is INVALID_SEAT_REQUEST (400) and no hold row is written.
2. Replay of an existing holdId returned success even when the hold was RELEASED or past `expires_at` (seats not held; a later confirm threw HOLD_EXPIRED). Decision, also written into ADR 0004 section 3: a replay with the same event and seats returns the original hold only while it is ACTIVE and unexpired (Postgres `now()`), or CONFIRMED (as-is); RELEASED or expired throws HOLD_EXPIRED (409). No existing test asserted the old behaviour for dead holds (the retry and concurrency tests replay ACTIVE holds), so none was changed or weakened. New tests: released, expired, confirmed replay.
3. The 502 body leaked the catalog URL and socket error. ProblemAdvice now always answers "Catalog is unavailable" for CATALOG_UNAVAILABLE and logs the original message; RestCatalogClient logs the exception and no longer puts it in the exception message. A MockMvc test asserts the body does not contain the host.
4. Malformed catalog layouts (null layout, sections, section, code, rows, row, label; seatCount < 0) caused NPE (500) or silently created 0 seats. OpenSaleService validates before any write and throws CatalogUnavailableException (502, generic message; reason logged). The check is in OpenSaleService, not RestCatalogClient, so it covers every CatalogClient implementation. The layout contract and the pact file are unchanged.
5. Web `usePolling` had two defects: a slow old response overwrote a newer one, and it did not restart when the event id changed (old event seats drawn over the new layout). It now takes a `key` (EventDetailPage passes the event id): a key change resets data and loads at once, and responses from an older key are never applied. Each request gets a sequence number and a response older than one already applied is dropped (rather than only accepting the very latest, so a request slower than the interval cannot starve the UI). A changing `load` identity (token refresh) still does not restart polling. 5 new tests (4 hook, 1 page); web 27 -> 32 tests.

### Known, deferred (not fixed here)

- Confirm checks expiry against transaction start (`current_timestamp`), so waiting on the hold-row lock can extend validity by the wait time. Switching to `statement_timestamp()`/`clock_timestamp()` is not trivial: hold, confirm and snapshot share `now()` as the single time source (ADR 0004 item 4) and the tests move time by rewriting `expires_at`. Deferred; revisit with the booking saga (phase 4).
- Snapshot `version` does not change when a hold lapses (no row changes). It matters for phase 5 SSE; the fix belongs with the expiry sweeper and outbox in phase 4.
- Re-opening an event merges layout changes into existing seats and may reuse `section_order`. Open-sale is create-only; layout changes after open are unsupported.
- Open-sale issues one INSERT per seat: 20,000 seats took 14.8 s (review measurement). Batch insert deferred; real layouts are far smaller.
- A zero-seat layout opens with 200 but the snapshot then answers EVENT_NOT_OPEN.
- Authenticated customers can GET `/actuator` (links to health only).
