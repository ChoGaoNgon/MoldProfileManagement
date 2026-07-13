import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

// route.query mutable giữa các test (đọc ?delayed=1); router.replace spy để assert ghi query.
const { routeQuery, routerReplace } = vi.hoisted(() => ({
  routeQuery: { value: {} as Record<string, string> },
  routerReplace: vi.fn(),
}))

vi.mock('vue-router', async () => {
  const actual = await vi.importActual<typeof import('vue-router')>('vue-router')
  return {
    ...actual,
    useRoute: () => ({ query: routeQuery.value }),
    useRouter: () => ({ replace: routerReplace }),
  }
})

vi.mock('@/features/mold-list', () => ({
  useMoldList: () => ({
    molds: { value: [] },
    page: { value: { total: 0, pageNum: 1, pageSize: 10, pages: 0 } },
    isLoading: { value: false },
    isFetching: { value: false },
  }),
  MOLD_PAGE_SIZE: 10,
  // props: ['page', 'stage'] để test đọc lại giá trị truyền xuống bảng + emit record-shot thủ công.
  MoldListTable: {
    name: 'MoldListTable',
    props: ['page', 'stage'],
    emits: ['record-shot', 'record-repair', 'row-click', 'update:page'],
    template: '<div>{{ page }}</div>',
  },
  exportMolds: vi.fn(),
  fetchMoldDetail: vi.fn(),
}))

// MoldFormModal dùng `useToast()` (auto-import Nuxt UI) — không có plugin auto-import trong
// vitest.config.ts (chỉ nạp @vitejs/plugin-vue) nên import thật sẽ ReferenceError khi mount.
// Mock nhẹ để test page không phụ thuộc hạ tầng UI của modal.
vi.mock('@/features/mold-form', () => ({
  MoldFormModal: { name: 'MoldFormModal', template: '<div />' },
  mapMoldToForm: vi.fn(),
}))

// useMoldShots dùng useMutation/useQueryClient (vue-query) — không có QueryClient provider trong
// test này (mirror cách mold-list/mold-form được mock ở trên) nên mock nhẹ, tránh lỗi thiếu context.
const recordShotMock = vi.fn()
vi.mock('@/features/mold-shots', () => ({
  useMoldShots: () => ({
    record: recordShotMock,
    isRecording: { value: false },
  }),
  ShotRecordModal: {
    name: 'ShotRecordModal',
    props: ['open', 'moldId', 'submitting'],
    emits: ['close', 'submit'],
    template: '<div class="shot-modal-stub" />',
  },
}))

// useRepair cũng dùng useMutation/useQueryClient — mock nhẹ tương tự useMoldShots. Trang này chỉ
// cần mutation tạo phiếu (sửa/bắt đầu/hoàn tất thao tác từ RepairListPage riêng).
const createRepairMock = vi.fn()
vi.mock('@/features/repair', () => ({
  useRepair: () => ({
    createRepair: createRepairMock,
    isCreating: { value: false },
  }),
  RepairFormModal: {
    name: 'RepairFormModal',
    props: ['open', 'moldId', 'moldCode', 'submitting'],
    emits: ['close', 'create'],
    template: '<div class="repair-modal-stub" />',
  },
}))

import MoldListPage from './MoldListPage.vue'

