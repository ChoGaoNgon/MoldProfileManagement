<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import type { TableColumn } from '@nuxt/ui'
import ModalShell from '@/shared/components/ModalShell.vue'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'
import { createLogger } from '@/shared/utils/logger'
import { useMasterData } from '../model/useMasterData'
import type { MasterDataItem } from '../api/masterDataApi'

const log = createLogger('master-data-manager')

const props = defineProps<{
  /** categoryCode gửi BE: vd "documentCategory". */
  categoryCode: string
  /** Tiêu đề hiển thị phía trên bảng. */
  categoryLabel: string
}>()

// === Quyền ===
const { hasPermission } = useAuthSession()
const canManage = computed(() => hasPermission('master.manage'))

// === Server state ===
const { items, isLoading, isError, create, update, remove, isCreating, isUpdating, isRemoving } =
  useMasterData(() => props.categoryCode)

// === Modal thêm / sửa ===
type ModalMode = 'add' | 'edit'
const modalMode = ref<ModalMode | null>(null)
const editingId = ref<number | null>(null)
const formValue = ref('')
const formLabel = ref('')
const formSortOrder = ref(0)
const formError = ref<string | null>(null)

function openAdd(): void {
  modalMode.value = 'add'
  editingId.value = null
  formValue.value = ''
  formLabel.value = ''
  formSortOrder.value = 0
  formError.value = null
  log.info('openAdd', { categoryCode: props.categoryCode })
}

function openEdit(item: MasterDataItem): void {
  modalMode.value = 'edit'
  editingId.value = item.id
  formValue.value = item.value
  formLabel.value = item.label ?? ''
  formSortOrder.value = item.sortOrder
  formError.value = null
  log.info('openEdit', { id: item.id, categoryCode: props.categoryCode })
}

function closeModal(): void {
  modalMode.value = null
  editingId.value = null
  formError.value = null
}

async function handleSave(): Promise<void> {
  formError.value = null
  if (!formValue.value.trim()) {
    formError.value = 'Giá trị không được để trống'
    return
  }
  try {
    if (modalMode.value === 'add') {
      await create({
        value: formValue.value.trim(),
        label: formLabel.value.trim() || undefined,
        sortOrder: formSortOrder.value,
      })
      log.info('save:create:ok', { categoryCode: props.categoryCode })
    } else if (modalMode.value === 'edit' && editingId.value !== null) {
      await update(editingId.value, {
        value: formValue.value.trim(),
        label: formLabel.value.trim() || undefined,
        sortOrder: formSortOrder.value,
      })
      log.info('save:edit:ok', { id: editingId.value, categoryCode: props.categoryCode })
    }
    closeModal()
  } catch (err) {
    formError.value = getApiErrorMessage(err, 'Lưu thất bại. Vui lòng thử lại.')
    log.warn('save:failed', { categoryCode: props.categoryCode, err })
  }
}

// === Toggle active ===
const togglingId = ref<number | null>(null)
const toggleError = ref<string | null>(null)

async function handleToggleActive(item: MasterDataItem): Promise<void> {
  togglingId.value = item.id
  toggleError.value = null
  try {
    await update(item.id, { active: item.active === 1 ? 0 : 1 })
    log.info('toggleActive:ok', { id: item.id, active: item.active === 1 ? 0 : 1 })
  } catch (err) {
    toggleError.value = getApiErrorMessage(err, 'Đổi trạng thái thất bại.')
    log.warn('toggleActive:failed', { id: item.id, err })
  } finally {
    togglingId.value = null
  }
}

// === Xóa (inline confirm) ===
const pendingDeleteId = ref<number | null>(null)
const deleteError = ref<string | null>(null)

function requestDelete(id: number): void {
  pendingDeleteId.value = id
  deleteError.value = null
}

function cancelDelete(): void {
  pendingDeleteId.value = null
  deleteError.value = null
}

