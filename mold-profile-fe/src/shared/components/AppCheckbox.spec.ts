import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppCheckbox from './AppCheckbox.vue'

describe('AppCheckbox', () => {
  it('toggle v-model khi click', async () => {
    const w = mount(AppCheckbox, { props: { modelValue: false, label: 'Đạt' } })
    expect(w.text()).toContain('Đạt')
    await w.get('input[type="checkbox"]').setValue(true)
    expect(w.emitted('update:modelValue')?.[0]).toEqual([true])
  })
})
