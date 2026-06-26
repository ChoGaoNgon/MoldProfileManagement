<script setup lang="ts">
import { computed } from 'vue'
import { badgeStyle } from '@/shared/config/tokens'

/**
 * Progress bar for shot-count / time-to-maintenance with a warning threshold.
 * Fill = current/limit; bar color follows the MAINT palette
 * (ok < warn ≤ near < 100 ≤ over). A static marker sits at `warnPct%`.
 */
const props = withDefaults(
  defineProps<{
    title: string
    current: number
    limit: number
    /** Threshold percentage that flips the bar to the "near" color + marker position. */
    warnPct?: number
  }>(),
  { warnPct: 85 },
)

const pct = computed<number>(() => (props.limit > 0 ? (props.current / props.limit) * 100 : 0))
/** Visible fill is clamped to 100% even when over the limit. */
const fillPct = computed<number>(() => Math.min(pct.value, 100))
const status = computed<'ok' | 'near' | 'over'>(() =>
  pct.value >= 100 ? 'over' : pct.value >= props.warnPct ? 'near' : 'ok',
)
const barColor = computed<string>(() => badgeStyle('maint', status.value).dot ?? '#22c55e')

function fmt(n: number): string {
  return n.toLocaleString('vi-VN')
}
</script>

<template>
  <div class="flex flex-col gap-1.5">
    <div class="flex items-center justify-between text-xs">
      <span class="font-semibold text-ink-soft">{{ title }}</span>
      <span class="font-mono text-muted">{{ fmt(current) }} / {{ fmt(limit) }}</span>
    </div>
    <div class="relative h-2.5 overflow-hidden rounded-md bg-surface">
      <div
        class="absolute inset-y-0 left-0 rounded-md"
        :style="{ width: `${fillPct}%`, background: barColor }"
      />
      <!-- Threshold marker — kept visible above the fill (slightly taller than track). -->
      <div class="absolute -top-0.5 -bottom-0.5 w-0.5 bg-muted" :style="{ left: `${warnPct}%` }" />
    </div>
  </div>
</template>
