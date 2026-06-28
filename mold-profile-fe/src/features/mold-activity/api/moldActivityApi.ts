import { httpClient } from '@/shared/api/httpClient'

export type MoldActivityAction = 'CREATE' | 'UPDATE' | 'DELETE'
export type MoldActivityEntityType = 'MOLD' | 'MOLD_PRODUCT'

export interface ActivityItem {
  id: number
  action: MoldActivityAction
  entityType: MoldActivityEntityType
  code: string | null
  /**
   * Tóm tắt hoạt động do BE sinh sẵn — hiển thị trực tiếp cho người dùng.
   */
  summary: string
  /**
   * JSON thô (string) do BE sinh.
   * - MOLD CREATE: snapshot `{field: value}`.
   * - MOLD UPDATE: diff `{field: {from, to}}`.
   * - Còn lại: null.
   */
  detail: string | null
  createdBy: string
  /** ISO datetime, vd "2026-06-28T11:46:29.000+00:00" */
  createdAt: string
}

export async function fetchActivities(moldId: number): Promise<ActivityItem[]> {
  const { data } = await httpClient.get<{ data: ActivityItem[] }>(`/molds/${moldId}/activities`)
  return data.data
}
