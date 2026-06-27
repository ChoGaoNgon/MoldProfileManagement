import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import type { ComputedRef, Ref } from 'vue'
import { httpClient } from '@/shared/api/httpClient'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('auth')

/** Người dùng đăng nhập — khớp đúng `user` trong response của `GET /auth/session`. */
export interface AuthUser {
  maNV: string
  fullName: string | null
  role: string
  superadmin: boolean
}

/** Shape JSON của `GET /api/v1/auth/session` (hợp đồng với backend SSO bootstrap). */
export interface SessionResponse {
  token: string
  user: AuthUser
  permissions: string[]
}

/** API trả về của store auth — typed tường minh để consumer không phải suy luận. */
export interface AuthStore {
  token: Ref<string | null>
  user: Ref<AuthUser | null>
  permissions: Ref<string[]>
  isAuthenticated: ComputedRef<boolean>
  hasPermission: (code: string) => boolean
  bootstrap: () => Promise<void>
  clear: () => void
}

/**
 * Client-state auth (Pinia). KHÔNG chứa server data — chỉ danh tính + JWT cục bộ
 * cấp bởi backend qua portal-SSO. Token được gắn Bearer ở `httpClient` cho mọi call sau.
 */
export const useAuthStore = defineStore('auth', (): AuthStore => {
  const token = ref<string | null>(null)
  const user = ref<AuthUser | null>(null)
  const permissions = ref<string[]>([])

  const isAuthenticated = computed<boolean>(() => token.value !== null)

  // SUPERADMIN bỏ qua mọi check quyền chi tiết (rule trùng với DynamicAuthorizationFilter ở BE).
  function hasPermission(code: string): boolean {
    return user.value?.superadmin === true || permissions.value.includes(code)
  }

  /**
   * Lấy session từ portal cookie. Gửi cookie tự động (`withCredentials`); BE gate người
   * dùng với codien rồi tự cấp JWT cục bộ. `_isBootstrap` để interceptor 401 KHÔNG retry
   * chính call này (tránh vòng lặp vô hạn). Ném lỗi khi 401/403 — caller (guard) tự xử lý.
   */
  async function bootstrap(): Promise<void> {
    const { data } = await httpClient.get<SessionResponse>('/auth/session', {
      withCredentials: true,
      _isBootstrap: true,
    })
    token.value = data.token
    user.value = data.user
    permissions.value = data.permissions
    // KHÔNG log token — chỉ danh tính + role để truy vết.
    log.info('session bootstrapped', { maNV: data.user.maNV, role: data.user.role })
  }

  function clear(): void {
    token.value = null
    user.value = null
    permissions.value = []
  }

  return { token, user, permissions, isAuthenticated, hasPermission, bootstrap, clear }
})
