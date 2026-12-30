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
RUSTFS_BUCKET_NAME=lending-system
```

`APP_BIND_ADDRESS` 可設為應用程式主機的內網 IP。主機防火牆只允許代理 LXC 存取 3000、8080；路由器不對外轉發這兩個連接埠。
`RUSTFS_ENDPOINT` 供後端存取 RustFS。圖片回傳固定、無簽名的 URL，預設為 `${RUSTFS_ENDPOINT}/${RUSTFS_BUCKET_NAME}/<object-key>`。
可設定 `RUSTFS_PUBLIC_BASE_URL=https://cdn.onon1101.org` 切換公開圖片網址；此 base URL 必須包含 CDN 所需的路徑（若 origin 未對應 bucket，需包含 `/lending-system`）。
RustFS 或 CDN origin 必須允許讀取 `lending-system/items/*`；應用程式不會自動變更 bucket policy。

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

## API payload 加密

Production 的所有 `/api/**` 業務請求與回應使用 JWE；公鑰設定 endpoint
`GET /api/v1/security/payload-config` 與 CORS OPTIONS 不加密。健康檢查、Swagger、
前端靜態資源及 RustFS 公開圖片網址維持各自的傳輸方式。HTTPS 仍為必要條件。
URL、query string、HTTP status 與 headers 不在加密 body 內，勿在其中放入敏感資料。

後端預設啟用加密，只有單獨的 `dev` 或 `test` profile 能關閉。
Compose 使用 `production`；production 前端 build 也會拒絕明文降級。
本機請使用後端 `dev` profile 與 `npm run dev`，不要以 production 前端搭配明文後端。

### 建立與掛載金鑰

在部署主機執行一次（需 Node 與 frontend dependencies）：

```sh
cd frontend
npm ci
mkdir -p "$HOME/.config/lending-system"
chmod 700 "$HOME/.config/lending-system"
node scripts/generate-payload-key.mjs "$HOME/.config/lending-system/payload-private.jwk"
```

將以下設定加入部署的 `~/.env`；使用部署主機的實際絕對路徑：

```dotenv
PAYLOAD_PRIVATE_JWK_HOST_FILE=/home/deploy/.config/lending-system/payload-private.jwk
PAYLOAD_MAX_BODY_BYTES=8388608
PAYLOAD_MAX_WIRE_BYTES=16777216
```

Compose 將此檔案作為唯讀 secret 掛載至 `/run/secrets/payload_private_jwk`。
直接啟動 JAR 時，改設 `PAYLOAD_PRIVATE_JWK_FILE` 為該執行環境內的私鑰路徑。
金鑰產生器使用 3072-bit RSA、隨機 kid、0600 權限，拒絕覆寫既有檔案；私鑰不會輸出到終端。
所有 backend replicas 必須讀取相同的有效金鑰與共用 Redis。

### 傳輸與限制

- JSON 與 multipart 都先序列化，再以 RSA-OAEP-256 / A256GCM JWE 傳送；既有 Controller 收到還原後的原始 body。
- GET / HEAD 沒有 HTTP body，單次 JWE 放在 `X-Payload-Envelope`。代理須允許此 header（預留至少 4 KiB）。
- 每次請求生成隨機 responseKey，以 `dir` / A256GCM 加密成功、業務錯誤及 JWT 拒絕回應。
- method、原始 path/query、Authorization、Idempotency-Key 與 requestId 均在 envelope 中驗證。
- 接受過去 60 秒／未來 10 秒的時間戳，主機須同步時間。Redis 以 SET NX + 120 秒 TTL 阻擋重播；故障時回 503，拒絕執行。
- Redis 不保存 payload 或明文加密金鑰。重啟、eviction 或故障切換可能遺失重播紀錄，既有資料庫冪等機制仍須保留。
- 前端重試會生成新的 requestId 與 responseKey；同一業務操作保留原 Idempotency-Key。金鑰設定快取 60 秒，不自動重送寫入請求。
- 預設解密後的單一 request / response 上限 8 MiB，加密 request 上限 16 MiB；multipart 的上限包含整批檔案與 boundary。原本單檔 5 MiB 限制仍適用；批次上傳可依記憶體容量調整 aggregate 上限。
- 加密會緩衝 body，這個 transport 不支援 SSE 或無界串流。若未來增加串流 API，必須另訂傳輸協定。
- 204 / 304 / HEAD 遵守 HTTP 的無 body 規則；無法解密的 request 只回傳通用錯誤，不提供業務資料。
- 代理 body limit 建議至少 16 MiB；停用 API 快取與 request/response body 記錄，遮蔽 Authorization、X-Payload-Envelope 及 token。

### 金鑰輪替

先將新私鑰加入每個 backend 的 `PAYLOAD_PREVIOUS_PRIVATE_JWK_FILES`（逗號分隔容器內路徑，
檔案須另以唯讀 volume 掛載），此階段仍發布舊公鑰。待所有 replicas 都可解密新金鑰後，
將新金鑰設為 active 的 `PAYLOAD_PRIVATE_JWK_FILE`，並將舊私鑰保留在 previous 清單。
active 與 previous 的 kid 不得重複。這兩個階段避免 rolling deployment 中的新舊節點無法互通。
保留舊金鑰至少 5 分鐘，涵蓋前端公鑰快取、請求時間窗與進行中的請求，再移除舊私鑰。
Compose 預設 active 路徑固定為 `/run/secrets/payload_private_jwk`，輪替時更新其 host secret 檔案路徑並重建 backend 容器。

### 驗證

```sh
sh mvnw -pl app -am install -DskipTests
sh mvnw -pl app test -Dtest=PayloadWebFilterTests,PayloadApiIntegrationTests
npm --prefix frontend run check
npm --prefix frontend test
```

後端有獨立 JWE / Redis 防重播測試；既有 business integration tests 在 test profile 下使用明文。
前端 Playwright 測試使用臨時 RSA 金鑰，透過 production 加解密路徑驗證既有操作。
