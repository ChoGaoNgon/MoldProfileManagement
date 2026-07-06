import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import BarChart from './BarChart.vue'

describe('BarChart', () => {
  it('cột đứng chuẩn hoá height theo max + số trên đỉnh', () => {
    const w = mount(BarChart, { props: { data: [
      { label: 'A', value: 5 }, { label: 'B', value: 10 }, { label: 'C', value: 0 },
    ] } })
    const fills = w.findAll('[data-testid="bar-fill"]')
    expect(fills).toHaveLength(3)
    expect(fills[1]!.attributes('style')).toContain('height: 100%')
    expect(fills[0]!.attributes('style')).toContain('height: 50%')
    // số trên đỉnh hiển thị giá trị
    expect(w.text()).toContain('10')
    expect(w.text()).toContain('5')
  })
  it('max=0 không chia 0', () => {
    const w = mount(BarChart, { props: { data: [{ label: 'A', value: 0 }] } })
    expect(w.get('[data-testid="bar-fill"]').attributes('style')).toContain('height: 0%')
  })
})
