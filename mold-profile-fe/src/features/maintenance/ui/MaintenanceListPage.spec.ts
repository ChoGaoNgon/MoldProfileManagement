import { describe, it, expect, beforeEach, vi } from 'vitest'
import { computed } from 'vue'
import { mount } from '@vue/test-utils'
import type { DueMold } from '@/entities/maintenance'

// `vi.mock` factory không đọc được biến ngoài trực tiếp (hoisting) — dùng `vi.hoisted`
// để có 1 state điều khiển được giữa các test (mirror DashboardPage.spec.ts).
const { mockState } = vi.hoisted(() => ({
  mockState: {
    due: [] as DueMold[],
    count: 0,
    isLoading: false,
  },
}))

// Mock trả `computed()` thật (không phải plain `{ value }`) — MaintenanceListPage đọc
// `due`/`count` thẳng trong template, cần Vue auto-unwrap ref thật thì mới lấy đúng giá trị.
vi.mock('../model/useMaintenanceDue', () => ({
  useMaintenanceDue: () => ({
    due: computed(() => mockState.due),
    count: computed(() => mockState.count),
    isLoading: computed(() => mockState.isLoading),
  }),
}))

import MaintenanceListPage from './MaintenanceListPage.vue'

const OVERDUE: DueMold = {
  moldId: 1,
  code: 'K-MT-001',
  name: 'Khuôn quá hạn',
  totalShots: 120000,
  shotsAfterMaint: 120000,
  maintShotThreshold: 100000,
  maxMaintDays: 240,
  lastMaintDate: '2026-01-01',
  overdueDays: 5,
  dueByShot: true,
  dueByDays: false,
  inProgress: false,
}

const NOT_OVERDUE: DueMold = {
  moldId: 2,
  code: 'K-MT-002',
  name: 'Khuôn chưa quá hạn ngày',
  totalShots: 5000,
  shotsAfterMaint: 5000,
  maintShotThreshold: 100000,
  maxMaintDays: 30,
  lastMaintDate: null,
  overdueDays: -10,
  dueByShot: false,
  dueByDays: false,
  inProgress: true,
}

describe('MaintenanceListPage', () => {
  beforeEach(() => {
    mockState.due = [OVERDUE, NOT_OVERDUE]
    mockState.count = 2
    mockState.isLoading = false
  })

  it('render mã khuôn + header đếm "X khuôn đến hạn"', () => {
    const w = mount(MaintenanceListPage)
    const text = w.text()
    expect(text).toContain('K-MT-001')
    expect(text).toContain('K-MT-002')
    expect(text).toContain('2 khuôn đến hạn')
  })

  it('tô đỏ hàng overdueDays > 0 ("Quá X ngày"); overdueDays ≤ 0 hiện "Còn X ngày" không tô đỏ', () => {
    const w = mount(MaintenanceListPage)
    const html = w.html()
    expect(w.text()).toContain('Quá 5 ngày')
    expect(w.text()).toContain('Còn 10 ngày')
    expect(html).toContain('text-error')
  })

  it('badge "Đang bảo dưỡng" chỉ hiện ở khuôn inProgress=true', () => {
    const w = mount(MaintenanceListPage)
    expect(w.text()).toContain('Đang bảo dưỡng')
  })

  it('danh sách rỗng: count = 0, không có mã khuôn nào', () => {
    mockState.due = []
    mockState.count = 0
    const w = mount(MaintenanceListPage)
    expect(w.text()).toContain('0 khuôn đến hạn')
    expect(w.text()).not.toContain('K-MT-001')
  })
})
