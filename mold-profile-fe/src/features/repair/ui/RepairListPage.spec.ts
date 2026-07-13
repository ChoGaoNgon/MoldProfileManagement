import { describe, it, expect, beforeEach, vi } from 'vitest'
import { computed, ref } from 'vue'
import { mount } from '@vue/test-utils'
import type { Repair, RepairDetail } from '@/entities/repair'

// `vi.mock` factory không đọc được biến ngoài trực tiếp (hoisting) — dùng `vi.hoisted`
// để có 1 state + spy điều khiển được giữa các test (mirror MaintenanceListPage.spec.ts).
const { mockState, useRepairsSpy, repairState, createMock, updateMock, startMock, completeMock, routeQuery } =
  vi.hoisted(() => ({
    mockState: {
      repairs: [] as Repair[],
      total: 0,
      isLoading: false,
    },
    useRepairsSpy: vi.fn(),
    repairState: { value: null as RepairDetail | null },
    createMock: vi.fn(),
    updateMock: vi.fn(),
    startMock: vi.fn(),
    completeMock: vi.fn(),
    // route.query mutable giữa các test (đọc `?status=` từ drill-down Dashboard NG #60).
    routeQuery: { value: {} as Record<string, string> },
  }))

// Chỉ mock `useRoute` (đọc query khởi tạo filter) — `useRepairs`/`useRepair` KHÔNG dùng router nên
// không cần mock `useRouter` (khác pattern MoldListPage.spec.ts vốn còn ghi `router.replace`).
vi.mock('vue-router', async () => {
  const actual = await vi.importActual<typeof import('vue-router')>('vue-router')
  return {
    ...actual,
    useRoute: () => ({ query: routeQuery.value }),
  }
})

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

// useRepair chứa 4 mutation (create/update/start/complete) dùng useMutation/useQueryClient (vue-query)
// — không có QueryClient provider trong test này nên mock toàn bộ, tương tự useMoldShots ở
// MoldListPage.spec.ts.
vi.mock('../model/useRepair', () => ({
  useRepair: () => ({
    detail: computed(() => repairState.value),
    isLoading: ref(false),
    createRepair: createMock,
    isCreating: ref(false),
    updateRepair: updateMock,
    isUpdating: ref(false),
    startRepair: startMock,
    isStarting: ref(false),
    completeRepair: completeMock,
    isCompleting: ref(false),
  }),
}))

