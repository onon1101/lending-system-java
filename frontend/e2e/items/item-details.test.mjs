import assert from "node:assert/strict";
import { before, after, test } from "node:test";
import { chromium } from "playwright-core";
import { preview } from "vite";
import { protectedRoute } from "../support/payload-route.mjs";

let server, browser;
before(async () => {
  server = await preview({ preview: { host: "127.0.0.1", port: 4186, strictPort: false } });
  browser = await chromium.launch(process.env.CHROME_PATH
    ? { executablePath: process.env.CHROME_PATH }
    : { channel: "chrome" });
});
after(async () => {
  await browser?.close();
  await server?.close();
});

const original = {
  itemId: "i1", ownerId: "u1", ownerUsername: "測試", name: "立牌", description: "活動購入",
  availability: "AVAILABLE", ownedByCurrentUser: true, canRequestBorrow: false,
  createdAt: "2026-01-01T00:00:00Z", updatedAt: "2026-01-02T00:00:00Z", imageUrl: null,
  purchaseCurrency: "JPY", purchasePrice: 1500, purchaseDate: "2026-01-01", quantity: 2, isAdult: true,
  material: "壓克力", author: "作者", circle: "社團",
};

async function visit(t, { path = "items/i1", failCreates = false, width = 1280, images = false, borrowed = false } = {}) {
  const page = await browser.newPage({ viewport: { width, height: 850 } });
  t.after(() => page.close());
  page.setDefaultTimeout(6000);
  await page.addInitScript(() => sessionStorage.setItem("accessToken", "test-token"));
  const posts = [];
  let item = { ...original, availability: borrowed ? "BORROWED" : original.availability };
  if (images) item.imageUrl = "data:image/svg+xml," + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="600" height="450"><rect width="600" height="450" fill="navy"/></svg>');
  await page.route("**/api/v1/**", route => protectedRoute(route, (req, url) => {
    switch (url.pathname) {
      case "/api/v1/auth/login": return { data: {
        accessToken: "new-token", tokenType: "Bearer", refreshToken: "refresh-token",
        accessTokenExpiresIn: 3600, refreshTokenExpiresIn: 86400,
      } };
      case "/api/v1/user/whoami": return { data: { username: "測試" } };
      case "/api/v1/items/list/public": return { data: {
        items: [{ ...item, ownedByCurrentUser: false }],
        response: { page: 0, size: 20, hasNext: false },
      } };
      case "/api/v1/items": return { data: {
        items: [item,
          { ...item, itemId: "i2", name: "免費物品", availability: "UNAVAILABLE", purchaseCurrency: "TWD", purchasePrice: 0, author: "" },
          { ...item, itemId: "i3", name: "未填價格", isAdult: false, purchaseCurrency: null, purchasePrice: null, author: null }],
        response: { page: 0, size: 20, hasNext: false },
      } };
      case "/api/v1/item/retrieve/i1": return { data: item };
      case "/api/v1/items/list/public/i1": {
        const { purchaseCurrency, purchasePrice, quantity, material, author, circle, purchaseDate, ...publicItem } = item;
        return { data: { ...publicItem, ownedByCurrentUser: false } };
      }
      case "/api/v1/items/create": {
        const body = req.postDataJSON();
        posts.push({ body, key: req.headers()["idempotency-key"] });
        if (failCreates) return { status: 503, errorCode: "Database.Unavailable" };
        item = { ...original, ...body };
        return { status: 201, data: { itemId: "i1" } };
      }
      case "/api/v1/items/update": {
        const body = req.postDataJSON();
        posts.push({ body });
        item = { ...item, ...body, updatedAt: "2026-02-01T00:00:00Z" };
        return { data: { itemId: item.itemId, name: item.name, description: item.description, updatedAt: item.updatedAt } };
      }
      default: return { data: {} };
    }
  }));
  await page.goto(server.resolvedUrls.local[0] + path);
  return { page, posts };
}

const information = page => page.getByRole("region", { name: "基本資訊" });
const row = (page, label) => information(page).locator("dl > div").filter({ has: page.getByText(label, { exact: true }) }).locator("dd");

async function waitForSaved(page) {
  await page.getByText("物品資料已更新。", { exact: true }).waitFor();
}

