import { execFileSync } from 'node:child_process';
import { statSync } from 'node:fs';
import { resolve } from 'node:path';
import { expect, test, type Page } from '@playwright/test';
import {
  cancelText,
  countdownText,
  failureText,
  nextText,
  panelText,
  paymentModeLabels,
  problemText,
  selectionText,
  stateText,
  ticketText,
} from '../src/booking/text';
import { loginAs, pickLastAvailableSeat } from './support';

const CONCERT = 'Hòa nhạc Mùa Xuân';
const BOOKING_URL = /\/bookings\/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/;
const OUTCOME_TIMEOUT_MS = 30_000;
const SEAT_TIMEOUT_MS = 15_000;
const MAX_IMAGE_BYTES = 200 * 1024;

const escapeRegExp = (text: string) => text.replace(/[\\^$.*+?()[\]{}|]/g, '\\$&');
const CLOCK_MARK = '@@';
const [beforeClock = '', afterClock = ''] = countdownText.remaining(CLOCK_MARK).split(CLOCK_MARK);
const countdownShowing = (clock: string) => new RegExp('^' + escapeRegExp(beforeClock) + clock + escapeRegExp(afterClock) + '$');
const COUNTDOWN = countdownShowing('\\d+:\\d{2}');
const COUNTDOWN_NEAR_TWO_MINUTES = countdownShowing('(?:2:00|1:5\\d)');

test.beforeAll(() => {
  execFileSync('bash', ['../scripts/demo-inventory.sh'], { stdio: 'inherit' });
});

async function openConcert(page: Page) {
  await page.getByRole('link', { name: new RegExp(CONCERT) }).click();
  await expect(page.getByRole('heading', { name: CONCERT })).toBeVisible();
}

async function reserve(page: Page, mode: keyof typeof paymentModeLabels) {
  const radio = page.getByRole('radio', { name: paymentModeLabels[mode], exact: true });
  await radio.check();
  await expect(radio).toBeChecked();
  await page.getByRole('button', { name: panelText.submit, exact: true }).click();
  await expect(page).toHaveURL(BOOKING_URL);
  return page.url();
}

async function saveEvidence(page: Page, fileName: string) {
  if (process.env.E2E_SCREENSHOTS !== '1') return;
  const path = resolve('..', 'docs', 'evidence', fileName);
  await page.locator('main').screenshot({ path });
  expect(statSync(path).size).toBeLessThan(MAX_IMAGE_BYTES);
}

function seatOf(page: Page, seat: string) {
  return page.locator('[data-seat="' + seat + '"]');
}

test('a gateway timeout after the booking was created cannot lead to a second booking', async ({ page }) => {
  const posts: { key: string | undefined; body: string | null; id: string | undefined }[] = [];
  await page.route('**/api/bookings', async (route) => {
    const request = route.request();
    if (request.method() !== 'POST') return route.fallback();
    const response = await route.fetch();
    const text = await response.text();
    posts.push({
      key: request.headers()['idempotency-key'],
      body: request.postData(),
      id: (JSON.parse(text) as { id?: string }).id,
    });
    if (posts.length === 1) return route.fulfill({ status: 504, contentType: 'text/plain', body: 'Gateway Timeout' });
    return route.fulfill({ response, body: text });
  });
  await loginAs(page, 'alice', 'alice-dev');
  await openConcert(page);
  const seat = await pickLastAvailableSeat(page);
  const other = (await page.locator('[data-status="available"]').nth(-2).getAttribute('data-seat')) ?? '';
  await page.getByRole('button', { name: panelText.submit, exact: true }).click();
  await expect(page.getByRole('alert')).toHaveText(problemText.uncertain.create);

  await seatOf(page, other).click();
  await expect(seatOf(page, other)).toHaveAttribute('aria-pressed', 'true');
  await expect(page.getByRole('button', { name: panelText.submit, exact: true })).toHaveCount(0);
  await expect(page.getByRole('radio', { name: paymentModeLabels.test_declined, exact: true })).toBeDisabled();
  await expect(page.getByRole('list', { name: selectionText.listLabel })).toHaveText(seat);
  await page.getByRole('button', { name: panelText.retry, exact: true }).click();

  await expect(page).toHaveURL(BOOKING_URL);
  const bookingId = page.url().slice(page.url().lastIndexOf('/') + 1);
  expect(posts).toHaveLength(2);
  expect(posts[1].id).toBe(bookingId);
  expect(posts[0].id).toBe(bookingId);
  expect(posts[1].key).toBe(posts[0].key);
  expect(posts[1].body).toBe(posts[0].body);
  await expect(page.getByRole('heading', { name: stateText.CONFIRMED.headline, exact: true })).toBeVisible({
    timeout: OUTCOME_TIMEOUT_MS,
  });
  await expect(page.getByText(stateText.CONFIRMED.detail(seat, '$25.00', bookingId))).toBeVisible();
  await saveEvidence(page, 'phase4c-confirmed.png');
  await page.getByRole('button', { name: ticketText.open, exact: true }).click();
  await expect(page.getByText('TP-' + bookingId.slice(0, 8).toUpperCase(), { exact: true })).toBeVisible({ timeout: OUTCOME_TIMEOUT_MS });
  await expect(page.locator('main').getByRole('listitem')).toHaveText([seat]);
  await expect(page.locator('main')).not.toContainText('@');
  await saveEvidence(page, 'phase5b-ticket.png');

  await page.getByRole('link', { name: nextText.backToEvents, exact: true }).click();
  await openConcert(page);
  await expect(seatOf(page, seat)).toHaveAttribute('data-status', 'sold', { timeout: SEAT_TIMEOUT_MS });
  await expect(seatOf(page, other)).toHaveAttribute('data-status', 'available');
});

