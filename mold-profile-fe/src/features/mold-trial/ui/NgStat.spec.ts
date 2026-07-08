import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import NgStat from './NgStat.vue'
describe('NgStat', () => {
  it('render tổng/đã đóng/chờ xử lý', () => {
    const w = mount(NgStat, { props: { total: 50, done: 25 } })
    const t = w.text()
    expect(t).toContain('50'); expect(t).toContain('25')
    expect(t).toContain('Vấn đề'); expect(t).toContain('Đã đóng'); expect(t).toContain('Chờ xử lý')
  })
  it('pending = total - done', () => {
    const w = mount(NgStat, { props: { total: 8, done: 3 } })
    expect(w.text()).toContain('5') // pending
  })
})
