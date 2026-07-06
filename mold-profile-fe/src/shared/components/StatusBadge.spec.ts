import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import StatusBadge from './StatusBadge.vue'

describe('StatusBadge', () => {
  it('renders a status badge with mapped colors + label', () => {
    const w = mount(StatusBadge, {
      props: { kind: 'status', code: 'ok', label: 'Bình thường' },
    })
    expect(w.text()).toContain('Bình thường')
    expect(w.attributes('style')).toContain('#eafaf1') // bg from token table
  })

  it('falls back to a neutral style for an unknown code', () => {
    const w = mount(StatusBadge, { props: { kind: 'status', code: 'khong-ton-tai', label: '?' } })
    expect(w.attributes('style')).toContain('#f0f1ec') // neutral bg
  })

  it('renders a leading dot using the maint dot color when requested', () => {
    const w = mount(StatusBadge, { props: { kind: 'maint', code: 'over', label: 'Quá hạn', dot: true } })
    expect(w.html()).toContain('#c0392b')
  })
})
