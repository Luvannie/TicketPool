import { execFileSync } from 'node:child_process';
import { expect, test, type Page } from '@playwright/test';

async function loginAs(page: Page, username: string, password: string) {
  await page.goto('/');
  await page.getByRole('button', { name: 'Đăng nhập' }).click();
  await page.locator('#username').fill(username);
  await page.locator('#password').fill(password);
  await page.locator('#kc-login').click();
  await expect(page.getByRole('heading', { name: 'Sự kiện' })).toBeVisible();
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
