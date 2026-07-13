import { httpClient } from '@/shared/api/httpClient'
import type { MoldSummary, NgKpi } from '@/entities/mold'

/** Thống kê đếm khuôn cho Dashboard. GET /molds/summary. */
export async function fetchMoldSummary(): Promise<MoldSummary> {
  const { data } = await httpClient.get<{ data: MoldSummary }>('/molds/summary')
  return data.data
}

/** KPI NG khuôn MP cho Dashboard (#60). GET /molds/ng-kpi. */
export async function fetchNgKpi(): Promise<NgKpi> {
  const { data } = await httpClient.get<{ data: NgKpi }>('/molds/ng-kpi')
  return data.data
}
