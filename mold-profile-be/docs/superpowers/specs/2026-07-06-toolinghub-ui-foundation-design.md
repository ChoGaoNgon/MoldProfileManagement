# ToolingHub — UI Foundation (design-system bám prototype) — Thiết kế

> **Trạng thái:** chốt qua brainstorm 2026-07-06. Slice nền cắt-ngang, làm TRƯỚC các slice nghiệp vụ 1–4 của EPIC #55. Nguồn thiết kế duy nhất: `mold-profile-fe/design/Quan Ly Khuon - Standalone.html` (prototype React inline-style). Yêu cầu khách hàng: **UI phải giống prototype "i xì"**.

## 1. Bối cảnh & quyết định chốt

Khách hàng yêu cầu giao diện **giống hệt** prototype. Prototype KHÔNG dùng framework — style bằng inline-style object tự chế (font `Be Vietnam Pro` self-hosted, mật độ nén 11–13px, viền olive `#d4d6ce`, primary indigo `#6b6fbf`, phẳng không đổ bóng). Stack dự án là Vue 3 + Vite + Nuxt UI v3 + Tailwind — Nuxt UI có look mặc định mạnh, lệch prototype nhiều nhất đúng ở các component quan trọng (bảng, nút, select, badge, modal, checkbox).

Quyết định (KHÔNG hỏi lại):

| # | Quyết định |
|---|---|
| 1 | Đạt fidelity bằng **design-system riêng bám prototype**: trích token thật của prototype vào Tailwind theme + `tokens.ts`, tự viết component pixel-quan-trọng khớp 1:1. KHÔNG override Nuxt UI để "gần giống", KHÔNG port verbatim inline-style. |
| 2 | Gom vào **1 slice nền riêng, làm TRƯỚC slice 1–4** (1 issue/PR). Slice nghiệp vụ sau chỉ ráp component có sẵn. |
| 3 | Font & icon **self-host, trích woff2 base64 từ chính prototype** (không CDN). Icon đổi từ Lucide sang **Material Symbols Outlined** để giống prototype. |
| 4 | Nuxt UI: **không dùng look mặc định** cho UI pixel-quan-trọng (tự viết hết); giữ lại như lớp tiện ích hành vi (`useToast`) nếu cần, gỡ hẳn ở slice sau khi không còn ai dùng. |
| 5 | Nghiệm thu bằng **QA thị giác cạnh nhau** với prototype (+ trang gallery dev-only). KHÔNG pixel-diff tự động. |
| 6 | Slice nền chỉ đụng `mold-profile-fe/` — không đụng backend. |

> **Re-base token:** lớp token hiện tại (`text-ink`/`border-line`/`bg-surface` + `BADGE` trong `tokens.ts`) lấy từ **prototype CŨ** (`mold-profile.html`) — KHÔNG khớp file mới. Slice nền THAY TOÀN BỘ bằng token của prototype mới. Component slice 0 dùng token cũ (AppHeader…) được re-skin theo token mới.

## 2. Design tokens (trích từ prototype mới)

### 2.1 Màu
- **Primary:** `#6b6fbf` · hover `#5a5eae` · nền hover hàng bảng `rgba(107,111,191,0.08)`
- **Nền/bề mặt:** app `#eef0f4` · card trắng `#fff` · nền nhạt `#f9f9f7` / `#f5f5f5` · pill trung tính `#f0f1ec`
- **Viền (tông olive):** chính `#d4d6ce` · nhạt `#e8ecdf` / `#eee` · accent olive `#7a9e6e`
- **Chữ:** heading `#2d2d2d` · body `#333` · phụ `#555`/`#666` · muted `#888` · placeholder/nhạt `#999` · mờ `#ccc`
- **Badge trạng thái (bg / chữ):** xanh `#eafaf1`/`#27ae60` · cam `#fef5e7`/`#e67e22` · đỏ `#fdecea`/`#c0392b`
- **Hộp cảnh báo:** nền `#fff8e6` · viền `#f0d060` · chữ `#8a6d00`/`#6b5400`

