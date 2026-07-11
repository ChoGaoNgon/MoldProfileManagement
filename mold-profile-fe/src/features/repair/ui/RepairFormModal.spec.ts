import { describe, it, expect, vi } from 'vitest'
import { computed } from 'vue'
import { mount } from '@vue/test-utils'
import type { MoldListItem } from '@/entities/mold'
import type { RepairDetail } from '@/entities/repair'

vi.mock('../model/useDefectTypes', () => ({
  useDefectTypes: () => ({
    defectTypes: computed(() => [
      { id: 1, label: 'Nứt vỏ' },
      { id: 2, label: 'Mòn ty' },
    ]),
    isLoading: computed(() => false),
  }),
}))

const MOLD_10: MoldListItem = {
  moldId: 10, code: 'K-010', name: 'Khuôn 10', customer: null, model: null,
  stage: 'production', condition: null, status: 'active',
  productCodes: [], coreMaterial: null, cavity: null, runnerType: null,
  locatingRing: null, size: null, moldPos: null, totalShots: 0, shotsAfterMaint: 0,
  maintShotThreshold: null, lastMaintDate: null, maxMaintDays: null,
}
const MOLD_11: MoldListItem = { ...MOLD_10, moldId: 11, code: 'K-011', name: 'Khuôn 11' }

vi.mock('../model/useMoldOptions', () => ({
  useMoldOptions: () => ({
    molds: computed(() => [MOLD_10, MOLD_11]),
    isLoading: computed(() => false),
  }),
}))

import RepairFormModal from './RepairFormModal.vue'

// ModalShell teleports ra <body> — stub template render tại chỗ để wrapper.text()/find() thấy nội
// dung (mirror ShotRecordModal.spec.ts/HandoverModal.spec.ts).
const stubs = {
  ModalShell: {
    props: ['open', 'title', 'width'],
    template: '<div><slot /><div data-testid="footer"><slot name="footer" /></div></div>',
  },
}

function fileOf(name: string, type = 'image/png'): File {
  return new File(['x'], name, { type })
}

const REPAIR: RepairDetail = {
  repairId: 5,
  moldId: 10,
  moldCode: 'K-010',
  moldName: 'Khuôn 10',
  defectCategoryId: 2,
  defectCategoryLabel: 'Mòn ty',
  issue: 'Mòn ty đẩy',
  canRun: false,
  status: 'open',
  reportedDate: '2026-07-01',
  startDate: null,
  endDate: null,
  fileCount: 0,
  cause: 'Do ma sát',
  solution: 'Thay ty mới',
  plan: 'Kiểm tra lại',
  trialResult: null,
  files: [],
}

