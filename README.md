# Quản lý Hồ sơ Khuôn — HTMP (ToolingHub)

Hệ thống quản lý vòng đời khuôn ép nhựa: khuôn mới (thử khuôn → mốc kế hoạch → bàn giao) → khuôn sản xuất
(ghi shot → bảo dưỡng → sửa chữa) → dashboard số liệu.

Monorepo:

| Phần | Thư mục | Công nghệ |
|---|---|---|
| Backend | `mold-profile-be/` | Spring Boot 3 (multi-module), Java 21, MyBatis, PostgreSQL 16, Spring Security + JWT |
| Frontend | `mold-profile-fe/` | Vue 3 SPA (Vite), TypeScript, Nuxt UI, TanStack Query |

Tài liệu kèm theo: [`CONTEXT.md`](CONTEXT.md) (nghiệp vụ) · [`DATABASE.md`](DATABASE.md) (các bảng dữ liệu).

---

## Cách 1 — Chạy demo bằng 1 lệnh (khuyến nghị)

Dựng trọn bộ **DB + migration + seed + backend + frontend + API nhân sự giả**, vào thẳng giao diện,
**không cần đăng nhập**:

```powershell
docker compose -f docker/mock/docker-compose.yml up --build
```

Lần đầu mất ~5–10 phút (build Maven + Vite). Sau đó:

| Địa chỉ | Là gì |
|---|---|
| **http://localhost:7900** | **Giao diện — mở là dùng được ngay** |
| http://localhost:7991/api/v1/swagger-ui.html | Swagger backend |
| http://localhost:7992/api/hralldata | API nhân sự giả (danh sách nhân viên) |
| localhost:7993 | PostgreSQL (`postgres` / `123456`, DB `mold_profile`) |

Dừng và xoá sạch dữ liệu:

```powershell
docker compose -f docker/mock/docker-compose.yml down -v
```

Đổi cổng: đặt biến `MOCK_FE_PORT`, `MOCK_API_PORT`, `MOCK_HR_PORT`, `MOCK_PG_PORT` trước khi chạy.

### Vì sao không cần đăng nhập

Ứng dụng **không có form đăng nhập** — nó gọi `GET /auth/session` và dựa vào **cookie của portal SSO**
để biết người dùng là ai. Backend chỉ *đọc payload* cookie đó, **không verify chữ ký** (cổng kiểm soát thật
là hệ thống Cơ điện + RBAC trong DB), nên trong stack demo, nginx của frontend tự gắn sẵn một cookie giả:

```
access_token = JWT giả, payload {"sub":"HP0001","uid":6925,"role":"SUPERADMIN"}
```

Cổng kiểm tra quyền Cơ điện được tắt (`CODIEN_ENABLED=false`) và thay bằng danh sách uid stub.

- Muốn đóng vai **user thường** (quyền hạn chế): mở `docker/mock/fe-nginx.conf`, bỏ comment dòng `MOCK_USER`
  (HP0002), rồi `docker compose -f docker/mock/docker-compose.yml restart fe` và **xoá cookie `access_token`
  cũ trong trình duyệt**.
- ⚠️ Stack này **chỉ dành cho dev/demo**, tuyệt đối không deploy.

### API nhân sự giả

Backend gọi `GET $HR_URL` lúc khởi động và định kỳ để lấy họ tên / email / bộ phận theo mã nhân viên.
Sửa danh sách trong `docker/mock/hralldata.json` (các trường: `MaNV`, `HoVaTen`, `Email`, `BoPhan`,
`PhongBan`, `ChucDanh`, `TrangThai`) rồi `restart mock-hr api`. Backend chịu lỗi mềm với API này —
nếu nó chết, hệ thống vẫn chạy, chỉ thiếu tên/email.

### Dữ liệu

DB dựng từ migration nên **chưa có khuôn nào** — Dashboard sẽ toàn số 0 cho tới khi bạn nhập.
Tạo dữ liệu qua giao diện (*Thêm khuôn*), hoặc nạp SQL:

```powershell
Get-Content data.sql -Raw | docker exec -i mock-postgres psql -U postgres -d mold_profile
```

---

## Cách 2 — Chạy từng phần để phát triển

**Yêu cầu:** JDK 21, Maven 3.9, Node 20+, Docker Desktop.

### 1) Database + schema

Schema dựng bằng **mybatis-migration** (backend không tự migrate lúc khởi động).

```powershell
cd mold-profile-be\docker\postgres
docker compose up -d                       # postgres :5432 (db mold_profile) + pgAdmin :5050

cd ..\..\mybatis-schema-migration
$env:MAVEN_OPTS='-Duser.timezone=Asia/Ho_Chi_Minh'
mvn migration:up "-Dmigration.env=local"

# seed roles + user dev HP0001 (ADMIN) / HP0002 (USER)
Get-Content ..\docker\postgres\dev-seed.sql -Raw | docker exec -i pms-postgres psql -U postgres -d mold_profile
```

Dựng lại sạch: `docker compose down -v && docker compose up -d` rồi `migration:up` lại.

> ⚠️ **Bẫy timezone:** máy đặt TZ `Asia/Saigon` khiến Postgres 16 báo `FATAL: invalid value for parameter "TimeZone"`.
> Luôn truyền `-Duser.timezone=Asia/Ho_Chi_Minh` (hoặc `UTC`).

### 2) Backend (:9000)

Từ `mold-profile-be/`:

```powershell
$env:JAVA_HOME='<đường dẫn JDK 21>'
$env:SPRING_PROFILES_ACTIVE='development'
$env:HR_ENABLED='false'                     # không gọi hệ thống nhân sự thật
$env:CODIEN_ENABLED='false'                 # tắt cổng quyền Cơ điện, dùng stub
$env:CODIEN_STUB_EXISTING_UIDS='6925'       # uid của SUPERADMIN trong cookie dev
$env:CODIEN_STUB_MOLDPROFILE_UIDS='2'       # uid của user thường
mvn -pl application/api -am spring-boot:run "-Dspring-boot.run.jvmArguments=-Duser.timezone=Asia/Ho_Chi_Minh"
```

- Health: http://localhost:9000/api/v1/actuator/health
- Swagger: http://localhost:9000/api/v1/swagger-ui.html

### 3) Frontend (:3000)

```bash
cd mold-profile-fe
npm install
npm run dev
```

Vite proxy `/api/v1` → `http://localhost:9000`, nên frontend và backend **cùng origin** — cookie và Bearer
token đi qua không vướng CORS.

### 4) Vượt SSO khi chạy local

Mở http://localhost:3000 (sẽ vào trang "Không có quyền truy cập"), mở **DevTools → Console**, dán:

```js
const b64u = o => btoa(JSON.stringify(o)).replace(/\+/g,'-').replace(/\//g,'_').replace(/=+$/,'');
document.cookie = `access_token=${b64u({alg:'HS256'})}.${b64u({sub:'HP0001',role:'SUPERADMIN',uid:6925})}.sig; path=/`;
location.reload();
```

User thường: đổi `sub:'HP0002', role:'USER', uid:2`.

---

## Kiểm thử

```powershell
cd mold-profile-be ; mvn clean test -pl application/api -am    # backend (H2)
cd mold-profile-fe ; npm run typecheck ; npm run test -- --run # frontend
```
