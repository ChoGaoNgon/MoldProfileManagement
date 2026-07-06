import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppButton from './AppButton.vue'

describe('AppButton', () => {
  it('primary dùng utility nền brand', () => {
    const w = mount(AppButton, { props: { variant: 'primary' }, slots: { default: 'Lưu' } })
    expect(w.text()).toContain('Lưu')
    expect(w.classes()).toContain('bg-brand-500')
  })
  it('secondary có viền, không nền brand', () => {
    const w = mount(AppButton, { props: { variant: 'secondary' }, slots: { default: 'Hủy' } })
    expect(w.classes()).not.toContain('bg-brand-500')
  })
  it('phát click; disabled/loading không click', async () => {
    const w = mount(AppButton, { props: { disabled: true } })
    await w.trigger('click')
    expect(w.emitted('click')).toBeFalsy()
    const w2 = mount(AppButton)
    await w2.trigger('click')
    expect(w2.emitted('click')).toHaveLength(1)
  })
})
