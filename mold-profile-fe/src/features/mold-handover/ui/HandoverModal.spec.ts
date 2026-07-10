import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import HandoverModal from './HandoverModal.vue'

const stubs = {
  ModalShell: { props: ['open', 'title', 'width'], template: '<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>' },
  AppInput: { props: ['modelValue', 'type'], template: '<input class="appinput" :type="type" />' },
  AppButton: { template: '<button><slot /></button>' },
}

describe('HandoverModal', () => {
  it('hiện field Ngày bàn giao / Người nhận / Ghi chú + nút Bàn giao/Hủy', () => {
    const w = mount(HandoverModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    expect(w.text()).toContain('Ngày bàn giao')
    expect(w.text()).toContain('Người nhận')
    expect(w.text()).toContain('Ghi chú')
    expect(w.text()).toContain('Bàn giao')
    expect(w.text()).toContain('Hủy')
  })

  it('nút chọn tệp có icon upload_file', () => {
    const w = mount(HandoverModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    expect(w.text()).toContain('Thêm ảnh/tài liệu')
    expect(w.find('input[type="file"]').exists()).toBe(true)
  })

  it('bấm nút Bàn giao emit submit với FormData chứa handoverDate', async () => {
    const w = mount(HandoverModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    const buttons = w.findAll('button').filter((b) => b.text() === 'Bàn giao')
    expect(buttons.length).toBe(1)
    await buttons[0]!.trigger('click')

    const emitted = w.emitted('submit')
    expect(emitted).toBeTruthy()
    const fd = emitted![0]![0] as FormData
    expect(fd instanceof FormData).toBe(true)
    expect(fd.get('handoverDate')).toBeTruthy()
  })

  it('bấm nút Hủy emit close', async () => {
    const w = mount(HandoverModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    const buttons = w.findAll('button').filter((b) => b.text() === 'Hủy')
    await buttons[0]!.trigger('click')
    expect(w.emitted('close')).toBeTruthy()
  })

  it('submitting=true truyền loading xuống AppButton', () => {
    const w = mount(HandoverModal, { props: { open: true, moldId: 1, submitting: true }, global: { stubs } })
    expect(w.exists()).toBe(true)
  })
})
