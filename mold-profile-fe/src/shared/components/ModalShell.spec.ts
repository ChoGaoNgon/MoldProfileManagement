import { describe, it, expect, afterEach } from 'vitest'
import { mount } from '@vue/test-utils'
import ModalShell from './ModalShell.vue'

describe('ModalShell', () => {
  afterEach(() => {
    document.body.innerHTML = ''
  })

  it('renders the title and dialog when open', () => {
    mount(ModalShell, { props: { open: true, title: 'Xác nhận bàn giao' } })
    expect(document.body.textContent).toContain('Xác nhận bàn giao')
    expect(document.body.querySelector('[role="dialog"]')).not.toBeNull()
  })

  it('renders nothing when closed', () => {
    mount(ModalShell, { props: { open: false, title: 'Ẩn' } })
    expect(document.body.querySelector('[role="dialog"]')).toBeNull()
  })

  it('emits close on backdrop click', async () => {
    const w = mount(ModalShell, { props: { open: true, title: 'X' } })
    const backdrop = document.body.querySelector<HTMLElement>('[data-testid="modal-backdrop"]')
    backdrop?.dispatchEvent(new Event('click', { bubbles: true }))
    await w.vm.$nextTick()
    expect(w.emitted('close')).toHaveLength(1)
  })

  it('emits close on Escape', async () => {
    const w = mount(ModalShell, { props: { open: true, title: 'X' } })
    document.dispatchEvent(new KeyboardEvent('keydown', { key: 'Escape' }))
    await w.vm.$nextTick()
    expect(w.emitted('close')).toHaveLength(1)
  })
})
