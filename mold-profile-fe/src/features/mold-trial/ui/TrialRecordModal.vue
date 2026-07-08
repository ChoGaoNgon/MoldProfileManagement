<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import type { TrialType } from '@/entities/trial'
import { TRIAL_TYPE_LABEL } from '@/entities/trial'
import type { Milestone } from '@/entities/milestone'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import ConditionEditor, { type ConditionRow } from './ConditionEditor.vue'

const props = defineProps<{ open: boolean; type: TrialType; submitting?: boolean; milestones?: Milestone[] }>()
const emit = defineEmits<{ close: []; submit: [FormData] }>()

const isTrial = computed(() => props.type === 'trial')
const isSend = computed(() => props.type === 'send')

function today(): string {
  const d = new Date(); const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}
const result = ref<string>('OK')
const defects = ref('')
const place = ref('')
const note = ref('')
const eventDate = ref(today())
const files = ref<File[]>([])
const previews = ref<{ name: string; url: string | null }[]>([])
const fileInput = ref<HTMLInputElement>()
const dragging = ref(false)
// '' = "Không gắn mốc" — khớp AppSelect model string|number|null + item value ''.
const milestoneId = ref<number | string>('')
const conditionRows = ref<ConditionRow[]>([])

// Reset khi mở lại
watch(() => props.open, (o) => {
  if (o) { result.value = 'OK'; defects.value = ''; place.value = ''; note.value = ''; eventDate.value = today(); milestoneId.value = ''; conditionRows.value = []; clearFiles() }
})

const milestoneItems = computed(() => [
  { value: '', label: 'Không gắn mốc' },
  ...(props.milestones ?? []).map((m) => ({ value: m.id, label: m.label ? m.code + ' — ' + m.label : m.code })),
])

/** Thêm file (dùng chung cho chọn qua input lẫn kéo-thả), sinh preview ảnh. */
function addFiles(list: FileList | null | undefined): void {
  if (!list) return
  for (const f of Array.from(list)) {
    files.value.push(f)
    previews.value.push({ name: f.name, url: f.type.startsWith('image/') ? URL.createObjectURL(f) : null })
  }
}
function onFiles(e: Event): void {
  const input = e.target as HTMLInputElement
  addFiles(input.files)
  input.value = '' // cho phép chọn lại cùng file
}
function onDrop(e: DragEvent): void {
  dragging.value = false
  addFiles(e.dataTransfer?.files)
}
function pick(): void {
  fileInput.value?.click()
}
function removeFile(i: number): void {
  const p = previews.value[i]; if (p?.url) URL.revokeObjectURL(p.url)
  files.value.splice(i, 1); previews.value.splice(i, 1)
}
function clearFiles(): void {
  previews.value.forEach((p) => p.url && URL.revokeObjectURL(p.url))
  files.value = []; previews.value = []
}

/** Icon Material Symbols theo đuôi file (khi không phải ảnh). */
function iconFor(name: string): string {
  const ext = name.slice(name.lastIndexOf('.') + 1).toLowerCase()
  if (ext === 'pdf') return 'picture_as_pdf'
  if (ext === 'doc' || ext === 'docx') return 'description'
  if (ext === 'xls' || ext === 'xlsx') return 'table'
  return 'draft'
}

function onSubmit(): void {
  const fd = new FormData()
  fd.append('type', props.type)
  if (isTrial.value) { fd.append('result', result.value); if (defects.value) fd.append('defects', defects.value) }
  if (isSend.value && place.value) fd.append('place', place.value)
  if (note.value) fd.append('note', note.value)
  fd.append('eventDate', eventDate.value)
  if (milestoneId.value) fd.append('milestoneId', String(milestoneId.value))
  files.value.forEach((f) => fd.append('files', f))
  // BE chia conditionFiles phẳng theo fileCount từng dòng (đúng thứ tự) — xem MoldTrialServiceImpl.record.
  fd.append('conditions', JSON.stringify(conditionRows.value.map((r) => ({
    category: r.category, description: r.description, errorCode: r.errorCode, cause: r.cause, fileCount: r.files.length,
  }))))
  conditionRows.value.forEach((r) => r.files.forEach((f) => fd.append('conditionFiles', f)))
  emit('submit', fd)
}
const RESULT_ITEMS = [{ value: 'OK', label: 'OK — Đạt' }, { value: 'NG', label: 'NG — Không đạt' }]
const ACCEPT = 'image/*,.pdf,.doc,.docx,.xls,.xlsx'
</script>

