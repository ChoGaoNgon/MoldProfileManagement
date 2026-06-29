-- // mold_documents

ALTER TABLE documents ADD COLUMN IF NOT EXISTS mold_id BIGINT REFERENCES molds(mold_id);
CREATE INDEX IF NOT EXISTS documents_mold_idx ON documents (mold_id) WHERE del_flag = 0;

-- Quyền tài liệu theo khuôn (tách khỏi document.* và mold.edit)
INSERT INTO permissions (permission_code, permission_name, category, created_by, updated_by)
SELECT c, n, 'Tài liệu', 'system', 'system'
FROM (VALUES
    ('mold.document.view', 'Xem tài liệu khuôn'),
    ('mold.document.edit', 'Quản lý tài liệu khuôn (thêm/sửa/xóa/upload)')
) AS x(c, n)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.permission_code = x.c);

-- Gán cho ADMIN
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.role_id, p.permission_id
FROM roles r JOIN permissions p ON p.permission_code IN ('mold.document.view','mold.document.edit')
WHERE r.role_code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.role_id AND rp.permission_id = p.permission_id);

-- route_permissions (servletPath, không /api/v1)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT m, p, perm.permission_id, 'system', 'system'
FROM (VALUES
    ('GET',    '/molds/{moldId}/documents',                                   'mold.document.view'),
    ('POST',   '/molds/{moldId}/documents',                                   'mold.document.edit'),
    ('GET',    '/molds/{moldId}/documents/{docId}',                           'mold.document.view'),
    ('PUT',    '/molds/{moldId}/documents/{docId}',                           'mold.document.edit'),
    ('DELETE', '/molds/{moldId}/documents/{docId}',                           'mold.document.edit'),
    ('POST',   '/molds/{moldId}/documents/{docId}/versions',                  'mold.document.edit'),
    ('GET',    '/molds/{moldId}/documents/{docId}/versions/{vId}/download',   'mold.document.view'),
    ('POST',   '/molds/{moldId}/documents/{docId}/versions/{vId}/reprocess',  'mold.document.edit'),
    ('DELETE', '/molds/{moldId}/documents/{docId}/versions/{vId}',            'mold.document.edit')
) AS routes(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = routes.perm_code
WHERE NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method = routes.m AND rp.path_pattern = routes.p);

-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern LIKE '/molds/{moldId}/documents%';
DELETE FROM role_permissions WHERE role_id = (SELECT role_id FROM roles WHERE role_code='ADMIN')
  AND permission_id IN (SELECT permission_id FROM permissions WHERE permission_code IN ('mold.document.view','mold.document.edit'));
DELETE FROM permissions WHERE permission_code IN ('mold.document.view','mold.document.edit');
DROP INDEX IF EXISTS documents_mold_idx;
ALTER TABLE documents DROP COLUMN IF EXISTS mold_id;
