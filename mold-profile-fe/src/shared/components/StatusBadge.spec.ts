import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import StatusBadge from './StatusBadge.vue'

describe('StatusBadge', () => {
  it('renders a stage badge with mapped colors + label', () => {
    const w = mount(StatusBadge, {
      props: { kind: 'stage', code: 'production', label: 'Đang sản xuất' },
    })
    expect(w.text()).toContain('Đang sản xuất')
    expect(w.attributes('style')).toContain('#dcfce7') // bg from token table
  })

  it('falls back to a neutral style for an unknown code', () => {
    const w = mount(StatusBadge, { props: { kind: 'severity', code: 'NG-9', label: '?' } })
    expect(w.attributes('style')).toContain('#f1f5f9') // neutral bg
  })

  it('renders a leading dot using the maint dot color when requested', () => {
    const w = mount(StatusBadge, { props: { kind: 'maint', code: 'over', label: 'Quá hạn', dot: true } })
    expect(w.html()).toContain('#ef4444')
  })
})
