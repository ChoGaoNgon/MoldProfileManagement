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

-- ADMIN (role 1): full mold.*; USER (role 2): chỉ mold.view
INSERT INTO role_permissions (role_id, permission_id) VALUES
    (1, 4), (1, 5), (1, 6), (1, 7),
    (2, 4);

-- route_permissions cho /molds GET (servletPath-relative, không /api/v1). POST/PUT/DELETE seed ở #28.
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET', '/molds',      4, 'system', 'system'),
    ('GET', '/molds/{id}', 4, 'system', 'system');

INSERT INTO molds (mold_id, code, name, customer, model, stage, total_shots,
                   shots_after_maint, maint_shot_threshold, max_maint_days, created_by, updated_by)
VALUES (1, 'K_TEST-001', 'Khuôn test 1', 'Denso',   'V353', 'production',  50000, 50000, 100000, 240, 'system', 'system'),
       (2, 'K_TEST-002', 'Khuôn test 2', 'Stanley', 'A12',  'develop',         0,     0, 100000, 240, 'system', 'system');