describe('RepairFormModal', () => {
  it('thiếu "Nội dung lỗi" → bấm Ghi nhận KHÔNG emit create', async () => {
    const w = mount(RepairFormModal, { props: { open: true, moldId: 10, moldCode: 'K-010' }, global: { stubs } })
    await w.find('[data-testid="select-trigger"]').trigger('click')
    await w.findAll('[data-testid="select-option"]')[0]!.trigger('click') // chọn loại lỗi hợp lệ

    const btn = w.findAll('button').find((b) => b.text() === 'Ghi nhận')
    await btn!.trigger('click')
    expect(w.emitted('create')).toBeFalsy()
  })

  it('thiếu "Loại lỗi" → bấm Ghi nhận KHÔNG emit create', async () => {
    const w = mount(RepairFormModal, { props: { open: true, moldId: 10, moldCode: 'K-010' }, global: { stubs } })
    await w.find('textarea').setValue('Nứt vỏ khuôn')

    const btn = w.findAll('button').find((b) => b.text() === 'Ghi nhận')
    await btn!.trigger('click')
    expect(w.emitted('create')).toBeFalsy()
  })

  it('mở với moldId → khoá dropdown khuôn, hiện mã khuôn read-only', () => {
    const w = mount(RepairFormModal, { props: { open: true, moldId: 10, moldCode: 'K-010' }, global: { stubs } })
    expect(w.text()).toContain('K-010')
    // Chỉ còn 1 select-trigger (Loại lỗi) — Khuôn đã khoá thành text read-only.
    expect(w.findAll('[data-testid="select-trigger"]').length).toBe(1)
  })

  it('điền đủ (moldId cố định) + 2 ảnh → emit create với FormData đúng key issue + 2 file', async () => {
    const w = mount(RepairFormModal, { props: { open: true, moldId: 10, moldCode: 'K-010' }, global: { stubs } })

    await w.find('[data-testid="select-trigger"]').trigger('click')
    await w.findAll('[data-testid="select-option"]')[0]!.trigger('click') // Nứt vỏ (id 1)

    await w.find('textarea').setValue('Nứt vỏ khuôn phía sau')

    const fileInput = w.find('input[type="file"]')
    const files = [fileOf('a.png'), fileOf('b.png')]
    Object.defineProperty(fileInput.element, 'files', { value: files })
    await fileInput.trigger('change')

    const btn = w.findAll('button').find((b) => b.text() === 'Ghi nhận')
    await btn!.trigger('click')

    const emitted = w.emitted('create')
    expect(emitted).toBeTruthy()
    const payload = emitted![0]![0] as { moldId: number; form: FormData }
    expect(payload.moldId).toBe(10)
    expect(payload.form instanceof FormData).toBe(true)
    expect(payload.form.get('issue')).toBe('Nứt vỏ khuôn phía sau')
    expect(payload.form.get('defectCategoryId')).toBe('1')
    expect(payload.form.get('canRun')).toBe('true')
    expect(payload.form.getAll('files').length).toBe(2)
  })

  it('bấm "Không chạy được" → payload FormData canRun=false', async () => {
    const w = mount(RepairFormModal, { props: { open: true, moldId: 10, moldCode: 'K-010' }, global: { stubs } })
    await w.find('[data-testid="select-trigger"]').trigger('click')
    await w.findAll('[data-testid="select-option"]')[0]!.trigger('click')
    await w.find('textarea').setValue('Lỗi X')

    const notRunBtn = w.findAll('button').find((b) => b.text().includes('Không chạy được'))
    await notRunBtn!.trigger('click')

    const btn = w.findAll('button').find((b) => b.text() === 'Ghi nhận')
    await btn!.trigger('click')

    const payload = w.emitted('create')![0]![0] as { form: FormData }
    expect(payload.form.get('canRun')).toBe('false')
  })

  it('không truyền moldId → hiện dropdown chọn khuôn (options từ useMoldOptions)', async () => {
    const w = mount(RepairFormModal, { props: { open: true }, global: { stubs } })
    const triggers = w.findAll('[data-testid="select-trigger"]')
    expect(triggers.length).toBe(2) // Khuôn + Loại lỗi

    await triggers[0]!.trigger('click')
    const options = w.findAll('[data-testid="select-option"]')
    expect(options.map((o) => o.text())).toEqual(['K-010 — Khuôn 10', 'K-011 — Khuôn 11'])
  })

  it('không truyền moldId: chọn khuôn + điền đủ → emit create với đúng moldId đã chọn', async () => {
    const w = mount(RepairFormModal, { props: { open: true }, global: { stubs } })

    await w.findAll('[data-testid="select-trigger"]')[0]!.trigger('click')
    await w.findAll('[data-testid="select-option"]')[1]!.trigger('click') // chọn K-011

    await w.findAll('[data-testid="select-trigger"]')[1]!.trigger('click')
    await w.findAll('[data-testid="select-option"]')[0]!.trigger('click') // Loại lỗi: Nứt vỏ

    await w.find('textarea').setValue('Lỗi mới ghi nhận')

    const btn = w.findAll('button').find((b) => b.text() === 'Ghi nhận')
    await btn!.trigger('click')

    const emitted = w.emitted('create')
    expect(emitted).toBeTruthy()
    const payload = emitted![0]![0] as { moldId: number; form: FormData }
    expect(payload.moldId).toBe(11)
  })

  it('không truyền moldId + chưa chọn khuôn → bấm Ghi nhận KHÔNG emit create', async () => {
    const w = mount(RepairFormModal, { props: { open: true }, global: { stubs } })
    await w.findAll('[data-testid="select-trigger"]')[1]!.trigger('click')
    await w.findAll('[data-testid="select-option"]')[0]!.trigger('click')
    await w.find('textarea').setValue('Lỗi mới')

    const btn = w.findAll('button').find((b) => b.text() === 'Ghi nhận')
    await btn!.trigger('click')
    expect(w.emitted('create')).toBeFalsy()
  })

  it('chế độ sửa: prefill field từ repair, ẨN phần upload ảnh, nút đổi nhãn "Lưu"', () => {
    const w = mount(RepairFormModal, { props: { open: true, repair: REPAIR }, global: { stubs } })
    expect(w.text()).toContain('K-010')
    expect((w.find('textarea').element as HTMLTextAreaElement).value).toBe('Mòn ty đẩy')
    expect(w.find('input[type="file"]').exists()).toBe(false)
    expect(w.findAll('button').some((b) => b.text() === 'Lưu')).toBe(true)
  })

  it('chế độ sửa: submit gửi update — cause/solution/plan rỗng thành chuỗi rỗng, KHÔNG null', async () => {
    const repairNoCause: RepairDetail = { ...REPAIR, cause: null, solution: null, plan: null }
    const w = mount(RepairFormModal, { props: { open: true, repair: repairNoCause }, global: { stubs } })

    const btn = w.findAll('button').find((b) => b.text() === 'Lưu')
    await btn!.trigger('click')

    const emitted = w.emitted('update')
    expect(emitted).toBeTruthy()
    expect(emitted![0]![0]).toEqual({
      defectCategoryId: 2,
      issue: 'Mòn ty đẩy',
      cause: '',
      solution: '',
      plan: '',
      canRun: false,
    })
  })

  it('bấm Hủy emit close', async () => {
    const w = mount(RepairFormModal, { props: { open: true, moldId: 10, moldCode: 'K-010' }, global: { stubs } })
    const btn = w.findAll('button').find((b) => b.text() === 'Hủy')
    await btn!.trigger('click')
    expect(w.emitted('close')).toBeTruthy()
  })
})
