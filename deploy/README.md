# Docker Compose 正式前端部署

在專案根目錄的 `.env` 設定 `FRONTEND_ORIGIN` 為瀏覽器實際使用的完整網址（不含結尾斜線），以及 `NGINX_PORT`（預設 80）。對外連接埠不是預設值時，網址需包含連接埠。

執行：

```sh
docker compose up -d --build --remove-orphans
```

前端映像使用多階段建置：建置階段安裝開發依賴並執行 `npm run build`；執行階段僅保留正式依賴及產物，以非 root 使用者執行 `node build`。修改前端後需重新建置映像。

Nginx 是唯一對外入口，`/api/` 原路徑轉送至 `backend:8080`，其他路徑轉送至 `frontend:3000`。前後端不再直接發布主機連接埠，也不再共用 network namespace。原 `BACKEND_PORT`、`FRONTEND_PORT` 不再控制對外入口。

此設定提供 HTTP，尚未配置 TLS 憑證。若前方已有 HTTPS 代理，`FRONTEND_ORIGIN` 應設為外部 HTTPS 網址；若直接對外提供 HTTPS，需另外配置 Nginx 憑證、443 監聽與 Compose 連接埠。

後端仍沿用既有 Maven 容器啟動流程。環境檔不會被複製進前端映像。
