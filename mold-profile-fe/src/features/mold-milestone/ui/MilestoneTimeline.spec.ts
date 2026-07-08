import { describe, it, expect } from 'vitest'
import { mount, type VueWrapper } from '@vue/test-utils'
import MilestoneTimeline from './MilestoneTimeline.vue'
import type { Milestone } from '@/entities/milestone'

const ms: Milestone[] = [
  // đã ghi nhận actualDate (dù trễ) → đúng tiến độ, xanh lá.
  { id: 1, code: 'T0', label: null, seq: 0, planDate: '2026-06-01', actualDate: '2026-06-05', trialId: 1, late: false },
  // chưa ghi nhận + plan quá hạn → chậm, đỏ.
  { id: 2, code: 'T1', label: null, seq: 1, planDate: '2026-01-01', actualDate: null, trialId: null, late: true },
  // mốc tương lai, chưa ghi nhận, chưa quá hạn → kế hoạch (bg-brand-500 mặc định).
  { id: 3, code: 'T2', label: null, seq: 2, planDate: '2099-01-01', actualDate: null, trialId: null, late: false },
]

// Legend luôn hiện cả 3 màu tham chiếu → chỉ đọc markup CỦA 1 MỐC (không phải toàn component)
// để không bị nhiễu bởi legend khi assert 1 mốc chỉ mang đúng 1 màu.
function itemHtml(w: VueWrapper): string {
  return w.get('.flex.flex-col.items-center.px-3').html()
}

describe('MilestoneTimeline', () => {
  it('render code + ngày KH/TT', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: ms } })
    const text = w.text()
    expect(text).toContain('T0')
    expect(text).toContain('01-06') // plan dd-mm
    expect(text).toContain('05-06') // actual dd-mm
  })

  it('mốc có actualDate (dù trễ) → đúng tiến độ, màu xanh lá #27ae60', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [ms[0]!] } })
    const html = itemHtml(w)
    expect(html).toContain('#27ae60')
    expect(html).not.toContain('#c0392b')
  })

  it('mốc late:true (chưa actual) → chậm, màu đỏ #c0392b', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [ms[1]!] } })
    const html = itemHtml(w)
    expect(html).toContain('#c0392b')
    expect(html).not.toContain('#27ae60')
  })

  it('mốc tương lai (late:false, chưa actual) → kế hoạch, không dùng 2 màu trên (bg-brand-500)', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [ms[2]!] } })
    const html = itemHtml(w)
    expect(html).not.toContain('#27ae60')
    expect(html).not.toContain('#c0392b')
    expect(html).toContain('bg-brand-500')
  })

  it('mốc chưa có actual → không hiện dòng Thực tế', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [ms[2]!] } })
    expect(w.text()).not.toContain('TT')
  })

  it('rỗng → gợi ý', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: [] } })
    expect(w.text()).toContain('Chưa có kế hoạch mốc')
  })

  it('hiện legend giải thích 3 màu', () => {
    const w = mount(MilestoneTimeline, { props: { milestones: ms } })
    const text = w.text()
    expect(text).toContain('Đúng tiến độ')
    expect(text).toContain('Chậm')
    expect(text).toContain('Kế hoạch')
  })
})
