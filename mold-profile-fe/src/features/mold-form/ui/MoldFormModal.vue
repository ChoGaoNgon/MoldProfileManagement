<script setup lang="ts">
import { reactive, ref, computed, watch, onMounted } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import { MOLD_OPTIONS } from '@/shared/constants/moldOptions'
import type { MoldFormState } from '@/shared/validation/moldSchema'
import type { MoldDetail } from '@/entities/mold'
import { MOLD_STATUS_OPTIONS } from '@/entities/mold'
import type { MilestoneInput } from '@/entities/milestone'
import { createLogger } from '@/shared/utils/logger'
import { useMoldForm } from '../model/useMoldForm'
import { toDateInput } from '../model/mapMoldToForm'
import ProductChips from '@/features/mold-products/ui/ProductChips.vue'
import { addProduct } from '@/features/mold-products/api/moldProductApi'
import { MoldHistoryTimeline, useMoldActivities } from '@/features/mold-history'
import { MoldTrialTab } from '@/features/mold-trial'
import { MilestonePlanEditor, saveMilestones, fetchMilestones } from '@/features/mold-milestone'
import PageTabs, { type PageTab } from '@/shared/components/PageTabs.vue'

const log = createLogger('mold-form')
const toast = useToast()

const props = defineProps<{
  open: boolean
  mode: 'create' | 'edit'
  moldId?: number
  initial?: Partial<MoldFormState>
  stage?: string
  /**
   * Chi tiết khuôn gốc (BE) — CHỈ dùng để hiển thị read-only shot ở modal Sửa
   * (totalShots/shotsAfterMaint/maintShotThreshold không có key tương ứng trong MoldFormState/schema).
   */
  moldDetail?: MoldDetail
}>()

const emit = defineEmits<{ close: []; saved: [mold: MoldDetail] }>()

/** Tab hiện hành trong modal Sửa (create không dùng tab). */
const activeTab = ref('info')
const TABS: PageTab[] = [
  { key: 'info', label: 'Thông tin' },
  { key: 'history', label: 'Lịch sử thay đổi' },
  { key: 'trial', label: 'Thử khuôn (NMD)' },
]

/** Chỉ khi Sửa 1 khuôn ĐÃ tồn tại (có moldId) mới bật tab (lịch sử/thử khuôn cần moldId). */
const isEditExisting = computed(() => props.mode === 'edit' && !!props.moldId)

/** Khuôn đã đến hạn bảo dưỡng theo shot — tô đỏ dòng read-only shot ở modal Sửa. */
const isShotDue = computed(() => {
  const after = props.moldDetail?.shotsAfterMaint ?? 0
  const threshold = props.moldDetail?.maintShotThreshold
  return threshold != null && after >= threshold
})

// === Local product codes (chỉ dùng khi mode=create, chưa có moldId) ===
const localProductCodes = ref<string[]>([])
const localInput = ref('')
const localCodeError = ref('')

/** Giới hạn khớp @Size(max=100) ở BE — chặn trước khi submit. */
const MAX_CODE_LENGTH = 100

function addLocal(): void {
  const code = localInput.value.trim()
  if (!code || localProductCodes.value.includes(code)) return
  if (code.length > MAX_CODE_LENGTH) {
    localCodeError.value = `Mã sản phẩm không được vượt quá ${MAX_CODE_LENGTH} ký tự`
    return
  }
  localCodeError.value = ''
  localProductCodes.value.push(code)
  localInput.value = ''
}

function removeLocal(code: string): void {
  localProductCodes.value = localProductCodes.value.filter((c) => c !== code)
}

// isPostSaving: true khi đang lặp addProduct / lưu mốc sau create-sửa (để giữ loading state trên nút Lưu)
const isPostSaving = ref(false)

// Kế hoạch mốc thử khuôn: sửa động trong form, chỉ ghi thật (bulk PUT) sau khi khuôn lưu thành công.
const localMilestones = ref<MilestoneInput[]>([])

