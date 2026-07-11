-- // route_mold_shots
-- Ghi nhận shot khuôn: route POST /molds/{id}/shots (servletPath, không /api/v1) → mold.edit.
-- KHÔNG tạo bảng/cột mới — dùng lại molds.total_shots/shots_after_maint sẵn có.

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'POST', '/molds/{id}/shots', perm.permission_id, 'system', 'system'
FROM permissions perm WHERE perm.permission_code = 'mold.edit'
  AND NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method='POST' AND rp.path_pattern='/molds/{id}/shots');

-- //@UNDO
DELETE FROM route_permissions WHERE http_method='POST' AND path_pattern='/molds/{id}/shots';
