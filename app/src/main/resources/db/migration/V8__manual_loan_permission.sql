-- ============================================================
-- V8 - Manual Loan Permission
-- ============================================================

-- ============================================================
-- 1. 新增手動借閱權限
-- ============================================================

INSERT INTO app_auth.permissions (
    code,
    name
)
VALUES (
           'order:manual:owned-item',
           '手動登記自己物品的借閱紀錄'
       );


-- ============================================================
-- 2. 將權限授予一般會員
-- ============================================================

INSERT INTO app_auth.role_permissions (
    role_id,
    permission_id
)
SELECT
    r.id,
    p.id
FROM app_auth.roles r
         CROSS JOIN app_auth.permissions p
WHERE r.code = 'MEMBER'
  AND p.code = 'order:manual:owned-item';
