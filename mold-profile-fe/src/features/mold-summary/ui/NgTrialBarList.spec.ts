import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import NgTrialBarList from './NgTrialBarList.vue'
import type { NgTrialItem } from '@/entities/mold'
const items: NgTrialItem[] = [{ moldId:1, code:'K_A', name:'A', ngCount:4 }, { moldId:2, code:'K_B', name:'B', ngCount:2 }]
describe('NgTrialBarList', () => {
  it('render mã + số NG + thanh tỉ lệ', () => {
    const w = mount(NgTrialBarList, { props: { items } })
    expect(w.text()).toContain('K_A'); expect(w.text()).toContain('4')
    const fills = w.findAll('[data-testid="bar-fill"]')
    expect(fills).toHaveLength(2)
    expect(fills[0]!.attributes('style')).toContain('width: 100%')
    expect(fills[1]!.attributes('style')).toContain('width: 50%')
  })
  it('rỗng → Chưa có dữ liệu', () => { const w = mount(NgTrialBarList, { props: { items: [] } }); expect(w.text()).toContain('Chưa có dữ liệu') })
})
