import { httpClient } from '@/shared/api/httpClient'
import type { MoldDetail } from '@/entities/mold'

/** Chi tiết khuôn — BE trả `{ data: MoldDetail }`. */
export async function fetchMoldDetail(id: number): Promise<MoldDetail> {
  const { data } = await httpClient.get<{ data: MoldDetail }>(`/molds/${id}`)
  return data.data
}
