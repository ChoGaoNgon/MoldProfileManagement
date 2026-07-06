import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppSelect from './AppSelect.vue'

const items = [
  { label: 'Hoạt động', value: 'active' },
  { label: 'Dừng', value: 'stopped' },
]

describe('AppSelect', () => {
  it('mở panel khi click, chọn item phát update:modelValue + đóng', async () => {
    const w = mount(AppSelect, { props: { items, modelValue: null } })
    await w.get('[data-testid="select-trigger"]').trigger('click')
    const opts = w.findAll('[data-testid="select-option"]')
    expect(opts).toHaveLength(2)
    await opts[1]!.trigger('click')
    expect(w.emitted('update:modelValue')?.[0]).toEqual(['stopped'])
    expect(w.findAll('[data-testid="select-option"]')).toHaveLength(0) // đóng
  })
  it('hiện label của value đang chọn', () => {
    const w = mount(AppSelect, { props: { items, modelValue: 'active' } })
    expect(w.get('[data-testid="select-trigger"]').text()).toContain('Hoạt động')
  })
})
