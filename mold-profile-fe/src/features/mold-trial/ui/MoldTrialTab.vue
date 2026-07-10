<script setup lang="ts">
import { ref, computed } from 'vue'
import type { TrialType } from '@/entities/trial'
import { useMoldTrials } from '../model/useMoldTrials'
import { useMoldMilestones, MilestoneTimeline } from '@/features/mold-milestone'
import { useMoldHandover, HandoverModal, HandoverCard } from '@/features/mold-handover'
import TrialTimeline from './TrialTimeline.vue'
import TrialRecordModal from './TrialRecordModal.vue'
import AppButton from '@/shared/components/AppButton.vue'
import { createLogger } from '@/shared/utils/logger'

const props = defineProps<{ moldId: number; stage?: string }>()
const log = createLogger('mold-trial')
const toast = useToast()

const { trials, isLoading, record, isRecording, toggleResolved } = useMoldTrials(() => props.moldId)
const { milestones } = useMoldMilestones(() => props.moldId)
const { handover, hasHandover, submit: submitHandover, isSubmitting: isHandingOver } = useMoldHandover(() => props.moldId)

// Chỉ ghi nhận khi khuôn còn phát triển (develop/handover).
const canRecord = computed(() => props.stage === 'develop' || props.stage === 'handover')
// Bàn giao khuôn mới (NMD) → MP chỉ diễn ra ở cuối giai đoạn phát triển, và chỉ 1 lần.
const canHandover = computed(() => props.stage === 'develop' && !hasHandover.value)
const handoverModalOpen = ref(false)
async function onHandover(form: FormData): Promise<void> {
  try {
    await submitHandover(form)
    handoverModalOpen.value = false
    toast.add({ title: 'Đã bàn giao khuôn', color: 'success' })
  } catch (err) {
    log.warn('handoverFailed', { moldId: props.moldId, err })
    toast.add({ title: 'Bàn giao thất bại', color: 'error' })
  }
}

const modalOpen = ref(false)
const modalType = ref<TrialType>('receive')
const ACTIONS: { type: TrialType; label: string }[] = [
  { type: 'receive', label: '＋ Nhận bàn giao từ nhà máy' },
  { type: 'trial', label: '＋ Ghi nhận thử khuôn (OK/NG)' },
  { type: 'send', label: '＋ Gửi nhà máy sửa' },
  { type: 'fixed', label: '＋ Nhà máy sửa xong' },
]
function open(type: TrialType): void { modalType.value = type; modalOpen.value = true }
async function onSubmit(form: FormData): Promise<void> {
  try {
    await record(form)
    modalOpen.value = false
    toast.add({ title: 'Đã ghi nhận thử khuôn', color: 'success' })
  } catch (err) {
    log.warn('recordFailed', { moldId: props.moldId, err })
    toast.add({ title: 'Ghi nhận thất bại', color: 'error' })
  }
}
async function onToggleResolved(p: { conditionId: number; resolved: boolean; resolvedAt: string | null }): Promise<void> {
  try {
    await toggleResolved(p.conditionId, p.resolved, p.resolvedAt)
  } catch (err) {
    log.warn('resolveFailed', { ...p, err })
    toast.add({ title: 'Cập nhật thất bại', color: 'error' })
  }
}
</script>

<template>
  <div class="flex flex-col gap-4">
    <div v-if="canRecord" class="flex flex-wrap gap-2">
      <AppButton v-for="a in ACTIONS" :key="a.type" variant="secondary" @click="open(a.type)">{{ a.label }}</AppButton>
      <!-- canHandover ⟹ canRecord (cả 2 đều đòi stage==='develop') nên nút này luôn nằm trong dải nút trên. -->
      <AppButton v-if="canHandover" variant="primary" @click="handoverModalOpen = true">Bàn giao</AppButton>
    </div>
    <HandoverCard v-if="handover" :handover="handover" />
    <MilestoneTimeline :milestones="milestones" />
    <TrialTimeline :trials="trials" :loading="isLoading" @toggle-resolved="onToggleResolved" />
    <TrialRecordModal
      v-if="modalOpen"
      :open="modalOpen"
      :type="modalType"
      :submitting="isRecording"
      :milestones="milestones"
      @close="modalOpen = false"
      @submit="onSubmit"
    />
    <HandoverModal
      v-if="handoverModalOpen"
      :open="handoverModalOpen"
      :mold-id="props.moldId"
      :submitting="isHandingOver"
      @close="handoverModalOpen = false"
      @submit="onHandover"
    />
  </div>
</template>
