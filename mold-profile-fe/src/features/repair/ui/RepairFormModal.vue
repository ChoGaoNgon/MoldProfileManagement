<script setup lang="ts">
import { ref, computed, onUnmounted } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import type { RepairDetail } from '@/entities/repair'
import type { UpdateRepairBody } from '../api/repairApi'
import { useDefectTypes } from '../model/useDefectTypes'
import { useMoldOptions } from '../model/useMoldOptions'
import { createLogger } from '@/shared/utils/logger'

/**
 * `moldId` có → khoá khuôn (mở từ dòng khuôn ở `MoldListTable`), hiển thị read-only mã khuôn
 * (`moldCode` do cha truyền kèm, tránh gọi thêm API chỉ để lấy mã). `repair` có → chế độ SỬA (PUT
 * JSON, ẩn phần upload — BE `PUT /repairs/{id}` KHÔNG đổi file đính kèm).
 */
const props = defineProps<{
  open: boolean
  moldId?: number
  moldCode?: string
  repair?: RepairDetail
  submitting?: boolean
}>()

const emit = defineEmits<{
  close: []
  create: [payload: { moldId: number; form: FormData }]
  update: [body: UpdateRepairBody]
}>()

const log = createLogger('repair-form-modal')

const isEdit = computed(() => !!props.repair)
const title = computed(() => (isEdit.value ? 'Sửa phiếu sửa chữa' : 'Ghi nhận lỗi khuôn'))

