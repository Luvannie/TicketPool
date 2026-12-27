import { execFileSync } from 'node:child_process';
import { expect, test } from '@playwright/test';
import { loginAs } from './support';

const MIN_TARGET_PX = 24;
const MIN_BOUNDARY_CONTRAST = 3;

function channel(value: number): number {
  const scaled = value / 255;
  return scaled <= 0.03928 ? scaled / 12.92 : ((scaled + 0.055) / 1.055) ** 2.4;
}

function contrastWithWhite(color: string): number {
  const [red = 0, green = 0, blue = 0] = (color.match(/\d+/g) ?? []).map(Number);
  return 1.05 / (0.2126 * channel(red) + 0.7152 * channel(green) + 0.0722 * channel(blue) + 0.05);
}

test('anonymous visitor is asked to sign in', async ({ page }) => {
  await page.goto('/');
  await expect(page.getByText('Vui lòng đăng nhập để xem sự kiện.')).toBeVisible();
});

test('customer browses events and sees the seat map', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');

  await expect(page.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ })).toBeVisible();
  await expect(page.getByText('Đêm nhạc Giáng sinh (nháp)')).toHaveCount(0);

  await page.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ }).click();
  await expect(page.getByRole('heading', { name: 'Hòa nhạc Mùa Xuân' })).toBeVisible();
  await expect(page.getByText('208 ghế')).toBeVisible();
  await expect(page.locator('[data-seat]')).toHaveCount(208);
  await expect(page.locator('[data-seat="A:1:1"]')).toHaveCount(1);
});

test('every seat button is at least 24 px square and has a boundary that stands out from the page', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');
  await page.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ }).click();
  const seats = page.locator('button[data-seat]');
  await expect(seats).toHaveCount(208);

  const measured = await seats.evaluateAll((buttons) =>
    buttons.map((button) => {
      const box = button.getBoundingClientRect();
      const style = getComputedStyle(button);
      return { width: box.width, height: box.height, border: style.borderTopColor, borderWidth: style.borderTopWidth };
    }),
  );

  expect(Math.min(...measured.map((seat) => seat.width))).toBeGreaterThanOrEqual(MIN_TARGET_PX);
  expect(Math.min(...measured.map((seat) => seat.height))).toBeGreaterThanOrEqual(MIN_TARGET_PX);
  expect(new Set(measured.map((seat) => seat.borderWidth))).toEqual(new Set(['1px']));
  expect(new Set(measured.map((seat) => seat.border)).size).toBe(1);
  expect(contrastWithWhite(measured[0].border)).toBeGreaterThanOrEqual(MIN_BOUNDARY_CONTRAST);
});

test('a 401 from the API ends the session and offers sign-in again', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');
  await page.route('**/api/events?*', (route) => route.fulfill({ status: 401, contentType: 'application/json', body: '{}' }));

  await page.reload();

  await expect(page.getByText('Vui lòng đăng nhập để xem sự kiện.')).toBeVisible();
  await expect(page.getByRole('button', { name: 'Đăng nhập' })).toBeVisible();
});

test('signing out returns to the anonymous state', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');
  await page.getByRole('button', { name: /Đăng xuất/ }).click();
  await expect(page.getByRole('button', { name: 'Đăng nhập' })).toBeVisible();
});

test('seat map shows held, sold and available seats, treating an expired hold as available', async ({ page }) => {
  execFileSync('bash', ['../scripts/demo-inventory.sh'], { stdio: 'inherit' });
  await loginAs(page, 'alice', 'alice-dev');

  await page.getByRole('link', { name: /Hòa nhạc Mùa Xuân/ }).click();
  await expect(page.getByText('205 ghế trống')).toBeVisible();
  await expect(page.locator('[data-status="held"]')).toHaveCount(2);
  await expect(page.locator('[data-status="sold"]')).toHaveCount(1);
  await expect(page.locator('[data-seat="A:1:3"]')).toHaveAttribute('data-status', 'sold');
  await expect(page.locator('[data-seat="A:1:4"]')).toHaveAttribute('data-status', 'available');
});

test('an event that is not open for sale says so and shows a neutral map', async ({ page }) => {
  await loginAs(page, 'alice', 'alice-dev');

  await page.getByRole('link', { name: /Kịch Romeo và Juliet/ }).click();
  await expect(page.getByText('Chưa mở bán.')).toBeVisible();
  await expect(page.locator('[data-status="unknown"]')).toHaveCount(208);
});
