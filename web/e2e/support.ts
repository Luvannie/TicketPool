import { expect, type Page } from '@playwright/test';

export async function loginAs(page: Page, username: string, password: string) {
  await page.goto('/');
  await page.getByRole('button', { name: 'Đăng nhập' }).click();
  await page.locator('#username').fill(username);
  await page.locator('#password').fill(password);
  await page.locator('#kc-login').click();
  await expect(page.getByRole('heading', { name: 'Sự kiện' })).toBeVisible();
}

export async function pickLastAvailableSeat(page: Page): Promise<string> {
  const available = page.locator('[data-status="available"]');
  await expect(available.first()).toBeVisible();
  const seat = await available.last().getAttribute('data-seat');
  if (seat === null) throw new Error('the last available seat has no data-seat attribute');
  const button = page.locator(`[data-seat="${seat}"]`);
  await button.click();
  await expect(button).toHaveAttribute('aria-pressed', 'true');
  return seat;
}
