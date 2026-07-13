import { describe, it, expect, beforeEach, vi } from 'vitest'
import { computed } from 'vue'
import { mount, RouterLinkStub } from '@vue/test-utils'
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
    ngKpi: {
      total: 187,
      ngMolds: 23,
      ngRate: 12.3,
      canRun: 8,
      cannotRun: 15,
      topDefects: [
        { label: 'Kẹt SP', count: 10 },
        { label: 'Bavia', count: 5 },
      ],
      topMolds: [
        { moldId: 1, code: 'K_A', name: 'A', count: 6 },
        { moldId: 2, code: 'K_B', name: 'B', count: 3 },
      ],
    } as {
      total: number
      ngMolds: number
      ngRate: number
      canRun: number
      cannotRun: number
      topDefects: { label: string; count: number }[]
      topMolds: { moldId: number; code: string; name: string; count: number }[]
    } | null,
    isNgLoading: false,
    isNgError: false,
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
  useNgKpi: () => ({
    ngKpi: computed(() => mockState.ngKpi),
    isLoading: computed(() => mockState.isNgLoading),
    isError: computed(() => mockState.isNgError),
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
    mockState.ngKpi = {
      total: 187,
      ngMolds: 23,
      ngRate: 12.3,
      canRun: 8,
      cannotRun: 15,
      topDefects: [
        { label: 'Kẹt SP', count: 10 },
        { label: 'Bavia', count: 5 },
      ],
      topMolds: [
        { moldId: 1, code: 'K_A', name: 'A', count: 6 },
        { moldId: 2, code: 'K_B', name: 'B', count: 3 },
      ],
    }
    mockState.isNgLoading = false
    mockState.isNgError = false
  })

  it('render 2 khối + số Tổng khuôn MP thật từ useNgKpi', () => {
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    const text = w.text()
    expect(text).toContain('Khuôn MP')
    expect(text).toContain('Khuôn mới')
    expect(text).toContain('187') // ngKpi.total
  })

  it('đổ 3 ô KPI khối Khuôn mới (Tổng số/Đúng kế hoạch/Bị chậm) từ useNewMoldKpi', () => {
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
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
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })

    const ngList = w.findComponent({ name: 'NgTrialBarList' })
    expect(ngList.exists()).toBe(true)
    expect(ngList.props('items')).toEqual(mockState.kpi?.topNgTrials)

    const delayLink = w.findComponent({ name: 'DelayListLink' })
    expect(delayLink.exists()).toBe(true)
    expect(delayLink.props('count')).toBe(2)
  })

  it('KPI khuôn mới null (chưa tải xong): 3 ô hiện "—" thay vì "0"', () => {
    mockState.kpi = null
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    const cards = w
      .findAllComponents(StatCard)
      .filter((c) => ['Tổng số', 'Đúng kế hoạch', 'Bị chậm'].includes(c.props('label') as string))

    expect(cards).toHaveLength(3)
    for (const card of cards) {
      expect(card.props('value')).toBe('—')
    }
  })

  it('khi lỗi (mold-summary): hiện WarningBox', () => {
    mockState.summary = null
    mockState.isLoading = false
    mockState.isError = true

    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    const text = w.text()
    expect(text).toContain('Không tải được thống kê')
  })

  it('khi lỗi (ng-kpi): cũng hiện WarningBox (khối Khuôn MP)', () => {
    mockState.isNgError = true

    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    expect(w.text()).toContain('Không tải được thống kê')
  })

  it('grid KPI/chart có breakpoint (mobile 1 cột)', () => {
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    const html = w.html()
    expect(html).toContain('grid-cols-1')
    expect(html).toContain('sm:grid-cols-3') // KPI: 3 cột từ sm
    expect(html).toContain('lg:grid-cols-2') // chart: 2 cột từ lg
  })

  // --- Khối "Khuôn MP" (Dashboard NG #60, Task 2) ---

  it('đổ 3 ô KPI khối Khuôn MP (Tổng số/Khuôn NG/canRun-cannotRun) từ useNgKpi', () => {
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    const text = w.text()

    expect(text).toContain('187') // total
    expect(text).toContain('23') // ngMolds
    expect(text).toContain('12.3%') // ngRate
    expect(w.get('[data-testid="ng-can-run"]').text()).toBe('8')
    expect(w.get('[data-testid="ng-cannot-run"]').text()).toBe('15')

    const ngCard = w.findAllComponents(StatCard).find((c) => c.props('label') === 'Khuôn NG')
    expect(ngCard?.props('valueColor')).toBe('#c0392b')
  })

  it('ô "Khuôn NG" bọc router-link tới /repair?status=open', () => {
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    const link = w.findComponent(RouterLinkStub)
    expect(link.exists()).toBe(true)
    expect(link.props('to')).toMatchObject({ name: 'repair', query: { status: 'open' } })
  })

  it('2 khối biểu đồ NG (danh mục lỗi/khuôn hay lỗi) render bar khi có data', () => {
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })
    const fills = w.findAll('[data-testid="bar-fill"]')
    // 2 danh mục lỗi (topDefects) + 2 khuôn hay lỗi (topMolds) = 4 bar-fill
    expect(fills.length).toBeGreaterThanOrEqual(4)
    expect(w.text()).toContain('Kẹt SP')
    expect(w.text()).toContain('K_A')
    expect(w.text()).not.toContain('Chưa có dữ liệu')
  })

  it('ngKpi lỗi: 3 ô Khuôn MP hiện "—" thay vì "0"', () => {
    mockState.isNgError = true
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })

    const totalCard = w.findAllComponents(StatCard).find((c) => c.props('label') === 'Tổng số khuôn')
    const ngCard = w.findAllComponents(StatCard).find((c) => c.props('label') === 'Khuôn NG')
    expect(totalCard?.props('value')).toBe('—')
    expect(ngCard?.props('value')).toBe('—')
    expect(w.get('[data-testid="ng-can-run"]').text()).toBe('—')
    expect(w.get('[data-testid="ng-cannot-run"]').text()).toBe('—')
  })

  it('ngKpi đang tải: 3 ô Khuôn MP hiện "…"', () => {
    mockState.isNgLoading = true
    const w = mount(DashboardPage, { global: { stubs: { RouterLink: RouterLinkStub } } })

    const totalCard = w.findAllComponents(StatCard).find((c) => c.props('label') === 'Tổng số khuôn')
    expect(totalCard?.props('value')).toBe('…')
    expect(w.get('[data-testid="ng-can-run"]').text()).toBe('…')
  })
})
