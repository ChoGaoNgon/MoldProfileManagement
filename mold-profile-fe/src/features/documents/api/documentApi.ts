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
  /** ID danh mục (master_data.id); dùng để pre-fill combobox khi sửa tài liệu. */
  categoryId?: number | null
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
  /** ID danh mục (master_data.id). */
  categoryId?: number | null
  /** Sắp xếp version_no DESC — versions[0] là hiện hành. */
  versions: DocVersion[]
}

/**
 * Tính prefix đường dẫn theo ngữ cảnh.
 * - Có moldId → tài liệu thuộc khuôn (`/molds/{moldId}/documents`).
 * - Không có → thư viện chung (`/documents`).
 */
function base(moldId?: number): string {
  return moldId != null ? `/molds/${moldId}/documents` : '/documents'
}

export async function listDocuments(moldId?: number): Promise<DocItem[]> {
  const { data } = await httpClient.get<{ data: DocItem[] }>(base(moldId))
  return data.data
}

export async function getDocument(id: number, moldId?: number): Promise<DocDetail> {
  const { data } = await httpClient.get<{ data: DocDetail }>(`${base(moldId)}/${id}`)
  return data.data
}

/**
 * Tạo tài liệu mới (multipart: name + categoryId? + file).
 * BE trả 202 + DocItem trạng thái STORED; xử lý checksum async diễn ra sau đó.
 */
export async function createDocument(
  name: string,
  categoryId: number | null,
  file: File,
  onProgress: (pct: number) => void,
  moldId?: number,
): Promise<DocItem> {
  const form = new FormData()
  form.append('name', name)
  // categoryId null = không chọn danh mục; không gửi field để BE giữ null.
  if (categoryId != null) form.append('categoryId', String(categoryId))
  form.append('file', file)
  // BE create trả thẳng DocumentView (KHÔNG bọc {data}) — khác list/detail.
  const { data } = await httpClient.post<DocItem>(base(moldId), form, {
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
  moldId?: number,
): Promise<DocVersion> {
  const form = new FormData()
  form.append('file', file)
  if (note) form.append('note', note)
  // BE addVersion trả thẳng VersionView (KHÔNG bọc {data}).
  const { data } = await httpClient.post<DocVersion>(
    `${base(moldId)}/${id}/versions`,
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

/** Cập nhật metadata tài liệu (name + categoryId). BE trả 204. */
export async function updateDocument(
  id: number,
  name: string,
  categoryId: number | null,
  moldId?: number,
): Promise<void> {
  await httpClient.put(`${base(moldId)}/${id}`, { name, categoryId })
}

/** Xóa mềm tài liệu (và toàn bộ version). BE trả 204. */
export async function deleteDocument(id: number, moldId?: number): Promise<void> {
  await httpClient.delete(`${base(moldId)}/${id}`)
}

/** Xóa mềm một phiên bản cụ thể. BE trả 204. */
export async function deleteVersion(id: number, vId: number, moldId?: number): Promise<void> {
  await httpClient.delete(`${base(moldId)}/${id}/versions/${vId}`)
}

/** Yêu cầu xử lý lại phiên bản bị FAILED. BE trả 202. */
export async function reprocessVersion(id: number, vId: number, moldId?: number): Promise<void> {
  await httpClient.post(`${base(moldId)}/${id}/versions/${vId}/reprocess`)
}

/**
 * Tải phiên bản về máy kèm Bearer token — KHÔNG dùng <a href> trực tiếp
 * vì endpoint yêu cầu auth. Nhận Blob → ObjectURL ảo → revoke sau 1 tick.
 */
export async function downloadVersion(
  id: number,
  vId: number,
  filename: string,
  moldId?: number,
): Promise<void> {
  const response = await httpClient.get<Blob>(
    `${base(moldId)}/${id}/versions/${vId}/download`,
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
