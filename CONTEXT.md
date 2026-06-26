# Webapp Quản lý Hồ sơ Khuôn — HTMP

## 1. Tổng quan dự án

**Tên dự án:** Webapp Quản lý Hồ sơ Khuôn  
**Công ty:** HTMP  
**Stack backend:** Spring Boot (Spring Batch cho cronjob)  
**Mục đích:** Quản lý toàn bộ vòng đời khuôn ép nhựa — từ khi nhận khuôn mới, thử khuôn, bàn giao, đưa vào sản xuất, bảo trì bảo dưỡng, đến quản lý sự cố và tài liệu.

### 1.1. Các bộ phận liên quan

| Mã bộ phận | Tên | Vai trò chính |
|---|---|---|
| NMD | Phòng New Model | Nhận khuôn mới từ nhà máy, thử khuôn, đánh giá OK/NG, bàn giao sang Bộ phận khuôn |
| MOLD | Bộ phận khuôn | Tiếp nhận khuôn từ NMD, quản lý hồ sơ bảo trì, thực hiện bảo dưỡng, cấp khuôn cho sản xuất |
| FACTORY | Nhà máy khuôn | Cung cấp khuôn ban đầu, sửa chữa khuôn khi NG |
| PROD | Phòng Sản xuất | Sử dụng khuôn để sản xuất, nhập số shot sau mỗi lô SX |
| PC | Phòng PC (Kế hoạch) | Lập kế hoạch sản xuất, lập kế hoạch bảo dưỡng khuôn |
| QC | Phòng QC | Kiểm tra chất lượng, báo cáo sự cố NG trong sản xuất |

### 1.2. Vòng đời khuôn (lifecycle)

```
Nhà máy khuôn giao khuôn mới
  → NMD nhận khuôn, thêm vào hệ thống
  → NMD thử khuôn (T1, T2, T3...)
    → NG → Lập báo cáo NG → Gửi nhà máy sửa → Nhà máy sửa xong → Thử lại
    → OK → NMD đề nghị bàn giao sang Bộ phận khuôn
  → Bộ phận khuôn kiểm tra → Ký nhận (approve) hoặc Trả lại NMD (reject)
  → Khuôn đưa vào sản xuất
    → Sản xuất sử dụng → Nhập số shot sau mỗi lô
    → Hệ thống theo dõi ngưỡng bảo trì (theo shot + thời gian)
    → Khi đạt ngưỡng → PC lập kế hoạch → Bộ phận khuôn bảo dưỡng → Reset shot
  → Nếu sự cố NG trong SX → QC/Sản xuất báo cáo → Bộ phận khuôn sửa chữa
  → Khi hết đơn hàng / không cần sử dụng:
    → Trả khuôn về nhà máy (Bộ phận bảo dưỡng khuôn thực hiện)
    → DROP khuôn — cất vào kho lưu trữ
```

---

## 2. Cấu trúc màn hình & Navigation

### 2.1. Sidebar (thanh điều hướng trái)

| # | Mục | View key | Mô tả |
|---|---|---|---|
| 1 | Tổng quan | `dashboard` | Dashboard KPI + cảnh báo + hoạt động gần đây |
| 2 | Danh sách khuôn | `list` | Bảng danh sách toàn bộ khuôn |
| 3 | Bảo trì & cảnh báo | `maintenance` | Theo dõi bảo trì toàn nhà máy + cấu hình |
| 4 | Tài liệu | `documents` | Thư viện tài liệu theo bộ phận |
| 5 | Nhật ký hoạt động | `activity` | Log toàn bộ thao tác trên hệ thống |
| 6 | Cấu hình quyền | `permissions` | Phân quyền chức năng cho nhân viên |
| 7 | Master Data | `master` | Quản lý danh mục dữ liệu dùng chung |
| 8 | Batch / Cronjob | `batch` | Theo dõi Spring Batch job log |

### 2.2. Header

- Tiêu đề trang + mô tả ngắn (thay đổi theo view)
- Dropdown **"Góc nhìn bộ phận"**: Tất cả / NMD / Bộ phận khuôn / Sản xuất / Phòng PC

---

## 3. Chi tiết từng màn hình

### 3.1. Tổng quan (Dashboard)

**Route:** `dashboard`

#### KPI Cards (5 ô)
| KPI | Mô tả | Click → |
|---|---|---|
| Tổng số khuôn | Tổng khuôn đang quản lý | → Danh sách khuôn |
| Phát triển / chờ bàn giao | Khuôn đang ở NMD (stage = develop hoặc handover) | → Danh sách khuôn |
| Khuôn MP | Khuôn Mass Production — đang sản xuất (stage = production) | → Danh sách khuôn |
| Cần chú ý bảo trì | Số khuôn gần hạn + đến hạn + quá hạn bảo trì | → Bảo trì & cảnh báo |
| Khuôn đang sự cố | Số khuôn có sự cố chưa sửa | → Danh sách khuôn |

#### Section: Cảnh báo bảo trì
- Danh sách khuôn có mức sử dụng ≥ (100% - warnPct)%
- Mỗi dòng: mã khuôn, badge trạng thái (Gần đến hạn / Đến hạn / Quá hạn), lý do, % mức sử dụng
- Click → Chi tiết khuôn
- **Nút "Xem thêm cảnh báo →"** ở cuối section → Chuyển sang màn hình Bảo trì & cảnh báo

#### Section: Hoạt động gần đây
- Timeline 7 sự kiện gần nhất (tất cả các khuôn)
- Mỗi dòng: ngày, badge bộ phận, mã khuôn, tiêu đề sự kiện
- Click → Chi tiết khuôn tương ứng
- **Nút "Xem thêm hoạt động →"** → Chuyển sang màn hình Nhật ký hoạt động

#### Section: Top 10 khuôn hay gặp sự cố
- Bảng: Mã khuôn, Tên khuôn, Tổng số sự cố
- Click → Chi tiết khuôn (tab Khuôn sự cố)
- Chỉ hiện khi có ít nhất 1 khuôn có sự cố

---

### 3.2. Danh sách khuôn

**Route:** `list`

#### Thanh công cụ
- **Input tìm kiếm:** Tìm theo mã khuôn, tên, model, khách hàng
- **Label:** "X khuôn" (số lượng kết quả)
- **Nút "＋ Thêm khuôn mới (NMD nhận từ nhà máy)"** → Mở modal Thêm khuôn

#### Bảng danh sách
| Cột | Mô tả |
|---|---|
| Mã khuôn | Mã khuôn (mono font) |
| Tên khuôn / Khách hàng | Tên khuôn + dòng phụ: khách hàng · model |
| Giai đoạn | Badge: Đang phát triển / Chờ bàn giao / Đang sản xuất / Đang bảo trì / Lưu kho |
| Tình trạng | Text trạng thái |
| Tổng shot | Số shot tích lũy (tabular-nums, align right) |
| Bảo trì | Badge trạng thái bảo trì + % mức sử dụng |

- Click dòng → Chi tiết khuôn

#### Phân trang
- Hiển thị **10 khuôn/trang**
- Thanh phân trang: nút **‹ Trước** | số trang (highlight trang hiện tại) | **Sau ›**
- Label: "Trang X / N (Y khuôn)"
- Tìm kiếm reset về trang 1

---

### 3.3. Chi tiết khuôn (Mold Detail)

**Route:** `detail` (với `moldId`)

#### Header
- Nút **"‹ Danh sách khuôn"** → Quay về danh sách
- Tên khuôn + badge giai đoạn
- Mã khuôn, khách hàng, model, vị trí khuôn
- **Nút "＋ Nhập số shot SX"** (khi stage = production/maintenance) → Mở modal nhập shot
- **Nút "Trả khuôn"** (khi stage = production/maintenance) → Modal trả khuôn về nhà máy
- **Nút "DROP khuôn"** (khi stage = production/maintenance) → Modal cất khuôn vào kho
- **Nút hành động** (tuỳ giai đoạn):
  - Khuôn chờ bàn giao → **"Thực hiện bàn giao →"** → Modal bàn giao
  - Khuôn NMD đang phát triển → Không có

#### 6 Tab

