<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import type { Repair, RepairStatus } from '@/entities/repair'
import { REPAIR_STATUS_LABEL, REPAIR_STATUS_OPTIONS, repairStatusToBadgeCode, repairStatusIcon } from '@/entities/repair'
import { badgeStyle } from '@/shared/config/tokens'
import { useRepairs, REPAIR_PAGE_SIZE } from '../model/useRepairs'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import { createLogger } from '@/shared/utils/logger'

// Nút "Ghi nhận lỗi" mở RepairFormModal, click dòng mở RepairDetailModal — cả 2 modal do
// Task 6 gắn vào; task này chỉ render nút/emit, KHÔNG tự mở modal.
const emit = defineEmits<{ create: []; select: [Repair] }>()

const log = createLogger('repair-list-page')

const pageNum = ref(1)
const keyword = ref('')
// Giữ raw string (khớp kiểu model AppSelect) — ép sang RepairStatus | '' qua computed `status`
// bên dưới, tránh lỗi kiểu khi AppSelect emit ngược 'string | number | null' vào ref union hẹp.
const statusFilter = ref<string>('')
const status = computed<RepairStatus | ''>(() => (statusFilter.value as RepairStatus) || '')

const { repairs, page, isLoading, isFetching } = useRepairs({ status, keyword, page: pageNum })

const STATUS_FILTER_OPTIONS: { value: string; label: string }[] = [
  { value: '', label: 'Tất cả' },
  ...REPAIR_STATUS_OPTIONS,
]

const startIndex = computed(() => (pageNum.value - 1) * REPAIR_PAGE_SIZE)

// Đổi từ khóa/trạng thái phải quay về trang 1 — tránh trang hiện tại vượt quá tổng số trang mới.
watch(keyword, () => {
  pageNum.value = 1
})
watch(statusFilter, () => {
  pageNum.value = 1
})

const COLUMNS: DataTableColumn[] = [
  { key: 'no', label: 'No', align: 'center' },
  { key: 'moldCode', label: 'Mã khuôn', mono: true },
  { key: 'moldName', label: 'Tên khuôn' },
  { key: 'defectCategoryLabel', label: 'Loại lỗi' },
  { key: 'issue', label: 'Nội dung lỗi' },
  { key: 'canRun', label: 'Chạy được?', align: 'center' },
  { key: 'status', label: 'Trạng thái', align: 'center' },
  { key: 'reportedDate', label: 'Ngày ghi nhận', align: 'center' },
  { key: 'endDate', label: 'Ngày hoàn thành', align: 'center' },
  { key: 'fileCount', label: 'Ảnh', align: 'center' },
]

/** BE cột DATE (yyyy-MM-dd) → 'dd-mm-yyyy' theo giờ local. */
function fmtDate(d: string | null): string {
  if (!d) return '—'
  const dt = new Date(d)
  if (Number.isNaN(dt.getTime())) return '—'
  const p = (n: number): string => String(n).padStart(2, '0')
  return `${p(dt.getDate())}-${p(dt.getMonth() + 1)}-${dt.getFullYear()}`
}

// StatusBadge (shared/components) không có slot icon — dựng pill thủ công tái dùng cùng bảng màu
// tokens.ts để vẫn "màu + icon + nhãn" mà không đổi component dùng chung (ngoài phạm vi task này).
function statusPillStyle(s: RepairStatus): { background: string; color: string } {
  const style = badgeStyle('status', repairStatusToBadgeCode(s))
  return { background: style.bg, color: style.c }
}

function onRowClick(row: Repair): void {
  log.debug('rowClick', { repairId: row.repairId, moldCode: row.moldCode })
  emit('select', row)
}

function onCreateClick(): void {
  log.debug('createClick')
  emit('create')
}
</script>

<template>
  <section class="flex flex-col gap-4">
    <header class="flex flex-wrap items-center justify-between gap-3">
      <h1 class="text-[15px] font-bold text-ink">Sửa chữa khuôn</h1>
      <div class="flex flex-wrap items-center gap-2">
        <AppInput v-model="keyword" placeholder="Tìm mã / tên khuôn…" class="w-full sm:w-64" />
        <AppSelect v-model="statusFilter" :items="STATUS_FILTER_OPTIONS" placeholder="Trạng thái" class="w-40" />
        <AppButton variant="primary" icon="add" @click="onCreateClick">Ghi nhận lỗi</AppButton>
      </div>
    </header>

    <DataTable
      :columns="COLUMNS"
      :rows="repairs"
      :loading="isLoading || isFetching"
      :page="pageNum"
      :page-size="REPAIR_PAGE_SIZE"
      :total="page?.total ?? 0"
      @update:page="(p: number) => (pageNum = p)"
      @row-click="(row) => onRowClick(row as Repair)"
    >
      <template #cell-no="{ rowIndex }">{{ startIndex + rowIndex + 1 }}</template>
      <template #cell-moldCode="{ row }">
        <span class="font-semibold text-[#6b6fbf]">{{ (row as Repair).moldCode }}</span>
      </template>
      <template #cell-moldName="{ row }">{{ (row as Repair).moldName }}</template>
      <template #cell-defectCategoryLabel="{ row }">{{ (row as Repair).defectCategoryLabel }}</template>
      <template #cell-issue="{ row }">{{ (row as Repair).issue }}</template>
      <template #cell-canRun="{ row }">
        <span
          class="inline-flex items-center gap-1"
          :class="(row as Repair).canRun ? 'text-[#27ae60]' : 'text-error'"
        >
          <AppIcon :name="(row as Repair).canRun ? 'check_circle' : 'cancel'" :size="15" />
          {{ (row as Repair).canRun ? 'Chạy được' : 'Không chạy được' }}
        </span>
      </template>
      <template #cell-status="{ row }">
        <span
          class="inline-flex items-center gap-1.5 rounded px-2.5 py-[3px] text-[12px] font-medium whitespace-nowrap"
          :style="statusPillStyle((row as Repair).status)"
        >
          <AppIcon :name="repairStatusIcon((row as Repair).status)" :size="14" />
          {{ REPAIR_STATUS_LABEL[(row as Repair).status] }}
        </span>
      </template>
      <template #cell-reportedDate="{ row }">{{ fmtDate((row as Repair).reportedDate) }}</template>
      <template #cell-endDate="{ row }">{{ fmtDate((row as Repair).endDate) }}</template>
      <template #cell-fileCount="{ row }">
        <span class="tabular-nums">{{ (row as Repair).fileCount }}</span>
      </template>
    </DataTable>
  </section>
</template>
