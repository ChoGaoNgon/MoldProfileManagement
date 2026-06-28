import { httpClient } from '@/shared/api/httpClient'

export type CadFileStatus = 'STORED' | 'PROCESSING' | 'READY' | 'FAILED'

export interface CadFile {
  fileId: number
  originalName: string
  ext: string
  sizeBytes: number
  status: CadFileStatus
  checksum?: string | null
  errorMessage?: string | null
  createdAt: string
}

/**
 * Upload file CAD lên server với progress callback.
 * BE trả 202 + CadFile ở trạng thái STORED; xử lý async diễn ra sau đó.
 */
export async function uploadCad(
  moldId: number,
  file: File,
  onProgress: (pct: number) => void,
): Promise<CadFile> {
  const form = new FormData()
  form.append('file', file)
  const { data } = await httpClient.post<{ data: CadFile }>(
    `/molds/${moldId}/cad-files`,
    form,
    {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (e) => {
        if (e.total) onProgress(Math.round((e.loaded / e.total) * 100))
      },
    },
  )
  return data.data
}

/** Lấy danh sách file CAD của khuôn. */
export async function listCad(moldId: number): Promise<CadFile[]> {
  const { data } = await httpClient.get<{ data: CadFile[] }>(`/molds/${moldId}/cad-files`)
  return data.data
}

/** Lấy trạng thái mới nhất của một file CAD (dùng để poll). */
export async function cadStatus(fileId: number): Promise<CadFile> {
  const { data } = await httpClient.get<{ data: CadFile }>(`/cad-files/${fileId}`)
  return data.data
}

/** Yêu cầu xử lý lại file CAD bị FAILED. BE trả 202. */
export async function reprocessCad(fileId: number): Promise<void> {
  await httpClient.post(`/cad-files/${fileId}/reprocess`)
}

/** Xóa mềm file CAD. BE trả 204. */
export async function deleteCad(fileId: number): Promise<void> {
  await httpClient.delete(`/cad-files/${fileId}`)
}

/**
 * Tải file CAD về máy kèm Bearer token — KHÔNG dùng <a href> trực tiếp vì endpoint yêu cầu auth.
 * Dùng httpClient để truyền header Authorization, nhận Blob, tạo ObjectURL ảo rồi revoke ngay.
 */
export async function downloadCad(fileId: number, filename: string): Promise<void> {
  const response = await httpClient.get(`/cad-files/${fileId}/download`, {
    responseType: 'blob',
  })
  const url = URL.createObjectURL(response.data as Blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  // Trì hoãn 1 tick để browser kịp xử lý blob trước khi revoke
  // (revoke đồng bộ có thể huỷ blob trước khi download bắt đầu trên một số browser).
  setTimeout(() => URL.revokeObjectURL(url), 0)
}
