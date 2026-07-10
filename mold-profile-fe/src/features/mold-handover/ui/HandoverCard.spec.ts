import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('./HandoverFileThumb.vue', () => ({
  default: { name: 'HandoverFileThumb', props: ['file'], template: '<div class="thumb-stub" />' },
}))
import HandoverCard from './HandoverCard.vue'
import type { MoldHandover } from '@/entities/handover'

const handover: MoldHandover = {
  id: 1,
  handoverDate: '2026-08-01',
  receiver: 'Nguyễn Văn A',
  note: 'Bàn giao đầy đủ hồ sơ',
  files: [{ fileId: 1, originalName: 'a.png', contentType: 'image/png', isImage: true }],
}

describe('HandoverCard', () => {
  it('render tiêu đề "Đã bàn giao" + ngày/người nhận/ghi chú', () => {
    const w = mount(HandoverCard, { props: { handover } })
    const text = w.text()
    expect(text).toContain('Đã bàn giao')
    expect(text).toContain('01/08/2026')
    expect(text).toContain('Nguyễn Văn A')
    expect(text).toContain('Bàn giao đầy đủ hồ sơ')
  })

  it('render HandoverFileThumb cho mỗi file đính kèm', () => {
    const w = mount(HandoverCard, { props: { handover } })
    expect(w.findAll('.thumb-stub').length).toBe(1)
  })

  it('không có receiver/note/files → không hiện các dòng đó, vẫn hiện ngày', () => {
    const w = mount(HandoverCard, {
      props: { handover: { ...handover, receiver: null, note: null, files: [] } },
    })
    expect(w.text()).toContain('01/08/2026')
    expect(w.find('.thumb-stub').exists()).toBe(false)
  })
})
