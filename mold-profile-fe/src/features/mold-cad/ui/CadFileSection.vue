<script setup lang="ts">
import { ref, computed } from 'vue'
import { useQuery, useQueryClient } from '@tanstack/vue-query'
import { createLogger } from '@/shared/utils/logger'
import { getApiErrorMessage } from '@/shared/api/apiError'
import { useAuthSession } from '@/features/auth/composables/useAuthSession'
import ModalShell from '@/shared/components/ModalShell.vue'
import {
  listCad,
  deleteCad,
  downloadCad,
  type CadFile,
  type CadFileStatus,
} from '../api/cadFileApi'
import { useCadUpload } from '../model/useCadUpload'

const log = createLogger('cad-file-section')

const props = defineProps<{
  /** moldId của khuôn cần quản lý file CAD. */
  moldId: number
}>()

const { hasPermission } = useAuthSession()
const canEdit = computed(() => hasPermission('mold.edit'))

const qc = useQueryClient()

// Dùng computed queryKey để TanStack Query tự re-fetch khi moldId thay đổi.
const queryKey = computed(() => ['cad-files', props.moldId] as const)

const {
  data: files,
  isLoading,
  isError,
} = useQuery({
  queryKey,
  queryFn: () => listCad(props.moldId),
})

const { progress, phase, uploadError, start, retry } = useCadUpload(props.moldId)

const isUploading = computed(() => phase.value === 'uploading')
const isProcessing = computed(() => phase.value === 'processing')
const isUploadBusy = computed(() => isUploading.value || isProcessing.value)

// === Upload ===
const fileInput = ref<HTMLInputElement | null>(null)

function triggerUpload(): void {
  fileInput.value?.click()
}

async function onFileChange(event: Event): Promise<void> {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  // Reset để có thể chọn lại cùng file lần sau.
  input.value = ''
  log.info('uploadStart', { moldId: props.moldId, fileName: file.name, sizeBytes: file.size })
  await start(file)
}

// === Xóa file ===
const pendingDeleteId = ref<number | null>(null)
const pendingDeleteName = ref('')
const isDeleting = ref(false)
const deleteError = ref<string | null>(null)

function askDelete(file: CadFile): void {
  pendingDeleteId.value = file.fileId
  pendingDeleteName.value = file.originalName
  deleteError.value = null
}

function cancelDelete(): void {
  if (isDeleting.value) return
  pendingDeleteId.value = null
  pendingDeleteName.value = ''
}

async function confirmDelete(): Promise<void> {
  if (pendingDeleteId.value === null) return
  isDeleting.value = true
  deleteError.value = null
  try {
    await deleteCad(pendingDeleteId.value)
    log.info('deleteCad:ok', { moldId: props.moldId, fileId: pendingDeleteId.value })
    qc.invalidateQueries({ queryKey: queryKey.value })
    pendingDeleteId.value = null
    pendingDeleteName.value = ''
  } catch (err) {
    deleteError.value = getApiErrorMessage(err, 'Xóa file thất bại')
    log.warn('deleteCad:failed', { fileId: pendingDeleteId.value, err })
  } finally {
    isDeleting.value = false
  }
}

// === Tải file (Bearer token qua httpClient) ===
const downloadingIds = ref<Record<number, boolean>>({})

async function handleDownload(file: CadFile): Promise<void> {
  downloadingIds.value = { ...downloadingIds.value, [file.fileId]: true }
  try {
    await downloadCad(file.fileId, file.originalName)
    log.info('downloadCad:ok', { fileId: file.fileId, moldId: props.moldId })
  } catch (err) {
    log.warn('downloadCad:failed', { fileId: file.fileId, err })
  } finally {
    const copy = { ...downloadingIds.value }
    delete copy[file.fileId]
    downloadingIds.value = copy
  }
}

// === Retry xử lý lại ===
async function handleRetry(fileId: number): Promise<void> {
  log.info('retryStart', { fileId, moldId: props.moldId })
  await retry(fileId)
}

// === Badge helpers ===
type BadgeColor = 'neutral' | 'warning' | 'success' | 'error'

const STATUS_META: Record<CadFileStatus, { color: BadgeColor; label: string }> = {
  STORED: { color: 'neutral', label: 'Đã lưu' },
  PROCESSING: { color: 'warning', label: 'Đang xử lý' },
  READY: { color: 'success', label: 'Sẵn sàng' },
  FAILED: { color: 'error', label: 'Thất bại' },
}

const EXT_COLOR: Record<string, BadgeColor> = {
  ELT: 'neutral',
  DWG: 'warning',
  GLTF: 'success',
  GLB: 'success',
  IFC: 'neutral',
  STP: 'neutral',
}

function extColor(ext: string): BadgeColor {
  return EXT_COLOR[ext.toUpperCase()] ?? 'neutral'
}

