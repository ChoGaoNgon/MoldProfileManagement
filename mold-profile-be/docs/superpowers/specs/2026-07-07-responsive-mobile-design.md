# Responsive Mobile — Thiết kế

> **Trạng thái:** chốt qua brainstorm 2026-07-07. Làm app hiển thị tốt trên mobile (mobile-first chỉn chu), **giữ desktop y hệt prototype**. FE-only (`mold-profile-fe/`). Không đụng backend.

## 1. Bối cảnh & phát hiện

App hiện **desktop-first, gần như không responsive** (khảo sát: chỉ `MoldFormModal` có breakpoint). Điểm vỡ trên mobile <1024px:
1. **`DataTable`** — wrapper `overflow-hidden` + `<table class="w-full">` không `min-w` → bảng 9 cột (Danh sách) bị bóp nát. **Nặng nhất.**
2. **`DashboardPage`** — `grid-cols-3`/`grid-cols-2` cứng.
3. **`MoldListPage` toolbar** — `flex justify-between` không `flex-wrap` + search `w-64` cứng.
4. **`AppHeader`** — 7 tab `whitespace-nowrap` scroll ngang, không menu mobile.

Đã OK (không đụng): viewport meta (`index.html`), `DefaultLayout` (fluid, không sidebar), `ModalShell` (cap `max-width`, `p-4` margin, `max-h-[90vh]`), `MoldFormModal` (`grid-cols-1 sm:grid-cols-2 lg:grid-cols-3`), `MoldHistoryTimeline` (`flex-wrap`, `min-w-0`).

Prototype `design/Quan Ly Khuon - Standalone.html` **chỉ có bản desktop** → phần mobile tự thiết kế.

## 2. Quyết định đã chốt (KHÔNG hỏi lại)

| # | Quyết định |
|---|---|
| 1 | **Mobile-first chỉn chu (hướng B):** bảng reflow thành **thẻ (card)** trên mobile; header có **menu hamburger**. KHÔNG dùng horizontal-scroll cho bảng. |
| 2 | **Ngưỡng desktop = `lg` (1024px).** ≥1024px: UI **y hệt prototype hiện tại, không đổi 1 pixel**. Dưới 1024px: layout mobile. Kỹ thuật `hidden lg:block` / `lg:hidden` — desktop chỉ chạy nhánh cũ. |
| 3 | **Desktop bất biến là ràng buộc cứng** — mọi thay đổi phải khôi phục layout desktop hiện tại ở `lg:`+; nghiệm thu QA thị giác ≥1024px. |
| 4 | Card của bảng **generic trong `DataTable`** (tái dùng column defs + slot `cell-*`) → cả Danh sách lẫn Vị trí tự có card, không thiết kế riêng từng consumer. |

## 3. Thiết kế từng surface

### 3.1 `DataTable.vue` (shared) — reflow card (thay đổi lõi)
Component generic hiện render `<table>` với slot `cell-<key>`. Thêm **2 nhánh trình bày** dùng chung props/slots:
- **Desktop:** giữ nguyên bảng hiện tại, bọc `<div class="hidden lg:block ...">` (giữ nguyên class bảng + pagination hiện có).
- **Mobile (`<div class="lg:hidden ...">`):** với mỗi `row`, render 1 **thẻ** (`rounded-lg border border-line bg-card p-3 + gap`); trong thẻ, với mỗi `col` (BỎ cột `key==='no'`) render 1 dòng:
  ```
  <div class="flex items-start justify-between gap-3 py-1">
    <span class="text-[12px] text-ink-soft">{{ col.label }}</span>
    <span class="text-right"><slot :name="`cell-${col.key}`" :row="row" :value="..." :rowIndex="i">{{ value }}</slot></span>
  </div>
  ```
  → tái dùng ĐÚNG slot `cell-*` (Mã khuôn giữ nút brand click-mở-Sửa; StatusBadge giữ pill). Trạng thái loading/empty: hiển thị 1 dòng thông báo trong vùng card (giống bảng).
- **Pagination:** dùng chung `TablePagination` cho cả 2 (đặt ngoài, hoặc trong mỗi nhánh — miễn desktop giữ nguyên vị trí cũ). Card + pagination cùng hiển thị dưới mobile.
- Slot của DataTable đã cấp `:rowIndex` (từ đợt slice 1) → card dùng lại được cho cột "No" nếu muốn (mặc định ẩn No trên mobile).

**Ràng buộc desktop:** nhánh `hidden lg:block` phải là **bảng y hệt hiện tại** (không đổi class/pagination) → desktop bất biến.

