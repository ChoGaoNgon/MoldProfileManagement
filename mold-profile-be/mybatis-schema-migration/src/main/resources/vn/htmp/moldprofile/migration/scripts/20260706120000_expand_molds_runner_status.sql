-- // expand_molds_runner_status
-- Slice 1 ToolingHub: cột runner_type (Hot/Cold — khác hot_runner là SỐ LƯỢNG) + route xuất Excel.
-- Trạng thái khuôn dùng cột status (VARCHAR đã có) chuẩn hoá qua enum EMoldStatus ở tầng app.

ALTER TABLE molds ADD COLUMN IF NOT EXISTS runner_type VARCHAR(20);

-- Backfill status mặc định 'active' cho khuôn chưa có trạng thái (khớp default khi tạo mới).
UPDATE molds SET status = 'active' WHERE status IS NULL OR status = '';

-- Route xuất Excel (servletPath, không /api/v1) → mold.view.
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'GET', '/molds/export', perm.permission_id, 'system', 'system'
FROM permissions perm WHERE perm.permission_code = 'mold.view'
  AND NOT EXISTS (SELECT 1 FROM route_permissions rp
                   WHERE rp.http_method = 'GET' AND rp.path_pattern = '/molds/export');

-- //@UNDO
DELETE FROM route_permissions WHERE http_method = 'GET' AND path_pattern = '/molds/export';
ALTER TABLE molds DROP COLUMN IF EXISTS runner_type;