test("新增表單完整送出新欄位並在手機詳細頁顯示", async t => {
  const { page, posts } = await visit(t, { path: "items/create", width: 390 });
  await page.getByLabel("物品名稱", { exact: true }).fill("新立牌");
  assert.equal(await page.getByLabel("持有數量", { exact: true }).inputValue(), "1");
  assert.equal(await page.getByLabel("成人物品", { exact: true }).isChecked(), false);
  assert.deepEqual(await page.getByLabel("買取幣別", { exact: true }).locator("option").evaluateAll(
    options => options.map(option => option.value)), ["", "USD", "JPY", "TWD", "CNY"]);
  await page.getByLabel("買取幣別", { exact: true }).selectOption("TWD");
  await page.getByLabel("單件買取價格", { exact: true }).fill("0");
  await page.getByLabel("持有數量", { exact: true }).fill("3");
  await page.getByLabel("購買時間", { exact: true }).fill("2025-12-31");
  await page.getByLabel("成人物品", { exact: true }).check();
  await page.getByLabel("材質", { exact: true }).fill(" 壓克力 ");
  await page.getByLabel("作者", { exact: true }).fill("新作者");
  await page.getByLabel("社團", { exact: true }).fill("新社團");
  await page.getByRole("button", { name: "建立物品", exact: true }).click();
  await page.waitForURL("**/items/i1");
  await information(page).waitFor();
  assert.deepEqual(posts[0].body, {
    name: "新立牌", description: "", purchaseCurrency: "TWD", purchasePrice: 0,
    purchaseDate: "2025-12-31", quantity: 3, isAdult: true, material: "壓克力", author: "新作者", circle: "新社團",
  });
  assert.match(await row(page, "買取價格").innerText(), /TWD.*0\.00/);
  assert.equal(await row(page, "持有數量").innerText(), "3");
  assert.equal(await row(page, "購買時間").innerText(), "2025-12-31");
  assert.equal(await row(page, "成人物品").innerText(), "是");
  for (const [label, value] of [["材質", "壓克力"], ["作者", "新作者"], ["社團", "新社團"]]) {
    assert.equal(await row(page, label).innerText(), value);
  }
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), true);
});

test("只修改名稱也會送出完整資訊並保留所有新欄位", async t => {
  const { page, posts } = await visit(t);
  await page.getByRole("button", { name: "編輯物品", exact: true }).click();
  assert.equal(await page.getByLabel("單件買取價格", { exact: true }).inputValue(), "1500");
  assert.equal(await page.getByLabel("成人物品", { exact: true }).isChecked(), true);
  await page.getByLabel("物品名稱", { exact: true }).fill("更名立牌");
  await page.getByRole("button", { name: "儲存變更", exact: true }).click();
  await waitForSaved(page);
  const { itemId, name, description, purchaseCurrency, purchasePrice, quantity, isAdult, material, author, circle, purchaseDate } = original;
  assert.deepEqual(posts[0].body, {
    itemId, name: "更名立牌", description, purchaseCurrency, purchasePrice, quantity, isAdult, material, author, circle, purchaseDate,
  });
  assert.equal(await row(page, "作者").innerText(), "作者");
});

test("完整更新可清除選填資訊並立即更新數量及成人標記", async t => {
  const { page, posts } = await visit(t);
  await page.getByRole("button", { name: "編輯物品", exact: true }).click();
  await page.getByLabel("買取幣別", { exact: true }).selectOption("");
  await page.getByLabel("單件買取價格", { exact: true }).fill("");
  await page.getByLabel("持有數量", { exact: true }).fill("1");
  await page.getByLabel("購買時間", { exact: true }).fill("");
  await page.getByLabel("成人物品", { exact: true }).uncheck();
  for (const label of ["材質", "作者", "社團"]) await page.getByLabel(label, { exact: true }).fill("");
  await page.getByRole("button", { name: "儲存變更", exact: true }).click();
  await waitForSaved(page);
  assert.deepEqual(posts[0].body, {
    itemId: "i1", name: original.name, description: original.description,
    purchaseCurrency: null, purchasePrice: null, purchaseDate: null, quantity: 1, isAdult: false,
    material: null, author: null, circle: null,
  });
  assert.equal(await row(page, "買取價格").innerText(), "未填寫");
  assert.equal(await row(page, "持有數量").innerText(), "1");
  assert.equal(await row(page, "購買時間").innerText(), "未填寫");
  assert.equal(await row(page, "成人物品").innerText(), "否");
  for (const label of ["材質", "作者", "社團"]) assert.equal(await row(page, label).innerText(), "未填寫");
});