### 2.2 Font & icon (self-host)
- **Body:** `Be Vietnam Pro`, weight 400/500/600/700, dải Unicode tiếng Việt (U+1EA0-1EF9, U+20AB). Trích woff2 base64 từ prototype (dòng 183 block `@font-face`), lưu vào `src/assets/fonts/`, khai `@font-face` trong CSS, set làm `font-family` mặc định (ghi đè font Nuxt UI).
- **Icon:** `Material Symbols Outlined` (woff2 self-host), render qua ligature. Thay Lucide.

### 2.3 Density & hình khối
- **Cỡ chữ:** nền 13px; bảng/body 11–13px; tiêu đề section 15–18px; số thống kê 20/22/28/36px. weight 400/500/600/700.
- **Bo góc:** 4 (pill) · 6 (nút/input, phổ biến nhất) · 8 (card) · 10 (modal/panel lớn)
- **Spacing (gap/padding):** thang 4/6/8/10/12/14/16/20/24. Nút `9px 16px`; input `9px 11px`; ô bảng `10–11px/12px`; pill `3px 10px`; header card `20px 24px`.
- **Bóng:** phẳng — KHÔNG boxShadow trừ modal (`0 16px 48px rgba(0,0,0,~0.2)`). Phân tách bằng viền.
- **Focus-ring:** BỎ toàn cục (prototype không có ring). Đảm bảo a11y bằng focus-visible tinh tế (outline mảnh) nếu cần — không dùng ring to của Nuxt UI/Tailwind mặc định.
- **Animation:** `fadeIn` (opacity + translateY 6px, 0.15s), `slideIn` (opacity + translateX −10px, 0.25s) cho chuyển view/mở modal. Ngoài ra ít transition.
- **Không responsive** (prototype cố định desktop) — giữ layout desktop, không thêm breakpoint ở giai đoạn này.

### 2.4 Nơi lưu token
- Tailwind theme (`tailwind.config`/CSS `@theme`): màu, font-family, radius, spacing bổ sung.
- `src/shared/config/tokens.ts`: re-base `BADGE`/`badgeStyle` + hằng số density nếu cần dùng trong JS. Là nguồn sự thật cho màu trạng thái.

## 3. Bộ component lõi (đặt tại `src/shared/components/`, cùng chỗ component tự viết hiện có)

### 3.1 Re-skin component đã có (đổi style theo token mới, giữ API)
| Component | Đổi thành |
|---|---|
| `DataTable` | header viền dưới `2px #d4d6ce`, hàng `1px #eee`, hover `rgba(107,111,191,0.08)`, ô `10–11px/12px`, chữ 11–13px. Giữ generic slots + `TablePagination`. Không lệ thuộc UTable. |
| `StatusBadge` | pill `3px 10px` radius 4, map 3 cặp màu trạng thái + pill trung tính `#f0f1ec` (qua `badgeStyle`). |
| `ModalShell` | overlay `rgba(0,0,0,0.35)`, hộp radius 10, shadow `0 16px 48px`, width 540 (cho phép override), `fadeIn 0.15s`. |
| `KpiCard` → `StatCard` | card height ~100, số 20–36px, nhãn muted `#888`, icon Material Symbols tùy chọn. |
| `GaugeBar` | thanh tiến độ shot bảo dưỡng, màu theo trạng thái near/due/over (`tokens.maint`). |
| `AppHeader` (widget) | tab active gạch chân primary, thanh tab viền dưới `2px #d4d6ce`, font/độ nén theo token mới; giữ `TAB_GROUPS`. |

