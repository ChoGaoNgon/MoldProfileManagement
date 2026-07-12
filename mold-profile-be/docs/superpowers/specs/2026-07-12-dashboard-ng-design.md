# Dashboard NG — Design

**Ngày:** 2026-07-12 · **Issue:** #60 (slice 4 — slice CUỐI của EPIC ToolingHub #55) · **Blueprint:** `2026-07-06-toolinghub-redesign-blueprint.md` §2, §4.4

## Mục tiêu

Lấp khối **"Khuôn MP – Mass production tooling"** trên màn Tổng hợp (`/`) bằng số liệu thật, aggregate từ bảng `repairs` (#58): 5 KPI NG + 2 bar chart Top 10. Khối "Khuôn mới" đã xong ở slice trước — **không đụng tới**.

Hiện trạng: cả 3 `StatCard` (trừ "Tổng số khuôn") và 2 `ChartPlaceholder` của khối Khuôn MP đang hardcode `"—"` / "Chưa có dữ liệu".

## Quyết định (đã chốt với user)

| Câu hỏi | Chốt |
|---|---|
| Phạm vi số liệu | **KPI = hiện trạng** (phiếu sửa chữa chưa `done`); **Top 10 = toàn bộ lịch sử phiếu** |
| Quyền endpoint | **`mold.view`** — nhất quán với `/molds/summary` và `/molds/new-mold-kpi` (không dùng `dashboard.view` vì chưa gán cho role nào → rủi ro 403) |
| Drill-down | Ô **"Khuôn NG"** bấm được → `/repair?status=open` (màn Sửa chữa lọc sẵn phiếu chưa hoàn thành) |

## API

### `GET /molds/ng-kpi` — quyền `mold.view`

Không tham số. Response (bọc envelope `{data: ...}` như các endpoint khác):

```json
{
  "total": 187,
  "ngMolds": 23,
  "ngRate": 12.3,
  "canRun": 8,
  "cannotRun": 15,
  "topDefects": [{ "label": "Kẹt SP", "count": 45 }],
  "topMolds":  [{ "moldId": 42, "code": "M-042", "name": "Khuôn nắp", "count": 12 }]
}
```

| Field | Định nghĩa |
|---|---|
| `total` | Số khuôn MP: `molds` với `stage='production'`, `del_flag=0` |
| `ngMolds` | Số khuôn MP đang có phiếu sửa chữa **chưa hoàn thành** (`repairs.status <> 'done'`, `del_flag=0`) |
| `ngRate` | `ngMolds / total * 100`, làm tròn **1 chữ số thập phân**; `total = 0` → `0.0`. **Tính ở Java**, không chia trong SQL (tránh lệch H2/Postgres về integer division). |
| `canRun` | Trong số phiếu chưa hoàn thành: `can_run = 1` |
| `cannotRun` | Trong số phiếu chưa hoàn thành: `can_run = 0` |
| `topDefects` | Top 10 danh mục lỗi theo số phiếu, **toàn bộ lịch sử** (mọi `repairs` `del_flag=0`, kể cả đã `done`); `GROUP BY defect_category_id`, `ORDER BY count DESC`, `LIMIT 10` |
| `topMolds` | Top 10 khuôn theo số phiếu, toàn bộ lịch sử; `GROUP BY mold_id`, `ORDER BY count DESC`, `LIMIT 10` |

Vì nghiệp vụ #58 chốt **1 phiếu chưa hoàn thành / khuôn**, luôn có `canRun + cannotRun = ngMolds`.

**Ràng buộc SQL:** lọc `del_flag = 0` ở **mọi bảng** tham gia (`repairs`, `molds`, `master_data`). `topDefects`/`topMolds` chỉ đếm phiếu của khuôn chưa xoá.

### Migration

Chỉ **seed route** (không bảng/cột mới): `GET /molds/ng-kpi` → `mold.view`, cả migration Postgres lẫn `application/api/src/test/resources/data.sql`.

## Frontend

Giữ nguyên lưới 3 ô + 2 chart của prototype; nhét đủ 5 con số:

| Ô (StatCard) | Giá trị | Ghi chú |
|---|---|---|
| Tổng số khuôn · *Total tooling* | `total` | lấy từ endpoint mới (thay `stageCount('production')` của `/molds/summary`) |
| Khuôn NG · *NG tooling* | `ngMolds`, màu `#c0392b` | nhãn phụ **"12.3% khuôn MP"** ← đây là *Tỉ lệ NG*. **Bấm được** → `/repair?status=open` |
| NG chạy được / không chạy được · *NG can / cannot run* | `8 / 15` | 2 số kèm **icon + nhãn** (không chỉ phân biệt bằng màu); `tabular-nums` |

2 `ChartPlaceholder` → `BarChart` **cột đứng, màu `#7a9e6e`** (đúng prototype; KHÔNG tái dùng `NgTrialBarList` — component đó horizontal + đỏ, thuộc khối Khuôn mới):
- "Danh mục 10 lỗi hay xảy ra" · *Top 10 NG by category* ← `topDefects`
- "Danh mục 10 khuôn hay lỗi" · *Top 10 NG by tooling* ← `topMolds` (nhãn = `code`)

Mảng rỗng → giữ khung + chữ "Chưa có dữ liệu" (như `NgTrialBarList` đang làm).

### Drill-down

`RepairListPage` đọc query param `?status=` khi mount để set filter trạng thái ban đầu (giá trị hợp lệ: `open` | `in_progress` | `done`; giá trị lạ → bỏ qua, hiện tất cả).

### File

```
features/mold-summary/
  api/moldSummaryApi.ts     # + fetchNgKpi()
  model/useNgKpi.ts         # useQuery ['ng-kpi']
  ui/NgBarChart.vue         # wrapper BarChart (vertical, #7a9e6e) + empty state
entities/mold/model/ngKpi.ts (hoặc cạnh type summary hiện có)  # type NgKpi
pages/DashboardPage.vue     # thay 3 placeholder + 2 ChartPlaceholder
features/repair/ui/RepairListPage.vue  # đọc query param status
```

## Test

**BE** (`MoldControllerTest` hoặc `NgKpiControllerTest`, H2 + `JdbcTemplate` tự seed):
- Không có phiếu nào → `ngMolds=0`, `ngRate=0.0`, `topDefects=[]`, `topMolds=[]`.
- 2 khuôn MP, 1 phiếu `open` (`can_run=1`) + 1 phiếu `done` → `ngMolds=1`, `canRun=1`, `cannotRun=0`; `topDefects` đếm **cả 2** phiếu (toàn lịch sử).
- `ngRate` làm tròn 1 chữ số (vd 1/3 khuôn → `33.3`).
- Phiếu `in_progress` cũng tính là NG (chưa `done`).
- Phiếu/khuôn `del_flag=1` không được đếm.
- `topDefects`/`topMolds` sắp xếp giảm dần và giới hạn 10.
- 403 khi token thiếu `mold.view`.

**FE**: unit test `DashboardPage` (render 5 số + 2 chart từ mock `useNgKpi`, dùng `ref()` thật), `NgBarChart` (rỗng → "Chưa có dữ liệu"), `RepairListPage` (mount với `?status=open` → filter = open). `npm run typecheck` + `npm run test`.

## Ngoài phạm vi

Bộ lọc khoảng thời gian · biểu đồ xu hướng theo tháng · click bar để lọc · khối "Khuôn mới" (đã xong) · màn quản trị `defectType`.

## Tài liệu cần cập nhật

`mold-profile-be/docs/DATABASE.md` (route mới) · `mold-profile-be/CLAUDE.md` + `mold-profile-fe/CLAUDE.md` (endpoint + query key `['ng-kpi']`) · `docs/ROADMAP.md` (đóng slice 4 #60 → **EPIC #55 hoàn tất**).
