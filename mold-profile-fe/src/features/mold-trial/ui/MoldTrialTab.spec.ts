import { describe, it, expect, vi, beforeEach } from 'vitest'
import { ref } from 'vue'
import { mount } from '@vue/test-utils'
import type { MoldHandover } from '@/entities/handover'
const toggleResolvedMock = vi.fn()
const handoverSubmitMock = vi.fn()
const hasHandoverRef = { value: false }
// handover dùng qua v-if trực tiếp trong template (không phải .value trong script như hasHandoverRef)
// nên PHẢI là ref() thật — Vue chỉ auto-unwrap trong template khi isRef() nhận diện được.
const handoverRef = ref<MoldHandover | null>(null)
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
vi.mock('@/features/mold-handover', () => ({
  useMoldHandover: () => ({
    handover: handoverRef, hasHandover: hasHandoverRef, isLoading: { value: false },
    submit: handoverSubmitMock, isSubmitting: { value: false }, submitError: { value: null },
  }),
  HandoverModal: { name: 'HandoverModal', props: ['open', 'moldId', 'submitting'], emits: ['close', 'submit'], template: '<div class="handover-modal-stub" />' },
  HandoverCard: { name: 'HandoverCard', props: ['handover'], template: '<div class="handover-card-stub" />' },
}))
import MoldTrialTab from './MoldTrialTab.vue'
describe('MoldTrialTab', () => {
  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: vi.fn() }))
    toggleResolvedMock.mockReset()
    handoverSubmitMock.mockReset()
    hasHandoverRef.value = false
    handoverRef.value = null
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
  it('stage=develop + chưa bàn giao: hiện nút "Bàn giao"', () => {
    hasHandoverRef.value = false
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'develop' } })
    expect(w.text()).toContain('Bàn giao')
  })
  it('stage=develop + đã bàn giao: ẩn nút "Bàn giao"', () => {
    hasHandoverRef.value = true
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'develop' } })
    const handoverButtons = w.findAll('button').filter((b) => b.text() === 'Bàn giao')
    expect(handoverButtons.length).toBe(0)
  })
  it('stage=production: ẩn nút "Bàn giao"', () => {
    hasHandoverRef.value = false
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'production' } })
    const handoverButtons = w.findAll('button').filter((b) => b.text() === 'Bàn giao')
    expect(handoverButtons.length).toBe(0)
  })
  it('bấm nút "Bàn giao" mở HandoverModal', async () => {
    hasHandoverRef.value = false
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'develop' } })
    const btn = w.findAll('button').find((b) => b.text() === 'Bàn giao')
    await btn!.trigger('click')
    expect(w.find('.handover-modal-stub').exists()).toBe(true)
  })
  it('submit HandoverModal thành công → gọi submit + đóng modal', async () => {
    hasHandoverRef.value = false
    handoverSubmitMock.mockResolvedValue(undefined)
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'develop' } })
    const btn = w.findAll('button').find((b) => b.text() === 'Bàn giao')
    await btn!.trigger('click')
    const modal = w.findComponent({ name: 'HandoverModal' })
    const fd = new FormData()
    await modal.vm.$emit('submit', fd)
    await Promise.resolve()
    expect(handoverSubmitMock).toHaveBeenCalledWith(fd)
  })
  it('có handover → hiện HandoverCard', () => {
    handoverRef.value = { id: 1, handoverDate: '2026-08-01', receiver: 'A', note: null, files: [] }
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'production' } })
    expect(w.find('.handover-card-stub').exists()).toBe(true)
  })
  it('chưa có handover → không hiện HandoverCard', () => {
    handoverRef.value = null
    const w = mount(MoldTrialTab, { props: { moldId: 1, stage: 'production' } })
    expect(w.find('.handover-card-stub').exists()).toBe(false)
  })
})
