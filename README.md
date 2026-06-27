# Quản lý Hồ sơ Khuôn (HTMP)

Monorepo: **Backend** Spring Boot 3 multi-module (`mold-profile-be/`) + **Frontend** Vue 3 SPA (`mold-profile-fe/`).

- Quy ước & workflow cho agent/dev: [`CLAUDE.md`](CLAUDE.md) (+ [BE](mold-profile-be/CLAUDE.md) · [FE](mold-profile-fe/CLAUDE.md))
- Spec nghiệp vụ: [`CONTEXT.md`](CONTEXT.md) · Lộ trình: [`docs/ROADMAP.md`](docs/ROADMAP.md) · Schema DB: [`mold-profile-be/docs/DATABASE.md`](mold-profile-be/docs/DATABASE.md)

---

## Chạy local (dev)

**Yêu cầu:** JDK 21, Maven 3.9, Node 20+, Docker Desktop.

### 1) Database + schema (Docker + migration tool)

DB local dựng schema bằng **mybatis-migration** (path B), không auto qua docker init.

```bash
# DB rỗng: postgres :5432 (db mold_profile) + pgAdmin :5050
cd mold-profile-be/docker/postgres
docker compose up -d
```

```powershell
# Dựng schema + seed gốc (24 quyền, route_permissions) bằng migration
cd mold-profile-be\mybatis-schema-migration
$env:MAVEN_OPTS='-Duser.timezone=Asia/Ho_Chi_Minh'
mvn migration:up "-Dmigration.env=local"

# (tuỳ chọn) seed roles + dev users HP0001/HP0002 để test user thường (SUPERADMIN không cần)
Get-Content ..\docker\postgres\dev-seed.sql -Raw | docker exec -i pms-postgres psql -U postgres -d mold_profile
```

- Đổi schema / muốn dựng lại sạch: `docker compose down -v && docker compose up -d` rồi `migration:up` lại.
- Chi tiết + lưu ý Windows (quoting `-D`, timezone): [`mybatis-schema-migration/README.md`](mold-profile-be/mybatis-schema-migration/README.md). pgAdmin: http://localhost:5050.

### 2) Backend (:9000)

Từ `mold-profile-be/`, set env rồi chạy (PowerShell):

```powershell
$env:JAVA_HOME='D:\dev-setup\jdk-21.0.10_windows-x64_bin\jdk-21.0.10'  # đường dẫn JDK 21 theo máy
$env:SPRING_PROFILES_ACTIVE='development'   # nới route-permission coverage cho seed riêng lẻ
$env:HR_ENABLED='false'                     # dùng StubHrDirectoryClient (không gọi HR thật)
$env:CODIEN_STUB_EXISTING_UIDS='6925'       # SUPERADMIN gate.exists() đi qua (uid trong cookie dev)
$env:CODIEN_STUB_MOLDPROFILE_UIDS='2'       # user thường gate.hasMoldProfile() đi qua
mvn -pl application/api -am spring-boot:run "-Dspring-boot.run.jvmArguments=-Duser.timezone=Asia/Ho_Chi_Minh"
```

- Health: http://localhost:9000/api/v1/actuator/health → `{"status":"UP"}`
- Swagger UI: http://localhost:9000/api/v1/swagger-ui.html
- ⚠️ **Bẫy timezone:** máy đặt TZ `Asia/Saigon` sẽ làm Postgres 16 báo `FATAL: invalid value for parameter "TimeZone"`. Luôn truyền `-Duser.timezone=Asia/Ho_Chi_Minh` (hoặc `UTC`) như trên.

### 3) Frontend (:3000)

Tạo `mold-profile-fe/.env.development` (file này **gitignored**):

```
VITE_API_BASE=/api/v1
```

Rồi:

```bash
cd mold-profile-fe
npm install
npm run dev                    # http://localhost:3000
```

Vite proxy `/api/v1` → `http://localhost:9000` (khai trong `vite.config.ts`) → FE và BE **cùng origin** ở browser, nên cookie portal + Bearer đi qua không vướng CORS.

### 4) Vượt SSO khi chạy local (không có portal)

App dùng cookie-SSO, **không có màn hình login**. Local không có portal nên cần set **cookie `access_token` giả**. BE **decode cookie mà không verify chữ ký** (cổng kiểm soát thật là codien + RBAC), nên JWT tự chế dùng được cho dev.

Mở http://localhost:3000 (sẽ vào trang "Không có quyền truy cập"), mở **DevTools Console** dán:

```js
// SUPERADMIN — thấy hết màn hình (permissions = ["*"])
const b64u = o => btoa(JSON.stringify(o)).replace(/\+/g,'-').replace(/\//g,'_').replace(/=+$/,'');
document.cookie = `access_token=${b64u({alg:'HS256'})}.${b64u({sub:'HP0001',role:'SUPERADMIN',uid:6925})}.sig; path=/`;
location.reload();
```

- User thường (quyền theo role): đổi `sub:'HP0002', role:'USER', uid:2`.
- `uid` của SUPERADMIN phải nằm trong `CODIEN_STUB_EXISTING_UIDS`; của user thường phải nằm trong `CODIEN_STUB_MOLDPROFILE_UIDS` (xem env BE).

### Dừng

```bash
# DB
cd mold-profile-be/docker/postgres && docker compose down      # thêm -v để xoá data
# BE / FE: dừng tiến trình mvn / vite đang chạy
```

> Đây là setup dev nhanh (init SQL tự dựng schema). Môi trường thật dùng `mold-profile-be/mybatis-schema-migration` (xem README của module đó).
