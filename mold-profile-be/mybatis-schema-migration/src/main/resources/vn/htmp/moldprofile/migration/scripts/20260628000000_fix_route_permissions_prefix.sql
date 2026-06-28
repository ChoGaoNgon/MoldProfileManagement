-- // fix_route_permissions_prefix
-- DynamicAuthorizationFilter match theo HttpServletRequest.getServletPath() — KHÔNG có
-- context-path /api/v1. Seed cũ (20260618000001) lỡ thêm prefix /api/v1 nên route admin
-- không khớp -> 403 ở prod (trừ SUPERADMIN). Strip prefix để pattern khớp servletPath.

UPDATE route_permissions
   SET path_pattern = regexp_replace(path_pattern, '^/api/v1', '')
 WHERE path_pattern LIKE '/api/v1/%';

-- //@UNDO
-- Khôi phục prefix cho các route admin (vốn từ seed cũ); route /molds* không bị ảnh hưởng.
UPDATE route_permissions
   SET path_pattern = '/api/v1' || path_pattern
 WHERE path_pattern LIKE '/admin/%';
