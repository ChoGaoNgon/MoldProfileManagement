import { httpClient } from '@/shared/api/httpClient'
import type { DueMold, MaintenanceRecord, MaintenanceReferences, CheckResult } from '@/entities/maintenance'

/** Payload hoàn tất bảo dưỡng — khớp BE CompleteMaintenanceRequest (check sheet + ghi chú chung). */
export interface CompleteMaintenancePayload {
  note?: string
  checkResults: Pick<CheckResult, 'category' | 'content' | 'result'>[]
}

/** Danh sách khuôn production đến hạn bảo dưỡng. GET /molds/maintenance/due. */
export async function fetchDue(): Promise<{ due: DueMold[]; count: number }> {
  const { data } = await httpClient.get<{ data: DueMold[]; count: number }>('/molds/maintenance/due')
  return { due: data.data, count: data.count }
}

/** Tài liệu tham khảo bảo dưỡng (hướng dẫn/lưu ý/check sheet). GET /maintenance/references. */
export async function fetchReferences(): Promise<MaintenanceReferences> {
  const { data } = await httpClient.get<{ data: MaintenanceReferences }>('/maintenance/references')
  return data.data
}

/** Bắt đầu bảo dưỡng — tạo record in_progress + chuyển khuôn sang status=maintenance. POST /molds/{id}/maintenance/start. */
export async function startMaintenance(moldId: number): Promise<MaintenanceRecord> {
  const { data } = await httpClient.post<{ data: MaintenanceRecord }>(`/molds/${moldId}/maintenance/start`)
  return data.data
}

/** Hoàn tất bảo dưỡng — check sheet + overall_result auto + reset shot/status khuôn. POST /maintenance-records/{recordId}/complete. */
export async function completeMaintenance(recordId: number, body: CompleteMaintenancePayload): Promise<MaintenanceRecord> {
  const { data } = await httpClient.post<{ data: MaintenanceRecord }>(`/maintenance-records/${recordId}/complete`, body)
  return data.data
}

/** Bản ghi bảo dưỡng gần nhất của khuôn (null nếu chưa từng bảo dưỡng). GET /molds/{id}/maintenance. */
export async function fetchMoldMaintenance(moldId: number): Promise<MaintenanceRecord | null> {
  const { data } = await httpClient.get<{ data: MaintenanceRecord | null }>(`/molds/${moldId}/maintenance`)
  return data.data
}
