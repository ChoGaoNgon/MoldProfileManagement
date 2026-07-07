import { describe, it, expect, beforeEach, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import StatCard from '@/shared/components/StatCard.vue'

// `vi.mock` factory không được đọc biến ngoài trực tiếp (hoisting) — dùng `vi.hoisted`
// để có 1 state điều khiển được, cho phép đổi happy-path / error trong cùng file.
const { mockState } = vi.hoisted(() => ({
  mockState: {
    summary: { total: 280, byStage: { production: 248, develop: 32 }, byStatus: {} } as {
      total: number
      byStage: Record<string, number>
      byStatus: Record<string, number>
    } | null,
    isLoading: false,
    isError: false,
  },
}))

vi.mock('@/features/mold-summary', () => ({
  useMoldSummary: () => ({
    summary: { value: mockState.summary },
    isLoading: { value: mockState.isLoading },
    isError: { value: mockState.isError },
  }),
}))

import DashboardPage from './DashboardPage.vue'

describe('DashboardPage', () => {
  beforeEach(() => {
    mockState.summary = { total: 280, byStage: { production: 248, develop: 32 }, byStatus: {} }
    mockState.isLoading = false
    mockState.isError = false
  })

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

  it('khi lỗi: hiện WarningBox + 2 thẻ Tổng hiện "—" (không phải "0")', () => {
    mockState.summary = null
    mockState.isLoading = false
    mockState.isError = true

    const w = mount(DashboardPage)
    const text = w.text()
    expect(text).toContain('Không tải được thống kê')

    // 2 thẻ "Tổng" dùng prop `big` để phân biệt với các thẻ no-data khác.
    const totalCards = w.findAllComponents(StatCard).filter((c) => c.props('big'))
    expect(totalCards).toHaveLength(2)
    for (const card of totalCards) {
      expect(card.props('value')).toBe('—')
      expect(card.props('value')).not.toBe('0')
    }
  })

  it('grid KPI/chart có breakpoint (mobile 1 cột)', () => {
    const w = mount(DashboardPage)
    const html = w.html()
    expect(html).toContain('grid-cols-1')
    expect(html).toContain('sm:grid-cols-3') // KPI: 3 cột từ sm
    expect(html).toContain('lg:grid-cols-2') // chart: 2 cột từ lg
  })
})
