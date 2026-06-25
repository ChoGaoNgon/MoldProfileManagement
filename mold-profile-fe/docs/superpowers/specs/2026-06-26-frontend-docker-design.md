# Frontend Docker — Vue SPA + Nginx reverse proxy

**Ngày:** 2026-06-26
**Phạm vi:** Đóng gói `mold-profile-fe` thành image production: build tĩnh bằng Node, serve bằng Nginx, proxy `/api/v1` → backend (Cách A).

## Quyết định: Cách A — Nginx reverse proxy

Browser chỉ gọi đường tương đối `/api/v1/...` (same-origin → không CORS). Nginx trong container FE proxy sang `pms-api:9000` qua mạng Docker `pms-net`.

## Artifacts

| File | Vai trò |
|------|---------|
| `Dockerfile` | Multi-stage: `node:22-alpine` build (`npm ci` + `npm run build` → `dist/`) → `nginx:alpine` serve |
| `nginx.conf` | SPA history fallback (`try_files … /index.html`) + proxy `/api/v1/` → `pms-api:9000` + gzip |
| `.dockerignore` | Loại `node_modules`, `dist`, `.env`, `.git`, docs… |
| `docker-compose.yaml` | Service `fe` (container `pms-fe`), build `.`, ports `3000:80`, join external network `pms-net` |

## Cấu hình chốt

- **Build-time env** (bake vào bundle, override qua ARG): `VITE_API_BASE=/api/v1` (tương đối), `VITE_USE_MOCK=false`, `VITE_LOG_LEVEL=warn`.
- **Nginx proxy**: dùng Docker DNS resolver `127.0.0.11` + biến `set $backend http://pms-api:9000;` → nginx **vẫn start được** khi backend tạm chưa lên (resolve lúc runtime, không phải lúc load config).
- **Port**: container nghe `80`; compose map `3000:80` (khớp port dev quen thuộc).
- **Network**: join `pms-net` (external, do `docker/postgres/docker-compose.dev.yaml` tạo) để thấy `pms-api`.
- Header `X-Request-Id` browser gửi sẽ được nginx forward nguyên vẹn xuống backend → correlation FE↔BE hoạt động.

## Verify (definition of done)

1. `docker build` thành công (build tĩnh + image nginx).
2. `docker run` (standalone) → `GET /` trả `index.html` (200); route SPA bất kỳ (vd `/molds`) cũng trả `index.html` (history fallback).
3. (Tùy chọn, cần backend chạy) `docker compose up` trên `pms-net` → `/api/v1/...` proxy được tới backend.

## Ngoài phạm vi (YAGNI)

HTTPS/TLS, multi-stage cache tuning nâng cao, healthcheck CI, staging/production compose riêng. Thêm sau theo mẫu `docker/<app>/` của backend nếu cần.
