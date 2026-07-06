import { httpClient } from '@/shared/api/httpClient'
import type { MoldSummary } from '@/entities/mold'

/** Thống kê đếm khuôn cho Dashboard. GET /molds/summary. */
export async function fetchMoldSummary(): Promise<MoldSummary> {
  const { data } = await httpClient.get<{ data: MoldSummary }>('/molds/summary')
  return data.data
}
