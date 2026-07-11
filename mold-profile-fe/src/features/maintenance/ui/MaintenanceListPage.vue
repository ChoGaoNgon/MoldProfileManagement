<script setup lang="ts">
import { ref } from 'vue'
import type { DueMold } from '@/entities/maintenance'
import { useMaintenanceDue } from '../model/useMaintenanceDue'
import MaintenanceDetailModal from './MaintenanceDetailModal.vue'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import { createLogger } from '@/shared/utils/logger'

const log = createLogger('maintenance-list-page')

const { due, count, isLoading } = useMaintenanceDue()

const modalOpen = ref(false)
const selectedMoldId = ref<number | null>(null)

const COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'name', label: 'Tên khuôn' },
  { key: 'totalShots', label: 'Tổng shot', align: 'center' },
  { key: 'shotsAfterMaint', label: 'Shot sau BD', align: 'center' },
  { key: 'lastMaintDate', label: 'Ngày BD cuối', align: 'center' },
  { key: 'overdueDays', label: 'Quá hạn', align: 'center' },
  { key: 'reason', label: 'Lý do', align: 'center' },
  { key: 'inProgress', label: 'Trạng thái', align: 'center' },
]

/** BE cột DATE (yyyy-MM-dd) → 'dd-mm-yyyy' theo giờ local. */
function fmtDate(d: string | null): string {
  if (!d) return '—'
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return '—'
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${p(dt.getDate())}-${p(dt.getMonth() + 1)}-${dt.getFullYear()}`
}

/**
 * overdueDays > 0 = đã quá hạn theo ngày (tô đỏ ở template qua overdueClass).
 * ≤0 = còn X ngày mới tới hạn ngày (khuôn vẫn có thể đến hạn do quá shot — xem dueByShot).
 */
function overdueLabel(row: DueMold): string {
  return row.overdueDays > 0 ? `Quá ${row.overdueDays} ngày` : `Còn ${-row.overdueDays} ngày`
}

function onRowClick(row: DueMold): void {
  log.debug('rowClick', { moldId: row.moldId, code: row.code })
  selectedMoldId.value = row.moldId
  modalOpen.value = true
}
</script>

<template>
  <section class="flex flex-col gap-4">
    <header class="flex items-center gap-2">
      <h1 class="text-[15px] font-bold text-ink">Bảo dưỡng khuôn</h1>
      <span class="inline-block rounded-full bg-[#eef0fb] px-2.5 py-0.5 text-xs font-medium text-[#6b6fbf]">
        {{ count }} khuôn đến hạn
      </span>
    </header>

    <DataTable
      :columns="COLUMNS"
      :rows="due"
      :loading="isLoading"
      @row-click="(row) => onRowClick(row as DueMold)"
    >
      <template #cell-no="{ rowIndex }">{{ rowIndex + 1 }}</template>
      <template #cell-code="{ row }">
        <span class="font-semibold text-[#6b6fbf]">{{ (row as DueMold).code }}</span>
      </template>
      <template #cell-name="{ row }">{{ (row as DueMold).name }}</template>
      <template #cell-totalShots="{ row }">{{ (row as DueMold).totalShots ?? '—' }}</template>
      <template #cell-shotsAfterMaint="{ row }">
        {{ (row as DueMold).shotsAfterMaint ?? '—' }} / {{ (row as DueMold).maintShotThreshold ?? '—' }}
      </template>
      <template #cell-lastMaintDate="{ row }">{{ fmtDate((row as DueMold).lastMaintDate) }}</template>
      <template #cell-overdueDays="{ row }">
        <span :class="(row as DueMold).overdueDays > 0 ? 'font-semibold text-error' : 'text-ink-soft'">
          {{ overdueLabel(row as DueMold) }}
        </span>
      </template>
      <template #cell-reason="{ row }">
        <div class="flex flex-wrap items-center justify-center gap-1">
          <StatusBadge v-if="(row as DueMold).dueByShot" kind="status" code="warn" label="Quá shot" />
          <StatusBadge v-if="(row as DueMold).dueByDays" kind="status" code="warn" label="Quá ngày" />
        </div>
      </template>
      <template #cell-inProgress="{ row }">
        <StatusBadge v-if="(row as DueMold).inProgress" kind="status" code="warn" label="Đang bảo dưỡng" />
        <span v-else class="text-muted">—</span>
      </template>
    </DataTable>

    <MaintenanceDetailModal
      v-if="modalOpen && selectedMoldId"
      :open="modalOpen"
      :mold-id="selectedMoldId"
      @close="modalOpen = false"
    />
  </section>
</template>
