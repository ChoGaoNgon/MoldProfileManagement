<script setup lang="ts">
defineProps<{ count: number }>()
</script>
<template>
  <div class="flex flex-col rounded-md border border-[#d4d6ce] bg-white p-3.5">
    <div class="text-[13px] font-semibold text-ink">Danh mục khuôn bị chậm</div>
    <div class="text-[11px] text-[#888888]">Delay tooling list</div>
    <div class="mt-2 flex min-h-[160px] flex-col items-center justify-center gap-2">
      <span class="text-[36px] font-bold tabular-nums text-[#c0392b]">{{ count }}</span>
      <span class="text-[12px] text-muted">khuôn mới bị chậm</span>
      <router-link :to="{ name: 'dev-molds', query: { delayed: 1 } }"
        class="rounded-md border border-line px-3 py-1.5 text-[13px] font-medium text-[#6b6fbf] hover:bg-surface">Xem danh sách →</router-link>
    </div>
  </div>
</template>
