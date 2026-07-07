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

  it('mobile: render 1 thẻ / row với cặp nhãn–giá trị, ẩn cột "no"', () => {
    const w = mount(DataTable, {
      props: {
        columns: [{ key: 'no', label: 'No' }, { key: 'code', label: 'Mã' }],
        rows: [{ code: 'K1' }, { code: 'K2' }],
      },
    })
    const cards = w.findAll('[data-testid="row-card"]')
    expect(cards.length).toBe(2)
    expect(cards[0].text()).toContain('Mã') // nhãn cột
    expect(cards[0].text()).toContain('K1') // giá trị
    expect(cards[0].text()).not.toContain('No') // cột 'no' ẩn trên card
  })

  it('desktop branch (table) vẫn còn trong DOM', () => {
    const w = mount(DataTable, {
      props: { columns: [{ key: 'code', label: 'Mã' }], rows: [{ code: 'K1' }] },
    })
    expect(w.find('table').exists()).toBe(true)
  })

  it('card tái dùng slot cell-* (không phải giá trị thô)', () => {
    const w = mount(DataTable, {
      props: { columns: [{ key: 'code', label: 'Mã' }], rows: [{ code: 'K1' }] },
      slots: { 'cell-code': '<b class="slotted">SLOT</b>' },
    })
    expect(w.find('[data-testid="row-card"] .slotted').exists()).toBe(true)
  })
})