<template>
  <ModalShell :open="open" :title="TRIAL_TYPE_LABEL[type]" :width="560" @close="emit('close')">
    <div class="flex flex-col gap-3">
      <div v-if="isTrial" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Kết quả *</label>
        <AppSelect v-model="result" :items="RESULT_ITEMS" />
      </div>
      <div v-if="isTrial" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Các lỗi NG (mỗi dòng một lỗi)</label>
        <textarea v-model="defects" rows="3" placeholder="Ba via tại đường phân khuôn&#10;Thiếu nhựa góc R"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none" />
      </div>
      <div v-if="isSend" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Nơi sửa</label>
        <AppInput v-model="place" placeholder="Xưởng cơ khí khuôn HTMP — Tổ sửa khuôn 2" />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ngày</label>
        <AppInput v-model="eventDate" type="date" />
      </div>
      <div v-if="milestones && milestones.length" class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ứng với mốc</label>
        <AppSelect v-model="milestoneId" :items="milestoneItems" placeholder="Chọn mốc…" />
      </div>

      <div class="flex flex-col gap-2">
        <label class="text-xs font-semibold text-ink-soft">Ghi nhận hiện trạng</label>
        <ConditionEditor v-model="conditionRows" />
      </div>

      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ghi chú</label>
        <textarea v-model="note" rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none" />
      </div>

      <!-- Vùng đính kèm: dropzone rõ ràng (icon + nút + kéo-thả) thay input trần -->
      <div class="flex flex-col gap-2">
        <div class="flex items-center justify-between">
          <label class="text-xs font-semibold text-ink-soft">Ảnh / file đính kèm</label>
          <span v-if="files.length" class="text-[11px] text-muted">Đã chọn {{ files.length }} tệp</span>
        </div>

        <input
          ref="fileInput" type="file" multiple :accept="ACCEPT" class="hidden"
          @change="onFiles"
        />
        <button
          type="button"
          class="flex flex-col items-center justify-center gap-1 rounded-lg border-2 border-dashed px-4 py-5 text-center transition"
          :class="dragging ? 'border-primary bg-primary/5' : 'border-line hover:border-primary hover:bg-surface'"
          @click="pick"
          @dragover.prevent="dragging = true"
          @dragleave.prevent="dragging = false"
          @drop.prevent="onDrop"
        >
          <AppIcon name="cloud_upload" :size="28" class="text-primary" />
          <span class="text-sm font-medium text-ink">
            Kéo thả hoặc <span class="text-primary underline underline-offset-2">bấm để chọn</span>
          </span>
          <span class="text-[11px] text-muted">Ảnh, PDF, Word, Excel · tối đa 25MB mỗi tệp</span>
        </button>

        <!-- Preview: ảnh = thumbnail; file khác = thẻ icon + tên -->
        <div v-if="previews.length" class="grid grid-cols-4 gap-2 sm:grid-cols-5">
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
              <AppIcon :name="iconFor(p.name)" :size="22" class="text-muted" />
              <span class="w-full truncate px-0.5 text-center text-[10px] text-muted">{{ p.name }}</span>
            </div>
            <button
              type="button" :aria-label="`Bỏ ${p.name}`"
              class="absolute -right-1.5 -top-1.5 flex size-5 items-center justify-center rounded-full bg-error text-white shadow ring-2 ring-white transition hover:brightness-110"
              @click.stop="removeFile(i)"
            >
              <AppIcon name="close" :size="13" />
            </button>
          </div>
        </div>
      </div>
    </div>
    <template #footer>
      <AppButton variant="secondary" @click="emit('close')">Hủy</AppButton>
      <AppButton variant="primary" :loading="submitting" @click="onSubmit">Lưu</AppButton>
    </template>
  </ModalShell>
</template>
