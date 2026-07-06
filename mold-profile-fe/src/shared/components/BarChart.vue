<script setup lang="ts">
import { computed } from 'vue'

interface Bar { label: string; value: number }
const props = withDefaults(
  defineProps<{ data: Bar[]; horizontal?: boolean; color?: string }>(),
  { horizontal: false, color: '#6b6fbf' },
)
const max = computed(() => Math.max(0, ...props.data.map((d) => d.value)))
function pct(v: number): string {
  return max.value > 0 ? `${(v / max.value) * 100}%` : '0%'
}
</script>

<template>
  <!-- horizontal: mỗi hàng nhãn + thanh ngang (top-10 lỗi/khuôn) -->
  <div v-if="horizontal" class="flex flex-col gap-2">
    <div v-for="bar in data" :key="bar.label" class="flex items-center gap-3 text-[12px]">
      <span class="w-28 flex-none truncate text-ink-soft">{{ bar.label }}</span>
      <div class="h-4 flex-1 overflow-hidden rounded bg-surface">
        <div data-testid="bar-fill" class="h-full rounded" :style="{ width: pct(bar.value), background: color }" />
      </div>
      <span class="w-8 flex-none text-right font-mono tabular-nums text-ink">{{ bar.value }}</span>
    </div>
  </div>
  <!-- vertical: cột đứng -->
  <div v-else class="flex h-48 items-end gap-2">
    <div v-for="bar in data" :key="bar.label" class="flex flex-1 flex-col items-center gap-1">
      <div class="flex w-full flex-1 items-end">
        <div data-testid="bar-fill" class="w-full rounded-t" :style="{ height: pct(bar.value), background: color }" />
      </div>
      <span class="w-full truncate text-center text-[11px] text-muted">{{ bar.label }}</span>
    </div>
  </div>
</template>
