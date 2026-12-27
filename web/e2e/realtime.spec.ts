import { statSync } from 'node:fs';
import { resolve } from 'node:path';
import { expect, test, type Browser, type BrowserContext, type Page, type Request } from '@playwright/test';
import { cancelText, panelText, paymentModeLabels, stateText } from '../src/booking/text';
import { realtimeText } from '../src/realtime/text';
import { loginAgain, loginAs } from './support';

const CONCERT = 'Hòa nhạc Mùa Xuân';
const SNAPSHOT_URL = /\/api\/inventory\/events\/[^/]+\/seats(?:\?.*)?$/;
const BOOKINGS_PATH = /\/api\/bookings$/;
const CANCEL_PATH = /\/api\/bookings\/[^/]+\/cancel$/;
const STREAM_PATH = /^\/api\/realtime\/events\/[0-9a-f-]{36}\/stream$/;
const LIVE_WITHIN_MS = 1700;
const POLLING_WITHIN_MS = 5000 + 1500;
const SAMPLES = Number(process.env.E2E_LATENCY_SAMPLES ?? 2);
const WATCH_MS = LIVE_WITHIN_MS + 10_000;
const MAX_SNAPSHOT_AGE_MS = 40_000;
const SLOW_POLL_MS = 60_000;
const OUTCOME_TIMEOUT_MS = 30_000;
const LIVE_TIMEOUT_MS = 10_000;
const MAX_IMAGE_BYTES = 200 * 1024;
const HIDDEN_TABS_AT_START = 4;
const TABS_HIDDEN_AFTER_LIVE = 3;
const BOOKING_ANSWER_WITHIN_MS = 5000;

type SeatStatus = 'available' | 'held';
type Watched = Window & { __seatSeen?: Promise<number | null> };

interface StreamRecord {
  requests: number;
  statuses: number[];
  ended: string[];
}

interface Actor {
  context: BrowserContext;
  page: Page;
  pageErrors: Error[];
  stream: StreamRecord;
}

interface Snapshots {
  gets: number;
  lastResponseAt: number;
}

interface Sample {
  seat: string;
  holdFromClick: number;
  holdFromPost: number;
  releaseFromClick: number;
  releaseFromPost: number;
  holdGets: number;
  releaseGets: number;
}

const isSnapshotGet = (method: string, url: string) => method === 'GET' && SNAPSHOT_URL.test(url);
const seatOf = (page: Page, seat: string) => page.locator('[data-seat="' + seat + '"]');
const realtimeStatus = (page: Page) => page.getByRole('status').first();

const isStreamUrl = (url: string) => new URL(url).pathname.startsWith('/api/realtime/');

/** What the page did with its stream request, so a stream that never goes live says why instead of only that it did not. */
function recordStream(page: Page): StreamRecord {
  const record: StreamRecord = { requests: 0, statuses: [], ended: [] };
  page.on('request', (request) => {
    if (isStreamUrl(request.url())) record.requests++;
  });
  page.on('response', (response) => {
    if (isStreamUrl(response.url())) record.statuses.push(response.status());
  });
  page.on('requestfinished', (request) => {
    if (isStreamUrl(request.url())) record.ended.push('finished');
  });
  page.on('requestfailed', (request) => {
    if (isStreamUrl(request.url())) record.ended.push(request.failure()?.errorText ?? 'failed');
  });
  return record;
}

async function expectLive(actor: Actor) {
  try {
    await expect(realtimeStatus(actor.page)).toHaveText(realtimeText.live, { timeout: LIVE_TIMEOUT_MS });
  } catch (error) {
    const shown = await realtimeStatus(actor.page).textContent({ timeout: 1000 }).catch(() => null);
    throw new Error(`the realtime element did not say live within ${LIVE_TIMEOUT_MS} ms: ${JSON.stringify({ shown, stream: actor.stream })}`, {
      cause: error,
    });
  }
}