describe('MoldListPage', () => {
  const toastAdd = vi.fn()
  // MoldListPage tự gọi `useToast()` (auto-import Nuxt UI, không có trong vitest) — stub global
  // để mount không ReferenceError.
  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: toastAdd }))
    routeQuery.value = {}
    routerReplace.mockClear()
    toastAdd.mockClear()
    createRepairMock.mockReset().mockResolvedValue({ repairId: 1 })
    recordShotMock.mockClear()
    recordShotMock.mockResolvedValue({
      moldId: 1,
      totalShots: 1000,
      shotsAfterMaint: 1000,
      maintShotThreshold: 100000,
      dueByShot: false,
    })
  })

  it('render tiêu đề + badge giai đoạn + nút Thêm mới + Xuất Excel', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()
    const text = w.text()
    expect(text).toContain('Danh mục khuôn MP')
    expect(text).toContain('Đang sản xuất') // badge giai đoạn (stage=production) ở tiêu đề
    expect(text).toContain('Thêm mới')
    expect(text).toContain('Xuất Excel')
  })

  it('đổi từ khóa tìm kiếm reset về trang 1', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('update:page', 3)
    expect(table.props('page')).toBe(3)

    await w.find('input').setValue('abc')
    await flushPromises()

    expect(table.props('page')).toBe(1)
  })

  it('toolbar responsive: flex-wrap + search full-width dưới sm', () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    const html = w.html()
    expect(html).toContain('flex-wrap')
    expect(html).toContain('sm:w-64')
  })

  it('đọc ?delayed=1 → hiện toggle bị chậm', async () => {
    routeQuery.value = { delayed: '1' }
    const w = mount(MoldListPage, { props: { stage: 'develop', title: 'Danh mục khuôn mới' } })
    await flushPromises()
    expect(w.text()).toContain('Chỉ hiện bị chậm')
  })

  it('bật toggle "Chỉ hiện bị chậm" reset về trang 1 + ghi ?delayed=1; tắt → xóa query', async () => {
    const w = mount(MoldListPage, { props: { stage: 'develop', title: 'Danh mục khuôn mới' } })
    await flushPromises()

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('update:page', 3)
    expect(table.props('page')).toBe(3)

    const checkbox = w.find('input[type="checkbox"]')
    await checkbox.setValue(true)
    await flushPromises()

    expect(table.props('page')).toBe(1)
    expect(routerReplace).toHaveBeenLastCalledWith({ query: { delayed: '1' } })

    await checkbox.setValue(false)
    await flushPromises()
    expect(routerReplace).toHaveBeenLastCalledWith({ query: { delayed: undefined } })
  })

  it('truyền stage xuống MoldListTable để gate nút "Ghi nhận shot"', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()
    const table = w.findComponent({ name: 'MoldListTable' })
    expect(table.props('stage')).toBe('production')
  })

  it('emit record-shot từ bảng → mở ShotRecordModal đúng moldId', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()
    expect(w.find('.shot-modal-stub').exists()).toBe(false)

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('record-shot', 42)
    await flushPromises()

    const modal = w.findComponent({ name: 'ShotRecordModal' })
    expect(modal.exists()).toBe(true)
    expect(modal.props('open')).toBe(true)
    expect(modal.props('moldId')).toBe(42)
  })

  it('submit ShotRecordModal → gọi useMoldShots().record + toast "Đã ghi nhận shot"; đóng modal', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('record-shot', 7)
    await flushPromises()

    const modal = w.findComponent({ name: 'ShotRecordModal' })
    await modal.vm.$emit('submit', { shotDate: '2026-07-11', shots: 500, note: undefined })
    await flushPromises()

    expect(recordShotMock).toHaveBeenCalledWith({ shotDate: '2026-07-11', shots: 500, note: undefined })
    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Đã ghi nhận shot' }))
    expect(w.findComponent({ name: 'ShotRecordModal' }).exists()).toBe(false)
  })

  it('kết quả ghi nhận dueByShot=true → toast phụ "Khuôn đã đến hạn bảo dưỡng"', async () => {
    recordShotMock.mockResolvedValue({
      moldId: 7,
      totalShots: 100500,
      shotsAfterMaint: 100500,
      maintShotThreshold: 100000,
      dueByShot: true,
    })
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('record-shot', 7)
    await flushPromises()

    const modal = w.findComponent({ name: 'ShotRecordModal' })
    await modal.vm.$emit('submit', { shotDate: '2026-07-11', shots: 500, note: undefined })
    await flushPromises()

    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Đã ghi nhận shot' }))
    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Khuôn đã đến hạn bảo dưỡng' }))
  })

  it('record thất bại → toast lỗi, KHÔNG đóng modal', async () => {
    recordShotMock.mockRejectedValue(new Error('network'))
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('record-shot', 7)
    await flushPromises()

    const modal = w.findComponent({ name: 'ShotRecordModal' })
    await modal.vm.$emit('submit', { shotDate: '2026-07-11', shots: 500, note: undefined })
    await flushPromises()

    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Ghi nhận shot thất bại' }))
    expect(w.findComponent({ name: 'ShotRecordModal' }).exists()).toBe(true)
  })

  it('emit record-repair từ bảng → mở RepairFormModal đúng moldId + moldCode', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()
    expect(w.find('.repair-modal-stub').exists()).toBe(false)

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('record-repair', 42, 'KH-MP-042')
    await flushPromises()

    const modal = w.findComponent({ name: 'RepairFormModal' })
    expect(modal.exists()).toBe(true)
    expect(modal.props('open')).toBe(true)
    expect(modal.props('moldId')).toBe(42)
    expect(modal.props('moldCode')).toBe('KH-MP-042')
  })

  it('submit RepairFormModal → gọi useRepair().createRepair + toast "Đã ghi nhận lỗi khuôn"; đóng modal', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('record-repair', 7, 'KH-MP-007')
    await flushPromises()

    const fd = new FormData()
    fd.append('issue', 'Nứt vỏ')
    const modal = w.findComponent({ name: 'RepairFormModal' })
    await modal.vm.$emit('create', { moldId: 7, form: fd })
    await flushPromises()

    expect(createRepairMock).toHaveBeenCalledWith(7, fd)
    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Đã ghi nhận lỗi khuôn' }))
    expect(w.findComponent({ name: 'RepairFormModal' }).exists()).toBe(false)
  })

  it('ghi nhận lỗi thất bại → toast lỗi, KHÔNG đóng modal', async () => {
    createRepairMock.mockRejectedValue(new Error('network'))
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()

    const table = w.findComponent({ name: 'MoldListTable' })
    await table.vm.$emit('record-repair', 7, 'KH-MP-007')
    await flushPromises()

    const modal = w.findComponent({ name: 'RepairFormModal' })
    await modal.vm.$emit('create', { moldId: 7, form: new FormData() })
    await flushPromises()

    expect(toastAdd).toHaveBeenCalledWith(expect.objectContaining({ title: 'Ghi nhận lỗi thất bại' }))
    expect(w.findComponent({ name: 'RepairFormModal' }).exists()).toBe(true)
  })
})
