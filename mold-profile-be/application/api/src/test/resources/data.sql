INSERT INTO permissions (permission_id, permission_code, permission_name, created_by, updated_by)
VALUES (1, 'USER_READ', 'Read users', 'system', 'system'),
       (2, 'USER_WRITE', 'Write users', 'system', 'system'),
       (3, 'RBAC_MANAGE', 'Manage RBAC', 'system', 'system');

INSERT INTO roles (role_id, role_code, role_name, created_by, updated_by)
VALUES (1, 'ADMIN', 'Administrator', 'system', 'system'),
       (2, 'USER', 'Standard user', 'system', 'system');

INSERT INTO role_permissions (role_id, permission_id) VALUES (1, 1), (1, 2), (1, 3), (2, 1);

INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HP0001', 1, 'Admin Test', 'admin@htmp.vn', 1, 'system', 'system'),
       ('HP0002', 2, 'Normal Test', 'normal@htmp.vn', 1, 'system', 'system');

INSERT INTO user_roles (emp_code, role_id) VALUES ('HP0001', 1), ('HP0002', 2);

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/admin/route-permissions',                      3, 'system', 'system'),
    ('GET',    '/admin/route-permissions/{routeId}',            3, 'system', 'system'),
    ('POST',   '/admin/route-permissions',                      3, 'system', 'system'),
    ('PUT',    '/admin/route-permissions/{routeId}',            3, 'system', 'system'),
    ('DELETE', '/admin/route-permissions/{routeId}',            3, 'system', 'system'),
    ('GET',    '/admin/users/{empCode}/permissions',            3, 'system', 'system'),
    ('POST',   '/admin/users/{empCode}/permissions',            3, 'system', 'system'),
    ('DELETE', '/admin/users/{empCode}/permissions/{userPermissionId}', 3, 'system', 'system');

-- Mold permissions (ids 4..7 nối tiếp 1..3)
INSERT INTO permissions (permission_id, permission_code, permission_name, created_by, updated_by)
VALUES (4, 'mold.view',   'Xem khuôn',  'system', 'system'),
       (5, 'mold.create', 'Thêm khuôn', 'system', 'system'),
       (6, 'mold.edit',   'Sửa khuôn',  'system', 'system'),
       (7, 'mold.delete', 'Xóa khuôn',  'system', 'system');

-- Role/user mold RIÊNG cho test mold — KHÔNG cấp mold.* cho ADMIN/USER để giữ nguyên
-- assertion tập quyền của các test bảo mật foundation (Effective*PermissionsIntegrationTest).
INSERT INTO roles (role_id, role_code, role_name, created_by, updated_by)
VALUES (3, 'MOLD_ADMIN', 'Mold admin', 'system', 'system'),
       (4, 'MOLD_VIEWER', 'Mold viewer', 'system', 'system');

INSERT INTO role_permissions (role_id, permission_id) VALUES
    (3, 4), (3, 5), (3, 6), (3, 7),   -- MOLD_ADMIN: full mold.*
    (4, 4);                            -- MOLD_VIEWER: chỉ mold.view

INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HPM01', 101, 'Mold Admin',  'moldadmin@htmp.vn',  1, 'system', 'system'),
       ('HPM02', 102, 'Mold Viewer', 'moldviewer@htmp.vn', 1, 'system', 'system');

INSERT INTO user_roles (emp_code, role_id) VALUES ('HPM01', 3), ('HPM02', 4);

-- route_permissions cho /molds (servletPath-relative, không /api/v1).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/molds',      4, 'system', 'system'),
    ('GET',    '/molds/{id}', 4, 'system', 'system'),
    ('POST',   '/molds',      5, 'system', 'system'),
    ('PUT',    '/molds/{id}', 6, 'system', 'system'),
    ('DELETE', '/molds/{id}', 7, 'system', 'system');

INSERT INTO molds (mold_id, code, name, customer, model, stage, total_shots,
                   shots_after_maint, maint_shot_threshold, max_maint_days, created_by, updated_by)
VALUES (1, 'K_TEST-001', 'Khuôn test 1', 'Denso',   'V353', 'production',  50000, 50000, 100000, 240, 'system', 'system'),
       (2, 'K_TEST-002', 'Khuôn test 2', 'Stanley', 'A12',  'develop',         0,     0, 100000, 240, 'system', 'system');
-- Seed dùng mold_id tường minh (1,2) nên identity chưa nhảy qua -> RESTART để insert mới không đụng PK.
ALTER TABLE molds ALTER COLUMN mold_id RESTART WITH 100;

-- Sản phẩm seed cho mold 1 (dùng bởi MoldProductControllerIntegrationTest).
INSERT INTO mold_products (mold_id, code, created_by, updated_by)
VALUES (1, 'SP-001', 'system', 'system'),
       (1, 'SP-002', 'system', 'system');

-- route_permissions cho /molds/{id}/overview + /molds/{id}/products + /molds/{id}/activities (servletPath, không có /api/v1 prefix).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('GET',    '/molds/{id}/overview',        4, 'system', 'system'),
       ('GET',    '/molds/{id}/products',        4, 'system', 'system'),
       ('POST',   '/molds/{id}/products',        6, 'system', 'system'),
       ('DELETE', '/molds/{id}/products/{code}', 6, 'system', 'system'),
       ('GET',    '/molds/{id}/activities',      4, 'system', 'system');

-- route_permissions cho CAD upload (servletPath, không có /api/v1 prefix).
-- permission_id: mold.view=4, mold.edit=6 (khớp seed data.sql dòng trên).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT routes.m, routes.p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('POST',   '/molds/{id}/cad-files',         'mold.edit'),
    ('GET',    '/molds/{id}/cad-files',         'mold.view'),
    ('GET',    '/cad-files/{fileId}',           'mold.view'),
    ('GET',    '/cad-files/{fileId}/download',  'mold.view'),
    ('POST',   '/cad-files/{fileId}/reprocess', 'mold.edit'),
    ('DELETE', '/cad-files/{fileId}',           'mold.edit')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (
    SELECT 1 FROM route_permissions rp
     WHERE rp.http_method  = routes.m
       AND rp.path_pattern = routes.p
);
