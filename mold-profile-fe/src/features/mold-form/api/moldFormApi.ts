import { httpClient } from '@/shared/api/httpClient'
import type { MoldFormValues } from '@/shared/validation/moldSchema'
import type { MoldDetail } from '@/entities/mold'

export async function createMold(values: MoldFormValues): Promise<MoldDetail> {
  const { data } = await httpClient.post<{ data: MoldDetail }>('/molds', values)
  return data.data
}

// BE MoldUpdateRequest KHÔNG có field `initialShots` (chỉ tồn tại ở MoldCreateRequest, ghi 1 lần
// khi tạo khuôn) và app không tắt fail-on-unknown-properties của Jackson — gửi field lạ sẽ bị 400.
export async function updateMold(
  id: number,
  values: Omit<MoldFormValues, 'initialShots'>,
): Promise<MoldDetail> {
  const { data } = await httpClient.put<{ data: MoldDetail }>(`/molds/${id}`, values)
  return data.data
}
