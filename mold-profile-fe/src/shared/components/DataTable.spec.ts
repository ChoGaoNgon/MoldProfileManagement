import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import DataTable from './DataTable.vue'
import TablePagination from './TablePagination.vue'

describe('DataTable', () => {
  it('renders rows and forwards page changes from TablePagination', async () => {
    const w = mount(DataTable, {
      props: {
        columns: [{ key: 'code', label: 'Mã' }],
        rows: [{ code: 'K1' }],
        page: 1,
        pageSize: 10,
        total: 25,
      },
    })
    expect(w.text()).toContain('K1')

    await w.findComponent(TablePagination).vm.$emit('update:page', 2)
    expect(w.emitted('update:page')?.[0]).toEqual([2])
  })

  it('shows an empty state when there are no rows', () => {
    const w = mount(DataTable, {
      props: { columns: [{ key: 'code', label: 'Mã' }], rows: [] },
    })
    expect(w.text()).toContain('Không có dữ liệu.')
  })

  it('omits pagination when total/page/pageSize are not provided', () => {
    const w = mount(DataTable, {
      props: { columns: [{ key: 'code', label: 'Mã' }], rows: [{ code: 'K1' }] },
    })
    expect(w.findComponent(TablePagination).exists()).toBe(false)
  })
})
