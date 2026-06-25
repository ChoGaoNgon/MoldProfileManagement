import { httpClient } from '@/shared/api/httpClient'
import type { PaginatedResponse, PaginationParams } from '@/shared/api/pagination'
import type { Mold } from '@/entities/mold'
import { MOLD_FIXTURE } from './moldList.mock'

const USE_MOCK = import.meta.env.VITE_USE_MOCK === 'true'
const MOCK_DELAY_MS = 300

/** Mô phỏng phân trang trên fixture (không gọi mạng). */
function mockMoldList({ pageNum, pageSize }: PaginationParams): Promise<PaginatedResponse<Mold>> {
  const start = (pageNum - 1) * pageSize
  const result: PaginatedResponse<Mold> = {
    data: MOLD_FIXTURE.slice(start, start + pageSize),
    page: {
      total: MOLD_FIXTURE.length,
      pageNum,
      pageSize,
      pages: Math.ceil(MOLD_FIXTURE.length / pageSize),
    },
  }
  return new Promise((resolve) => setTimeout(() => resolve(result), MOCK_DELAY_MS))
}

/**
 * Lấy danh sách khuôn (phân trang).
 * VITE_USE_MOCK=true → trả fixture; ngược lại gọi backend GET /admin/molds.
 */
export async function fetchMoldList(params: PaginationParams): Promise<PaginatedResponse<Mold>> {
  if (USE_MOCK) return mockMoldList(params)
  const { data } = await httpClient.get<PaginatedResponse<Mold>>('/admin/molds', { params })
  return data
}
