import { describe, it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
vi.mock('./TrialCondFileThumb.vue', () => ({ default: { name: 'TrialCondFileThumb', props: ['file'], template: '<div class="cond-thumb-stub" />' } }))
import ConditionTable from './ConditionTable.vue'
import type { TrialCondition } from '@/entities/trial'

function today(): string {
  const d = new Date()
  const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

const conditions: TrialCondition[] = [
  {
    id: 1,
    seq: 1,
    category: 'Ba via',
    description: 'Ba via tại đường phân khuôn',
    errorCode: 'E01',
    cause: 'Khuôn mòn',
    resolved: false,
    resolvedAt: null,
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
    resolvedAt: '2026-07-01',
    files: [],
  },
]

describe('ConditionTable', () => {
  it('render cột STT/Hạng mục/Mô tả/Mã lỗi/Nguyên nhân', () => {
    const w = mount(ConditionTable, { props: { conditions } })
    const text = w.text()
    expect(text).toContain('Ba via')
    expect(text).toContain('Ba via tại đường phân khuôn')
    expect(text).toContain('E01')
    expect(text).toContain('Khuôn mòn')
    expect(w.find('.cond-thumb-stub').exists()).toBe(true)
  })

  it('rỗng → không render bảng', () => {
    const w = mount(ConditionTable, { props: { conditions: [] } })
    expect(w.find('table').exists()).toBe(false)
  })

  it('mode basic → 4 cột, không có "Mã lỗi"/"Nguyên nhân"/"Tình hình giải quyết"/checkbox', () => {
    const w = mount(ConditionTable, { props: { conditions, mode: 'basic' } })
    const text = w.text()
    expect(text).not.toContain('Tình hình giải quyết')
    expect(text).not.toContain('Mã lỗi')
    expect(text).not.toContain('Nguyên nhân')
    expect(w.find('input[type=checkbox]').exists()).toBe(false)
    expect(w.findAll('th')).toHaveLength(4)
  })

  it('mode ng (mặc định): checkbox theo resolved + resolved → hiện input date = resolvedAt', () => {
    const w = mount(ConditionTable, { props: { conditions } })
    const boxes = w.findAll('input[type=checkbox]')
    expect(boxes).toHaveLength(2)
    expect((boxes[0]!.element as HTMLInputElement).checked).toBe(false)
    expect((boxes[1]!.element as HTMLInputElement).checked).toBe(true)
    const dateInputs = w.findAll('input[type=date]')
    expect(dateInputs).toHaveLength(1)
    expect((dateInputs[0]!.element as HTMLInputElement).value).toBe('2026-07-01')
  })

  it('tick checkbox (chưa resolved) → emit toggle-resolved {resolved:true, resolvedAt: hôm nay}', async () => {
    const w = mount(ConditionTable, { props: { conditions } })
    const boxes = w.findAll('input[type=checkbox]')
    await boxes[0]!.setValue(true)
    expect(w.emitted('toggle-resolved')?.[0]).toEqual([{ conditionId: 1, resolved: true, resolvedAt: today() }])
  })

  it('bỏ tick checkbox (đã resolved) → emit {resolved:false, resolvedAt:null}', async () => {
    const w = mount(ConditionTable, { props: { conditions } })
    const boxes = w.findAll('input[type=checkbox]')
    await boxes[1]!.setValue(false)
    expect(w.emitted('toggle-resolved')?.[0]).toEqual([{ conditionId: 2, resolved: false, resolvedAt: null }])
  })

  it('đổi ngày xử lý → emit resolvedAt mới', async () => {
    const w = mount(ConditionTable, { props: { conditions } })
    const dateInput = w.find('input[type=date]')
    await dateInput.setValue('2026-08-15')
    expect(w.emitted('toggle-resolved')?.[0]).toEqual([{ conditionId: 2, resolved: true, resolvedAt: '2026-08-15' }])
  })
})
