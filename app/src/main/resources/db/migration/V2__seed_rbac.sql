-- Permission codes are maintained by migrations and application code.
INSERT INTO roles (code, name, description, system_role)
VALUES
    ('MEMBER', '一般會員', '使用物品與借用功能', TRUE),
    ('ADMIN', '系統管理員', '管理角色、授權與帳號狀態', TRUE);

INSERT INTO permissions (code, name)
VALUES
    ('item:read', '查看可見物品'),
    ('item:create', '建立物品'),
    ('item:update:own', '修改自己的物品'),
    ('item:delete:own', '刪除自己的物品'),
    ('item:media:manage:own', '管理自己的物品圖片與封面'),
    ('item:history:read:own', '查看自己的物品借用紀錄'),
    ('order:create', '建立借用訂單'),
    ('order:read:related', '查看自己參與的訂單'),
    ('order:approve:owned-item', '核准自己物品的訂單'),
    ('order:reject:owned-item', '拒絕自己物品的訂單'),
    ('order:cancel:related', '依當事人規則取消訂單'),
    ('order:borrow:related', '依當事人規則執行領取'),
    ('order:return:related', '依當事人規則執行歸還'),
    ('permission:read', '查看權限目錄'),
    ('role:read', '查看角色'),
    ('role:create', '建立角色'),
    ('role:update', '修改角色資料'),
    ('role:delete', '刪除角色'),
    ('role:permission:assign', '設定角色權限'),
    ('user:read', '查看使用者管理資料'),
    ('user:role:assign', '設定使用者角色'),
    ('user:status:update', '修改使用者帳號狀態');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.code = 'MEMBER'
  AND p.code IN (
      'item:read',
      'item:create',
      'item:update:own',
      'item:delete:own',
      'item:media:manage:own',
      'item:history:read:own',
      'order:create',
      'order:read:related',
      'order:approve:owned-item',
      'order:reject:owned-item',
      'order:cancel:related',
      'order:borrow:related',
      'order:return:related'
  );

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.code = 'ADMIN'
  AND p.code IN (
      'permission:read',
      'role:read',
      'role:create',
      'role:update',
      'role:delete',
      'role:permission:assign',
      'user:read',
      'user:role:assign',
      'user:status:update'
  );

-- One-time backfill only. Registration must assign MEMBER separately.
-- Account status remains an independent authorization requirement.
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
CROSS JOIN roles r
WHERE r.code = 'MEMBER';

-- ADMIN is deliberately assigned through a separate bootstrap process.