function today(): string {
  const d = new Date()
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

const { defectTypes } = useDefectTypes()
const defectOptions = computed(() => defectTypes.value.map((d) => ({ label: d.label, value: d.id })))

// Dropdown khuôn chỉ cần khi TẠO mới từ màn /repair (không có moldId cố định từ ngữ cảnh dòng bảng).
const needMoldPicker = computed(() => !isEdit.value && !props.moldId)
const { molds } = useMoldOptions(needMoldPicker)
const moldOptions = computed(() => molds.value.map((m) => ({ label: `${m.code} — ${m.name}`, value: m.moldId })))

const lockedMoldLabel = computed<string | null>(() => {
  if (isEdit.value) return props.repair!.moldCode
  if (props.moldId) return props.moldCode ?? `#${props.moldId}`
  return null
})

const selectedMoldId = ref<number | null>(props.moldId ?? props.repair?.moldId ?? null)
const defectCategoryId = ref<number | null>(props.repair?.defectCategoryId ?? null)
const issue = ref(props.repair?.issue ?? '')
const cause = ref(props.repair?.cause ?? '')
const solution = ref(props.repair?.solution ?? '')
const plan = ref(props.repair?.plan ?? '')
const canRun = ref(props.repair?.canRun ?? true)
const reportedDate = ref(props.repair?.reportedDate ?? today())

const files = ref<File[]>([])
const previews = ref<{ name: string; url: string | null }[]>([])

function onFileChange(e: Event): void {
  const input = e.target as HTMLInputElement
  const list = input.files
  if (list) {
    const added = Array.from(list)
    files.value = [...files.value, ...added]
    previews.value = [
      ...previews.value,
      ...added.map((f) => ({ name: f.name, url: f.type.startsWith('image/') ? URL.createObjectURL(f) : null })),
    ]
  }
  input.value = '' // cho phép chọn lại cùng file
}
function removeFile(i: number): void {
  const p = previews.value[i]
  if (p?.url) URL.revokeObjectURL(p.url)
  files.value = files.value.filter((_, idx) => idx !== i)
  previews.value = previews.value.filter((_, idx) => idx !== i)
}
onUnmounted(() => {
  previews.value.forEach((p) => p.url && URL.revokeObjectURL(p.url))
})

const errorMsg = ref('')

function validate(): boolean {
  if (!issue.value.trim()) {
    errorMsg.value = 'Vui lòng nhập nội dung lỗi'
    return false
  }
  if (!defectCategoryId.value) {
    errorMsg.value = 'Vui lòng chọn loại lỗi'
    return false
  }
  if (needMoldPicker.value && !selectedMoldId.value) {
    errorMsg.value = 'Vui lòng chọn khuôn'
    return false
  }
  errorMsg.value = ''
  return true
}

function onSubmit(): void {
  if (!validate()) {
    log.debug('validateFailed', { errorMsg: errorMsg.value })
    return
  }

  if (isEdit.value) {
    // BE update selective: gửi null GIỮ giá trị cũ — gửi chuỗi rỗng khi muốn xoá cause/solution/plan.
    emit('update', {
      defectCategoryId: defectCategoryId.value!,
      issue: issue.value,
      cause: cause.value || '',
      solution: solution.value || '',
      plan: plan.value || '',
      canRun: canRun.value,
    })
    return
  }

  const moldId = props.moldId ?? selectedMoldId.value!
  const fd = new FormData()
  fd.append('defectCategoryId', String(defectCategoryId.value))
  fd.append('issue', issue.value)
  fd.append('cause', cause.value)
  fd.append('solution', solution.value)
  fd.append('plan', plan.value)
  fd.append('canRun', String(canRun.value))
  fd.append('reportedDate', reportedDate.value)
  files.value.forEach((f) => fd.append('files', f))

  log.debug('submitCreate', { moldId, defectCategoryId: defectCategoryId.value, fileCount: files.value.length })
  emit('create', { moldId, form: fd })
}
</script>

<template>
  <ModalShell :open="open" :title="title" :width="560" @close="emit('close')">
    <div class="flex flex-col gap-3">
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Khuôn *</label>
        <p v-if="lockedMoldLabel" class="rounded-md border border-line bg-surface px-2.5 py-2 text-sm text-ink">
          {{ lockedMoldLabel }}
        </p>
        <AppSelect v-else v-model="selectedMoldId" :items="moldOptions" placeholder="Chọn khuôn" />
      </div>

      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Loại lỗi *</label>
        <AppSelect v-model="defectCategoryId" :items="defectOptions" placeholder="Chọn loại lỗi" />
      </div>

      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Nội dung lỗi *</label>
        <textarea
          v-model="issue"
          rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
      </div>

      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Nguyên nhân</label>
        <textarea
          v-model="cause"
          rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
      </div>

      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Phương án sửa</label>
        <textarea
          v-model="solution"
          rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
      </div>

      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Kế hoạch</label>
        <textarea
          v-model="plan"
          rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
      </div>

      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">NG chạy được?</label>
        <div class="flex gap-2">
          <button
            type="button"
            class="inline-flex flex-1 items-center justify-center gap-1.5 rounded-md border px-3 py-2 text-sm font-medium"
            :class="canRun ? 'border-[#27ae60] bg-[#eafaf1] text-[#27ae60]' : 'border-line text-ink-soft hover:bg-surface'"
            @click="canRun = true"
          >
            <AppIcon name="check_circle" :size="16" />Chạy được
          </button>
          <button
            type="button"
            class="inline-flex flex-1 items-center justify-center gap-1.5 rounded-md border px-3 py-2 text-sm font-medium"
            :class="!canRun ? 'border-error bg-[#fdecea] text-error' : 'border-line text-ink-soft hover:bg-surface'"
            @click="canRun = false"
          >
            <AppIcon name="cancel" :size="16" />Không chạy được
          </button>
        </div>
      </div>

      <!-- Ngày ghi nhận chỉ đặt lúc tạo phiếu — API sửa phiếu (PUT /repairs/{id}) không nhận field này. -->
      <div v-if="!isEdit" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ngày ghi nhận</label>
        <AppInput v-model="reportedDate" type="date" />
      </div>

      <div v-if="!isEdit" class="flex flex-col gap-2">
        <label class="text-xs font-semibold text-ink-soft">Ảnh lỗi</label>
        <div>
          <label
            class="inline-flex cursor-pointer items-center gap-1.5 rounded-md border border-line px-3 py-2 text-xs font-medium text-ink hover:bg-surface"
          >
            <AppIcon name="upload_file" :size="16" />
            Thêm ảnh/tài liệu
            <input type="file" multiple accept="image/*,.pdf,.doc,.docx,.xls,.xlsx" class="hidden" @change="onFileChange" />
          </label>
        </div>
        <div v-if="previews.length" class="grid grid-cols-4 gap-2 sm:grid-cols-6">
          <div v-for="(p, i) in previews" :key="i" class="group relative">
            <img
              v-if="p.url" :src="p.url" :alt="p.name"
              class="aspect-square w-full rounded-md border border-line object-cover"
            />
            <div
              v-else
              class="flex aspect-square w-full flex-col items-center justify-center gap-1 rounded-md border border-line bg-surface px-1"
              :title="p.name"
            >
              <AppIcon name="draft" :size="18" class="text-muted" />
              <span class="w-full truncate px-0.5 text-center text-[9px] text-muted">{{ p.name }}</span>
            </div>
            <button
              type="button" :aria-label="`Bỏ ${p.name}`"
              class="absolute -right-1.5 -top-1.5 flex size-4 items-center justify-center rounded-full bg-error text-white shadow ring-2 ring-white transition hover:brightness-110"
              @click.stop="removeFile(i)"
            >
              <AppIcon name="close" :size="11" />
            </button>
          </div>
        </div>
      </div>

      <p v-if="errorMsg" class="text-sm text-error">{{ errorMsg }}</p>
    </div>

    <template #footer>
      <AppButton variant="secondary" @click="emit('close')">Hủy</AppButton>
      <AppButton variant="primary" :loading="submitting" @click="onSubmit">
        {{ isEdit ? 'Lưu' : 'Ghi nhận' }}
      </AppButton>
    </template>
  </ModalShell>
</template>