// Sửa khuôn đã tồn tại: preload mốc đã lên kế hoạch để hiển thị trong editor.
onMounted(async () => {
  if (props.mode === 'edit' && props.moldId) {
    try {
      const list = await fetchMilestones(props.moldId)
      localMilestones.value = list.map((ms) => ({
        code: ms.code,
        label: ms.label ?? '',
        planDate: toDateInput(ms.planDate),
      }))
    } catch (err) {
      log.warn('fetchMilestonesFailed', { moldId: props.moldId, err })
    }
  }
})

const { values, errors, submit, isSaving, saveError } = useMoldForm({
  mode: props.mode,
  moldId: props.moldId,
  initial: props.initial,
  onSaved: async (m) => {
    // Sau khi tạo khuôn mới, lặp thêm SP đã gom vào mảng local.
    // Gom mã rớt và cảnh báo user — không chặn điều hướng (khuôn đã tạo thành công).
    if (props.mode === 'create' && localProductCodes.value.length > 0) {
      isPostSaving.value = true
      const failed: string[] = []
      for (const code of localProductCodes.value) {
        try {
          await addProduct(m.moldId, code)
        } catch (err) {
          log.warn('addProductFailed', { moldId: m.moldId, code, err })
          failed.push(code)
        }
      }
      isPostSaving.value = false
      if (failed.length > 0) {
        toast.add({
          title: 'Một số mã sản phẩm chưa được thêm',
          description: `Các mã rớt: ${failed.join(', ')}`,
          color: 'warning',
        })
      }
    }

    // Ghi kế hoạch mốc (bulk PUT upsert-theo-code, idempotent) — áp dụng CẢ create lẫn sửa.
    try {
      isPostSaving.value = true
      await saveMilestones(m.moldId, localMilestones.value)
    } catch (err) {
      log.warn('saveMilestonesFailed', { moldId: m.moldId, err })
      toast.add({
        title: 'Lưu kế hoạch mốc thất bại',
        color: 'warning',
      })
    } finally {
      isPostSaving.value = false
    }

    emit('saved', m)
  },
})

/** Kết hợp trạng thái lưu khuôn + thêm SP hậu-create để hiển thị loading đúng. */
const isSubmitting = computed(() => isSaving.value || isPostSaving.value)

// Lịch sử thay đổi: chỉ fetch khi đang sửa khuôn đã tồn tại (có moldId).
const { activities: history, isLoading: historyLoading } = useMoldActivities(
  () => props.moldId ?? 0,
  () => props.mode === 'edit' && !!props.moldId,
)

// Kích thước: nhập 3 ô R / C / D rồi tự ghép thành values.size = "R×C×D".
const sizeParts = reactive({ r: '', c: '', d: '' })
{
  const p = (values.size ?? '').split(/[x×*]/i).map((s) => s.trim())
  sizeParts.r = p[0] ?? ''
  sizeParts.c = p[1] ?? ''
  sizeParts.d = p[2] ?? ''
}
watch(sizeParts, () => {
  values.size = [sizeParts.r, sizeParts.c, sizeParts.d]
    .map((s) => String(s).trim())
    .filter((s) => s !== '')
    .join('×')
})

type FieldDef = {
  key: keyof MoldFormState
  label: string
  required?: boolean
  list?: keyof typeof MOLD_OPTIONS
  number?: boolean
  date?: boolean
  textarea?: boolean
  dim?: boolean
  select?: { value: string; label: string }[]
}

