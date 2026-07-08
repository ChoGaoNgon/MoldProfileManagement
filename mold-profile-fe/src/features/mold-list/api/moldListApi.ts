import { httpClient } from '@/shared/api/httpClient'
import type { PaginatedResponse } from '@/shared/api/pagination'
import type { MoldListItem } from '@/entities/mold'
import { mockMoldList } from './moldList.mock'

const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'

export interface MoldListParams {
  pageNum: number
  pageSize: number
  keyword?: string
  stage?: string
  /** Chỉ lấy khuôn bị chậm (đã qua mốc kế hoạch mà chưa có mốc thực tế — BE tính EXISTS mốc đỏ). */
  delayed?: boolean
}

/**
 * Danh sách khuôn (phân trang + tìm/lọc).
 * VITE_USE_MOCK=true → fixture; ngược lại gọi backend GET /molds.
 */
export async function fetchMoldList(params: MoldListParams): Promise<PaginatedResponse<MoldListItem>> {
  if (USE_MOCK) return mockMoldList(params)
  const { data } = await httpClient.get<PaginatedResponse<MoldListItem>>('/molds', { params })
  return data
}

/** Tải Excel danh sách khuôn (server-side POI) theo filter hiện tại. */
export async function exportMolds(params: { keyword?: string; stage?: string }): Promise<Blob> {
  const { data } = await httpClient.get('/molds/export', { params, responseType: 'blob' })
  return data as Blob
}
