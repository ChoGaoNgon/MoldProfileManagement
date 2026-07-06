import { httpClient } from '@/shared/api/httpClient'
import type { MoldActivity } from '@/entities/activity'

/** Nhật ký hoạt động của khuôn (cũ→mới). GET /molds/{id}/activities. */
export async function fetchMoldActivities(moldId: number): Promise<MoldActivity[]> {
  const { data } = await httpClient.get<{ data: MoldActivity[] }>(`/molds/${moldId}/activities`)
  return data.data
}
