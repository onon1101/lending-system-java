import assert from "node:assert/strict";
import { test } from "node:test";
import { chromium } from "playwright-core";
import { preview } from "vite";
import { protectedRoute } from "../support/payload-route.mjs";

test("必要資料完成前隱藏整頁，成功與失敗都會解除載入", async () => {
  const server = await preview({ preview: { host: "127.0.0.1", port: 0 } });
  const browser = await chromium.launch(process.env.CHROME_PATH
    ? { executablePath: process.env.CHROME_PATH } : { channel: "chrome" });
  try {
    for (const failed of [false, true]) {
      const page = await browser.newPage();
      const errors = [];
      page.on("pageerror", error => errors.push(error.message));
      let release;
      const pending = new Promise(resolve => { release = resolve; });
      await page.addInitScript(() => sessionStorage.setItem("accessToken", "test-token"));
      await page.route("**/api/**", route => protectedRoute(route, async (_, url) => {
        if (url.pathname.endsWith("/users/me")) return { data: { username: "測試" } };
        await pending;
        return failed ? { status: 500 } : { data: { borrowers: [], page: 0, size: 10, hasNext: false } };
      }));
      await page.goto(server.resolvedUrls.local[0] + "borrowers");
      await page.locator("[aria-busy=true] > [aria-hidden=true]").waitFor();
      assert.equal(await page.getByRole("status").count(), 0);
      assert.equal(await page.getByRole("heading", { name: "借閱者管理" }).isVisible(), false);
      release();
      await page.getByRole("heading", { name: "借閱者管理" }).waitFor();
      assert.equal(await page.getByText("正在載入內容…").count(), 0);
      if (failed) await page.getByRole("button", { name: "重新載入" }).waitFor();
      assert.deepEqual(errors, []);
      await page.close();
    }
  } finally {
    await browser.close();
    await server.close();
  }
});
