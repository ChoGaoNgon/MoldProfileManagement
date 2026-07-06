# ToolingHub — Sửa fidelity UI foundation cho khớp prototype "i xì" — Thiết kế

> **Trạng thái:** chốt qua audit 2026-07-06. Đợt sửa lỗi (corrective) trên nền UI Foundation (đã merge PR #65). Phát sinh do QA phát hiện header + vài component lệch prototype. Nguồn đích DUY NHẤT: `mold-profile-fe/design/Quan Ly Khuon - Standalone.html` (code + `<style>` ở **dòng 183**). Chỉ đụng `mold-profile-fe/`.

## 1. Bối cảnh

Yêu cầu khách hàng: UI **giống prototype i xì**. Audit toàn bộ bề mặt đã dựng (header + component trong gallery `/_ui`) cạnh thông số chính xác của prototype phát hiện: header sai nặng (bịa branding, sai layout/màu), 5 component lệch vừa, vài component lệch nhỏ, 1 component thừa (GaugeBar), 2 component prototype không có nhưng app thật cần (giữ).

Quyết định đã chốt (đừng hỏi lại): (a) sửa cả StatCard + BarChart ngay dù chỉ dùng ở Dashboard slice 4; (b) **gỡ GaugeBar** (không có trong prototype mới); (c) **giữ AppSelect + AppCheckbox** (prototype mock chỉ dùng text nhưng app thật cần select lọc + checkbox check-sheet — tô theo đúng ngôn ngữ thiết kế).

## 2. Token nền (đối chiếu — đã đúng, giữ)

Font `Be Vietnam Pro`; icon Material Symbols ligature; nền trang `#eef0f4`; viền `#d4d6ce`; primary `#6b6fbf`/hover `#5a5eae`. Bổ sung token còn thiếu khi cần: nền thead `#f0f1ec`, hover hàng `#f9f9f7`, hộp KPI `#e8ecdf`/viền `#c8ccbe`, olive chart `#7a9e6e`, vàng highlight tab `rgba(255,200,0,0.25)`, panel dashboard `#f7f8f5`.

## 3. Sửa từng thành phần (giá trị đích NGUYÊN VĂN từ prototype)

### 3.1 Header (`widgets/app-header/AppHeader.vue`) + `TAB_GROUPS` (`shared/config/tokens.ts`) — SAI RÕ, dựng lại

**Bỏ hoàn toàn:** logo "HT", chữ "ToolingHub", dòng "Quản lý khuôn HTMP". Prototype KHÔNG có branding trên màn hình (chữ "ToolingHub" chỉ ở `<title>` — set qua `document.title` hoặc `index.html <title>`, không hiển thị trong header).

**Cấu trúc đích:**
- Header bar: nền `#6b6fbf` (dùng `bg-brand-500`), `flex-shrink:0`.
- Hàng 1 — tên nhóm, padding `12px 24px 0`, flex:
  - Trái (flex:1): text `Khuôn MP – Mass production tooling` — `fontSize 15, fontWeight 700, color white, padding 10px 0`.
  - Phải: text `Khuôn mới – New tooling` — `fontSize 15, fontWeight 700, color rgba(255,255,255,0.9), padding 10px 20px, background rgba(255,200,0,0.25), borderRadius 6px 6px 0 0`.
- Hàng 2 — tab, padding `0 24px`, gap 0:
  - Nhóm trái flex:1 gap:4; nhóm phải gap:4.
- **Tab (2 dòng):** `padding 10px 18px, fontSize 13, fontWeight 600, borderRadius 6px 6px 0 0, whiteSpace nowrap`. Dòng trên = nhãn Việt; dòng dưới = nhãn Anh `fontSize 11, fontWeight 400, opacity 0.75, marginTop 1`.
  - **Active:** `color #2d2d2d, background white`.
  - **Inactive:** `color rgba(255,255,255,0.9), background rgba(255,255,255,0.15)`; hover `filter brightness(0.95)`.

**`TAB_GROUPS` đổi cấu trúc:** thêm nhãn tiếng Anh mỗi tab + tên nhóm đầy đủ.
```ts
export interface TabItem { key: string; label: string; en: string; route: string }
export interface TabGroup { label: string; highlight?: boolean; items: readonly TabItem[] }
```
- Nhóm `label: 'Khuôn MP – Mass production tooling'`, items:
  - `{ key:'dashboard', label:'Màn hình tổng', en:'Dashboard', route:'dashboard' }`
  - `{ key:'list', label:'Danh sách', en:'Tooling list', route:'mold-list' }`
  - `{ key:'maintenance', label:'Bảo dưỡng', en:'Maintain', route:'maintenance' }`
  - `{ key:'repair', label:'Sửa chữa', en:'Repair', route:'repair' }`
  - `{ key:'location', label:'Vị trí', en:'Location', route:'location' }`
- Nhóm `label: 'Khuôn mới – New tooling', highlight: true`, items:
  - `{ key:'dev-list', label:'Danh sách', en:'Tooling list', route:'dev-molds' }`
  - `{ key:'dev-problem', label:'Vấn đề', en:'Problem', route:'dev-problems' }`

Cập nhật `tokens.spec.ts`: assert 7 route (giữ), thêm assert mỗi item có `en`.

### 3.2 DataTable (`shared/components/DataTable.vue`) — LỆCH VỪA
- thead `<tr>`: thêm **nền `#f0f1ec`** (hiện không có). th giữ `border-bottom 2px #d4d6ce`, `padding 11px 12px, fontSize 12, fontWeight 600, color #555`.
- Hàng hover: đổi từ `rgba(107,111,191,0.08)` → **`#f9f9f7`** (class `hover:bg-[#f9f9f7]`).
- td: `padding 10px 12px, borderBottom 1px #eee`, màu data `#333` (dùng `text-[#333]` thay `text-ink` nếu cần khớp; hoặc giữ `text-ink` — chênh lệch #2d2d2d vs #333 rất nhỏ, ưu tiên #333 cho đúng).
- Cập nhật `DataTable.spec.ts` nếu assert class hover cũ.

### 3.3 SectionCard (`shared/components/SectionCard.vue`) — LỆCH VỪA
- Bỏ **đường kẻ ngăn** header (`border-b`). Prototype: title là dòng đầu trong hộp padding, không kẻ ngang.
- Padding hộp `20px` (thay `p-6`=24). Title `fontSize 14, fontWeight 600, color #2d2d2d, marginBottom 14` (hiện 15px/bold).
- Đích: `<section bg-card border border-line rounded-lg p-5>` → title `text-[14px] font-semibold text-ink mb-3.5` + slot body.

### 3.4 ModalShell (`shared/components/ModalShell.vue`) — LỆCH VỪA
- Bỏ **kẻ ngăn** header (`border-b`) và footer (`border-t`). Prototype là hộp padding 24 liền mạch: header `marginBottom 20`, footer `marginTop 20`.
- Default `width 540` (hiện 520). Shadow `0 16px 48px rgba(0,0,0,0.15)` (hiện 0.2). Title `fontSize 16, fontWeight 700` (hiện 15px). Radius 10 (giữ). Overlay `rgba(0,0,0,0.35)` (giữ) + fadeIn 0.15s (giữ).
- Nút X: giữ AppIcon `close` size 20 color `#999`.

### 3.5 StatCard (`shared/components/StatCard.vue`) — LỆCH VỪA (đổi hẳn cấu trúc)
Prototype KPI = **hộp giá trị olive**, KHÔNG phải card viền-trái accent. Đổi StatCard thành:
- Bỏ card viền + accent trái. Cấu trúc: nhãn (ngoài, phía trên) + hộp giá trị.
- Nhãn: `fontSize 12, color #555, marginBottom 6` (slot/prop `label`).
- Hộp giá trị: `background #e8ecdf, border 1px #c8ccbe, borderRadius 6, padding 14, minHeight 90, flex center`.
- Số: `fontWeight 700`, cỡ + màu theo prop: mặc định `fontSize 28`; prop `size?: 'lg'|'md'` (lg=36 cho "Tổng số khuôn", md=28); prop `color?` (mặc định `#2d2d2d`, đỏ `#c0392b`, xanh `#27ae60`…).
- Props mới: `{ label: string; value: string|number; valueColor?: string; big?: boolean }` (bỏ `accent`, `to` — KPI prototype không phải link; nếu cần drill-down thì bọc ngoài).
- Viết lại `StatCard.spec.ts` nếu có assert cũ (hiện chưa có spec riêng — kiểm).

### 3.6 BarChart (`shared/components/BarChart.vue`) — LỆCH VỪA
Prototype chỉ có **cột đứng**. Đổi mặc định + chi tiết:
- Mặc định `color = '#7a9e6e'` (olive, thay `#6b6fbf`).
- Cột đứng: vùng cột `height 100px, flex items-end`; thanh `width 100%, height h%, background color, borderRadius 3px 3px 0 0, minHeight 4, opacity 0.6 + h/300` với `h = round(value/max*100)`.
- **Số trên đỉnh cột:** `fontSize 10, color #888, fontWeight 500` (hiện không có).
- Nhãn dưới: `fontSize 9, color #999, textAlign center, lineHeight 1.2, maxWidth 50, truncate`.
- Giữ chế độ `horizontal` (nếu còn dùng) nhưng mặc định vertical khớp dashboard. Giữ `data-testid="bar-fill"` cả 2 chế độ. Giữ chống chia 0 (max=0 → 0%). Cập nhật `BarChart.spec.ts` cho height% + số trên đỉnh.

### 3.7 AppButton (`shared/components/AppButton.vue`) — LỆCH NHỎ
- Secondary: chữ `#555` (thay `text-ink`), `fontWeight 500` (thay semibold), hover `#f5f5f5` (thay `bg-surface`). Border giữ `1px #ccc`. Primary giữ nguyên (đã đúng).
- Icon size 17 (thay 16) cho khớp prototype (nhỏ, tùy chọn).

### 3.8 StatusBadge (`shared/components/StatusBadge.vue`) — LỆCH NHỎ
- `fontWeight 500` (thay 600).
- Prop `dot` mặc định false (giữ) — nhưng khi ráp màn KHÔNG bật dot (prototype pill không có chấm). Ghi chú cho slice sau: badge trạng thái dùng không dot.

### 3.9 WarningBox (`shared/components/WarningBox.vue`) — LỆCH NHỎ
- Title `fontWeight 600` (thay bold/700). Giữ nền `#fff8e6`, viền `#f0d060`, title `#8a6d00`, nội dung `#6b5400` lineHeight 1.6. Icon: giữ AppIcon `warning` (Material Symbols) — sát ký tự ⚠ của prototype, chấp nhận.

### 3.10 Padding vùng nội dung (`app/layouts/DefaultLayout.vue`) — LỆCH NHỎ
- `<main>` padding `20px 24px` (dùng `px-6 py-5`), thay `p-7` (28px). Nền trang `#eef0f4` đã đúng (body).

### 3.11 GaugeBar — GỠ BỎ
- Xóa `shared/components/GaugeBar.vue` + `GaugeBar.spec.ts` + mọi usage (gallery `/_ui`). Grep xác nhận không còn import. Token `BADGE.maint` (dot màu) giữ lại nếu nơi khác dùng; nếu chỉ GaugeBar dùng thì có thể giữ (vô hại) — không bắt buộc gỡ token.

### 3.12 AppSelect / AppCheckbox / AppInput — GIỮ
- AppInput đã khớp prototype input (border `#d4d6ce`, radius 6, padding 9px 11px, fontSize 13, focus `#6b6fbf`) — không đổi.
- AppSelect / AppCheckbox: prototype không có nhưng app thật cần — giữ, đảm bảo tô đúng ngôn ngữ thiết kế (viền `#d4d6ce`, radius 6, không ring, accent `#6b6fbf`). Không đổi lớn.

## 4. Gallery `/_ui` (`pages/UiGalleryPage.vue`)
- Cập nhật theo thay đổi: bỏ GaugeBar; StatCard mới (hộp olive); BarChart cột đứng có số; badge không dot; thêm 1 ô demo **Header** (hoặc ghi chú header xem trực tiếp trên app). Mục đích vẫn là QA cạnh prototype.

## 5. Testing & nghiệm thu
- `npm run typecheck` + `npm test` + `npm run build` xanh. Cập nhật các spec đổi assert (tokens, DataTable, BarChart, StatCard nếu có; xóa GaugeBar.spec).
- **Nghiệm thu chính:** QA thị giác — mở app thật (`npm run dev`) xem **header** cạnh prototype; mở `/_ui` xem các component. Header phải khớp: nền chàm, tên nhóm đầy đủ, tab 2 dòng, tab active nền trắng, không branding.

## 6. Ngoài phạm vi
- Các màn nghiệp vụ (dashboard/list/maintenance/repair/location) — vẫn placeholder, dựng ở slice 1–4. Đợt này chỉ sửa component nền + header.
- Trang dev nhóm "Khuôn mới".

## Đọc lại prototype
File `design/Quan Ly Khuon - Standalone.html` dòng 183. Anchor grep: `background:'#6b6fbf',flexShrink:0` (header), `function Tab` (tab), `const thStyle` (bảng), `function BarChart`, `function AddModal` (modal), `Tổng số khuôn`/`minHeight:90` (KPI), `Lưu ý đặc biệt` (warning), `btn-primary'` (nút), `function StatusBadge`.
