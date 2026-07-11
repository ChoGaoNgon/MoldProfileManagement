import { httpClient } from '@/shared/api/httpClient'
import type { PaginatedResponse } from '@/shared/api/pagination'
import type { Repair, RepairDetail, RepairStatus, DefectType } from '@/entities/repair'

export interface RepairListParams {
  pageNum: number
  pageSize: number
  status?: RepairStatus
  keyword?: string
}

/** Danh sách phiếu sửa chữa (phân trang + lọc status/keyword). GET /repairs. */
export async function fetchRepairs(params: RepairListParams): Promise<PaginatedResponse<Repair>> {
  const { data } = await httpClient.get<PaginatedResponse<Repair>>('/repairs', { params })
  return data
}

/** Chi tiết phiếu sửa chữa kèm file đính kèm. GET /repairs/{id}. */
export async function fetchRepair(repairId: number): Promise<RepairDetail> {
  const { data } = await httpClient.get<{ data: RepairDetail }>(`/repairs/${repairId}`)
  return data.data
}

/** Danh mục lỗi (master_data category defectType) cho form ghi nhận sửa chữa. GET /defect-types. */
export async function fetchDefectTypes(): Promise<DefectType[]> {
  const { data } = await httpClient.get<{ data: DefectType[] }>('/defect-types')
  return data.data
}

/** Kết quả thao tác mutate phiếu — khớp BE RepairMutationResponse.RepairData. */
export interface RepairMutationResult {
  repairId: number
  moldId: number
  status: RepairStatus
  moldStatus: string
}

/**
 * Ghi nhận phiếu sửa chữa khuôn (multipart, kèm ảnh lỗi). POST /molds/{id}/repairs.
 * KHÔNG tự set Content-Type — httpClient interceptor tự gỡ header json khi body là FormData.
 */
export async function createRepair(moldId: number, form: FormData): Promise<{ repairId: number }> {
  const { data } = await httpClient.post<{ data: RepairMutationResult }>(`/molds/${moldId}/repairs`, form)
  return { repairId: data.data.repairId }
}

/**
 * Body sửa phiếu sửa chữa — khớp BE UpdateRepairRequest. BE update selective: gửi `null` GIỮ giá
 * trị cũ; muốn xoá `cause`/`solution`/`plan` phải gửi chuỗi rỗng `""`, KHÔNG gửi `null`.
 */
export interface UpdateRepairBody {
  defectCategoryId: number
  issue: string
  cause: string | null
  solution: string | null
  plan: string | null
  canRun: boolean
}

/** Sửa phiếu sửa chữa (KHÔNG đổi file đính kèm). PUT /repairs/{id}. */
export async function updateRepair(repairId: number, body: UpdateRepairBody): Promise<void> {
  await httpClient.put(`/repairs/${repairId}`, body)
}

/** Bắt đầu sửa chữa — chuyển phiếu sang in_progress. POST /repairs/{id}/start. */
export async function startRepair(repairId: number, body: { startDate?: string } = {}): Promise<void> {
  await httpClient.post(`/repairs/${repairId}/start`, body)
}

/** Hoàn tất sửa chữa — chuyển phiếu sang done + đồng bộ molds.status về active. POST /repairs/{id}/complete. */
export async function completeRepair(
  repairId: number,
  body: { endDate?: string; trialResult: string },
): Promise<void> {
  await httpClient.post(`/repairs/${repairId}/complete`, body)
}

/**
 * Path tương đối cho ảnh/file đính kèm phiếu — GET /repairs/{id}/files/{fileId}. Endpoint yêu cầu
 * Bearer token (không dùng thẳng làm `<img src>`) — caller (Task 6) truyền path này vào
 * `httpClient.get(url, { responseType: 'blob' })` rồi tự tạo objectURL, cùng cơ chế
 * fetch-blob→objectURL với `mold-trial`/`mold-handover`.
 */
export function repairFileUrl(repairId: number, fileId: number): string {
  return `/repairs/${repairId}/files/${fileId}`
}

/** Tải blob ảnh/tài liệu đính kèm phiếu — dùng cho gallery (fetch-blob→objectURL, cùng cơ chế mold-trial/mold-handover). */
export async function fetchRepairFileBlob(repairId: number, fileId: number): Promise<Blob> {
  const { data } = await httpClient.get(repairFileUrl(repairId, fileId), { responseType: 'blob' })
  return data as Blob
}