##### Tab 1: Tổng quan (`overview`)
- Grid 2 cột hiển thị thông tin khuôn theo nhóm:
  - **Định danh khuôn** (NMD): Khách hàng, Model, Mã khuôn, Mã HI, Tên khuôn, Die no
  - **Thông số khuôn** (NMD): Loại khuôn, Số cavity, Loại gate, Hot runner, Ốc nước, Van dầu, Trọng lượng, Đường kính bạc phun, Vòng định vị, Kích thước (R×C×D), Loại bề mặt
  - **Cơ cấu & date code** (NMD): Insert sets, Lifter, Slider, Chốt date, Conector, Cuộn cắt khí, Date code
  - **Vật liệu & nhựa** (NMD): Nhiệt độ khuôn, Màu nhựa, Tính chất nhựa, Vật liệu lõi khuôn
  - **Tiếp nhận & vị trí** (Bảo trì): Ngày nhận, Phân loại HSK, Vị trí HSK, Vị trí khuôn, Tình trạng, Trạng thái
  - **Sản xuất & bảo dưỡng** (Bảo trì): Shot bảo hành, Tổng shot, Ngày SX cuối, Ngày BD gần nhất, Shot lúc BD, Shot sau BD, Ngưỡng shot bảo trì, TG bảo trì tối đa
  - **Lưu ý & ghi chú** (Bảo trì): Điểm chú ý đặc biệt, Điểm chú ý bảo trì, Ghi chú
- **Section File khuôn 3D / CAD** (Khuôn):
  - Upload file khuôn: .elt, .dwg, .gltf, .glb, .ifc, .stp
  - Mỗi file: badge loại file (màu theo định dạng), tên, dung lượng, ngày upload
  - **Nút "Xem 3D"** → Mở modal 3D Viewer fullscreen (tích hợp xeokit / HOOPS / glTF viewer)
  - **Nút ×** xóa file
- **Section Danh sách sản phẩm** (NMD): 1 khuôn có nhiều sản phẩm
  - Hiển thị các mã SP dạng chip (tag) với nút × để xóa
  - Input + nút **"＋ Thêm SP"** để thêm mã sản phẩm mới
- **Section Lịch sử nhập số shot SX** (nếu có dữ liệu): Timeline các lần nhập shot

##### Tab 2: Thử khuôn — NMD (`trial`)
- **Thanh nút ghi nhận** (chỉ hiện khi stage = develop/handover):
  - **"＋ Nhận bàn giao từ nhà máy"** → Modal ghi nhận (type = receive)
  - **"＋ Ghi nhận thử khuôn (OK/NG)"** → Modal ghi nhận (type = trial)
  - **"＋ Gửi nhà máy sửa"** → Modal ghi nhận (type = send)
  - **"＋ Nhà máy sửa xong"** → Modal ghi nhận (type = fixed)
- **Timeline:** Lịch sử thử khuôn & sửa khuôn (NMD ↔ Nhà máy)
  - Mỗi mốc: ngày, badge bộ phận, badge trạng thái, tiêu đề, mô tả
  - Nếu NG: khung đỏ liệt kê các lỗi
  - Nếu gửi sửa: hiện nơi sửa
  - Nếu sửa xong: khung xanh liệt kê hạng mục đã thực hiện

##### Tab 3: Bàn giao (`handover`)
- **Timeline:** Lịch sử bàn giao NMD → Bộ phận khuôn + trả khuôn + DROP
  - Đề nghị bàn giao, Đang chờ kiểm tra, Ký nhận / Trả lại (NG)
  - Trả khuôn về nhà máy (event `returned`)
  - DROP khuôn — cất vào kho (event `dropped`)

##### Tab 4: Khuôn sự cố (`incidents`)
- **Thanh nút** (khi stage = production/maintenance):
  - **"＋ Ghi nhận sự cố NG"** → Modal ghi nhận sự cố
- **Danh sách sự cố:** Mỗi sự cố là 1 card với:
  - Badge mức độ: **NG-1** (nhẹ, xanh), **NG-2** (trung bình, vàng), **NG-3** (nghiêm trọng, cam), **NG-4** (rất nghiêm trọng, đỏ)
  - Badge trạng thái: **Chưa sửa** (đỏ) / **Đã sửa** (xanh)
  - Thông tin: Ngày phát sinh, Người báo, Lỗi NG, Nguyên nhân, Phương án sửa, Nơi sửa, Ngày sửa xong
  - Kết quả sửa (nếu đã sửa)
  - **File hồ sơ NG** (danh sách file đính kèm khi ghi nhận sự cố)
  - **File hồ sơ sửa** (danh sách file đính kèm khi ghi nhận sửa xong)
  - **Nút "＋ Ghi nhận sửa chữa xong"** (khi chưa sửa) → Modal ghi nhận sửa

##### Tab 5: Bảo trì & bảo dưỡng (`maintenance`)
- **2 Gauge (thanh tiến trình):**
  - Theo số shot: shot sau bảo dưỡng / ngưỡng bảo trì
  - Theo thời gian: ngày kể từ BD gần nhất / TG tối đa (≤ 8 tháng)
  - Mốc cảnh báo 85% (đường dọc trên gauge)
  - Màu: xanh (<85%), vàng (85-99%), đỏ (≥100%)
- **Thanh nút:**
  - **"＋ Ghi nhận sự cố NG"** → Modal ghi nhận NG trong bảo trì
  - **"＋ Ghi nhận bảo dưỡng (reset shot)"** → Tạo event bảo dưỡng, reset shotsAfterMaint=0, cập nhật lastMaintDate
  - **"⚙ Cấu hình ngưỡng"** → Modal cấu hình ngưỡng từng khuôn
- **Timeline:** Lịch sử bảo dưỡng & sản xuất
  - Events: Bảo dưỡng định kỳ, Phòng PC lập kế hoạch, Sản xuất nhập shot, Sự cố NG
  - Sự cố NG: hiện chi tiết (Ngày phát sinh, Lỗi, Nguyên nhân, Phương án, Nơi sửa, Ngày sửa xong)
  - Nút **"Cập nhật ngày sửa xong"** cho sự cố chưa có ngày sửa

##### Tab 6: Tài liệu (`docs`)
- **Thanh công cụ:** Input tìm kiếm + nút **"＋ Thêm tài liệu"**
- **Danh sách tài liệu** riêng của khuôn:
  - Badge loại file (PDF/XLSX/DOCX, màu theo loại)
  - Badge bộ phận (NMD / Bộ phận khuôn)
  - Phiên bản hiện hành (version + ngày + người upload)
  - **Nút "↑ Tải lên version"** → Thêm version mới cho tài liệu
  - **Nút "Lịch sử (N)"** → Expand/collapse danh sách phiên bản cũ
  - Bảng phiên bản: version, ngày, ghi chú, người upload, dung lượng, tag "Hiện hành"

---

### 3.4. Bảo trì & cảnh báo (toàn nhà máy)

**Route:** `maintenance`

#### Section: Cấu hình cảnh báo
- **Input "Cảnh báo trước ngưỡng"**: 1–50% (mặc định 15%)
- Hệ thống cảnh báo khi khuôn đạt (100% - warnPct) trước mốc bảo trì

#### Filter buttons
- Tất cả / Quá hạn / Đến hạn / Gần đến hạn / Bình thường

#### Danh sách khuôn
- Mỗi khuôn: card với viền trái màu trạng thái
  - Mã khuôn, tên, badge trạng thái bảo trì
  - 2 gauge nhỏ (shot + thời gian) với current/limit
  - **Nút "Xem hồ sơ ›"** → Chi tiết khuôn
- **Load more:** Hiện 5 khuôn đầu, nút **"Tải thêm khuôn ↓"** để load thêm 5 khuôn mỗi lần
- Label: "X / Y khuôn"

---

### 3.5. Tài liệu (thư viện chung)

**Route:** `documents`

#### Thanh công cụ
- Input tìm kiếm tên tài liệu
- **Nút "＋ Thêm tài liệu mới"** → Modal thêm tài liệu

#### Danh sách theo bộ phận
- Nhóm: **Tài liệu NMD** + **Tài liệu Bộ phận khuôn & Bảo trì**
- Mỗi tài liệu: giống tab Tài liệu trong chi tiết khuôn (upload version, lịch sử)

#### Tài liệu mẫu
| Tên | Bộ phận | Loại |
|---|---|---|
| Hướng dẫn sử dụng & vận hành khuôn (chung) | NMD | PDF |
| Hướng dẫn bảo trì khuôn (chung) | MOLD | PDF |
| Tiêu chuẩn kiểm tra & nghiệm thu khuôn | MOLD | XLSX |
| QUY ĐỊNH BỘ PHẬN BẢO TRÌ KHUÔN | MOLD | PDF |