### 3.2 Component viết mới
| Component | Đặc tả |
|---|---|
| `AppButton` | primary bg `#6b6fbf`/hover `#5a5eae` chữ trắng; secondary trắng/`#f9f9f7` viền `#ccc` hover `#f5f5f5`. radius 6, padding `9px 16px`, không ring. Prop `variant`, `size`, `icon`, `loading`, `disabled`. |
| `AppInput` | viền `#d4d6ce`, radius 6, padding `9px 11px`, placeholder `#999`. `v-model`, prop `type`/`placeholder`/`disabled`. |
| `AppSelect` | dropdown viền mảnh gần-native (tự dựng, KHÔNG combobox Nuxt UI). `v-model`, `items: {label,value}[]`, keyboard + click-outside cơ bản. |
| `AppCheckbox` | ô nhỏ gọn không ring (check sheet bảo dưỡng: Đạt/Theo dõi). `v-model`. |
| `BarChart` | cột div CSS thuần, `alignItems:flex-end`, height chuẩn hoá theo `Math.max`, màu primary. Prop `data: {label,value}[]`, `horizontal?`. Dùng cho top-10 dashboard. |
| `AppIcon` | `<span class="material-symbols-outlined">{{ name }}</span>` + prop size/color. |
| `SectionCard` | card trắng viền `#d4d6ce` radius 8–10, slot header (`20px 24px`) + body. |
| `WarningBox` | hộp vàng nền `#fff8e6` viền `#f0d060` chữ `#8a6d00`, slot nội dung + icon cảnh báo. |

### 3.3 Trang gallery dev-only
- Route `/_ui` (chỉ push khi `import.meta.env.DEV`, `meta.requiresAuth: false`) → `UiGalleryPage.vue` render mọi component lõi ở mọi biến thể (nút primary/secondary/disabled, badge 4 màu, bảng mẫu, stat card, bar chart, modal mở thử, input/select/checkbox, warning box). Mục đích: QA cạnh nhau với prototype.

## 4. Kiến trúc & ranh giới

- Chỉ `mold-profile-fe/`. Không đụng backend, không đụng `features/*` nghiệp vụ (slice 1–4 tiêu thụ component sau).
- Component lõi **không phụ thuộc** feature/nghiệp vụ — chỉ nhận props/slots, tái dùng được ở mọi màn.
- `features/auth`, store, httpClient, router guard: KHÔNG đụng (ngoài việc thêm route dev `/_ui`).
- Giữ `features/mold-list`/`mold-form`/`mold-products` như hiện trạng (slice 1 sẽ re-skin khi ráp).

## 5. Testing & nghiệm thu

- **Vitest (logic):** `badgeStyle` map đúng màu; `BarChart` chuẩn hoá height đúng theo max (kể cả max=0 → không chia 0); `DataTable` render slot/empty; `AppSelect` chọn/đóng đúng; `AppCheckbox` v-model. Theo khuôn spec sẵn có (`ModalShell.spec.ts`, `DataTable.spec.ts`).
- **QA thị giác:** mở prototype (`design/Quan Ly Khuon - Standalone.html`) cạnh trang `/_ui` + từng màn; đối chiếu màu/độ nén/viền/bo góc/hover. Là điều kiện nghiệm thu chính của yêu cầu "giống i xì".
- **Verify build:** `npm run typecheck` + `npm test` + `npm run build` xanh. Font self-host load đúng (không lỗi 404, tiếng Việt hiển thị đúng dấu).

## 6. Vị trí roadmap

- Slice nền = 1 issue mới dưới EPIC #55, **chặn #57–#60** (mọi slice nghiệp vụ dùng component lõi). Nối lại "Blocked by" của #57 thêm phụ thuộc slice nền.
- Thứ tự: slice 0 (#56 ✅) → **slice nền UI (mới)** → slice 1 (#57) → 2 (#58) → 3 (#59) → 4 (#60).

## 7. Ngoài phạm vi

- Màn nghiệp vụ (danh sách/vị trí/sửa chữa/bảo dưỡng/dashboard) — slice 1–4 ráp component.
- Responsive/mobile (prototype cố định desktop).
- Pixel-diff tự động (Playwright visual regression) — thêm sau nếu khách yêu cầu bằng chứng chính thức.
- Dark mode.

## Đọc prototype (cho agent)

`mold-profile-fe/design/Quan Ly Khuon - Standalone.html`: style ở **dòng 183** (inline-style object của `e('tag',{style:{...}})`); block `<style>` nhúng chứa `@font-face` (woff2 base64 của Be Vietnam Pro + Material Symbols) + `@keyframes` fadeIn/slideIn + class `:hover`. Grep giá trị: `#[0-9a-fA-F]{3,6}`, `fontSize`, `padding`, `borderRadius`, `boxShadow`. Bỏ qua dòng 37–163 (loader) + 174–175 (manifest nén).
