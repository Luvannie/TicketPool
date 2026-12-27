# TicketPool web

React 19, TypeScript, Vite, react-router. The text of the app is Vietnamese; the strings of the booking flow are in `src/booking/text.ts`.

Run it against the Compose stack (repo README, "Run it"); the dev server proxies `/api` to the gateway on :8080 and the sign-in client only allows `http://localhost:5173`:

```bash
npm ci
npm run dev        # http://localhost:5173, sign in as alice / alice-dev (customer) or olivia / olivia-dev (organizer)
```

| Command | What it checks |
|---|---|
| `npm run typecheck` | `tsc -b --noEmit` over `src` (it does not cover `e2e/`) |
| `npm run lint` | oxlint |
| `npm test` | vitest + Testing Library, jsdom, no network |
| `npm run test:pact` | Pact consumer tests; writes `../pacts/ticketpool-web-event-catalog.json` and `../pacts/ticketpool-web-booking-rest.json` (CI fails if they change) |
| `npm run build` | `tsc -b` then `vite build` |
| `npm run e2e` | Playwright, chromium, one worker, against the real stack |

`npm run e2e` needs the Compose stack up, `bash` and `docker compose` on the PATH and `.env` in the repo root, because it runs `../scripts/demo-inventory.sh`. A full run sells one seat of the dev event and resets that event's seats ([runbook](../docs/runbooks/reset-inventory.md)). It is not run in CI. To refresh the three screenshots in `../docs/evidence/`, set `E2E_SCREENSHOTS=1`.

The booking flow is described in [docs/architecture/phase-4c-ui.md](../docs/architecture/phase-4c-ui.md).
