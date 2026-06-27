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
