INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (1, 'USER_READ', 'Read users', 'Hệ thống', 'system', 'system'),
       (2, 'USER_WRITE', 'Write users', 'Hệ thống', 'system', 'system'),
       (3, 'permission.manage', 'Cấu hình quyền người dùng', 'Hệ thống', 'system', 'system');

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
INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (4, 'mold.view',   'Xem khuôn',  'Quản lý khuôn', 'system', 'system'),
       (5, 'mold.create', 'Thêm khuôn', 'Quản lý khuôn', 'system', 'system'),
       (6, 'mold.edit',   'Sửa khuôn',  'Quản lý khuôn', 'system', 'system'),
       (7, 'mold.delete', 'Xóa khuôn',  'Quản lý khuôn', 'system', 'system');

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

-- Route xuất Excel (servletPath, không /api/v1) → mold.view (permission_id 4, khớp seed trên).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('GET', '/molds/export', 4, 'system', 'system');

-- Route thống kê tổng hợp khuôn (Dashboard v1) → mold.view.
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('GET', '/molds/summary', 4, 'system', 'system');

INSERT INTO molds (mold_id, code, name, customer, model, stage, status, runner_type,
                   core_material, cavity, locating_ring, size, mold_pos, total_shots,
                   shots_after_maint, maint_shot_threshold, max_maint_days, created_by, updated_by)
VALUES (1, 'K_TEST-001', 'Khuôn test 1', 'Denso',   'V353', 'production', 'active', 'Hot',
        'SKD61', 4, 6, '400×500', 'Kho A – Kệ 3 – Tầng 2', 50000, 50000, 100000, 240, 'system', 'system'),
       (2, 'K_TEST-002', 'Khuôn test 2', 'Stanley', 'A12',  'develop',    'active', 'Cold',
        'NAK80', 2, 4, '300×350', 'Máy IM-015',            0,     0,     100000, 240, 'system', 'system');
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

-- Document permissions (ids 8..11 nối tiếp)
INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (8,  'document.view',   'Xem tài liệu',            'Tài liệu', 'system', 'system'),
       (9,  'document.upload', 'Tải lên tài liệu/version','Tài liệu', 'system', 'system'),
       (10, 'document.create', 'Thêm tài liệu mới',       'Tài liệu', 'system', 'system'),
       (11, 'document.delete', 'Xóa tài liệu/version',    'Tài liệu', 'system', 'system');

-- Roles/users RIÊNG cho test tài liệu:
--  DOC_ADMIN  (full document.*), DOC_EDITOR (view/upload/create, KHÔNG delete), DOC_VIEWER (chỉ view)
INSERT INTO roles (role_id, role_code, role_name, created_by, updated_by)
VALUES (5, 'DOC_ADMIN',  'Doc admin',  'system', 'system'),
       (6, 'DOC_EDITOR', 'Doc editor', 'system', 'system'),
       (7, 'DOC_VIEWER', 'Doc viewer', 'system', 'system');

INSERT INTO role_permissions (role_id, permission_id) VALUES
    (5, 8), (5, 9), (5, 10), (5, 11),   -- DOC_ADMIN: full
    (6, 8), (6, 9), (6, 10),            -- DOC_EDITOR: không delete
    (7, 8);                             -- DOC_VIEWER: chỉ view

INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HPD01', 201, 'Doc Admin',  'docadmin@htmp.vn',  1, 'system', 'system'),
       ('HPD02', 202, 'Doc Editor', 'doceditor@htmp.vn', 1, 'system', 'system'),
       ('HPD03', 203, 'Doc Viewer', 'docviewer@htmp.vn', 1, 'system', 'system');

INSERT INTO user_roles (emp_code, role_id) VALUES ('HPD01', 5), ('HPD02', 6), ('HPD03', 7);

