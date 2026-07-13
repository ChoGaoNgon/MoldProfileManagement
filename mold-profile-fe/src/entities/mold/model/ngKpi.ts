/** Một mục top danh mục lỗi hay xảy ra (theo `defectType`) — top danh sách trong `NgKpi`. */
export interface NgDefectItem {
  label: string
  count: number
}

/** Một khuôn MP hay lỗi nhất — top danh sách trong `NgKpi`. */
export interface NgMoldItem {
  moldId: number
  code: string
  name: string
  count: number
}

/**
 * KPI NG khuôn MP cho Dashboard (khớp BE NgKpiResponse, GET /molds/ng-kpi).
 * `total`/`ngMolds`/`ngRate`/`canRun`/`cannotRun` là KPI hiện trạng; `topDefects`/`topMolds`
 * tính trên toàn bộ lịch sử phiếu — 2 phạm vi khác nhau (xem BE `RepairService.getNgKpi()`).
 */
export interface NgKpi {
  total: number
  ngMolds: number
  /** Tỉ lệ % khuôn NG/tổng khuôn MP — số thực 1 chữ số thập phân, vd 12.3. */
  ngRate: number
  canRun: number
  cannotRun: number
  topDefects: NgDefectItem[]
  topMolds: NgMoldItem[]
}
