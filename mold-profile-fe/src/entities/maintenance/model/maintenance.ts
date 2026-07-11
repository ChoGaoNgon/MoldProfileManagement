/**
 * Bảo dưỡng khuôn (#59) — khớp field camelCase từ BE (`MaintenanceDueResponse.DueMoldData`,
 * `MaintenanceRecordResponse`, `MaintenanceReferencesResponse`).
 */

/** 1 dòng "khuôn đến hạn bảo dưỡng" — khớp BE MaintenanceDueResponse.DueMoldData. */
export interface DueMold {
  moldId: number
  code: string
  name: string
  totalShots: number | null
  shotsAfterMaint: number | null
  maintShotThreshold: number | null
  maxMaintDays: number | null
  lastMaintDate: string | null
  /** Số ngày quá hạn (dương = đã quá hạn theo ngày; có thể âm nếu chỉ đến hạn do quá shot). */
  overdueDays: number
  dueByShot: boolean
  dueByDays: boolean
  /** Đang có bản ghi bảo dưỡng `in_progress` cho khuôn này. */
  inProgress: boolean
}

/** 1 dòng kết quả check sheet — khớp BE MaintenanceRecordResponse.CheckResultData. */
export interface CheckResult {
  id?: number
  category: string | null
  content: string | null
  result: string | null
}

/**
 * Bản ghi bảo dưỡng (start/complete/get 1 khuôn) — khớp BE MaintenanceRecordResponse.RecordData.
 * `data=null` ở `fetchMoldMaintenance` khi khuôn chưa từng bảo dưỡng.
 */
export interface MaintenanceRecord {
  id: number
  moldId: number
  status: string
  startedAt: string | null
  completedAt: string | null
  note: string | null
  overallResult: string | null
  checkResults: CheckResult[]
}

/** 1 mục tài liệu tham khảo — khớp BE MaintenanceReferencesResponse.ReferenceItem. */
export interface MaintenanceReferenceItem {
  id: number
  category: string | null
  title: string
  content: string | null
  sortOrder: number | null
}

/** Tài liệu tham khảo bảo dưỡng, nhóm theo loại — khớp BE MaintenanceReferencesResponse.ReferencesData. */
export interface MaintenanceReferences {
  guides: MaintenanceReferenceItem[]
  notes: MaintenanceReferenceItem[]
  checkItems: MaintenanceReferenceItem[]
}
