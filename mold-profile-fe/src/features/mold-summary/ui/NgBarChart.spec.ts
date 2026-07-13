import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import NgBarChart from './NgBarChart.vue'

describe('NgBarChart', () => {
  it('rỗng → "Chưa có dữ liệu", không render BarChart', () => {
    const w = mount(NgBarChart, { props: { title: 'Tiêu đề', sub: 'Sub', items: [] } })
    expect(w.text()).toContain('Chưa có dữ liệu')
    expect(w.find('[data-testid="bar-fill"]').exists()).toBe(false)
  })

  it('có item → render BarChart (cột đứng, có bar-fill)', () => {
    const w = mount(NgBarChart, {
      props: {
        title: 'Danh mục 10 lỗi hay xảy ra',
        sub: 'Top 10 NG by category',
        items: [
          { label: 'Kẹt SP', value: 8 },
          { label: 'Bavia', value: 4 },
        ],
      },
    })
    expect(w.text()).toContain('Danh mục 10 lỗi hay xảy ra')
    expect(w.text()).toContain('Top 10 NG by category')
    const fills = w.findAll('[data-testid="bar-fill"]')
    expect(fills).toHaveLength(2)
    expect(w.text()).not.toContain('Chưa có dữ liệu')
  })
})
