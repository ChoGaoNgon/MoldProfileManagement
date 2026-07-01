import { ref, onUnmounted } from 'vue'
import { useQueryClient } from '@tanstack/vue-query'
import { createDocument, addVersion, getDocument, reprocessVersion } from '../api/documentApi'
import type { DocItem } from '../api/documentApi'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('doc-upload')

export type DocUploadPhase = 'idle' | 'uploading' | 'processing' | 'ready' | 'failed'

/**
 * State machine quản lý luồng upload tài liệu / phiên bản 2 pha + poll trạng thái.
 *
 * Pha:
 * - idle       → create()/start()   → uploading
 * - uploading  → 202 OK             → processing  (poll bắt đầu 1s/lần)
 * - uploading  → lỗi mạng/4xx       → failed      (uploadError != null)
 * - processing → poll READY         → ready       (invalidate queries)
 * - processing → poll FAILED        → failed      (uploadError = null; xem versions[0].errorMessage)
 * - failed/ready → retry()          → processing  (poll lại sau reprocess)
 *
 * Interval poll dọn sạch khi: READY/FAILED, gọi start/create/retry mới, hoặc component unmount.
 *
 * Tất cả method nhận `moldId?`: nếu set → gọi endpoint khuôn; nếu không → endpoint chung.
 * Query key cho danh sách: `['documents', moldId ?? 'global']`.
 * Query key cho chi tiết:   `['document', moldId ?? 'global', docId]`.
 */
export function useDocumentUpload() {
  const progress = ref(0)
  const phase = ref<DocUploadPhase>('idle')
  const uploadError = ref<string | null>(null)
  const qc = useQueryClient()

  let timer: ReturnType<typeof setInterval> | null = null

  function clearTimer(): void {
    if (timer !== null) {
      clearInterval(timer)
      timer = null
    }
  }

  /**
   * Poll trạng thái version hiện hành (versions[0]) của tài liệu mỗi 1 giây.
   * versions sắp xếp version_no DESC → [0] là hiện hành (mới nhất, vừa upload).
   * Dừng khi READY hoặc FAILED → invalidate cache theo đúng scope (moldId).
   */
  function poll(docId: number, moldId?: number): void {
    const listKey = ['documents', moldId ?? 'global']
    const detailKey = ['document', moldId ?? 'global', docId]
    phase.value = 'processing'
    timer = setInterval(async () => {
      try {
        const detail = await getDocument(docId, moldId)
        const current = detail.versions[0]
        if (!current) return
        if (current.status === 'READY' || current.status === 'FAILED') {
          clearTimer()
          phase.value = current.status === 'READY' ? 'ready' : 'failed'
          if (current.status === 'FAILED') {
            uploadError.value = 'Xử lý file thất bại. Dùng nút Thử lại.'
          }
          qc.invalidateQueries({ queryKey: listKey })
          qc.invalidateQueries({ queryKey: detailKey })
          log.info('pollDone', { docId, status: current.status, moldId })
        }
      } catch (err) {
        // Poll lỗi mạng tạm thời — không thay đổi phase, thử lại vòng sau.
        log.warn('pollError', { docId, err })
      }
    }, 1000)
  }

  /**
   * Tạo tài liệu mới (pha 1: multipart upload) + bắt đầu poll (pha 2: async checksum).
   * @param categoryId ID danh mục (master_data.id); null = không chọn danh mục.
   * @param moldId Nếu có → tạo tài liệu gắn khuôn; nếu không → thư viện chung.
   * @returns DocItem nếu upload thành công, null nếu lỗi.
   */
  async function create(name: string, categoryId: number | null, file: File, moldId?: number): Promise<DocItem | null> {
    clearTimer()
    uploadError.value = null
    phase.value = 'uploading'
    progress.value = 0
    try {
      const item = await createDocument(name, categoryId, file, (p) => {
        progress.value = p
      }, moldId)
      log.info('created', { docId: item.documentId, name, moldId })
      qc.invalidateQueries({ queryKey: ['documents', moldId ?? 'global'] })
      poll(item.documentId, moldId)
      return item
    } catch (err) {
      phase.value = 'failed'
      uploadError.value = getApiErrorMessage(err, 'Tạo tài liệu thất bại')
      log.warn('createFailed', { name, err })
      return null
    }
  }

  /**
   * Upload phiên bản mới cho tài liệu đã có (addVersion) + poll.
   * @param moldId Ngữ cảnh khuôn (nếu có) để gọi đúng endpoint và invalidate đúng key.
   */
  async function start(docId: number, file: File, note: string, moldId?: number): Promise<void> {
    clearTimer()
    uploadError.value = null
    phase.value = 'uploading'
    progress.value = 0
    try {
      await addVersion(docId, file, note, (p) => {
        progress.value = p
      }, moldId)
      log.info('versionAdded', { docId, moldId })
      qc.invalidateQueries({ queryKey: ['document', moldId ?? 'global', docId] })
      poll(docId, moldId)
    } catch (err) {
      phase.value = 'failed'
      uploadError.value = getApiErrorMessage(err, 'Tải phiên bản thất bại')
      log.warn('versionFailed', { docId, err })
    }
  }

  /**
   * Yêu cầu xử lý lại phiên bản bị FAILED (reprocess) + tiếp tục poll.
   * @param moldId Ngữ cảnh khuôn để dùng đúng endpoint reprocess.
   */
  async function retry(docId: number, vId: number, moldId?: number): Promise<void> {
    clearTimer()
    uploadError.value = null
    phase.value = 'processing'
    try {
      await reprocessVersion(docId, vId, moldId)
      log.info('retryRequested', { docId, vId, moldId })
      poll(docId, moldId)
    } catch (err) {
      phase.value = 'failed'
      uploadError.value = getApiErrorMessage(err, 'Xử lý lại thất bại')
      log.warn('retryFailed', { docId, vId, err })
    }
  }

  /** Dọn interval khi component unmount — tránh memory/network leak. */
  onUnmounted(clearTimer)

  return { progress, phase, uploadError, create, start, retry, clearTimer }
}
