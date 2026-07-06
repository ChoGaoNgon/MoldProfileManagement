<script setup lang="ts">
import { computed } from 'vue'

interface Bar { label: string; value: number }
const props = withDefaults(
  defineProps<{ data: Bar[]; horizontal?: boolean; color?: string }>(),
  { horizontal: false, color: '#7a9e6e' },
)
const max = computed(() => Math.max(0, ...props.data.map((d) => d.value)))
function pct(v: number): string {
  return max.value > 0 ? `${(v / max.value) * 100}%` : '0%'
}
function barOpacity(v: number): number {
  const h = max.value > 0 ? (v / max.value) * 100 : 0
  return 0.6 + h / 300
}
</script>

<template>
  <!-- horizontal: hàng nhãn + thanh ngang (tuỳ chọn) -->
  <div v-if="horizontal" class="flex flex-col gap-2">
    <div v-for="bar in data" :key="bar.label" class="flex items-center gap-3 text-[12px]">
      <span class="w-28 flex-none truncate text-ink-soft">{{ bar.label }}</span>
      <div class="h-4 flex-1 overflow-hidden rounded bg-surface">
        <div data-testid="bar-fill" class="h-full rounded" :style="{ width: pct(bar.value), background: color }" />
      </div>
      <span class="w-8 flex-none text-right font-mono tabular-nums text-ink">{{ bar.value }}</span>
    </div>
  </div>
  <!-- vertical (mặc định): cột đứng, số trên đỉnh, nhãn dưới -->
  <div v-else class="flex items-end gap-1">
    <div v-for="bar in data" :key="bar.label" class="flex flex-1 flex-col items-center gap-1">
      <span class="text-[10px] font-medium text-muted">{{ bar.value }}</span>
      <div class="flex h-[100px] w-full items-end">
        <div
          data-testid="bar-fill"
          class="w-full rounded-t-[3px]"
          :style="{ height: pct(bar.value), minHeight: '4px', background: color, opacity: barOpacity(bar.value) }"
        />
      </div>
      <span
        class="max-w-[50px] truncate text-center text-[9px] leading-tight text-[#999999]"
      >{{ bar.label }}</span>
    </div>
  </div>
</template>
