# 應用程式部署

反向代理、TLS 憑證及續期由獨立 LXC 管理。專案只啟動 backend 與 frontend。

## 環境設定

部署腳本預設讀取 `~/.env`，可透過 `DEPLOY_ENV_FILE` 指定其他檔案。
GitHub Actions 會將 `~/.env` 複製到專案 `.env`；手動部署也必須讓兩者使用相同設定。

```dotenv
FRONTEND_ORIGIN=https://daki.onon1101.org
APP_BIND_ADDRESS=0.0.0.0
BACKEND_PORT=8080
FRONTEND_PORT=3000
RUSTFS_ENDPOINT=https://rustfs.onon1101.org
```

`APP_BIND_ADDRESS` 可設為應用程式主機的內網 IP。主機防火牆只允許代理 LXC 存取 3000、8080；路由器不對外轉發這兩個連接埠。
`RUSTFS_ENDPOINT` 同時供後端連線與產生圖片簽名網址使用，因此後端與瀏覽器都必須能存取此 HTTPS 位址。

## 部署與更新

```sh
install -m 600 ~/.env .env
python3 scripts/deploy.py
```

腳本檢查外部服務，建置前後端並移除已不在 Compose 內的舊容器。
既有憑證 volume 不會被刪除；不要使用 `docker compose down -v`。

## 外部代理需求

- 公網 TCP 80、443 統一轉發到代理 LXC。
- `daki.onon1101.org`：`/api/` 保留原路徑轉發至應用主機 8080，其餘轉發至 3000。
- `rustfs.onon1101.org`：轉發至 RustFS 主機 9000，保留原始 Host、路徑與查詢參數。
- 兩個網域都指向入口公網 IP，憑證在代理 LXC 申請並續期。

## 驗證

從代理 LXC 測試應用主機的 3000、8080 以及 RustFS 主機的 9000 是否可連線，再驗證兩個 HTTPS 網域。
