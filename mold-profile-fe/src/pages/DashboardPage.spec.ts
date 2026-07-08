import { describe, it, expect, beforeEach, vi } from 'vitest'
import { computed } from 'vue'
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
    kpi: {
      total: 8,
      onTime: 6,
      delayed: 2,
      topNgTrials: [{ moldId: 1, code: 'K_A', name: 'A', ngCount: 3 }],
    } as {
      total: number
      onTime: number
      delayed: number
      topNgTrials: { moldId: number; code: string; name: string; ngCount: number }[]
    } | null,
  },
}))

// Mock trả `computed()` thật (không phải plain `{ value }`) — DashboardPage đọc `kpi?.total`
// thẳng trong template, cần Vue auto-unwrap ref thật thì mới lấy đúng giá trị lồng trong `.value`.
vi.mock('@/features/mold-summary', () => ({
  useMoldSummary: () => ({
    summary: computed(() => mockState.summary),
    isLoading: computed(() => mockState.isLoading),
    isError: computed(() => mockState.isError),
  }),
  useNewMoldKpi: () => ({
    kpi: computed(() => mockState.kpi),
    isLoading: computed(() => false),
    isError: computed(() => false),
  }),
  NgTrialBarList: { name: 'NgTrialBarList', props: ['items'], template: '<div class="ng-stub" />' },
  DelayListLink: { name: 'DelayListLink', props: ['count'], template: '<div class="delay-stub" />' },
}))

import DashboardPage from './DashboardPage.vue'

describe('DashboardPage', () => {
  beforeEach(() => {
    mockState.summary = { total: 280, byStage: { production: 248, develop: 32 }, byStatus: {} }
    mockState.isLoading = false
    mockState.isError = false
    mockState.kpi = {
      total: 8,
      onTime: 6,
      delayed: 2,
      topNgTrials: [{ moldId: 1, code: 'K_A', name: 'A', ngCount: 3 }],
    }
  })

  it('render 2 khối + số Tổng khuôn MP thật + placeholder khối Khuôn MP', () => {
    const w = mount(DashboardPage)
    const text = w.text()
    expect(text).toContain('Khuôn MP')
    expect(text).toContain('Khuôn mới')
    expect(text).toContain('248') // production
    expect(text).toContain('Chưa có dữ liệu') // 2 ChartPlaceholder khối Khuôn MP còn nguyên
  })

  it('đổ 3 ô KPI khối Khuôn mới (Tổng số/Đúng kế hoạch/Bị chậm) từ useNewMoldKpi', () => {
    const w = mount(DashboardPage)
    const cards = w.findAllComponents(StatCard)

    const total = cards.find((c) => c.props('label') === 'Tổng số')
    const onTime = cards.find((c) => c.props('label') === 'Đúng kế hoạch')
    const delayed = cards.find((c) => c.props('label') === 'Bị chậm')

    expect(total?.props('value')).toBe('8')
    expect(onTime?.props('value')).toBe('6')
    expect(onTime?.props('valueColor')).not.toBe('#999999')
    expect(delayed?.props('value')).toBe('2')
    expect(delayed?.props('valueColor')).not.toBe('#999999')
  })

  it('thay 2 ChartPlaceholder khối Khuôn mới bằng NgTrialBarList + DelayListLink', () => {
    const w = mount(DashboardPage)

    const ngList = w.findComponent({ name: 'NgTrialBarList' })
    expect(ngList.exists()).toBe(true)
    expect(ngList.props('items')).toEqual(mockState.kpi?.topNgTrials)

    const delayLink = w.findComponent({ name: 'DelayListLink' })
    expect(delayLink.exists()).toBe(true)
    expect(delayLink.props('count')).toBe(2)
  })

  it('KPI khuôn mới null (chưa tải xong): 3 ô hiện "—" thay vì "0"', () => {
    mockState.kpi = null
    const w = mount(DashboardPage)
    const cards = w
      .findAllComponents(StatCard)
      .filter((c) => ['Tổng số', 'Đúng kế hoạch', 'Bị chậm'].includes(c.props('label') as string))

    expect(cards).toHaveLength(3)
    for (const card of cards) {
      expect(card.props('value')).toBe('—')
    }
  })

  it('khi lỗi: hiện WarningBox + Tổng số khuôn MP hiện "—" (không phải "0")', () => {
    mockState.summary = null
    mockState.isLoading = false
    mockState.isError = true

    const w = mount(DashboardPage)
    const text = w.text()
    expect(text).toContain('Không tải được thống kê')

    const totalCard = w.findAllComponents(StatCard).find((c) => c.props('label') === 'Tổng số khuôn')
    expect(totalCard?.props('value')).toBe('—')
    expect(totalCard?.props('value')).not.toBe('0')
  })

  it('grid KPI/chart có breakpoint (mobile 1 cột)', () => {
    const w = mount(DashboardPage)
    const html = w.html()
    expect(html).toContain('grid-cols-1')
    expect(html).toContain('sm:grid-cols-3') // KPI: 3 cột từ sm
    expect(html).toContain('lg:grid-cols-2') // chart: 2 cột từ lg
  })
})
