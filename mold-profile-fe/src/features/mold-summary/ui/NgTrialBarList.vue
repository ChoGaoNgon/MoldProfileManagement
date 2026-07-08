<script setup lang="ts">
import { computed } from 'vue'
import type { NgTrialItem } from '@/entities/mold'
import BarChart from '@/shared/components/BarChart.vue'
const props = defineProps<{ items: NgTrialItem[] }>()
const bars = computed(() => props.items.map((i) => ({ label: i.code, value: i.ngCount })))
</script>
<template>
  <div class="rounded-md border border-[#d4d6ce] bg-white p-3.5">
    <div class="text-[13px] font-semibold text-ink">Thử nhiều lần nhất</div>
    <div class="text-[11px] text-[#888888]">Top 10 NG trial time</div>
    <div v-if="items.length" class="mt-3"><BarChart horizontal :data="bars" color="#c0392b" /></div>
    <div v-else class="mt-2 flex min-h-[160px] items-center justify-center text-[13px] text-muted">Chưa có dữ liệu</div>
  </div>
</template>
