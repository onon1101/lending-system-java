INSERT INTO app_auth.permissions (code, name)
VALUES
    ('borrower:create', '建立借閱者'),
    ('borrower:read:own', '查看自己的借閱者名單'),
    ('borrower:update:own', '修改自己的借閱者資料');

INSERT INTO app_auth.role_permissions (role_id, permission_id)
SELECT r.id,
       p.id
FROM app_auth.roles AS r
         CROSS JOIN app_auth.permissions AS p
WHERE r.code = 'MEMBER'
  AND p.code IN (
                 'borrower:create',
                 'borrower:read:own',
                 'borrower:update:own'
    );

SET SCHEMA_SEARCH_PATH PUBLIC;
