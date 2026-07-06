import { describe, it, expect, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'

vi.mock('@/features/mold-list', () => ({
  useMoldList: () => ({
    molds: { value: [] },
    page: { value: { total: 0, pageNum: 1, pageSize: 10, pages: 0 } },
    isLoading: { value: false },
    isFetching: { value: false },
  }),
  MOLD_PAGE_SIZE: 10,
  MoldListTable: { name: 'MoldListTable', template: '<div />' },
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
  it('render tiêu đề + nút Thêm mới + Xuất Excel', async () => {
    const w = mount(MoldListPage, { props: { stage: 'production', title: 'Danh mục khuôn MP' } })
    await flushPromises()
    const text = w.text()
    expect(text).toContain('Danh mục khuôn MP')
    expect(text).toContain('Thêm mới')
    expect(text).toContain('Xuất Excel')
  })
})