async function signIn(browser: Browser, streamBlocked: boolean): Promise<Actor> {
  const { baseURL } = test.info().project.use;
  const context = await browser.newContext({ baseURL });
  const page = await context.newPage();
  const pageErrors: Error[] = [];
  page.on('pageerror', (error) => pageErrors.push(error));
  const stream = recordStream(page);
  if (streamBlocked) await page.route('**/api/realtime/**', (route) => route.abort());
  await loginAs(page, 'alice', 'alice-dev');
  return { context, page, pageErrors, stream };
}

async function openConcert(page: Page) {
  await page.getByRole('link', { name: new RegExp(CONCERT) }).click();
  await expect(page.getByRole('heading', { name: CONCERT })).toBeVisible();
  await expect(page.locator('[data-seat]')).toHaveCount(208);
}

function trackSnapshots(page: Page): Snapshots {
  const snapshots: Snapshots = { gets: 0, lastResponseAt: Date.now() };
  page.on('request', (request) => {
    if (isSnapshotGet(request.method(), request.url())) snapshots.gets++;
  });
  page.on('response', (response) => {
    if (isSnapshotGet(response.request().method(), response.url())) snapshots.lastResponseAt = Date.now();
  });
  return snapshots;
}

async function startRightAfterASnapshot(page: Page, snapshots: Snapshots) {
  if (Date.now() - snapshots.lastResponseAt <= MAX_SNAPSHOT_AGE_MS) return;
  await page.waitForResponse((response) => isSnapshotGet(response.request().method(), response.url()), {
    timeout: SLOW_POLL_MS,
  });
}

async function watchSeat(page: Page, seat: string, status: SeatStatus) {
  await page.evaluate(
    ({ target, wanted, timeoutMs }) => {
      (window as Watched).__seatSeen = new Promise<number | null>((resolveSeen) => {
        const current = () => document.querySelector('[data-seat="' + target + '"]')?.getAttribute('data-status');
        const finish = (value: number | null) => {
          observer.disconnect();
          clearTimeout(timer);
          resolveSeen(value);
        };
        const observer = new MutationObserver(() => {
          if (current() === wanted) finish(Date.now());
        });
        const timer = setTimeout(() => finish(null), timeoutMs);
        observer.observe(document.body, { subtree: true, childList: true, attributes: true, attributeFilter: ['data-status'] });
      });
    },
    { target: seat, wanted: status, timeoutMs: WATCH_MS },
  );
  return async () => {
    const seenAt = await page.evaluate(() => (window as Watched).__seatSeen);
    if (seenAt === null || seenAt === undefined) throw new Error('seat ' + seat + ' never became ' + status + ' in ' + WATCH_MS + ' ms');
    return seenAt;
  };
}

async function chooseSeat(page: Page, seat: string) {
  await expect(seatOf(page, seat)).toHaveAttribute('data-status', 'available');
  await seatOf(page, seat).click();
  await expect(seatOf(page, seat)).toHaveAttribute('aria-pressed', 'true');
  const radio = page.getByRole('radio', { name: paymentModeLabels.test_slow, exact: true });
  await radio.check();
  await expect(radio).toBeChecked();
}

async function submitReservation(page: Page) {
  const created = page.waitForResponse(
    (response) => response.request().method() === 'POST' && BOOKINGS_PATH.test(new URL(response.url()).pathname),
  );
  const clickedAt = Date.now();
  await page.getByRole('button', { name: panelText.submit, exact: true }).click();
  const response = await created;
  await response.finished();
  const answeredAt = Date.now();
  expect(response.ok(), 'the booking request was refused').toBe(true);
  return { clickedAt, answeredAt };
}

async function askToCancel(page: Page) {
  await expect(page.getByRole('heading', { name: stateText.PAYMENT_PENDING.headline, exact: true })).toBeVisible({
    timeout: OUTCOME_TIMEOUT_MS,
  });
  await page.getByRole('button', { name: cancelText.open, exact: true }).click();
}

async function confirmCancel(page: Page) {
  const cancelled = page.waitForResponse(
    (response) => response.request().method() === 'POST' && CANCEL_PATH.test(new URL(response.url()).pathname),
  );
  const clickedAt = Date.now();
  await page.getByRole('button', { name: cancelText.confirm, exact: true }).click();
  const response = await cancelled;
  await response.finished();
  const answeredAt = Date.now();
  expect(response.ok(), 'the cancel request was refused').toBe(true);
  return { clickedAt, answeredAt };
}

