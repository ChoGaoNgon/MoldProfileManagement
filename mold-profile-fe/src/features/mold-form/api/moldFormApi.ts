import { httpClient } from '@/shared/api/httpClient'
import type { MoldFormValues } from '@/shared/validation/moldSchema'
import type { MoldDetail } from '@/entities/mold'

export async function createMold(values: MoldFormValues): Promise<MoldDetail> {
  const { data } = await httpClient.post<{ data: MoldDetail }>('/molds', values)
  return data.data
}

export async function updateMold(id: number, values: MoldFormValues): Promise<MoldDetail> {
  const { data } = await httpClient.put<{ data: MoldDetail }>(`/molds/${id}`, values)
  return data.data
}
