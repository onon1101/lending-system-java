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

async function visit(t, { path = "items/i1", failCreates = false, width = 1280, images = false, borrowed = false, missingDetails = false, failUploads = 0 } = {}) {
  const context = await browser.newContext({ viewport: { width, height: 850 } });
  const page = await context.newPage();
  t.after(() => context.close());
  page.setDefaultTimeout(6000);
  await context.addInitScript(() => sessionStorage.setItem("accessToken", "test-token"));
  const posts = [];
  const uploads = [];
  let item = { ...original, availability: borrowed ? "BORROWED" : original.availability };
  if (images) item.imageUrl = "data:image/svg+xml," + encodeURIComponent(
    '<svg xmlns="http://www.w3.org/2000/svg" width="600" height="450"><rect width="600" height="450" fill="navy"/></svg>');
  await context.route("**/api/v1/**", route => protectedRoute(route, (req, url) => {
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
        if (missingDetails) {
          const { quantity, purchaseCurrency, purchasePrice, material, author, circle, purchaseDate, ...legacy } = item;
          return { data: { ...legacy, ownedByCurrentUser: false } };
        }
        return { data: { ...item, ownedByCurrentUser: false } };
      }
      case "/api/v1/items/create": {
        const body = req.postDataJSON();
        posts.push({ body, key: req.headers()["idempotency-key"] });
        if (failCreates) return { status: 503, errorCode: "Database.Unavailable" };
        item = { ...original, ...body };
        return { status: 201, data: { itemId: "i1" } };
      }
      case "/api/v1/items/i1/cover": {
        uploads.push(req.postDataBuffer());
        if (uploads.length <= failUploads) return { status: 503, errorCode: "Storage.Unavailable" };
        return { data: { itemId: "i1", imageUrl: "https://example.test/cover.png" } };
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
  return { page, posts, uploads };
}

const information = page => page.getByRole("region", { name: "基本資訊" });
const row = (page, label) => information(page).locator("dl > div").filter({ has: page.getByText(label, { exact: true }) }).locator("dd");

async function waitForSaved(page) {
  await page.getByText("物品資料已更新。", { exact: true }).waitFor();
}

test("新增表單完整送出新欄位並在手機詳細頁顯示", async t => {
  const { page, posts } = await visit(t, { path: "items/create", width: 390 });
  await page.getByRole("textbox", { name: "物品名稱", exact: true }).fill("新立牌");
  assert.equal(await page.getByRole("textbox", { name: "持有數量", exact: true }).inputValue(), "1");
  assert.equal(await page.getByLabel("成人物品", { exact: true }).isChecked(), false);
  await page.getByRole("textbox", { name: "持有數量", exact: true }).fill("3");
  await page.getByRole("switch", { name: "成人物品", exact: true }).check();
  await page.getByRole("button", { name: "下一步 →", exact: true }).click();
  assert.deepEqual(await page.getByRole("combobox", { name: "買取幣別", exact: true }).locator("option").evaluateAll(
    options => options.map(option => option.value)), ["", "USD", "JPY", "TWD", "CNY"]);
  await page.getByRole("combobox", { name: "買取幣別", exact: true }).selectOption("TWD");
  await page.getByRole("textbox", { name: "單件買取價格", exact: true }).fill("0");
  await page.getByLabel("購買時間", { exact: true }).fill("2025-12-31");
  await page.getByLabel("材質", { exact: true }).fill(" 壓克力 ");
  await page.getByLabel("作者", { exact: true }).fill("新作者");
  await page.getByLabel("社團", { exact: true }).fill("新社團");
  await page.getByRole("button", { name: "下一步 →", exact: true }).click();
  assert.equal(posts.length, 0);
  await page.getByRole("button", { name: "確認建立", exact: true }).click();
  await page.waitForURL("**/items/i1");
  await adultButton(page).click();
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
  await adultButton(page).click();
  await page.getByRole("button", { name: "編輯物品", exact: true }).click();
  assert.equal(await page.getByRole("textbox", { name: "單件買取價格", exact: true }).inputValue(), "1500");
  assert.equal(await page.getByLabel("成人物品", { exact: true }).isChecked(), true);
  await page.getByRole("textbox", { name: "物品名稱", exact: true }).fill("更名立牌");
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
  await adultButton(page).click();
  await page.getByRole("button", { name: "編輯物品", exact: true }).click();
  await page.getByRole("combobox", { name: "買取幣別", exact: true }).selectOption("");
  await page.getByRole("textbox", { name: "單件買取價格", exact: true }).fill("");
  await page.getByRole("textbox", { name: "持有數量", exact: true }).fill("1");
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
  await page.getByRole("textbox", { name: "物品名稱", exact: true }).fill("立牌");
  await page.getByRole("button", { name: "略過細節，直接確認", exact: true }).click();
  const submit = page.getByRole("button", { name: "確認建立", exact: true });
  for (let index = 0; index < 3; index++) {
    if (index === 2) {
      await page.getByRole("button", { name: "上一步", exact: true }).click();
      await page.getByLabel("作者", { exact: true }).fill("另一位作者");
      await page.getByRole("button", { name: "下一步 →", exact: true }).click();
    }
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
  await adultButton(page).click();
  await page.getByRole("button", { name: "編輯物品", exact: true }).click();
  await page.getByRole("textbox", { name: "持有數量", exact: true }).fill("0");
  await page.getByRole("button", { name: "儲存變更", exact: true }).click();
  await page.getByRole("alert").waitFor();
  assert.match(await page.getByRole("alert").innerText(), /持有數量須為/);
  assert.equal(posts.length, 0);
  assert.equal(await page.getByRole("textbox", { name: "持有數量", exact: true }).inputValue(), "0");
});

test("公開物品顯示與個人物品相同的基本資訊", async t => {
  const { page } = await visit(t, { path: "public-items/i1" });
  await adultButton(page).click();
  await information(page).waitFor();
  assert.match(await row(page, "買取價格").innerText(), /JPY.*1,500\.00/);
  assert.equal(await row(page, "購買時間").innerText(), "2026-01-01");
  assert.equal(await row(page, "持有數量").innerText(), "2");
  assert.equal(await row(page, "成人物品").innerText(), "是");
  assert.equal(await row(page, "材質").innerText(), "壓克力");
  assert.equal(await row(page, "作者").innerText(), "作者");
  assert.equal(await row(page, "社團").innerText(), "社團");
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

const adultButton = page => page.getByRole("button", { name: "是，進入", exact: true });
const adultHeading = page => page.getByRole("heading", { name: "以下內容為 18+", exact: true });
const storageKey = "adultContentAcknowledged";

for (const publicView of [false, true]) {
  const prefix = publicView ? "public-items" : "items";
  test(`${prefix} 卡片經確認頁進入，拒絕返回列表，同意共用到所有卡片`, async t => {
    const { page } = await visit(t, { path: prefix, images: true, width: 390 });
    await page.locator('[data-adult-blocked="true"]').first().waitFor();
    const filter = await page.locator('[data-adult-blocked="true"] > div').first().evaluate(
      element => getComputedStyle(element).filter);
    assert.match(filter, /blur/);
    assert.equal(await adultButton(page).count(), 0);
    await page.locator("article").first().click({ position: { x: 40, y: 40 } });
    await adultHeading(page).waitFor();
    assert.equal(await information(page).count(), 0);
    assert.equal(await page.getByRole("region", { name: "物品封面", exact: true }).count(), 0);
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), true);
    await page.getByRole("link", { name: "否，返回列表", exact: true }).click();
    await page.waitForURL(`**/${prefix}`);
    assert.equal(await page.evaluate(key => sessionStorage.getItem(key), storageKey), null);
    await page.locator(`a[href="/${prefix}/i1"]`).click();
    await adultButton(page).click();
    await information(page).waitFor();
    assert.equal(await page.evaluate(key => sessionStorage.getItem(key), storageKey), "true");
    assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), null);
    await page.getByRole("link", { name: publicView ? "返回公開物品" : "返回個人物品", exact: true }).click();
    await page.locator('[data-adult-blocked="false"]').first().waitFor();
    assert.equal(await page.locator('[data-adult-blocked="true"]').count(), 0);
  });
}

test("重新整理與切換分頁保留確認，關閉後新分頁重新確認", async t => {
  const { page } = await visit(t, { images: true });
  await adultButton(page).click();
  await page.reload();
  await information(page).waitFor();
  assert.equal(await adultButton(page).count(), 0);
  await page.evaluate(() => {
    Object.defineProperty(document, "visibilityState", { configurable: true, value: "hidden" });
    document.dispatchEvent(new Event("visibilitychange"));
  });
  assert.equal(await page.evaluate(key => sessionStorage.getItem(key), storageKey), "true");
  const context = page.context();
  const url = page.url();
  await page.close();
  const fresh = await context.newPage();
  t.after(() => fresh.close());
  await fresh.goto(url);
  await adultHeading(fresh).waitFor();
  assert.equal(await fresh.evaluate(key => sessionStorage.getItem(key), storageKey), null);
});

test("登出清除確認，重新登入後再次確認", async t => {
  const { page } = await visit(t, { images: true });
  await adultButton(page).click();
  await page.getByRole("button", { name: "登出", exact: true }).click();
  await page.waitForURL("**/login");
  assert.equal(await page.evaluate(key => sessionStorage.getItem(key), storageKey), null);
  assert.equal(await page.evaluate(key => localStorage.getItem(key), storageKey), null);
  await page.locator('input[name="username"]').fill("testuser");
  await page.locator('input[name="password"]').fill("password123");
  await page.getByRole("button", { name: "登入", exact: true }).click();
  await page.waitForURL("**/dashboard");
  await page.getByRole("navigation", { name: "主要導覽", exact: true }).getByRole("link", { name: "個人物品", exact: true }).click();
  await page.locator('a[href="/items/i1"]').click();
  await adultHeading(page).waitFor();
});

test("直接進入公開詳情先確認，封面編輯共用同意狀態", async t => {
  const { page } = await visit(t, { path: "public-items/i1", images: true });
  await adultHeading(page).waitFor();
  assert.equal(await information(page).count(), 0);
  await adultButton(page).click();
  await page.getByRole("region", { name: "物品封面", exact: true }).waitFor();
  await page.goto(server.resolvedUrls.local[0] + "items/i1/cover");
  await page.locator('[data-adult-blocked="false"]').waitFor();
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
  await adultButton(page).click();
  await page.getByRole("heading", { name: "立牌", exact: true }).waitFor();
  await page.getByText("借閱中", { exact: true }).waitFor();
  assert.equal(await page.getByText("借閱中", { exact: true }).count(), 1);
  assert.equal(await page.getByRole("link", { name: "手動出借 立牌", exact: true }).count(), 1);
});

test("公開物品借閱中時顯示正確狀態，且不提供申請借閱入口", async t => {
  const { page } = await visit(t, { path: "public-items", borrowed: true });
  const link = page.locator('a[href="/public-items/i1"]');
  await link.waitFor();
  assert.match(await link.innerText(), /借閱中/);
  await link.click();
  await adultButton(page).click();
  await page.getByRole("heading", { name: "立牌", exact: true }).waitFor();
  await page.getByText("借閱中", { exact: true }).waitFor();
  assert.equal(await page.getByText("借閱中", { exact: true }).count(), 1);
  assert.equal(await page.getByRole("link", { name: "申請借閱", exact: true }).count(), 0);
});


test("公開物品依網址與表單 username 查詢，清除後顯示全部", async t => {
  const { page } = await visit(t, { path: "public-items?username=alice" });
  await page.getByRole("link", { name: /立牌/ }).waitFor();
  assert.equal(await page.getByRole("searchbox", { name: "使用者名稱" }).inputValue(), "alice");
  await page.getByRole("searchbox", { name: "使用者名稱" }).fill("bob");
  const filtered = page.waitForRequest(req => {
    const url = new URL(req.url());
    return url.pathname === "/api/v1/items/list/public" && url.searchParams.get("username") === "bob";
  });
  await page.getByRole("button", { name: "查詢", exact: true }).click();
  await filtered;
  assert.equal(new URL(page.url()).searchParams.get("username"), "bob");
  const all = page.waitForRequest(req => {
    const url = new URL(req.url());
    return url.pathname === "/api/v1/items/list/public" && !url.searchParams.has("username");
  });
  await page.getByRole("link", { name: "顯示全部", exact: true }).click();
  await all;
  assert.equal(new URL(page.url()).searchParams.has("username"), false);
});


test("公開 API 缺少數量時仍顯示全部基本資訊欄位", async t => {
  const { page } = await visit(t, { path: "public-items/i1", missingDetails: true });
  await adultButton(page).click();
  await information(page).waitFor();
  assert.equal(await row(page, "買取價格").innerText(), "未填寫");
  assert.equal(await row(page, "持有數量").innerText(), "未提供");
  assert.equal(await row(page, "成人物品").innerText(), "是");
  for (const label of ["購買時間", "材質", "作者", "社團"]) {
    assert.equal(await row(page, label).innerText(), "未填寫");
  }
});


const coverFile = {
  name: "cover.png",
  mimeType: "image/png",
  buffer: Buffer.from("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=", "base64"),
};

test("建立步驟驗證必填與數量，返回修改保留資料且不提前呼叫 API", async t => {
  const { page, posts } = await visit(t, { path: "items/create", width: 390 });
  const next = page.getByRole("button", { name: "下一步 →", exact: true });
  await next.click();
  assert.equal(await page.getByRole("textbox", { name: "物品名稱", exact: true }).evaluate(el => el.validity.valueMissing), true);
  await page.getByRole("textbox", { name: "物品名稱", exact: true }).fill(" 相機 ");
  await page.getByRole("textbox", { name: "持有數量", exact: true }).fill("0");
  await next.click();
  await page.getByRole("alert").waitFor();
  await page.getByRole("textbox", { name: "持有數量", exact: true }).fill("1");
  assert.equal(await page.getByRole("button", { name: "減少數量" }).isDisabled(), true);
  await page.getByRole("button", { name: "增加數量" }).click();
  assert.equal(await page.getByRole("textbox", { name: "持有數量", exact: true }).inputValue(), "2");
  await next.click();
  await page.getByRole("combobox", { name: "買取幣別", exact: true }).selectOption("TWD");
  await next.click();
  assert.equal(await page.getByRole("textbox", { name: "單件買取價格", exact: true }).evaluate(el => el.validity.valueMissing), true);
  await page.getByRole("textbox", { name: "單件買取價格", exact: true }).fill("100");
  await page.getByLabel("作者", { exact: true }).fill("作者甲");
  await page.getByRole("button", { name: "上一步", exact: true }).click();
  assert.equal(await page.getByRole("textbox", { name: "持有數量", exact: true }).inputValue(), "2");
  await page.getByRole("button", { name: "略過細節，直接確認", exact: true }).click();
  await page.getByRole("heading", { name: "確認建立", exact: true }).waitFor();
  assert.match(await page.locator("form").innerText(), /作者甲/);
  assert.equal(posts.length, 0);
  assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  await page.getByRole("button", { name: "確認建立", exact: true }).click();
  await page.waitForURL("**/items/i1");
  assert.equal(posts[0].body.name, "相機");
  assert.equal(posts[0].body.quantity, 2);
  assert.equal(posts[0].body.purchasePrice, 100);
});

for (const cancelUpload of [false, true]) {
  test(`建立成功後封面失敗${cancelUpload ? "取消選圖" : "重試上傳"}不會重複建立`, async t => {
    const { page, posts, uploads } = await visit(t, { path: "items/create", failUploads: 1 });
    await page.getByRole("textbox", { name: "物品名稱", exact: true }).fill("相機");
    await page.getByRole("switch", { name: "成人物品" }).check();
    await page.locator('input[type="file"]').setInputFiles(coverFile);
    await page.locator('[data-adult-blocked="true"]').waitFor();
    await page.getByRole("button", { name: "略過細節，直接確認", exact: true }).click();
    await page.getByRole("button", { name: "確認建立", exact: true }).click();
    await page.getByRole("alert").waitFor();
    assert.match(await page.getByRole("alert").innerText(), /物品已建立，但封面上傳失敗/);
    assert.equal(await page.getByRole("button", { name: "上一步", exact: true }).isDisabled(), true);
    if (cancelUpload) {
      await page.getByRole("button", { name: "取消選取", exact: true }).click();
      await page.getByRole("button", { name: "前往物品頁面", exact: true }).click();
    } else {
      await page.getByRole("button", { name: "重試上傳並繼續", exact: true }).click();
    }
    await page.waitForURL("**/items/i1");
    assert.equal(posts.length, 1);
    assert.equal(uploads.length, cancelUpload ? 1 : 2);
  });
}

test("從手動借閱建立物品後帶回 itemId，成功後清除草稿", async t => {
  const { page, posts } = await visit(t, { path: "items/create?from=manual-loan" });
  await page.getByRole("link", { name: "取消", exact: true }).waitFor();
  assert.equal(await page.getByRole("link", { name: "取消", exact: true }).getAttribute("href"), "/orders/manual");
  await page.getByRole("textbox", { name: "物品名稱", exact: true }).fill("新相機");
  await page.getByRole("button", { name: "略過細節，直接確認", exact: true }).click();
  await page.getByRole("button", { name: "確認建立", exact: true }).click();
  await page.waitForURL("**/orders/manual?itemId=i1");
  assert.equal(posts.length, 1);
  await page.getByRole("navigation", { name: "主要導覽" }).getByRole("link", { name: "個人物品", exact: true }).click();
  await page.waitForURL("**/items");
  await page.getByRole("link", { name: /建立物品|新增物品/ }).first().click();
  await page.getByRole("textbox", { name: "物品名稱", exact: true }).waitFor();
  assert.equal(await page.getByRole("textbox", { name: "物品名稱", exact: true }).inputValue(), "");
});


for (const width of [390, 1280]) {
  test(`建立進度的兩條虛線在 ${width}px 可見且不溢出`, async t => {
    const { page } = await visit(t, { path: "items/create", width });
    const progress = page.getByRole("navigation", { name: "建立進度" });
    await progress.waitFor();
    const lines = await progress.locator('li > span[aria-hidden="true"]').evaluateAll(elements =>
      elements.map(element => ({
        style: getComputedStyle(element).borderTopStyle,
        width: element.getBoundingClientRect().width,
        height: element.getBoundingClientRect().height,
      })),
    );
    assert.equal(lines.length, 2);
    for (const line of lines) {
      assert.equal(line.style, "dashed");
      assert.ok(line.width > 0 && line.height > 0);
    }
    assert.equal(await progress.locator('[aria-current="step"]').innerText(), "1\n基本資料");
    assert.equal(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth), true);
  });
}
