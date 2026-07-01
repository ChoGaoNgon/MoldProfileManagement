# ROADMAP — Webapp Quản lý Hồ sơ Khuôn (HTMP)

> **Mục đích:** tài liệu tổng nối các spec/plan rời rạc thành một lộ trình có thứ tự — trả lời "làm xong cái này thì mở khóa cái gì, cái nào chặn cái nào, còn thiếu plan ở đâu". Đây là bức tranh lớn; chi tiết từng mảng nằm trong `docs/superpowers/specs/` và `docs/superpowers/plans/`.
>
> **Cách đọc:** xem [§3 Bảng giai đoạn](#3-bảng-giai-đoạn-phase) trước để nắm trình tự, rồi [§5 Pipeline spec→plan](#5-pipeline-specplan--còn-thiếu-gì) để biết phần nào đã sẵn sàng triển khai, phần nào còn là khoảng trắng.
>
> **Trạng thái:** sống — cập nhật khi đóng/ mở phase hoặc đổi ưu tiên. Cập nhật gần nhất: 2026-06-28.
>
> **P0 đã HOÀN TẤT (27/06):** auth/RBAC/SSO (empCode) + FE shell + FE auth đã implement, verify độc lập (BE 46 test · FE 22 test). Khối nghiệp vụ (P1–P5) chạy từ tuần 2.
>
> **P1b HOÀN TẤT:** Mold backbone 5 issue (#26–30, EPIC P1 #19) đã merge xong — nền tảng · xem khuôn · CRUD · sản phẩm+overview · CAD upload async 2 pha. EPIC P1 đóng. Kế tiếp: **P2 — Thử khuôn** (cần brainstorm→spec→plan).
>
> **Kéo sớm từ P6:** **#37 Nhật ký hoạt động (write-side)** — bảng `activity_log` + cơ chế event-driven ghi log khi CRUD khuôn (để bắt sự kiện ngay từ bây giờ; màn hình đọc nhật ký vẫn ở P6). Đã implement (BE 55 test).

---

## 1. Giả định & quyết định nền (chốt khi brainstorm 2026-06-26)

| # | Quyết định | Hệ quả cho roadmap |
|---|---|---|
| 1 | **Deadline mềm ~1.5 tháng** (6 tuần): không cam kết cứng | Ưu tiên đúng thứ tự phụ thuộc + ước lượng thật; trượt thì điều chỉnh, không cắt chất lượng. |
| 2 | **Sắp xếp theo vòng đời khuôn** | Sau xương sống, làm lần lượt: Thử khuôn → Bàn giao → Sản xuất/Bảo trì → Sự cố. Mỗi phase nghiệm thu được với 1 bộ phận. |
| 3 | **Scope nặng: chỉ 3D/CAD Viewer vào horizon này** | Tài liệu+version, Batch+MES/S3, Email, Dashboard, UI phân quyền → hoãn sang P6+ (stub tạm khi cần). |
| 4 | **Master Data + CRUD/Danh sách/Chi tiết khuôn là xương sống** | Làm đầu tiên trong khối nghiệp vụ; mọi màn khác phụ thuộc nó. |

> ✅ **Đã chốt (27/06):** Dashboard **giữ ở P6 (hoãn)** — sau đăng nhập điều hướng thẳng Danh sách khuôn; Dashboard tổng hợp làm sau khi có dữ liệu P2–P5. **3D Viewer hoãn khỏi P1** (P1 chỉ upload/liệt kê/tải CAD) → đẩy xuống P6 dạng spike riêng.

---

## 2. Sơ đồ phụ thuộc

```
P0 Nền tảng (auth + FE shell + docker)
        │
        ▼
P1 Xương sống khuôn (Master Data · Mold CRUD · List · Detail-Overview · 3D Viewer)
        │
        ├──────────────┬───────────────┬──────────────┐
        ▼              ▼               ▼              ▼
   P2 Thử khuôn → P3 Bàn giao → P4 SX & Bảo trì → P5 Sự cố
   (develop→     (handover→     (shot + gauge +    (NG1–4)
    handover)     production)    maintStatus)
        │
        ▼
P6+ Hoãn: Dashboard · Activity log (đọc; write-side đã làm sớm ở #37) · Tài liệu/version · Batch+MES/S3 · Email · UI phân quyền
```

Trình tự P2→P5 bám đúng các stage trong [CONTEXT.md §6](../CONTEXT.md). Mỗi mũi tên là quan hệ "chặn" (blocker trước).

---

## 3. Bảng giai đoạn (phase)

Mỗi phase là **vertical slice tự demo được** (schema → API → UI → test), theo quy ước tracer-bullet trong [CLAUDE.md](../CLAUDE.md).

| Phase | Tên | Nội dung chính | Phụ thuộc | Lịch | Trạng thái |
|---|---|---|---|---|---|
| **P0** | Nền tảng | auth/RBAC/SSO (empCode) · FE shell · FE auth · docker FE | — | Tuần 1 · 29/06–03/07 | ✅ Done (PR #25) |
| **P1** | Xương sống khuôn | Master Data (12 danh mục) · Mold CRUD · Danh sách (paginate/filter) · Chi tiết tab Tổng quan · upload/liệt kê/tải file CAD *(3D Viewer hoãn → P6)* | P0 | Tuần 2–3 · 06–17/07 | ✅ P1b done: #26–30 ✅ · +#37 activity_log ✅ *(Master Data P1a hoãn)* |
| **P2** | Thử khuôn (NMD) | Tab Thử khuôn + 4 modal (receive/trial/send/fixed) · timeline · stage develop→handover | P1 | Tuần 3–4 · 15–22/07 | ⬜ |
| **P3** | Bàn giao | Tab Bàn giao + modal approve/reject/return/drop · chuyển stage handover→production→storage | P1, P2 | Tuần 4 · 20–24/07 | ⬜ |
| **P4** | Sản xuất & Bảo trì | Nhập shot SX · tab Bảo trì (2 gauge, reset, cấu hình ngưỡng) · màn Bảo trì toàn nhà máy · tính maintStatus | P1, P3 | Tuần 5 · 27–31/07 | ⬜ |
| **P5** | Sự cố (NG) | Tab Khuôn sự cố + modal ghi nhận/sửa · severity NG-1…NG-4 | P1, P4 | Tuần 6 · 03–07/08 | ⬜ |
| **P6+** | Hoãn (sau horizon) | Dashboard · Nhật ký hoạt động · Tài liệu+version · **3D Viewer** · Batch+MES/S3 · Email · UI phân quyền | nhiều | Sau 1.5 tháng | ⬜ |

> Ước lượng theo giờ-có-giám-sát (~5h hữu ích/ngày, agent chạy plan + người review), nhất quán với giả định lập lịch trong plan auth.

---

## 4. Chi tiết từng phase — Definition of Done & cái được mở khóa

### P0 — Nền tảng ✅ HOÀN TẤT (27/06)
- **DoD:** đăng nhập qua SSO (không màn hình login), RBAC theo empCode chạy; FE shell (layout + sidebar 8 mục + route guard) dựng xong; FE deploy được qua docker.
- **Đã giao:** commits #15 (identity→empCode) · #16 (FE shell) · #17 (SSO bootstrap + gỡ password login) · #18 (FE auth) → **PR #25**, verify độc lập (BE gate 46 test · FE 22 test). Còn deferred (env-driven): kết nối codien/HR thật.
- **Mở khóa:** mọi màn nghiệp vụ có khung để gắn vào + auth/authz sẵn sàng.
- **Spec/plan:** [auth-rbac-sso](../mold-profile-be/docs/superpowers/specs/2026-06-26-auth-rbac-sso-design.md) → [plan](../mold-profile-be/docs/superpowers/plans/2026-06-26-auth-rbac-sso.md); [fe-shell plan](../mold-profile-fe/docs/superpowers/plans/2026-06-26-fe-shell.md); [frontend-docker spec](../mold-profile-fe/docs/superpowers/specs/2026-06-26-frontend-docker-design.md).

### P1 — Xương sống khuôn
- **DoD:** tạo/sửa/xóa/xem khuôn; danh sách paginate + tìm kiếm; tab Tổng quan hiện đủ nhóm thông tin (NMD + bảo trì); Master Data 12 danh mục quản lý được và các dropdown đọc từ Master Data; upload/liệt kê/tải file CAD. *(Render 3D — hoãn sang P6 dạng spike riêng, chốt 27/06.)*
- **Mở khóa:** thực thể `Mold` + event/timeline base tồn tại → tất cả tab lifecycle bám vào.
- **Spec/plan:** ✅ [mold-backbone design](../mold-profile-be/docs/superpowers/specs/2026-06-27-feature-mold-backbone-design.md) + [plan](../mold-profile-be/docs/superpowers/plans/2026-06-27-mold-backbone.md) (lát **P1b**: Mold CRUD/list/detail/products/CAD), chẻ 5 issue #26–30 đang implement. **Còn thiếu:** Master Data (P1a); spec 3D Viewer (P6).

### P2 — Thử khuôn (NMD)
- **DoD:** ghi nhận receive/trial(OK·NG)/send/fixed; timeline thử khuôn; số lần thử tự tăng (T1, T2…); khuôn OK chuyển stage develop→handover.
- **Mở khóa:** khuôn sẵn sàng để bàn giao (P3).
- **Spec/plan:** chưa có — cần tạo.

### P3 — Bàn giao
- **DoD:** đề nghị bàn giao; ký nhận (→production) / trả lại NMD (giữ handover); trả khuôn nhà máy & DROP (→storage); timeline bàn giao.
- **Mở khóa:** khuôn vào sản xuất → cho phép nhập shot (P4).
- **Spec/plan:** chưa có — cần tạo.

### P4 — Sản xuất & Bảo trì
- **DoD:** nhập shot SX (cộng dồn, lịch sử shot); 2 gauge shot/thời gian; ghi nhận bảo dưỡng (reset shotsAfterMaint); cấu hình ngưỡng; màn Bảo trì toàn nhà máy với filter trạng thái; tính maintStatus (ok/near/due/over) theo [CONTEXT §7](../CONTEXT.md).
- **Mở khóa:** dữ liệu cảnh báo bảo trì → tiền đề cho Dashboard/Batch cảnh báo ở P6.
- **Spec/plan:** chưa có — cần tạo.

### P5 — Sự cố (NG)
- **DoD:** ghi nhận sự cố (severity NG-1…NG-4, file đính kèm); ghi nhận sửa xong; badge Chưa sửa/Đã sửa; sự cố hiển thị cả ở tab Bảo trì.
- **Mở khóa:** dữ liệu sự cố → Top 10 khuôn hay sự cố + escalation job ở P6.
- **Spec/plan:** chưa có — cần tạo.

### P6+ — Hoãn (sau horizon 1.5 tháng)
Theo thứ tự ưu tiên gợi ý khi mở giai đoạn 2:
1. **Dashboard + Nhật ký hoạt động (đọc)** — tổng hợp event từ P2–P5. ⚠️ **Đã kéo sớm nhiều phần:** write-side (#37, bảng `activity_log` + ghi log CRUD khuôn & sản phẩm) + **read-side theo từng khuôn** (`GET /molds/{id}/activities` + timeline FE trên màn chi tiết khuôn). P6 chỉ còn: màn **Nhật ký toàn hệ thống** (`activity.view`, lọc đa điều kiện) + mở rộng publish event cho các domain P2–P5.
2. **Tài liệu + version** — ⚠️ **Đã kéo sớm gần hết:** thư viện chung (#42) + **tab Tài liệu theo khuôn** (#44). + **Master Data cho category tài liệu** (#46: bảng `master_data` generic + `documents.category_id` FK + màn `master`) — khởi đầu Master Data §3.8 (mới `documentCategory`, 11 danh mục còn lại để P1a).
3. **UI phân quyền** — màn cấu hình quyền (cây tổ chức + nhóm quyền nhanh).
4. **Spring Batch + monitoring UI** — 5 cronjob ([CONTEXT §9](../CONTEXT.md)); MES sync & S3 backup cần hệ thống ngoài.
5. **Email/notification** — SMTP cho cảnh báo bảo trì + escalation.

---

## 5. Pipeline spec→plan — còn thiếu gì

Quy trình chuẩn: **brainstorm → spec → plan → issues → implement** ([CLAUDE.md](../CLAUDE.md)). Bảng trạng thái hiện tại:

| Phase | Spec | Plan | Ghi chú |
|---|---|---|---|
| P0 | ✅ auth-rbac-sso · frontend-docker · frontend-scaffold-fsd | ✅ auth-rbac-sso · fe-shell | ✅ **Implemented** — PR #25 (BE 46 test · FE 22 test) |
| P1 | ✅ mold-backbone (P1b) + feature-mold-list (FE) + activity-log (#37) | ✅ mold-backbone · activity-log | ✅ **Done**: #26–30 + #37 đã merge. Còn thiếu (hoãn): Master Data (P1a), 3D Viewer (P6) |
| P2 | ❌ | ❌ | Cần brainstorm→spec→plan |
| P3 | ❌ | ❌ | Cần brainstorm→spec→plan |
| P4 | ❌ | ❌ | Cần brainstorm→spec→plan |
| P5 | ❌ | ❌ | Cần brainstorm→spec→plan |
| P6+ | ❌ | ❌ | Lập khi mở giai đoạn 2 |

**Đã xong:** P1b (Mold backbone) — #26–30 + #37 (activity_log) đã merge → **EPIC P1 đóng**. **Kế tiếp:** P2 (Thử khuôn) — chưa có spec/plan, cần brainstorm→spec→plan. P3–P5 tương tự; Master Data (P1a) + 3D Viewer (P6) hoãn.

---

## 6. Tham chiếu

- Spec nghiệp vụ đầy đủ: [CONTEXT.md](../CONTEXT.md)
- Quy ước & workflow: [CLAUDE.md](../CLAUDE.md) · [BE](../mold-profile-be/CLAUDE.md) · [FE](../mold-profile-fe/CLAUDE.md)
- Specs: [`docs/superpowers/specs/`](../mold-profile-be/docs/superpowers/specs/) (BE) · [`mold-profile-fe/docs/superpowers/specs/`](../mold-profile-fe/docs/superpowers/specs/) (FE)
- Plans: tương ứng trong `docs/superpowers/plans/`