function formatSize(bytes: number): string {
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(1)} MB`
}
</script>

<template>
  <div class="flex flex-col gap-4">
    <!-- Input file ẩn — trigger bằng nút "Tải CAD lên" -->
    <input
      ref="fileInput"
      type="file"
      accept=".elt,.dwg,.gltf,.glb,.ifc,.stp,.pdf"
      class="hidden"
      aria-hidden="true"
      @change="onFileChange"
    />

    <!-- Thanh tiến trình upload -->
    <div v-if="isUploading" class="flex flex-col gap-1">
      <div class="flex items-center justify-between text-xs text-muted">
        <span>Đang tải file lên...</span>
        <span>{{ progress }}%</span>
      </div>
      <UProgress :value="progress" />
    </div>

    <!-- Trạng thái xử lý async (polling) -->
    <div v-else-if="isProcessing" class="flex items-center gap-2 text-sm text-warning">
      <UIcon name="i-lucide-loader-circle" class="size-4 animate-spin" aria-hidden="true" />
      <span>Đang xử lý file...</span>
    </div>

    <!-- Lỗi khi upload thất bại (lỗi mạng / 4xx) -->
    <UAlert
      v-if="uploadError && phase === 'failed'"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Tải file thất bại"
      :description="uploadError"
    />

    <!-- Loading danh sách -->
    <p v-if="isLoading" class="text-sm text-muted">Đang tải...</p>

    <!-- Lỗi fetch danh sách -->
    <UAlert
      v-else-if="isError"
      color="error"
      variant="subtle"
      icon="i-lucide-triangle-alert"
      title="Không tải được danh sách file CAD"
    />

    <!-- Danh sách file CAD -->
    <div v-else class="flex flex-col gap-2">
      <!-- Empty state -->
      <p v-if="!files?.length" class="text-sm text-muted">Chưa có file CAD nào</p>

      <!-- File rows -->
      <div
        v-for="f in files"
        :key="f.fileId"
        class="flex items-center gap-3 rounded-lg border border-line px-3 py-2"
      >
        <!-- Badge ext (màu theo loại file) -->
        <UBadge
          :color="extColor(f.ext)"
          variant="subtle"
          class="shrink-0 font-mono text-xs uppercase"
        >
          {{ f.ext }}
        </UBadge>

        <!-- Tên file + dung lượng -->
        <div class="min-w-0 flex-1">
          <p class="truncate text-sm font-medium text-ink" :title="f.originalName">
            {{ f.originalName }}
          </p>
          <p class="text-xs text-muted">{{ formatSize(f.sizeBytes) }}</p>
        </div>

        <!-- Badge trạng thái xử lý -->
        <UBadge :color="STATUS_META[f.status].color" variant="subtle" class="shrink-0">
          {{ STATUS_META[f.status].label }}
        </UBadge>

        <!-- Hành động -->
        <div class="flex shrink-0 items-center gap-1">
          <!-- Retry khi FAILED (mold.edit, không busy) -->
          <UButton
            v-if="f.status === 'FAILED' && canEdit"
            size="xs"
            color="warning"
            variant="ghost"
            icon="i-lucide-refresh-cw"
            :disabled="isUploadBusy"
            :aria-label="`Thử lại xử lý ${f.originalName}`"
            @click="handleRetry(f.fileId)"
          >
            Thử lại
          </UButton>

          <!-- Tải về (chỉ khi READY) -->
          <UButton
            v-if="f.status === 'READY'"
            size="xs"
            color="neutral"
            variant="ghost"
            icon="i-lucide-download"
            :loading="!!downloadingIds[f.fileId]"
            :aria-label="`Tải về ${f.originalName}`"
            @click="handleDownload(f)"
          >
            Tải
          </UButton>

          <!-- Xóa (mold.edit) -->
          <UButton
            v-if="canEdit"
            size="xs"
            color="error"
            variant="ghost"
            icon="i-lucide-trash-2"
            :aria-label="`Xóa ${f.originalName}`"
            @click="askDelete(f)"
          />
        </div>
      </div>
    </div>

    <!-- Nút upload (chỉ mold.edit; disabled khi đang upload/processing) -->
    <UButton
      v-if="canEdit"
      variant="outline"
      icon="i-lucide-upload"
      :disabled="isUploadBusy"
      @click="triggerUpload"
    >
      Tải CAD lên
    </UButton>

    <!-- Popup xác nhận xóa file -->
    <ModalShell
      :open="pendingDeleteId !== null"
      title="Xác nhận xóa file CAD"
      :width="420"
      @close="cancelDelete"
    >
      <p class="text-sm text-ink">
        Bạn có chắc muốn xóa file
        <strong class="font-semibold">{{ pendingDeleteName }}</strong>
        không?
      </p>
      <UAlert
        v-if="deleteError"
        class="mt-2"
        color="error"
        variant="subtle"
        icon="i-lucide-triangle-alert"
        title="Xóa thất bại"
        :description="deleteError"
      />
      <template #footer>
        <UButton color="neutral" variant="ghost" :disabled="isDeleting" @click="cancelDelete">
          Hủy
        </UButton>
        <UButton color="error" :loading="isDeleting" @click="confirmDelete">Xóa</UButton>
      </template>
    </ModalShell>
  </div>
</template>
