-- Dev seed (path B): chạy TAY sau `migration:up` để có roles + dev users phục vụ test.
-- SUPERADMIN không cần file này (bypass RBAC, user tự provision khi bootstrap).
-- Idempotent — chạy lại nhiều lần không lỗi.
--   PowerShell: Get-Content dev-seed.sql -Raw | docker exec -i pms-postgres psql -U postgres -d mold_profile

INSERT INTO roles (role_code, role_name, created_by, updated_by)
SELECT v.code, v.name, 'system', 'system'
FROM (VALUES ('ADMIN','Administrator'), ('USER','Standard user')) AS v(code,name)
WHERE NOT EXISTS (SELECT 1 FROM roles r WHERE r.role_code = v.code);

-- Dev users (khớp cookie portal dev trong README gốc):
--   HP0001 / uid 6925 -> cookie role=SUPERADMIN (gate.exists qua CODIEN_STUB_EXISTING_UIDS=6925)
--   HP0002 / uid 2    -> cookie role=USER       (gate.hasMoldProfile qua CODIEN_STUB_MOLDPROFILE_UIDS=2)
INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
SELECT v.code, v.uid, v.name, v.email, 1, 'system', 'system'
FROM (VALUES
  ('HP0001', 6925, 'Dev Admin', 'admin@htmp.local'),
  ('HP0002', 2,    'Dev User',  'user@htmp.local')
) AS v(code, uid, name, email)
WHERE NOT EXISTS (SELECT 1 FROM users u WHERE u.emp_code = v.code);

-- ADMIN: mọi quyền. USER: vài quyền đọc để test phân quyền non-superadmin.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r CROSS JOIN permissions p
WHERE r.role_code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.role_id AND rp.permission_id = p.permission_id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r JOIN permissions p ON p.permission_code IN ('mold.view','dashboard.view','maintenance.view','document.view')
WHERE r.role_code = 'USER'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.role_id AND rp.permission_id = p.permission_id);

INSERT INTO user_roles (emp_code, role_id)
SELECT 'HP0001', role_id FROM roles WHERE role_code='ADMIN'
  AND NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.emp_code='HP0001' AND ur.role_id=(SELECT role_id FROM roles WHERE role_code='ADMIN'));
INSERT INTO user_roles (emp_code, role_id)
SELECT 'HP0002', role_id FROM roles WHERE role_code='USER'
  AND NOT EXISTS (SELECT 1 FROM user_roles ur WHERE ur.emp_code='HP0002' AND ur.role_id=(SELECT role_id FROM roles WHERE role_code='USER'));
