import assert from 'node:assert/strict';
import { before, after, test } from 'node:test';
import { chromium } from 'playwright-core';
import { preview } from 'vite';
import { protectedRoute } from '../support/payload-route.mjs';

let server, browser;
before(async () => {
  server = await preview({ preview: { host: '127.0.0.1', port: 0 } });
  browser = await chromium.launch(process.env.CHROME_PATH
    ? { executablePath: process.env.CHROME_PATH } : { channel: 'chrome' });
});
after(async () => {
  await browser?.close();
  await server?.close();
});

async function visit(t, path, respond) {
  const page = await browser.newPage();
  t.after(() => page.close());
  page.setDefaultTimeout(5000);
  await page.addInitScript(() => sessionStorage.setItem('accessToken', 'test-token'));
  await page.route('**/api/**', route => protectedRoute(route, (request, url) =>
    url.pathname.endsWith('/users/me') ? { data: { username: '測試' } } : respond(request, url),
  ));
  await page.goto(server.resolvedUrls.local[0] + path);
  return page;
}

async function sampleAnimation(locator) {
  return locator.evaluate(async node => {
    const animation = node.getAnimations()[0];
    if (!animation) return null;
    await animation.ready;
    animation.pause();
    animation.currentTime = 100;
    const sample = {
      opacity: Number(getComputedStyle(node).opacity),
      backdrop: Number(getComputedStyle(node, '::backdrop').opacity),
      transform: getComputedStyle(node).transform,
    };
    animation.finish();
    return sample;
  });
}

test('訂單確認視窗與背景同步動畫，成功與手動關閉通知都有退場動畫', async t => {
  let status = 'pending';
  const page = await visit(t, 'orders', request => {
    if (request.method() === 'POST') {
      status = 'approved';
      return { data: { orderId: 'o1', status } };
    }
    return { data: {
      orders: [{
        direction: 'lender', orderId: 'o1', itemId: 'i1', itemName: '動畫測試物品',
        borrowerDisplayName: '借閱者', lenderUsername: '測試', source: 'request', status,
        plannedBorrowDate: null, plannedReturnDate: null, requestedAt: '2026-01-01T00:00:00Z',
      }],
      pagination: { page: 0, size: 20, hasNext: false },
    } };
  });
  await page.locator('summary').click();
  await page.getByRole('button', { name: '同意申請', exact: true }).click();
  const dialog = page.getByRole('dialog');
  const sample = await sampleAnimation(dialog);
  assert.ok(sample && sample.opacity > 0 && sample.opacity < 1);
  assert.equal(sample.backdrop, sample.opacity);
  assert.notEqual(sample.transform, 'none');
  await page.getByRole('button', { name: '確認同意', exact: true }).click();
  await dialog.waitFor({ state: 'detached' });
  const notice = page.locator('.overlay-toast');
  await notice.waitFor();
  await page.getByRole('button', { name: '關閉通知', exact: true }).click();
  assert.ok(await notice.evaluate(node => node.getAnimations().length > 0));
  await notice.waitFor({ state: 'detached' });
  assert.equal(await page.evaluate(() => document.body.style.overflow), '');
});

test('註冊 Toast 支援進出場動畫及減少動態效果', async t => {
  const page = await visit(t, 'register', () => ({ status: 503 }));
  await page.getByLabel('帳號', { exact: true }).fill('animation-test');
  await page.getByLabel('Email', { exact: true }).fill('test@example.com');
  await page.getByLabel('密碼', { exact: true }).fill('Test-password-123!');
  await page.getByRole('button', { name: '建立帳號', exact: true }).click();
  const toast = page.locator('.overlay-toast');
  await toast.waitFor();
  await page.waitForFunction(() => !document.querySelector('.overlay-toast').getAnimations().length);
  await page.getByRole('button', { name: '關閉通知', exact: true }).click();
  assert.ok(await toast.evaluate(node => node.getAnimations().length > 0));
  await toast.waitFor({ state: 'detached' });

  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.getByRole('button', { name: '建立帳號', exact: true }).click();
  await toast.waitFor();
  assert.equal(await toast.evaluate(node => node.getAnimations().length), 0);
  await page.getByRole('button', { name: '關閉通知', exact: true }).click();
  await toast.waitFor({ state: 'detached' });
});