async function availableSeats(page: Page): Promise<string[]> {
  const seats = await page.locator('[data-status="available"]').evaluateAll((nodes) =>
    nodes.map((node) => node.getAttribute('data-seat') ?? ''),
  );
  return seats.filter((seat) => seat !== '');
}

function nearestRank(sorted: number[], fraction: number): number {
  return sorted[Math.max(0, Math.ceil(fraction * sorted.length) - 1)] ?? NaN;
}

function summary(values: number[]) {
  const sorted = [...values].sort((first, second) => first - second);
  return {
    n: sorted.length,
    min: sorted[0],
    median: nearestRank(sorted, 0.5),
    p95: nearestRank(sorted, 0.95),
    max: sorted[sorted.length - 1],
  };
}

function logSamples(samples: Sample[]) {
  const column = (pick: (sample: Sample) => number) => summary(samples.map(pick));
  console.log(
    'realtime-latency ' +
      JSON.stringify({
        samples,
        holdFromClick: column((sample) => sample.holdFromClick),
        holdFromPost: column((sample) => sample.holdFromPost),
        releaseFromClick: column((sample) => sample.releaseFromClick),
        releaseFromPost: column((sample) => sample.releaseFromPost),
      }),
  );
}

async function saveEvidence(page: Page, fileName: string) {
  if (process.env.E2E_SCREENSHOTS !== '1') return;
  const path = resolve('..', 'docs', 'evidence', fileName);
  await page.locator('main').screenshot({ path });
  expect(statSync(path).size).toBeLessThan(MAX_IMAGE_BYTES);
}

test('a seat held and released in one browser reaches a second browser through the stream, with no snapshot request in between', async ({
  browser,
}) => {
  test.setTimeout(120_000 + SAMPLES * 40_000);
  const actor = await signIn(browser, true);
  const watcher = await signIn(browser, false);
  const a = actor.page;
  const b = watcher.page;
  const snapshots = trackSnapshots(b);
  let holding = false;
  const samples: Sample[] = [];
  try {
    await openConcert(a);
    const eventUrl = a.url();
    await openConcert(b);
    await expectLive(watcher);
    const seats = (await availableSeats(b)).slice(-SAMPLES);
    expect(seats).toHaveLength(SAMPLES);

    for (const seat of seats) {
      if (a.url() !== eventUrl) await a.goto(eventUrl);
      await expect(a.locator('[data-seat]')).toHaveCount(208);
      await startRightAfterASnapshot(b, snapshots);

      const holdGetsBefore = snapshots.gets;
      const heldSeen = await watchSeat(b, seat, 'held');
      await chooseSeat(a, seat);
      const reservation = await submitReservation(a);
      holding = true;
      const heldAt = await heldSeen();
      const holdGets = snapshots.gets - holdGetsBefore;

      const releaseGetsBefore = snapshots.gets;
      await askToCancel(a);
      const availableSeen = await watchSeat(b, seat, 'available');
      const cancellation = await confirmCancel(a);
      holding = false;
      const availableAt = await availableSeen();
      const releaseGets = snapshots.gets - releaseGetsBefore;

      const sample: Sample = {
        seat,
        holdFromClick: heldAt - reservation.clickedAt,
        holdFromPost: heldAt - reservation.answeredAt,
        releaseFromClick: availableAt - cancellation.clickedAt,
        releaseFromPost: availableAt - cancellation.answeredAt,
        holdGets,
        releaseGets,
      };
      samples.push(sample);
      expect(
        { hold: sample.holdGets, release: sample.releaseGets },
        'snapshot requests of B: from the pick to the hold, from the hold to the release',
      ).toEqual({ hold: 0, release: 0 });
      expect(sample.holdFromClick, 'ms from the booking click to B showing the seat held').toBeLessThanOrEqual(LIVE_WITHIN_MS);
      expect(sample.releaseFromClick, 'ms from the cancel click to B showing the seat available').toBeLessThanOrEqual(
        LIVE_WITHIN_MS,
      );
      await expect(realtimeStatus(b)).toHaveText(realtimeText.live);
    }
    expect(watcher.pageErrors).toEqual([]);
  } finally {
    logSamples(samples);
    if (holding) {
      await a.getByRole('button', { name: cancelText.open, exact: true }).click({ timeout: 5000 }).catch(() => undefined);
      await a.getByRole('button', { name: cancelText.confirm, exact: true }).click({ timeout: 5000 }).catch(() => undefined);
    }
    await actor.context.close();
    await watcher.context.close();
  }
});

