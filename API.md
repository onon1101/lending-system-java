# API 路徑與稽核

所有業務 API 使用 `/api/v1`。這次重構會移除舊路徑，前後端須一起部署。
資源識別碼放在 path；物品更新、刪除與借閱者更新不再從 body 接收識別碼。

| 方法 | 路徑 | 用途 |
| --- | --- | --- |
| POST | `/users` | 註冊，成功回傳 201 |
| GET | `/users/me` | 目前使用者 |
| PUT | `/users/me/avatar` | 替換頭像 |
| GET | `/items` | 自己的物品列表 |
| POST | `/items` | 建立物品 |
| GET | `/items/{itemId}` | 自己的物品詳細資訊 |
| PUT | `/items/{itemId}` | 完整替換可編輯物品資訊；選填欄位可清除 |
| DELETE | `/items/{itemId}` | 封存物品；不需要 request body，回傳 200 與結果 |
| POST | `/items/{itemId}/sell` | 標記售出 |
| PUT | `/items/{itemId}/cover` | 替換單一封面，multipart |
| POST | `/items/{itemId}/images` | 新增多張圖片，multipart |
| GET | `/items/{itemId}/loan-history` | 物品借閱歷史 |
| GET | `/public/items` | 公開物品列表 |
| GET | `/public/items/{itemId}` | 公開物品詳細資訊 |
| GET | `/borrowers` | 借閱者列表 |
| POST | `/borrowers` | 建立借閱者 |
| PATCH | `/borrowers/{borrowerId}` | 修改 displayName |
| PUT | `/borrowers/{borrowerId}/account` | 關聯帳號 |
| GET | `/orders` | 我的借入／借出紀錄 |
| POST | `/orders` | 建立借閱申請 |
| POST | `/orders/manual` | 建立手動借閱紀錄 |
| POST | `/orders/{orderId}/approve` | 核准申請 |
| POST | `/orders/{orderId}/reject` | 拒絕申請 |
| POST | `/orders/{orderId}/cancel` | 取消申請 |
| POST | `/orders/{orderId}/borrow` | 確認借出 |
| POST | `/orders/{orderId}/return` | 確認歸還 |
| POST | `/auth/login` | 登入 |
| POST | `/auth/logout` | 登出並撤銷 Refresh Token |
| POST | `/auth/refresh` | 輪替 Refresh Token |
| POST | `/auth/forgot-password` | 請求密碼重設信 |
| POST | `/auth/reset-password` | 重設密碼 |
| POST | `/auth/email-verification/confirm` | 驗證 Email |
| POST | `/auth/email-verification/resend` | 重寄驗證信 |
| GET | `/security/payload-config` | 傳輸設定 |

`PUT /items/{itemId}` 的 body 維持完整物品欄位，但移除 `itemId`。
新增選填 `availability`，僅接受 `"AVAILABLE"`（可用）與 `"UNAVAILABLE"`（不可用）；
省略或傳入 `null` 保留原狀態。只有目前為可用或不可用的物品可以切換，
借閱中、已賣出、已封存的物品不能透過此欄位改變狀態。
例如：`{ "name": "相機", "description": "", "quantity": 1, "isAdult": false, "availability": "UNAVAILABLE" }`。
其他可編輯欄位仍依完整更新規則處理。更新時會比對讀取時的物品狀態，
若期間發生出借、出售或封存，更新不會覆蓋新的狀態。
`PATCH /borrowers/{borrowerId}` 的 body 為 `{ "displayName": "新名稱" }`。
既有要求 `Idempotency-Key` 的 API 繼續要求該 header。

建立集合資源使用 POST；完整替換使用 PUT；局部欄位修改使用 PATCH；刪除使用 DELETE。
核准、拒絕、借出與歸還是有前置條件的業務操作，繼續使用 POST。
登入失敗回傳 401，登入次數過多回傳 429，Refresh Token 無效回傳 401；
註冊衝突回傳 409，無效註冊、密碼重設與 Email 驗證請求回傳 400。
成功與失敗回應仍使用既有 ApiResponse envelope，`code` 與 HTTP status 一致。

## AuditLog

沿用既有 `AuditEvent → AuditLogger → SecurityLogAuditSink`，輸出至 `SECURITY_AUDIT` logger。
既有 command policy 保留；其他 reactive 寫入操作使用 `@AuditedOperation`。
涵蓋帳號／密碼／Email 驗證、登入紀錄、Token 建立／輪替／撤銷、物品建立／更新／封存／售出、
封面／圖片／頭像、借閱者建立／更新／關聯／自動解析，以及借閱申請與各狀態轉換。
同一業務操作內的物品狀態、角色配置及冪等性資料寫入由該操作的稽核涵蓋。

新操作稽核記錄事件、SUCCESS／REJECTED／ERROR、操作者與明確指定的目標識別碼；
識別資料交由既有 AuditLogger 編碼。保留 requestId、clientIp 的 Reactor context，
不記錄完整 command、密碼、Token、圖片內容、私人備註或例外訊息。
多張圖片逐張稽核，保留部分成功與失敗的結果。
空回傳的登出操作也會記錄；參與外層交易的成功事件等提交後才發布，回滾不發布成功事件。

這是應用程式操作稽核，沿用現有日誌儲存方式；沒有新增資料庫 audit 表、outbox 或逐 SQL 的 CDC。
