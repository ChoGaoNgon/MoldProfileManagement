import { describe, it, expect, vi } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'

vi.mock('vue-router', async () => {
  const actual = await vi.importActual<typeof import('vue-router')>('vue-router')
  return { ...actual, useRoute: () => ({ name: 'dashboard', meta: { title: 'Màn hình tổng' } }) }
})

import AppHeader from './AppHeader.vue'

const mountHeader = () =>
  mount(AppHeader, { global: { stubs: { RouterLink: RouterLinkStub, AppIcon: true } } })

describe('AppHeader', () => {
  it('desktop branch vẫn render tên nhóm tab (giữ nguyên)', () => {
    const w = mountHeader()
    expect(w.text()).toContain('Khuôn MP – Mass production tooling')
  })

  it('mobile: dropdown ẩn ban đầu, hamburger mở → liệt kê tab từ TAB_GROUPS', async () => {
    const w = mountHeader()
    expect(w.find('[data-testid="mobile-nav"]').exists()).toBe(false)
    await w.find('[data-testid="mobile-menu-toggle"]').trigger('click')
    const nav = w.find('[data-testid="mobile-nav"]')
    expect(nav.exists()).toBe(true)
    expect(nav.text()).toContain('Bảo dưỡng') // tab nhóm Khuôn MP
    expect(nav.text()).toContain('Vấn đề') // tab nhóm Khuôn mới
  })

  it('mobile: chọn 1 mục trong dropdown thì đóng dropdown', async () => {
    const w = mountHeader()
    await w.find('[data-testid="mobile-menu-toggle"]').trigger('click')
    // Lấy RouterLink BÊN TRONG mobile-nav (không phải tab desktop) — chỉ mục mobile mới có @click đóng menu.
    const link = w.find('[data-testid="mobile-nav"]').findComponent(RouterLinkStub)
    await link.trigger('click')
    expect(w.find('[data-testid="mobile-nav"]').exists()).toBe(false)
  })
})
