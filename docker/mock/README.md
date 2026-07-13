# Stack MOCK — chạy 1 lệnh, vào thẳng giao diện, không cần đăng nhập

> ⚠️ **Chỉ dùng cho dev/demo.** Stack này cố tình giả mạo cookie SSO và bỏ qua cổng kiểm tra
> quyền Cơ điện. Không bao giờ dùng cấu hình này ngoài máy dev.

## Chạy

```powershell
# từ thư mục gốc repo
docker compose -f docker/mock/docker-compose.yml up --build
```

Lần đầu mất ~5–10 phút (build backend bằng Maven + build frontend bằng Vite). Sau đó:

| Địa chỉ | Là gì |
|---|---|
| **http://localhost:7900** | **Giao diện — mở là vào thẳng, không có màn đăng nhập** |
| http://localhost:7991/api/v1/swagger-ui.html | Swagger của backend |
| http://localhost:7992/api/hralldata | API nhân sự giả (danh sách user) |
| localhost:7993 | Postgres (`postgres` / `123456`, DB `mold_profile`) |

> Dải cổng 79xx tách hẳn khỏi bộ dev thật (3000 / 9000 / 9999 / 5432) để **chạy song song không đụng nhau**.
> Đổi được qua biến môi trường: `MOCK_FE_PORT`, `MOCK_API_PORT`, `MOCK_HR_PORT`, `MOCK_PG_PORT`.

Dừng và xoá sạch dữ liệu:

```powershell
docker compose -f docker/mock/docker-compose.yml down -v
```

## Gồm những gì

| Service | Vai trò |
|---|---|
| `postgres` | DB rỗng |
| `migrate` | Chạy 34 script mybatis-migrations (backend **không** tự migrate lúc boot), xong thì thoát |
| `seed` | Nạp `dev-seed.sql`: role ADMIN/USER + 2 user dev |
| `mock-hr` | nginx trả `hralldata.json` — **thay hệ thống nhân sự thật** |
| `api` | Backend Spring Boot |
| `fe` | nginx phục vụ SPA + proxy `/api/v1` + **tự set cookie SSO giả** |

Thứ tự khởi động được ràng buộc bằng `depends_on` (`service_healthy` / `service_completed_successfully`),
nên chỉ cần một lệnh `up` là đủ — không phải chạy migration bằng tay.

## Vì sao không cần đăng nhập

Ứng dụng **không có form đăng nhập**: nó gọi `GET /auth/session` và dựa vào **cookie của portal SSO**
để biết bạn là ai. Backend chỉ **đọc payload** cookie đó, **không verify chữ ký** — nên một JWT giả là đủ.

`fe-nginx.conf` gắn `Set-Cookie` vào mọi response HTML:

```
access_token = <JWT giả>   payload: {"sub":"HP0001","uid":6925,"role":"SUPERADMIN"}
```

Cookie có mặt ngay ở response `index.html`, trước khi JS chạy → lần bootstrap đầu tiên đã có session.
Cổng kiểm tra quyền Cơ điện (MySQL nội bộ, không có trong repo) được tắt bằng `CODIEN_ENABLED=false`
và thay bằng stub uid — xem `docker-compose.yml`.

### Đổi user đang đăng nhập

Trong `fe-nginx.conf`, đổi dòng `add_header Set-Cookie ...`:

| User | Quyền | Token (dòng `MOCK_USER` đã ghi sẵn trong file) |
|---|---|---|
| **HP0001** (mặc định) | SUPERADMIN — toàn quyền | đang dùng |
| **HP0002** | role `USER` — chỉ xem khuôn / dashboard / bảo dưỡng / tài liệu | bỏ comment dòng MOCK_USER |

Đổi xong: `docker compose -f docker/mock/docker-compose.yml restart fe`, rồi **xoá cookie cũ trong
trình duyệt** (DevTools → Application → Cookies → xoá `access_token`) và tải lại trang.

## API nhân sự giả (`hralldata`)

Backend gọi `GET $HR_URL` lúc khởi động và mỗi `HR_RELOAD_INTERVAL` (đang để 5 phút) để lấy
họ tên / email / bộ phận theo mã nhân viên. Sửa danh sách user trong `hralldata.json`
(schema: `MaNV`, `HoVaTen`, `Email`, `BoPhan`, `PhongBan`, `ChucDanh`, `TrangThai`) rồi:

```powershell
docker compose -f docker/mock/docker-compose.yml restart mock-hr api
```

> Mã nhân viên trong `hralldata.json` nên khớp `sub` của cookie (mặc định `HP0001`) để tên hiển thị đúng.
> Backend **fail-soft** với API này: nếu `mock-hr` chết, backend vẫn chạy, chỉ thiếu tên/email.

## Dữ liệu nghiệp vụ

DB dựng từ migration nên **chưa có khuôn nào** — Dashboard sẽ toàn số 0 cho tới khi bạn nhập.
Tạo dữ liệu qua chính giao diện (nút *Thêm khuôn*), hoặc đổ SQL của bạn vào:

```powershell
Get-Content data.sql -Raw | docker exec -i mock-postgres psql -U postgres -d mold_profile
```

## Khác gì bộ compose "thật" (`mold-profile-be/docker/*`)

| | Compose thật | Stack mock |
|---|---|---|
| Đăng nhập | Cookie do portal SSO công ty cấp | Cookie giả do nginx FE tự set |
| Gate quyền Cơ điện | MySQL nội bộ (dump ngoài repo) | Tắt, dùng stub uid |
| API nhân sự | Hệ thống HR thật | `mock-hr` + `hralldata.json` |
| Migration | Chạy tay bằng Maven | Service `migrate` tự chạy |
| Số lệnh phải gõ | nhiều compose + migrate + seed | **1** |