-- route_permissions tài liệu (servletPath, không /api/v1)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/documents',                              8,  'system', 'system'),
    ('POST',   '/documents',                              10, 'system', 'system'),
    ('GET',    '/documents/{id}',                         8,  'system', 'system'),
    ('PUT',    '/documents/{id}',                         10, 'system', 'system'),
    ('DELETE', '/documents/{id}',                         11, 'system', 'system'),
    ('POST',   '/documents/{id}/versions',                9,  'system', 'system'),
    ('GET',    '/documents/{id}/versions/{vId}/download', 8,  'system', 'system'),
    ('POST',   '/documents/{id}/versions/{vId}/reprocess',9,  'system', 'system'),
    ('DELETE', '/documents/{id}/versions/{vId}',          11, 'system', 'system');

-- Quyền tài liệu khuôn (ids 12,13 nối tiếp; hiện có 1..11)
INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (12, 'mold.document.view', 'Xem tài liệu khuôn',    'Tài liệu theo khuôn', 'system','system'),
       (13, 'mold.document.edit', 'Quản lý tài liệu khuôn', 'Tài liệu theo khuôn', 'system','system');
-- Roles riêng: MDOC_EDITOR (view+edit), MDOC_VIEWER (chỉ view). users HPMD01/HPMD02.
-- KHÔNG cấp mold.document.* cho ADMIN/USER (tránh vỡ Effective*PermissionsIntegrationTest).
INSERT INTO roles (role_id, role_code, role_name, created_by, updated_by)
VALUES (8, 'MDOC_EDITOR','Mold doc editor','system','system'),
       (9, 'MDOC_VIEWER','Mold doc viewer','system','system');
INSERT INTO role_permissions (role_id, permission_id) VALUES (8,12),(8,13),(9,12);
INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HPMD01',301,'MDoc Editor','mde@htmp.vn',1,'system','system'),
       ('HPMD02',302,'MDoc Viewer','mdv@htmp.vn',1,'system','system');
INSERT INTO user_roles (emp_code, role_id) VALUES ('HPMD01',8),('HPMD02',9);
-- route_permissions tài liệu khuôn (servletPath)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/molds/{moldId}/documents',                                  12, 'system', 'system'),
    ('POST',   '/molds/{moldId}/documents',                                  13, 'system', 'system'),
    ('GET',    '/molds/{moldId}/documents/{docId}',                          12, 'system', 'system'),
    ('PUT',    '/molds/{moldId}/documents/{docId}',                          13, 'system', 'system'),
    ('DELETE', '/molds/{moldId}/documents/{docId}',                          13, 'system', 'system'),
    ('POST',   '/molds/{moldId}/documents/{docId}/versions',                 13, 'system', 'system'),
    ('GET',    '/molds/{moldId}/documents/{docId}/versions/{vId}/download',  12, 'system', 'system'),
    ('POST',   '/molds/{moldId}/documents/{docId}/versions/{vId}/reprocess', 13, 'system', 'system'),
    ('DELETE', '/molds/{moldId}/documents/{docId}/versions/{vId}',           13, 'system', 'system');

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

-- Master Data permission (id=14) + role MASTER_MGR (id=10) + user HPMM01.
-- KHÔNG cấp master.manage cho ADMIN/USER để giữ Effective*PermissionsIntegrationTest.
INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (14, 'master.manage', 'Quản lý Master Data', 'Hệ thống', 'system', 'system');

INSERT INTO roles (role_id, role_code, role_name, created_by, updated_by)
VALUES (10, 'MASTER_MGR', 'Master Data manager', 'system', 'system');

INSERT INTO role_permissions (role_id, permission_id) VALUES (10, 14);

INSERT INTO users (emp_code, portal_uid, full_name, email, active, created_by, updated_by)
VALUES ('HPMM01', 401, 'Master Mgr', 'mastermgr@htmp.vn', 1, 'system', 'system');

INSERT INTO user_roles (emp_code, role_id) VALUES ('HPMM01', 10);

-- route_permissions cho master-data CRUD (master.manage = permission_id 14)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/master-data/{categoryCode}',      14, 'system', 'system'),
    ('POST',   '/master-data/{categoryCode}',      14, 'system', 'system'),
    ('PUT',    '/master-data/{categoryCode}/{id}', 14, 'system', 'system'),
    ('DELETE', '/master-data/{categoryCode}/{id}', 14, 'system', 'system');

