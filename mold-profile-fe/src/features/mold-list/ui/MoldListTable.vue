<script setup lang="ts">
import { computed } from 'vue'
import type { MoldListItem } from '@/entities/mold'
import { MOLD_STATUS_LABEL, moldStatusToBadgeCode, type MoldStatus, STAGE_LABEL, type MoldStage } from '@/entities/mold'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import StatusBadge from '@/shared/components/StatusBadge.vue'

const props = defineProps<{
  rows: MoldListItem[]
  loading: boolean
  /** Số thứ tự bắt đầu (cho cột No) = (pageNum-1)*pageSize. */
  startIndex: number
  /** 'list' = Danh sách (9 cột) · 'location' = Vị trí (5 cột). */
  variant: 'list' | 'location'
  /** Phân trang tùy chọn — forward xuống DataTable (chỉ hiện khi đủ cả 3). */
  page?: number
  pageSize?: number
  total?: number
}>()

const emit = defineEmits<{ 'row-click': [MoldListItem]; 'update:page': [number] }>()

const LIST_COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'productCodes', label: 'Mã sản phẩm' },
  { key: 'coreMaterial', label: 'Vật liệu' },
  { key: 'cavity', label: 'Số cavity', align: 'center' },
  { key: 'runnerType', label: 'Runner', align: 'center' },
  { key: 'locatingRing', label: 'Vòng ring', align: 'center' },
  { key: 'size', label: 'Kích thước' },
  // Giai đoạn vòng đời (develop/handover/production…) — KHÁC cột "Trạng thái" (vận hành) ở màn Vị trí.
  { key: 'stage', label: 'Giai đoạn', align: 'center' },
]

const LOCATION_COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'productCodes', label: 'Mã sản phẩm' },
  { key: 'moldPos', label: 'Vị trí hiện tại' },
  { key: 'status', label: 'Trạng thái', align: 'center' },
]

const columns = computed<DataTableColumn[]>(() => (props.variant === 'location' ? LOCATION_COLUMNS : LIST_COLUMNS))

function statusLabel(status: string | null): string {
  return status ? (MOLD_STATUS_LABEL[status as MoldStatus] ?? status) : '—'
}
function stageLabel(stage: string | null): string {
  return stage ? (STAGE_LABEL[stage as MoldStage] ?? stage) : '—'
}
function joinCodes(codes: string[] | null): string {
  return codes && codes.length ? codes.join(', ') : '—'
}
</script>

<template>
  <DataTable
    :columns="columns"
    :rows="rows"
    :loading="loading"
    :page="page"
    :page-size="pageSize"
    :total="total"
    @update:page="(p: number) => emit('update:page', p)"
    @row-click="(row) => emit('row-click', row as MoldListItem)"
  >
    <template #cell-no="{ rowIndex }">
      {{ startIndex + rowIndex + 1 }}
    </template>
    <template #cell-code="{ row }">
      <!-- Không gắn @click riêng: click bubble lên <tr> (DataTable phát row-click),
           giữ style link brand để đúng ngữ nghĩa điều hướng của prototype. -->
      <button type="button" class="font-semibold text-[#6b6fbf] hover:underline">
        {{ (row as MoldListItem).code }}
      </button>
    </template>
    <template #cell-productCodes="{ row }">
      {{ joinCodes((row as MoldListItem).productCodes) }}
    </template>
    <template #cell-coreMaterial="{ row }">{{ (row as MoldListItem).coreMaterial ?? '—' }}</template>
    <template #cell-cavity="{ row }">{{ (row as MoldListItem).cavity ?? '—' }}</template>
    <template #cell-runnerType="{ row }">{{ (row as MoldListItem).runnerType ?? '—' }}</template>
    <template #cell-locatingRing="{ row }">{{ (row as MoldListItem).locatingRing ?? '—' }}</template>
    <template #cell-size="{ row }">{{ (row as MoldListItem).size ?? '—' }}</template>
    <template #cell-moldPos="{ row }">{{ (row as MoldListItem).moldPos ?? '—' }}</template>
    <template #cell-stage="{ row }">
      <span class="inline-block rounded-full bg-[#eef0fb] px-2.5 py-0.5 text-xs font-medium text-[#6b6fbf]">
        {{ stageLabel((row as MoldListItem).stage) }}
      </span>
    </template>
    <template #cell-status="{ row }">
      <StatusBadge
        kind="status"
        :code="moldStatusToBadgeCode((row as MoldListItem).status)"
        :label="statusLabel((row as MoldListItem).status)"
      />
    </template>
  </DataTable>
</template>
