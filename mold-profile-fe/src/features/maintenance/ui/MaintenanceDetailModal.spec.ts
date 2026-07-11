import { describe, it, expect, vi, beforeEach } from 'vitest'
import { computed, ref } from 'vue'
import { mount } from '@vue/test-utils'
import type { MaintenanceReferences, MaintenanceRecord } from '@/entities/maintenance'

// `vi.mock` factory không đọc được biến ngoài trực tiếp (hoisting) — dùng `vi.hoisted`
// để có state điều khiển được giữa các test (mirror MoldTrialTab.spec.ts).
const { refsState, recordState, startMock, completeMock } = vi.hoisted(() => ({
  refsState: {
    value: {
      guides: [{ id: 1, category: 'guide', title: 'Vệ sinh khuôn', content: 'Dùng khí nén thổi sạch', sortOrder: 1 }],
      notes: [{ id: 2, category: 'note', title: 'Lưu ý an toàn', content: 'Đeo găng tay bảo hộ', sortOrder: 1 }],
      checkItems: [
        { id: 10, category: 'Bề mặt', content: 'Kiểm tra vết xước', sortOrder: 1 },
        { id: 11, category: 'Ống nước', content: 'Kiểm tra rò rỉ', sortOrder: 2 },
      ],
    },
  } as { value: MaintenanceReferences },
  recordState: { value: null } as { value: MaintenanceRecord | null },
  startMock: vi.fn(),
  completeMock: vi.fn(),
}))

vi.mock('../model/useMaintenanceReferences', () => ({
  useMaintenanceReferences: () => ({ references: computed(() => refsState.value), isLoading: { value: false } }),
}))
vi.mock('../model/useMaintenance', () => ({
  useMaintenance: () => ({
    record: computed(() => recordState.value),
    isLoading: ref(false),
    start: startMock,
    // `AppButton.loading` type-checks as Boolean — cần ref() thật để Vue auto-unwrap trong
    // template (`:loading="isStarting"`), khác plain `{ value: false }` (không tự unwrap →
    // truyền cả object, luôn truthy → AppButton hiện icon loading sai, đổi luôn text nút).
    isStarting: ref(false),
    complete: completeMock,
    isCompleting: ref(false),
  }),
}))

import MaintenanceDetailModal from './MaintenanceDetailModal.vue'

// ModalShell teleports nội dung ra <body> (mirror HandoverModal.spec.ts) — wrapper.text()/find()
// không thấy nội dung teleport nếu dùng component thật, nên stub cho nội dung render tại chỗ.
const stubs = {
  ModalShell: {
    props: ['open', 'title', 'width'],
    template: '<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>',
  },
}

function mountModal(props: { open: boolean; moldId: number }) {
  return mount(MaintenanceDetailModal, { props, global: { stubs } })
}

describe('MaintenanceDetailModal', () => {
  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: vi.fn() }))
    recordState.value = null
    startMock.mockReset().mockResolvedValue(undefined)
    completeMock.mockReset().mockResolvedValue(undefined)
  })

  it('hiện Hướng dẫn + Lưu ý (read-only, từ references)', () => {
    const w = mountModal({ open: true, moldId: 1 })
    expect(w.text()).toContain('Vệ sinh khuôn')
    expect(w.text()).toContain('Dùng khí nén thổi sạch')
    expect(w.text()).toContain('Lưu ý an toàn')
    expect(w.text()).toContain('Đeo găng tay bảo hộ')
  })

  it('hiện check sheet rows từ references.checkItems', () => {
    const w = mountModal({ open: true, moldId: 1 })
    expect(w.text()).toContain('Bề mặt')
    expect(w.text()).toContain('Kiểm tra vết xước')
    expect(w.text()).toContain('Ống nước')
    expect(w.text()).toContain('Kiểm tra rò rỉ')
  })

  it('record=null: hiện nút "Bắt đầu bảo dưỡng", ẩn "Hoàn tất"', () => {
    const w = mountModal({ open: true, moldId: 1 })
    expect(w.text()).toContain('Bắt đầu bảo dưỡng')
    expect(w.text()).not.toContain('Hoàn tất')
  })

  it('bấm "Bắt đầu bảo dưỡng" gọi start()', async () => {
    const w = mountModal({ open: true, moldId: 1 })
    const btn = w.findAll('button').find((b) => b.text() === 'Bắt đầu bảo dưỡng')
    await btn!.trigger('click')
    expect(startMock).toHaveBeenCalled()
  })

  it('record in_progress: hiện nút "Hoàn tất", ẩn "Bắt đầu bảo dưỡng"', () => {
    recordState.value = {
      id: 99, moldId: 1, status: 'in_progress', startedAt: '2026-07-01',
      completedAt: null, note: null, overallResult: null, checkResults: [],
    }
    const w = mountModal({ open: true, moldId: 1 })
    expect(w.text()).toContain('Hoàn tất')
    expect(w.text()).not.toContain('Bắt đầu bảo dưỡng')
  })

  it('chọn "Theo dõi" cho 1 dòng + ghi chú + Hoàn tất → complete() nhận đúng body', async () => {
    recordState.value = {
      id: 99, moldId: 1, status: 'in_progress', startedAt: '2026-07-01',
      completedAt: null, note: null, overallResult: null, checkResults: [],
    }
    const w = mountModal({ open: true, moldId: 1 })

    // AppSelect thật (custom dropdown) — mở trigger dòng 2 (Ống nước) rồi chọn option "Theo dõi".
    const triggers = w.findAll('[data-testid="select-trigger"]')
    expect(triggers.length).toBe(2)
    await triggers[1]!.trigger('click')
    const options = w.findAll('[data-testid="select-option"]')
    const monitorOption = options.find((o) => o.text() === 'Theo dõi')
    expect(monitorOption).toBeTruthy()
    await monitorOption!.trigger('click')

    await w.find('textarea').setValue('Ghi chú kiểm tra')

    const completeBtn = w.findAll('button').find((b) => b.text() === 'Hoàn tất')
    await completeBtn!.trigger('click')

    expect(completeMock).toHaveBeenCalledWith({
      note: 'Ghi chú kiểm tra',
      checkResults: [
        { category: 'Bề mặt', content: 'Kiểm tra vết xước', result: 'pass' },
        { category: 'Ống nước', content: 'Kiểm tra rò rỉ', result: 'monitor' },
      ],
    })
  })

  it('record completed: hiện read-only kết quả (checkResults + overallResult), ẩn cả 2 nút hành động', () => {
    recordState.value = {
      id: 98, moldId: 1, status: 'completed', startedAt: '2026-07-01', completedAt: '2026-07-02',
      note: 'Đã xong', overallResult: 'pass',
      checkResults: [{ id: 1, category: 'Bề mặt', content: 'Kiểm tra vết xước', result: 'pass' }],
    }
    const w = mountModal({ open: true, moldId: 1 })
    expect(w.text()).not.toContain('Bắt đầu bảo dưỡng')
    expect(w.text()).not.toContain('Hoàn tất')
    expect(w.text()).toContain('Đạt')
    expect(w.text()).toContain('Đã xong')
    // Read-only: không còn AppSelect editable trên check sheet đã hoàn tất.
    expect(w.findAll('[data-testid="select-trigger"]').length).toBe(0)
  })

  it('bấm "Đóng" emit close', async () => {
    const w = mountModal({ open: true, moldId: 1 })
    const btn = w.findAll('button').find((b) => b.text() === 'Đóng')
    await btn!.trigger('click')
    expect(w.emitted('close')).toBeTruthy()
  })
})
