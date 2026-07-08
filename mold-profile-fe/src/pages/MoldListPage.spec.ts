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
  // props: ['page'] để test đọc lại giá trị page hiện tại truyền xuống bảng.
  MoldListTable: { name: 'MoldListTable', props: ['page'], template: '<div>{{ page }}</div>' },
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

import MoldListPage from './MoldListPage.vue'

describe('MoldListPage', () => {
  // MoldListPage tự gọi `useToast()` (auto-import Nuxt UI, không có trong vitest) — stub global
  // để mount không ReferenceError.
  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: vi.fn() }))
    routeQuery.value = {}
    routerReplace.mockClear()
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
})
