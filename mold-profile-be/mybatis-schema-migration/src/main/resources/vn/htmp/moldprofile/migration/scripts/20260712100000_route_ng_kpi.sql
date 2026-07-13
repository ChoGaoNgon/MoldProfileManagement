-- // seed route ng-kpi
INSERT INTO route_permissions (http_method, path_pattern, permission_id, created_by, updated_by)
SELECT r.m, r.p, perm.permission_id, 'system', 'system'
FROM (VALUES ('GET', '/molds/ng-kpi', 'mold.view')) AS r(m, p, perm_code)
JOIN permissions perm ON perm.permission_code = r.perm_code
WHERE NOT EXISTS (
  SELECT 1 FROM route_permissions rp WHERE rp.http_method = r.m AND rp.path_pattern = r.p
);
-- //@UNDO
DELETE FROM route_permissions WHERE path_pattern = '/molds/ng-kpi';