/** Section "Thông tin khuôn". */
const MOLD_INFO_SECTIONS: { title: string; fields: FieldDef[] }[] = [
  {
    title: 'Định danh khuôn (NMD)',
    fields: [
      { key: 'code', label: 'Mã khuôn', required: true },
      { key: 'name', label: 'Tên khuôn', required: true },
      { key: 'customer', label: 'Khách hàng', required: true, list: 'customer' },
      { key: 'model', label: 'Model' },
      { key: 'hiCode', label: 'Mã HI' },
      { key: 'dieNo', label: 'Die no' },
    ],
  },
  {
    title: 'Thông số khuôn',
    fields: [
      { key: 'type', label: 'Loại khuôn', list: 'type' },
      { key: 'cavity', label: 'Số cavity', number: true },
      { key: 'gateType', label: 'Loại gate', list: 'gateType' },
      { key: 'hotRunner', label: 'Hot runner', number: true },
      { key: 'waterScrew', label: 'Ốc nước' },
      { key: 'oilValve', label: 'Van dầu', number: true },
      { key: 'weight', label: 'Trọng lượng (kg)', number: true },
      { key: 'sprueDia', label: 'Đường kính bạc phun' },
      { key: 'locatingRing', label: 'Vòng định vị (mm)', number: true },
      { key: 'size', label: 'Kích thước (R×C×D)', dim: true },
      { key: 'surface', label: 'Loại bề mặt', list: 'surface' },
    ],
  },
  {
    title: 'Cơ cấu & date code',
    fields: [
      { key: 'insertSets', label: 'Insert sets', number: true },
      { key: 'lifters', label: 'Lifter', number: true },
      { key: 'sliders', label: 'Slider', number: true },
      { key: 'datePins', label: 'Chốt date', number: true },
      { key: 'connectors', label: 'Connector', number: true },
      { key: 'gasCoils', label: 'Cuộn cắt khí', number: true },
      { key: 'dateYear', label: 'Date year', number: true },
      { key: 'dateMonth', label: 'Date month', number: true },
      { key: 'dateDay', label: 'Date day', number: true },
    ],
  },
  {
    title: 'Vật liệu & nhựa',
    fields: [
      { key: 'moldTemp', label: 'Nhiệt độ khuôn' },
      { key: 'plasticColor', label: 'Màu nhựa' },
      { key: 'plasticProp', label: 'Tính chất nhựa', list: 'plasticProp' },
      { key: 'coreMaterial', label: 'Vật liệu lõi khuôn', list: 'coreMaterial' },
    ],
  },
  {
    title: 'Tiếp nhận & vị trí',
    fields: [
      { key: 'receiveDate', label: 'Ngày nhận', date: true },
      { key: 'hskClass', label: 'Phân loại HSK', list: 'hskClass' },
      { key: 'hskPos', label: 'Vị trí HSK' },
      { key: 'moldPos', label: 'Vị trí khuôn', list: 'moldPos' },
      { key: 'runnerType', label: 'Runner', select: [{ value: 'Hot', label: 'Hot' }, { value: 'Cold', label: 'Cold' }] },
      { key: 'status', label: 'Trạng thái', select: MOLD_STATUS_OPTIONS },
    ],
  },
]

/** Section "Thông tin bảo dưỡng" — tách xuống dưới cùng để phân biệt với thông tin khuôn. */
const MAINTENANCE_SECTIONS: { title: string; fields: FieldDef[] }[] = [
  {
    title: 'Bảo trì & bảo hành',
    fields: [
      { key: 'warrantyShots', label: 'Shot bảo hành', number: true },
      { key: 'maintShotThreshold', label: 'Ngưỡng shot bảo trì', number: true, required: true },
      { key: 'maxMaintDays', label: 'TG bảo trì tối đa (ngày)', number: true, required: true },
    ],
  },
  {
    title: 'Ghi chú',
    fields: [
      { key: 'specialNote', label: 'Điểm chú ý đặc biệt', textarea: true },
      { key: 'maintNote', label: 'Điểm chú ý bảo trì', textarea: true },
      { key: 'note', label: 'Ghi chú', textarea: true },
    ],
  },
]
</script>

