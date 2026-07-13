<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import ModalShell from '@/shared/components/ModalShell.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import RepairFileThumb from './RepairFileThumb.vue'
import type { RepairDetail } from '@/entities/repair'
import { REPAIR_STATUS_LABEL, repairStatusToBadgeCode, repairStatusIcon } from '@/entities/repair'
import { badgeStyle } from '@/shared/config/tokens'
import { createLogger } from '@/shared/utils/logger'

/**
 * Pure UI (Events Up): component chỉ hiển thị + emit, cha (RepairListPage) gọi mutation từ
 * `useRepair`. `repair=null` khi chưa tải xong chi tiết (query đang chạy).
 */
const props = defineProps<{
  open: boolean
  repair: RepairDetail | null
  isStarting?: boolean
  isCompleting?: boolean
}>()

const emit = defineEmits<{
  close: []
  edit: [RepairDetail]
  start: []
  complete: [{ endDate: string; trialResult: string }]
}>()

const log = createLogger('repair-detail-modal')

function today(): string {
  const d = new Date()
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${d.getFullYear()}-${p(d.getMonth() + 1)}-${p(d.getDate())}`
}

/** BE cột DATE (yyyy-MM-dd) → 'dd-mm-yyyy' theo giờ local (mirror RepairListPage.fmtDate). */
function fmtDate(d: string | null): string {
  if (!d) return '—'
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return '—'
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${p(dt.getDate())}-${p(dt.getMonth() + 1)}-${dt.getFullYear()}`
}

function statusPillStyle(s: RepairDetail['status']): { background: string; color: string } {
  const style = badgeStyle('status', repairStatusToBadgeCode(s))
  return { background: style.bg, color: style.c }
}

// open/in_progress: cho sửa phiếu + báo cáo hoàn tất; done: chỉ xem.
const isEditable = computed(() => props.repair?.status === 'open' || props.repair?.status === 'in_progress')

const showCompleteForm = ref(false)
const endDate = ref(today())
const trialResult = ref('')
const errorMsg = ref('')

watch(
  () => props.open,
  (o) => {
    if (!o) return
    showCompleteForm.value = false
    endDate.value = today()
    trialResult.value = ''
    errorMsg.value = ''
  },
)

function onStart(): void {
  log.debug('startClick', { repairId: props.repair?.repairId })
  emit('start')
}
function onEdit(): void {
  if (props.repair) emit('edit', props.repair)
}
function onOpenCompleteForm(): void {
  showCompleteForm.value = true
}
function onCancelCompleteForm(): void {
  showCompleteForm.value = false
  trialResult.value = ''
  errorMsg.value = ''
}
function onSubmitComplete(): void {
  if (!trialResult.value.trim()) {
    errorMsg.value = 'Vui lòng nhập kết quả thử khuôn'
    return
  }
  errorMsg.value = ''
  emit('complete', { endDate: endDate.value, trialResult: trialResult.value })
}
</script>

