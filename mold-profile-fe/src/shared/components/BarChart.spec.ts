import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import BarChart from './BarChart.vue'

describe('BarChart', () => {
  it('chuẩn hoá height theo max (cột lớn nhất = 100%)', () => {
    const w = mount(BarChart, { props: { data: [
      { label: 'A', value: 5 }, { label: 'B', value: 10 }, { label: 'C', value: 0 },
    ] } })
    const bars = w.findAll('[data-testid="bar-fill"]')
    expect(bars).toHaveLength(3)
    expect(bars[1]!.attributes('style')).toContain('100%') // max
    expect(bars[0]!.attributes('style')).toContain('50%')
  })
  it('max=0 không chia 0 (mọi cột 0%)', () => {
    const w = mount(BarChart, { props: { data: [{ label: 'A', value: 0 }] } })
    expect(w.get('[data-testid="bar-fill"]').attributes('style')).toContain('0%')
  })
})
