import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
const toggleResolvedMock = vi.fn()
vi.mock('../model/useMoldTrials', () => ({
  useMoldTrials: () => ({
    trials: { value: [] }, isLoading: { value: false }, isError: { value: false },
    record: vi.fn(), isRecording: { value: false }, recordError: { value: null },
    toggleResolved: toggleResolvedMock, isResolving: { value: false },
  }),
}))
vi.mock('./TrialTimeline.vue', () => ({
  default: {
    name: 'TrialTimeline',
    props: ['trials', 'loading'],
    emits: ['toggle-resolved'],
    template: '<div class="tl-stub" @click="$emit(\'toggle-resolved\', { conditionId: 1, resolved: true, resolvedAt: \'2026-08-01\' })" />',
  },
}))
vi.mock('./TrialRecordModal.vue', () => ({ default: { name:'TrialRecordModal', props:['open','type','milestones'], template:'<div />' } }))
vi.mock('@/features/mold-milestone', () => ({
  useMoldMilestones: () => ({
    milestones: { value: [] }, isLoading: { value: false }, save: vi.fn(), isSaving: { value: false }, saveError: { value: null },
  }),
  MilestoneTimeline: { name: 'MilestoneTimeline', props: ['milestones'], template: '<div class="mt-stub" />' },
}))
import MoldTrialTab from './MoldTrialTab.vue'
describe('MoldTrialTab', () => {
  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: vi.fn() }))
    toggleResolvedMock.mockReset()
  })
  it('stage=develop: hiện 4 nút', () => {
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'develop' } })
    expect(w.text()).toContain('Nhận bàn giao')
    expect(w.text()).toContain('Ghi nhận thử khuôn')
    expect(w.text()).toContain('Gửi nhà máy sửa')
    expect(w.text()).toContain('Nhà máy sửa xong')
  })
  it('stage=production: ẩn nút (chỉ xem)', () => {
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'production' } })
    expect(w.text()).not.toContain('Nhận bàn giao')
    expect(w.find('.tl-stub').exists()).toBe(true)
    expect(w.find('.mt-stub').exists()).toBe(true)
  })
  it('toggle-resolved từ TrialTimeline → gọi toggleResolved', async () => {
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'develop' } })
    await w.find('.tl-stub').trigger('click')
    expect(toggleResolvedMock).toHaveBeenCalledWith(1, true, '2026-08-01')
  })
})
