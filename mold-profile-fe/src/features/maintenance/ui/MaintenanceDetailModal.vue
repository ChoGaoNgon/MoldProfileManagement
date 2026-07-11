<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppButton from '@/shared/components/AppButton.vue'
import { useMaintenanceReferences } from '../model/useMaintenanceReferences'
import { useMaintenance } from '../model/useMaintenance'
import { createLogger } from '@/shared/utils/logger'

const props = defineProps<{ open: boolean; moldId: number }>()
const emit = defineEmits<{ close: [] }>()
const log = createLogger('maintenance-detail-modal')
const toast = useToast()

const { references } = useMaintenanceReferences()
const { record, start, isStarting, complete, isCompleting } = useMaintenance(() => props.moldId)

const RESULT_OPTIONS: { label: string; value: 'pass' | 'monitor' }[] = [
  { label: 'Đạt', value: 'pass' },
  { label: 'Theo dõi', value: 'monitor' },
]

interface CheckRow {
  id: number
  category: string | null
  content: string | null
  result: 'pass' | 'monitor'
}

const checkRows = ref<CheckRow[]>([])
const note = ref('')

// Nạp lại check sheet mỗi khi mở modal (hoặc khi checkItems tải xong sau mount) — reset về mặc định
// "Đạt" cho lượt bảo dưỡng mới, tránh giữ lựa chọn/ghi chú còn sót từ lần mở trước.
watch(
  [() => props.open, () => references.value.checkItems],
  ([isOpen, items]) => {
    if (!isOpen) return
    checkRows.value = items.map((ci) => ({ id: ci.id, category: ci.category, content: ci.content, result: 'pass' as const }))
    note.value = ''
  },
  { immediate: true },
)

const isInProgress = computed(() => record.value?.status === 'in_progress')
const isCompleted = computed(() => record.value?.status === 'completed')
// Cho phép "Bắt đầu bảo dưỡng" khi chưa từng bảo dưỡng (record null) hoặc bản ghi gần nhất
// không còn đang thực hiện lẫn không phải bản ghi đã hoàn tất đang xem (mirror business rule task-5-brief).
const canStart = computed(() => !isInProgress.value && !isCompleted.value)

function resultLabel(v: string | null): string {
  return RESULT_OPTIONS.find((o) => o.value === v)?.label ?? (v ?? '—')
}

async function onStart(): Promise<void> {
  try {
    await start()
    toast.add({ title: 'Đã bắt đầu bảo dưỡng', color: 'success' })
  } catch (err) {
    log.warn('startFailed', { moldId: props.moldId, err })
    toast.add({ title: 'Bắt đầu bảo dưỡng thất bại', color: 'error' })
  }
}

async function onComplete(): Promise<void> {
  try {
    await complete({
      note: note.value || undefined,
      checkResults: checkRows.value.map((r) => ({ category: r.category, content: r.content, result: r.result })),
    })
    toast.add({ title: 'Đã lưu bảo dưỡng', color: 'success' })
    emit('close')
  } catch (err) {
    log.warn('completeFailed', { moldId: props.moldId, err })
    toast.add({ title: 'Lưu bảo dưỡng thất bại', color: 'error' })
  }
}
</script>

<template>
  <ModalShell :open="open" title="Chi tiết bảo dưỡng" :width="720" @close="emit('close')">
    <div class="flex flex-col gap-5">
      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">Hướng dẫn</h3>
        <ul class="flex flex-col gap-1 text-sm text-ink-soft">
          <li v-for="g in references.guides" :key="g.id">
            <span class="font-medium text-ink">{{ g.title }}</span>
            <span v-if="g.content"> — {{ g.content }}</span>
          </li>
          <li v-if="!references.guides.length" class="text-muted">Chưa có hướng dẫn.</li>
        </ul>
      </section>

      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">Lưu ý</h3>
        <ul class="flex flex-col gap-1 text-sm text-ink-soft">
          <li v-for="n in references.notes" :key="n.id">
            <span class="font-medium text-ink">{{ n.title }}</span>
            <span v-if="n.content"> — {{ n.content }}</span>
          </li>
          <li v-if="!references.notes.length" class="text-muted">Chưa có lưu ý.</li>
        </ul>
      </section>

      <section>
        <h3 class="mb-2 text-sm font-bold text-ink">Check sheet</h3>

        <!-- Đã hoàn tất: hiện kết quả read-only (không cho sửa lại lịch sử). -->
        <div v-if="isCompleted" class="flex flex-col gap-2">
          <table class="w-full text-left text-sm">
            <thead>
              <tr class="text-ink-soft">
                <th class="py-1 pr-2 font-medium">Hạng mục</th>
                <th class="py-1 pr-2 font-medium">Nội dung</th>
                <th class="py-1 font-medium">Kết quả</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(cr, i) in record?.checkResults ?? []" :key="cr.id ?? i">
                <td class="py-1 pr-2">{{ cr.category ?? '—' }}</td>
                <td class="py-1 pr-2">{{ cr.content ?? '—' }}</td>
                <td class="py-1">{{ resultLabel(cr.result) }}</td>
              </tr>
            </tbody>
          </table>
          <p class="text-sm text-ink">
            Kết quả chung: <span class="font-semibold">{{ resultLabel(record?.overallResult ?? null) }}</span>
          </p>
          <p v-if="record?.note" class="text-sm text-ink-soft">Ghi chú: {{ record.note }}</p>
        </div>

        <!-- Chưa hoàn tất (chưa bắt đầu hoặc đang thực hiện): check sheet chỉnh sửa được. -->
        <div v-else class="flex flex-col gap-3">
          <table class="w-full text-left text-sm">
            <thead>
              <tr class="text-ink-soft">
                <th class="py-1 pr-2 font-medium">Hạng mục</th>
                <th class="py-1 pr-2 font-medium">Nội dung</th>
                <th class="w-40 py-1 font-medium">Kết quả</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in checkRows" :key="row.id">
                <td class="py-1 pr-2">{{ row.category ?? '—' }}</td>
                <td class="py-1 pr-2">{{ row.content ?? '—' }}</td>
                <td class="py-1">
                  <AppSelect v-model="row.result" :items="RESULT_OPTIONS" />
                </td>
              </tr>
              <tr v-if="!checkRows.length">
                <td colspan="3" class="py-2 text-muted">Chưa có hạng mục check sheet.</td>
              </tr>
            </tbody>
          </table>

          <div class="flex flex-col gap-1">
            <label class="text-xs font-semibold text-ink-soft">Ghi chú</label>
            <textarea
              v-model="note"
              rows="2"
              class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
            />
          </div>
        </div>
      </section>
    </div>

    <template #footer>
      <AppButton variant="secondary" @click="emit('close')">Đóng</AppButton>
      <AppButton v-if="canStart" variant="primary" :loading="isStarting" @click="onStart">
        Bắt đầu bảo dưỡng
      </AppButton>
      <AppButton v-if="isInProgress" variant="primary" :loading="isCompleting" @click="onComplete">
        Hoàn tất
      </AppButton>
    </template>
  </ModalShell>
</template>
