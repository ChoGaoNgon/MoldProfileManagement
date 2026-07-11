<script setup lang="ts">
import { computed } from 'vue'
import type { MoldListItem } from '@/entities/mold'
import { MOLD_STATUS_LABEL, moldStatusToBadgeCode, type MoldStatus } from '@/entities/mold'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import StatusBadge from '@/shared/components/StatusBadge.vue'
import AppIcon from '@/shared/components/AppIcon.vue'

const props = defineProps<{
  rows: MoldListItem[]
  loading: boolean
  /** Số thứ tự bắt đầu (cho cột No) = (pageNum-1)*pageSize. */
  startIndex: number
  /** 'list' = Danh sách (8 cột; giai đoạn hiện ở tiêu đề trang) · 'location' = Vị trí (5 cột). */
  variant: 'list' | 'location'
  /**
   * Giai đoạn khuôn của danh sách hiện tại — dùng để gate cột "Ghi nhận shot"
   * (chỉ khuôn MP `stage==='production'` mới ghi nhận shot sản xuất).
   */
  stage?: string
  /** Phân trang tùy chọn — forward xuống DataTable (chỉ hiện khi đủ cả 3). */
  page?: number
  pageSize?: number
  total?: number
}>()

const emit = defineEmits<{
  'row-click': [MoldListItem]
  'update:page': [number]
  'record-shot': [moldId: number]
  'record-repair': [moldId: number, moldCode: string]
}>()

const LIST_COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'productCodes', label: 'Mã sản phẩm' },
  { key: 'coreMaterial', label: 'Vật liệu' },
  { key: 'cavity', label: 'Số cavity', align: 'center' },
  { key: 'runnerType', label: 'Runner', align: 'center' },
  { key: 'locatingRing', label: 'Vòng ring', align: 'center' },
  { key: 'size', label: 'Kích thước' },
]

const ACTIONS_COLUMN: DataTableColumn = { key: 'actions', label: '', align: 'center' }

const LOCATION_COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'code', label: 'Mã khuôn', mono: true },
  { key: 'productCodes', label: 'Mã sản phẩm' },
  { key: 'moldPos', label: 'Vị trí hiện tại' },
  { key: 'status', label: 'Trạng thái', align: 'center' },
]

// Chỉ danh sách Khuôn MP (variant='list' + stage='production') mới ghi nhận shot sản xuất.
const showShotAction = computed(() => props.variant === 'list' && props.stage === 'production')

const columns = computed<DataTableColumn[]>(() => {
  if (props.variant === 'location') return LOCATION_COLUMNS
  return showShotAction.value ? [...LIST_COLUMNS, ACTIONS_COLUMN] : LIST_COLUMNS
})

function statusLabel(status: string | null): string {
  return status ? (MOLD_STATUS_LABEL[status as MoldStatus] ?? status) : '—'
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
    <template #cell-status="{ row }">
      <StatusBadge
        kind="status"
        :code="moldStatusToBadgeCode((row as MoldListItem).status)"
        :label="statusLabel((row as MoldListItem).status)"
      />
    </template>
    <template #cell-actions="{ row }">
      <!-- @click.stop: chặn bubble lên <tr> (row-click mở modal Sửa) — nút này mở ShotRecordModal. -->
      <div class="flex items-center justify-center gap-1.5">
        <button
          type="button"
          :aria-label="`Ghi nhận shot khuôn ${(row as MoldListItem).code}`"
          title="Ghi nhận shot"
          class="inline-flex items-center gap-1 rounded-md border border-line px-2 py-1 text-xs font-medium text-ink-soft hover:bg-surface hover:text-ink"
          @click.stop="emit('record-shot', (row as MoldListItem).moldId)"
        >
          <AppIcon name="bolt" :size="15" />
          Ghi nhận shot
        </button>
        <!-- Ghi nhận lỗi chỉ có ý nghĩa với khuôn đang sản xuất (row-level, khác cột shot vốn đã
             được gate ở cấp bảng qua showShotAction) — v-if riêng theo mold.stage. -->
        <button
          v-if="(row as MoldListItem).stage === 'production'"
          type="button"
          :aria-label="`Ghi nhận lỗi khuôn ${(row as MoldListItem).code}`"
          title="Ghi nhận lỗi"
          class="inline-flex items-center gap-1 rounded-md border border-line px-2 py-1 text-xs font-medium text-ink-soft hover:bg-surface hover:text-ink"
          @click.stop="emit('record-repair', (row as MoldListItem).moldId, (row as MoldListItem).code)"
        >
          <AppIcon name="handyman" :size="15" />
          Ghi nhận lỗi
        </button>
      </div>
    </template>
  </DataTable>
</template>
