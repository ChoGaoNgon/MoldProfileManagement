import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
vi.mock('../api/moldTrialApi', () => ({ fetchTrialFileBlob: vi.fn().mockResolvedValue(new Blob(['x'])) }))
import TrialFileThumb from './TrialFileThumb.vue'
describe('TrialFileThumb', () => {
  beforeEach(() => {
    vi.stubGlobal('URL', { createObjectURL: vi.fn(() => 'blob:x'), revokeObjectURL: vi.fn() })
  })
  it('ảnh: fetch blob → img', async () => {
    const w = mount(TrialFileThumb, { props: { file: { fileId: 1, originalName: 'a.png', contentType: 'image/png', isImage: true } } })
    await flushPromises()
    expect(w.find('img').exists()).toBe(true)
    expect(w.find('img').attributes('src')).toBe('blob:x')
  })
  it('file thường: chip tên', () => {
    const w = mount(TrialFileThumb, { props: { file: { fileId: 2, originalName: 'bc.pdf', contentType: 'application/pdf', isImage: false } } })
    expect(w.text()).toContain('bc.pdf')
    expect(w.find('img').exists()).toBe(false)
  })
})
