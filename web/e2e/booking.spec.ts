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
  stateText,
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

test('customer reserves one seat and sees "Đặt chỗ thành công"', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');
  await openConcert(page);
  const seat = await pickLastAvailableSeat(page);

  const bookingUrl = await reserve(page, 'test_ok');
  const bookingId = bookingUrl.slice(bookingUrl.lastIndexOf('/') + 1);

  await expect(page.getByRole('heading', { name: stateText.CONFIRMED.headline, exact: true })).toBeVisible({
    timeout: OUTCOME_TIMEOUT_MS,
  });
  await expect(page.getByText(stateText.CONFIRMED.detail(seat, '$25.00', bookingId))).toBeVisible();
  await saveEvidence(page, 'phase4c-confirmed.png');

  await page.getByRole('link', { name: nextText.backToEvents, exact: true }).click();
  await openConcert(page);
  await expect(seatOf(page, seat)).toHaveAttribute('data-status', 'sold', { timeout: SEAT_TIMEOUT_MS });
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
