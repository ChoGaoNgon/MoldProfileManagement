import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import MilestoneTimeline from './MilestoneTimeline.vue'
import type { Milestone } from '@/entities/milestone'
const ms: Milestone[] = [
  { id:1, code:'T0', label:null, seq:0, planDate:'2026-10-21', actualDate:'2026-10-23', trialId:1, late:true },
  { id:2, code:'T1', label:null, seq:1, planDate:'2026-11-21', actualDate:null, trialId:null, late:false },
]
describe('MilestoneTimeline', () => {
  it('render code + ngày KH/TT + mốc trễ đỏ', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: ms } })
    const text = w.text()
    expect(text).toContain('T0')
    expect(text).toContain('21-10') // plan dd-mm
    expect(text).toContain('23-10') // actual dd-mm
    // mốc T0 late → có màu đỏ #c0392b trong markup
    expect(w.html()).toContain('#c0392b')
  })
  it('mốc chưa có actual → không hiện dòng Thực tế', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [ms[1]!] } })
    expect(w.text()).not.toContain('TT')
  })
  it('rỗng → gợi ý', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [] } })
    expect(w.text()).toContain('Chưa có kế hoạch mốc')
  })
})