---

### 3.6. Nhật ký hoạt động

**Route:** `activity`

- **Label:** "X / Y hoạt động" (đã load / tổng)
- **Timeline:** Tất cả sự kiện từ mọi khuôn, sắp xếp mới → cũ
  - Mỗi dòng: ngày, badge bộ phận, mã khuôn, tiêu đề
  - Click → Chi tiết khuôn tương ứng
- **Load more:** Hiện 20 dòng đầu, nút **"Tải thêm hoạt động ↓"** hoặc scroll xuống cuối → load thêm 20 dòng

---

### 3.7. Cấu hình quyền

**Route:** `permissions`

#### Khu vực trái — Danh sách nhân viên (320px)
- **Input tìm kiếm** nhân viên theo tên
- **Cây tổ chức** (expand/collapse):
  - Cấp 1: Phòng (VD: Phòng NMD, Phòng Khuôn, Phòng Sản xuất, Phòng QC, Phòng PC, Ban quản lý)
  - Cấp 2: Bộ phận/Tổ (VD: Tổ NMD 1, Tổ bảo trì khuôn)
  - Cấp 3: Nhân viên (checkbox bên cạnh)
- **Footer:** "X nhân viên đã chọn"
- **Section Nhóm quyền nhanh:**
  - Danh sách nhóm đã tạo (click → chọn lại tất cả nhân viên trong nhóm)
  - Mỗi nhóm: tên, số người, nút × xóa
  - Khi có nhân viên đã chọn: input tên nhóm + nút **"＋ Tạo nhóm"**

#### Khu vực phải — Bảng quyền
- Chỉ hiện khi có ít nhất 1 nhân viên được chọn
- Khi chưa chọn: "Chọn nhân viên ở bên trái để phân quyền."

##### Danh sách nhóm quyền

| Nhóm quyền | Quyền cụ thể |
|---|---|
| **Quản lý khuôn** | Xem danh sách khuôn, Thêm khuôn mới, Sửa thông tin khuôn, Xóa khuôn |
| **Thử khuôn (NMD)** | Xem lịch sử thử khuôn, Ghi nhận thử khuôn, Ghi nhận gửi/nhận sửa khuôn |
| **Bàn giao** | Xem lịch sử bàn giao, Đề nghị bàn giao, Ký nhận / Reject bàn giao |
| **Khuôn sự cố** | Xem sự cố, Ghi nhận sự cố NG, Ghi nhận sửa chữa xong |
| **Bảo trì & bảo dưỡng** | Xem lịch sử bảo trì, Ghi nhận bảo dưỡng (reset shot), Cấu hình ngưỡng bảo trì |
| **Nhập số shot SX** | Xem lịch sử shot, Nhập số shot sản xuất |
| **Tài liệu** | Xem tài liệu, Tải lên tài liệu / version mới, Thêm tài liệu mới |
| **Hệ thống** | Xem tổng quan (Dashboard), Xem nhật ký hoạt động, Quản lý Master Data, Cấu hình quyền người dùng |

- Mỗi nhóm có nút **"Chọn tất cả"**
- Checkbox quyền: tick = bật, untick = tắt, áp dụng cho tất cả nhân viên đang chọn

---

### 3.8. Master Data

**Route:** `master`

#### Layout 2 cột
- **Trái (260px):** Danh sách danh mục master (click chuyển danh mục)
- **Phải:** Bảng dữ liệu + form thêm/sửa inline

#### Thanh công cụ (bên phải)
- Tiêu đề danh mục + mô tả + số mục
- **Input tìm kiếm** theo code/tên/mô tả
- **Nút "＋ Thêm mục"** → Mở form inline phía trên bảng

#### Form thêm/sửa inline
- Fields: Mã (code), Tên*, Mô tả, Màu (hex, tuỳ chọn), Checkbox Hoạt động
- **Nút:** Huỷ | Lưu

#### Bảng dữ liệu
| Cột | Mô tả |
|---|---|
| Code | Mã danh mục (mono) |
| Tên | Tên hiển thị |
| Mô tả | Mô tả ngắn |
| Màu | Ô màu (nếu có) |
| Trạng thái | Badge: Hoạt động (xanh) / Vô hiệu (xám) |
| Hành động | Nút Sửa + Nút Tắt/Bật |

#### 12 Danh mục Master

| # | Key | Label | Mô tả | Dữ liệu mẫu |
|---|---|---|---|---|
| 1 | `severity` | Mức độ sự cố NG | Phân loại mức độ nghiêm trọng | NG-1 (nhẹ), NG-2 (trung bình), NG-3 (nghiêm trọng), NG-4 (rất nghiêm trọng) |
| 2 | `stage` | Giai đoạn khuôn | Trạng thái vòng đời khuôn | develop, handover, production, maintenance, storage |
| 3 | `moldType` | Loại khuôn | Phân loại cấu trúc khuôn | Mochi (2 tấm), 3 tấm, Hot runner, Stack mold |
| 4 | `gateType` | Loại gate (cổng) | Kiểu cổng phun nhựa | Side gate, Submarine gate, Pin gate, Valve gate, Direct gate |
| 5 | `surface` | Loại bề mặt | Kiểu xử lý bề mặt khuôn | Nhám (VDI 24), Bóng gương (SPI A1), Texture/vân, Mờ (Matte) |
| 6 | `plastic` | Tính chất nhựa | Loại nhựa sử dụng | ABS, PA66-GF30, PC+ABS, PMMA, POM, PC, PP-TD20 |
| 7 | `coreMaterial` | Vật liệu lõi khuôn | Vật liệu chế tạo lõi | NAK80, SKD61, S136, STAVAX |
| 8 | `department` | Bộ phận / Phòng ban | Danh sách bộ phận trong hệ thống | NMD, Bộ phận khuôn, Sản xuất, QC, PC |
| 9 | `location` | Vị trí lưu khuôn | Các vị trí kho / kệ lưu trữ | Kệ A (A100–A299), Kệ B (B100–B299), Kệ C, D, E |
| 10 | `customer` | Khách hàng | Danh sách khách hàng đặt khuôn | Denso, Panasonic, Stanley, Sumitomo |
| 11 | `docType` | Loại tài liệu | Phân loại tài liệu khuôn | PDF, XLSX, DOCX, DWG |
| 12 | `hskClass` | Phân loại HSK | Phân loại hồ sơ khuôn | 0 (phát triển), 1 (sản xuất), 2 (lưu kho) |

#### Data model — Master Item
```
id          String    ID (auto-generated)
code        String    Mã danh mục (VD: NG-1, side, NAK80)
name        String    Tên hiển thị
desc        String    Mô tả ngắn
color       String    Mã màu hex (tuỳ chọn, dùng cho severity, stage...)
active      boolean   Hoạt động / vô hiệu (mặc định true)
```

#### Lưu ý khi triển khai
- Các dropdown/select trên form thêm khuôn, ghi nhận sự cố, v.v. nên đọc từ Master Data thay vì hardcode
- Khi Master Item bị **Tắt** (active=false): không hiện trong dropdown nhưng vẫn giữ trong DB để dữ liệu cũ không bị mất tham chiếu
- Một số danh mục có **màu** (severity, stage) → hiển thị badge màu tương ứng trên UI
- Master Data là nền tảng để mở rộng: thêm danh mục mới chỉ cần khai báo thêm, không cần sửa code nhiều

---

### 3.9. Batch / Cronjob

**Route:** `batch`

#### Filter buttons
- Tất cả / Completed / Failed / Running

#### Danh sách Jobs
Mỗi job hiện dạng card:
- **jobName** (mono font, bold) + badge trạng thái lần chạy cuối
- **Cron expression** (mono, góc phải)
- Mô tả job
- Thông tin: Lịch (cronDesc), Chạy lần cuối (datetime), Thời gian (duration), Instances (số), Executions (số)
- Click → Modal chi tiết
- **Load more:** Hiện 5 jobs đầu, nút **"Tải thêm jobs ↓"** để load thêm 5 jobs mỗi lần
- Label: "X / Y jobs"

