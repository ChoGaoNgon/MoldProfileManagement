import { describe, it, expect, beforeEach, vi } from 'vitest'
import { setActivePinia, createPinia } from 'pinia'
import { httpClient } from '@/shared/api/httpClient'
import { useAuthStore, type SessionResponse } from './auth'

// Mock toàn bộ httpClient: tránh chạy interceptor thật + cô lập store khỏi network.
vi.mock('@/shared/api/httpClient', () => ({
  httpClient: { get: vi.fn() },
  REQUEST_ID_HEADER: 'X-Request-Id',
}))

const getMock = vi.mocked(httpClient.get)

function mockSession(session: SessionResponse): void {
  getMock.mockResolvedValue({ data: session })
}

describe('useAuthStore.hasPermission', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    vi.clearAllMocks()
  })

  it('trả false cho mọi quyền khi chưa bootstrap (chưa có user)', () => {
    const store = useAuthStore()
    expect(store.hasPermission('mold.view')).toBe(false)
  })

  it('superadmin được mọi quyền (short-circuit, kể cả permissions rỗng)', async () => {
    mockSession({
      token: 'jwt-token',
      user: { maNV: 'HP0001', fullName: 'Admin Test', role: 'SUPERADMIN', superadmin: true },
      permissions: [],
    })
    const store = useAuthStore()
    await store.bootstrap()

    expect(store.hasPermission('mold.delete')).toBe(true)
    expect(store.hasPermission('anything.at.all')).toBe(true)
  })

  it('user thường chỉ có quyền nằm trong permissions (includes)', async () => {
    mockSession({
      token: 'jwt-token',
      user: { maNV: 'HP0002', fullName: 'Normal Test', role: 'USER', superadmin: false },
      permissions: ['mold.view', 'trial.view'],
    })
    const store = useAuthStore()
    await store.bootstrap()

    expect(store.hasPermission('mold.view')).toBe(true)
    expect(store.hasPermission('trial.view')).toBe(true)
    expect(store.hasPermission('mold.delete')).toBe(false)
  })

  it('bootstrap lưu token/user/permissions và gửi cookie (withCredentials)', async () => {
    mockSession({
      token: 'jwt-token',
      user: { maNV: 'HP0002', fullName: null, role: 'USER', superadmin: false },
      permissions: ['mold.view'],
    })
    const store = useAuthStore()
    await store.bootstrap()

    expect(store.token).toBe('jwt-token')
    expect(store.user?.maNV).toBe('HP0002')
    expect(store.permissions).toEqual(['mold.view'])
    expect(store.isAuthenticated).toBe(true)
    expect(getMock).toHaveBeenCalledWith(
      '/auth/session',
      expect.objectContaining({ withCredentials: true, _isBootstrap: true }),
    )
  })
})