test('a declined card ends in "Đặt chỗ không thành công" and frees the seat', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');
  await openConcert(page);
  const seat = await pickLastAvailableSeat(page);

  await reserve(page, 'test_declined');

  await expect(page.getByRole('heading', { name: stateText.FAILED.headline, exact: true })).toBeVisible({
    timeout: OUTCOME_TIMEOUT_MS,
  });
  await expect(page.getByRole('alert')).toHaveText(failureText.CARD_DECLINED);
  await saveEvidence(page, 'phase4c-declined.png');

  await page.getByRole('link', { name: nextText.chooseOtherSeats, exact: true }).click();
  await expect(page.getByRole('heading', { name: CONCERT })).toBeVisible();
  await expect(seatOf(page, seat)).toHaveAttribute('data-status', 'available', { timeout: SEAT_TIMEOUT_MS });
});

test('cancelling while waiting for payment ends in "Đã hủy đặt chỗ", survives a reload and frees the seat', async ({
  page,
}) => {
  await loginAs(page, 'alice', 'alice-dev');
  await openConcert(page);
  const eventUrl = page.url();
  const seat = await pickLastAvailableSeat(page);

  const bookingUrl = await reserve(page, 'test_slow');

  await expect(page.getByRole('heading', { name: stateText.PAYMENT_PENDING.headline, exact: true })).toBeVisible({
    timeout: OUTCOME_TIMEOUT_MS,
  });
  await expect(page.getByText(COUNTDOWN_NEAR_TWO_MINUTES)).toBeVisible();

  await page.goto(eventUrl);
  await expect(seatOf(page, seat)).toHaveAttribute('data-status', 'held');

  await page.goto(bookingUrl);
  await page.reload();
  await expect(page.getByRole('heading', { name: stateText.PAYMENT_PENDING.headline, exact: true })).toBeVisible();
  await expect(page.getByText(COUNTDOWN)).toBeVisible();

  await page.getByRole('button', { name: cancelText.open, exact: true }).click();
  await expect(page.getByRole('button', { name: cancelText.keep, exact: true })).toBeFocused();
  await saveEvidence(page, 'phase4c-payment-pending.png');
  await page.getByRole('button', { name: cancelText.confirm, exact: true }).click();

  await expect(page.getByRole('heading', { name: stateText.CANCELLED.headline, exact: true })).toBeVisible({
    timeout: OUTCOME_TIMEOUT_MS,
  });
  await expect(page.getByText(stateText.CANCELLED.detail)).toBeVisible();

  await page.getByRole('link', { name: nextText.backToEvent, exact: true }).click();
  await expect(page.getByRole('heading', { name: CONCERT })).toBeVisible();
  await expect(seatOf(page, seat)).toHaveAttribute('data-status', 'available', { timeout: SEAT_TIMEOUT_MS });
});
