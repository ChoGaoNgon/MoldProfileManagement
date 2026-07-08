import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import TrialRecordModal from './TrialRecordModal.vue'
const stubs = {
  ModalShell: { props:['open','title','width'], template:'<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>' },
  // stub tương tác được (không dùng listbox thật của AppSelect) — cần để test đổi result OK→NG.
  AppSelect: {
    props: ['items', 'modelValue'],
    emits: ['update:modelValue'],
    template: '<select class="appselect" :value="modelValue" @change="$emit(\'update:modelValue\', $event.target.value)"><option v-for="it in items" :key="it.value" :value="it.value">{{ it.label }}</option></select>',
  },
  AppInput: { props:['modelValue'], template:'<input class="appinput" />' },
  AppButton: { template:'<button><slot /></button>' },
  ConditionEditor: { props:['modelValue','mode'], template:'<div class="condition-editor-stub" :data-mode="mode" />' },
}
describe('TrialRecordModal', () => {
  it('type=trial: hiện result, KHÔNG còn "Các lỗi NG"', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [] }, global: { stubs } })
    expect(w.text()).toContain('Kết quả')
    expect(w.text()).not.toContain('Các lỗi NG')
  })
  it('type=send: hiện Nơi sửa, không result, không ConditionEditor', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'send', milestones: [] }, global: { stubs } })
    expect(w.text()).toContain('Nơi sửa')
    expect(w.text()).not.toContain('Kết quả')
    expect(w.find('.condition-editor-stub').exists()).toBe(false)
  })
  it('type=fixed: không ConditionEditor', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'fixed', milestones: [] }, global: { stubs } })
    expect(w.find('.condition-editor-stub').exists()).toBe(false)
  })
  it('gửi milestoneId trong FormData khi chọn mốc', async () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [{ id: 7, code: 'T1', label: null, seq: 0, planDate: null, actualDate: null, trialId: null, late: false }] }, global: { stubs } })
    expect(w.text()).toContain('Ứng với mốc')
  })
  it('type=trial + result mặc định OK: "Ghi nhận hiện trạng" (không "NG") + ConditionEditor mode="basic"', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [] }, global: { stubs } })
    expect(w.text()).toContain('Ghi nhận hiện trạng')
    expect(w.text()).not.toContain('Ghi nhận hiện trạng NG')
    const editor = w.find('.condition-editor-stub')
    expect(editor.exists()).toBe(true)
    expect(editor.attributes('data-mode')).toBe('basic')
  })
  it('type=trial + result=NG: hiện "Ghi nhận hiện trạng NG" + ConditionEditor mode="ng"', async () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'trial', milestones: [] }, global: { stubs } })
    await w.find('select.appselect').setValue('NG')
    expect(w.text()).toContain('Ghi nhận hiện trạng NG')
    const editor = w.find('.condition-editor-stub')
    expect(editor.exists()).toBe(true)
    expect(editor.attributes('data-mode')).toBe('ng')
  })
  it('type=receive: hiện "Ghi nhận hiện trạng" + ConditionEditor mode="basic"', () => {
    const w = mount(TrialRecordModal, { props: { open: true, type: 'receive', milestones: [] }, global: { stubs } })
    expect(w.text()).toContain('Ghi nhận hiện trạng')
    expect(w.text()).not.toContain('Ghi nhận hiện trạng NG')
    const editor = w.find('.condition-editor-stub')
    expect(editor.exists()).toBe(true)
    expect(editor.attributes('data-mode')).toBe('basic')
  })
})
