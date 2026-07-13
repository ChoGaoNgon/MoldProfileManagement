import axios, { type AxiosInstance } from 'axios'
import { useAuthStore } from '@/app/stores/auth'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('http')

/** Header dùng để truy vết request xuyên suốt FE ↔ BE. */
export const REQUEST_ID_HEADER = 'X-Request-Id'

// Cờ nội bộ gắn vào request config cho luồng auth. KHÔNG phải header gửi đi.
declare module 'axios' {
  interface AxiosRequestConfig {
    /** Đánh dấu chính call bootstrap `/auth/session` để interceptor 401 không tự retry → tránh vòng lặp. */
    _isBootstrap?: boolean
    /** Đã retry sau khi re-bootstrap; chỉ retry đúng một lần. */
    _retried?: boolean
  }
}

/**
 * Axios instance dùng chung. Components KHÔNG import axios trực tiếp —
 * mọi gọi API đi qua API module của feature (vd features/mold/api/moldApi.ts),
 * và API module dùng httpClient này.
 */
export const httpClient: AxiosInstance = axios.create({
  baseURL: import.meta.env.VITE_API_BASE ?? 'http://localhost:9000/api/v1',
  timeout: 15000,
  headers: {
    'Content-Type': 'application/json',
  },
})

/**
 * Sinh requestId để đối chiếu log FE ↔ BE.
 *
 * `crypto.randomUUID()` CHỈ có trong secure context (HTTPS hoặc localhost). App chạy qua
 * `http://<ip>:<port>` (demo/LAN nội bộ) sẽ không có nó — gọi thẳng sẽ ném TypeError ngay trong
 * interceptor, khiến MỌI request chết trước khi kịp gửi đi (triệu chứng: app luôn rơi vào
 * /access-denied, Network không thấy request nào). Fallback không cần mạnh về mật mã: đây chỉ là
 * mã đối chiếu log, không dùng cho bảo mật.
 */
function newRequestId(): string {
  if (typeof globalThis.crypto?.randomUUID === 'function') return globalThis.crypto.randomUUID()
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (ch) => {
    const rand = (Math.random() * 16) | 0
    const value = ch === 'x' ? rand : (rand & 0x3) | 0x8
    return value.toString(16)
  })
}

// --- Correlation + auth + logging interceptors ---
httpClient.interceptors.request.use((config) => {
  // Sinh requestId mỗi request và gắn header để backend giữ nguyên trong log (MDC).
  const requestId = newRequestId()
  config.headers.set(REQUEST_ID_HEADER, requestId)

  // Gắn Bearer từ JWT cục bộ (do BE cấp qua /auth/session). KHÔNG log token.
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.set('Authorization', `Bearer ${auth.token}`)
  }

  // Body FormData (upload multipart): GỠ Content-Type mặc định (application/json) để trình duyệt
  // tự đặt 'multipart/form-data; boundary=...'. Nếu giữ json, request multipart bị gửi dưới dạng
  // json → BE (endpoint consumes=multipart/form-data) từ chối "Content-Type not supported".
  if (config.data instanceof FormData) {
    config.headers.delete('Content-Type')
  }

  log.debug(`→ ${config.method?.toUpperCase()} ${config.url} [req=${requestId}]`, config.params ?? '')
  return config
})

httpClient.interceptors.response.use(
  (response) => {
    const rid = response.config.headers.get(REQUEST_ID_HEADER) ?? '-'
    log.debug(`← ${response.status} ${response.config.url} [req=${rid}]`)
    return response
  },
  async (error) => {
    const cfg = error?.config
    const status = error?.response?.status ?? 'ERR'
    const rid = cfg?.headers?.get?.(REQUEST_ID_HEADER) ?? '-'
    log.error(`✗ ${status} ${cfg?.method?.toUpperCase() ?? ''} ${cfg?.url ?? ''} [req=${rid}]`, error?.message)

    // 401 trên call thường: thử re-bootstrap session đúng một lần rồi retry request gốc.
    // Bỏ qua chính call bootstrap (_isBootstrap) để tránh vòng lặp vô hạn.
    if (status === 401 && cfg && cfg._isBootstrap !== true && cfg._retried !== true) {
      cfg._retried = true
      try {
        await useAuthStore().bootstrap()
        return httpClient(cfg)
      } catch (reBootstrapError) {
        log.error(`✗ re-bootstrap failed [req=${rid}]`, (reBootstrapError as Error)?.message)
        return Promise.reject(new Error('Không có quyền truy cập'))
      }
    }

    return Promise.reject(error)
  },
)
