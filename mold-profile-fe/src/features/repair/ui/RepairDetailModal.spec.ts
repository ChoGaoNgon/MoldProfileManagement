import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import RepairDetailModal from './RepairDetailModal.vue'
import type { RepairDetail } from '@/entities/repair'

// ModalShell teleports ra <body> — stub template render tại chỗ (mirror ShotRecordModal.spec.ts).
// RepairFileThumb tự fetch blob qua httpClient (async, cần token/network) — stub nhẹ, spec này chỉ
// quan tâm bộ nút theo trạng thái + luồng báo cáo hoàn tất, không phải hiển thị ảnh.
const stubs = {
  ModalShell: {
    props: ['open', 'title', 'width'],
    template: '<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>',
  },
  RepairFileThumb: { props: ['repairId', 'file'], template: '<span class="file-thumb-stub" />' },
}

function mountModal(props: { open: boolean; repair: RepairDetail | null; isStarting?: boolean; isCompleting?: boolean }) {
  return mount(RepairDetailModal, { props, global: { stubs } })
}

const OPEN_REPAIR: RepairDetail = {
  repairId: 1,
  moldId: 10,
  moldCode: 'K-010',
  moldName: 'Khuôn 10',
  defectCategoryId: 1,
  defectCategoryLabel: 'Nứt vỏ',
  issue: 'Nứt vỏ khuôn phía sau',
  canRun: true,
  status: 'open',
  reportedDate: '2026-07-01',
  startDate: null,
  endDate: null,
  fileCount: 0,
  cause: 'Va đập',
  solution: 'Hàn lại vỏ',
  plan: 'Kiểm tra định kỳ',
  trialResult: null,
  files: [],
}

const IN_PROGRESS_REPAIR: RepairDetail = { ...OPEN_REPAIR, status: 'in_progress', startDate: '2026-07-02' }

const DONE_REPAIR: RepairDetail = {
  ...OPEN_REPAIR,
  status: 'done',
  startDate: '2026-07-02',
  endDate: '2026-07-05',
  trialResult: 'Chạy thử OK, không NG',
}

describe('RepairDetailModal', () => {
  it('repair=null → hiện "Đang tải…"', () => {
    const w = mountModal({ open: true, repair: null })
    expect(w.text()).toContain('Đang tải…')
  })

  it('status=open → hiện "Bắt đầu sửa" + "Sửa phiếu" + "Hoàn tất"', () => {
    const w = mountModal({ open: true, repair: OPEN_REPAIR })
    expect(w.text()).toContain('Bắt đầu sửa')
    expect(w.text()).toContain('Sửa phiếu')
    expect(w.text()).toContain('Hoàn tất')
  })

  it('status=in_progress → hiện "Hoàn tất" + "Sửa phiếu", ẨN "Bắt đầu sửa"', () => {
    const w = mountModal({ open: true, repair: IN_PROGRESS_REPAIR })
    expect(w.text()).toContain('Hoàn tất')
    expect(w.text()).toContain('Sửa phiếu')
    expect(w.text()).not.toContain('Bắt đầu sửa')
  })

  it('status=done → ẨN cả 3 nút hành động, hiện "Kết quả thử khuôn"', () => {
    const w = mountModal({ open: true, repair: DONE_REPAIR })
    expect(w.text()).not.toContain('Bắt đầu sửa')
    expect(w.text()).not.toContain('Sửa phiếu')
    expect(w.text()).not.toContain('Hoàn tất')
    expect(w.text()).toContain('Kết quả thử khuôn')
    expect(w.text()).toContain('Chạy thử OK, không NG')
  })

  it('bấm "Bắt đầu sửa" emit start', async () => {
    const w = mountModal({ open: true, repair: OPEN_REPAIR })
    const btn = w.findAll('button').find((b) => b.text() === 'Bắt đầu sửa')
    await btn!.trigger('click')
    expect(w.emitted('start')).toBeTruthy()
  })

  it('bấm "Sửa phiếu" emit edit với đúng repair', async () => {
    const w = mountModal({ open: true, repair: OPEN_REPAIR })
    const btn = w.findAll('button').find((b) => b.text() === 'Sửa phiếu')
    await btn!.trigger('click')
    const emitted = w.emitted('edit')
    expect(emitted).toBeTruthy()
    expect((emitted![0]![0] as RepairDetail).repairId).toBe(1)
  })

  it('bấm "Hoàn tất" mở form báo cáo inline (hiện field Kết quả thử khuôn)', async () => {
    const w = mountModal({ open: true, repair: OPEN_REPAIR })
    expect(w.find('textarea').exists()).toBe(false) // chưa mở form báo cáo — không có textarea nào ở view chi tiết
    const btn = w.findAll('button').find((b) => b.text() === 'Hoàn tất')
    await btn!.trigger('click')
    expect(w.text()).toContain('Báo cáo hoàn tất sửa chữa')
    expect(w.find('textarea').exists()).toBe(true)
  })

  it('complete với trialResult rỗng → bấm "Xác nhận hoàn tất" KHÔNG emit complete', async () => {
    const w = mountModal({ open: true, repair: OPEN_REPAIR })
    const openBtn = w.findAll('button').find((b) => b.text() === 'Hoàn tất')
    await openBtn!.trigger('click')

    const confirmBtn = w.findAll('button').find((b) => b.text() === 'Xác nhận hoàn tất')
    await confirmBtn!.trigger('click')

    expect(w.emitted('complete')).toBeFalsy()
    expect(w.text()).toContain('Vui lòng nhập kết quả thử khuôn')
  })

  it('điền Kết quả thử khuôn + bấm "Xác nhận hoàn tất" → emit complete đúng payload', async () => {
    const w = mountModal({ open: true, repair: IN_PROGRESS_REPAIR })
    const openBtn = w.findAll('button').find((b) => b.text() === 'Hoàn tất')
    await openBtn!.trigger('click')

    await w.find('input[type="date"]').setValue('2026-07-11')
    await w.find('textarea').setValue('Chạy thử OK')

    const confirmBtn = w.findAll('button').find((b) => b.text() === 'Xác nhận hoàn tất')
    await confirmBtn!.trigger('click')

    const emitted = w.emitted('complete')
    expect(emitted).toBeTruthy()
    expect(emitted![0]![0]).toEqual({ endDate: '2026-07-11', trialResult: 'Chạy thử OK' })
  })

  it('bấm "Hủy" trong form báo cáo quay lại bộ nút ban đầu', async () => {
    const w = mountModal({ open: true, repair: OPEN_REPAIR })
    const openBtn = w.findAll('button').find((b) => b.text() === 'Hoàn tất')
    await openBtn!.trigger('click')
    expect(w.find('textarea').exists()).toBe(true)

    const cancelBtn = w.findAll('button').find((b) => b.text() === 'Hủy')
    await cancelBtn!.trigger('click')

    expect(w.find('textarea').exists()).toBe(false)
    expect(w.text()).toContain('Bắt đầu sửa')
  })

  it('bấm "Đóng" emit close', async () => {
    const w = mountModal({ open: true, repair: OPEN_REPAIR })
    const btn = w.findAll('button').find((b) => b.text() === 'Đóng')
    await btn!.trigger('click')
    expect(w.emitted('close')).toBeTruthy()
  })
})
