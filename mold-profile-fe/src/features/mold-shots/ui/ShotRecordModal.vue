<script setup lang="ts">
import { ref, watch } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'
import type { RecordShotBody } from '../api/moldShotApi'

// moldId hiện chỉ để tham chiếu/hiển thị ngữ cảnh — gọi API dùng moldId ở tầng gọi (mirror HandoverModal).
const props = defineProps<{ open: boolean; moldId: number; submitting?: boolean }>()
const emit = defineEmits<{ close: []; submit: [RecordShotBody] }>()

function today(): string {
  const d = new Date()
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

const shotDate = ref(today())
const shots = ref('')
const note = ref('')

// Reset form khi mở lại (mirror HandoverModal).
watch(
  () => props.open,
  (o) => {
    if (o) {
      shotDate.value = today()
      shots.value = ''
      note.value = ''
    }
  },
)

function onSubmit(): void {
  emit('submit', {
    shotDate: shotDate.value,
    shots: Number(shots.value) || 0,
    note: note.value || undefined,
  })
}
</script>

<template>
  <ModalShell :open="open" title="Ghi nhận shot" :width="420" @close="emit('close')">
    <div class="flex flex-col gap-3">
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ngày *</label>
        <AppInput v-model="shotDate" type="date" />
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Số shot *</label>
        <AppInput v-model="shots" type="number" placeholder="Vd: 3000" />
        <p class="text-[11px] text-muted">Nhập số âm để điều chỉnh giảm</p>
      </div>
      <div class="flex flex-col gap-1">
        <label class="text-xs font-semibold text-ink-soft">Ghi chú</label>
        <textarea
          v-model="note"
          rows="2"
          class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
        />
      </div>
    </div>
    <template #footer>
      <AppButton variant="secondary" @click="emit('close')">Hủy</AppButton>
      <AppButton variant="primary" :loading="submitting" @click="onSubmit">Ghi nhận</AppButton>
    </template>
  </ModalShell>
</template>
