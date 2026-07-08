import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('./TrialFileThumb.vue', () => ({ default: { name: 'TrialFileThumb', props: ['file'], template: '<div class="thumb-stub" />' } }))
vi.mock('./ConditionTable.vue', () => ({
  default: {
    name: 'ConditionTable',
    props: ['conditions', 'mode'],
    emits: ['toggle-resolved'],
    template: '<div class="condition-table-stub" :data-mode="mode" @click="$emit(\'toggle-resolved\', { conditionId: 1, resolved: true, resolvedAt: \'2026-08-01\' })" />',
  },
}))
import TrialTimeline from './TrialTimeline.vue'
import type { MoldTrial } from '@/entities/trial'
const trials: MoldTrial[] = [
  { id:1, seq:1, type:'trial', result:'NG', trialNo:1, defects:'Ba via\nThiếu nhựa', eventDate:'2026-08-01', createdBy:'e1', files:[{fileId:1,originalName:'a.png',contentType:'image/png',isImage:true}] },
]
const trialsWithConditions: MoldTrial[] = [
  { ...trials[0]!, conditions: [{ id:1, seq:1, category:'Ba via', description:null, errorCode:null, cause:null, resolved:false, resolvedAt:null, files:[] }] },
]
const trialsWithProgress: MoldTrial[] = [
  {
    ...trials[0]!,
    conditions: [
      { id:1, seq:1, category:'Ba via', description:null, errorCode:null, cause:null, resolved:true, resolvedAt:'2026-08-02', files:[] },
      { id:2, seq:2, category:'Thiếu nhựa', description:null, errorCode:null, cause:null, resolved:false, resolvedAt:null, files:[] },
      { id:3, seq:3, category:'Xước bề mặt', description:null, errorCode:null, cause:null, resolved:false, resolvedAt:null, files:[] },
    ],
  },
]
describe('TrialTimeline', () => {
  it('render T{n} + badge NG + defects + thumb', () => {
    const w = mount(TrialTimeline, { props: { trials, loading: false } })
    const text = w.text()
    expect(text).toContain('T1')
    expect(text).toContain('Ba via')
    expect(w.find('.thumb-stub').exists()).toBe(true)
  })
  it('rỗng', () => {
    const w = mount(TrialTimeline, { props: { trials: [], loading: false } })
    expect(w.text()).toContain('Chưa có ghi nhận')
  })
  it('trial có conditions → hiện ConditionTable', () => {
    const w = mount(TrialTimeline, { props: { trials: trialsWithConditions, loading: false } })
    expect(w.find('.condition-table-stub').exists()).toBe(true)
  })
  it('trial không có conditions → không hiện ConditionTable', () => {
    const w = mount(TrialTimeline, { props: { trials, loading: false } })
    expect(w.find('.condition-table-stub').exists()).toBe(false)
  })
  it('trial result=NG có conditions → ConditionTable mode="ng"', () => {
    const w = mount(TrialTimeline, { props: { trials: trialsWithConditions, loading: false } })
    expect(w.find('.condition-table-stub').attributes('data-mode')).toBe('ng')
  })
  it('trial result=OK có conditions → ConditionTable mode="basic" (không cột "Tình hình giải quyết")', () => {
    const okTrialWithConditions: MoldTrial[] = [
      { ...trials[0]!, result: 'OK', conditions: trialsWithConditions[0]!.conditions },
    ]
    const w = mount(TrialTimeline, { props: { trials: okTrialWithConditions, loading: false } })
    expect(w.find('.condition-table-stub').attributes('data-mode')).toBe('basic')
  })
  it('re-emit toggle-resolved từ ConditionTable', async () => {
    const w = mount(TrialTimeline, { props: { trials: trialsWithConditions, loading: false } })
    await w.find('.condition-table-stub').trigger('click')
    expect(w.emitted('toggle-resolved')?.[0]).toEqual([{ conditionId: 1, resolved: true, resolvedAt: '2026-08-01' }])
  })
  it('trial type=trial có 3 conditions (1 resolved) → hiện NgStat total=3, done=1, pending=2', () => {
    const w = mount(TrialTimeline, { props: { trials: trialsWithProgress, loading: false } })
    const text = w.text()
    expect(text).toContain('Vấn đề')
    expect(text).toContain('Đã đóng')
    expect(text).toContain('Chờ xử lý')
    expect(text).toContain('3') // total
    expect(text).toContain('1') // done
    expect(text).toContain('2') // pending
  })
  it('trial không có conditions → không hiện NgStat', () => {
    const w = mount(TrialTimeline, { props: { trials, loading: false } })
    expect(w.text()).not.toContain('Chờ xử lý')
  })
  it('trial result=OK có conditions → không hiện NgStat (chỉ trial NG mới có vấn đề cần theo dõi)', () => {
    const okTrialWithConditions: MoldTrial[] = [
      { ...trials[0]!, result: 'OK', conditions: trialsWithConditions[0]!.conditions },
    ]
    const w = mount(TrialTimeline, { props: { trials: okTrialWithConditions, loading: false } })
    expect(w.text()).not.toContain('Chờ xử lý')
  })
  it('type khác (không phải trial) có conditions → không hiện NgStat', () => {
    const receiveWithConditions: MoldTrial[] = [
      {
        id: 2, seq: 1, type: 'receive', eventDate: '2026-08-01', createdBy: 'e1', files: [],
        conditions: [{ id: 1, seq: 1, category: 'Ba via', description: null, errorCode: null, cause: null, resolved: false, resolvedAt: null, files: [] }],
      },
    ]
    const w = mount(TrialTimeline, { props: { trials: receiveWithConditions, loading: false } })
    expect(w.text()).not.toContain('Chờ xử lý')
  })
})
