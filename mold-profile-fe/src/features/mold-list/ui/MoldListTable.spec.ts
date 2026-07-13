import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import MoldListTable from './MoldListTable.vue'
import type { MoldListItem } from '@/entities/mold'

const row: MoldListItem = {
  moldId: 1, code: 'KH-MP-001', name: 'Khuôn 1', customer: 'Denso', model: 'V1',
  stage: 'production', condition: null, status: 'active',
  productCodes: ['BBB0', 'CCC1'], coreMaterial: 'SKD61', cavity: 4, runnerType: 'Hot',
  locatingRing: 6, size: '400×500', moldPos: 'Kho A', totalShots: 0, shotsAfterMaint: 0,
  maintShotThreshold: 100000, lastMaintDate: null, maxMaintDays: 240,
}

describe('MoldListTable (variant list)', () => {
  it('hiển thị cột prototype + mã SP gộp; KHÔNG có cột giai đoạn/trạng thái trong bảng', () => {
    const w = mount(MoldListTable, { props: { rows: [row], loading: false, startIndex: 0, variant: 'list' } })
    const text = w.text()
    expect(text).toContain('KH-MP-001')
    expect(text).toContain('BBB0, CCC1')
    expect(text).toContain('SKD61')
    // Giai đoạn đã dời lên badge tiêu đề trang (MoldListPage); status không hiện ở màn danh mục.
    expect(text).not.toContain('Đang sản xuất') // stage không còn là cột trong bảng
    expect(text).not.toContain('Hoạt động') // status vận hành không hiện ở màn danh mục
  })
  it('emit row-click khi bấm hàng', async () => {
    const w = mount(MoldListTable, { props: { rows: [row], loading: false, startIndex: 0, variant: 'list' } })
    await w.find('tbody tr').trigger('click')
    expect(w.emitted('row-click')?.[0]?.[0]).toMatchObject({ moldId: 1 })
  })
  it('cột No dùng vị trí trong trang (rowIndex), không phải reference equality', () => {
    // Cùng 1 object reference lặp lại 3 lần trong `rows` để bẫy lỗi rows.indexOf() cũ:
    // indexOf so bằng reference nên luôn trả về index của lần xuất hiện ĐẦU TIÊN,
    // khiến các hàng trùng reference hiển thị cùng 1 số No thay vì số thứ tự đúng vị trí.
    const w = mount(MoldListTable, {
      props: { rows: [row, row, row], loading: false, startIndex: 20, variant: 'list' },
    })
    const firstCellPerRow = w.findAll('tbody tr').map((tr) => tr.findAll('td')[0]?.text())
    expect(firstCellPerRow).toEqual(['21', '22', '23'])
  })

  it('stage=production: hiện nút "Ghi nhận shot" mỗi dòng', () => {
    const w = mount(MoldListTable, {
      props: { rows: [row], loading: false, startIndex: 0, variant: 'list', stage: 'production' },
    })
    expect(w.text()).toContain('Ghi nhận shot')
  })

  it('stage=develop (Khuôn mới): KHÔNG hiện nút "Ghi nhận shot"', () => {
    const w = mount(MoldListTable, {
      props: { rows: [row], loading: false, startIndex: 0, variant: 'list', stage: 'develop' },
    })
    expect(w.text()).not.toContain('Ghi nhận shot')
  })

  it('variant=location: KHÔNG hiện nút "Ghi nhận shot" dù stage=production', () => {
    const w = mount(MoldListTable, {
      props: { rows: [row], loading: false, startIndex: 0, variant: 'location', stage: 'production' },
    })
    expect(w.text()).not.toContain('Ghi nhận shot')
  })

  it('bấm "Ghi nhận shot" emit record-shot với moldId, KHÔNG emit row-click', async () => {
    const w = mount(MoldListTable, {
      props: { rows: [row], loading: false, startIndex: 0, variant: 'list', stage: 'production' },
    })
    const btn = w.findAll('button').find((b) => b.text().includes('Ghi nhận shot'))
    await btn!.trigger('click')

    expect(w.emitted('record-shot')?.[0]?.[0]).toBe(1)
    expect(w.emitted('row-click')).toBeFalsy()
  })

  it('stage=production: hiện nút "Ghi nhận lỗi" mỗi dòng', () => {
    const w = mount(MoldListTable, {
      props: { rows: [row], loading: false, startIndex: 0, variant: 'list', stage: 'production' },
    })
    expect(w.text()).toContain('Ghi nhận lỗi')
  })

  it('mold.stage khác production (dù bảng đang gate stage=production ở page): KHÔNG hiện nút "Ghi nhận lỗi"', () => {
    const w = mount(MoldListTable, {
      props: {
        rows: [{ ...row, stage: 'maintenance' }],
        loading: false, startIndex: 0, variant: 'list', stage: 'production',
      },
    })
    expect(w.text()).not.toContain('Ghi nhận lỗi')
  })

  it('stage=develop (Khuôn mới): KHÔNG hiện nút "Ghi nhận lỗi" (cột hành động ẩn hẳn)', () => {
    const w = mount(MoldListTable, {
      props: { rows: [{ ...row, stage: 'develop' }], loading: false, startIndex: 0, variant: 'list', stage: 'develop' },
    })
    expect(w.text()).not.toContain('Ghi nhận lỗi')
  })

  it('variant=location: KHÔNG hiện nút "Ghi nhận lỗi" dù stage=production', () => {
    const w = mount(MoldListTable, {
      props: { rows: [row], loading: false, startIndex: 0, variant: 'location', stage: 'production' },
    })
    expect(w.text()).not.toContain('Ghi nhận lỗi')
  })

  it('bấm "Ghi nhận lỗi" emit record-repair với moldId + mã khuôn, KHÔNG emit row-click', async () => {
    const w = mount(MoldListTable, {
      props: { rows: [row], loading: false, startIndex: 0, variant: 'list', stage: 'production' },
    })
    const btn = w.findAll('button').find((b) => b.text().includes('Ghi nhận lỗi'))
    await btn!.trigger('click')

    expect(w.emitted('record-repair')?.[0]).toEqual([1, 'KH-MP-001'])
    expect(w.emitted('row-click')).toBeFalsy()
  })
})
