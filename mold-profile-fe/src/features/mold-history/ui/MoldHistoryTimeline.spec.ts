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

  // Detail khớp MoldServiceImpl.recordShot (BE): {shotDate, shots, totalShots:{before,after}, shotsAfterMaint:{before,after}, note}
  const shotActs: MoldActivity[] = [
    {
      id: 3,
      action: 'UPDATE',
      entityType: 'MOLD',
      code: 'K1',
      summary: 'Ghi nhận 3000 shot cho khuôn K1',
      detail: JSON.stringify({
        shotDate: '2026-07-11T00:00:00.000+00:00',
        shots: 3000,
        totalShots: { before: 5000, after: 8000 },
        shotsAfterMaint: { before: 5000, after: 8000 },
        note: 'ca 1',
      }),
      createdBy: 'e003',
      createdAt: '2026-07-11T02:00:00Z',
    },
  ]

  it('render riêng event ghi nhận shot (detail có key shots): số + trước→sau + ghi chú', () => {
    const w = mount(MoldHistoryTimeline, { props: { activities: shotActs, loading: false } })
    const text = w.text()
    expect(text).toContain('Ghi nhận shot: +3.000')
    expect(text).toContain('Tổng: 5.000 → 8.000')
    expect(text).toContain('Sau BD: 5.000 → 8.000')
    expect(text).toContain('Ghi chú: ca 1')
    // KHÔNG liệt kê field-by-field kiểu generic (vd tên field thô "shotDate"/"totalShots" đứng riêng dòng)
    expect(text).not.toContain('shotDate')
    expect(text).not.toContain('totalShots')
  })

  it('event shot với số âm hiện dấu trừ, không có ghi chú thì không render dòng Ghi chú', () => {
    const negActs: MoldActivity[] = [
      {
        id: 4,
        action: 'UPDATE',
        entityType: 'MOLD',
        code: 'K1',
        summary: 'Ghi nhận -1000 shot cho khuôn K1',
        detail: JSON.stringify({
          shotDate: '2026-07-12T00:00:00.000+00:00',
          shots: -1000,
          totalShots: { before: 8000, after: 7000 },
          shotsAfterMaint: { before: 8000, after: 7000 },
          note: null,
        }),
        createdBy: 'e003',
        createdAt: '2026-07-12T02:00:00Z',
      },
    ]
    const w = mount(MoldHistoryTimeline, { props: { activities: negActs, loading: false } })
    const text = w.text()
    expect(text).toContain('Ghi nhận shot: -1.000')
    expect(text).toContain('Tổng: 8.000 → 7.000')
    expect(text).not.toContain('Ghi chú:')
  })

  it('activity thường (CREATE/UPDATE khuôn) vẫn render như cũ, không lẫn nhánh shot', () => {
    const w = mount(MoldHistoryTimeline, { props: { activities: acts, loading: false } })
    const text = w.text()
    expect(text).not.toContain('Ghi nhận shot')
    expect(text).not.toContain('Tổng:')
  })

  // Detail khớp RepairServiceImpl.create (BE): {defectType, canRun, fileCount} — KHÔNG phải diff {from,to}.
  const repairActs: MoldActivity[] = [
    {
      id: 5,
      action: 'CREATE',
      entityType: 'MOLD_REPAIR',
      code: 'K1',
      summary: 'Ghi nhận lỗi khuôn K1: Nứt vỏ',
      detail: JSON.stringify({ defectType: 'Nứt vỏ', canRun: true, fileCount: 2 }),
      createdBy: 'e004',
      createdAt: '2026-07-11T02:00:00Z',
    },
  ]

  it('entityType=MOLD_REPAIR: chỉ hiện icon + summary, KHÔNG liệt kê field-by-field detail', () => {
    const w = mount(MoldHistoryTimeline, { props: { activities: repairActs, loading: false } })
    const text = w.text()
    expect(text).toContain('Ghi nhận lỗi khuôn K1: Nứt vỏ')
    expect(text).toContain('e004')
    // Detail JSON không phải dạng diff — KHÔNG được liệt kê field-by-field như UPDATE thường.
    expect(text).not.toContain('defectType')
    expect(text).not.toContain('fileCount')
    expect(text).not.toContain('canRun')
  })
})
