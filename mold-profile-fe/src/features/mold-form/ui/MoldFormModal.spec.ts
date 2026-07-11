import { describe, it, expect, vi, beforeEach } from 'vitest'
import { mount } from '@vue/test-utils'
import { ref, reactive } from 'vue'

// useMoldForm khởi tạo mutation (vue-query) → mock để test không cần QueryClient.
vi.mock('../model/useMoldForm', () => ({
  useMoldForm: () => ({
    values: reactive({ size: '' }),
    errors: ref<Record<string, string>>({}),
    submit: vi.fn(),
    isSaving: ref(false),
    saveError: ref(null),
  }),
}))

// Lịch sử: stub timeline + composable (tránh vue-query).
vi.mock('@/features/mold-history', () => ({
  MoldHistoryTimeline: { name: 'MoldHistoryTimeline', template: '<div class="history-stub">HISTORY</div>' },
  useMoldActivities: () => ({ activities: ref([]), isLoading: ref(false) }),
}))

// ProductChips + API (edit mode) — tránh useAuthSession/vue-query.
vi.mock('@/features/mold-products/ui/ProductChips.vue', () => ({
  default: { name: 'ProductChips', template: '<div class="chips-stub" />' },
}))
vi.mock('@/features/mold-products/api/moldProductApi', () => ({ addProduct: vi.fn() }))

// Thử khuôn (NMD) — stub tránh vue-query bên trong MoldTrialTab thật.
vi.mock('@/features/mold-trial', () => ({
  MoldTrialTab: { name: 'MoldTrialTab', props: ['moldId', 'stage'], template: '<div class="trial-stub" />' },
}))

// Kế hoạch mốc thử khuôn — stub editor + api (tránh vue-query, không cần gọi HTTP thật).
vi.mock('@/features/mold-milestone', () => ({
  MilestonePlanEditor: {
    name: 'MilestonePlanEditor',
    props: ['modelValue'],
    template: '<div class="ms-editor-stub" />',
  },
  useMoldMilestones: () => ({
    milestones: { value: [] },
    isLoading: { value: false },
    save: vi.fn(),
    isSaving: { value: false },
    saveError: { value: null },
  }),
  saveMilestones: vi.fn(),
  fetchMilestones: vi.fn().mockResolvedValue([]),
}))

import MoldFormModal from './MoldFormModal.vue'

// ModalShell teleport ra body → stub để render slot inline (body + footer) cho test đọc được.
const stubs = {
  ModalShell: {
    props: ['open', 'title', 'width'],
    template: '<div class="modal-stub"><slot /><div data-testid="footer"><slot name="footer" /></div></div>',
  },
  AppSelect: { template: '<select class="appselect-stub" />' },
  UButton: { template: '<button><slot /></button>' },
  UBadge: true,
  UInput: true,
  UIcon: true,
  UAlert: true,
}

const mountModal = (mode: 'create' | 'edit') =>
  mount(MoldFormModal, {
    props: { open: true, mode, moldId: mode === 'edit' ? 1 : undefined },
    global: { stubs },
  })

describe('MoldFormModal — tab', () => {
  beforeEach(() => {
    vi.stubGlobal('useToast', () => ({ add: vi.fn() }))
  })

  it('edit: có thanh tab 3 mục, mặc định tab Thông tin', () => {
    const w = mountModal('edit')
    const tablist = w.find('[role="tablist"]')
    expect(tablist.exists()).toBe(true)
    const text = tablist.text()
    expect(text).toContain('Thông tin')
    expect(text).toContain('Lịch sử thay đổi')
    expect(text).toContain('Thử khuôn (NMD)')
    // tab info mặc định: hiện khối "Thông tin khuôn"
    expect(w.text()).toContain('Thông tin khuôn')
  })

  it('edit: chuyển tab Lịch sử → hiện timeline; tab Thử khuôn → placeholder', async () => {
    const w = mountModal('edit')
    const tabs = w.findAll('[role="tab"]')
    // tab thứ 2 = Lịch sử thay đổi
    await tabs[1].trigger('click')
    expect(w.find('.history-stub').exists()).toBe(true)
    // tab thứ 3 = Thử khuôn (NMD)
    await tabs[2].trigger('click')
    expect(w.find('.trial-stub').exists()).toBe(true)
    expect(w.find('.history-stub').exists()).toBe(false)
  })

  it('create: KHÔNG có thanh tab (form 1 mạch)', () => {
    const w = mountModal('create')
    expect(w.find('[role="tablist"]').exists()).toBe(false)
    expect(w.text()).toContain('Thông tin khuôn')
  })

  it('edit: KHÔNG có moldId → KHÔNG có thanh tab (nhất quán với ProductChips)', () => {
    const w = mount(MoldFormModal, {
      props: { open: true, mode: 'edit', moldId: undefined },
      global: { stubs },
    })
    expect(w.find('[role="tablist"]').exists()).toBe(false)
    expect(w.text()).toContain('Thông tin khuôn')
  })

  it('footer: tab info có nút Lưu; tab lịch sử chỉ có Đóng', async () => {
    const w = mountModal('edit')
    const footer = () => w.find('[data-testid="footer"]').text()
    expect(footer()).toContain('Lưu')
    await w.findAll('[role="tab"]')[1].trigger('click')
    expect(footer()).toContain('Đóng')
    expect(footer()).not.toContain('Lưu')
  })

  it('hiện editor Kế hoạch mốc thử khuôn trong tab Thông tin (cả create và edit)', () => {
    const wCreate = mountModal('create')
    expect(wCreate.text()).toContain('Kế hoạch mốc thử khuôn')
    expect(wCreate.find('.ms-editor-stub').exists()).toBe(true)

    const wEdit = mountModal('edit')
    expect(wEdit.find('.ms-editor-stub').exists()).toBe(true)
  })

  it('create: có field "Số shot ban đầu" cạnh Ngưỡng shot bảo trì', () => {
    const w = mountModal('create')
    expect(w.text()).toContain('Số shot ban đầu')
  })

  it('edit: KHÔNG có field "Số shot ban đầu"', () => {
    const w = mountModal('edit')
    expect(w.text()).not.toContain('Số shot ban đầu')
  })

  it('edit: hiện dòng read-only Tổng shot / Shot sau bảo dưỡng khi có moldDetail', () => {
    const w = mount(MoldFormModal, {
      props: {
        open: true,
        mode: 'edit',
        moldId: 1,
        moldDetail: { moldId: 1, code: 'K1', name: 'K1', stage: 'production', totalShots: 12000, shotsAfterMaint: 3000, maintShotThreshold: 100000 },
      },
      global: { stubs },
    })
    const text = w.text()
    expect(text).toContain('Tổng shot: 12000')
    expect(text).toContain('Shot sau bảo dưỡng: 3000 / 100000')
  })

  it('edit: tô đỏ dòng read-only khi shotsAfterMaint >= maintShotThreshold', () => {
    const w = mount(MoldFormModal, {
      props: {
        open: true,
        mode: 'edit',
        moldId: 1,
        moldDetail: { moldId: 1, code: 'K1', name: 'K1', stage: 'production', totalShots: 100500, shotsAfterMaint: 100500, maintShotThreshold: 100000 },
      },
      global: { stubs },
    })
    // Chọn div lá cụ thể nhất (findAll trả cả div bọc ngoài như modal-stub — text() lồng nhau).
    const candidates = w.findAll('div').filter((d) => d.text().includes('Shot sau bảo dưỡng'))
    const dueEl = candidates[candidates.length - 1]
    expect(dueEl?.classes()).toContain('text-error')
  })
})
