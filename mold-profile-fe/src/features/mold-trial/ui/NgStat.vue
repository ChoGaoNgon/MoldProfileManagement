<script setup lang="ts">
import { computed } from 'vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import { badgeStyle } from '@/shared/config/tokens'

const props = defineProps<{ total: number; done: number }>()
const pending = computed(() => Math.max(0, props.total - props.done))
const pct = computed(() => (props.total ? Math.round((props.done / props.total) * 100) : 0))
const okColor = badgeStyle('status', 'ok').c
const dangerColor = badgeStyle('status', 'danger').c
</script>

<template>
  <div class="flex flex-col gap-1.5">
    <div class="grid grid-cols-3 gap-2">
      <div class="rounded-md border border-line bg-white px-3 py-2">
        <div class="flex items-center gap-1 text-[11px] text-muted"><AppIcon name="format_list_bulleted" :size="14" />Vấn đề</div>
        <div class="text-2xl font-bold tabular-nums text-ink">{{ total }}</div>
      </div>
      <div class="rounded-md border border-line bg-white px-3 py-2">
        <div class="flex items-center gap-1 text-[11px] text-muted"><AppIcon name="check_circle" :size="14" />Đã đóng</div>
        <div class="text-2xl font-bold tabular-nums" :style="{ color: okColor }">{{ done }}</div>
      </div>
      <div class="rounded-md border border-line bg-white px-3 py-2">
        <div class="flex items-center gap-1 text-[11px] text-muted"><AppIcon name="schedule" :size="14" />Chờ xử lý</div>
        <div class="text-2xl font-bold tabular-nums" :style="{ color: dangerColor }">{{ pending }}</div>
      </div>
    </div>
    <div class="h-1.5 rounded bg-line"><div class="h-full rounded" :style="{ width: pct + '%', background: okColor }" /></div>
  </div>
</template>
