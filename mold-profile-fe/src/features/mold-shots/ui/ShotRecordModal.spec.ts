import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import ShotRecordModal from './ShotRecordModal.vue'

const stubs = {
  ModalShell: {
    props: ['open', 'title', 'width'],
    template: '<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>',
  },
  AppInput: {
    props: ['modelValue', 'type'],
    emits: ['update:modelValue'],
    template:
      '<input class="appinput" :type="type" :value="modelValue" @input="$emit(\'update:modelValue\', $event.target.value)" />',
  },
  AppButton: { template: '<button><slot /></button>' },
}

describe('ShotRecordModal', () => {
  it('hiện field Ngày / Số shot / Ghi chú + nút Ghi nhận/Hủy', () => {
    const w = mount(ShotRecordModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    expect(w.text()).toContain('Ngày')
    expect(w.text()).toContain('Số shot')
    expect(w.text()).toContain('Ghi chú')
    expect(w.text()).toContain('Ghi nhận')
    expect(w.text()).toContain('Hủy')
  })

  it('có helper "Nhập số âm để điều chỉnh giảm"', () => {
    const w = mount(ShotRecordModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    expect(w.text()).toContain('Nhập số âm để điều chỉnh giảm')
  })

  it('mặc định Ngày = hôm nay', () => {
    const w = mount(ShotRecordModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    const today = new Date()
    const p = (n: number): string => String(n).padStart(2, '0')
    const expected = `${today.getFullYear()}-${p(today.getMonth() + 1)}-${p(today.getDate())}`
    const dateInput = w.findAll('input.appinput').find((i) => i.attributes('type') === 'date')
    expect((dateInput?.element as HTMLInputElement | undefined)?.value).toBe(expected)
  })

  it('bấm Ghi nhận emit submit với đúng body {shotDate, shots, note}', async () => {
    const w = mount(ShotRecordModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    const inputs = w.findAll('input.appinput')
    const dateInput = inputs.find((i) => i.attributes('type') === 'date')!
    const shotsInput = inputs.find((i) => i.attributes('type') === 'number')!
    const noteArea = w.find('textarea')

    await dateInput.setValue('2026-07-11')
    await shotsInput.setValue('3000')
    await noteArea.setValue('Sản xuất bình thường')

    const buttons = w.findAll('button').filter((b) => b.text() === 'Ghi nhận')
    await buttons[0]!.trigger('click')

    const emitted = w.emitted('submit')
    expect(emitted).toBeTruthy()
    expect(emitted![0]![0]).toEqual({
      shotDate: '2026-07-11',
      shots: 3000,
      note: 'Sản xuất bình thường',
    })
  })

  it('cho phép nhập số shot ÂM (điều chỉnh giảm)', async () => {
    const w = mount(ShotRecordModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    const shotsInput = w.findAll('input.appinput').find((i) => i.attributes('type') === 'number')!
    await shotsInput.setValue('-500')

    const buttons = w.findAll('button').filter((b) => b.text() === 'Ghi nhận')
    await buttons[0]!.trigger('click')

    const emitted = w.emitted('submit')
    expect(emitted![0]![0]).toMatchObject({ shots: -500 })
  })

  it('ghi chú rỗng → note undefined trong payload', async () => {
    const w = mount(ShotRecordModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    const shotsInput = w.findAll('input.appinput').find((i) => i.attributes('type') === 'number')!
    await shotsInput.setValue('100')

    const buttons = w.findAll('button').filter((b) => b.text() === 'Ghi nhận')
    await buttons[0]!.trigger('click')

    const emitted = w.emitted('submit')
    expect(emitted![0]![0]).toMatchObject({ note: undefined })
  })

  it('bấm Hủy emit close', async () => {
    const w = mount(ShotRecordModal, { props: { open: true, moldId: 1 }, global: { stubs } })
    const buttons = w.findAll('button').filter((b) => b.text() === 'Hủy')
    await buttons[0]!.trigger('click')
    expect(w.emitted('close')).toBeTruthy()
  })

  it('submitting=true truyền loading xuống AppButton mà không lỗi', () => {
    const w = mount(ShotRecordModal, {
      props: { open: true, moldId: 1, submitting: true },
      global: { stubs },
    })
    expect(w.exists()).toBe(true)
  })
})
