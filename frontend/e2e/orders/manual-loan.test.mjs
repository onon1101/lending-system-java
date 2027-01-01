import assert from "node:assert/strict";
import { before, after, test } from "node:test";
import { chromium } from "playwright-core";
import { preview } from "vite";
import { protectedRoute } from "../support/payload-route.mjs";

let server, browser;
before(async () => {
  server = await preview({ preview: { host: "127.0.0.1", port: 4184, strictPort: false } });
  browser = await chromium.launch(process.env.CHROME_PATH
    ? { executablePath: process.env.CHROME_PATH }
    : { channel: "chrome" });
});
after(async () => {
  await browser?.close();
  await server?.close();
});

const item = {
  ownerId: "u1", ownerUsername: "測試", description: "相機組", canRequestBorrow: false,
  createdAt: "2025-01-01T00:00:00Z", updatedAt: "2025-01-02T00:00:00Z",
  itemId: "i1", name: "相機", availability: "AVAILABLE", ownedByCurrentUser: true };
const person = { borrowerId: "b1", displayName: "小陳", linked: true };

async function visit(t, { path = "orders/manual", width = 1280, reply = () => ({}) } = {}) {
  const page = await browser.newPage({ viewport: { width, height: 850 }, timezoneId: "Asia/Taipei" });
  t.after(() => page.close());
  page.setDefaultTimeout(4500);
  await page.addInitScript(() => sessionStorage.setItem("accessToken", "test-token"));
  const posts = [];
  await page.route("**/api/v1/**", route => protectedRoute(route, (req, url) => {
    const index = Number(url.searchParams.get("page"));
    const pagination = { page: index, size: 10, hasNext: index === 0 };
    let result;
    switch (url.pathname) {
      case "/api/v1/users/me": result = { data: { username: "測試" } }; break;
      case "/api/v1/items":
        result = { data: { response: pagination, items: index
          ? [{ ...item, itemId: "i2", name: "鏡頭" }]
          : [item, { ...item, itemId: "foreign", ownedByCurrentUser: false },
            { ...item, itemId: "off", availability: "UNAVAILABLE" }] } };
        break;
      case "/api/v1/items/i2":
        result = { data: { ...item, itemId: "i2", name: "鏡頭" } };
        break;
      case "/api/v1/borrowers":
        if (req.method() === "POST") {
          posts.push({ path: url.pathname, method: req.method(), body: req.postDataJSON(), headers: req.headers() });
          result = reply(posts.length);
          break;
        }
        result = { data: { ...pagination, borrowers: index
          ? [{ ...person, borrowerId: "b2", displayName: "小王" }] : [person] } };
        break;
      case "/api/v1/items/i2/cover":
        result = { data: { itemId: "i2", imageUrl: "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII=" } };
        break;
      case "/api/v1/items/i2/loan-history":
        result = { data: { entries: [], pagination: { ...pagination, hasNext: false } } };
        break;
      case "/api/v1/orders":
        result = { data: { orders: [], pagination: { ...pagination, hasNext: false } } };
        break;
      default:
        posts.push({ path: url.pathname, method: req.method(), body: req.postDataJSON(), headers: req.headers() });
        result = reply(posts.length);
    }
    return { data: {}, ...result };
  }));
  await page.goto(server.resolvedUrls.local[0] + path);
  const button = name => page.getByRole("button", { name, exact: true });
  return { page, posts, button, submit: button("確認建立借閱"), items: page.locator("#loan-item"),
    people: page.locator("#loan-borrower"), time: page.locator("#loan-time"), note: page.locator("#loan-note") };
}

test("物品詳情的圖片操作位於左欄，手動出借取消及成功後返回原物品", async t => {
  const { page, button, people, submit } = await visit(t, {
    path: "items/i2",
    reply: () => ({ status: 201, data: { orderId: "o1" } }),
  });
  await page.locator('summary[aria-label="物品操作"]').click();
  const actions = page.getByRole("navigation", { name: "物品操作" });
  const lend = actions.getByRole("link", { name: "手動出借 鏡頭" });
  const edit = actions.getByRole("button", { name: "編輯物品" });
  assert.equal(await lend.getAttribute("class"), await edit.getAttribute("class"));
  const imageButton = button("新增圖片");
  assert.ok((await imageButton.boundingBox()).x < (await page.getByRole("region", { name: "物品封面" }).boundingBox()).x);
  await imageButton.click();
  const save = button("儲存圖片");
  await save.waitFor();
  assert.equal(await imageButton.isVisible(), false);
  assert.equal(await page.getByRole("region", { name: "物品封面" }).count(), 0);
  await button("取消").click();
  await page.getByRole("region", { name: "物品封面" }).waitFor();
  await page.locator('summary[aria-label="物品操作"]').click();
  await imageButton.click();
  await page.locator('input[type="file"]').setInputFiles({
    name: "cover.png", mimeType: "image/png", buffer: Buffer.from("test"),
  });
  await save.click();
  await page.locator('summary[aria-label="物品操作"]').click();
  await button("更換圖片").waitFor();
  await page.getByRole("img", { name: "鏡頭的封面" }).waitFor();

  await lend.click();
  const back = page.getByRole("link", { name: "返回物品詳細資料" });
  assert.equal(await back.getAttribute("href"), "/items/i2");
  await page.getByRole("link", { name: "取消" }).click();
  await page.waitForURL("**/items/i2");
  await page.locator('summary[aria-label="物品操作"]').click();
  await lend.click();
  await people.selectOption("b1");
  await submit.click();
  await page.waitForURL("**/items/i2");
  await page.locator('summary[aria-label="物品操作"]').click();
  await lend.waitFor();
});

