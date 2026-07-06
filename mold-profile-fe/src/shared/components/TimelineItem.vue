<script setup lang="ts">
import StatusBadge from './StatusBadge.vue'
import type { BadgeKind } from '@/shared/config/tokens'

/**
 * One entry in an activity/history timeline. Renders an optional department
 * badge and a status badge (via StatusBadge), description, and a list of issues.
 */
withDefaults(
  defineProps<{
    title: string
    date: string
    dept?: string
    /** Display label for the status badge. */
    status?: string
    /** Token key for the status badge color; defaults to `status` when omitted. */
    statusCode?: string
    /** Badge kind for the status; defaults to the generic 'status' taxonomy. */
    statusKind?: BadgeKind
    desc?: string
    issues?: string[]
  }>(),
  { statusKind: 'status' },
)
</script>

<template>
  <div class="relative flex gap-3 pb-5 pl-4">
    <span class="absolute left-0 top-1.5 size-2.5 rounded-full border-2 border-white bg-primary" />
    <span class="absolute bottom-0 left-[4.5px] top-4 w-px bg-line" />
    <div class="min-w-0 flex-1">
      <div class="flex flex-wrap items-center gap-2">
        <span class="text-sm font-semibold text-ink">{{ title }}</span>
        <span class="font-mono text-xs text-muted">{{ date }}</span>
        <!-- TODO(slice-1): taxonomy 'dept' cũ đã gộp vào BadgeKind 'status' (re-base token task-1);
             chưa map dept→status key riêng nên tạm degrade neutral, xử lý màu theo thiết kế mới ở slice 1. -->
        <StatusBadge v-if="dept" kind="status" :code="dept" :label="dept" />
        <StatusBadge
          v-if="status"
          :kind="statusKind"
          :code="statusCode ?? status"
          :label="status"
        />
      </div>
      <p v-if="desc" class="mt-1 text-sm text-ink-soft">{{ desc }}</p>
      <ul v-if="issues?.length" class="mt-1.5 flex flex-col gap-1">
        <li
          v-for="(issue, index) in issues"
          :key="index"
          class="flex items-center gap-1.5 text-xs text-muted"
        >
          <span class="size-1 flex-none rounded-full bg-muted" />{{ issue }}
        </li>
      </ul>
    </div>
  </div>
</template>
