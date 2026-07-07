<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import type { TrialType } from '@/entities/trial'
import { TRIAL_TYPE_LABEL } from '@/entities/trial'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'

const props = defineProps<{ open: boolean; type: TrialType; submitting?: boolean }>()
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

// Reset khi mở lại
watch(() => props.open, (o) => {
  if (o) { result.value = 'OK'; defects.value = ''; place.value = ''; note.value = ''; eventDate.value = today(); clearFiles() }
})
function onFiles(e: Event): void {
  const list = (e.target as HTMLInputElement).files
  if (!list) return
  for (const f of Array.from(list)) {
    files.value.push(f)
    previews.value.push({ name: f.name, url: f.type.startsWith('image/') ? URL.createObjectURL(f) : null })
  }
  ;(e.target as HTMLInputElement).value = ''
}
function removeFile(i: number): void {
  const p = previews.value[i]; if (p?.url) URL.revokeObjectURL(p.url)
  files.value.splice(i, 1); previews.value.splice(i, 1)
}
function clearFiles(): void {
  previews.value.forEach((p) => p.url && URL.revokeObjectURL(p.url))
  files.value = []; previews.value = []
}
function onSubmit(): void {
  const fd = new FormData()
  fd.append('type', props.type)
  if (isTrial.value) { fd.append('result', result.value); if (defects.value) fd.append('defects', defects.value) }
  if (isSend.value && place.value) fd.append('place', place.value)
  if (note.value) fd.append('note', note.value)
  fd.append('eventDate', eventDate.value)
  files.value.forEach((f) => fd.append('files', f))
  emit('submit', fd)
}
const RESULT_ITEMS = [{ value: 'OK', label: 'OK — Đạt' }, { value: 'NG', label: 'NG — Không đạt' }]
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
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ghi chú</label>
        <textarea v-model="note" rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none" />
      </div>
      <div class="flex flex-col gap-2">
        <label class="text-xs font-semibold text-ink-soft">Ảnh / file đính kèm</label>
        <input type="file" multiple accept="image/*,.pdf,.doc,.docx,.xls,.xlsx" class="text-sm" @change="onFiles" />
        <div v-if="previews.length" class="flex flex-wrap gap-2">
          <div v-for="(p, i) in previews" :key="i" class="relative">
            <img v-if="p.url" :src="p.url" :alt="p.name" class="h-16 w-16 rounded border border-line object-cover" />
            <div v-else class="flex h-16 w-16 items-center justify-center rounded border border-line px-1 text-center text-[10px] text-muted">{{ p.name }}</div>
            <button type="button" aria-label="Bỏ file"
              class="absolute -right-1.5 -top-1.5 flex size-4 items-center justify-center rounded-full bg-error text-[10px] text-white"
              @click="removeFile(i)">×</button>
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
