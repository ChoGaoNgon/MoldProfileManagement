<script setup lang="ts">
/** Khối biểu đồ NG (Dashboard #60) — cột đứng, thay `ChartPlaceholder` khi đã có KPI NG thật. */
import BarChart from '@/shared/components/BarChart.vue'
defineProps<{ title: string; sub: string; items: { label: string; value: number }[] }>()
</script>

<template>
  <div class="rounded-md border border-[#d4d6ce] bg-white p-3.5">
    <div class="text-[13px] font-semibold text-ink">{{ title }}</div>
    <div class="text-[11px] text-[#888888]">{{ sub }}</div>
    <div v-if="items.length" class="mt-3">
      <BarChart :data="items" color="#7a9e6e" />
    </div>
    <div v-else class="mt-2 flex min-h-[160px] items-center justify-center text-[13px] text-muted">
      Chưa có dữ liệu
    </div>
  </div>
</template>