test('the stream request carries the token in a header and nothing in the URL', async ({ browser }) => {
  const watcher = await signIn(browser, false);
  const b = watcher.page;
  const streamRequests: { path: string; search: string; bearer: boolean }[] = [];
  b.on('request', (request) => {
    const url = new URL(request.url());
    if (!url.pathname.startsWith('/api/realtime/')) return;
    void request.allHeaders().then((headers) => {
      streamRequests.push({ path: url.pathname, search: url.search, bearer: (headers.authorization ?? '').startsWith('Bearer ') });
    });
  });
  try {
    await openConcert(b);
    await expectLive(watcher);
    await expect.poll(() => streamRequests.length).toBeGreaterThan(0);
    expect(streamRequests.map((request) => STREAM_PATH.test(request.path))).not.toContain(false);
    expect(streamRequests.filter((request) => request.search !== '')).toEqual([]);
    expect(streamRequests.filter((request) => !request.bearer)).toEqual([]);
    expect(watcher.pageErrors).toEqual([]);
    await saveEvidence(b, 'phase5a-live.png');
  } finally {
    await watcher.context.close();
  }
});

test('when the stream cannot connect the map still follows another browser by polling and says so (a cut in mid-stream is covered by the vitest stream tests)', async ({
  browser,
}) => {
  const actor = await signIn(browser, true);
  const watcher = await signIn(browser, true);
  const a = actor.page;
  const b = watcher.page;
  const snapshots = trackSnapshots(b);
  let holding = false;
  try {
    await openConcert(a);
    await openConcert(b);
    await expect(realtimeStatus(b)).toHaveText(realtimeText.polling);
    const seat = (await availableSeats(b)).slice(-1)[0] ?? '';
    expect(seat).not.toBe('');

    const getsBefore = snapshots.gets;
    const heldSeen = await watchSeat(b, seat, 'held');
    await chooseSeat(a, seat);
    const reservation = await submitReservation(a);
    holding = true;
    const heldAt = await heldSeen();
    expect(heldAt - reservation.answeredAt, 'ms from the booking answer to B showing the seat held').toBeLessThanOrEqual(
      POLLING_WITHIN_MS,
    );
    expect(snapshots.gets - getsBefore, 'snapshot requests of B: the update must come from polling').toBeGreaterThan(0);
    await expect(realtimeStatus(b)).toHaveText(realtimeText.polling);
    expect(watcher.pageErrors).toEqual([]);

    await askToCancel(a);
    await confirmCancel(a);
    holding = false;
    await expect(a.getByRole('heading', { name: stateText.CANCELLED.headline, exact: true })).toBeVisible({
      timeout: OUTCOME_TIMEOUT_MS,
    });
  } finally {
    if (holding) {
      await a.getByRole('button', { name: cancelText.open, exact: true }).click({ timeout: 5000 }).catch(() => undefined);
      await a.getByRole('button', { name: cancelText.confirm, exact: true }).click({ timeout: 5000 }).catch(() => undefined);
    }
    await actor.context.close();
    await watcher.context.close();
  }
});

function trackStreams(context: BrowserContext) {
  const open = new Set<Request>();
  let started = 0;
  let peak = 0;
  const isStream = (request: Request) => new URL(request.url()).pathname.startsWith('/api/realtime/');
  context.on('request', (request) => {
    if (!isStream(request)) return;
    started++;
    open.add(request);
    peak = Math.max(peak, open.size);
  });
  const ended = (request: Request) => open.delete(request);
  context.on('requestfinished', ended);
  context.on('requestfailed', ended);
  return { open: () => open.size, started: () => started, peak: () => peak };
}

