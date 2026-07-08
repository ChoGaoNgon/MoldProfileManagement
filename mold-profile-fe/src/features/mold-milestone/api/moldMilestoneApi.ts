import { httpClient } from '@/shared/api/httpClient'
import type { Milestone, MilestoneInput } from '@/entities/milestone'

/** Lấy danh sách mốc kế hoạch của khuôn (order seq ASC). BE trả `{ data: Milestone[] }`. */
export async function fetchMilestones(moldId: number): Promise<Milestone[]> {
  const { data } = await httpClient.get<{ data: Milestone[] }>(`/molds/${moldId}/milestones`)
  return data.data
}

/** Ghi đè toàn bộ kế hoạch mốc của khuôn (bulk upsert theo `code`). */
export async function saveMilestones(
  moldId: number,
  milestones: MilestoneInput[],
): Promise<Milestone[]> {
  const { data } = await httpClient.put<{ data: Milestone[] }>(`/molds/${moldId}/milestones`, {
    milestones,
  })
  return data.data
}
