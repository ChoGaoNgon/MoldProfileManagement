import { httpClient } from '@/shared/api/httpClient'
import type { MoldHandover } from '@/entities/handover'

/** Hồ sơ bàn giao của khuôn (null nếu chưa bàn giao). GET /molds/{moldId}/handover. */
export async function fetchHandover(moldId: number): Promise<MoldHandover | null> {
  const { data } = await httpClient.get<{ data: MoldHandover | null }>(`/molds/${moldId}/handover`)
  return data.data
}

/** Ghi nhận bàn giao khuôn (multipart, chuyển stage develop→production ở BE). KHÔNG set Content-Type — axios tự đặt boundary từ FormData. */
export async function postHandover(moldId: number, form: FormData): Promise<MoldHandover> {
  const { data } = await httpClient.post<{ data: MoldHandover }>(`/molds/${moldId}/handover`, form)
  return data.data
}

/** Tải file/ảnh đính kèm hồ sơ bàn giao. GET /mold-handover-files/{fileId}. */
export async function fetchHandoverFileBlob(fileId: number): Promise<Blob> {
  const { data } = await httpClient.get(`/mold-handover-files/${fileId}`, { responseType: 'blob' })
  return data as Blob
}
