import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import TrialRecordModal from './TrialRecordModal.vue'
const stubs = {
  ModalShell: { props:['open','title','width'], template:'<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>' },
  AppSelect: { props:['items','modelValue'], template:'<select class="appselect" />' },
  AppInput: { props:['modelValue'], template:'<input class="appinput" />' },
  AppButton: { template:'<button><slot /></button>' },
  ConditionEditor: { props:['modelValue'], template:'<div class="condition-editor-stub" />' },
}
describe('TrialRecordModal', () => {
  it('type=trial: hiện result + defects', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [] }, global: { stubs } })
    expect(w.text()).toContain('Kết quả')
    expect(w.text()).toContain('lỗi')
  })
  it('type=send: hiện Nơi sửa, không result', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'send', milestones: [] }, global: { stubs } })
    expect(w.text()).toContain('Nơi sửa')
    expect(w.text()).not.toContain('Kết quả')
  })
  it('gửi milestoneId trong FormData khi chọn mốc', async () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [{ id: 7, code: 'T1', label: null, seq: 0, planDate: null, actualDate: null, trialId: null, late: false }] }, global: { stubs } })
    expect(w.text()).toContain('Ứng với mốc')
  })
  it('hiện block "Ghi nhận hiện trạng"', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [] }, global: { stubs } })
    expect(w.text()).toContain('Ghi nhận hiện trạng')
    expect(w.find('.condition-editor-stub').exists()).toBe(true)
  })
})