Test cập nhật: `DataTable.spec.ts` — assert render CẢ nhánh table (class `hidden lg:block`) LẪN card (class `lg:hidden`) với nội dung cell đúng; slot `cell-*` áp cho cả hai.

### 3.2 `AppHeader.vue` — menu mobile
- **Desktop:** cụm tab 2 hàng hiện tại bọc trong nhánh `hidden lg:block` (giữ nguyên: hàng tên nhóm + hàng tab vi/en, nền chàm, active nền trắng).
- **Mobile (`lg:hidden`):** hàng header rút gọn (nền chàm) gồm nút **hamburger** (icon `menu`, `AppIcon`) mở/đóng dropdown. Dropdown = **panel xổ xuống ngay dưới header** (nền trắng, đổ bóng, full-width) liệt kê **7 tab theo 2 nhóm** ("Khuôn MP – Mass production tooling" / "Khuôn mới – New tooling") — mỗi mục 1 dòng (nhãn vi + en nhỏ), tab active tô đậm/nền nhạt. Chọn 1 mục → điều hướng + đóng dropdown. Đóng khi bấm ngoài.
- Trạng thái mở/đóng: `ref(false)`. Route names + nhóm lấy từ `TAB_GROUPS` (`shared/config/tokens.ts`) — dùng chung nguồn với tab desktop (KHÔNG hardcode lại).
- A11y: nút hamburger có `aria-label="Mở menu điều hướng"` + `aria-expanded`; dropdown là `<nav aria-label="Điều hướng chính">`.

Test: `AppHeader.spec.ts` (tạo nếu chưa có) — mobile branch có nút hamburger; bấm → dropdown hiện các route name của `TAB_GROUPS`; bấm mục → điều hướng. Desktop branch (`hidden lg:block`) vẫn render tab bar.

### 3.3 `DashboardPage.vue`
- KPI: `grid grid-cols-1 sm:grid-cols-3 gap-3` (mobile 1 cột, ≥640px 3 cột như prototype).
- Biểu đồ: `grid grid-cols-1 lg:grid-cols-2 gap-3` (mobile 1 cột, ≥1024px 2 cột như prototype).
- (Desktop ≥`sm`/`lg` giữ đúng 3/2 cột hiện tại.)

### 3.4 `MoldListPage.vue` toolbar
- `<header>`: thêm `flex-wrap` (`flex flex-wrap items-center justify-between gap-3`).
- Cụm phải: thêm `flex-wrap` + search `class="w-full sm:w-64"` (mobile full-width, ≥640px 256px như cũ). Nút Thêm mới/Xuất Excel giữ nguyên (wrap khi cần).
- Tiêu đề `<h1>` xuống dòng riêng khi hẹp (nhờ flex-wrap). Desktop 1 hàng như cũ.

### 3.5 Không đổi
`MoldFormModal`, `ModalShell`, `MoldHistoryTimeline`, `LocationPage` (hưởng fix §3.1), `DefaultLayout`, `StatCard`, `ChartPlaceholder`.

## 4. Testing

- **FE component test (vitest):** DataTable (§3.1) render cả table + card; AppHeader (§3.2) hamburger + dropdown; các class breakpoint đúng ở DashboardPage/toolbar. (Test khẳng định DOM/class cả 2 nhánh — CSS breakpoint không đổi runtime nên assert class là đủ.)
- **Regression:** toàn bộ test cũ (54) vẫn xanh; `typecheck` + `build` xanh.
- **Nghiệm thu tay (bắt buộc):** (a) desktop ≥1024px — Dashboard + Danh sách + Vị trí + Header + Form **không lệch prototype** (so cạnh `npm run dev`); (b) mobile <640px — bảng ra card, header ra hamburger, không tràn ngang, mọi màn dùng được.

## 5. Ngoài phạm vi
- Backend (không đụng).
- Tối ưu chạm nâng cao (swipe gesture, bottom-nav) — chỉ hamburger dropdown.
- Bản mobile riêng cho `MoldFormModal` (đã đủ responsive).
- Tablet ngang 1024–1280 tinh chỉnh riêng (đã coi là desktop ở `lg`).

## Đọc lại
Khảo sát responsive: chỉ `MoldFormModal` có breakpoint; điểm vỡ = DataTable (overflow-hidden, table w-full no min-w), DashboardPage (grid-cols-3/2 cứng), MoldListPage toolbar (no flex-wrap, search w-64), AppHeader (7 tab whitespace-nowrap, no mobile menu). Ngưỡng desktop `lg`=1024px. `TAB_GROUPS` ở `mold-profile-fe/src/shared/config/tokens.ts`.