test("帶入第二頁物品、快速新增並保留表單，提交 UTC 時間後回到我的借出", async t => {
  const { page, posts, button, items, people, time, note, submit } = await visit(t, {
    path: "orders/manual?itemId=i2", width: 390,
    reply: n => ({ status: 201, data: n === 1 ? { borrowerId: "new" } : { orderId: "o1" } }),
  });
  assert.equal(await items.inputValue(), "i2");
  assert.ok(await submit.isDisabled());
  await time.fill("2025-04-03T14:30");
  await note.fill("含電池");
  await button("新增借閱者").click();
  await page.getByRole("dialog").getByRole("textbox").fill(" 小林 ");
  await button("確認新增").click();
  await page.getByRole("dialog").waitFor({ state: "hidden" });
  assert.equal(await people.inputValue(), "new");
  assert.ok(await page.evaluate(() => document.body.scrollWidth <= innerWidth));
  await submit.click();
  await page.waitForURL("**/orders?role=lender");
  assert.equal(await button("我的借出").getAttribute("aria-pressed"), "true");
  assert.deepEqual(posts.map(p => p.path), ["/api/v1/borrowers", "/api/v1/orders/manual"]);
  assert.deepEqual(posts[0].body, { displayName: "小林" });
  assert.equal(posts[1].method, "POST");
  assert.equal(posts[1].headers.authorization, "Bearer test-token");
  assert.notEqual(posts[0].headers["idempotency-key"], posts[1].headers["idempotency-key"]);
  assert.deepEqual(posts[1].body, { itemId: "i2", borrowerId: "new",
    borrowedAt: "2025-04-03T06:30:00.000Z", returnedAt: null, note: "含電池" });
});

test("排除非本人及不可借物品，分頁可選，限制未來時間與備註長度", async t => {
  const { page, posts, items, people, button, time, note, submit } = await visit(t);
  await items.waitFor();
  assert.equal(await items.locator("option").count(), 2);
  await button("載入更多出借物品").click();
  await items.selectOption("i2");
  await button("載入更多借閱者").click();
  await people.selectOption("b2");
  await time.fill("2099-01-01T12:00");
  await submit.click();
  assert.ok(await time.evaluate(el => el.validity.rangeOverflow));
  assert.equal(posts.length, 0);
  assert.equal(await note.getAttribute("maxlength"), "2000");
  await button("設為現在").click();
  await submit.click();
  await page.waitForURL("**/orders?role=lender");
  assert.equal(posts[0].body.borrowerId, "b2");
});

test("失敗重試保留操作識別碼，變更內容換鍵，顯示衝突及權限錯誤", async t => {
  const { page, posts, items, people, time, note, submit } = await visit(t, {
    reply: n => [
      { status: 503 },
      { status: 409, errorCode: "Order.Manual.HistoryOverlap" },
      { status: 409, errorCode: "Order.Manual.ActiveLoanExists" },
      { status: 403 },
    ][n - 1],
  });
  await items.selectOption("i1");
  await people.selectOption("b1");
  await time.fill("");
  for (const message of ["建立借閱紀錄失敗", "紀錄重疊", "進行中的借閱", "權限"]) {
    if (posts.length === 2) await note.fill("補登");
    await submit.click();
    await page.getByRole("alert").filter({ hasText: message }).waitFor();
  }
  assert.equal(posts[0].body.borrowedAt, null);
  const keys = posts.map(p => p.headers["idempotency-key"]);
  assert.ok(keys[0] && keys[2]);
  assert.equal(keys[0], keys[1]);
  assert.notEqual(keys[1], keys[2]);
});

test("個人物品列表移除手動出借入口，從我的借出建立借閱", async t => {
  const { page, items, button } = await visit(t, { path: "items" });
  await page.getByText("相機", { exact: true }).first().waitFor();
  assert.equal(await page.getByRole("link", { name: /手動出借/ }).count(), 0);
  await page.goto(server.resolvedUrls.local[0] + "orders");
  await button("我的借入").click();
  const link = page.getByRole("link", { name: "手動建立借閱" });
  assert.equal(await link.count(), 0);
  await button("我的借出").click();
  await link.click();
  assert.equal(await items.inputValue(), "");
});

test("物品詳情可直接帶入出借物品，載入下一頁不重複顯示", async t => {
  const { page, items, button } = await visit(t, { path: "items/i2" });
  await page.locator('summary[aria-label="物品操作"]').click();
  await page.getByRole("link", { name: "手動出借 鏡頭" }).click();
  assert.equal(await items.inputValue(), "i2");
  await button("載入更多出借物品").click();
  await button("載入更多出借物品").waitFor({ state: "hidden" });
  assert.equal(await items.locator('option[value="i2"]').count(), 1);
});

test("選單圖示、文字、狀態與箭頭各自保留空間", async t => {
  const { page, items, people } = await visit(t);
  await items.selectOption("i1");
  await people.selectOption("b1");
  for (const width of [390, 1400]) {
    await page.setViewportSize({ width, height: 900 });
    for (const field of [items, people]) {
      const valid = await field.evaluate(select => {
        const style = getComputedStyle(select);
        const box = select.getBoundingClientRect();
        const [icon, badge, arrow] = Array.from(select.parentElement.children)
          .slice(1).map(node => node.getBoundingClientRect());
        return style.appearance === "none" &&
          icon.right < box.left + parseFloat(style.paddingLeft) &&
          box.right - parseFloat(style.paddingRight) <= badge.left &&
          badge.right < arrow.left && arrow.right <= box.right;
      });
      assert.ok(valid, `選單布局錯誤，視窗寬度 ${width}`);
    }
  }
});