async function confirmDelete(): Promise<void> {
  if (pendingDeleteId.value === null) return
  const id = pendingDeleteId.value
  deleteError.value = null
  try {
    await remove(id)
    log.info('delete:ok', { id, categoryCode: props.categoryCode })
    pendingDeleteId.value = null
  } catch (err) {
    deleteError.value = getApiErrorMessage(err, 'Xóa thất bại. Vui lòng thử lại.')
    log.warn('delete:failed', { id, err })
  }
}

// Reset lỗi toggle/delete mỗi khi category đổi
watch(
  () => props.categoryCode,
  () => {
    toggleError.value = null
    deleteError.value = null
    pendingDeleteId.value = null
  },
)

// === Cột bảng ===
const columns = computed<TableColumn<MasterDataItem>[]>(() => {
  const base: TableColumn<MasterDataItem>[] = [
    { accessorKey: 'value', header: 'Giá trị' },
    { accessorKey: 'label', header: 'Nhãn hiển thị' },
    { accessorKey: 'sortOrder', header: 'Thứ tự' },
    { id: 'active', header: 'Trạng thái' },
  ]
  if (canManage.value) {
    base.push({ id: 'actions', header: '' })
  }
  return base
})

const isSaving = computed(() => isCreating.value || isUpdating.value)
</script>

