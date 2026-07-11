import { describe, it, expect, beforeEach, vi } from 'vitest'
import { computed } from 'vue'
import { mount } from '@vue/test-utils'
import type { Repair } from '@/entities/repair'

// `vi.mock` factory không đọc được biến ngoài trực tiếp (hoisting) — dùng `vi.hoisted`
// để có 1 state + spy điều khiển được giữa các test (mirror MaintenanceListPage.spec.ts).
const { mockState, useRepairsSpy } = vi.hoisted(() => ({
  mockState: {
    repairs: [] as Repair[],
    total: 0,
    isLoading: false,
  },
  useRepairsSpy: vi.fn(),
}))

// Mock trả `computed()` thật (không phải plain `{ value }`) — RepairListPage đọc repairs/page
// thẳng trong template, cần Vue auto-unwrap ref thật thì mới lấy đúng giá trị. `useRepairsSpy`
// ghi lại đúng object filters (chứa ref thật) được truyền vào để test có thể đổi filter qua UI
// rồi assert ref đó đã cập nhật — tương đương "đổi filter gọi lại query" (TanStack Query refetch
// theo queryKey reactive, không cần re-mock lại kết quả).
vi.mock('../model/useRepairs', () => ({
  REPAIR_PAGE_SIZE: 10,
  useRepairs: (filters: { status: { value: string }; keyword: { value: string }; page: { value: number } }) => {
    useRepairsSpy(filters)
    return {
      repairs: computed(() => mockState.repairs),
      page: computed(() => ({ total: mockState.total, pageNum: 1, pageSize: 10, pages: 1 })),
      isLoading: computed(() => mockState.isLoading),
      isFetching: computed(() => false),
      isError: computed(() => false),
      refetch: vi.fn(),
    }
  },
}))

import RepairListPage from './RepairListPage.vue'

const OPEN_REPAIR: Repair = {
  repairId: 1,
  moldId: 10,
  moldCode: 'K-001',
  moldName: 'Khuôn A',
  defectCategoryId: 1,
  defectCategoryLabel: 'Nứt vỏ',
  issue: 'Nứt vỏ khuôn phía sau',
  canRun: true,
  status: 'open',
  reportedDate: '2026-07-01',
  startDate: null,
  endDate: null,
  fileCount: 2,
}

const DONE_REPAIR: Repair = {
  repairId: 2,
  moldId: 11,
  moldCode: 'K-002',
  moldName: 'Khuôn B',
  defectCategoryId: 2,
  defectCategoryLabel: 'Mòn ty',
  issue: 'Mòn ty đẩy',
  canRun: false,
  status: 'done',
  reportedDate: '2026-06-01',
  startDate: '2026-06-02',
  endDate: '2026-06-10',
  fileCount: 0,
}

describe('RepairListPage', () => {
  beforeEach(() => {
    mockState.repairs = [OPEN_REPAIR, DONE_REPAIR]
    mockState.total = 2
    mockState.isLoading = false
    useRepairsSpy.mockClear()
  })

  it('render mã khuôn + nội dung lỗi + nhãn trạng thái các dòng', () => {
    const w = mount(RepairListPage)
    const text = w.text()
    expect(text).toContain('K-001')
    expect(text).toContain('K-002')
    expect(text).toContain('Nứt vỏ khuôn phía sau')
    expect(text).toContain('Mở')
    expect(text).toContain('Hoàn thành')
  })

  it('canRun hiện nhãn "Chạy được" / "Không chạy được" (icon + nhãn, không chỉ màu)', () => {
    const w = mount(RepairListPage)
    expect(w.text()).toContain('Chạy được')
    expect(w.text()).toContain('Không chạy được')
  })

  it('bấm "Ghi nhận lỗi" emit create — Task 6 sẽ mở RepairFormModal, task này chỉ emit', async () => {
    const w = mount(RepairListPage)
    const btn = w.findAll('button').find((b) => b.text().includes('Ghi nhận lỗi'))
    expect(btn).toBeTruthy()
    await btn!.trigger('click')
    expect(w.emitted('create')).toBeTruthy()
  })

  it('click dòng emit select với đúng repair — Task 6 sẽ mở DetailModal', async () => {
    const w = mount(RepairListPage)
    // Row-click phát ra từ cả nhánh desktop (<tr>) lẫn mobile (data-testid="row-card") —
    // dùng card mobile vì luôn dễ chọn qua data-testid, không phụ thuộc cấu trúc <table>.
    const cards = w.findAll('[data-testid="row-card"]')
    expect(cards.length).toBe(2)
    await cards[0]!.trigger('click')

    const emitted = w.emitted('select')
    expect(emitted).toBeTruthy()
    expect((emitted![0]![0] as Repair).repairId).toBe(1)
  })

  it('gõ từ khóa tìm kiếm cập nhật ref keyword truyền cho useRepairs', async () => {
    const w = mount(RepairListPage)
    expect(useRepairsSpy).toHaveBeenCalledTimes(1)
    const filters = useRepairsSpy.mock.calls[0]![0] as { keyword: { value: string } }

    const input = w.find('input[placeholder="Tìm mã / tên khuôn…"]')
    await input.setValue('K-001')
    expect(filters.keyword.value).toBe('K-001')
  })

  it('đổi dropdown trạng thái cập nhật ref status truyền cho useRepairs (đổi filter → query key đổi theo)', async () => {
    const w = mount(RepairListPage)
    const filters = useRepairsSpy.mock.calls[0]![0] as { status: { value: string } }
    expect(filters.status.value).toBe('')

    await w.find('[data-testid="select-trigger"]').trigger('click')
    const options = w.findAll('[data-testid="select-option"]')
    expect(options.length).toBe(4) // Tất cả + 3 trạng thái
    await options[1]!.trigger('click') // 'Mở' (open)

    expect(filters.status.value).toBe('open')
  })

  it('danh sách rỗng: không render mã khuôn nào, bảng hiện "Không có dữ liệu."', () => {
    mockState.repairs = []
    mockState.total = 0
    const w = mount(RepairListPage)
    expect(w.text()).not.toContain('K-001')
    expect(w.text()).toContain('Không có dữ liệu.')
  })
})
