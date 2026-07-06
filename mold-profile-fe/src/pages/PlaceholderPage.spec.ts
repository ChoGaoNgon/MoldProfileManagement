import { describe, it, expect } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import PlaceholderPage from './PlaceholderPage.vue'

// Khóa hành vi I-1: RouterView tái dùng cùng 1 instance PlaceholderPage giữa các route
// dùng chung component này — title phải cập nhật theo route.meta khi chuyển tab,
// không được chụp giá trị 1 lần lúc mount.
describe('PlaceholderPage', () => {
  it('cập nhật title khi router điều hướng sang route khác dùng chung component', async () => {
    const router = createRouter({
      history: createMemoryHistory(),
      routes: [
        { path: '/a', name: 'a', component: PlaceholderPage, meta: { title: 'A' } },
        { path: '/b', name: 'b', component: PlaceholderPage, meta: { title: 'B' } },
      ],
    })

    const wrapper = mount(
      { template: '<RouterView />' },
      { global: { plugins: [router] } },
    )

    await router.push('/a')
    await flushPromises()
    expect(wrapper.text()).toContain('A')

    await router.push('/b')
    await flushPromises()
    expect(wrapper.text()).toContain('B')
  })
})
