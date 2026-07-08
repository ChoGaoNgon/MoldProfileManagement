import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('./TrialCondFileThumb.vue', () => ({ default: { name: 'TrialCondFileThumb', props: ['file'], template: '<div class="cond-thumb-stub" />' } }))
import ConditionTable from './ConditionTable.vue'
import type { TrialCondition } from '@/entities/trial'

const conditions: TrialCondition[] = [
  {
    id: 1,
    seq: 1,
    category: 'Ba via',
    description: 'Ba via tại đường phân khuôn',
    errorCode: 'E01',
    cause: 'Khuôn mòn',
    resolved: false,
    files: [{ fileId: 10, originalName: 'a.png', contentType: 'image/png', isImage: true }],
  },
  {
    id: 2,
    seq: 2,
    category: 'Thiếu nhựa',
    description: null,
    errorCode: null,
    cause: null,
    resolved: true,
    files: [],
  },
]

describe('ConditionTable', () => {
  it('render cột STT/Hạng mục/Mô tả/Mã lỗi/Nguyên nhân + trạng thái resolved', () => {
    const w = mount(ConditionTable, { props: { conditions } })
    const text = w.text()
    expect(text).toContain('Ba via')
    expect(text).toContain('Ba via tại đường phân khuôn')
    expect(text).toContain('E01')
    expect(text).toContain('Khuôn mòn')
    expect(text).toContain('Chưa')
    expect(text).toContain('Đã giải quyết')
    expect(w.find('.cond-thumb-stub').exists()).toBe(true)
  })

  it('rỗng → không render bảng', () => {
    const w = mount(ConditionTable, { props: { conditions: [] } })
    expect(w.find('table').exists()).toBe(false)
  })
})
