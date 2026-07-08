import { httpClient } from '@/shared/api/httpClient'
import type { NewMoldKpi } from '@/entities/mold'

/** KPI khuôn mới cho Dashboard. GET /molds/new-mold-kpi. */
export async function fetchNewMoldKpi(): Promise<NewMoldKpi> {
  const { data } = await httpClient.get<{ data: NewMoldKpi }>('/molds/new-mold-kpi')
  return data.data
}
