import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import MoldHistoryTimeline from './MoldHistoryTimeline.vue'
import type { MoldActivity } from '@/entities/activity'

const acts: MoldActivity[] = [
  { id: 1, action: 'CREATE', entityType: 'MOLD', code: 'K1', summary: 'Tạo khuôn K1',
    detail: JSON.stringify({ code: 'K1', runnerType: 'Hot' }), createdBy: 'e001', createdAt: '2026-07-06T02:00:00Z' },
  { id: 2, action: 'UPDATE', entityType: 'MOLD', code: 'K1', summary: 'Sửa khuôn K1',
    detail: JSON.stringify({ runnerType: { from: 'Hot', to: 'Cold' } }), createdBy: 'e002', createdAt: '2026-07-06T03:00:00Z' },
]

describe('MoldHistoryTimeline', () => {
  it('render summary + diff from→to cho UPDATE', () => {
    const w = mount(MoldHistoryTimeline, { props: { activities: acts, loading: false } })
    const text = w.text()
    expect(text).toContain('Sửa khuôn K1')
    expect(text).toContain('runnerType')
    expect(text).toContain('Hot')
    expect(text).toContain('Cold')
    expect(text).toContain('e002')
  })
  it('trạng thái rỗng khi không có nhật ký', () => {
    const w = mount(MoldHistoryTimeline, { props: { activities: [], loading: false } })
    expect(w.text()).toContain('Chưa có lịch sử')
  })
})