#### Modal chi tiết Job
- Header: jobName + cron + mô tả
- Danh sách **Job Instances:**
  - Instance ID + Job Parameters (JSON)
  - Danh sách **Job Executions** trong mỗi instance:
    - Badge status: COMPLETED (xanh) / FAILED (đỏ) / STARTED (xanh dương)
    - Execution ID, Step Name, Exit Code
    - Timestamps: Create Time, Start Time, End Time, Duration (hh:mm:ss)
    - Counters (6 ô màu): Read, Write, Skip, Commit, Rollback, Last Updated
    - **Exit Message** (mono, word-break) — hiện stack trace nếu lỗi

---

## 4. Danh sách Modal (popup)

### 4.1. Modal Thêm khuôn mới
- **Mở từ:** Nút "＋ Thêm khuôn mới" trên Danh sách khuôn
- **Form fields:**
  - Section "Thông tin khuôn (NMD cung cấp)": Mã khuôn*, Tên khuôn*, Khách hàng* (dropdown suggestion từ master `customer`), Model, Die no, Loại khuôn (dropdown từ master `moldType`), Số cavity, Loại gate (dropdown từ master `gateType`), Loại bề mặt (dropdown từ master `surface`), Kích thước, Trọng lượng, Nhiệt độ khuôn, Màu nhựa, Tính chất nhựa (dropdown từ master `plastic`), Vật liệu lõi khuôn (dropdown từ master `coreMaterial`), Phân loại HSK (dropdown từ master `hskClass`), Vị trí khuôn (dropdown từ master `location`), Vị trí HSK, Điểm chú ý đặc biệt
  - **Lưu ý UI:** Các field lấy từ Master Data dùng `<input>` + `<datalist>` — cho phép chọn từ danh sách HOẶC nhập tự do (suggestion dropdown)
  - Section "Thông số bảo trì": Ngưỡng số shot bảo trì (default 100000), TG bảo trì tối đa ngày (default 240)
  - Section "Danh sách sản phẩm": Input mã SP + nút "＋ Thêm SP", danh sách chip có nút × xóa
  - Section "File khuôn 3D / CAD": Upload file khuôn (.elt, .dwg, .gltf, .glb, .ifc, .stp), xem 3D trước khi lưu, xóa file
  - Section "Tài liệu đính kèm": Upload hướng dẫn sử dụng + Upload policy khuôn (nhiều file)
- **Nút:** Huỷ | Lưu & tạo hồ sơ khuôn
- **Hành vi khi lưu:** Tạo khuôn mới (stage=develop), tự tạo event "Nhận bàn giao khuôn từ nhà máy" trong trial timeline, chuyển đến chi tiết khuôn

### 4.2. Modal Thực hiện bàn giao
- **Mở từ:** Nút "Thực hiện bàn giao →" trên chi tiết khuôn (khi stage=handover)
- **Nội dung:** Checklist kiểm tra (đối chiếu thông số, tình trạng, tiêu chuẩn), textarea lý do trả lại
- **Nút:** Trả lại NMD (NG) | Ký nhận & cất kho →
  - **Ký nhận:** stage → production, tạo event approve trong handover timeline
  - **Trả lại:** tạo event reject, stage giữ handover

### 4.3. Modal Ghi nhận thử khuôn
- **Mở từ:** 4 nút trên tab Thử khuôn
- **Fields theo loại:**
  - `receive`: Ghi chú
  - `trial`: Kết quả (OK/NG), nếu NG → textarea lỗi (mỗi dòng 1 lỗi), Ghi chú
  - `send`: Nơi sửa, Ghi chú
  - `fixed`: Ghi chú
- **Nút:** Huỷ | Lưu ghi nhận
- **Hành vi:** Thêm event vào trial timeline, số lần thử tự tăng (T1, T2, T3...)

### 4.4. Modal Ghi nhận sự cố NG (tab Bảo trì)
- **Mở từ:** Nút "＋ Ghi nhận sự cố NG" trên tab Bảo trì & bảo dưỡng
- **Fields:** Lỗi NG*, Nguyên nhân, Phương án sửa, Nơi sửa, Ngày sửa xong (có thể để trống)
- **Nút:** Huỷ | Lưu sự cố NG
- **Hành vi:** Thêm event NG vào maint timeline

### 4.5. Modal Cập nhật sửa xong
- **Mở từ:** Nút "Cập nhật ngày sửa xong" trên event NG chưa có ngày sửa (tab Bảo trì)
- **Fields:** Ngày sửa xong, Ghi chú
- **Nút:** Huỷ | Xác nhận sửa xong

### 4.6. Modal Ghi nhận sự cố NG (tab Khuôn sự cố)
- **Mở từ:** Nút "＋ Ghi nhận sự cố NG" trên tab Khuôn sự cố
- **Fields:** Mức độ sự cố* (NG-1/NG-2/NG-3/NG-4), Người/bộ phận báo cáo*, Lỗi NG*, Nguyên nhân, Phương án sửa, Nơi sửa, Upload nhiều file hồ sơ
- **Nút:** Huỷ | Lưu ghi nhận

### 4.7. Modal Ghi nhận sửa chữa xong (tab Khuôn sự cố)
- **Mở từ:** Nút "＋ Ghi nhận sửa chữa xong" trên card sự cố chưa sửa
- **Fields:** Kết quả/ghi chú sửa chữa, Upload nhiều file hồ sơ sửa
- **Nút:** Huỷ | Lưu ghi nhận
- **Hành vi:** Cập nhật fixDate + fixNote + fixFiles, badge chuyển "Đã sửa"

### 4.8. Modal Nhập số shot SX
- **Mở từ:** Nút "＋ Nhập số shot SX" trên chi tiết khuôn
- **Fields:** Thông tin khuôn (readonly), Số shot lô SX*, Ghi chú
- **Nút:** Huỷ | Lưu số shot
- **Hành vi:** Cộng shot vào totalShots + shotsAfterMaint, tạo event trong shot history, cập nhật lastProdDate, hệ thống tự đánh giá lại cảnh báo bảo trì

### 4.9. Modal Cấu hình ngưỡng bảo trì
- **Mở từ:** Nút "⚙ Cấu hình ngưỡng" trên tab Bảo trì chi tiết khuôn
- **Fields:** Ngưỡng số shot bảo trì, TG bảo trì tối đa (ngày), Số shot bảo hành khuôn
- **Nút:** Huỷ | Lưu cấu hình

### 4.10. Modal Thêm tài liệu mới
- **Mở từ:** Nút "＋ Thêm tài liệu" (tab Tài liệu + trang Tài liệu chung)
- **Fields:** Tên tài liệu*, Bộ phận (NMD/MOLD), Loại file (PDF/XLSX/DOCX), Chọn file upload, Ghi chú phiên bản
- **Nút:** Huỷ | Lưu tài liệu
- **Hành vi:** Tạo tài liệu mới v1.0

### 4.11. Modal Trả khuôn
- **Mở từ:** Nút "Trả khuôn" trên chi tiết khuôn (khi stage = production/maintenance)
- **Fields:** Lý do trả khuôn*, Ghi chú
- **Nút:** Huỷ | Xác nhận trả khuôn
- **Hành vi:** stage → storage, condition = "Đã trả khuôn nhà máy", tạo event `returned` trong handover timeline

### 4.12. Modal DROP khuôn
- **Mở từ:** Nút "DROP khuôn" trên chi tiết khuôn (khi stage = production/maintenance)
- **Fields:** Vị trí cất kho*, Ghi chú
- **Nút:** Huỷ | Xác nhận DROP khuôn
- **Hành vi:** stage → storage, condition = "Đã DROP — lưu kho", cập nhật moldPos = vị trí cất, tạo event `dropped` trong handover timeline

### 4.13. Modal 3D Viewer
- **Mở từ:** Nút "Xem 3D" trên section File khuôn (tab Tổng quan + modal Thêm khuôn)
- **Nội dung:** Fullscreen dark viewer với header (tên file + loại) + vùng render 3D
- **Tích hợp thật:** xeokit SDK / HOOPS Communicator / Three.js glTF loader
- **Tính năng:** Xoay/zoom/pan, chọn component, section plane, đo kích thước, ẩn/hiện bộ phận, annotation
- **Nút:** × đóng

### 4.14. Modal Chi tiết Batch Job
- **Mở từ:** Click vào card job trên trang Batch/Cronjob
- **Nội dung:** Danh sách instances → executions (chi tiết ở mục 3.8)
- **Nút:** × đóng

