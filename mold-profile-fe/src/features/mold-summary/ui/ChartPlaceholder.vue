<script setup lang="ts">
/** Ô biểu đồ chưa có data (Dashboard v1) — thay bằng BarChart thật khi #60 có data lỗi/thử khuôn. */
defineProps<{ title: string; sub: string }>()
</script>

<template>
  <div class="rounded-md border border-[#d4d6ce] bg-white p-3.5">
    <div class="text-[13px] font-semibold text-ink">{{ title }}</div>
    <div class="text-[11px] text-[#888888]">{{ sub }}</div>
    <div class="mt-2 flex min-h-[160px] items-center justify-center text-[13px] text-muted">
      Chưa có dữ liệu
    </div>
  </div>
</template>
