# Thử khuôn (NMD) — Slice 1: Tab hóa modal Sửa khuôn — Thiết kế

> **Trạng thái:** chốt qua brainstorm 2026-07-07. Slice 1/3 của nghiệp vụ **Thử khuôn (NMD)**. Slice này FE-only (prefactor). Nghiệp vụ đầy đủ (backend + vòng thử + bàn giao) ở slice 2–3.

## 0. Bối cảnh: nghiệp vụ Thử khuôn (NMD) — 3 slice

Khôi phục luồng **thử khuôn → bàn giao → MP** cho nhóm **Khuôn mới** (dev). Luồng này từng có ở prototype cũ `mold-profile-fe/design/mold-profile.html` nhưng **đã bị gỡ có chủ đích** khi redesign 2026-07-06 (CONTEXT §9) → giờ dựng lại. Backend hiện chỉ còn enum `EMoldStage` (`develop`/`handover`/`production`), CHƯA có bảng thử khuôn / action chuyển stage / activity type.

**State machine (chốt với user):**
```
[Tạo khuôn] → stage=develop (Đang phát triển – NMD)
   │  ── VÒNG THỬ (tab "Thử khuôn NMD") ──
   │   ＋ Nhận bàn giao từ nhà máy (receive)
   │   ＋ Ghi nhận thử khuôn → T1 → OK / NG
   │        • NG → list lỗi + ẢNH/FILE đính kèm → ＋ Gửi nhà máy sửa → ＋ Nhà máy sửa xong → thử lại T2, T3… (loop)
   │        • OK → sẵn sàng bàn giao
   │ "Đề nghị bàn giao →"
   ▼
 stage=handover (Chờ bàn giao) ──"Ký nhận"──► stage=production (VÀO MP ✅)
   │                             └─"Trả lại NG"──► về stage=develop (thử lại)
```
- **T1/T2/T3** = số lần thử, tự tăng, chỉ đếm event có kết quả OK/NG.
- **Đính kèm:** mỗi ghi nhận (đặc biệt NG) upload được **nhiều ảnh + file hồ sơ hiện trạng**; **ảnh xem trực tiếp trên browser** (inline, không chỉ tải về). Tái dùng hạ tầng upload CAD (`FileStorageService`, bảng `files`, xử lý 2 pha).

**Phân rã 3 slice (chốt với user):**
1. **Slice 1 (spec này) — Tab hóa modal (prefactor, FE-only):** modal Sửa → 3 tab; dời lịch sử vào tab; dựng khung tab "Thử khuôn (NMD)" trống.
2. **Slice 2 — Nghiệp vụ thử khuôn + đính kèm (fullstack lớn):** bảng thử khuôn, 4 nút ghi nhận, T-loop, upload ảnh/file + xem inline, timeline thử khuôn.
3. **Slice 3 — Bàn giao → MP:** 3 action chuyển stage (Đề nghị bàn giao → Ký nhận → `production` / Trả lại NG → `develop`).

## 1. Phạm vi Slice 1

FE-only. Refactor `mold-profile-fe/src/features/mold-form/ui/MoldFormModal.vue` từ **form cuộn dọc dài** (hiện gồm: khối Thông tin khuôn + Sản phẩm + Thông tin bảo dưỡng + nhúng `MoldHistoryTimeline` ở cuối) thành **modal có tab** dùng `shared/components/PageTabs.vue` (đã có: props `{ tabs: {key,label}[]; modelValue }` + emit `update:modelValue`, accessible role=tablist/tab). KHÔNG đụng backend, KHÔNG thêm field/nghiệp vụ.

## 2. Thiết kế

### 2.1 Chế độ Thêm mới (create)
Giữ **nguyên form 1 mạch, KHÔNG tab** — khuôn chưa tạo thì chưa có lịch sử/thử khuôn (`useMoldActivities` chỉ chạy khi có `moldId`). Tránh tab rỗng. Nội dung + hành vi create giữ y nguyên hiện tại.

### 2.2 Chế độ Sửa (edit) — 3 tab
`PageTabs` với `modelValue` = tab hiện hành (`ref('info')`, mặc định `info`):