---

## 5. Mức độ sự cố (Severity)

| Mức | Mô tả | Màu |
|---|---|---|
| NG-1 | Nhẹ — lỗi ngoại quan nhẹ, không ảnh hưởng chức năng | Xanh dương (#1d4ed8) |
| NG-2 | Trung bình — ảnh hưởng chất lượng, cần sửa chữa | Vàng (#b45309) |
| NG-3 | Nghiêm trọng — dừng sản xuất, thay phụ tùng | Cam (#c2410c) |
| NG-4 | Rất nghiêm trọng — hư hỏng nặng, nguy cơ mất khuôn | Đỏ (#b91c1c) |

---

## 6. Trạng thái khuôn (Stage)

| Stage key | Label | Mô tả |
|---|---|---|
| `develop` | Đang phát triển (NMD) | Khuôn đang ở NMD, chưa thử hoặc đang thử |
| `handover` | Chờ bàn giao | NMD đề nghị bàn giao, đang chờ Bộ phận khuôn kiểm tra |
| `production` | Đang sản xuất | Đã bàn giao, đang được sử dụng sản xuất |
| `maintenance` | Đang bảo trì | Đang bảo dưỡng tại tổ khuôn |
| `storage` | Lưu kho | Không sử dụng, lưu kho |

---

## 7. Trạng thái bảo trì (Maintenance Status)

Tính dựa trên 2 tiêu chí: **số shot** sau bảo dưỡng / ngưỡng VÀ **thời gian** kể từ BD gần nhất / TG tối đa. Lấy max(shotPct, timePct).

| Key | Label | Điều kiện | Màu |
|---|---|---|---|
| `ok` | Bình thường | pct < threshold (85% mặc định) | Xanh |
| `near` | Gần đến hạn | threshold ≤ pct < 100% | Vàng |
| `due` | Đến hạn | 100% ≤ pct < 110% | Cam |
| `over` | Quá hạn | pct ≥ 110% | Đỏ |
| `na` | Chưa SX | Khuôn chưa đưa vào sản xuất | Xám |

**threshold** = 1 - (warnPct / 100), mặc định warnPct = 15 → threshold = 0.85

---

## 8. Data model chính — Khuôn (Mold)

### 8.1. Thông tin NMD cung cấp
```
code            String    Mã khuôn (VD: K_FE3-V353-000-11A)
name            String    Tên khuôn
customer        String    Khách hàng
model           String    Model
hiCode          String    Mã HI
dieNo           String    Die no
products        String[]  Danh sách mã sản phẩm
type            String    Loại khuôn (VD: Mochi 2 tấm)
cavity          int       Số cavity (lòng khuôn)
gateType        String    Loại gate
hotRunner       int       Số cổng hot/runner
waterScrew      String    SL / kích thước ốc nước
oilValve        int       Số cổng van dầu
weight          double    Trọng lượng khuôn (kg)
sprueDia        String    Đường kính bạc phun
locatingRing    int       Đường kính vòng định vị (mm)
size            String    Kích thước R×C×D
surface         String    Loại bề mặt
insertSets      int       Số bộ insert
lifters         int       Số lifter (đẩy xiên)
sliders         int       Số slider
datePins        int       Số chốt date
connectors      int       Số connector
gasCoils        int       Số cuộn cắt khí
dateYear/Month/Day int    Date code
moldTemp        String    Nhiệt độ khuôn
plasticColor    String    Màu nhựa
plasticProp     String    Tính chất nhựa
coreMaterial    String    Vật liệu lõi khuôn
specialNote     String    Điểm chú ý đặc biệt
```

### 8.2. Thông tin bảo trì khuôn
```
receiveDate         Date      Ngày nhận khuôn
hskClass            String    Phân loại HSK (0=phát triển, 1=sản xuất)
hskPos              String    Vị trí HSK
moldPos             String    Vị trí khuôn
condition           String    Tình trạng khuôn
status              String    Trạng thái sử dụng
stage               String    Giai đoạn (develop/handover/production/maintenance/storage)
warrantyShots       long      Số shot bảo hành
totalShots          long      Tổng số shot tích lũy
lastProdDate        Date      Ngày sản xuất cuối cùng
lastMaintDate       Date      Ngày bảo dưỡng gần nhất
shotsAtLastMaint    long      Số shot lúc bảo dưỡng
shotsAfterMaint     long      Số shot sau bảo dưỡng (= totalShots - shotsAtLastMaint)
maintShotThreshold  long      Ngưỡng số shot bảo trì (do NMD đánh giá)
maxMaintDays        int       TG bảo trì tối đa (ngày, mặc định 240 ≈ 8 tháng)
maintNote           String    Điểm chú ý khi bảo trì
note                String    Ghi chú
```

### 8.3. File khuôn 3D / CAD (CadFile)
```
name        String    Tên file (VD: FE3-V353_Assembly.gltf)
size        String    Dung lượng (VD: 12.4 MB)
ext         String    Phần mở rộng viết hoa (GLTF/DWG/ELT/IFC/STP/GLB)
date        Date      Ngày upload
by          String    Người upload
```

### 8.4. Lịch sử sự kiện (Trial / Handover / Maint)
```
date        Date      Ngày sự kiện
dept        String    Bộ phận (NMD/MOLD/FACTORY/PROD/PC)
st          String    Trạng thái (info/ng/ok/report/repair/fixed/submit/reject/approve/pending/plan/maint/prod/returned/dropped)
title       String    Tiêu đề
desc        String    Mô tả chi tiết
issues      String[]  Danh sách lỗi (nếu NG) hoặc hạng mục (nếu bảo dưỡng)
place       String    Nơi sửa (nếu gửi sửa)
```

### 8.5. Sự cố (Incident)
```
date        Date      Ngày phát sinh
severity    String    Mức độ (NG-1/NG-2/NG-3/NG-4)
reporter    String    Người/bộ phận báo cáo
error       String    Mô tả lỗi NG
cause       String    Nguyên nhân
plan        String    Phương án sửa
place       String    Nơi sửa
fixDate     Date      Ngày sửa xong (null nếu chưa sửa)
fixNote     String    Kết quả/ghi chú sửa
files       String[]  File hồ sơ NG (tên file)
fixFiles    String[]  File hồ sơ sửa (tên file)
```

### 8.6. Tài liệu (Document)
```
id          String    ID tài liệu
name        String    Tên tài liệu
dept        String    Bộ phận (NMD/MOLD)
fileType    String    Loại file (PDF/XLSX/DOCX)
versions    Version[] Danh sách phiên bản
```

#### Version
```
ver         String    Số phiên bản (v1.0, v1.1, v2.0...)
date        Date      Ngày tải lên
by          String    Người tải lên
size        String    Dung lượng (VD: 2.4 MB)
note        String    Ghi chú phiên bản
```

### 8.7. Lịch sử nhập shot (Shot History)
```
date        Date      Ngày nhập
shots       long      Số shot lô SX
note        String    Ghi chú
totalAfter  long      Tổng shot sau khi cộng
```

---

## 9. Spring Batch Jobs

### 9.1. maintAlertCheckJob
- **Mô tả:** Kiểm tra ngưỡng bảo trì & gửi cảnh báo
- **Cron:** `0 0 6 * * ?` (mỗi ngày lúc 06:00)
- **Step:** `checkMaintThresholdStep`
- **Logic:**
  1. Read: Lấy tất cả khuôn stage = production/maintenance
  2. Process: Tính maintStatus cho mỗi khuôn (shotPct, timePct)
  3. Filter: Khuôn có pct ≥ threshold (85%)
  4. Write: Gửi cảnh báo (email/notification) cho khuôn near/due/over
- **Exit message mẫu:** "Checked 6 molds, 4 warnings sent."

### 9.2. shotSyncJob
- **Mô tả:** Đồng bộ số shot từ hệ thống MES
- **Cron:** `0 30 * * * ?` (mỗi giờ phút 30)
- **Step:** `syncShotsFromMESStep`
- **Logic:**
  1. Read: Kết nối MES DB, query shot records mới
  2. Process: Map dữ liệu MES → cập nhật totalShots, shotsAfterMaint, lastProdDate
  3. Write: Cập nhật DB, tạo shot history records
- **Error case:** Connection refused to MES DB → FAILED, retry sau 5 phút

### 9.3. reportGenerationJob
- **Mô tả:** Tạo báo cáo tổng hợp khuôn hàng tuần
- **Cron:** `0 0 2 ? * MON` (mỗi thứ Hai lúc 02:00)
- **Step:** `generateWeeklyReportStep`
- **Logic:**
  1. Read: Lấy dữ liệu thống kê tuần (shot, bảo trì, sự cố)
  2. Process: Tổng hợp, tạo PDF báo cáo
  3. Write: Lưu file báo cáo, gửi email cho ban quản lý

### 9.4. moldDocBackupJob
- **Mô tả:** Backup tài liệu khuôn lên S3
- **Cron:** `0 0 3 * * ?` (mỗi ngày lúc 03:00)
- **Step:** `uploadToS3Step`
- **Logic:**
  1. Read: Scan tất cả tài liệu (khuôn + thư viện chung)
  2. Process: So sánh hash để tìm file mới/thay đổi
  3. Write: Upload file lên S3 bucket (s3://htmp-mold-docs/)

### 9.5. incidentEscalationJob
- **Mô tả:** Tự động escalate sự cố chưa xử lý > 72h
- **Cron:** `0 0 8 * * ?` (mỗi ngày lúc 08:00)
- **Step:** `checkIncidentAgeStep`
- **Logic:**
  1. Read: Lấy tất cả sự cố có fixDate = null
  2. Process: Tính số giờ kể từ ngày phát sinh
  3. Filter: Sự cố > 72h chưa xử lý
  4. Write: Gửi escalation email cho quản lý + cập nhật priority

---

## 10. Cấu trúc tổ chức (dùng cho Cấu hình quyền)

```
Phòng NMD
  ├── Tổ NMD 1
  └── Tổ NMD 2
Phòng Khuôn
  ├── Tổ bảo trì khuôn
  └── Tổ quản lý khuôn
Phòng Sản xuất
  ├── Tổ SX Line 1
  ├── Tổ SX Line 2
  └── Tổ SX Line 3
Phòng QC
  ├── Tổ QC Injection
  └── Tổ QC Final
Phòng PC
  └── Tổ kế hoạch
Ban quản lý
  └── Ban giám đốc
```

---

## 11. Tech Stack & Architecture

### 11.1. Stack tổng quan

| Layer | Công nghệ |
|---|---|
| **Backend** | Java 17+, Spring Boot 3.x, Spring Security, Spring Batch |
| **Frontend** | Vue 3 (Vite SPA), Nuxt UI (component library, dùng standalone — KHÔNG dùng Nuxt) |
| **Database** | PostgreSQL 16 |
| **Auth** | JWT (access token + refresh token) |
| **File storage** | Local disk (mount volume từ Docker) |
| **Email** | Spring Mail (SMTP) |
| **Deployment** | Docker Compose |

### 11.2. Project structure

```
htmp-mold-system/
├── docker-compose.yml
├── backend/                          # Spring Boot
│   ├── Dockerfile
│   ├── src/main/java/com/htmp/mold/
│   │   ├── config/                   # SecurityConfig, JwtConfig, CorsConfig, BatchConfig
│   │   ├── controller/               # REST controllers
│   │   ├── service/                  # Business logic
│   │   ├── repository/               # JPA repositories
│   │   ├── entity/                   # JPA entities
│   │   ├── dto/                      # Request/Response DTOs
│   │   ├── security/                 # JwtProvider, JwtFilter, UserDetailsService
│   │   ├── batch/                    # Spring Batch jobs, steps, readers, writers
│   │   ├── exception/                # GlobalExceptionHandler, custom exceptions
│   │   └── util/                     # Helpers, constants
│   └── src/main/resources/
│       ├── application.yml
│       ├── application-dev.yml
│       └── db/migration/             # Flyway migrations
├── frontend/                         # Vue 3 + Vite (SPA), Feature-Sliced Design
│   ├── Dockerfile
│   ├── vite.config.ts
│   └── src/
│       ├── app/                      # Khởi tạo app: router/, providers/, layouts/
│       ├── pages/                    # Route pages — orchestrate features (dashboard, list, detail, maintenance, documents, activity, permissions, master, batch)
│       ├── widgets/                  # Compose nhiều feature thành block UI lớn
│       ├── features/                 # Nghiệp vụ: mold/, maintenance/, document/, incident/, auth/... (mỗi feature: api/ components/ composables/ types/)
│       ├── entities/                 # Domain model: Mold, Maintenance, Document, User...
│       ├── shared/                   # Tái dùng: api/ (axios client), components/, composables/, constants/, types/, validation/, utils/
│       └── assets/
│
│   # Chiều phụ thuộc (import direction): app → pages → widgets → features → entities → shared
│   # Server-state: TanStack Query · Client-state: Pinia (auth/user/permissions/theme/settings)
└── volumes/
    └── mold-files/                   # Docker mount: uploaded files
```

### 11.3. Docker Compose

```yaml
services:
  db:
    image: postgres:16
    environment:
      POSTGRES_DB: htmp_mold
      POSTGRES_USER: htmp
      POSTGRES_PASSWORD: ${DB_PASSWORD}
    volumes:
      - pgdata:/var/lib/postgresql/data
    ports:
      - "5432:5432"

  backend:
    build: ./backend
    depends_on:
      - db
    environment:
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/htmp_mold
      SPRING_DATASOURCE_USERNAME: htmp
      SPRING_DATASOURCE_PASSWORD: ${DB_PASSWORD}
      JWT_SECRET: ${JWT_SECRET}
      MAIL_HOST: ${MAIL_HOST}
      MAIL_PORT: ${MAIL_PORT}
      MAIL_USERNAME: ${MAIL_USERNAME}
      MAIL_PASSWORD: ${MAIL_PASSWORD}
      FILE_STORAGE_PATH: /app/files
    volumes:
      - mold-files:/app/files
    ports:
      - "8080:8080"

  frontend:
    build: ./frontend
    depends_on:
      - backend
    environment:
      VITE_API_BASE: http://backend:8080/api
    ports:
      - "3000:3000"

volumes:
  pgdata:
  mold-files:
```

---

## 12. Authentication & Authorization

### 12.1. JWT Flow

```
1. POST /api/auth/login { username, password }
   → 200 { accessToken (15 min), refreshToken (7 days), user }
2. Mỗi request gửi header: Authorization: Bearer {accessToken}
3. Token hết hạn → POST /api/auth/refresh { refreshToken }
   → 200 { accessToken (mới), refreshToken (mới) }
4. POST /api/auth/logout { refreshToken }
   → Blacklist refresh token
```

### 12.2. User entity

```
id              UUID        PK
username        String      Unique, dùng đăng nhập
password        String      BCrypt hash
fullName        String      Họ tên
email           String      Email (nhận notification)
departmentId    UUID        FK → Department
teamId          UUID        FK → Team (nullable)
active          boolean     Hoạt động / khóa
createdAt       Timestamp
updatedAt       Timestamp
```

### 12.3. Permission model

```
User ←→ UserPermission (many-to-many)

UserPermission:
  userId          UUID    FK → User
  permissionKey   String  VD: "mold.create", "trial.record", "maintenance.config"
```

**Danh sách permission keys:**

| Key | Mô tả |
|---|---|
| `mold.view` | Xem danh sách & chi tiết khuôn |
| `mold.create` | Thêm khuôn mới |
| `mold.edit` | Sửa thông tin khuôn |
| `mold.delete` | Xóa khuôn |
| `trial.view` | Xem lịch sử thử khuôn |
| `trial.record` | Ghi nhận thử khuôn (OK/NG/gửi sửa/sửa xong) |
| `handover.view` | Xem lịch sử bàn giao |
| `handover.submit` | Đề nghị bàn giao |
| `handover.approve` | Ký nhận / Reject bàn giao |
| `incident.view` | Xem sự cố |
| `incident.create` | Ghi nhận sự cố NG |
| `incident.fix` | Ghi nhận sửa chữa xong |
| `maintenance.view` | Xem lịch sử bảo trì |
| `maintenance.record` | Ghi nhận bảo dưỡng (reset shot) |
| `maintenance.config` | Cấu hình ngưỡng bảo trì |
| `shot.view` | Xem lịch sử shot |
| `shot.record` | Nhập số shot sản xuất |
| `document.view` | Xem tài liệu |
| `document.upload` | Tải lên tài liệu / version mới |
| `document.create` | Thêm tài liệu mới |
| `dashboard.view` | Xem tổng quan (Dashboard) |
| `activity.view` | Xem nhật ký hoạt động |
| `master.manage` | Quản lý Master Data |
| `permission.manage` | Cấu hình quyền người dùng |
| `batch.view` | Xem Batch / Cronjob |

---

## 13. REST API Endpoints

### 13.1. Auth

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| POST | `/api/auth/login` | Đăng nhập | Public |
| POST | `/api/auth/refresh` | Refresh token | Public |
| POST | `/api/auth/logout` | Đăng xuất | Authenticated |
| GET | `/api/auth/me` | Thông tin user hiện tại | Authenticated |

### 13.2. Molds

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds` | Danh sách khuôn (paginated, filterable) | `mold.view` |
| GET | `/api/molds/{id}` | Chi tiết khuôn | `mold.view` |
| POST | `/api/molds` | Thêm khuôn mới | `mold.create` |
| PUT | `/api/molds/{id}` | Sửa thông tin khuôn | `mold.edit` |
| DELETE | `/api/molds/{id}` | Xóa khuôn | `mold.delete` |
| GET | `/api/molds/{id}/overview` | Tổng quan khuôn (info + products + gauges) | `mold.view` |

### 13.3. Products (per mold)

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/products` | Danh sách sản phẩm | `mold.view` |
| POST | `/api/molds/{id}/products` | Thêm mã sản phẩm `{ code }` | `mold.edit` |
| DELETE | `/api/molds/{id}/products/{code}` | Xóa mã sản phẩm | `mold.edit` |

### 13.4. Trial (thử khuôn)

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/trials` | Lịch sử thử khuôn | `trial.view` |
| POST | `/api/molds/{id}/trials` | Ghi nhận thử khuôn `{ type, result, issues[], place, note }` | `trial.record` |

### 13.5. Handover (bàn giao)

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/handovers` | Lịch sử bàn giao | `handover.view` |
| POST | `/api/molds/{id}/handovers/submit` | Đề nghị bàn giao | `handover.submit` |
| POST | `/api/molds/{id}/handovers/approve` | Ký nhận | `handover.approve` |
| POST | `/api/molds/{id}/handovers/reject` | Trả lại NMD `{ reason }` | `handover.approve` |
| POST | `/api/molds/{id}/handovers/return` | Trả khuôn nhà máy `{ reason, note }` | `handover.approve` |
| POST | `/api/molds/{id}/handovers/drop` | DROP khuôn `{ location, note }` | `handover.approve` |

### 13.6. Incidents (sự cố)

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/incidents` | Danh sách sự cố | `incident.view` |
| POST | `/api/molds/{id}/incidents` | Ghi nhận sự cố `{ severity, reporter, error, cause, plan, place, files[] }` | `incident.create` |
| PATCH | `/api/molds/{id}/incidents/{incId}/fix` | Ghi nhận sửa xong `{ fixNote, fixFiles[] }` | `incident.fix` |

### 13.7. Maintenance (bảo trì)

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/maintenance` | Lịch sử bảo trì | `maintenance.view` |
| POST | `/api/molds/{id}/maintenance/record` | Ghi nhận bảo dưỡng (reset shot) | `maintenance.record` |
| POST | `/api/molds/{id}/maintenance/ng` | Ghi nhận sự cố NG bảo trì `{ error, cause, plan, place }` | `incident.create` |
| PATCH | `/api/molds/{id}/maintenance/ng/{evtId}/fix` | Cập nhật ngày sửa xong `{ fixDate, note }` | `incident.fix` |
| PUT | `/api/molds/{id}/maintenance/config` | Cấu hình ngưỡng `{ maintShotThreshold, maxMaintDays, warrantyShots }` | `maintenance.config` |
| GET | `/api/maintenance/overview` | Bảo trì toàn nhà máy (all molds + gauges) | `maintenance.view` |
| GET | `/api/maintenance/config` | Cấu hình cảnh báo toàn cục `{ warnPct }` | `maintenance.config` |
| PUT | `/api/maintenance/config` | Cập nhật warnPct `{ warnPct }` | `maintenance.config` |

### 13.8. Shots (nhập số shot SX)

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/shots` | Lịch sử nhập shot | `shot.view` |
| POST | `/api/molds/{id}/shots` | Nhập số shot `{ shots, note }` | `shot.record` |

### 13.9. Documents

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/documents` | Tài liệu của khuôn | `document.view` |
| POST | `/api/molds/{id}/documents` | Thêm tài liệu mới cho khuôn `{ name, dept, fileType, file, note }` | `document.create` |
| POST | `/api/molds/{id}/documents/{docId}/versions` | Tải lên version mới `{ file, note }` | `document.upload` |
| GET | `/api/documents` | Thư viện tài liệu chung (paginated, searchable) | `document.view` |
| POST | `/api/documents` | Thêm tài liệu chung | `document.create` |
| POST | `/api/documents/{docId}/versions` | Tải lên version tài liệu chung | `document.upload` |

### 13.10. CAD Files (file khuôn 3D)

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/molds/{id}/cad-files` | Danh sách file CAD | `mold.view` |
| POST | `/api/molds/{id}/cad-files` | Upload file CAD `{ file }` | `mold.edit` |
| DELETE | `/api/molds/{id}/cad-files/{fileId}` | Xóa file CAD | `mold.edit` |
| GET | `/api/molds/{id}/cad-files/{fileId}/download` | Download file CAD | `mold.view` |

### 13.11. Activity Log

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/activities` | Nhật ký hoạt động (paginated) | `activity.view` |

### 13.12. Permissions

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/users` | Danh sách user (grouped by dept/team) | `permission.manage` |
| GET | `/api/users/{id}/permissions` | Quyền của user | `permission.manage` |
| PUT | `/api/users/{id}/permissions` | Cập nhật quyền `{ permissions[] }` | `permission.manage` |
| GET | `/api/permission-groups` | Danh sách nhóm quyền đã lưu | `permission.manage` |
| POST | `/api/permission-groups` | Tạo nhóm quyền `{ name, userIds[] }` | `permission.manage` |
| DELETE | `/api/permission-groups/{id}` | Xóa nhóm quyền | `permission.manage` |

### 13.13. Master Data

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/master/{category}` | Danh sách items (category = severity, stage, moldType…) | Authenticated |
| GET | `/api/master/{category}/active` | Chỉ items active (cho dropdown) | Authenticated |
| POST | `/api/master/{category}` | Thêm item `{ code, name, desc, color, active }` | `master.manage` |
| PUT | `/api/master/{category}/{id}` | Sửa item | `master.manage` |
| PATCH | `/api/master/{category}/{id}/toggle` | Bật/tắt item | `master.manage` |

### 13.14. Batch Jobs

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/batch/jobs` | Danh sách jobs + trạng thái | `batch.view` |
| GET | `/api/batch/jobs/{jobName}` | Chi tiết job (instances + executions) | `batch.view` |

### 13.15. Dashboard

| Method | URL | Mô tả | Permission |
|---|---|---|---|
| GET | `/api/dashboard/kpis` | KPI cards (tổng khuôn, phát triển, MP, cảnh báo, sự cố) | `dashboard.view` |
| GET | `/api/dashboard/warnings` | Danh sách cảnh báo bảo trì | `dashboard.view` |
| GET | `/api/dashboard/activities` | Hoạt động gần đây (7 mới nhất) | `dashboard.view` |
| GET | `/api/dashboard/top-incidents` | Top 10 khuôn hay gặp sự cố | `dashboard.view` |

---

## 14. Database Schema (PostgreSQL)

### 14.1. Entity Relationship

```
users ──────────┐
                ├── user_permissions (userId, permissionKey)
departments ────┤
teams ──────────┘

molds ──────────┬── mold_products (moldId, code)
                ├── trial_events (moldId, date, dept, st, title, desc, issues, place)
                ├── handover_events (moldId, date, dept, st, title, desc)
                ├── maint_events (moldId, date, dept, st, title, desc, issues, ...)
                ├── incidents (moldId, date, severity, reporter, error, cause, plan, place, fixDate, fixNote)
                │   ├── incident_files (incidentId, fileName, fileSize, filePath, type=NG|FIX)
                ├── shot_history (moldId, date, shots, note, totalAfter)
                ├── mold_documents (moldId, docId) ──→ documents
                └── cad_files (moldId, name, size, ext, path, date, uploadedBy)

documents ──────── document_versions (docId, ver, date, by, size, note, filePath)

library_documents ── (same structure as documents, no moldId)

master_items (category, code, name, desc, color, active)

permission_groups ── permission_group_members (groupId, userId)

activity_log (id, date, userId, moldId, action, detail)

global_config (key, value)  # warnPct, etc.
```

### 14.2. Bảng chính — molds

```sql
CREATE TABLE molds (
  id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code                VARCHAR(100) NOT NULL UNIQUE,
  name                VARCHAR(255) NOT NULL,
  customer            VARCHAR(100),
  model               VARCHAR(100),
  hi_code             VARCHAR(50),
  die_no              VARCHAR(50),
  type                VARCHAR(100),
  cavity              INT DEFAULT 1,
  gate_type           VARCHAR(100),
  hot_runner          INT DEFAULT 0,
  water_screw         VARCHAR(100),
  oil_valve           INT DEFAULT 0,
  weight              DECIMAL(10,2),
  sprue_dia           VARCHAR(50),
  locating_ring       INT,
  size                VARCHAR(100),
  surface             VARCHAR(100),
  insert_sets         INT DEFAULT 1,
  lifters             INT DEFAULT 0,
  sliders             INT DEFAULT 0,
  date_pins           INT DEFAULT 0,
  connectors          INT DEFAULT 0,
  gas_coils           INT DEFAULT 0,
  date_year           INT,
  date_month          INT,
  date_day            INT,
  mold_temp           VARCHAR(50),
  plastic_color       VARCHAR(50),
  plastic_prop        VARCHAR(100),
  core_material       VARCHAR(100),
  special_note        TEXT,
  receive_date        DATE,
  hsk_class           VARCHAR(100),
  hsk_pos             VARCHAR(50),
  mold_pos            VARCHAR(50),
  condition           VARCHAR(255),
  status              VARCHAR(50),
  stage               VARCHAR(20) NOT NULL DEFAULT 'develop',
  warranty_shots      BIGINT DEFAULT 1000000,
  total_shots         BIGINT DEFAULT 0,
  last_prod_date      DATE,
  last_maint_date     DATE,
  shots_at_last_maint BIGINT DEFAULT 0,
  shots_after_maint   BIGINT DEFAULT 0,
  maint_shot_threshold BIGINT DEFAULT 100000,
  max_maint_days      INT DEFAULT 240,
  maint_note          TEXT,
  note                TEXT,
  created_at          TIMESTAMP DEFAULT now(),
  updated_at          TIMESTAMP DEFAULT now(),
  created_by          UUID REFERENCES users(id)
);
```

### 14.3. Indexes quan trọng

```sql
CREATE INDEX idx_molds_stage ON molds(stage);
CREATE INDEX idx_molds_customer ON molds(customer);
CREATE INDEX idx_molds_code ON molds(code);
CREATE INDEX idx_trial_events_mold ON trial_events(mold_id, date DESC);
CREATE INDEX idx_incidents_mold ON incidents(mold_id, date DESC);
CREATE INDEX idx_incidents_fix_date ON incidents(fix_date) WHERE fix_date IS NULL;
CREATE INDEX idx_shot_history_mold ON shot_history(mold_id, date DESC);
CREATE INDEX idx_activity_log_date ON activity_log(date DESC);
CREATE INDEX idx_master_items_cat ON master_items(category, active);
```

---

## 15. Validation Rules

| Entity | Field | Rule |
|---|---|---|
| Mold | code | Required, unique, max 100 chars |
| Mold | name | Required, max 255 chars |
| Mold | customer | Required |
| Mold | stage | Enum: develop, handover, production, maintenance, storage |
| Mold | maintShotThreshold | > 0 |
| Mold | maxMaintDays | 1–730 |
| Trial | type | Enum: receive, trial, send, fixed |
| Trial | result (khi type=trial) | Enum: OK, NG |
| Incident | severity | Required, enum: NG-1, NG-2, NG-3, NG-4 |
| Incident | reporter | Required |
| Incident | error | Required |
| Shot | shots | Required, > 0 |
| Document | name | Required |
| Document version | file | Required, max 50MB |
| User | username | Required, unique, max 50 chars |
| User | email | Required, valid email format |
| Master item | code | Required, unique within category |
| Master item | name | Required |
| Global warnPct | value | 1–50 |

---

## 16. File Storage

### 16.1. Cấu trúc thư mục

```
/app/files/                           # Docker mount volume
├── molds/{moldId}/
│   ├── cad/                          # File khuôn 3D/CAD (.elt, .dwg, .gltf, .glb, .ifc, .stp)
│   ├── documents/{docId}/            # Tài liệu khuôn (mỗi version 1 file)
│   │   ├── v1.0_filename.pdf
│   │   └── v1.1_filename.pdf
│   └── incidents/{incidentId}/       # File hồ sơ sự cố
│       ├── ng/                       # File NG
│       └── fix/                      # File sửa chữa
├── library/{docId}/                  # Tài liệu chung (thư viện)
│   ├── v1.0_filename.pdf
│   └── v2.0_filename.pdf
└── reports/                          # Báo cáo tự sinh từ Batch
```

### 16.2. Upload constraints

| Loại | Max size | Allowed extensions |
|---|---|---|
| Tài liệu | 50 MB | .pdf, .xlsx, .docx |
| File CAD | 200 MB | .elt, .dwg, .gltf, .glb, .ifc, .stp |
| Hồ sơ sự cố | 20 MB/file, max 10 files | .pdf, .jpg, .jpeg, .png |

---

## 17. Email Notifications

### 17.1. Cấu hình SMTP (application.yml)

```yaml
spring:
  mail:
    host: ${MAIL_HOST}
    port: ${MAIL_PORT}
    username: ${MAIL_USERNAME}
    password: ${MAIL_PASSWORD}
    properties:
      mail.smtp.auth: true
      mail.smtp.starttls.enable: true
```

### 17.2. Danh sách email templates

| Trigger | Người nhận | Subject | Nội dung tóm tắt |
|---|---|---|---|
| Cảnh báo bảo trì (daily cron) | Bộ phận khuôn + PC | [HTMP] Cảnh báo bảo trì khuôn {code} | Khuôn {name} đạt {pct}% ngưỡng bảo trì ({reason}) |
| Sự cố NG mới | Bộ phận khuôn | [HTMP] Sự cố NG mới — {code} | Mức độ {severity}, lỗi: {error}, báo bởi: {reporter} |
| Escalation sự cố > 72h | Ban quản lý + Bộ phận khuôn | [HTMP] ⚠ Sự cố chưa xử lý > 72h — {code} | Sự cố từ {date}, {hours}h chưa sửa |
| Đề nghị bàn giao | Bộ phận khuôn | [HTMP] Đề nghị bàn giao khuôn {code} | NMD đề nghị bàn giao khuôn {name} |
| Bàn giao bị reject | NMD | [HTMP] Khuôn {code} bị trả lại | Lý do: {rejectNote} |
| Bàn giao thành công | NMD + Bộ phận khuôn | [HTMP] Khuôn {code} đã bàn giao thành công | Bộ phận khuôn đã ký nhận |
| Báo cáo tuần (weekly cron) | Ban quản lý | [HTMP] Báo cáo khuôn tuần {week} | File PDF đính kèm |

---

## 18. File tham chiếu

- **Prototype UI:** `Quản lý hồ sơ khuôn.dc.html` — Clickable prototype đầy đủ, chạy được trên browser
- **Standalone export:** `Quản lý hồ sơ khuôn HTMP.html` — File HTML offline (161KB)
- **Dữ liệu gốc:** `data.xlsx` — File Excel quản lý khuôn hiện tại của công ty (thông tin NMD + bảo trì)

## 19. Luồng xác thực (cookie SSO cùng domain + kiểm quyền)
được mô tả trong file [`mold-profile-fe/docs/LUONG_XAC_THUC.md`](mold-profile-fe/docs/LUONG_XAC_THUC.md)

## 20. Design layout
Hãy tham khảo giao diện [`mold-profile-fe/design/mold-profile.html`](mold-profile-fe/design/mold-profile.html) làm giao diện cho hệ thống này.