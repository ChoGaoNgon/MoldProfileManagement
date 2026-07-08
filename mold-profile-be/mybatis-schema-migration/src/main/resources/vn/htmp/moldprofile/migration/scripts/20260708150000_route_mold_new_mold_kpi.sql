-- // route_mold_new_mold_kpi
-- Dashboard KPI slice 4: route KPI khuôn mới (servletPath, không /api/v1) → mold.view.

INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT 'GET', '/molds/new-mold-kpi', perm.permission_id, 'system', 'system'
FROM permissions perm WHERE perm.permission_code = 'mold.view'
  AND NOT EXISTS (SELECT 1 FROM route_permissions rp WHERE rp.http_method='GET' AND rp.path_pattern='/molds/new-mold-kpi');

-- //@UNDO
DELETE FROM route_permissions WHERE http_method='GET' AND path_pattern='/molds/new-mold-kpi';