-- route_permissions cho /document-categories (document.view = permission_id 8, phục vụ combobox)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('GET', '/document-categories', 8, 'system', 'system');

-- Seed vài master_data documentCategory dùng cho test (id tường minh để tránh xung đột PK).
-- label vừa là khóa hiển thị (đã bỏ cột value) — document list/detail trả category = label.
INSERT INTO master_data (id, category_code, label, sort_order, active, created_by, updated_by)
VALUES (1, 'documentCategory', 'MOLD',     0, 1, 'system', 'system'),
       (2, 'documentCategory', 'QC',       1, 1, 'system', 'system'),
       (3, 'documentCategory', 'STANDARD', 2, 1, 'system', 'system');
ALTER TABLE master_data ALTER COLUMN id RESTART WITH 100;

-- route_permissions cho thử khuôn (servletPath) — GET=mold.view(4), POST=mold.edit(6).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET','/molds/{id}/trials',4,'system','system'),
    ('POST','/molds/{id}/trials',6,'system','system'),
    ('GET','/mold-trial-files/{fileId}',4,'system','system');

-- route_permissions cho lịch mốc thử khuôn (servletPath) — GET=mold.view(4), PUT=mold.edit(6).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET','/molds/{id}/milestones',4,'system','system'),
    ('PUT','/molds/{id}/milestones',6,'system','system');

-- Route KPI khuôn mới (Dashboard KPI slice 4) → mold.view.
INSERT INTO route_permissions (http_method,path_pattern,permission_id,created_by,updated_by) VALUES ('GET','/molds/new-mold-kpi',4,'system','system');

-- route_permissions cho hiện trạng thử khuôn (mold_trial_conditions) — GET file=mold.view(4), PATCH resolve=mold.edit(6).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',   '/mold-trial-cond-files/{fileId}',      4, 'system', 'system'),
    ('PATCH', '/mold-trial-conditions/{conditionId}', 6, 'system', 'system');

-- route_permissions cho bàn giao khuôn mới → MP (servletPath) — GET=mold.view(4), POST=mold.edit(6).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET','/molds/{id}/handover',4,'system','system'),
    ('POST','/molds/{id}/handover',6,'system','system'),
    ('GET','/mold-handover-files/{fileId}',4,'system','system');

-- route_permissions cho màn Cấu hình quyền §3.7 (permission.manage = id 3)
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',    '/admin/permissions',                 3, 'system', 'system'),
    ('POST',   '/admin/permissions/state',           3, 'system', 'system'),
    ('POST',   '/admin/permissions/bulk-toggle',     3, 'system', 'system'),
    ('GET',    '/admin/employees',                   3, 'system', 'system'),
    ('GET',    '/admin/permission-groups',           3, 'system', 'system'),
    ('POST',   '/admin/permission-groups',           3, 'system', 'system'),
    ('DELETE', '/admin/permission-groups/{groupId}', 3, 'system', 'system');

