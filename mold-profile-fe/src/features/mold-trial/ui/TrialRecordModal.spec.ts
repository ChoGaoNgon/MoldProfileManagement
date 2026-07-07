import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import TrialRecordModal from './TrialRecordModal.vue'
const stubs = {
  ModalShell: { props:['open','title','width'], template:'<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>' },
  AppSelect: { props:['items','modelValue'], template:'<select class="appselect" />' },
  AppInput: { props:['modelValue'], template:'<input class="appinput" />' },
  AppButton: { template:'<button><slot /></button>' },
}
describe('TrialRecordModal', () => {
  it('type=trial: hiện result + defects', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial' }, global: { stubs } })
    expect(w.text()).toContain('Kết quả')
    expect(w.text()).toContain('lỗi')
  })
  it('type=send: hiện Nơi sửa, không result', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'send' }, global: { stubs } })
    expect(w.text()).toContain('Nơi sửa')
    expect(w.text()).not.toContain('Kết quả')
  })
})
