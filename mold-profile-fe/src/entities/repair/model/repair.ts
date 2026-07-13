/**
 * Sửa chữa khuôn (#58) — khớp field camelCase từ BE
 * (`RepairListResponse.RepairListData`, `RepairDetailResponse.RepairDetailData`, `DefectTypeResponse.Item`).
 */

/** Trạng thái phiếu sửa chữa — khớp DB-code BE (repairs.status). */
export type RepairStatus = 'open' | 'in_progress' | 'done'

/** 1 dòng danh sách phiếu sửa chữa — khớp BE RepairListResponse.RepairListData (GET /repairs). */
export interface Repair {
  repairId: number
  moldId: number
  moldCode: string
  moldName: string
  defectCategoryId: number
  defectCategoryLabel: string
  issue: string
  canRun: boolean
  status: RepairStatus
  reportedDate: string
  startDate: string | null
  endDate: string | null
  fileCount: number
}

/** 1 file đính kèm phiếu sửa chữa — khớp BE RepairDetailResponse.RepairFileData. */
export interface RepairFileItem {
  fileId: number
  name: string
  contentType: string
  isImage: boolean
}

/** Chi tiết phiếu sửa chữa kèm file — khớp BE RepairDetailResponse.RepairDetailData (GET /repairs/{id}). */
export interface RepairDetail extends Repair {
  cause: string | null
  solution: string | null
  plan: string | null
  trialResult: string | null
  files: RepairFileItem[]
}

/** 1 mục danh mục lỗi (master_data category defectType) — khớp BE DefectTypeResponse.Item (GET /defect-types). */
export interface DefectType {
  id: number
  label: string
}
