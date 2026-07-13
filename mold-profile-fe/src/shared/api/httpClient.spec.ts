import { describe, it, expect, vi, afterEach } from 'vitest'
import { AxiosHeaders } from 'axios'

// Auth store dùng trong interceptor — mock để không cần Pinia thật.
vi.mock('@/app/stores/auth', () => ({ useAuthStore: () => ({ token: null }) }))

import { httpClient } from './httpClient'

/** Gọi trực tiếp handler request-interceptor đã đăng ký (test đúng code thật). */
function runRequestInterceptor(config: Record<string, unknown>) {
  // eslint-disable-next-line @typescript-eslint/no-explicit-any
  const handler = (httpClient.interceptors.request as any).handlers[0].fulfilled
  return handler(config)
}

describe('httpClient request interceptor — Content-Type cho FormData', () => {
  it('gỡ Content-Type application/json khi body là FormData (để trình duyệt tự set multipart boundary)', () => {
    const config = {
      method: 'post', url: '/molds/1/trials',
      headers: new AxiosHeaders({ 'Content-Type': 'application/json' }),
      data: new FormData(),
    }
    const out = runRequestInterceptor(config)
    expect(out.headers.get('Content-Type')).toBeFalsy()
  })

  it('giữ Content-Type application/json cho body JSON thường', () => {
    const config = {
      method: 'post', url: '/molds',
      headers: new AxiosHeaders({ 'Content-Type': 'application/json' }),
      data: { code: 'K-1' },
    }
    const out = runRequestInterceptor(config)
    expect(out.headers.get('Content-Type')).toBe('application/json')
  })
})

describe('httpClient request interceptor — X-Request-Id', () => {
  const realCrypto = globalThis.crypto

  afterEach(() => {
    Object.defineProperty(globalThis, 'crypto', { value: realCrypto, configurable: true })
  })

  it('vẫn sinh được requestId khi crypto.randomUUID không tồn tại (app chạy qua http://<ip>, không phải secure context)', () => {
    Object.defineProperty(globalThis, 'crypto', { value: {}, configurable: true })

    const config = {
      method: 'get', url: '/auth/session',
      headers: new AxiosHeaders(),
    }
    const out = runRequestInterceptor(config)

    expect(out.headers.get('X-Request-Id')).toMatch(
      /^[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/,
    )
  })
})
