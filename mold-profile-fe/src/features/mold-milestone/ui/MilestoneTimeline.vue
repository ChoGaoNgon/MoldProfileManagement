<script setup lang="ts">
import type { Milestone } from '@/entities/milestone'

defineProps<{ milestones: Milestone[]; loading?: boolean }>()

// Format ISO (BE cột DATE) → 'dd-mm' theo giờ local (KHÔNG cắt 10 ký tự — lệch ngày giờ VN).
function fmtShort(d: string | null): string {
  if (!d) return '—'
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return '—'
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${p(dt.getDate())}-${p(dt.getMonth() + 1)}`
}
const RED = '#c0392b'
</script>

<template>
  <div class="rounded-md border border-line bg-white p-3.5">
    <div class="mb-1 text-[13px] font-semibold text-ink">Tiến độ mốc kế hoạch</div>
    <p v-if="loading" class="text-sm text-muted">Đang tải…</p>
    <p v-else-if="!milestones.length" class="text-sm text-muted">Chưa có kế hoạch mốc.</p>
    <div v-else class="overflow-x-auto pb-1">
      <div class="flex min-w-max pt-2">
        <div v-for="(m, i) in milestones" :key="m.id" class="flex flex-col items-center px-3" style="min-width: 78px">
          <!-- code -->
          <span class="mb-1 text-[12px] font-semibold" :style="m.late ? { color: RED } : undefined" :class="!m.late && 'text-ink'">
            {{ m.code }}
          </span>
          <!-- chấm + đường nối ngang (nửa trái/phải, trừ 2 đầu) -->
          <div class="relative flex h-3 w-full items-center justify-center">
            <span v-if="i > 0" class="absolute left-0 top-1/2 h-0.5 w-1/2 -translate-y-1/2 bg-brand-500/40" />
            <span v-if="i < milestones.length - 1" class="absolute right-0 top-1/2 h-0.5 w-1/2 -translate-y-1/2 bg-brand-500/40" />
            <span class="relative z-10 size-3 rounded-full" :class="!m.late && 'bg-brand-500'" :style="m.late ? { background: RED } : undefined" />
          </div>
          <!-- ngày Kế hoạch / Thực tế -->
          <span class="mt-1.5 whitespace-nowrap text-[11px] text-muted">KH {{ fmtShort(m.planDate) }}</span>
          <span
            v-if="m.actualDate"
            class="whitespace-nowrap text-[11px]"
            :style="m.late ? { color: RED } : undefined"
            :class="!m.late && 'text-ink-soft'"
          >TT {{ fmtShort(m.actualDate) }}</span>
        </div>
      </div>
    </div>
  </div>
</template>
