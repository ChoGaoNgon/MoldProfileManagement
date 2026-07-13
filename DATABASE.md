# Các bảng dữ liệu (PostgreSQL — DB `mold_profile`)

Mô tả ngắn gọn 28 bảng. Quy ước chung: khoá chính tự tăng, các cột kiểm toán
`created_by / created_at / updated_by / updated_at`, và **xoá mềm** bằng `del_flag` (`0` = còn dùng,
`1` = đã xoá). Mọi truy vấn đều lọc `del_flag = 0`.

## Khuôn

| Bảng | Mô tả |
|---|---|
| `molds` | **Bảng trung tâm.** Mỗi dòng là 1 khuôn (55 cột): mã, tên, khách hàng, thông số kỹ thuật (cavity, runner, trọng lượng…), vị trí kho, `stage` (giai đoạn: `develop` khuôn mới → `production` khuôn sản xuất), `status` (`active` / `maintenance` / `repair` / `stopped`), số shot (`total_shots`, `shots_after_maint`) và ngưỡng bảo dưỡng (`maint_shot_threshold`, `max_maint_days`). |
| `mold_products` | Các mã sản phẩm mà một khuôn sản xuất ra (1 khuôn – nhiều mã SP). |
| `activity_log` | Nhật ký thao tác: ai làm gì với khuôn nào, lúc nào (tạo/sửa/xoá khuôn, ghi shot, bảo dưỡng, sửa chữa…). `detail` lưu JSON giá trị trước/sau. Đây là nguồn cho tab "Lịch sử" của khuôn. |

## Khuôn mới — thử khuôn & bàn giao

| Bảng | Mô tả |
|---|---|
| `mold_trials` | Mỗi lần ghi nhận trong quá trình thử khuôn: nhận khuôn từ nhà máy, thử OK/NG, gửi đi sửa, sửa xong. Có số lần thử (T1/T2/T3…), ngày, nơi thử, kết quả. |
| `mold_trial_files` | Ảnh/tài liệu đính kèm một lần ghi nhận thử. |
| `mold_trial_conditions` | Bảng "ghi nhận hiện trạng" của một lần thử: từng hạng mục lỗi (mô tả, mã lỗi, nguyên nhân) và trạng thái đã giải quyết hay chưa. |
| `mold_trial_condition_files` | Ảnh/tài liệu của từng dòng hiện trạng. |
| `mold_milestones` | Kế hoạch mốc thử khuôn của từng khuôn (T0, T1, LPP…): ngày kế hoạch và ngày thực tế. Mốc quá hạn mà chưa có ngày thực tế → khuôn bị coi là **chậm tiến độ**. |
| `mold_handovers` | Hồ sơ bàn giao khuôn mới sang sản xuất: ngày bàn giao, người nhận, ghi chú. Bàn giao xong, khuôn chuyển `stage` sang `production`. |
| `mold_handover_files` | Tài liệu đính kèm hồ sơ bàn giao. |

## Khuôn sản xuất — bảo dưỡng

| Bảng | Mô tả |
|---|---|
| `maintenance_records` | Phiếu bảo dưỡng: bắt đầu → hoàn tất, kèm kết quả tổng (`Đạt` / `Theo dõi`). Hoàn tất sẽ reset số shot sau bảo dưỡng của khuôn về 0. |
| `maintenance_check_results` | Kết quả từng hạng mục trong check sheet của một phiếu bảo dưỡng (`pass` / `monitor`). |
| `maintenance_references` | Nội dung tham chiếu hiển thị khi bảo dưỡng: hướng dẫn, lưu ý, danh mục hạng mục check sheet (chỉ đọc). |

## Khuôn sản xuất — sửa chữa

| Bảng | Mô tả |
|---|---|
| `repairs` | Phiếu sửa chữa khuôn lỗi: danh mục lỗi, nội dung, nguyên nhân, phương án sửa, kế hoạch, cờ *NG chạy được / không chạy được*, trạng thái (`open` → `in_progress` → `done`), ngày bắt đầu/hoàn thành và kết quả thử khuôn sau sửa. Mỗi khuôn chỉ được có 1 phiếu chưa hoàn thành. |
| `repair_files` | Ảnh lỗi đính kèm phiếu sửa chữa. |

## Tài liệu & tệp

| Bảng | Mô tả |
|---|---|
| `files` | Kho tệp dùng chung: tên gốc, đường dẫn lưu trữ, kiểu, dung lượng. Mọi bảng `*_files` ở trên đều trỏ về đây. |
| `documents` | Tài liệu của khuôn (theo danh mục). |
| `document_versions` | Các phiên bản của một tài liệu. |
| `mold_cad_files` | File CAD của khuôn (dung lượng lớn, tách riêng khỏi tài liệu thường). |
| `master_data` | Danh mục dùng chung, phân theo `category_code`. Hiện có: `documentCategory` (loại tài liệu) và `defectType` (danh mục lỗi — nguồn cho thống kê "Top 10 lỗi"). |

## Người dùng & phân quyền

| Bảng | Mô tả |
|---|---|
| `users` | Nhân viên dùng hệ thống, khoá theo mã nhân viên (`emp_code`). Được tạo tự động khi đăng nhập lần đầu qua SSO; họ tên/email lấy từ hệ thống nhân sự. |
| `roles` | Vai trò (ví dụ `ADMIN`, `USER`). |
| `permissions` | Danh sách quyền chi tiết (`mold.view`, `mold.edit`, `maintenance.record`, `incident.create`…). |
| `role_permissions` | Vai trò có những quyền nào. |
| `user_roles` | Người dùng thuộc những vai trò nào. |
| `user_permissions` | Quyền cấp/thu riêng cho một người dùng, đè lên quyền theo vai trò. |
| `route_permissions` | **Bản đồ API → quyền**: mỗi endpoint (method + đường dẫn) cần quyền gì. API chưa khai báo ở đây sẽ bị từ chối (403) — mặc định là cấm. |

## Hệ thống

| Bảng | Mô tả |
|---|---|
| `changelog` | Do công cụ migration quản lý: ghi lại các script schema đã chạy. Không sửa tay. |
