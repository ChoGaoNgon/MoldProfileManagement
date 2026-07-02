-- // permission_manage_rename
-- Hợp nhất 2 key trùng nghĩa: RBAC_MANAGE (đang gate 8 route admin + gán ADMIN)
-- và permission.manage (seed 20260626000000, mồ côi). Rẻ vì route_permissions/
-- role_permissions/user_permissions tham chiếu permission_id: chỉ cần xóa row mồ côi
-- rồi UPDATE code của row RBAC_MANAGE — mọi gán quyền cũ tự đi theo id.

-- 1. Dọn row permission.manage mồ côi (phòng hờ có tham chiếu thủ công thì gỡ luôn —
--    row này chưa từng được seed vào role/route nào).
DELETE FROM role_permissions  WHERE permission_id = (SELECT permission_id FROM permissions WHERE permission_code='permission.manage');
DELETE FROM user_permissions  WHERE permission_id = (SELECT permission_id FROM permissions WHERE permission_code='permission.manage');
DELETE FROM route_permissions WHERE permission_id = (SELECT permission_id FROM permissions WHERE permission_code='permission.manage');
DELETE FROM permissions WHERE permission_code='permission.manage';

-- 2. Rename RBAC_MANAGE → permission.manage (route/role/grant cũ giữ nguyên qua permission_id).
UPDATE permissions
   SET permission_code = 'permission.manage',
       permission_name = 'Cấu hình quyền người dùng',
       category        = 'Hệ thống'
 WHERE permission_code = 'RBAC_MANAGE';

-- //@UNDO
UPDATE permissions
   SET permission_code = 'RBAC_MANAGE',
       permission_name = 'Manage RBAC route/user permissions',
       category        = NULL
 WHERE permission_code = 'permission.manage';

INSERT INTO permissions (permission_code, permission_name, category, created_by, updated_by)
SELECT 'permission.manage', 'Cấu hình quyền người dùng', 'Hệ thống', 'system', 'system'
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permission_code = 'permission.manage');
