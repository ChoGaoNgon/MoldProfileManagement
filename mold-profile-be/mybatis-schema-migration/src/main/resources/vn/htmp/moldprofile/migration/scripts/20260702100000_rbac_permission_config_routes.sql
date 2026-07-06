-- // rbac_permission_config_routes
-- Seed route_permissions cho toàn bộ endpoint mới của màn Cấu hình quyền §3.7
-- (servletPath, KHÔNG /api/v1) — tất cả gate permission.manage.
-- Kèm backfill category cho 2 code legacy để catalog không có nhóm null.

UPDATE permissions SET category = 'Hệ thống'
 WHERE permission_code IN ('USER_READ', 'USER_WRITE') AND category IS NULL;

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',    '/admin/permissions',              'permission.manage'),
    ('POST',   '/admin/permissions/state',        'permission.manage'),
    ('POST',   '/admin/permissions/bulk-toggle',  'permission.manage'),
    ('GET',    '/admin/employees',                'permission.manage'),
    ('GET',    '/admin/permission-groups',        'permission.manage'),
    ('POST',   '/admin/permission-groups',        'permission.manage'),
    ('DELETE', '/admin/permission-groups/{groupId}', 'permission.manage')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp
                   WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p);

-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern IN (
    '/admin/permissions', '/admin/permissions/state', '/admin/permissions/bulk-toggle',
    '/admin/employees', '/admin/permission-groups', '/admin/permission-groups/{groupId}');
