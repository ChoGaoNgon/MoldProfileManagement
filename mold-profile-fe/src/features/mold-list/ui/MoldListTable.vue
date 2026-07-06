<script setup lang="ts">
import type { TableColumn } from '@nuxt/ui'
import type { MoldListItem } from '@/entities/mold'
import { STAGE_LABEL } from '@/entities/mold'
import StatusBadge from '@/shared/components/StatusBadge.vue'

defineProps<{
  rows: MoldListItem[]
  loading: boolean
}>()

const columns: TableColumn<MoldListItem>[] = [
  { accessorKey: 'code', header: 'Mã khuôn' },
  { accessorKey: 'name', header: 'Tên / Khách hàng' },
  { accessorKey: 'stage', header: 'Giai đoạn' },
  { accessorKey: 'condition', header: 'Tình trạng' },
  { accessorKey: 'totalShots', header: 'Tổng shot' },
  { id: 'maint', header: 'Bảo trì' },
]

function formatShot(n: number | null): string {
  return (n ?? 0).toLocaleString('vi-VN')
}

function maintPct(m: MoldListItem): number {
  if (!m.maintShotThreshold) return 0
  return Math.round(((m.shotsAfterMaint ?? 0) / m.maintShotThreshold) * 100)
}

/** Trạng thái bảo trì rút gọn theo % shot (CONTEXT §7); 'na' khi chưa SX / chưa có ngưỡng. */
function maintCode(m: MoldListItem): string {
  if (!m.maintShotThreshold || !m.totalShots) return 'na'
  const p = maintPct(m)
  return p >= 110 ? 'over' : p >= 100 ? 'due' : p >= 85 ? 'near' : 'ok'
}
</script>

<template>
  <UTable :data="rows" :columns="columns" :loading="loading" class="rounded-lg border border-default">
    <template #code-cell="{ row }">
      <!-- TODO(slice-1): điều hướng chi tiết khuôn sẽ định nghĩa lại theo thiết kế ToolingHub -->
      <span class="font-mono font-semibold text-ink">
        {{ (row.original as MoldListItem).code }}
      </span>
    </template>

    <template #name-cell="{ row }">
      <div class="font-medium text-ink">{{ (row.original as MoldListItem).name }}</div>
      <div class="text-xs text-muted">
        {{ (row.original as MoldListItem).customer ?? '—' }} · {{ (row.original as MoldListItem).model ?? '—' }}
      </div>
    </template>

    <template #stage-cell="{ row }">
      <!-- TODO(slice-1): taxonomy 'stage' cũ đã gộp vào BadgeKind 'status' (re-base token task-1);
           chưa map stage→status key riêng nên tạm degrade neutral, xử lý màu theo thiết kế mới ở slice 1. -->
      <StatusBadge
        kind="status"
        :code="(row.original as MoldListItem).stage"
        :label="STAGE_LABEL[(row.original as MoldListItem).stage]"
      />
    </template>

    <template #condition-cell="{ row }">
      {{ (row.original as MoldListItem).condition ?? '—' }}
    </template>

    <template #totalShots-cell="{ row }">
      <span class="block text-right font-mono tabular-nums">
        {{ formatShot((row.original as MoldListItem).totalShots) }}
      </span>
    </template>

    <template #maint-cell="{ row }">
      <StatusBadge kind="maint" :code="maintCode(row.original as MoldListItem)" :label="`${maintPct(row.original as MoldListItem)}%`" />
    </template>

    <template #empty>
      <div class="py-8 text-center text-muted">Chưa có khuôn nào.</div>
    </template>
  </UTable>
</template>
