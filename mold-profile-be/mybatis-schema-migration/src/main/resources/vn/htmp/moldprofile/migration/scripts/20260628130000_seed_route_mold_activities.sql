-- // seed_route_mold_activities
-- Đăng ký route GET /molds/{id}/activities → mold.view (permission_id từ bảng permissions).
-- Pattern viết theo HttpServletRequest.getServletPath() — KHÔNG có prefix /api/v1.

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'GET', '/molds/{id}/activities', p.permission_id, 'system', 'system'
FROM permissions p
WHERE p.permission_code = 'mold.view'
  AND NOT EXISTS (
      SELECT 1 FROM route_permissions rp
       WHERE rp.http_method   = 'GET'
         AND rp.path_pattern  = '/molds/{id}/activities'
  );

-- //@UNDO
DELETE FROM route_permissions
 WHERE http_method  = 'GET'
   AND path_pattern = '/molds/{id}/activities';
