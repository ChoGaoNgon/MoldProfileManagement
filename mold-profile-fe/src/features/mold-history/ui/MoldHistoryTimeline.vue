<script setup lang="ts">
import type { MoldActivity } from '@/entities/activity'
import { ACTIVITY_ACTION_LABEL, parseActivityDetail, isChange } from '@/entities/activity'

defineProps<{ activities: MoldActivity[]; loading: boolean }>()

/** Định dạng thời điểm theo giờ địa phương. */
function fmt(iso: string): string {
  const d = new Date(iso)
  if (Number.isNaN(d.getTime())) return iso
  const p = (n: number) => String(n).padStart(2, '0')
  return `${p(d.getDate())}/${p(d.getMonth() + 1)}/${d.getFullYear()} ${p(d.getHours())}:${p(d.getMinutes())}`
}

/** Các dòng thay đổi để render (UPDATE: field: from → to; CREATE: field: value). */
function lines(a: MoldActivity): { field: string; text: string }[] {
  const detail = parseActivityDetail(a.detail)
  return Object.entries(detail).map(([field, v]) => {
    if (isChange(v)) return { field, text: `${String(v.from ?? '—')} → ${String(v.to ?? '—')}` }
    return { field, text: String(v ?? '—') }
  })
}
</script>

<template>
  <div class="flex flex-col">
    <p v-if="loading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="!activities.length" class="text-sm text-muted">Chưa có lịch sử thay đổi.</p>
    <!-- Mới nhất lên đầu: đảo mảng cũ→mới của BE. -->
    <div
      v-for="a in [...activities].reverse()"
      :key="a.id"
      class="relative flex gap-3 border-l border-line pb-4 pl-4 last:pb-0"
    >
      <span class="absolute -left-[4.5px] top-1.5 size-2 rounded-full bg-brand-500" />
      <div class="min-w-0 flex-1">
        <div class="flex flex-wrap items-center gap-2">
          <span class="text-[13px] font-semibold text-ink">{{ a.summary }}</span>
          <span class="text-[11px] text-muted">{{ ACTIVITY_ACTION_LABEL[a.action] }} · {{ a.createdBy }} · {{ fmt(a.createdAt) }}</span>
        </div>
        <ul v-if="lines(a).length" class="mt-1 flex flex-col gap-0.5">
          <li v-for="l in lines(a)" :key="l.field" class="text-[12px] text-ink-soft">
            <span class="font-medium">{{ l.field }}</span>: {{ l.text }}
          </li>
        </ul>
      </div>
    </div>
  </div>
</template>
