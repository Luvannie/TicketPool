# ADR 0003: Phase 2 deviations from the plan

## Task 3: surefire JVM timezone

The host JVM default timezone is `Asia/Saigon`. The `postgres:17` Testcontainers image rejects it at connect time
(`FATAL: invalid value for parameter "TimeZone": "Asia/Saigon"`), so every Spring context failed to start.
Fix: `<argLine>-Duser.timezone=UTC</argLine>` property in the root pom.xml (applies to every service; moved up from services/event-catalog/pom.xml).
Production containers already run in UTC.

## Task 4: compiler -parameters

The parent pom does not use spring-boot-starter-parent, so javac does not emit parameter names and
`@PathVariable UUID id` / `@RequestParam int page` fail with 500 ("parameter name information not available").
Fix: `<maven.compiler.parameters>true</maven.compiler.parameters>` property in the root pom.xml (moved up from services/event-catalog/pom.xml).

## Task 4: FACTOR_BEARER authority

Spring Security 7 adds `FACTOR_BEARER` (FactorGrantedAuthority) to bearer-authenticated JWT authentications. The plan's
`RealmRoleConverterTest` asserted the full authority set; it now filters to `ROLE_*` authorities (the converter itself is as in the plan).

## Checked "unverified" items (no change needed)

- `org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc` (spring-boot-starter-webmvc-test 4.2.1) compiled and worked as in the plan.
- Boot 4.2.1 / Testcontainers 2.0.5 imports used by the Task 3 tests (`org.testcontainers.postgresql.PostgreSQLContainer`,
  `org.springframework.boot.testcontainers.service.connection.ServiceConnection`) compiled as written.

## Task 9: web scaffold

- `npm create vite@latest web -- --template react-ts` (create-vite 9.4.1) pins `typescript ~7.0.2`; the plan table lists 7.1. Installed: typescript 7.0.2, vite 8.4.4, react 19.3.1, react-router 8.5.5, oidc-client-ts 3.5.0, vitest 5.1.2, @playwright/test 1.66.1, @pact-foundation/pact 17.1.5, jsdom 31.3.0, @testing-library/jest-dom 8.0.0.
- `tsc -b --noEmit` is accepted by the template tsconfig (solution-style tsconfig.json with tsconfig.app.json / tsconfig.node.json), so the plan's `typecheck` script is used unchanged.
- The template's `lint` and `preview` scripts (oxlint) were dropped, as the plan replaces the whole "scripts" block. App.tsx is a one-line placeholder until Task 13.
- Template assets (App.css, src/assets/, public/vite.svg) removed; public/favicon.svg and icons.svg kept (index.html still references favicon.svg).

## Task 10: testing-library cleanup

The plan's vitest config has no `globals: true`, so @testing-library/react does not auto-register its `afterEach(cleanup)`;
the second SeatMap test then found two "Khu B" regions (rendered DOM from the first test). Fix: `afterEach(cleanup)` in web/src/test/setup.ts.

## Task 12: ApiError without parameter properties

The Vite 8 template enables `erasableSyntaxOnly`, which rejects constructor parameter properties (`readonly status: number` in the constructor,
TS1294). ApiError declares `status` and `body` as fields and assigns them in the constructor; behaviour is identical.

## Task 15: workflow branch filter

The plan lists `branches: [main, master]`; its own note says to align with gateway.yml, which uses `[main]`. Both new workflows initially used `[main]`.

## Task 17: event-catalog heap cap

The plan's compose gave event-catalog `-Xmx256m` with a 512 MiB limit; it used 96.5% of the limit (measured, see docs/runbooks/resource-baseline.md). Heap cap lowered to `-Xmx128m` (73% peak).

## Workflow branch filter: master

The repo's real default branch is `master` (there is no `main`). gateway.yml, event-catalog.yml and web.yml now trigger push on `branches: [main, master]` (secrets.yml already did). actionlint (Docker) exits 0.
`git diff --exit-code -- ../pacts` is kept: running `npm run test:pact` twice leaves the pact file byte-identical (md5 unchanged), so it is deterministic.

## Task 16: Pact

- web/tsconfig.app.json gets `"node"` in `types` so `npm run typecheck` (CI step) accepts `node:path` and `import.meta.dirname` in the pact test; the plan did not cover it.
- Pact JS 17.1.5 `PactV4` API (`addInteraction().given().uponReceiving().withRequest(method, path, cb).willRespondWith(status, cb).executeTest`) works as written.
- Pact JVM 4.7.7 (`au.com.dius.pact.provider:junit5`) runs on Boot 4.2.1 / Java 25 with the plan's `PactVerificationTest` unchanged (JVM prints a dynamic-agent-loading warning only).
- Consumer change: the 404 interaction declares `Content-Type: application/problem+json`. Provider returns Spring `ProblemDetail` as `application/problem+json`, while `jsonBody` alone makes the pact expect `application/json`, and verification failed on the header and body content type.

## Review fixes

### Pact check in web.yml

`git diff --exit-code -- ../pacts` ignores untracked files, so a new pact file passed CI. Replaced by `git status --porcelain -- ../pacts` and failing on any output (checked locally: an extra `pacts/stray.json` made the step exit 1, removing it made it exit 0).

### Lint (oxlint)

`web/.oxlintrc.json` existed with no script; `npm run lint` (oxlint) now runs in web.yml. All four warnings were real, none suppressed:
- `only-export-components` in SeatMap.tsx and AuthContext.tsx: `seatKey` moved to `components/seatKey.ts`; the context and `useAuth` moved to `auth/useAuth.ts`.
- `set-state-in-effect` and `exhaustive-deps` in useAsync.ts: the hook is now `useAsync(load)` with a stable `load` (callers wrap it in `useCallback`), the effect only sets state asynchronously, and a result belonging to an older `load` is shown as loading. The `eslint-disable` comment and the `deps` array are gone.

### Other review fixes (no deviation from the plan)

- `GET /api/events?page=` is capped at 10000 (`@Max`): Spring Data throws above Integer.MAX_VALUE offset and that surfaced as 500. Tests cover 999999999 and 2147483647 (500 before the fix, 400 after).
- JwtRoleWiringTest sends real Bearer headers through a fake `JwtDecoder`; it fails when SecurityConfig uses `o.jwt(j -> {})` (measured: organizer POST got 403).
- 401 from the API calls `signOutLocally()` (`removeUser` plus `user = null`); Playwright test fails without the guard (measured).

## Hoãn có chủ ý sau review

- Kiểm audience/azp của JWT: làm khi có client credentials cho service, giai đoạn 4.
- Healthcheck cho event-catalog: image JRE không có curl; xử lý cùng probe ở giai đoạn 7 (Helm).
- Phân trang trên UI: chỉ có trang 0, tới khi có hơn 20 sự kiện.
- Thông báo 404 "No static resource" và dấu / cuối đường dẫn (nit).
- verify-phase2.sh không chạy lại được: đã có runbook reset (docs/runbooks/reset-catalog.md).
- Nghi ngờ nhấp nháy khi silent renew và đua trong useAsync: chưa chứng minh.
