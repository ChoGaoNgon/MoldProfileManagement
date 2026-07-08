import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('./TrialFileThumb.vue', () => ({ default: { name: 'TrialFileThumb', props: ['file'], template: '<div class="thumb-stub" />' } }))
vi.mock('./ConditionTable.vue', () => ({
  default: {
    name: 'ConditionTable',
    props: ['conditions', 'mode'],
    emits: ['toggle-resolved'],
    template: '<div class="condition-table-stub" @click="$emit(\'toggle-resolved\', { conditionId: 1, resolved: true, resolvedAt: \'2026-08-01\' })" />',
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
  it('re-emit toggle-resolved từ ConditionTable', async () => {
    const w = mount(TrialTimeline, { props: { trials: trialsWithConditions, loading: false } })
    await w.find('.condition-table-stub').trigger('click')
    expect(w.emitted('toggle-resolved')?.[0]).toEqual([{ conditionId: 1, resolved: true, resolvedAt: '2026-08-01' }])
  })
})