// RepairFormModal/RepairDetailModal thật gọi thêm composable vue-query khác (useDefectTypes,
// useMoldOptions) hoặc cần ModalShell teleport — stub nhẹ, spec này chỉ quan tâm luồng wiring
// (mở đúng modal, gọi đúng mutation, đóng modal + toast), KHÔNG lặp lại test nội bộ 2 modal (đã có
// RepairFormModal.spec.ts/RepairDetailModal.spec.ts riêng).
vi.mock('./RepairFormModal.vue', () => ({
  default: {
    name: 'RepairFormModal',
    props: ['open', 'repair', 'moldId', 'moldCode', 'submitting'],
    emits: ['close', 'create', 'update'],
    template: '<div class="form-modal-stub" />',
  },
}))
vi.mock('./RepairDetailModal.vue', () => ({
  default: {
    name: 'RepairDetailModal',
    props: ['open', 'repair', 'isStarting', 'isCompleting'],
    emits: ['close', 'edit', 'start', 'complete'],
    template: '<div class="detail-modal-stub" />',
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

const OPEN_DETAIL: RepairDetail = {
  ...OPEN_REPAIR,
  cause: 'Va đập',
  solution: 'Hàn lại vỏ',
  plan: 'Kiểm tra định kỳ',
  trialResult: null,
  files: [],
}

describe('RepairListPage', () => {
  const toastAdd = vi.fn()

  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: toastAdd }))
    mockState.repairs = [OPEN_REPAIR, DONE_REPAIR]
    mockState.total = 2
    mockState.isLoading = false
    repairState.value = null
    routeQuery.value = {}
    useRepairsSpy.mockClear()
    toastAdd.mockClear()
    createMock.mockReset().mockResolvedValue({ repairId: 99 })
    updateMock.mockReset().mockResolvedValue(undefined)
    startMock.mockReset().mockResolvedValue(undefined)
    completeMock.mockReset().mockResolvedValue(undefined)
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

  it('bấm "Ghi nhận lỗi" emit create + mở RepairFormModal (chế độ tạo)', async () => {
    const w = mount(RepairListPage)
    expect(w.findComponent({ name: 'RepairFormModal' }).exists()).toBe(false)

    const btn = w.findAll('button').find((b) => b.text().includes('Ghi nhận lỗi'))
    expect(btn).toBeTruthy()
    await btn!.trigger('click')
    expect(w.emitted('create')).toBeTruthy()

    const modal = w.findComponent({ name: 'RepairFormModal' })
    expect(modal.exists()).toBe(true)
    expect(modal.props('open')).toBe(true)
    expect(modal.props('repair')).toBeUndefined()
  })

  it('click dòng emit select với đúng repair + mở RepairDetailModal', async () => {
    const w = mount(RepairListPage)
    // Row-click phát ra từ cả nhánh desktop (<tr>) lẫn mobile (data-testid="row-card") —
    // dùng card mobile vì luôn dễ chọn qua data-testid, không phụ thuộc cấu trúc <table>.
    const cards = w.findAll('[data-testid="row-card"]')
    expect(cards.length).toBe(2)
    await cards[0]!.trigger('click')

    const emitted = w.emitted('select')
    expect(emitted).toBeTruthy()
    expect((emitted![0]![0] as Repair).repairId).toBe(1)

    const modal = w.findComponent({ name: 'RepairDetailModal' })
    expect(modal.exists()).toBe(true)
    expect(modal.props('open')).toBe(true)
  })

  it('submit RepairFormModal (tạo) → gọi createRepair + đóng modal + toast', async () => {
    const w = mount(RepairListPage)
    const btn = w.findAll('button').find((b) => b.text().includes('Ghi nhận lỗi'))
    await btn!.trigger('click')

    const fd = new FormData()
    fd.append('issue', 'Lỗi mới')
    const modal = w.findComponent({ name: 'RepairFormModal' })
    await modal.vm.$emit('create', { moldId: 10, form: fd })
    await w.vm.$nextTick()

    expect(createMock).toHaveBeenCalledWith(10, fd)
    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Đã ghi nhận lỗi khuôn' }))
    expect(w.findComponent({ name: 'RepairFormModal' }).exists()).toBe(false)
  })

  it('submit RepairFormModal thất bại → toast lỗi, KHÔNG đóng modal', async () => {
    createMock.mockRejectedValue(new Error('network'))
    const w = mount(RepairListPage)
    const btn = w.findAll('button').find((b) => b.text().includes('Ghi nhận lỗi'))
    await btn!.trigger('click')

    const modal = w.findComponent({ name: 'RepairFormModal' })
    await modal.vm.$emit('create', { moldId: 10, form: new FormData() })
    await w.vm.$nextTick()

    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Ghi nhận lỗi thất bại' }))
    expect(w.findComponent({ name: 'RepairFormModal' }).exists()).toBe(true)
  })

  it('bấm "Sửa phiếu" từ RepairDetailModal → chuyển RepairFormModal sang chế độ sửa', async () => {
    repairState.value = OPEN_DETAIL
    const w = mount(RepairListPage)
    const cards = w.findAll('[data-testid="row-card"]')
    await cards[0]!.trigger('click')

    const detailModal = w.findComponent({ name: 'RepairDetailModal' })
    await detailModal.vm.$emit('edit', OPEN_DETAIL)
    await w.vm.$nextTick()

    expect(w.findComponent({ name: 'RepairDetailModal' }).exists()).toBe(false)
    const formModal = w.findComponent({ name: 'RepairFormModal' })
    expect(formModal.exists()).toBe(true)
    expect((formModal.props('repair') as RepairDetail).repairId).toBe(1)
  })

  it('submit RepairFormModal (sửa) → gọi updateRepair + đóng modal + toast', async () => {
    repairState.value = OPEN_DETAIL
    const w = mount(RepairListPage)
    await w.findAll('[data-testid="row-card"]')[0]!.trigger('click')
    await w.findComponent({ name: 'RepairDetailModal' }).vm.$emit('edit', OPEN_DETAIL)
    await w.vm.$nextTick()

    const body = { defectCategoryId: 1, issue: 'Sửa lại', cause: '', solution: '', plan: '', canRun: true }
    await w.findComponent({ name: 'RepairFormModal' }).vm.$emit('update', body)
    await w.vm.$nextTick()

    expect(updateMock).toHaveBeenCalledWith(body)
    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Đã cập nhật phiếu sửa chữa' }))
    expect(w.findComponent({ name: 'RepairFormModal' }).exists()).toBe(false)
  })

  it('emit start từ RepairDetailModal → gọi startRepair + toast', async () => {
    repairState.value = OPEN_DETAIL
    const w = mount(RepairListPage)
    await w.findAll('[data-testid="row-card"]')[0]!.trigger('click')

    await w.findComponent({ name: 'RepairDetailModal' }).vm.$emit('start')
    await w.vm.$nextTick()

    expect(startMock).toHaveBeenCalled()
    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Đã bắt đầu sửa chữa' }))
  })

  it('emit complete từ RepairDetailModal → gọi completeRepair + đóng modal + toast', async () => {
    repairState.value = OPEN_DETAIL
    const w = mount(RepairListPage)
    await w.findAll('[data-testid="row-card"]')[0]!.trigger('click')

    const body = { endDate: '2026-07-11', trialResult: 'Chạy thử OK' }
    await w.findComponent({ name: 'RepairDetailModal' }).vm.$emit('complete', body)
    await w.vm.$nextTick()

    expect(completeMock).toHaveBeenCalledWith(body)
    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Đã hoàn tất sửa chữa' }))
    expect(w.findComponent({ name: 'RepairDetailModal' }).exists()).toBe(false)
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

  // --- Drill-down từ Dashboard NG (#60): đọc ?status= khi mount ---

  it('mount voi ?status=open -> filter trang thai khoi tao la open', () => {
    routeQuery.value = { status: 'open' }
    mount(RepairListPage)

    expect(useRepairsSpy).toHaveBeenCalledTimes(1)
    const filters = useRepairsSpy.mock.calls[0]![0] as { status: { value: string } }
    expect(filters.status.value).toBe('open')
  })

  it('mount voi ?status= gia tri la (ngoai whitelist) -> filter = tat ca', () => {
    routeQuery.value = { status: 'xxx' }
    mount(RepairListPage)

    const filters = useRepairsSpy.mock.calls[0]![0] as { status: { value: string } }
    expect(filters.status.value).toBe('')
  })

  it('mount khong co ?status= -> filter = tat ca (mac dinh nhu truoc)', () => {
    mount(RepairListPage)

    const filters = useRepairsSpy.mock.calls[0]![0] as { status: { value: string } }
    expect(filters.status.value).toBe('')
  })
})
