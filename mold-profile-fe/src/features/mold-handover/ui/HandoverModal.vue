<script setup lang="ts">
import { ref, watch } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppIcon from '@/shared/components/AppIcon.vue'

// moldId hiện chỉ để tham chiếu/hiển thị ngữ cảnh — gọi API dùng moldId ở tầng gọi (MoldTrialTab qua useMoldHandover).
const props = defineProps<{ open: boolean; moldId: number; submitting?: boolean }>()
const emit = defineEmits<{ close: []; submit: [FormData] }>()

function today(): string {
  const d = new Date(); const p = (n: number) => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

const handoverDate = ref(today())
const receiver = ref('')
const note = ref('')
const files = ref<File[]>([])
const previews = ref<{ name: string; url: string | null }[]>([])

// Reset form khi mở lại (mirror TrialRecordModal).
watch(() => props.open, (o) => {
  if (o) { handoverDate.value = today(); receiver.value = ''; note.value = ''; clearFiles() }
})

/** Thêm file, sinh preview ảnh (mirror TrialRecordModal.addFiles). */
function addFiles(list: FileList | null | undefined): void {
  if (!list) return
  for (const f of Array.from(list)) {
    files.value.push(f)
    previews.value.push({ name: f.name, url: f.type.startsWith('image/') ? URL.createObjectURL(f) : null })
  }
}
function onFileChange(e: Event): void {
  const input = e.target as HTMLInputElement
  addFiles(input.files)
  input.value = '' // cho phép chọn lại cùng file
}
function removeFile(i: number): void {
  const p = previews.value[i]; if (p?.url) URL.revokeObjectURL(p.url)
  files.value.splice(i, 1); previews.value.splice(i, 1)
}
function clearFiles(): void {
  previews.value.forEach((p) => p.url && URL.revokeObjectURL(p.url))
  files.value = []; previews.value = []
}

/** Icon Material Symbols theo đuôi file (khi không phải ảnh) — mirror TrialRecordModal.iconFor. */
function iconFor(name: string): string {
  const ext = name.slice(name.lastIndexOf('.') + 1).toLowerCase()
  if (ext === 'pdf') return 'picture_as_pdf'
  if (ext === 'doc' || ext === 'docx') return 'description'
  if (ext === 'xls' || ext === 'xlsx') return 'table'
  return 'draft'
}

function onSubmit(): void {
  const fd = new FormData()
  fd.append('handoverDate', handoverDate.value)
  if (receiver.value) fd.append('receiver', receiver.value)
  if (note.value) fd.append('note', note.value)
  files.value.forEach((f) => fd.append('files', f))
  emit('submit', fd)
}
const ACCEPT = 'image/*,.pdf,.doc,.docx,.xls,.xlsx'
</script>

<template>
  <ModalShell :open="open" title="Bàn giao khuôn" :width="520" @close="emit('close')">
    <div class="flex flex-col gap-3">
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ngày bàn giao *</label>
        <AppInput v-model="handoverDate" type="date" />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Người nhận</label>
        <AppInput v-model="receiver" placeholder="Tên người nhận bàn giao (phía MP)" />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ghi chú</label>
        <textarea v-model="note" rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none" />
      </div>

      <div class="flex flex-col gap-2">
        <div class="flex items-center justify-between">
          <label class="text-xs font-semibold text-ink-soft">Hồ sơ đính kèm</label>
          <span v-if="files.length" class="text-[11px] text-muted">Đã chọn {{ files.length }} tệp</span>
        </div>
        <div>
          <label
            class="inline-flex cursor-pointer items-center gap-1.5 rounded-md border border-line px-3 py-2 text-xs font-medium text-ink hover:bg-surface"
          >
            <AppIcon name="upload_file" :size="16" />
            Thêm ảnh/tài liệu
            <input type="file" multiple :accept="ACCEPT" class="hidden" @change="onFileChange" />
          </label>
        </div>
        <!-- Preview: ảnh = thumbnail; file khác = thẻ icon + tên (mirror TrialRecordModal/ConditionEditor) -->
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
      <AppButton variant="primary" :loading="submitting" @click="onSubmit">Bàn giao</AppButton>
    </template>
  </ModalShell>
</template>
