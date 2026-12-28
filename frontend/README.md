# sv

Everything you need to build a Svelte project, powered by [`sv`](https://github.com/sveltejs/cli).

## Creating a project

If you're seeing this, you've probably already done this step. Congrats!

```sh
# create a new project
npx sv create my-app
```

To recreate this project with the same configuration:

```sh
# recreate this project
npx sv@0.17.0 create --template minimal --types ts --no-install frontend
```

## Developing

Once you've created a project and installed dependencies with `npm install` (or `pnpm install` or `yarn`), start a development server:

```sh
npm run dev

# or start the server and open the app in a new browser tab
npm run dev -- --open
```

## Building

To create a production version of your app:

```sh
npm run build
```

You can preview the production build with `npm run preview`.

> To deploy your app, you may need to install an [adapter](https://svelte.dev/docs/kit/adapters) for your target environment.

### 借閱者管理瀏覽器測試

在 frontend 目錄執行 `npm ci` 和 `npm test`。測試會先建置前端，再啟動本機預覽，
使用 Playwright Core 操作已安裝的 Google Chrome。也可透過環境變數
`CHROME_PATH` 指定 Chromium 執行檔。測試攔截 API 請求並回傳模擬資料，無須啟動後端。
