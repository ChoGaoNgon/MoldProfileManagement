import { describe, it, expect } from 'vitest'
import { mount, RouterLinkStub } from '@vue/test-utils'
import DelayListLink from './DelayListLink.vue'
describe('DelayListLink', () => {
  it('render số + link dev-molds?delayed=1', () => {
    const w = mount(DelayListLink, { props: { count: 3 }, global: { stubs: { RouterLink: RouterLinkStub } } })
    expect(w.text()).toContain('3')
    expect(w.findComponent(RouterLinkStub).props('to')).toMatchObject({ name: 'dev-molds', query: { delayed: 1 } })
  })
})
