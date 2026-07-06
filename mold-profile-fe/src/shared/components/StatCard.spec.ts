import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import StatCard from './StatCard.vue'

describe('StatCard', () => {
  it('render label + value', () => {
    const w = mount(StatCard, { props: { label: 'Tổng số khuôn', value: 248 } })
    expect(w.text()).toContain('Tổng số khuôn')
    expect(w.text()).toContain('248')
  })
  it('render sub (nhãn EN) khi có', () => {
    const w = mount(StatCard, { props: { label: 'Tổng số khuôn', value: 248, sub: 'Total tooling' } })
    expect(w.text()).toContain('Total tooling')
  })
  it('không render sub khi không truyền', () => {
    const w = mount(StatCard, { props: { label: 'X', value: '—' } })
    expect(w.text()).not.toContain('Total tooling')
  })
})