/**
 * Headless Chromium reports every page as visible (measured), so a tab is hidden by overriding what the page reads and firing
 * the event the browser fires. The override is installed before the page's own scripts and survives the sign-in redirects.
 */
async function makeHideable(page: Page, hiddenAtStart: boolean) {
  await page.addInitScript((startHidden: boolean) => {
    let hidden = startHidden;
    Object.defineProperty(document, 'visibilityState', { configurable: true, get: () => (hidden ? 'hidden' : 'visible') });
    Object.defineProperty(document, 'hidden', { configurable: true, get: () => hidden });
    (window as unknown as { __setHidden: (value: boolean) => void }).__setHidden = (value) => {
      hidden = value;
      document.dispatchEvent(new Event('visibilitychange'));
    };
  }, hiddenAtStart);
}

const setHidden = (page: Page, hidden: boolean) =>
  page.evaluate((value) => (window as unknown as { __setHidden: (v: boolean) => void }).__setHidden(value), hidden);

test('eight tabs of one browser profile hold one stream while one of them is visible, and a booking is answered at once', async ({
  browser,
}) => {
  test.setTimeout(180_000);
  const { baseURL } = test.info().project.use;
  const context = await browser.newContext({ baseURL });
  const streams = trackStreams(context);
  const pages: Page[] = [];
  let holding = false;
  try {
    const front = await context.newPage();
    pages.push(front);
    await loginAs(front, 'alice', 'alice-dev');
    await openConcert(front);
    await expect(realtimeStatus(front)).toHaveText(realtimeText.live, { timeout: LIVE_TIMEOUT_MS });
    expect(streams.open()).toBe(1);

    for (let tab = 1; tab <= HIDDEN_TABS_AT_START; tab++) {
      const page = await context.newPage();
      pages.push(page);
      await makeHideable(page, true);
      await loginAgain(page, 'alice', 'alice-dev');
      await openConcert(page);
      await expect(realtimeStatus(page)).toBeEmpty();
    }
    expect(streams.started(), 'stream requests after ' + (HIDDEN_TABS_AT_START + 1) + ' tabs, ' + HIDDEN_TABS_AT_START + ' of them opened in the background').toBe(1);

    for (let tab = 0; tab < TABS_HIDDEN_AFTER_LIVE; tab++) {
      const page = await context.newPage();
      pages.push(page);
      await makeHideable(page, false);
      await loginAgain(page, 'alice', 'alice-dev');
      await openConcert(page);
      await expect(realtimeStatus(page)).toHaveText(realtimeText.live, { timeout: LIVE_TIMEOUT_MS });
      await setHidden(page, true);
      await expect.poll(() => streams.open(), { message: 'streams open after a tab went to the background' }).toBe(1);
      await expect(realtimeStatus(page)).toBeEmpty();
    }
    expect(pages).toHaveLength(8);
    expect(streams.peak(), 'most streams open at the same time').toBe(2);

    const lastTab = pages[pages.length - 1];
    await setHidden(lastTab, false);
    await expect(realtimeStatus(lastTab)).toHaveText(realtimeText.live, { timeout: LIVE_TIMEOUT_MS });
    expect(streams.open()).toBe(2);
    await setHidden(lastTab, true);
    await expect.poll(() => streams.open()).toBe(1);

    const seat = (await availableSeats(front)).slice(-1)[0] ?? '';
    expect(seat).not.toBe('');
    await chooseSeat(front, seat);
    const reservation = await submitReservation(front);
    holding = true;
    expect(reservation.answeredAt - reservation.clickedAt, 'ms from the booking click to its answer with 8 tabs open').toBeLessThanOrEqual(
      BOOKING_ANSWER_WITHIN_MS,
    );
    expect(streams.open()).toBe(1);

    await askToCancel(front);
    await confirmCancel(front);
    holding = false;
  } finally {
    if (holding) {
      const front = pages[0];
      await front.getByRole('button', { name: cancelText.open, exact: true }).click({ timeout: 5000 }).catch(() => undefined);
      await front.getByRole('button', { name: cancelText.confirm, exact: true }).click({ timeout: 5000 }).catch(() => undefined);
    }
    await context.close();
  }
});
