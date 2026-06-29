import { httpClient } from '@/shared/api/httpClient'

/**
 * Shape của 1 item trả về từ BE (master_data entity).
 * Dùng nội bộ để map ra value string — KHÔNG expose ra ngoài module.
 */
interface MasterDataItem {
  id: number
  categoryCode: string
  value: string
  label: string | null
  sortOrder: number
  active: number
}

/** Envelope { data: [...] } của endpoint GET /document-categories. */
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
 * @returns Mảng value string của các danh mục active, sắp theo sort_order.
 */
export async function fetchDocumentCategories(): Promise<string[]> {
  const { data } = await httpClient.get<MasterDataListResponse>('/document-categories')
  return data.data.map((item) => item.value)
}
