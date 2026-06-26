# Luồng xác thực (cookie SSO cùng domain + kiểm quyền)

Tài liệu mô tả **toàn bộ luồng xác thực**, bắt đầu từ việc lấy cookie
cùng domain do portal đặt, đến khi người dùng vào màn hình tổng quan. 
---

## 1. Tổng quan & nguyên tắc

MoldProfileManagement **không có màn đăng nhập**. Danh tính người quản lý đến từ
một **portal khác cùng domain** đã xác thực sẵn và đặt cookie `access_token` (một JWT).
MoldProfileManagement chỉ **đọc lại** cookie đó, xác minh người dùng bằng cách truy cập vào DB SPM lấy ra danh sách quyền gắn với userId, nếu tồn tại và có quyền MOLD_PROFILE trong danh sách quyền trả về thì user đó xác thực thành công và có thể vào trang quản lý khuôn
rồi tự cấp một JWT admin của chính mình để bảo vệ các API quản lý.

Nguyên tắc cốt lõi (chốt với user trong spec):

1. **Cookie cùng domain** — portal và MoldProfileManagement chạy cùng domain để trình duyệt tự gửi cookie sang. Cookie chia sẻ **theo domain, không theo port**.
2. **Backend đứng ra kiểm**, frontend không tự decode cookie.
3. **Chỉ `decode` JWT cookie, KHÔNG verify chữ ký** (chưa có khoá public của portal).
   Rào chắn an toàn thực sự là **HR-check + quyền MOLD_PROFILE ** ở phía server
4. **Fail-closed**: service quyền lỗi/timeout → không cấp quyền.
5.  Với "role": "SUPERADMIN" khi decode jwt access_token lấy từ cookie thì sẽ có full quyền luôn. 
---

## 2. Tiền đề: cookie cùng domain

Để cookie `access_token` đến được MoldProfileManagement, **bắt buộc** MoldProfileManagement phục vụ trên **cùng
domain với portal** (cookie không phân biệt port). Ví dụ cả hai cùng `apps.htmp.vn`.

- Portal sau khi xác thực sẽ **set cookie `access_token`** (JWT) và **redirect** người
  dùng sang MoldProfileManagement.
- JWT trong cookie (sau khi portal chỉnh theo yêu cầu) chứa tối thiểu:
  - **`sub`** = **MaNV** (chuỗi, vd `HP0001`) — dùng để tra HR.
  - **`uid`** = **id số** của user — dùng để gọi service phân quyền.
  - **`role`** = **role** của user — dùng để kiểm tra quyền chức năng, với role là SUPERADMIN sẽ có thể thao tác toàn bộ chương trình mà không có giới hạn.

> Nếu khác domain → cookie không tới → khu Quản lý sẽ **không hiện** (xem mục Sự cố).

---

## 3. Luồng admin — từng bước (chi tiết code)

### Bước 1–2: Portal đặt cookie & redirect
Ngoài phạm vi gauge-rr. Portal xác thực, set cookie `access_token`, redirect sang
gauge-rr trên cùng domain.

---

## 4. Bảo mật — caveat đã biết

- **Không verify chữ ký JWT cookie**: kẻ giả mạo cookie cùng domain có thể qua được bước
  `decode`. Rào chắn thật là **HR-check + quyền MOLD_PROFILE** ở server. 
- **Fail-closed**: không cấp quyền khi service quyền lỗi/timeout.

---
