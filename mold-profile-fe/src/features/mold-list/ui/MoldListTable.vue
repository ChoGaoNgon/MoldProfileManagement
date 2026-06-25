<script setup lang="ts">
import type { TableColumn } from '@nuxt/ui'
import type { Mold } from '@/entities/mold'
import { MOLD_STATUS_META } from '@/entities/mold'

defineProps<{
  rows: Mold[]
  loading: boolean
}>()

const columns: TableColumn<Mold>[] = [
  { accessorKey: 'moldCode', header: 'Mã khuôn' },
  { accessorKey: 'moldName', header: 'Tên khuôn' },
  { accessorKey: 'status', header: 'Trạng thái' },
  { accessorKey: 'currentShot', header: 'Số shot' },
  { accessorKey: 'updatedAt', header: 'Cập nhật' },
]

function formatDate(iso: string): string {
  return new Date(iso).toLocaleDateString('vi-VN')
}

function formatShot(n: number): string {
  return n.toLocaleString('vi-VN')
}
</script>

<template>
  <UTable :data="rows" :columns="columns" :loading="loading" class="rounded-lg border border-default">
    <template #status-cell="{ row }">
      <UBadge :color="MOLD_STATUS_META[(row.original as Mold).status].color" variant="subtle">
        {{ MOLD_STATUS_META[(row.original as Mold).status].label }}
      </UBadge>
    </template>

    <template #currentShot-cell="{ row }">
      {{ formatShot((row.original as Mold).currentShot) }}
    </template>

    <template #updatedAt-cell="{ row }">
      {{ formatDate((row.original as Mold).updatedAt) }}
    </template>

    <template #empty>
      <div class="py-8 text-center text-muted">Chưa có khuôn nào.</div>
    </template>
  </UTable>
</template>
