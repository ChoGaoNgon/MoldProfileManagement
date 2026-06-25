import axios, { type AxiosInstance } from 'axios'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('http')

/** Header dùng để truy vết request xuyên suốt FE ↔ BE. */
export const REQUEST_ID_HEADER = 'X-Request-Id'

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

// --- Correlation + logging interceptors ---
httpClient.interceptors.request.use((config) => {
  // Sinh requestId mỗi request và gắn header để backend giữ nguyên trong log (MDC).
  const requestId = crypto.randomUUID()
  config.headers.set(REQUEST_ID_HEADER, requestId)
  log.debug(`→ ${config.method?.toUpperCase()} ${config.url} [req=${requestId}]`, config.params ?? '')
  return config
})

httpClient.interceptors.response.use(
  (response) => {
    const rid = response.config.headers.get(REQUEST_ID_HEADER) ?? '-'
    log.debug(`← ${response.status} ${response.config.url} [req=${rid}]`)
    return response
  },
  (error) => {
    const cfg = error?.config
    const status = error?.response?.status ?? 'ERR'
    const rid = cfg?.headers?.get?.(REQUEST_ID_HEADER) ?? '-'
    log.error(`✗ ${status} ${cfg?.method?.toUpperCase() ?? ''} ${cfg?.url ?? ''} [req=${rid}]`, error?.message)
    return Promise.reject(error)
  },
)
