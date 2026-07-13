<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useMoldList, MoldListTable, MOLD_PAGE_SIZE, exportMolds, fetchMoldDetail } from '@/features/mold-list'
import { MoldFormModal, mapMoldToForm } from '@/features/mold-form'
import { useMoldShots, ShotRecordModal, type RecordShotBody } from '@/features/mold-shots'
import { useRepair, RepairFormModal } from '@/features/repair'
import type { MoldFormState } from '@/shared/validation/moldSchema'
import type { MoldDetail, MoldListItem } from '@/entities/mold'
import { STAGE_LABEL, type MoldStage } from '@/entities/mold'
import AppButton from '@/shared/components/AppButton.vue'
import AppInput from '@/shared/components/AppInput.vue'
import AppCheckbox from '@/shared/components/AppCheckbox.vue'
import { createLogger } from '@/shared/utils/logger'

const props = defineProps<{ stage: string; title: string }>()
const log = createLogger('mold-list-page')

// Giai đoạn hiện 1 lần ở tiêu đề (danh sách đã lọc theo stage nên không lặp lại từng dòng).
const stageBadge = computed(() => STAGE_LABEL[props.stage as MoldStage] ?? props.stage)
const toast = useToast()
const route = useRoute()
const router = useRouter()

const pageNum = ref(1)
const keyword = ref('')
// Khởi tạo từ query để share link/refresh giữ nguyên filter (vd link từ KPI "chậm mốc" ở Dashboard).
const delayedOnly = ref(route.query.delayed === '1')
const { molds, page, isLoading, isFetching } = useMoldList(
  pageNum,
  keyword,
  () => props.stage,
  () => delayedOnly.value,
)

const startIndex = computed(() => (pageNum.value - 1) * MOLD_PAGE_SIZE)

// Đổi từ khóa tìm kiếm phải quay về trang 1 — tránh trang hiện tại vượt quá tổng số trang mới.
watch(keyword, () => {
  pageNum.value = 1
})

// Đổi filter delayed cũng phải quay về trang 1, đồng thời đồng bộ lên URL để share/refresh giữ filter.
watch(delayedOnly, (v) => {
  pageNum.value = 1
  router.replace({ query: { ...route.query, delayed: v ? '1' : undefined } })
})

// Modal Thêm/Sửa
const modalOpen = ref(false)
const modalMode = ref<'create' | 'edit'>('create')
const editMoldId = ref<number | undefined>(undefined)
const editInitial = ref<Partial<MoldFormState> | undefined>(undefined)
const editStage = ref<string>()
// Chi tiết khuôn gốc (BE) — chỉ để MoldFormModal hiện read-only shot ở modal Sửa.
const editMoldDetail = ref<MoldDetail | undefined>(undefined)

// Sequence token chống race: fetch chi tiết khuôn là async, user có thể mở hàng khác
// hoặc bấm "Thêm mới" trong lúc chờ, hoặc 2 request resolve không đúng thứ tự bấm.
// Không có token này, modal có thể mang nhầm dữ liệu khuôn → Lưu update nhầm khuôn.
let openSeq = 0

function openCreate(): void {
  openSeq++
  modalMode.value = 'create'
  editMoldId.value = undefined
  editInitial.value = undefined
  editMoldDetail.value = undefined
  modalOpen.value = true
}

async function openEdit(moldId: number): Promise<void> {
  const seq = ++openSeq
  try {
    const detail = await fetchMoldDetail(moldId)
    if (seq !== openSeq) return // stale: user đã mở modal khác trong lúc chờ fetch
    editMoldId.value = moldId
    editInitial.value = mapMoldToForm(detail)
    editStage.value = detail.stage
    editMoldDetail.value = detail
    modalMode.value = 'edit'
    modalOpen.value = true
  } catch (err) {
    if (seq === openSeq) toast.add({ title: 'Không tải được chi tiết khuôn', color: 'error' })
    log.warn('openEditFailed', { moldId, err })
  }
}

// Modal Ghi nhận shot (chỉ danh sách Khuôn MP — gate ở MoldListTable theo stage='production')
const shotModalOpen = ref(false)
const shotMoldId = ref<number | undefined>(undefined)
const { record: recordShotMutation, isRecording: isRecordingShot } = useMoldShots(() => shotMoldId.value ?? 0)

function openShotModal(moldId: number): void {
  shotMoldId.value = moldId
  shotModalOpen.value = true
}

