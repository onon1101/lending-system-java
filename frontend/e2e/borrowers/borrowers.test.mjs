import assert from "node:assert/strict";
import { before, after, test } from "node:test";
import { chromium } from "playwright-core";
import { preview } from "vite";
import { protectedRoute } from "../support/payload-route.mjs";

let server, browser;
before(async () => {
  server = await preview({ preview: { host: "127.0.0.1", port: 0 } });
  browser = await chromium.launch(process.env.CHROME_PATH
    ? { executablePath: process.env.CHROME_PATH }
    : { channel: "chrome" });
});
after(async () => {
  await browser?.close();
  await server?.close();
});

const person = {
  borrowerId: "b1", displayName: "小陳", linked: false,
  createdAt: "2026-01-02T00:00:00Z", updatedAt: "2026-01-02T00:00:00Z",
};

async function visit(t, respond, width = 1280) {
  const page = await browser.newPage({ viewport: { width, height: 850 } });
  t.after(() => page.close());
  page.setDefaultTimeout(5000);
  await page.addInitScript(() => sessionStorage.setItem("accessToken", "test-token"));
  await page.route("**/api/**", route => protectedRoute(route, (request, url) =>
    url.pathname.endsWith("/whoami")
      ? { data: { username: "測試" } }
      : respond(request, url),
  ));
  await page.goto(server.resolvedUrls.local[0] + "borrowers");
  const button = (name) => page.getByRole("button", { name, exact: true });
  return { page, button, input: page.getByRole("textbox") };
}

function list(borrowers, page = 0, hasNext = false) {
  return { data: { borrowers, page, size: 10, hasNext } };
}

test("載入失敗可重試，分頁從零開始，已關聯者不顯示關聯按鈕", async (t) => {
  const pages = [];
  const { page, button } = await visit(t, (_, url) => {
    const index = Number(url.searchParams.get("page"));
    pages.push(url.search);
    if (pages.length === 1) return { status: 500 };
    return index === 0 ? list([person], 0, true) : list([{ ...person, linked: true }], 1);
  });
  await button("重新載入").click();
  await button("下一頁").click();
  await page.getByText("第 2 頁").waitFor();
  assert.equal(await button("下一頁").isDisabled(), true);
  assert.equal(await button("關聯 小陳 的帳號").count(), 0);
  await button("上一頁").click();
  await page.getByText("第 1 頁").waitFor();
  assert.deepEqual(pages, [0, 0, 1, 0].map(i => `?page=${i}&size=10`));
});

test("新增重送沿用操作識別碼，修改名稱後重新載入", async (t) => {
  const posts = [];
  let borrowers = [];
  const { page, button, input } = await visit(t, (req, url) => {
    if (req.method() === "GET") return list(borrowers);
    posts.push({ path: url.pathname, body: req.postDataJSON(), headers: req.headers() });
    if (posts.length === 1) return { status: 503 };
    borrowers = [{ ...person, ...req.postDataJSON() }];
    return { data: borrowers[0] };
  });
  await page.getByText(/尚無借閱者/).waitFor();
  await button("新增借閱者").click();
  await input.fill("  ");
  assert.equal(await button("確認新增").isDisabled(), true);
  await input.fill(" 小陳 ");
  await button("確認新增").click();
  await page.getByRole("alert").waitFor();
  await button("確認新增").click();
  await button("編輯 小陳").click();
  assert.equal(await input.inputValue(), "小陳");
  await input.fill("小王");
  await button("儲存變更").click();
  await button("編輯 小王").waitFor();
  const keys = posts.map(p => p.headers["idempotency-key"]);
  assert.ok(keys[0] && keys[2]);
  assert.equal(keys[0], keys[1]);
  assert.notEqual(keys[0], keys[2]);
  assert.equal(posts[0].headers.authorization, "Bearer test-token");
  assert.equal(posts[0].path, "/api/v1/borrowers/create");
  assert.deepEqual(posts[0].body, { displayName: "小陳" });
  assert.equal(posts[2].path, "/api/v1/borrowers/update");
  assert.deepEqual(posts[2].body, { borrowerId: "b1", displayName: "小王" });
});

test("手機版關聯衝突可修正，成功接受空資料回應", async (t) => {
  let linked = false;
  const requests = [];
  const { page, button, input } = await visit(t, (req, url) => {
    if (req.method() === "GET") return list([{ ...person, linked }]);
    requests.push([req.method(), url.pathname, req.postDataJSON()]);
    if (requests.length === 1) return { status: 409, errorCode: "Borrower.LinkConflict" };
    linked = true;
    return { data: null };
  }, 390);
  await button("關聯 小陳 的帳號").click();
  await input.fill("u1");
  await button("確認關聯").click();
  await page.getByText(/已有其他關聯/).waitFor();
  await input.fill("u2");
  await button("確認關聯").click();
  await page.getByText("已關聯", { exact: true }).waitFor();
  assert.deepEqual(requests[1], ["PUT", "/api/v1/borrowers/b1/account", { userId: "u2" }]);
  assert.equal(await page.evaluate(() => document.body.scrollWidth <= innerWidth), true);
});


test("彈窗關閉動畫結束前保留原生模態、背景鎖定，結束後返回焦點", async (t) => {
  const { page, button } = await visit(t, () => list([]));
  await button("新增借閱者").click();
  const dialog = page.getByRole("dialog");
  await dialog.waitFor();
  await page.waitForFunction(() => !document.querySelector('dialog').getAnimations().length);
  assert.equal(await dialog.evaluate(node => node.matches(':modal')), true);
  assert.equal(await page.evaluate(() => document.body.style.overflow), "hidden");

  await page.keyboard.press("Escape");
  assert.equal(await dialog.evaluate(node => node.matches(':modal')), true);
  assert.equal(await page.evaluate(() => document.body.style.overflow), "hidden");
  await dialog.waitFor({ state: "detached" });
  assert.equal(await page.evaluate(() => document.body.style.overflow), "");
  assert.equal(await button("新增借閱者").evaluate(node => node === document.activeElement), true);
});

test("手機側邊欄支援滑入、Esc 關閉、重新開啟與減少動態效果", async (t) => {
  const { page, button } = await visit(t, () => list([]), 390);
  await button("開啟側邊欄").click();
  const dialog = page.getByRole("dialog", { name: "側邊欄" });
  await dialog.waitFor();
  await page.waitForFunction(() => !document.querySelector('dialog').getAnimations().length);
  assert.equal(await dialog.evaluate(node => node.matches(':modal')), true);
  await page.keyboard.press("Escape");
  assert.equal(await dialog.evaluate(node => node.matches(':modal')), true);
  await dialog.waitFor({ state: "detached" });
  assert.equal(await page.evaluate(() => document.body.style.overflow), "");
  assert.equal(await button("開啟側邊欄").evaluate(node => node === document.activeElement), true);

  await page.emulateMedia({ reducedMotion: "reduce" });
  await button("開啟側邊欄").click();
  await dialog.waitFor();
  assert.equal(await dialog.evaluate(node => node.getAnimations().length), 0);
  await button("關閉側邊欄").click();
  await dialog.waitFor({ state: "detached" });
  assert.equal(await page.evaluate(() => document.body.style.overflow), "");
});