<template>
  <ModalShell
    :open="open"
    :title="mode === 'create' ? 'Thêm khuôn' : 'Sửa khuôn'"
    :width="900"
    @close="emit('close')"
  >
    <!-- Thanh tab: chỉ ở chế độ Sửa (create là form 1 mạch) -->
    <PageTabs v-if="isEditExisting" v-model="activeTab" :tabs="TABS" class="mb-4" />

    <!-- ===== Tab: THÔNG TIN (create luôn hiện; edit hiện khi activeTab='info') -->
    <!-- v-show để GIỮ state form khi chuyển tab qua lại -->
    <form
      v-show="!isEditExisting || activeTab === 'info'"
      class="flex flex-col gap-6"
      @submit.prevent="submit"
    >
      <!-- ===== Khối: THÔNG TIN KHUÔN ===== -->
      <h2 class="border-b-2 border-primary/40 pb-1.5 text-base font-bold text-ink">
        Thông tin khuôn
      </h2>

      <section v-for="sec in MOLD_INFO_SECTIONS" :key="sec.title">
        <h3 class="mb-2 text-sm font-bold text-ink">{{ sec.title }}</h3>
        <div class="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
          <div
            v-for="f in sec.fields"
            :key="f.key"
            class="flex flex-col gap-1"
            :class="{ 'sm:col-span-2 lg:col-span-3': f.textarea }"
          >
            <label class="text-xs font-semibold text-ink-soft">
              {{ f.label }}<span v-if="f.required" class="text-error"> *</span>
            </label>

            <div v-if="f.dim" class="flex items-center gap-1">
              <input
                v-model="sizeParts.r"
                type="number"
                placeholder="R"
                class="w-full rounded-md border border-line px-2 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <span class="flex-none text-muted">×</span>
              <input
                v-model="sizeParts.c"
                type="number"
                placeholder="C"
                class="w-full rounded-md border border-line px-2 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <span class="flex-none text-muted">×</span>
              <input
                v-model="sizeParts.d"
                type="number"
                placeholder="D"
                class="w-full rounded-md border border-line px-2 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
            </div>
            <textarea
              v-else-if="f.textarea"
              v-model="values[f.key]"
              rows="2"
              class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
            />
            <AppSelect
              v-else-if="f.select"
              v-model="values[f.key]"
              :items="f.select"
              placeholder="Chọn…"
            />
            <input
              v-else
              v-model="values[f.key]"
              :type="f.number ? 'number' : f.date ? 'date' : 'text'"
              :list="f.list ? `opt-${f.list}` : undefined"
              class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
            />

            <span v-if="errors[f.key]" class="text-xs text-error">{{ errors[f.key] }}</span>
          </div>
        </div>
      </section>

      <!-- Section Kế hoạch mốc thử khuôn (thay cho field planInspectDate/planMpDate cũ) -->
      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">Kế hoạch mốc thử khuôn</h3>
        <MilestonePlanEditor v-model="localMilestones" />
      </section>

      <!-- Section Sản phẩm -->
      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">Sản phẩm</h3>

        <!-- mode=create: thu mã SP vào mảng local; thêm thật sau khi khuôn được tạo -->
        <div v-if="mode === 'create'" class="flex flex-col gap-3">
          <div class="flex min-h-8 flex-wrap gap-2">
            <span v-if="!localProductCodes.length" class="text-sm text-muted">Chưa có sản phẩm</span>
            <UBadge
              v-for="code in localProductCodes"
              :key="code"
              color="neutral"
              variant="subtle"
              class="flex items-center gap-1"
            >
              <span>{{ code }}</span>
              <button
                type="button"
                :aria-label="`Xóa sản phẩm ${code}`"
                class="ml-1 inline-flex items-center rounded text-muted transition-colors hover:text-red-500 focus:outline-none"
                @click="removeLocal(code)"
              >
                <UIcon name="i-lucide-x" class="size-3.5" aria-hidden="true" />
              </button>
            </UBadge>
          </div>
          <div class="flex flex-col gap-1">
            <div class="flex gap-2">
              <UInput
                v-model="localInput"
                placeholder="Mã sản phẩm"
                aria-label="Nhập mã sản phẩm"
                class="flex-1"
                @keydown.enter.prevent="addLocal"
              />
              <UButton type="button" :disabled="!localInput.trim()" @click="addLocal">
                ＋ Thêm SP
              </UButton>
            </div>
            <p v-if="localCodeError" class="text-xs text-error">{{ localCodeError }}</p>
          </div>
        </div>

        <!-- mode=edit: quản lý SP real-time qua API (moldId đã có) -->
        <ProductChips v-else-if="mode === 'edit' && props.moldId" :mold-id="props.moldId" />
      </section>

      <!-- ===== Khối: THÔNG TIN BẢO DƯỠNG (ngăn cách rõ với thông tin khuôn) ===== -->
      <div class="flex flex-col gap-5 border-t-4 border-line pt-6">
        <h2 class="border-b-2 border-primary/40 pb-1.5 text-base font-bold text-ink">
          Thông tin bảo dưỡng
        </h2>

        <section v-for="sec in MAINTENANCE_SECTIONS" :key="sec.title">
          <h3 class="mb-2 text-sm font-bold text-ink">{{ sec.title }}</h3>
          <div class="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-3">
            <div
              v-for="f in sec.fields"
              :key="f.key"
              class="flex flex-col gap-1"
              :class="{ 'sm:col-span-2 lg:col-span-3': f.textarea }"
            >
              <label class="text-xs font-semibold text-ink-soft">
                {{ f.label }}<span v-if="f.required" class="text-error"> *</span>
              </label>
              <textarea
                v-if="f.textarea"
                v-model="values[f.key]"
                rows="2"
                class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <input
                v-else
                v-model="values[f.key]"
                :type="f.number ? 'number' : f.date ? 'date' : 'text'"
                :list="f.list ? `opt-${f.list}` : undefined"
                class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <span v-if="errors[f.key]" class="text-xs text-error">{{ errors[f.key] }}</span>
            </div>

            <!-- Số shot ban đầu: CHỈ hiện khi Thêm khuôn (ghi 1 lần lúc tạo) — không qua FieldDef vì
                 chỉ áp dụng 1 chiều create, cạnh field Ngưỡng shot bảo trì (cùng section). -->
            <div v-if="mode === 'create' && sec.title === 'Bảo trì & bảo hành'" class="flex flex-col gap-1">
              <label class="text-xs font-semibold text-ink-soft">Số shot ban đầu</label>
              <input
                v-model="values.initialShots"
                type="number"
                class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
              />
              <span v-if="errors.initialShots" class="text-xs text-error">{{ errors.initialShots }}</span>
            </div>
          </div>

          <!-- Shot hiện tại: read-only, CHỈ hiện khi Sửa khuôn đã tồn tại — totalShots/shotsAfterMaint
               là field runtime-tracked ở BE, không sửa qua form (chỉ qua ghi nhận shot). -->
          <div
            v-if="mode === 'edit' && sec.title === 'Bảo trì & bảo hành' && moldDetail"
            class="mt-3 rounded-md border px-3 py-2 text-sm"
            :class="isShotDue ? 'border-error bg-error/5 font-semibold text-error' : 'border-line bg-surface text-ink-soft'"
          >
            Tổng shot: {{ moldDetail.totalShots ?? 0 }} · Shot sau bảo dưỡng: {{ moldDetail.shotsAfterMaint ?? 0 }} /
            {{ moldDetail.maintShotThreshold ?? '—' }}
          </div>
        </section>
      </div>

      <UAlert
        v-if="saveError"
        class="mt-1"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        title="Lưu khuôn thất bại"
        :description="String(saveError?.message ?? '')"
      />
    </form>

    <!-- ===== Tab: LỊCH SỬ THAY ĐỔI ===== -->
    <div v-if="isEditExisting && activeTab === 'history'" class="flex flex-col gap-3">
      <MoldHistoryTimeline :activities="history" :loading="historyLoading" />
    </div>

    <!-- ===== Tab: THỬ KHUÔN (NMD) ===== -->
    <div v-if="isEditExisting && activeTab === 'trial'">
      <MoldTrialTab :mold-id="props.moldId!" :stage="props.stage" />
    </div>

    <!-- datalist gợi ý (luôn render để input `list` hoạt động) -->
    <datalist v-for="(opts, key) in MOLD_OPTIONS" :id="`opt-${key}`" :key="key">
      <option v-for="o in opts" :key="o" :value="o" />
    </datalist>

    <template #footer>
      <!-- Tab Thông tin (hoặc create): Hủy + Lưu. Tab khác: chỉ Đóng. -->
      <template v-if="!isEditExisting || activeTab === 'info'">
        <UButton color="neutral" variant="ghost" @click="emit('close')">Hủy</UButton>
        <UButton :loading="isSubmitting" @click="submit">Lưu</UButton>
      </template>
      <UButton v-else color="neutral" variant="ghost" @click="emit('close')">Đóng</UButton>
    </template>
  </ModalShell>
</template>
