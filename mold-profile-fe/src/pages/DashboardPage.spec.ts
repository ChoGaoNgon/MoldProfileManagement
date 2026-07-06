import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'

vi.mock('@/features/mold-summary', () => ({
  useMoldSummary: () => ({
    summary: { value: { total: 280, byStage: { production: 248, develop: 32 }, byStatus: {} } },
    isLoading: { value: false },
    isError: { value: false },
  }),
}))

import DashboardPage from './DashboardPage.vue'

describe('DashboardPage', () => {
  it('render 2 khối + 2 số tổng thật + placeholder', () => {
    const w = mount(DashboardPage)
    const text = w.text()
    expect(text).toContain('Khuôn MP')
    expect(text).toContain('Khuôn mới')
    expect(text).toContain('248') // production
    expect(text).toContain('32') // develop
    expect(text).toContain('Chưa có dữ liệu')
    expect(text).toContain('—') // thẻ no-data
  })
})