async function onSubmitShot(body: RecordShotBody): Promise<void> {
  try {
    const result = await recordShotMutation(body)
    shotModalOpen.value = false
    toast.add({ title: 'Đã ghi nhận shot', color: 'success' })
    // Khuôn vừa vượt ngưỡng shot bảo trì ngay sau lần ghi nhận này — cảnh báo thêm để user biết cần lên lịch bảo dưỡng.
    if (result.dueByShot) {
      toast.add({ title: 'Khuôn đã đến hạn bảo dưỡng', color: 'warning' })
    }
  } catch (err) {
    log.warn('recordShotFailed', { moldId: shotMoldId.value, err })
    toast.add({ title: 'Ghi nhận shot thất bại', color: 'error' })
  }
}

// Modal Ghi nhận lỗi (chỉ danh sách Khuôn MP — gate ở MoldListTable theo mold.stage='production')
const repairModalOpen = ref(false)
const repairMoldId = ref<number | undefined>(undefined)
const repairMoldCode = ref<string | undefined>(undefined)
// Chỉ cần mutation tạo phiếu ở đây — sửa/bắt đầu/hoàn tất phiếu thao tác từ màn /repair
// (RepairListPage), không mở được từ danh mục khuôn.
const { createRepair: createRepairMutation, isCreating: isCreatingRepair } = useRepair(() => undefined)

function openRepairModal(moldId: number, moldCode: string): void {
  repairMoldId.value = moldId
  repairMoldCode.value = moldCode
  repairModalOpen.value = true
}

async function onSubmitRepair(payload: { moldId: number; form: FormData }): Promise<void> {
  try {
    await createRepairMutation(payload.moldId, payload.form)
    repairModalOpen.value = false
    toast.add({ title: 'Đã ghi nhận lỗi khuôn', color: 'success' })
  } catch (err) {
    log.warn('createRepairFailed', { moldId: payload.moldId, err })
    toast.add({ title: 'Ghi nhận lỗi thất bại', color: 'error' })
  }
}

const isExporting = ref(false)
async function onExport(): Promise<void> {
  isExporting.value = true
  try {
    const blob = await exportMolds({ keyword: keyword.value || undefined, stage: props.stage })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = 'danh-sach-khuon.xlsx'
    // Cần append vào DOM trước khi click để Firefox kích hoạt download đúng cách.
    document.body.appendChild(a)
    a.click()
    a.remove()
    URL.revokeObjectURL(url)
  } catch (err) {
    log.warn('exportFailed', { err })
    toast.add({ title: 'Xuất Excel thất bại', color: 'error' })
  } finally {
    isExporting.value = false
  }
}
</script>

<template>
  <section class="flex flex-col gap-4">
    <header class="flex flex-wrap items-center justify-between gap-3">
      <div class="flex items-center gap-2">
        <h1 class="text-[15px] font-bold text-ink">{{ title }}</h1>
        <span class="inline-block rounded-full bg-[#eef0fb] px-2.5 py-0.5 text-xs font-medium text-[#6b6fbf]">
          {{ stageBadge }}
        </span>
      </div>
      <div class="flex flex-wrap items-center gap-2">
        <AppInput v-model="keyword" placeholder="Tìm mã / tên / khách hàng…" class="w-full sm:w-64" />
        <AppCheckbox v-model="delayedOnly" label="Chỉ hiện bị chậm" />
        <AppButton variant="primary" icon="add" @click="openCreate">Thêm mới</AppButton>
        <AppButton variant="secondary" icon="download" :loading="isExporting" @click="onExport">
          Xuất Excel
        </AppButton>
      </div>
    </header>

    <MoldListTable
      :rows="molds"
      :loading="isLoading || isFetching"
      :start-index="startIndex"
      variant="list"
      :stage="props.stage"
      :page="pageNum"
      :page-size="MOLD_PAGE_SIZE"
      :total="page?.total ?? 0"
      @row-click="(m: MoldListItem) => openEdit(m.moldId)"
      @update:page="(p: number) => (pageNum = p)"
      @record-shot="openShotModal"
      @record-repair="openRepairModal"
    />

    <MoldFormModal
      v-if="modalOpen"
      :open="modalOpen"
      :mode="modalMode"
      :mold-id="editMoldId"
      :initial="editInitial"
      :stage="editStage"
      :mold-detail="editMoldDetail"
      @close="modalOpen = false"
      @saved="modalOpen = false"
    />

    <ShotRecordModal
      v-if="shotModalOpen && shotMoldId"
      :open="shotModalOpen"
      :mold-id="shotMoldId"
      :submitting="isRecordingShot"
      @close="shotModalOpen = false"
      @submit="onSubmitShot"
    />

    <RepairFormModal
      v-if="repairModalOpen && repairMoldId"
      :open="repairModalOpen"
      :mold-id="repairMoldId"
      :mold-code="repairMoldCode"
      :submitting="isCreatingRepair"
      @close="repairModalOpen = false"
      @create="onSubmitRepair"
    />
  </section>
</template>