test("新增失敗後相同內容沿用 key，修改新欄位後使用新 key", async t => {
  const { page, posts } = await visit(t, { path: "items/create", failCreates: true });
  await page.getByLabel("物品名稱", { exact: true }).fill("立牌");
  const submit = page.getByRole("button", { name: "建立物品", exact: true });
  for (let index = 0; index < 3; index++) {
    if (index === 2) await page.getByLabel("作者", { exact: true }).fill("另一位作者");
    await submit.click();
    await page.getByRole("alert").waitFor();
    assert.equal(posts.length, index + 1);
  }
  assert.ok(posts[0].key);
  assert.equal(posts[0].key, posts[1].key);
  assert.notEqual(posts[1].key, posts[2].key);
});

test("零數量會顯示驗證訊息且不送出更新", async t => {
  const { page, posts } = await visit(t);
  await page.getByRole("button", { name: "編輯物品", exact: true }).click();
  await page.getByLabel("持有數量", { exact: true }).fill("0");
  await page.getByRole("button", { name: "儲存變更", exact: true }).click();
  await page.getByRole("alert").waitFor();
  assert.match(await page.getByRole("alert").innerText(), /持有數量須為/);
  assert.equal(posts.length, 0);
  assert.equal(await page.getByLabel("持有數量", { exact: true }).inputValue(), "0");
});

test("公開 API 未提供新欄位時不顯示虛構的數量或成人標記", async t => {
  const { page } = await visit(t, { path: "public-items/i1" });
  await information(page).waitFor();
  assert.equal(await information(page).getByText("持有數量", { exact: true }).count(), 0);
  assert.equal(await information(page).getByText("成人物品", { exact: true }).count(), 0);
});

for (const width of [390, 1280]) {
  test(`物品列表兩種檢視顯示狀態、幣別價格及作者（${width}px）`, async t => {
    const { page } = await visit(t, { path: "items", width });
    const region = page.getByRole("region", { name: "物品列表", exact: true });
    const first = region.locator('a[href="/items/i1"]');
    const free = region.locator('a[href="/items/i2"]');
    const missing = region.locator('a[href="/items/i3"]');
    for (const view of ["方格", "緊湊條列"]) {
      await page.getByRole("button", { name: view, exact: true }).click();
      await first.waitFor();
      assert.match(await first.innerText(), /可用/);
      assert.match(await first.innerText(), /JPY.*1,500\.00/);
      assert.match(await first.innerText(), /作者/);
      assert.match(await free.innerText(), /不可用/);
      assert.match(await free.innerText(), /TWD.*0\.00/);
      assert.match(await free.innerText(), /未填寫/);
      assert.match(await missing.innerText(), /未填寫/);
      assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), true);
    }
  });
}

const adultButton = page => page.getByRole("button", { name: "我已知道這是成人內容", exact: true });
const storageKey = "adultContentAcknowledged";

test("成人封面先模糊，一次確認解鎖所有卡片並保留到站內詳細頁", async t => {
  const { page } = await visit(t, { path: "items", images: true });
  await adultButton(page).first().waitFor();
  assert.equal(await adultButton(page).count(), 2);
  assert.equal(await page.locator('[data-adult-blocked="true"]').count(), 2);
  const filter = await page.locator('[data-adult-blocked="true"] > div').first().evaluate(
    element => getComputedStyle(element).filter);
  assert.match(filter, /blur/);
  assert.equal(await page.locator('[data-adult-blocked="false"]').count(), 1);
  await adultButton(page).first().click();
  assert.equal(await adultButton(page).count(), 0);
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), "true");
  assert.equal(new URL(page.url()).pathname, "/items", "確認按鈕不應觸發卡片導覽");
  await page.locator('a[href="/items/i1"]').click();
  await page.getByRole("region", { name: "物品封面", exact: true }).waitFor();
  assert.equal(await adultButton(page).count(), 0);
  assert.equal(await page.locator('[data-adult-blocked="false"]').count(), 1);
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), "true");
});

test("離開頁面及重新載入會清除成人內容確認", async t => {
  const { page } = await visit(t, { images: true });
  await adultButton(page).click();
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), "true");
  await page.evaluate(() => window.dispatchEvent(new PageTransitionEvent("pagehide")));
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), null);
  await adultButton(page).waitFor();
  await adultButton(page).click();
  await page.reload();
  await adultButton(page).waitFor();
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), null);
});

