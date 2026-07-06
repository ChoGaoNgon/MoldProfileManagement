<script setup lang="ts">
import { ref, computed } from 'vue'
import { useMoldList, MoldListTable, MOLD_PAGE_SIZE, exportMolds, fetchMoldDetail } from '@/features/mold-list'
import { MoldFormModal, mapMoldToForm } from '@/features/mold-form'
import type { MoldFormState } from '@/shared/validation/moldSchema'
import type { MoldListItem } from '@/entities/mold'
import AppButton from '@/shared/components/AppButton.vue'
import AppInput from '@/shared/components/AppInput.vue'
import { createLogger } from '@/shared/utils/logger'

const props = defineProps<{ stage: string; title: string }>()
const log = createLogger('mold-list-page')

const pageNum = ref(1)
const keyword = ref('')
const { molds, page, isLoading, isFetching } = useMoldList(pageNum, keyword, () => props.stage)

const startIndex = computed(() => (pageNum.value - 1) * MOLD_PAGE_SIZE)

// Modal Thêm/Sửa
const modalOpen = ref(false)
const modalMode = ref<'create' | 'edit'>('create')
const editMoldId = ref<number | undefined>(undefined)
const editInitial = ref<Partial<MoldFormState> | undefined>(undefined)

function openCreate(): void {
  modalMode.value = 'create'
  editMoldId.value = undefined
  editInitial.value = undefined
  modalOpen.value = true
}

async function openEdit(moldId: number): Promise<void> {
  try {
    const detail = await fetchMoldDetail(moldId)
    editMoldId.value = moldId
    editInitial.value = mapMoldToForm(detail)
    modalMode.value = 'edit'
    modalOpen.value = true
  } catch (err) {
    log.warn('openEditFailed', { moldId, err })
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
    a.click()
    URL.revokeObjectURL(url)
  } catch (err) {
    log.warn('exportFailed', { err })
  } finally {
    isExporting.value = false
  }
}
</script>

<template>
  <section class="flex flex-col gap-4">
    <header class="flex items-center justify-between gap-3">
      <h1 class="text-[15px] font-bold text-ink">{{ title }}</h1>
      <div class="flex items-center gap-2">
        <AppInput v-model="keyword" placeholder="Tìm mã / tên / khách hàng…" class="w-64" />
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
      :page="pageNum"
      :page-size="MOLD_PAGE_SIZE"
      :total="page?.total ?? 0"
      @row-click="(m: MoldListItem) => openEdit(m.moldId)"
      @update:page="(p: number) => (pageNum = p)"
    />

    <MoldFormModal
      v-if="modalOpen"
      :open="modalOpen"
      :mode="modalMode"
      :mold-id="editMoldId"
      :initial="editInitial"
      @close="modalOpen = false"
      @saved="modalOpen = false"
    />
  </section>
</template>
