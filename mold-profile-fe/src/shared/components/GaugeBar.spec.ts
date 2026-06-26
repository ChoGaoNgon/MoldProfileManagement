import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import GaugeBar from './GaugeBar.vue'

describe('GaugeBar', () => {
  it('computes fill pct and over-limit color', () => {
    const w = mount(GaugeBar, { props: { title: 'Shot', current: 110, limit: 100 } })
    expect(w.text()).toContain('110')
    expect(w.html()).toContain('#ef4444') // over -> red bar
  })

  it('uses the ok color below the warning threshold', () => {
    const w = mount(GaugeBar, { props: { title: 'Shot', current: 50, limit: 100 } })
    expect(w.html()).toContain('#22c55e') // ok -> green bar
  })

  it('uses the near color between warnPct and the limit', () => {
    const w = mount(GaugeBar, { props: { title: 'Shot', current: 90, limit: 100 } })
    expect(w.html()).toContain('#f59e0b') // near -> amber bar
  })
})
