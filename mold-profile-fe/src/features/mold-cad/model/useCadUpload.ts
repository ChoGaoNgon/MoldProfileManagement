import { ref, onUnmounted } from 'vue'
import { useQueryClient } from '@tanstack/vue-query'
import { uploadCad, cadStatus, reprocessCad } from '../api/cadFileApi'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('mold-cad')

export type CadUploadPhase = 'idle' | 'uploading' | 'processing' | 'ready' | 'failed'

/**
 * State machine quản lý luồng upload + poll trạng thái file CAD.
 *
 * Pha:
 * - idle      → start(file)      → uploading
 * - uploading → upload OK        → processing
 * - uploading → upload lỗi mạng  → failed   (uploadError != null)
 * - processing→ poll READY       → ready
 * - processing→ poll FAILED      → failed   (uploadError == null, xem error trên row)
 * - failed / ready → start(file) → uploading (reset toàn bộ)
 *
 * Interval poll được dọn sạch khi: đến READY/FAILED, gọi start/retry mới, hoặc component unmount.
 */
export function useCadUpload(moldId: number) {
  const progress = ref(0)
  const phase = ref<CadUploadPhase>('idle')
  const uploadError = ref<string | null>(null)
  const qc = useQueryClient()

  let timer: ReturnType<typeof setInterval> | null = null

  function clearTimer(): void {
    if (timer !== null) {
      clearInterval(timer)
      timer = null
    }
  }

  /** Bắt đầu poll trạng thái fileId mỗi 1 giây đến khi READY hoặc FAILED. */
  function poll(fileId: number): void {
    phase.value = 'processing'
    timer = setInterval(async () => {
      try {
        const s = await cadStatus(fileId)
        if (s.status === 'READY' || s.status === 'FAILED') {
          clearTimer()
          phase.value = s.status === 'READY' ? 'ready' : 'failed'
          // Invalidate để list hiển thị trạng thái mới nhất.
          qc.invalidateQueries({ queryKey: ['cad-files', moldId] })
          log.info('pollDone', { fileId, status: s.status, moldId })
        }
      } catch (err) {
        // Poll lỗi mạng tạm thời — không thay đổi phase, thử lại vòng sau.
        log.warn('pollError', { fileId, moldId, err })
      }
    }, 1000)
  }

  /**
   * Bắt đầu upload file.
   * Tự động chuyển sang pha processing + poll sau khi upload hoàn tất.
   */
  async function start(file: File): Promise<void> {
    clearTimer()
    uploadError.value = null
    phase.value = 'uploading'
    progress.value = 0
    try {
      const f = await uploadCad(moldId, file, (p) => {
        progress.value = p
      })
      log.info('uploaded', { moldId, fileId: f.fileId, sizeBytes: f.sizeBytes })
      // Cập nhật list ngay khi file ở STORED để hiển thị row mới.
      qc.invalidateQueries({ queryKey: ['cad-files', moldId] })
      poll(f.fileId)
    } catch (err) {
      phase.value = 'failed'
      // Ưu tiên message rõ ràng từ BE (vd "Định dạng CAD không hỗ trợ: .url. Cho phép: [...]").
      uploadError.value = getApiErrorMessage(err, 'Tải file thất bại')
      log.warn('uploadFailed', { moldId, err })
    }
  }

  /**
   * Yêu cầu xử lý lại file CAD bị FAILED rồi tiếp tục poll.
   */
  async function retry(fileId: number): Promise<void> {
    clearTimer()
    uploadError.value = null
    try {
      await reprocessCad(fileId)
      log.info('retryRequested', { fileId, moldId })
      poll(fileId)
    } catch (err) {
      phase.value = 'failed'
      uploadError.value = getApiErrorMessage(err, 'Xử lý lại thất bại')
      log.warn('retryFailed', { fileId, moldId, err })
    }
  }

  /** Dọn interval khi component chứa composable này bị unmount — tránh memory/network leak. */
  onUnmounted(clearTimer)

  return { progress, phase, uploadError, start, retry }
}