<template>
  <ModalShell :open="open" title="Chi tiết phiếu sửa chữa" :width="640" @close="emit('close')">
    <p v-if="!repair" class="text-sm text-muted">Đang tải…</p>

    <div v-else class="flex flex-col gap-4">
      <div class="flex flex-wrap items-center gap-2">
        <span class="font-semibold text-[#6b6fbf]">{{ repair.moldCode }}</span>
        <span class="text-sm text-ink-soft">{{ repair.moldName }}</span>
        <span
          class="inline-flex items-center gap-1.5 rounded px-2.5 py-[3px] text-[12px] font-medium whitespace-nowrap"
          :style="statusPillStyle(repair.status)"
        >
          <AppIcon :name="repairStatusIcon(repair.status)" :size="14" />
          {{ REPAIR_STATUS_LABEL[repair.status] }}
        </span>
      </div>

      <div class="grid grid-cols-2 gap-3 text-sm">
        <div>
          <p class="text-xs font-semibold text-ink-soft">Loại lỗi</p>
          <p class="text-ink">{{ repair.defectCategoryLabel }}</p>
        </div>
        <div>
          <p class="text-xs font-semibold text-ink-soft">Chạy được?</p>
          <span class="inline-flex items-center gap-1" :class="repair.canRun ? 'text-[#27ae60]' : 'text-error'">
            <AppIcon :name="repair.canRun ? 'check_circle' : 'cancel'" :size="15" />
            {{ repair.canRun ? 'Chạy được' : 'Không chạy được' }}
          </span>
        </div>
      </div>

      <div class="flex flex-col gap-2 text-sm">
        <div>
          <p class="text-xs font-semibold text-ink-soft">Nội dung lỗi</p>
          <p class="text-ink">{{ repair.issue }}</p>
        </div>
        <div>
          <p class="text-xs font-semibold text-ink-soft">Nguyên nhân</p>
          <p class="text-ink">{{ repair.cause || '—' }}</p>
        </div>
        <div>
          <p class="text-xs font-semibold text-ink-soft">Phương án sửa</p>
          <p class="text-ink">{{ repair.solution || '—' }}</p>
        </div>
        <div>
          <p class="text-xs font-semibold text-ink-soft">Kế hoạch</p>
          <p class="text-ink">{{ repair.plan || '—' }}</p>
        </div>
      </div>

      <div class="grid grid-cols-3 gap-3 text-sm">
        <div>
          <p class="text-xs font-semibold text-ink-soft">Ngày ghi nhận</p>
          <p class="tabular-nums text-ink">{{ fmtDate(repair.reportedDate) }}</p>
        </div>
        <div>
          <p class="text-xs font-semibold text-ink-soft">Ngày bắt đầu</p>
          <p class="tabular-nums text-ink">{{ fmtDate(repair.startDate) }}</p>
        </div>
        <div>
          <p class="text-xs font-semibold text-ink-soft">Ngày hoàn thành</p>
          <p class="tabular-nums text-ink">{{ fmtDate(repair.endDate) }}</p>
        </div>
      </div>

      <div>
        <p class="mb-1 text-xs font-semibold text-ink-soft">Ảnh đính kèm</p>
        <div v-if="repair.files.length" class="flex flex-wrap gap-2">
          <RepairFileThumb v-for="f in repair.files" :key="f.fileId" :repair-id="repair.repairId" :file="f" />
        </div>
        <p v-else class="text-sm text-muted">Chưa có ảnh đính kèm.</p>
      </div>

      <div v-if="repair.status === 'done'">
        <p class="text-xs font-semibold text-ink-soft">Kết quả thử khuôn</p>
        <p class="text-sm text-ink">{{ repair.trialResult || '—' }}</p>
      </div>

      <div v-if="showCompleteForm" class="flex flex-col gap-3 rounded-md border border-line p-3">
        <h3 class="text-sm font-bold text-ink">Báo cáo hoàn tất sửa chữa</h3>
        <div class="flex flex-col gap-1">
          <label class="text-xs font-semibold text-ink-soft">Ngày hoàn thành</label>
          <AppInput v-model="endDate" type="date" />
        </div>
        <div class="flex flex-col gap-1">
          <label class="text-xs font-semibold text-ink-soft">Kết quả thử khuôn *</label>
          <textarea
            v-model="trialResult"
            rows="2"
            class="rounded-md border border-line px-2.5 py-1.5 text-sm focus:border-primary focus:outline-none"
          />
        </div>
        <p v-if="errorMsg" class="text-sm text-error">{{ errorMsg }}</p>
      </div>
    </div>

    <template #footer>
      <template v-if="!showCompleteForm">
        <AppButton variant="secondary" @click="emit('close')">Đóng</AppButton>
        <AppButton v-if="isEditable" variant="secondary" @click="onEdit">Sửa phiếu</AppButton>
        <AppButton v-if="repair?.status === 'open'" variant="secondary" :loading="isStarting" @click="onStart">
          Bắt đầu sửa
        </AppButton>
        <AppButton v-if="isEditable" variant="primary" @click="onOpenCompleteForm">Hoàn tất</AppButton>
      </template>
      <template v-else>
        <AppButton variant="secondary" @click="onCancelCompleteForm">Hủy</AppButton>
        <AppButton variant="primary" :loading="isCompleting" @click="onSubmitComplete">Xác nhận hoàn tất</AppButton>
      </template>
    </template>
  </ModalShell>
</template>
