<script setup lang="ts">
import type { MoldTrial } from '@/entities/trial'
import { TRIAL_TYPE_LABEL, trialResultToBadgeCode } from '@/entities/trial'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import TrialFileThumb from './TrialFileThumb.vue'
import ConditionTable from './ConditionTable.vue'

defineProps<{ trials: MoldTrial[]; loading: boolean }>()
const emit = defineEmits<{
  'toggle-resolved': [p: { conditionId: number; resolved: boolean; resolvedAt: string | null }]
}>()

function title(t: MoldTrial): string {
  const base = TRIAL_TYPE_LABEL[t.type]
  return t.type === 'trial' && t.trialNo ? `T${t.trialNo} · ${base}` : base
}
function fmt(d: string): string {
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return d
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(dt.getDate())}/${p(dt.getMonth() + 1)}/${dt.getFullYear()}`
}
function defectLines(defects: string | null | undefined): string[] {
  return defects ? defects.split('\n').map((s) => s.trim()).filter(Boolean) : []
}

/** % NG đã giải quyết trong 1 lần thử (chỉ có ý nghĩa với `type='trial'`). */
function ngProgress(t: MoldTrial): { done: number; total: number; pct: number } {
  const total = t.conditions?.length ?? 0
  const done = t.conditions?.filter((c) => c.resolved).length ?? 0
  return { done, total, pct: total ? Math.round((done / total) * 100) : 0 }
}
</script>

<template>
  <div class="flex flex-col">
    <p v-if="loading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="!trials.length" class="text-sm text-muted">Chưa có ghi nhận thử khuôn.</p>
    <div v-for="t in trials" :key="t.id" class="relative flex gap-3 border-l border-line pb-4 pl-4 last:pb-0">
      <span class="absolute -left-[4.5px] top-1.5 size-2 rounded-full bg-brand-500" />
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2">
          <span class="text-[13px] font-semibold text-ink">{{ title(t) }}</span>
          <StatusBadge v-if="t.result" kind="status" :code="trialResultToBadgeCode(t.result)" :label="t.result" />
          <span class="text-[11px] text-muted">{{ fmt(t.eventDate) }}<template v-if="t.createdBy"> · {{ t.createdBy }}</template></span>
        </div>
        <ul v-if="defectLines(t.defects).length" class="mt-1 flex flex-col gap-0.5">
          <li v-for="(d, i) in defectLines(t.defects)" :key="i" class="text-[12px] text-ink-soft">• {{ d }}</li>
        </ul>
        <p v-if="t.place" class="mt-1 text-[12px] text-ink-soft">Nơi sửa: {{ t.place }}</p>
        <p v-if="t.note" class="mt-1 text-[12px] text-ink-soft">{{ t.note }}</p>
        <div v-if="t.files.length" class="mt-2 flex flex-wrap gap-2">
          <TrialFileThumb v-for="f in t.files" :key="f.fileId" :file="f" />
        </div>
        <div v-if="t.type === 'trial' && t.conditions?.length" class="mt-2 flex flex-col gap-1">
          <span class="text-[11px] text-ink-soft">
            Đã giải quyết {{ ngProgress(t).done }}/{{ ngProgress(t).total }} NG · {{ ngProgress(t).pct }}%
          </span>
          <div class="h-1.5 rounded bg-line">
            <div :style="{ width: ngProgress(t).pct + '%' }" class="h-full rounded bg-brand-500" />
          </div>
        </div>
        <ConditionTable
          v-if="t.conditions?.length"
          :conditions="t.conditions"
          :mode="t.type === 'trial' ? 'ng' : 'basic'"
          @toggle-resolved="(p) => emit('toggle-resolved', p)"
        />
      </div>
    </div>
  </div>
</template>
