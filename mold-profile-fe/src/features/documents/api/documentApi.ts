import { httpClient } from '@/shared/api/httpClient'

export type DocStatus = 'STORED' | 'PROCESSING' | 'READY' | 'FAILED'

export interface DocVersion {
  versionId: number
  versionNo: number
  note?: string | null
  originalName: string
  ext: string
  sizeBytes: number
  status: DocStatus
  checksum?: string | null
  errorMessage?: string | null
  createdAt: string
  createdBy: string
}

export interface DocItem {
  documentId: number
  name: string
  category?: string | null
  versionCount: number
  currentVersionId?: number | null
  currentVersionNo?: number | null
  originalName?: string | null
  ext?: string | null
  sizeBytes?: number | null
  status?: DocStatus | null
  currentCreatedAt?: string | null
  currentCreatedBy?: string | null
}

export interface DocDetail {
  documentId: number
  name: string
  category?: string | null
  /** Sắp xếp version_no DESC — versions[0] là hiện hành. */
  versions: DocVersion[]
}

export async function listDocuments(): Promise<DocItem[]> {
  const { data } = await httpClient.get<{ data: DocItem[] }>('/documents')
  return data.data
}

export async function getDocument(id: number): Promise<DocDetail> {
  const { data } = await httpClient.get<{ data: DocDetail }>(`/documents/${id}`)
  return data.data
}

/**
 * Tạo tài liệu mới (multipart: name + category? + file).
 * BE trả 202 + DocItem trạng thái STORED; xử lý checksum async diễn ra sau đó.
 */
export async function createDocument(
  name: string,
  category: string,
  file: File,
  onProgress: (pct: number) => void,
): Promise<DocItem> {
  const form = new FormData()
  form.append('name', name)
  if (category) form.append('category', category)
  form.append('file', file)
  // BE create trả thẳng DocumentView (KHÔNG bọc {data}) — khác list/detail.
  const { data } = await httpClient.post<DocItem>('/documents', form, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (e) => {
      if (e.total) onProgress(Math.round((e.loaded / e.total) * 100))
    },
  })
  return data
}

/**
 * Thêm phiên bản mới cho tài liệu đã có.
 * BE trả 202 + DocVersion trạng thái STORED; checksum async sau đó.
 */
export async function addVersion(
  id: number,
  file: File,
  note: string,
  onProgress: (pct: number) => void,
): Promise<DocVersion> {
  const form = new FormData()
  form.append('file', file)
  if (note) form.append('note', note)
  // BE addVersion trả thẳng VersionView (KHÔNG bọc {data}).
  const { data } = await httpClient.post<DocVersion>(
    `/documents/${id}/versions`,
    form,
    {
      headers: { 'Content-Type': 'multipart/form-data' },
      onUploadProgress: (e) => {
        if (e.total) onProgress(Math.round((e.loaded / e.total) * 100))
      },
    },
  )
  return data
}

/** Cập nhật metadata tài liệu (name + category). BE trả 204. */
export async function updateDocument(
  id: number,
  name: string,
  category: string,
): Promise<void> {
  await httpClient.put(`/documents/${id}`, { name, category })
}

/** Xóa mềm tài liệu (và toàn bộ version). BE trả 204. */
export async function deleteDocument(id: number): Promise<void> {
  await httpClient.delete(`/documents/${id}`)
}

/** Xóa mềm một phiên bản cụ thể. BE trả 204. */
export async function deleteVersion(id: number, vId: number): Promise<void> {
  await httpClient.delete(`/documents/${id}/versions/${vId}`)
}

/** Yêu cầu xử lý lại phiên bản bị FAILED. BE trả 202. */
export async function reprocessVersion(id: number, vId: number): Promise<void> {
  await httpClient.post(`/documents/${id}/versions/${vId}/reprocess`)
}

/**
 * Tải phiên bản về máy kèm Bearer token — KHÔNG dùng <a href> trực tiếp
 * vì endpoint yêu cầu auth. Nhận Blob → ObjectURL ảo → revoke sau 1 tick.
 */
export async function downloadVersion(
  id: number,
  vId: number,
  filename: string,
): Promise<void> {
  const response = await httpClient.get<Blob>(
    `/documents/${id}/versions/${vId}/download`,
    { responseType: 'blob' },
  )
  const url = URL.createObjectURL(response.data)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  document.body.appendChild(a)
  a.click()
  document.body.removeChild(a)
  // Trì hoãn 1 tick để browser kịp xử lý blob trước khi revoke.
  setTimeout(() => URL.revokeObjectURL(url), 0)
}