<template>
  <div class="flex flex-col gap-4">
    <!-- Header: tiêu đề + nút Thêm -->
    <div class="flex items-center justify-between">
      <h2 class="text-base font-bold text-ink">{{ categoryLabel }}</h2>
      <UButton
        v-if="canManage"
        icon="i-lucide-plus"
        size="sm"
        aria-label="Thêm giá trị mới"
        @click="openAdd"
      >
        Thêm
      </UButton>
    </div>

    <!-- Lỗi toggle active -->
    <UAlert
      v-if="toggleError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      :description="toggleError"
      :close-button="{ icon: 'i-lucide-x', color: 'neutral', variant: 'link', padded: false }"
      @close="toggleError = null"
    />

    <!-- Lỗi xóa -->
    <UAlert
      v-if="deleteError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      :description="deleteError"
      :close-button="{ icon: 'i-lucide-x', color: 'neutral', variant: 'link', padded: false }"
      @close="deleteError = null"
    />

    <!-- Inline confirm xóa -->
    <div
      v-if="pendingDeleteId !== null"
      class="flex items-center gap-3 rounded-lg border border-error/30 bg-error/5 px-4 py-3"
      role="alert"
    >
      <UIcon name="i-lucide-triangle-alert" class="size-4 shrink-0 text-error" aria-hidden="true" />
      <span class="flex-1 text-sm text-ink">Bạn chắc chắn muốn xóa mục này?</span>
      <UButton
        color="error"
        size="xs"
        :loading="isRemoving"
        :disabled="isRemoving"
        @click="confirmDelete"
      >
        Xóa
      </UButton>
      <UButton
        color="neutral"
        variant="ghost"
        size="xs"
        :disabled="isRemoving"
        @click="cancelDelete"
      >
        Hủy
      </UButton>
    </div>

    <!-- Lỗi fetch -->
    <UAlert
      v-if="isError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được dữ liệu"
      description="Vui lòng tải lại trang hoặc liên hệ quản trị viên."
    />

    <!-- Bảng giá trị -->
    <UTable
      :data="items"
      :columns="columns"
      :loading="isLoading"
      class="rounded-lg border border-default"
    >
      <!-- Cột Nhãn hiển thị: hiện "—" khi null -->
      <template #label-cell="{ row }">
        <span :class="(row.original as MasterDataItem).label ? 'text-ink' : 'text-muted'">
          {{ (row.original as MasterDataItem).label ?? '—' }}
        </span>
      </template>

      <!-- Cột Trạng thái: badge active / inactive -->
      <template #active-cell="{ row }">
        <span
          class="inline-flex items-center rounded-full px-2 py-0.5 text-xs font-medium"
          :class="
            (row.original as MasterDataItem).active === 1
              ? 'bg-success/10 text-success'
              : 'bg-neutral-100 text-muted'
          "
        >
          {{ (row.original as MasterDataItem).active === 1 ? 'Hoạt động' : 'Ngừng' }}
        </span>
      </template>

      <!-- Cột Hành động (chỉ hiện khi có master.manage) -->
      <template v-if="canManage" #actions-cell="{ row }">
        <div class="flex items-center justify-end gap-1">
          <!-- Sửa -->
          <UButton
            color="neutral"
            variant="ghost"
            size="xs"
            icon="i-lucide-pencil"
            aria-label="Sửa"
            :disabled="isRemoving"
            @click="openEdit(row.original as MasterDataItem)"
          />
          <!-- Toggle active -->
          <UButton
            color="neutral"
            variant="ghost"
            size="xs"
            :icon="
              (row.original as MasterDataItem).active === 1
                ? 'i-lucide-eye-off'
                : 'i-lucide-eye'
            "
            :aria-label="
              (row.original as MasterDataItem).active === 1
                ? 'Ngừng hoạt động'
                : 'Kích hoạt'
            "
            :loading="togglingId === (row.original as MasterDataItem).id && isUpdating"
            :disabled="isRemoving || (togglingId !== null && isUpdating)"
            @click="handleToggleActive(row.original as MasterDataItem)"
          />
          <!-- Xóa -->
          <UButton
            color="error"
            variant="ghost"
            size="xs"
            icon="i-lucide-trash-2"
            aria-label="Xóa"
            :disabled="
              isRemoving || pendingDeleteId === (row.original as MasterDataItem).id
            "
            :loading="
              isRemoving && pendingDeleteId === (row.original as MasterDataItem).id
            "
            @click="requestDelete((row.original as MasterDataItem).id)"
          />
        </div>
      </template>

      <template #empty>
        <div class="py-8 text-center text-muted">Chưa có dữ liệu nào trong danh mục này.</div>
      </template>
    </UTable>
  </div>

  <!-- Modal thêm / sửa -->
  <ModalShell
    :open="modalMode !== null"
    :title="modalMode === 'add' ? 'Thêm giá trị mới' : 'Sửa giá trị'"
    :width="440"
    @close="closeModal"
  >
    <form class="flex flex-col gap-4" @submit.prevent="handleSave">
      <!-- Giá trị (bắt buộc) -->
      <div class="flex flex-col gap-1">
        <label for="md-value" class="text-xs font-semibold text-ink-soft">
          Giá trị <span class="text-error">*</span>
        </label>
        <UInput
          id="md-value"
          v-model="formValue"
          placeholder="vd: Bản vẽ thiết kế"
          :disabled="isSaving"
          maxlength="255"
          aria-required="true"
        />
      </div>

      <!-- Nhãn hiển thị (tuỳ chọn) -->
      <div class="flex flex-col gap-1">
        <label for="md-label" class="text-xs font-semibold text-ink-soft">Nhãn hiển thị</label>
        <UInput
          id="md-label"
          v-model="formLabel"
          placeholder="Tên thân thiện (bỏ trống = dùng giá trị)"
          :disabled="isSaving"
          maxlength="255"
        />
      </div>

      <!-- Thứ tự sắp xếp -->
      <div class="flex flex-col gap-1">
        <label for="md-sort" class="text-xs font-semibold text-ink-soft">Thứ tự</label>
        <UInput
          id="md-sort"
          v-model.number="formSortOrder"
          type="number"
          placeholder="0"
          :disabled="isSaving"
          :min="0"
        />
      </div>

      <!-- Lỗi từ BE -->
      <UAlert
        v-if="formError"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        :description="formError"
      />
    </form>

    <template #footer>
      <UButton color="neutral" variant="ghost" :disabled="isSaving" @click="closeModal">
        Hủy
      </UButton>
      <UButton :loading="isSaving" :disabled="isSaving" @click="handleSave">
        {{ modalMode === 'add' ? 'Thêm' : 'Lưu' }}
      </UButton>
    </template>
  </ModalShell>
</template>