| key | label | Nội dung |
|---|---|---|
| `info` | Thông tin | Toàn bộ khối hiện tại: "Thông tin khuôn" (5 section `MOLD_INFO_SECTIONS`) + section "Sản phẩm" (`ProductChips`) + "Thông tin bảo dưỡng" (`MAINTENANCE_SECTIONS`) |
| `history` | Lịch sử thay đổi | **Chuyển** `MoldHistoryTimeline` (đang nhúng cuối form) vào đây; giữ nguyên `useMoldActivities(() => props.moldId ?? 0, () => props.mode==='edit' && !!props.moldId)` + props `:activities="history" :loading="historyLoading"` |
| `trial` | Thử khuôn (NMD) | **Placeholder**: khung trống thông báo "Nội dung thử khuôn sẽ bổ sung ở bước sau." (nội dung thật ở slice 2) |

- Chỉ 1 tab hiển thị tại một thời điểm (v-show/v-if theo `modelValue`). Dùng `v-show` cho tab `info` để **giữ state form** khi chuyển tab qua lại (không mất dữ liệu đang nhập); `history`/`trial` có thể `v-if`.
- Form `<form @submit.prevent="submit">` bao tab `info`; validate/submit giữ nguyên `useMoldForm`.

### 2.3 Footer
- Footer **Hủy / Lưu** chỉ hiện ở tab **`info`** (2 tab kia là xem, không có field sửa) → tránh bấm Lưu ở tab lịch sử gây khó hiểu. Ở tab `history`/`trial`: footer chỉ có **"Đóng"** (gọi `emit('close')`).
- `submit`/`isSubmitting`/`saveError` giữ nguyên, chỉ áp cho tab `info`.

### 2.4 Kích thước
Tăng `ModalShell :width` từ **820 → 900** (thoáng hơn cho timeline; chuẩn bị gallery slice 2). `ModalShell` đã responsive (cap `max-width`, `w-full` dưới ngưỡng) → mobile không tràn.

### 2.5 Không đổi
`useMoldForm`, `mapMoldToForm`, `moldSchema`, `ProductChips`, `MoldHistoryTimeline` (chỉ đổi NƠI nhúng, không đổi component), `useMoldActivities`. Create flow. Các field/validate.

## 3. Testing

- **FE component test** (`MoldFormModal.spec.ts` — tạo nếu chưa có, hoặc mở rộng): 
  - edit mode: render `PageTabs` với 3 tab (`Thông tin`/`Lịch sử thay đổi`/`Thử khuôn (NMD)`); mặc định tab `info`; chuyển sang `history` → `MoldHistoryTimeline` hiển thị; chuyển `trial` → placeholder text.
  - create mode: KHÔNG có tab bar (form 1 mạch).
  - footer: tab `info` có nút Lưu; tab `history` chỉ có Đóng.
  - Mock `useMoldForm`/`useMoldActivities`/`ProductChips`/`MoldHistoryTimeline` như pattern spec hiện có (stub component, `vi.stubGlobal('useToast', ...)`).
- `npm run typecheck` + `npm test` + `npm run build` xanh. KHÔNG commit `components.d.ts`.

## 4. Ngoài phạm vi Slice 1 (→ slice 2/3)
- Mọi nghiệp vụ thử khuôn (4 nút, T-loop, ghi nhận, timeline thử khuôn) — slice 2.
- Upload ảnh/file + xem inline — slice 2.
- Bàn giao → MP (chuyển stage) — slice 3.
- Backend (bảng thử khuôn, endpoint, activity, quyền) — slice 2/3.
- Gate tab "Thử khuôn (NMD)" theo stage (chỉ thao tác khi develop/handover) — slice 2 (slice 1 chỉ placeholder, hiện ở mọi khuôn edit).

## Đọc lại
`PageTabs.vue` (`shared/components`): `{ tabs: {key,label}[]; modelValue }` + emit `update:modelValue`. `MoldFormModal.vue` hiện: `ModalShell :width="820"`, khối Thông tin (dòng ~217) + Sản phẩm (~282) + Bảo dưỡng (~329) + `MoldHistoryTimeline` (~366, chỉ edit). `MoldHistoryTimeline` props `{activities, loading}`. Prototype tham chiếu luồng đầy đủ: `mold-profile-fe/design/mold-profile.html` (tab `trial`/`handover`, 4 nút, T1/T2/T3).