-- Bảo dưỡng khuôn (#59): permission ids 15,16 nối tiếp (hiện có 1..14).
INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (15, 'maintenance.view',   'Xem lịch sử bảo trì',  'Bảo trì & bảo dưỡng', 'system', 'system'),
       (16, 'maintenance.record', 'Ghi nhận bảo dưỡng',   'Bảo trì & bảo dưỡng', 'system', 'system');

-- Gán cho MOLD_ADMIN (role_id 3 / HPM01) để tái dùng user mold test có sẵn cho RBAC test bảo dưỡng.
INSERT INTO role_permissions (role_id, permission_id) VALUES (3, 15), (3, 16);

-- route_permissions cho bảo dưỡng (servletPath) — GET=maintenance.view(15), POST=maintenance.record(16).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',  '/molds/maintenance/due',                   15, 'system', 'system'),
    ('GET',  '/maintenance/references',                  15, 'system', 'system'),
    ('GET',  '/molds/{id}/maintenance',                  15, 'system', 'system'),
    ('POST', '/molds/{id}/maintenance/start',            16, 'system', 'system'),
    ('POST', '/maintenance-records/{recordId}/complete', 16, 'system', 'system');

-- route_permissions cho ghi nhận shot khuôn (servletPath) — POST=mold.edit(6).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('POST', '/molds/{id}/shots', 6, 'system', 'system');

-- Seed vài dòng maintenance_references cho test danh sách tài liệu tham khảo bảo dưỡng.
INSERT INTO maintenance_references (id, type, category, title, content, sort_order, created_by, updated_by)
VALUES (1, 'GUIDE', NULL, 'Hướng dẫn bảo dưỡng', 'Vệ sinh khuôn, kiểm tra và bảo dưỡng theo tiêu chuẩn khuôn.', 1, 'system', 'system'),
       (2, 'NOTE', NULL, 'Lưu ý đặc biệt', 'Ưu tiên khuôn quá số shot.', 1, 'system', 'system'),
       (3, 'CHECK_ITEM', 'Vệ sinh', 'Vệ sinh bề mặt khuôn', 'Làm sạch bề mặt, lòng khuôn, đường phân khuôn', 1, 'system', 'system');
ALTER TABLE maintenance_references ALTER COLUMN id RESTART WITH 100;

-- Sửa chữa khuôn (#58): permission ids 17,18,19 nối tiếp (hiện có 1..16).
INSERT INTO permissions (permission_id, permission_code, permission_name, category, created_by, updated_by)
VALUES (17, 'incident.view',   'Xem sự cố',             'Khuôn sự cố', 'system', 'system'),
       (18, 'incident.create', 'Ghi nhận sự cố NG',     'Khuôn sự cố', 'system', 'system'),
       (19, 'incident.fix',    'Ghi nhận sửa chữa xong','Khuôn sự cố', 'system', 'system');

-- Gán cho MOLD_ADMIN (role_id 3 / HPM01) để tái dùng user mold test có sẵn cho RBAC test sửa chữa.
INSERT INTO role_permissions (role_id, permission_id) VALUES (3, 17), (3, 18), (3, 19);

-- route_permissions cho sửa chữa khuôn (servletPath) — GET=incident.view(17), tạo/sửa=incident.create(18), bắt đầu/hoàn tất=incident.fix(19).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by) VALUES
    ('GET',  '/defect-types',                17, 'system', 'system'),
    ('GET',  '/repairs',                     17, 'system', 'system'),
    ('GET',  '/repairs/{id}',                17, 'system', 'system'),
    ('GET',  '/repairs/{id}/files/{fileId}', 17, 'system', 'system'),
    ('POST', '/molds/{id}/repairs',          18, 'system', 'system'),
    ('PUT',  '/repairs/{id}',                18, 'system', 'system'),
    ('POST', '/repairs/{id}/start',          19, 'system', 'system'),
    ('POST', '/repairs/{id}/complete',       19, 'system', 'system');

-- Route KPI NG dashboard (#60, Task 1) → mold.view (permission_id 4, khớp seed dòng 64).
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
VALUES ('GET', '/molds/ng-kpi', 4, 'system', 'system');

-- Seed master_data category defectType (id tường minh, không đụng sequence master_data đã RESTART WITH 100 ở trên).
INSERT INTO master_data (id, category_code, label, sort_order, active, created_by, updated_by)
VALUES (4,  'defectType', 'Kẹt SP',     1, 1, 'system', 'system'),
       (5,  'defectType', 'Bavia',      2, 1, 'system', 'system'),
       (6,  'defectType', 'Thiếu nhựa', 3, 1, 'system', 'system'),
       (7,  'defectType', 'Xước',       4, 1, 'system', 'system'),
       (8,  'defectType', 'Cong',       5, 1, 'system', 'system'),
       (9,  'defectType', 'Bọt khí',    6, 1, 'system', 'system'),
       (10, 'defectType', 'Vết flow',   7, 1, 'system', 'system'),
       (11, 'defectType', 'Khác',       8, 1, 'system', 'system');