test("登出會刪除確認，重新登入後成人封面重新模糊", async t => {
  const { page } = await visit(t, { images: true });
  await adultButton(page).click();
  await page.getByRole("button", { name: "登出", exact: true }).click();
  await page.waitForURL("**/login");
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), null);
  // Even a stale acknowledgement left by another visit must be removed by login.
  await page.evaluate(key => localStorage.setItem(key, "true"), storageKey);
  await page.locator('input[name="username"]').fill("testuser");
  await page.locator('input[name="password"]').fill("password123");
  await page.getByRole("button", { name: "登入", exact: true }).click();
  await page.waitForURL("**/dashboard");
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), null);
  await page.getByRole("navigation", { name: "主要導覽", exact: true }).getByRole("link", { name: "個人物品", exact: true }).click();
  await adultButton(page).first().waitFor();
  assert.equal(await adultButton(page).count(), 2);
});

test("公開成人物品詳細頁也必須先確認才顯示原圖", async t => {
  const { page } = await visit(t, { path: "public-items/i1", images: true });
  await adultButton(page).waitFor();
  assert.equal(await page.locator('[data-adult-blocked="true"]').count(), 1);
  await adultButton(page).click();
  assert.equal(await page.locator('[data-adult-blocked="false"]').count(), 1);
});

test("離開目前分頁會清除確認，localStorage 無法使用時仍能在當頁確認", async t => {
  const { page } = await visit(t, { images: true });
  await adultButton(page).click();
  await page.evaluate(() => {
    Object.defineProperty(document, "visibilityState", { configurable: true, value: "hidden" });
    document.dispatchEvent(new Event("visibilitychange"));
  });
  await adultButton(page).waitFor();
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), null);
  await page.evaluate(() => {
    Object.defineProperty(document, "visibilityState", { configurable: true, value: "visible" });
    Storage.prototype.setItem = () => { throw new DOMException("blocked", "SecurityError"); };
  });
  await adultButton(page).click();
  assert.equal(await adultButton(page).count(), 0);
});

test("公開成人卡片和封面編輯預覽同樣受共用確認保護", async t => {
  const { page } = await visit(t, { path: "public-items", images: true });
  await adultButton(page).waitFor();
  assert.equal(await page.locator('[data-adult-blocked="true"]').count(), 1);
  await adultButton(page).click();
  await page.locator('a[href="/public-items/i1"]').click();
  await page.getByRole("region", { name: "物品封面", exact: true }).waitFor();
  assert.equal(await adultButton(page).count(), 0);

  // New document resets acknowledgement, including when directly entering a cover editor.
  await page.goto(server.resolvedUrls.local[0] + "items/i1/cover");
  await adultButton(page).waitFor();
  assert.equal(await page.locator('[data-adult-blocked="true"]').count(), 1);
  await adultButton(page).click();
  assert.equal(await page.locator('[data-adult-blocked="false"]').count(), 1);
});

test("借閱中的物品在兩種列表與詳細頁同步顯示，且保留補登歷史入口", async t => {
  const { page } = await visit(t, { path: "items", borrowed: true });
  const link = page.locator('a[href="/items/i1"]');
  for (const view of ["方格", "緊湊條列"]) {
    await page.getByRole("button", { name: view, exact: true }).click();
    await link.waitFor();
    assert.match(await link.innerText(), /借閱中/);
  }
  await link.click();
  await page.getByRole("heading", { name: "立牌", exact: true }).waitFor();
  assert.equal(await page.getByText("借閱中", { exact: true }).count(), 1);
  assert.equal(await page.getByRole("link", { name: "手動出借 立牌", exact: true }).count(), 1);
});

test("公開物品借閱中時顯示正確狀態，且不提供申請借閱入口", async t => {
  const { page } = await visit(t, { path: "public-items", borrowed: true });
  const link = page.locator('a[href="/public-items/i1"]');
  await link.waitFor();
  assert.match(await link.innerText(), /借閱中/);
  await link.click();
  await page.getByRole("heading", { name: "立牌", exact: true }).waitFor();
  assert.equal(await page.getByText("借閱中", { exact: true }).count(), 1);
  assert.equal(await page.getByRole("link", { name: "申請借閱", exact: true }).count(), 0);
});
