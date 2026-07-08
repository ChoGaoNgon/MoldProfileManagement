import { httpClient } from '@/shared/api/httpClient'
import type { MoldTrial } from '@/entities/trial'

/** Danh sách sự kiện thử khuôn theo thứ tự seq. GET /molds/{moldId}/trials. */
export async function fetchTrials(moldId: number): Promise<MoldTrial[]> {
  const { data } = await httpClient.get<{ data: MoldTrial[] }>(`/molds/${moldId}/trials`)
  return data.data
}

/** Ghi nhận thử khuôn (multipart). KHÔNG set Content-Type — axios tự đặt boundary từ FormData. */
export async function recordTrial(moldId: number, form: FormData): Promise<MoldTrial> {
  const { data } = await httpClient.post<{ data: MoldTrial }>(`/molds/${moldId}/trials`, form)
  return data.data
}

/** Tải file/ảnh đính kèm sự kiện thử khuôn. GET /mold-trial-files/{fileId}. */
export async function fetchTrialFileBlob(fileId: number): Promise<Blob> {
  const { data } = await httpClient.get(`/mold-trial-files/${fileId}`, { responseType: 'blob' })
  return data as Blob
}

/** Tải ảnh đính kèm 1 "hiện trạng" (mold_trial_conditions). GET /mold-trial-cond-files/{fileId}. */
export async function fetchTrialCondFileBlob(fileId: number): Promise<Blob> {
  const { data } = await httpClient.get(`/mold-trial-cond-files/${fileId}`, { responseType: 'blob' })
  return data as Blob
}

/** Cập nhật tình hình giải quyết + ngày xử lý 1 dòng hiện trạng. PATCH /mold-trial-conditions/{conditionId}. */
export async function patchConditionResolved(
  conditionId: number,
  resolved: boolean,
  resolvedAt: string | null,
): Promise<void> {
  await httpClient.patch(`/mold-trial-conditions/${conditionId}`, { resolved, resolvedAt })
}
