import { httpClient } from '@/shared/api/httpClient'

/**
 * Shape của 1 item master_data trả về từ BE.
 * Export để các module khác (model, ui) dùng chung.
 */
export interface MasterDataItem {
  id: number
  categoryCode: string
  value: string
  label: string | null
  sortOrder: number
  active: number
}

/** Envelope `{ data: [...] }` của các endpoint trả danh sách. */
interface MasterDataListResponse {
  data: MasterDataItem[]
}

/**
 * Lấy danh sách giá trị danh mục tài liệu active (documentCategory).
 *
 * Endpoint GET /document-categories gated quyền {@code document.view}:
 * người soạn tài liệu (không cần {@code master.manage}) vẫn đọc được.
 * CRUD quản lý danh mục → /master-data/documentCategory (gated master.manage).
 *
 * @returns Option {label, value}: hiển thị label, lưu/submit value.
 */
export interface DocumentCategoryOption {
  label: string
  value: string
}

export async function fetchDocumentCategories(): Promise<DocumentCategoryOption[]> {
  const { data } = await httpClient.get<MasterDataListResponse>('/document-categories')
  return data.data
    .filter((item) => item.value && item.value.trim() !== '')
    .map((item) => ({ value: item.value, label: item.label?.trim() || item.value }))
}

/**
 * Lấy toàn bộ item của một categoryCode. Gated {@code master.manage}.
 * BE trả theo sort_order, id.
 */
export async function listMasterData(categoryCode: string): Promise<MasterDataItem[]> {
  const { data } = await httpClient.get<MasterDataListResponse>(`/master-data/${categoryCode}`)
  return data.data
}

export interface CreateMasterDataBody {
  value: string
  label?: string
  sortOrder?: number
}

/** Tạo item mới trong một category. Gated {@code master.manage}. */
export async function createMasterData(
  categoryCode: string,
  body: CreateMasterDataBody,
): Promise<MasterDataItem> {
  const { data } = await httpClient.post<{ data: MasterDataItem }>(
    `/master-data/${categoryCode}`,
    body,
  )
  return data.data
}

export interface UpdateMasterDataBody {
  value?: string
  label?: string
  sortOrder?: number
  active?: number
}

/** Cập nhật item (value/label/sortOrder/active). Gated {@code master.manage}. */
export async function updateMasterData(
  categoryCode: string,
  id: number,
  body: UpdateMasterDataBody,
): Promise<void> {
  await httpClient.put(`/master-data/${categoryCode}/${id}`, body)
}

/** Xóa mềm item khỏi category. Gated {@code master.manage}. */
export async function deleteMasterData(categoryCode: string, id: number): Promise<void> {
  await httpClient.delete(`/master-data/${categoryCode}/${id}`)
}
