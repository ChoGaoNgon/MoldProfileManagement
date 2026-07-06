import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import AppIcon from './AppIcon.vue'

describe('AppIcon', () => {
  it('render ligature Material Symbols theo name', () => {
    const w = mount(AppIcon, { props: { name: 'close' } })
    expect(w.classes()).toContain('material-symbols-outlined')
    expect(w.text()).toBe('close')
  })
  it('áp size + color', () => {
    const w = mount(AppIcon, { props: { name: 'warning', size: 20, color: '#c0392b' } })
    const style = w.attributes('style') ?? ''
    expect(style).toContain('20px')
    // happy-dom (test env, xem vitest.config.ts) giữ nguyên format hex trong style attribute,
    // không normalize sang rgb() như jsdom — assert theo hex thay vì rgb().
    expect(style).toContain('#c0392b')
  })
})
