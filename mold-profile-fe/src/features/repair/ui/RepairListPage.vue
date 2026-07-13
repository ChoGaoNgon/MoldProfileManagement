<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRoute } from 'vue-router'
import type { Repair, RepairDetail, RepairStatus } from '@/entities/repair'
import { REPAIR_STATUS_LABEL, REPAIR_STATUS_OPTIONS, repairStatusToBadgeCode, repairStatusIcon } from '@/entities/repair'
import { badgeStyle } from '@/shared/config/tokens'
import { useRepairs, REPAIR_PAGE_SIZE } from '../model/useRepairs'
import { useRepair } from '../model/useRepair'
import type { UpdateRepairBody } from '../api/repairApi'
import RepairFormModal from './RepairFormModal.vue'
import RepairDetailModal from './RepairDetailModal.vue'
import DataTable, { type DataTableColumn } from '@/shared/components/DataTable.vue'
import AppButton from '@/shared/components/AppButton.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppSelect from '@/shared/components/AppSelect.vue'
import AppIcon from '@/shared/components/AppIcon.vue'
import { createLogger } from '@/shared/utils/logger'

// `create`/`select` giữ lại cho tương thích test Task 5 (RepairListPage.spec.ts) — bên cạnh đó
// page tự mở modal nội bộ (không có page cha nào khác lắng nghe 2 event này, route trỏ thẳng
// component này).
const emit = defineEmits<{ create: []; select: [Repair] }>()

const log = createLogger('repair-list-page')
const toast = useToast()
const route = useRoute()

const pageNum = ref(1)
const keyword = ref('')

// Drill-down từ Dashboard NG (#60): ô "Khuôn NG" link sang `/repair?status=open` — đọc query lúc
// mount để filter khởi tạo đúng trạng thái đã click. Giá trị lạ/không có → filter = tất cả (khớp
// hành vi cũ trước khi có drill-down).
const STATUS_WHITELIST: RepairStatus[] = ['open', 'in_progress', 'done']
function initialStatusFromRoute(): RepairStatus | '' {
  const q = route.query.status
  return STATUS_WHITELIST.includes(q as RepairStatus) ? (q as RepairStatus) : ''
}

// Giữ raw string (khớp kiểu model AppSelect) — ép sang RepairStatus | '' qua computed `status`
// bên dưới, tránh lỗi kiểu khi AppSelect emit ngược 'string | number | null' vào ref union hẹp.
const statusFilter = ref<string>(initialStatusFromRoute())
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

// Modal Ghi nhận lỗi/Sửa phiếu + Chi tiết — cùng dùng `selectedRepairId` cho `useRepair` (mutation
// sửa/bắt đầu/hoàn tất thao tác đúng phiếu đang xem/sửa).
const formModalOpen = ref(false)
const formMode = ref<'create' | 'edit'>('create')
const detailModalOpen = ref(false)
const selectedRepairId = ref<number | undefined>(undefined)

const {
  detail: selectedDetail,
  createRepair: doCreateRepair,
  isCreating,
  updateRepair: doUpdateRepair,
  isUpdating,
  startRepair: doStartRepair,
  isStarting,
  completeRepair: doCompleteRepair,
  isCompleting,
} = useRepair(selectedRepairId)

function onRowClick(row: Repair): void {
  log.debug('rowClick', { repairId: row.repairId, moldCode: row.moldCode })
  emit('select', row)
  selectedRepairId.value = row.repairId
  detailModalOpen.value = true
}

function onCreateClick(): void {
  log.debug('createClick')
  emit('create')
  formMode.value = 'create'
  selectedRepairId.value = undefined
  formModalOpen.value = true
}

async function onCreateRepair(payload: { moldId: number; form: FormData }): Promise<void> {
  try {
    await doCreateRepair(payload.moldId, payload.form)
    formModalOpen.value = false
    toast.add({ title: 'Đã ghi nhận lỗi khuôn', color: 'success' })
  } catch (err) {
    log.warn('createRepairFailed', { moldId: payload.moldId, err })
    toast.add({ title: 'Ghi nhận lỗi thất bại', color: 'error' })
  }
}

async function onUpdateRepair(body: UpdateRepairBody): Promise<void> {
  try {
    await doUpdateRepair(body)
    formModalOpen.value = false
    toast.add({ title: 'Đã cập nhật phiếu sửa chữa', color: 'success' })
  } catch (err) {
    log.warn('updateRepairFailed', { repairId: selectedRepairId.value, err })
    toast.add({ title: 'Cập nhật phiếu thất bại', color: 'error' })
  }
}

function onEditFromDetail(repair: RepairDetail): void {
  selectedRepairId.value = repair.repairId
  formMode.value = 'edit'
  detailModalOpen.value = false
  formModalOpen.value = true
}

async function onStartRepair(): Promise<void> {
  try {
    await doStartRepair()
    toast.add({ title: 'Đã bắt đầu sửa chữa', color: 'success' })
  } catch (err) {
    log.warn('startRepairFailed', { repairId: selectedRepairId.value, err })
    toast.add({ title: 'Bắt đầu sửa chữa thất bại', color: 'error' })
  }
}

async function onCompleteRepair(body: { endDate: string; trialResult: string }): Promise<void> {
  try {
    await doCompleteRepair(body)
    detailModalOpen.value = false
    toast.add({ title: 'Đã hoàn tất sửa chữa', color: 'success' })
  } catch (err) {
    log.warn('completeRepairFailed', { repairId: selectedRepairId.value, err })
    toast.add({ title: 'Hoàn tất sửa chữa thất bại', color: 'error' })
  }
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

    <RepairFormModal
      v-if="formModalOpen"
      :open="formModalOpen"
      :repair="formMode === 'edit' ? (selectedDetail ?? undefined) : undefined"
      :submitting="formMode === 'edit' ? isUpdating : isCreating"
      @close="formModalOpen = false"
      @create="onCreateRepair"
      @update="onUpdateRepair"
    />

    <RepairDetailModal
      v-if="detailModalOpen && selectedRepairId"
      :open="detailModalOpen"
      :repair="selectedDetail"
      :is-starting="isStarting"
      :is-completing="isCompleting"
      @close="detailModalOpen = false"
      @edit="onEditFromDetail"
      @start="onStartRepair"
      @complete="onCompleteRepair"
    />
  </section>
</template>
