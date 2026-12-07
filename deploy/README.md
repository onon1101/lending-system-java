# Docker Compose 與 Let's Encrypt HTTPS

正式網址預設為 `https://daki.onon1101.org`。

## 首次部署

1. Cloudflare 將 `daki.onon1101.org` 指向可連入 OpenWrt 的公網 IP（可用 CNAME 跟隨既有 DDNS 網域）。首次部署先使用 DNS only；若有 AAAA 紀錄，其 IPv6 也必須能連入本服務。
2. OpenWrt 將 WAN TCP 80 轉發至 `10.40.0.210:80`，WAN TCP 443 轉發至 `10.40.0.210:443`。主機防火牆也需放行。若上游還有路由器，需同樣轉發；CGNAT 無法只靠此轉發提供入站連線。
3. 根目錄 `.env` 設定：

```dotenv
TLS_DOMAIN=daki.onon1101.org
FRONTEND_ORIGIN=https://daki.onon1101.org
NGINX_PORT=80
NGINX_HTTPS_PORT=443
RESET_PASSWORD_URL=https://daki.onon1101.org/reset-password
EMAIL_VALIDATION_URL=https://daki.onon1101.org/validate-email
```

Compose 直接使用 `https://${TLS_DOMAIN}` 作為前端 `ORIGIN`。`FRONTEND_ORIGIN` 保留供其他部署方式使用；變更網域時也要同步修改郵件頁面網址。此部署使用標準外部 80/443 連接埠。

4. 在部署主機的專案根目錄執行，以真實聯絡信箱取代範例。此指令會同意 Let's Encrypt 服務條款並申請正式憑證：

```sh
sh scripts/init-https.sh your-email@example.com
```

腳本建置前端並啟動應用程式及 Nginx，使用 Certbot webroot 申請憑證，成功後重啟 Nginx 啟用 HTTPS，並啟動續期容器。簽發前 Nginx 只監聽 HTTP，避免缺少憑證造成啟動失敗。HTTP 的 ACME 驗證路徑直接提供檔案，其餘請求導向 HTTPS。首次簽發失敗時，修正 DNS / 連接埠後重新執行即可；憑證取得前 HTTPS 尚不可用。

## 日常更新

```sh
docker compose -f compose.yml up -d --build --remove-orphans
```

前端採多階段建置，正式執行階段以非 root 使用者執行 `node build`。Nginx 是唯一對外入口，`/api/` 保留原路徑轉送至 `backend:8080`，其餘轉送至 `frontend:3000`。原 `BACKEND_PORT`、`FRONTEND_PORT` 不再控制對外入口。後端維持既有 Maven 啟動流程。

## 自動續期與保存

Certbot 每 12 小時檢查一次，僅在憑證需要續期時更新。Nginx 每 60 秒偵測憑證檔案變更，成功載入設定後 reload。續期失敗會輸出容器日誌並於下次重試。HTTP-01 首次簽發及日後續期都需要公網可連入 TCP 80，請持續保留轉發。

憑證與帳號私鑰保存在 `letsencrypt` Docker volume；ACME 驗證檔案保存在 `acme_webroot` volume。一般重建容器不會刪除憑證。請備份憑證 volume，勿使用 `docker compose down -v` 清除正式憑證。

可查看簽發及服務日誌：

```sh
docker compose -f compose.yml logs --tail=100 certbot nginx
```

目前未在開發電腦執行建置、驗證或對正式網域申請憑證。簽發需於能接受上述公網流量的部署主機執行。
